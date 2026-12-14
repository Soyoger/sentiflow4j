# 贡献指南

[English](CONTRIBUTING.md) | [简体中文](CONTRIBUTING.zh-CN.md)

感谢你愿意花时间参与贡献。

## 环境要求

JDK 21 或更高版本，以及较新的 Maven 3.x。库本身运行时零依赖；示例模块会引入 log4j 与 OpenAI Java 客户端。

## 仓库结构

```
sentiflow4j/   库模块 —— 发布坐标 io.github.soyoger:sentiflow4j
examples/      可运行示例 —— 不发布
docs/          双语 MkDocs 文档站
hooks/         改写跨语言链接的 MkDocs hook
```

## 构建与测试

所有命令都在仓库根目录执行：

```bash
mvn test                  # 运行全部测试
mvn package               # 构建 jar
mvn install -DskipTests   # 把库装进本地仓库，示例模块才能引用
mvn -pl examples exec:java                          # 运行默认示例（en.DefaultStrategy）
mvn -pl examples exec:java@zh                       # 运行中文示例
mvn -pl examples exec:java -Dexec.mainClass=<完整类名>  # 运行任意示例
```

## 切分规则必须与 Python 参考实现保持一致

SentiFlow4J 是 [SentiFlow](https://github.com/Soyoger/sentiflow) 的逐行移植：相同的输入与分块方式应当得到相同的分段。
如果改动会影响切分行为：

- 在 PR 里说明改了哪条规则、为什么改，并附上 Python 侧对应变更的链接（如果有）；
- 补测试固定新行为，同时覆盖原本切法不同的用例；
- 有意偏离 Python 参考实现的地方必须写明 —— 静默分叉是本项目唯一不能接受的事。

## 测试

任何行为变更都要有测试。PR 评审前 `mvn test` 必须通过。

## 代码风格

- Java 21，四空格缩进，不使用 Tab。
- 规则对象（`Strategy`、`WindowStrategy`）保持不可变，通过 builder 构造。
- 公共 API 变更需要补 Javadoc，并同步更新中英文 README 与 `docs/`。
- 保持库零依赖；新依赖只能加在示例模块。

## 提交信息

遵循 [Conventional Commits](https://www.conventionalcommits.org/zh-hans/v1.0.0/)：`feat:`、`fix:`、`docs:`、
`refactor:`、`test:`、`chore:`。

## Pull Request

- 一个 PR 只做一件事。
- CI 必须通过。
- 在 `CHANGELOG.md` 与 `CHANGELOG.zh-CN.md` 的 `未发布` 小节记录变更。
- 改过 `docs/` 的话，跑一遍 `python -m mkdocs build --strict` 并确认通过。

## 问题反馈

- 缺陷与需求：按对应模板提 issue。
- 安全问题：请按 [SECURITY.zh-CN.md](SECURITY.zh-CN.md) 处理，不要开公开 issue。
- 行为准则相关：见 [CODE_OF_CONDUCT.zh-CN.md](CODE_OF_CONDUCT.zh-CN.md)。
