# Chat App

A real-time chat backend built with Spring Boot. Messages arrive over WebSocket (STOMP), are published to Kafka, and a consumer persists them to MongoDB. A small REST endpoint serves message history, and a minimal browser client is included.

## How it works

```mermaid
flowchart LR
    Client[Browser client] -- "STOMP /app/send" --> Controller[ChatController]
    Controller -- "publish JSON" --> Kafka[(Kafka topic: chat-messages)]
    Controller -- "broadcast /topic/messages" --> Client
    Kafka --> Consumer[MessageConsumer]
    Consumer --> Mongo[(MongoDB)]
    Mongo --> History["GET /api/messages"]
```

- The controller validates the message (non-blank sender and content, length limits), stamps it with a server timestamp, publishes it to Kafka and broadcasts it to subscribers immediately.
- Persistence is asynchronous: a Kafka consumer in group `chat-group` saves each message to MongoDB. Malformed records are skipped instead of blocking the consumer.
- `GET /api/messages?limit=50` returns the latest messages, newest first (limit is capped at 100).

## Tech stack

Java 17, Spring Boot 3.2, Spring WebSocket (STOMP + SockJS), Spring for Apache Kafka, Spring Data MongoDB, JUnit 5, Mockito, Embedded Kafka.

## Run it

Requirements: JDK 17+ and Docker.

```sh
docker compose up -d          # Kafka on :9092, MongoDB on :27017
./mvnw spring-boot:run
```

Open http://localhost:8080, enter a name and send a message. Open a second tab to see live delivery.

Connection settings live in `src/main/resources/application.properties` and can be overridden with environment variables such as `SPRING_KAFKA_BOOTSTRAP_SERVERS` and `SPRING_DATA_MONGODB_URI`.

## Tests

```sh
./mvnw verify
```

- Unit tests cover message validation, the history endpoint and the consumer.
- `ChatFlowIntegrationTest` starts the app with an embedded Kafka broker, connects a real STOMP client, sends a message and checks both the broadcast and the save through Kafka. MongoDB is mocked in that test, so no external services are needed.
- A second CI job (`e2e`) starts the real stack with `docker compose`, runs the packaged app and drives the web page with Playwright in two browser tabs: it checks live delivery, persistence through Kafka into MongoDB, and history for a late joiner. CI runs both jobs on every push.

## Limitations

- No authentication: the sender name is whatever the client sends.
- A single public room. There are no users, private chats or delivery receipts.
- The STOMP broker is Spring's in-memory simple broker, so broadcasts reach only clients connected to the same instance.
