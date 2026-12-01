package com.tatakswap.desktop.service;
import com.tatakswap.desktop.util.SupabaseClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.prefs.Preferences;
/** Supabase GoTrue password auth. Project URL and publishable key are never stored in source. */
public final class AuthService implements AuthGateway {
    private final SupabaseClient supabase = new SupabaseClient();
    private final ObjectMapper mapper = new ObjectMapper();
    private static final List<String> SESSION_KEYS = List.of(
            "access_token", "refresh_token", "user_id", "email", "expires_at");
    private final Preferences session;
    public AuthService() {
        this(Preferences.userNodeForPackage(AuthService.class));
    }

    public AuthService(Preferences session) {
        this.session = session;
    }

    public boolean configured(){
        return supabase.configured();
    }

    public String projectUrl(){
        return supabase.baseUrl();
    }

    public String publishableKey(){
        return supabase.publishableKey();
    }

    public String accessToken(){
        return session.get("access_token", "");
    }

    public String sessionToken()throws Exception{
        if(signedIn()&&session.getLong("expires_at",0)<Instant.now().getEpochSecond()+90)refreshSession();
        return accessToken();
    }

    public String userId(){
        return session.get("user_id", "");
    }

    public String email(){
        return session.get("email", "");
    }

    public boolean signedIn(){
        return !accessToken().isBlank();
    }

    public String signIn(String identifier,String password)throws Exception{
        if(identifier!=null&&identifier.contains("@")&&!validEmail(identifier))throw new IllegalArgumentException("Enter a valid email address.");
        return authenticate("/auth/v1/token?grant_type=password",identifier,password,null);
    }

    public String signUp(String email,String password,String fullName)throws Exception{
        if(!validEmail(email))throw new IllegalArgumentException("Enter a valid email address.");
        return authenticate("/auth/v1/signup",email,password,fullName);
    }

    public static boolean validEmail(String value){return value!=null&&value.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$");}

    public String sendRecoveryEmail(String email)throws Exception{
        ObjectNode body=mapper.createObjectNode().put("email",email);
        request("POST","/auth/v1/recover",body,null);
        return "Password recovery email requested. Follow the link and enter the verification code here.";
    }

    public String resendOtp(String email,String type)throws Exception{
        ObjectNode body=mapper.createObjectNode().put("email",email).put("type",type);
        request("POST","/auth/v1/resend",body,null);
        return "Verification code sent.";
    }

    public String verifyEmailOtp(String email,String token,String type)throws Exception{
        ObjectNode body=mapper.createObjectNode().put("email",email).put("token",token).put("type",type);
        JsonNode result=request("POST","/auth/v1/verify",body,null);
        storeSession(result,email);
        return "Email verified. You can now sign in.";
    }

    public String setPassword(String newPassword)throws Exception{
        if(!signedIn())throw new IllegalStateException("Verify the recovery code first.");
        ObjectNode body=mapper.createObjectNode().put("password",newPassword);
        request("PUT","/auth/v1/user",body,accessToken());
        return "Password updated. Sign in with the new password.";
    }

    public String signInWithPhoneOtp(String phone)throws Exception{
        ObjectNode body=mapper.createObjectNode().put("phone",phone).put("create_user",false);
        request("POST","/auth/v1/otp",body,null);
        return "SMS verification code sent.";
    }

    public String verifyPhoneOtp(String phone,String token)throws Exception{
        ObjectNode body=mapper.createObjectNode().put("phone",phone).put("token",token).put("type","sms");
        JsonNode result=request("POST","/auth/v1/verify",body,null);
        storeSession(result,phone);
        return "Phone verified and signed in.";
    }

    public void refreshSession()throws Exception{
        String refresh=session.get("refresh_token","");
        if(refresh.isBlank())throw new IllegalStateException("Your session expired. Sign in again.");
        ObjectNode body=mapper.createObjectNode().put("refresh_token",refresh);
        JsonNode result=request("POST","/auth/v1/token?grant_type=refresh_token",body,null);
        storeSession(result,email());
    }

    private String authenticate(String path,String identifier,String password,String fullName)throws Exception{
        if(!configured())throw new IllegalStateException("Set the Supabase project URL and publishable key first.");
        String field=path.endsWith("/signup")||identifier.contains("@")?"email":"phone";
        ObjectNode body=mapper.createObjectNode().put(field,identifier).put("password",password);
        if(fullName!=null)body.putObject("data").put("full_name",fullName);
        JsonNode result=request("POST",path,body,null);
        if(result.path("access_token").isMissingNode())return "Check your email to confirm your account, then sign in.";
        storeSession(result,identifier);
        return "Signed in as "+identifier;
    }

    private JsonNode request(String method,String path,ObjectNode body,String bearer)throws Exception{
        if(!configured())throw new IllegalStateException("Set the Supabase project URL and publishable key first.");
        HttpResponse<String> response=supabase.request(method,path,bearer,mapper.writeValueAsString(body),null,Duration.ofSeconds(25));
        JsonNode result=mapper.readTree(response.body().isBlank()?"{}":response.body());
        if(response.statusCode()/100!=2){
            String message=result.path("msg").asText(result.path("message").asText(result.path("error_description").asText("Authentication request failed.")));
            throw new IllegalStateException(message);
        }

        return result;
    }

    private void storeSession(JsonNode result,String fallbackEmail){
        JsonNode user=result.path("user");
        session.put("access_token",result.path("access_token").asText());
        session.put("refresh_token",result.path("refresh_token").asText());
        if(!user.path("id").asText().isBlank())session.put("user_id",user.path("id").asText());
        if(!user.path("email").asText(fallbackEmail).isBlank())session.put("email",user.path("email").asText(fallbackEmail));
        session.putLong("expires_at",Instant.now().getEpochSecond()+result.path("expires_in").asLong(3600));
    }

    public void signOut(){
        String oldToken=accessToken();
        clearStoredSession();
        if(configured()&&!oldToken.isBlank())CompletableFuture.runAsync(()->{
            try{
                request("POST","/auth/v1/logout",mapper.createObjectNode(),oldToken);
            }

            catch(Exception ignored){
                /* Local sign-out is complete even if the network is unavailable. */
            }

        });
    }

    private void clearStoredSession() {
        SESSION_KEYS.forEach(session::remove);
        try {
            session.flush();
        } catch (java.util.prefs.BackingStoreException exception) {
            throw new IllegalStateException("Could not clear the saved sign-in session.", exception);
        }
    }

}
