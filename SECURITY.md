# Security Policy

[English](SECURITY.md) | [简体中文](SECURITY.zh-CN.md)

## Supported versions

| Version | Supported |
|:--------|:----------|
| 1.0.x   | Yes       |

Older versions are not patched; upgrade to the latest release before reporting a problem.

## Reporting a vulnerability

Please do not open a public issue for a security problem.

Use GitHub's private vulnerability reporting instead: open the repository, go to **Security → Report a
vulnerability**. If that entry is not available on the repository, open an issue whose title says only "security" and
ask for a private channel — do not include technical details in the public issue.

Include what you can:

- the affected version and the strategy or preset in use;
- a minimal reproduction (the tokens you fed and what came out);
- the impact you expect, and whether the problem is already public.

We will acknowledge the report, keep you updated while it is being investigated, and credit you in the release notes
unless you prefer to stay anonymous. Please give us a reasonable amount of time to ship a fix before disclosing the
problem publicly.

## Scope

SentiFlow4J splits text into sentences and has no runtime dependencies, so most of its attack surface is text handling:
denial of service through pathological input, and unexpected splitting of untrusted text. The `examples` module talks to
a third-party API and is not part of the published library; problems that only affect the examples are still welcome, but
they are not treated as library vulnerabilities.
