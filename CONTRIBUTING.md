# Contributing

Changes to porelo-connections follow the project's guide: how an issue is written, how a change is proposed and
reviewed, and what a commit carries. It is one page for every Porelo repository:
[Contributing to Porelo](https://porelo-ai.github.io/porelo-project/contributing/).

## In this repository

- **Building and testing** is as the README's [Building](README.md#building) says: JDK 25, and
  `./mvnw -B -s settings.xml verify` builds the library, runs its tests against every case and the schema with no
  network, and runs the shared checks (`check-actions`, `check-shared`, `check-citations`, `check-readmes`,
  `check-fetches`).
- **A change to the format** changes the schema, the cases and the reader together, and a change that an older
  reader would misread raises the version.
- **Why it is built as it is**: [the decisions](doc/decisions.md).
- **Requirements** are in the repository's [GitHub Issues](https://github.com/porelo-ai/porelo-connections/issues).
