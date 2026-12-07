package org.fuin.porelo.connections;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * A minimal JSON reader and writer.
 *
 * <p>Hand-written so the jar has no runtime dependency but jspecify. Objects keep their field
 * order, so fields this module does not know come back in the order they were read. Its messages
 * never carry a value from the text, since a value may be a secret or a path.
 */
final class Json {

    /** The text is not well-formed JSON. */
    static final class Failure extends RuntimeException {

        private static final long serialVersionUID = 1L;

        Failure(final String message) {
            super(message);
        }
    }

    // Recursion beyond this overflows the stack; no list comes near it.
    private static final int MAX_DEPTH = 256;

    private static final int LONGEST_NUMBER = 400;

    private static final Pattern NUMBER =
            Pattern.compile("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?");

    private static final Pattern INTEGER = Pattern.compile("-?(0|[1-9][0-9]*)");

    private final String text;

    private int position;

    private int depth;

    private Json(final String text) {
        this.text = text;
    }

    /**
     * Parses a JSON document.
     *
     * @param text The document.
     * @return A {@link Map} (in field order), {@link List}, {@link String}, {@link Long} or {@link
     *     BigInteger} for an integer, {@link BigDecimal} for another number, {@link Boolean} or
     *     {@code null}.
     * @throws Failure If the text is not well-formed JSON.
     */
    static @Nullable Object parse(final String text) {
        return new Json(text).document();
    }

    /**
     * Writes a value on one line.
     *
     * @param value A map, list, text, number, boolean or {@code null}.
     * @return The document.
     */
    static String write(final @Nullable Object value) {
        final StringBuilder out = new StringBuilder();
        writeValue(out, value, false, 0);
        return out.toString();
    }

    /**
     * Writes a value indented by two spaces per level.
     *
     * @param value A map, list, text, number, boolean or {@code null}.
     * @return The document with a final newline.
     */
    static String writePretty(final @Nullable Object value) {
        final StringBuilder out = new StringBuilder();
        writeValue(out, value, true, 0);
        out.append('\n');
        return out.toString();
    }

    private static void writeValue(
            final StringBuilder out,
            final @Nullable Object value,
            final boolean pretty,
            final int level) {
        switch (value) {
            case null -> out.append("null");
            case Map<?, ?> map -> {
                if (map.isEmpty()) {
                    out.append("{}");
                } else {
                    out.append('{');
                    boolean first = true;
                    for (final Map.Entry<?, ?> entry : map.entrySet()) {
                        if (!first) {
                            out.append(',');
                        }
                        first = false;
                        newline(out, pretty, level + 1);
                        writeString(out, String.valueOf(entry.getKey()));
                        out.append(pretty ? ": " : ":");
                        writeValue(out, entry.getValue(), pretty, level + 1);
                    }
                    newline(out, pretty, level);
                    out.append('}');
                }
            }
            case List<?> list -> {
                if (list.isEmpty()) {
                    out.append("[]");
                } else {
                    out.append('[');
                    for (int i = 0; i < list.size(); i++) {
                        if (i > 0) {
                            out.append(',');
                        }
                        newline(out, pretty, level + 1);
                        writeValue(out, list.get(i), pretty, level + 1);
                    }
                    newline(out, pretty, level);
                    out.append(']');
                }
            }
            case CharSequence chars -> writeString(out, chars.toString());
            case Boolean flag -> out.append(flag.booleanValue());
            case Number number -> {
                if (number instanceof Double || number instanceof Float) {
                    final double d = number.doubleValue();
                    if (Double.isNaN(d) || Double.isInfinite(d)) {
                        throw new Failure("Cannot write a number JSON has no word for");
                    }
                }
                out.append(number);
            }
            default -> throw new Failure("Cannot write a " + value.getClass().getName());
        }
    }

    private static void newline(final StringBuilder out, final boolean pretty, final int level) {
        if (pretty) {
            out.append('\n');
            for (int i = 0; i < level; i++) {
                out.append("  ");
            }
        }
    }

    private static void writeString(final StringBuilder out, final String value) {
        out.append('"');
        for (int i = 0; i < value.length(); ) {
            final int c = value.codePointAt(i);
            i += Character.charCount(c);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    final int type = Character.getType(c);
                    if (type == Character.CONTROL
                            || type == Character.FORMAT
                            || type == Character.LINE_SEPARATOR
                            || type == Character.PARAGRAPH_SEPARATOR) {
                        for (final char unit : Character.toChars(c)) {
                            out.append(String.format("\\u%04x", (int) unit));
                        }
                    } else {
                        out.appendCodePoint(c);
                    }
                }
            }
        }
        out.append('"');
    }

    private @Nullable Object document() {
        skipWhitespace();
        final Object value = readValue();
        skipWhitespace();
        if (position < text.length()) {
            throw error("Trailing content");
        }
        return value;
    }

    private @Nullable Object readValue() {
        if (position >= text.length()) {
            throw error("Unexpected end of input");
        }
        final char c = text.charAt(position);
        final boolean nests = c == '{' || c == '[';
        if (nests && ++depth > MAX_DEPTH) {
            throw error("Nested too deep");
        }
        try {
            return switch (c) {
                case '{' -> readObject();
                case '[' -> readArray();
                case '"' -> readString();
                case 't' -> readKeyword("true", Boolean.TRUE);
                case 'f' -> readKeyword("false", Boolean.FALSE);
                case 'n' -> readKeyword("null", null);
                default -> readNumber();
            };
        } finally {
            if (nests) {
                depth--;
            }
        }
    }

    private Map<String, @Nullable Object> readObject() {
        final Map<String, @Nullable Object> map = new LinkedHashMap<>();
        expect('{');
        skipWhitespace();
        if (peek() == '}') {
            position++;
            return map;
        }
        while (true) {
            skipWhitespace();
            final String key = readString();
            skipWhitespace();
            expect(':');
            skipWhitespace();
            // A repeated key would let a second value quietly win.
            if (map.containsKey(key)) {
                throw error("Duplicate key");
            }
            map.put(key, readValue());
            skipWhitespace();
            final char next = next();
            if (next == '}') {
                return map;
            }
            if (next != ',') {
                position--;
                throw error("Expected ',' or '}'");
            }
        }
    }

    private List<@Nullable Object> readArray() {
        final List<@Nullable Object> list = new ArrayList<>();
        expect('[');
        skipWhitespace();
        if (peek() == ']') {
            position++;
            return list;
        }
        while (true) {
            skipWhitespace();
            list.add(readValue());
            skipWhitespace();
            final char next = next();
            if (next == ']') {
                return list;
            }
            if (next != ',') {
                position--;
                throw error("Expected ',' or ']'");
            }
        }
    }

    private String readString() {
        expect('"');
        final StringBuilder value = new StringBuilder();
        while (true) {
            if (position >= text.length()) {
                throw error("Unterminated string");
            }
            final char c = text.charAt(position++);
            if (c == '"') {
                return whole(value.toString());
            }
            if (c < 0x20) {
                position--;
                throw error("Control character in string");
            }
            if (c != '\\') {
                value.append(c);
                continue;
            }
            final char escape = next();
            switch (escape) {
                case '"' -> value.append('"');
                case '\\' -> value.append('\\');
                case '/' -> value.append('/');
                case 'b' -> value.append('\b');
                case 'f' -> value.append('\f');
                case 'n' -> value.append('\n');
                case 'r' -> value.append('\r');
                case 't' -> value.append('\t');
                case 'u' -> {
                    if (position + 4 > text.length()) {
                        throw error("Truncated unicode escape");
                    }
                    final String hex = text.substring(position, position + 4);
                    if (!hex.matches("[0-9a-fA-F]{4}")) {
                        throw error("Not a unicode escape");
                    }
                    value.append((char) Integer.parseInt(hex, 16));
                    position += 4;
                }
                default -> {
                    position--;
                    throw error("Unknown escape");
                }
            }
        }
    }

    private String whole(final String value) {
        for (int i = 0; i < value.length(); i++) {
            final char c = value.charAt(i);
            if (Character.isHighSurrogate(c)
                    && i + 1 < value.length()
                    && Character.isLowSurrogate(value.charAt(i + 1))) {
                i++;
            } else if (Character.isSurrogate(c)) {
                throw error("Lone surrogate in string");
            }
        }
        return value;
    }

    private @Nullable Object readKeyword(final String keyword, final @Nullable Object value) {
        if (!text.startsWith(keyword, position)) {
            throw error("Expected '" + keyword + "'");
        }
        position += keyword.length();
        return value;
    }

    private Number readNumber() {
        final int start = position;
        while (position < text.length() && "+-.eE0123456789".indexOf(text.charAt(position)) >= 0) {
            position++;
        }
        if (start == position) {
            throw error("Expected a value");
        }
        final String lexical = text.substring(start, position);
        if (lexical.length() > LONGEST_NUMBER) {
            position = start;
            throw error("Number too long");
        }
        if (!NUMBER.matcher(lexical).matches()) {
            position = start;
            throw error("Not a number");
        }
        if (INTEGER.matcher(lexical).matches()) {
            try {
                return Long.valueOf(Long.parseLong(lexical));
            } catch (final NumberFormatException e) {
                return new BigInteger(lexical);
            }
        }
        final BigDecimal decimal;
        try {
            decimal = new BigDecimal(lexical);
        } catch (final NumberFormatException e) {
            position = start;
            throw error("Number out of range");
        }
        // An integral value is read as the integer it is, whatever its form, so a writer's form
        // reads back equal.
        final BigDecimal plain = decimal.stripTrailingZeros();
        if (plain.scale() <= 0 && plain.precision() - plain.scale() <= 18) {
            return Long.valueOf(plain.longValueExact());
        }
        return decimal;
    }

    private void skipWhitespace() {
        while (position < text.length()) {
            final char c = text.charAt(position);
            if (c != ' ' && c != '\t' && c != '\n' && c != '\r') {
                return;
            }
            position++;
        }
    }

    private char peek() {
        if (position >= text.length()) {
            throw error("Unexpected end of input");
        }
        return text.charAt(position);
    }

    private char next() {
        final char c = peek();
        position++;
        return c;
    }

    private void expect(final char expected) {
        if (peek() != expected) {
            throw error("Expected '" + expected + "'");
        }
        position++;
    }

    private Failure error(final String message) {
        return new Failure(message + " at offset " + position);
    }
}
