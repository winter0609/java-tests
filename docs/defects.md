# 已复现问题记录

状态：测试侧已复现、业务代码未修复。记录针对 Spring Petclinic REST `v3.4.0`；不代表最新上游仍存在，也未向上游提交 issue。复现使用独立内存数据库与合成账号。

本轮缺陷验证执行 14 个场景、14 个失败，归并为以下 3 类问题。失败是正确预期与实际行为不一致的结果，不等同于 14 个独立缺陷。

## QA-001：全局异常处理将权限和输入问题返回为 500

- 影响：权限不足、异常 JSON 和非法路径参数被归为服务器内部错误，客户端难以区分纠错输入与重试请求，服务端错误统计也会失真。
- 用例：`AuthorizationTest.unauthorizedRoleMatrix` 的 7 组参数、`ownerRoleCannotCreateVeterinaryMetadata`，以及 `RobustnessTest` 中异常 JSON 与 3 组非整数 ID，共 12 个失败场景。
- 复现示例：使用仅有客户管理角色的 `qaowner` 请求 `GET /petclinic/api/vets`。
- 预期：权限不足返回 403。
- 实际：返回 500；同类的非法 JSON 与路径 ID 预期 400、实际 500。
- 定位依据：`ExceptionControllerAdvice.handleGeneralException` 捕获 `Exception` 后统一构造 500，方法权限和输入解析异常缺少对应映射。
- 建议：分别处理 Spring Security 的访问拒绝、请求体解析及参数类型转换异常，保留其业务含义；避免在通用响应中输出内部异常详情。
- 验证修复：12 个现有复现场景应通过，同时保证匿名请求仍返回 401，合法请求仍正常访问。

## QA-002：嵌套就诊接口未核对客户与宠物关系

- 影响：请求路径表达的客户与实际写入的宠物不属于同一关系，可能导致诊疗流程将记录归到非预期宠物。此处角色具有客户管理权限，测试证明的是关联一致性问题，不推断存在租户隔离或身份越权。
- 用例：`RobustnessTest.visitCreationCannotUseAnUnrelatedOwnerInThePath`。
- 前置：通过接口创建新客户并给该客户添加宠物，取得新宠物 ID。
- 复现：向 `/petclinic/api/owners/1/pets/{newPetId}/visits` 提交有效日期和描述；客户 1 存在，但并非该宠物所属客户。
- 预期：按该嵌套资源语义返回 404，且不新增就诊记录。
- 实际：返回 201，接口接受该不匹配关系。首次复现用例在状态码断言处失败，随后执行数据恢复。
- 定位依据：`OwnerRestController.addVisitToOwner` 接收 `ownerId`，但实现仅用 `petId` 构造宠物关联后保存；同控制器的读取接口会核对客户与宠物关系。
- 建议：保存前验证客户存在且宠物属于该客户，并在事务内保证校验与写入一致。
- 验证修复：错误关系不得产生记录，正确关系仍可创建并查询到就诊数据。

## QA-003：电话字段接口契约与持久化约束不一致

- 影响：按接口文档可接受的数据在落库阶段被拒绝，并返回服务器错误；测试和调用方无法只依据接口契约确定有效输入。
- 用例：`RobustnessTest.documentedTelephoneLengthIsConsistentWithPersistenceValidation`。
- 复现：提交其他字段均有效、`telephone` 为 20 位数字的客户建档请求。
- 预期依据：OpenAPI 中 `OwnerFields.telephone` 的 `maxLength` 为 20，模式允许数字；据此预期 201。
- 实际：返回 500。
- 定位依据：`Owner.telephone` 使用 `@Digits(integer = 10, fraction = 0)`，与 OpenAPI 上限 20 不一致。数据库列长度为 20，不是本例被拒绝的长度瓶颈。
- 建议：由业务确认统一的电话规则，再同步接口契约、DTO 与实体校验；无效输入应在请求校验阶段得到清晰的 4xx 响应。
- 验证修复：统一规则内的数据可保存，规则外数据返回预期的客户端错误且不产生记录。

## 执行

```shell
mvn -B -ntp -Pqa -Dgroups=defect -Dqa.excludedGroups=none -Dqa.evidence.directory=target/qa-defect-evidence -Dqa.allure.directory=target/qa-defect-allure-results -Dqa.reports.directory=target/qa-defect-surefire-reports test
```

本版本下该命令预期为失败。正确的修复验收是原断言通过；本轮没有修改被测业务以消除这些问题。便携执行记录见 `docs/evidence/defects.json`。
