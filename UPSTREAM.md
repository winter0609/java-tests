# 项目来源与个人改造范围

本项目的被测业务系统来自 [Spring Petclinic REST](https://github.com/spring-petclinic/spring-petclinic-rest)。

- 基础版本：`v3.4.0`。
- 上游提交：`26a80b7a510af1fda0acdfb45d65aa480bdb7607`。
- 许可证：[Apache License 2.0](LICENSE.txt)。
- 原项目说明：[上游 README 留档](docs/upstream-readme.md)。

本次改造名称为“瑞宠云 · 宠物医疗管理平台”，Maven 构件名为 `ruichong-cloud-api`。个人贡献集中在 `quality-tests/` 中新增的真实 HTTP 集成测试、隔离测试数据、数据库字段核验、执行证据，以及 CI 和测试文档。原业务逻辑和 `src/test/` 测试保留上游归属。

已修改的上游文件为 `pom.xml`、`readme.md`、`.gitignore`、`.github/workflows/maven-build.yml`，以及以下产品展示配置，相应文件已注明改动：

- `src/main/resources/application.properties`：增加应用名。
- `src/main/resources/openapi.yml`：替换接口文档标题和描述，接口路径与契约不变。
- `src/main/java/org/springframework/samples/petclinic/config/SwaggerConfig.java`：替换运行时文档标题和描述，移除原维护者联系卡片、旧服务条款文案及默认账号口令提示，保留原版权、作者与许可证声明。

删除上游镜像发布工作流 `.github/workflows/docker-build.yml`，并移除 Maven 中的上游镜像发布插件及配置。旧版说明保留于 `docs/upstream-readme.md`，其中的原名称、联系及构建说明仅供追溯；当前操作以根 README 为准。

Java 包名、入口类、API 上下文和数据库标识延用上游命名，避免仅为展示改名影响已有接口和测试。没有将上游已有测试数量计为个人新增成果，没有将已复现但未修复的问题描述为已完成闭环。产品名称不代表已经部署上线。

公开改造版时保留本文件、`LICENSE.txt` 和仍适用的原版权及作者声明。项目名称仅用于说明个人测试实践，不代表获得 Spring 或上游维护者的认可。
