# Refactor Report

## Before / after

| Measure | Before | After |
|---|---:|---:|
| `TatakSwapController` lines | Approximately 2,600 (baseline estimate) | 2,598 |
| Declared Java types | Not measured at baseline | 33 |
| Maven tests | 27 | 30 |

The current declared-type count includes classes, interfaces, enums, records, and nested types. Baseline type count was not recorded, so no change is claimed for that measure.

## Implemented

- Added `DialogService` and routed controller alerts, confirmations, report choices, and text prompts through it. Dialog titles are now applied; validation messages use warnings, failures use errors, and successful notices use information alerts.
- Added `AuthGateway`, `ListingGateway`, `MessageGateway`, `SafetyGateway`, and `SupportGateway`; the service implementations implement their corresponding interfaces. Controller service fields are interface-typed and can be supplied through its dependency-injection constructor.
- Extracted the conversation bubble layout into `MessageBubble`.
- Added tests for alert-purpose mapping and marketplace data/error rendering using fake listing loaders.
- No Supabase service requests, database migrations, or web-app files were changed.

## Class diagram

```mermaid
classDiagram
    class AuthGateway
    class AuthService
    class ListingGateway
    class MarketplaceListingLoader
    class ListingService
    class MessageGateway
    class MessageService
    class SafetyGateway
    class SafetyService
    class SupportGateway
    class SupportService
    class TatakSwapController
    class DialogService
    class MessageBubble

    ListingGateway --|> MarketplaceListingLoader
    AuthGateway <|.. AuthService
    ListingGateway <|.. ListingService
    MessageGateway <|.. MessageService
    SafetyGateway <|.. SafetyService
    SupportGateway <|.. SupportService
    TatakSwapController --> AuthGateway
    TatakSwapController --> ListingGateway
    TatakSwapController --> MarketplaceListingLoader
    TatakSwapController --> MessageGateway
    TatakSwapController --> SafetyGateway
    TatakSwapController --> SupportGateway
    TatakSwapController --> DialogService
    TatakSwapController ..> MessageBubble
```

## OOP evidence

| Concept | Where used | Assessment |
|---|---|---|
| Encapsulation | `DialogService` owns alert construction; `MessageBubble` owns bubble layout; gateway implementations retain service state and HTTP details | Improved in these extracted responsibilities |
| Inheritance | `ListingGateway` extends `MarketplaceListingLoader` | Present for the listing abstraction only |
| Polymorphism | `TatakSwapController` stores and accepts gateway interfaces; `AuthService`, `ListingService`, `MessageService`, `SafetyService`, and `SupportService` implement them | Present in service dependencies |
| Abstraction | `AuthGateway`, `ListingGateway`, `MessageGateway`, `SafetyGateway`, `SupportGateway` | Added for service boundaries |
| Screen hierarchy | No `BaseScreen` or concrete screen subclasses were added | Not completed |

## Tests

Command: `./mvnw test`

Result: **BUILD SUCCESS — 30 tests, 0 failures, 0 errors, 0 skipped.** The added controller tests verify marketplace data and an error state through fake listing loaders. `DialogServiceTest` verifies the alert type selected for each purpose.

## Not completed or risky

- **Task 2 is not completed.** The UI screens remain methods in `TatakSwapController`; none of the landing, authentication, marketplace, selling, messaging, account, or conversation screens were moved into screen classes. Navigation remains node-based, and the controller is still about 2,600 lines.
- **Task 4 is partial.** Dialog and message-bubble UI were extracted, but HTTP/status handling was not consolidated and listing cards, form fields, page headers, and empty states remain in the controller.
- **Task 5 is partial.** Screen lifecycle/navigation tests and screen-level fake-gateway data/error tests were not added. The fake-gateway UI coverage currently exercises the marketplace.
- Existing UI behavior still depends on live JavaFX/Supabase interactions that the automated test suite does not verify end-to-end.
- `DialogService` purpose mapping is unit-tested; actual modal-window presentation and operating-system window decoration are not tested in a headless test run.

## Bugs found but not fixed

No additional bugs were intentionally changed outside Task 1. The refactor remains incomplete; the uncompleted work above is a delivery limitation, not a claim that those existing paths were verified or repaired.
