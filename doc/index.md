# Porelo Connections

> **Just hatched.** Interfaces, formats and even the purpose may change any day. Use it only to try ideas, never to
> build on.

One list of the Porelo daemons a person's programs reach, kept in one file that every such program reads and writes
the same way.

- **Three kinds of connection**: a local socket, a host reached over SSH, and a WSL distribution on Windows.
- **One place**: `porelo-connections/connections.json` in the person's configuration folder on Linux and Windows.
- **Kept whole**: a program writes back every entry and field it read, the ones it does not know included.
- **Held to cases**: a reader in any language is held to the good and bad cases that ship with the schema.

Reading the list in Java:

```java
ConnectionsPlace place = ConnectionsPlace.of(System.getenv(), Path.of(System.getProperty("user.home")),
        OperatingSystem.LINUX);
ConnectionList list = ConnectionsFile.read(place.list());
list.connections().forEach(c -> System.out.println(c.name() + " " + c.kind().word()));
```

## How to install it

The library is a Maven dependency. No release is published yet: each change on the main branch publishes
`0.1.0-SNAPSHOT` to Maven Central's snapshot repository:

```xml
<dependency>
    <groupId>org.fuin.porelo</groupId>
    <artifactId>porelo-connections</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

It needs Java 25 and brings only JSpecify with it. A list that breaks a rule is refused with a
`ConnectionListException` whose words name the entry and the field, never a value.

## A short technical overview

- **The format, the schema and the cases are the contract**; the Java reader is one reader of it.
- What holds and why is in the [decisions](decisions.md).
