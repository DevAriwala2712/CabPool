# Cabpool Vaadin implementation plan

**Goal:** A complete Java web application for shared cab trips, with real accounts, persistent bookings, exact fare allocation, and a consistent frontend.
**Architecture:** Vaadin Flow views call Spring services; services own authorization and transactions; JDBC repositories persist to PostgreSQL. Flyway manages the schema. Local file-backed H2 is an optional quick-start profile, not the production database.
**Template:** Official vaadin/skeleton-starter-flow-spring v24, downloaded 2026-12-03. Retain its Maven wrapper, build configuration and license. Use Vaadin AppLayout, SideNav and Lumo components as the UI foundation.
**Execution:** User selected Vaadin and explicitly authorized proceeding. Implement inline under executing-plans, with tests and a final independent review.

## Design contract

Use one shell and one stylesheet: ink navigation, white content, amber primary action, neutral borders. Use one type family, 16px body, 14px form labels, 8px spacing rhythm, consistent 8px control corners. Cards are reserved for journeys and meaningful grouped information. Use Vaadin icons exclusively. Every route uses the same headers, controls, validation, status badges and empty states. No invented statistics, testimonials, stock dashboard charts, gradient hero, decorative glass, or inactive buttons.

Vaadin's official AppLayout and Lumo establish navigation, form controls and keyboard behavior. Custom styling gives the ride experience its transit identity. Mobile uses the same content and a collapsible drawer. Confirm dialogs must explain consequences. Prices distinguish the current share from the projected share after joining.

Reference research: NN/g, AI Prototyping in Real Design Contexts (https://www.nngroup.com/articles/ai-prototyping/) identifies generic visual style and weak contextual judgment. Our response is specific task hierarchy, centralized tokens, real data, uniform components, and desktop/mobile inspection.

## Scope

Register, login, logout; browse/filter future rides; create a trip with cab details; view passenger and fare breakdown; join/cancel own seat; organizer finalizes or cancels ride and marks finalized rides complete; My Rides includes organized trips and booking history; account displays identity and supports updating name. A common pickup/destination and one seat per person remain the scope. No live dispatch, maps, payment processing, or distance matching.

Bookings persist. Users have unique normalized email and BCrypt password hashes. Current identity is resolved server-side. All mutation methods require authentication. Only organizer changes ride lifecycle; only current user changes own membership. Transactions lock the ride row before checking capacity and writing. A unique ride/user constraint prevents duplicates. Cancelled users may rejoin while open and move to the end of joining order. A full or departed ride rejects joining; finalized rides reject membership changes. All fares use integer paise. Final shares are saved on finalization. The organizer can settle fares after departure without reopening seat changes.

## Schema

users(id, name, email UNIQUE, password_hash, role, created_at)
cabs(id, label, registration, capacity)
rides(id, organizer_id FK, cab_id FK, pickup, destination, departure, total_fare_paise, status, created_at)
bookings(id, ride_id FK, user_id FK, status, joined_at, final_share_paise, UNIQUE(ride_id,user_id))

## Work and verification

- [x] Foundation: adapt official starter, pin compatible versions, configure Spring Security, Flyway and PostgreSQL; document template provenance.
- [x] Core: write tests before account/fare/booking implementation. Verify normalization, hashed passwords, invalid input, exact split, duplicate/full rejection, owner authorization, departure closure and rollback.
- [x] Database: run tests against PostgreSQL with an actual native test server; verify two concurrent requests for the final seat yield one success and verify restart persistence.
- [x] Frontend: shared AppLayout and UI helper components; login/register, ride search, detail and booking, create trip, My Rides, account. Verify protected routes and real two-user flows in browser.
- [x] Delivery: responsive desktop/mobile visual audit, production frontend build, runnable JAR, README, ER/architecture explanation, test results and rubric mapping.

## Review focus

Unauthenticated and wrong-user mutations; capacity races; duplicate registration; money overflow or dropped paise; departure/finalization boundary; persisted history and cancelled bookings; stale frontend actions and clear errors; responsive layout and keyboard labels.

## Rulings

Use Spring JDBC instead of JPA so the SQL, locks and transactions are explicit and easier to explain in a student viva. Both approaches meet the database requirement; JDBC costs some handwritten SQL but removes entity/session complexity. PostgreSQL is the primary database. H2 file mode provides an additional lightweight local run option.

Runtime: Vaadin 25.3.7, Spring Boot 4.0.10 and Java 21+. The original official starter was upgraded to a Vaadin line with free maintenance. The theme is Lumo plus a single application stylesheet.


## Verification performed

- Automated suite passed 23 checks, including fare rounding, account validation, permissions and concurrent bookings on a temporary PostgreSQL server. The booking contract also passed on H2.
- Production JAR built successfully and served Vaadin without a license prompt.
- Browser checked sign-in and sign-out, registration, destination search, joining and cancelling, publishing, finalizing, and viewing a finalized ride after server restart. Desktop and 390px ride details were inspected. The browser used the file-backed H2 profile.

The [verification report](VERIFICATION.md) covers the final review and browser pass.
