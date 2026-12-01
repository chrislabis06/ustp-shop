package com.tatakswap.desktop.service;

import com.tatakswap.desktop.model.AdminAccount;
import com.tatakswap.desktop.model.Listing;
import com.tatakswap.desktop.model.Profile;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface ListingGateway extends MarketplaceListingLoader {
    List<Listing> loadSavedListings(String userId, String token, Set<String> blockedUserIds) throws Exception;
    void toggleFavorite(String userId, String listingId, String token, boolean currentlySaved) throws Exception;
    Profile loadProfile(String userId, String email, String token) throws Exception;
    void updateProfile(String userId, String fullName, String token) throws Exception;
    void updateListing(String listingId, String userId, String title, String category, String size,
                       double price, String condition, String location, String description,
                       Path photo, String token) throws Exception;
    void deleteListing(String listingId, String userId, String token) throws Exception;
    void setListingStatus(String listingId, String userId, String status, String token) throws Exception;
    void renewListing(String listingId, String userId, String token) throws Exception;
    void relistArchivedListing(String listingId, String userId, String token) throws Exception;
    void archiveListing(String listingId, String userId, String token) throws Exception;
    String createListing(String userId, String title, String category, String size, double price,
                         String condition, String location, String description, Path photo,
                         String token) throws Exception;
    List<AdminAccount> loadAdminAccounts(String token) throws Exception;
    List<Listing> loadAdminListings(String token, Map<String, String> accountEmails) throws Exception;
}
