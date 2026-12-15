# link-index

A curated directory of video links: hand-picked videos sorted into collections and tags, each with its place in the series, the series status and a short curator's note. Visitors browse, search and suggest links; the owner signs in to approve, edit and feature them.

The first catalog is analog horror (LOCAL58, Gemini Home Entertainment, Kane Pixels' Backrooms, Marble Hornets, Petscop), all linked from the creators' own channels.

**Stack:** Java 21, Spring Boot 3.5, Spring Data JPA, Spring Security, H2, JUnit 5 and MockMvc. The front-end is plain HTML, CSS and JavaScript served by the same app.

## Run it

You need Java 21. The Maven wrapper downloads Maven the first time.

```bash
# macOS / Linux
export LINKINDEX_OWNER_PASSWORD='choose-a-password'
./mvnw spring-boot:run
```

```powershell
# Windows PowerShell
$env:LINKINDEX_OWNER_PASSWORD = "choose-a-password"
.\mvnw.cmd spring-boot:run
```

Open http://localhost:8080. An empty database is filled with the 12 starter links. Click **Edit mode** and sign in as `owner` with your password to manage links.

With no password set, the app makes one up and prints it in the log at startup.

## Test it

```bash
./mvnw test
```

45 tests: URL parsing and tag rules, every API endpoint with MockMvc, the sign-in and permission rules, the starter catalog, and a real-HTTP run of the browser's sign-in flow.

## Who can do what

| Action | Visitor | Owner |
|---|---|---|
| Browse approved links, collections, tags, settings | Yes | Yes |
| Suggest a link (always saved as pending, never featured) | Yes | Yes (goes live at once) |
| Count a click on an approved link | Yes | Yes |
| See the pending and rejected queue | No (401) | Yes |
| Edit, approve, reject, feature, delete links | No (401) | Yes |
| Add, rename, reorder, delete collections | No (401) | Yes |
| Change site name, tagline, accent | No (401) | Yes |

The owner signs in with a session cookie (`POST /api/auth/login`, form fields `username` and `password`) and signs out with `POST /api/auth/logout`. `GET /api/auth/me` answers `{"owner": true|false, "username": ...}`.

Every POST, PATCH, PUT and DELETE needs CSRF protection: the server sets an `XSRF-TOKEN` cookie and the front-end copies it into an `X-XSRF-TOKEN` header. See `SpaCsrfTokenRequestHandler`.

## API

```
GET    /api/health                      -> {"status":"ok"}
GET    /api/links?q=&tag=&collection=&status=approved|pending|rejected&sort=new|popular
                                        -> {"items":[Link], "total":n}
POST   /api/links                       -> 201 Link
PATCH  /api/links/{id}                  -> Link            (owner)
DELETE /api/links/{id}                  -> 204             (owner)
POST   /api/links/{id}/click            -> {"clicks":n}
GET    /api/collections                 -> [Collection]
POST   /api/collections                 -> 201 Collection  (owner)
PATCH  /api/collections/{id}            -> Collection      (owner)
DELETE /api/collections/{id}            -> 204             (owner)
GET    /api/tags                        -> [{"tag":"...","count":n}]
GET    /api/settings                    -> Settings
PUT    /api/settings                    -> Settings        (owner)

Link       = {id, url, provider: youtube|vimeo|other, videoId, title, author, description,
              tags[], collection, status: approved|pending|rejected, featured, clicks, createdAt,
              series, watchOrder (0 = none), seriesStatus: ongoing|complete|hiatus|standalone|"",
              note (max 500 chars)}
Collection = {id, name, description, order}
Settings   = {siteName, tagline, accent}
```

Errors are JSON: `{"error": "bad_request", "message": "Use a full address that starts with https://"}`. The front-end shows `message` as is.

## Project layout

```
src/main/java/io/github/dalejherring/linkindex/
  link/         Link entity, URL parsing, service, controller
  collection/   collections
  settings/     site name, tagline, accent
  security/     owner account, sign-in, CSRF, who-can-do-what rules
  seed/         loads the starter catalog into an empty database
  web/          health check, error format, ids
src/main/resources/static/   the front-end (index.html, app.css, app.js)
src/main/resources/seed/     starter catalog (seed.json)
```

## Docs

- [AWS Certified Developer – Associate (DVA-C03) study plan](docs/aws-dva-c03-study-plan.md): 13 weeks to mid-March 2027, hands-on labs built on this app, 65 daily drills.
- [Hosting options](docs/hosting-options.md): what it costs to run this app and a .com domain, checked Dec 15, 2026.

## Before going public

- Set `LINKINDEX_OWNER_PASSWORD_HASH` to a BCrypt hash instead of a plain password.
- Serve over HTTPS and set `SERVER_SERVLET_SESSION_COOKIE_SECURE=true`.
- Move from the H2 file in `./data` to a hosted database.
- Limit repeated sign-in attempts.
