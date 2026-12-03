# Cabpool

Cabpool is a Java web application for people who already have a cab arranged and want to share its fare. Each ride has one pickup, one destination, a departure time, a fixed fare, and a limited number of seats.

The browser interface is written in Java with Vaadin Flow. Spring Boot, Spring Security, and Spring JDBC handle accounts, permissions, and booking. Flyway applies the database schema. PostgreSQL is the main database. A file-backed H2 profile makes a local demo easy to start.

## Run locally

Use Java 21 or newer. If you have the packaged ZIP, it includes `Cabpool.jar`. Run it from the extracted folder, then open http://127.0.0.1:8080:

```sh
java -jar Cabpool.jar --server.address=127.0.0.1
```

If you cloned this repository, or changed the source, build and start it with:

```sh
./mvnw -Pproduction -DskipTests package
java -jar target/cabpool-1.0-SNAPSHOT.jar --server.address=127.0.0.1
```

On Windows, use `mvnw.cmd` in place of `./mvnw`. The first build downloads dependencies and may use Node to build Vaadin's assets. The production JAR serves its bundled frontend.

The default local profile starts with sample records when its database is empty. The shared demo password is `CabpoolDemo123!`. Accounts include `asha@cabpool.test`, `rohan@cabpool.test`, `meera@cabpool.test`, and `kabir@cabpool.test`. Login still verifies a stored bcrypt hash. Changes are saved under `data/` and persist across restarts. Run from a fresh working directory to get a clean demo with new departure dates.

## Run with PostgreSQL

Install Docker Compose or use a PostgreSQL instance. For Compose, copy `.env.example` to `.env`, set your own database password there, then run:

```sh
docker compose up -d db
```

Set the same `DB_PASSWORD` in the environment of the Java process and run:

```sh
java -jar Cabpool.jar --spring.profiles.active=postgres --server.address=127.0.0.1
```

If you built from source, replace `Cabpool.jar` with `target/cabpool-1.0-SNAPSHOT.jar` in that command.

The defaults are database `cabpool`, user `cabpool`, and `jdbc:postgresql://localhost:5432/cabpool`. Override with `DB_URL` and `DB_USER` for an existing instance. PostgreSQL starts without demo accounts. Register accounts in the browser or explicitly set `SEED_DEMO=true` for an empty, disposable lab database.

## Follow one booking through the code

1. `ui/RideView` sends a join request to `ride/RideService`.
2. `account/AccountService` reads the authenticated user from Spring Security.
3. The service opens a transaction, locks the ride row, then checks departure, membership, and capacity.
4. `ride/RideRepository` inserts or reactivates the booking. The database enforces one row per ride and user.
5. The view refreshes. `ride/FareCalculator` allocates the fare in whole paise. ₹100 divided among three people becomes ₹33.34, ₹33.33, and ₹33.33.

Only the organizer can settle fares, cancel the entire trip, or mark a finalized trip complete after departure. Joining and cancelling a seat stop at departure. The organizer can still finalize fares for existing passengers, and the database stores the final shares. The organizer and booked passengers see passenger names. Other signed-in users see numbered passenger labels. The organizer’s name is visible on the ride listing.

```mermaid
erDiagram
    USERS ||--o{ RIDES : organizes
    CABS ||--o{ RIDES : used_for
    USERS ||--o{ BOOKINGS : makes
    RIDES ||--o{ BOOKINGS : contains
```

## Lab demonstration

1. Sign in as Asha and offer a ₹600 ride with four passenger seats. Show that Asha already has a seat.
2. Open a second browser session as Meera. Search by destination, view the projected ₹300 share, and join. Refresh Asha's view to show the same booking in both sessions.
3. Cancel and rejoin as Meera. Watch the estimate recalculate. Finalize as Asha and verify that Meera can no longer change her seat.
4. Restart the app and sign in again. Show the booking and final shares in My rides.
5. Open the migration and booking service to explain foreign keys, unique constraints, and how two requests for the last seat are handled.

| Rubric | Evidence |
| --- | --- |
| Problem and project design (2) | Shared-ride problem, booking rules, ER diagram |
| Frontend (2) | Vaadin navigation, accessible forms, route search, responsive layouts |
| Backend and database (3) | Spring Security, transactional SQL, four tables, Flyway and PostgreSQL |
| Functionality (3) | Register, sign in, offer, search, join, cancel, finalize and see history |
| Code quality (2) | Views, services, database access and fare logic have separate responsibilities |
| Testing (1) | Fare and integration tests, including competing requests for the last seat |
| Demonstration and viva (2) | Two accounts, persistent data and a walkthrough of a booking |

```sh
./mvnw -Dvaadin.skip=true test
```

The full suite starts a temporary PostgreSQL server alongside H2 tests. It needs a non-root user and permission to start a local database process. To run the fare and H2 checks only, use `-Dtest=FareCalculatorTest,PoolingIntegrationTest`.

Click **Cabpool** in the sidebar at any time to return to **Find a ride**. See the [design notes](docs/DESIGN.md) for the template source and the [verification report](docs/VERIFICATION.md) for the fixes and checks in this release.
