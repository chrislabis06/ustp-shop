# Chapter 3: Methodology

## 3.1 Programming Languages & Frameworks/Libraries Used

The project contained a JavaFX desktop client and a separate Next.js web application. The technologies below were identified from the Maven and npm manifests, module declaration, source files, and Supabase migrations.

### Programming and data-definition languages

| Language or format | Purpose and role in the application |
|---|---|
| Java 21 | Implemented the JavaFX desktop application, including UI coordination, application services, models, validation, asynchronous work, HTTP communication, and image handling. The Maven compiler was configured for Java 21 (`pom.xml`; `src/main/java`). |
| TypeScript and TSX | Implemented the separate Next.js web application. TSX files contain React components for pages and interactions, while TypeScript files contain server/client Supabase setup and supporting data logic (`app/`, `lib/`). |
| JavaScript | Supported the web and development toolchain, including the Node.js script that launches the desktop application (`scripts/run-desktop.js`) and npm-based commands (`package.json`). |
| SQL | Defined Supabase/PostgreSQL schema changes, constraints, functions, triggers, row-level security policies, Storage policies, and Realtime publication changes (`supabase/migrations/`). |
| CSS | Styled the JavaFX application through JavaFX CSS and the web application through its global stylesheet and utility classes (`src/main/resources/css/theme.css`; `app/globals.css`). |
| XML / FXML | XML described the Maven project and JavaFX module configuration; FXML declared JavaFX interface layouts such as the application shell and shared content page (`pom.xml`, `src/main/java/module-info.java`, `src/main/resources/fxml/`). |
| Shell | The Maven Wrapper launch script (`mvnw`) provided a project-local command for invoking Maven. |

### Frameworks and libraries

| Framework/library | Purpose and contribution |
|---|---|
| JavaFX 21.0.6 | Provided the desktop UI controls, layout system, FXML loading, and JavaFX Swing image bridge used by the desktop application (`pom.xml`; `module-info.java`). |
| JavaFX FXML and JavaFX CSS | FXML defined the main application shell and shared page layout; JavaFX CSS provided the desktop visual theme and responsive styling (`src/main/resources/fxml/`; `src/main/resources/css/theme.css`). |
| Java `java.net.http` | Supplied `HttpClient`, request, response, and WebSocket capabilities for the desktop application's Supabase HTTP calls and Realtime connection (`module-info.java`; `SupabaseClient.java`; `SupabaseRealtimeClient.java`). |
| Java Preferences API | Stored desktop session values in the current operating system user's preferences store (`module-info.java`; `AuthService.java`). |
| Jackson Databind 2.18.3 | Parsed JSON responses from Supabase and built JSON request payloads in the Java services (`pom.xml`; service classes such as `AuthService` and `ListingService`). |
| Sejda WebP ImageIO 0.1.6 | Added WebP decoding support to Java ImageIO, which was used for listing photo validation and image processing (`pom.xml`; `ListingValidation.java`; `ImageCache.java`). |
| JUnit Jupiter 5.11.4 | Provided the Java automated test framework. The dependency was scoped to tests (`pom.xml`; `src/test/java/`). |
| Maven Compiler Plugin 3.13.0 | Compiled the Java source for the configured Java release (`pom.xml`). |
| JavaFX Maven Plugin 0.0.8 | Provided the Maven launch goal for the JavaFX desktop module (`pom.xml`). |
| Maven Surefire Plugin 3.5.2 | Ran the Java test suite in Maven (`pom.xml`). |
| Maven Dependency Plugin 3.8.1 | Copied runtime dependencies for the optional desktop packaging profile (`pom.xml`, `desktop-package` profile). |
| Apache Maven Wrapper 3.3.4; Maven distribution 3.8.5 | Allowed the project to invoke its pinned Maven distribution with `./mvnw` without requiring a separately installed Maven version (`.mvn/wrapper/maven-wrapper.properties`; `mvnw`). |
| Next.js 16.3.6 | Provided the separate web application's routing, server/client rendering, page components, and web development/build commands (`package.json`; `app/`). |
| React 19.2.8 and React DOM 19.2.8 | Provided the component and rendering model used by the Next.js web interface (`package.json`; `app/`). |
| `@supabase/ssr` 0.12.7 | Created Supabase clients for Next.js server and browser use, integrating server-side cookie handling (`lib/supabase/server.ts`; `lib/supabase/client.ts`). |
| `@supabase/supabase-js` | Declared as a direct npm dependency. The source scan did not confirm a direct import of this package, so its direct use in application code should be checked. |
| Three.js 0.187.0 | Implemented the three-dimensional cloud visual in the web application (`app/hero-clouds-3d.tsx`). |
| `lucide-react` 1.77.0 | Supplied icon components used by web components (`app/auth/auth-experience.tsx`; `app/preview/marketplace-preview.tsx`). |
| Tailwind CSS 4 and `@tailwindcss/postcss` | Supplied the web styling utility framework and its PostCSS integration, as declared in `package.json`; Tailwind-style utility classes appear in web components. |
| TypeScript 5 and React/Node type packages | Supported web source type checking and editor/build-time type information (`package.json` development dependencies). |
| ESLint 9 and `eslint-config-next` 16.3.6 | Supplied the web linting command and Next.js lint configuration (`package.json`). |

The Java module also required standard JDK modules for logging, desktop image APIs, HTTP, preferences, and JavaFX. These were declared in `src/main/java/module-info.java`; they were not separate Maven dependencies.

## 3.2 Development Tools and Software

| Tool or software | Purpose and observed use |
|---|---|
| Apache Maven and Maven Wrapper | Built and tested the Java desktop client. The wrapper properties specified Maven 3.8.5; the project included `./mvnw` and documented `./mvnw test` and `./mvnw javafx:run` (`.mvn/wrapper/maven-wrapper.properties`; `README.md`; `DESKTOP_README.md`). |
| Node.js and npm | Ran the Next.js development/build/lint scripts and installed the dependencies declared in `package.json`. The desktop `npm run dev` script invokes a Node.js launcher for JavaFX, while `npm run web:dev` starts the separate web application (`package.json`). |
| JDK 21 | Required to compile and run the Java desktop application according to the Maven compiler settings and desktop documentation (`pom.xml`; `DESKTOP_README.md`). |
| Git | Git commands were attempted for this audit, but the project directory was not recognized as a Git repository. The project copy therefore did not provide accessible remote, commit, branch, or contributor history. See Section 3.5. |
| IntelliJ IDEA | The desktop documentation described IntelliJ IDEA and its Maven import and JDK configuration as a development option. The repository did not establish that the project team actually used it. [CONFIRM: whether IntelliJ IDEA, another IDE, or a code editor was used by the team.] |
| SceneBuilder or another visual interface-design tool | No project evidence established use of SceneBuilder or another visual interface-design/prototyping tool. [CONFIRM: whether SceneBuilder or another design/prototyping tool was used.] |
| Supabase Dashboard / SQL Editor | The README described applying ordered SQL migrations through the Supabase SQL Editor and configuring Auth settings in Supabase. The repository did not establish which management interface was actually used by the team. [CONFIRM: which database management tool was used to apply migrations and inspect/manage the Supabase project.] |
| `jpackage` and platform packaging tools | Desktop documentation described `jpackage` for packaging and WiX for a Windows installer. These are documented packaging options; their use to produce a deliverable was not established by the available source files. [CONFIRM: whether a desktop package or installer was actually built and which packaging tools were used.] |

No evidence in the project established that Figma, another prototyping service, or a formal task-tracking/meeting platform was used. Those practices are listed for confirmation in Section 3.5 rather than treated as project facts.

## 3.3 Database Technology

The application used Supabase as its backend platform and PostgreSQL as the relational database technology specified by the SQL migrations. The Java desktop client communicated with Supabase Auth, PostgREST, Storage, and Realtime through HTTP and WebSocket clients. The separate Next.js application used Supabase server/browser clients configured through `@supabase/ssr`. Supabase is configured through environment variables or local properties files; no credentials or secret values are included in this chapter (`AppConfig.java`; `lib/supabase/config.ts`; `config.example.properties`; `.env.example`).

The migrations and application models showed the following stored records and objects:

| Record or object | Purpose and information represented |
|---|---|
| Auth users and profiles | Supabase Auth represented account identities; the `profiles` table stored the profile ID and full name. |
| Listings | Represented items offered in the marketplace, including owner, title, category, optional size, price, condition, location, description, image path, status, creation time, and expiry time. |
| Favorites | Connected a user to a saved listing. The migration defined a composite key from user and listing IDs. |
| Conversations | Connected a listing with its buyer and seller and recorded conversation metadata. |
| Messages | Stored a conversation ID, sender ID, message body, and creation time. |
| User blocks | Stored directed block relationships between user profiles. |
| User reports | Stored a reporter, listing or user target, reason, optional details, status, and creation time. |
| Contact messages | Stored support inquiries, sender/contact details, category, subject, message, status, and creation time. |
| Admin allowlist | The migrations defined a private admin email allowlist used by an administrator-check function. The migration includes a fixed email entry; deployment-specific appropriateness should be reviewed before production use. |
| Listing images | Supabase Storage used a `listing-images` bucket for listing photo files; listing rows stored the image path. The migration allowed public reads and constrained authenticated writes by the user ID folder. |

The migrations also defined database constraints, indexes, functions, triggers, grants, and row-level security (RLS) policies. For example, policies restricted listing changes to the owner and restricted conversation/message operations to relevant participants (`supabase/migrations/20261027000000_upgrade_legacy_schema.sql`). Later migrations added listing expiry/lifecycle rules, block-aware policies, and refinements to active-listing visibility (`supabase/migrations/20261125000000_support_safety_listing_lifecycle.sql` and subsequent migration files).

Supabase Dashboard and its SQL Editor were described in the README as the means to configure the project and apply migrations. Whether that interface was used for the team's actual database administration could not be established from the code. [CONFIRM: database management tool actually used and whether all six migrations were applied to the intended Supabase project.]

## 3.4 System Architecture and Design

The repository contained two client applications that used the same Supabase platform: a JavaFX desktop application and a separate Next.js web application. The desktop client did not use a separately implemented application server in this repository. Instead, its Java UI/controller layer called application services, which communicated with Supabase APIs directly. The web client used Next.js server and client components/actions and Supabase server/browser clients. PostgreSQL, Auth, Storage, and Realtime provided the backend services.

### Package and folder structure

| Folder or file | Architectural responsibility |
|---|---|
| `src/main/java/com/tatakswap/desktop/` | Java application entry point and module declaration. |
| `src/main/java/com/tatakswap/desktop/ui/` | JavaFX controller and UI helpers, including dialog, message-presentation, and message-bubble components. Most desktop screen construction and event handling remained in `TatakSwapController`. |
| `src/main/java/com/tatakswap/desktop/service/` | Supabase-facing service implementations and gateway interfaces for authentication, listings, messaging, safety, and support. |
| `src/main/java/com/tatakswap/desktop/model/` | Java record types representing listings, profiles, conversations, messages, reports, support inquiries, and admin account data. |
| `src/main/java/com/tatakswap/desktop/util/` | Shared configuration, HTTP client, navigation, task handling, image caching, listing validation, and error handling. |
| `src/main/resources/fxml/` | JavaFX FXML declarations for the application shell and shared content page. |
| `src/main/resources/css/` | JavaFX CSS theme and layout styling. |
| `app/` | Next.js route pages, React components, server actions, and client-side interactions. |
| `lib/` | Web-side Supabase client/configuration helpers and marketplace data/sample-data modules. |
| `supabase/migrations/` | Ordered PostgreSQL schema, data migration, lifecycle, RLS, Storage, and Realtime SQL changes. |
| `src/test/java/` | Java unit and controller tests organized by service, UI, and utility packages. |

### Typical action: posting a listing with a photo

1. A signed-in user opened the desktop listing form, entered listing details, selected a photo, and submitted the form. The controller coordinated the user interaction (`TatakSwapController`).
2. `ListingValidation` checked required fields, allowed categories and conditions, price, text lengths, photo size, and supported image type (`src/main/java/com/tatakswap/desktop/util/ListingValidation.java`).
3. `ListingService.createListing` used the current user's ID and session token to upload the image to the Supabase Storage bucket under a user-specific path.
4. The service then sent a PostgREST insert request to create the listing row, including its owner, item details, image path, active status, and expiry.
5. If the listing-row request failed, the service attempted to remove the uploaded image and rethrew the error. The controller displayed or surfaced the failure to the user. Database lifecycle rules were also defined in the migrations.

### System architecture diagram

```mermaid
flowchart LR
    student[Student]

    subgraph desktop[JavaFX desktop application]
        app[TatakSwapApplication]
        shell[FXML shell and JavaFX CSS]
        controller[TatakSwapController]
        gateway[Gateway interfaces]
        service[Auth, Listing, Message, Safety and Support services]
        helpers[AppConfig, SupabaseClient, TaskScope and utilities]
        app --> shell --> controller
        controller --> gateway --> service --> helpers
    end

    subgraph web[Separate Next.js web application]
        routes[Next.js routes and React components]
        actions[Server actions and data helpers]
        clients[Supabase SSR server/browser clients]
        routes --> actions --> clients
    end

    subgraph backend[Supabase backend platform]
        auth[Supabase Auth]
        api[PostgREST and RPC API]
        postgres[(PostgreSQL with RLS)]
        storage[Supabase Storage]
        realtime[Supabase Realtime]
        api --> postgres
    end

    student --> app
    student --> routes
    helpers --> auth
    helpers --> api
    helpers --> storage
    helpers --> realtime
    clients --> auth
    clients --> api
    clients --> storage
    clients --> realtime
```

The diagram shows that the repository's desktop and web frontends were separate clients rather than one frontend. The JavaFX controller used gateway interfaces and service classes, and those services called Supabase APIs using shared utilities. The Next.js application used its own route/action and Supabase-client structure. Supabase provided authentication, database/API access, file storage, and realtime messaging. The diagram describes the architecture found in source and migration files; it does not assert that a particular live Supabase deployment was available or verified.

### Listing creation data-flow diagram

```mermaid
sequenceDiagram
    actor Seller
    participant UI as JavaFX listing form
    participant Validation as ListingValidation
    participant Service as ListingService
    participant Storage as Supabase Storage
    participant API as Supabase PostgREST
    participant DB as PostgreSQL

    Seller->>UI: Enter details, select photo, submit
    UI->>Validation: Validate fields and photo
    Validation-->>UI: Validated input or validation error
    UI->>Service: Create listing with user ID and session token
    Service->>Storage: Upload photo to listing-images user folder
    Storage-->>Service: Return upload status
    Service->>API: Insert listing row with image path and expiry
    API->>DB: Apply constraints, lifecycle trigger and RLS
    DB-->>API: Insert result or database error
    API-->>Service: Return result
    Service-->>UI: Listing ID or failure
    UI-->>Seller: Show success state or error
```

The sequence diagram represents the JavaFX listing-posting path found in `TatakSwapController`, `ListingValidation`, and `ListingService`. The image was uploaded before the listing row was inserted; when insertion failed, the service attempted cleanup of the uploaded image. PostgreSQL policies and lifecycle constraints provided server-side validation in addition to the desktop form's checks.

## 3.5 Version Control and Collaboration Tools

Git commands were run in the project directory as requested: `git remote -v`, `git log --oneline -30`, and `git shortlog -sn`. The remote and log commands reported that the directory was not a Git repository; the shortlog produced no contributor entries. Consequently, the available project copy did not establish a Git remote host, commit history, branch strategy, merge practices, contributor identities, or team contribution totals. Git use by the team could not be confirmed solely from this directory. [CONFIRM: provide the Git checkout or repository URL and verify the actual remote, recent commit history, contributors, branch/merge workflow, and member contributions.]

The source files and documentation showed Maven Wrapper and npm-based build scripts, but no confirmed task-tracking, issue-management, meeting, or collaboration platform. [CONFIRM: whether the team used GitHub, GitLab, another remote host, a task board, meetings, or another collaboration process, and how work was assigned and reviewed.]

## Items to Confirm

- [CONFIRM: whether IntelliJ IDEA, another IDE, or a code editor was used by the team.]
- [CONFIRM: whether SceneBuilder or another design/prototyping tool was used.]
- [CONFIRM: which database management tool was used to apply migrations and inspect/manage the Supabase project.]
- [CONFIRM: whether a desktop package or installer was actually built and which packaging tools were used.]
- [CONFIRM: database management tool actually used and whether all six migrations were applied to the intended Supabase project.]
- [CONFIRM: provide the Git checkout or repository URL and verify the actual remote, recent commit history, contributors, branch/merge workflow, and member contributions.]
- [CONFIRM: whether the team used GitHub, GitLab, another remote host, a task board, meetings, or another collaboration process, and how work was assigned and reviewed.]
- [CONFIRM: whether the declared `@supabase/supabase-js` dependency was used directly in application code or was retained only as a declared/transitive dependency.]
