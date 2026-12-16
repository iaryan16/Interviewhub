# <img src="src/main/resources/static/assets/mark.svg" width="30" alt=""> InterviewHub

Run a one-on-one technical interview in the browser. Share a room code to start a video call, write and run code together in Monaco, and chat alongside the editor. After the interview, the interviewer can save private feedback.

[Quick start](#quick-start) · [First interview](#run-your-first-interview) · [Administration](#administration) · [Architecture](#architecture) · [API](#api-reference) · [Configuration](#configuration) · [Testing](#testing) · [Troubleshooting](#troubleshooting)

## Quick start

Choose one setup. Both serve [InterviewHub on localhost:8080](http://localhost:8080/login.html) without a frontend build step.

| Setup | Requires | Storage |
| --- | --- | --- |
| [Local development](#local-development) | JDK 21 | In-memory H2 resets on restart. |
| [Docker Compose](#docker-compose) | Docker with Compose and Linux containers | PostgreSQL keeps accounts, rooms and feedback between runs. |

> [Judge0 CE](#code-execution) enables **Run code**. [STUN and TURN](#networking) help participants connect across networks. You can try the editor and chat without configuring either.

### Local development

Run the command for your platform from the repository root. The included Maven wrapper downloads Maven 3.9.11 on first use.

| Platform | Start the application |
| --- | --- |
| Windows PowerShell | `.\mvnw.cmd spring-boot:run` |
| macOS or Linux | `./mvnw spring-boot:run` |

The `dev` profile uses H2 and generates a temporary signing key if `JWT_SECRET` is unset. Open [Sign in](http://localhost:8080/login.html) and select **Create an account**.

### Docker Compose

**1. Create `.env` in the repository root.** Use one of the generators below or copy [.env.example](.env.example) and set `POSTGRES_PASSWORD` and `JWT_SECRET` to separate random values. Keep your existing `.env` if you already have one.

<details>
<summary>Generate a new .env on Windows with PowerShell 7.2+</summary>

```powershell
if (Test-Path .env) {
    Write-Host 'Keeping the existing .env file.'
} else {
    $settings = Get-Content -Raw .env.example
    foreach ($key in 'POSTGRES_PASSWORD', 'JWT_SECRET') {
        $value = [Convert]::ToHexString([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
        $settings = $settings.Replace("$key=", "$key=$value")
    }
    Set-Content -Path .env -Value $settings -Encoding utf8NoBOM
}
```

</details>

<details>
<summary>Generate a new .env on macOS or Linux with OpenSSL</summary>

```sh
(
  set -euC
  umask 077
  db_password=$(openssl rand -hex 32)
  jwt_secret=$(openssl rand -hex 32)
  sed -e "s/^POSTGRES_PASSWORD=.*/POSTGRES_PASSWORD=$db_password/" \
      -e "s/^JWT_SECRET=.*/JWT_SECRET=$jwt_secret/" .env.example > .env
)
```

</details>

**2. Start the stack.** Compose starts PostgreSQL 16, waits for its health check and starts the app. Flyway applies pending [database migrations](src/main/resources/db/migration) before Hibernate validates the schema.

```sh
docker compose up -d --build
docker compose ps
```

**3. Open [InterviewHub](http://localhost:8080/login.html).** If the page is still starting, check `docker compose logs -f app`. The standalone `docker-compose` command also works.

| Task | Command |
| --- | --- |
| Apply changes to `.env` | `docker compose up -d` |
| Rebuild after source changes | `docker compose up -d --build` |
| Stop the stack and keep the database | `docker compose down` |

> PostgreSQL uses a named volume. **Running `docker compose down -v` deletes that volume**, including accounts, interview history and feedback.

## Run your first interview

For a local demo, register two accounts with different email addresses. Use a regular window for the interviewer and a private window for the candidate. If the camera is busy, dismiss the permission prompt in one window to continue with code and chat.

| Step | Interviewer | Candidate |
| --- | --- | --- |
| 1. Connect | Select **Create room** and share the eight-character code. | Enter the code and select **Join room**. |
| 2. Collaborate | Allow camera and microphone access, then send a chat message. | Select a language and type in the shared editor. Both windows should show the same code. |
| 3. Run code | With Judge0 configured, select Python and enter `print(input())`. | Enter `hello` under **Standard input** and select **Run code**. Both windows should show `hello`. |
| 4. Finish | Select **End interview** and submit a rating from 1 to 5, notes and a recommendation. | Return to the dashboard to see the completed interview. Feedback stays private to the interviewer. |

**Leave** lets you rejoin from the dashboard. **End interview** closes the room for both participants and allows one feedback submission.

The theme toggle switches the entire workspace, including Monaco. Drag the horizontal divider to resize the console or the vertical divider to adjust input and output widths. Double-click either divider to reset it.

## Administration

Open [Administration](http://localhost:8080/admin.html) or select **Admin** on the dashboard. Admins keep their interview role. They can manage users and rooms without gaining access to other participants’ calls or private reviews.

<details>
<summary><strong>Grant or revoke admin access with Docker Compose</strong></summary>

1. Register the intended account. Verify who controls it before granting access, because registration does not verify email ownership.
2. Open a PostgreSQL session from the project directory.

   ```sh
   docker compose exec postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
   ```

3. Find the account using its lowercase email. Replace the sample email and ID with the verified values. Confirm that the update returns exactly one row.

   ```sql
   SELECT id, name, email, role, is_admin
   FROM users
   WHERE email = 'operator@example.org';

   UPDATE users SET is_admin = true
   WHERE id = 42 AND email = 'operator@example.org'
   RETURNING id, role, is_admin;
   ```

4. Exit with `\q`. Refresh the dashboard to see **Admin**. To revoke access, repeat the update with `is_admin = false`. The next authenticated request checks the current grant.

</details>

- **Users** lists accounts by ID and filters by interview role. Admins cannot delete themselves. Deleting an account with linked rooms requires an extra confirmation.
- **Rooms** lists room codes, participant IDs and status. Deleting a room disconnects its participants and preserves both accounts.

> **Deletion is permanent.** Removing a room also removes its feedback and its entry in both participants' histories. This applies to rooms removed during account deletion too.

## Architecture

InterviewHub runs as one Spring Boot 3 application. WebRTC carries the call. Spring handles authentication, room membership, signaling and collaboration.

```mermaid
flowchart LR
    A[Interviewer] <-->|WebRTC media| B[Candidate]
    A <-->|HTTP and WebSocket| Hub[Spring Boot]
    B <-->|HTTP and WebSocket| Hub
    Hub -->|Spring Data JPA| DB[(PostgreSQL or H2)]
    Hub <-->|Code and results| Judge[Judge0 CE]
    A -. ICE .-> Ice[STUN and TURN]
    B -. ICE .-> Ice
```

| Component | Responsibility |
| --- | --- |
| [Browser client](src/main/resources/static) | Vanilla JavaScript, WebRTC, chat, and Monaco Editor loaded from a CDN with a plain-text fallback |
| [Security](src/main/java/com/interviewhub/security) | BCrypt password hashing, JWT validation and account permissions |
| [Services](src/main/java/com/interviewhub/service) | Room ownership, concurrent joins, feedback and admin operations |
| [WebSocket handlers](src/main/java/com/interviewhub/websocket) | Handshake authorization, room membership and JSON message relay |
| [Judge0 client](src/main/java/com/interviewhub/client/Judge0Client.java) | Code submission, polling and output limits |

<details>
<summary><strong>WebRTC signaling sequence</strong></summary>

When the second peer joins, Spring tells the first browser to create the offer. This prevents both browsers from initiating negotiation at once.

```mermaid
sequenceDiagram
    participant A as First browser
    participant S as Spring Boot
    participant B as Second browser
    A->>S: Open room WebSocket
    S->>S: Validate JWT, membership and room state
    S-->>A: Accept connection
    B->>S: Open room WebSocket
    S->>S: Validate and register second participant
    S-->>B: Accept connection
    S-->>A: ready
    A->>S: Language, code snapshot and SDP offer
    S->>B: Relay messages
    B->>S: SDP answer
    S->>A: Relay answer
    par Exchange ICE candidates
        A->>S: ice
        S->>B: ice
    and
        B->>S: ice
        S->>A: ice
    end
    A->>B: Encrypted media, directly or via TURN
    B->>A: Encrypted media, directly or via TURN
    B->>S: Leave room
    S-->>A: peer-left
```

</details>

### Design decisions and limitations

- **Peer-to-peer media.** With one remote peer, each browser uploads a single stream. A selective forwarding unit (SFU) becomes more useful for group calls, where each participant would otherwise upload multiple copies.
- **Signaling relay.** Spring routes connection descriptions and network candidates without processing audio or video. It can see chat and code messages. It does not persist the conversation or editor buffer.
- **Editor snapshots.** The browser sends the full document after 300 ms of inactivity. This keeps synchronization simple, but concurrent edits can overwrite each other. When both participants leave, the shared buffer is lost.
- **One application instance.** Live sessions are stored in memory. Restarting the app disconnects participants. They can reopen an unfinished room from history. Personal interview history is currently unpaginated.

## API reference

Run the [IntelliJ HTTP requests](requests/interviewhub.http) in order for a complete test interview. Admin examples require a separate `adminToken`.

Registration and login return a JWT. Send `Authorization: Bearer <token>` on all other API requests. The browser address bar omits this header, so use the app or an HTTP client.

| Method | Endpoint | Access and behavior |
| --- | --- | --- |
| `POST` | `/api/auth/register` | Public. Supply `name`, `email`, `password` and `role` (`INTERVIEWER` or `CANDIDATE`). Returns `201`. |
| `POST` | `/api/auth/login` | Public. Supply `email` and `password`. |
| `GET` | `/api/auth/me` | Current account ID, name, role and admin flag |
| `POST` | `/api/rooms` | Interviewer creates a room and receives its code. Returns `201`. |
| `POST` | `/api/rooms/join/{code}` | Candidate claims the available seat or rejoins the same room. |
| `GET` | `/api/rooms/{id}` | Room details for either participant |
| `POST` | `/api/rooms/{id}/end` | Room owner ends the interview. Repeating the request is safe. |
| `POST` | `/api/rooms/{id}/feedback` | Owner submits `rating`, `notes` and `recommendation` once after the room ends. Returns `201`. |
| `GET` | `/api/interviews` | Personal history, newest first. Only the owner receives the evaluation. |
| `GET` | `/api/config` | ICE server configuration for the signed-in browser |
| `POST` | `/api/run` | Run `code` with `languageId` and optional `stdin`. Add `?roomId={id}` to share results with the connected peer. |
| `GET` | `/api/admin/users` | Admin only. Optional `role` filter, lowest user ID first. |
| `GET` | `/api/admin/rooms` | Admin only. Optional `userId` filter, newest room first. |
| `DELETE` | `/api/admin/users/{id}` | Admin only. Delete another account and its confirmed linked rooms. Returns `204`. |
| `DELETE` | `/api/admin/rooms/{id}` | Admin only. Delete one room and its feedback. Returns `204`. |

**Admin pagination.** Both lists start at `page=0` with `size=25` (maximum `100`). Responses include `users` or `rooms` plus `page`, `size`, `totalElements` and `totalPages`.

**Account deletion.** Review `GET /api/admin/rooms?userId={id}` first. The delete request assumes zero linked rooms unless you pass `?expectedRooms={count}`. A count mismatch returns `409` and leaves the records unchanged.

<details>
<summary><strong>WebSocket protocol and close codes</strong></summary>

Connect to `/ws/room?roomId={id}&token={jwt}` on the same origin. The server checks the token and room membership during the handshake. Use `wss://` over HTTPS and redact query strings from logs.

| Message type | Payload or purpose |
| --- | --- |
| `ready`, `peer-left` | Server notifications when the second peer joins or a peer leaves |
| `offer`, `answer` | Session description containing the media negotiation details |
| `ice` | A possible network route between browsers |
| `chat` | Message text, for example `{"type":"chat","data":{"message":"Hello"}}` |
| `lang` | Selected editor language in `data.language` |
| `code` | Snapshot with `content`, `version` and `writer`, or a server-generated execution result in `data.result` |

Close codes distinguish an ended room (`4000`), a duplicate connection (`4001`) and a deleted room (`4002`).

</details>

## Configuration

[application.yml](src/main/resources/application.yml) defines the profiles and defaults. Compose reads `.env`. When starting with Maven or Java, export variables in the terminal before launching the app.

| Variable | Default or requirement |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | Defaults to `dev`. Compose selects `prod`. Automated tests use `test`. |
| `APP_PORT` | Compose host port, default `8080` |
| `POSTGRES_DB`, `POSTGRES_USER` | Both default to `interviewhub` in Compose. Set both explicitly for standalone `prod`. |
| `POSTGRES_PASSWORD` | Required for PostgreSQL |
| `POSTGRES_HOST`, `POSTGRES_PORT` | Standalone `prod` defaults to `localhost:5432`. Compose connects internally to `postgres:5432`. |
| `JWT_SECRET` | Required for `prod`. Generate at least 32 random bytes and encode them as a string. |
| `JWT_EXPIRATION_MS` | `7200000` (2 hours) |
| `JUDGE0_BASE_URL` | Optional Judge0 CE base URL, without `/submissions` |
| `JUDGE0_API_KEY` | Optional server-side token sent in `X-Auth-Token` |
| `JUDGE0_TIMEOUT_MS` | `15000` for submission and polling combined |
| `STUN_URL` | Optional discovery URI, such as `stun:host:port` |
| `TURN_URL` | Optional relay URI, such as `turns:host:port` |
| `TURN_USERNAME`, `TURN_CREDENTIAL` | Credentials supplied to authenticated browsers for TURN |

### Database access

From pgAdmin, IntelliJ or `psql` on the host, connect to **`127.0.0.1:5433`** using the database, username and password from `.env`. The default JDBC URL is `jdbc:postgresql://127.0.0.1:5433/interviewhub`.

For a standalone JAR, set `SPRING_PROFILES_ACTIVE=prod`, the database variables and `JWT_SECRET`. After [building the project](#testing), run `java -jar target/interviewhub-0.0.1-SNAPSHOT.jar`.

### Code execution

Set `JUDGE0_BASE_URL` to a trusted Judge0 CE service reachable from the application. Compose starts only InterviewHub and PostgreSQL. Running code sends **source and standard input** to the configured service. Keep secrets out of both.

The editor uses Java (`62`, class `Main`), Python (`71`), JavaScript (`63`) and C++ (`54`). Check these language IDs against your Judge0 instance. The response includes `status`, `stdout`, `stderr`, `compileOutput` and `time`. Check `status` for compilation and runtime errors even on HTTP `200`.

Source is limited to 60,000 characters and standard input to 16,000. Output fields are truncated after 12,000 characters. A timeout does not cancel the upstream job, and concurrent runs may finish out of order.

### Networking

STUN helps browsers discover reachable addresses. TURN relays encrypted media when a direct connection fails. Without either service, browsers can still try local routes.

Compose binds the app and database to the local machine. For remote interviews, expose the app through HTTPS with WebSocket upgrades, keep PostgreSQL private and configure TURN. Before public deployment, restrict registration, add execution quotas and use short-lived TURN credentials. The MVP lets users choose their interview role and stores bearer tokens in tab-scoped `sessionStorage`.

## Testing

The Maven `verify` phase runs service, HTTP and WebSocket tests and packages the app. Tests use H2 and a local Judge0 stand-in. No camera, Docker services or external runner are required.

| Platform | Command |
| --- | --- |
| Windows PowerShell | `.\mvnw.cmd verify` |
| macOS or Linux | `./mvnw verify` |

<details>
<summary>Optional browser checks for WebRTC, editing and chat</summary>

After `verify`, start the packaged app with the test pages available on a separate local port.

```sh
java -jar target/interviewhub-0.0.1-SNAPSHOT.jar --server.address=127.0.0.1 --server.port=18761 "--spring.web.resources.static-locations=file:./src/main/resources/static/,file:./src/test/resources/static/,classpath:/static/"
```

- [WebRTC loopback](http://127.0.0.1:18761/peers.html) uses temporary accounts and synthetic video to check negotiation between two browser peers.
- [Editor and chat](http://127.0.0.1:18761/collab.html) checks synchronization between two editor instances.

Neither page ships in the application image. Test real camera permissions and TURN connectivity separately on two networks.

</details>

## Troubleshooting

| Symptom | What to check |
| --- | --- |
| The app does not open | Run `docker compose ps` and `docker compose logs app`. Check `APP_PORT` and stop any second instance using that port. |
| PostgreSQL rejects the password | Check the original database credentials. Editing `.env` does not reset a password in an existing volume. |
| Accounts disappear after restart | The `dev` profile uses in-memory H2. Use Docker Compose for persistent data. |
| An API returns `401` or `403` | `401` means the token is missing, invalid or expired. Sign in again. For `403`, check the account's role, room membership or admin permission. |
| A room request returns `409` | Check whether the seat is taken, the interview has ended or feedback was already submitted. |
| Chat works but video does not | Check browser permissions, close other tabs using the camera, and verify HTTPS and TURN settings for remote calls. |
| The editor shows plain text | Confirm the browser can reach `cdn.jsdelivr.net`. The text fallback remains usable. |
| **Run code** fails | Check the Judge0 URL and token. `422` means the submission was rejected, `502` indicates an upstream failure, `503` can mean no runner is configured, and `504` indicates a timeout. |
