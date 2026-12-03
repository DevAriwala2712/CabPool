# Cabpool design system and template provenance

## Existing foundation

This project adapts the official [Vaadin Spring Boot starter, v24](https://github.com/vaadin/skeleton-starter-flow-spring/tree/v24), downloaded December 3, 2026. Its Maven wrapper, dependency/build setup and license are retained. Commercial TestBench and paid component dependencies are removed. The UI uses Vaadin's [AppLayout navigation pattern](https://vaadin.com/docs/latest/components/app-layout) with SideNav and the Lumo design system. The design adapts those components for shared journeys.

The source archive SHA-256 is recorded in TEMPLATE.sha256. LICENSE.md contains the starter's license. Vaadin components retain their own upstream licenses.

## Concrete design rules

- One font family: system sans-serif for readable, locally available text.
- Body 16px, labels 14px, secondary metadata no smaller than 13px; headings use a limited scale.
- Ink #172b36, white #ffffff, background #f5f7f8, muted text #536571, amber #f4bd50. Primary buttons use dark text on amber.
- Spacing scale: 4, 8, 12, 16, 24, 32, 48px. Shared control corners and border colors.
- One navigation shell and one reusable page header. One reusable journey component across browse and account history.
- Ride information hierarchy: route first, departure second, seats and share clearly grouped. Every share says whether it is estimated or final.
- A primary action per section. Secondary actions stay outlined or quiet; destructive actions require confirmation.
- Icons come from Vaadin's one icon set. No emoji substitutes.
- Empty results, validation errors, closed rides and expired sessions have useful next steps.
- Mobile uses the same components stacked, with a collapsible navigation drawer. Keyboard focus remains visible.

## Avoiding generic AI frontend patterns

[NN/g's evaluation](https://www.nngroup.com/articles/ai-prototyping/) found that AI prototyping tools often reproduce generic styles and struggle with nuanced task decisions. Applied responses in this project:

| Failure pattern | Concrete response |
| --- | --- |
| Unrelated colors, radii and components per screen | Central Lumo tokens and shared UI helpers |
| Repeated decorative dashboard cards | Journey rows, a focused booking panel and useful forms |
| Invented metrics, testimonials or trust badges | Display database-backed ride information only |
| Hero content that delays the actual task | Search and upcoming rides appear immediately after login |
| Empty buttons and unclear disabled actions | Every action is connected to backend behavior; state explains availability |
| Price labels that conceal assumptions | Separate current share, projected share after joining and final share |
| Desktop screenshot polish with broken small screens | Inspect desktop and mobile widths and test keyboard access |
| Visual variation used as a substitute for hierarchy | Consistent heading scale, alignment and restrained accent color |

## Screens

Login and registration share a two-column layout with a transit route illustration and focused form. The authenticated shell has Find a ride, My rides, Offer a ride and Account. Browse has a search strip and journey list; details use route/passengers on the left and one booking summary on the right. The create form groups route, departure, cab and fare fields. No external fonts or decorative images are required to run offline after build.

Runtime: Vaadin 25.3.7, Spring Boot 4.0.10 and Java 21+. The original official starter was upgraded to a Vaadin line with free maintenance. The theme is Lumo plus a single application stylesheet.

The dark sidebar sets its own light link colors for resting, hovered, selected, and keyboard-focused states. Keyboard focus has an amber outline. The Cabpool brand is a link to Find a ride. At 400px and narrower, search fields stack in one column.
