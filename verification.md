# 本地验证记录

验证日期：2026-12-10（Asia/Shanghai）。被测版本为 Spring Petclinic REST `v3.4.0`，上游提交 `26a80b7a510af1fda0acdfb45d65aa480bdb7607`。运行环境为 Windows、JDK 17、Maven 3.6.3，业务集成测试使用独立 HSQLDB 内存库。

## 实测结果

| 执行范围 | 场景数 | 通过 | 断言失败 | 错误／跳过 | 说明 |
| --- | ---: | ---: | ---: | ---: | --- |
| 上游原有基线 | 180 | 180 | 0 | 0 | 改造前通过；改造后切换回默认 profile 再次通过，不计个人新增成果 |
| 新增稳定业务回归 | 78 | 78 | 0 | 0 | 包括真实 HTTP、权限、参数校验及业务链路 |
| 新增测试设施自检 | 4 | 4 | 0 | 0 | 执行统计正确性，不计业务用例 |
| 新增已知问题复现 | 14 | 0 | 14 | 0 | 正确预期与上游实际行为不一致，命令按预期返回失败 |

个人新增业务场景共 **92 个 = 78 个稳定回归 + 14 个问题复现**。参数化测试按实际调用计数；一个链路中的多个请求不拆成多个用例。14 个失败场景归并为 **3 类问题**，不是 14 个独立缺陷。

最终稳定回归结束于北京时间 20:09:32，JUnit 轮次耗时 **58.16 秒**，共执行 82 个测试（78 个业务 + 4 个设施）；对应 Maven 构建耗时约 **1 分 40 秒**。问题复现轮次耗时 **47.05 秒**。JUnit 轮次包含应用启动及生命周期等成本；这些数值是单次本地执行记录，不是性能基准，也没有人工执行对照，不能据此计算提效比例。

## 执行命令

上游基线：

```shell
mvn -B -ntp test
```

最终稳定回归使用独立 Allure 目录，避免先前执行结果累计：

```shell
mvn -B -ntp -Pqa -Dqa.allure.directory=target/qa-final-allure-results test
```

已知问题复现：

```shell
mvn -B -ntp -Pqa -Dgroups=defect -Dqa.excludedGroups=none -Dqa.evidence.directory=target/qa-defect-evidence -Dqa.allure.directory=target/qa-defect-allure-results -Dqa.reports.directory=target/qa-defect-surefire-reports test
```

稳定回归默认排除 `defect` 标签；问题复现则单独选择该标签。两组都使用实际业务实现，未将失败预期改为上游错误返回，未修改业务代码以获得通过。两种 Maven profile 的测试编译目录分开配置，已验证默认基线与 QA profile 切换后分别通过。

## 留档与核验

- [稳定回归指标](docs/evidence/regression.json)及[逐例清单](docs/evidence/regression-cases.csv)：82 条记录，业务／设施分层计数与 Surefire 汇总一致。
- [问题复现指标](docs/evidence/defects.json)及[逐例清单](docs/evidence/defect-cases.csv)：14 条记录均为断言失败，没有初始化错误、跳过或中止。
- 最终轮次生成 82 份 Allure 测试结果，均为 passed。已检查主机／线程标签和断言堆栈已移除；本轮未安装 Allure CLI，未验证报告页面渲染。
- 便携留档已检查不含本机用户目录或工作区名称。原始 Maven 日志与 Surefire 报告保留在被 Git 忽略的 `target/` 下，不作为公开证据提交。
- 本轮验证时上游业务、原有测试及许可证保留。后续产品名称与文档展示配置改动的范围见 [UPSTREAM.md](UPSTREAM.md)。

## 结论与适用范围

目前可证明个人完成了真实 HTTP 自动化、SQL 数据核验、测试数据恢复、分组回归和问题定位。具体复现、影响及修复验收条件见[问题记录](docs/defects.md)。这 3 类问题尚未修复，也未提交上游。

GitHub Actions 工作流已配置。本文件留档的是本地实测，远端执行结果以仓库 Actions 中对应提交的运行记录为准。本轮没有执行 MySQL 兼容性、压测或生产环境测试，不将开源个人实践表述为公司任职或线上运营经历。

## 产品名称与展示信息清理复核

2026-12-10 完成产品展示名、Maven 构件名、应用名、静态及运行时接口文档的首轮调整。移除接口页面原维护者联系卡片、默认账号口令提示和上游镜像发布配置。许可证、作者声明及来源文档保留。

清理后使用以下命令重新编译并执行稳定回归：

```shell
mvn -B -ntp -Pqa -Dqa.evidence.directory=target/rename-evidence -Dqa.allure.directory=target/rename-allure-results -Dqa.reports.directory=target/rename-surefire-reports test
```

结果为 **82/82 通过**（78 个业务场景 + 4 个设施自检），构建成功。另核对 OpenAPI 除标题和描述外内容与上游一致；原有测试和许可证未改动。此次没有重新执行缺陷组或上游 180 个基线；前述基线及缺陷留档属于改名前的执行记录。

最终选定名称为“瑞宠云 · 宠物医疗管理平台”，构件与应用名为 `ruichong-cloud-api`，同步更新上述展示位置。此次仅替换名称文本，82/82 为首轮信息清理后的回归结果，不代表已对最终名称重新执行整套测试。
