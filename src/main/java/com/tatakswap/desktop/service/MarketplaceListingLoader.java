package com.tatakswap.desktop.service;

import com.tatakswap.desktop.model.Listing;

import java.util.List;
import java.util.Set;

public interface MarketplaceListingLoader {
    boolean configured();

    List<Listing> loadPublicListings(int offset, int limit, String search, String category,
                                     Set<String> blockedOwnerIds, String token) throws Exception;

    List<Listing> loadOwnListings(String userId, String token) throws Exception;

    Set<String> loadFavorites(String userId, String token) throws Exception;
}
