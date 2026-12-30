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
