# Templates: a multi-module hexagon

Every block below is a whole file of `examples/multi-module`, compiled and tested in CI.
Each heading is the file's path, relative to `examples/multi-module`.
The blocks are listed in the order of the table of contents.

- `pom.xml`
- `lombok.config`
- `greetings-domain/pom.xml`
- `greetings-domain/src/main/java/com/example/greetings/domain/CreateGreetingCommand.java`
- `greetings-domain/src/main/java/com/example/greetings/domain/Greeting.java`
- `greetings-domain/src/main/java/com/example/greetings/domain/GreetingCounter.java`
- `greetings-domain/src/main/java/com/example/greetings/domain/GreetingRepository.java`
- `greetings-domain/src/main/java/com/example/greetings/domain/GreetingType.java`
- `greetings-domain/src/main/java/com/example/greetings/domain/MessageCreator.java`
- `greetings-domain/src/main/java/com/example/greetings/domain/UpdateGreetingCommand.java`
- `greetings-domain/src/main/java/com/example/greetings/domain/event/EventEmitter.java`
- `greetings-domain/src/main/java/com/example/greetings/domain/event/EventOutbox.java`
- `greetings-domain/src/main/java/com/example/greetings/domain/event/GreetingCreated.java`
- `greetings-domain/src/main/java/com/example/greetings/domain/event/GreetingsEvent.java`
- `greetings-domain/src/main/java/com/example/greetings/domain/event/OutboxMessage.java`
- `greetings-domain/src/main/java/com/example/greetings/domain/event/ProcessedEvents.java`
- `greetings-domain/src/main/java/com/example/greetings/domain/exception/GreetingMissingNameException.java`
- `greetings-domain/src/main/java/com/example/greetings/domain/exception/GreetingUnmodifiableTypeException.java`
- `greetings-domain/src/main/java/com/example/greetings/domain/exception/GreetingWrongTypeException.java`
- `greetings-domain/src/main/java/com/example/greetings/domain/package-info.java`
- `greetings-domain/src/test/java/com/example/greetings/domain/GreetingTest.java`
- `greetings-application/pom.xml`
- `greetings-application/src/main/java/com/example/greetings/application/GreetingApplicationService.java`
- `greetings-application/src/main/java/com/example/greetings/application/GreetingCountApplicationService.java`
- `greetings-application/src/main/java/com/example/greetings/application/exception/GreetingNotFoundException.java`
- `greetings-persistence/pom.xml`
- `greetings-persistence/src/main/java/com/example/greetings/persist/GreetingCounterAdapter.java`
- `greetings-persistence/src/main/java/com/example/greetings/persist/GreetingJpaEntity.java`
- `greetings-persistence/src/main/java/com/example/greetings/persist/GreetingJpaRepository.java`
- `greetings-persistence/src/main/java/com/example/greetings/persist/GreetingRepositoryJPAAdapter.java`
- `greetings-persistence/src/main/java/com/example/greetings/persist/GreetingTypeJpaEntity.java`
- `greetings-persistence/src/main/java/com/example/greetings/persist/GreetingTypeJpaRepository.java`
- `greetings-persistence/src/main/java/com/example/greetings/persist/OutboxAdapter.java`
- `greetings-persistence/src/main/java/com/example/greetings/persist/ProcessedEventsAdapter.java`
- `greetings-producer/pom.xml`
- `greetings-producer/src/main/java/com/example/greetings/message/producer/GreetingsMessage.java`
- `greetings-producer/src/main/java/com/example/greetings/message/producer/GreetingsProducerConfiguration.java`
- `greetings-producer/src/main/java/com/example/greetings/message/producer/GreetingsProducerProperties.java`
- `greetings-producer/src/main/java/com/example/greetings/message/producer/OutboxRelay.java`
- `greetings-producer/src/test/java/com/example/greetings/message/producer/OutboxRelayTest.java`
- `greetings-consumer/pom.xml`
- `greetings-consumer/src/main/java/com/example/greetings/message/consumer/GreetingCreatedPayload.java`
- `greetings-consumer/src/main/java/com/example/greetings/message/consumer/GreetingsConsumerConfiguration.java`
- `greetings-consumer/src/main/java/com/example/greetings/message/consumer/GreetingsMessage.java`
- `greetings-consumer/src/main/java/com/example/greetings/message/consumer/GreetingsMessageProcessor.java`
- `greetings-consumer/src/main/java/com/example/greetings/message/consumer/UnreadableMessageException.java`
- `greetings-consumer/src/main/resources/config/consumer.properties`
- `greetings-rest/pom.xml`
- `greetings-rest/src/main/java/com/example/greetings/rest/GreetingJson.java`
- `greetings-rest/src/main/java/com/example/greetings/rest/GreetingMapper.java`
- `greetings-rest/src/main/java/com/example/greetings/rest/GreetingMessage.java`
- `greetings-rest/src/main/java/com/example/greetings/rest/GreetingsController.java`
- `greetings-rest/src/main/java/com/example/greetings/rest/IdentifiedGreetingMessage.java`
- `greetings-rest/src/main/java/com/example/greetings/rest/UpdateGreetingCommandDTO.java`
- `greetings-bootstrap/pom.xml`
- `greetings-bootstrap/src/main/java/com/example/greetings/GreetingsApplication.java`
- `greetings-bootstrap/src/main/java/com/example/greetings/config/KafkaConfiguration.java`
- `greetings-bootstrap/src/main/resources/application.yaml`
- `greetings-bootstrap/src/main/resources/db/migration/V01_00__TableCreation.sql`
- `greetings-bootstrap/src/test/java/com/example/greetings/GreetingEventsIT.java`
- `greetings-bootstrap/src/test/java/com/example/greetings/GreetingsIT.java`
- `greetings-bootstrap/src/test/java/com/example/greetings/IntegrationTest.java`
- `greetings-bootstrap/src/test/java/com/example/greetings/PostgresTestConfiguration.java`

## `pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>

  <parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>4.2.1</version>
    <relativePath/>
  </parent>

  <groupId>com.example.greetings</groupId>
  <artifactId>greetings-parent</artifactId>
  <version>0.0.1-SNAPSHOT</version>
  <packaging>pom</packaging>
  <description>Example: hexagonal architecture with one Maven module per layer and per adapter</description>

  <modules>
    <module>greetings-domain</module>
    <module>greetings-application</module>
    <module>greetings-rest</module>
    <module>greetings-persistence</module>
    <module>greetings-producer</module>
    <module>greetings-consumer</module>
    <module>greetings-bootstrap</module>
  </modules>

  <properties>
    <java.version>25</java.version>
  </properties>

  <dependencies>
    <dependency>
      <groupId>org.projectlombok</groupId>
      <artifactId>lombok</artifactId>
      <scope>provided</scope>
    </dependency>
    <dependency>
      <groupId>org.jspecify</groupId>
      <artifactId>jspecify</artifactId>
    </dependency>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-test</artifactId>
      <scope>test</scope>
    </dependency>
  </dependencies>

  <build>
    <plugins>
      <plugin>
        <groupId>org.apache.maven.plugins</groupId>
        <artifactId>maven-enforcer-plugin</artifactId>
        <executions>
          <execution>
            <id>enforce-toolchain</id>
            <goals>
              <goal>enforce</goal>
            </goals>
            <configuration>
              <rules>
                <requireMavenVersion>
                  <version>[3.10.0,)</version>
                </requireMavenVersion>
                <requireJavaVersion>
                  <version>[25,)</version>
                </requireJavaVersion>
              </rules>
            </configuration>
          </execution>
        </executions>
      </plugin>
      <plugin>
        <groupId>org.apache.maven.plugins</groupId>
        <artifactId>maven-compiler-plugin</artifactId>
        <configuration>
          <annotationProcessorPaths>
            <path>
              <groupId>org.projectlombok</groupId>
              <artifactId>lombok</artifactId>
              <version>${lombok.version}</version>
            </path>
          </annotationProcessorPaths>
        </configuration>
      </plugin>
      <plugin>
        <groupId>org.apache.maven.plugins</groupId>
        <artifactId>maven-surefire-plugin</artifactId>
        <configuration>
          <argLine>-XX:+EnableDynamicAgentLoading</argLine>
        </configuration>
      </plugin>
      <plugin>
        <!-- Use case tests are named *IT: they need PostgreSQL and Kafka and run in the integration-test phase. -->
        <groupId>org.apache.maven.plugins</groupId>
        <artifactId>maven-failsafe-plugin</artifactId>
        <configuration>
          <argLine>-XX:+EnableDynamicAgentLoading</argLine>
        </configuration>
        <executions>
          <execution>
            <goals>
              <goal>integration-test</goal>
              <goal>verify</goal>
            </goals>
          </execution>
        </executions>
      </plugin>
    </plugins>
  </build>
</project>
```

## `lombok.config`

```properties
# Lombok is allowed, but these three annotations are banned: compilation fails when they are used.
# Use records, explicit constructors and factory methods instead.
config.stopBubbling = true
lombok.builder.flagUsage = error
lombok.data.flagUsage = error
lombok.value.flagUsage = error
```

## `greetings-domain/pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>

  <parent>
    <groupId>com.example.greetings</groupId>
    <artifactId>greetings-parent</artifactId>
    <version>0.0.1-SNAPSHOT</version>
  </parent>

  <artifactId>greetings-domain</artifactId>
</project>
```

## `greetings-domain/src/main/java/com/example/greetings/domain/CreateGreetingCommand.java`

```java
package com.example.greetings.domain;

import java.util.Objects;

public record CreateGreetingCommand(String type, String name) {
    public CreateGreetingCommand {
        Objects.requireNonNull(type, "Type should not be null");
        Objects.requireNonNull(name, "Name should not be null");
    }
}
```

## `greetings-domain/src/main/java/com/example/greetings/domain/Greeting.java`

```java
package com.example.greetings.domain;

import com.example.greetings.domain.exception.GreetingMissingNameException;
import com.example.greetings.domain.exception.GreetingUnmodifiableTypeException;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.UUID;

@Getter
public class Greeting {

    private final UUID identifier;
    private final String name;
    private GreetingType type;

    private Greeting(UUID identifier, String name, GreetingType type) {
        this.identifier = identifier;
        this.name = name;
        this.type = type;
    }

    public static TypedBuilder of(String type) {
        return new Builder(type);
    }

    public String getMessage() {
        return type.createMessage(name);
    }

    public void updateTypeFor(String type) {
        var newType = GreetingType.of(type);
        if (!this.type.canBeChangedFor(newType)) {
            throw new GreetingUnmodifiableTypeException(this.type.name(), newType.name());
        }
        this.type = newType;
    }

    public interface TypedBuilder {

        Builder to(String name);
    }

    public static class Builder implements TypedBuilder {

        private final GreetingType type;
        private @Nullable String name;
        private @Nullable UUID identifier;

        private Builder(String type) {
            this.type = GreetingType.of(type);
        }

        @Override
        public Builder to(String name) {
            if (name.isBlank()) {
                throw new GreetingMissingNameException();
            }
            this.name = name;
            return this;
        }

        public Builder withIdentifier(UUID identifier) {
            this.identifier = identifier;
            return this;
        }

        public Greeting build() {
            return new Greeting(identifier == null ? UUID.randomUUID() : identifier, Objects.requireNonNull(name), type);
        }
    }
}
```

## `greetings-domain/src/main/java/com/example/greetings/domain/GreetingCounter.java`

```java
package com.example.greetings.domain;

public interface GreetingCounter {

    void increment(GreetingType type);
}
```

## `greetings-domain/src/main/java/com/example/greetings/domain/GreetingRepository.java`

```java
package com.example.greetings.domain;

import java.util.Optional;
import java.util.UUID;

public interface GreetingRepository {

    Greeting put(Greeting greeting);

    Optional<Greeting> find(UUID identifier);
}
```

## `greetings-domain/src/main/java/com/example/greetings/domain/GreetingType.java`

```java
package com.example.greetings.domain;

import com.example.greetings.domain.exception.GreetingWrongTypeException;
import lombok.RequiredArgsConstructor;

import java.util.Locale;

@RequiredArgsConstructor
public enum GreetingType {
    BIRTHDAY(name -> "Happy Birthday %s !".formatted(name)),
    ANNIVERSARY(name -> "Joyful Anniversary %s !".formatted(name)),
    CHRISTMAS(name -> "Merry Christmas %s !".formatted(name));

    private final MessageCreator messageCreator;

    public static GreetingType of(String name) {
        try {
            return valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new GreetingWrongTypeException(name, e);
        }
    }

    public String createMessage(String name) {
        return messageCreator.createMessage(name);
    }

    public boolean canBeChangedFor(GreetingType newOne) {
        return this != CHRISTMAS && newOne != CHRISTMAS;
    }
}
```

## `greetings-domain/src/main/java/com/example/greetings/domain/MessageCreator.java`

```java
package com.example.greetings.domain;

@FunctionalInterface
public interface MessageCreator {

    String createMessage(String name);
}
```

## `greetings-domain/src/main/java/com/example/greetings/domain/UpdateGreetingCommand.java`

```java
package com.example.greetings.domain;

import java.util.Objects;
import java.util.UUID;

public record UpdateGreetingCommand(UUID identifier, String newType) {
    public UpdateGreetingCommand {
        Objects.requireNonNull(identifier, "Identifier should not be null");
        Objects.requireNonNull(newType, "New type should not be null");
    }
}
```

## `greetings-domain/src/main/java/com/example/greetings/domain/event/EventEmitter.java`

```java
package com.example.greetings.domain.event;

/** Called inside the transaction of the use case: the event must be stored with it, not sent. */
public interface EventEmitter {

    void emit(GreetingsEvent event);
}
```

## `greetings-domain/src/main/java/com/example/greetings/domain/event/EventOutbox.java`

```java
package com.example.greetings.domain.event;

import java.util.List;
import java.util.UUID;

/** The stored events that still have to reach the broker. */
public interface EventOutbox {

    List<OutboxMessage> pending(int max);

    void markSent(UUID eventId);
}
```

## `greetings-domain/src/main/java/com/example/greetings/domain/event/GreetingCreated.java`

```java
package com.example.greetings.domain.event;

import com.example.greetings.domain.Greeting;

import java.time.Instant;
import java.util.UUID;

public record GreetingCreated(UUID eventId, UUID aggregateId, String greetingType, Instant raisedAt)
        implements GreetingsEvent {

    public static GreetingCreated of(Greeting greeting) {
        return new GreetingCreated(UUID.randomUUID(), greeting.getIdentifier(), greeting.getType().name(), Instant.now());
    }
}
```

## `greetings-domain/src/main/java/com/example/greetings/domain/event/GreetingsEvent.java`

```java
package com.example.greetings.domain.event;

import java.util.UUID;

public sealed interface GreetingsEvent permits GreetingCreated {

    UUID eventId();

    UUID aggregateId();
}
```

## `greetings-domain/src/main/java/com/example/greetings/domain/event/OutboxMessage.java`

```java
package com.example.greetings.domain.event;

import java.net.URI;
import java.util.UUID;

public record OutboxMessage(UUID eventId, UUID aggregateId, URI type, String payload) {
}
```

## `greetings-domain/src/main/java/com/example/greetings/domain/event/ProcessedEvents.java`

```java
package com.example.greetings.domain.event;

import java.util.UUID;

public interface ProcessedEvents {

    /** Registers the event in the current transaction; false when it was already there. */
    boolean register(UUID eventId);
}
```

## `greetings-domain/src/main/java/com/example/greetings/domain/exception/GreetingMissingNameException.java`

```java
package com.example.greetings.domain.exception;

public class GreetingMissingNameException extends RuntimeException {

    public GreetingMissingNameException() {
        super("A greeting needs a name");
    }
}
```

## `greetings-domain/src/main/java/com/example/greetings/domain/exception/GreetingUnmodifiableTypeException.java`

```java
package com.example.greetings.domain.exception;

public class GreetingUnmodifiableTypeException extends RuntimeException {

    public GreetingUnmodifiableTypeException(String from, String to) {
        super("A %s greeting cannot become a %s one".formatted(from, to));
    }
}
```

## `greetings-domain/src/main/java/com/example/greetings/domain/exception/GreetingWrongTypeException.java`

```java
package com.example.greetings.domain.exception;

public class GreetingWrongTypeException extends RuntimeException {

    public GreetingWrongTypeException(String type, Throwable cause) {
        super("Unknown greeting type %s".formatted(type), cause);
    }
}
```

## `greetings-domain/src/main/java/com/example/greetings/domain/package-info.java`

```java
@NullMarked
package com.example.greetings.domain;

import org.jspecify.annotations.NullMarked;
```

## `greetings-domain/src/test/java/com/example/greetings/domain/GreetingTest.java`

```java
package com.example.greetings.domain;

import com.example.greetings.domain.exception.GreetingUnmodifiableTypeException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GreetingTest {

    @Test
    void should_change_the_message_when_the_type_changes() {
        var greeting = Greeting.of("birthday").to("Ada").build();

        greeting.updateTypeFor("anniversary");

        assertThat(greeting.getMessage()).isEqualTo("Joyful Anniversary Ada !");
    }

    @Test
    void should_refuse_the_change_when_the_greeting_is_for_christmas() {
        var greeting = Greeting.of("christmas").to("Ada").build();

        assertThatThrownBy(() -> greeting.updateTypeFor("birthday"))
                .isInstanceOf(GreetingUnmodifiableTypeException.class);
    }
}
```

## `greetings-application/pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>

  <parent>
    <groupId>com.example.greetings</groupId>
    <artifactId>greetings-parent</artifactId>
    <version>0.0.1-SNAPSHOT</version>
  </parent>

  <artifactId>greetings-application</artifactId>

  <dependencies>
    <dependency>
      <groupId>com.example.greetings</groupId>
      <artifactId>greetings-domain</artifactId>
      <version>${project.version}</version>
    </dependency>

    <dependency>
      <groupId>org.springframework</groupId>
      <artifactId>spring-context</artifactId>
    </dependency>

    <dependency>
      <groupId>org.springframework</groupId>
      <artifactId>spring-tx</artifactId>
    </dependency>
  </dependencies>
</project>
```

## `greetings-application/src/main/java/com/example/greetings/application/GreetingApplicationService.java`

```java
package com.example.greetings.application;

import com.example.greetings.application.exception.GreetingNotFoundException;
import com.example.greetings.domain.CreateGreetingCommand;
import com.example.greetings.domain.Greeting;
import com.example.greetings.domain.GreetingRepository;
import com.example.greetings.domain.UpdateGreetingCommand;
import com.example.greetings.domain.event.EventEmitter;
import com.example.greetings.domain.event.GreetingCreated;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GreetingApplicationService {
    private final GreetingRepository repository;
    private final EventEmitter emitter;

    @Transactional
    public Greeting createGreeting(CreateGreetingCommand command) {
        var greeting = repository.put(Greeting.of(command.type()).to(command.name()).build());
        emitter.emit(GreetingCreated.of(greeting));
        return greeting;
    }

    @Transactional
    public Greeting changeType(UpdateGreetingCommand command) {
        Greeting greeting = read(command.identifier());
        greeting.updateTypeFor(command.newType());
        return repository.put(greeting);
    }

    @Transactional(readOnly = true)
    public Greeting read(UUID identifier) {
        return repository.find(identifier)
                .orElseThrow(() -> new GreetingNotFoundException(identifier));
    }
}
```

## `greetings-application/src/main/java/com/example/greetings/application/GreetingCountApplicationService.java`

```java
package com.example.greetings.application;

import com.example.greetings.domain.GreetingCounter;
import com.example.greetings.domain.GreetingType;
import com.example.greetings.domain.event.ProcessedEvents;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GreetingCountApplicationService {
    private final ProcessedEvents processedEvents;
    private final GreetingCounter counter;

    /** Events are delivered at least once: registering and counting commit together, so a redelivery changes nothing. */
    @Transactional
    public void recordCreation(UUID eventId, String greetingType) {
        if (processedEvents.register(eventId)) {
            counter.increment(GreetingType.of(greetingType));
        }
    }
}
```

## `greetings-application/src/main/java/com/example/greetings/application/exception/GreetingNotFoundException.java`

```java
package com.example.greetings.application.exception;

import java.util.UUID;

public class GreetingNotFoundException extends RuntimeException {

    public GreetingNotFoundException(UUID identifier) {
        super("Greeting with identifier %s not found".formatted(identifier));
    }
}
```

## `greetings-persistence/pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>

  <parent>
    <groupId>com.example.greetings</groupId>
    <artifactId>greetings-parent</artifactId>
    <version>0.0.1-SNAPSHOT</version>
  </parent>

  <artifactId>greetings-persistence</artifactId>

  <dependencies>
    <dependency>
      <groupId>com.example.greetings</groupId>
      <artifactId>greetings-domain</artifactId>
      <version>${project.version}</version>
    </dependency>

    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-data-jpa</artifactId>
    </dependency>

    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-jackson</artifactId>
    </dependency>
  </dependencies>
</project>
```

## `greetings-persistence/src/main/java/com/example/greetings/persist/GreetingCounterAdapter.java`

```java
package com.example.greetings.persist;

import com.example.greetings.domain.GreetingCounter;
import com.example.greetings.domain.GreetingType;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GreetingCounterAdapter implements GreetingCounter {

    private final JdbcClient jdbc;

    @Override
    public void increment(GreetingType type) {
        jdbc.sql("""
                        INSERT INTO T_GREETING_COUNTERS (S_TYPE, N_COUNT) VALUES (?, 1)
                        ON CONFLICT (S_TYPE) DO UPDATE SET N_COUNT = T_GREETING_COUNTERS.N_COUNT + 1""")
                .param(type.name())
                .update();
    }
}
```

## `greetings-persistence/src/main/java/com/example/greetings/persist/GreetingJpaEntity.java`

```java
package com.example.greetings.persist;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity(name = "T_GREETINGS")
public class GreetingJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "PK_T_GREETINGS")
    private long id;

    @Column(name = "S_IDENTIFIER", nullable = false, updatable = false)
    private String identifier;

    @Column(name = "S_NAME", nullable = false)
    private String name;

    @ManyToOne(optional = false)
    @JoinColumn(name = "FK_TYPE", nullable = false)
    private GreetingTypeJpaEntity type;

    @Column(name = "TS_CREATEDAT", nullable = false, updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;
}
```

## `greetings-persistence/src/main/java/com/example/greetings/persist/GreetingJpaRepository.java`

```java
package com.example.greetings.persist;

import org.springframework.data.repository.CrudRepository;

import java.util.Optional;

public interface GreetingJpaRepository extends CrudRepository<GreetingJpaEntity, Long> {
    Optional<GreetingJpaEntity> findByIdentifier(String identifier);
}
```

## `greetings-persistence/src/main/java/com/example/greetings/persist/GreetingRepositoryJPAAdapter.java`

```java
package com.example.greetings.persist;

import com.example.greetings.domain.Greeting;
import com.example.greetings.domain.GreetingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class GreetingRepositoryJPAAdapter implements GreetingRepository {

    private final GreetingJpaRepository repository;
    private final GreetingTypeJpaRepository typesRepository;

    @Override
    public Greeting put(Greeting greeting) {
        var type = typesRepository.findByName(greeting.getType().name())
                .orElseThrow(() -> new IllegalStateException("Type %s is not in T_TYPES".formatted(greeting.getType())));
        var entity = repository.findByIdentifier(greeting.getIdentifier().toString())
                .orElseGet(() -> {
                    var created = new GreetingJpaEntity();
                    created.setIdentifier(greeting.getIdentifier().toString());
                    created.setName(greeting.getName());
                    return created;
                });
        entity.setType(type);
        repository.save(entity);
        return greeting;
    }

    @Override
    public Optional<Greeting> find(UUID identifier) {
        return repository.findByIdentifier(identifier.toString()).map(entity ->
                Greeting.of(entity.getType().getName())
                        .to(entity.getName())
                        .withIdentifier(identifier)
                        .build());
    }
}
```

## `greetings-persistence/src/main/java/com/example/greetings/persist/GreetingTypeJpaEntity.java`

```java
package com.example.greetings.persist;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity(name = "T_TYPES")
public class GreetingTypeJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "PK_T_TYPES")
    private long id;

    @Column(name = "S_NAME", nullable = false)
    private String name;
}
```

## `greetings-persistence/src/main/java/com/example/greetings/persist/GreetingTypeJpaRepository.java`

```java
package com.example.greetings.persist;

import org.springframework.data.repository.CrudRepository;

import java.util.Optional;

public interface GreetingTypeJpaRepository extends CrudRepository<GreetingTypeJpaEntity, Long> {
    Optional<GreetingTypeJpaEntity> findByName(String name);
}
```

## `greetings-persistence/src/main/java/com/example/greetings/persist/OutboxAdapter.java`

```java
package com.example.greetings.persist;

import com.example.greetings.domain.event.EventEmitter;
import com.example.greetings.domain.event.EventOutbox;
import com.example.greetings.domain.event.GreetingCreated;
import com.example.greetings.domain.event.GreetingsEvent;
import com.example.greetings.domain.event.OutboxMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/** Transactional outbox: the event is a row written by the transaction of the use case, sent later by the producer. */
// shortcut: sent rows and processed event ids are never purged; add a scheduled delete before the tables grow large
@Component
@RequiredArgsConstructor
public class OutboxAdapter implements EventEmitter, EventOutbox {

    private final JdbcClient jdbc;
    private final JsonMapper jsonMapper;

    @Override
    public void emit(GreetingsEvent event) {
        // Exhaustive on the sealed interface: a new event does not compile until it has a type.
        var type = switch (event) {
            case GreetingCreated _ -> "https://example.com/greetings/events/greeting-created";
        };
        jdbc.sql("INSERT INTO T_OUTBOX (S_EVENT_ID, S_AGGREGATE_ID, S_TYPE, S_PAYLOAD) VALUES (?, ?, ?, ?)")
                .params(event.eventId(), event.aggregateId(), type, jsonMapper.writeValueAsString(event))
                .update();
    }

    @Override
    public List<OutboxMessage> pending(int max) {
        return jdbc.sql("""
                        SELECT S_EVENT_ID, S_AGGREGATE_ID, S_TYPE, S_PAYLOAD FROM T_OUTBOX
                        WHERE TS_SENTAT IS NULL ORDER BY PK_T_OUTBOX LIMIT ?""")
                .param(max)
                .query((rs, row) -> new OutboxMessage(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class),
                        URI.create(rs.getString(3)), rs.getString(4)))
                .list();
    }

    @Override
    public void markSent(UUID eventId) {
        jdbc.sql("UPDATE T_OUTBOX SET TS_SENTAT = now() WHERE S_EVENT_ID = ?").param(eventId).update();
    }
}
```

## `greetings-persistence/src/main/java/com/example/greetings/persist/ProcessedEventsAdapter.java`

```java
package com.example.greetings.persist;

import com.example.greetings.domain.event.ProcessedEvents;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ProcessedEventsAdapter implements ProcessedEvents {

    private final JdbcClient jdbc;

    @Override
    public boolean register(UUID eventId) {
        // Not JpaRepository.save(): with an assigned id it merges, and a duplicate would pass silently.
        return jdbc.sql("INSERT INTO T_PROCESSED_EVENTS (S_EVENT_ID) VALUES (?) ON CONFLICT DO NOTHING")
                .param(eventId)
                .update() == 1;
    }
}
```

## `greetings-producer/pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>

  <parent>
    <groupId>com.example.greetings</groupId>
    <artifactId>greetings-parent</artifactId>
    <version>0.0.1-SNAPSHOT</version>
  </parent>

  <artifactId>greetings-producer</artifactId>

  <dependencies>
    <dependency>
      <groupId>com.example.greetings</groupId>
      <artifactId>greetings-domain</artifactId>
      <version>${project.version}</version>
    </dependency>

    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-kafka</artifactId>
    </dependency>
  </dependencies>
</project>
```

## `greetings-producer/src/main/java/com/example/greetings/message/producer/GreetingsMessage.java`

```java
package com.example.greetings.message.producer;

import java.net.URI;

/** The envelope on the wire. The consumer keeps its own copy: adapters share no class. */
public record GreetingsMessage(URI type, String payload) {
}
```

## `greetings-producer/src/main/java/com/example/greetings/message/producer/GreetingsProducerConfiguration.java`

```java
package com.example.greetings.message.producer;

import com.example.greetings.domain.event.EventOutbox;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(GreetingsProducerProperties.class)
public class GreetingsProducerConfiguration {

    @Bean
    OutboxRelay outboxRelay(EventOutbox outbox, KafkaTemplate<Object, Object> template,
                            GreetingsProducerProperties properties) {
        return new OutboxRelay(outbox, template, properties);
    }
}
```

## `greetings-producer/src/main/java/com/example/greetings/message/producer/GreetingsProducerProperties.java`

```java
package com.example.greetings.message.producer;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "greetings.message.producer")
public record GreetingsProducerProperties(String topicName, Duration sendTimeout) {
}
```

## `greetings-producer/src/main/java/com/example/greetings/message/producer/OutboxRelay.java`

```java
package com.example.greetings.message.producer;

import com.example.greetings.domain.event.EventOutbox;
import com.example.greetings.domain.event.OutboxMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

import static java.util.concurrent.TimeUnit.MILLISECONDS;

/**
 * Sends the pending events, oldest first. An event is marked sent only once the broker acknowledged it, so it is
 * delivered at least once: consumers must be idempotent.
 */
@Slf4j
@RequiredArgsConstructor
public class OutboxRelay {

    private final EventOutbox outbox;
    private final KafkaTemplate<Object, Object> template;
    private final GreetingsProducerProperties properties;

    // shortcut: one instance only, several would send duplicates; lock the rows (FOR UPDATE SKIP LOCKED) to scale out
    @Scheduled(fixedDelayString = "${greetings.message.producer.relay-delay:1s}")
    public void relay() {
        for (OutboxMessage message : outbox.pending(100)) {
            try {
                template.send(properties.topicName(), message.aggregateId().toString(),
                                new GreetingsMessage(message.type(), message.payload()))
                        .get(properties.sendTimeout().toMillis(), MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (ExecutionException | TimeoutException | RuntimeException e) {
                // Stop here: sending the next ones first would break the order.
                log.warn("Event {} not sent, retrying later", message.eventId(), e);
                return;
            }
            outbox.markSent(message.eventId());
        }
    }
}
```

## `greetings-producer/src/test/java/com/example/greetings/message/producer/OutboxRelayTest.java`

```java
package com.example.greetings.message.producer;

import com.example.greetings.domain.event.EventOutbox;
import com.example.greetings.domain.event.OutboxMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.times;

@ExtendWith(MockitoExtension.class)
class OutboxRelayTest {

    @Mock
    EventOutbox outbox;
    @Mock
    KafkaTemplate<Object, Object> template;

    @Test
    void should_keep_the_events_and_stop_when_the_broker_refuses_one() {
        var first = new OutboxMessage(UUID.randomUUID(), UUID.randomUUID(), URI.create("urn:test"), "{}");
        var second = new OutboxMessage(UUID.randomUUID(), UUID.randomUUID(), URI.create("urn:test"), "{}");
        given(outbox.pending(100)).willReturn(List.of(first, second));
        given(template.send(any(), any(), any()))
                .willReturn(CompletableFuture.failedFuture(new IllegalStateException("broker down")));
        var relay = new OutboxRelay(outbox, template,
                new GreetingsProducerProperties("greetings", Duration.ofSeconds(1)));

        relay.relay();

        then(template).should(times(1)).send(any(), any(), any());
        then(outbox).should(times(0)).markSent(any());
    }
}
```

## `greetings-consumer/pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>

  <parent>
    <groupId>com.example.greetings</groupId>
    <artifactId>greetings-parent</artifactId>
    <version>0.0.1-SNAPSHOT</version>
  </parent>

  <artifactId>greetings-consumer</artifactId>

  <dependencies>
    <dependency>
      <groupId>com.example.greetings</groupId>
      <artifactId>greetings-application</artifactId>
      <version>${project.version}</version>
    </dependency>

    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-kafka</artifactId>
    </dependency>

    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-jackson</artifactId>
    </dependency>
  </dependencies>
</project>
```

## `greetings-consumer/src/main/java/com/example/greetings/message/consumer/GreetingCreatedPayload.java`

```java
package com.example.greetings.message.consumer;

import java.util.Objects;
import java.util.UUID;

/** What this consumer reads from the event; the other fields are ignored. */
record GreetingCreatedPayload(UUID eventId, String greetingType) {
    GreetingCreatedPayload {
        Objects.requireNonNull(eventId);
        Objects.requireNonNull(greetingType);
    }
}
```

## `greetings-consumer/src/main/java/com/example/greetings/message/consumer/GreetingsConsumerConfiguration.java`

```java
package com.example.greetings.message.consumer;

import com.example.greetings.application.GreetingCountApplicationService;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;
import tools.jackson.databind.json.JsonMapper;

@Configuration(proxyBeanMethods = false)
@PropertySource("classpath:config/consumer.properties")
public class GreetingsConsumerConfiguration {

    @Bean
    GreetingsMessageProcessor greetingsMessageProcessor(GreetingCountApplicationService service, JsonMapper mapper) {
        return new GreetingsMessageProcessor(service, mapper);
    }

    /** Retries twice, then parks the record in the dead-letter topic and goes on. */
    @Bean
    CommonErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> template) {
        var recoverer = new DeadLetterPublishingRecoverer(template,
                (record, exception) -> new TopicPartition(record.topic() + ".DLT", -1));
        var handler = new DefaultErrorHandler(recoverer, new FixedBackOff(1_000, 2));
        handler.addNotRetryableExceptions(UnreadableMessageException.class);
        return handler;
    }
}
```

## `greetings-consumer/src/main/java/com/example/greetings/message/consumer/GreetingsMessage.java`

```java
package com.example.greetings.message.consumer;

import java.net.URI;
import java.util.Objects;

public record GreetingsMessage(URI type, String payload) {
    public GreetingsMessage {
        Objects.requireNonNull(type);
        Objects.requireNonNull(payload);
    }
}
```

## `greetings-consumer/src/main/java/com/example/greetings/message/consumer/GreetingsMessageProcessor.java`

```java
package com.example.greetings.message.consumer;

import com.example.greetings.application.GreetingCountApplicationService;
import com.example.greetings.domain.exception.GreetingWrongTypeException;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;

/** Returns only once the use case has committed: the offset is committed after that. */
@RequiredArgsConstructor
public class GreetingsMessageProcessor {

    private static final URI GREETING_CREATED = URI.create("https://example.com/greetings/events/greeting-created");

    private final GreetingCountApplicationService service;
    private final JsonMapper jsonMapper;

    @KafkaListener(topics = "${greetings.message.topic}")
    public void process(GreetingsMessage message) {
        if (!GREETING_CREATED.equals(message.type())) {
            return; // another event of the topic, not for this consumer
        }
        try {
            var payload = jsonMapper.readValue(message.payload(), GreetingCreatedPayload.class);
            service.recordCreation(payload.eventId(), payload.greetingType());
        } catch (JacksonException | GreetingWrongTypeException e) {
            throw new UnreadableMessageException("Unreadable greeting-created payload", e);
        }
    }
}
```

## `greetings-consumer/src/main/java/com/example/greetings/message/consumer/UnreadableMessageException.java`

```java
package com.example.greetings.message.consumer;

/** A message that will never be readable: it goes to the dead-letter topic without being retried. */
public class UnreadableMessageException extends RuntimeException {

    public UnreadableMessageException(String message, Throwable cause) {
        super(message, cause);
    }
}
```

## `greetings-consumer/src/main/resources/config/consumer.properties`

```properties
spring.kafka.consumer.group-id=greetings
spring.kafka.consumer.auto-offset-reset=earliest
# A record that cannot be deserialized reaches the error handler instead of looping in poll()
spring.kafka.consumer.value-deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer
spring.kafka.consumer.properties.spring.deserializer.value.delegate.class=org.springframework.kafka.support.serializer.JacksonJsonDeserializer
spring.kafka.consumer.properties.spring.json.use.type.headers=false
spring.kafka.consumer.properties.spring.json.value.default.type=com.example.greetings.message.consumer.GreetingsMessage
```

## `greetings-rest/pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>

  <parent>
    <groupId>com.example.greetings</groupId>
    <artifactId>greetings-parent</artifactId>
    <version>0.0.1-SNAPSHOT</version>
  </parent>

  <artifactId>greetings-rest</artifactId>

  <dependencies>
    <dependency>
      <groupId>com.example.greetings</groupId>
      <artifactId>greetings-application</artifactId>
      <version>${project.version}</version>
    </dependency>

    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-webmvc</artifactId>
    </dependency>
  </dependencies>
</project>
```

## `greetings-rest/src/main/java/com/example/greetings/rest/GreetingJson.java`

```java
package com.example.greetings.rest;

public record GreetingJson(String type, String name) {
}
```

## `greetings-rest/src/main/java/com/example/greetings/rest/GreetingMapper.java`

```java
package com.example.greetings.rest;

import com.example.greetings.domain.Greeting;
import org.springframework.stereotype.Component;

@Component
public class GreetingMapper {
    public GreetingMessage mapToMessage(Greeting greeting) {
        return new GreetingMessage(greeting.getMessage());
    }

    public GreetingJson mapToJson(Greeting greeting) {
        return new GreetingJson(greeting.getType().name(), greeting.getName());
    }

    public IdentifiedGreetingMessage mapToIdentifiedMessage(Greeting greeting) {
        return new IdentifiedGreetingMessage(greeting.getIdentifier().toString(), greeting.getMessage());
    }
}
```

## `greetings-rest/src/main/java/com/example/greetings/rest/GreetingMessage.java`

```java
package com.example.greetings.rest;

public record GreetingMessage(String message) {
}
```

## `greetings-rest/src/main/java/com/example/greetings/rest/GreetingsController.java`

```java
package com.example.greetings.rest;

import com.example.greetings.application.GreetingApplicationService;
import com.example.greetings.application.exception.GreetingNotFoundException;
import com.example.greetings.domain.CreateGreetingCommand;
import com.example.greetings.domain.UpdateGreetingCommand;
import com.example.greetings.domain.exception.GreetingMissingNameException;
import com.example.greetings.domain.exception.GreetingUnmodifiableTypeException;
import com.example.greetings.domain.exception.GreetingWrongTypeException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(path = "/rest/api/v1/greetings")
@RequiredArgsConstructor
public class GreetingsController {

    private final GreetingApplicationService applicationService;
    private final GreetingMapper mapper;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IdentifiedGreetingMessage createGreeting(@RequestBody CreateGreetingCommand command) {
        return mapper.mapToIdentifiedMessage(applicationService.createGreeting(command));
    }

    @PutMapping("/{identifier}")
    public GreetingMessage updateGreeting(@PathVariable UUID identifier,
                                          @RequestBody UpdateGreetingCommandDTO command) {
        return mapper.mapToMessage(
                applicationService.changeType(new UpdateGreetingCommand(identifier, command.newType())));
    }

    @GetMapping("/{identifier}")
    public GreetingJson readGreeting(@PathVariable UUID identifier) {
        return mapper.mapToJson(applicationService.read(identifier));
    }

    // Specific exceptions only: catching IllegalArgumentException or RuntimeException would turn bugs into 4xx.
    @ExceptionHandler(GreetingNotFoundException.class)
    ProblemDetail notFound(GreetingNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler({GreetingWrongTypeException.class, GreetingMissingNameException.class})
    ProblemDetail invalid(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(GreetingUnmodifiableTypeException.class)
    ProblemDetail conflict(GreetingUnmodifiableTypeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }
}
```

## `greetings-rest/src/main/java/com/example/greetings/rest/IdentifiedGreetingMessage.java`

```java
package com.example.greetings.rest;

public record IdentifiedGreetingMessage(String id, String message) {
}
```

## `greetings-rest/src/main/java/com/example/greetings/rest/UpdateGreetingCommandDTO.java`

```java
package com.example.greetings.rest;

import java.util.Objects;

/** Validates itself, so that a missing field fails the deserialization and answers 400. */
public record UpdateGreetingCommandDTO(String newType) {
    public UpdateGreetingCommandDTO {
        Objects.requireNonNull(newType, "newType should not be null");
    }
}
```

## `greetings-bootstrap/pom.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>

  <parent>
    <groupId>com.example.greetings</groupId>
    <artifactId>greetings-parent</artifactId>
    <version>0.0.1-SNAPSHOT</version>
  </parent>

  <artifactId>greetings-bootstrap</artifactId>

  <dependencies>
    <dependency>
      <groupId>com.example.greetings</groupId>
      <artifactId>greetings-application</artifactId>
      <version>${project.version}</version>
    </dependency>

    <dependency>
      <groupId>com.example.greetings</groupId>
      <artifactId>greetings-rest</artifactId>
      <version>${project.version}</version>
    </dependency>

    <dependency>
      <groupId>com.example.greetings</groupId>
      <artifactId>greetings-persistence</artifactId>
      <version>${project.version}</version>
    </dependency>

    <dependency>
      <groupId>com.example.greetings</groupId>
      <artifactId>greetings-producer</artifactId>
      <version>${project.version}</version>
    </dependency>

    <dependency>
      <groupId>com.example.greetings</groupId>
      <artifactId>greetings-consumer</artifactId>
      <version>${project.version}</version>
    </dependency>

    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-flyway</artifactId>
    </dependency>

    <dependency>
      <groupId>org.flywaydb</groupId>
      <artifactId>flyway-database-postgresql</artifactId>
    </dependency>

    <dependency>
      <groupId>org.postgresql</groupId>
      <artifactId>postgresql</artifactId>
      <scope>runtime</scope>
    </dependency>

    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-webmvc-test</artifactId>
      <scope>test</scope>
    </dependency>

    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-kafka-test</artifactId>
      <scope>test</scope>
    </dependency>

    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-testcontainers</artifactId>
      <scope>test</scope>
    </dependency>

    <dependency>
      <groupId>org.testcontainers</groupId>
      <artifactId>testcontainers-postgresql</artifactId>
      <scope>test</scope>
    </dependency>
  </dependencies>

  <build>
    <plugins>
      <plugin>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-maven-plugin</artifactId>
        <configuration>
          <!-- The repackaged jar gets a classifier so that failsafe tests the plain classes. -->
          <classifier>exec</classifier>
          <excludes>
            <exclude>
              <groupId>org.projectlombok</groupId>
              <artifactId>lombok</artifactId>
            </exclude>
          </excludes>
        </configuration>
      </plugin>
    </plugins>
  </build>
</project>
```

## `greetings-bootstrap/src/main/java/com/example/greetings/GreetingsApplication.java`

```java
package com.example.greetings;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class GreetingsApplication {

    public static void main(String[] args) {
        SpringApplication.run(GreetingsApplication.class, args);
    }
}
```

## `greetings-bootstrap/src/main/java/com/example/greetings/config/KafkaConfiguration.java`

```java
package com.example.greetings.config;

import com.example.greetings.message.producer.GreetingsProducerProperties;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.Serializer;
import org.springframework.boot.kafka.autoconfigure.DefaultKafkaProducerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;

import java.util.Map;

@Configuration(proxyBeanMethods = false)
public class KafkaConfiguration {

    @Bean
    NewTopic greetingsTopic(GreetingsProducerProperties properties) {
        return new NewTopic(properties.topicName(), 1, (short) 1);
    }

    @Bean
    NewTopic greetingsDeadLetterTopic(GreetingsProducerProperties properties) {
        return new NewTopic(properties.topicName() + ".DLT", 1, (short) 1);
    }

    /**
     * One producer for both directions: the relay sends envelopes, the dead-letter recoverer sends either the
     * consumer's envelope or, when it could not be deserialized, the raw bytes.
     */
    @Bean
    @SuppressWarnings("unchecked")
    DefaultKafkaProducerFactoryCustomizer producerFactoryCustomizer() {
        return factory -> {
            var json = new JacksonJsonSerializer<>().noTypeInfo();
            Map<Class<?>, Serializer<?>> serializers = Map.of(
                    byte[].class, new ByteArraySerializer(),
                    com.example.greetings.message.producer.GreetingsMessage.class, json,
                    com.example.greetings.message.consumer.GreetingsMessage.class, json);
            ((DefaultKafkaProducerFactory<Object, Object>) factory)
                    .setValueSerializer(new DelegatingByTypeSerializer(serializers));
        };
    }
}
```

## `greetings-bootstrap/src/main/resources/application.yaml`

```yaml
server:
  shutdown: graceful

spring:
  application:
    name: greetings
  threads:
    virtual:
      enabled: true
  mvc:
    problemdetails:
      enabled: true
  lifecycle:
    timeout-per-shutdown-phase: 30s
  datasource:
    url: ${DB_URL:jdbc:postgresql://localhost:5432/greetings}
    username: ${DB_USER:greetings}
    password: ${DB_PASSWORD:greetings}
  jpa:
    open-in-view: false
    hibernate:
      ddl-auto: validate
  kafka:
    bootstrap-servers: ${KAFKA_SERVERS:localhost:9092}

greetings:
  message:
    topic: greetings
    producer:
      topic-name: ${greetings.message.topic}
      send-timeout: 10s
      relay-delay: 1s
```

## `greetings-bootstrap/src/main/resources/db/migration/V01_00__TableCreation.sql`

```sql
CREATE TABLE T_TYPES (
    PK_T_TYPES bigint GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    S_NAME     text NOT NULL UNIQUE
);

CREATE TABLE T_GREETINGS (
    PK_T_GREETINGS bigint GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    S_IDENTIFIER   text      NOT NULL UNIQUE,
    S_NAME         text      NOT NULL,
    FK_TYPE        bigint    NOT NULL REFERENCES T_TYPES,
    TS_CREATEDAT   timestamp NOT NULL
);

CREATE TABLE T_OUTBOX (
    PK_T_OUTBOX    bigint GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    S_EVENT_ID     uuid NOT NULL UNIQUE,
    S_AGGREGATE_ID uuid NOT NULL,
    S_TYPE         text NOT NULL,
    S_PAYLOAD      text NOT NULL,
    TS_SENTAT      timestamptz
);
CREATE INDEX I_OUTBOX_PENDING ON T_OUTBOX (PK_T_OUTBOX) WHERE TS_SENTAT IS NULL;

CREATE TABLE T_PROCESSED_EVENTS (
    S_EVENT_ID uuid PRIMARY KEY
);

CREATE TABLE T_GREETING_COUNTERS (
    S_TYPE  text   PRIMARY KEY,
    N_COUNT bigint NOT NULL
);

INSERT INTO T_TYPES (S_NAME) VALUES ('BIRTHDAY'), ('ANNIVERSARY'), ('CHRISTMAS');
```

## `greetings-bootstrap/src/test/java/com/example/greetings/GreetingEventsIT.java`

```java
package com.example.greetings;

import com.example.greetings.application.GreetingApplicationService;
import com.example.greetings.domain.CreateGreetingCommand;
import com.example.greetings.message.consumer.GreetingsMessage;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.transaction.support.TransactionTemplate;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@IntegrationTest
class GreetingEventsIT {

    private static final URI CREATED = URI.create("https://example.com/greetings/events/greeting-created");

    @Autowired
    GreetingApplicationService service;
    @Autowired
    TransactionTemplate transaction;
    @Autowired
    JdbcClient jdbc;
    @Autowired
    KafkaTemplate<Object, Object> kafka;
    @Autowired
    EmbeddedKafkaBroker broker;

    @BeforeEach
    void cleanTables() {
        jdbc.sql("TRUNCATE T_GREETINGS, T_OUTBOX, T_PROCESSED_EVENTS, T_GREETING_COUNTERS").update();
    }

    @Test
    void should_count_the_greeting_when_it_is_created() {
        service.createGreeting(new CreateGreetingCommand("birthday", "Ada"));

        await().untilAsserted(() -> assertThat(count("BIRTHDAY")).isEqualTo(1));
    }

    @Test
    void should_publish_nothing_when_the_use_case_rolls_back() {
        transaction.executeWithoutResult(status -> {
            service.createGreeting(new CreateGreetingCommand("birthday", "Ada"));
            status.setRollbackOnly();
        });

        assertThat(jdbc.sql("SELECT count(*) FROM T_OUTBOX").query(Long.class).single()).isZero();
    }

    @Test
    void should_count_once_when_the_same_event_is_delivered_twice() {
        var event = event(UUID.randomUUID());

        kafka.send("greetings", "key", event);
        kafka.send("greetings", "key", event);
        kafka.send("greetings", "key", event(UUID.randomUUID())); // proves the duplicate was consumed

        await().untilAsserted(() -> assertThat(count("BIRTHDAY")).isEqualTo(2));
    }

    @Test
    void should_park_the_record_in_the_dead_letter_topic_when_it_is_unreadable() {
        var props = KafkaTestUtils.consumerProps(broker, "dlt-" + UUID.randomUUID(), true);
        try (var consumer = new DefaultKafkaConsumerFactory<>(props, new StringDeserializer(),
                new ByteArrayDeserializer()).createConsumer()) {
            consumer.subscribe(List.of("greetings.DLT"));

            kafka.send("greetings", "key", "not json".getBytes(StandardCharsets.UTF_8));

            var parked = KafkaTestUtils.getSingleRecord(consumer, "greetings.DLT", Duration.ofSeconds(20));
            assertThat(parked.value()).asString(StandardCharsets.UTF_8).isEqualTo("not json");
        }
    }

    private static GreetingsMessage event(UUID eventId) {
        return new GreetingsMessage(CREATED, "{\"eventId\": \"%s\", \"greetingType\": \"BIRTHDAY\"}".formatted(eventId));
    }

    private long count(String type) {
        return jdbc.sql("SELECT coalesce(sum(N_COUNT), 0) FROM T_GREETING_COUNTERS WHERE S_TYPE = ?")
                .param(type).query(Long.class).single();
    }
}
```

## `greetings-bootstrap/src/test/java/com/example/greetings/GreetingsIT.java`

```java
package com.example.greetings;

import com.example.greetings.rest.IdentifiedGreetingMessage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.Objects;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@IntegrationTest
class GreetingsIT {

    private static final String PATH = "/rest/api/v1/greetings";

    @Autowired
    RestTestClient client;

    @Test
    void should_return_the_greeting_when_it_was_created() {
        var id = create("birthday", "Ada");

        client.get().uri(PATH + "/{id}", id).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Ada")
                .jsonPath("$.type").isEqualTo("BIRTHDAY");
    }

    @Test
    void should_answer_400_when_a_field_is_missing_or_a_type_is_unknown() {
        var id = create("birthday", "Ada");

        post("{\"type\": \"birthday\"}").expectStatus().isBadRequest();
        post("{\"type\": \"halloween\", \"name\": \"Ada\"}").expectStatus().isBadRequest();
        put(id, "{}").expectStatus().isBadRequest();
    }

    @Test
    void should_answer_404_when_the_greeting_does_not_exist() {
        client.get().uri(PATH + "/{id}", UUID.randomUUID()).exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.status").isEqualTo(404);
    }

    @Test
    void should_answer_409_when_a_christmas_greeting_changes_type() {
        var id = create("christmas", "Ada");

        put(id, "{\"newType\": \"birthday\"}").expectStatus().isEqualTo(409);
    }

    private String create(String type, String name) {
        var body = post("{\"type\": \"%s\", \"name\": \"%s\"}".formatted(type, name))
                .expectStatus().isCreated()
                .expectBody(IdentifiedGreetingMessage.class)
                .returnResult().getResponseBody();
        assertThat(body).isNotNull();
        return Objects.requireNonNull(body).id();
    }

    private RestTestClient.ResponseSpec post(String json) {
        return client.post().uri(PATH).contentType(MediaType.APPLICATION_JSON).body(json).exchange();
    }

    private RestTestClient.ResponseSpec put(String id, String json) {
        return client.put().uri(PATH + "/{id}", id).contentType(MediaType.APPLICATION_JSON).body(json).exchange();
    }
}
```

## `greetings-bootstrap/src/test/java/com/example/greetings/IntegrationTest.java`

```java
package com.example.greetings;

import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.test.context.EmbeddedKafka;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
                "greetings.message.producer.relay-delay=100ms"})
@AutoConfigureRestTestClient
@EmbeddedKafka
@Import(PostgresTestConfiguration.class)
public @interface IntegrationTest {
}
```

## `greetings-bootstrap/src/test/java/com/example/greetings/PostgresTestConfiguration.java`

```java
package com.example.greetings;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer("postgres:18-alpine");
    }
}
```
