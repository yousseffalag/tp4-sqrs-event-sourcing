# TP4 · Event-sourced bank accounts

This Spring Boot application opens bank accounts, accepts credits and debits, and displays a live account statement. Commands go through an Axon aggregate. The browser reads a PostgreSQL projection and receives new operations through Server-Sent Events (SSE).

**Open the running demo** at [the ledger](http://localhost:8094/) or [Swagger UI](http://localhost:8094/swagger-ui/index.html). Select the MAD account ending in `d075` to see the example below. Its opening balance was 100.00 MAD. A credit of 12.50 MAD and a debit of 7.25 MAD brought it to **105.25 MAD**.

![Live ledger showing the debit, credit, final balance of 105.25 MAD, and a connected SSE stream](docs/screenshots/ledger-live.png)

## Run it on Windows

Run the PowerShell commands from the project root. Use a **JDK 21** and **Docker Desktop** with its engine running. The repository includes the Maven wrapper. The first build needs access to Maven Central, and the first Docker startup downloads the images.

```powershell
java -version
.\mvnw.cmd --version
docker compose version
```

### Start the distributed profile

1. Start PostgreSQL, pgAdmin and Axon Server.

   ```powershell
   docker compose up -d
   docker compose ps
   ```

2. In this workspace the updated executable is `target\tp4-ledger.jar`. If the ledger on port 8094 already opens, go straight to the walkthrough. Otherwise start it in a terminal and leave that terminal open.

   ```powershell
   java -jar .\target\tp4-ledger.jar --spring.profiles.active=distributed
   ```

   From a fresh checkout, run the same application from source. The `target` folder contains build output and is ignored by Git.

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

3. Open [the ledger](http://localhost:8094/). With a fresh database it prompts you to open your first account. The **Explorer l’API** link opens Swagger UI. In the Axon console, **Overview** shows `tp4-bank` connected to the `default` context. [Axon Server](http://localhost:8024/)

| Service | Address on the host | Purpose |
| --- | --- | --- |
| Spring Boot | `http://localhost:8094/` | Ledger, REST API and SSE |
| Swagger UI | `http://localhost:8094/swagger-ui/index.html` | Send commands and queries |
| OpenAPI | `http://localhost:8094/v3/api-docs` | Machine-readable API description |
| Axon Server | `http://localhost:8024/` and `localhost:8124` | Web console and gRPC connector |
| PostgreSQL | `localhost:5434` | Database `bank`, user `bank` |
| pgAdmin | `http://localhost:8098/` in this workspace | Database browser. Compose defaults to port `8088` when `PGADMIN_PORT` is unset. |

![Axon Server overview with the tp4-bank application connected to the local node](docs/screenshots/axon-server.png)

### Other launch options

| Profile | Event store | Query database | Docker services required |
| --- | --- | --- | --- |
| `distributed` (default) | Axon Server | PostgreSQL, default schema `public` | `postgres` and `axonserver` |
| `local` | Axon JPA event store in PostgreSQL | PostgreSQL, schema `local_events` | `postgres` |

For a first PostgreSQL-only installation, start one local application against the `local_events` schema. Port **8096** keeps its HTTP address separate from the distributed application. [Local ledger on 8096](http://localhost:8096/)

```powershell
docker compose up -d postgres
java -jar .\target\tp4-ledger.jar --spring.profiles.active=local --server.port=8096
```

This workspace already has a local process on **8095** using that schema. For a second, independent demonstration here, use the packaged H2 driver on **8097**. It needs only Java and the executable JAR, starts empty and discards its data on exit.

```powershell
java -jar .\target\tp4-ledger.jar --spring.profiles.active=local --server.port=8097 "--spring.datasource.url=jdbc:h2:mem:ledger" --spring.datasource.username=sa "--spring.datasource.password="
```

To build an executable from source, run the following with the versioned output JAR free for Maven to replace.

```powershell
.\mvnw.cmd package
java -jar .\target\falag.youssef-0.0.1-SNAPSHOT.jar
```

## Reproduce the screenshots

Keep the browser and a second PowerShell terminal open side by side. Run these blocks in order in that second terminal. Each run creates a new account, and the commands use the ID returned by the API.

**1. Open a MAD account with 100.00 MAD.**

```powershell
$base = 'http://localhost:8094'
$api = "$base/commands/accounts"
$json = 'application/json'
$account = Invoke-RestMethod -Method Post -Uri $api -ContentType $json -Body '{"initialBalance":100.00,"currency":"MAD"}'
$id = $account.accountId
$id
```

In the ledger, click **Actualiser**, select that ID, and wait for **Flux SSE connecté**. The account is active, and the table is empty because its opening balance is recorded by the account-creation event.

![Newly activated account with 100.00 MAD and an empty operations table](docs/screenshots/ledger-opened.png)

**2. Credit 12.50 MAD, then debit 7.25 MAD.**

```powershell
Invoke-RestMethod -Method Post -Uri "$api/$id/credit" -ContentType $json -Body '{"amount":12.50}'
Invoke-RestMethod -Method Post -Uri "$api/$id/debit"  -ContentType $json -Body '{"amount":7.25}'
```

Both calls return HTTP 204 with an empty body. Watch the browser update without clicking **Actualiser**. The ledger shows the latest operation first. The statement API returns the same operations in ascending event order.

| Event sequence | Operation | Amount (MAD) | Balance after (MAD) |
| ---: | --- | ---: | ---: |
| 2 | Credit | +12.50 | 112.50 |
| 3 | Debit | −7.25 | 105.25 |

**3. Read the statement or inspect the event stream.**

```powershell
$statement = Invoke-RestMethod "$base/query/account/$id/statement"
$statement.account
$statement.operations | Format-Table sequence,type,amount,balanceAfter
```

To watch future operations from a terminal, run `curl.exe -N "$base/query/account/watch/$id"`. A new subscription starts with a `connected` comment. Issue another credit or debit from Swagger to see an `operation` event, then press Ctrl+C to close the subscription. A heartbeat arrives roughly every 15 seconds. The browser reloads the statement when it reconnects and merges entries by event ID.

**4. Try a rejected debit and a suspended account.**

Run these after step 2, before adding other transactions. PowerShell reports an HTTP error for each expected rejection. Run the lines individually, or use **Try it out** in Swagger to inspect the JSON response.

```powershell
Invoke-RestMethod -Method Post -Uri "$api/$id/debit" -ContentType $json -Body '{"amount":200}'
Invoke-RestMethod -Method Put  -Uri "$api/$id/status" -ContentType $json -Body '{"status":"SUSPENDED"}'
Invoke-RestMethod -Method Post -Uri "$api/$id/credit" -ContentType $json -Body '{"amount":1}'
Invoke-RestMethod -Method Put  -Uri "$api/$id/status" -ContentType $json -Body '{"status":"ACTIVATED"}'
```

The 200 MAD debit returns `409 INSUFFICIENT_FUNDS`. The credit during suspension returns `409 ACCOUNT_SUSPENDED`. After reactivation the account still has 105.25 MAD and two operations. Click **Actualiser** to fetch a status change. The live stream carries credits and debits.

![Swagger showing the 200 MAD debit request and the HTTP 409 response with code INSUFFICIENT_FUNDS](docs/screenshots/swagger-rejected-debit.png)

## REST API

| Method | Path | Input or result |
| --- | --- | --- |
| POST | `/commands/accounts` | `{"initialBalance":100,"currency":"MAD"}` → 201 with `accountId` and a `Location` header for the statement |
| POST | `/commands/accounts/{id}/credit` | `{"amount":12.50}` → 204 |
| POST | `/commands/accounts/{id}/debit` | `{"amount":7.25}` → 204 |
| PUT | `/commands/accounts/{id}/status` | `{"status":"SUSPENDED"}` or `{"status":"ACTIVATED"}` → 204 |
| GET | `/query/accounts` | 200 with account IDs, currencies, balances and statuses |
| GET | `/query/account/{id}/statement` | 200 with `account` and ordered `operations`, or 404 for an unknown ID |
| GET | `/query/account/watch/{accountId}` | `text/event-stream` scoped to that account |

![Swagger UI listing the four command routes and three query routes](docs/screenshots/swagger-api.png)

Amounts must be positive and representable to two decimal places. The maximum balance is `99999999999999999.99`. The currency must be an uppercase ISO 4217 code accepted by Java. Rejected domain commands include a machine-readable `code` in the problem response.

| HTTP | Domain error codes |
| --- | --- |
| 400 | `INVALID_AMOUNT`, `INVALID_CURRENCY`, `INVALID_STATUS` |
| 404 | `ACCOUNT_NOT_FOUND` |
| 409 | `INSUFFICIENT_FUNDS`, `ACCOUNT_SUSPENDED`, `BALANCE_LIMIT` |

## How a command reaches the ledger

```mermaid
flowchart LR
  C["Client"] -->|REST command| A["CommandGateway → AccountAggregate"]
  A -->|Domain events| E["Event store"]
  E -->|Tracking processor| P["AccountEventHandler"]
  P -->|Update projection| DB[("PostgreSQL")]
  B["Browser"] -->|Statement query| Q["QueryGateway → AccountQueryHandler"]
  Q -->|Read| DB
  P -->|Committed operation| S["Account subscription"]
  S -->|SSE| B
```

The aggregate rebuilds its balance and status from events before it validates a command. Creation and activation use sequence numbers 0 and 1. Subsequent credit, debit and status events advance the sequence. Only credits and debits create statement rows, so a gap after a status change is expected. Projection is asynchronous, so a successful command can reach the browser shortly after the HTTP response.

| Source | Responsibility |
| --- | --- |
| [command](src/main/java/falag/youssef/command/) | REST commands, aggregate rules and error responses |
| [events](src/main/java/falag/youssef/events/) | Account creation, activation, status, credit and debit events |
| [query](src/main/java/falag/youssef/query/) | Projection handlers, JPA entities, queries and SSE |
| [static](src/main/resources/static/) | French ledger page, styles and browser client |
| [application configuration](src/main/resources/) | Shared settings and the two profiles |
| [Docker Compose](docker-compose.yml) · [database setup](docker/) | PostgreSQL, pgAdmin, Axon Server and schema initialization |

### Verify the PostgreSQL projection

In pgAdmin, sign in with `admin@tp4.localhost.com` and the configured `PGADMIN_PASSWORD` (Compose demo default `pgadmin_demo`). Select **TP4 PostgreSQL → Databases → bank**. Its registered connection uses host `postgres`, port `5432` and user `bank` inside Docker. The Compose demo database password defaults to `bank_demo`.

To inspect the rows from PowerShell after the walkthrough, run the following with the same `$id`. For the local profile, change `public` to `local_events`.

```powershell
$sql = "SELECT event_sequence, type, amount, balance_after FROM public.account_operations WHERE account_id = '$id' ORDER BY event_sequence"
docker compose exec -T postgres psql -U bank -d bank -c $sql
```

For the account in the screenshots, PostgreSQL returned `CREDIT | 12.50 | 112.50` and `DEBIT | 7.25 | 105.25`. The browser, statement API and database agreed on the final balance. This walkthrough was exercised end to end against the distributed profile. The Maven package build also succeeded. The project currently has no automated Java test suite.

## Configuration and troubleshooting

| Setting | Default | Used by |
| --- | --- | --- |
| `SERVER_PORT` | `8094` | Spring Boot HTTP server |
| `POSTGRES_HOST` / `POSTGRES_PORT` | `localhost` / `5434` | Application connection to PostgreSQL |
| `POSTGRES_PASSWORD` | `bank_demo` | Spring Boot and the Compose database |
| `AXON_SERVERS` | `localhost:8124` | Distributed profile |
| `PGADMIN_PORT` / `PGADMIN_PASSWORD` | `8088` / `pgadmin_demo` | Compose pgAdmin service |

Docker Compose reads its `.env` file. A Java process launched from PowerShell reads the shell environment. If you change the database password or port, set the matching `$env:POSTGRES_PASSWORD` or `$env:POSTGRES_PORT` before launching Java.

| Symptom | What to check |
| --- | --- |
| The home page returns 404 on port 8095 | That port hosts the earlier local build in this workspace. Open the updated ledger on 8094. |
| Maven reports “Unable to rename” a JAR on Windows | A Java process can hold the versioned JAR open. In this workspace use `target\tp4-ledger.jar` or build from a fresh checkout. |
| An account is temporarily missing after creation | Let the tracking processor catch up, then click **Actualiser**. Check that both terminals use the same port and profile. |
| Distributed commands or queries time out | Run `docker compose ps` and `docker compose logs --tail=50 axonserver`. Check the connection in the Axon console. The console also shows the status of its evaluation license. |
| The local profile reports a missing schema | On an existing database volume, run `docker compose exec -T postgres psql -U bank -d bank -c "CREATE SCHEMA IF NOT EXISTS local_events AUTHORIZATION bank"`. Compose applies the initialization script when it creates the database. |

Stop a foreground Java instance with **Ctrl+C**. When all TP4 instances that need the infrastructure have stopped, `docker compose stop` stops the containers and keeps their data in named volumes. Run `docker compose up -d` to start them again.
