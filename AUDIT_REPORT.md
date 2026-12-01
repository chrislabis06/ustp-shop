# Tatak.Swap Pre-Deployment Audit

**Scope:** Repository inspection of the JavaFX desktop marketplace and its local source/configuration artifacts. The checkout also contains a separate preserved Next.js application. No project code was changed. The Maven tests were run; a current desktop GUI launch and live Supabase behavior could not be verified in this environment.

## 1. Executive summary

**Readiness: 38/100 — NO-GO for a public student release.** The codebase has a functional-looking desktop client and a migration that defines useful RLS policies, but USTP membership is not enforced, local session tokens are stored in Java Preferences, legal consent has no real policy documents, the contact form does not deliver messages, and the backend/package/runtime configuration has not been verified against production. These leave material access, privacy, support, and release risks.

Top five risks:

1. Anyone able to register with the configured Supabase project can use the client; no official USTP domain restriction appears in the desktop validation or checked-in migration.
2. Access and refresh tokens persist in Java Preferences without app-level encryption.
3. The actual Supabase project, applied RLS/storage policies, email/SMS configuration, and production limits are unverified.
4. The signup terms checkbox points to no Terms or Privacy document, and the repository has no such policy documents.
5. The contact form only opens the user's local mail application; it cannot confirm delivery or serve as a reliable support channel.

No code-level BLOCKER was proven from repository evidence alone. Several release-critical runtime/backend controls remain unverified; that uncertainty is part of the NO-GO decision.

## 2. Project map

### Stack and architecture

- **Desktop target:** Maven wrapper project `com.tatakswap:tatak-swap-desktop` version `1.0.0`; compiler release 21; JavaFX `21.0.6`; JavaFX controls/FXML/Swing, Jackson Databind `2.18.3`, WebP ImageIO `0.1.6`, JUnit Jupiter `5.11.4`. See `pom.xml:3-16`.
- **Module and entry point:** `module-info.java` requires JavaFX controls/FXML/Swing, `java.net.http`, `java.prefs`, `java.desktop`, logging and Jackson (`src/main/java/module-info.java:1-17`). Entry point is `TatakSwapApplication`, which loads `main.fxml`, the shared theme, and the stage (`src/main/java/com/tatakswap/desktop/TatakSwapApplication.java:22-49`).
- **UI:** FXML shell `src/main/resources/fxml/main.fxml` is controlled by `TatakSwapController`; reusable content header FXML `content-page.fxml` is controlled by `ContentPageController`. Most screens and controls are built in the very large `TatakSwapController.java`; shared styling is `src/main/resources/css/theme.css`.
- **Services/models:** `AuthService`, `ListingService`, `MessageService`, and `SupabaseRealtimeClient`; models are `Listing`, `Profile`, `Conversation`, `ChatMessage`, and `AdminAccount` under `src/main/java/com/tatakswap/desktop/model`.
- **Data path:** Direct Supabase HTTP calls via Java `HttpClient`, REST/PostgREST, GoTrue Auth endpoints, Storage REST, and Phoenix Realtime WebSocket; Jackson parses JSON. No Supabase Java SDK or JDBC is used (`SupabaseClient.java:14-20,35-70`; service implementations above).
- **Configuration:** Environment variables `NEXT_PUBLIC_SUPABASE_URL` and `NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY` (legacy anon variable accepted) override `config.properties` in the working directory or `~/.tatakswap/config.properties` (`AppConfig.java:13-33,44-50`). `.gitignore:22,34-36` excludes `config.properties` and `.env*` except `.env.example`. Example files contain placeholders only. A targeted source scan found no service-role key/token pattern; no real secret is reproduced here. `.git` metadata is absent, so whether secrets were committed historically is **UNVERIFIED**.
- **Database artifacts:** Two Supabase SQL migrations are present in `supabase/migrations/`; the first upgrades a legacy schema, creates profile/favorite/access policies, a public listing image bucket and message Realtime publication. The second makes listing size optional. Applying these to the configured project has not been verified.
- **Resources:** JavaFX CSS and FXML plus five images are under `src/main/resources`. No `src/main/resources/fonts` directory or Inter font files exist, although the app attempts to load those paths and CSS names Inter (`TatakSwapApplication.java:84-87`; `theme.css:1-3`). No bundled legal docs were found.
- **Second application:** The repository also has a Next.js 16.3.6/React 19 web application (`package.json:1-31`) with its own `app/`, Supabase client/server helpers, and `app/preview/` route. Desktop-specific conclusions below do not assume the web app is the deployed target. Root docs still describe desktop Guest Preview even though that JavaFX view was removed.
- **Build/packaging:** `./mvnw test` passed in this audit. Maven has a `desktop-package` profile that copies runtime dependencies (`pom.xml:18-30`). A macOS DMG script uses `jpackage`; Windows packaging is manual documentation only (`scripts/package-macos.sh:7-34`; `DESKTOP_README.md:32-42`). No CI workflow was found. A clean-checkout build was not verifiable because this checkout lacks `.git` metadata.

### Screens and user flows found

- Landing/welcome with About, Services, Contact form, and footer are composed by `TatakSwapController.showWelcome()` (`TatakSwapController.java:135-300`). About/Services/Contact are scroll targets, not separate routes.
- Sign-in, create account, email verification, forgot/recovery code and password reset, optional phone OTP, and logout are in `showAuth()` and `AuthService` (`TatakSwapController.java:772-1010`; `AuthService.java:55-108,142-159`).
- Marketplace browse, text search, category chips, refresh, listing cards and detail view; favorites/saved items; listing creation/photo upload; profile/account and active/archived listing tabs; conversations and chat; and a read-only admin screen are implemented (`TatakSwapController.java:449-759,1015-1310,1337-1459,1491-1593`).
- JavaFX Guest Preview is absent from current controller/FXML routes. The preserved web app still contains `app/preview/`, and README files still mention desktop Guest Preview.
- No implemented report/block flow, seller verification, sold status, listing expiry, notifications, edit-listing form, or listing deletion was found. “Archive” is the available owner listing state change.

## 3. Scorecard

| Area | Score (1–5) | Justification |
|---|---:|---|
| A. Security | 2 | Publishable key handling and RLS migration are sensible, but USTP eligibility is open, tokens persist unencrypted, transport accepts HTTP, and live policies are unverified. |
| B. Functional completeness | 2 | Core marketplace/auth/chat paths exist; several expected trading, safety, support, and moderation workflows are absent or partial. |
| C. Reliability | 3 | Most network work is off the FX thread and timeouts exist; fallback/error handling and production runtime behavior need verification. |
| D. UI/UX | 2 | Shared styling and responsive mechanisms exist, but required sizes/auth fit/accessibility cannot be visually verified in this environment. |
| E. Performance | 3 | Images load asynchronously and are downscaled; listing/message retrieval is unpaginated or broadly capped and chat polls frequently. |
| F. Maintainability | 2 | Services are separated, but one controller contains most UI/flows; only two narrow unit-test classes exist and docs conflict. |
| G. Deployment | 2 | macOS packaging script exists, but signing, notarization, Windows automation, CI, clean-install verification, and production configuration are incomplete/unverified. |
| H. Legal/privacy | 1 | No ToS/privacy docs or real consent links; profile names are publicly readable under the migration policy. |
| I. Operations/support | 1 | Local log file exists, but no production telemetry/rotation, verified support delivery, incident plan, or moderation workflow was found. |

## 4. Findings (severity order)

| ID | Severity | Area | Finding | Evidence | Impact | Recommended fix | Effort |
|---|---|---|---|---|---|---|---|
| F-01 | HIGH | A | Registration accepts any syntactically valid email; no official USTP domain check is present. The checked-in migration also contains no domain allowlist policy or trigger. | `TatakSwapController.java:831-839`; `AuthService.java:59-60,110-118`; migration `20261027000000_upgrade_legacy_schema.sql:333-386` | Non-USTP users can create accounts and participate if Supabase allows signups. | Enforce approved USTP domains in a server-side Auth hook/trigger or equivalent backend policy, then test bypass via direct Auth API. Decide how phone-only auth proves affiliation. | M |
| F-02 | HIGH | A | Session access and refresh tokens are persisted in Java Preferences as ordinary strings; the app does not use an OS credential vault or application encryption. | `AuthService.java:13,18,34-41,133-140`; storage approach also described in `DESKTOP_README.md:20` | Local profile access or malware may recover reusable bearer credentials. | Store refresh credentials in macOS Keychain/Windows Credential Manager; minimize access-token persistence and document shared-device logout. | M |
| F-03 | HIGH | A/G | Supabase HTTP URL is accepted from environment/properties without requiring HTTPS; `SupabaseClient` sends bearer credentials to the configured URI. | `AppConfig.java:13-33`; `SupabaseClient.java:62-70`; WebSocket URL conversion also permits `http`→`ws` at `SupabaseRealtimeClient.java:112-115` | A misconfigured or modified endpoint can expose credentials and user data over plaintext transport. | Validate URI scheme as HTTPS at config load and WSS for Realtime; reject non-TLS endpoints except explicit test-only mode. | S |
| F-04 | HIGH | A | Password strength is enforced in JavaFX signup UI only. AuthService forwards the password without local rule enforcement, and no password policy can be confirmed from the checked-in SQL. Supabase-side Auth settings are external. | `TatakSwapController.java:831-839,1638-1639`; `AuthService.java:59-60,110-118`; `README.md:18` | Direct API clients can bypass client-side complexity rules; actual server policy is unknown. | Set and verify Supabase Auth password policy and breach checks; confirm server-side length/strength policy and test direct API signup. | S |
| F-05 | HIGH | G/H | Signup presents a Terms/Privacy checkbox but the control is plain text, has no links/actions, and no policy documents exist in the repository. | `TatakSwapController.java:807,831-839`; repository file inventory (no Terms/Privacy documents) | Users cannot inspect what they consent to; collection, retention, deletion, and privacy disclosures are missing. | Publish versioned Terms and Privacy Notice; link them from the checkbox and record consent/version/time as appropriate before release. Obtain Philippine privacy/legal review. | M |
| F-06 | HIGH | B/I | Contact “Send Now” validates fields then opens a `mailto:` URL in the user's local mail client. It does not submit to a service or verify message delivery. | `TatakSwapController.java:251-265` | Support requests can be lost or never sent; product copy may imply delivery that does not occur. | Route to a monitored support endpoint or clearly present the email address and explain that the user's mail app must send the message. Set up ownership and response monitoring. | M |
| F-07 | HIGH | A | Backend project state is not verified: RLS/storage policies, email/SMS providers/templates, URL allowlists, rate limits, quotas, and the migration's successful application are outside this checkout. | Migration defines intended policies at `20261027000000_upgrade_legacy_schema.sql:326-426`; `README.md:15-18,25-27`; `MIGRATION_STATUS.md:35,63` | A code audit cannot establish that production requests are authorized or that authentication/upload/recovery work. | Run a pre-release Supabase review using a least-privilege anon key and separate student/admin accounts; test every RLS policy, bucket rule, email/SMS flow, and backup/restore. | M |
| F-08 | HIGH | A/H | The migration grants public SELECT on all profile rows (`using (true)`). The client currently selects only id/name, but a public API client can request every selectable profile column, including timestamps. | `20261027000000_upgrade_legacy_schema.sql:14-19,333-337`; desktop query at `ListingService.java:49-51` | Names/profile metadata are globally enumerable; this exceeds the client’s narrow read needs. | Replace table-wide public read with a minimal public seller projection/view or expose only fields required by active listings; verify anon access against the deployed schema. | M |
| F-09 | HIGH | A | The app’s sign-in and listing error paths can display backend response bodies/messages directly; listing upload includes raw response body and generic dialogs ignore their title argument. | `ListingService.java:141-145,165-169`; `TatakSwapController.java:1303-1307,1933-1935` | Backend details may expose implementation/validation data and create confusing or overly technical user messages. | Map HTTP status/error codes to safe user text; retain redacted diagnostic detail in logs, not modal UI. | S |
| F-10 | MEDIUM | A/F | Jackson Databind is pinned to `2.18.3`. NVD records 2026 issues affecting earlier 2.18.x versions, including versions before 2.18.8/2.18.9. Current code appears to use tree parsing rather than the vulnerable polymorphic/annotated bean paths, so exploitability is not demonstrated; no dependency scanner/SBOM is configured. | `pom.xml:9`; `AuthService.java:17`, `ListingService.java:30` use `ObjectMapper`; examples: [NVD CVE-2026-54512](https://nvd.nist.gov/vuln/detail/cve-2026-54512), [NVD CVE-2026-54515](https://nvd.nist.gov/vuln/detail/cve-2026-54515) | A future deserialization change or transitive component can introduce exposure; dependency status is not continuously checked. | Upgrade to a currently patched compatible Jackson release and add Maven/Node dependency scanning. Confirm exact affected-code preconditions as part of the upgrade. | S |
| F-11 | MEDIUM | B | Core campus marketplace safety flows are missing: there is no report/block user/listing action, seller verification, prohibited-item workflow, listing expiry, or mark-as-sold state. Current owner action archives a listing. | `TatakSwapController.java:746-759,1072-1094`; migration listing status policies/columns at `20261027000000_upgrade_legacy_schema.sql:339-347`; no corresponding UI handlers found | Scams and prohibited content have no in-app escalation; archived items do not communicate whether a sale completed. | Define permitted items and safety policy; add report/moderation queue, block behavior, verified-affiliation process, expiry, and explicit sold state. | L |
| F-12 | MEDIUM | B/E | Marketplace listing retrieval has no page/limit parameter; messages are capped at 100 per conversation, while latest-message lookup requests up to 5,000 rows. | `ListingService.java:37-55`; `MessageService.java:109-124` | Large marketplaces/conversation histories increase payload, memory, latency and may omit older/newer expected data. | Add cursor/page-based retrieval, incremental chat history loading, and server-side ordering/index review at expected scale. | M |
| F-13 | MEDIUM | B/D | With missing Supabase configuration, the marketplace silently displays six hard-coded listings and fictional seller names as normal cards. | `TatakSwapController.java:69-75,1626-1628`; fallback status at `:90-91,1595-1598` | Users can mistake examples for real listings and contact/favorite actions behave differently. | Make demo mode unmistakable and disable transactional actions for sample records; use empty-state messaging in production builds. | S |
| F-14 | MEDIUM | B | Admin dashboard code exists but no current navigation control or FXML action invokes `showAdmin`; its only code occurrence is the method declaration and service calls. Admin list is also seeded with one literal address in migration. | `TatakSwapController.java:1491-1529`; migration `20261027000000_upgrade_legacy_schema.sql:23-30`; no menu action references `showAdmin` | Intended moderators may be unable to reach the dashboard; fixed operator provisioning is brittle. | Add a deliberate admin entry point gated by the server RPC, and define an audited admin provisioning process rather than editing a personal-email seed. | S |
| F-15 | MEDIUM | G | Only macOS DMG packaging is automated; Windows instructions are manual. No code-signing/notarization, release CI, or packaged-app install/upgrade test is present. | `scripts/package-macos.sh:1-36`; `DESKTOP_README.md:32-42`; no CI workflow found | Users may receive unsigned/untrusted installers or inconsistent platform artifacts; startup/resource behavior can differ from IDE. | Add reproducible per-OS packaging CI, sign/notarize macOS builds, sign Windows installer, and test install/upgrade on clean machines. | L |
| F-16 | MEDIUM | D/G | The stage requires at least 900×600 and auth scales a fixed 1000×720 card to the content area. Layout at the requested four sizes was not visually verified; current environment has no JavaFX screen. | `TatakSwapApplication.java:28-43`; auth sizing `TatakSwapController.java:980-1000`; scroll bypass in `showScreen()` at `:1777-1805` | The 900×600 create-account form may clip or become too small despite having no scroll pane. | Run screenshot/manual checks at 1920×1080, 1366×768, 1024×700, and 900×600, both auth modes; confirm focus, readable scale and no scrollbar. | S |
| F-17 | MEDIUM | D | Inter is requested by CSS and load code, but no font assets exist at the paths loaded; loading silently skips missing resources. | `TatakSwapApplication.java:25,84-87`; `theme.css:1-3`; resource inventory has no `fonts/` | Typography varies by host OS, reducing visual consistency and potentially changing wrapping/clipping. | Bundle a properly licensed font or remove the unavailable font name and visually test fallback metrics. | S |
| F-18 | MEDIUM | F | The primary JavaFX controller combines screen construction, validation, navigation, async orchestration, and service calls in a 1,900+ line class. | `TatakSwapController.java` methods `showWelcome` (`:135`), `showMarketplace` (`:449`), `showAuth` (`:772`), listing/chat/admin flows (`:1015-1593`) | Changes to unrelated flows are difficult to isolate and regression-test. | Split screen controllers/view models and move contact/listing/auth validation and orchestration behind testable interfaces. | L |
| F-19 | MEDIUM | F/G | Documentation is inconsistent with the current desktop source: README says Guest Preview is present, DESKTOP_README advertises it, and snapshot docs list a `preview` route; current controller has no such JavaFX route. Migration status also claims there are no test sources, despite two present test classes. | `README.md:47-51`; `DESKTOP_README.md:26,30,54`; `MIGRATION_STATUS.md:10,30,58`; current `TatakSwapController.java` route dispatch at `:76-91`; tests under `src/test/java` | Operators may follow unavailable workflows or rely on inaccurate test/runtime claims. The independent web app still has `app/preview/`. | Update docs and screenshots to distinguish desktop from preserved web app; remove stale desktop preview instructions and refresh verification statements. | S |
| F-20 | MEDIUM | C | `GlobalErrorHandler` appends to one log file with no rotation/size cap. Many user-facing catch blocks surface raw exception messages; the global handler only catches uncaught errors. | `GlobalErrorHandler.java:19-29,31-44`; examples `TatakSwapController.java:1303-1307,1381-1384,1523-1526` | Logs can grow indefinitely and user diagnostics vary by backend response; sensitive data exposure in logs has not been assessed. | Add rotating bounded logs, structured redaction, severity levels, and consistent error mapping. Audit log output with realistic errors before release. | S |
| F-21 | MEDIUM | B/C | Signup's button action is assigned twice; the later handler replaces the earlier handler. The effective handler skips the earlier pending/disabled button and inline error path and does not apply its additional “at least one letter” name check. | `TatakSwapController.java:831-839,946` | Users can submit repeatedly while the network request runs and see inconsistent validation/error behavior. | Keep one signup action handler, combine validation in one method, disable/re-enable the button on every outcome, and test duplicate-submit behavior. | S |
| F-22 | MEDIUM | A | Message length is checked in the JavaFX chat UI, but `MessageService.sendMessage` accepts and sends arbitrary body length; the checked-in migration adds no message-size constraint. | `TatakSwapController.java:1387-1391`; `MessageService.java:136-147`; migration `20261027000000_upgrade_legacy_schema.sql:370-386` | Direct clients can bypass the 4,000-character UI limit and submit oversized message rows. | Enforce body length in the service and with a database constraint or RPC validation; set an abuse/rate policy. | S |
| F-23 | LOW | F | Tests cover only `ListingValidation` and `MessageService.parseMessages`; no UI, Auth, HTTP contract, RLS integration, packaging, or end-to-end tests are present. `./mvnw -q test` passed during this audit. | `src/test/java/com/tatakswap/desktop/util/ListingValidationTest.java`; `src/test/java/com/tatakswap/desktop/service/MessageServiceTest.java`; test run result | Most release flows and service error conditions can regress undetected. | Add mocked HTTP/service tests, UI smoke tests, and staged-project integration checks. | M |
| F-24 | LOW | E | `ImageCache` keeps successful images in a static unbounded map; images are resized to at most 1600 px but not to actual card display size. | `ImageCache.java:22-27,30-43,73-90` | Long sessions browsing many unique images may retain substantial heap. | Bound cache by bytes/entries, evict on navigation, and decode to display-appropriate dimensions. | M |

## 5. Feature completeness matrix

Statuses describe code present in this checkout, not live backend verification.

| Flow | Status | Evidence / limitation |
|---|---|---|
| Landing/About/Services | WORKING | `TatakSwapController.showWelcome()` builds sections (`:135-221`). Runtime visual test pending. |
| Contact form | PARTIAL | Inline validation and mailto composition; only launches local mail client (`:251-265`). |
| Sign in | PARTIAL | GoTrue email/phone-password request and client validation exist (`AuthService.java:55-56`; controller `:816-824`); backend configuration and end-to-end success unverified. |
| Registration | PARTIAL | UI validates name/email/password/terms, sends signup (`TatakSwapController.java:831-839`); no USTP-domain restriction and server policy unknown. |
| Email verification | PARTIAL | OTP verify/resend flows exist (`AuthService.java:69-79`; controller `:844-864`); template/provider unverified. |
| Forgot/reset password | PARTIAL | Recovery code, verification and password update exist (`AuthService.java:63-67,75-86`; controller `:944-946`); real email template/config unverified. |
| Phone OTP | PARTIAL | Service/UI exists (`AuthService.java:89-99`; controller `:893-913`); SMS provider and affiliation checks unverified. |
| Logout | WORKING | Local session keys are removed; remote revoke is best-effort async (`AuthService.java:142-159`). |
| Marketplace browse | PARTIAL | Live active listings or local samples (`ListingService.java:37-55`; controller `:1595-1628`); no pagination, live backend unverified. |
| Search/category filters | WORKING | In-memory matching and category selection (`TatakSwapController.java:518-538`). |
| Listing card/detail | PARTIAL | Cards/detail and seller messaging path exist (`TatakSwapController.java:575-759`); no live integration test. |
| Favorites | PARTIAL | Authenticated read/save/remove exists (`ListingService.java:58-71`); depends on deployed RLS. |
| Create listing/image upload | PARTIAL | Client/service validation, Storage upload, failed insert cleanup exist (`ListingValidation.java:17-70`; `ListingService.java:97-120,141-155`); live bucket/RLS and server-side constraints unverified. |
| Edit/delete listing | MISSING | Account supports archive; no edit/delete UI/service flow found (`TatakSwapController.java:1072-1094`; `ListingService.java:91-95`). |
| Archive listing | PARTIAL | Owner-scoped PATCH and account action exist (`ListingService.java:91-95`; controller `:746-759`). |
| Mark as sold | MISSING | No sold status/action found. |
| Messages/conversations | PARTIAL | Conversation creation/history/send and RLS policy code exist (`MessageService.java:25-58,60-95,120-147`; migration `:356-386`); deployed RLS unverified. |
| Realtime/notifications | PARTIAL | Realtime WebSocket plus 3-second polling fallback (`SupabaseRealtimeClient.java:28-109`; controller `:1440-1458`); no desktop notifications; live channel unverified. |
| My account/profile | PARTIAL | Profile display/update, own listing tabs and saved items exist (`TatakSwapController.java:1015-1220`); backend RLS unverified. |
| Admin/moderation | PARTIAL | Read-only dashboard and RPC guard exist (`TatakSwapController.java:1491-1529`; migration `:32-71`); no visible JavaFX navigation entry and no moderation actions. |
| Report/block/seller verification | MISSING | No flow/table/policy/controller action found. |
| Pagination/lazy listing load | MISSING | Listing query has no limit/cursor (`ListingService.java:37-42`). |
| Empty states/retry | PARTIAL | Listing empty/loading UI and message retry exist (`TatakSwapController.java:520-530,1397-1428`); no general refresh/retry strategy for every failed screen. |
| Guest Preview (JavaFX) | MISSING | No JavaFX route/controller method; stale desktop docs and separate web `app/preview/` remain. |

## 6. Missing items needed for release

- Enforced USTP membership/eligibility rule, including the phone-auth decision.
- Published Terms of Service, Privacy Notice, prohibited-items and student meet-up safety guidance.
- Backend verification report for production RLS, Storage policies/bucket visibility, Auth providers/templates, quotas/rate limits, backup/restore and migration application.
- Report/block/moderation workflow, seller verification, listing expiry, and sold state.
- Reliable support message delivery and named owner/response monitoring.
- OS credential-store integration or an approved documented risk decision for persistent refresh tokens.
- HTTPS/WSS endpoint validation, bounded/redacted logs, production crash reporting/monitoring, and incident/rollback procedures.
- Signed/notarized/macOS and signed/automated Windows packaging, clean-machine installer tests, upgrade instructions, and release CI.
- UI screenshot/manual verification at the requested window sizes and an installed-app resource/startup smoke test.
- Dependency vulnerability/SBOM scanning and a clean-checkout build pipeline.
- Asset/license/USTP logo and campus-photo permissions. No attribution/license records were found; ownership permission is **UNVERIFIED**.
- Privacy retention/deletion/export process for profile names, email/phone identifiers, messages and listing photos, reviewed against Philippine Data Privacy Act (RA 10173). This repository does not establish an operational/legal process.

## 7. Quick wins

- Remove stale desktop Guest Preview claims and update `MIGRATION_STATUS.md` test-count statements.
- Add an unmistakable “sample data” banner and disable save/message actions when showing hard-coded listings.
- Reject non-HTTPS Supabase configuration at startup.
- Add a real Terms/Privacy link and stop treating an unlinked checkbox as completed legal consent.
- Add server-side USTP domain eligibility enforcement and test direct API registration.
- Add a safe contact address/monitoring explanation if server-side delivery is not ready.
- Add list/message pagination parameters and tests for empty/error pages.
- Bundle Inter or remove it from CSS and verify fallback text wrapping.
- Add `showAdmin` to a deliberate admin-only navigation path after the server permission check.

## 8. Recommended roadmap

### Phase 1 — release blockers (roughly 1–2 weeks plus external setup)

- Confirm production Supabase project and run two-account RLS/Auth/Storage/Realtime negative and positive tests.
- Enforce USTP eligibility server-side; validate TLS configuration; move refresh tokens to OS secure storage.
- Publish and link Terms, Privacy and safety/prohibited-item policies; define data retention/deletion.
- Establish reliable support delivery and an incident/contact owner.
- Run clean-machine packaging and requested-size auth checks; resolve any clipping or resource failures.

### Phase 2 — high priority (roughly 2–4 weeks)

- Add reporting/block/moderation, seller verification, sold/expiry status and improved listing lifecycle.
- Add pagination/incremental chat history; bound image/log caches and rotate logs.
- Add signed/notarized macOS and Windows packages, release CI, dependency scanning/SBOM and upgrade/rollback process.
- Replace raw backend errors with safe messages and redacted logs; add service/API and UI tests.

### Phase 3 — polish (roughly 1–2 weeks)

- Reconcile JavaFX and preserved web app documentation; record asset/font licenses and university permissions.
- Improve accessibility review (screen reader names, keyboard flows, contrast) and test on supported OS/display scaling.
- Refactor the large JavaFX controller into screen-specific controllers/view models after behavior is covered by tests.
- Add product analytics/operational dashboards only with an approved privacy policy and data-minimization plan.

## 9. Pre-release checklist

- [ ] USTP eligibility is enforced server-side and verified using non-USTP and USTP test identities.
- [ ] Production Supabase migration is applied and reviewed; RLS negative tests pass for every table and Storage operation.
- [ ] Production Auth email/OTP templates, SMS provider (if supported), redirect settings and abuse limits are verified.
- [ ] No service-role key/database password is in the desktop bundle, environment, logs, or source history.
- [ ] Endpoint configuration rejects HTTP/WS; installed app uses HTTPS/WSS.
- [ ] Session refresh credentials use approved OS secure storage and logout behavior is verified.
- [ ] Password rules and input constraints are enforced by the backend, not only JavaFX controls.
- [ ] Terms, Privacy, prohibited-item and safety documents are published, linked, and consent recorded as required.
- [ ] Contact/support delivery reaches a monitored owner and has been tested end to end.
- [ ] Reporting/moderation, block, sold and expiry requirements are implemented or explicitly excluded from launch scope.
- [ ] Listing photos have tested format/size/access policies; public image access has an approved privacy decision.
- [ ] UI checked at 1920×1080, 1366×768, 1024×700 and 900×600, including sign-in and create-account; auth shows no scrollbar and no clipping.
- [ ] Packaged macOS/Windows apps are signed as appropriate and launched/updated on clean machines with resources/config resolved.
- [ ] Maven tests, UI smoke tests, dependency scans and release CI all pass from a clean checkout.
- [ ] Logs rotate, exclude credentials/PII, and crash/incident response and rollback steps are documented.
- [ ] Database backup/restore, quotas, expected-cost limits and migration rollback/recovery are verified.
- [ ] Asset licenses and USTP brand/photo permissions are documented.

## 10. UNVERIFIED items and required access

- **Supabase production state:** Provide read-only dashboard access or exports of Auth settings, RLS policies, grants, Storage bucket policies, Realtime publication, SQL migration history, database constraints/indexes, quotas and backups. No credentials are requested in this report.
- **Auth behavior:** Provide test accounts for two students, a non-USTP address, and the admin account plus configured email/SMS provider/template details. Verify reset, verification, expiry, rate limits and revoked sessions.
- **Release build:** Provide the supported OS/version matrix, signing identities/certificates via the organization’s secure release process, and clean macOS/Windows test machines. No signed package was built in this audit.
- **UI:** Current audit environment had no available JavaFX screen; GUI launch failed at native screen discovery. Provide a desktop session or screenshots for all four requested dimensions and auth modes.
- **Git/CI:** This checkout has no `.git` metadata. Provide the repository clone/history and CI configuration to verify what is committed, branch protection, secret history, and reproducible clean-checkout build.
- **Legal/privacy/assets:** Provide approved policy documents, retention/deletion owner/process, DPO/legal review, and asset licenses/USTP permissions.
- **Dependency status:** The POM versions were inspected and NVD entries checked for Jackson; a full Maven/Node transitive vulnerability scan and SBOM were not run. Run the organization’s approved scanner against the release lockfiles/artifacts.

### Verification performed in this audit

- `./mvnw -q test` — passed (exit code 0).
- JavaFX GUI launch — **UNVERIFIED**: the current environment has no discoverable JavaFX screen; the native renderer reports an empty screen list.
- No source/config secret pattern was found in the targeted scan; repository history could not be inspected because `.git` metadata is absent.
- No project code was modified; this report is the only file created for the audit.
