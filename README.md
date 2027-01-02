# EventFinder

[![CI && CD](https://github.com/79726-rida/it-elective-shared-semester-project/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/79726-rida/it-elective-shared-semester-project/actions/workflows/ci.yml)

## Authors & contributions

| Name | Contribution |
|---|---|
| Rida El Kouri (79726) | Backend (Spring Boot REST API, Eventer.im integration, favorites CRUD, persistence, tests), frontend UI, this README |
| Ziad Karoune (79761) | Input validation and error handling, search caching, Flyway migrations and PostgreSQL support, user accounts and per-user favorites, favorites search/filter/statistics (API and UI), load-more paging, UI redesign with city search, accessibility, OpenAPI docs, Docker, AWS deployment with HTTPS, CI and automatic deployment, related tests |
| Meryem Abbassi (79757) | Calendar export of saved events: iCalendar (`.ics`) service and REST endpoint, "Add to calendar" link in the UI, unit and integration tests, documentation of the feature |

## Live on AWS: <https://eventfinder-vistula.duckdns.org>

The application is deployed on **AWS EC2** and publicly available over HTTPS.

| | |
|---|---|
| **Application** | <https://eventfinder-vistula.duckdns.org> |
| **API documentation** | <https://eventfinder-vistula.duckdns.org/swagger-ui.html> |
| **Hosting** | AWS EC2 (Amazon Linux), Docker Compose, PostgreSQL 16 |
| **Domain and HTTPS** | DuckDNS subdomain, nginx, Let's Encrypt certificate |
| **Delivery** | GitHub Actions tests and deploys every merge to `main` |

See [Deployment](#deployment) for how it is set up.

## About

A local event search platform built for the Vistula "IT Elective" shared semester
project. It lets a user search for nearby events (concerts, markets, sports,
etc.) via the [Eventer.im](https://eventer.im) public API, and save the ones
they like to a personal list of favorites with their own notes.

## Table of contents

- [Authors & contributions](#authors--contributions)
- [Functionality](#functionality)
- [Architecture](#architecture)
- [Database](#database)
- [Security](#security)
- [Setup & run instructions](#setup--run-instructions)
- [Deployment](#deployment)
- [Tests & CI](#tests--ci)
- [API examples](#api-examples)
- [Screenshots](#screenshots)
- [Demonstration](#demonstration)
- [Known limitations](#known-limitations)

## Functionality

- **Search** for events around a city or your current location, within a radius,
  for a given time window (today / tomorrow / this weekend / this week). Events
  without a picture get a placeholder image.
- **Load more** results page by page.
- **Accounts**: register, log in and log out. Searching works without an
  account; saving asks you to log in and then finishes the save.
- **Save** a search result to a personal **Favorites** list (one click).
- **Favorites CRUD**: view your saved events, edit a personal note on each one,
  and remove a favorite. Every user sees only their own list.
- **Find favorites** by text (name, note, venue, city), category and "upcoming
  only"; sort by event date, name or most recently saved.
- **Add to calendar**: download a saved event as an `.ics` file for Google
  Calendar, Apple Calendar or Outlook.
- **Category summary**: number, share and upcoming count of saved events per
  category, computed in SQL.
- Invalid input, duplicate favorites, missing records, and upstream API
  failures are all handled with clear HTTP status codes and JSON error bodies.

## Architecture

```
Browser (static/index.html + app.js)
        │  fetch() — JSON over HTTP
        ▼
Spring Boot REST API (this repo)
 ├── security/     SecurityConfig (session login, who may call what)
 ├── controller/   EventSearchController, FavoriteEventController, AuthController
 ├── service/      EventSearchService, FavoriteEventService, CalendarExportService, UserService
 ├── external/     EventerApiClient ──▶ 5-minute cache ──▶ https://eventer.im/v1
 ├── repository/   FavoriteEventRepository, AppUserRepository (Spring Data JPA)
 ├── domain/       FavoriteEvent, AppUser (JPA entities)
 └── exception/    GlobalExceptionHandler (400 / 401 / 404 / 409 / 502 / 500)
        │
        ▼
   Flyway migrations ──▶ H2 file (default)  or  PostgreSQL (profile "postgres")
```

- **Backend**: Java 21, Spring Boot 3.3 (Web, Data JPA, Validation, Security,
  Cache, Actuator).
- **Persistence**: an H2 file by default, so the app runs without installing
  anything; PostgreSQL for deployment. The same SQL migrations run on both.
- **External integration**: `EventerApiClient` wraps the public Eventer.im
  explore/events search endpoint:
  ```
  curl "https://eventer.im/v1/explore/events?latitude=52.2297&longitude=21.0122&radiusKm=25&when=weekend&limit=20"
  ```
  The service layer flattens Eventer's large nested JSON payload into a small
  `EventSummaryDto` the frontend actually needs, and cross-references each
  event against the user's favorites (one query per page) so results already
  saved are flagged. Identical searches are answered from a cache for 5 minutes.
- **Frontend**: plain HTML/CSS/JS (no build step), served by Spring Boot as
  static resources, talking to the backend only through `/api/...` JSON
  endpoints.

## Database

```mermaid
erDiagram
    app_users ||--o{ favorite_events : saves
    app_users {
        bigint id PK
        varchar username UK
        varchar password_hash
        timestamptz created_at
    }
    favorite_events {
        bigint id PK
        bigint user_id FK
        varchar external_event_id "unique per user"
        varchar name
        timestamptz starts_at
        varchar category_key
        varchar notes
        timestamptz saved_at
    }
```

(`favorite_events` also holds a snapshot of the venue, city, price, image and
coordinates.) The schema is defined by the migrations in
`src/main/resources/db/migration`; Hibernate only validates against it. The
category summary uses `GROUP BY`, `COUNT(*) FILTER (...)` and a window function,
see `FavoriteEventRepository.statsByCategory`.

## Security

- Passwords are stored as BCrypt hashes.
- Login creates a server-side session. Its cookie is `HttpOnly` (JavaScript
  cannot read it) and `SameSite=Strict` (other sites cannot make the browser
  send it, which is why CSRF tokens are not needed).
- Every favorites query includes the owner's id. Someone else's favorite
  returns `404`, the same as one that does not exist.
- Database credentials come from `.env` or environment variables, never from
  the repository.

## Setup & run instructions

### Prerequisites

- JDK 21+ (tested with 21 and 27)
- Maven 3.9+ (a wrapper is not included; use a locally installed `mvn`)
- Internet access (the search feature calls the public Eventer.im API)

### Create your `.env`

Credentials are never stored in the repository. Copy the template and set
`DB_USER` and `DB_PASSWORD` to values of your choice; `.env` is ignored by Git.

```bash
cp .env.example .env
```

The app, Docker Compose and the local database all read this file. Real
environment variables take priority over it.

### Run it

```bash
mvn spring-boot:run
```

Then open **http://localhost:8080** in a browser.

### Run it with PostgreSQL (Docker)

```bash
docker compose up --build
```

Or start only the database and run the app from Maven:

```bash
docker compose up -d db
SPRING_PROFILES_ACTIVE=postgres mvn spring-boot:run
```

### Build a runnable jar

```bash
mvn package
java -jar target/eventfinder.jar
```

### Configuration

Defaults live in `src/main/resources/application.yml` and
`application-postgres.yml`:

| Property | Default | Purpose |
|---|---|---|
| `server.port` | `8080` | HTTP port |
| `spring.datasource.url` | `jdbc:h2:file:./data/eventfinder-v2` | Where favorites are persisted |
| `eventer.base-url` | `https://eventer.im/v1` | Upstream API base URL |
| `eventer.connect-timeout-ms` / `read-timeout-ms` | `5000` / `8000` | Upstream call timeouts |

Environment variables for deployment:

| Variable | Default | Purpose |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | – | `postgres` switches from H2 to PostgreSQL |
| `PORT` | `8080` | HTTP port |
| `DB_HOST`, `DB_PORT`, `DB_NAME` | `localhost`, `5432`, `eventfinder` | Database address |
| `DB_USER`, `DB_PASSWORD` | none, required | Database login |
| `DB_SSLMODE` | `prefer` | `require` for a hosted database |
| `COOKIE_SECURE` | `false` | `true` when served over HTTPS |

## Deployment

### AWS EC2 with Docker Compose

The live application runs on an Amazon Linux EC2 instance as two containers,
the Spring Boot app and PostgreSQL, behind nginx. nginx handles HTTPS with a
Let's Encrypt certificate; neither container is reachable from the internet.

```
Browser ──https──▶ nginx :443 ──▶ 127.0.0.1:8081 ──▶ app container :8080 ──▶ db container :5432
```

1. Install Docker with the Compose and Buildx plugins, and clone this repository.
2. Create `.env` on the server with `APP_PORT=8081`, `DB_NAME`, `DB_USER` and a
   random `DB_PASSWORD` (for example from `openssl rand -hex 24`).
3. Create `docker-compose.override.yml` next to `docker-compose.yml`:

   ```yaml
   services:
     db:
       restart: unless-stopped
       ports: !reset []
     app:
       restart: unless-stopped
       environment:
         COOKIE_SECURE: "true"
       ports: !override
         - "127.0.0.1:${APP_PORT}:8080"
   ```

4. Run `sudo docker compose up -d --build` and check
   `curl http://localhost:8081/actuator/health`.
5. Allow ports 80 and 443 in the security group and point the domain at the
   server's IP address.
6. Create `/etc/nginx/conf.d/eventfinder.conf`:

   ```nginx
   server {
       listen 80;
       listen [::]:80;
       server_name eventfinder-vistula.duckdns.org;

       location / {
           proxy_pass http://127.0.0.1:8081;
           proxy_set_header Host $host;
           proxy_set_header X-Real-IP $remote_addr;
           proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
           proxy_set_header X-Forwarded-Proto $scheme;
       }
   }
   ```

7. Reload nginx and add HTTPS:

   ```bash
   sudo nginx -t && sudo systemctl reload nginx
   sudo certbot --nginx -d eventfinder-vistula.duckdns.org --redirect
   ```

Every merge to `main` is deployed automatically: when the tests pass, GitHub
Actions builds the jar and sends it to the server with a key that can only run
the deploy script. The server packs the jar with `Dockerfile.runtime`, so it
never has to compile anything, and returns to the previous version if the new
one does not become healthy.
To deploy without a new merge, open **Actions → CI && CD → Run workflow**.

### Alternative: Render

The repository contains a `Dockerfile` and a Render blueprint (`render.yaml`).

1. Create a free PostgreSQL project at [Neon](https://neon.com) and copy the
   host, database name, user and password of the **direct** (not pooled)
   connection.
2. In [Render](https://render.com), choose **New → Blueprint**, connect this
   repository and enter those four values.
3. Render builds the image, Flyway creates the tables on first start, and
   `/actuator/health` tells Render when the app is up.

## Tests & CI

```bash
mvn test
```

- Unit tests for the services.
- Integration tests through the real HTTP API and database: accounts, favorites
  CRUD, isolation between users, filters, statistics, validation.
- The Eventer.im client is tested against a local stub server (caching, URL
  encoding, upstream failures), so the tests need no internet connection.
- GitHub Actions (`.github/workflows/ci.yml`) runs all tests on every push to
  `main`, once on H2 and once on PostgreSQL, and deploys only if both pass.

## API examples

The full, interactive documentation is at `/swagger-ui.html`.

### Register and log in

The favorites endpoints need a session. `-c` stores the cookie, `-b` sends it:

```bash
curl -c cookies.txt -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username": "anna", "password": "choose-a-password"}'
```

`POST /api/auth/login` takes the same body, `GET /api/auth/me` returns the
current user and `POST /api/auth/logout` ends the session.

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

When `nextCursor` is not null, pass it back as `&cursor=...` to get the next page.

### Save a favorite (Create)

```bash
curl -b cookies.txt -X POST http://localhost:8080/api/favorites \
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
curl -b cookies.txt http://localhost:8080/api/favorites
curl -b cookies.txt "http://localhost:8080/api/favorites?q=jazz&upcomingOnly=true&sort=name"
curl -b cookies.txt http://localhost:8080/api/favorites/stats
```

`sort` is `date` (default), `saved` or `name`; `category` filters by category key.

### Download a favorite as a calendar file

```bash
curl -b cookies.txt -o event.ics http://localhost:8080/api/favorites/1/calendar
```

Returns `text/calendar` (iCalendar, RFC 5545) with the name, dates, place and
note. An event without a date returns `404`.

### Update a favorite's note (Update)

```bash
curl -b cookies.txt -X PUT http://localhost:8080/api/favorites/1 \
  -H "Content-Type: application/json" \
  -d '{"notes": "Updated note - bring warm clothes"}'
```

### Remove a favorite (Delete)

```bash
curl -b cookies.txt -X DELETE http://localhost:8080/api/favorites/1
```

### Error responses

| Situation | Status |
|---|---|
| Invalid parameter or request body (`fieldErrors` names the fields) | `400 Bad Request` |
| Not logged in, or wrong username or password | `401 Unauthorized` |
| Favorite not found, or it belongs to someone else | `404 Not Found` |
| Saving the same event twice, or username taken | `409 Conflict` |
| Eventer.im unreachable or erroring | `502 Bad Gateway` |

## Screenshots

![EventFinder home page](docs/screenshots/herosection.png)

## Demonstration

The application is live at <https://eventfinder-vistula.duckdns.org>.

1. Search for events near Warsaw and choose **Load more**.
2. Choose **Save to favorites**, create an account; the event is saved.
3. Open **Favorites**, add a note, filter by category, sort by name.
4. Log out and register a second user: the favorites list is empty.

## Known limitations

- Sessions are kept in memory, so restarting the app logs everyone out.
- There is no password reset and no limit on failed login attempts.
- Results depend on what Eventer.im lists for the chosen place.
