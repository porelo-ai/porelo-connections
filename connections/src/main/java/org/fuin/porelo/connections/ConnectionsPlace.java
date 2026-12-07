package org.fuin.porelo.connections;

import java.nio.file.Path;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Where the list lies. Everything comes from what it is given, never from the process: the
 * environment, the home folder and the system are arguments, so a place for another system can be
 * computed and tested anywhere.
 *
 * <p>Linux: {@code $XDG_CONFIG_HOME/porelo-connections/connections.json}, {@code
 * <home>/.config/...} when it is unset, empty or not absolute. Windows: {@code
 * %APPDATA%\porelo-connections\connections.json}, {@code <home>\AppData\Roaming\...} likewise.
 */
public final class ConnectionsPlace {

    private static final String FOLDER = "porelo-connections";

    // Windows rules, not those of the running system: a drive letter and a separator, or a UNC
    // share.
    private static final Pattern WINDOWS_ABSOLUTE =
            Pattern.compile(
                    "^(?:[A-Za-z]:[\\\\/]|\\\\\\\\[^\\\\/]+[\\\\/][^\\\\/]+).*", Pattern.DOTALL);

    private final String folder;

    private final String separator;

    private final OperatingSystem system;

    // Windows opens these as devices, whatever folder and extension a path gives them.
    private static final Pattern WINDOWS_DEVICE =
            Pattern.compile("^(?:con|prn|aux|nul|com[0-9]|lpt[0-9])$");

    private ConnectionsPlace(
            final String folder, final String separator, final OperatingSystem system) {
        this.folder = folder;
        this.separator = separator;
        this.system = system;
    }

    /**
     * Computes the place.
     *
     * @param environment The environment variables to read.
     * @param home The person's home folder.
     * @param system The system whose rules apply.
     * @return The place.
     */
    public static ConnectionsPlace of(
            final Map<String, String> environment, final Path home, final OperatingSystem system) {
        return switch (system) {
            case LINUX -> {
                final String xdg = environment.get("XDG_CONFIG_HOME");
                final String base =
                        xdg != null && xdg.startsWith("/")
                                ? trimmed(xdg, "/")
                                : trimmed(home.toString(), "/") + "/.config";
                yield new ConnectionsPlace(base + "/" + FOLDER, "/", system);
            }
            case WINDOWS -> {
                final String appData = environment.get("APPDATA");
                final String base =
                        appData != null && WINDOWS_ABSOLUTE.matcher(appData).matches()
                                ? trimmed(appData, "\\/")
                                : trimmed(home.toString(), "\\/") + "\\AppData\\Roaming";
                yield new ConnectionsPlace(base + "\\" + FOLDER, "\\", system);
            }
        };
    }

    /**
     * The list's file.
     *
     * @return The path of {@code connections.json}.
     */
    public Path list() {
        return Path.of(folder + separator + "connections.json");
    }

    /**
     * The SSH configuration of a host, beside the list.
     *
     * @param host One lower-case DNS label.
     * @return The path of {@code ssh/<host>.conf}.
     * @throws IllegalArgumentException If the host is not such a label, since it becomes a file
     *     name, or on Windows names a device.
     */
    public Path sshConfig(final String host) {
        if (!Connection.isHostLabel(host)) {
            throw new IllegalArgumentException("host is not one lower-case DNS label");
        }
        if (system == OperatingSystem.WINDOWS && WINDOWS_DEVICE.matcher(host).matches()) {
            throw new IllegalArgumentException("host names a Windows device");
        }
        return Path.of(folder + separator + "ssh" + separator + host + ".conf");
    }

    private static String trimmed(final String path, final String separators) {
        int end = path.length();
        while (end > 0 && separators.indexOf(path.charAt(end - 1)) >= 0) {
            end--;
        }
        return path.substring(0, end);
    }
}
