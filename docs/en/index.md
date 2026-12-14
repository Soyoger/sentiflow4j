# SentiFlow4J Documentation

[![Python reference](https://img.shields.io/badge/Python%20reference-SentiFlow-3776AB?style=flat-square&logo=python&logoColor=white)](https://github.com/Soyoger/sentiflow)

[English](index.md) | [简体中文](../zh/index.md)

## Reading order

1. [Quickstart](quickstart.md): install and create the first stream.
2. [Guides](guides.md): pick sync/async APIs, handle Markdown, configure timing and lifecycle.
3. [Reference](reference.md): exact signatures and defaults for classes, methods, strategies, windows, enums, and errors.
4. [Extending](extending.md): add custom strategies, languages, and format parsers.
5. [Design](design.md): architecture, invariants, trade-offs, and publishing requirements.

## What each page answers

| Page | Question |
| --- | --- |
| Quickstart | How do I run a minimal example? |
| Guides | How do I wire it into a real application? |
| Reference | What are the exact signatures and defaults? |
| Extending | How do I add capability without touching the core? |
| Design | Why is the API shaped this way? |

## Status

The streaming split engine is implemented for plain text and the documented Markdown subset. Sync and async facades share the same boundary, window, timeout, and text-conservation rules.

The behavioral baseline is the Python project [SentiFlow](https://github.com/Soyoger/sentiflow): the same input should produce the same segments in both languages. Only the call syntax differs.

## Collaboration docs

The repository root carries English and Chinese READMEs:

- [README](../../README.md): positioning, install, API tour (English).
- [README (中文)](../../README.zh-CN.md): Chinese version.
