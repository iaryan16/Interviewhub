# InterviewHub

A 1:1 interview room with browser audio and video, a shared Monaco editor, chat, Judge0 CE execution and private interviewer feedback. Spring Boot serves the API, the WebSocket endpoint and the static pages on one origin.

## Run with Docker Compose

Install Docker with the Compose plugin or the standalone docker-compose command. Use Linux containers. In a fresh checkout, copy [.env.example](.env.example) to `.env`. Keep existing values if a local file is already present.

Generate independent random secrets. This PowerShell 7 example creates the file only when missing.

```powershell
if (!(Test-Path .env)) {
    $settings = Get-Content -Raw .env.example
    foreach ($name in 'POSTGRES_PASSWORD','JWT_SECRET') {
        $value = [Convert]::ToHexString([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
        $settings = $settings.Replace("$name=", "$name=$value")
    }
    Set-Content .env $settings -Encoding utf8
}
```

On macOS or Linux, copy the example and use the output of two independent `openssl rand -hex 32` calls for the password and signing key. The real file is ignored by Git and excluded from the Docker build.

1. Set `JUDGE0_BASE_URL` in `.env` to the root of a trusted Judge0 CE service. Set its token if required. Running a program sends source and stdin to that service. Without a URL, execution responds with 503 and the rest of the platform works.
2. Set `STUN_URL` and, for restrictive networks, the TURN settings. Use complete ICE URIs. Browsers can try local routes without either service.
3. Run the stack from the repository root.

```sh
docker-compose up --build
```

Open [InterviewHub](http://localhost:8080/login.html). Subsequent starts can use `docker-compose up`. The equivalent plugin command is `docker compose up`. Rebuild after source changes. Compose reads the environment file when it creates containers. Use `docker-compose up -d` to apply changed settings. A restart alone reuses the old environment.

The app and PostgreSQL bind to loopback. Connect from pgAdmin or IntelliJ at `127.0.0.1:5433` using `POSTGRES_DB`, `POSTGRES_USER` and `POSTGRES_PASSWORD` from `.env`. The app connects over the Compose network at `postgres:5432`.

Flyway runs pending migrations after the database health check passes. Use `docker-compose ps` and `docker-compose logs app` for diagnosis. `docker-compose down` retains the named volume. Removing the volume destroys the interviews. Changing a password in the environment does not update an existing database account.

## Run locally with H2

Use JDK 21. The Maven wrapper downloads Maven 3.9.11 on first use. No Node installation or frontend build is required.

```powershell
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run
```

On Linux and macOS use `./mvnw clean verify` and `./mvnw spring-boot:run`. Maven 3.9.11 can also run these goals directly. The default dev profile creates an in-memory H2 database, reset on restart, and generates a temporary signing key if none is supplied. Maven and Java do not automatically source Compose's `.env`. Set the desired environment variables in your terminal before starting them.

For production outside Compose, set `SPRING_PROFILES_ACTIVE=prod`, the PostgreSQL connection variables and a persistent JWT secret. Launch the packaged application with `java -jar target/interviewhub-0.0.1-SNAPSHOT.jar`. Use an empty database or one already managed by the project's migrations. Hibernate validates the schema.

## Try an interview

1. Open two independent browser tabs or profiles. Register an interviewer and a candidate with different email addresses. The bearer token is scoped to a tab. Use a new tab opened independently if duplicating a signed-in tab copied its session storage.
2. Create a room as interviewer and give its eight-character code to the candidate. Join from the second tab. Whoever connects first creates the WebRTC offer.
3. Allow camera and microphone access, or dismiss the prompt for receive-only collaboration. Use headphones when testing on one device. Allowing the same camera in two tabs may fail.
4. Type a short snippet and send a chat message. Select Python and run `print(input())` with a line of standard input. Both participants should see the same result. The Java entry class should be named Main.
5. **Leave** disconnects this tab. Open the room again from history to rejoin. **End interview** permanently closes both sockets. Only the owner can submit or read feedback. History on the dashboard includes pending and completed rooms.

## Admin user directory

Open [Administration](http://localhost:8080/admin.html) and sign in with the account granted admin access. You can also refresh the dashboard and select **Admin**. The page loads the directory with your bearer token and lets you filter by role. Entering the API URL in the address bar sends no bearer token and returns 401. A signed-in account without the grant receives 403.

`GET /api/admin/users` lists registered accounts in ascending ID order. Use `?role=INTERVIEWER` or `?role=CANDIDATE` to filter. The response contains `users`, `page`, `size`, `totalElements` and `totalPages`. Each user has only `id`, `name`, `email` and `role`. Pages start at 0 and default to 25 users. The maximum page size is 100.

### Delete users and rooms

**Deletions are permanent.** Select **Delete** on the relevant row and review the confirmation before proceeding.

- **Users** lets an admin remove another account. If the user has participated in interviews, the dialog shows the number of linked rooms and requires a separate checkbox to remove them and their feedback. This affects the other participants' histories too. Admins cannot delete themselves.
- **Rooms** lists room codes, participant IDs and status. Deleting a room removes its feedback and disconnects anyone in it. Both user accounts remain.

API clients should check `GET /api/admin/rooms?userId={id}&size=1` and review `totalElements` before deleting an account. The server expects zero linked rooms by default. To include related rooms, pass the confirmed count as `expectedRooms`. A mismatch returns 409 and leaves the records unchanged. Review the current list before retrying.

### Grant or revoke access in Docker Compose

1. Register or sign in to a trusted account through `POST /api/auth/register` or `POST /api/auth/login`. Note its returned ID and verify the account belongs to the intended operator. Registration does not verify email ownership.
2. Open PostgreSQL from the project directory as the database operator.

   ```sh
   docker-compose exec postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
   ```

3. Replace **both** sample values below with the verified ID and lowercase email. Confirm exactly one row was updated. To revoke access, run the same query with `is_admin = false`. Exit psql with `\q`.

   ```sql
   UPDATE users SET is_admin = true
   WHERE id = 42 AND email = 'operator@example.org'
   RETURNING id, role, is_admin;
   ```

4. Use that account's bearer token in the [HTTP examples](requests/interviewhub.http). The next request checks the grant, including for tokens issued before the change.

   ```sh
   curl -H "Authorization: Bearer $ADMIN_TOKEN" "http://localhost:8080/api/admin/users?role=CANDIDATE&page=0&size=25"
   ```

All accounts start without directory access. An admin keeps their interview role and cannot use this grant to enter others' rooms or read their feedback. The in-memory H2 profile discards grants at shutdown. Run `mvn test -Dtest=AdminUserIntegrationTest` for a self-contained H2 example.

## Configuration

| Variable | Meaning and defaults |
|---|---|
| SPRING_PROFILES_ACTIVE | dev by default. Compose selects prod. Tests use test. |
| APP_PORT | Local Compose port, default 8080. |
| POSTGRES_HOST / POSTGRES_PORT | Defaults to localhost and 5432 for standalone prod. Compose uses service name postgres. |
| POSTGRES_DB / POSTGRES_USER | Required for standalone prod. Compose defaults both to interviewhub. |
| POSTGRES_PASSWORD | Required by prod and Compose. |
| JWT_SECRET | Generate at least 32 random bytes and store as a string, for example 64 hexadecimal characters. Required by prod. |
| JWT_EXPIRATION_MS | Token lifetime in milliseconds, default 7200000. |
| JUDGE0_BASE_URL | Judge0 CE root without the submissions path. Blank disables execution. |
| JUDGE0_API_KEY | Optional value for the X-Auth-Token header. Never returned to the browser. |
| JUDGE0_TIMEOUT_MS | One deadline for submit and polling, default 15000. |
| STUN_URL | Optional discovery URI, such as `stun:host:port`. |
| TURN_URL | Optional relay URI, such as `turns:host:port`. |
| TURN_USERNAME / TURN_CREDENTIAL | Credentials delivered to authenticated browsers for ICE. Use short-lived credentials in production. |

## Architecture

```mermaid
flowchart LR
  A[Interviewer] <-->|Encrypted WebRTC media| B[Candidate]
  A <-->|HTTP and WebSocket| App
  B <-->|HTTP and WebSocket| App
  subgraph App[Spring Boot]
    Auth[JWT and membership checks] --> REST[Controllers and services]
    Auth --> WS[Room session registry]
    REST -->|Results and room end| WS
    REST --> JPA[Spring Data JPA]
  end
  JPA --> DB[(PostgreSQL or H2)]
  REST -->|Source and stdin| Judge[Judge0 CE]
  A -. ICE .-> Ice[STUN and TURN]
  B -. ICE .-> Ice
```

## Signaling sequence

```mermaid
sequenceDiagram
  participant A as First peer
  participant S as Spring Boot
  participant B as Second peer
  A->>S: WebSocket upgrade with roomId and token
  S->>S: Verify token, room and membership
  S-->>A: HTTP 101
  B->>S: Upgrade after joining by code
  S->>S: Verify and register second participant
  S-->>B: HTTP 101
  S-->>A: ready
  A->>S: lang and code snapshot
  S->>B: lang and code snapshot
  A->>S: offer SDP
  S->>B: offer SDP
  B->>S: answer SDP
  S->>A: answer SDP
  par Trickle ICE
    A->>S: ice
    S->>B: ice
  and
    B->>S: ice
    S->>A: ice
  end
  A<<->>B: Media directly or through TURN
  B->>S: Close socket
  S-->>A: peer-left
```

## HTTP and WebSocket contracts

Use the [IntelliJ HTTP Client collection](requests/interviewhub.http) in order. It uses [dynamic HTTP Client variables](https://www.jetbrains.com/help/idea/http-client-variables.html) for test accounts. Use JSON bodies and `Authorization: Bearer <jwt>` except on the two public authentication routes.

| Method and path | Access and behavior |
|---|---|
| POST /api/auth/register | Name, email, password and role INTERVIEWER or CANDIDATE. Returns 201 with token and account details. |
| POST /api/auth/login | Email and password. Returns 200 with token and account details. |
| GET /api/auth/me | Current account ID, name, role and admin flag. Requires a bearer token. |
| GET /api/admin/users | Admin only. Optional role, page and size filters. See [Admin user directory](#admin-user-directory). |
| DELETE /api/admin/users/{id} | Admin only. Deletes another account and its confirmed number of linked rooms with feedback. Returns 204. |
| GET /api/admin/rooms | Admin only. Newest IDs first. Optional userId, page and size filters. Excludes feedback. |
| DELETE /api/admin/rooms/{id} | Admin only. Deletes a room and any associated feedback. Returns 204. |
| POST /api/rooms | Interviewer creates a room, 201. |
| POST /api/rooms/join/{code} | Candidate claims an available seat. Same active candidate may rejoin. |
| GET /api/rooms/{id} | Members only. |
| POST /api/rooms/{id}/end | Room interviewer only. Idempotent. |
| POST /api/run | Authenticated. Body contains code, languageId and optional stdin. Optional query roomId enables authorized result sharing. |
| POST /api/rooms/{id}/feedback | Owner of ended room. Integer rating 1–5, notes and recommendation. One submission, 201. |
| GET /api/interviews | Personal history, newest first. Only interviewers receive their own evaluations. |
| GET /api/config | Authenticated ICE server list. |

Invalid input returns 400, missing or expired authentication 401, forbidden operations 403, missing rooms 404 and state conflicts 409. Judge0 submission rejection returns 422, upstream failures 502, missing configuration 503 and deadline expiry 504. Compiler and runtime diagnostics are execution results, returned with HTTP 200.

The browser opens `/ws/room?roomId=<id>&token=<jwt>` on the same origin. Use WSS under HTTPS. The Spring interceptor validates the upgrade. A second socket for the same member closes with code 4001. Room end closes sockets with 4000. Room deletion closes them with 4002 and returns clients to the dashboard. Never log the query string.

| Type | Payload in data |
|---|---|
| offer / answer | Browser RTCSessionDescription including type and SDP |
| ice | RTCIceCandidate JSON |
| ready / peer-left | Server-generated lifecycle events without data |
| chat | Object with message text |
| lang | Object with language name |
| code | Object with content, version and writer, or a server-generated result object under data.result |

The caller gets stdout, stderr, compileOutput, time and status over HTTP. The other socket receives the matching result. The browser uses Judge0 CE IDs 62 for Java, 71 for Python, 63 for JavaScript and 54 for C++. Confirm the IDs on your instance. The [Judge0 CE API](https://ce.judge0.com/) documents the submission token, authentication and Base64 fields.

## Design decisions and known limitations

- **P2P for 1:1.** Each participant uploads one stream. An SFU is useful when a group would otherwise upload a copy per peer. TURN may relay encrypted packets when direct routes fail.
- **Relay-only signaling.** Spring authenticates membership and routes SDP and ICE. Browsers perform negotiation and carry media. The server can see chat, code and connection metadata. It stores no transcripts or recordings.
- **One application instance.** Sessions live in memory. A restart closes sockets, and reconnecting requires reopening the room. History is unpaged. Token expiry is checked at connection time.
- **Editor snapshots.** Debounce is 300 ms. Simultaneous edits can overwrite each other. Text survives a single reconnect if the other tab stays open. Both leaving loses the shared buffer. Chat is transient. Monaco is loaded from a pinned CDN URL with a plain text fallback.
- **Execution.** Source is limited to 60,000 characters and stdin to 16,000. Returned text fields are capped at 12,000 characters each. A timeout does not cancel an upstream job. Concurrent runs can finish out of order. Verify the execution operator's isolation and retention policy before sharing private code.
- **Production boundary.** Use an HTTPS reverse proxy with WebSocket upgrades, forwarded origin handling and query redaction. Configure TURN for difficult networks. Public role selection, reusable bearer tokens in sessionStorage, static TURN credentials and an unmetered execution endpoint are MVP constraints. Add appropriate enrollment and usage controls before exposing the service publicly.

## Verification and learning

`mvn clean verify` runs service tests, a local Judge0 HTTP stand-in, real random-port HTTP requests, a concurrent join race and WebSocket upgrade, relay and disconnect tests. The test suite requires no camera, external runner or PostgreSQL instance.

Optional browser checks run on a local test server from the repository root after packaging.

```sh
java -jar target/interviewhub-0.0.1-SNAPSHOT.jar --server.address=127.0.0.1 --server.port=18761 "--spring.web.resources.static-locations=file:./src/main/resources/static/,file:./src/test/resources/static/,classpath:/static/"
```

Open [synthetic WebRTC loopback](http://127.0.0.1:18761/peers.html) and [editor and chat checks](http://127.0.0.1:18761/collab.html). The first creates temporary H2 users and two browser peer connections with canvas video. The second connects two editor instances in memory. Neither test page is bundled into the deployment.
