package org.fuin.porelo.connections;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.PosixFilePermissions;

/** Reads and writes the list's file. */
public final class ConnectionsFile {

    private ConnectionsFile() {}

    /**
     * Reads the list from a file.
     *
     * @param path The file.
     * @return The list; the empty one if the file does not exist.
     * @throws IOException If the file exists but cannot be read; never turned into an empty list.
     * @throws ConnectionListException If the file is not a list; its message has the path in front.
     */
    public static ConnectionList read(final Path path) throws IOException {
        final String text;
        try {
            text = Files.readString(path, StandardCharsets.UTF_8);
        } catch (final NoSuchFileException e) {
            return ConnectionList.empty();
        }
        try {
            return ConnectionList.read(text);
        } catch (final ConnectionListException e) {
            throw new ConnectionListException(path + ": " + e.getMessage(), e);
        }
    }

    /**
     * Writes the whole list to a file beside the target and moves it over the target, so a reader
     * never sees half a list. Creates the folders on the way; the file is readable by its owner
     * alone where the file system has POSIX permissions.
     *
     * @param path The file.
     * @param list The list.
     * @throws IOException If the file cannot be written.
     */
    public static void write(final Path path, final ConnectionList list) throws IOException {
        final Path file = path.toAbsolutePath();
        final Path folder = file.getParent();
        if (folder == null) {
            throw new IOException(file + " is no file in a folder");
        }
        Files.createDirectories(folder);
        final FileAttribute<?>[] mode =
                folder.getFileSystem().supportedFileAttributeViews().contains("posix")
                        ? new FileAttribute<?>[] {
                            PosixFilePermissions.asFileAttribute(
                                    PosixFilePermissions.fromString("rw-------"))
                        }
                        : new FileAttribute<?>[0];
        final Path temporary = Files.createTempFile(folder, "connections", ".tmp", mode);
        try {
            Files.writeString(temporary, list.write(), StandardCharsets.UTF_8);
            // No fallback to a plain move: a reader could see that one half done.
            Files.move(
                    temporary,
                    file,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
