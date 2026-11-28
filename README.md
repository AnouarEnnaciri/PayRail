# PayRail

PayRail is a payment processing project I built to learn more about backend engineering with Java and Spring Boot. I wanted to go beyond basic CRUD: what happens when the same transfer is sent twice, two requests touch the same balance, or an external service times out?

It uses **fictional money** and demo accounts. It isn't connected to a real bank.

![PayRail client dashboard](public-demo/images/client-dashboard.png)



https://github.com/user-attachments/assets/cb29a9f8-7bfa-4f4d-b4d2-3c2fbcc650e3



[Azure demo video (GitHub Release)](https://github.com/AnouarEnnaciri/PayRail/releases/tag/v1.0-demo) · [Architecture guide](https://anouarennaciri.github.io/PayRail/) · [CI checks](https://github.com/AnouarEnnaciri/PayRail/actions/workflows/ci.yml) · [Docker image builds](https://github.com/AnouarEnnaciri/PayRail/actions/workflows/publish-images.yml)

## What you can do

- **Client portal:** view accounts, make internal transfers, and check transaction history and ledger entries.
- **OPS portal:** see transfers across accounts, add fictional funds to demo accounts, run reconciliation checks, and view HTTP metrics.
- **External settlement simulation:** process external transfers through a separate simulator, including retries, callbacks, and uncertain outcomes.
- **Testing:** check that transfers remain consistent when requests are repeated, run concurrently, or fail partway through.

The external settlement simulator is part of the **local setup**. It wasn't included in the short Azure demo.

## How it's built

The backend is a **modular monolith**. Account balances, transfers, and ledger entries are kept in PostgreSQL.

For an internal transfer, the debit, credit, and ledger posting happen in one database transaction. A failed operation should not leave half a transfer behind.

A few design decisions I focused on:

- **Double-entry ledger:** every financial posting has entries that add up to zero.
- **Idempotency:** retrying the same request doesn't create another transfer; reusing the key with different data is rejected.
- **Concurrency control:** database locks protect accounts from conflicting balance updates.
- **Transactional outbox:** external settlement work is recorded in the database before a worker sends it.
- **Reconciliation:** timeouts are treated as uncertain outcomes, not automatic payment failures.

```text
React / TypeScript (Client + OPS)
                |
          Spring Boot API
                |
          PostgreSQL 17
       accounts / transfers
            / ledger
                |
       Outbox worker (local)
                |
       Settlement simulator
       (separate database)
```

**Stack:** Java 17, Spring Boot 4.1.1, PostgreSQL 17, Flyway, React, TypeScript, Docker, Maven, JUnit, Testcontainers, GitHub Actions and Terraform.

## Run it locally

You'll need Docker Desktop, Git and Node.js. Create a `.env` file in the project root with **your own local passwords**:

```dotenv
PAYRAIL_DB_NAME=payrail
PAYRAIL_DB_USER=payrail
PAYRAIL_DB_PASSWORD=choose-a-local-password
PAYRAIL_DEMO_CLIENT_ALPHA_PASSWORD=choose-an-alpha-password
PAYRAIL_DEMO_CLIENT_BETA_PASSWORD=choose-a-beta-password
PAYRAIL_DEMO_OPS_PASSWORD=choose-an-ops-password
```

Start the backend, databases, simulator, and outbox worker from the project root:

```powershell
docker compose -f docker-compose.yml -f docker-compose.demo.yml -f docker-compose.simulator.yml -f docker-compose.worker.yml up -d --build
```

In a second terminal:

```powershell
cd frontend
npm ci
npm run dev
```

Open **http://127.0.0.1:5173**. Demo usernames are `client.alpha@example.test`, `client.beta@example.test`, and `ops@example.test`. Use the passwords you chose above.

When finished, stop the containers (the database volumes are kept):

```powershell
docker compose -f docker-compose.yml -f docker-compose.demo.yml -f docker-compose.simulator.yml -f docker-compose.worker.yml down
```

Don't commit your `.env` file or use real credentials in a demo.

## Tests

The backend integration tests use PostgreSQL through Testcontainers. You can run them with Docker running:

```powershell
mvn -f backend/pom.xml clean verify
mvn -f settlement-simulator/pom.xml clean verify
npm --prefix frontend run build
```

There are also [Flyway migrations](backend/src/main/resources/db/migration), [load-test scripts](load-tests/k6), and [GitHub Actions workflows](.github/workflows) in the repository.

## Azure demo

In November 2026, I deployed the React frontend and Spring Boot backend on **Azure Container Apps**, using Docker images published to **GitHub Container Registry** through GitHub Actions. The demo used a PostgreSQL database on Neon.

I recorded the client transfer flow, ledger history, and OPS features on Azure. The Container Apps are **currently stopped to avoid ongoing costs**, so this repository doesn't have an always-on login demo.

This is a learning and portfolio project, not a production payment service. The external simulator, failure scenarios, and worker can be explored in the local Docker setup.
