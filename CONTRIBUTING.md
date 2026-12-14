# Contributing

[English](CONTRIBUTING.md) | [简体中文](CONTRIBUTING.zh-CN.md)

Thanks for taking the time to contribute.

## Requirements

JDK 21 or newer, and a recent Maven 3.x. The library itself has no runtime dependencies; the examples module pulls in
log4j and the OpenAI Java client.

## Repository layout

```
sentiflow4j/   the library — published as io.github.soyoger:sentiflow4j
examples/      runnable demos — never published
docs/          bilingual MkDocs site
hooks/         MkDocs hook that rewrites cross-language links
```

## Build and test

Run everything from the repository root:

```bash
mvn test                  # run the test suite
mvn package               # build the jars
mvn install -DskipTests   # install the library locally so the examples module can resolve it
mvn -pl examples exec:java                          # run the default demo (en.DefaultStrategy)
mvn -pl examples exec:java@zh                       # run the Chinese demo
mvn -pl examples exec:java -Dexec.mainClass=<FQCN>  # run any demo
```

## Splitting rules must stay aligned with the Python reference

SentiFlow4J is a line-by-line port of [SentiFlow](https://github.com/Soyoger/sentiflow): the same input and chunking are
expected to produce the same segments. If a change alters splitting behaviour:

- say in the pull request which rule changed and why, and link the corresponding Python-side change if there is one;
- add tests that pin the new behaviour, including the cases that used to split differently;
- note any deliberate deviation from the Python reference explicitly — silent divergence is the one thing this project
  cannot accept.

## Tests

Every behaviour change needs a test. `mvn test` must pass before a pull request is reviewed.

## Code style

- Java 21, four-space indentation, no tabs.
- Rule objects (`Strategy`, `WindowStrategy`) stay immutable and are built through builders.
- Public API changes need Javadoc, plus README and `docs/` updates in both languages.
- Keep the library dependency-free; new dependencies belong in the examples module.

## Commit messages

Follow [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/): `feat:`, `fix:`, `docs:`, `refactor:`,
`test:`, `chore:`.

## Pull requests

- One topic per pull request.
- CI must pass.
- Update `CHANGELOG.md` and `CHANGELOG.zh-CN.md` under `Unreleased`.
- If you touched `docs/`, run `python -m mkdocs build --strict` and make sure it passes.

## Reporting problems

- Bugs and feature ideas: open an issue with the matching template.
- Security problems: follow [SECURITY.md](SECURITY.md) instead of opening a public issue.
- Conduct concerns: see [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md).
