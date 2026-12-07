package org.fuin.porelo.connections;

/**
 * A connection list could not be read; the message says why in words a person can act on. It names
 * an entry by its position and a field by its name, never a value, since a value may be a secret or
 * a path.
 */
public class ConnectionListException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Constructor with message.
     *
     * @param message What is wrong with the list.
     */
    public ConnectionListException(final String message) {
        super(message);
    }

    /**
     * Constructor with message and cause.
     *
     * @param message What is wrong with the list.
     * @param cause What found it.
     */
    public ConnectionListException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
