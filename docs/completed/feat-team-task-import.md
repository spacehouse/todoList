# 设计方案：团队项目任务导入（导入格式 v2）

> 状态：✅ 已完成（2026-11-29 立项评审通过并在 1.20.1 主线实施；Fabric / Forge 实机 PASS，2026-12-14 完成其余八分支同步）
> 对应 TODO.md：「已完成」区「团队项目任务导入（导入格式 v2）」
> 关联：`docs/completed/feat-task-import-format.md`（v1 契约：仅导入 / 仅个人）、
> `docs/completed/feat-task-import-network-packet.md`（导入网络包，协议不随 v2 变化）、
> `docs/completed/feat-trigger-completion.md`（团队触发器推进规则）
> 代码位置：`TaskImporter` / `TaskImportService` / `ProjectTaskPermission` / `TaskTriggerService#canPlayerAdvanceByUuid`

## 0. 需求准入三问（评审记录，2026-11-29，已通过）

### 1. 用户故事

- 作为团队项目的项目经理 / 成员，我想把外部生成的任务清单（JEI 附属、AI 生成、手工编写的
  JSON）导入到团队项目，以便团队任务不需要逐条手动创建，所有在线成员能立刻看到同一份任务树。
- 场景描述：团队项目经理在 JEI 配方界面生成「箱子」材料清单，附属附带团队项目选择器 →
  客户端经 `todolist:import_tasks` 把 JSON 发给服务端 → 服务端校验团队成员与创建权限 →
  任务以**未指派**状态落入团队任务桶 → 所有在线成员收到广播 →
  成员在现有「待领取」流程中领取后，触发器才开始按领取人推进。
- 需求来源：
  - [x] 自己的设想（承接导入格式 v1 明确延后的「团队作用域」：v1 只做个人任务，
        见 `feat-task-import-format.md` §1；网络包协议已预留作用域不入协议）
  - [ ] 社区反馈（暂无；按 experimental 口径对待）
  - 说明：JEI 附属 2026-11-28 已拍板「团队 v1 不做」，本项**不是**附属 MVP 的阻塞项，
    优先级由主模组需求池决定。

### 2. 验证方案

- 验收标准（评审通过后逐项勾选）：
- 验收标准（2026-11-29 实施结果；“离线 ✓” 表示有自动化用例覆盖，“实机 ✓” 表示已完成实机）：
  - [x] 离线 ✓ 文档作用域：`scope=team` + 团队项目 → 成功；`scope=personal` + 团队项目 → 拒绝；
        `scope=team` + 个人项目 → 拒绝；缺省 `scope` 按 personal 处理（v1 文档零改动兼容）
  - [x] 离线 ✓ 权限矩阵：项目经理 / 负责人可导入；普通成员仅在 `allowMemberCreate=true` 时可导入；
        非成员拒绝；OP 可导入；拒绝时不落库
  - [x] 离线 ✓ 落库：任务 `Scope.TEAM`、创建者为导入者、`assigneeUuid` 为空、项目归属正确；
        父子关系与 `subtaskSortOrder` 正确
  - [x] 离线 ✓ 同步：保存后广播团队任务（捕获 `TEAM_SYNC_TASKS` 通道与任务数）；大列表复用既有分块通道
  - [x] 实机 ✓ 触发器：未指派团队任务不推进（发布局域网内给 14 黑曜石，HUD 仍 0/14）；
        领取后推进 / 领取人变更清零由既有团队触发器规则覆盖（离线用例）
  - [x] 离线 ✓ 命令与网络包两条路径结果一致；回执携带正确计数 / 结果码 / 错误明细
  - [x] 离线 ✓ 失败原子性：任一字段校验失败整批拒绝，团队桶保持不变
  - [x] 离线 ✓ 并发：导入与团队整表保存都在服务端线程串行（同一入口同步执行）
  - [x] 离线 ✓ `:common:check` 全量通过；selftest 新增 `team-import`；Fabric / Forge 实机 18/18 PASS
  - [ ] **第二客户端实时广播 / 领取**：本轮仅局域网主机单客户端；公共广播负载已由离线用例断言，
        跨客户端可见性待后续双客户端链路补验
- 实机验证路径：
  - **必须用已发布局域网的集成服或专用服**：未发布单人世界里团队项目被显式禁用
    （`CommandBootstrap#isSingleplayerServer` / `ProjectPackets` 同款判定），无法构造真实团队上下文。
  - 推荐链路：局域网主机发布世界 + 第二个客户端加入（或专用服 + 两客户端）→
    在团队项目中执行导入 → 两端 HUD / 待办树一致 → 成员领取后触发器推进。
  - 最低可接受链路：局域网主机单人（已发布）执行导入 + 广播日志 / 客户端截图；
    第二客户端仅验证「导入即时可见」时可延后。
- 离线可覆盖部分：文档解析与作用域交叉校验、权限矩阵、团队桶追加落库、广播负载、
  触发器领取门控、命令 / 网络包回执映射——全部进 `:common:check`，不占实机时间。

### 3. 投入上限

- 生产代码预估：~350–450 行（`TaskImporter` v2 + `TaskImportService` 团队分支 +
  权限辅助抽取 + 回执码 + 语言键），测试与 selftest ~300 行
- 时间预算：1 个工作日内完成离线验证；实机需搭发布局域网 / 专用服双客户端链路
- 触发冻结的条件：
  - 需要引入「文档级 assignee / 按名称解析玩家」等新语义才能成立（超出 v2 最小范围）
  - 实机双人链路无法在本轮搭起来（先冻结在离线完成态，不发布）
  - 预估超限 50%

### 4. 状态流转

- 当前状态：experimental（1.20.1 主线已实现并实机 PASS，2026-12-14 完成其余八分支同步）
- 评审通过与实施：2026-11-29 用户确认按推荐方案通过；同日完成实现、离线全量与两端实机
- experimental 转正条件：拿到真实团队使用反馈（附属 / 服务器管理员实际使用）后转正；
  长期无反馈的到期处理在转正评审时再定

## 1. 实施前的现状与缺口（代码实锤，已解决）

| 环节 | 现状 | 影响 |
|---|---|---|
| 导入格式 v1 | `TaskImporter.convert` 硬编码 `task.setScope(Task.Scope.PERSONAL)` | 导入任务无法成为团队任务 |
| 服务层 | `TaskImportService.resolveTargetProject` 对团队项目返回 `PROJECT_NOT_PERSONAL` | 命令与网络包都拒绝团队项目 |
| 个人落库 | `loadPersonalTasks` → `savePersonalTasks` → `syncTasksToPlayer` | 不写团队桶、不广播 |
| 协议 | `ImportRequest` 只有 JSON + 项目选择器，无作用域字段 | v2 不需要改协议（仅服务端/解析器分流） |
| 团队任务创建 | `/todo task add` 已支持团队项目：`Scope.TEAM` + 追加 + `saveTeamTasks` + `broadcastTeamTasks` | 导入可复用同一落库/同步模式 |
| 团队权限 | `CommandBootstrap#canAddTaskToProject`：项目经理 / 负责人；成员按 `allowMemberCreate`；OP | 可抽为共享判定 |
| 团队触发器 | `TaskTriggerService#canPlayerAdvanceByUuid`：团队任务必须已指派给该玩家 | 未指派的导入任务不会自动推进 |
| 单人限制 | 未发布单人世界里团队项目不可见 / 不可创建 / 不可选中 | 团队导入实机必须用发布局域网或专用服 |

## 2. 决策点（2026-11-29 用户确认：按推荐方案通过）

| # | 决策 | 推荐方案 | 备选 / 说明 |
|---|---|---|---|
| 1 | 作用域声明位置 | 文档顶层 `"scope": "personal" \| "team"`，缺省 `personal` | 不引入字段、按目标项目类型推断：更省事但丢失文档意图，且与 TODO「由文档内容与服务端校验决定」不符 |
| 2 | 导入权限 | 复用 `canAddTaskToProject`：项目经理 / 负责人 / OP；成员按 `allowMemberCreate` | 仅项目经理 / 负责人可导入：更保守，但会挡住允许成员建任务的团队 |
| 3 | 指派语义 | 默认**未指派**（与 `/todo task add` 团队行为一致）；领取走现有流程 | 自动指派给导入者：跳过「创建 → 领取」，且触发器立即对导入者生效，语义变化大；文档级 `assignee` 字段留待 v2.1 |
| 4 | 目标项目 | 团队导入必须显式指定团队项目；未指定 → `project_required` | 复用「默认团队项目」：当前没有按玩家维度的默认团队项目，且容易误导入 |
| 5 | 回执码 | 复用 `project_not_allowed` 表示无权限；新增 `scope_mismatch`、`project_required` | `project_not_team` 与 `project_not_personal` 对称，也可作为显式码 |
| 6 | 失败粒度 | 整批原子：权限 / 作用域 / 字段任一失败都不落库 | 部分导入：与 v1 原子性契约冲突，不推荐 |

## 3. 实现方案（草案）

### 3.1 格式 v2

```json
{
  "formatVersion": 2,
  "scope": "team",
  "tasks": [
    { "id": "gear", "title": "准备下界装备", "trigger": { "type": "ITEM_COLLECT", "target": "minecraft:obsidian", "targetCount": 14 } },
    { "title": "收集打火石", "parentId": "gear" }
  ]
}
```

- `scope` 可选，缺省 `personal`；v1 文档（`formatVersion: 1` + 无 scope）继续按个人任务解析。
- `scope=team` 时，服务端要求目标项目是团队项目且当前玩家有创建权限；`scope=personal` 禁止团队项目。
- 不新增 `assignee` 字段（见决策 3）。

### 3.2 解析器（TaskImporter，已实现）

- `TaskImportModels.Document` 增加 `scope` 字段；`SUPPORTED_FORMAT_VERSION` 升 2，
  `MIN_SUPPORTED_FORMAT_VERSION = 1`（v1 文档继续可用）。
- `convert(...)` 增加 `Task.Scope` 参数，按文档作用域设置 `Task.Scope`；团队任务
  `assigneeUuid` 留空。`ImportContext` 保持 `creatorUuid + projectId` 不变。
- 严格校验：v1 文档出现 `scope` → 格式错误（提示需要 formatVersion 2）；v2 非法 scope →
  格式错误；缺省 scope → PERSONAL。

### 3.3 服务层（TaskImportService，已实现）

- 项目解析分两步：先解析目标项目候选（不校验作用域），文档解析成功后再做
  「文档作用域 × 目标项目作用域 × 玩家权限」三向校验：
  - 个人文档 + 团队项目 → `project_not_personal`（保留 v1 反馈语义）
  - 团队文档 + 个人项目 → `scope_mismatch`
  - 团队文档 + 未指定项目 → `project_required`
  - 团队项目无创建权限 → `project_not_allowed`
  - 个人项目非本人所有 → `project_not_allowed`
- 落库分支：
  - 个人：`loadPersonalTasks` → `addAll` → `savePersonalTasks`（原逻辑不变）
  - 团队：`loadTeamTasks` → `addAll` → `saveTeamTasks`（存储层自带 `invalidateTeam`）
- 权限辅助：`CommandBootstrap#canAddTaskToProject` 抽为
  `com.todolist.project.ProjectTaskPermission#canAddTask`，命令 `task add`、导入命令、
  导入网络包共用。
- 同步由调用方按 `ImportResult#isTeamImport()` 分流：个人 `syncTasksToPlayer`，
  团队 `broadcastTeamTasks`。

### 3.4 命令 / 网络包（已实现）

- `/todo import <file> <team project>`：命令权限（EDIT）照旧先判，随后走团队创建权限。
- 网络包：协议不变；服务端按文档 scope 分流，回执 `projectId` 指向团队项目；
  客户端 API 与回执监听无需改动。
- 回执/命令新增结果码：`project_required`、`scope_mismatch`；无权限复用
  `project_not_allowed`；新增中英语言键 `command.todolist.import.project_required` /
  `scope_mismatch`，并更新 `project_not_personal` / `project_not_allowed` 文案以覆盖团队场景。

### 3.5 触发器与 UX

- 未指派任务不推进（既有语义）；导入成功后，HUD / 列表看到的是「待领取」团队任务。
- 是否需要提示「领取后开始推进」：建议在回执成功后由调用方（附属 / 主模组提示）说明，
  协议不承载文案；主模组命令回显可加一条说明。
- 领取人变更清零由现有 `resetTriggerProgressOnAssigneeChange` 覆盖，导入不引入新规则。

## 4. 验证记录（2026-11-29）

### 4.1 离线（`:common:check` 全量通过）

- `TaskImporter` v2：`shouldAcceptTeamScopeInV2` / `shouldDefaultToPersonalScopeInV2` /
  `shouldRejectInvalidScope` / `shouldRejectScopeInV1`；`shouldRejectUnsupportedFormatVersion`
  改用 99；v1 存量解析用例全部保持通过。
- `taskImportPacketTest` 新增 6 例：team 文档网络包导入团队项目（团队桶 / 广播 / 个人桶不变）、
  缺项目 `project_required`、团队文档 + 个人项目 `scope_mismatch`、个人文档 + 团队项目
  `project_not_personal`、成员 `allowMemberCreate=false` 拒绝、`=true` 允许且未指派。
- `CommandBootstrapImportIntegrationTestMain` 新增 3 例：命令团队导入成功、缺项目、作用域不一致；
  既有 12 个个人导入用例无回归。
- `:common:check` 27 个测试组全 PASS（752 个用例）。

### 4.2 实机（最终产物）

| 平台 | selftest | `team-import` | 发布局域网命令导入 | 数据 |
|---|---|---|---|---|
| Fabric | `pass=18 fail=0 total=18 mode=player` | PASS（24 ms） | **PASS**：`/todo project create team` → `/todo import team-import.json 冒烟-团队导入` → 成功 | 恢复备份后逐字节回基线 |
| Forge | `pass=18 fail=0 total=18 mode=player` | PASS（36 ms） | 未重复（common 代码，Fabric 已覆盖） | 恢复备份后逐字节回基线 |

- 团队导入落库实测：团队桶 2 条任务（父 / 子各 1），触发器目标 `minecraft:obsidian ×14`、
  `minecraft:flint_and_steel ×1`，进度 0、未完成、`assigneeUuid` 为空；个人桶 89/16/89 不变。
- HUD 证据：团队「待领」视图显示父子任务 `0/14`、`0/1`；背包给予 14 黑曜石后仍为 `0/14`，
  验证「未指派不推进」。
- 最终产物指纹：fabric `ee4057855634f7b20ac7…`、forge `48b84f8c125332d25e64…`。
- 冒烟报告与证据：`dev/smoke-reports/20261129-team-import/`。

### 4.3 尚未覆盖

- 第二客户端实时广播与手动领取后推进（本轮只有局域网主机单客户端；广播负载已在离线用例断言）。
- 专用服双客户端链路（发布局域网主机已覆盖 `isSingleplayerServer=false` 的团队可用路径）。
- 真实 GUI 领取操作（现有团队功能，非本次改动）。

## 5. 风险

1. **单人世界不可用是设计使然**：未发布单人团队项目被禁用，不能把「单人里导不进团队」当 bug。
2. **权限矩阵漂移**：导入与 `/todo task add` 已统一走 `ProjectTaskPermission.canAddTask`；
   后续新增任务创建入口必须复用该判定，不要各写一份。
3. **误导入大团队任务**：500 条上限与 5 MiB 文本上限沿用；团队广播走分块，但仍是全量下发，
   团队任务规模增长后需要评估推送策略（不在本项范围）。
4. **作用域字段的格式兼容**：v1 文档缺省 personal 保持零改动可用；解析器升级已补回归用例。
5. **未指派不推进**可能被认为「导入后触发器坏了」：需要在提示与文档中明确「先领取」；
   本轮实机已确认未指派任务即使背包达标也保持 0 进度。

## 6. 待评审问题清单

- [x] 作用域声明采用文档顶层 `scope` 字段（缺省 personal）？
- [x] 团队导入权限复用 `canAddTaskToProject`（成员受 `allowMemberCreate` 约束）？
- [x] 导入任务默认未指派、不自动指派给导入者？
- [x] 团队导入必须显式指定团队项目？
- [x] 回执码采用 `scope_mismatch` / `project_required`，无权限复用 `project_not_allowed`？
- [x] 实机验证是否接受「发布局域网主机 + 单客户端」作为最低链路，第二客户端延后？
