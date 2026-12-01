package com.tatakswap.desktop.service;
import com.tatakswap.desktop.model.ChatMessage;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
/** Phoenix-channel client for INSERTs on one authorized conversation. */
public final class SupabaseRealtimeClient implements AutoCloseable {
    private final ObjectMapper mapper=new ObjectMapper();
    private final ScheduledExecutorService heartbeat=Executors.newSingleThreadScheduledExecutor(r->{
        Thread t=new Thread(r,"supabase-realtime-heartbeat");
        t.setDaemon(true);
        return t;
    });
    private final AtomicLong refs=new AtomicLong(1);
    private final Object lifecycleLock=new Object();
    private volatile WebSocket socket;
    private volatile boolean closed;
    public CompletableFuture<Void> connect(String projectUrl,String publishableKey,String token,String conversationId,Consumer<ChatMessage> onMessage,Consumer<String> onError){
        if(closed)return CompletableFuture.failedFuture(new IllegalStateException("Realtime connection was closed."));
        URI uri=websocketUri(projectUrl,publishableKey);
        WebSocket.Listener listener=new WebSocket.Listener(){
            private final StringBuilder fragments=new StringBuilder();
            @Override public void onOpen(WebSocket ws){
                synchronized(lifecycleLock){
                    if(closed){
                        ws.sendClose(WebSocket.NORMAL_CLOSURE,"screen closed");
                        return;
                    }
                    socket=ws;
                    heartbeat.scheduleAtFixedRate(()->{
                        WebSocket current=socket;
                        if(current!=null&&!current.isOutputClosed()){
                            String hb="{\"topic\":\"phoenix\",\"event\":\"heartbeat\",\"payload\":{},\"ref\":\""+refs.getAndIncrement()+"\"}";
                            current.sendText(hb,true);
                        }
                    },25,25,TimeUnit.SECONDS);
                }
                ws.request(1);
            }

            @Override public java.util.concurrent.CompletionStage<?> onText(WebSocket ws,CharSequence data,boolean last){
                if(closed)return CompletableFuture.completedFuture(null);
                fragments.append(data);
                if(last){
                    try{
                        JsonNode event=mapper.readTree(fragments.toString());
                        fragments.setLength(0);
                        String kind=event.path("event").asText();
                        if(kind.equals("postgres_changes")){
                            JsonNode record=event.path("payload").path("data").path("record");
                            if(record.isMissingNode())record=event.path("payload").path("record");
                            if(!record.isMissingNode()&&record.path("conversation_id").asText().equals(conversationId)){
                                onMessage.accept(new ChatMessage(record.path("id").asText(),conversationId,record.path("body").asText(),record.path("sender_id").asText(),record.path("created_at").asText()));
                            }

                        }

                        else if(kind.equals("phx_reply")&&event.path("payload").path("status").asText().equals("error")){
                            onError.accept(event.path("payload").path("response").path("reason").asText("Realtime channel join was rejected."));
                        }

                        else if(kind.equals("phx_error")||kind.equals("phx_close")){
                            onError.accept(event.path("payload").path("message").asText("Realtime channel closed."));
                        }

                        else if(kind.equals("system")&&!event.path("payload").path("status").asText().equals("ok")){
                            onError.accept(event.path("payload").path("message").asText("Realtime subscription failed."));
                        }

                    }

                    catch(Exception ex){
                        onError.accept("Could not decode a realtime message.");
                    }

                }

                ws.request(1);
                return CompletableFuture.completedFuture(null);
            }

            @Override public void onError(WebSocket ws,Throwable error){
                if(!closed)onError.accept(error.getMessage()==null?"Realtime connection failed.":error.getMessage());
            }

            @Override public java.util.concurrent.CompletionStage<?> onClose(WebSocket ws,int statusCode,String reason){
                if(socket==ws)socket=null;
                if(!closed)onError.accept("Realtime disconnected; checking messages periodically.");
                return CompletableFuture.completedFuture(null);
            }

        };
        return HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build().newWebSocketBuilder().connectTimeout(Duration.ofSeconds(15)).buildAsync(uri,listener).thenAccept(ws->{
            synchronized(lifecycleLock){
                if(closed){
                    ws.sendClose(WebSocket.NORMAL_CLOSURE,"screen closed");
                    return;
                }
                String ref=Long.toString(refs.getAndIncrement());
                ObjectNode config=mapper.createObjectNode();
                config.putObject("broadcast").put("ack",false).put("self",false);
                config.putObject("presence").put("key","");
                config.putArray("postgres_changes").addObject().put("event","INSERT").put("schema","public").put("table","messages").put("filter","conversation_id=eq."+conversationId);
                ObjectNode payload=mapper.createObjectNode();
                payload.set("config",config);
                payload.put("access_token",token);
                ObjectNode envelope=mapper.createObjectNode().put("topic","realtime:public:messages").put("event","phx_join");
                envelope.set("payload",payload);
                envelope.put("ref",ref).put("join_ref",ref);
                ws.sendText(envelope.toString(),true);
            }
        });
    }

    private URI websocketUri(String base,String key){
        String normalized=base.replaceFirst("/$","").replaceFirst("^https://","wss://").replaceFirst("^http://","ws://");
        return URI.create(normalized+"/realtime/v1/websocket?apikey="+URLEncoder.encode(key,StandardCharsets.UTF_8)+"&vsn=1.0.0");
    }

    @Override public void close(){
        synchronized(lifecycleLock){
            if(closed)return;
            closed=true;
            heartbeat.shutdownNow();
            WebSocket ws=socket;
            socket=null;
            if(ws!=null&&!ws.isOutputClosed())ws.sendClose(WebSocket.NORMAL_CLOSURE,"screen closed");
        }
    }

}
