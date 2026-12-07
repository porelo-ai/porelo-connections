package org.fuin.porelo.connections;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The published cases, loaded the way another program loads them. */
final class Cases {

    record Read(String name, String kind) {}

    record Good(String name, String text, List<Read> reads) {
        @Override
        public String toString() {
            return name;
        }
    }

    record Bad(String name, String text, String words, boolean schemaAccepts) {
        @Override
        public String toString() {
            return name;
        }
    }

    private Cases() {}

    static List<Good> good() {
        final List<Good> cases = new ArrayList<>();
        for (final Object item : array("good")) {
            final Map<?, ?> fields = (Map<?, ?>) item;
            final List<Read> reads = new ArrayList<>();
            for (final Object read : (List<?>) fields.get("reads")) {
                final Map<?, ?> entry = (Map<?, ?>) read;
                reads.add(new Read((String) entry.get("name"), (String) entry.get("kind")));
            }
            cases.add(new Good((String) fields.get("name"), text(fields), reads));
        }
        return cases;
    }

    static List<Bad> bad() {
        final List<Bad> cases = new ArrayList<>();
        for (final Object item : array("bad")) {
            final Map<?, ?> fields = (Map<?, ?>) item;
            cases.add(
                    new Bad(
                            (String) fields.get("name"),
                            text(fields),
                            (String) fields.get("words"),
                            Boolean.TRUE.equals(fields.get("schemaAccepts"))));
        }
        return cases;
    }

    // A case holds either its list as JSON or, for a document that is no JSON, its raw text.
    private static String text(final Map<?, ?> fields) {
        return fields.containsKey("text")
                ? (String) fields.get("text")
                : Json.write(fields.get("list"));
    }

    private static List<?> array(final String field) {
        try (InputStream in = ConnectionList.class.getResourceAsStream(ConnectionList.CASES)) {
            if (in == null) {
                throw new IllegalStateException("the cases file is not a resource");
            }
            final Map<?, ?> cases =
                    (Map<?, ?>) Json.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            return (List<?>) cases.get(field);
        } catch (final IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
