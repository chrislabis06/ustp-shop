# Tatak Swap JavaFX Migration Status

## Frontend reconstruction checkpoint - 2026-11-23

### Responsive/auth refinement update

- Window now opens centered at up to 1100×700, stays resizable, and clamps to the primary screen's visual bounds. Snapshot launch supports requested width/height properties.
- Auth navigation now presents distinct sign-in, create-account, password recovery, recovery-code/password, and signup-verification panels. Signup/recovery transition to the next panel only after the Supabase request succeeds; login and verification retain the existing service error handling.
- Password fields have explicit show/hide controls. Product, detail, landing, footer, and auth photos resize with their containers using centered cover cropping while preserving source aspect ratios.
- `./mvnw clean test` and `./mvnw -DskipTests package` pass after these changes. There are no automated test sources.
- Runtime/snapshot attempt was blocked in this execution environment: JavaFX's macOS Glass backend reported no main screen (`Screen.getMainScreen` received an empty screen list). Redirecting the native library cache to `/tmp` resolved the filesystem cache restriction but not the missing display. The requested 1100×700, 1000×650, and 1280×800 screenshots therefore remain pending in a desktop session.

### Source-design audit (current pass)

The React/Next.js source has been used as the visual specification, rather than the older JavaFX shell. The key measured source values are:

| Screen | Source geometry and assets | JavaFX reconstruction status |
|---|---|---|
| Landing | Full-viewport / at least 720 px `xtra.webp` hero; 1368 px header content cap; 1213 px rounded section cards; 24 px radii; `ts-monogram.png`; `CONTACT.jpg` footer | Rebuilt in the route itself, including photo layers, overlay navigation, 116 px-equivalent headline, source copy, service cards, contact form, and photo footer. |
| Marketplace | 1320 px cap; 28 px hero card radius; 20 px listing-photo radius; 40 px square save control; 3-column cards with 1.12 image aspect; source category chips and footer | Rebuilt route-specific header, hero, filter controls, listing grid, save control treatment, simple-by-design section, and footer. |
| Auth | Split photo hero/card layout; card width 420–510 px; 42 px controls; `xtra.webp` background | Rebuilt as a photo-led split layout with a route-specific account form and navigation. |
| Detail, new listing, account, messages/chat, admin | Original source specifies individual max widths (1100/820/1100/900/900/1200 px), per-route navigation, forms, cards, lists and tables | Rebuilt with route-specific widths, navigation, detail metadata, grouped listing form, conversation panel, and admin table styling. |

Original assets remain unchanged in the React project. The JavaFX resource set includes the copied `xtra.webp`, `xxtra.webp`, `ts-monogram.png`, `campus-community.jpg`, and `CONTACT.jpg`, plus an `xtra.png` conversion because JavaFX does not decode WebP images. No generic image replacements were introduced.

- **Landing page:** Rebuilt from `app/landing-page.tsx` around the original full-bleed campus hero, transparent overlay header, source sections/copy, 1213 px cards, service CTA, complete contact form, and `CONTACT.jpg` footer.
- **Marketplace:** Rebuilt from `app/marketplace.tsx` with its own storefront header, hero, source category-chip controls, 3-column photo-card proportions, save control, simple-by-design section, and footer.
- **Navigation:** Updated the application shell and status bar with the branded desktop top bar and persistent route controls.
- **Auth and route screens:** Added the split auth layout, distinct detail and listing-form compositions, account/message/chat/admin styling, and shared route navigation without changing service handlers.
- **Maven:** `./mvnw clean test` and `./mvnw -DskipTests package` pass on the local Java 21 toolchain. There are no automated test sources yet.
- **Runtime:** `./mvnw javafx:run` successfully loads the landing screen. Snapshot smoke runs also loaded the marketplace and auth routes and wrote 1280×735 PNGs; the landing capture includes its converted campus hero image.
- **Remaining frontend work:** Verify live Supabase-backed states, refine auth verification/recovery states and listing detail/create/account/chat/admin screens against source screenshots, and compare at the original desktop widths and JavaFX 960 px minimum. The source does not contain a distinct edit-listing page or favorites page; those remain extensions of account/marketplace workflows, not separate invented routes.
- **Default run command:** `npm run dev` launches the JavaFX desktop GUI through Maven Wrapper; `npm run web:dev` starts the separate Next.js web app.

Status is based on repository inspection and local checks. “Implemented” describes code present; “Tested” means the named local test passed. Supabase-backed flows remain unverified against a live project because no project URL/key or test account is available in this checkout.

| Original feature | Web source | JavaFX implementation | Status | Backend | Testing / remaining work |
|---|---|---|---|---|---|
| Landing / welcome | `app/landing-page.tsx` | `TatakSwapController.showWelcome`, shared `content-page.fxml`, `app.css` | Implemented | Default email client for contact form | Launch checked; web Three.js cloud animation and exact Poppins/Syne fonts are not replicated |
| Public preview / browse | `app/preview/*` | `showMarketplace`, `MarketplaceService.loadPublicListings` | Implemented | PostgREST + sample preview fallback | Search/filter and image/seller presentation are present; Supabase response not live-tested |
| Listing details | `app/listings/[id]/page.tsx` | `showDetail` | Implemented | Live image URL and conversation creation | No independent detail reload; selected result is from current listing query |
| Signup / login / logout | `app/auth/auth-experience.tsx` | `AuthService`, `showAuth` | Implemented | GoTrue email/phone password auth and local session | Build passes; no credential-backed test. Signup validates name, strong matching password, and terms; sessions stored in Java Preferences |
| Signup verification / recovery | `app/auth/auth-experience.tsx`, callback route | `AuthService` and auth form | In progress | GoTrue recover, resend, verify, update password, refresh | Requires compatible Supabase email OTP template; browser-link callback/deep-link is not implemented |
| Phone OTP | `app/auth/auth-experience.tsx` | `AuthService`, auth form | Implemented | GoTrue phone sign-in and password recovery | Live SMS/provider verification pending |
| Favorites | `app/marketplace.tsx`, `app/marketplace/page.tsx` | Marketplace service + cards | Implemented | User-scoped PostgREST read/insert/delete | Not live-tested; sample IDs cannot be persisted |
| Create listing / photo | `app/listings/new/page.tsx` | `showNewListing`, `MarketplaceService.createListing` | Implemented | Authenticated Storage upload + insert + failed-insert image cleanup | Build passes; no live bucket/RLS verification |
| Archive listing | `app/actions.ts` | Account view + `archiveListing` | Implemented | Owner-scoped PostgREST update with empty-result check | Build passes; live RLS verification pending |
| Account / profile | `app/account/page.tsx` | `showAccount`, profile and own-listing service methods | Implemented | Profile/listing/favorite reads + profile update | Build passes; live RLS verification pending |
| Conversations | `app/messages/page.tsx`, `app/actions.ts` | `showMessages`, `startConversation` | Implemented | Participant-scoped REST | Live RLS and duplicate-conversation behavior pending verification |
| Chat history / sending | `app/messages/[id]/*` | `showChat`, REST message methods | Implemented | Participant-scoped REST, max 4,000 chars | Build passes; live data test pending |
| Realtime chat | `app/messages/[id]/chat-room.tsx` | `SupabaseRealtimeClient`, periodic fallback | In progress | Phoenix WebSocket subscription to `messages` | Compiles; needs live project test. Poll fallback runs every 4 sec |
| Admin read-only dashboard | `app/admin/page.tsx` | `showAdmin`, `accountsTable`, `listingsTable`, admin RPC/service | Implemented | `is_admin` then `admin_list_accounts`, listings via user JWT | Permission gate is enforced by Supabase RPC; live admin/non-admin tests pending |
| JavaFX shell / styling | Original Tailwind design | `main.fxml`, `content-page.fxml`, `app.css`, application class | Tested | N/A | Maven package and GUI launch smoke check passed |

## Build and runtime checks

- Maven: cached Maven 3.8.5, Java 21.0.13 used.
- `./mvnw clean test`: passed; no automated test sources are present.
- `./mvnw -DskipTests package`: passed and created `target/tatak-swap-desktop-1.0.0.jar`.
- `./mvnw javafx:run`: successfully launched the JavaFX app. Snapshot runs rendered the landing page, marketplace, and auth route with no FXML load errors.
- Both FXML files parse as XML; controller field and handler wiring was checked.
- Source-to-desktop screenshot comparison remains pending.
- Live Supabase: blocked by absent project URL/key, configured email/SMS providers, and test student/admin accounts.
