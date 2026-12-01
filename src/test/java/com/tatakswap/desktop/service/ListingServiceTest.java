package com.tatakswap.desktop.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tatakswap.desktop.model.Listing;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class ListingServiceTest {
    private final ObjectMapper mapper=new ObjectMapper();

    @Test void archivedListingCanBeRelistedWithFreshExpiryWithinThirtyDays(){
        Instant now=Instant.parse("2026-11-25T00:00:00Z");
        assertTrue(ListingService.validRelistTransition("archived","active",now.minus(Duration.ofDays(4)),now.plus(Duration.ofDays(30)),now));
        assertFalse(ListingService.validRelistTransition("archived","active",now,now.plus(Duration.ofDays(31)),now));
        assertFalse(ListingService.validRelistTransition("sold","active",now,now.plus(Duration.ofDays(10)),now));
    }

    @Test void missingSellerProfileUsesFallbackNameWithoutChangingListingVisibility() throws Exception {
        Instant expiresAt=Instant.now().plus(Duration.ofDays(2));
        JsonNode row=mapper.readTree("""
                {
                  "id": 42,
                  "title": "Campus book",
                  "category": "Books",
                  "price": 180,
                  "condition": "Good",
                  "location": "Library",
                  "description": "Good used condition",
                  "created_at": "2026-11-25T00:00:00Z",
                  "owner_id": "owner-without-profile",
                  "status": "active",
                  "expires_at": "%s"
                }
                """.formatted(expiresAt));

        Listing listing=ListingService.parseListingRow(row,Map.of(),
                "https://example.supabase.co","USTP student");

        assertEquals("42",listing.id());
        assertEquals("USTP student",listing.seller());
        assertEquals("active",listing.status());
    }

    @Test void createPayloadMatchesThePublicMarketplaceFieldsAndActiveListingRequirements() throws Exception {
        Instant createdAt=Instant.parse("2026-11-25T00:00:00Z");
        JsonNode payload=ListingService.createListingPayload(mapper,"user-123","  Textbook  ","Books","  ENG  ",
                250,"Good"," Main campus ","  Good condition  ","user-123/photo.png",createdAt);

        JsonNode expected=mapper.readTree("""
                {
                  "owner_id":"user-123",
                  "title":"Textbook",
                  "category":"Books",
                  "price":250.0,
                  "condition":"Good",
                  "location":"Main campus",
                  "description":"Good condition",
                  "image_path":"user-123/photo.png",
                  "status":"active",
                  "expires_at":"2026-12-24T23:59:00Z",
                  "size":"ENG"
                }
                """);
        assertEquals(expected,payload);
        assertFalse(payload.has("created_at"));
        assertFalse(payload.has("seller_id"));
        assertFalse(payload.has("user_id"));
    }

    @Test void listingParserMapsOwnerSellerAndExpirationWithoutDroppingTheRow() throws Exception {
        Instant expiresAt=Instant.now().plus(Duration.ofDays(2));
        JsonNode row=mapper.readTree("""
                {
                  "id": 42,
                  "title": "Campus book",
                  "category": "Books",
                  "size": null,
                  "price": 180,
                  "condition": "Good",
                  "location": "Library",
                  "description": "Good used condition",
                  "image_path": "owner-1/book.png",
                  "created_at": "2026-11-25T00:00:00Z",
                  "owner_id": "owner-1",
                  "seller_id": 17,
                  "status": "active",
                  "expires_at": "%s"
                }
                """.formatted(expiresAt));

        var listing=ListingService.parseListingRow(row,Map.of("owner-1","Seller name"),
                "https://example.supabase.co","USTP student");

        assertEquals("42",listing.id());
        assertEquals("owner-1",listing.ownerId());
        assertEquals("Seller name",listing.seller());
        assertEquals(expiresAt.toString(),listing.expiresAt());
        assertEquals("active",listing.status());
        assertEquals("https://example.supabase.co/storage/v1/object/public/listing-images/owner-1/book.png",
                listing.imageUrl());
    }

    @Test void marketplaceRefreshUsesFirstPageAndExcludesSoldListings() {
        Instant now=Instant.parse("2026-11-25T00:00:00Z");

        String path=ListingService.publicListingsPath(0,18,"","All items",Set.of(),now);

        assertTrue(path.contains("select=id,title,category,size,price,condition,location,description,image_path,created_at,owner_id,status,expires_at"));
        assertTrue(path.contains("&status=eq.active&expires_at=gt."));
        assertFalse(path.contains("sold"));
        assertTrue(path.contains("&offset=0"));
        assertFalse(path.contains("&category="));
        assertFalse(path.contains("&or="));
    }

    @Test void accountQuerySelectsAndFiltersByCanonicalOwnerId() {
        String path=ListingService.ownListingsPath("owner-1");

        assertTrue(path.contains("select=id,title,category,size,price,condition,location,description,image_path,created_at,owner_id,status,expires_at"));
        assertTrue(path.contains("&owner_id=eq.owner-1"));
        assertFalse(path.contains("seller_id"));
    }

    @Test void accountDefaultsToShowingListingsAcrossEveryStatus() {
        List<Listing> listings=List.of(
                listing("active"),
                listing("sold"),
                listing("expired"),
                listing("archived"));

        assertEquals(4,ListingService.filterOwnListings(listings,"all").size());
        assertEquals("active",ListingService.filterOwnListings(listings,"active").getFirst().status());
    }

    @Test void browseIncludesMatchingUnexpiredActiveOwnerListingsWithoutDuplicates() {
        Instant now=Instant.parse("2026-11-26T00:00:00Z");
        Listing publicListing=browseListing("public-1","Campus book","Books","active",
                now.plus(Duration.ofDays(3)),now.minus(Duration.ofHours(2)));
        Listing ownListing=browseListing("own-1","My textbook","Books","active",
                now.plus(Duration.ofDays(3)),now.minus(Duration.ofHours(1)));
        Listing duplicate=browseListing("public-1","Campus book","Books","active",
                now.plus(Duration.ofDays(3)),now.minus(Duration.ofHours(2)));
        Listing expired=browseListing("expired-1","Old book","Books","active",
                now.minus(Duration.ofHours(1)),now.minus(Duration.ofDays(2)));
        Listing sold=browseListing("sold-1","Sold book","Books","sold",
                now.plus(Duration.ofDays(3)),now.minus(Duration.ofDays(1)));
        Listing otherCategory=browseListing("uniform-1","Uniform","Uniforms","active",
                now.plus(Duration.ofDays(3)),now.minus(Duration.ofMinutes(30)));

        List<Listing> result=ListingService.includeOwnActiveListings(List.of(publicListing),
                List.of(ownListing,duplicate,expired,sold,otherCategory),"book","Books",now);

        assertEquals(List.of("own-1","public-1"),result.stream().map(Listing::id).toList());
    }

    @Test void createdListingResponseMustConfirmItsOwnerActiveStatusAndFutureExpiry() throws Exception {
        Instant now=Instant.now();
        JsonNode response=mapper.readTree("""
                [{"id":42,"owner_id":"owner-1","status":"active","expires_at":"%s"}]
                """.formatted(now.plus(Duration.ofDays(2))));

        assertEquals("42",ListingService.createdListingId(response,"owner-1",now));
        assertThrows(IllegalStateException.class,()->ListingService.createdListingId(response,"another-user",now));
    }

    private static Listing listing(String status) {
        return new Listing(status,status,"Books","",10,"Good","You","Campus","now",
                "Description",status,"","owner-1","");
    }

    private static Listing browseListing(String id,String title,String category,String status,
                                         Instant expiry,Instant created) {
        return new Listing(id,title,category,"",10,"Good","You","Campus",created.toString(),
                "Description",status,"","owner-1",expiry.toString());
    }
}
