# 项目待办总览

本文用于记录当前项目的整体改动状态，按 `进行中`、`待同步`、`计划中`、`已完成`、`已废弃` 五类维护，便于后续排期、分支同步与回归验证。

更新日期：`2026-12-26`

## 进行中

- 【docs】实机验证自动化分层推进（2026-11-28 现状对齐：L1 verify-all 已实跑；L2 selftest 18 场景两档已落地；L3 实机自动冒烟链路定型 v3——版本 json 直启 + mc-focus + PostMessage 驱动 + F2 判定 + 数据双通道，九分支实例级实机冒烟全闭环；剩余 CI 挂接 / real-server 环境），见 `docs/in-progress/verify-automation-plan.md`
- 【feat】JEI/EMI 附属模组 jei-for-todolist（2026-11-28 立项，MVP 目标 1.20.1-fabric）：JEI 配方界面「生成 todo 任务」按钮，单条配方一键产出任务导入 JSON，C 双通道落库（MVP 先落文件通道），独立项目 `dev/jei-for-todolist`，见 `docs/in-progress/feat-jei-addon.md`。**2026-11-28 MVP 实机闭环 PASS**（v3 链路：按钮/JSON/导入落库/HUD 任务树全通过，缺陷 D1 title 双包裹、D2 提示路径转义已修）；**同日第二轮四项反馈修复实机复验 PASS**（tooltip 中文化、聊天刷屏改系统 Toast、固定单文件+剪贴板命令、tag 材料加说明；附带修 D4 按钮双回调去抖）；**第三轮直通导入通道 PASS**（单人/LAN 自动直发导入命令，一键落库，剪贴板仅作专用服/无主模组兜底）；**第四轮交互终态 PASS**（触发时机改仅响应松开、去重提示、数量交互定稿为「悬停提示框展示 + 滚轮 ±1 + 点击生成」——附带 mixin 原版 MouseHandler 实现滚轮监听，loom 1.17 需显式启用 legacy mixin AP）；**2026-12-19 附属五线移植（1.21.1 / 1.21.9-1.21.11 / 26.1.x / 26.2 / 26.3）构建验证绿**；**2026-12-26 五线实机核心冒烟 11/11 PASS，26.4.x 附属移植 + 26.4 / 26.4.1 双端实机 4/4 PASS**（记录见 `docs/in-progress/feat-jei-addon.md` §14）

## 待同步

> (暂无)

> 2026-12-26：1.4.4 发布准备完成：版本号统一提升至 1.4.4，README / TODO / ROADMAP / FEATURES / CHANGELOG（中英文）已同步更新；
> 1.4.4 内容包含任务批量导入格式 v1、触发器目标标签 / 变体、导入网络包、团队任务导入 v2、H2 单后端收敛与 `/todo selftest` 18 场景；26.4.x 分支首次发布 26.4 / 26.4.1 支持。

> 2026-12-14：触发器目标标签/变体、任务导入网络包、团队项目任务导入（格式 v2）已完成八分支同步，验证与提交记录见「已完成」区对应条目；
> 各分支均仅本地提交未推送。2026-12-15 已完成全量在线构建补验：1.20.1（`:common:check`）、1.20.x（1.20.1/1.20.3 build）、1.21.9-1.21.11（1.21.9/1.21.10/1.21.11 build）、26.1.x（26.1/26.1.1 build；26.1.2 已通过）、26.2、26.3、26.x（1.21.11 build；源码与 1.21.9-1.21.11 无差异）全部 PASS，此前离线缓存受限项已清零。

## 计划中

> 2026-10-25 起新需求进入本区前需先通过「需求准入三问」（见文末维护约定），填写模板 `docs/planned/requirement-review-template.md`。

### 主模组

- 【feat】支持团队项目任务设置为重复领取 / 重复完成
- 【feat】支持个人项目跨存档同步

### 附属 / 外部集成（独立模组或外部工具承载，主模组保持轻量与零第三方依赖）

- 【feat】支持 AI 生成待办：作为任务导入格式的生产者，输入自然语言、输出触发式任务
- 【feat】支持投影材料列表联动
- 【feat】支持机械动力材料清单联动
- 【feat】支持 FTB 团队联动

### 借鉴成熟 RPG 任务系统的方向（参考评估，暂不启动）

以下条目来自对成熟 RPG 任务系统（WoW / 巫师3 / 天际 / BG3）的方向评估；
原"Phase Z 落地后再评估"的前提已随 Phase Z 废弃失效，改为**建立需求评审流程后逐项评估**
（Stage / Optional 会改变完成统计范围，属于"必须另立设计"的功能，边界见 `docs/deprecated/feat-trigger-credit-allocation.md` §9）。

- 【feat】HUD 任务级追踪与关注（Track / Focus；现状仅支持项目级星标）
- 【feat】任务阶段 Stage 与顺序推进（与"父子 = 展示层级"解耦）
- 【feat】前置任务与任务依赖（gated objectives）
- 【feat】可选目标（Optional Objective）与额外奖励
- 【feat】任务状态扩展：已失败 / 已放弃 / 归档，并保留已完成历史
- 【feat】冒险日志（Journal）：任务步骤与历史时间线
- 【docs】RPG 化任务系统总体架构梳理（需先通过需求评审再评估是否启动；已明确暂不做：对话树、多结局、World State、NPC AI Quest、世界导航与路径点）

## 已完成

- 【feat】触发器目标支持物品标签 + 带 NBT 的物品变体（experimental）：验证分支 `verify/1.20.1-feat-trigger-tag-and-variant` 已合入 1.20.1 主线（merge `a936f61`，2026-11-29）。目标沿用 `/give` 语法（`#minecraft:planks` / `minecraft:potion{Potion:"minecraft:healing"}`），仅覆盖收集与合成两类；NBT 按子集匹配；tag 图标在成员间轮换、标题自动生成「任意xxx」；材料反推的 tag 输入按标签记账；H2 schema v3→v4（`trigger_target` 扩到 2048）。**1.20.1 fabric 与 forge 实机 PASS**（selftest 16/16、真实存档升级后存量触发器逐条不变）。2026-12-14 八分支同步完成：1.20.x `b1f16f1`（1.20.4/1.20.6 check 绿，1.20.2/1.20.5/1.20.6 build 绿；2026-12-15 在线补验 1.20.1/1.20.3 build 绿（1.20.1 另 `:common:check` 绿））、1.21.1 `c6850dc`（check 绿 + build-local-21 build 绿）、1.21.x `f720545`（1.21.1/1.21.4/1.21.6 check 绿，1.21.1/1.21.2/1.21.4/1.21.5/1.21.6 build 绿；顺带修复 v1_21_5/v1_21_6 存储/持久化/HUD 覆盖副本漂移）、1.21.9-11 `98eaaa5`（1.21.9/1.21.11 check 绿；2026-12-15 在线补验 1.21.9/1.21.10/1.21.11 build 全绿）、26.1.x `cab9c4a`（26.1.2 check + 全平台 build 绿；2026-12-15 在线补验 26.1/26.1.1 build 绿）、26.2 `d058b84`（check + 双平台编译绿；2026-12-15 在线补验完整 build 绿）、26.3 `4c1700d`（check + 双平台编译绿；2026-12-15 在线补验完整 build 绿）、26.x `a761b85`（前置漂移修复 `f5e1001`；1.21.11 check 绿，2026-12-15 在线补验 1.21.11 build 绿；源码与 1.21.9-1.21.11 无差异）。各分支文档收口提交：1.20.x `54f36ad`、1.21.1 `5c12c16`、1.21.x `402a9dd`（另含 v1_21_2 NeoForge 桥修复 `f228069`）、1.21.9-11 `550458e`、26.1.x `32a4aec`、26.2 `d372eac`、26.3 `be7e78e`、26.x `da02153`。设计见 `docs/completed/feat-trigger-target-tag-and-variant.md`

- 【feat】任务导入网络包（客户端 → 服务端）（experimental）：2026-11-29 在 1.20.1 主线完成，**Fabric / Forge 实机 PASS**（selftest 17/17，真实 H2 数据逐字节回基线）。新增 `todolist:import_tasks` / `import_tasks_chunked` / `import_tasks_result` 三通道（长请求复用团队任务分块），服务端复用 `TaskImporter` 从 JSON 文本落库、**不检查命令权限**（沿用 GUI 网络包语义），回执携带成功计数 / 结果码 / 字段错误明细；`executeTaskImport` 的解析、项目归属与落库逻辑抽为 `TaskImportService`，命令与网络包共用（命令路径显式项目新增归属校验，他人个人项目返回 `project_not_allowed`）；客户端 API `ClientImportSupport.requestImport` + 回执监听供 JEI 附属切换投递通道，真实跨端发送待附属切换后补验。2026-12-14 八分支同步完成：1.20.x `9534844`、1.21.1 `3bbb4a0`、1.21.x `4c7480b`（另含 v1_21_2 NeoForge 桥修复 `f228069`，并顺带补齐 v1_21_5/v1_21_6 缺失的 `/todo import` 命令）、1.21.9-11 `4d3a2bd`、26.1.x `b3fc844`、26.2 `ac9dc59`、26.3 `31e2e2f`、26.x `8605aaa`（前置漂移修复 `f5e1001`）；各分支 check/build 验证结果同「触发器目标支持物品标签 + 带 NBT 的物品变体」条目。设计见 `docs/completed/feat-task-import-network-packet.md`

- 【feat】团队项目任务导入（导入格式 v2）（experimental）：2026-11-29 需求评审通过并完成，**Fabric / Forge 实机 PASS**（selftest 18/18，含新增 `team-import`；发布局域网内团队项目命令导入成功，真实 H2 数据恢复后逐字节回基线）。文档顶层新增可选 `scope`（缺省 `personal`，v1 文档零改动兼容，v1 出现 scope 直接拒绝）；团队任务写入团队桶、创建者为导入者、**默认未指派**（与 `/todo task add` 团队行为一致，未指派不参与触发器推进）；权限复用 `ProjectTaskPermission.canAddTask`（项目经理 / 负责人 / OP，成员受 `allowMemberCreate` 约束）；团队导入必须显式指定团队项目；新增回执码 `project_required` / `scope_mismatch`，个人文档导团队项目保留 `project_not_personal`。**导入网络包协议不变**。未覆盖：第二客户端实时广播 / 领取实机（离线已断言广播负载）。2026-12-14 八分支同步完成：1.20.x `ec903da`、1.21.1 `ead37d2`、1.21.x `96d513c`、1.21.9-11 `fea83ad`、26.1.x `c25b691`、26.2 `961b279`、26.3 `34dd5d4`、26.x `c5aa502`；各分支 check/build 验证结果同「触发器目标支持物品标签 + 带 NBT 的物品变体」条目。设计见 `docs/completed/feat-team-task-import.md`

- 【feat】任务批量导入格式（JSON）v1（experimental）：命令 `/todo import <file> [项目]`（项目参数可选，ID/名称精确匹配，团队项目与缺失项目拒绝；仅个人任务、仅导入），离线 38 解析 + 11 命令集成用例，1.20.1 实机四轮冒烟 PASS（数据链路 / `[item:...]` markup 渲染 / 边界文件 / 指定项目）。验证分支 `verify/1.20.1-feat-task-import` 合入主线（merge `a0ff8b2`，2026-11-22），八分支同步全落位——1.20.x `01dd31c`（1.20.4 check 绿 + 1.20.6 构建绿）、1.21.1 `1d60aea`（check 绿）、1.21.x `ddf92c0`（1.21.4 check 绿）、1.21.9-11 `edadb6f`+`9b7a169`（**v1_21_11 覆盖源集 CommandBootstrap 独立副本需单独移植导入命令**，1.21.11 构建绿 + 导入测试组 PASS）、26.1.x `aea19bf` / 26.2 `87207fa` / 26.3 `30d2f42`（JDK25 编译 + 测试绿）、26.x `23ff3bb`（已应用，后续已补齐漂移并对齐 1.21.9-1.21.11 构建验证），设计见 `docs/completed/feat-task-import-format.md`
- 【refactor】移除 H2 TCP 服务端与外部访问账号体系（CurseForge 审查硬约束）：外部排查改走备份副本路线；已随各分支 1.4.2+ 代码发布，CF 对 fabric-1.20.1-1.4.2 的审核不再等待，设计见 `docs/completed/h2-tcp-server-removal.md`
- 【feat】支持子任务
- 【fix】修复团队任务中父任务未按直属子任务聚合指派状态参与待领 / 我的视图与领取操作
- 【fix】优化 HUD 子任务展示，补充子任务显示开关并修正底部统计不计入子任务
- 【fix】修复父任务展开后切换任务时的列表滚动定位偏移
- 【fix】修复子任务详情区所属主任务名称过长时超出右侧面板
- 【feat】支持一键清理已完成项
- 【feat】增加 GUI 编辑自动保存开关
- 【fix】修复 H2 模式下 TCP 生命周期切换后复用失效连接，避免“发布局域网退出后再进未发布单人”出现存储不可用
- 【fix】优化 HUD 展示，将展开态底部“...还有 x 条记录”替换为固定“待办 x | 已办 x”统计
- 【fix】优化待办界面输入框文案与提示，明确快速新增、标题编辑与标签输入含义
- 【feat】完成 H2 存储迁移链路，覆盖任务、项目、玩家项目状态与兼容旧数据迁移
- 【feat】完成 H2 TCP 外部访问能力，支持基础配置、端口回退与账号权限控制
- 【feat】完成 H2 维护能力，包含健康检查、备份、维护锁与 schema 升级
- 【feat】完成 H2 查询优化阶段，补齐查询服务与对应离线验证
- 【fix】修复 H2 模式下 HUD 快速切换闪烁问题
- 【fix】恢复 H2 模式下个人任务保存与团队切回个人项目的性能优化
- 【fix】优化 H2 模式下团队保存后切回个人项目的卡顿问题
- 【fix】修复 NeoForge 下切换 H2 模式后运行时缺少驱动导致数据库不可用的问题
- 【fix】补充 `storageBackend` 与 `h2BackupOnStart` 的多语言说明注释
- 【chore】补充本地构建脚本忽略规则与仓库行尾规则
- 【feat】支持父任务一键批量完成/取消所有直属子任务
- 【feat】支持团队项目中父任务一键指派与一键领取所有直属子任务（仅处理剩余待分配项）
- 【fix】修复团队我的视图下批量操作范围与已完成子任务展示
- 【refactor】强制使用 H2 存储后端，废弃并禁用 NBT 存储模式，减少双模式维护成本
- 【chore】移除进入世界后向管理员发送的 H2 存储模式与命令提示
- 【feat】支持任务名称中包含游戏内物品（物品图片以及物品名称），设计见 `docs/completed/feat-item-title-markup.md`
- 【feat】游戏内事件触发式完成任务，设计见 `docs/completed/feat-trigger-completion.md`
- 【fix】幽灵任务源头级联完成（Phase Y1）：父任务完成时（手动勾选 + 触发器达标两条路径）级联完成全部未完成后代，只切换完成态、不改写触发器进度，见 `docs/completed/feat-trigger-completion.md` Phase Y1
- 【feat】材料反推（**experimental**，后续开发已冻结，合入后只修缺陷、不扩配方能力），见 `docs/completed/feat-material-task-generation.md`
- 【feat】selftest 服务端自检基建：`/todo selftest` 12 场景两档 + verify-all 无头判定 + 测试面板按钮，手测人工项 21→16；顺带修复 H2 查询缺触发器列、Task 拷贝构造漏拷触发器、NeoForge 缺触发器接收与 Toast 渲染三个存量 bug

- 【refactor】清理 NBT 文件存储残余，收敛为 H2 单链路（2026-11-21 完成全分支同步）：1.20.1 基线 `90e6f39` 合入，其余分支 cherry-pick 同步——1.20.x `d791196`（NbtIoCompat 适配，1.20.4 check 绿 + 1.20.6 构建绿）、1.21.1 `787b33e`（check 绿 + InputType 合并）、1.21.x `6e21e1b`（1.21.4 check 绿）、1.21.9-11 `7389f7a`（1.21.11 构建绿 + v1_21_11 覆盖副本清理）、26.1.x `4c5a2c6`（26 Screen API 合并，Java 25 编译+测试绿）、26.2 `2fe298b`、26.3 `2ba8ea8`（Java 25 编译绿）；26.x `91a3f1a` 已应用（后续已补齐 v1_21_11 覆盖副本漂移并对齐 1.21.9-1.21.11 代码基线）。实机两层验证 PASS（服务端冒烟 + 真实实例 GUI/selftest 12 场景）。
  分支级实机冒烟状态（2026-11-28 更新）：**九分支实例级实机冒烟全闭环**——1.20.1 全量、1.20.x（1.20.4）/1.21.1/1.21.x 三分支 selftest 12/12 PASS（统一实机流程定型 v3：单人 Quick Play + mc-focus 前台 + PostMessage 驱动 + F2 判定，含 allowCommands/pause 禁用/SETFOCUS 门控解锁三项修复）；1.21.9-11 定向抽查 PASS（覆盖副本清理后 GUI/HUD/selftest 全正常）；26.1.x（26.1.2 实例，2026-11-22）/26.2/26.3（2026-11-28 补验）均 selftest 12/12 PASS，26.3 SDL 输入世代 WM_CHAR 首跑直接生效。26.x 各分支自带 `build-local-26x.bat`（自动选 Java 25 并将产物部署进实例，2026-11-28 实测可用）。设计记录见 `docs/completed/nbt-storage-removal.md`。

## 已废弃

验证证伪、实现回退的需求条目在此归档，只保留一行结论与设计文档链接，防止同类需求重复立项。

- 【feat】同物品任务的额度配额（Phase Z）——2026-09-28 实机验证证伪："已完成任务永久占用额度"的跨时间台账机制不成立（会让新建同物品任务进度不涨），实现已从工作区全部回退；保留"排他性"结论与教训记录，见 `docs/deprecated/feat-trigger-credit-allocation.md` §0

## 维护约定

- 新需求默认先进入 `计划中`
- 开始实际实现后移动到 `进行中`
- 在当前分支完成开发并通过验证后，先移动到 `待同步`
- 完成其他维护分支同步后，再从 `待同步` 移动到 `已完成`
- 实机验证证伪、实现回退的条目移入 `已废弃`，只保留一行结论与设计文档链接，不留排期项
- 如果后续需要拆分优先级，可在条目前追加 `P0 / P1 / P2`

### 需求准入三问（2026-10-25 起，进入 `计划中` 前必答）

1. **用户故事**：谁在什么场景下需要它？能写清楚才算想清楚——自造需求是本项目已付出过实机验证代价的风险（Phase Z 教训，见 `docs/deprecated/feat-trigger-credit-allocation.md` §0）。
2. **验证方案**：实机怎么验、验收标准是什么？先定标准再动手，避免"实现完才发现证伪"。
3. **投入上限**：最多投入多少时间 / token？超出即冻结，止损优先。

补充规则：

- **experimental 转正条件**：拿到社区反馈（Issue / 评论 / 实际使用报告）后方可转正——移入对应正式分区并去掉 experimental 标注；长期无反馈的实验性功能到期冻结或移除。
- 评审模板与示例：`docs/planned/requirement-review-template.md`。

### 构建验证经验（2026-12-15 全量验证）

- 离线构建失败先区分「依赖未缓存」与「Loom/Gradle 锁异常」：强制终止 Gradle 进程会留下 `ACQUIRED_PREVIOUS_OWNER_MISSING` 锁，下次触发 Loom 重建缓存并重新拉取 mappings/依赖；构建前可先 `gradlew --stop`，跨版本验证优先加 `--no-daemon` 避免复用旧 daemon 的旧 JVM 参数。
- 本机 `7890` 代理对部分 Java HTTPS 大文件/域名存在偶发 TLS 握手或传输截断（曾导致 Loom 临时工具 jar 损坏、`Remote host terminated handshake`），不宜全局强制代理；稳定组合是仅 `maven.neoforged.net` 走代理，通过 `JAVA_TOOL_OPTIONS` 的 `-Dhttp.nonProxyHosts` 排除 `maven.minecraftforge.net|repo.maven.apache.org|repo1.maven.org|maven.fabricmc.net|plugins.gradle.org|*.mojang.com|*.minecraft.net|*.fabricmc.net|*.forge.net`，其余域名直连。
- `26.x` 与 `1.21.9-1.21.11` 的 `common/fabric/neoforge` 代码树保持无差异镜像；验证时 26.x 只需补跑代表 profile（1.21.11），其余 profile 结论可复用，避免重复全矩阵构建耗时。
