# Tatak Swap JavaFX Migration Inventory

## Existing application

Tatak Swap is a USTP student marketplace. The web application uses Next.js 16, React 19, Tailwind CSS, Supabase Auth, PostgreSQL, Supabase Storage, and Supabase Realtime. The original source is kept in `app/`, `lib/`, and `supabase/` and will remain available alongside the desktop client.

## Route and feature mapping

| Web route / component | Existing behavior | JavaFX destination |
|---|---|---|
| `/` (`app/landing-page.tsx`) | Brand landing page, about/services/contact, email contact form, campus photo and Three.js cloud effect | Welcome screen with campus imagery and route actions; JavaFX CSS effects in place of browser Three.js |
| `/preview` | Public browse, search/category filters, sign-in gate for saved/detail/message actions; uses live listings when allowed or six bundled samples | Public marketplace screen with search/category filtering and sign-in gating |
| `/auth` | Sign-in, signup, email/phone OTP, password recovery, set password, validation and Supabase session | Auth screen; Supabase Auth REST endpoints and persisted session |
| `/marketplace` | Authenticated listing browse; favorite toggle persisted to `favorites` | Authenticated browse and favorite persistence |
| `/listings/new` | Validated listing form, required JPG/PNG/WebP up to 5 MB, Storage upload then listing insert; removes uploaded image on insert failure | Listing form, validation, Supabase Storage upload and PostgreSQL insert |
| `/listings/{id}` | Listing detail and owner-aware seller messaging | Listing details and start/open conversation |
| `/account` | Profile, listing and favorite counts, own listings, archive, admin link, sign out | Account screen, listing archive, favorites count, sign out |
| `/messages` | Participant-only conversation list with counterpart/listing labels | Conversation list |
| `/messages/{id}` | Participant-only message history, send up to 4,000 chars, Supabase Realtime inserts | Chat screen; REST send/history and Realtime channel where supported |
| `/admin` | `is_admin`-protected read-only account/listing tables | Restricted read-only admin dashboard using existing RPCs |
| `/auth/callback` | Exchanges email callback code / verifies OTP and redirects | Supabase Java SDK/REST auth callback handling; desktop deep-link/callback behavior must be adapted |

## Data and integration findings

- `listings`: integer ID, title, category, optional size, price, condition, location, description, image path, status, owner UUID and creation time.
- `profiles`: Auth UUID and full name.
- `favorites`: user UUID + listing integer ID.
- `conversations`: listing ID, buyer/seller UUIDs and timestamp.
- `messages`: conversation ID, sender UUID, body and timestamp.
- Admin access is delegated to Supabase `is_admin` and `admin_list_accounts` RPCs. The migration allowlists an admin email; the UI is read-only.
- Listing photos use the `listing-images` Storage bucket and authenticated RLS policies. Supabase publishable key is a client key, not a service role key.
- Supabase settings are read from `NEXT_PUBLIC_SUPABASE_URL` and `NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY` (or `NEXT_PUBLIC_SUPABASE_ANON_KEY`). No `.env*` configuration was found in the checkout.
- Without Supabase settings, the current web app offers a six-item public sample preview; auth, user listings, favorites, uploads, messages, and admin data require the configured migrated Supabase project.

## Migration sequence and current progress

The JavaFX feature paths and original React source are preserved. The current refinement pass is correcting the desktop shell sizing and auth screen navigation, then checking the implementation against the preserved routes. See `MIGRATION_STATUS.md` for work completed and runtime limitations.

1. Preserve and inventory the web application (completed).
2. Add the standalone Maven Java 21 / JavaFX 21 shell, FXML, CSS, models, and Supabase service boundary (implemented; clean test and package pass).
3. Recreate the welcome, preview, auth, marketplace, account, listing, messages, and admin workflows (implemented to varying levels; auth now has separate login, signup, recovery and verification panels; see `MIGRATION_STATUS.md`).
4. Implement Supabase REST/Auth/Storage/Realtime access without embedding project keys (code implemented; real-project verification remains blocked by missing configuration).
5. Exercise RLS, provider delivery, and WebSocket behavior with configured separate student/admin accounts (pending external configuration).

## Environment and constraints found

- The supplied Next.js `AGENTS.md` requires reading installed Next.js docs before Next.js code changes. No `node_modules/next/dist/docs/` or `node_modules` directory exists in this checkout; this migration does not change Next.js code.
- A local Temurin JDK 21.0.13 and cached Maven 3.8.5 distribution were found and used for compilation and packaging. The JavaFX runtime attempt in this restricted session could not enumerate a display (Glass reported no main screen), so screenshot/runtime verification must be repeated in a desktop session.
- No Git metadata was present at the repository root during inspection.
- No Supabase endpoint/key, migrated database connection, or account credentials are present. Remote Auth/CRUD/Storage/RLS/Realtime behavior cannot be verified in this environment.
