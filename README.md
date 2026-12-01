# Tatak Swap

A student marketplace for USTP built with Next.js, Supabase Auth, PostgreSQL, Storage, and Realtime.

## Local setup

1. Install dependencies with `npm install`.
2. Create a Supabase project and copy its project URL and anon/publishable key into `.env.local`:

   ```dotenv
   NEXT_PUBLIC_SUPABASE_URL=https://your-project.supabase.co
   NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY=your-publishable-key
   ```

3. Back up the legacy tables, then apply the migrations in `supabase/migrations/` in timestamp order: `20261027000000_upgrade_legacy_schema.sql`, `20261028000000_optional_listing_size.sql`, and `20261125000000_support_safety_listing_lifecycle.sql`. Run them in the Supabase SQL Editor. The first migration maps legacy integer users to Auth UUIDs by email and aborts if mappings are incomplete; review its preflight errors before retrying. It preserves integer listing/conversation IDs, creates profiles/favorites, migrates participant IDs and `message_text` to the current schema, and sets row-level security, storage, and Realtime policies. The second adds nullable `listings.size`. The third adds 30-day listing expiry, contact inbox/report/block tables and their RLS policies, plus block-aware marketplace and messaging policies. Back up the project and review the SQL before applying it to production.
4. Sign up and confirm `chrislabis06@gmail.com` through the normal app flow. The migration allowlists this address; after applying it, sign in with that account and open `/admin`. The dashboard is read-only and links to the normal student storefront for user-side preview; it does not impersonate users.
5. In Supabase Auth URL Configuration, set the local Site URL to `http://localhost:3000` and add `http://localhost:3000/auth/callback` to the redirect URL allowlist. Add the production equivalents after deployment.
6. Configure an email provider in Supabase Auth before inviting real users. For production, configure SMTP and verify the sender domain; the signup and recovery flows use confirmation links handled by `/auth/callback`.
7. Start the app with `npm run dev` and open `http://localhost:3000`.

When Supabase is not configured, the public marketplace uses sample listings. Authentication, account features, uploads, and messaging require a configured Supabase project and the migration above.

## Production deployment

Deploy the repository to a Node.js-compatible platform such as Vercel. Add `NEXT_PUBLIC_SUPABASE_URL` and `NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY` to the production environment, deploy, then add the production site URL and `/auth/callback` URL to Supabase Auth's allowlist. Use the hosting platform's managed HTTPS certificate; do not place a Supabase service-role key in this app.

Before launch, verify the database migration is applied, Supabase email delivery is configured, the listing-images bucket and policies exist, and signup, password recovery, listing photo uploads, favorites, and realtime messaging work with separate student accounts.

## Checks

```bash
npm run lint
npm run build
```

## JavaFX desktop client

The repository also includes a JavaFX desktop application. Use JDK 21 and run it with the Maven Wrapper:

```bash
./mvnw test
./mvnw javafx:run
```

Configure Supabase by copying `config.example.properties` to `config.properties` in the project directory, or to `~/.tatakswap/config.properties` for a packaged app. Set `supabase.url` and `supabase.publishableKey`; environment variables `NEXT_PUBLIC_SUPABASE_URL` and `NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY` can override them. The legacy anon-key environment variable is also accepted. Use only a publishable/anon key—never a service-role key or database password.

![JavaFX guest marketplace preview](docs/screenshots/desktop-preview.png)

The desktop client includes guest preview, live marketplace search/category filters, listing details and creation, image upload with JPG/PNG/WebP support, favorites, profile/listing management, Supabase Auth/OTP, messaging with Realtime and polling fallback, and a read-only admin dashboard. See [DESKTOP_README.md](DESKTOP_README.md) for packaging and detailed setup.

Known limitations: guest preview uses built-in samples when no public live listings are available; unread status is stored locally on the desktop and is not synchronized to the website; browser email callback links do not deep-link into the desktop app. Auth, Realtime, Storage, and RLS still require verification against the configured Supabase project.
