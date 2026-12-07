package org.fuin.porelo.connections;

/**
 * How a connection reaches its daemon. A class, not an enum, since a kind this version does not
 * know is kept and written back by its word.
 */
public final class ConnectionKind {

    /** A daemon on a local socket. */
    public static final ConnectionKind SOCKET = new ConnectionKind("socket");

    /** A daemon on a host reached over SSH. */
    public static final ConnectionKind HOST = new ConnectionKind("host");

    /** A daemon in a WSL distribution. */
    public static final ConnectionKind WSL = new ConnectionKind("wsl");

    private final String word;

    private ConnectionKind(final String word) {
        this.word = word;
    }

    /**
     * Gives the kind of a word.
     *
     * @param word The word as written in the list.
     * @return The known kind of that word, else a kind that keeps the word.
     */
    public static ConnectionKind of(final String word) {
        return switch (word) {
            case "socket" -> SOCKET;
            case "host" -> HOST;
            case "wsl" -> WSL;
            default -> new ConnectionKind(word);
        };
    }

    /**
     * The word as written in the list.
     *
     * @return The word; an unknown kind gives back its own.
     */
    public String word() {
        return word;
    }

    /**
     * Tells whether this version knows the kind.
     *
     * @return True for {@link #SOCKET}, {@link #HOST} and {@link #WSL}.
     */
    public boolean known() {
        return this == SOCKET || this == HOST || this == WSL;
    }

    @Override
    public boolean equals(final Object other) {
        return other instanceof ConnectionKind kind && kind.word.equals(word);
    }

    @Override
    public int hashCode() {
        return word.hashCode();
    }

    @Override
    public String toString() {
        return word;
    }
}
