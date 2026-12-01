package com.tatakswap.desktop.service;
import com.tatakswap.desktop.model.AdminAccount;
import com.tatakswap.desktop.model.Listing;
import com.tatakswap.desktop.model.Profile;
import com.tatakswap.desktop.util.SupabaseClient;
import com.tatakswap.desktop.util.ListingValidation;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.LinkedHashSet;
import java.nio.file.Path;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.logging.Logger;
/** Supabase PostgREST client. The publishable key and user access token are supplied at runtime. */
public final class ListingService implements ListingGateway {
    private static final Logger LOGGER = Logger.getLogger(ListingService.class.getName());
    private final SupabaseClient supabase = new SupabaseClient();
    private final String baseUrl = supabase.baseUrl();
    private final String publishableKey = supabase.publishableKey();
    private final ObjectMapper json = new ObjectMapper();
    public ListingService() { }

    public boolean configured() {
        return supabase.configured();
    }

    public List<Listing> loadPublicListings() throws Exception {
        return loadPublicListings(0, 18, "", "All items", Set.of(), null);
    }

    public List<Listing> loadPublicListings(int offset, int limit, String search, String category,
                                            Set<String> blockedOwnerIds, String token) throws Exception {
        if (!configured()) return List.of();
        HttpResponse<String> response = supabase.request("GET",
                publicListingsPath(offset, limit, search, category, blockedOwnerIds, Instant.now()),
                token, null, null, Duration.ofSeconds(20));
        if (response.statusCode() / 100 != 2) throw new IllegalStateException("Supabase listings request failed (" + response.statusCode() + "). Check the project URL, key, and public read policies.");
        return mapListingRows(json.readTree(response.body()), token);
    }

    static String publicListingsPath(int offset, int limit, String search, String category,
                                     Set<String> blockedOwnerIds, Instant now) {
        StringBuilder path = new StringBuilder("/rest/v1/listings?select=id,title,category,size,price,condition,location,description,image_path,created_at,owner_id,status,expires_at")
                .append("&status=eq.active&expires_at=gt.").append(encode(now.toString()))
                .append("&order=created_at.desc&limit=").append(Math.max(1, Math.min(limit, 100)))
                .append("&offset=").append(Math.max(0, offset));
        if (category != null && !category.isBlank() && !category.equals("All items")) {
            path.append("&category=eq.").append(encode(category));
        }
        String cleanSearch = search == null ? "" : search.trim().replaceAll("[,*()]+", " ").trim();
        if (!cleanSearch.isEmpty()) {
            String pattern = "*" + cleanSearch + "*";
            path.append("&or=").append(encode("(title.ilike." + pattern + ",description.ilike." + pattern
                    + ",category.ilike." + pattern + ",location.ilike." + pattern + ")"));
        }
        if (blockedOwnerIds != null && !blockedOwnerIds.isEmpty()) {
            path.append("&owner_id=not.in.(").append(blockedOwnerIds.stream().map(ListingService::encode)
                    .collect(java.util.stream.Collectors.joining(","))).append(")");
        }
        return path.toString();
    }

    public List<Listing> loadSavedListings(String userId, String token, Set<String> blockedUserIds) throws Exception {
        Set<String> favorites = loadFavorites(userId, token);
        if (favorites.isEmpty()) return List.of();
        String ids = favorites.stream().filter(id -> id.matches("\\d+")).map(ListingService::encode)
                .collect(java.util.stream.Collectors.joining(","));
        if (ids.isBlank()) return List.of();
        String path = "/rest/v1/listings?select=id,title,category,size,price,condition,location,description,image_path,created_at,owner_id,status,expires_at"
                + "&id=in.(" + ids + ")&status=in.(active,sold)&expires_at=gt." + encode(Instant.now().toString())
                + "&order=created_at.desc";
        if (blockedUserIds != null && !blockedUserIds.isEmpty()) path += "&owner_id=not.in.(" + blockedUserIds.stream().map(ListingService::encode).collect(java.util.stream.Collectors.joining(",")) + ")";
        return mapListingRows(json.readTree(call("GET", path, token, null, null)), token);
    }

    private List<Listing> mapListingRows(JsonNode rows, String token) throws Exception {
        List<Listing> listings = new ArrayList<>();
        Set<String> ownerIds=new LinkedHashSet<>();
        for(JsonNode row:rows)if(!row.path("owner_id").asText().isBlank())ownerIds.add(row.path("owner_id").asText());
        java.util.Map<String,String> sellerNames=new java.util.HashMap<>();
        if(!ownerIds.isEmpty()){
            try {
                String ids=ownerIds.stream().map(ListingService::encode).collect(java.util.stream.Collectors.joining(","));
                JsonNode profiles=json.readTree(call("GET","/rest/v1/profiles?select=id,full_name&id=in.("+ids+")",token,null,null));
                for(JsonNode p:profiles)sellerNames.put(p.path("id").asText(),p.path("full_name").asText());
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw exception;
            } catch (Exception exception) {
                LOGGER.warning("Seller profile lookup failed; marketplace listings will use fallback seller names ("
                        + exception.getClass().getSimpleName() + ").");
            }
        }

        for (JsonNode row : rows) listings.add(parseListingRow(row, sellerNames, baseUrl, "USTP student"));
        return listings;
    }

    static Listing parseListingRow(JsonNode row, java.util.Map<String, String> sellerNames,
                                   String baseUrl, String defaultSeller) {
        String ownerId = row.path("owner_id").asText("");
        String expiresAt = row.path("expires_at").asText("");
        String status = row.path("status").asText("active");
        if ("active".equals(status)) {
            if (expiresAt.isBlank()) {
                throw new IllegalArgumentException("Supabase returned an active listing without expires_at.");
            }
            try {
                if (!Instant.parse(expiresAt).isAfter(Instant.now())) status = "expired";
            } catch (java.time.format.DateTimeParseException exception) {
                throw new IllegalArgumentException("Supabase returned a listing with an invalid expires_at.", exception);
            }
        }
        String imagePath = row.path("image_path").asText("");
        String imageUrl = imagePath.isBlank() ? "" : baseUrl + "/storage/v1/object/public/listing-images/" + encodePath(imagePath);
        return new Listing(row.path("id").asText(), row.path("title").asText(), row.path("category").asText(),
                row.path("size").asText(""), row.path("price").asDouble(), row.path("condition").asText(),
                sellerNames.getOrDefault(ownerId, defaultSeller), row.path("location").asText("USTP campus"),
                row.path("created_at").asText(), row.path("description").asText(), status, imageUrl, ownerId, expiresAt);
    }

    public Set<String> loadFavorites(String userId, String accessToken)throws Exception{
        String path="/rest/v1/favorites?select=listing_id&user_id=eq."+userId;
        JsonNode rows=json.readTree(call("GET",path,accessToken,null,null));
        Set<String> ids=new LinkedHashSet<>();
        for(JsonNode row:rows)ids.add(row.path("listing_id").asText());
        return ids;
    }

    public void toggleFavorite(String userId,String listingId,String accessToken,boolean currentlySaved)throws Exception{
        if(!listingId.matches("\\d+"))throw new IllegalArgumentException("Sample listings cannot be saved. Use live listings after connecting Supabase.");
        String path="/rest/v1/favorites?user_id=eq."+userId+"&listing_id=eq."+listingId;
        if(currentlySaved)call("DELETE",path,accessToken,null,null);
        else call("POST","/rest/v1/favorites",accessToken,"{\"user_id\":\""+userId+"\",\"listing_id\":"+listingId+"}","return=minimal");
    }

    public Profile loadProfile(String userId,String email,String token)throws Exception{
        JsonNode rows=json.readTree(call("GET","/rest/v1/profiles?select=id,full_name&id=eq."+encode(userId),token,null,null));
        JsonNode row=rows.isEmpty()?null:rows.get(0);
        return new Profile(userId,email,row==null?"":row.path("full_name").asText(""),"");
    }

    public void updateProfile(String userId,String fullName,String token)throws Exception{
        ObjectNode body=json.createObjectNode().put("full_name",fullName.trim());
        call("PATCH","/rest/v1/profiles?id=eq."+encode(userId),token,json.writeValueAsString(body),"return=minimal");
    }

    public List<Listing> loadOwnListings(String userId,String token)throws Exception{
        JsonNode rows=json.readTree(call("GET",ownListingsPath(userId),token,null,null));
        List<Listing> out=new ArrayList<>();
        for(JsonNode row:rows)out.add(parseListingRow(row, java.util.Map.of(), baseUrl, "You"));
        return out;
    }

    static String ownListingsPath(String userId) {
        return "/rest/v1/listings?select=id,title,category,size,price,condition,location,description,image_path,created_at,owner_id,status,expires_at"
                + "&owner_id=eq." + encode(userId) + "&order=created_at.desc";
    }

    public static List<Listing> includeOwnActiveListings(List<Listing> marketplaceListings, List<Listing> ownListings,
                                                          String search, String category, Instant now) {
        LinkedHashMap<String, Listing> merged = new LinkedHashMap<>();
        for (Listing listing : marketplaceListings) merged.put(listing.id(), listing);
        String query = search == null ? "" : search.trim().toLowerCase(java.util.Locale.ROOT);
        for (Listing listing : ownListings) {
            if (!"active".equalsIgnoreCase(listing.status())
                    || listing.expiresAt().isBlank()
                    || !Instant.parse(listing.expiresAt()).isAfter(now)
                    || (category != null && !category.isBlank() && !category.equals("All items")
                    && !listing.category().equalsIgnoreCase(category))) {
                continue;
            }
            String searchable = (listing.title() + " " + listing.description() + " "
                    + listing.category() + " " + listing.location()).toLowerCase(java.util.Locale.ROOT);
            if (!query.isEmpty() && !searchable.contains(query)) continue;
            merged.putIfAbsent(listing.id(), listing);
        }
        return merged.values().stream()
                .sorted(Comparator.comparing(Listing::posted).reversed())
                .toList();
    }

    public static List<Listing> filterOwnListings(List<Listing> listings, String selectedStatus) {
        if ("all".equalsIgnoreCase(selectedStatus)) return List.copyOf(listings);
        return listings.stream()
                .filter(item -> item.status().equalsIgnoreCase(selectedStatus))
                .toList();
    }

    public void updateListing(String listingId,String userId,String title,String category,String size,double price,String condition,String location,String description,Path photo,String token)throws Exception{
        ListingValidation.validateFields(title,category,size,price,condition,location,description);
        JsonNode prior=json.readTree(call("GET","/rest/v1/listings?select=image_path&id=eq."+encode(listingId)+"&owner_id=eq."+encode(userId),token,null,null));
        if(prior.isEmpty())throw new IllegalStateException("This listing does not belong to your account.");
        String oldImage=prior.get(0).path("image_path").asText("");
        String newImage=oldImage;
        if(photo!=null){String type=ListingValidation.validatePhoto(photo);String ext=type.equals("image/jpeg")?"jpg":type.substring("image/".length());newImage=userId+"/"+java.util.UUID.randomUUID()+"."+ext;uploadImage(newImage,photo,type,token);}
        ObjectNode body=json.createObjectNode().put("title",title.trim()).put("category",category).put("price",price).put("condition",condition).put("location",location.trim()).put("description",description.trim()).put("image_path",newImage);
        if(size!=null&&!size.isBlank())body.put("size",size.trim());else body.putNull("size");
        try{
            JsonNode updated=json.readTree(call("PATCH","/rest/v1/listings?id=eq."+encode(listingId)+"&owner_id=eq."+encode(userId),token,json.writeValueAsString(body),"return=representation"));
            if(updated.isEmpty())throw new IllegalStateException("This listing could not be updated.");
        }catch(Exception ex){if(photo!=null){try{deleteImage(newImage,token);}catch(Exception cleanup){ex.addSuppressed(cleanup);}}throw ex;}
        if(photo!=null&&!oldImage.isBlank())try{deleteImage(oldImage,token);}catch(Exception ex){throw new IllegalStateException("Listing updated, but the previous photo could not be removed. Ask an administrator to clean up the unused image.",ex);}
    }

    public void deleteListing(String listingId,String userId,String token)throws Exception{
        JsonNode prior=json.readTree(call("GET","/rest/v1/listings?select=image_path&id=eq."+encode(listingId)+"&owner_id=eq."+encode(userId),token,null,null));
        if(prior.isEmpty())throw new IllegalStateException("This listing does not belong to your account.");
        String image=prior.get(0).path("image_path").asText("");
        JsonNode deleted=json.readTree(call("DELETE","/rest/v1/listings?id=eq."+encode(listingId)+"&owner_id=eq."+encode(userId)+"&select=id",token,null,"return=representation"));
        if(deleted.isEmpty())throw new IllegalStateException("This listing could not be deleted.");
        if(!image.isBlank())try{deleteImage(image,token);}catch(Exception ex){throw new IllegalStateException("Listing deleted, but its photo cleanup failed. Ask an administrator to remove the unused image.",ex);}
    }

    public void setListingStatus(String listingId,String userId,String status,String token)throws Exception{
        if(!Set.of("sold","archived").contains(status))throw new IllegalArgumentException("Invalid listing status.");
        ObjectNode body=json.createObjectNode().put("status",status);
        JsonNode rows=json.readTree(call("PATCH","/rest/v1/listings?id=eq."+encode(listingId)+"&owner_id=eq."+encode(userId)+"&status=eq.active",token,json.writeValueAsString(body),"return=representation"));
        if(rows.isEmpty())throw new IllegalStateException("This listing is no longer active or does not belong to your account.");
    }

    public void renewListing(String listingId,String userId,String token)throws Exception{
        ObjectNode body=json.createObjectNode().put("status","active").put("expires_at",Instant.now().plus(Duration.ofDays(30)).toString());
        JsonNode rows=json.readTree(call("PATCH","/rest/v1/listings?id=eq."+encode(listingId)+"&owner_id=eq."+encode(userId)+"&or=(status.eq.expired,status.eq.sold,and(status.eq.active,expires_at.lte."+encode(Instant.now().toString())+"))",token,json.writeValueAsString(body),"return=representation"));
        if(rows.isEmpty())throw new IllegalStateException("Only an expired or sold listing can be renewed.");
    }

    public void relistArchivedListing(String listingId,String userId,String token)throws Exception{
        ObjectNode body=json.createObjectNode().put("status","active").put("expires_at",relistExpiry());
        JsonNode rows=json.readTree(call("PATCH","/rest/v1/listings?id=eq."+encode(listingId)+"&owner_id=eq."+encode(userId)+"&status=eq.archived",token,json.writeValueAsString(body),"return=representation"));
        if(rows.isEmpty())throw new IllegalStateException("Only an archived listing belonging to your account can be relisted.");
    }

    static String relistExpiry(){return Instant.now().plus(Duration.ofDays(30)).toString();}

    static boolean validRelistTransition(String oldStatus,String newStatus,Instant oldExpiry,Instant newExpiry,Instant now){
        return "archived".equals(oldStatus)&&"active".equals(newStatus)&&newExpiry!=null
                &&newExpiry.isAfter(now)&&!newExpiry.isAfter(now.plus(Duration.ofDays(30)))
                &&!newExpiry.equals(oldExpiry);
    }

    public void archiveListing(String listingId,String userId,String token)throws Exception{
        ObjectNode body=json.createObjectNode().put("status","archived");
        JsonNode updated=json.readTree(call("PATCH","/rest/v1/listings?id=eq."+encode(listingId)+"&owner_id=eq."+encode(userId)+"&status=eq.active&select=id",token,json.writeValueAsString(body),"return=representation"));
        if(updated.isEmpty())throw new IllegalStateException("This listing is no longer active or does not belong to your account.");
    }

    public String createListing(String userId,String title,String category,String size,double price,String condition,String location,String description,Path photo,String token)throws Exception{
        ListingValidation.validateFields(title,category,size,price,condition,location,description);
        String type=ListingValidation.validatePhoto(photo);
        String ext=type.equals("image/jpeg")?"jpg":type.substring("image/".length());
        String imagePath=userId+"/"+java.util.UUID.randomUUID()+"."+ext;
        uploadImage(imagePath,photo,type,token);
        String result;
        try{
            ObjectNode row=createListingPayload(json,userId,title,category,size,price,condition,location,description,imagePath,Instant.now());
            result=call("POST","/rest/v1/listings?select=id,owner_id,status,expires_at",token,json.writeValueAsString(row),"return=representation");
        }
        catch(Exception ex){
            try{
                deleteImage(imagePath,token);
            }
            catch(Exception cleanup){
                ex.addSuppressed(cleanup);
            }
            throw ex;
        }
        return createdListingId(json.readTree(result),userId,Instant.now());
    }

    static ObjectNode createListingPayload(ObjectMapper mapper, String userId, String title, String category,
                                           String size, double price, String condition, String location,
                                           String description, String imagePath, Instant createdAt) {
        ObjectNode row = mapper.createObjectNode()
                .put("owner_id", userId)
                .put("title", title.trim())
                .put("category", category)
                .put("price", price)
                .put("condition", condition)
                .put("location", location.trim())
                .put("description", description.trim())
                .put("image_path", imagePath)
                .put("status", "active")
                .put("expires_at", createdAt.plus(Duration.ofDays(30)).minus(Duration.ofMinutes(1)).toString());
        if (size == null || size.isBlank()) row.putNull("size");
        else row.put("size", size.trim());
        return row;
    }

    static String createdListingId(JsonNode rows, String expectedOwnerId, Instant now) {
        if (!rows.isArray() || rows.size() != 1) {
            throw new IllegalStateException("Supabase did not confirm that exactly one listing was created.");
        }
        JsonNode row = rows.get(0);
        String id = row.path("id").asText("");
        if (id.isBlank() || !expectedOwnerId.equals(row.path("owner_id").asText())
                || !"active".equals(row.path("status").asText())) {
            throw new IllegalStateException("Supabase returned an unexpected listing after creation. Check your Account listings before retrying.");
        }
        try {
            Instant expiresAt = Instant.parse(row.path("expires_at").asText());
            if (!expiresAt.isAfter(now) || expiresAt.isAfter(now.plus(Duration.ofDays(30)))) {
                throw new IllegalStateException("Supabase created the listing with an invalid expiry date.");
            }
        } catch (java.time.format.DateTimeParseException exception) {
            throw new IllegalStateException("Supabase created the listing without a valid expiry date.", exception);
        }
        return id;
    }

    public List<AdminAccount> loadAdminAccounts(String token)throws Exception{
        JsonNode auth=json.readTree(call("POST","/rest/v1/rpc/is_admin",token,"{}",null));
        if(!auth.asBoolean())throw new SecurityException("Administrator access required.");
        JsonNode rows=json.readTree(call("POST","/rest/v1/rpc/admin_list_accounts",token,"{}",null));
        List<AdminAccount> out=new ArrayList<>();
        for(JsonNode row:rows)out.add(new AdminAccount(row.path("user_id").asText(),row.path("email").asText(),row.path("full_name").asText(),row.path("created_at").asText()));
        return out;
    }

    public List<Listing> loadAdminListings(String token,java.util.Map<String,String> accountEmails)throws Exception{
        JsonNode rows=json.readTree(call("GET","/rest/v1/listings?select=id,title,category,price,status,created_at,owner_id&order=created_at.desc",token,null,null));
        List<Listing> out=new ArrayList<>();
        for(JsonNode r:rows)out.add(new Listing(r.path("id").asText(),r.path("title").asText(),r.path("category").asText(),"",r.path("price").asDouble(),"",accountEmails.getOrDefault(r.path("owner_id").asText(),"Legacy listing"), "",r.path("created_at").asText(),"",r.path("status").asText(),"",r.path("owner_id").asText("")));
        return out;
    }

    private void uploadImage(String path,Path file,String type,String token)throws Exception{
        HttpResponse<String> res=supabase.upload("/storage/v1/object/listing-images/"+encodePath(path),file,type,token,Duration.ofSeconds(45));
        if(res.statusCode()/100!=2)throw new IllegalStateException("Photo upload failed ("+res.statusCode()+"): "+res.body());
    }

    private void deleteImage(String path,String token)throws Exception{
        ObjectNode body=json.createObjectNode();
        body.putArray("prefixes").add(path);
        call("DELETE","/storage/v1/object/listing-images",token,json.writeValueAsString(body),null);
    }

    private static String encode(String text){
        return URLEncoder.encode(text,StandardCharsets.UTF_8);
    }

    private static String encodePath(String text){
        return java.util.Arrays.stream(text.split("/",-1)).map(ListingService::encode).collect(java.util.stream.Collectors.joining("/"));
    }

    private String call(String method,String path,String token,String body,String preference)throws Exception{
        if(!configured())throw new IllegalStateException("Supabase is not configured.");
        HttpResponse<String> response=supabase.request(method,path,token,body,preference,Duration.ofSeconds(20));
        if(response.statusCode()/100!=2)throw new IllegalStateException("Supabase request failed ("+response.statusCode()+"): "+response.body());
        return response.body();
    }

}
