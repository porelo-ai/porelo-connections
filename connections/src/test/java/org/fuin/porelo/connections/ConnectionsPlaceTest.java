package org.fuin.porelo.connections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ConnectionsPlaceTest {

    private static final Path LINUX_HOME = Path.of("/home/x");

    // Built from text so the test is the same on every system.
    private static final Path WINDOWS_HOME = Path.of("C:\\Users\\x");

    private static ConnectionsPlace linux(final Map<String, String> environment) {
        return ConnectionsPlace.of(environment, LINUX_HOME, OperatingSystem.LINUX);
    }

    private static ConnectionsPlace windows(final Map<String, String> environment) {
        return ConnectionsPlace.of(environment, WINDOWS_HOME, OperatingSystem.WINDOWS);
    }

    @Test
    void linuxUsesXdgConfigHomeWhenAbsolute() {
        assertThat(linux(Map.of("XDG_CONFIG_HOME", "/home/x/cfg")).list())
                .as("the list under XDG_CONFIG_HOME")
                .isEqualTo(Path.of("/home/x/cfg/porelo-connections/connections.json"));
    }

    @Test
    void linuxFallsBackToDotConfigWhenUnset() {
        assertThat(linux(Map.of()).list())
                .as("the list under the home folder's .config")
                .isEqualTo(Path.of("/home/x/.config/porelo-connections/connections.json"));
    }

    @Test
    void linuxFallsBackToDotConfigWhenEmptyOrRelative() {
        final Path expected = Path.of("/home/x/.config/porelo-connections/connections.json");

        assertThat(linux(Map.of("XDG_CONFIG_HOME", "cfg")).list())
                .as("a relative XDG_CONFIG_HOME is ignored")
                .isEqualTo(expected);
        assertThat(linux(Map.of("XDG_CONFIG_HOME", "")).list())
                .as("an empty XDG_CONFIG_HOME is ignored")
                .isEqualTo(expected);
    }

    @Test
    void windowsUsesAppDataWhenAbsolute() {
        assertThat(windows(Map.of("APPDATA", "C:\\Users\\x\\Roam")).list())
                .as("the list under APPDATA")
                .isEqualTo(Path.of("C:\\Users\\x\\Roam\\porelo-connections\\connections.json"));
    }

    @Test
    void windowsFallsBackToAppDataRoamingWhenUnset() {
        assertThat(windows(Map.of()).list())
                .as("the list under the home folder's AppData\\Roaming")
                .isEqualTo(
                        Path.of(
                                "C:\\Users\\x\\AppData\\Roaming\\porelo-connections\\connections.json"));
    }

    @Test
    void windowsFallsBackWhenAppDataIsRelativeOrEmpty() {
        final Path expected =
                Path.of("C:\\Users\\x\\AppData\\Roaming\\porelo-connections\\connections.json");

        assertThat(windows(Map.of("APPDATA", "Roam")).list())
                .as("a relative APPDATA is ignored")
                .isEqualTo(expected);
        assertThat(windows(Map.of("APPDATA", "")).list())
                .as("an empty APPDATA is ignored")
                .isEqualTo(expected);
        assertThat(windows(Map.of("APPDATA", "/home/x/cfg")).list())
                .as("a path without a drive is not absolute on Windows")
                .isEqualTo(expected);
    }

    @Test
    void windowsTakesAUncPathAsAbsolute() {
        assertThat(windows(Map.of("APPDATA", "\\\\server\\share\\roam")).list())
                .as("a UNC path is absolute")
                .isEqualTo(
                        Path.of("\\\\server\\share\\roam\\porelo-connections\\connections.json"));
    }

    @Test
    void sshConfigLiesBesideTheList() {
        assertThat(linux(Map.of()).sshConfig("box"))
                .as("the Linux ssh configuration")
                .isEqualTo(Path.of("/home/x/.config/porelo-connections/ssh/box.conf"));
        assertThat(windows(Map.of()).sshConfig("box"))
                .as("the Windows ssh configuration")
                .isEqualTo(
                        Path.of(
                                "C:\\Users\\x\\AppData\\Roaming\\porelo-connections\\ssh\\box.conf"));
    }

    @Test
    void linuxKeepsABackslashAndAFolderAtTheRoot() {
        assertThat(linux(Map.of("XDG_CONFIG_HOME", "/home/x/cfg\\")).list())
                .as("a backslash is a character of a Linux name")
                .isEqualTo(Path.of("/home/x/cfg\\/porelo-connections/connections.json"));
        assertThat(linux(Map.of("XDG_CONFIG_HOME", "/")).list().toString())
                .as("a folder at the root stays one, never two slashes")
                .isEqualTo("/porelo-connections/connections.json");
    }

    @Test
    void windowsRefusesAHostThatNamesADevice() {
        assertThatThrownBy(() -> windows(Map.of()).sshConfig("nul"))
                .as("Windows opens nul as a device")
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(linux(Map.of()).sshConfig("nul"))
                .as("on Linux nul is a name like any other")
                .isEqualTo(Path.of("/home/x/.config/porelo-connections/ssh/nul.conf"));
    }

    @Test
    void sshConfigRefusesAHostThatIsNoLabel() {
        assertThatThrownBy(() -> linux(Map.of()).sshConfig("../x"))
                .as("a host that climbs out of the folder")
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> linux(Map.of()).sshConfig("-oProxyCommand=echo marker"))
                .as("a host that is an ssh option")
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> windows(Map.of()).sshConfig("Box"))
                .as("a host with an upper-case letter")
                .isInstanceOf(IllegalArgumentException.class);
    }
}
