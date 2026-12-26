# Todo List Mod for Minecraft

一个简单而实用的 Minecraft 待办事项模组，支持单人、本地局域网和多人服务器协作。

A simple and practical todo list mod for Minecraft, built for single-player, LAN, and multiplayer collaboration.

## Features / 功能

### v1.4.4 Capability Overview / 1.4.4 版本能力概览
- Task triggers: auto-complete tasks via five in-game event types (collect / kill / break / craft / advancement), with a GUI trigger editor (add / edit from the task right-click menu) and real-time progress in lists and HUD / 任务触发器：支持收集物品、击杀实体、破坏方块、合成物品、达成进度五类事件自动完成任务，任务右键菜单即可添加 / 编辑触发器，进度实时显示
- Material reverse-derivation (experimental): derive all required materials from a target item and generate collect tasks in one click, with a recipe-tree preview / 材料反推（实验性）：从目标物品反推全部所需材料并一键生成收集任务，支持配方树预览
- Item markup in task titles: `[item:<id>]` renders the matching item icon in lists and HUD / 任务标题物品标记：标题支持 `[item:物品ID]` 语法并显示对应物品图标
- Task import (experimental): import JSON task trees with `/todo import <file> [project]` (format v1 for personal tasks, format v2 adds team-project scope); task-import network channels let add-ons such as JEI/EMI push task trees in one click / 任务导入（实验性）：支持通过 `/todo import <文件> [项目]` 导入 JSON 任务树（格式 v1 面向个人任务，格式 v2 支持团队项目作用域）；任务导入网络通道可供 JEI/EMI 等附属模组一键推送任务树
- Trigger target tags & variants (experimental): targets follow `/give` syntax and support item tags (e.g. `#minecraft:planks`) and NBT/component variants (e.g. potions, enchanted books, subset matching) for collect and craft triggers / 触发器目标标签与变体（实验性）：目标沿用 `/give` 语法，支持物品标签（如 `#minecraft:planks`）与带 NBT / 组件的物品变体（如药水、附魔书，按子集匹配），覆盖收集与合成触发器
- In-game GUI task management: create, edit, delete, complete, search, filter, drag-sort unfinished tasks, clean completed tasks per project, and optionally auto-save detail edits / 游戏内 GUI 任务管理：支持创建、编辑、删除、完成、搜索、筛选、拖拽排序未完成任务、按项目一键清理已完成项，并可按需开启详情自动保存
- Personal and team projects: switch between personal and team workspaces, search projects with hints, manage members, and organize tasks by project / 个人与团队项目：支持在个人与团队工作区之间切换，提供项目搜索提示、成员管理能力，并按项目维度组织任务
- Expanded command system: `/todo` covers task, project, HUD, join, admin, and H2 maintenance operations for both gameplay and server workflows / 命令系统增强：`/todo` 已覆盖任务、项目、HUD、加入审批、管理项与 H2 运维操作，兼顾日常使用与服主管理
- H2 storage backend: unified embedded H2 as the only backend (legacy NBT data migrates automatically on first access), SQL-backed query optimization, online backup, health checks, backup-based external inspection, and maintenance commands / H2 存储后端：统一为内嵌 H2 单后端（旧 NBT 数据首次访问自动迁移），支持 SQL 查询优化、在线备份、健康检查、基于备份副本的外部排查与维护命令
- HUD display and config: configurable HUD list with synchronized priority colors, hidden-count summary, view sync, and current-project source selection / HUD 显示与配置：可配置 HUD 列表，并同步优先级色块、隐藏数量提示、视图状态及项目来源
- Safer persistence and recovery: tasks, projects, player project state, and config files use backup-aware persistence with safer recovery paths / 更安全的持久化与恢复：任务、项目、玩家项目状态与配置文件已统一使用带备份与恢复保护的持久化链路

More details / 更多说明：
- [FEATURES.md](FEATURES.md) / [FEATURES_EN.md](FEATURES_EN.md)
- [ROADMAP.md](ROADMAP.md) / [ROADMAP_EN.md](ROADMAP_EN.md)
- [CHANGELOG.md](CHANGELOG.md) / [CHANGELOG_EN.md](CHANGELOG_EN.md)
- [docs/guides/storage-backend-h2-guide.md](docs/guides/storage-backend-h2-guide.md)
- [docs/guides/h2-external-client-guide.md](docs/guides/h2-external-client-guide.md)

## Screenshots / 截图

### Singleplayer / 单人游戏

![image-20260426001802870](https://qiniuyun.emptycity.top/typora-img/image-20260426001802870.png)
![image-20260426001843150](https://qiniuyun.emptycity.top/typora-img/image-20260426001843150.png)

### Multiplayer / 多人游戏

#### Op View / 管理员视角

![image-20260426002037797](https://qiniuyun.emptycity.top/typora-img/image-20260426002037797.png)
![image-20260426002016832](https://qiniuyun.emptycity.top/typora-img/image-20260426002016832.png)
![image-20260426002115214](https://qiniuyun.emptycity.top/typora-img/image-20260426002115214.png)
![image-20260426002226500](https://qiniuyun.emptycity.top/typora-img/image-20260426002226500.png)

#### Player View / 玩家视角

![image-20260426002311752](https://qiniuyun.emptycity.top/typora-img/image-20260426002311752.png)
![image-20260426002345313](https://qiniuyun.emptycity.top/typora-img/image-20260426002345313.png)
![image-20260426002437210](https://qiniuyun.emptycity.top/typora-img/image-20260426002437210.png)
![image-20260426002500724](https://qiniuyun.emptycity.top/typora-img/image-20260426002500724.png)

## Installation / 安装

### Requirements / 要求
- Minecraft 1.20.1 ~ 1.20.6 / Minecraft 1.20.1 ~ 1.20.6
- Download the JAR that matches your Minecraft version and loader; each release covers all supported versions / 下载与你的 Minecraft 版本和加载器对应的 JAR，每个发布都会覆盖全部受支持版本
- Forge is not available on 1.20.5 (the official Forge line skipped this version) / 1.20.5 没有 Forge 版本（官方 Forge 发布链跳过了该版本）

### Steps / 步骤
1. Download the latest mod JAR that matches your loader / 下载与你使用的加载器对应的最新模组 JAR 文件
2. Put it into your `mods` folder / 将文件放入 `mods` 文件夹
3. Launch Minecraft / 启动 Minecraft
4. Press `K` in game to open the todo list / 在游戏中按 `K` 打开待办列表

## Usage / 使用说明

### Key Bindings / 按键绑定
- `K`: Open Todo List / 打开待办列表
- `H`: Toggle HUD Expanded State / 展开或收起 HUD
- `J`: Toggle HUD Visibility / 显示或隐藏 HUD

### Projects / 项目
- Tasks belong to the currently selected project in the left sidebar / 任务归属于左侧栏当前选中的项目
- Switch between personal and team projects from the sidebar header / 可在侧边栏顶部切换个人项目和团队项目
- Starred projects are sorted first and can be used as HUD sources / 星标项目会优先排序，也可作为 HUD 项目来源
- Search projects with prefixes and dropdown hints from the sidebar / 可在侧边栏中通过搜索前缀和下拉提示快速定位项目
- Add, edit, and delete projects from the sidebar actions / 可通过侧边栏按钮新增、编辑和删除项目

### Tasks / 任务
- Unfinished tasks can be drag-sorted directly in the list / 未完成任务可直接在列表中拖拽排序
- The main screen now keeps a clearer split between todo and done sections / 主界面会更清晰地分开展示待办与已完成任务
- Deleting a task requires explicit confirmation / 删除任务前会弹出明确确认
- Completed tasks in the current project can be cleaned in one click with a second confirmation / 当前项目中的已完成任务可通过二次确认后一键清理
- Task details and edits are handled in a dedicated detail area instead of crowding the list / 任务详情与编辑流程会在独立详情区中处理，减少列表区域拥挤感
- GUI detail editing can optionally auto-save on blur, task switch, project switch, quick add, and screen close / GUI 详情编辑可按需在失焦、切换任务、切换项目、快速新增和关闭界面时自动保存

### Team Collaboration / 团队协作
- Team views include Unassigned, All Assigned, and Assigned to Me / 团队视图包含待分配、全部已分配和分配给我
- Team changes take effect after clicking Save, and the client will re-sync from server after Save or Cancel / 团队改动需要点击保存后生效，保存或取消后客户端会重新从服务端同步
- The Assign Others dialog now lists project members instead of online players, and offline members can still be assigned / “指派他人”弹窗现在展示项目成员而不是在线玩家，离线成员也可被正常指派
- Team projects can optionally enable an all-player task mode for broader shared workflows / 团队项目可按需开启全服任务模式，适配更宽松的共享协作流程
- Team permissions are role-based: managers and leads can fully manage team tasks, while members focus on claiming and completing their own tasks / 团队权限基于角色控制：管理者和负责人可完整管理团队任务，成员主要负责领取和完成自己的任务

### HUD Config / HUD 配置
- Configure width, height, visible item count, default expanded state, opacity, and project source / 可配置宽度、高度、显示条数、默认展开状态、透明度与项目来源
- The HUD list follows current view filters and visibility state more consistently / HUD 列表会更一致地跟随当前视图筛选和显示状态
- Priority color blocks and hidden-count summary are aligned with the current GUI semantics / 优先级色块与隐藏数量摘要已与当前 GUI 语义对齐
- In true singleplayer, team HUD views stay hidden and personal view remains the default / 在真正的单人环境中，团队 HUD 视图保持隐藏，默认视图固定为个人视图

### Persistence / 持久化
- Tasks, projects, player project state, and config files now use safer temp-write plus backup recovery flow / 任务、项目、玩家项目状态和配置文件现在使用更安全的临时写入加备份恢复流程
- When a main data file is corrupted, the mod can attempt to recover from the latest backup automatically / 当主数据文件损坏时，模组会自动尝试从最近一次备份恢复
- Local singleplayer personal-task files now keep local and player-specific copies in sync to reduce accidental rollback / 本地单人个人任务文件会同步维护本地与玩家副本，减少意外回滚
- The mod stores all data in an embedded H2 database (legacy NBT data migrates automatically on first run); external inspection goes through the backup-copy route / 底层存储统一为内嵌 H2 数据库（旧 NBT 数据首次启动自动迁移）；外部排查走备份副本路线

### Commands / 命令
- `/todo` is the main command entry, with `/todolist` kept as an alias / `/todo` 是主命令入口，`/todolist` 仍保留为别名
- Task commands support listing, pagination, quick add, done, remove, assign, claim, abandon, and batch cleanup / 任务命令支持列表查询、分页、快速新增、完成、删除、指派、领取、放弃与批量清理
- Project commands support create, remove, select, star, rename, and member management / 项目命令支持创建、删除、选择、星标、重命名与成员管理
- H2 commands support status, backup, health checks, and database reload / H2 命令支持状态检查、在线备份、健康检查与数据库重载
- Task import supports `/todo import <file> [project]` with JSON format v1/v2 (personal and team scope) / 任务导入命令支持 `/todo import <文件> [项目]`，覆盖 JSON 格式 v1/v2（个人与团队作用域）
- Admin commands include `/todo selftest` (18 scenarios) for quick post-upgrade verification / 管理命令提供 `/todo selftest`（18 个场景），便于升级后快速验证

## Permission System / 权限系统

- `OP`: server operators / 服务器管理员
- `PROJECT_MANAGER`: project owner or manager / 项目经理或创建者
- `LEAD`: elevated team lead / 团队负责人
- `MEMBER`: regular project member / 普通项目成员

The server checks team operations based on role, current view, task assignment, and project membership. Effective team operations are recorded in a unified `[TEAM_OP]` log format.

服务端会基于角色、当前视图、任务归属和项目成员身份校验团队操作，所有生效的团队操作都会以统一的 `[TEAM_OP]` 格式记录到日志中。

## Development / 开发

### Build from Source / 从源码构建

Requires Java 17 for 1.20.1 ~ 1.20.4 and Java 21 for 1.20.5 / 1.20.6 / 构建 1.20.1 ~ 1.20.4 需要 Java 17，构建 1.20.5 / 1.20.6 需要 Java 21

```bash
git clone https://github.com/spacehouse/todoList.git
cd todoList
./gradlew.bat --offline build
```

To build for a specific Minecraft version on the 1.20.x branch, use `.\build-local-120x.bat <mc-version> build` / 在 1.20.x 分支构建指定 Minecraft 版本时，使用 `.\build-local-120x.bat <mc版本> build`

### Release / 发布

- Releases are triggered by pushing a tag in the form `v{mod_version}-mc{version list}`, for example `v1.4.4-mc1.20.2-1.20.3-1.20.4-1.20.5-1.20.6` (the `1.20.1` baseline is published from the `1.20.1` branch) / 发布通过推送 `v{模组版本}-mc{版本清单}` 形式的标签触发，例如 `v1.4.4-mc1.20.2-1.20.3-1.20.4-1.20.5-1.20.6`（`1.20.1` 基线由 `1.20.1` 分支发布）
- One tag builds and publishes every listed Minecraft version defined in `gradle/version-matrix.properties` / 一个标签会构建并发布标签中列出的 `gradle/version-matrix.properties` 受支持版本
- Artifacts go to GitHub Releases, CurseForge, and Modrinth; each (Minecraft version × loader) JAR is a separate platform version, e.g. `1.4.4-mc1.20.3-forge` / 产物会发布到 GitHub Releases、CurseForge 与 Modrinth，每个（Minecraft 版本 × 加载器）的 JAR 都是平台上的独立版本，例如 `1.4.4-mc1.20.3-forge`
- To cut a release: bump `mod_version` in `gradle.properties`, add a matching `## [version]` section to `CHANGELOG.md` (used as the release notes), then push the tag `v{mod_version}-mc{version list}` / 发版步骤：更新 `gradle.properties` 中的 `mod_version`，在 `CHANGELOG.md` 添加对应的 `## [版本]` 章节（作为发布说明），然后推送 `v{mod_version}-mc{版本清单}` 标签

## Roadmap / 路线图

- [ROADMAP.md](ROADMAP.md) / [ROADMAP_EN.md](ROADMAP_EN.md)

## Contributing / 参与贡献

Contributions are welcome. Feel free to open an issue or submit a pull request.

欢迎贡献内容，提交 Issue 或 Pull Request 都很欢迎。

## License / 许可证

This project is licensed under the MIT License. See [LICENSE](LICENSE) for details.

本项目采用 MIT 许可证，详见 [LICENSE](LICENSE)。

## Contact / 联系方式

- GitHub Issues: [Report bugs](https://github.com/spacehouse/todoList/issues)
- Discord: [Join our server](https://discord.gg/uGPnDDK2f)
