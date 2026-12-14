# Club Locker (Deliverable 3: Microservices, REST API & Final Polish)

Club Locker is a golf equipment catalogue for a club's pro shop and members. Golfers record and compare drivers, woods,
hybrids, irons, wedges and putters. Fitters log launch-monitor sessions from the simulator bay, and a separate
**Fitting Service** scores each session, recommends a shaft flex and builds statistics from all of them.

Spring Boot 3.3, Thymeleaf, Spring Data JPA (H2), Spring Security 6, Bootstrap 5, RestTemplate, REST/JSON.

## Architecture

```
 Browser
    |
    v
+------------------------------+   RestTemplate (JSON over HTTP)  +-------------------------------+
|  Club Locker  (port 8080)    | -------------------------------> |  Fitting Service  (port 8081) |
|  primary app, this folder    |   POST /api/fittings             |  ./fitting-service            |
|                              |   GET  /api/fittings?clubId=..   |                               |
|  Thymeleaf pages             |   GET  /api/fittings/summary     |  @RestController REST API     |
|  Spring Security + roles     |   DELETE /api/fittings/{id}      |  FittingCalculator (domain)   |
|  H2 db: clubs, users         | <------------------------------- |  H2 db: fitting_session       |
|  FittingClient (RestTemplate)|   JSON responses / ApiError      |  DataLoader (15 sample rows)  |
+------------------------------+                                  +-------------------------------+
```

- **Two separate Spring Boot applications**, each with its own `pom.xml`, its own in-memory H2 database and its own
  JPA entities. They share nothing except JSON over HTTP.
- **Club Locker (8080)** owns clubs and users. It calls the Fitting Service only through
  `com.zovic.clublocker.fitting.FittingClient`, which uses a `RestTemplate` with a 2 s connect / 4 s read timeout.
- **Fitting Service (8081)** owns fitting sessions. It is not a pass-through: on every create or update, its
  `FittingCalculator` works out smash factor, recommended shaft flex, launch and spin verdicts, a 0-100 fit score
  and written advice. `/summary` groups and averages all sessions on the server.
- Sessions store the Club Locker club **id** plus a copy of the club's name, so each service stays independent.
  If a club is later deleted in Club Locker, its fitting history is kept.

### Graceful degradation
Every `FittingClient` method catches `RestClientException` and returns a `ServiceResult` instead of throwing:

| What happens | Result | What the user sees |
|---|---|---|
| Service answers normally | `ok` | live data |
| Service refuses the request (400/404) | `rejected` | its validation messages next to the right form fields |
| Connection refused, timeout, 5xx (`RestClientException`) | `offline` | a yellow **"Fitting Service offline"** banner. The page still loads and every other feature works |

When the service is down while a fitter saves a session, the form keeps everything they typed, so they can press
Save again once the service is back. The admin dashboard shows an Online/Offline status card.

## Ports

| Application | Port | URL |
|---|---|---|
| Club Locker (primary app) | **8080** | http://localhost:8080 |
| Fitting Service (microservice) | **8081** | http://localhost:8081/api/fittings |
| Fitting Service H2 console (demo only) | 8081 | http://localhost:8081/h2-console (JDBC URL `jdbc:h2:mem:fittings`, user `sa`, no password) |

## Run it locally

Requires JDK 17+ and Maven 3.9+ (or IntelliJ: open each folder's `pom.xml` as a project, or add both as Maven modules).
Use two terminals:

```bash
# Terminal 1 - Fitting Service (start this first)
cd fitting-service
mvn spring-boot:run          # http://localhost:8081

# Terminal 2 - Club Locker (from the repository root)
mvn spring-boot:run          # http://localhost:8080
```

Order does not matter for correctness: if Club Locker starts first, fitting pages show the offline banner until the
service is running, then work on the next refresh. To demo that, stop the Fitting Service (Ctrl+C) and reload
`/fittings` or a club page.

Both databases are in memory and rebuilt on every start. Club Locker seeds 20 clubs (`data.sql`) plus the demo
accounts (`DataInitializer`). The Fitting Service seeds 15 sessions (`DataLoader`) whose `clubId` values match those clubs.

To point Club Locker at a different address: `mvn spring-boot:run -Dspring-boot.run.arguments=--fitting.service.url=http://localhost:9091`
(or edit `fitting.service.url` in `src/main/resources/application.properties`).

## Demo accounts (Club Locker)
| Username | Password    | Role   |
|----------|-------------|--------|
| admin    | Admin123!   | ADMIN  |
| fitter   | Fitter123!  | FITTER |
| golfer   | Golfer123!  | GOLFER |

New users who register at `/register` are always created as GOLFER. An admin can change roles at `/admin/users`
(if that user is logged in, they are signed out so the new role takes effect when they log back in).

## What each role can do
| Action                                | Anonymous | GOLFER        | FITTER | ADMIN |
|---------------------------------------|-----------|---------------|--------|-------|
| Home, About, Guide, Register          | yes       | yes           | yes    | yes   |
| Browse / view clubs                   | yes       | yes           | yes    | yes   |
| Add a club                            | no        | yes           | yes    | yes   |
| Edit a club                           | no        | only their own| any    | any   |
| Delete a club                         | no        | only their own| no     | any   |
| See fitting data (`/fittings`, club pages) | no   | yes           | yes    | yes   |
| Log a fitting (POST to the microservice) | no     | no            | yes    | yes   |
| Delete a fitting session              | no        | no            | no     | yes   |
| Admin console (`/admin/**`)           | no        | no            | no     | yes   |

## Fitting features in Club Locker
- **Log a fitting**: on a club's page, a Fitter or Admin clicks **+ Log a fitting** (`/clubs/{id}/fittings/new`)
  and enters golfer, club speed, ball speed, launch, spin and carry. Club Locker validates the form, then
  **POSTs** it to `POST /api/fittings`. The service scores it, and the club page shows the result.
- **Club page**: shows every session for that club (`GET /api/fittings?clubId={id}`) with the advice for each.
- **Fittings dashboard** (`/fittings`): live data from `GET /api/fittings/summary`, with averages by club type,
  recommended-flex distribution and best-fitting clubs, plus the 15 most recent sessions. It can be filtered by golfer and
  club type (passed through to the service). Admins can delete sessions here (`DELETE /api/fittings/{id}`).
- **Admin dashboard**: Fitting Service status card (Online/Offline, session count, average score).
- Putters are not fitted from launch data, so they have no fitting section.

## Fitting Service REST API (port 8081)

| Method | Path | Description |
|---|---|---|
| GET | `/api/fittings` | All sessions, newest first. Optional filters: `clubId`, `clubType`, `golfer` (contains), `limit` |
| GET | `/api/fittings/{id}` | One session (404 JSON if missing) |
| POST | `/api/fittings` | Create. Validated; returns **201 Created** + `Location` header and the scored session |
| PUT | `/api/fittings/{id}` | Replace the numbers; the session is scored again |
| DELETE | `/api/fittings/{id}` | Delete. Returns **204 No Content** |
| GET | `/api/fittings/summary` | **Custom:** groups sessions by club type (averages, % launch in window, usual flex), counts per flex, top 5 clubs by average fit score. Optional `golfer`, `clubType` |
| GET | `/api/fittings/recommend` | **Custom:** runs the calculator without saving. Required: `clubType`, `clubSpeed`, `ballSpeed`, `launch`, `spin` |

`clubType` is one of `DRIVER`, `FAIRWAY_WOOD`, `HYBRID`, `IRONS`, `WEDGE`. Errors come back as JSON:
`{"status":400,"error":"Bad Request","message":"Validation failed for 2 field(s).","fieldErrors":{"clubSpeedMph":"..."}}`.

### How a session is scored (`FittingCalculator`)
| Club type | Ideal launch | Ideal spin | Target smash |
|---|---|---|---|
| Driver | 11-15&deg; | 1,900-2,700 rpm | 1.45 |
| Fairway wood | 10-14&deg; | 3,000-4,200 rpm | 1.43 |
| Hybrid | 11-15&deg; | 3,800-5,000 rpm | 1.40 |
| Irons (7-iron) | 15-20&deg; | 6,000-7,500 rpm | 1.33 |
| Wedge | 24-32&deg; | 8,500-11,000 rpm | 1.20 |

- Smash factor = ball speed / club speed. A smash outside 0.9-1.6 is rejected as a typo.
- Fit score starts at 100 and loses 6 points per degree of launch outside the window (max 35), 3 points per 100 rpm of spin
  outside the window (max 35) and 4 points per 0.01 of smash below target (max 40).
- Flex comes from club speed converted to a driver-equivalent speed (e.g. a 7-iron at 85 mph is about a 102 mph driver swing):
  under 72 mph Ladies, 72+ Senior, 85+ Regular, 97+ Stiff, 110+ Extra Stiff.

### Try it with curl
```bash
curl http://localhost:8081/api/fittings/summary
curl "http://localhost:8081/api/fittings?clubId=1"
curl "http://localhost:8081/api/fittings/recommend?clubType=DRIVER&clubSpeed=100&ballSpeed=147&launch=12.5&spin=2500"

curl -i -X POST http://localhost:8081/api/fittings -H "Content-Type: application/json" -d '{
  "clubId": 3, "clubName": "TaylorMade Qi10", "clubType": "DRIVER", "golferName": "Sam",
  "clubSpeedMph": 98, "ballSpeedMph": 143, "launchAngle": 12.8, "spinRpm": 2600, "carryYards": 238 }'

curl -X PUT http://localhost:8081/api/fittings/16 -H "Content-Type: application/json" -d '{
  "clubName": "TaylorMade Qi10", "clubType": "DRIVER", "golferName": "Sam",
  "clubSpeedMph": 99, "ballSpeedMph": 146, "launchAngle": 13.1, "spinRpm": 2450, "carryYards": 244 }'

curl -i -X DELETE http://localhost:8081/api/fittings/16
```

## Deliverable 3 polish (changes to Deliverables 1 and 2)
- **Duplicate clubs blocked**: adding or editing a club with the same brand, model (any case), type and release year
  as an existing one shows a validation message on the Model field. Applies to the user and admin forms.
- **Pagination edge case**: a page number past the end (an old bookmark, a typed URL, or deleting the last club on the last
  page) now shows the last real page instead of an empty table saying "No clubs match those filters". Applies to the
  public list and the admin club manager.
- Friendly messages when a non-number is typed into a number field on the fitting form.
- Navigation: **Fittings** link for logged-in users. The About page and footer now describe the microservice.
- Security rules extended for the new routes: `/clubs/*/fittings/**` needs FITTER or ADMIN, and
  `POST /fittings/*/delete` needs ADMIN, enforced in `SecurityConfig` and again with `@PreAuthorize`.
  Fitting data is hidden from anonymous visitors because it names golfers.

## Security notes
- Passwords are hashed with BCrypt (`BCryptPasswordEncoder`); `User` implements `UserDetails`.
- `SecurityFilterChain` (see `SecurityConfig`) keeps public pages open and requires login for everything that changes data.
  `/admin/**` needs ROLE_ADMIN, and the admin controller also uses `@PreAuthorize`.
- Edit/delete rules live in `ClubPermissions` and are enforced in the controller and used by templates to hide buttons.
- CSRF protection is on; all POST forms use `th:action`, which adds the token.
- Forms only bind the expected fields (`setAllowedFields`), so ids and owners can not be injected. The fitting form
  only binds the launch numbers; the club, club type and fitter name come from the database and the login.
- The H2 web console is turned off in Club Locker.
- A `SessionRegistry` tracks logged-in users. When an admin changes a user's role, disables them or deletes them,
  that user's sessions are expired immediately and they are sent to `/login?expired`.
- Errors (404, 500...) use a styled `error.html` page instead of the default white-label page. The Fitting Service
  returns JSON errors (`ApiExceptionHandler`) instead of HTML or stack traces.
- The Fitting Service has no login of its own: it is an internal service meant to run on the same machine or private
  network as Club Locker, which does all user-facing access control.

## Project layout
```
/                       Club Locker (primary app, port 8080)
  src/main/java/com/zovic/clublocker/
    controller/         Page, Club, Auth, Admin, Fitting controllers
    fitting/            FittingClient (RestTemplate), RestClientConfig, DTOs, FittingForm, ServiceResult
    model/ repository/ security/ dto/
  src/main/resources/templates/fittings/   dashboard, log-a-fitting form, shared fragments
fitting-service/        Fitting Service (microservice, port 8081)
  src/main/java/com/zovic/fittingservice/
    controller/         FittingController (CRUD), FittingInsightsController (summary, recommend), ApiExceptionHandler
    service/            FittingService, FittingCalculator
    model/ repository/ dto/
    DataLoader.java     sample sessions on startup
```

## Team
| Member | Built |
|---|---|
| Tomas Zovic | Club Locker front end, JPA, search/sort/pagination (D1); Spring Security, roles, admin console (D2); Fitting Service microservice, REST API, RestTemplate integration and polish (D3) |
