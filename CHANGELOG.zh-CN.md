# 更新日志

本文件记录本项目所有值得注意的变更，格式遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，
版本号遵循[语义化版本](https://semver.org/lang/zh-CN/)。

[English](CHANGELOG.md) | [简体中文](CHANGELOG.zh-CN.md)

## [未发布]

## [1.0.0] - 2026-12-14

首个版本：SentiFlow4J 是 Python 参考实现 [SentiFlow](https://github.com/Soyoger/sentiflow) 的 Java 移植，
把大模型流式返回的 token 切成完整句子。

已发布到 [Maven Central](https://central.sonatype.com/artifact/io.github.soyoger/sentiflow4j)，
坐标 `io.github.soyoger:sentiflow4j:1.0.0`。

### 新增

- 十套内置策略预设，覆盖默认、标准、Markdown、TTS 与四种窗口策略。
- 句子边界保护：缩写、小数与千分位、有序列表、URL、括号与引号配对，不在代码块内切分。
- 流式 API：`SentenceStream`、`MarkdownStream`、`AsyncStreams`、`Sentences`，以及可独立使用的 `StreamingSplitEngine`。
- 不可变规则集 `Strategy` / `WindowStrategy`，支持字符、token、时间三种窗口阈值与可插拔 `TokenCounter`。
- 中英文语言配置与纯文本 / Markdown 格式注册表，均可扩展。
- 完整的流生命周期与错误状态，配套九个领域异常。
- Java 21，运行时零依赖。
- 独立的 `examples` 示例模块与 MkDocs 双语文档站。

[未发布]: https://github.com/Soyoger/sentiflow4j/compare/v1.0.0...HEAD
[1.0.0]: https://github.com/Soyoger/sentiflow4j/releases/tag/v1.0.0
