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

## What it will hold

- The list's format and its JSON Schema.
- A Java reader and writer.
- The good and bad cases a reader in another language is held to.
- The file's place on Linux and Windows.

Nothing of it is built yet.

## License

[Apache License 2.0](LICENSE).
