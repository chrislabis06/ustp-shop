# Tatak Swap Desktop

The repository contains the preserved Next.js application and a JavaFX desktop client in `src/main`. The desktop client targets Java 21 and JavaFX 21, uses Maven, FXML, and JavaFX CSS, and connects directly to the existing Supabase project.

## Requirements and launch

- JDK 21 (macOS IntelliJ IDEA: set Project SDK and Maven Runner JRE to Java 21)
- Maven 3.8+
- IntelliJ IDEA with Maven project import enabled

Run `./mvnw javafx:run` (or `npm run dev`) to launch the JavaFX desktop GUI. The npm command invokes the checked-in Maven Wrapper and does not start a web server or open a port. The first run may download Maven and Java dependencies. You can also import the repository as a Maven project in IntelliJ IDEA and run `com.tatakswap.desktop.TatakSwapApplication`.

The preserved Next.js app is a separate web preview: run `npm run web:dev` only when you intentionally want to start its local web server.

Copy `.env.example` values into the IntelliJ Run Configuration's environment variables:

- `NEXT_PUBLIC_SUPABASE_URL`
- `NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY` (or legacy `NEXT_PUBLIC_SUPABASE_ANON_KEY`)

Alternatively, copy `config.example.properties` to `config.properties` beside the project, or to `~/.tatakswap/config.properties` for a packaged app. Set `supabase.url` and `supabase.publishableKey`. Use only the Supabase publishable/anon key in this desktop client. Never use a service-role key or database password. The user session is retained in the current OS user's Java Preferences store; sign out on shared computers. Set the same Supabase Auth URL/OTP settings described in the root `README.md`. The database migration and its RLS policies must be applied to enable existing authenticated operations.

For contact inbox triage, reports, user blocking, listing expiration, and lifecycle actions, also apply `supabase/migrations/20261125000000_support_safety_listing_lifecycle.sql` after the two earlier migrations. The app does not apply database migrations automatically.

## Current implementation

The desktop shell uses a branded navy/amber landing hero and photo-led campus marketplace based on the preserved Next.js source. It opens centered at up to 1100x700, remains resizable, and clamps to the primary display's available work area. Its minimum size is clamped to the actual display bounds.

Implemented code paths include the branded welcome and guest preview screens, live active-listing and image/profile reads, search/category filtering, listing detail, email/password signup and sign-in, email OTP verification/recovery, phone OTP service/UI, refreshable persisted session, favorites and saved items, listing creation with validated Storage upload and cleanup on failed insert, listing archive, account/profile reads and profile updates, active/archived account tabs, conversation previews and local unread markers, message history/send/retry, Realtime message subscription with three-second polling fallback, and an admin-gated searchable/read-only dashboard.

Sign-in and account creation are separate panels. Forgot password opens its own email entry, then the recovery code/password form; signup advances to email verification only after the Supabase signup request succeeds. The OTP flow depends on Supabase email templates that deliver a code. Browser callback links with token hashes do not automatically deep-link into the desktop app yet. Realtime channel behavior, all authenticated RLS operations, and email/SMS delivery still require live-project verification. Profile edits follow the web app's profile-name-only data contract.

The guest preview shows up to six live listings when available and falls back to the bundled campus samples otherwise. Sample listing IDs cannot be persisted as favorites or used to start conversations. Unread markers are local to the desktop installation because the website schema has no message read-state field.

## Packaging

On macOS with JDK 21 and the Xcode command-line tools installed, run:

```bash
bash scripts/package-macos.sh
```

The script uses `jpackage`, creates the Tatak Swap `.icns` from the bundled monogram, and writes the installer to `target/dist/`. The packaged app reads `~/.tatakswap/config.properties`; configure that file before launching.

For Windows, install JDK 21 with `jpackage` and WiX Toolset 3.x, then build runtime dependencies with `mvnw.cmd -Pdesktop-package clean package`. Convert `src/main/resources/images/ts-monogram.png` to an `.ico` (for example with ImageMagick), then run `jpackage --type exe --name "Tatak Swap" --app-version 1.0.0 --module-path target/package-input --module com.tatakswap.desktop/com.tatakswap.desktop.TatakSwapApplication --icon path\to\tatak-swap.ico --dest target\dist`. WiX is required to produce the installer; `--type app-image` can be used without it.

## Verification

See [MIGRATION_STATUS.md](MIGRATION_STATUS.md) for exact build/runtime checks and external verification blockers. The original web app and Supabase migration files remain unchanged.

To write a JavaFX UI smoke-test image, set `tatakswap.snapshot` on the launched JVM. Optional width and height properties set the scene size (bounded by the display):

```sh
JAVA_TOOL_OPTIONS="-Dtatakswap.snapshot=/tmp/landing.png -Dtatakswap.snapshot.width=1100 -Dtatakswap.snapshot.height=700" ./mvnw javafx:run
```

The default image is the landing page. Set `-Dtatakswap.snapshot.route=marketplace`, `auth`, or `preview` to capture those routes and exercise their FXML loading as well. Unexpected errors are logged to `~/.tatakswap/logs/application.log`.
