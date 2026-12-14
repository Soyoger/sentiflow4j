# SentiFlow4J 文档

[![Python reference](https://img.shields.io/badge/Python%20reference-SentiFlow-3776AB?style=flat-square&logo=python&logoColor=white)](https://github.com/Soyoger/sentiflow)

[English](../en/index.md) | [简体中文](index.md)

## 阅读顺序

1. [快速开始](quickstart.md)：安装并创建第一条流。
2. [使用指南](guides.md)：选择同步/异步 API、处理 Markdown、配置时间与生命周期。
3. [参考手册](reference.md)：查询类、方法、策略、窗口、枚举和异常的准确签名与默认值。
4. [扩展指南](extending.md)：添加自定义策略、语言和格式解析器。
5. [设计说明](design.md)：理解架构、不变量、取舍与发布要求。

## 各页面职责

| 页面 | 回答的问题 |
| --- | --- |
| 快速开始 | 最小示例怎么运行？ |
| 使用指南 | 如何接入真实应用？ |
| 参考手册 | 准确签名和默认值是什么？ |
| 扩展指南 | 如何在不修改核心的情况下增加能力？ |
| 设计说明 | 为什么 API 这样设计？ |

## 运行状态

流式切分引擎已实现，覆盖纯文本和文档约定的 Markdown 子集。同步与异步门面共享边界、窗口、超时和文本守恒规则。

行为基准是 Python 版 [SentiFlow](https://github.com/Soyoger/sentiflow)：同一份输入在两端应得到相同的切分结果，唯一的语言差异是调用语法。

## 协作文档

根目录提供英文与中文 README：

- [README (中文)](../../README.zh-CN.md)：项目定位、安装与 API 一览。
- [README (English)](../../README.md)：英文原文。
