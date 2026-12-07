package org.fuin.porelo.connections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConnectionsFileTest {

    @TempDir Path folder;

    private static ConnectionList sample() {
        return ConnectionList.of(
                List.of(
                        Connection.socket("laptop", "/run/a.sock"),
                        Connection.host("build box", "box", "/run/b.sock")));
    }

    @Test
    void aMissingFileReadsAsTheEmptyList() throws IOException {
        assertThat(ConnectionsFile.read(folder.resolve("none.json")))
                .as("no file is no connections")
                .isEqualTo(ConnectionList.empty());
    }

    @Test
    void aListWrittenWholeReadsBackAndCreatesItsFolders() throws IOException {
        final Path file = folder.resolve("a/b/connections.json");

        ConnectionsFile.write(file, sample());

        assertThat(ConnectionsFile.read(file)).as("the list read back").isEqualTo(sample());
        try (Stream<Path> files = Files.list(file.getParent())) {
            assertThat(files.toList())
                    .as("no temporary file is left beside the list")
                    .containsExactly(file);
        }
    }

    @Test
    void aWrittenFileReplacesTheOneThereBefore() throws IOException {
        final Path file = folder.resolve("connections.json");
        ConnectionsFile.write(file, sample());

        ConnectionsFile.write(file, ConnectionList.empty());

        assertThat(ConnectionsFile.read(file))
                .as("the second list replaced the first")
                .isEqualTo(ConnectionList.empty());
    }

    @Test
    void theFileIsReadableByItsOwnerAloneOnPosix() throws IOException {
        Assumptions.assumeTrue(
                folder.getFileSystem().supportedFileAttributeViews().contains("posix"),
                "needs POSIX permissions");
        final Path file = folder.resolve("connections.json");

        ConnectionsFile.write(file, sample());

        assertThat(PosixFilePermissions.toString(Files.getPosixFilePermissions(file)))
                .as("the file's mode")
                .isEqualTo("rw-------");
    }

    @Test
    void anUnreadableFileIsAnIoExceptionAndNeverAnEmptyList() throws IOException {
        final Path directory = folder.resolve("connections.json");
        Files.createDirectory(directory);

        assertThatThrownBy(() -> ConnectionsFile.read(directory))
                .as("a directory at the path cannot be read")
                .isInstanceOf(IOException.class);
    }

    @Test
    void aBadFilesMessageHasThePathInFrontExactlyOnce() throws IOException {
        final Path file = folder.resolve("connections.json");
        Files.writeString(file, "{\"version\": 1}");

        assertThatThrownBy(() -> ConnectionsFile.read(file))
                .as("a list without connections")
                .isInstanceOf(ConnectionListException.class)
                .hasMessage(file + ": connections is missing");
    }
}
