# Official Java SDK for [Stream](https://getstream.io/)

[![Build](https://github.com/GetStream/stream-sdk-java/actions/workflows/ci.yml/badge.svg)](https://github.com/GetStream/stream-sdk-java/actions/workflows/ci.yml) ![Version](https://img.shields.io/maven-metadata/v?metadataUrl=https%3A%2F%2Fstream-io-repo.com%2Fio%2Fgetstream%2Fstream-sdk-java%2Fmaven-metadata.xml&label=version) ![Java Version](https://img.shields.io/badge/Java-17%2B-orange)


Check out our:

- ⭐ [Chat API](https://getstream.io/chat/)
- 📱 [Video API](https://getstream.io/video/)
- 🔔 [Activity Feeds](https://getstream.io/activity-feeds/)
- 🛡️ [Moderation API](https://getstream.io/moderation/)

## Features

- Video call creation and management
- Chat session creation and management
- Token generation for user authentication

## Installation

Releases are published to the Stream Maven repository. Add it next to Maven Central.

Gradle (`build.gradle.kts`):

```kotlin
repositories {
    mavenCentral()
    maven("https://stream-io-repo.com")
}

dependencies {
    implementation("io.getstream:stream-sdk-java:$streamVersion")
}
```

Maven (`pom.xml`):

```xml
<repositories>
  <repository>
    <id>stream</id>
    <url>https://stream-io-repo.com</url>
  </repository>
</repositories>

<dependency>
  <groupId>io.getstream</groupId>
  <artifactId>stream-sdk-java</artifactId>
  <version>${streamVersion}</version>
</dependency>
```

## Current version

**v11** is the current major version of `io.getstream:stream-sdk-java`. The latest release is on the [releases page](https://github.com/GetStream/stream-sdk-java/releases). Docs: [Chat](https://getstream.io/chat/docs/java/), [Video](https://getstream.io/video/docs/api/), [Feeds](https://getstream.io/activity-feeds/docs/java/) and [Moderation](https://getstream.io/moderation/docs/java/).

## Build with AI coding agents

Stream's [agent skills](https://getstream.io/agent-skills/docs/installation/) give AI coding agents such as Claude Code, Cursor and Codex current knowledge of Stream's SDKs and docs. Install the Stream CLI and the skills:

```bash
curl -fsSL https://getstream.io/cli.sh | bash
getstream init
```

Then ask the `/stream` skill, for example:

```
/stream how do I create a user token with the Java SDK?
```

To let your agent look up Stream API endpoints and query your Stream apps, add [Stream's MCP server](https://getstream.io/cli/docs/mcp/). In Claude Code:

```bash
claude mcp add --transport http stream https://mcp.getstream.io/mcp
```

## Upgrading from v10?

See [v10 → v11](MIGRATION_v10_to_v11.md). HTTP JSON is unchanged. Capability lists, campaign responses, and a few types changed.

## Migrating from stream-chat-java?

If you are currently using [`stream-chat-java`](https://github.com/GetStream/stream-chat-java), we have a detailed migration guide with side-by-side code examples for common Chat use cases. See the [Migration Guide](docs/migration-from-stream-chat-java/README.md).

✨ With an AI coding agent, the `/stream-backend` skill ports your integration call by call: it inventories every legacy call site, keeps behavior identical where it can, and lists by file and line the calls that change or need your decision, for you to review before you ship. It comes with the [agent skills](#build-with-ai-coding-agents). See [stream-backend](https://github.com/GetStream/agent-skills/tree/main/skills/stream-backend).

## Getting started

### Configuration

To configure the SDK you need to provide required properties.

| Property               | ENV                | Default                      | Required |
| ---------------------- |--------------------|------------------------------| -------- |
| io.getstream.apiKey    | STREAM_API_KEY     | -                            | Yes      |
| io.getstream.apiSecret | STREAM_API_SECRET  | -                            | Yes      |
| io.getstream.timeout   | STREAM_API_TIMEOUT | 10000                          | No       |

### Users and Authentication

```java
import io.getstream.services.frameworks.StreamSDKClient;
import io.getstream.models.UserRequest;

var client = new StreamSDKClient("apiKey", "apiSecret");

// sync two users using the UpdateUsers method, both users will get inserted or updated
List<UserRequest> userRequests =
    List.of(
        UserRequest.builder()
            .id("tommaso-id")
            .name("tommaso")
            .role("admin")
            .custom(Map.of("country", "NL"))
            .build(),
        UserRequest.builder()
            .id("thierry-id")
            .name("thierry")
            .custom(Map.of("country", "US"))
            .build());

UpdateUsersRequest updateUsersRequest =
    UpdateUsersRequest.builder()
        .users(userRequests.stream().collect(Collectors.toMap(UserRequest::getId, x -> x)))
        .build();

client.updateUsers(updateUsersRequest).execute();

// Create a JWT token for the user to connect client-side (e.g. browser/mobile app)
// token expires in 24 hours
client.tokenBuilder().createToken("john", 24 * 60 * 60);
```


### Video API - Calls

To create a video call, use the `client.video.call` method:

```java
var testCall = client.video().call("default", UUID.randomUUID().toString());

// create call if it doesn't exist or get the existing one
call.getOrCreate(
    GetOrCreateCallRequest.builder()
        .data(
            CallRequest.builder()
                .createdByID("sacha")
                .members(members)
                .custom(Map.of("color", "blue"))
                .build())
        .build());
```

> **Note:** When constructing models, always use the **builder pattern** (e.g. `UserRequest.builder().id("id").build()`).
> While some generated models expose positional constructors (for example via Lombok's `@AllArgsConstructor`), their parameter order is not part of the public API and may change between releases; using positional constructors is therefore strongly discouraged and may break across SDK updates.

### Moderate content

Stream Moderation is a standalone product: it checks content from any app, such as posts, comments, profiles or reviews, and does not need Stream Chat. Send the content with your own `entity_type` and the key of a [policy](https://getstream.io/moderation/docs/java/configuration/policies/) you created in the dashboard:

```java
import io.getstream.models.CheckRequest;
import io.getstream.models.CheckResponse;
import io.getstream.models.ModerationPayload;

CheckResponse response =
    client
        .moderation()
        .check(
            CheckRequest.builder()
                .entityType("forum:post") // your own content type
                .entityID("post-123")
                .entityCreatorID("user-42")
                .configKey("custom:my-policy")
                .moderationPayload(
                    ModerationPayload.builder().texts(List.of("I will hurt you, you idiot")).build())
                .build())
        .execute()
        .getData();

// "keep", "flag" (needs review) or "remove"
if (!"keep".equals(response.getRecommendedAction())) {
  // hide or hold the post; it is also in the review queue on the dashboard
}
```

See the [Moderation getting started guide](https://getstream.io/moderation/docs/java/) and the [Check API docs](https://getstream.io/moderation/docs/java/content-moderation/check/).

### Logging

The SDK emits structured log events through [SLF4J](https://www.slf4j.org/) (dependency `org.slf4j:slf4j-api`). Inject your own SLF4J `Logger` via `StreamClientOptions.setLogger(...)`. When no logger is injected the SDK logs to a no-op logger, so nothing is emitted unless you opt in. The SDK never changes the logger's level; that stays entirely under your control through your SLF4J binding.

```java
org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger("io.getstream");
var options = new StreamClientOptions().setLogger(logger);
var client = new StreamSDKClient("apiKey", "apiSecret", options);
```

Four events are emitted:

| Event | Level | When |
| ----- | ----- | ---- |
| `client.initialized` | INFO | once, at client construction (SDK name/version and the effective client config) |
| `http.request.sent` | DEBUG | before each request (method, path, query) |
| `http.response.received` | DEBUG | after any response, including 4xx/5xx (status code, body size, duration) |
| `http.request.failed` | ERROR / DEBUG | ERROR on a final transport failure (no HTTP response received; error type, message, duration). DEBUG once per attempt that gets retried (see [Retry](#retry)); a retried rate-limit (429) DEBUG log omits the error type field, since it isn't a transport error. |

Redaction is mandatory and cannot be disabled: query values for `api_key`, `api_secret` and `token` are replaced with `<redacted>`, and the top-level JSON body keys `api_secret`, `token` and `password` are redacted. The events never log request/response headers.

Request and response bodies are **not** logged by default. Call `StreamClientOptions.setLogBodies(true)` to opt in (secret body keys are still redacted); doing so emits a one-time warning at construction. Do not enable body logging in production unless you accept the risk of logging sensitive payloads.

> **Deprecated:** the older `HttpLoggingInterceptor` is deprecated in favour of these SLF4J events. It is kept for backward compatibility and now redacts secret headers and secret body keys in its own output.

### Retry

Auto-retry is **opt-in** and disabled by default: the client makes exactly one attempt and surfaces errors unchanged. Enable it via `StreamClientOptions.setRetry(...)`:

```java
var options =
    new StreamClientOptions()
        .setRetry(
            new RetryConfig()
                .setEnabled(true)
                .setMaxAttempts(3) // default: 3
                .setMaxBackoff(Duration.ofSeconds(30))); // default: 30s
var client = new StreamSDKClient("apiKey", "apiSecret", options);
```

Only idempotent `GET`/`HEAD` requests are retried, and only for HTTP 429 (rate limited, unless the server marked it unrecoverable) or a transport-level failure (connection reset, timeout, DNS failure, TLS handshake failure). Writes (`POST`/`PUT`/`PATCH`/`DELETE`) and any other 4xx/5xx response are never retried. The delay before each retry honors the `Retry-After` header when present (clamped to `MaxBackoff`); otherwise it uses full-jitter exponential backoff. When attempts are exhausted, the last attempt's error is surfaced.

## Development

To run tests, create the `local.properties` file using the `local.properties.example` and adjust it to have valid API credentials:

```sh
cp local.properties.example local.properties
```

Then run the tests:

```sh
 ./gradlew test
```

Format the code:

```sh
./gradlew spotlessApply
```

### Generate code from spec

To regenerate the Java source from OpenAPI, just run the `./generate.sh` script from this repo.

> [!NOTE]
> Code generation currently relies on tooling that is not publicly available, only Stream devs can regenerate SDK source code from the OpenAPI spec.

## Contributing

Contributions are welcome! Please read the [contributing guidelines](CONTRIBUTING.md) to get started.
