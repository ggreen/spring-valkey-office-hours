# Spring + Valkey Office Hours

Hands-on examples showing how to build fast, event-driven and AI-enabled Spring applications on [Valkey](https://valkey.io), the open-source, Redis-compatible in-memory data store.

![Demo](img.png)

## Live Demo Outline

- Put/Get (template & repository)
- Perf Test comparison
- Near Cache
- Streams
- Stream Groups/ Time Traveling
- Spring AI with Valley

## Why Spring + Valkey?

- **Familiar programming model.** Valkey is wire-compatible with Redis, so Spring Data Redis, Spring Cache and Spring AI work with it unchanged. Existing Redis code is a drop-in move: change the host and port, nothing else.
- **Very little code.** `@Cacheable`, `@CachePut` and `@CacheEvict` add caching to a service. A `CrudRepository`-style interface (`@RedisHash`) gives you persistence with no boilerplate.
- **Speed.** Sub-millisecond reads from memory take load off the system of record (Oracle, MySQL, Postgres). Near caching with client-side tracking brings repeat reads down to local-memory speed.
- **One platform, many patterns.** The same Valkey instance handles key/value access, caching, pub/sub, streams and vector search, so there are fewer moving parts to run.
- **Event-driven built in.** Pub/Sub and Streams (with consumer groups and replay) fit Spring's listener containers.
- **AI-ready.** With Valkey Search, Spring AI's `VectorStore` and `QuestionAnswerAdvisor` support RAG without a separate vector database.
- **Easy to run anywhere.** Run Valkey locally in a container, or on Cloud Foundry with the scripts included here.

## Project layout

| Path | Description |
|------|-------------|
| [applications/coding-demo](applications/coding-demo) | Small, focused code examples for each Valkey use case. Each is a Spring `ApplicationRunner` that you switch on to run. |
| [applications/product-app](applications/product-app) | A product catalog web app (REST API plus UI) that uses Valkey as a cache in front of a relational database. |
| [components/domain](components/domain) | Shared domain classes. |
| [deployments/local](deployments/local) | Scripts to start Valkey, Redis, MySQL, Oracle and Ollama locally. |
| [deployments/cloud/cloudFoundry](deployments/cloud/cloudFoundry) | Scripts to provision Valkey, MySQL and Postgres and to deploy and scale the app on Cloud Foundry. |
| [DEMO.md](DEMO.md) | Presenter notes for the demo. |

## Use cases and where to find them

### coding-demo: one example per use case

The runners live in [`reference/demo/config`](applications/coding-demo/src/main/java/io/cloudnativedata/spring/valkey/office/hours/reference/demo/config). They are commented out by default. To run one, uncomment its `@Configuration` annotation.

| Use case | Example | What it shows |
|----------|---------|---------------|
| Template read/write | `PutGetDemoConfig` | `StringRedisTemplate` and `opsForValue()` put/get |
| Repository pattern | `PutGetDemoConfig`, `BankAccountKeyValueRepository` | Spring Data repositories storing domain objects as JSON |
| Drop-in Redis replacement | `ValkeyConfig` | Spring Data Redis with Lettuce pointed at Valkey on port 6379 |
| Performance comparison | `PerfTestDemoConfig` | Valkey and Oracle (JPA) throughput and latency, with JVM warm-up |
| Near cache | `NearCacheDemoConfig`, `BankAccountNearCacheRepository` | Caffeine local cache kept consistent by Valkey RESP3 client-side tracking and invalidation |
| Client-side tracking | `ClientTrackingDemo` | Plain Lettuce and RESP3 tracking, with a simulator that updates keys |
| Event-driven: Streams | `StreamsDemoConfig` | Publish to a stream and consume it with `StreamMessageListenerContainer` |
| Event-driven: consumer groups and time travel | `StreamsGroupDemoConfig` | Consumer groups, acknowledgement and replaying history by resetting the group offset |
| Spring AI RAG | `AiDemoConfig`, `SpringAIConfig` | Load a web page with Tika, chunk and embed it (Ollama), store it in Valkey Search, and answer questions with `QuestionAnswerAdvisor` |

### product-app: a realistic application

- **Cache-aside** with Spring's cache abstraction. `ProductService` uses `@Cacheable`, `@CachePut` and `@CacheEvict`, with Valkey as the cache provider. Entry TTL and key prefix are configurable (`app.cache.*`).
- **Database offload** in front of MySQL, with a configurable simulated latency (`app.db.latency-ms`) so you can see the cache speed-up.
- **Pub/Sub** price-change events, published from the service and pushed to the browser with Server-Sent Events.
- **Benchmark endpoint** (`BenchmarkController`) that compares cached and uncached reads.
- **REST API and UI** at `http://localhost:9090`.

## Getting started

Prerequisites: Java 21, and Podman or Docker.

1. **Start Valkey** (the bundle includes the Search module for vector queries):

   ```bash
   ./deployments/local/valkey.sh
   ```

2. **Run the product app** (needs MySQL, see [deployments/local/mysql.sh](deployments/local/mysql.sh)):

   ```bash
   ./gradlew :applications:product-app:bootRun
   ```

3. **Run the coding demos** (needs Oracle for the performance comparison, and Ollama for the AI demo, see [deployments/local](deployments/local)):

   ```bash
   ./gradlew :applications:coding-demo:bootRun
   ```

4. **Run the client-tracking demo** (needs Valkey only):

   ```bash
   ./gradlew :applications:coding-demo:runClientTracking
   ```

Connection settings are in each application's `src/main/resources/application.properties`. Change the `spring.datasource.*` password placeholders (`CHANGEME`) before you run anything.

## Tech stack

Spring Boot 4, Spring Data Redis (Lettuce), Spring Cache, Spring Data JPA, Spring AI (Valkey and Redis vector store, Ollama), Caffeine, Valkey (including Valkey Search), Java 21, Gradle.
