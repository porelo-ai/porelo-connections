package org.fuin.porelo.connections;

/** The systems whose place for the list is defined; never a free word. */
public enum OperatingSystem {
    /** Linux, where the list lies under the XDG configuration folder. */
    LINUX,
    /** Windows, where the list lies under the roaming application data folder. */
    WINDOWS
}
