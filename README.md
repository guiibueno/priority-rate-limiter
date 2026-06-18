# 🚦 Priority Rate Limiter

> Um serviço de rate limiting distribuído, com suporte a **priorização de fluxos**, construído em Kotlin + Spring Boot, usando Redis Cluster e scripts Lua para garantir decisões atômicas e consistentes.

![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7F52FF?logo=kotlin&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.0-6DB33F?logo=springboot&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-Cluster-DC382D?logo=redis&logoColor=white)
![REST](https://img.shields.io/badge/REST-✅%20Disponível-success)
![gRPC](https://img.shields.io/badge/gRPC-🚧%20Em%20desenvolvimento-yellow)

---

## 📖 Sobre o Projeto

O **priority-rate-limiter** resolve um problema comum em sistemas de alta concorrência: como aplicar um limite global de requisições a um recurso, mas garantindo que fluxos de **maior prioridade** (ex: requisições online, em tempo real) não sejam prejudicados por fluxos de **menor prioridade** (ex: processamento em lote/batch)?

A solução combina:

- 🪣 **Bucket global** por recurso (`key`), com uma capacidade total compartilhada.
- 🎯 **Buckets por fluxo** (`flow`), cada um com um **peso** e uma **prioridade** configuráveis.
- 🔄 **Empréstimo dinâmico de tokens**: fluxos de menor prioridade podem usar capacidade ociosa do bucket global, desde que isso não comprometa a reserva protegida dos fluxos de maior prioridade.
- ⚛️ **Atomicidade via Lua**: toda a lógica de decisão (consumo, empréstimo, cálculo de `retryAfter`) é executada em um único script Lua dentro do Redis, evitando race conditions em ambiente distribuído.

A aplicação segue uma **arquitetura hexagonal** (ports & adapters), separando claramente as camadas de entrada (REST/gRPC), domínio/aplicação e infraestrutura (Redis).

---

## ✨ Features

- 🌐 **API REST** para consulta de rate limit (`POST /api/v1/rate-limiter`).
- 📡 **API gRPC** — 🚧 *em desenvolvimento* (dependência já configurada, serviços ainda não implementados).
- 🥇 **Priorização de fluxos** configurável, com pesos e níveis de prioridade (`p1`, `p2`, `p3`).
- 🔁 **Empréstimo de capacidade ociosa** entre fluxos, maximizando o uso do bucket global sem violar prioridades.
- 🧮 **Script Lua atômico**, garantindo consistência mesmo sob alta concorrência.
- 🧩 **Redis Cluster** como backend de armazenamento, pronto para escala horizontal.
- 📊 **Testes de carga com k6**, validando o comportamento de priorização sob cenários realistas de tráfego.

---

## ✅ Pré-requisitos

Antes de começar, garanta que você tem instalado:

- **JDK 21** ou superior
- **Docker** e **Docker Compose**
- *(Opcional)* **[k6](https://k6.io/)**, para rodar os testes de carga

---

## 🚀 Instalação e Execução

### 1. Clone o repositório

```bash
git clone <url-do-repositorio>
cd priority-rate-limiter
```

### 2. Suba o cluster Redis

O projeto utiliza um **cluster Redis com 6 nós** (3 masters + 3 replicas), inicializado automaticamente, além do **Redis Insight** para visualização.

```bash
cd docker
docker-compose up -d
```

Isso vai iniciar:
- 🟥 6 nós Redis (`redis-1` a `redis-6`) em modo cluster
- ⚙️ Um serviço `redis-cluster-init`, responsável por formar o cluster automaticamente
- 🔍 **Redis Insight**, acessível em `http://localhost:5540`

Aguarde os healthchecks confirmarem que todos os nós estão saudáveis antes de seguir para o próximo passo.

### 3. Configure a conexão com o Redis (opcional)

As configurações de conexão estão em `app/src/main/resources/application.yml`:

```yaml
redis:
  host: localhost
  port: 6379
```

Ajuste host/porta caso seu ambiente seja diferente do padrão.

### 4. Rode a aplicação

```bash
cd app
./gradlew bootRun
```

A aplicação estará disponível em **`http://localhost:8080`**.

---

## 💡 Uso

### Consultando o rate limit (REST)

**Requisição:**

```bash
curl -X POST http://localhost:8080/api/v1/rate-limiter \
  -H "Content-Type: application/json" \
  -d '{
    "key": "my-protected-resource",
    "flow": "p1"
  }'
```

**Resposta — requisição permitida:**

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

**Resposta — requisição bloqueada:**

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

### 🎯 Fluxos disponíveis

| Flow | Peso | Prioridade | Comportamento |
|------|------|------------|----------------|
| `p1` | 70%  | 1 (alta)   | Maior reserva garantida no bucket global |
| `p2` | 30%  | 2 (média)  | Reserva intermediária garantida |
| `p3` | 0%   | 90 (baixa) | Sem reserva fixa; consome apenas capacidade ociosa via empréstimo |

### 📡 gRPC

A interface gRPC está **🚧 em desenvolvimento**. A dependência (`spring-boot-starter-grpc-server`) já está presente no projeto, mas os serviços ainda serão implementados em uma próxima versão.

### 📊 Testes de carga (k6)

Para validar o comportamento de priorização sob alta concorrência:

```bash
k6 run tests/k6/realistic-router-load.js
```

Esse teste simula tráfego combinado de roteadores online e batch, validando que o limite global é respeitado e que os fluxos de maior prioridade mantêm uma taxa de aceitação consistente mesmo sob picos de carga.
