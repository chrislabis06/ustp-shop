package com.tatakswap.desktop.ui;

import com.tatakswap.desktop.service.AuthService;
import com.tatakswap.desktop.service.MarketplaceListingLoader;
import com.tatakswap.desktop.model.Listing;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.UUID;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.*;

class TatakSwapControllerTest {
    @org.junit.jupiter.api.BeforeAll
    static void startJavaFx() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        Platform.startup(started::countDown);
        assertTrue(started.await(10, TimeUnit.SECONDS));
    }

    @org.junit.jupiter.api.AfterAll
    static void stopJavaFx() {
        Platform.exit();
    }

    @Test void anonymousStartupShowsWelcomeAfterQueuedStartupWork() throws Exception {
        Preferences session = testSession();
        try {
            Parent root = loadApp(new AuthService(session));
            assertWelcome(root, "LOG IN", false);

            runOnFxThread(() -> null);
            assertWelcome(root, "LOG IN", false);

            clickButton(root, "BROWSE MARKETPLACE");
            runOnFxThread(() -> {
                assertTrue(hasStyleClass(root, "marketplace-page"));
                return null;
            });
        } finally {
            session.removeNode();
        }
    }

    @Test void signedInStartupShowsWelcomeAndAuthenticatedNavigation() throws Exception {
        Preferences session = testSession();
        session.put("access_token", "test-access-token");
        session.put("refresh_token", "test-refresh-token");
        session.put("user_id", "test-user");
        session.put("email", "student@example.test");
        session.putLong("expires_at", Long.MAX_VALUE);
        try {
            Parent root = loadApp(new AuthService(session));
            assertWelcome(root, "MARKETPLACE", true);

            runOnFxThread(() -> null);
            assertWelcome(root, "MARKETPLACE", true);
        } finally {
            session.removeNode();
        }
    }

    @Test void successfulPostRefreshesMarketplaceAndShowsTheNewListing() throws Exception {
        Preferences session = testSession();
        CountDownLatch marketplaceLoaded = new CountDownLatch(1);
        Listing created = new Listing("42", "Freshly posted textbook", "Books", "", 180,
                "Good", "USTP student", "Library", "now", "Good used condition",
                "active", "", "owner-1", java.time.Instant.now().plusSeconds(3600).toString());
        MarketplaceListingLoader fakeLoader = new MarketplaceListingLoader() {
            @Override
            public boolean configured() {
                return true;
            }

            @Override
            public List<Listing> loadPublicListings(int offset, int limit, String search, String category,
                                                    Set<String> blockedOwnerIds, String token) {
                marketplaceLoaded.countDown();
                return List.of(created);
            }

            @Override
            public List<Listing> loadOwnListings(String userId, String token) {
                return List.of();
            }

            @Override
            public Set<String> loadFavorites(String userId, String token) {
                return Set.of();
            }
        };
        try {
            LoadedApp app = loadApp(new AuthService(session), () -> true, fakeLoader);
            runOnFxThread(() -> {
                app.controller().showListingPublished();
                return null;
            });

            assertTrue(marketplaceLoaded.await(10, TimeUnit.SECONDS));
            long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);
            boolean listingRendered=false;
            while(!listingRendered&&System.nanoTime()<deadline){
                listingRendered=runOnFxThread(()->hasText(app.root(),"Freshly posted textbook"));
                if(!listingRendered)Thread.sleep(25);
            }
            assertTrue(listingRendered,"The asynchronous listing refresh should render the new listing.");
            runOnFxThread(() -> {
                assertTrue(hasStyleClass(app.root(), "marketplace-page"));
                return null;
            });
        } finally {
            session.removeNode();
        }
    }

    @Test void marketplaceShowsAnErrorWhenTheListingGatewayFails() throws Exception {
        Preferences session = testSession();
        MarketplaceListingLoader failingLoader = new MarketplaceListingLoader() {
            @Override
            public boolean configured() {
                return true;
            }

            @Override
            public List<Listing> loadPublicListings(int offset, int limit, String search, String category,
                                                    Set<String> blockedOwnerIds, String token) {
                throw new IllegalStateException("Marketplace is offline");
            }

            @Override
            public List<Listing> loadOwnListings(String userId, String token) {
                return List.of();
            }

            @Override
            public Set<String> loadFavorites(String userId, String token) {
                return Set.of();
            }
        };
        try {
            LoadedApp app = loadApp(new AuthService(session), () -> true, failingLoader);
            clickButton(app.root(), "BROWSE MARKETPLACE");

            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
            boolean errorRendered = false;
            while (!errorRendered && System.nanoTime() < deadline) {
                errorRendered = runOnFxThread(() -> hasText(app.root(), "Could not load listings: Marketplace is offline"));
                if (!errorRendered) Thread.sleep(25);
            }
            assertTrue(errorRendered, "The marketplace should render the gateway failure.");
        } finally {
            session.removeNode();
        }
    }

    @Test void marketplaceShowsDataReturnedByTheListingGateway() throws Exception {
        Preferences session = testSession();
        Listing gatewayListing = new Listing("81", "Gateway sample listing", "Books", "", 120,
                "Good", "USTP student", "Library", "now", "Gateway-provided details",
                "active", "", "owner-1", java.time.Instant.now().plusSeconds(3600).toString());
        MarketplaceListingLoader fakeLoader = new MarketplaceListingLoader() {
            @Override
            public boolean configured() {
                return true;
            }

            @Override
            public List<Listing> loadPublicListings(int offset, int limit, String search, String category,
                                                    Set<String> blockedOwnerIds, String token) {
                return List.of(gatewayListing);
            }

            @Override
            public List<Listing> loadOwnListings(String userId, String token) {
                return List.of();
            }

            @Override
            public Set<String> loadFavorites(String userId, String token) {
                return Set.of();
            }
        };
        try {
            LoadedApp app = loadApp(new AuthService(session), () -> true, fakeLoader);
            clickButton(app.root(), "BROWSE MARKETPLACE");

            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
            boolean listingRendered = false;
            while (!listingRendered && System.nanoTime() < deadline) {
                listingRendered = runOnFxThread(() -> hasText(app.root(), "Gateway sample listing"));
                if (!listingRendered) Thread.sleep(25);
            }
            assertTrue(listingRendered, "The marketplace should render the listing returned by its gateway.");
        } finally {
            session.removeNode();
        }
    }

    private static Preferences testSession() throws Exception {
        Preferences session = Preferences.userRoot().node(
                "/com/tatakswap/desktop/test/controller-" + UUID.randomUUID());
        session.flush();
        return session;
    }

    private static Parent loadApp(AuthService auth) throws Exception {
        return loadApp(auth, null, null).root();
    }

    private static LoadedApp loadApp(AuthService auth, java.util.function.BooleanSupplier serviceConfigured,
                                     MarketplaceListingLoader listingLoader) throws Exception {
        return runOnFxThread(() -> {
            FXMLLoader loader = new FXMLLoader(TatakSwapControllerTest.class.getResource("/fxml/main.fxml"));
            loader.setControllerFactory(type -> new TatakSwapController(auth, serviceConfigured, listingLoader));
            try {
                Parent root = loader.load();
                return new LoadedApp(root, loader.getController());
            } catch (IOException error) {
                throw new IllegalStateException(error);
            }
        });
    }

    private record LoadedApp(Parent root, TatakSwapController controller) { }

    private static boolean hasStyleClass(Node node, String styleClass) {
        if (node.getStyleClass().contains(styleClass)) return true;
        if (node instanceof ScrollPane scroll && scroll.getContent() != null) {
            return hasStyleClass(scroll.getContent(), styleClass);
        }
        if (node instanceof javafx.scene.Parent parent) {
            return parent.getChildrenUnmodifiable().stream().anyMatch(child -> hasStyleClass(child, styleClass));
        }
        return false;
    }

    private static boolean hasButton(Node node, String text) {
        if (node instanceof Button button && button.getText().equals(text)) return true;
        if (node instanceof ScrollPane scroll && scroll.getContent() != null) {
            return hasButton(scroll.getContent(), text);
        }
        if (node instanceof javafx.scene.Parent parent) {
            return parent.getChildrenUnmodifiable().stream().anyMatch(child -> hasButton(child, text));
        }
        return false;
    }

    private static boolean hasText(Node node, String text) {
        if (node instanceof javafx.scene.control.Labeled labeled && text.equals(labeled.getText())) return true;
        if (node instanceof ScrollPane scroll && scroll.getContent() != null) {
            return hasText(scroll.getContent(), text);
        }
        if (node instanceof javafx.scene.Parent parent) {
            return parent.getChildrenUnmodifiable().stream().anyMatch(child -> hasText(child, text));
        }
        return false;
    }

    private static void clickButton(Node node, String text) throws Exception {
        runOnFxThread(() -> {
            Button button = findButton(node, text);
            assertNotNull(button, "Missing button: " + text);
            button.fire();
            return null;
        });
    }

    private static void assertWelcome(Parent root, String primaryAction, boolean signedIn) throws Exception {
        runOnFxThread(() -> {
            assertTrue(hasStyleClass(root, "landing-page"));
            assertFalse(hasStyleClass(root, "marketplace-page"));
            assertTrue(hasButton(root, primaryAction));
            if (signedIn) {
                assertTrue(hasButton(root, "MY ACCOUNT"));
                assertFalse(hasButton(root, "LOG IN"));
            }
            return null;
        });
    }

    private static Button findButton(Node node, String text) {
        if (node instanceof Button button && button.getText().equals(text)) return button;
        if (node instanceof ScrollPane scroll && scroll.getContent() != null) {
            return findButton(scroll.getContent(), text);
        }
        if (node instanceof javafx.scene.Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                Button match = findButton(child, text);
                if (match != null) return match;
            }
        }
        return null;
    }

    private static <T> T runOnFxThread(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        return task.get(15, TimeUnit.SECONDS);
    }
}
