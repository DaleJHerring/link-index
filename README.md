# link-index

A curated directory of video links: hand-picked videos sorted into collections and tags, each with its place in the series, the series status and a short curator's note. Visitors browse, search and suggest links; the owner signs in to approve, edit and feature them.

The first catalog is analog horror (LOCAL58, Gemini Home Entertainment, Kane Pixels' Backrooms, Marble Hornets, Petscop), all linked from the creators' own channels. Those five have written guides, and so do The Walten Files, Vita Carnis, Angel Hare, Don't Hug Me I'm Scared and Ben Drowned.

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

Open http://localhost:8080. An empty database is filled with the 12 starter links. Thirty-seven videos wait in the review queue (**Pending**) of new and existing databases alike, each with its watch order and note: 16 fill gaps in the LOCAL58, Backrooms and Petscop series, and 21 belong to the five newer guides; check each one's channel there before approving it. Click **Edit mode** and sign in as `owner` with your password to manage links.

With no password set, the app makes one up and prints it in the log at startup.

## Test it

```bash
./mvnw test
```

152 tests: URL parsing and tag rules, every API endpoint with MockMvc, review flags, the channel check, the YouTube lookup (MockRestServiceServer), the sign-in, lockout and permission rules, the starter catalog and the review-queue candidates, the skin setting, visitor addresses behind CloudFront, the series guides, tip address checks and QR codes (read back with a scanner), Amazon links and their disclosure, and a real-HTTP run of the browser's sign-in flow.

## Who can do what

| Action | Visitor | Owner |
|---|---|---|
| Browse approved links, collections, tags, settings | Yes | Yes |
| Suggest a link (always saved as pending, never featured, channel taken from YouTube) | Yes | Yes (goes live at once) |
| Count a click on an approved link | Yes | Yes |
| See the pending and rejected queue | No (401) | Yes |
| Edit, approve, reject, feature, delete links | No (401) | Yes |
| Add, rename, reorder, delete collections | No (401) | Yes |
| Change site name, tagline, accent, skin, tip addresses, Amazon tag | No (401) | Yes |

The owner signs in with a session cookie (`POST /api/auth/login`, form fields `username` and `password`) and signs out with `POST /api/auth/logout`. `GET /api/auth/me` answers `{"owner": true|false, "username": ...}`.

Five wrong passwords from one address within 15 minutes pause sign-in from that address (429 with `Retry-After`).

Every POST, PATCH, PUT and DELETE needs CSRF protection: the server sets an `XSRF-TOKEN` cookie and the front-end copies it into an `X-XSRF-TOKEN` header. See `SpaCsrfTokenRequestHandler`.

## Review flags

Each link carries `flags` for anything suggesting it isn't from the creator's own channel: `compilation`, `reaction`, `reupload`, `no-channel`, `new-channel` (a channel no approved link has), `series-channel` (the series' approved parts come from a different channel) and `unchecked` (a link waiting for review whose channel YouTube or Vimeo hasn't confirmed). A suggestion whose channel came from the lookup counts as checked; for the rest, the review queue's **Check channel** button calls `POST /api/links/{id}/check`, which saves the channel YouTube or Vimeo gives and shows the site's own title to compare. Approving a flagged suggestion, or the owner adding a link whose title looks like a compilation, reaction or re-upload, answers `409 {"error":"needs_confirmation"}` until it's sent again with `"confirm": true`. The front-end asks first.

## API

```
GET    /api/health                      -> {"status":"ok"}
GET    /api/links?q=&tag=&collection=&status=approved|pending|rejected&sort=new|popular
                                        -> {"items":[Link], "total":n}
POST   /api/links                       -> 201 Link
PATCH  /api/links/{id}                  -> Link            (owner)
DELETE /api/links/{id}                  -> 204             (owner)
POST   /api/links/{id}/click            -> {"clicks":n}
POST   /api/links/{id}/check            -> {"link":Link, "found":{"title","author","authorUrl"}}  (owner)
                                           502 lookup_failed when YouTube or Vimeo doesn't answer
GET    /api/collections                 -> [Collection]
POST   /api/collections                 -> 201 Collection  (owner)
PATCH  /api/collections/{id}            -> Collection      (owner)
DELETE /api/collections/{id}            -> 204             (owner)
GET    /api/tags                        -> [{"tag":"...","count":n}]
GET    /api/guides                      -> [{"series","url"}]
GET    /api/settings                    -> Settings
PUT    /api/settings                    -> Settings        (owner)
GET    /api/video-info?url=             -> {"found":true,"title","author","provider","videoId"} or {"found":false}
GET    /api/auth/me                     -> {"owner":bool,"username"}
POST   /api/auth/login  (form: username, password)  -> {"owner":true,...} | 401 | 429
POST   /api/auth/logout                 -> 204

Link       = {id, url, provider: youtube|vimeo|other, videoId, title, author, description,
              tags[], collection, status: approved|pending|rejected, featured, clicks, createdAt,
              series, watchOrder (0 = none), seriesStatus: ongoing|complete|hiatus|standalone|"",
              note (max 500 chars), flags[], channelCheckedAt (null until checked)}
Collection = {id, name, description, order}
Settings   = {siteName, tagline, accent, skin: broadcast|halcyon, tipBtc, tipEth, tipLtc, amazonTag}
             (a PUT without skin, a tip address or the tag leaves that one as it is; "" takes it off)
```

Errors are JSON: `{"error": "bad_request", "message": "Use a full address that starts with https://"}`. The front-end shows `message` as is.

## Project layout

```
src/main/java/io/github/dalejherring/linkindex/
  link/         Link entity, URL parsing, service, controller
  collection/   collections
  settings/     site name, tagline, accent, skin, tip addresses, Amazon tag
  guide/        series guide pages, privacy page, sitemap and robots.txt
  support/      tip addresses, their checks, QR codes and the Support page
  security/     owner account, sign-in, CSRF, who-can-do-what rules
  seed/         loads the starter catalog into an empty database, and series-gap candidates into the review queue once
  web/          the front-end page with its skin, health check, error format, ids, CloudFront headers
src/main/resources/static/   the front-end (index.html, app.css, app.js)
src/main/resources/guides/   the guides: facts and products in guides.json, one HTML file of writing each
src/main/resources/seed/     starter catalog and series-gap candidates (seed.json)
deploy/                      AWS template and the script that runs it
```

## Skins

**Settings > Skin** picks the site's look: `broadcast` (late-night TV, always dark) or `halcyon` (periwinkle and silver, light or dark to match the visitor's device). The accent colour works with both. To add a third: a block in `app.css` like Halcyon's, a line in `SKINS` in `app.js`, and its name in `SiteSettings.SKINS`.

## Pages the server writes

`/guides`, `/guides/{series}`, `/support` and `/privacy` arrive as finished HTML, so search engines and visitors without JavaScript can read them. `/sitemap.xml` and `/robots.txt` point search engines at the guides.

**To change a guide**, edit its file in `src/main/resources/guides/`. To add one, add an entry to `guides.json` and an HTML file named after its `slug`. `series` must match the series name on the links, because the guide lists the index's own approved videos of that series. Keep each guide worth reading without its videos: YouTube's rules for pages that carry ads depend on it.

**Crypto tips:** Settings > Crypto tips takes public receiving addresses for Bitcoin, Ethereum and Litecoin. With none saved, there is no Support page or link to it. These three were picked because their addresses carry a checksum, so a wrong character is refused instead of losing a tip. Private keys and recovery phrases are refused in the browser before anything is sent, and again on the server. Imports never change the addresses or the Amazon tag.

**Amazon links:** the guides link to Amazon.com products by number (ASIN). With an Associates tag in Settings, the links carry it and Amazon's required sentence shows above them. Without one, they are plain links and nothing claims to earn. There are no prices, pictures or ratings, because Amazon limits how those may be shown.

## Docs

- [Put it on AWS](docs/deploy-aws.md): one command from AWS CloudShell, what it costs, updates and backups.
- [AWS Certified Developer – Associate (DVA-C03) study plan](docs/aws-dva-c03-study-plan.md): 13 weeks to mid-March 2027, hands-on labs built on this app, 65 daily drills.
- [Hosting options](docs/hosting-options.md): what it costs to run this app and a .com domain, checked Dec 15, 2026.

## Run it in production

1. Make a hash of the owner password, so the password itself never sits in the server's settings:
   ```bash
   java -jar target/link-index-0.2.0.jar --hash-password
   ```
   It prints `LINKINDEX_OWNER_PASSWORD_HASH={bcrypt}$2a$10$...`. In a Linux shell, wrap the value in single quotes because of the `$` signs.
2. Run behind HTTPS with the `prod` profile:
   ```bash
   SPRING_PROFILES_ACTIVE=prod
   LINKINDEX_OWNER_PASSWORD_HASH='{bcrypt}$2a$10$...'
   LINKINDEX_DB_URL=jdbc:h2:file:/data/linkindex   # on a persistent volume, or a PostgreSQL URL
   ```
   The `prod` profile refuses to start without an owner password. It sends the session cookie over HTTPS only and trusts the proxy's `X-Forwarded-*` headers, so the sign-in limit sees each visitor's real address.

3. Behind Amazon CloudFront, also set `LINKINDEX_CLOUDFRONT=true`, and only when nothing else can reach the app: it then takes the visitor's address from CloudFront's header.

[Put it on AWS](docs/deploy-aws.md) does all of this with one command. [Hosting options](docs/hosting-options.md) compares other places to run it.
