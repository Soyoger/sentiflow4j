# Changelog

All notable changes to this project are documented in this file. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to
[Semantic Versioning](https://semver.org/spec/v2.0.0.html).

[English](CHANGELOG.md) | [简体中文](CHANGELOG.zh-CN.md)

## [Unreleased]

## [1.0.0] - 2026-12-14

First release: SentiFlow4J is a Java port of the Python reference
[SentiFlow](https://github.com/Soyoger/sentiflow) and splits streaming LLM token output into complete sentences.

Published to [Maven Central](https://central.sonatype.com/artifact/io.github.soyoger/sentiflow4j) as
`io.github.soyoger:sentiflow4j:1.0.0`.

### Added

- Ten built-in strategy presets covering default, standard, Markdown, TTS, and four window strategies.
- Sentence-boundary protection: abbreviations, decimal and thousand separators, ordered lists, URLs, bracket and quote
  pairing, and no cuts inside code blocks.
- Streaming API: `SentenceStream`, `MarkdownStream`, `AsyncStreams`, `Sentences`, plus `StreamingSplitEngine` for
  standalone use.
- Immutable rule sets `Strategy` / `WindowStrategy` with character, token, and time window thresholds and a pluggable
  `TokenCounter`.
- Extensible English and Chinese language profiles plus plain-text and Markdown format registries.
- Full stream lifecycle and error states, with nine domain exceptions.
- Zero runtime dependencies on Java 21.
- A separate `examples` module and a bilingual MkDocs documentation site.

[Unreleased]: https://github.com/Soyoger/sentiflow4j/compare/v1.0.0...HEAD
[1.0.0]: https://github.com/Soyoger/sentiflow4j/releases/tag/v1.0.0
