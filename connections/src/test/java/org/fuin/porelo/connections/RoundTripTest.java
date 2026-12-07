package org.fuin.porelo.connections;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class RoundTripTest {

    private static final String WITH_UNKNOWN =
            """
            {"version": 1, "theme": "dark", "size": 1e0, "connections": [
              {"name": "laptop", "kind": "socket", "socket": "/run/a.sock",
               "color": "red", "nested": {"a": [1, 2.5, true, null], "b": {}}, "distribution": "x"},
              {"name": "later", "kind": "teleport", "cluster": "x", "port": 7}
            ]}
            """;

    @Test
    void readWriteReadGivesTheSameListWithItsUnknownFields() {
        final ConnectionList first = ConnectionList.read(WITH_UNKNOWN);

        final ConnectionList second = ConnectionList.read(first.write());

        assertThat(second).as("the list after a round trip").isEqualTo(first);
        assertThat(second.unknown())
                .as("the list's own unknown field survives")
                .containsEntry("theme", "dark");
        assertThat(second.unknown().keySet())
                .as("the list's own unknown fields keep their order")
                .containsExactly("theme", "size");
        assertThat(second.connections().get(0).unknown().keySet())
                .as("an unknown field and one of another kind survive on the entry, in their order")
                .containsExactly("color", "nested", "distribution");
        assertThat(second.connections().get(1).unknown().keySet())
                .as("the unknown fields of an unknown kind keep their order")
                .containsExactly("cluster", "port");
    }

    @Test
    void writtenTextHasTwoSpaceIndentAndAFinalNewline() {
        final String text =
                ConnectionList.of(List.of(Connection.socket("a", "/run/a.sock"))).write();

        assertThat(text).as("the text").startsWith("{\n  \"version\": 1,\n  \"connections\": [");
        assertThat(text).as("the text").endsWith("}\n");
    }

    @Test
    void aListBuiltInCodeReadsBackEqual() {
        final ConnectionList built =
                ConnectionList.of(
                        List.of(
                                Connection.socket("laptop", "/run/a.sock"),
                                Connection.host("build box", "box", "/run/b.sock"),
                                Connection.wsl("Ubuntu", "Ubuntu-24.04")));

        assertThat(ConnectionList.read(built.write()))
                .as("the list read from what was written")
                .isEqualTo(built);
    }

    @Test
    void anEmptyListReadsBackEmpty() {
        assertThat(ConnectionList.read(ConnectionList.empty().write()))
                .as("the empty list after a round trip")
                .isEqualTo(ConnectionList.empty());
    }
}
