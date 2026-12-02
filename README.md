# 🚦 Priority Rate Limiter

> A distributed rate limiting service with **traffic prioritization** support, built with Kotlin and Spring Boot, using Redis Cluster and Lua scripts to ensure atomic and consistent decisions.

![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7F52FF?logo=kotlin&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.0-6DB33F?logo=springboot&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-Cluster-DC382D?logo=redis&logoColor=white)
![REST](https://img.shields.io/badge/REST-✅%20Available-success)
![gRPC](https://img.shields.io/badge/gRPC-🚧%20In%20Development-yellow)

---

## 📖 About the Project

**priority-rate-limiter** addresses a common challenge in high-concurrency systems: how to enforce a global request limit on a resource while ensuring that **higher-priority** traffic (e.g., online, real-time requests) is not negatively impacted by **lower-priority** traffic (e.g., batch processing)?

The solution combines:

- 🪣 **Global bucket** per resource (`key`), with a shared total capacity.
- 🎯 **Per-flow buckets** (`flow`), each with configurable **weights** and **priority levels**.
- 🔄 **Dynamic token borrowing**: lower-priority flows can consume unused global bucket capacity, provided that the protected capacity reserved for higher-priority flows is not compromised.
- ⚛️ **Lua-based atomicity**: all decision-making logic (token consumption, borrowing, and `retryAfter` calculation) is executed within a single Lua script in Redis, preventing race conditions in distributed environments.

The application follows a **Hexagonal Architecture** (Ports and Adapters), clearly separating the entry points (REST/gRPC), domain and application layers, and infrastructure (Redis).

---

## ✨ Features

- 🌐 **REST API** for rate limit checks (`POST /api/v1/rate-limiter`).
- 📡 **gRPC API** — 🚧 *under development* (dependency configured, services not yet implemented).
- 🥇 Configurable **traffic prioritization**, with weights and priority levels (`p1`, `p2`, `p3`).
- 🔁 **Idle capacity borrowing** across flows, maximizing global bucket utilization without violating priority guarantees.
- 🧮 **Atomic Lua script**, ensuring consistency even under high concurrency.
- 🧩 **Redis Cluster** as the storage backend, designed for horizontal scalability.
- 📊 **k6 load testing**, validating prioritization behavior under realistic traffic scenarios.

---

## ✅ Prerequisites

Before getting started, make sure you have the following installed:

- **JDK 21** or later
- **Docker** and **Docker Compose**
- *(Optional)* **[k6](https://k6.io/)**, for running load tests

---

## 🚀 Installation and Setup

### 1. Clone the repository

```bash
git clone <repository-url>
cd priority-rate-limiter
```

### 2. Start the Redis Cluster

The project uses a **6-node Redis Cluster** (3 masters + 3 replicas), which is automatically initialized, along with **Redis Insight** for visualization and monitoring.

```bash
cd docker
docker-compose up -d
```

This will start:

- 🟥 6 Redis nodes (`redis-1` through `redis-6`) in cluster mode
- ⚙️ A `redis-cluster-init` service responsible for automatically creating the cluster
- 🔍 **Redis Insight**, available at `http://localhost:5540`

Wait until the health checks confirm that all nodes are healthy before proceeding to the next step.

### 3. Configure the Redis connection (optional)

Redis connection settings are defined in `app/src/main/resources/application.yml`:

```yaml
redis:
  host: localhost
  port: 6379
```

Adjust the host and port if your environment differs from the default configuration.

### 4. Run the application

```bash
cd app
./gradlew bootRun
```

The application will be available at **`http://localhost:8080`**.

---

## 💡 Usage

### Checking the rate limit (REST)

**Request:**

```bash
curl -X POST http://localhost:8080/api/v1/rate-limiter \
  -H "Content-Type: application/json" \
  -d '{
    "key": "my-protected-resource",
    "flow": "p1"
  }'
```

**Response — request allowed:**

```json
{
  "key": "my-protected-resource",
  "flow": "p1",
  "rateLimit": {
    "allowed": true,
    "limit": 60,
    "remaining": 58,
    "retryAfter": 0
  }
}
```

**Response — request rejected:**

```json
{
  "key": "my-protected-resource",
  "flow": "p3",
  "rateLimit": {
    "allowed": false,
    "limit": 60,
    "remaining": 0,
    "retryAfter": 850
  }
}
```

### 🎯 Available Flows

| Flow | Weight | Priority | Behavior |
|------|--------|----------|----------|
| `p1` | 70% | 1 (High) | Guaranteed higher capacity reservation in the global bucket |
| `p2` | 30% | 2 (Medium) | Guaranteed intermediate capacity reservation |
| `p3` | 0% | 90 (Low) | No fixed reservation; consumes only idle capacity through borrowing |

### 📡 gRPC

The gRPC interface is **🚧 under development**. The dependency (`spring-boot-starter-grpc-server`) is already included in the project, but the services will be implemented in a future release.

### 📊 Load Testing (k6)

To validate prioritization behavior under high concurrency, run:

```bash
k6 run tests/k6/realistic-router-load.js
```

This test simulates a combination of online router and batch traffic, validating that the global rate limit is enforced and that higher-priority flows maintain a consistent acceptance rate even during traffic spikes.
