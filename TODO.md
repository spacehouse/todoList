# 项目待办总览

本文用于记录当前项目的整体改动状态，按 `进行中`、`待同步`、`计划中`、`已完成`、`已废弃` 五类维护，便于后续排期、分支同步与回归验证。

更新日期：`2026-12-26`

## 进行中

- 【docs】实机验证自动化分层推进（2026-11-28 现状对齐：L1 verify-all 已实跑；L2 selftest 18 场景两档已落地；L3 实机自动冒烟链路定型 v3——版本 json 直启 + mc-focus + PostMessage 驱动 + F2 判定 + 数据双通道，九分支实例级实机冒烟全闭环；剩余 CI 挂接 / real-server 环境），见 `docs/in-progress/verify-automation-plan.md`

## 待同步

> (暂无)

> 2026-12-26：1.4.4 发布准备完成：版本号统一提升至 1.4.4，README / TODO / ROADMAP / FEATURES / CHANGELOG（中英文）已同步更新；
> 1.4.4 内容包含任务批量导入格式 v1、触发器目标标签 / 变体、导入网络包、团队任务导入 v2、H2 单后端收敛与 `/todo selftest` 18 场景；26.4.x 分支首次发布 26.4 / 26.4.1 支持。

> 2026-12-15：已完成全量在线构建补验（1.20.1 `:common:check`、1.20.x 1.20.1/1.20.3、1.21.9-1.21.11 1.21.9/1.21.10/1.21.11、26.1.x 26.1/26.1.1、26.2、26.3、26.x 1.21.11 全部 build PASS；26.x 与 1.21.9-1.21.11 源码无差异）。本分支验证结论见「已完成」区，经验见文末「构建验证经验」。

> 2026-11-08：本批功能（触发器全链路、材料反推、物品标题、selftest、H2 TCP 整体移除、多版本 HUD/Toast 修复）已全部同步至五条维护分支并实机验证通过；
> H2 TCP 移除不再等待 CurseForge 对 1.4.2 的审核结果，随 1.4.3 发布直接取代；
> 1.4.3 发布准备完成：版本号、中英文变更日志与 README / FEATURES / ROADMAP 已同步更新。

## 计划中

> 2026-10-25 起新需求进入本区前需先通过「需求准入三问」（见文末维护约定），填写模板 `docs/planned/requirement-review-template.md`。

### 主模组

- 【feat】支持团队项目任务设置为重复领取 / 重复完成
- 【feat】支持个人项目跨存档同步

### 附属 / 外部集成（独立模组或外部工具承载，主模组保持轻量与零第三方依赖）

- 【feat】JEI/EMI 附属模组（如 jei-for-todolist）：借 JEI/EMI 的完整配方索引做材料反推，产出经任务导入格式落库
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

- 【feat】触发器目标支持物品标签 + 带 NBT 的物品变体（experimental）：本分支已同步（feature 提交 `b1f16f1`，2026-12-14）——1.20.1~1.20.4 沿用 NBT 子集写法，1.20.5/1.20.6 通过 mc1205 覆盖为 DataComponent 写法（`物品ID[组件=SNBT,...]`），含 H2 schema v4、材料反推标签身份与 4 个 selftest 场景；1.20.4/1.20.6 `:common:check` 与 Fabric/Forge 编译通过；2026-12-15 在线补验 1.20.1/1.20.3 build 全绿，设计见 `docs/completed/feat-trigger-target-tag-and-variant.md`
- 【feat】任务导入网络包（客户端 → 服务端）（experimental）：本分支已同步（feature 提交 `9534844`，2026-12-14）——新增导入请求/分块/回执三通道与 `TaskImportService`/`ClientImportSupport`，Fabric 走 `FabricNetworkingCompat`，Forge 放行未发布单人本地集成服；selftest `import-json` 与离线集成用例通过，1.20.4/1.20.6 全量 `:common:check` 通过；2026-12-15 在线补验 1.20.1/1.20.3 build 全绿，设计见 `docs/completed/feat-task-import-network-packet.md`
- 【feat】团队项目任务导入（导入格式 v2）（experimental）：本分支已同步（feature 提交 `ec903da`，2026-12-14）——文档顶层 `scope` 声明作用域、团队任务默认未指派、`ProjectTaskPermission` 统一权限，命令与网络包按作用域分别个人同步或团队广播；selftest `team-import` 与离线用例通过，1.20.4/1.20.6 全量 `:common:check` 通过；2026-12-15 在线补验 1.20.1/1.20.3 build 全绿，设计见 `docs/completed/feat-team-task-import.md`
- 【feat】支持任务批量导入格式（JSON）v1（experimental）：命令 `/todo import <file> [项目]`（项目参数可选，ID/名称精确匹配，团队项目与缺失项目拒绝；仅个人任务、仅导入），离线 38 解析 + 11 命令集成用例，1.20.1 实机四轮冒烟 PASS。
  本分支 cherry-pick 干净落位；1.20.4 check 绿 + 1.20.6 构建绿（build-local-120x）（feature 提交 01dd31c，2026-11-22），设计见 `docs/completed/feat-task-import-format.md`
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

- 【refactor】清理 NBT 文件存储残余，收敛为 H2 单链路（2026-11-21 完成全分支同步与 push）：1.20.1 基线 `90e6f39` 合入，其余分支 cherry-pick 同步——1.20.x `d791196`（NbtIoCompat 适配）、1.21.1 `787b33e`、1.21.x `6e21e1b`、1.21.9-11 `3a536a6`（v1_21_11 覆盖副本 main/test 两侧清理）、26.1.x `4c5a2c6`（26 Screen API 合并）、26.2 `2fe298b`、26.3 `2ba8ea8`、26.x `91a3f1a`（后续已补齐 v1_21_11 覆盖副本漂移并对齐 1.21.9-1.21.11 代码基线）。逐分支离线 check/构建绿；核心存储四文件跨分支逐字节一致。实机：1.20.1 全量 PASS、1.21.9-11 定向抽查 PASS（覆盖副本 GUI/HUD/selftest 全正常）；1.20.4 冒烟部分完成（Quick Play/同步/HUD PASS；selftest 因旧世界权限已修 allowCommands + 1.20.2+ Screen 焦点门控未完成）。剩余分支实机 selftest 冒烟依赖**多人模式测试链路**（runServer + Quick Play Multiplayer + CreateDesktop 桌面隔离），单独立项待基建；设计记录见 `docs/completed/nbt-storage-removal.md`。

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
