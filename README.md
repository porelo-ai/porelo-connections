# porelo-connections

<img src="doc/images/crazy-chicken.svg" width="350" alt="Crazy chicken - just hatched">

> **Crazy chicken - just hatched.** Interfaces, formats and even the purpose may change any day. Use it only to try ideas, never to build on.

`porelo-connections` is the shared list of the Porelo daemons a person's programs connect to: which machines there
are, and how each is reached.

- **One list per person**, in one file at a place named after this module, so each program that connects to Porelo
  finds the same machines.
- **Owned by none of its readers**: a program reads and writes it only through the format defined here, never
  through another program's own files.
- **Held to its cases**: the good and bad cases here say what every reader accepts and refuses, whatever language it
  is written in.

## The list

```json
{"version": 1, "connections": [
  {"name": "laptop", "kind": "socket", "socket": "/run/user/1000/porelo/porelod.sock"},
  {"name": "build box", "kind": "host", "host": "box", "remoteSocket": "/run/user/1000/porelo/porelod.sock"},
  {"name": "Ubuntu", "kind": "wsl", "distribution": "Ubuntu-24.04"}]}
```

- **Where it lies**: `$XDG_CONFIG_HOME/porelo-connections/connections.json` on Linux (the home folder's `.config` when the
  variable is unset or not absolute), `%APPDATA%\porelo-connections\connections.json` on Windows
  (`<home>\AppData\Roaming\...` when the variable is unset or not absolute). A missing file is an empty list. A host's
  ssh configuration is `ssh/<host>.conf` beside it.
- **What a writer keeps**: every entry and field it read but does not know, so one program never erases what another
  added. What only one program keeps for itself stays in that program's own file.
- **What a reader refuses**: a version it does not know, a duplicate name, an entry without its kind's own fields, and
  a `host` that is not one lower-case DNS label.

## For a program

- **In Java**: [connections](connections/README.md), the Maven artifact `org.fuin.porelo:porelo-connections`, with the
  reader, the writer and the file's place. It needs Java 25 and brings only JSpecify with it.
- **In another language**: the schema `connections-1.schema.json` and the cases `connections-1-cases.json` beside the
  Java classes. A reader reads each good case to the connections it names and refuses each bad case with its words.

## Building

JDK 25 and `./mvnw -B -s settings.xml verify`. How a change is proposed is in [CONTRIBUTING](CONTRIBUTING.md), what
holds and why in the [decisions](doc/decisions.md).

## License

[Apache License 2.0](LICENSE).
