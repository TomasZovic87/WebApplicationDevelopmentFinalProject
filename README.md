# Club Locker (Deliverable 2: Security)

Spring Boot 3, Thymeleaf, Spring Data JPA (H2), Spring Security 6, Bootstrap 5.

## Run it
Requires JDK 17+ and Maven 3.9+ (or open the folder in IntelliJ / VS Code / Eclipse).

    mvn spring-boot:run

Open http://localhost:8080. The in-memory database is rebuilt on every start:
`data.sql` seeds 20 clubs and `DataInitializer` creates the demo accounts below
(passwords are BCrypt-encoded when saved).

## Demo accounts
| Username | Password    | Role   |
|----------|-------------|--------|
| admin    | Admin123!   | ADMIN  |
| fitter   | Fitter123!  | FITTER |
| golfer   | Golfer123!  | GOLFER |

New users who register at `/register` are always created as GOLFER. An admin can change roles at `/admin/users`
(if that user is logged in, they are signed out so the new role takes effect when they log back in).

## What each role can do
| Action                         | Anonymous | GOLFER        | FITTER | ADMIN |
|--------------------------------|-----------|---------------|--------|-------|
| Home, About, Guide, Register   | yes       | yes           | yes    | yes   |
| Browse / view clubs            | yes       | yes           | yes    | yes   |
| Add a club                     | no        | yes           | yes    | yes   |
| Edit a club                    | no        | only their own| any    | any   |
| Delete a club                  | no        | only their own| no     | any   |
| Admin console (`/admin/**`)    | no        | no            | no     | yes   |

Seeded catalogue clubs have no owner, so Golfers can not edit or delete them.
The demo golfer owns one club (Titleist TSR2) so the ownership rule can be tried.

## Security notes
- Passwords are hashed with BCrypt (`BCryptPasswordEncoder`); `User` implements `UserDetails`.
- `SecurityFilterChain` (see `SecurityConfig`) keeps public pages open and requires login for everything that changes data.
  `/admin/**` needs ROLE_ADMIN, and the admin controller also uses `@PreAuthorize`.
- Edit/delete rules live in `ClubPermissions` and are enforced in the controller and used by templates to hide buttons.
- CSRF protection is on; all POST forms use `th:action`, which adds the token.
- Forms only bind the expected fields (`setAllowedFields`), so ids and owners can not be injected.
- The H2 web console is turned off.
- A `SessionRegistry` tracks logged-in users. When an admin changes a user's role, disables them or deletes them,
  that user's sessions are expired immediately and they are sent to `/login?expired`.
- Errors (404, 500...) use a styled `error.html` page instead of the default white-label page.
