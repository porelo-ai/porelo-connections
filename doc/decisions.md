# Decisions

| Area | Decision |
|---|---|
| Ownership | [The list belongs to none of its readers](#the-list-belongs-to-none-of-its-readers) |
| Format | [A writer keeps what it does not know](#a-writer-keeps-what-it-does-not-know) |
| Format | [A host is one DNS label](#a-host-is-one-dns-label) |
| Library | [The jar has its own JSON reader](#the-jar-has-its-own-json-reader) |
| License | [Apache-2.0, since other programs build on it](#apache-20-since-other-programs-build-on-it) |

## The list belongs to none of its readers

Several programs, in different languages, connect a person to the same Porelo daemons. A list kept in one of them
would make the others read that program's files and follow its changes. So the list lives in its own module, at a
place named after the module, and each program keeps only its own settings in its own file, keyed by an entry's name.

## A writer keeps what it does not know

Two programs of different ages write the same file. A writer that dropped what it does not know would erase what a
newer program added, so every entry and field read is written back: the format's own fields first, then the rest in
the order read. A version a reader does not know is refused and never written over.

## A host is one DNS label

The host's name becomes an ssh configuration file's name and an argument of ssh. One lower-case DNS label can be
neither a path nor an option, so the schema and every reader refuse anything else.

## The jar has its own JSON reader

An IDE plugin ships with the libraries of its IDE, and a JSON library of another version clashes with them. The format
is small, so the jar reads and writes it itself and depends on JSpecify alone.

## Apache-2.0, since other programs build on it

Programs under other licenses read the list through this library, as through an interface library; so it is
Apache-2.0 rather than the LGPL of Porelo's other libraries.
