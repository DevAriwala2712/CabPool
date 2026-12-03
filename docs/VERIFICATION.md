# Cabpool release verification

## Review and fixes

| Finding | Change |
| --- | --- |
| Sidebar labels inherited a dark foreground from the underlying light theme | The side navigation link part now has an explicit, light foreground for normal, hovered, focused, and selected states. Keyboard focus uses an amber outline. |
| Cabpool branding did not navigate | The sidebar logo is a keyboard-accessible link to Find a ride. |
| Uppercasing a cab registration could exceed the database limit | The service validates the uppercase value before inserting it. |
| Passenger names were visible beyond the sharing group | Organizers and booked passengers see names. Other signed-in viewers see numbered labels. Fare estimates remain visible. |
| Future finalized rides could be marked complete | The service and the interface require departure before completion. Booking and seat cancellation still close at departure, and an organizer can finalize existing shares afterwards. |
| Cancelled and full rides could display inconsistent booking text | The detail view describes cancelled rides accurately and shows Full when all seats are taken. |
| Validation feedback was easy to miss | Registration, offer, and account forms retain error messages. The registration form marks and focuses a mismatched password confirmation. |

## Checks performed

- The Java suite passed **23 tests** with zero failures. It ran the booking contract on actual PostgreSQL and H2, including concurrent requests for the last seat, ownership checks, cancellation, and exact fare splitting.
- The packaged Vaadin production build started and served the login page.
- Chrome verified the local H2 flow across separate authenticated sessions. It covered denied anonymous access, incorrect passwords, registration validation, offer validation, ride creation, search, joining, watching another account’s booking, cancelling and rejoining a seat, full-ride rejection, fare finalization, whole-trip cancellation, history, profile changes, and sign-out.
- An account created through the browser and its finalized ₹100 trip survived a server restart. The organizer’s final share remained ₹33.34.
- Chrome verified the Cabpool link from My rides, hover foreground and background, and visible keyboard focus at 1440px. The layouts were inspected at 1440px and 390px, with overflow checks at 390px and 320px.
- The source and runnable JAR in the release ZIP contain neither the browser test database nor local environment credentials.

To repeat the lab flow, follow the [README](../README.md). Run `./mvnw -Dvaadin.skip=true test` for the Java suite. The temporary PostgreSQL server requires a non-root user and permission to launch a local process.
