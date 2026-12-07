package org.fuin.porelo.connections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class SchemaTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final JsonSchema SCHEMA = load();

    static Stream<Cases.Good> good() {
        return Cases.good().stream();
    }

    static Stream<Cases.Bad> bad() {
        return Cases.bad().stream();
    }

    private static JsonSchema load() {
        try (InputStream in = ConnectionList.class.getResourceAsStream(ConnectionList.SCHEMA)) {
            assertThat(in).as("the schema is a resource beside the classes").isNotNull();
            return JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012).getSchema(in);
        } catch (final IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @ParameterizedTest
    @MethodSource("good")
    void everyGoodCaseValidatesAgainstTheSchema(final Cases.Good good) throws IOException {
        final Set<ValidationMessage> errors = SCHEMA.validate(MAPPER.readTree(good.text()));

        assertThat(errors).as("the schema's complaints about a good case").isEmpty();
    }

    @ParameterizedTest
    @MethodSource("bad")
    void everyBadCaseIsRefusedByTheSchemaOrByTheReader(final Cases.Bad bad) {
        final JsonNode document;
        try {
            document = MAPPER.readTree(bad.text());
        } catch (final JsonProcessingException e) {
            return; // not JSON at all: refused before any schema applies
        }

        final Set<ValidationMessage> errors = SCHEMA.validate(document);

        assertThat(errors.isEmpty())
                .as("the schema accepts the case only where it cannot state the rule")
                .isEqualTo(bad.schemaAccepts());
        assertThatThrownBy(() -> ConnectionList.read(bad.text()))
                .as("the reader refuses what the schema cannot")
                .isInstanceOf(ConnectionListException.class);
    }
}
