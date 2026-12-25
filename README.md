# EventFinder

A local event search platform built for the Vistula "IT Elective" shared semester
project. It lets a user search for nearby events (concerts, markets, sports,
etc.) via the [Eventer.im](https://eventer.im) public API, and save the ones
they like to a personal list of favorites with their own notes.

## Table of contents

- [Functionality](#functionality)
- [Architecture](#architecture)
- [Setup & run instructions](#setup--run-instructions)
- [API examples](#api-examples)
- [Screenshots](#screenshots)
- [Demonstration](#demonstration)
- [Authors & contributions](#authors--contributions)
- [Project status: what's done, what's left](#project-status-whats-done-whats-left)

## Functionality

- **Search** for events near any latitude/longitude, within a radius, for a
  given time window (today / tomorrow / this weekend / this week), using the
  "Use my location" button or manually entered coordinates.
- **Save** a search result to a personal **Favorites** list (one click).
- **Favorites CRUD**: view all saved events, edit a personal note on each one,
  and remove a favorite — a full create/read/update/delete workflow backed by
  a real database, independent of the upstream Eventer.im API.
- Duplicate favorites, missing records, and upstream API failures are all
  handled with clear HTTP status codes and JSON error bodies instead of stack
  traces.

## Architecture

```
Browser (static/index.html + app.js)
        │  fetch() — JSON over HTTP
        ▼
Spring Boot REST API (this repo)
 ├── controller/   EventSearchController, FavoriteEventController
 ├── service/      EventSearchService, FavoriteEventService
 ├── external/     EventerApiClient  ──────────────▶  https://eventer.im/v1
 ├── repository/   FavoriteEventRepository (Spring Data JPA)
 ├── domain/       FavoriteEvent (JPA entity)
 └── exception/    GlobalExceptionHandler (404 / 409 / 400 / 502 / 500)
        │
        ▼
   H2 database (file-based, data/eventfinder.mv.db)
```

- **Backend**: Java 21, Spring Boot 3.3 (Web, Data JPA, Validation).
- **Persistence**: H2, file-based so data survives restarts (easy to demo
  without installing a separate database server). Swapping in PostgreSQL only
  needs a different `spring.datasource.*` and the matching JDBC driver — no
  code changes, since all data access goes through Spring Data JPA.
- **External integration**: `EventerApiClient` wraps the public Eventer.im
  explore/events search endpoint:
  ```
  curl "https://eventer.im/v1/explore/events?latitude=52.2297&longitude=21.0122&radiusKm=25&when=weekend&limit=20"
  ```
  The service layer flattens Eventer's large nested JSON payload into a small
  `EventSummaryDto` the frontend actually needs, and cross-references each
  event against the favorites table so results already saved are flagged.
- **Frontend**: plain HTML/CSS/JS (no build step), served by Spring Boot as
  static resources, talking to the backend only through `/api/...` JSON
  endpoints.

## Setup & run instructions

### Prerequisites

- JDK 21+ (tested with 21 and 27)
- Maven 3.9+ (a wrapper is not included; use a locally installed `mvn`)
- Internet access (the search feature calls the public Eventer.im API)

### Run it

```bash
mvn spring-boot:run
```

Then open **http://localhost:8080** in a browser.

### Run the tests

```bash
mvn test
```

### Build a runnable jar

```bash
mvn package
java -jar target/eventfinder.jar
```

### Configuration

All configuration lives in `src/main/resources/application.yml`:

| Property | Default | Purpose |
|---|---|---|
| `server.port` | `8080` | HTTP port |
| `spring.datasource.url` | `jdbc:h2:file:./data/eventfinder` | Where favorites are persisted |
| `eventer.base-url` | `https://eventer.im/v1` | Upstream API base URL |
| `eventer.connect-timeout-ms` / `read-timeout-ms` | `5000` / `8000` | Upstream call timeouts |

The H2 console is enabled at `/h2-console` (JDBC URL as above, user `sa`, no
password) for inspecting the favorites table during development.

## API examples

### Search events

```bash
curl "http://localhost:8080/api/events/search?latitude=52.2297&longitude=21.0122&radiusKm=25&when=weekend&limit=20"
```

Returns:

```json
{
  "events": [
    {
      "externalEventId": "6b1bd268b609ecf0390c3342",
      "name": "Jarmark Warszawski 2026",
      "startsAt": "2026-11-20T10:00:00.000Z",
      "endsAt": "2027-01-06T21:00:00.000Z",
      "venueName": "Plac Defilad przy Pałacu Kultury i Nauki · Warszawa",
      "city": "Warszawa",
      "categoryKey": "markets-christmas",
      "categoryName": "Christmas market",
      "imageUrl": "https://...",
      "latitude": 52.231762,
      "longitude": 21.005782,
      "distanceKm": 0.5,
      "isFree": true,
      "currency": "PLN",
      "minPriceMinor": 0,
      "tags": ["jarmark świąteczny", "boże narodzenie", "warszawa"],
      "alreadySaved": false
    }
  ],
  "nextCursor": null,
  "total": 2
}
```

### Save a favorite (Create)

```bash
curl -X POST http://localhost:8080/api/favorites \
  -H "Content-Type: application/json" \
  -d '{
        "externalEventId": "6b1bd268b609ecf0390c3342",
        "name": "Jarmark Warszawski 2026",
        "startsAt": "2026-11-20T10:00:00Z",
        "endsAt": "2027-01-06T21:00:00Z",
        "venueName": "Plac Defilad",
        "city": "Warszawa",
        "categoryKey": "markets-christmas",
        "categoryName": "Christmas market",
        "isFree": true,
        "currency": "PLN",
        "minPriceMinor": 0,
        "notes": "Wanna check this out"
      }'
```

### List favorites (Read)

```bash
curl http://localhost:8080/api/favorites
```

### Update a favorite's note (Update)

```bash
curl -X PUT http://localhost:8080/api/favorites/1 \
  -H "Content-Type: application/json" \
  -d '{"notes": "Updated note - bring warm clothes"}'
```

### Remove a favorite (Delete)

```bash
curl -X DELETE http://localhost:8080/api/favorites/1
```

### Error responses

| Situation | Status |
|---|---|
| Favorite not found | `404 Not Found` |
| Saving the same event twice | `409 Conflict` |
| Invalid request body (missing required field) | `400 Bad Request` |
| Eventer.im unreachable or erroring | `502 Bad Gateway` |

## Screenshots

Search results (dark theme, card grid):

![Search results](docs/screenshots/search-results.jpg)

Saving an event to favorites:

![Event saved](docs/screenshots/event-saved.jpg)

The Favorites tab, with an editable note per event:

![My Favorites](docs/screenshots/my-favorites.jpg)

## Demonstration

This milestone was verified by running the app locally
(`mvn spring-boot:run`) and exercising the full search → save → edit note →
remove flow through the UI and via `curl`, as shown above.

> **TODO (team):** replace this section with a link to the public deployment
> once it exists (see [Project status](#project-status-whats-done-whats-left)),
> or with a recording/GIF of the demo if staying at the 3.0/3.5 tier.

## Authors & contributions

| Name | Contribution |
|---|---|
| Rida El Kouri | Backend (Spring Boot REST API, Eventer.im integration, favorites CRUD, persistence, tests), frontend UI, this README |
| _Teammate name (My team mate)_ | _Fill in once the remaining work below is picked up_ |

> **TODO (team):** replace the placeholders above with the real contributors
> and keep this table in sync with Git history / merged Pull Requests, as
> required by the grading rubric ("Evidence of collaboration through Git
> commits and Pull Requests").

## Project status: what's done, what's left

This repository intentionally covers roughly **60%** of the full assignment
scope — a working, tested, end-to-end vertical slice — so the rest of the
team has a solid, documented base to build the remaining features on as
separate commits/PRs.

### Done

- Spring Boot REST API with a clean layered structure (controller → service →
  repository/external client).
- Real external API integration (Eventer.im) with request mapping, timeouts,
  and upstream-failure handling (502).
- Persistent storage (H2) with full CRUD on favorite events (create, list,
  get one, update note, delete), including conflict (409) and not-found (404)
  handling.
- Input validation on the favorites API (`400` with field-level messages).
- A working, usable web UI (search + favorites tabs) served by the backend,
  manually tested end-to-end (see screenshots above).
- Unit tests for both services (`FavoriteEventServiceTest`,
  `EventSearchServiceTest`) and one full-stack integration test
  (`FavoriteEventControllerIntegrationTest`) exercising the favorites CRUD
  lifecycle against a real in-memory database.

### Left to do (~40%)

1. **Authentication & per-user data.** Favorites are currently global (single
   shared list, no login). Add user accounts (e.g. Spring Security + a
   `User` entity) and scope `FavoriteEvent` rows to the logged-in user.
2. **Production database.** Swap the H2 file for PostgreSQL for anything
   beyond local grading demos; add a `docker-compose.yml` with a Postgres
   service and the matching Spring profile.
3. **Public deployment**, mandatory for grades above 3.5 per the rubric
   (e.g. Railway, Render, Fly.io, or a university-provided VM). Needs a
   `Dockerfile` and externalized configuration (env vars for DB URL/secrets).
4. **Pagination.** The search endpoint already returns Eventer's
   `nextCursor`; the UI needs a "load more" control that passes it back as
   the `cursor` query parameter.
5. **Caching / rate-limit protection** for the Eventer.im client (a short-lived
   cache per query to avoid hammering the upstream API and to make repeated
   demo searches instant).
6. **More endpoints/tests**: controller-level tests for
   `EventSearchController` and the `GlobalExceptionHandler`, plus a documented
   OpenAPI/Swagger spec (`springdoc-openapi` is a one-dependency addition).
7. **CI pipeline** (GitHub Actions workflow running `mvn test` on every push/PR)
   to make the "evidence of collaboration" easy to demonstrate automatically.
8. **UI polish**: loading skeletons, pagination controls, basic accessibility
   pass (contrast/labels), and surfacing validation errors from the API in
   the save-favorite form instead of a plain `alert()`.
9. **Favorites search/sort/filter** (by date, category, or free-text over the
   saved notes) once the list grows beyond a handful of items.

Each of the items above is scoped to be a reasonable, independent
commit/Pull Request for a teammate to pick up.
