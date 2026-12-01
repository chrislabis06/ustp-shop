# Self-Assessment: Tatak.Swap
## Grading Sheet
| Criterion | Weight | Max Pts | Evaluation Focus | Score | Remarks |
|---|---:|---:|---|---:|---|
| System Functionality | 50% | 25 | End-to-end flows, validation, errors, reliability | 18/25 | Most desktop flows have implementation, validation, and server-side policy code. The tests do not exercise live Supabase, and several important features have no service/UI integration tests. |
| Application of OOP Concepts | 25% | 12.5 | Encapsulation, inheritance, polymorphism, abstraction, relationships | 8.5/12.5 | Records, private service state, an injected loader interface, and service boundaries are present. Custom inheritance is nearly absent, and the 2,600-line controller centralizes too many responsibilities. |
| Code Quality & Structure | 15% | 7.5 | Modularity, naming, DRY, maintainability, tests/config | 4.5/7.5 | Packages separate UI, services, models, and utilities, and listing validation is reusable. The controller is oversized, several services use compressed/duplicated request code, and test coverage is narrow. |
| UI & Usability | 10% | 5 | Navigation, responsive layout, feedback, cohesion, accessibility | 3.5/5 | JavaFX uses a consistent navy/amber theme, wrapping layouts, loading/empty states, and navigation. Actual small/large-window rendering is not verified; the shared error dialog ignores its title and presents errors as information. |
| **GROUP TOTAL** | **100%** | **50** |  | **34.5/50** | **Conservative score: implementation is substantial, but external behavior and UI rendering are not demonstrated by the repository tests.** |

## Detailed Findings

### 1. System Functionality — 18/25
**Strengths:** JavaFX has separate auth, listing, messaging, safety, and support services (`src/main/java/com/tatakswap/desktop/service/`). `ListingValidation` checks required listing fields and image type/size (`ListingValidation.java#L17-L70`); `ListingService.createListing` validates, uploads, inserts, and attempts photo cleanup if insertion fails (`ListingService.java#L257-L297`). The first migration defines row-level policies for listings, favorites, conversations, messages, and storage (`supabase/migrations/20261027000000_upgrade_legacy_schema.sql#L341-L416`); later migrations add lifecycle and block/report rules (`20261125000000_support_safety_listing_lifecycle.sql#L11-L48`, `#L90-L155`).

**Weaknesses:** `./mvnw test` verifies unit/presentation behavior, but no test runs authenticated Supabase requests or validates the deployed schema, storage bucket, RLS, email/SMS delivery, or Realtime. In the separate web client, `app/listings/new/page.tsx#L18-L82` handles returned Supabase errors but has no outer `try/finally`; a thrown network error can leave the submit state busy without inline feedback. The desktop's shared `showDialog` discards its `title` parameter and always constructs an informational alert (`TatakSwapController.java#L2595-L2596`).

**Why this score:** Source and migrations cover most requested flows, and relevant validation/tests exist. The score is held below the midpoint-plus range because end-to-end operation against Supabase is explicitly unverified and coverage does not test several critical mutations.

### 2. Application of OOP Concepts — 8.5/12.5
**Strengths:** Immutable record models include `Listing`, `Conversation`, `ChatMessage`, `Profile`, `SafetyReport`, and `SupportInquiry` (`src/main/java/com/tatakswap/desktop/model/`). Service state is private, for example `AuthService`'s client, mapper, and Preferences (`AuthService.java#L16-L21`). `MarketplaceListingLoader` abstracts marketplace reads, and `ListingService` implements it (`MarketplaceListingLoader.java#L8-L17`; `ListingService.java#L23-L33`); the controller accepts the interface and tests inject a fake implementation (`TatakSwapController.java#L98-L106`; `TatakSwapControllerTest.java#L82-L104`). `TatakSwapApplication` extends JavaFX `Application`, and methods override framework hooks (`TatakSwapApplication.java#L24-L26`).

**Weaknesses:** The only clear application-level inheritance hierarchy is the JavaFX entry point extending the framework class. There are no domain abstract classes, and auth/message/safety services are constructed as concrete fields in the controller rather than represented by replaceable interfaces (`TatakSwapController.java#L59-L65`). The controller mixes navigation, view construction, validation, service calls, and asynchronous lifecycle handling.

**Why this score:** Encapsulation, records, composition, and one useful service interface show sound fundamentals. Inheritance and broader polymorphic design are mostly superficial or absent, so a higher OOP score is not justified.

### 3. Code Quality & Structure — 4.5/7.5
**Strengths:** Java code is grouped into `model`, `service`, `ui`, and `util`; configuration is separated into `AppConfig`, HTTP construction into `SupabaseClient`, and validation into `ListingValidation`. Listing mutations check ownership and response state (`ListingService.java#L199-L235`, `#L257-L317`), and the global handler logs uncaught failures (`GlobalErrorHandler.java#L19-L44`). Configuration examples use placeholders rather than source-embedded Supabase keys (`config.example.properties#L1-L5`, `.env.example#L1-L6`).

**Weaknesses:** `TatakSwapController.java` is approximately 2,600 lines and builds most screens and workflows in one class. Several services duplicate low-level HTTP/status handling; parts of `ListingService` and `SafetyService` are densely compressed. Test coverage is 27 tests with no repository evidence of coverage measurement or UI/service integration for favorites, block/report, account mutations, or real network failures. The migrations and README hard-code an admin email (`supabase/migrations/20261027000000_upgrade_legacy_schema.sql#L23-L30`; `README.md#L16`); that is configuration, not a Supabase key, but it couples deployment to one account.

**Why this score:** Packages and extracted helpers provide a maintainable base, but the controller size, uneven formatting, duplicated request patterns, and limited test surface create material maintenance risk.

### 4. UI & Usability — 3.5/5
**Strengths:** JavaFX uses reusable visual styles, a navy/amber palette, responsive breakpoints, and a wrapping listing `FlowPane` (`src/main/resources/css/theme.css#L5-L16`, `#L185-L210`, `#L288-L315`; `TatakSwapApplication.java#L63-L108`). The desktop inbox and conversation have fixed-height rows, empty/loading states, chat bubbles, a scroll pane, role labels, and a bounded multiline composer (`TatakSwapController.java#L1540-L1589`, `#L1785-L1839`, `#L1826-L1839`). The web client also has labeled auth fields, alert roles, and responsive Tailwind layouts (`app/auth/auth-experience.tsx#L151-L184`; `app/listings/new/page.tsx#L84-L109`).

**Weaknesses:** No screenshot or manual run against multiple window sizes was performed. The desktop stage has a 900×600 minimum (`TatakSwapApplication.java#L43-L58`), so genuinely smaller windows are not supported by the configured minimum. `showDialog` does not use its title and labels every failure as informational (`TatakSwapController.java#L2595-L2596`). The web client is not at feature parity: its inbox shows only participant, listing, and “Open” (`app/messages/page.tsx#L28-L36`), while its chat uses locale date strings and has no visible role-aware block/report controls (`app/messages/[id]/chat-room.tsx#L108-L119`).

**Why this score:** The desktop layouts and styling are thoughtfully implemented, but responsive behavior is inferred from code rather than visually verified, accessibility coverage is incomplete, and feedback/parity issues remain.

## Feature Checklist (Criterion 1)
| Feature | Status | Evidence | Notes |
|---|---|---|---|
| Sign up / sign in | Partial | `AuthService.signUp/signIn` (`src/main/java/com/tatakswap/desktop/service/AuthService.java#L63-L73`, `#L122-L143`); UI validation (`TatakSwapController.java#L1139-L1167`) | Email/password, phone sign-in, OTP, recovery, session refresh, and sign-out are implemented. Auth provider, confirmation delivery, and session behavior against a configured project are not verified; desktop accepts general valid email addresses, not only USTP addresses. |
| Browse listings | Partial | `TatakSwapController.showMarketplace` (`TatakSwapController.java#L554-L747`); `ListingService.loadPublicListings/publicListingsPath` (`ListingService.java#L36-L69`) | Includes sample preview, paged loading, filtering, and error state; live listing queries and RLS results are not verified. |
| Search / category filter | Partial | `TatakSwapController.java#L606-L646`; `ListingService.java#L50-L69`; tests `ListingServiceTest.java#L109-L120` | Local sample filtering and server-side query construction have tests; live filter behavior is not verified. |
| Post listing with photo | Partial | Form and validation (`TatakSwapController.java#L1655-L1750`); `ListingValidation.java#L17-L70`; upload/insert (`ListingService.java#L257-L317`, `#L336-L345`) | Field constraints, 5 MB JPG/PNG/WebP validation, Storage upload, and failed-insert cleanup are present. Actual Storage permissions and listing creation are not verified. |
| My listings / archive / sold | Partial | `ListingService.loadOwnListings/filterOwnListings/setListingStatus/renewListing` (`ListingService.java#L157-L197`, `#L224-L235`); account tabs (`TatakSwapController.java#L1496-L1516`) | Active, archived, sold, expired, delete, and relist code paths exist. Live policy enforcement and transitions are not exercised. |
| Messaging | Partial | `MessageService` (`MessageService.java#L25-L100`, `#L126-L171`); chat UI and refresh (`TatakSwapController.java#L1785-L2025`) | History, send, retry, block checks, Realtime, polling fallback, and optimistic bubbles are implemented. Live Realtime, RLS, and delivery are not verified; desktop loads at most 100 messages per request (`MessageService.java#L126-L132`). |
| Favorites | Partial | `ListingService.loadFavorites/toggleFavorite` (`ListingService.java#L131-L144`); marketplace state (`TatakSwapController.java#L589-L604`) | Persistence path exists for live listing IDs; sample IDs are intentionally not persistable. No favorite mutation integration test or live confirmation. |
| Block / report | Partial | `SafetyService` (`SafetyService.java#L22-L65`); dialog/actions (`TatakSwapController.java#L1020-L1073`, `#L1812-L1819`); RLS (`20261125000000_support_safety_listing_lifecycle.sql#L131-L155`, `#L175-L193`) | Validates report target/reason, supports block/unblock, and applies role-aware copy. Actual authorization and UI flows against Supabase are not verified. |
| Account / profile | Partial | `ListingService.loadProfile/updateProfile` (`ListingService.java#L146-L155`); session management (`AuthService.java#L42-L60`, `#L154-L175`); account screen (`TatakSwapController.java#L1400-L1526`) | Profile, saved items, and listing management code exists. Data reads/updates and sign-out revocation are not live-tested; remote logout failure is intentionally ignored after local session clearing (`AuthService.java#L154-L167`). |

## OOP Evidence (Criterion 2)
| Concept | Where used (classes) | Quality (Strong/Adequate/Weak) |
|---|---|---|
| Encapsulation / immutable data | `AuthService`, `AppConfig`, `Listing`, `Conversation`, `ChatMessage`, `Profile`, `SafetyReport`, `SupportInquiry` | Adequate |
| Inheritance | `TatakSwapApplication extends javafx.application.Application` | Weak |
| Polymorphism | `ListingService implements MarketplaceListingLoader`; controller accepts the interface; `SupabaseRealtimeClient implements AutoCloseable` and provides a `WebSocket.Listener` | Adequate |
| Abstraction | `MarketplaceListingLoader` | Adequate |
| Composition / dependency | `TatakSwapController` owns service instances and `NavigationService`; services depend on `SupabaseClient` and utility validators | Adequate |
| Domain class relationships | Records carry listing, conversation, participant, and message identifiers; relations are primarily represented by IDs rather than object references | Weak |

## Test Results
**Command run:** `./mvnw test`  
**Result:** BUILD SUCCESS — 27 tests run, 27 passed, 0 failed, 0 errors, 0 skipped.  
The suite includes service helper/payload tests, validation/config tests, presentation tests, and three JavaFX controller tests. It does not connect to Supabase or establish live integration coverage.

## Top 10 Fixes to Raise the Score
1. Make `TatakSwapController.showDialog` apply the supplied title and use error/confirmation alert types appropriately — `src/main/java/com/tatakswap/desktop/ui/TatakSwapController.java#L2595-L2596` — improves Functionality and UI; small effort.
2. Add mocked-HTTP integration tests for auth, listing creation/update, favorites, messaging, block/report, and error responses — `src/test/java/com/tatakswap/desktop/` — improves Functionality; medium effort.
3. Split the 2,600-line controller into screen controllers/presenters and share reusable form/dialog components — `src/main/java/com/tatakswap/desktop/ui/TatakSwapController.java` — improves Code Quality and OOP; large effort.
4. Catch thrown network errors and always restore busy state in the web listing/favorite flows — `app/listings/new/page.tsx#L18-L82`, `app/marketplace.tsx#L42-L66` — improves Functionality and UI; small effort.
5. Add an explicit and server-enforced USTP eligibility policy if this is meant to be a campus-only marketplace — `src/main/java/com/tatakswap/desktop/service/AuthService.java#L63-L73`, `app/auth/auth-experience.tsx#L186-L199`, and the relevant migration — improves Functionality; medium effort.
6. Inject a shared request/client abstraction into services and standardize status parsing, timeouts, and actionable error messages — `src/main/java/com/tatakswap/desktop/service/`, `src/main/java/com/tatakswap/desktop/util/SupabaseClient.java` — improves Code Quality and Functionality; medium effort.
7. Bound remote image response bytes before buffering, in addition to the current downsampled decode — `src/main/java/com/tatakswap/desktop/util/ImageCache.java#L62-L85`, `#L89-L108` — improves reliability/performance; medium effort.
8. Add JavaFX UI smoke/snapshot checks at the supported minimum, compact, and maximized sizes; reconsider the 900×600 floor — `TatakSwapApplication.java#L43-L63`, `theme.css#L288-L315` — improves UI; medium effort.
9. Bring the web inbox/chat up to the desktop presentation and safety-action level, or clearly scope which client is the supported application — `app/messages/page.tsx#L28-L36`, `app/messages/[id]/chat-room.tsx#L108-L119` — improves UI and consistency; medium effort.
10. Move the admin allowlist identity out of the committed migration/README and document deployment-specific setup without publishing a personal account address — `supabase/migrations/20261027000000_upgrade_legacy_schema.sql#L23-L30`, `README.md#L16` — improves maintainability/configuration; small effort.

## Not Verified / Assumptions
- The project has a JavaFX desktop client and a separate Next.js web client (`DESKTOP_README.md#L1-L13`). Feature checklist statuses describe code paths present in the repository, not a live deployment.
- Supabase project configuration, applied migration state, RLS behavior, Storage uploads/deletes, Realtime subscriptions, Auth email/SMS delivery, and real multi-user workflows were not verified.
- No manual visual inspection or automated screenshot comparison was performed at small or maximized window sizes.
- `./mvnw test` was run; the web `npm run lint` and `npm run build` scripts were not run, and there is no web test script in `package.json#L5-L10`.
- `.env.local` is present in the workspace tree and ignored by `.gitignore#L34-L36`; its values were not opened, so whether it contains valid project credentials is not verified. No publishable key or service-role key was read or reproduced in this report.
- `README.md#L16` and the migration contain a fixed admin email allowlist entry. It is not a credential, but is deployment-specific and should be reviewed before sharing/deploying.
- **Proposed total: 34.5/50. Biggest risks to the grade: (1) no live Supabase end-to-end evidence, (2) the oversized controller and limited integration tests, and (3) unverified responsive rendering plus inconsistent error feedback/client behavior.**
