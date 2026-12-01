package com.tatakswap.desktop.ui;
import com.tatakswap.desktop.model.AdminAccount;
import com.tatakswap.desktop.model.ChatMessage;
import com.tatakswap.desktop.model.Conversation;
import com.tatakswap.desktop.model.Listing;
import com.tatakswap.desktop.model.Profile;
import com.tatakswap.desktop.model.SupportInquiry;
import com.tatakswap.desktop.model.SafetyReport;
import com.tatakswap.desktop.service.AuthGateway;
import com.tatakswap.desktop.service.AuthService;
import com.tatakswap.desktop.service.ListingService;
import com.tatakswap.desktop.service.ListingGateway;
import com.tatakswap.desktop.service.MarketplaceListingLoader;
import com.tatakswap.desktop.service.MessageService;
import com.tatakswap.desktop.service.MessageGateway;
import com.tatakswap.desktop.service.SupportService;
import com.tatakswap.desktop.service.SupportGateway;
import com.tatakswap.desktop.service.SafetyGateway;
import com.tatakswap.desktop.service.SafetyService;
import com.tatakswap.desktop.service.SupabaseRealtimeClient;
import com.tatakswap.desktop.util.NavigationService;
import com.tatakswap.desktop.util.ImageCache;
import com.tatakswap.desktop.util.ListingValidation;
import com.tatakswap.desktop.util.TaskScope;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.geometry.Rectangle2D;
import javafx.scene.shape.Rectangle;
import javafx.scene.layout.Region;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.binding.Bindings;
import javafx.stage.FileChooser;
import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Locale;
import java.util.prefs.Preferences;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
public class TatakSwapController {
    @FXML private StackPane content;
    @FXML private Label statusLabel;
    private NavigationService navigation;
    private final DialogService dialogs = new DialogService();
    private final ListingGateway service;
    private final MarketplaceListingLoader marketplaceListingLoader;
    private final BooleanSupplier serviceConfigured;
    private final MessageGateway messageService;
    private final SupportGateway supportService;
    private final SafetyGateway safetyService;
    private final AuthGateway auth;
    private final TaskScope screenTasks = new TaskScope();
    private final Preferences messageReadState = Preferences.userNodeForPackage(TatakSwapController.class).node("messages");
    private Runnable afterAuthentication;
    private Runnable afterAuthBack;
    private final Set<String> savedIds = new HashSet<>();
    private final Map<String,Button> saveButtons = new HashMap<>();
    private final Map<String,Node> landingSections = new HashMap<>();
    private List<Listing> liveListings = List.of();
    private boolean loadingListings;
    private Path selectedPhoto;
    private ScheduledExecutorService chatPoller;
    private volatile SupabaseRealtimeClient activeRealtime;
    private final AtomicLong screenGeneration=new AtomicLong();
    private ScrollPane activeScroll;
    private TextField activeSearch;
    private javafx.animation.PauseTransition marketplaceSearchDelay;
    private static final int LISTING_PAGE_SIZE = 18;
    private final List<Listing> samples = List.of(
    new Listing("demo-1","USTP college uniform set","Uniforms","M",850,"Good","Mika Dela Cruz","Main Campus","12 min ago","Complete college uniform set with blouse and skirt. Clean, lightly used, and ready for a new student.","active","",""),
    new Listing("demo-2","PE uniform set","PE gear","L",450,"Good","Jules Manalo","West Campus gate","38 min ago","Pre-loved PE shirt and jogging pants. Comfortable fit with plenty of wear left.","active","",""),
    new Listing("demo-3","Black school shoes","Uniforms","US 9",700,"Good","Anton Reyes","Carmen Campus","1 hr ago","Comfortable black lace-up shoes for daily uniform wear. Size 9, with clean soles.","active","",""),
    new Listing("demo-4","PE rubber shoes","PE gear","US 8",950,"Like new","Sam Uy","Library gate","2 hrs ago","Lightweight training shoes used for one semester. Good for PE class and campus walks.","active","",""),
    new Listing("demo-5","Engineering textbooks bundle","Books","",1200,"Good","Nico Lim","Student center","3 hrs ago","Second-hand math and engineering textbooks with useful notes and highlighted chapters.","active","",""),
    new Listing("demo-6","School supplies bundle","School supplies","",280,"Good","Bea Santos","Main Campus","Yesterday","Notebooks, folders, pens, and a lightly used scientific calculator for the coming semester.","active","",""));
    public TatakSwapController() {
        this(new AuthService(), null, null, new ListingService(), new MessageService(),
                new SupportService(), new SafetyService());
    }

    TatakSwapController(AuthGateway auth) {
        this(auth, null, null);
    }

    TatakSwapController(AuthGateway auth, BooleanSupplier serviceConfigured) {
        this(auth, serviceConfigured, null);
    }

    TatakSwapController(AuthGateway auth, BooleanSupplier serviceConfigured,
                        MarketplaceListingLoader marketplaceListingLoader) {
        this(auth, serviceConfigured, marketplaceListingLoader, new ListingService(),
                new MessageService(), new SupportService(), new SafetyService());
    }

    TatakSwapController(AuthGateway auth, BooleanSupplier serviceConfigured,
                        MarketplaceListingLoader marketplaceListingLoader, ListingGateway service,
                        MessageGateway messageService, SupportGateway supportService,
                        SafetyGateway safetyService) {
        this.auth = auth;
        this.service = service;
        this.serviceConfigured = serviceConfigured == null ? service::configured : serviceConfigured;
        this.marketplaceListingLoader = marketplaceListingLoader == null ? service : marketplaceListingLoader;
        this.messageService = messageService;
        this.supportService = supportService;
        this.safetyService = safetyService;
    }

    @FXML private void initialize() {
        navigation = new NavigationService(content);
        navigation.setBeforeBack(this::cleanupCurrentScreen);
        showWelcome();
        if (!serviceConfigured.getAsBoolean()) setStatus("Preview mode · connect Supabase to load live listings and use student features");
    }

    private String friendlyAuthError(Exception exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) {
            return "Could not connect to Supabase Auth. Check your internet connection and try again.";
        }

        String normalized = message.toLowerCase(Locale.ROOT);
        if (normalized.contains("invalid login credentials")) {
            return "The email/phone or password you entered is incorrect.";
        }
        if (normalized.contains("email not confirmed")) {
            return "Your email is not confirmed yet. Enter the six-digit code we sent, then sign in.";
        }
        if (normalized.contains("unknownhost") || normalized.contains("connectexception")
                || normalized.contains("connection timed out") || normalized.contains("network is unreachable")) {
            return "You appear to be offline. Check your internet connection and try again.";
        }
        return message;
    }

    private void startResendCountdown(Button button, String label) {
        if (button.isDisabled()) {
            return;
        }
        AtomicInteger remaining = new AtomicInteger(40);
        button.setDisable(true);
        button.setText(label + " (40s)");
        javafx.animation.Timeline countdown = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.seconds(1), event -> {
                    int seconds = remaining.decrementAndGet();
                    if (seconds > 0) {
                        button.setText(label + " (" + seconds + "s)");
                    }
                }));
        countdown.setCycleCount(40);
        countdown.setOnFinished(event -> {
            button.setText(label);
            button.setDisable(false);
        });
        countdown.play();
    }

    @FXML private void showWelcome() {
        landingSections.clear();
        VBox landing = new VBox();
        landing.setAlignment(javafx.geometry.Pos.TOP_CENTER);
        landing.getStyleClass().add("landing-page");

        StackPane hero = new StackPane();
        hero.getStyleClass().add("landing-hero");
        hero.minHeightProperty().bind(content.heightProperty());
        var campusImage = getClass().getResource("/images/xtra.png");
        if (campusImage != null) {
            ImageView photo = new ImageView(new Image(campusImage.toExternalForm(), true));
            coverImage(photo,hero);
            photo.setSmooth(true);
            photo.getStyleClass().add("landing-photo");
            hero.getChildren().add(photo);
        }
        Region heroShade = new Region();
        heroShade.getStyleClass().add("landing-shade");
        hero.getChildren().add(heroShade);

        HBox navigation = landingNavigation();
        VBox heroCopy = new VBox(12);
        heroCopy.setAlignment(javafx.geometry.Pos.TOP_CENTER);
        heroCopy.getStyleClass().add("landing-hero-copy");
        Label kicker = new Label("A MARKETPLACE BUILT FOR USTP");
        kicker.getStyleClass().add("hero-kicker");
        Label title = new Label("TATAK.SWAP");
        title.getStyleClass().add("hero-title");
        Button browse = new Button("BROWSE MARKETPLACE");
        browse.getStyleClass().add("hero-browse-button");
        browse.setOnAction(e -> showMarketplace());
        heroCopy.getChildren().addAll(kicker, title, browse);
        VBox heroContent = new VBox(0, navigation, heroCopy);
        heroContent.getStyleClass().add("landing-hero-content");
        StackPane.setAlignment(heroContent, javafx.geometry.Pos.TOP_CENTER);
        hero.getChildren().add(heroContent);
        landing.getChildren().add(hero);

        VBox about = new VBox(18);
        about.getStyleClass().add("landing-about");
        about.setMaxWidth(1213);
        VBox.setMargin(about, new javafx.geometry.Insets(80, 20, 0, 20));
        Label aboutEyebrow = new Label("ABOUT THE PLATFORM");
        aboutEyebrow.getStyleClass().add("section-eyebrow");
        Label aboutTitle = new Label("Built for the USTP Community");
        aboutTitle.getStyleClass().add("landing-section-title");
        Label aboutText = new Label("Tatak.Swap is an exclusive, student-driven digital marketplace built specifically for the USTP community. It provides a safe, reliable, and convenient platform where students can buy, sell, and trade preloved academic essentials right on campus.\n\nWhether you are looking to save money on textbooks, pass down your uniforms to incoming freshmen, or find affordable school supplies from fellow peers, Tatak.Swap connects the campus community for smart and sustainable student trading.");
        aboutText.getStyleClass().add("landing-copy");
        aboutText.setWrapText(true);
        aboutText.setMaxWidth(820);
        aboutText.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        about.getChildren().addAll(aboutEyebrow, aboutTitle, aboutText);
        about.setAlignment(javafx.geometry.Pos.CENTER);
        landingSections.put("about", about);

        VBox services = new VBox(16);
        services.getStyleClass().add("landing-services");
        services.setMaxWidth(1213);
        VBox.setMargin(services, new javafx.geometry.Insets(0, 20, 80, 20));
        Label servicesEyebrow = new Label("WHAT WE OFFER");
        servicesEyebrow.getStyleClass().add("section-eyebrow-gold");
        Label servicesTitle = new Label("Campus Services");
        servicesTitle.getStyleClass().add("landing-services-title");
        Label servicesCopy = new Label("Practical ways for students to trade campus essentials without the hassle.");
        servicesCopy.getStyleClass().add("landing-services-copy");
        servicesCopy.setWrapText(true);
        TilePane serviceCards = new TilePane();
        serviceCards.setAlignment(javafx.geometry.Pos.CENTER);
        serviceCards.setHgap(24);
        serviceCards.setVgap(24);
        serviceCards.setPrefColumns(3);
        serviceCards.setPrefTileWidth(330);
        serviceCards.setPrefTileHeight(268);
        serviceCards.getStyleClass().add("landing-service-grid");
        content.widthProperty().addListener((observable, oldWidth, width) ->
                serviceCards.setPrefColumns(width.doubleValue() < 760 ? 1 : width.doubleValue() < 1100 ? 2 : 3));
        serviceCards.getChildren().addAll(
                landingServiceCard("01", "Affordable Campus Attire", "Easily buy or sell preloved USTP uniforms, PE shirts, and organization shirts. Save money and promote sustainability within the student community."),
                landingServiceCard("02", "Books & Study Materials", "Find semester textbooks, reference books, modules, and review materials from senior students at a fraction of the original price."),
                landingServiceCard("03", "Safe Student-to-Student Trading", "Connect directly with fellow USTP students through a trusted platform designed for convenient on-campus exchanges."));
        Button serviceBrowse = new Button("BROWSE MARKETPLACE");
        serviceBrowse.getStyleClass().add("landing-amber-button");
        serviceBrowse.setOnAction(e -> showMarketplace());
        services.getChildren().addAll(servicesEyebrow, servicesTitle, servicesCopy, serviceCards, serviceBrowse);
        landingSections.put("services", services);

        VBox contact = new VBox(18);
        contact.getStyleClass().add("landing-contact");
        contact.setMaxWidth(1213);
        VBox.setMargin(contact, new javafx.geometry.Insets(0, 20, 80, 20));
        Label contactEyebrow = new Label("GET IN TOUCH");
        contactEyebrow.getStyleClass().add("section-eyebrow");
        Label contactTitle = new Label("Contact Us");
        contactTitle.getStyleClass().add("landing-section-title");
        Label contactCopy = new Label("Got questions, feedback, or need help with a listing? Reach out to our team and let’s keep the USTP community connected.");
        contactCopy.getStyleClass().add("landing-copy");
        contactCopy.setWrapText(true); contactCopy.setMaxWidth(420);
        GridPane contactDetails = new GridPane();
        contactDetails.setHgap(24); contactDetails.setVgap(20);
        contactDetails.add(contactInfo("ADDRESS", "USTP, Cagayan de Oro City"),0,0);
        contactDetails.add(contactInfo("EMAIL", "tatak.swap@gmail.com"),1,0);
        contactDetails.add(contactInfo("INSTAGRAM", "@Tatak.Swap"),0,1);
        VBox contactInfoBlock = new VBox(16, contactEyebrow, contactTitle, contactCopy, contactDetails);
        contactInfoBlock.getStyleClass().add("contact-info");
        VBox contactForm = new VBox(12);
        contactForm.getStyleClass().add("contact-form");
        TextField contactName = field("Name");
        TextField contactEmail = field("Email");
        TextField contactSubject = field("Subject");
        ComboBox<String> contactCategory = new ComboBox<>();
        contactCategory.getItems().addAll("General question", "Listing help", "Safety concern", "Account help", "Other");
        contactCategory.setPromptText("Choose a category");
        contactCategory.setMaxWidth(Double.MAX_VALUE);
        TextArea contactMessage = new TextArea(); contactMessage.setPromptText("Message"); contactMessage.setPrefRowCount(4); contactMessage.getStyleClass().add("field"); contactMessage.setWrapText(true);
        Label contactFeedback = new Label("Messages are saved to the support inbox when the service is connected. Staff can review them in Admin triage."); contactFeedback.getStyleClass().add("contact-feedback"); contactFeedback.setWrapText(true);
        Label nameError = inlineError();
        Label emailError = inlineError();
        Label subjectError = inlineError();
        Label messageError = inlineError();
        Label categoryError = inlineError();
        Button submitContact = new Button("Send to support");
        submitContact.getStyleClass().add("contact-submit");
        submitContact.setOnAction(event -> {
            boolean valid = true;
            valid &= showInlineError(nameError, contactName.getText().trim().length() < 2 || contactName.getText().trim().length() > 120, "Enter your name (2–120 characters).");
            valid &= showInlineError(emailError, !validEmail(contactEmail.getText().trim()), "Enter a valid email address.");
            valid &= showInlineError(categoryError, contactCategory.getValue() == null, "Choose a message category.");
            valid &= showInlineError(subjectError, contactSubject.getText().trim().length() < 2 || contactSubject.getText().trim().length() > 160, "Enter a subject (2–160 characters).");
            valid &= showInlineError(messageError, contactMessage.getText().trim().length() < 10 || contactMessage.getText().trim().length() > 5000, "Enter a message (10–5,000 characters).");
            if (!valid) return;
            if (!service.configured()) {
                contactFeedback.setText("Support submission is unavailable right now. Try again later, or use the external email option below.");
                contactFeedback.getStyleClass().setAll("contact-feedback", "error-text");
                return;
            }
            submitContact.setDisable(true);
            submitContact.setText("Sending…");
            contactFeedback.setText("Sending your message to the support inbox…");
            String name = contactName.getText().trim(), address = contactEmail.getText().trim();
            String category = contactCategory.getValue(), subject = contactSubject.getText().trim(), body = contactMessage.getText().trim();
            new Thread(() -> {
                try {
                    supportService.submit(auth.signedIn() ? auth.userId() : null, name, address, category, subject, body,
                            auth.signedIn() ? auth.sessionToken() : null);
                    Platform.runLater(() -> {
                        submitContact.setDisable(false); submitContact.setText("Send to support");
                        contactFeedback.setText("Your message was received by the support inbox. Staff can triage it in Admin.");
                        contactFeedback.getStyleClass().setAll("contact-feedback", "success-text");
                    });
                } catch (Exception error) {
                    Platform.runLater(() -> {
                        submitContact.setDisable(false); submitContact.setText("Retry sending to support");
                        contactFeedback.setText("We could not save your message. Check your connection and try again.");
                        contactFeedback.getStyleClass().setAll("contact-feedback", "error-text");
                    });
                }
            }, "supabase-contact-submit").start();
        });
        Button externalEmail = secondary("Open external email app instead");
        externalEmail.setMaxWidth(Double.MAX_VALUE);
        externalEmail.setOnAction(event -> {
            try {
                String subject = mailEncode(contactSubject.getText().trim());
                String body = mailEncode("From: " + contactName.getText().trim() + " (" + contactEmail.getText().trim() + ")\n\n" + contactMessage.getText().trim());
                java.awt.Desktop.getDesktop().mail(java.net.URI.create("mailto:tatak.swap@gmail.com?subject=" + subject + "&body=" + body));
                contactFeedback.setText("Your external email app opened. Tatak.Swap cannot confirm whether that email was sent.");
                contactFeedback.getStyleClass().setAll("contact-feedback");
            } catch (Exception error) {
                contactFeedback.setText("Could not open your email app. Email tatak.swap@gmail.com directly.");
                contactFeedback.getStyleClass().setAll("contact-feedback", "error-text");
            }
        });
        contactForm.getChildren().addAll(fieldBlock("NAME", contactName), nameError,
                fieldBlock("EMAIL", contactEmail), emailError,
                fieldBlock("CATEGORY", contactCategory), categoryError,
                fieldBlock("SUBJECT", contactSubject), subjectError,
                fieldBlock("MESSAGE", contactMessage), messageError, submitContact, externalEmail, contactFeedback);
        GridPane contactColumns = new GridPane();
        contactColumns.setHgap(32);
        contactColumns.setVgap(24);
        contactColumns.getColumnConstraints().setAll(
                new ColumnConstraints(0, 0, Double.MAX_VALUE, Priority.ALWAYS, javafx.geometry.HPos.LEFT, true),
                new ColumnConstraints(0, 0, Double.MAX_VALUE, Priority.ALWAYS, javafx.geometry.HPos.LEFT, true));
        contactColumns.getColumnConstraints().forEach(column -> column.setPercentWidth(50));
        contactColumns.add(contactInfoBlock, 0, 0);
        contactColumns.add(contactForm, 1, 0);
        GridPane.setHgrow(contactInfoBlock, Priority.ALWAYS);
        GridPane.setHgrow(contactForm, Priority.ALWAYS);
        contactColumns.getStyleClass().add("contact-columns");
        content.widthProperty().addListener((observable, oldWidth, width) -> {
            boolean compact = width.doubleValue() < 960;
            GridPane.setConstraints(contactInfoBlock, 0, 0);
            GridPane.setConstraints(contactForm, compact ? 0 : 1, compact ? 1 : 0);
            contactColumns.getColumnConstraints().setAll(compact
                    ? List.of(new ColumnConstraints(100, 0, Double.MAX_VALUE, Priority.ALWAYS, javafx.geometry.HPos.LEFT, true))
                    : List.of(
                            new ColumnConstraints(50, 0, Double.MAX_VALUE, Priority.ALWAYS, javafx.geometry.HPos.LEFT, true),
                            new ColumnConstraints(50, 0, Double.MAX_VALUE, Priority.ALWAYS, javafx.geometry.HPos.LEFT, true)));
            contactColumns.getColumnConstraints().forEach(column -> column.setPercentWidth(compact ? 100 : 50));
        });
        contact.getChildren().add(contactColumns);

        Node footer = createFooter(() -> showWelcome());
        landing.getChildren().addAll(about, services, contact, footer);
        landingSections.put("contact", contact);
        show(landing);
    }

    private HBox landingNavigation() {
        HBox nav = new HBox(28); nav.setAlignment(javafx.geometry.Pos.CENTER_LEFT); nav.getStyleClass().add("landing-nav");
        ImageView mark = new ImageView(new Image(getClass().getResource("/images/ts-monogram.png").toExternalForm())); mark.setFitHeight(29); mark.setPreserveRatio(true);
        Button home = landingNavButton("HOME"); home.setOnAction(e -> { if (activeScroll != null) activeScroll.setVvalue(0); });
        Button about = landingNavButton("ABOUT"); Button services = landingNavButton("SERVICES"); Button contact = landingNavButton("CONTACT");
        about.setOnAction(e -> scrollToSection("about")); services.setOnAction(e -> scrollToSection("services")); contact.setOnAction(e -> scrollToSection("contact"));
        Region fill = new Region(); HBox.setHgrow(fill, Priority.ALWAYS);
        Button menu = menuButton();
        nav.getChildren().addAll(mark, fill, home, about, services, contact);
        if (auth.signedIn()) {
            Button marketplace = landingNavButton("MARKETPLACE");
            marketplace.setOnAction(e -> showMarketplace());
            Button account = landingNavButton("MY ACCOUNT");
            account.setOnAction(e -> showAccount());
            nav.getChildren().addAll(marketplace, account);
            configureResponsiveMenu(nav, menu, List.of(home, about, services, contact, marketplace, account));
        } else {
            Button login = landingNavButton("LOG IN");
            login.getStyleClass().add("landing-login");
            login.setOnAction(e -> showAuth());
            nav.getChildren().add(login);
            configureResponsiveMenu(nav, menu, List.of(home, about, services, contact, login));
        }
        nav.getChildren().add(menu);
        return nav;
    }

    private Button landingNavButton(String label) { Button button = new Button(label); button.getStyleClass().add("landing-nav-button"); return button; }

    private VBox landingServiceCard(String number, String titleText, String copyText){
        VBox card=new VBox(12);
        card.setAlignment(javafx.geometry.Pos.CENTER);
        card.getStyleClass().add("landing-service-card");
        Label numeral=new Label(number);
        numeral.getStyleClass().add("landing-service-number");
        Label title=new Label(titleText);
        title.getStyleClass().add("landing-service-title");
        title.setAlignment(javafx.geometry.Pos.CENTER);
        title.setWrapText(true);
        Label copy=new Label(copyText);
        copy.getStyleClass().add("landing-service-copy");
        copy.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        copy.setWrapText(true);
        card.getChildren().addAll(numeral,title,copy);
        return card;
    }

    private Label inlineError() {
        Label error = new Label();
        error.getStyleClass().add("inline-error");
        error.setManaged(false);
        error.setVisible(false);
        return error;
    }

    private boolean showInlineError(Label label, boolean invalid, String message) {
        label.setText(invalid ? message : "");
        label.setVisible(invalid);
        label.setManaged(invalid);
        return !invalid;
    }

    private void setPasswordHint(Label hint, boolean satisfied) {
        hint.getStyleClass().remove("met");
        if (satisfied) hint.getStyleClass().add("met");
    }

    private void fadeSwap(Node node, Runnable update) {
        javafx.animation.FadeTransition fadeOut = new javafx.animation.FadeTransition(javafx.util.Duration.millis(90), node);
        fadeOut.setToValue(0);
        fadeOut.setOnFinished(event -> {
            update.run();
            javafx.animation.FadeTransition fadeIn = new javafx.animation.FadeTransition(javafx.util.Duration.millis(150), node);
            fadeIn.setToValue(1);
            fadeIn.play();
        });
        fadeOut.play();
    }

    private VBox contactInfo(String label,String value){
        Label key=new Label(label); key.getStyleClass().add("contact-info-label");
        Node valueNode;
        if (label.equals("EMAIL") || label.equals("INSTAGRAM")) {
            Hyperlink link = new Hyperlink(value);
            link.getStyleClass().add("contact-info-value");
            String uri = label.equals("EMAIL") ? "mailto:" + value : "https://instagram.com/" + value.replace("@", "");
            link.setOnAction(event -> {
                try { java.awt.Desktop.getDesktop().browse(java.net.URI.create(uri)); }
                catch (Exception exception) { showError("Could not open link", exception.getMessage()); }
            });
            valueNode = link;
        } else {
            Label text = new Label(value);
            text.getStyleClass().add("contact-info-value");
            text.setWrapText(true);
            valueNode = text;
        }
        VBox item=new VBox(4,key,valueNode);
        item.setMaxWidth(Double.MAX_VALUE);
        return item;
    }

    private Node createFooter(Runnable returnAction) {
        StackPane footer = new StackPane();
        footer.getStyleClass().add("landing-footer");
        ImageView background = new ImageView();
        coverImage(background, footer);
        background.getStyleClass().add("footer-photo");
        var footerImage = getClass().getResource("/images/CONTACT.jpg");
        if (footerImage != null) background.setImage(new Image(footerImage.toExternalForm(), true));
        Region shade = new Region(); shade.getStyleClass().add("footer-shade");

        GridPane columns = new GridPane();
        columns.getStyleClass().add("footer-content");
        columns.setMaxWidth(1368);
        for (int index = 0; index < 3; index++) {
            ColumnConstraints constraint = new ColumnConstraints();
            constraint.setPercentWidth(index == 0 ? 40 : 30);
            constraint.setHgrow(Priority.ALWAYS);
            columns.getColumnConstraints().add(constraint);
        }
        ImageView logo = new ImageView(new Image(getClass().getResource("/images/ts-monogram.png").toExternalForm()));
        logo.setFitHeight(28); logo.setPreserveRatio(true);
        Label brandName = new Label("Tatak.Swap"); brandName.getStyleClass().add("footer-brand-name");
        HBox brandRow = new HBox(12, logo, brandName); brandRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        Label tagline = new Label("An exclusive marketplace built for the USTP community, making it easier to trade useful things on campus.");
        tagline.setWrapText(true); tagline.getStyleClass().add("footer-secondary"); tagline.setMaxWidth(360);
        VBox brand = new VBox(16, brandRow, tagline); brand.getStyleClass().add("footer-column");

        VBox links = new VBox(12); links.getStyleClass().add("footer-column");
        Label linksTitle = new Label("LINKS"); linksTitle.getStyleClass().add("footer-heading");
        links.getChildren().addAll(linksTitle, footerLink("About Us", .31, returnAction), footerLink("Services", .53, returnAction), footerLink("Contact Us", .77, returnAction), footerLink("Browse Marketplace", -1, returnAction), footerLink("Terms of Service", -2, returnAction), footerLink("Privacy Policy", -3, returnAction));

        VBox contact = new VBox(12); contact.getStyleClass().add("footer-column");
        Label contactTitle = new Label("GET IN TOUCH"); contactTitle.getStyleClass().add("footer-heading");
        Label address = new Label("USTP, Cagayan de Oro City"); address.getStyleClass().add("footer-secondary");
        Hyperlink email = new Hyperlink("tatak.swap@gmail.com"); email.getStyleClass().add("footer-contact-link");
        email.setOnAction(event -> openExternal("mailto:tatak.swap@gmail.com"));
        Hyperlink instagram = new Hyperlink("@Tatak.Swap"); instagram.getStyleClass().add("footer-contact-link");
        instagram.setOnAction(event -> openExternal("https://www.instagram.com/tatak.swap"));
        contact.getChildren().addAll(contactTitle, address, email, instagram);
        columns.add(brand, 0, 0); columns.add(links, 1, 0); columns.add(contact, 2, 0);

        Runnable responsiveFooter = () -> {
            boolean compact = content.getWidth() < 760;
            columns.getColumnConstraints().clear();
            for (int index = 0; index < (compact ? 1 : 3); index++) {
                ColumnConstraints constraint = new ColumnConstraints();
                constraint.setPercentWidth(compact ? 100 : index == 0 ? 40 : 30);
                constraint.setHgrow(Priority.ALWAYS); columns.getColumnConstraints().add(constraint);
            }
            GridPane.setConstraints(brand, 0, 0);
            GridPane.setConstraints(links, compact ? 0 : 1, compact ? 1 : 0);
            GridPane.setConstraints(contact, compact ? 0 : 2, compact ? 2 : 0);
            if (compact) {
                brand.setAlignment(javafx.geometry.Pos.CENTER); brandRow.setAlignment(javafx.geometry.Pos.CENTER);
                tagline.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
                links.setAlignment(javafx.geometry.Pos.CENTER); contact.setAlignment(javafx.geometry.Pos.CENTER);
            } else {
                brand.setAlignment(javafx.geometry.Pos.TOP_LEFT); brandRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                tagline.setTextAlignment(javafx.scene.text.TextAlignment.LEFT);
                links.setAlignment(javafx.geometry.Pos.TOP_LEFT); contact.setAlignment(javafx.geometry.Pos.TOP_LEFT);
            }
        };
        content.widthProperty().addListener((observable, oldWidth, width) -> responsiveFooter.run()); responsiveFooter.run();
        VBox layout = new VBox(56, columns);
        layout.getStyleClass().add("footer-layout");
        footer.getChildren().addAll(background, shade, layout);
        return footer;
    }

    private void openExternal(String address) {
        try { java.awt.Desktop.getDesktop().browse(java.net.URI.create(address)); }
        catch (Exception exception) { showError("Could not open link", exception.getMessage()); }
    }

    private Button footerLink(String label,double target,Runnable returnAction){
        Button link=new Button(label); link.getStyleClass().add("footer-link");
        link.setOnAction(e->{
            if(target == -2) showLegalDocument("Terms of Service", null, returnAction);
            else if(target == -3) showLegalDocument("Privacy Policy", null, returnAction);
            else if(target < 0) showMarketplace();
            else scrollToSection(target < .4 ? "about" : target < .65 ? "services" : "contact");
        });
        return link;
    }

    @FXML private void showMarketplace() {
        VBox page=new VBox();
        page.getStyleClass().add("marketplace-page");

        FlowPane hero=new FlowPane(40,24); hero.setAlignment(javafx.geometry.Pos.CENTER_LEFT); hero.setPrefWrapLength(1200);
        hero.getStyleClass().add("marketplace-hero");
        hero.setAlignment(javafx.geometry.Pos.CENTER);
        VBox heroCopy=new VBox(10);
        Label kicker=new Label("THE CAMPUS MARKETPLACE");
        kicker.getStyleClass().add("marketplace-kicker");
        Label title=new Label();
        title.setGraphicTextGap(0);
        title.setText("Good finds.");
        title.getStyleClass().add("marketplace-title");
        Label accent=new Label("Good people.");
        accent.getStyleClass().addAll("marketplace-title","marketplace-accent");
        Label subtitle=new Label("A better way to buy, sell, and share useful things with the USTP community.");
        subtitle.getStyleClass().add("body-copy");
        subtitle.setMaxWidth(520);
        subtitle.setWrapText(true);
        heroCopy.getChildren().addAll(kicker,title,accent,subtitle);

        VBox feature=new VBox(18);
        feature.getStyleClass().add("marketplace-feature");
        Label featureCircle=new Label("✦"); featureCircle.getStyleClass().add("feature-spark");
        feature.getChildren().add(featureCircle);
        Label featureTitle=new Label("Your next favorite thing\nis already on campus.");
        featureTitle.getStyleClass().add("marketplace-feature-title");
        featureTitle.setWrapText(true);
        Label featureCopy=new Label("Browse student listings, verified by the community.");
        featureCopy.getStyleClass().add("marketplace-feature-copy");
        feature.getChildren().addAll(featureTitle,featureCopy);
        hero.getChildren().addAll(heroCopy,feature);
        page.getChildren().add(hero);

        saveButtons.clear();
        Runnable loadSavedItems=()->{
            if(!auth.signedIn()||!serviceConfigured.getAsBoolean())return;
            try{
                Set<String> result=marketplaceListingLoader.loadFavorites(auth.userId(),auth.sessionToken());
                Platform.runLater(()->{
                    savedIds.clear();
                    savedIds.addAll(result);
                    saveButtons.forEach((id,button)->button.setText(savedIds.contains(id)?"♥  Saved":"♡  Save item"));
                });
            }

            catch(Exception ex){
                if(!Thread.currentThread().isInterrupted())
                    Platform.runLater(()->setStatus("Could not load saved items: "+ex.getMessage()));
            }
        };
        TextField search = new TextField();
        search.setPromptText("Search items, category, location…");
        search.getStyleClass().addAll("field","marketplace-search");
        Label searchIcon=new Label("⌕"); searchIcon.getStyleClass().add("search-icon");
        HBox searchBox=new HBox(8,searchIcon,search); searchBox.getStyleClass().add("search-box"); HBox.setHgrow(search,Priority.ALWAYS);
        ComboBox<String> category = new ComboBox<>();
        category.getItems().addAll("All items","Uniforms","PE gear","School supplies","Books");
        category.setValue("All items");
        FlowPane grid = new FlowPane(24,24);
        grid.getStyleClass().add("marketplace-listings");
        grid.setPrefWrapLength(1180);
        grid.setMinWidth(0);
        String[] listingLoadError = {null};
        Runnable sizeGrid = () -> {
            double width = Math.min(1200, Math.max(0, content.getWidth() - 64));
            grid.setPrefWidth(width);
            grid.setPrefWrapLength(width);
        };
        content.widthProperty().addListener((observable, oldWidth, width) -> sizeGrid.run());
        Button clearFilters=secondary("Clear filters"); clearFilters.setOnAction(e->{search.clear();category.setValue("All items");});
        Label resultCount = new Label(); resultCount.getStyleClass().add("result-count");
        List<Listing> currentResults = new java.util.ArrayList<>();
        AtomicInteger pageRequest = new AtomicInteger();
        int[] publicRowsLoaded = {0};
        boolean[] hasMore = {false};
        Button loadMore = primary("Load more listings");
        Runnable render = () -> {
            grid.getChildren().clear();
            String q=search.getText().trim().toLowerCase(Locale.ROOT);
            List<Listing> visible = serviceConfigured.getAsBoolean() ? currentResults : availableListings().stream()
                    .filter(item -> category.getValue().equals("All items") || item.category().equals(category.getValue()))
                    .filter(item -> q.isEmpty() || (item.title()+item.category()+item.location()+item.description()).toLowerCase(Locale.ROOT).contains(q)).toList();
            for (Listing item : visible) grid.getChildren().add(card(item));
            resultCount.setText(visible.size()+(hasMore[0]?"+":"")+" items");
            loadMore.setVisible(serviceConfigured.getAsBoolean() && hasMore[0] && !loadingListings);
            loadMore.setManaged(serviceConfigured.getAsBoolean() && hasMore[0] && !loadingListings);
            sizeGrid.run();
            if(grid.getChildren().isEmpty()) {
                if(loadingListings){for(int i=0;i<3;i++)grid.getChildren().add(loadingCard());}
                else if(listingLoadError[0]!=null)grid.getChildren().add(text("Could not load listings: "+listingLoadError[0]));
                else { VBox empty=new VBox(12,text("No listings match those filters. Try a different search or category."),clearFilters); empty.setAlignment(javafx.geometry.Pos.CENTER); empty.getStyleClass().add("empty-state"); grid.getChildren().add(empty); }
            }
        };
        java.util.function.Consumer<Boolean> loadNextPage = append -> {
            if (!serviceConfigured.getAsBoolean()) return;
            int request = pageRequest.incrementAndGet();
            screenTasks.cancel("supabase-listings-page");
            if(!append)listingLoadError[0]=null;
            loadingListings = true; render.run();
            int offset = append ? publicRowsLoaded[0] : 0;
            String query = search.getText().trim(), selectedCategory = category.getValue();
            screenTasks.submit("supabase-listings-page", () -> {
                try {
                    Set<String> blocked = auth.signedIn() ? safetyService.blockedUserIds(auth.userId(), auth.sessionToken()) : Set.of();
                    List<Listing> rows = marketplaceListingLoader.loadPublicListings(offset, LISTING_PAGE_SIZE, query, selectedCategory, blocked, auth.signedIn() ? auth.sessionToken() : null);
                    List<Listing> renderedRows = rows;
                    String ownListingsWarning = "";
                    if (!append && auth.signedIn()) {
                        try {
                            List<Listing> own = marketplaceListingLoader.loadOwnListings(auth.userId(), auth.sessionToken());
                            renderedRows = ListingService.includeOwnActiveListings(rows, own, query, selectedCategory, java.time.Instant.now());
                        } catch (Exception error) {
                            ownListingsWarning = " Your own listings could not be checked: " + error.getMessage();
                        }
                    }
                    if (Thread.currentThread().isInterrupted()) return;
                    List<Listing> results = renderedRows;
                    String warning = ownListingsWarning;
                    Platform.runLater(() -> {
                        if (pageRequest.get() != request) return;
                        if (!append) {
                            currentResults.clear();
                            publicRowsLoaded[0] = 0;
                        }
                        if (append) {
                            Set<String> existingIds = currentResults.stream().map(Listing::id)
                                    .collect(java.util.stream.Collectors.toSet());
                            results.stream().filter(listing -> existingIds.add(listing.id()))
                                    .forEach(currentResults::add);
                        } else {
                            currentResults.addAll(results);
                        }
                        publicRowsLoaded[0] += rows.size();
                        hasMore[0] = rows.size() == LISTING_PAGE_SIZE; loadingListings = false; render.run();
                        if (!warning.isEmpty()) setStatus("Loaded marketplace listings." + warning);
                    });
                } catch (Exception error) {
                    if (!Thread.currentThread().isInterrupted()) Platform.runLater(() -> {
                        if (pageRequest.get() != request) return;
                        loadingListings = false;
                        if(!append)listingLoadError[0]=error.getMessage();
                        render.run();
                        if(append) showError("Could not load more listings",error.getMessage());
                    });
                }
            });
        };
        loadMore.setOnAction(e -> loadNextPage.accept(true));
        Runnable scheduleSearch = () -> {
            if (marketplaceSearchDelay != null) marketplaceSearchDelay.stop();
            marketplaceSearchDelay = new javafx.animation.PauseTransition(javafx.util.Duration.millis(300));
            marketplaceSearchDelay.setOnFinished(event -> loadNextPage.accept(false));
            marketplaceSearchDelay.playFromStart();
        };
        search.textProperty().addListener((o,a,b)-> { if (serviceConfigured.getAsBoolean()) scheduleSearch.run(); else render.run(); });
        category.valueProperty().addListener((o,a,b)-> { if (serviceConfigured.getAsBoolean()) loadNextPage.accept(false); else render.run(); });
        HBox categoryChips = new HBox(8); categoryChips.getStyleClass().add("category-chips");
        for (String choice : List.of("All items","Uniforms","PE gear","School supplies","Books")) { Button chip = new Button(choice); chip.getStyleClass().add("category-button"); if(choice.equals("All items"))chip.getStyleClass().add("active"); chip.setOnAction(e -> category.setValue(choice)); categoryChips.getChildren().add(chip); }
        category.valueProperty().addListener((o,oldValue,newValue)->categoryChips.getChildren().forEach(node->{if(node instanceof Button chip){chip.getStyleClass().remove("active");if(chip.getText().equals(newValue))chip.getStyleClass().add("active");}}));
        FlowPane filters = new FlowPane(16,12); filters.setAlignment(javafx.geometry.Pos.CENTER_LEFT); filters.setPrefWrapLength(1100); filters.getChildren().addAll(searchBox,categoryChips,resultCount);
        filters.getStyleClass().add("marketplace-filterbar");
        Button reload=secondary("Refresh listings");
        reload.setOnAction(e->loadNextPage.accept(false));
        VBox gridSection=new VBox(8);
        gridSection.getStyleClass().add("marketplace-grid-section");
        HBox gridHeader=new HBox();
        gridHeader.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        VBox gridHeading=new VBox(2);
        Label fresh=new Label("Fresh on campus");
        fresh.getStyleClass().add("marketplace-kicker");
        Label explore=new Label("Explore listings");
        explore.getStyleClass().add("card-title");
        explore.getStyleClass().add("marketplace-section-title");
        gridHeading.getChildren().addAll(fresh,explore);
        Region gridSpacer=new Region();
        HBox.setHgrow(gridSpacer,Priority.ALWAYS);
        gridHeader.getChildren().addAll(gridHeading,gridSpacer,reload);
        VBox listingResults = new VBox(16, grid, loadMore); listingResults.setAlignment(javafx.geometry.Pos.CENTER);
        gridSection.getChildren().addAll(gridHeader,listingResults);
        VBox how = new VBox(24); how.setAlignment(javafx.geometry.Pos.CENTER); how.getStyleClass().add("marketplace-how");
        Label howTitle = new Label("How Tatak.Swap works"); howTitle.getStyleClass().add("landing-section-title");
        Label howCopy = new Label("A simple way to find useful things and keep them in the community."); howCopy.getStyleClass().add("landing-copy"); howCopy.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        Label howEyebrow = new Label("SIMPLE BY DESIGN"); howEyebrow.getStyleClass().add("marketplace-how-eyebrow");
        FlowPane steps = new FlowPane(32,24); steps.setPrefWrapLength(1100); steps.getChildren().addAll(marketplaceStep("01", "Find your thing", "Search through useful finds from people around campus."), marketplaceStep("02", "Meet locally", "Message the seller and arrange a convenient campus pickup."), marketplaceStep("03", "Pass it on", "Have something useful? List it in less than a minute."));
        how.getChildren().addAll(howEyebrow, howTitle, howCopy, steps);
        page.getChildren().addAll(filters,gridSection,how,createFooter(() -> showMarketplace()));
        render.run();
        showSticky(page,marketplaceNavigation());
        activeSearch=search;
        if (serviceConfigured.getAsBoolean()) loadNextPage.accept(false);
        screenTasks.submit("supabase-favorites",loadSavedItems);
    }

    private HBox marketplaceNavigation() {
        HBox nav = new HBox(30); nav.setAlignment(javafx.geometry.Pos.CENTER_LEFT); nav.getStyleClass().add("marketplace-nav");
        ImageView logo = new ImageView(new Image(getClass().getResource("/images/ts-monogram.png").toExternalForm())); logo.setFitHeight(22); logo.setPreserveRatio(true);
        Label brand = new Label("Tatak.Swap"); brand.getStyleClass().add("marketplace-brand");
        Button browse = new Button("Browse"); browse.getStyleClass().addAll("marketplace-link", "active");
        Button messages = new Button("Messages"); messages.getStyleClass().add("marketplace-link"); messages.setOnAction(e->showMessages());
        Button account = new Button("My account"); account.getStyleClass().add("marketplace-link"); account.setOnAction(e -> showAccount());
        Region fill = new Region(); HBox.setHgrow(fill, Priority.ALWAYS);
        Button sell = new Button("Sell an item  ↗"); sell.getStyleClass().add("sell-button"); sell.setOnAction(e -> showNewListing());
        Button menu = menuButton();
        nav.getChildren().addAll(logo,brand,fill,browse,messages,account,sell,menu);
        configureResponsiveMenu(nav, menu, List.of(browse, messages, account, sell));
        return nav;
    }

    private VBox marketplaceStep(String number, String title, String copy) {
        VBox step = new VBox(12); step.setAlignment(javafx.geometry.Pos.TOP_LEFT); step.getStyleClass().add("marketplace-step");
        Label n = new Label(number); n.getStyleClass().add("step-number"); Label t = new Label(title); t.getStyleClass().add("step-title"); Label c = new Label(copy); c.getStyleClass().add("step-copy"); c.setWrapText(true); step.getChildren().addAll(n,t,c); return step;
    }

    private VBox loadingCard(){
        VBox card=new VBox(10); card.getStyleClass().addAll("listing-card","skeleton-card");
        Region photo=new Region(); photo.getStyleClass().add("skeleton-photo");
        Region lineOne=new Region(); lineOne.getStyleClass().add("skeleton-line");
        Region lineTwo=new Region(); lineTwo.getStyleClass().addAll("skeleton-line","short");
        card.getChildren().addAll(photo,lineOne,lineTwo); return card;
    }

    private Node card(Listing item) {
        VBox box=new VBox(10);
        box.getStyleClass().add("listing-card");
        StackPane photo=new StackPane();
        photo.getStyleClass().add("listing-photo-large");
        if(!item.imageUrl().isBlank()){
            ImageView thumbnail=new ImageView();
            coverImage(thumbnail,photo);
            photo.getChildren().add(thumbnail);
            Label loadingPhoto=new Label("Loading photo…");
            loadingPhoto.getStyleClass().add("photo-status");
            photo.getChildren().add(loadingPhoto);
            ImageCache.loadThumbnail(item.imageUrl(),520,360,thumbnail::setImage,
                    error->{
                        photo.getChildren().remove(thumbnail);
                        loadingPhoto.setText("Photo unavailable");
                        loadingPhoto.setTooltip(new javafx.scene.control.Tooltip(error.getMessage()));
                    });
            thumbnail.imageProperty().addListener((observable, oldImage, image)->{
                if(image!=null)photo.getChildren().remove(loadingPhoto);
            });
        }
        else {
            Label placeholderIcon = text("◇");
            placeholderIcon.getStyleClass().add("listing-placeholder-icon");
            VBox placeholder = new VBox(6, placeholderIcon, text("Campus find"));
            placeholder.setAlignment(javafx.geometry.Pos.CENTER);
            placeholder.getStyleClass().add("listing-placeholder");
            photo.getChildren().add(placeholder);
        }
        Label cat=new Label(item.category().toUpperCase(Locale.ROOT));
        cat.getStyleClass().add("listing-category");
        StackPane.setAlignment(cat,javafx.geometry.Pos.BOTTOM_LEFT);
        StackPane.setMargin(cat,new javafx.geometry.Insets(0,0,12,12));
        photo.getChildren().add(cat);
        if (item.status().equalsIgnoreCase("sold")) {
            Label soldBadge = new Label("SOLD"); soldBadge.getStyleClass().add("listing-sold-badge");
            StackPane.setAlignment(soldBadge, javafx.geometry.Pos.TOP_LEFT);
            StackPane.setMargin(soldBadge, new javafx.geometry.Insets(12, 0, 0, 12));
            photo.getChildren().add(soldBadge);
        }
        Label title=new Label(item.title());
        title.getStyleClass().add("card-title"); 
        title.setWrapText(true);
        title.setMaxWidth(Double.MAX_VALUE);
        title.setTextOverrun(OverrunStyle.ELLIPSIS);
        title.setMinHeight(40);
        title.setPrefHeight(40);
        title.setMaxHeight(40);
        Label price=new Label(String.format(Locale.forLanguageTag("en-PH"),"₱%,.0f",item.price()));
        price.getStyleClass().add("price");
        price.setWrapText(false);
        price.setTextOverrun(OverrunStyle.ELLIPSIS);
        price.setMaxWidth(Double.MAX_VALUE);
        price.setMinHeight(24);
        price.setPrefHeight(24);
        price.setMaxHeight(24);
        Label details=new Label(item.seller()+"  ·  "+item.location());
        details.getStyleClass().add("muted");
        details.setWrapText(false);
        details.setTextOverrun(OverrunStyle.ELLIPSIS);
        details.setMaxWidth(Double.MAX_VALUE);
        details.setMinHeight(18);
        details.setPrefHeight(18);
        details.setMaxHeight(18);
        Button view=secondary("View details");
        view.setOnAction(e->showDetail(item));
        Button save=new Button(savedIds.contains(item.id())?"♥":"♡");
        save.setAccessibleText(savedIds.contains(item.id()) ? "Remove from saved items" : "Save listing");
        save.getStyleClass().add("listing-save");
        if(savedIds.contains(item.id())) save.getStyleClass().add("saved");
        StackPane.setAlignment(save,javafx.geometry.Pos.TOP_RIGHT);
        StackPane.setMargin(save,new javafx.geometry.Insets(12,12,0,0));
        photo.getChildren().add(save);
        saveButtons.put(item.id(),save);
        save.setOnAction(e->{
            if(!auth.signedIn()){
                showAuth();
                return;
            }

            boolean wasSaved=savedIds.contains(item.id());
            new Thread(()->{
                try{
                    service.toggleFavorite(auth.userId(),item.id(),auth.sessionToken(),wasSaved);
                    Platform.runLater(()->{
                        if(wasSaved)savedIds.remove(item.id());
                        else savedIds.add(item.id());
                        setStatus(wasSaved?"Removed from saved items":"Added to saved items");
                        save.setText(wasSaved?"♡":"♥");
                        save.getStyleClass().removeAll("saved");
                        if(!wasSaved) save.getStyleClass().add("saved");
                    });
                }

                catch(Exception ex){
                    Platform.runLater(()-> showError("Could not save item",ex.getMessage()));
                }

            },"supabase-favorite-toggle").start();
        });
        Region cardSpacer = new Region(); VBox.setVgrow(cardSpacer, Priority.ALWAYS);
        view.setMaxWidth(Double.MAX_VALUE);
        box.getChildren().addAll(photo,title,price,details,cardSpacer,view);
        return box;
    }

    private void showDetail(Listing item) {
        VBox page=page(item.category(),item.title(),item.description());
        page.getStyleClass().add("detail-page");
        StackPane photo=new StackPane();
        photo.getStyleClass().add("detail-photo");
        if(!item.imageUrl().isBlank()){
            ImageView image=new ImageView();
            coverImage(image,photo);
            photo.getChildren().add(image);
            ImageCache.load(item.imageUrl(),image::setImage,
                    error->photo.getChildren().add(text("Image unavailable")));
        }else{
            Label placeholder=new Label("Campus find");
            placeholder.getStyleClass().add("detail-photo-placeholder");
            photo.getChildren().add(placeholder);
        }

        VBox details=new VBox(18);
        details.getStyleClass().add("detail-info");
        Label p=new Label(String.format(Locale.forLanguageTag("en-PH"),"₱%,.0f",item.price()));
        p.getStyleClass().add("price");
        details.getChildren().addAll(p,
                detailFact("Condition",item.condition()),
                detailFact("Size",item.size().isBlank()?"Not specified":item.size()),
                detailFact("Pickup",item.location()),
                detailFact("Listed by",item.seller()),
                detailFact("Status",item.status().toUpperCase(Locale.ROOT)));
        boolean owner=auth.signedIn()&&!item.ownerId().isBlank()&&item.ownerId().equals(auth.userId());
        Button[] blockAction = {null};
        if(owner){
            Button manage=secondary("Manage listing");
            manage.setOnAction(e->showAccount());
            details.getChildren().add(manage);
            Button edit = secondary("Edit listing"); edit.setOnAction(e -> showListingForm(item)); details.getChildren().add(edit);
            Button delete = secondary("Delete listing"); delete.setOnAction(e -> deleteListing(item)); details.getChildren().add(delete);
            if(item.status().equals("active")){
                Button sold = secondary("Mark as sold"); sold.setOnAction(e -> changeListingStatus(item, "sold"));
                Button archive=secondary("Archive listing"); archive.setOnAction(e->changeListingStatus(item, "archived"));
                details.getChildren().addAll(sold, archive);
            } else if(item.status().equals("expired") || item.status().equals("sold")) {
                Button renew = secondary(item.status().equals("sold") ? "Relist for 30 days" : "Renew for 30 days");
                renew.setOnAction(e -> renewListing(item)); details.getChildren().add(renew);
            } else details.getChildren().add(text("This listing is archived."));
            if (!item.expiresAt().isBlank()) details.getChildren().add(text("Expires: " + item.expiresAt()));
        }else if(item.status().equals("active")){
            Button contact=primary("Message seller");
            contact.setOnAction(e->{
                if(!auth.signedIn()){
                    showAuth();
                    return;
                }

                new Thread(()->{
                    try{
                        if (safetyService.isBlockedEither(auth.userId(), item.ownerId(), auth.sessionToken()))
                            throw new IllegalStateException("Messaging is unavailable because you or the seller has blocked the other account.");
                        String id=messageService.startConversation(item.id(),auth.userId(),auth.sessionToken());
                        Platform.runLater(()->showChat(id,item.id(),item.seller(),item.title(),item.ownerId(),false));
                    }

                    catch(Exception ex){
                        Platform.runLater(()-> showError("Could not start conversation",ex.getMessage()));
                    }

                },"supabase-conversation").start();
            });
            details.getChildren().add(contact);
        } else if (item.status().equals("sold")) {
            Label sold = text("SOLD · This item is no longer available."); sold.getStyleClass().add("listing-sold-badge"); details.getChildren().add(sold);
        }
        if (!owner && !item.ownerId().isBlank()) {
            Button reportListing = secondary("Report listing"); reportListing.setOnAction(e -> promptReport("listing", item.id()));
            Button reportSeller = secondary("Report seller"); reportSeller.setOnAction(e -> promptReport("user", item.ownerId()));
            Button blockSeller = secondary("Check seller block status");
            details.getChildren().addAll(reportListing, reportSeller, blockSeller);
            blockAction[0] = blockSeller;
        }
        Button back=secondary("Back to marketplace");
        back.setOnAction(e->showMarketplace());
        details.getChildren().add(back);
        FlowPane layout=new FlowPane(36,24,photo,details);
        layout.getStyleClass().add("detail-layout");
        layout.setAlignment(javafx.geometry.Pos.CENTER);
        layout.setPrefWrapLength(1100);
        page.getChildren().add(layout);
        show(page);
        if (blockAction[0] != null) configureBlockButton(blockAction[0], item.ownerId());
    }

    private void archiveListing(Listing item){
        if(!dialogs.confirm("Archive this listing?"))return;
        new Thread(()->{
            try{
                service.archiveListing(item.id(),auth.userId(),auth.sessionToken());
                Platform.runLater(()->{
                    setStatus("Listing archived");
                    showAccount();
                });
            }catch(Exception exception){
                Platform.runLater(()-> showError("Could not archive listing",exception.getMessage()));
            }
        },"supabase-archive").start();
    }

    private void changeListingStatus(Listing item, String status) {
        String action = status.equals("sold") ? "Mark this item as sold?" : "Archive this listing?";
        if (!dialogs.confirm(action)) return;
        new Thread(() -> {
            try { service.setListingStatus(item.id(), auth.userId(), status, auth.sessionToken()); Platform.runLater(() -> { setStatus(status.equals("sold") ? "Listing marked sold" : "Listing archived"); showAccount(); }); }
            catch (Exception error) { Platform.runLater(() -> showError("Could not update listing", error.getMessage())); }
        }, "supabase-listing-status").start();
    }

    private void renewListing(Listing item) {
        new Thread(() -> {
            try { service.renewListing(item.id(), auth.userId(), auth.sessionToken()); Platform.runLater(() -> { setStatus("Listing renewed for 30 days"); showAccount(); }); }
            catch (Exception error) { Platform.runLater(() -> showError("Could not renew listing", error.getMessage())); }
        }, "supabase-listing-renew").start();
    }

    private void deleteListing(Listing item) {
        if (!dialogs.confirm("Permanently delete “" + item.title() + "”? Associated conversations and favorites will also be removed.")) return;
        new Thread(() -> {
            try { service.deleteListing(item.id(), auth.userId(), auth.sessionToken()); Platform.runLater(() -> { setStatus("Listing deleted"); showAccount(); }); }
            catch (Exception error) { Platform.runLater(() -> showError("Listing deletion needs attention", error.getMessage())); }
        }, "supabase-listing-delete").start();
    }

    private void promptReport(String targetType, String targetId) {
        promptReport(targetType,targetId,targetType);
    }

    private void promptReport(String targetType, String targetId, String displayTarget) {
        if (!auth.signedIn()) { showAuth(); return; }
        var selected = dialogs.choose("Report " + displayTarget, "Choose a reason", "Reason:",
                "scam/spam", List.of("scam/spam", "prohibited item", "harassment", "misleading listing", "other"));
        if (selected.isEmpty()) return;
        String details = dialogs.requestText("Report details", "Add optional context (up to 2,000 characters)").orElse("");
        if (details.length() > 2000) { dialogs.warning("Report too long", "Keep report details under 2,000 characters."); return; }
        new Thread(() -> {
            try { safetyService.report(auth.userId(), targetType, targetId, selected.get(), details, auth.sessionToken()); Platform.runLater(() -> dialogs.information("Report received", "Thank you. An administrator can review this report.")); }
            catch (Exception error) { Platform.runLater(() -> showError("Could not submit report", error.getMessage())); }
        }, "supabase-report-submit").start();
    }

    private void configureBlockButton(Button button, String otherUserId) {
        configureBlockButton(button,otherUserId,false);
    }

    private void configureBlockButton(Button button, String otherUserId, boolean currentUserIsSeller) {
        String participant=MessagePresentation.participantNoun(currentUserIsSeller);
        if (!auth.signedIn()) { button.setText("Sign in to "+MessagePresentation.blockButtonLabel(currentUserIsSeller)); button.setOnAction(event -> showAuth()); return; }
        button.setDisable(true); button.setText("Checking block status…");
        screenTasks.submit("supabase-block-status", () -> {
            try {
                Set<String> ownBlocks = safetyService.blockedByCurrentUser(auth.userId(), auth.sessionToken());
                boolean either = safetyService.isBlockedEither(auth.userId(), otherUserId, auth.sessionToken());
                Platform.runLater(() -> {
                    button.setDisable(false);
                    if (ownBlocks.contains(otherUserId)) {
                        button.setText(MessagePresentation.unblockButtonLabel(currentUserIsSeller));
                        button.setOnAction(event -> setBlockedUser(button, otherUserId, false,currentUserIsSeller));
                    } else if (either) {
                        button.setText(MessagePresentation.blockedByOtherLabel(currentUserIsSeller));
                        button.setDisable(true);
                    } else {
                        button.setText(MessagePresentation.blockButtonLabel(currentUserIsSeller));
                        button.setOnAction(event -> setBlockedUser(button, otherUserId, true,currentUserIsSeller));
                    }
                });
            } catch (Exception error) { Platform.runLater(() -> { button.setText("Block status unavailable"); button.setDisable(true); }); }
        });
    }

    private void setBlockedUser(Button button, String otherUserId, boolean block) {
        setBlockedUser(button,otherUserId,block,false);
    }

    private void setBlockedUser(Button button, String otherUserId, boolean block, boolean currentUserIsSeller) {
        if (block) {
            if (!dialogs.confirm("Block "+MessagePresentation.participantNoun(currentUserIsSeller),
                    MessagePresentation.blockConfirmation(currentUserIsSeller))) return;
        }
        button.setDisable(true);
        new Thread(() -> {
            try { safetyService.setBlocked(auth.userId(), otherUserId, block, auth.sessionToken()); Platform.runLater(() -> { setStatus(block ? "User blocked" : "User unblocked"); showMarketplace(); }); }
            catch (Exception error) { Platform.runLater(() -> { button.setDisable(false); showError("Could not update block", error.getMessage()); }); }
        }, "supabase-user-block").start();
    }

    private VBox detailFact(String label,String value){
        VBox fact=new VBox(4);
        Label name=new Label(label);
        name.getStyleClass().add("detail-fact-label");
        Label content=text(value);
        content.getStyleClass().add("detail-fact-value");
        fact.getChildren().addAll(name,content);
        return fact;
    }

    @FXML private void showAuth() {
        showAuth(false);
    }

    private void showAuth(boolean createAccount) {
        StackPane page=new StackPane();
        page.getStyleClass().add("auth-page");
        AtomicReference<Node> legalReturnNode = new AtomicReference<>(page);
        TextField fullName=field("Full name"),email=field("Email address"),loginEmail=field("Email address or phone number"),signupEmail=field("Email address"),recoveryEmail=field("Email address"),code=field("6-digit email / SMS verification code");
        code.setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("\\d{0,6}") ? change : null));
        /*
        PasswordField password=new PasswordField();
        /*
        PasswordField passwordPlaceholder=new PasswordField();
        */
        PasswordField password=new PasswordField();
        /*
        PasswordField password=new PasswordField();
        /*
        PasswordField password=new PasswordField();
        PasswordField password=new PasswordField();
        password.setPromptText("Password (8+, uppercase, lowercase, number)");
        */
        password.getStyleClass().add("field");
        password.setPromptText("Password (8+, uppercase, lowercase, number)");
        PasswordField loginPassword=new PasswordField(); loginPassword.setPromptText("Password"); loginPassword.getStyleClass().add("field");
        PasswordField confirmPassword=new PasswordField();
        confirmPassword.setPromptText("Confirm password");
        confirmPassword.getStyleClass().add("field");
        PasswordField newPassword=new PasswordField();
        newPassword.setPromptText("New password (8+, uppercase, lowercase, number)");
        newPassword.getStyleClass().add("field");
        PasswordField confirmNewPassword=new PasswordField();
        confirmNewPassword.setPromptText("Confirm new password");
        confirmNewPassword.getStyleClass().add("field");
        CheckBox terms=new CheckBox("I agree to the");
        Hyperlink termsLink = new Hyperlink("Terms of Service");
        Hyperlink privacyLink = new Hyperlink("Privacy Policy");
        Label agreementAnd = new Label("and");
        HBox termsAgreement = new HBox(5, terms, termsLink, agreementAnd, privacyLink, new Label("."));
        termsAgreement.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        termsLink.getStyleClass().add("legal-link");
        privacyLink.getStyleClass().add("legal-link");
        termsLink.setOnAction(event -> showLegalDocument("Terms of Service", legalReturnNode.get(), null));
        privacyLink.setOnAction(event -> showLegalDocument("Privacy Policy", legalReturnNode.get(), null));
        if (!auth.configured()) System.err.println("Authentication is unavailable: configure Supabase project URL and publishable key.");
        Label note=new Label(auth.configured()?"Email confirmation and recovery follow your Supabase Auth email templates.":"");
        note.setWrapText(true);
        Button login=primary("Sign in");
        Label loginError = new Label();
        loginError.getStyleClass().add("auth-error");
        loginError.setManaged(false);
        loginError.setVisible(false);
        login.setOnAction(e->{
            String em=loginEmail.getText().trim(),pw=loginPassword.getText();
            if((!validEmail(em)&&!validPhone(em))||pw.isBlank()){
                dialogs.warning("Check your details","Enter a valid email or international phone number and password.");
                return;
            }

            if (!auth.configured()) { loginError.setText("Sign in is unavailable right now. Please try again later."); loginError.setManaged(true); loginError.setVisible(true); return; }
            runAuth(()->auth.signIn(em,pw),login,loginError,"Signing in…");
        });
        Button signup=primary("Create account");
        Label signupError = new Label();
        signupError.getStyleClass().add("auth-error");
        signupError.setManaged(false);
        signupError.setVisible(false);
        signup.setOnAction(e->{
            String name=fullName.getText().trim(),em=email.getText().trim(),pw=password.getText(),confirm=confirmPassword.getText();
            boolean hasLetters=name.codePoints().anyMatch(Character::isLetter);
            if(name.length()<2||name.length()>80||!hasLetters||!validEmail(em)||!strongPassword(pw)||!pw.equals(confirm)||!terms.isSelected()){
                dialogs.warning("Check your details","Enter a 2–80 character name, valid email, strong matching passwords, and accept the Terms of Service and Privacy Policy.");
                return;
            }

            runAuth(()->auth.signUp(em,pw,name),signup,signupError,"Creating account…");
        });
        Button recovery=secondary("Forgot password?");
        Button recoverySend=primary("Send recovery email");
        Button verify=secondary("Verify signup code");
        verify.setOnAction(e->{
            String em=email.getText().trim(),otp=code.getText().trim();
            if(!validEmail(em)||!otp.matches("\\d{6}")){
                dialogs.warning("Verification details","Enter your email and the code from the confirmation email.");
                return;
            }

            runAuth(()->auth.verifyEmailOtp(em,otp,"signup"));
        });
        Button resend=secondary("Resend signup code");
        resend.setOnAction(e->{
            String em=email.getText().trim();
            if(!validEmail(em)){
                dialogs.warning("Email required","Enter your account email first.");
                return;
            }

            runAuthStay(()->auth.resendOtp(em,"signup"));
            startResendCountdown(resend,"Resend signup code");
        });
        Button resendRecovery=secondary("Resend recovery code");
        resendRecovery.setOnAction(e->{String em=email.getText().trim();if(!validEmail(em)){
            dialogs.warning("Email required","Enter your account email first.");return;}runAuthStay(()->auth.resendOtp(em,"recovery"));startResendCountdown(resendRecovery,"Resend recovery code");});
        Button verifyRecovery=secondary("Verify recovery code and set new password");
        verifyRecovery.setOnAction(e->{
            String em=email.getText().trim(),otp=code.getText().trim(),pw=newPassword.getText();
            if(!validEmail(em)||!otp.matches("\\d{6}")||!strongPassword(pw)||!pw.equals(confirmNewPassword.getText())){
                dialogs.warning("Recovery details","Enter the email, recovery code, and matching strong new passwords.");
                return;
            }

            new Thread(()->{
                try{
                    auth.verifyEmailOtp(em,otp,"recovery");
                    auth.setPassword(pw);
                    Platform.runLater(()->{
                        dialogs.information("Password updated","Your password has been changed. Sign in with the new password.");
                        auth.signOut();
                        showAuth();
                    });
                }

                catch(Exception ex){
                    Platform.runLater(()-> showError("Recovery failed",ex.getMessage()));
                }

            },"supabase-recovery").start();
        });
        TextField phone=field("Phone number in international format (optional)");
        Button sendSms=secondary("Send sign-in code");
        sendSms.setOnAction(e->{
            String value=phone.getText().trim();
            if(!value.matches("^\\+[1-9][0-9]{7,14}$")){
                dialogs.warning("Phone format","Enter the number in international format, for example +639XXXXXXXXX.");
                return;
            }

            runAuthStay(()->auth.signInWithPhoneOtp(value));
        });
        Button verifySms=secondary("Verify SMS code");
        verifySms.setOnAction(e->{
            String value=phone.getText().trim(),otp=code.getText().trim();
            if(!value.startsWith("+")||otp.isBlank()){
                dialogs.warning("Verification details","Enter the phone number and SMS code.");
                return;
            }

            runAuth(()->auth.verifyPhoneOtp(value,otp));
        });
        Button verifyPhoneRecovery=secondary("Verify SMS recovery code and set new password");
        verifyPhoneRecovery.setOnAction(e->{String value=phone.getText().trim(),otp=code.getText().trim(),pw=newPassword.getText(),confirm=confirmNewPassword.getText();if(!validPhone(value)||otp.isBlank()||!strongPassword(pw)||!pw.equals(confirm)){
            dialogs.warning("Recovery details","Enter the phone number, SMS code, and matching strong passwords.");return;}new Thread(()->{try{auth.verifyPhoneOtp(value,otp);auth.setPassword(pw);Platform.runLater(()->{auth.signOut();
            dialogs.information("Password updated","Your password has been changed. Sign in with the new password.");showAuth();});}catch(Exception ex){Platform.runLater(()-> showError("Recovery failed",ex.getMessage()));}},"supabase-phone-recovery").start();});
        VBox authForm=new VBox(12);
        authForm.getStyleClass().add("auth-form");
        Label formHeading=new Label("Welcome Back!"); formHeading.getStyleClass().add("auth-form-heading");
        Label formCopy=new Label("Sign in to pick up where campus life left off."); formCopy.getStyleClass().add("auth-form-copy"); formCopy.setWrapText(true);
        HBox modeNav=new HBox(8); modeNav.getStyleClass().add("auth-mode-nav");
        Button signInTab=secondary("Sign in"), signUpTab=secondary("Create account");
        signInTab.getStyleClass().add("auth-tab"); signUpTab.getStyleClass().add("auth-tab"); signInTab.getStyleClass().add("active");
        modeNav.getChildren().addAll(signInTab,signUpTab);
        HBox forgotRow=new HBox(); Region forgotSpacer=new Region(); HBox.setHgrow(forgotSpacer,Priority.ALWAYS); forgotRow.getChildren().addAll(forgotSpacer,recovery);
        VBox loginPanel=new VBox(12,fieldBlock("Email or phone",loginEmail),fieldBlock("Password",passwordEntry(loginPassword)),forgotRow,loginError,login);
        Label lengthHint=new Label("8+ characters");
        Label caseHint=new Label("Upper & lowercase");
        Label numberHint=new Label("A number");
        List.of(lengthHint,caseHint,numberHint).forEach(hint->hint.getStyleClass().add("password-hint"));
        HBox passwordHints=new HBox(10,lengthHint,caseHint,numberHint);
        passwordHints.getStyleClass().add("password-hints");
        password.textProperty().addListener((observable, oldValue, value) -> {
            setPasswordHint(lengthHint, value.length() >= 8);
            setPasswordHint(caseHint, value.matches(".*[A-Z].*") && value.matches(".*[a-z].*"));
            setPasswordHint(numberHint, value.matches(".*[0-9].*"));
        });
        VBox signupPanel=new VBox(12,fieldBlock("Full name",fullName),fieldBlock("Email address",signupEmail),fieldBlock("Password",passwordEntry(password)),passwordHints,fieldBlock("Confirm password",passwordEntry(confirmPassword)),termsAgreement,signupError,signup);
        VBox recoveryPanel=new VBox(12,new Label("Enter the email linked to your account."),fieldBlock("Email",recoveryEmail),recoverySend);
        VBox verifyPanel=new VBox(12,new Label("Enter the six-digit code from your email."),fieldBlock("Verification code",code),resend,verify);
        VBox resetPanel=new VBox(12,new Label("Enter your recovery code and choose a new password."),fieldBlock("Recovery code",code),resendRecovery,fieldBlock("New password",passwordEntry(newPassword)),fieldBlock("Confirm new password",passwordEntry(confirmNewPassword)),verifyRecovery);
        for (VBox panel : List.of(loginPanel,signupPanel,recoveryPanel,verifyPanel,resetPanel)) panel.getStyleClass().add("auth-panel");
        Runnable showLogin=()->{formHeading.setText("Welcome Back!");formCopy.setText("Sign in to pick up where campus life left off.");authForm.getChildren().setAll(formHeading,formCopy,modeNav,loginPanel,note);};
        Runnable showSignup=()->{formHeading.setText("Create your account");formCopy.setText("Create an account with any valid email address.");authForm.getChildren().setAll(formHeading,formCopy,modeNav,signupPanel,note);};
        signInTab.setOnAction(e->{signInTab.getStyleClass().remove("inactive");signInTab.getStyleClass().add("active");signUpTab.getStyleClass().remove("active");signUpTab.getStyleClass().add("inactive");fadeSwap(authForm,showLogin);});
        signUpTab.setOnAction(e->{signUpTab.getStyleClass().remove("inactive");signUpTab.getStyleClass().add("active");signInTab.getStyleClass().remove("active");signInTab.getStyleClass().add("inactive");fadeSwap(authForm,showSignup);});
        recovery.setOnAction(e->{recoveryEmail.setText(loginEmail.getText().trim());formHeading.setText("Reset your password");formCopy.setText("Enter the email linked to your account.");authForm.getChildren().setAll(formHeading,formCopy,recoveryPanel,note);});
        recoverySend.setOnAction(e->{if(!validEmail(recoveryEmail.getText().trim())){
            dialogs.warning("Email required","Enter a valid account email.");return;}String recoveryAddress=recoveryEmail.getText().trim();email.setText(recoveryAddress);runAuthStay(()->auth.resendOtp(recoveryAddress,"recovery"),()->{formHeading.setText("Reset your password");formCopy.setText("Check your inbox for a recovery code.");authForm.getChildren().setAll(formHeading,formCopy,resetPanel,note);startResendCountdown(resendRecovery,"Resend recovery code");});});
        signup.setOnAction(e->{String name=fullName.getText().trim(),em=signupEmail.getText().trim(),pw=password.getText();if(name.length()<2||name.length()>80||!validEmail(em)||!strongPassword(pw)||!pw.equals(confirmPassword.getText())||!terms.isSelected()){
            dialogs.warning("Check your details","Enter a full name, valid email, matching strong passwords, and accept the terms.");return;}email.setText(em);runAuthStay(()->auth.signUp(em,pw,name),()->{formHeading.setText("Verify your email");formCopy.setText("Enter the six-digit confirmation code we sent.");authForm.getChildren().setAll(formHeading,formCopy,verifyPanel,note);startResendCountdown(resend,"Resend signup code");});});
        Button backHome=landingNavButton("← Back to home"); backHome.getStyleClass().add("auth-back-link"); backHome.setOnAction(e->{
            Runnable returnScreen=afterAuthBack;
            afterAuthBack=null;
            afterAuthentication=null;
            if(returnScreen==null)showWelcome();else returnScreen.run();
        });
        if(createAccount){
            signInTab.getStyleClass().remove("active");
            signInTab.getStyleClass().add("inactive");
            signUpTab.getStyleClass().remove("inactive");
            signUpTab.getStyleClass().add("active");
            showSignup.run();
        }else showLogin.run();
        StackPane authIntro=new StackPane();
        authIntro.getStyleClass().add("auth-intro");
        var authImage=getClass().getResource("/images/xtra.png");
        if(authImage!=null){
            ImageView photo=new ImageView(new Image(authImage.toExternalForm()));
            coverImage(photo,authIntro);
            photo.getStyleClass().add("auth-intro-photo");
            authIntro.getChildren().add(photo);
        }
        Region introShade=new Region();
        introShade.getStyleClass().add("auth-intro-shade");
        Label introTitle=new Label("Your campus,\nyour community.");
        introTitle.getStyleClass().add("auth-intro-title");
        Label introCopy=new Label("Trade useful finds with fellow USTP students.");
        introCopy.getStyleClass().add("auth-intro-copy");
        VBox introTop = new VBox(20, backHome, introTitle, introCopy);
        introTop.getStyleClass().add("auth-intro-top");
        authIntro.getChildren().addAll(introShade,introTop);
        StackPane.setAlignment(introTop,javafx.geometry.Pos.TOP_LEFT);
        StackPane.setMargin(introTop,new javafx.geometry.Insets(28));
        GridPane authLayout=new GridPane();
        authLayout.setAlignment(javafx.geometry.Pos.CENTER);
        authLayout.getColumnConstraints().setAll(new ColumnConstraints(0, 0, Double.MAX_VALUE,
                Priority.ALWAYS, javafx.geometry.HPos.LEFT, true),
                new ColumnConstraints(0, 0, Double.MAX_VALUE, Priority.ALWAYS, javafx.geometry.HPos.LEFT, true));
        authLayout.getColumnConstraints().get(0).setPercentWidth(44);
        authLayout.getColumnConstraints().get(1).setPercentWidth(56);

        authLayout.add(authIntro, 0, 0);
        authLayout.add(authForm, 1, 0);
        GridPane.setHgrow(authIntro, Priority.ALWAYS);
        GridPane.setHgrow(authForm, Priority.ALWAYS);
        authLayout.getStyleClass().add("auth-layout");
        authLayout.setPrefSize(1000, 720);
        authLayout.setMinSize(1000, 720);
        authLayout.setMaxSize(1000, 720);
        javafx.scene.transform.Scale authScale = new javafx.scene.transform.Scale(1, 1, 500, 360);
        authScale.xProperty().bind(Bindings.min(1.0, Bindings.min(content.widthProperty().divide(1000), content.heightProperty().divide(720))));
        authScale.yProperty().bind(authScale.xProperty());
        authLayout.getTransforms().add(authScale);
        page.getChildren().add(authLayout);
        if(auth.signedIn()){
            Button out=secondary("Sign out · "+auth.email());
            out.setOnAction(e->{
                auth.signOut();
                savedIds.clear();
                setStatus("Signed out");
                showAuth();
            });
            authForm.getChildren().add(out);
        }

        legalReturnNode.set(page);
        show(page);
    }

    private void showLegalDocument(String title, Node returnNode, Runnable returnAction) {
        VBox document = new VBox(20);
        document.setMaxWidth(900);
        document.getStyleClass().add("legal-document");
        Label heading = new Label(title);
        heading.getStyleClass().add("legal-title");
        document.getChildren().add(heading);
        if (title.equals("Terms of Service")) {
            addLegalSection(document, "1. About the service", "Tatak.Swap is an online marketplace for users to discover and exchange second-hand goods. Registration is open to anyone with a valid email address; an email address does not verify student status or affiliation with USTP. The service operator is [OPERATOR LEGAL NAME], contactable at [OPERATOR CONTACT EMAIL].");
            addLegalSection(document, "2. Accounts", "Provide accurate information, keep your credentials private, and use only an account you are authorized to control. You are responsible for activity through your account and should report suspected unauthorized access. Contact [OPERATOR CONTACT EMAIL] for account support.");
            addLegalSection(document, "3. Listings and conduct", "List only items you own or are authorized to sell. Keep descriptions, condition, prices, photos, and pickup details accurate and lawful. Do not post stolen, counterfeit, illegal, dangerous, misleading, harassing, discriminatory, or fraudulent content; spam; impersonate others; or bypass platform security. The operator may remove content or restrict accounts for safety, legal compliance, or violations of these terms.");
            addLegalSection(document, "4. Transactions", "Buyers and sellers are responsible for checking items, agreeing on prices and pickup arrangements, and completing transactions safely. Tatak.Swap does not take possession of goods, process payment, guarantee listings, or act as a transaction party. Arrange exchanges in an appropriate public place and share only information needed for the exchange.");
            addLegalSection(document, "5. Visibility and messaging", "Profiles may display your chosen name and other profile details. Listings and listing photos are visible to other users and may be publicly accessible, including without signing in. Messages are visible to the conversation participants and authorized operators when needed for safety, support, or legal obligations. Do not include sensitive personal information in public listings.");
            addLegalSection(document, "6. Availability and contact", "The service is provided as available. User statements and listings are not endorsements by Tatak.Swap or USTP. Rights that cannot legally be waived remain unaffected. Questions, reports, and requests may be sent to [OPERATOR CONTACT EMAIL]. Effective date: [EFFECTIVE DATE].");
        } else {
            addLegalSection(document, "1. Responsible operator", "[OPERATOR LEGAL NAME] operates Tatak.Swap. The Data Protection Officer or privacy contact can be reached at [DATA PROTECTION CONTACT EMAIL]. This notice describes processing under the Philippine Data Privacy Act of 2012 (Republic Act No. 10173) and its implementing rules.");
            addLegalSection(document, "2. Information and purposes", "We process your name and email for account creation and authentication; profile information; listing details and photos; favorites; messages; support inquiries; safety reports and block records; and technical information needed to operate and secure the service. These are used to provide marketplace features, communicate with you, prevent abuse, respond to reports, and meet legal obligations. Supabase and other configured infrastructure providers process data to provide hosting, authentication, database, image storage, and network services.");
            addLegalSection(document, "3. Visibility and sharing", "Registration is open to any valid email address and does not verify USTP affiliation. Your chosen profile name and profile details may be visible to other users. Listings, descriptions, pickup details, and photos are visible to users and may be publicly accessible without sign-in. Favorites are account-linked. Messages are visible to conversation participants and authorized operators for support, safety, or legal purposes. We do not sell personal information. Avoid placing sensitive information in public listings or messages.");
            addLegalSection(document, "4. Retention", "Account and profile information is retained while your account is active and for [ACCOUNT DELETION RETENTION PERIOD] after a deletion request, unless a longer period is required for legal claims, safety investigations, security, or applicable law. Listings and messages are retained for [LISTING AND MESSAGE RETENTION PERIOD]. Support and safety records are retained for [SUPPORT AND SAFETY RETENTION PERIOD]. Backups are removed according to [BACKUP ROTATION PERIOD]. Replace each bracketed period with the operator's approved schedule before publication.");
            addLegalSection(document, "5. Your rights", "Subject to the Data Privacy Act and applicable exceptions, you may request information about processing, access or correction of your data, object to or restrict certain processing, and request erasure or blocking where appropriate. You may contact [DATA PROTECTION CONTACT EMAIL] or raise a concern with the National Privacy Commission.");
            addLegalSection(document, "6. Account and data deletion", "To request deletion: (1) send an email from your registered email address to [DATA PROTECTION CONTACT EMAIL] with the subject “Account and data deletion request”; (2) include your account email and display name, and say whether you request account closure, deletion of personal data, or both; (3) do not include your password or verification codes; (4) respond to reasonable identity verification questions; and (5) the operator will confirm receipt, explain any data that must be retained and why, and provide the outcome or status. You may also sign in and contact support at [OPERATOR CONTACT EMAIL]. Deletion may be limited where retention is required by law, needed to establish or defend legal claims, or necessary for documented safety purposes. Set the target response time to [DELETION REQUEST RESPONSE PERIOD].");
            addLegalSection(document, "7. Security and updates", "We use reasonable organizational and technical safeguards appropriate to the information processed. No online service can guarantee absolute security. We will update this notice when processing materially changes and identify the effective date: [EFFECTIVE DATE]. Privacy questions: [DATA PROTECTION CONTACT EMAIL].");
        }

        Button back = secondary("← Back");
        back.setOnAction(event -> {
            if (returnNode != null) show(returnNode);
            else if (returnAction != null) returnAction.run();
            else showWelcome();
        });
        VBox layout = new VBox(18, back, document);
        layout.setAlignment(javafx.geometry.Pos.TOP_CENTER);
        layout.getStyleClass().add("legal-page");
        show(layout);
    }

    private void addLegalSection(VBox document, String title, String copy) {
        Label heading = new Label(title);
        heading.getStyleClass().add("legal-section-title");
        Label paragraph = new Label(copy);
        paragraph.setWrapText(true);
        paragraph.getStyleClass().add("legal-copy");
        document.getChildren().addAll(heading, paragraph);
    }

    @FXML private void showAccount() {
        
        if(!auth.signedIn()){
            VBox p=page("Your account","Account overview","Sign in to view your profile, listings, and saved items.");
            p.getStyleClass().add("account-page");
            Button a=primary("Sign in");
            a.setOnAction(e->showAuth());
            p.getChildren().add(a);
            show(p);
            return;
        }

        VBox p=page("Your account","Account overview","Signed in as "+auth.email());
        p.getStyleClass().add("account-page");
        Button out=secondary("Sign out");
        out.setOnAction(e->{
            auth.signOut();
            savedIds.clear();
            showAuth();
        });
        p.getChildren().add(out);
        Label profile=text("Loading profile and your listings…");
        p.getChildren().add(profile);
        show(p);
        screenTasks.submit("supabase-account",()->{
            try{
                Profile data=service.loadProfile(auth.userId(),auth.email(),auth.sessionToken());
                List<Listing> own=service.loadOwnListings(auth.userId(),auth.sessionToken());
                Set<String> saved=service.loadFavorites(auth.userId(),auth.sessionToken());
                Platform.runLater(()->{
                    p.getChildren().remove(profile);
                    p.getChildren().addAll(sectionTitle("Profile"),text(data.fullName().isBlank()?"Name not set":data.fullName()),text(data.email()),sectionTitle("Activity"),text("Your listings: "+own.size()+"   ·   Saved items: "+saved.size()+"   ·   Active listings: "+own.stream().filter(l->l.status().equals("active")).count()));
                    Button savedItems=secondary("Saved items ("+saved.size()+")");
                    savedItems.setOnAction(e->showSavedItems());
                    TextField name=field("Full name");
                    name.setText(data.fullName());
                    Button save=secondary("Save profile");
                    save.setOnAction(e->{
                        if(name.getText().trim().length()<2){
                            dialogs.warning("Name required","Enter at least two characters.");
                            return;
                        }

                        String updatedName=name.getText().trim();
                        new Thread(()->{
                            try{
                                service.updateProfile(auth.userId(),updatedName,auth.sessionToken());
                                Platform.runLater(()->setStatus("Profile updated"));
                            }

                            catch(Exception ex){
                                Platform.runLater(()-> showError("Profile update failed",ex.getMessage()));
                            }

                        },"supabase-profile-save").start();
                    });
                    Button allTab=secondary("All ("+own.size()+")");
                    Button activeTab=secondary("Active ("+own.stream().filter(item->item.status().equalsIgnoreCase("active")).count()+")");
                    Button soldTab=secondary("Sold");
                    Button expiredTab=secondary("Expired");
                    Button archivedTab=secondary("Archived");
                    VBox listingRows=new VBox(8);
                    String[] selectedStatus={"all"};
                    Runnable renderListings=()->{
                        listingRows.getChildren().clear();
                        List<Listing> filtered=ListingService.filterOwnListings(own,selectedStatus[0]);
                        if(filtered.isEmpty()){
                            listingRows.getChildren().add(text(selectedStatus[0].equals("all")
                                    ? "You haven't posted any listings yet."
                                    : "No " + selectedStatus[0] + " listings."));
                        }
                        for(Listing item:filtered){
                            FlowPane row=new FlowPane(10,8);
                            row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                            Label info=text(item.title()+"  ·  ₱"+String.format("%.2f",item.price())+"  ·  "+item.status().toUpperCase(Locale.ROOT)+(item.expiresAt().isBlank()?"":"  ·  Expires "+item.expiresAt()));
                            StackPane thumbnail=new StackPane();
                            thumbnail.getStyleClass().add("listing-photo-thumb");
                            if(!item.imageUrl().isBlank()){
                                ImageView image=new ImageView();
                                coverImage(image,thumbnail);
                                thumbnail.getChildren().add(image);
                                ImageCache.load(item.imageUrl(),image::setImage,error->{
                                    thumbnail.getChildren().remove(image);
                                    Label unavailable=new Label("Photo unavailable");
                                    unavailable.getStyleClass().add("photo-status");
                                    unavailable.setTooltip(new javafx.scene.control.Tooltip(error.getMessage()));
                                    thumbnail.getChildren().add(unavailable);
                                });
                            }else{
                                Label placeholder=new Label("◇");
                                placeholder.getStyleClass().add("listing-placeholder-icon");
                                thumbnail.getChildren().add(placeholder);
                            }
                            Button view=secondary("View");
                            view.setOnAction(e->showDetail(item));
                            Button edit=secondary("Edit"); edit.setOnAction(e->showListingForm(item));
                            Button delete=secondary("Delete"); delete.setOnAction(e->deleteListing(item));
                            row.getChildren().addAll(thumbnail,info,view,edit,delete);
                            if(item.status().equalsIgnoreCase("active")){
                                Button markSold=secondary("Mark sold"); markSold.setOnAction(e->changeListingStatus(item,"sold"));
                                Button archive=secondary("Archive"); archive.setOnAction(e->changeListingStatus(item,"archived"));
                                row.getChildren().addAll(markSold,archive);
                            }else if(item.status().equalsIgnoreCase("archived")){
                                Button relist=secondary("Relist"); relist.setOnAction(e->relistArchivedListing(item)); row.getChildren().add(relist);
                            }else if(item.status().equalsIgnoreCase("expired")||item.status().equalsIgnoreCase("sold")){
                                Button renew=secondary(item.status().equalsIgnoreCase("sold")?"Relist":"Renew"); renew.setOnAction(e->renewListing(item)); row.getChildren().add(renew);
                            }
                            listingRows.getChildren().add(row);
                        }
                    };
                    allTab.setOnAction(e->{
                        selectedStatus[0]="all";
                        renderListings.run();
                    });
                    activeTab.setOnAction(e->{
                        selectedStatus[0]="active";
                        renderListings.run();
                    });
                    archivedTab.setOnAction(e->{
                        selectedStatus[0]="archived";
                        renderListings.run();
                    });
                    soldTab.setOnAction(e->{selectedStatus[0]="sold";renderListings.run();});
                    expiredTab.setOnAction(e->{selectedStatus[0]="expired";renderListings.run();});
                    renderListings.run();
                    FlowPane listingTabs=new FlowPane(8,8,allTab,activeTab,soldTab,expiredTab,archivedTab);
                    p.getChildren().addAll(name,save,savedItems,sectionTitle("Your listings"),listingTabs,listingRows);

                });
            }

            catch(Exception ex){
                if(!Thread.currentThread().isInterrupted())Platform.runLater(()->{
                    profile.setText("Could not load account data: "+ex.getMessage());
                });
            }

        });
    }

    @FXML private void showMessages() {
        if(!auth.signedIn()){
            VBox p=page("Your conversations","Messages","Sign in to see and continue conversations about campus listings.");
            Button b=primary("Sign in");
            b.setOnAction(e->showAuth());
            p.getChildren().add(b);
            show(p);
            return;
        }

        VBox p=page("Your conversations","Messages","Conversations with USTP students about listings.");
        p.getStyleClass().add("messages-page");
        Label loading=text("Loading conversations…");
        VBox conversationList=new VBox(0,loading);
        conversationList.setMaxWidth(Double.MAX_VALUE);
        conversationList.getStyleClass().add("conversation-list");
        p.getChildren().add(conversationList);
        show(p);
        screenTasks.submit("supabase-conversations",()->{
            try{
                List<Conversation> conversations=messageService.loadConversations(auth.userId(),auth.sessionToken());
                Platform.runLater(()->{
                    conversationList.getChildren().remove(loading);
                    if(conversations.isEmpty()){
                        Label empty=text("No conversations yet. Message a seller from any listing.");
                        empty.getStyleClass().add("conversation-empty");
                        conversationList.getChildren().add(empty);
                    }
                    for(Conversation c:conversations){
                        boolean unread=!c.lastMessage().isBlank()
                                &&!c.lastMessageSenderId().equals(auth.userId())
                                &&messageTimestamp(c.lastMessageAt())>messageReadState.getLong(c.id(),0);
                        Label name=new Label(c.otherName()+(unread?"  •  New":""));
                        name.getStyleClass().add("conversation-name");
                        name.setWrapText(false);
                        name.setTextOverrun(OverrunStyle.ELLIPSIS);
                        Label listing=new Label(c.listingTitle());
                        Label preview=new Label((c.lastMessageSenderId().equals(auth.userId())?"You: ":"")
                                +shortMessage(c.lastMessage()));
                        Label timestamp=new Label(c.lastMessageAt().isBlank()?""
                                :MessagePresentation.inboxTimestamp(c.lastMessageAt(),java.time.Clock.systemDefaultZone()));
                        listing.getStyleClass().add("muted");
                        preview.getStyleClass().add("muted");
                        timestamp.getStyleClass().add("muted");
                        listing.setMaxWidth(Double.MAX_VALUE);
                        listing.setTextOverrun(OverrunStyle.ELLIPSIS);
                        preview.setMaxWidth(Double.MAX_VALUE);
                        preview.setWrapText(false);
                        preview.setTextOverrun(OverrunStyle.ELLIPSIS);
                        VBox summary=new VBox(4,name,listing,preview);
                        summary.setMaxWidth(Double.MAX_VALUE);
                        StackPane avatar=new StackPane(new Label(initials(c.otherName())));
                        avatar.getStyleClass().add("conversation-avatar");
                        HBox row=new HBox(14,avatar,summary,timestamp);
                        row.setMaxWidth(Double.MAX_VALUE);
                        row.setMinHeight(88);
                        row.setPrefHeight(88);
                        row.setMaxHeight(88);
                        row.getStyleClass().add("conversation-row-content");
                        row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                        HBox.setHgrow(summary,Priority.ALWAYS);
                        Button open=secondary("");
                        open.setGraphic(row);
                        open.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
                        open.setMaxWidth(Double.MAX_VALUE);
                        open.getStyleClass().add("conversation-row");
                        open.setMinHeight(88);
                        open.setPrefHeight(88);
                        open.setMaxHeight(88);
                        open.setOnAction(e->showChat(c.id(),c.listingId(),c.otherName(),c.listingTitle(),
                                c.otherUserId(),c.currentUserIsSeller()));
                        conversationList.getChildren().add(open);
                    }

                });
            }

            catch(Exception ex){
                if(!Thread.currentThread().isInterrupted())
                    Platform.runLater(()->loading.setText("Could not load conversations: "+ex.getMessage()));
            }

        });
    }

    private void showSavedItems(){
        if(!auth.signedIn()){
            showAuth();
            return;
        }
        VBox page=page("Your account","Saved items","Listings you have saved for later.");
        page.getStyleClass().add("account-page");
        Button back=secondary("Back to account");
        back.setOnAction(event->showAccount());
        Label loading=text("Loading saved items…");
        page.getChildren().addAll(back,loading);
        show(page);
        screenTasks.submit("supabase-saved-items",()->{
            try{
                Set<String> blocked=safetyService.blockedUserIds(auth.userId(),auth.sessionToken());
                List<Listing> listings=service.loadSavedListings(auth.userId(),auth.sessionToken(),blocked);
                Set<String> favorites=service.loadFavorites(auth.userId(),auth.sessionToken());
                Platform.runLater(()->{
                    savedIds.clear();
                    savedIds.addAll(favorites);
                    page.getChildren().remove(loading);
                    List<Listing> saved=listings.stream()
                            .filter(listing->favorites.contains(listing.id()))
                            .toList();
                    if(saved.isEmpty()){
                        page.getChildren().add(text("No saved listings yet."));
                        return;
                    }
                    FlowPane cards=new FlowPane(18,18);
                    cards.getChildren().addAll(saved.stream().map(this::card).toList());
                    page.getChildren().add(cards);
                });
            }catch(Exception exception){
                if(!Thread.currentThread().isInterrupted())
                    Platform.runLater(()->loading.setText("Could not load saved items: "+exception.getMessage()));
            }
        });
    }

    @FXML private void showNewListing() { showListingForm(null); }

    private void showListingForm(Listing edit) {
        if(!auth.signedIn()){
            showAuth();
            return;
        }

        selectedPhoto = null;
        VBox p=page(edit == null ? "Share something useful" : "Manage your listing",
                edit == null ? "Post an item" : "Edit listing",
                edit == null ? "Give your pre-loved things a second life around campus." : "Update the details buyers see on your listing.");
        p.getStyleClass().add("listing-form-page");
        TextField title=field("Item title (3–100 characters)");
        ComboBox<String> cat=new ComboBox<>();
        cat.getItems().addAll("Uniforms","PE gear","School supplies","Books");
        cat.setValue("Uniforms");
        TextField size=field("Size (optional, max 40 characters)"),price=field("Price (₱)");
        ComboBox<String> condition=new ComboBox<>();
        condition.getItems().addAll("Like new","Good","Fair");
        condition.setValue("Like new");
        TextField location=field("Meetup location (2–120 characters)");
        TextArea desc=new TextArea();
        desc.setPromptText("Description (10–2,000 characters)");
        desc.setPrefRowCount(4);
        desc.getStyleClass().add("field");
        if(edit!=null){title.setText(edit.title());cat.setValue(edit.category());size.setText(edit.size());price.setText(String.valueOf(edit.price()));condition.setValue(edit.condition());location.setText(edit.location());desc.setText(edit.description());}
        Label photoLabel=new Label(edit == null ? "No photo selected" : "Current photo retained unless you choose a replacement");
        StackPane photoPreview=new StackPane();
        photoPreview.getStyleClass().add("listing-photo-large");
        photoPreview.setMaxWidth(420);
        photoPreview.setVisible(false);
        photoPreview.setManaged(false);
        ImageView previewImage=new ImageView();
        coverImage(previewImage,photoPreview);
        photoPreview.getChildren().add(previewImage);
        if(edit!=null&&!edit.imageUrl().isBlank()){photoPreview.setVisible(true);photoPreview.setManaged(true);ImageCache.load(edit.imageUrl(),previewImage::setImage,error->{});}
        Button photo=secondary("Choose listing photo (JPG, PNG, WebP · up to 5 MB)");
        photo.setOnAction(e->{
            FileChooser fc=new FileChooser();
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("JPG, PNG, or WebP","*.jpg","*.jpeg","*.png","*.webp"));
            File f=fc.showOpenDialog(content.getScene().getWindow());
            if(f!=null){
                selectedPhoto=f.toPath();
                photoLabel.setText(f.getName());
                photoPreview.setVisible(true);
                photoPreview.setManaged(true);
                previewImage.setImage(null);
                ImageCache.load(selectedPhoto.toUri().toString(),previewImage::setImage,
                        error-> showError("Could not preview photo",error.getMessage()));
            }

        });
        Button publish=primary(edit == null ? "Publish listing" : "Save changes");
        publish.setMaxWidth(Double.MAX_VALUE);
        publish.setOnAction(e->{
            double amount;
            try{
                amount=Double.parseDouble(price.getText().trim());
            }

            catch(Exception ex){
                dialogs.warning("Check the form","Enter a valid price.");
                return;
            }

            try{
                ListingValidation.validateFields(title.getText(),cat.getValue(),size.getText(),amount,
                        condition.getValue(),location.getText(),desc.getText());
                if(edit==null&&selectedPhoto==null)throw new IllegalArgumentException("Choose a listing photo.");
            }catch(IllegalArgumentException exception){
                dialogs.warning("Check the form",exception.getMessage());
                return;
            }

            String t=title.getText(),c=cat.getValue(),z=size.getText(),co=condition.getValue(),loc=location.getText(),d=desc.getText();
            Path image=selectedPhoto;
            publish.setDisable(true);
            new Thread(()->{
                try{
                    if(edit==null)service.createListing(auth.userId(),t,c,z,amount,co,loc,d,image,auth.sessionToken());
                    else service.updateListing(edit.id(),auth.userId(),t,c,z,amount,co,loc,d,image,auth.sessionToken());
                    Platform.runLater(()->{
                        if(edit==null)showListingPublished();
                        else {
                            setStatus("Listing updated");
                            selectedPhoto=null;
                            showAccount();
                        }
                    });
                }

                catch(Exception ex){
                    Platform.runLater(()->{
                        publish.setDisable(false);
                        showError("Could not publish listing",ex.getMessage());
                    });
                }

            },"supabase-create-listing").start();
        });
        GridPane form=new GridPane();
        form.getStyleClass().add("listing-form-card");
        form.setHgap(16);
        form.setVgap(14);
        form.add(title,0,0,2,1);
        form.add(cat,0,1);
        form.add(size,1,1);
        form.add(price,0,2);
        form.add(condition,1,2);
        form.add(location,0,3,2,1);
        form.add(desc,0,4,2,1);
        form.add(new VBox(8,photo,photoLabel,photoPreview),0,5,2,1);
        form.add(publish,0,6,2,1);
        GridPane.setHgrow(title,Priority.ALWAYS);
        GridPane.setHgrow(cat,Priority.ALWAYS);
        GridPane.setHgrow(size,Priority.ALWAYS);
        GridPane.setHgrow(price,Priority.ALWAYS);
        GridPane.setHgrow(condition,Priority.ALWAYS);
        GridPane.setHgrow(location,Priority.ALWAYS);
        GridPane.setHgrow(desc,Priority.ALWAYS);
        GridPane.setHgrow(publish,Priority.ALWAYS);
        p.getChildren().add(form);
        show(p);
    }

    void showListingPublished() {
        setStatus("Listing published");
        selectedPhoto = null;
        showMarketplace();
    }

    private void showChat(String conversationId,String listingId,String otherName,String listingTitle,
                          String otherUserId,boolean currentUserIsSeller){
        messageReadState.putLong(conversationId,System.currentTimeMillis());
        VBox p=page("Your conversation",otherName,"About: "+listingTitle);
        Node navigationBar=p.getChildren().getFirst();
        p.getChildren().setAll(navigationBar);
        p.getStyleClass().add("chat-page");
        p.setMinHeight(0);
        p.prefHeightProperty().bind(content.heightProperty());

        Button back=secondary("← Messages");
        back.getStyleClass().add("chat-back");
        back.setOnAction(event->showMessages());
        Node listingThumb=listingThumbnail(listingId);
        Label name=new Label(otherName);
        name.getStyleClass().add("chat-peer-name");
        Label context=new Label("About: "+listingTitle);
        context.getStyleClass().add("muted");
        context.setWrapText(false);
        context.setTextOverrun(OverrunStyle.ELLIPSIS);
        VBox peerInfo=new VBox(4,name,context);
        peerInfo.setMinWidth(0);
        HBox.setHgrow(peerInfo,Priority.ALWAYS);
        HBox peer=new HBox(12,listingThumb,peerInfo);
        peer.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        peer.setMinWidth(0);
        HBox.setHgrow(peer,Priority.ALWAYS);
        Button reportUser=secondary(MessagePresentation.reportButtonLabel(currentUserIsSeller));
        reportUser.getStyleClass().add("chat-action");
        reportUser.setOnAction(event->promptReport("user",otherUserId,
                MessagePresentation.participantNoun(currentUserIsSeller)));
        Button blockUser=secondary(MessagePresentation.blockButtonLabel(currentUserIsSeller));
        blockUser.getStyleClass().add("chat-action");
        FlowPane actions=new FlowPane(8,6,reportUser,blockUser);
        actions.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);
        actions.setMaxWidth(Double.MAX_VALUE);
        HBox peerRow=new HBox(12,back,peer);
        peerRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        VBox header=new VBox(10,peerRow,actions);
        header.getStyleClass().add("chat-header");

        VBox messages=new VBox(9);
        messages.setFillWidth(true);
        messages.setMaxWidth(Double.MAX_VALUE);
        messages.getStyleClass().add("chat-history");
        ScrollPane history=new ScrollPane(messages);
        history.setFitToWidth(true);
        history.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        history.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        history.getStyleClass().add("chat-scroll");
        history.setMinHeight(0);
        VBox.setVgrow(history,Priority.ALWAYS);
        TextArea body=new TextArea();
        body.setPromptText("Write a message (up to 4,000 characters)");
        body.setPrefRowCount(1);
        body.setMaxHeight(96);
        body.setWrapText(true);
        Button send=primary("Send");
        send.setDisable(true);
        Label err=text("");
        HBox compose=new HBox(10,body,send);
        compose.getStyleClass().add("chat-compose");
        compose.setAlignment(javafx.geometry.Pos.BOTTOM_CENTER);
        HBox.setHgrow(body,Priority.ALWAYS);
        VBox panel=new VBox(12,history,err,compose);
        panel.getStyleClass().add("chat-panel");
        VBox.setVgrow(panel,Priority.ALWAYS);
        p.getChildren().addAll(header,panel);
        show(p);
        configureBlockButton(blockUser,otherUserId,currentUserIsSeller);
        boolean[] messagingBlocked={false};
        Runnable updateSendAvailability=()->send.setDisable(messagingBlocked[0]||body.getText().isBlank());
        body.textProperty().addListener((observable,oldValue,newValue)->{
            if(newValue.length()>4000){
                body.setText(newValue.substring(0,4000));
                body.positionCaret(body.getLength());
                err.setText("Messages are limited to 4,000 characters.");
            }
            body.setPrefRowCount(inputRows(body.getText(),body.getWidth()));
            updateSendAvailability.run();
        });
        body.widthProperty().addListener((observable,oldWidth,width)->
                body.setPrefRowCount(inputRows(body.getText(),width.doubleValue())));
        body.setDisable(true);
        screenTasks.submit("supabase-chat-block-check", () -> {
            try {
                boolean blocked = safetyService.isBlockedEither(auth.userId(), otherUserId, auth.sessionToken());
                Platform.runLater(() -> {
                    messagingBlocked[0]=blocked;
                    body.setDisable(blocked);
                    updateSendAvailability.run();
                    if (blocked) err.setText("Messaging is disabled because you or the other user has blocked the other account.");
                });
            } catch (Exception error) {
                Platform.runLater(() -> { send.setDisable(true); body.setDisable(true); err.setText("Could not verify block status. Messaging is paused; retry by reopening this conversation."); });
            }
        });
        AtomicReference<List<ChatMessage>> displayedMessages=new AtomicReference<>();
        AtomicReference<Consumer<String>> sender=new AtomicReference<>();
        Runnable reload=()->screenTasks.submit("supabase-message-refresh",()->{
            try{
                List<ChatMessage> list=messageService.loadMessages(conversationId,auth.sessionToken());
                Platform.runLater(()->{
                    List<ChatMessage> previous=displayedMessages.get();
                    if(previous==null||MessageService.hasNewMessages(previous,list)){
                        messages.getChildren().clear();
                        if(list.isEmpty())messages.getChildren().add(text("Start the conversation about this listing."));
                        String previousDay="";
                        for(ChatMessage m:list){
                            String day=MessagePresentation.dayLabel(m.createdAt(),java.time.Clock.systemDefaultZone());
                            if(!day.isBlank()&&!day.equals(previousDay)){
                                Label dayLabel=new Label(day);
                                dayLabel.getStyleClass().add("chat-day");
                                HBox dayRow=new HBox(dayLabel);
                                dayRow.setAlignment(javafx.geometry.Pos.CENTER);
                                messages.getChildren().add(dayRow);
                                previousDay=day;
                            }
                            messages.getChildren().add(MessageBubble.create(m,auth.userId(),history.widthProperty()));
                        }

                        displayedMessages.set(List.copyOf(list));
                        Platform.runLater(()->history.setVvalue(1));
                    }

                });
            }

            catch(Exception ex){
                if(!Thread.currentThread().isInterrupted())
                    Platform.runLater(()->err.setText("Could not refresh messages: "+ex.getMessage()));
            }

        });
        sender.set(value->{
            value=value.trim();
            if(value.isEmpty()||value.length()>4000){
                err.setText("Write a message of 1–4,000 characters.");
                return;
            }
            String messageBody=value;
            Label optimistic=text(messageBody);
            optimistic.setWrapText(true);
            optimistic.getStyleClass().addAll("message-text","message-text-own");
            Label pendingTime=new Label("Sending…");
            pendingTime.getStyleClass().add("message-time");
            VBox optimisticBubble=new VBox(5,optimistic,pendingTime);
            optimisticBubble.getStyleClass().addAll("message-bubble","message-own");
            HBox pending=new HBox(8,optimisticBubble);
            pending.setMaxWidth(Double.MAX_VALUE);
            pending.getStyleClass().add("message-row-own");
            Button retry=secondary("Retry");
            retry.setManaged(false);
            retry.setVisible(false);
            pending.getChildren().add(retry);
            pending.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);
            messages.getChildren().add(pending);
            Platform.runLater(()->history.setVvalue(1));
            body.clear();
            updateSendAvailability.run();
            err.setText("");
            new Thread(()->{
                try{
                    if(safetyService.isBlockedEither(auth.userId(),otherUserId,auth.sessionToken()))throw new IllegalStateException("Messaging is disabled because you or the other user has blocked the other account.");
                    messageService.sendMessage(conversationId,auth.userId(),messageBody,auth.sessionToken());
                    Platform.runLater(()->{
                        messages.getChildren().remove(pending);
                        updateSendAvailability.run();
                        reload.run();
                    });
                }
                catch(Exception ex){
                    Platform.runLater(()->{
                        updateSendAvailability.run();
                        err.setText("Message could not be sent: "+ex.getMessage());
                        pendingTime.setText("Not sent");
                        retry.setManaged(true);
                        retry.setVisible(true);
                        retry.setOnAction(event->{
                            messages.getChildren().remove(pending);
                            sender.get().accept(messageBody);
                        });
                        if(body.getText().isBlank())body.setText(messageBody);
                    });
                }
            },"supabase-send-message").start();
        });
        send.setOnAction(event->sender.get().accept(body.getText()));
        body.setOnKeyPressed(event->{
            if(event.getCode()==KeyCode.ENTER&&!event.isShiftDown()){
                event.consume();
                sender.get().accept(body.getText());
            }
        });
        reload.run();
        long realtimeGeneration=screenGeneration.get();
        screenTasks.submit("supabase-realtime-connect",()->{
            try{
                if(screenGeneration.get()!=realtimeGeneration)return;
                String token=auth.sessionToken();
                if(screenGeneration.get()!=realtimeGeneration)return;
                SupabaseRealtimeClient realtime=new SupabaseRealtimeClient();
                activeRealtime=realtime;
                if(screenGeneration.get()!=realtimeGeneration){
                    if(activeRealtime==realtime)activeRealtime=null;
                    realtime.close();
                    return;
                }
                realtime.connect(auth.projectUrl(),auth.publishableKey(),token,conversationId,
                        message->{
                            if(activeRealtime==realtime)Platform.runLater(()->{
                                if(activeRealtime==realtime)reload.run();
                            });
                        },
                        message->{
                            if(activeRealtime==realtime)Platform.runLater(()->{
                                if(activeRealtime==realtime)err.setText(message+" Periodic refresh is active.");
                            });
                        }).thenRun(()->{
                            if(activeRealtime==realtime)Platform.runLater(()->{
                                if(activeRealtime==realtime)setStatus("Realtime connection opened; waiting for subscription");
                            });
                        }).exceptionally(ex->{
                    if(activeRealtime==realtime)Platform.runLater(()->{
                        if(activeRealtime==realtime)err.setText("Realtime unavailable; checking periodically.");
                    });
                    return null;
                });
            }catch(Exception ex){
                if(screenGeneration.get()==realtimeGeneration)Platform.runLater(()->{
                    if(screenGeneration.get()==realtimeGeneration)err.setText("Realtime unavailable; checking periodically.");
                });
            }
        });

        chatPoller=Executors.newSingleThreadScheduledExecutor(r->{
            Thread t=new Thread(r,"supabase-message-poll-fallback");
            t.setDaemon(true);
            return t;
        });
        chatPoller.scheduleAtFixedRate(reload,3,3,TimeUnit.SECONDS);
    }

    private int inputRows(String value,double width){
        int lines=0;
        for(String line:value.split("\\n",-1)){
            int charsPerLine=Math.max(24,(int)(Math.max(1,width-32)/8));
            lines+=Math.max(1,(int)Math.ceil((double)line.length()/charsPerLine));
        }
        return Math.max(1,Math.min(4,lines));
    }

    private Node listingThumbnail(String listingId){
        StackPane thumbnail=new StackPane();
        thumbnail.getStyleClass().add("chat-listing-thumb");
        Listing listing=availableListings().stream().filter(item->item.id().equals(listingId)).findFirst().orElse(null);
        if(listing!=null&&!listing.imageUrl().isBlank()){
            Label placeholder=new Label(initials(listing.title()));
            placeholder.getStyleClass().add("chat-listing-initial");
            thumbnail.getChildren().add(placeholder);
            ImageView image=new ImageView();
            image.setPreserveRatio(true);
            image.setFitWidth(52);
            image.setFitHeight(44);
            ImageCache.loadThumbnail(listing.imageUrl(),156,132,loaded->{
                image.setImage(loaded);
                thumbnail.getChildren().setAll(image);
            },error->placeholder.setTooltip(new javafx.scene.control.Tooltip(error.getMessage())));
        }else{
            Label placeholder=new Label(listingTitleInitial(listingId));
            placeholder.getStyleClass().add("chat-listing-initial");
            thumbnail.getChildren().add(placeholder);
        }
        return thumbnail;
    }

    private String listingTitleInitial(String listingId){
        return availableListings().stream().filter(item->item.id().equals(listingId))
                .map(item->initials(item.title())).findFirst().orElse("◇");
    }

    private String initials(String name){
        if(name==null||name.isBlank())return "?";
        String[] parts=name.trim().split("\\s+");
        if(parts.length==1)return parts[0].substring(0,Math.min(2,parts[0].length())).toUpperCase(Locale.ROOT);
        return (parts[0].substring(0,1)+parts[parts.length-1].substring(0,1)).toUpperCase(Locale.ROOT);
    }

    private String shortMessage(String message){
        if(message==null||message.isBlank())return "No messages yet";
        return message.length()>90?message.substring(0,87)+"…":message;
    }

    private long messageTimestamp(String timestamp){
        try{return Instant.parse(timestamp).toEpochMilli();}
        catch(Exception ignored){return 0;}
    }

    @FXML private void showAdmin() {
        if(!auth.signedIn()){
            VBox p=page("Restricted access","Administration","Sign in with an authorized administrator account.");
            Button login=primary("Sign in");
            login.setOnAction(e->showAuth());
            p.getChildren().add(login);
            show(p);
            return;
        }

        VBox p=page("Administration","Review marketplace activity","Review accounts and listings, then triage support inquiries and safety reports.");
        p.getStyleClass().add("admin-page");
        Label loading=text("Checking administrator permissions…");
        p.getChildren().add(loading);
        show(p);
        screenTasks.submit("supabase-admin",()->{
            try{
                List<AdminAccount> accounts=service.loadAdminAccounts(auth.sessionToken());
                Map<String,String> emails=new HashMap<>();
                for(AdminAccount a:accounts)emails.put(a.userId(),a.email());
                List<Listing> listings=service.loadAdminListings(auth.sessionToken(),emails);
                List<SupportInquiry> inquiries=supportService.loadAll(auth.sessionToken());
                List<SafetyReport> reports=safetyService.loadReports(auth.sessionToken());
                Platform.runLater(()->{
                    p.getChildren().remove(loading);
                    p.getChildren().addAll(sectionTitle("Overview"),text("Accounts: "+accounts.size()+"   ·   Listings: "+listings.size()),sectionTitle("Student accounts"),accountsTable(accounts),sectionTitle("All listings"),listingsTable(listings),sectionTitle("Support inbox"),text(inquiries.size()+" submissions · status changes are recorded for the triage team"),supportTriage(inquiries),sectionTitle("Safety reports"),text(reports.size()+" reports · status changes are recorded for administrators"),reportTriage(reports));
                });
            }

            catch(SecurityException ex){
                if(!Thread.currentThread().isInterrupted())
                    Platform.runLater(()->loading.setText("Access denied. This account is not an administrator."));
            }

            catch(Exception ex){
                if(!Thread.currentThread().isInterrupted())
                    Platform.runLater(()->loading.setText("Could not load the admin dashboard: "+ex.getMessage()));
            }

        });
    }

    private Node accountsTable(List<AdminAccount> accounts){
        TableView<AdminAccount> table=new TableView<>();
        TextField search=field("Search accounts by name or email");
        TableColumn<AdminAccount,String> name=new TableColumn<>("Name");
        name.setCellValueFactory(cell->new ReadOnlyStringWrapper(cell.getValue().fullName().isBlank()?"USTP student":cell.getValue().fullName()));
        TableColumn<AdminAccount,String> email=new TableColumn<>("Email");
        email.setCellValueFactory(cell->new ReadOnlyStringWrapper(cell.getValue().email()));
        TableColumn<AdminAccount,String> joined=new TableColumn<>("Joined");
        joined.setCellValueFactory(cell->new ReadOnlyStringWrapper(cell.getValue().createdAt()));
        table.getColumns().addAll(name,email,joined);
        var filtered=new javafx.collections.transformation.FilteredList<>(
                javafx.collections.FXCollections.observableArrayList(accounts),account->true);
        search.textProperty().addListener((observable,previous,value)->{
            String query=value.trim().toLowerCase(Locale.ROOT);
            filtered.setPredicate(account->query.isEmpty()
                    ||account.fullName().toLowerCase(Locale.ROOT).contains(query)
                    ||account.email().toLowerCase(Locale.ROOT).contains(query));
        });
        var sorted=new javafx.collections.transformation.SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(text("No matching accounts."));
        return new VBox(8,search,table);
    }

    private Node supportTriage(List<SupportInquiry> inquiries) {
        VBox rows = new VBox(12);
        if (inquiries.isEmpty()) rows.getChildren().add(text("No support messages yet."));
        for (SupportInquiry inquiry : inquiries) {
            Label summary = text(inquiry.category() + " · " + inquiry.subject() + " · " + inquiry.senderName() + " <" + inquiry.email() + "> · " + inquiry.createdAt());
            Label body = text(inquiry.message());
            body.getStyleClass().add("muted");
            ComboBox<String> status = new ComboBox<>(); status.getItems().addAll("open", "reviewed", "resolved"); status.setValue(inquiry.status());
            Button save = secondary("Save status"); Label feedback = text("");
            save.setOnAction(event -> {
                save.setDisable(true);
                new Thread(() -> {
                    try { supportService.updateStatus(inquiry.id(), status.getValue(), auth.sessionToken()); Platform.runLater(() -> feedback.setText("Status saved.")); }
                    catch (Exception error) { Platform.runLater(() -> feedback.setText("Could not save status. Try again.")); }
                    finally { Platform.runLater(() -> save.setDisable(false)); }
                }, "supabase-support-triage").start();
            });
            HBox controls = new HBox(10, status, save, feedback); controls.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            VBox card = new VBox(8, summary, body, controls); card.getStyleClass().add("card"); rows.getChildren().add(card);
        }
        return rows;
    }

    private Node reportTriage(List<SafetyReport> reports) {
        VBox rows = new VBox(12);
        if (reports.isEmpty()) rows.getChildren().add(text("No safety reports yet."));
        for (SafetyReport report : reports) {
            Label summary = text(report.targetType().toUpperCase(Locale.ROOT) + " " + report.targetId() + " · " + report.reason() + " · submitted " + report.createdAt());
            Label body = text(report.details().isBlank() ? "No additional details provided." : report.details());
            ComboBox<String> status = new ComboBox<>(); status.getItems().addAll("open", "reviewed", "resolved"); status.setValue(report.status());
            Button save = secondary("Save status"); Label feedback = text("");
            save.setOnAction(event -> {
                save.setDisable(true);
                new Thread(() -> {
                    try { safetyService.updateReportStatus(report.id(), status.getValue(), auth.sessionToken()); Platform.runLater(() -> feedback.setText("Status saved.")); }
                    catch (Exception error) { Platform.runLater(() -> feedback.setText("Could not save status. Try again.")); }
                    finally { Platform.runLater(() -> save.setDisable(false)); }
                }, "supabase-report-triage").start();
            });
            HBox controls = new HBox(10, status, save, feedback); controls.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            rows.getChildren().add(new VBox(8, summary, body, controls));
        }
        return rows;
    }

    private Node listingsTable(List<Listing> listings){
        TableView<Listing> table=new TableView<>();
        TextField search=field("Search listings by item, seller, category, or status");
        TableColumn<Listing,String> title=new TableColumn<>("Item");
        title.setCellValueFactory(cell->new ReadOnlyStringWrapper(cell.getValue().title()));
        TableColumn<Listing,String> seller=new TableColumn<>("Seller");
        seller.setCellValueFactory(cell->new ReadOnlyStringWrapper(cell.getValue().seller()));
        TableColumn<Listing,String> category=new TableColumn<>("Category");
        category.setCellValueFactory(cell->new ReadOnlyStringWrapper(cell.getValue().category()));
        TableColumn<Listing,Double> price=new TableColumn<>("Price");
        price.setCellValueFactory(cell->new javafx.beans.property.ReadOnlyObjectWrapper<>(cell.getValue().price()));
        price.setCellFactory(column->new TableCell<>(){
            @Override protected void updateItem(Double value,boolean empty){
                super.updateItem(value,empty);
                setText(empty||value==null?"":String.format(Locale.forLanguageTag("en-PH"),"₱%,.2f",value));
            }
        });
        TableColumn<Listing,String> status=new TableColumn<>("Status");
        status.setCellValueFactory(cell->new ReadOnlyStringWrapper(cell.getValue().status()));
        table.getColumns().addAll(title,seller,category,price,status);
        var filtered=new javafx.collections.transformation.FilteredList<>(
                javafx.collections.FXCollections.observableArrayList(listings),listing->true);
        search.textProperty().addListener((observable,previous,value)->{
            String query=value.trim().toLowerCase(Locale.ROOT);
            filtered.setPredicate(listing->query.isEmpty()
                    ||listing.title().toLowerCase(Locale.ROOT).contains(query)
                    ||listing.seller().toLowerCase(Locale.ROOT).contains(query)
                    ||listing.category().toLowerCase(Locale.ROOT).contains(query)
                    ||listing.status().toLowerCase(Locale.ROOT).contains(query));
        });
        var sorted=new javafx.collections.transformation.SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(text("No matching listings."));
        return new VBox(8,search,table);
    }

    private List<Listing> availableListings(){
        return service.configured()?liveListings:samples;
    }

    private boolean validEmail(String value){
        return value!=null&&value.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$");
    }

    private boolean validPhone(String value){
        return value!=null&&value.matches("^\\+[1-9][0-9]{7,14}$");
    }

    private boolean strongPassword(String value){
        return value!=null&&value.length()>=8&&value.matches(".*[A-Z].*")&&value.matches(".*[a-z].*")&&value.matches(".*[0-9].*");
    }

    private String mailEncode(String value){
        return java.net.URLEncoder.encode(value,java.nio.charset.StandardCharsets.UTF_8).replace("+","%20");
    }

    @FunctionalInterface private interface AuthCall{
        String run()throws Exception;
    }

    private void runAuth(AuthCall call){
        new Thread(()->{
            try{
                String message=call.run();
                Platform.runLater(()->{
                    setStatus(message);
                    Runnable returnAction=afterAuthentication;
                    afterAuthentication=null;
                    afterAuthBack=null;
                    if(returnAction!=null&&auth.signedIn())returnAction.run();
                    else showAccount();
                });
            }

            catch(Exception ex){
                Platform.runLater(()-> showError("Authentication error",friendlyAuthError(ex)));
            }

        },"supabase-auth").start();
    }

    private void runAuth(AuthCall call, Button submit, Label error, String pendingText) {
        String originalText = submit.getText();
        submit.setDisable(true);
        submit.setText(pendingText);
        error.setVisible(false);
        error.setManaged(false);
        new Thread(() -> {
            try {
                String message = call.run();
                Platform.runLater(() -> {
                    submit.setDisable(false);
                    submit.setText(originalText);
                    setStatus(message);
                    Runnable returnAction = afterAuthentication;
                    afterAuthentication = null;
                    afterAuthBack = null;
                    if (returnAction != null && auth.signedIn()) returnAction.run();
                    else showAccount();
                });
            } catch (Exception exception) {
                Platform.runLater(() -> {
                    submit.setDisable(false);
                    submit.setText(originalText);
                    error.setText(friendlyAuthError(exception));
                    error.setVisible(true);
                    error.setManaged(true);
                });
            }
        }, "supabase-auth-submit").start();
    }

    private void runAuthStay(AuthCall call){
        new Thread(()->{
            try{
                String message=call.run();
                Platform.runLater(()->setStatus(message));
            }
            catch(Exception ex){
                Platform.runLater(()-> showError("Authentication error",friendlyAuthError(ex)));
            }
        },"supabase-auth-action").start();
    }

    private void runAuthStay(AuthCall call,Runnable onSuccess){
        new Thread(()->{
            try{
                String message=call.run();
                Platform.runLater(()->{setStatus(message);onSuccess.run();});
            }catch(Exception ex){
                Platform.runLater(()-> showError("Authentication error",friendlyAuthError(ex)));
            }
        },"supabase-auth-action").start();
    }

    private VBox page(String eyebrow,String heading,String subtitle){
        try{
            FXMLLoader loader=new FXMLLoader(getClass().getResource("/fxml/content-page.fxml"));
            loader.load();
            VBox root=loader.<ContentPageController>getController().configure(eyebrow,heading,subtitle);
            root.getChildren().add(0,contentNavigation());
            return root;
        }

        catch(Exception ex){
            throw new IllegalStateException("Could not load the FXML content-page layout.",ex);
        }

    }

    private HBox contentNavigation(){
        HBox nav=new HBox(18);
        nav.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        nav.getStyleClass().add("content-navigation");
        ImageView logo = new ImageView(new Image(getClass().getResource("/images/ts-monogram.png").toExternalForm()));
        logo.setFitHeight(26);
        logo.setPreserveRatio(true);
        Label brand=new Label("Tatak.Swap");
        brand.getStyleClass().add("content-nav-brand");
        Region fill=new Region();
        HBox.setHgrow(fill,Priority.ALWAYS);
        Button browse=new Button("Browse");
        Button messages=new Button("Messages");
        Button account=new Button("My account");
        Button sell=new Button("Sell an item");
        Button menu=menuButton();
        for(Button link:List.of(browse,messages,account)){
            link.getStyleClass().add("content-nav-link");
        }
        sell.getStyleClass().add("content-nav-cta");
        browse.setOnAction(e->showMarketplace());
        messages.setOnAction(e->showMessages());
        account.setOnAction(e->showAccount());
        sell.setOnAction(e->showNewListing());
        nav.getChildren().addAll(logo,brand,fill,browse,messages,account,sell,menu);
        configureResponsiveMenu(nav,menu,List.of(browse,messages,account,sell));
        return nav;
    }

    private void show(Node n){
        showScreen(n,null);
    }

    private void showSticky(Node n,Node sticky){
        showScreen(n,sticky);
    }

    private void showScreen(Node n,Node sticky){
        cleanupCurrentScreen();
        if (n.getStyleClass().contains("auth-page")) { navigation.navigate(n); return; }
        StackPane centeredPage=new StackPane(n); centeredPage.setAlignment(javafx.geometry.Pos.TOP_CENTER); centeredPage.setMinWidth(0);
        ScrollPane scroll=new ScrollPane(centeredPage);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("scroll");
        activeScroll=scroll;
        Node screen;
        if(sticky==null)screen=scroll;
        else{
            VBox shell=new VBox(sticky,scroll); shell.getStyleClass().add("sticky-page-shell");
            VBox.setVgrow(scroll,Priority.ALWAYS); screen=shell;
        }
        navigation.navigate(screen);
    }

    private void cleanupCurrentScreen(){
        screenGeneration.incrementAndGet();
        activeSearch=null;
        if(marketplaceSearchDelay!=null)marketplaceSearchDelay.stop();
        screenTasks.cancelAll();
        loadingListings=false;
        if(chatPoller!=null){
            chatPoller.shutdownNow();
            chatPoller=null;
        }

        if(activeRealtime!=null){
            activeRealtime.close();
            activeRealtime=null;
        }

    }

    private void relistArchivedListing(Listing item){
        screenTasks.submit("supabase-listing-relist",()->{
            try{service.relistArchivedListing(item.id(),auth.userId(),auth.sessionToken());Platform.runLater(()->{setStatus("Listing relisted for 30 days");showAccount();});}
            catch(Exception ex){Platform.runLater(()-> showError("Could not relist listing",ex.getMessage()));}
        });
    }

    public void installNavigation(javafx.scene.Scene scene) {
        navigation.install(scene);
        scene.addEventFilter(KeyEvent.KEY_PRESSED,event->{
            if(event.getCode()==KeyCode.F&&(event.isControlDown()||event.isMetaDown())&&activeSearch!=null){
                activeSearch.requestFocus();
                activeSearch.selectAll();
                event.consume();
            }
        });
    }

    private Button menuButton() {
        Button menu = new Button("☰");
        menu.setAccessibleText("Open navigation menu");
        menu.getStyleClass().add("menu-button");
        return menu;
    }

    private void configureResponsiveMenu(HBox navigationBar, Button menuButton, List<Button> links) {
        ContextMenu menu = new ContextMenu();
        links.forEach(link -> {
            MenuItem item = new MenuItem(link.getText());
            item.setOnAction(event -> link.fire());
            menu.getItems().add(item);
        });
        menuButton.setOnAction(event -> menu.show(menuButton, javafx.geometry.Side.BOTTOM, 0, 0));
        Runnable update = () -> {
            boolean collapsed = content.getWidth() < 960;
            links.forEach(link -> {
                link.setManaged(!collapsed);
                link.setVisible(!collapsed);
            });
            menuButton.setManaged(collapsed);
            menuButton.setVisible(collapsed);
            navigationBar.setSpacing(collapsed ? 10 : 24);
        };
        content.widthProperty().addListener((observable, oldWidth, width) -> update.run());
        update.run();
    }

    private void scrollToSection(String section) {
        Node target = landingSections.get(section);
        if (target == null || activeScroll == null || activeScroll.getContent() == null) return;
        javafx.geometry.Bounds targetBounds = target.localToScene(target.getBoundsInLocal());
        javafx.geometry.Bounds contentBounds = activeScroll.getContent().localToScene(activeScroll.getContent().getBoundsInLocal());
        double scrollableHeight = activeScroll.getContent().getBoundsInLocal().getHeight()
                - activeScroll.getViewportBounds().getHeight();
        if (scrollableHeight <= 0) return;
        double destination = Math.max(0, Math.min(1,
                (targetBounds.getMinY() - contentBounds.getMinY()) / scrollableHeight));
        new javafx.animation.Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.millis(220),
                new javafx.animation.KeyValue(activeScroll.vvalueProperty(), destination,
                        javafx.animation.Interpolator.EASE_BOTH))).play();
    }

    private Label text(String t){
        Label l=new Label(t);
        l.getStyleClass().add("body-copy");
        l.setWrapText(true);
        return l;
    }

    private Label sectionTitle(String s){
        Label l=new Label(s);
        l.getStyleClass().add("section-title");
        return l;
    }

    private Region spacer(double h){
        Region r=new Region();
        r.setMinHeight(h);
        return r;
    }

    private Button primary(String t){
        Button b=new Button(t);
        b.getStyleClass().add("primary");
        b.setDefaultButton(true);
        return b;
    }

    private Button secondary(String t){
        Button b=new Button(t);
        b.getStyleClass().add("secondary");
        return b;
    }

    private void coverImage(ImageView view,Region container){
        view.fitWidthProperty().bind(container.widthProperty());
        view.fitHeightProperty().bind(container.heightProperty());
        view.setPreserveRatio(false);
        Runnable crop=()->cropImageToContainer(view,container);
        view.imageProperty().addListener((observable, oldImage, image)->crop.run());
        container.widthProperty().addListener((observable, oldWidth, width)->crop.run());
        container.heightProperty().addListener((observable, oldHeight, height)->crop.run());
        double radius=container.getStyleClass().contains("listing-photo-large")?16
                :container.getStyleClass().contains("detail-photo")?28
                :container.getStyleClass().contains("listing-photo-thumb")?10
                :container.getStyleClass().contains("auth-intro")?24:0;
        if(radius>0){Rectangle clip=new Rectangle();clip.widthProperty().bind(container.widthProperty());clip.heightProperty().bind(container.heightProperty());clip.setArcWidth(radius);clip.setArcHeight(radius);view.setClip(clip);}
    }

    private void cropImageToContainer(ImageView view,Region container){
        Image image=view.getImage();
        double width=container.getWidth(),height=container.getHeight();
        if(image==null||width<=0||height<=0||image.getWidth()<=0||image.getHeight()<=0)return;
        double imageRatio=image.getWidth()/image.getHeight();
        double containerRatio=width/height;
        if(imageRatio>containerRatio){
            double cropWidth=image.getHeight()*containerRatio;
            view.setViewport(new Rectangle2D((image.getWidth()-cropWidth)/2,0,cropWidth,image.getHeight()));
        }else{
            double cropHeight=image.getWidth()/containerRatio;
            view.setViewport(new Rectangle2D(0,(image.getHeight()-cropHeight)/2,image.getWidth(),cropHeight));
        }
    }

    private Node passwordEntry(PasswordField secret){
        TextField visible=new TextField();
        visible.setPromptText(secret.getPromptText());
        visible.getStyleClass().add("field");
        visible.textProperty().bindBidirectional(secret.textProperty());
        visible.setManaged(false); visible.setVisible(false);
        StackPane input=new StackPane(secret,visible);
        Button toggle=new Button("Show"); toggle.getStyleClass().add("password-toggle");
        toggle.setOnAction(e->{boolean show=!visible.isVisible();visible.setVisible(show);visible.setManaged(show);secret.setVisible(!show);secret.setManaged(!show);toggle.setText(show?"Hide":"Show");});
        StackPane row=new StackPane(input,toggle); row.getStyleClass().add("password-entry"); row.setMaxWidth(Double.MAX_VALUE);
        StackPane.setAlignment(toggle,javafx.geometry.Pos.CENTER_RIGHT); StackPane.setMargin(toggle,new javafx.geometry.Insets(0,8,0,0));
        return row;
    }

    private TextField field(String hint){
        TextField f=new TextField();
        f.setPromptText(hint);
        f.getStyleClass().add("field");
        return f;
    }

    private VBox fieldBlock(String label,Node input){
        Label caption=new Label(label); caption.getStyleClass().add("field-label");
        VBox block=new VBox(5,caption,input); block.getStyleClass().add("field-block");
        return block;
    }

    private void setStatus(String s){
        statusLabel.setText(s);
    }

    private void showError(String title, String message){
        dialogs.error(title, message);
    }

}
