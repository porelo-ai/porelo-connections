package org.fuin.porelo.connections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class ConnectionListTest {

    static Stream<Cases.Good> good() {
        return Cases.good().stream();
    }

    static Stream<Cases.Bad> bad() {
        return Cases.bad().stream();
    }

    @ParameterizedTest
    @MethodSource("good")
    void everyGoodCaseReadsToTheConnectionsItNames(final Cases.Good good) {
        final ConnectionList list = ConnectionList.read(good.text());

        final List<Cases.Read> read =
                list.connections().stream()
                        .map(c -> new Cases.Read(c.name(), c.kind().word()))
                        .toList();
        assertThat(read).as("name and kind of each connection, in order").isEqualTo(good.reads());
    }

    @ParameterizedTest
    @MethodSource("bad")
    void everyBadCaseIsRefusedWithItsWords(final Cases.Bad bad) {
        assertThatThrownBy(() -> ConnectionList.read(bad.text()))
                .as("the refusal of the case")
                .isInstanceOf(ConnectionListException.class)
                .hasMessage(bad.words());
    }

    @ParameterizedTest
    @MethodSource("bad")
    void noRefusalNamesAValueOrAFile(final Cases.Bad bad) {
        final Throwable refusal = catchThrowable(() -> ConnectionList.read(bad.text()));
        assertThat(refusal).as("the case is refused").isInstanceOf(ConnectionListException.class);
        for (final String value : valuesOf(bad.text())) {
            assertThat(refusal.getMessage())
                    .as("a refusal must not repeat what may be a secret or a path")
                    .doesNotContain(value);
        }
    }

    // Every text value the case holds that is no word of the format itself, which a refusal names.
    private static List<String> valuesOf(final String text) {
        final List<String> values = new ArrayList<>();
        final java.util.regex.Matcher strings =
                java.util.regex.Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"").matcher(text);
        while (strings.find()) {
            final String value = strings.group(1);
            if (value.length() >= 2 && !FORMAT_WORDS.contains(value)) {
                values.add(value);
            }
        }
        return values;
    }

    private static final java.util.Set<String> FORMAT_WORDS =
            java.util.Set.of(
                    "version",
                    "connections",
                    "name",
                    "kind",
                    "socket",
                    "host",
                    "remoteSocket",
                    "distribution",
                    "wsl");

    @Test
    void aVersionWrittenWithAFractionOfZeroIsVersionOne() {
        assertThat(ConnectionList.read("{\"version\": 1.0, \"connections\": []}"))
                .as("1.0 is the integer 1, as the schema reads it")
                .isEqualTo(ConnectionList.empty());
    }

    @Test
    void aNumberOutOfEveryRangeIsRefusedAsNoJsonAndNeverThrowsAnythingElse() {
        assertThatThrownBy(
                        () ->
                                ConnectionList.read(
                                        "{\"version\": 1, \"x\": 1e99999999999, \"connections\": []}"))
                .as("an exponent no number holds")
                .isInstanceOf(ConnectionListException.class)
                .hasMessage("the list is not JSON");
    }

    @Test
    void aKindThisVersionDoesNotKnowGivesBackItsWord() {
        final ConnectionKind kind = ConnectionKind.of("teleport");

        assertThat(kind.word()).as("the word is kept").isEqualTo("teleport");
        assertThat(kind.known()).as("it is not one of the three").isFalse();
        assertThat(ConnectionKind.of("wsl"))
                .as("a known word gives the known kind")
                .isSameAs(ConnectionKind.WSL);
    }

    @Test
    void aConnectionBuiltInCodeIsHeldToTheReadersRules() {
        assertThatThrownBy(() -> Connection.host("box", "../x", "/run/a.sock"))
                .as("a host that climbs out of the folder")
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Connection.socket("", "/run/a.sock"))
                .as("an empty name")
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(
                        () ->
                                new Connection(
                                        "box",
                                        ConnectionKind.WSL,
                                        null,
                                        null,
                                        null,
                                        null,
                                        Map.of()))
                .as("a WSL entry without its distribution")
                .isInstanceOf(IllegalArgumentException.class);
    }
}
