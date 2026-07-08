# Phase 1 — Infrastructure Services

> **Config Server** (port 8888) + **Eureka Server** (port 8761)
>
> Nothing else works without these two. Stand them up first.

---

## What Was Built

| Service | Port | Role |
|---|---|---|
| Config Server | 8888 | Serves configuration YAML files to all microservices at startup |
| Eureka Server | 8761 | Service registry — all services register here and discover each other |

### Config Repository (`config-repo/`)
A local Git repository containing one YAML file per service:

| File | Serves |
|---|---|
| `application.yml` | Shared defaults — inherited by every service |
| `eureka-server.yml` | Eureka-specific config |
| `order-service.yml` | Order Service config |
| `payment-service.yml` | Payment Service config |
| `inventory-service.yml` | Inventory Service config |
| `shipping-service.yml` | Shipping Service config |
| `notification-service.yml` | Notification Service config |
| `product-service.yml` | Product Service config |
| `api-gateway.yml` | API Gateway config |

---

## GitHub Config Repository Setup

The Config Server reads all service YAML files from a GitHub repository. This is a one-time setup.

### Step 1 — Create the GitHub repo

1. Go to https://github.com/new
2. Name it `ecommerce-config-repo`
3. Set visibility to **Private** (recommended — configs contain sensitive defaults)
4. Do **not** initialize with a README (we'll push existing files)

### Step 2 — Push `config-repo/` to GitHub

```bash
cd Order-Service/config-repo

# The repo is already a git repo (initialized during Phase 1 setup)
git remote add origin https://github.com/YOUR_ORG/ecommerce-config-repo.git
git push -u origin main
```

### Step 3 — Create a GitHub Personal Access Token (PAT)

Required for **private** repos. Skip if repo is public.

1. GitHub → Settings → Developer settings → Personal access tokens → **Fine-grained tokens**
2. Click **Generate new token**
3. Set expiration (90 days recommended)
4. Under **Repository access**: select `ecommerce-config-repo` only
5. Under **Permissions → Contents**: set to **Read-only**
6. Click **Generate token** — copy it immediately

### Step 4 — Configure credentials

```bash
cd Order-Service

# Copy the example env file
cp .env.example .env

# Edit .env with your values
nano .env   # or open in your editor
```

Set these in `.env`:

```env
CONFIG_REPO_URI=https://github.com/YOUR_ORG/ecommerce-config-repo
GITHUB_USERNAME=your-github-username
GITHUB_TOKEN=ghp_your_token_here
```

> `.env` is gitignored — it will never be committed.

### Step 5 — Update Config Server to point to GitHub

In `config-server/src/main/resources/application.yml`, the `CONFIG_REPO_URI` env var is already wired.
For local runs without Docker, export it:

```bash
export CONFIG_REPO_URI=https://github.com/YOUR_ORG/ecommerce-config-repo
export GITHUB_USERNAME=your-github-username
export GITHUB_TOKEN=ghp_your_token_here
```

### Making config changes going forward

```bash
# Edit a config file
vim config-repo/order-service.yml

# Commit and push — Config Server picks it up automatically
cd config-repo
git add .
git commit -m "Update order-service timeout"
git push origin main
```

Config Server polls GitHub every 30 seconds (`refresh-rate: 30`). To force an immediate refresh on a running service:

```bash
curl -X POST http://localhost:{service-port}/actuator/refresh
```

---

## Prerequisites

| Tool | Version | Install |
|---|---|---|
| Java | 21 | `brew install --cask temurin@21` (macOS) |
| Maven | 3.9+ | `brew install maven` |
| Docker Desktop | Latest | https://docs.docker.com/desktop/ |
| Git | Any | Pre-installed on macOS |

Verify:
```bash
java -version    # openjdk 21.x.x
mvn -version     # Apache Maven 3.9.x
docker version   # Docker Engine 25+
```

---

## Project Structure

```
Order-Service/
├── pom.xml                    ← Parent POM (Java 21, Spring Boot 3.4.3, Spring Cloud 2024.0.1)
├── config-server/
│   ├── pom.xml
│   ├── Dockerfile
│   └── src/main/
│       ├── java/com/ecommerce/configserver/
│       │   └── ConfigServerApplication.java
│       └── resources/
│           ├── application.yml
│           └── application-test.yml
├── eureka-server/
│   ├── pom.xml
│   ├── Dockerfile
│   └── src/main/
│       ├── java/com/ecommerce/eurekaserver/
│       │   ├── EurekaServerApplication.java
│       │   └── SecurityConfig.java
│       └── resources/
│           └── application.yml
├── config-repo/               ← Git repo: one yml per service
│   ├── application.yml        ← shared config
│   ├── eureka-server.yml
│   ├── order-service.yml
│   └── ... (all services)
├── docker-compose.yml         ← Full infra stack
└── scripts/
    └── init-databases.sql     ← Creates all service databases
```

---

## Option A — Run Locally (without Docker)

Best for development. Run Config Server and Eureka Server as plain JVM processes.

### Step 1 — Build both services

```bash
cd Order-Service

# Build entire project from parent pom
mvn clean install -DskipTests
```

### Step 2 — Start Config Server

The Config Server reads from `config-repo/` (already initialized as a Git repo).

```bash
cd config-server

mvn spring-boot:run
```

The default `CONFIG_REPO_URI` is `file://${user.home}/config-repo`.
Since the config-repo is inside the project, override it:

```bash
mvn spring-boot:run \
  -Dspring-boot.run.jvmArguments="-DCONFIG_REPO_URI=file://$(pwd)/../config-repo"
```

Or set it as an environment variable:

```bash
export CONFIG_REPO_URI=file:///absolute/path/to/Order-Service/config-repo
mvn spring-boot:run
```

**Verify:**
```bash
# Should return JSON with order-service configuration
curl -u admin:secret http://localhost:8888/order-service/default

# Health check
curl http://localhost:8888/actuator/health
```

### Step 3 — Start Eureka Server

```bash
# In a new terminal
cd eureka-server

mvn spring-boot:run
```

**Verify:**
```bash
# Open the Eureka dashboard
open http://localhost:8761

# Or check health
curl http://localhost:8761/actuator/health
```

Log in with: `admin` / `secret`

---

## Option B — Run with Docker Compose

Runs Config Server + Eureka Server in containers, along with all supporting infrastructure (Postgres, Kafka, Redis, Zipkin).

### Step 1 — Start Phase 1 services only

```bash
cd Order-Service

# Start only Config Server + Eureka (profile: phase1)
docker compose --profile phase1 up -d

# Watch logs
docker compose logs -f config-server eureka-server
```

### Step 2 — Start full infrastructure stack (for later phases)

```bash
# Start everything (postgres, kafka, redis, zipkin, config, eureka)
docker compose up -d
```

### Step 3 — Verify

```bash
# Config Server
curl -u admin:secret http://localhost:8888/order-service/default

# Eureka dashboard
open http://localhost:8761

# Kafka UI
open http://localhost:9090

# Zipkin
open http://localhost:9411
```

### Stop everything

```bash
docker compose down

# Also remove volumes (wipes all data)
docker compose down -v
```

---

## Environment Variables Reference

### Config Server

| Variable | Default | Description |
|---|---|---|
| `CONFIG_SERVER_USERNAME` | `admin` | Basic auth username for the Config Server API |
| `CONFIG_SERVER_PASSWORD` | `secret` | Basic auth password |
| `CONFIG_REPO_URI` | `file://${user.home}/config-repo` | URI of the Git config repository |
| `CONFIG_REPO_BRANCH` | `main` | Git branch to read configs from |

### Eureka Server

| Variable | Default | Description |
|---|---|---|
| `CONFIG_SERVER_URI` | `http://localhost:8888` | Where to fetch config from |
| `CONFIG_SERVER_USERNAME` | `admin` | Config Server auth username |
| `CONFIG_SERVER_PASSWORD` | `secret` | Config Server auth password |
| `EUREKA_USERNAME` | `admin` | Eureka dashboard/API auth username |
| `EUREKA_PASSWORD` | `secret` | Eureka dashboard/API auth password |

> **Production note:** Never use default passwords. Inject secrets via Kubernetes Secrets, AWS Secrets Manager, or Vault.

---

## How Config Delivery Works

```
Service startup
     │
     ▼
spring.config.import: configserver:http://localhost:8888
     │
     ▼
Config Server receives GET /{service-name}/{profile}
     │
     ├── Reads config-repo/application.yml     (shared)
     └── Reads config-repo/{service-name}.yml  (service-specific)
     │
     ▼
Returns merged YAML to the service
     │
     ▼
Service starts with fully resolved configuration
```

Example: when `eureka-server` starts, it fetches:
1. `config-repo/application.yml` (shared)
2. `config-repo/eureka-server.yml` (overrides/additions)

Both are merged, with service-specific values winning on conflicts.

---

## How to Add Configuration for a New Service

1. Create `config-repo/{service-name}.yml`:

```yaml
# config-repo/my-new-service.yml
server:
  port: 8099

spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/my_db
```

2. Commit the file:

```bash
cd config-repo
git add my-new-service.yml
git commit -m "Add config for my-new-service"
```

3. In the new service's `application.yml`:

```yaml
spring:
  application:
    name: my-new-service   # Must match the filename in config-repo
  config:
    import: optional:configserver:http://localhost:8888
  cloud:
    config:
      username: admin
      password: secret
```

---

## Updating Configuration at Runtime

Config Server exposes a `/actuator/refresh` endpoint. After changing a YAML in `config-repo`:

```bash
# 1. Commit the change in config-repo
cd config-repo && git add . && git commit -m "Update config"

# 2. Refresh a specific service (service must have @RefreshScope beans)
curl -X POST http://localhost:{service-port}/actuator/refresh

# 3. Or refresh all registered services via Spring Cloud Bus (Phase 5+)
curl -X POST http://localhost:8888/actuator/busrefresh
```

---

## Troubleshooting

### Config Server won't start — "Cannot clone or checkout repository"

The `config-repo` must be a valid Git repository.

```bash
cd Order-Service/config-repo
git status   # Should show "On branch main"

# If not initialized:
git init
git add .
git commit -m "Initial commit"
```

### Eureka Server fails with "Connection refused to config server"

Config Server must be running before Eureka starts. Check:

```bash
curl -u admin:secret http://localhost:8888/actuator/health
# Should return: {"status":"UP"}
```

### Eureka dashboard shows no registered instances

Expected at this phase — no business services are running yet. They will appear in Phase 2+.

### Port already in use

```bash
# Find what's using port 8888
lsof -i :8888

# Kill it (replace PID)
kill -9 <PID>
```

---

## Verification Checklist

After Phase 1 is fully running, confirm:

- [ ] `curl -u admin:secret http://localhost:8888/actuator/health` → `{"status":"UP"}`
- [ ] `curl -u admin:secret http://localhost:8888/eureka-server/default` → returns config JSON
- [ ] `curl -u admin:secret http://localhost:8888/order-service/default` → returns config JSON
- [ ] Eureka dashboard at `http://localhost:8761` loads (login: admin/secret)
- [ ] No services registered yet in Eureka (correct — none are running)

---

## Technology Versions

| Technology | Version |
|---|---|
| Java | 21 (LTS) |
| Spring Boot | 3.4.3 |
| Spring Cloud | 2024.0.1 (Moorgate) |
| Spring Cloud Config Server | 4.2.x |
| Spring Cloud Netflix Eureka | 4.2.x |
| Maven | 3.9+ |
| Docker base image | `eclipse-temurin:21-jre-alpine` |

---

## Next Phase

Once Phase 1 is verified, proceed to **Phase 2**:
- Product Service (port 8086) — PostgreSQL + Redis
- Payment Service (port 8082) — PostgreSQL + Stripe mock
