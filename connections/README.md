# connections

The Java reader and writer of the shared connections list, its file's place on Linux and Windows, and the schema and
cases every reader is held to. It is no client of a Porelo daemon: it only says which daemons there are and how each
is reached.

- `ConnectionsPlace.of(environment, home, system)` gives the list's path and a host's ssh configuration from what it
  is given, never from the process; `ConnectionsFile` reads and writes the file whole.
- `ConnectionList.read` and `write` hold the format; `ConnectionList.SCHEMA` and `ConnectionList.CASES` name the
  schema and the cases as resources beside the class.
- It must never depend on anything but JSpecify at run time: its JSON reader is its own and stays package-private.
