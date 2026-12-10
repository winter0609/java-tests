<!-- Modified from the upstream README for the personal Java QA adaptation. -->
# 瑞宠云 · 宠物医疗管理平台

代码仓库：[winter0609/java-tests](https://github.com/winter0609/java-tests)。

面向宠物诊疗业务，提供客户档案、宠物登记、诊疗记录、兽医及基础资料管理接口。本仓库包含业务后端和配套 Java 接口与集成测试。

项目基于开源系统进行测试改造，业务来源与改动范围见 [UPSTREAM.md](UPSTREAM.md)，许可证为 [Apache 2.0](LICENSE.txt)。

## 已实现内容

- 使用 JUnit 5、REST Assured 和 Spring Boot 随机端口执行真实 HTTP 请求，覆盖认证、控制器、Service 与持久化层。
- 客户建档—宠物登记—添加就诊记录—查询关联数据—更新—删除的完整链路，并用 JdbcTemplate 核对字段、日期、外键和删除结果。
- 匿名／禁用账号、角色权限矩阵，必填、长度、格式边界及无效更新保护。
- 测试前后重建专用内存库数据，检查恢复后的记录数；业务场景无执行顺序依赖。
- Allure 结果、当前轮次 JSON 指标和 CSV 用例清单；测试设施自检与业务用例分开统计。
- 已复现问题单独保留正确预期，不将预期改成错误返回以获得通过。

## 技术栈与运行要求

测试：Java 17 / Maven / JUnit 5 / REST Assured / AssertJ / Allure / JdbcTemplate / GitHub Actions。

被测系统：Spring Boot 3.4 / Spring Security / Spring Data JPA；本轮实际验证使用 HSQLDB 内存库。MySQL 是上游支持的数据库，目前没有执行本改造版的 MySQL 兼容性测试。

需要 JDK 17 和 Maven 3.6.3 或更高版本。先确认 `java -version` 与 `mvn -version` 都指向 Java 17；Maven 首次运行需下载依赖。测试不需要安装数据库或 Docker，也不需要启动额外业务服务。

Windows 如果默认 Java 仍是 8，可在当前 PowerShell 会话设置 JDK 17 目录（下面是示例路径，需改为实际安装位置）：

```powershell
$env:JAVA_HOME = "C:\tools\jdk17"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
mvn -version
```

## 运行

在仓库根目录执行：

```shell
mvn -B -ntp -Pqa test
```

这会启动本机随机端口服务并执行新增的稳定回归，默认排除已确认失败的 `defect` 标签。它不是“所有业务场景全部通过”的声明。

按类型执行：

```shell
mvn -Pqa -Dgroups=smoke test
mvn -Pqa -Dgroups=authorization test
mvn -Pqa -Dgroups=validation test
mvn -Pqa -Dgroups=business test
```

单独复现已知问题，未修复时命令应返回失败：

```shell
mvn -B -ntp -Pqa -Dgroups=defect -Dqa.excludedGroups=none -Dqa.evidence.directory=target/qa-defect-evidence -Dqa.allure.directory=target/qa-defect-allure-results -Dqa.reports.directory=target/qa-defect-surefire-reports test
```

执行原项目基线测试：

```shell
mvn -B -ntp test
```

新增测试由 `qa` profile 启用；原项目基线不计为个人新增测试。两组测试分别编译至 `target/qa-test-classes` 与 `target/upstream-test-classes`，避免切换 profile 时监听器、资源和测试类残留干扰。

## 执行结果与报告

- `target/qa-evidence/metrics.json`：本次选中并实际执行的结果，包含逐类、业务／设施分层统计和耗时。
- `target/qa-evidence/cases.csv`：本次执行的用例清单与结果。
- `target/qa-allure-results/`：Allure 原始结果，可用另行安装的 Allure CLI 执行 `allure serve target/qa-allure-results` 查看；CLI 本轮未安装，结果生成已验证。
- `target/qa-surefire-reports/`：本机排错使用的 Maven 原始报告，可能包含本机路径，不作为便携证据发布。
- `docs/evidence/`：经核对后留档的执行摘要与用例清单；不会随每次运行自动更新。

指标仅来自本次 JUnit 执行，不从历史 XML 累加。Allure 目录在多次本地运行后可能累积记录，展示某次结果前应选择该轮专用输出目录；准确计数以该轮 JSON 和 Surefire 汇总为准。便携 JSON 不保存响应体、认证信息或本机路径；Allure 的主机／线程标签与断言堆栈在生成后移除。

测试结果见 [验证记录](verification.md)，问题详情见 [缺陷记录](docs/defects.md)，设计依据见 [测试方案](docs/test-plan.md)，简历用稿见 [项目经历](docs/resume.md)。

## 目录

```text
src/main/                 上游业务系统
src/test/                 上游已有测试
quality-tests/            个人新增 Java 测试、数据与执行证据监听器
docs/                     测试方案、缺陷、验证留档与简历用稿
pom.xml                   qa profile 及测试依赖
.github/workflows/        稳定回归、可选缺陷复现及结果归档
```

## 范围与数据约束

测试客户端只连接本轮应用的回环地址，数据重建前检查数据库地址固定为 `jdbc:hsqldb:mem:quality`。内存账号和数据均为合成测试夹具，不应拷贝到生产部署。

当前成果为本地接口与集成测试验证，业务问题修复和生产部署尚未实施。
