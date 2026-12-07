package org.fuin.porelo.connections;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * The list of connections, version 1: {@code {"version": 1, "connections": [...]}}.
 *
 * <p>{@link #SCHEMA} states the form, and {@link #CASES} the documents a reader in another language
 * is held to: each good one with what it reads to, each bad one with the words of its refusal. A
 * reader refuses a version it does not know and never writes over it. Fields of the list beyond
 * these are kept in {@code unknown} and written back.
 *
 * @param connections The entries, in the file's order; names are unique.
 * @param unknown The top-level fields not known, in the order read; unmodifiable.
 */
public record ConnectionList(List<Connection> connections, Map<String, @Nullable Object> unknown) {

    /** The one version this reader knows. */
    public static final int VERSION = 1;

    /** The published good and bad documents, a resource beside this class. */
    public static final String CASES = "connections-1-cases.json";

    /** The JSON Schema of version 1, a resource beside this class. */
    public static final String SCHEMA = "connections-1.schema.json";

    /**
     * Copies the list.
     *
     * @throws ConnectionListException If two entries carry the same name.
     */
    public ConnectionList {
        connections = List.copyOf(connections);
        if (unknown.containsKey("version") || unknown.containsKey("connections")) {
            throw new IllegalArgumentException("version and connections are no unknown fields");
        }
        unknown = Collections.unmodifiableMap(new LinkedHashMap<>(unknown));
        final Map<String, Integer> seen = new HashMap<>();
        for (int i = 0; i < connections.size(); i++) {
            final Integer first = seen.putIfAbsent(connections.get(i).name(), i + 1);
            if (first != null) {
                throw new ConnectionListException(
                        "connection " + (i + 1) + " has the same name as connection " + first);
            }
        }
    }

    /**
     * The list without connections.
     *
     * @return An empty list.
     */
    public static ConnectionList empty() {
        return new ConnectionList(List.of(), Map.of());
    }

    /**
     * A list of the given connections.
     *
     * @param connections The entries.
     * @return The list.
     * @throws ConnectionListException If two entries carry the same name.
     */
    public static ConnectionList of(final List<Connection> connections) {
        return new ConnectionList(connections, Map.of());
    }

    /**
     * Reads a list.
     *
     * @param json The text of the list.
     * @return The list.
     * @throws ConnectionListException If the text is not JSON or not a list of version 1.
     */
    public static ConnectionList read(final String json) {
        final Object document;
        try {
            document = Json.parse(json);
        } catch (final Json.Failure e) {
            // The words stay those every reader gives; where this parser stopped is the cause.
            throw new ConnectionListException("the list is not JSON", e);
        }
        if (!(document instanceof Map<?, ?> file)) {
            throw new ConnectionListException("the list is not an object");
        }
        if (!file.containsKey("version")) {
            throw new ConnectionListException("version is missing");
        }
        final Object version = file.get("version");
        if (!(version instanceof Long || version instanceof java.math.BigInteger)) {
            throw new ConnectionListException("version is not an integer");
        }
        if (!(version instanceof Long number && number == VERSION)) {
            throw new ConnectionListException(
                    "version is not one this reader knows; it reads version " + VERSION);
        }
        if (!file.containsKey("connections")) {
            throw new ConnectionListException("connections is missing");
        }
        if (!(file.get("connections") instanceof List<?> entries)) {
            throw new ConnectionListException("connections is not an array");
        }
        final List<Connection> connections = new ArrayList<>(entries.size());
        for (int i = 0; i < entries.size(); i++) {
            connections.add(Connection.read(i + 1, entries.get(i)));
        }
        final Map<String, @Nullable Object> unknown = new LinkedHashMap<>();
        for (final Map.Entry<?, ?> field : file.entrySet()) {
            final String key = (String) field.getKey();
            if (!key.equals("version") && !key.equals("connections")) {
                unknown.put(key, field.getValue());
            }
        }
        return new ConnectionList(connections, unknown);
    }

    /**
     * Writes the list as JSON, indented by two spaces, with a final newline.
     *
     * @return The text, which {@link #read(String)} reads back to an equal list.
     */
    public String write() {
        final Map<String, @Nullable Object> json = new LinkedHashMap<>();
        json.put("version", (long) VERSION);
        final List<Object> entries = new ArrayList<>(connections.size());
        for (final Connection connection : connections) {
            entries.add(connection.toJson());
        }
        json.put("connections", entries);
        unknown.forEach(json::putIfAbsent);
        return Json.writePretty(json);
    }
}
