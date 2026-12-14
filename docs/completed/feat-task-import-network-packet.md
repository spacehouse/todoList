# 设计方案：任务导入网络包（客户端 → 服务端）

> 状态：✅ 已完成（2026-11-29 在 1.20.1 主线完成并实机 PASS；2026-12-14 完成其余八分支同步）
> 对应 TODO.md 条目：「已完成」区「任务导入网络包（客户端 → 服务端）」
> 关联：`docs/completed/feat-task-import-format.md`（导入格式 v1 契约）、
> 附属仓库 `docs/in-progress/feat-jei-addon.md` §8（三个结构性问题的发现来源）、
> 附属仓库 `ROADMAP.md` §0 决策 5（投递通道改走主模组网络包）

## 0. 需求准入三问（评审记录，2026-11-29）

### 1. 用户故事

- 作为安装了 JEI 附属（或任意客户端集成）的玩家，我想在配方界面点「生成待办任务」时
  让任务 JSON 直接从客户端发给服务端落库，以便在**非作弊单人世界、专用服务器、局域网客机**
  这些拿不到 OP 命令权限或服务端读不到客户端文件的环境里也能一键生成任务。
- 场景描述：玩家在非作弊单人世界（`commandAccessMode=OP_ONLY`，玩家不是 OP）打开 JEI 配方界面，
  按附属按钮 → 客户端把导入 JSON 通过 `todolist:import_tasks` 发给服务端 → 服务端复用
  `TaskImporter` 校验并写入该玩家的个人任务桶 → 回执包返回成功与计数 → HUD / 待办界面
  立即出现导入的任务树。
- 需求来源：
  - [x] 自己遇到的真实痛点（2026-11-29 JEI 附属代码走查与实机确认的三个结构性问题：
    ① `/todo import` 默认 `OP_ONLY`，非作弊单人世界不可用；② 命令在服务端按服务端游戏目录
    解析文件，专用服与局域网客机读不到客户端文件；③ 直通通道只有聊天栏回显。
    见附属仓库 `docs/in-progress/feat-jei-addon.md` §8）
  - [ ] 社区反馈（暂无）

### 2. 验证方案

- 验收标准（“离线 ✓” 表示有自动化用例覆盖，“实机”需进游戏确认）：
  - [x] 离线 ✓ 请求/回执编解码往返；短请求走单包、长请求走分块并在服务端重组
  - [x] 离线 ✓ 非 OP 玩家（`OP_ONLY` 模式、`operator=false`）经网络包入口成功导入，不依赖命令权限
  - [x] 离线 ✓ 服务端落库：任务数、父子关系、触发器、创建者、目标项目归属正确
  - [x] 离线 ✓ 项目选择器：ID / 名称精确匹配成功；不存在 → `project_not_found`；
        团队项目 → `project_not_personal`；他人个人项目 → `project_not_allowed`
  - [x] 离线 ✓ 失败回执：字段校验失败聚合明细、文档级错误码、存储失败码；失败不落库
  - [x] 离线 ✓ 恶意/损坏请求被丢弃且不影响玩家数据（长度上限、非法包）
  - [x] 离线 ✓ `/todo import` 命令路径行为不回归（现有导入集成用例全过）
  - [x] 实机 ✓ 真实服务端 selftest 场景 `import-json` 通过（Fabric / Forge，真实玩家 + 真实 H2）
  - [x] 实机 ✓ Fabric / Forge 客户端可正常启动、加入服务器（新通道注册不崩）
  - [ ] 实机 客户端 → 服务端真实跨端发送（由 JEI 附属切换投递通道后验证；本轮以
        服务端入口 + 编解码自动化覆盖）
- 实机验证路径：1.20.1 fabric / forge 实例启动 → `/todo selftest run import-json` → 断言
  `[CMD][CASE ][PASS] selftest.import-json`；再用客户端连接专用服确认无通道注册异常。
- 离线可覆盖部分：编解码、分块重组、项目解析与权限校验、落库与回执、命令重构回归——
  全部进 `:common:check`，不占实机时间。

### 3. 投入上限

- 生产代码预估：新增 3 个类约 450 行（服务入口 + 网络包 + 客户端 API），改动约 150 行
  （命令类、两端注册器、两端客户端包处理、语言文件）
- 时间预算：1 个工作日内完成离线验证；实机随统一冒烟流程
- 触发冻结的条件：协议需要随导入格式 v2 变化才能成立；或分块通道必须改动既有团队任务
  分块语义（`TaskPacketChunking`）才能复用

### 4. 状态流转

- 当前状态：experimental（协议层基础设施，先于附属切换）
- 转正条件：JEI 附属完成投递通道切换并在非作弊单人 / 专用服场景实机使用后转正
- 归档：完成后回填 TODO.md 条目位置与本文档链接

## 1. 范围与非目标

**做**：

1. 客户端 → 服务端导入请求包（单包 + 分块两条通道），服务端复用 `TaskImporter` 从 **JSON 文本**落库。
2. 服务端 → 客户端结果回执包（成功计数 / 失败码 / 字段级错误明细）。
3. 把 `executeTaskImport` 的项目解析与落库逻辑抽成公共入口 `TaskImportService`，
   命令、网络包（以及后续团队任务导入）共用。
4. 客户端集成 API `ClientImportSupport`（供 JEI 附属等外部模组调用），含回执监听。
5. 两端网络通道注册（Fabric / Forge）、离线测试与真实服务端 selftest 场景。

**不做（本轮）**：

- 主模组自己的导入 GUI / 客户端命令——触发入口由 JEI 附属承载（需求来源）。
- 团队任务导入——格式 v1 只支持个人任务；协议不携带作用域字段，服务端按文档内容
  与服务端校验决定，v2 增加团队导入时协议不变。
- 导入限流 / 配额——沿用现有 GUI 网络包语义（客户端随时可整表提交个人任务），
  仅保留文档级上限（5 MiB、500 条）。
- 修改 `TaskPacketChunking` 的分块语义——直接复用其分片格式与累积器。

## 2. 协议

### 2.1 通道

| 通道 | 方向 | 用途 |
|---|---|---|
| `todolist:import_tasks` | 客户端 → 服务端 | 短请求（编码后 ≤ 28000 字节，与团队任务单包阈值一致） |
| `todolist:import_tasks_chunked` | 客户端 → 服务端 | 长请求分片（复用 `TaskPacketChunking` 的分片格式与会话累积器） |
| `todolist:import_tasks_result` | 服务端 → 客户端 | 结果回执 |

请求与回执都不含“个人 / 团队”“格式版本”字段：格式版本由 JSON 文档自身的
`formatVersion` 决定，作用域由文档内容与服务端校验决定——导入格式升到 v2 时协议不变。

### 2.2 请求负载（`ImportRequest`）

```
String  projectSelector   // 空串 = 不指定（服务端按激活项目/默认个人项目解析）
VarInt  jsonBytes.length
byte[]  jsonBytes         // UTF-8 导入文档原文
```

- `projectSelector` 语义与 `/todo import <file> [项目]` 的第二个参数一致：先按项目 ID
  精确匹配，再按名称精确匹配；空串走“激活的个人项目 → 默认个人项目 → 未分组”。
- `jsonBytes` 上限为 `TaskImporter.MAX_FILE_BYTES`（5 MiB），与文件导入一致；
  超出即视为损坏包丢弃。
- 编码后 ≤ `TaskPacketChunking.MAX_CHUNK_BYTES`（28000 字节）走单包，否则按
  `TaskPacketChunking` 分片（每片 ≤ 28000 字节，最多 256 片 ≈ 7.1 MiB，覆盖 5 MiB 上限）。

### 2.3 回执负载（`Receipt`）

```
boolean success
String  code              // 机器可读结果码，见下表
String  projectId         // 实际落库的目标项目 ID；未分组为空串
VarInt  total             // 导入任务总数（失败为 0）
VarInt  parentCount       // 顶层任务数
VarInt  subtaskCount      // 子任务数
VarInt  errorCount
String[] errors           // 技术格式错误明细（面向 JSON 生产者排错，最多 6 条）
```

结果码：

| code | 含义 |
|---|---|
| `ok` | 成功 |
| `format` / `empty` / `too_many` / `too_large` | 文档级错误（沿用 `TaskImporter.Result.ERROR_*`） |
| `validation_failed` | 字段级校验失败，明细见 `errors` |
| `project_not_found` | 项目选择器未命中 |
| `project_not_personal` | 目标是团队项目（v1 仅个人） |
| `project_not_allowed` | 目标个人项目属于其他玩家 |
| `storage_failed` / `storage_unavailable` | 落库失败 / 存储维护中 |
| `parse_failed` | 解析器未预见的运行时异常（最后防线） |
| `invalid_request` | 请求缺少玩家上下文等非法调用 |

回执只携带结果码与技术明细，不携带本地化文案：文案由调用方（附属 / 主模组日志）
按 code 自行映射，避免协议绑定语言文件。

### 2.4 权限语义

- **不经命令权限**：网络包入口不检查 `commandAccessMode` / OP 等级，与现有 GUI 网络包
  （`replace_tasks` 等整表保存个人任务）一致——任何玩家都能写自己的个人任务桶。
- 服务端仍做归属校验：解析出的任务强制 `Scope.PERSONAL`，创建者强制为发包玩家；
  显式指定的项目必须是**发包玩家可绑定的个人项目**（无主或本人所有），团队项目拒绝。
- 维护锁 / 存储不可用时按 `storage_unavailable` / `storage_failed` 回执，不落库。
- **Forge 未发布单人世界**：`ForgeNetworkBridge.canSend` 沿用团队包的保守判定，对本地未发布服
  一律返回 false；导入通道通过新增的 `ForgeNetworkBridge.isLocalServerPresent()` 放行本地集成服
  （同一 JVM、同一份模组代码，服务端必然已注册通道，`sendToServer` 直发本地连接），
  避免 Forge 非作弊单人世界只能回退命令通道。该放行只用于导入通道，不改变团队包语义。

## 3. 服务端落库入口（`TaskImportService`）

`executeTaskImport` 的以下逻辑抽到 `com.todolist.importer.TaskImportService`：

| 逻辑 | 原位置 | 现位置 |
|---|---|---|
| 默认项目解析（激活项目 → 默认个人项目） | `CommandBootstrap#resolveProjectIdForCommandTaskAdd` | `TaskImportService#resolveDefaultProjectId` |
| 项目选择器解析（ID → 名称） | `CommandBootstrap#resolveImportProject` | `TaskImportService#resolveProject(selector, player)` |
| 个人项目归属判定 | `CommandBootstrap#isProjectBindableForPlayer` | `TaskImportService#isProjectBindable` |
| 解析 + 校验 + 读取/追加/写回个人任务桶 | `CommandBootstrap#executeTaskImport` | `TaskImportService#importJson` / `#importFile` |

命令层只保留：命令权限检查、文件路径解析（游戏目录 + `config/todolist/imports/`）、
结果到语言键的映射。网络包层只保留：读包、调服务、写回执、成功后全量同步个人任务。

导入结果结构 `ImportResult` 携带：状态枚举、目标项目 ID、`TaskImporter.Result`
（文档级错误 / 字段级错误明细）、总数 / 子任务数、存储异常（供命令层区分
“存储维护中”与“普通失败”）。

**命令路径的行为变化**：显式指定项目时新增归属校验——他人个人项目现在返回
`project_not_allowed`（新增语言键 `command.todolist.import.project_not_allowed`），
与网络包路径统一；名称选择器在跨玩家重名时优先返回当前玩家可绑定的同名项目。
这是收紧而非放宽，避免普通玩家把任务写进他人项目。

## 4. 验证记录

### 4.1 离线（2026-11-29）

- `.\build-local-17.bat :common:check --offline`：**BUILD SUCCESSFUL**（27 个测试组全 PASS）。
- 新增 `taskImportPacketTest`（`TaskImportPacketIntegrationTestMain`）9 个用例全 PASS：
  非 OP 导入、分块重组、激活项目回落、他人项目拒绝、团队项目拒绝、字段校验回执、
  畸形包丢弃、客户端按负载选通道、回执分发。
- `commandSystemTest` 全 PASS，含新增命令用例 `shouldRejectImportIntoOtherPlayersPersonalProject`；
  既有 11 个导入集成用例无回归（成功 / 文件缺失 / 语法错误 / 空列表 / 字段错误 / 指定项目 ID / 名称 / 团队）。
- `.\build-local-17.bat build --offline`：Fabric / Forge 发布 jar 构建成功，
  `h2JarContentCheck` / `tripletSampleCheck` 通过。

### 4.2 实机（2026-11-29，最终产物）

| 平台 | 实例 | selftest | `selftest.import-json` | 数据回基线 |
|---|---|---|---|---|
| Fabric | `1.20.1-Fabric 0.19.5` | `pass=17 fail=0 total=17 mode=player` | PASS（28–64 ms） | 89/16/89 逐字节一致，残留 0 |
| Forge | `1.20.1-Forge_47.2.0` | `pass=17 fail=0 total=17 mode=player` | PASS（121–125 ms） | 1120/7/1120 逐字节一致，残留 0 |

- 最终产物指纹：fabric `f7b16db728d9f6741e7b…`、forge `3e8b52d504c2ab902ce0…`。
- 复验说明：首轮构建后调整了名称解析与无用 getter，重建后重新执行
  `:common:check` + 两端全量 selftest；随后为 Forge 未发布单人补了本地集成服放行，
  Forge 再次重建并复跑 17/17（Fabric 产物哈希未变，沿用上一轮结果）。数据均来自最终产物。
- `server.execute` 在真实服务端命令线程**不是同步执行**（自检探针「同步已跑=false」，
  延迟约 80 ms），因此 `selftest.import-json` 直接调用 `TaskImportService.importJson`
  （网络包处理器的同一落库入口）；网络包处理器本身仍按现有包模式用 `server.execute` 切线程。
- 冒烟报告与证据：`dev/smoke-reports/20261129-import-packet/`。

### 4.3 尚未覆盖

- **真实客户端 → 服务端网络传输**：主模组没有自己的导入 GUI / 客户端命令，触发入口由
  JEI 附属承载，而附属 0.1.0 仍走 `/todo import` 命令通道。编解码、分块、服务端处理已由
  `taskImportPacketTest` 与服务端 selftest 覆盖；真实跨端发送待附属切换投递通道后补验
  （切换时只需调用 `ClientImportSupport.requestImport(json, projectSelector)` 并监听
  `addReceiptListener`）。Forge 未发布单人已通过 `isLocalServerPresent` 放行，但同样
  缺少真实发送样本（附属当前仅有 Fabric 构建）。
- 专用服 / 局域网客机端的真实连接（服务端视角与单人集成服同为 `PLAYER_PERSONAL` 桶，
  逻辑一致，未单独起服）。
- 团队导入已在此协议上落地（文档 `scope=team`，协议不变，见
  `feat-team-task-import.md`）；其命令路径已在发布局域网实测，网络包路径同样待附属切换后补验。
