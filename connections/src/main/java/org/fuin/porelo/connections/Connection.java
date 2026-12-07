package org.fuin.porelo.connections;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * One entry of the list: a name, a kind and the fields of that kind.
 *
 * <p>Fields the entry carries beyond those named here, and fields of another kind, are kept in
 * order in {@code unknown} and written back, so one program never erases what another added.
 *
 * @param name What the person calls the connection; not empty, unique in its list.
 * @param kind How it reaches the daemon.
 * @param socket The local socket's path, for a socket.
 * @param host The one lower-case DNS label naming the SSH host, for a host.
 * @param remoteSocket The daemon's socket on the host, for a host.
 * @param distribution The WSL distribution's name, for a WSL entry.
 * @param unknown The fields not known, in the order read; unmodifiable.
 */
public record Connection(
        String name,
        ConnectionKind kind,
        @Nullable String socket,
        @Nullable String host,
        @Nullable String remoteSocket,
        @Nullable String distribution,
        Map<String, @Nullable Object> unknown) {

    // The rule the window and the plugin keep for a host: it becomes a file name and an ssh
    // argument.
    private static final Pattern HOST_LABEL =
            Pattern.compile("^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?$");

    /**
     * Checks the entry by the rules a reader holds it to and copies the unknown fields.
     *
     * @throws IllegalArgumentException If the name is empty, a field the kind needs is missing, or
     *     the host is not one lower-case DNS label.
     */
    public Connection {
        if (name.isEmpty()) {
            throw new IllegalArgumentException("name is empty");
        }
        for (final String field : new String[] {"socket", "host", "remoteSocket", "distribution"}) {
            if (requires(kind, field)
                    && own(field, socket, host, remoteSocket, distribution) == null) {
                throw new IllegalArgumentException(field + " is missing for a " + kind.word());
            }
        }
        if (kind == ConnectionKind.HOST && host != null && !isHostLabel(host)) {
            throw new IllegalArgumentException("host is not one lower-case DNS label");
        }
        for (final String field : new String[] {"socket", "host", "remoteSocket", "distribution"}) {
            if (!requires(kind, field)
                    && own(field, socket, host, remoteSocket, distribution) != null) {
                throw new IllegalArgumentException(field + " is no field of a " + kind.word());
            }
        }
        for (final String field : new String[] {"name", "kind"}) {
            if (unknown.containsKey(field)) {
                throw new IllegalArgumentException(field + " is no unknown field");
            }
        }
        for (final String field : unknown.keySet()) {
            if (requires(kind, field)) {
                throw new IllegalArgumentException(
                        field + " is no unknown field of a " + kind.word());
            }
        }
        unknown = Collections.unmodifiableMap(new LinkedHashMap<>(unknown));
    }

    private static @Nullable String own(
            final String field,
            final @Nullable String socket,
            final @Nullable String host,
            final @Nullable String remoteSocket,
            final @Nullable String distribution) {
        return switch (field) {
            case "socket" -> socket;
            case "host" -> host;
            case "remoteSocket" -> remoteSocket;
            default -> distribution;
        };
    }

    /**
     * A connection to a local socket.
     *
     * @param name The connection's name.
     * @param path The socket's path.
     * @return The connection.
     */
    public static Connection socket(final String name, final String path) {
        return new Connection(name, ConnectionKind.SOCKET, path, null, null, null, Map.of());
    }

    /**
     * A connection to a host over SSH.
     *
     * @param name The connection's name.
     * @param host The host, one lower-case DNS label.
     * @param remoteSocket The daemon's socket on the host.
     * @return The connection.
     */
    public static Connection host(final String name, final String host, final String remoteSocket) {
        return new Connection(name, ConnectionKind.HOST, null, host, remoteSocket, null, Map.of());
    }

    /**
     * A connection to a WSL distribution.
     *
     * @param name The connection's name.
     * @param distribution The distribution's name.
     * @return The connection.
     */
    public static Connection wsl(final String name, final String distribution) {
        return new Connection(name, ConnectionKind.WSL, null, null, null, distribution, Map.of());
    }

    /**
     * Tells whether a text is one lower-case DNS label.
     *
     * @param text The text.
     * @return True if a host may carry it.
     */
    static boolean isHostLabel(final String text) {
        return HOST_LABEL.matcher(text).matches();
    }

    /** The entry as the JSON object the writer writes, known fields first. */
    Map<String, @Nullable Object> toJson() {
        final Map<String, @Nullable Object> json = new LinkedHashMap<>();
        json.put("name", name);
        json.put("kind", kind.word());
        put(json, "socket", socket);
        put(json, "host", host);
        put(json, "remoteSocket", remoteSocket);
        put(json, "distribution", distribution);
        unknown.forEach(json::putIfAbsent);
        return json;
    }

    private static void put(
            final Map<String, @Nullable Object> json,
            final String field,
            final @Nullable String value) {
        if (value != null) {
            json.put(field, value);
        }
    }

    /**
     * Reads the entry at a position.
     *
     * @param position The entry's position, counted from 1.
     * @param entry The parsed JSON of the entry.
     * @return The connection.
     * @throws ConnectionListException If the entry is not of the documented form.
     */
    static Connection read(final int position, final @Nullable Object entry) {
        if (!(entry instanceof Map<?, ?> fields)) {
            throw new ConnectionListException("connection " + position + " is not an object");
        }
        final Map<String, @Nullable Object> rest = new LinkedHashMap<>();
        for (final Map.Entry<?, ?> field : fields.entrySet()) {
            rest.put((String) field.getKey(), field.getValue());
        }
        if (!rest.containsKey("name")) {
            throw new ConnectionListException("connection " + position + " has no name");
        }
        if (!(rest.remove("name") instanceof String name)) {
            throw new ConnectionListException("name of connection " + position + " is not text");
        }
        if (name.isEmpty()) {
            throw new ConnectionListException("name of connection " + position + " is empty");
        }
        if (!rest.containsKey("kind")) {
            throw new ConnectionListException("connection " + position + " has no kind");
        }
        if (!(rest.remove("kind") instanceof String word)) {
            throw new ConnectionListException("kind of connection " + position + " is not text");
        }
        final ConnectionKind kind = ConnectionKind.of(word);
        final @Nullable String[] own = new String[4];
        final String[] fieldNames = {"socket", "host", "remoteSocket", "distribution"};
        for (int i = 0; i < fieldNames.length; i++) {
            final String field = fieldNames[i];
            // A field of another kind stays among the unknown ones, where it keeps its place.
            if (!requires(kind, field)) {
                continue;
            }
            if (!rest.containsKey(field)) {
                throw new ConnectionListException(
                        field + " of connection " + position + " is missing");
            }
            if (!(rest.remove(field) instanceof String text)) {
                throw new ConnectionListException(
                        field + " of connection " + position + " is not text");
            }
            own[i] = text;
        }
        final String host = own[1];
        if (kind == ConnectionKind.HOST && host != null && !isHostLabel(host)) {
            throw new ConnectionListException(
                    "host of connection " + position + " is not one lower-case DNS label");
        }
        return new Connection(name, kind, own[0], host, own[2], own[3], rest);
    }

    private static boolean requires(final ConnectionKind kind, final String field) {
        if (kind == ConnectionKind.SOCKET) {
            return field.equals("socket");
        }
        if (kind == ConnectionKind.HOST) {
            return field.equals("host") || field.equals("remoteSocket");
        }
        if (kind == ConnectionKind.WSL) {
            return field.equals("distribution");
        }
        return false;
    }
}
