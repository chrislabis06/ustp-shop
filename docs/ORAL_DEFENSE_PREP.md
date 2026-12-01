# Oral Defense Preparation: Tatak.Swap

## 1. Project Summary

Tatak.Swap is a campus-focused marketplace for students to find and exchange pre-loved items such as uniforms, PE gear, books, and school supplies. It is intended to make campus buying and selling easier by putting listings and buyer–seller conversations in one place. The repository has a JavaFX desktop client and a separate Next.js web app; both are designed to use Supabase for accounts and marketplace data. In the desktop app, signed-in users can browse and filter listings, post an item with a photo, save favorites, manage listings, and message another user. Supabase policies are intended to restrict actions to the relevant account and conversation participants. The code and automated tests can be inspected locally, but live Supabase behavior has not been verified from this checkout.

## 2. Presentation Outline (about 10–12 minutes)

Use the prepared deck and the live demo below. These timings total 11 minutes; keep an eye on the clock during the live flow.

| Slide / time | Purpose | Show (short points) | Key sentence to say |
|---|---|---|---|
| 1. Title — 0:25 | Introduce the project and speakers. | Tatak.Swap; JavaFX desktop client; Supabase-backed design. | “We built Tatak.Swap to make it easier for students to find and exchange useful campus items.” |
| 2. Problem — 0:50 | Explain the need without claiming unsupported survey results. | Pre-loved items can be hard to find; buyers and sellers need listing details; contact needs to stay connected to the item. | “Our project addresses the practical problem of finding campus items and contacting the person offering them.” |
| 3. Objectives and users — 0:45 | Identify intended users and goals. | Campus buyers; campus sellers; browse/search; post/manage; contact safely. | “The main users are students acting as buyers or sellers; the same account can take either role.” |
| 4. Features — 0:55 | Show the implemented feature areas. | Marketplace and filters; photo listings; favorites and account management; conversations and block/report controls. | “These workflows are present in the code, while the connected Supabase project still needs a live demonstration to verify its behavior.” |
| 5. Architecture — 1:00 | Explain the desktop app’s layers and separate web app. | JavaFX/FXML shell; controller-built views; service gateways and services; Supabase Auth, REST, Storage, Realtime. | “The JavaFX controller coordinates most screens and delegates data operations to service classes.” |
| 6. Database and permissions — 1:00 | Explain important entities and access rules. | Profiles and listings; favorites; conversations/messages; RLS checks the signed-in user. | “The migrations define the intended schema and policies, but a migration file is not proof that the live project has those policies applied.” |
| 7. OOP design — 0:55 | Use real examples and be honest about gaps. | Records hold model data; gateway interfaces abstract services; services implement those interfaces; JavaFX application inherits `Application`. | “We use interfaces and immutable records, but we have not split each screen into its own inherited screen class.” |
| 8. Data flow — 0:55 | Trace one request from UI to backend. | User action; validation; service request; Supabase response; UI feedback. | “The UI calls a service, the service sends a request using the current session token, and the result updates the screen.” |
| 9. Live demo — 3:00 | Demonstrate a rehearsed, modest end-to-end path. | Sign in; browse/search; open a live listing; message; show the conversation. | “I’ll show the flow with test accounts and data prepared in a non-production Supabase project.” |
| 10. Challenges and lessons — 0:50 | Show reflective understanding. | One large controller; backend credentials unavailable here; local unread state; live providers and policies require verification. | “Our main lesson is to distinguish implemented code from integration behavior we have not tested against a live backend.” |
| 11. Conclusion — 0:25 | Summarize and hand off to questions. | Student marketplace; JavaFX + Supabase; known verification work. | “Tatak.Swap demonstrates the core marketplace design, and our next step is a systematic live-backend and UI verification pass.” |

### Slide references for claims

- Java 21, JavaFX 21.0.6, Maven, and JUnit 5.11.4: `pom.xml:3-16`.
- The desktop shell is `main.fxml` with a `StackPane` content host: `src/main/resources/fxml/main.fxml:1-7`.
- The separate web client and desktop launch commands are documented in `README.md:36-51` and `DESKTOP_README.md:1-22`.
- Most desktop view and event logic is still in `TatakSwapController.java` (2,598 lines in the current file); avoid describing it as a fully layered or per-screen architecture.

## 3. Speaker Assignments

The request did not specify the actual group size, so this is a **six-speaker template**, not a claim about how many people are in the group. Each slot is 1 minute 50 seconds, including the indicated partial-slide/demo handoffs. Replace “Member” with names; if the group is smaller, combine topic slots and divide the same total time equally.

| Speaker | Owns (about 1:50) | Must also know | Handoff line |
|---|---|---|---|
| Member 1 | Slides 1–2, then first 35 seconds of slide 3 | Main feature list and what is not verified | “We have explained the need and the intended users; Member 2 will finish the objectives and introduce the features.” |
| Member 2 | Last 10 seconds of slide 3, slide 4, then first 45 seconds of slide 5 | Sign-in/listing data flow and what remains in the controller | “Member 3 will finish the architecture and explain the database and OOP choices.” |
| Member 3 | Last 15 seconds of slide 5, all of slide 6, then first 35 seconds of slide 7 | RLS participant checks and real Java interfaces | “Member 4 will complete the OOP explanation and trace a user action.” |
| Member 4 | Last 20 seconds of slide 7, all of slide 8, then first 35 seconds of the demo | Prepared accounts, failure fallback, and the message data flow | “Member 5 will continue the prepared demo and show the conversation result.” |
| Member 5 | Middle 110 seconds of the 3-minute demo | Prepared listing, buyer account, and what to do if the backend fails | “Member 6 will finish the demo and explain what we learned and still need to verify.” |
| Member 6 | Last 35 seconds of demo, slide 10, and slide 11 | Weak points and improvement priorities | “That concludes our overview; we’re ready to answer questions about the code and its limitations.” |

**Whole-system preparation:** each person should be able to describe one sign-in request, one listing query, one RLS rule, and one unverified integration. In rehearsal, rotate the person who answers each topic so that no one memorizes only their own slide.

## 4. Technical Explanation Cheat Sheet

### Architecture and packages

- `com.tatakswap.desktop.TatakSwapApplication` extends JavaFX `Application`, loads `/fxml/main.fxml`, installs navigation and CSS, and sets the stage size (`src/main/java/com/tatakswap/desktop/TatakSwapApplication.java:24-64`).
- `ui` contains the FXML controllers, `TatakSwapController`, reusable `MessageBubble`, `DialogService`, and message presentation helpers. `TatakSwapController` creates most screens and handles their UI events; it is not a thin coordinator (`src/main/java/com/tatakswap/desktop/ui/TatakSwapController.java:59-71`).
- `service` contains the gateway interfaces and Supabase-facing implementations: `AuthGateway`/`AuthService`, `ListingGateway`/`ListingService`, `MessageGateway`/`MessageService`, `SafetyGateway`/`SafetyService`, and `SupportGateway`/`SupportService`.
- `util` contains configuration, HTTP client, navigation, async task tracking, validation, image loading, and global error handling. `SupabaseClient` applies the configured API key and bearer token (`src/main/java/com/tatakswap/desktop/util/SupabaseClient.java:35-71`).
- The Next.js app under `app/` is a **separate web client**, not the JavaFX UI running in a browser. Root `package.json` maps `npm run dev` to the desktop launcher and `npm run web:dev` to Next.js (`package.json:5-10`).

### OOP: actual examples and limits

| Concept | Actual code | Explanation |
|---|---|---|
| Encapsulation | `AuthService` (`service/AuthService.java:20-28`), `AppConfig` (`util/AppConfig.java:9-11`), and model records | `AuthService` keeps its `Preferences` session field private and exposes operations such as `signIn` and `signOut`. `Listing`, `Conversation`, and `ChatMessage` are Java records with final components, giving callers value-style data objects rather than mutable public fields. |
| Inheritance | `TatakSwapApplication extends Application` (`TatakSwapApplication.java:24`) | This is a real class hierarchy using JavaFX’s application base class. The desktop screens themselves do not extend a shared `BaseScreen`; do not claim that such a hierarchy exists. |
| Abstraction | `AuthGateway`, `ListingGateway`, `MessageGateway`, `SafetyGateway`, `SupportGateway` | These interfaces name the operations the UI needs without requiring it to call concrete service classes by type. `ListingGateway` extends `MarketplaceListingLoader` (`service/ListingGateway.java:12`). |
| Polymorphism | `AuthService implements AuthGateway`; `ListingService implements ListingGateway`; other services implement their corresponding gateways | The controller holds gateway-typed references, so calls such as loading listings are dispatched through the interface to the concrete implementation. The tests include a fake listing loader for selected controller tests; that does not mean every service has a full fake-backed UI test suite. |
| Class relationships | `TatakSwapController` holds gateway/service, `DialogService`, `TaskScope`, and `NavigationService` fields; `MessageBubble.create` builds UI nodes for chat messages | These are composition/dependency relationships: the controller uses collaborators to perform UI work. `NavigationService` stores JavaFX `Node`s in history, rather than screen objects (`util/NavigationService.java:12-39`). |

**Honest design gap:** there is no abstract `BaseScreen`, no subclass per screen, and no shared HTTP base service. Most screen construction, validation wiring, async handling, and navigation remain concentrated in the large controller. The gateway interfaces and extracted dialog/message-bubble helpers are improvements, not a completed screen refactor.

### Data flow: key features

**Sign in**

1. The user enters an identifier and password in the sign-in view in `TatakSwapController.showAuth`.
2. The UI calls `AuthGateway.signIn`; `AuthService.signIn` sends `POST /auth/v1/token?grant_type=password` (`src/main/java/com/tatakswap/desktop/service/AuthService.java:63-66`).
3. On success, the service stores access token, refresh token, user ID, email, and expiration in Java Preferences (`AuthService.java:145-152`). A session close to expiry is refreshed (`AuthService.java:46-49`).
4. Later Supabase requests use the publishable key as `apikey` and the user access token as the bearer token (`SupabaseClient.java:62-70`). The user’s password is not the database credential.

**Post a listing with a photo**

1. The UI’s “Sell an item” route requires a signed-in user and shows title, category, optional size, price, condition, meetup location, description, and a photo picker (`TatakSwapController.java:1670-1719`).
2. `ListingValidation` checks title (3–100 characters), category and condition allowlists, optional size (up to 40), finite non-negative price, location (2–120), description (10–2,000), and photo type/size (JPG/PNG/WebP, at most 5 MB) (`src/main/java/com/tatakswap/desktop/util/ListingValidation.java:17-70`).
3. `ListingService.createListing` uploads to Storage at `listing-images/<user-id>/<random-name>`, then inserts a row into `listings` with status `active` and an expiry within 30 days (`src/main/java/com/tatakswap/desktop/service/ListingService.java:257-295`).
4. If the row insert fails, it attempts to delete the newly uploaded image and rethrows the original failure (`ListingService.java:263-276`). The database migration also adds a lifecycle trigger (`supabase/migrations/20261125000000_support_safety_listing_lifecycle.sql:11-48`).

**Browse and search**

1. The marketplace screen creates a wrapping `FlowPane` grid, search box, category controls, and a load-more action (`TatakSwapController.java:721-747`).
2. The desktop requests 18 rows at a time; the query filters active, unexpired listings, sorts newest first, applies offset/limit, category, and a sanitized `ilike` search over title, description, category, and location (`ListingService.java:36-69`; page size is used in `TatakSwapController.java:673-678`).
3. For signed-in users, it fetches block information and may merge the user’s own active listings into the result (`TatakSwapController.java:675-707`).
4. When no live listings are available/configured, the desktop can show bundled sample cards. Those sample IDs cannot be favorited or used to start a conversation (`ListingService.java:139-143`; `DESKTOP_README.md:32`).

**Start and send a message**

1. The buyer selects a live active listing and chooses “Message seller”; the controller first checks block status and calls `MessageGateway.startConversation` (`TatakSwapController.java:946-959`).
2. `MessageService.startConversation` loads the listing owner, rejects unavailable or self-owned listings, and creates a `conversations` row with listing, buyer, and seller IDs. A duplicate 409 is handled by looking up the existing listing/buyer conversation (`src/main/java/com/tatakswap/desktop/service/MessageService.java:25-58`).
3. The inbox loads conversations plus profile names, listing titles, and latest-message metadata (`MessageService.java:60-100`). History is limited to 100 newest messages and reversed for chronological display (`MessageService.java:126-132`).
4. The conversation view renders the history in a `ScrollPane`, groups by day, aligns bubbles by sender, and scrolls to the bottom after rendering (`TatakSwapController.java:1901-1925`; `MessageBubble.java`). Sending is limited to 4,000 characters, checks block status, shows a pending bubble, calls `sendMessage`, and exposes a retry action on failure (`TatakSwapController.java:1936-1984`).
5. New messages can arrive through the `SupabaseRealtimeClient` Phoenix subscription to `public.messages` (`service/SupabaseRealtimeClient.java:30-65, 111-123`). The controller also schedules periodic refreshes; this is a fallback path, not proof that a live subscription works (`TatakSwapController.java`, `showChat`).

### Database design and Row Level Security (RLS)

The SQL files are ordered migrations under `supabase/migrations/`; they include a legacy-schema upgrade and later schema/policy changes. The first migration explicitly expects legacy `users`, `listings`, `conversations`, and `messages` tables, maps legacy users to Supabase Auth IDs by email, and aborts on incomplete mappings (`20261027000000_upgrade_legacy_schema.sql:3-12, 73-117`).

| Table / object | Role and main relationship |
|---|---|
| `auth.users` and `profiles` | Supabase Auth owns account identity. `profiles.id` references `auth.users.id`; the profile holds `full_name` (`20261027000000_upgrade_legacy_schema.sql:14-19`). |
| `listings` | Listing rows belong to a profile through `owner_id`; the migration adds that foreign key (`20261027000000_upgrade_legacy_schema.sql:258-261`). Lifecycle fields and constraints are added later. |
| `favorites` | Join table between profile and listing; composite primary key `(user_id, listing_id)` prevents duplicate saves (`20261027000000_upgrade_legacy_schema.sql:243-247, 262-268`). |
| `conversations` | Connects one listing with buyer and seller profiles; the migration adds listing and participant references (`20261027000000_upgrade_legacy_schema.sql:270-277`). |
| `messages` | Belongs to a conversation and has a sender. The migration maps sender identity to an Auth UUID and preserves legacy message text while adding `body` (`20261027000000_upgrade_legacy_schema.sql:206-239`). |
| `user_blocks`, `user_reports`, `contact_messages` | Store block relationships, user/listing reports, and support messages (`20261125000000_support_safety_listing_lifecycle.sql:50-88`). |
| `listing-images` Storage bucket | Publicly readable listing images; authenticated uploads/updates/deletes are constrained to a path whose first folder is the caller’s Auth UUID (`20261027000000_upgrade_legacy_schema.sql:388-417`). |

RLS means PostgreSQL evaluates policies for each request instead of trusting only the client UI. For example, listing writes require `auth.uid() = owner_id`; conversation inserts require that the caller is the buyer, the seller differs from the buyer, and the seller owns an active listing; message inserts require that the caller is the sender and a participant (`20261027000000_upgrade_legacy_schema.sql:341-386`). Later migrations add expiry and block checks for listing visibility, conversation visibility, and message sends (`20261125000000_support_safety_listing_lifecycle.sql:157-193`; `20261126000000_hide_blocked_conversations.sql:3-24`; `20261130020000_marketplace_active_listing_visibility.sql:24-34`).

**Do not overstate this:** the code contains these policies, but this checkout cannot confirm they have been applied to the live Supabase project or tested against real accounts. The project uses a publishable/anon key, not a service-role key (`config.example.properties:1-5`; `AppConfig.java:26-32`). User session tokens are stored in the OS user’s Java Preferences store; do not claim they are encrypted by this application (`AuthService.java:20-28, 145-152`; `DESKTOP_README.md:20`).

### Key algorithms, rules, and error handling

- **Pagination and search:** fixed page size 18, offset-based requests, a 1–100 limit cap in the service, active/unexpired filtering, category equality, and an `ilike` OR across four text fields. Do not call this cursor-based pagination (`ListingService.java:50-69`).
- **Listing lifecycle:** new listings are assigned an expiry within 30 days; the database trigger validates inserts/updates, and marketplace reads exclude expired rows. Listing transitions include `active` → `sold`/`archived` and a renewed active state with a new expiry (`ListingService.java:224-249`; `20261125000000_support_safety_listing_lifecycle.sql:11-48`). Do **not** claim a background scheduler automatically changes every expired row’s status unless separately verified.
- **Validation:** listing and photo constraints are explicit in `ListingValidation`; account creation checks name/email/password/confirmation/terms in the UI (`TatakSwapController.java:1171-1179`). Email rules do not enforce a USTP domain (`AuthService.java:68-73`).
- **Blocking and reporting:** `SafetyService` uses `user_blocks`, `user_reports`, and RPC checks; block state is checked before messaging and the UI pauses sends if it cannot verify that state (`SafetyService.java:22-65`; `TatakSwapController.java:1885-1897`). Role-specific labels are produced by `MessagePresentation` and tested (`MessagePresentation.java:42-65`; `MessagePresentationTest.java:31-48`).
- **Service failures:** services inspect non-2xx statuses and throw exceptions; listing creation attempts cleanup after a failed insert. The UI generally displays an error, loading state, or retry path for the operation. `GlobalErrorHandler` logs uncaught errors and shows a generic alert (`GlobalErrorHandler.java:19-43`).
- **Known exception:** `AuthService.signOut` clears local session data first and intentionally ignores a remote logout failure (`AuthService.java:154-167`). This makes local sign-out usable offline; do not say every remote error is always surfaced.

## 5. Live Demo Script

### Prepare before the defense

1. Use a **non-production Supabase project** with the migrations applied in timestamp order. Check that Auth, email/OTP provider settings, Storage bucket/policies, RLS, and Realtime publication are configured. The repository does not include credentials and this guide does not verify a live project.
2. Prepare two working test accounts: one seller with an active listing and photo, and one buyer with no prior conversation with that seller. Verify credentials and email confirmation on the actual presentation computer before the defense. Do not use a real student’s account or reveal passwords/tokens on screen.
3. Verify the app can reach the project and that you can complete browse, listing detail, conversation creation, message send, and inbox refresh. If any step is unverified, omit that step rather than claim success.
4. Launch with `./mvnw javafx:run` from the repository root (`README.md:36-45`). Confirm the stage is visible and the test account is already signed in if authentication time is limited.

### Demo sequence (about 3 minutes)

1. **Open the desktop app.** Say: “This is the JavaFX desktop client; the repository also contains a separate Next.js web client.” Audience sees the welcome/marketplace screen. Expected: the JavaFX window opens. If no backend is configured, sample listings may appear; identify them as samples, not live data.
2. **Browse and filter.** Click **Browse**, type a keyword in the marketplace search field, and click a category chip such as **Uniforms**. Say: “The desktop sends an offset-based request with category and text filters.” Audience sees filtered cards. Expected: only available results matching the filter; if using sample mode, call it a UI preview only.
3. **Show one live listing.** Click a live listing card and point out its title, price, condition, pickup location, and seller. Say: “The listing view is backed by the listing row and its stored photo.” Expected: listing details and photo load from the configured project.
4. **Open a conversation.** With the buyer account, click **Message seller**. Say: “The service checks the listing owner and creates or reuses the buyer’s conversation.” Audience sees the conversation header and listing context. Expected: conversation opens for a live listing; bundled sample cards cannot start a real conversation.
5. **Send and verify.** Type a short non-sensitive message and click **Send**. Say: “The message is inserted under this conversation; a realtime event or the refresh fallback can update the view.” Audience sees a right-aligned bubble. Expected: message remains after a refresh, and the seller can see it after signing in separately.
6. **Close on limitations.** Say: “Our local automated tests cover service logic and UI helpers; this live behavior was separately rehearsed against the configured project.” Do not imply the Maven suite tests the live backend.

### Backup and avoid

- Keep a short screen recording of the verified flow and screenshots of the marketplace and conversation on the presentation device. `docs/screenshots/desktop-preview.png` is a repository screenshot that can illustrate the desktop preview, but it does not demonstrate a live backend or interactive flow.
- If Supabase or Wi-Fi fails, explain that the backend is unavailable, show the sample preview and/or prepared recording, and move to source-backed diagrams. Do not repeatedly submit forms against a failing project or show credentials.
- Avoid claiming: test accounts are USTP-verified; sample rows are persisted; live Realtime/RLS is proven by local tests; read state syncs to the web; every screen works at phone/small-window sizes; or the app is production-ready.

## 6. Visual Aids Checklist

- Use at least 24 pt body text in slides, high contrast, short labels, and one diagram per slide. Use the existing navy/amber palette as a reference (`src/main/resources/css/theme.css`).
- Draw the architecture, database relationship, OOP/class, and request-flow diagrams below. Label them **“implementation design in repository”**; label live Supabase status **“not verified in this checkout.”**
- In the live demo, use prepared test data and never include account credentials or private messages in slides/screenshots.

### Architecture diagram

```mermaid
flowchart LR
  person[Student]
  subgraph desktop[JavaFX desktop client]
    app[TatakSwapApplication]
    fxml[FXML shell and CSS]
    controller[TatakSwapController]
    gateways[Gateway interfaces]
    services[Auth / Listing / Message / Safety / Support services]
    helpers[SupabaseClient, AppConfig, TaskScope, NavigationService]
  end
  web[Separate Next.js web app]
  supabase[Supabase]
  auth[Auth]
  db[(PostgreSQL + RLS)]
  storage[Storage]
  realtime[Realtime]
  person --> app
  app --> fxml --> controller
  controller --> gateways --> services
  services --> helpers --> supabase
  web --> supabase
  supabase --> auth
  supabase --> db
  supabase --> storage
  supabase --> realtime
```

### Database relationship diagram

```mermaid
erDiagram
  AUTH_USERS ||--|| PROFILES : identifies
  PROFILES ||--o{ LISTINGS : owns
  PROFILES ||--o{ FAVORITES : saves
  LISTINGS ||--o{ FAVORITES : receives
  LISTINGS ||--o{ CONVERSATIONS : discusses
  PROFILES ||--o{ CONVERSATIONS : buyer_or_seller
  CONVERSATIONS ||--o{ MESSAGES : contains
  PROFILES ||--o{ MESSAGES : sends
  PROFILES ||--o{ USER_BLOCKS : blocks_or_is_blocked
  PROFILES ||--o{ USER_REPORTS : reports
  LISTINGS ||--o{ USER_REPORTS : may_be_reported
  PROFILES ||--o{ CONTACT_MESSAGES : optionally_submits
```

### OOP and service diagram

```mermaid
classDiagram
  Application <|-- TatakSwapApplication
  MarketplaceListingLoader <|-- ListingGateway
  ListingGateway <|.. ListingService
  AuthGateway <|.. AuthService
  MessageGateway <|.. MessageService
  SafetyGateway <|.. SafetyService
  SupportGateway <|.. SupportService
  TatakSwapController --> AuthGateway
  TatakSwapController --> ListingGateway
  TatakSwapController --> MessageGateway
  TatakSwapController --> SafetyGateway
  TatakSwapController --> SupportGateway
  TatakSwapController --> DialogService
  TatakSwapController --> NavigationService
  TatakSwapController --> TaskScope
```

There is no `BaseScreen` class in the current repository.

### Message send data-flow diagram

```mermaid
sequenceDiagram
  actor Buyer
  participant UI as TatakSwapController
  participant Safety as SafetyGateway / SafetyService
  participant Messages as MessageGateway / MessageService
  participant API as Supabase Auth + PostgREST
  participant DB as PostgreSQL with RLS
  Buyer->>UI: Open live listing and choose Message seller
  UI->>Safety: Check whether either user is blocked
  Safety->>API: RPC is_blocked_with
  API->>DB: Evaluate request and RLS
  UI->>Messages: Start or reuse conversation
  Messages->>API: Read listing and insert or find conversation
  API->>DB: Enforce participant/listing policies
  Buyer->>UI: Send message
  UI->>Safety: Check block state before sending
  UI->>Messages: Insert message
  Messages->>API: POST /rest/v1/messages
  API->>DB: Enforce sender and participant policies
  DB-->>UI: Message response
  DB-->>UI: Realtime event or later refresh
```

## 7. Q&A Defense Bank

### OOP and architecture

| Likely question | Short model answer | Evidence | Difficulty |
|---|---|---|---|
| What does the application class do? | It starts JavaFX, loads the FXML shell, installs CSS/navigation, and configures the stage. | `TatakSwapApplication.start`, `TatakSwapApplication.java:24-64` | Easy |
| Where is inheritance used? | `TatakSwapApplication` extends JavaFX `Application`. We do not have a shared inherited screen hierarchy. | `TatakSwapApplication.java:24` | Easy |
| Give an example of abstraction. | `ListingGateway` describes listing operations separately from `ListingService`, which performs Supabase work. | `ListingGateway.java`; `ListingService.java` | Easy |
| Give an example of polymorphism. | The controller stores and calls a `ListingGateway`; the concrete `ListingService` supplies the behavior. | `TatakSwapController.java:64-70`; `ListingService` declaration | Medium |
| What is encapsulated in the model? | Records keep listing/message fields as immutable components and expose accessor methods. | `model/Listing.java`; `model/ChatMessage.java` | Easy |
| Is the UI fully separated into screen classes? | No. `TatakSwapController` still builds most screens. We extracted a few helpers but have not completed a `BaseScreen` design. | `TatakSwapController.java`; `MessageBubble.java`; `REFACTOR_REPORT.md` | Medium |
| Why use a gateway interface? | It makes the controller depend on an operation contract and lets selected tests supply a fake listing loader. | `ListingGateway.java`; `TatakSwapControllerTest.java` | Medium |
| Is there a shared base class for Supabase HTTP handling? | No. Service classes still have their own request/status handling, so that is a refactoring opportunity. | `ListingService.java:355-360`; `MessageService.java:165-172` | Medium |

### Design and data flow

| Likely question | Short model answer | Evidence | Difficulty |
|---|---|---|---|
| How does sign-in reach Supabase? | `AuthService` posts to the password-token endpoint, then stores the returned tokens and user identity locally. | `AuthService.java:63-66, 122-152` | Easy |
| Does the app store a user’s password? | The shown session persistence stores access/refresh tokens and identity fields, not the password. | `AuthService.java:145-152` | Medium |
| How does listing photo upload work? | The service validates the photo, uploads it under the user’s folder, then creates the listing row. | `ListingValidation.java:42-70`; `ListingService.java:257-277` | Easy |
| What if listing creation fails after upload? | It tries to delete the uploaded object and rethrows the insertion failure. Cleanup failure is attached as a suppressed exception. | `ListingService.java:263-276` | Medium |
| How does browse pagination work? | It uses a page limit and offset, not a cursor. The controller requests 18 rows at a time. | `ListingService.java:50-69`; `TatakSwapController.java:673-678` | Easy |
| Which fields are searched? | The query searches title, description, category, and location with `ilike`, after cleaning certain PostgREST filter characters. | `ListingService.java:59-68` | Medium |
| How does the app avoid opening duplicate conversations? | It tries to create one; for a 409 it queries by listing and buyer and reuses the existing row. | `MessageService.java:39-57` | Medium |
| How are chat messages ordered? | The service fetches up to 100 newest rows, parses them, and reverses the list for chronological display. | `MessageService.java:126-132` | Easy |
| Is realtime the only way messages refresh? | No. The desktop also schedules periodic refreshes; the exact live channel behavior needs a configured project. | `SupabaseRealtimeClient.java`; `TatakSwapController.showChat` | Medium |

### Database and security

| Likely question | Short model answer | Evidence | Difficulty |
|---|---|---|---|
| What is RLS in simple terms? | The database checks who is making each request and only returns or changes rows allowed by policy. | `20261027000000_upgrade_legacy_schema.sql:326-386` | Easy |
| How does the database know the current user? | The policies compare the Supabase Auth identity, `auth.uid()`, with owner, buyer, seller, sender, or profile IDs. | Same migration; later safety migration | Medium |
| Can a user update another person’s listing by changing the UI? | The listing update policy is intended to require the caller’s ID to match `owner_id`; the live deployment still needs verification. | `20261027000000_upgrade_legacy_schema.sql:341-347` | Medium |
| Is the publishable key a secret? | It is intended for client use; access must be protected by Auth and RLS. We must never ship a service-role key or database password. | `AppConfig.java:26-32`; `config.example.properties:1-5` | Medium |
| Are the migrations definitely applied to production? | We cannot confirm that from this repository. We can only show what the SQL files define. | `supabase/migrations/`; `README.md:25-27` | Hard |
| Is this marketplace restricted to verified USTP emails? | No such restriction is established by the desktop email validation; it checks general email syntax. | `AuthService.java:68-73` | Medium |
| Are listing photos private? | The migration configures the bucket for public reads, while write operations are scoped to a user-ID folder. | `20261027000000_upgrade_legacy_schema.sql:388-417` | Medium |
| How does blocking affect messages? | The UI checks block state and later SQL policies also add block-aware read/send checks. Both the UI behavior and deployed policies need live verification. | `SafetyService.java:36-49`; `20261125000000_support_safety_listing_lifecycle.sql:175-193` | Hard |
| Are unread markers shared with the web client? | No. The desktop stores them locally; the schema does not define a shared read-state field. | `TatakSwapController.showMessages`; `DESKTOP_README.md:32` | Medium |

### Testing, error handling, limitations, and teamwork

| Likely question | Short model answer | Evidence | Difficulty |
|---|---|---|---|
| What did the test command verify? | `./mvnw test` ran 30 unit/controller tests and all passed. It did not contact a live Supabase project. | Maven output; `src/test/java/com/tatakswap/desktop/` | Easy |
| What tests cover timestamps and role labels? | `MessagePresentationTest` checks “today/yesterday/older” labels and buyer/seller wording. | `MessagePresentationTest.java:15-48` | Easy |
| What tests cover the UI gateway path? | The controller tests include fake listing-loader cases for rendered data and a failed-load state, but coverage is not comprehensive end-to-end coverage. | `TatakSwapControllerTest.java` | Medium |
| How are unexpected desktop errors handled? | `GlobalErrorHandler` logs uncaught exceptions and schedules a generic error alert. | `GlobalErrorHandler.java:19-43` | Medium |
| Does every failure show a detailed dialog? | No. Some screens use inline errors or retry; sign-out intentionally ignores a remote logout error after clearing local state. | `TatakSwapController.java`; `AuthService.java:154-167` | Hard |
| What happens when the backend is not configured? | The guest marketplace can use sample listings, but account actions, persistent favorites, upload, and messaging need a configured project. | `README.md:19-21`; `DESKTOP_README.md:28-32` | Easy |
| What is the biggest maintainability weakness? | The main JavaFX controller is very large and owns many screen concerns. | `TatakSwapController.java` (2,598 lines) | Easy |
| What is the largest integration risk? | We cannot verify the deployed migrations, RLS, Storage, Auth email/SMS delivery, or Realtime without the project and test accounts. | `MIGRATION_STATUS.md:35, 63` | Medium |
| Does the app automatically mark every expired listing as expired? | The code stores/validates expiry and excludes expired timestamps from marketplace reads; we should not claim a scheduled status update without evidence of a scheduler. | `ListingService.java:50-55`; lifecycle migration | Hard |
| What would you improve first? | Add automated live-like integration tests for policies and service requests, then split the controller into screen classes and verify the UI at target window sizes. | `TatakSwapController.java`; current test tree | Medium |
| What did each teammate contribute? | Each member should answer only with their actual commits/work log; the repository alone does not establish individual contributions. | Git history/team records, not inferred here | Hard |
| What would you do if a test account failed during the demo? | Stop the live flow, say the backend is unavailable, show the prepared recording and code-backed data flow, and avoid presenting the sample as live. | Demo plan; `docs/screenshots/desktop-preview.png` | Easy |

## 8. Honest Weaknesses and How to Present Them

| Weakness / known limitation | Truthful way to explain it | Planned improvement |
|---|---|---|
| One large controller handles most screens and events. | “The current JavaFX implementation concentrates view construction in `TatakSwapController`; it is a maintainability issue, not a feature we will claim is solved.” | Move one screen at a time into screen/controller classes with tests and lifecycle hooks. |
| No `BaseScreen` hierarchy or shared HTTP service base exists. | “We have gateway interfaces and a few reusable helpers, but did not complete the larger OOP refactor.” | Add screen abstractions only with behavior-preserving tests; centralize common status handling. |
| No live Supabase project or test accounts were provided for this audit. | “The service and policy code is present, but live authentication, RLS, storage and messaging are not verified here.” | Test a disposable Supabase project with separate buyer/seller accounts and verify every policy. |
| Tests do not exercise a live database or full UI journeys. | “All 30 local tests pass; that is useful unit-level evidence, not proof of end-to-end operation.” | Add integration tests for RLS and Storage, and automate JavaFX flows where feasible. |
| Responsive CSS exists, but visual behavior at every size has not been confirmed in this audit. | “The stage has width breakpoints and a 900×600 minimum; we still need manual verification at the supported sizes.” | Run a screenshot and interaction matrix at compact, medium, and wide widths. |
| Email syntax is checked, but USTP-only eligibility is not enforced by desktop validation. | “The product is campus-focused, but we cannot claim only verified USTP students can sign up.” | If required, implement and test a server-side eligibility/verification rule. |
| Desktop unread state is local and not synced with the web client. | “Unread markers are a local presentation feature, not shared read receipts.” | Add a server-side read-state schema and policies if synchronized receipts are a requirement. |
| Browser email callback links do not deep-link into the desktop app. | “Some confirmation/recovery flows rely on the configured OTP experience; browser callback links do not currently reopen the desktop session.” | Add and test a safe desktop deep-link or clearly document the OTP-only flow. |
| A migration contains a fixed admin allowlist entry. | “Admin authorization is represented in migration data; it needs environment-specific review before deployment.” | Move admin membership to controlled deployment configuration and document rotation/ownership. |
| Some checked-in documentation is historical and disagrees with current tests; the root README setup paragraph lists only the first three of six migrations. | “For current evidence, we rely on source and the latest Maven run; we would review all six ordered migrations before setup, rather than rely on an incomplete list.” | Keep migration instructions, verification notes, and test counts updated together. |
| Listing expiration logic has a stored expiry and database guard, but no verified scheduler in this audit. | “Expired timestamps are filtered; we will not promise a background job updates statuses automatically.” | Decide whether an explicit scheduled job is needed, then test lifecycle transitions. |

## 9. Individual Practice Plan

### Checklist for every member

- [ ] Rehearse your section with a timer; keep your part near the agreed equal time.
- [ ] Practice the handoff sentence and the first sentence after your teammate hands off.
- [ ] Learn the four system facts every speaker should defend: JavaFX + separate Next.js client; gateway/service split; one RLS rule; one unverified integration.
- [ ] Practice the demo on the exact computer, display resolution, and network expected for the defense.
- [ ] Rehearse the failure plan once: backend unavailable → explain honestly → show recording/screenshot → continue to the architecture diagram.
- [ ] For an unknown answer, say: “I’m not sure, but based on the code path I can show, …” Then separate what the code does from what you would need to test.
- [ ] Do not guess individual teammate contributions, production status, or external test results.

### Self-score card (copy and fill for each member)

| Rubric criterion | Max points | My score | Evidence / practice needed |
|---|---:|---:|---|
| Clarity & Organization | 10 | ___ | ___ |
| Content Knowledge | 15 | ___ | ___ |
| Technical Accuracy | 10 | ___ | ___ |
| Delivery & Communication | 7.5 | ___ | ___ |
| Use of Visual Aids | 7.5 | ___ | ___ |
| **Total** | **50** | **___** | ___ |

## 10. Delivery Tips for the Rubric

- **Clarity & Organization:** use the slide order as a story: need → users → design → data flow → demo → lessons. Give a one-sentence transition instead of restarting the presentation at each speaker.
- **Content Knowledge:** explain one concrete path deeply, such as a listing upload or message send. Use the class/table names in the cheat sheet, but define terms like RLS in everyday language.
- **Technical Accuracy:** distinguish “implemented in code,” “passed a local test,” and “verified against the live service.” Never substitute one for another.
- **Delivery & Communication:** make eye contact between points, speak slowly enough for the audience to follow file/class names, keep shoulders relaxed, and pause before answering difficult questions. If you do not know, say so and reason from evidence.
- **Use of Visual Aids:** keep diagrams readable from the back of the room, highlight one path at a time, and avoid screenshots containing personal information. During a failure, switch calmly to the prepared recording rather than waiting silently on a spinner.
- **Professional presentation:** wear clean, comfortable attire suitable for a formal class defense; test the screen share/projector and audio beforehand; keep water nearby and silence notifications.

### Five weakest areas to rehearse most

1. **Live Supabase proof:** Auth, migrations/RLS, Storage uploads, and Realtime still need rehearsed verification with buyer and seller accounts.
2. **OOP honesty:** explain the gateway interfaces and records clearly, while admitting that screens are not a `BaseScreen` hierarchy and the controller remains very large.
3. **Database permissions:** be ready to walk through one listing-owner policy and one conversation/message participant policy, without claiming the deployment is verified.
4. **Failure handling:** know what the app does when image upload, listing insert, block check, message send, or email confirmation fails.
5. **Demo and responsive limits:** practice the full demo and backup; do not promise untested small-window behavior or describe a static sample as live data.

### Claims not to make

- “Only verified USTP students can create accounts.” Desktop email validation accepts general email formats.
- “The live Supabase project is secure and all RLS rules are working.” The migrations define policies; the live deployment was not checked.
- “All app features are end-to-end tested.” The latest `./mvnw test` run covers 30 tests, not live Auth, RLS, Storage, email/SMS, or Realtime.
- “Messages and read receipts sync perfectly across desktop and web.” Desktop unread markers are local, and live Realtime is not verified.
- “Every layout works without overflow at every window size.” Responsive styles exist, but this audit did not verify every size or interaction visually.
- “Each screen has its own class,” “we use a `BaseScreen` hierarchy,” or “HTTP handling is centralized.” Those structures are not in the current code.
- “Listings are automatically marked expired by a scheduled background job.” The code and migrations show expiry timestamps, guards, filtering, and transitions, but no verified scheduler.
- “The project is production-ready.” Deployment configuration, email/SMS providers, migration state, policies, and operational behavior still require validation.
