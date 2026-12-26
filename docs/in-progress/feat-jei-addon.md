# 设计方案（进行中）：JEI 附属模组 jei-for-todolist

> 状态：🚧 进行中（2026-11-28 立项）
> 对应 TODO.md 条目：进行中「JEI/EMI 附属模组 jei-for-todolist」
> 独立项目位置：`E:\AI\Todolist-versions\dev\jei-for-todolist`（与主模组仓库平级，独立仓库）
> 关联：`docs/completed/feat-material-task-generation.md` §0（冻结结论与资产交接）、
> `docs/completed/feat-task-import-format.md`（落库契约）

## 0. 需求准入三问（评审记录，2026-11-28）

### 1. 用户故事

- 作为模组服玩家，我想在 JEI 配方界面一键把当前配方生成 todoList 收集任务，以便不用手工逐条录入材料清单。
- 场景描述：玩家在 JEI 中浏览到某模组物品的配方（如 Create 机件），点配方界面上的「生成 todo 任务」按钮，
  产出一份任务导入 JSON（目标 + 直接材料的收集任务树），经导入格式落库后即可自动追踪完成。
- 需求来源：
  - [x] 自己遇到的真实痛点：主模组材料反推只覆盖原版 7 类配方，模组物品一律「无配方」终止；
    2026-10-25 方向评审已把配方索引职责划给 JEI/EMI 附属（见 feat-material-task-generation.md §0.4），
    本条目是该既定方向的落地，非凭空设想。
  - [ ] 社区反馈（暂无；按维护约定按 experimental 口径对待，转正需拿到社区反馈）

### 2. 验证方案

- 验收标准（MVP，可勾选清单）：
  - [x] dev fabric 1.20.1 + JEI 启动，任意模组的配方界面出现「生成 todo 任务」按钮（2026-11-28 实机 PASS：JEI 配方界面出现成书图标按钮，tooltip「生成 todoList 任务」正确）
  - [x] 点击按钮 → `config/jei_todolist/` 落一份导入 JSON（格式 v1）（2026-11-28 实机 PASS：父子树 + ITEM_COLLECT + 数量正确，见 §6）
  - [x] `/todo import <该文件>` → 任务树落库：目标任务 + 直接材料子任务，全部 `ITEM_COLLECT` 触发器（2026-11-28 实机 PASS：`已导入 2 条任务（父任务 1 条、子任务 1 条）`，mv.db mtime + HUD 显示任务树/物品图标/进度 0/1、0/8 三重证据）
  - [x] 主模组不在场时按钮仍可用（落文件通道不报错）（逻辑上成立：落文件通道零主模组调用；无主模组实例的定向验证 2026-12-01 PASS：Fabric / Forge 均可用，落 `config/jei_todolist/import.json` + 命令进剪贴板 + 系统 Toast，`NoClassDefFoundError=0`，见 §12）
- 实机验证路径：dev runClient（装 JEI）→ 打开工作台/熔炉配方界面 → 点按钮 → 按聊天栏提示执行导入命令 →
  任务列表检查任务树、标题物品图标与触发器。
- 离线可覆盖部分：JSON 构建逻辑（无 MC 运行时依赖的部分）可做单元测试，随后续切片补。

### 3. 投入上限

- 生产代码预估：MVP ≤ 1,000 行 / ≤ 15 文件（独立项目独立核算）
- 时间 / token 预算：MVP 阶段一轮内完成（按钮 PoC + JSON 产出 + 文件通道）；实机验证 ≤ 3 轮
- 触发冻结的条件：核心交互（按钮在第三方配方界面不可用/被 JEI 生命周期阻止）实机证伪；
  或预估投入超上限 50%

## 1. 方案决策（2026-11-28 用户拍板）

| # | 决策项 | 结论 |
|---|---|---|
| 1 | 落库通道 | **C 双通道**：附属唯一产物形态 = 任务导入格式 JSON（契约不变）；主模组在场 → 内存直调导入服务（等价 `/todo import`，不落盘）；不在场 → 落文件走命令。AI 生成等未来生产者同链复用 |
| 2 | 首选集成 | **JEI 先行**（EMI 后接）；JEI 支持版本多，源码已克隆到 `dev/jei` 供查阅 |
| 3 | MVP 目标 | **1.20.1-fabric**，Java 17 |
| 4 | 入口形态 | **JEI 配方界面加「生成 todo 任务」按钮**；不影响主 mod 现有功能 |
| 5 | 团队项目 | v1 不做（受导入格式 v1 仅个人任务限制），等导入格式 v2 团队作用域 |

## 2. 交互流与架构

```text
JEI 配方界面（任意模组的配方）
  │ 点击「生成 todo 任务」按钮
  ▼
读取布局：产物（OUTPUT 槽）+ 输入材料（INPUT 槽，跨槽位同物品合并求和，E11 语义）
  ▼
构建导入 JSON v1（目标 + 直接材料各一条「收集」任务，全部 ITEM_COLLECT，E12 语义）
  ▼
投递层（C 双通道）
  ├─ 主模组在场 → 内存直调导入服务（后续切片接入）
  └─ 不在场 → 写 config/jei_todolist/import-*.json + 聊天栏提示 /todo import 命令（MVP 先落地此通道）
```

- 深层材料展开（借 JEI 完整配方索引递归反推）为后续切片，MVP 只做单条配方 → 目标 + 直接材料
  （与主模组「默认只展开 1 层」语义对齐）。
- 数量语义：目标 = 配方单次产出数量，材料 = 单次配方消耗数量；玩家落库后可自行编辑。

## 3. JEI API 实证结论（1.20.1 分支源码核实，2026-11-28）

- 仓库：`github.com/mezz/JustEnoughItems`（分支按 MC 版本命名），已克隆 1.20.1 分支至 `dev/jei`。
- **第三方在任意配方界面加按钮的官方通道**：
  `IModPlugin#registerAdvanced` → `IAdvancedRegistration#addRecipeButtonFactory(IRecipeButtonControllerFactory)`
  （`@since 15.38.0`）；工厂按 `IRecipeLayoutDrawable` 逐布局回调，按钮行为/状态走 `IIconButtonController`
  + `IButtonState`（`initState` 设图标）。官方参考实现：`Debug/.../JeiDebugPlugin.java`。
- 插件发现：Fabric entrypoint 键 `jei_mod_plugin` + 类上 `@JeiPlugin` 注解 + 无参构造。
- 点击后取数：`IRecipeLayoutDrawable#getRecipeSlotsView()` → `getSlotViews(RecipeIngredientRole.INPUT/OUTPUT)`
  → `IRecipeSlotView#getDisplayedItemStack()/getItemStacks()`（通用，跨配方类型）。
- 版本线：1.20.1 = JEI API 15 线（maven 最新 `15.75.0.243`，blamejared maven，工件 `mezz.jei:jei-1.20.1-common-api` / `jei-1.20.1-fabric`，无 api 分类器）。
- JEI 分支与主 mod 八分支矩阵对照见会话记录/记忆（1.20.1~26.3 全覆盖实证，gradle.properties 逐一核对）。
- 注意：`IRecipeExtrasBuilder.addButton`（15.63.0）是配方 category 拥有者专用，第三方不可用，勿混用。

## 4. 工具链与项目结构

- 工具链（2026-11-28 构建实证，与最初设想不同）：**原版 fabric-loom 1.17.20 + Gradle 9.8.0**
  （JEI 1.20.1 分支同款组合；JEI 15.75.x 的模块元数据由 loom 1.17.20 构建，旧版 loom 消费会报
  "Mod was built with a newer version of Loom"；loom 1.17.20 要求 Gradle 本体跑 JVM 21+）。
  模组字节码仍为 Java 17（MC 1.20.1 要求，toolchain 经 `org.gradle.java.installations.paths`
  指向 jdk-17.0.4）；构建入口 `build-local-17.bat`（JAVA_HOME=jdk-21.0.2，脚本内注明）。
  **注意**：本机 `GRADLE_USER_HOME=E:\GradleCache`——wrapper 发行版缓存实际落 E 盘，
  AGENTS.md 规则 5 写的 C 盘路径对 wrapper 不生效（2026-11-28 实测踩坑：发行版装 C 盘 wrapper 不认）。
- 依赖：MC/loader/fabric-api 版本沿用主模组 1.20.1；JEI 取 `mezz.jei:jei-1.20.1-common-api` /
  `jei-1.20.1-fabric:15.75.0.243`（blamejared maven，modCompileOnly + modRuntimeOnly）。
  Gradle 9.8.0 发行版首次下载经用户批准使用腾讯云镜像（官方源经代理仅 ~35KB/s）。
- modid：`jei_todolist`；包：`com.todolist.jei`（归属 todoList 家族命名）；许可证 MIT（随主模组）。
- 源码结构：
  - `JeiTodoListPlugin`（插件入口 + 图标 + 注册按钮工厂）
  - `button/`（按钮工厂 + 按钮控制器）
  - `generate/`（配方布局 → 导入 JSON）
  - `bridge/`（投递层：MVP 落文件 + 聊天提示；直调通道预留）

## 5. 后续切片（不承诺，按序评估）

1. 内存直调通道：依赖主模组 fabric jar（loom 本地 maven + `modCompileOnly`），直调 `TaskImporter` 入口
   （需主模组承诺导入入口 API 稳定）；
2. 深层材料展开：JEI 索引按输出反查递归（复用主模组语义规则表）+ 简化确认界面；
3. 与已有收集任务去重（主模组材料反推 §10 遗留问题 1，需主模组侧先定）；
4. 团队作用域（等导入格式 v2）；EMI 适配与多版本同步（按 8 分支矩阵评估）。

## 6. 实机冒烟记录（v3 链路，2026-11-28，首验即闭环）

**环境**：实例 `E:\MC\modtest\versions\1.20.1-Fabric 0.19.5`（loader 0.19.5 + fabric-api 0.92.12 +
主模组 1.4.3），存档「新的世界」（allowCommands=1），玩家 EC_XY，JDK 17，`launch-client.py` Quick Play 直启。
JEI 需升到 **15.75.0.243**（按钮 API `addRecipeButtonFactory` 自 15.38.0，实例旧版 15.12.2.51 不含；
0.15.11 实例因 JEI 新版依赖 loader ≥0.19.4 / api ≥0.92.11 / mezz_config 而不可用，改用 0.19.5 实例）+
**mezz_config 0.7.1**（JEI 15.75 硬依赖，Modrinth 7tEfOcA7；maven 缓存里的 jei jar 是未处理模板形态，
运行时 jar 必须取 Modrinth Release）。附属 jar 由 `build-local-17.bat build` 产出后拷入 mods。

**驱动序列**（v3 复用，脚本在 `smoke-reports/20261121-gui-verify/scripts/`，产物在 `20261128-jei-addon-smoke/`）：
ime 切英文 → mc-focus → maximize → E 开背包 → JEI 搜索框输入「箱子」（WM_CHAR 直发中文，不依赖 IME）→
点物品开配方列表 → 点合成配方 → 悬停确认按钮 tooltip → 点击按钮 → 聊天回显 + config JSON 数据断言 →
ESC×2 回世界 → SLASH 聊天栏 `/todo import "<正斜杠路径>"` → mv.db mtime + HUD 任务树判定。

**结果**：验收 1/2/3 全 PASS（§2 勾选），F2 截图 + JSON 解析 + mv.db mtime 三通道留档。

**本轮发现并修复的缺陷（附属侧）**：
- D1 任务标题双重 `[item:]` 包裹：lang 模板已含 `[item:%s]`，代码又传带 markup 的参数——模板改回
  `收集 %s ×%s`，参数保持 markup。已修复并实机复验。
- D2 聊天提示路径不可用： brigadier `string()` 参数把 `\` 当转义序列（`\M` 等直接报「含无效的转义
  序列」）、带空格路径不加引号则「参数组应有空格分隔」。修复：提示统一 `/todo import "<正斜杠路径>"`
  （`Path.of` 原生接受 `/`，引号 + 正斜杠双保险）。已修复构建部署，待下次进游戏随用随验。
- D3（记录，非缺陷）：JEI 对 tag 输入（#planks）自动轮换显示候选物品，生成时记录的是点击瞬间所见
  变体（所见即所得；本轮 oak→crimson→warped 均属正常）。深层展开切片时可考虑改取确定性候选。

**主模组侧确认**：`/todo import` 的 `file` 参数为 `StringArgumentType.string()`（支持引号包裹，不吞空格），
配正斜杠路径即用，主模组无需改动。

## 7. 第二轮：用户四项反馈修复（2026-11-28，实机复验通过）

| # | 反馈 | 处置 |
|---|---|---|
| 1 | tooltip 中 todoList 应中文化 | 「生成 todoList 任务」→「生成待办列表任务」（zh_cn；英文界面保持 todoList） |
| 2 | 聊天栏一大堆提示应去掉 | 改原版**系统 Toast**（右上角、渲染在 Screen 之上、自动消失、不进聊天记录）：先试 actionbar（`displayClientMessage(msg, true)`）失败——**打开 Screen 时 actionbar 不渲染**，点击发生在配方界面内等于看不见；Toast 经 `SystemToast.multiline`（token 借 `SystemToastIds.PERIODIC_NOTIFICATION` 中性 id），标题「已生成 N 条待办任务」+ 第二行「导入命令已复制到剪贴板…」 |
| 3 | 每次点击生成一份 JSON 不好 | 改**固定单文件覆盖写** `config/jei_todolist/import.json`，导入命令随之固定；完整命令（`/todo import "<正斜杠路径>"`）每次复制进系统剪贴板，提示条不再展示路径。彻底不落文件待内存直调通道 |
| 4 | tag 多候选材料（多种木头可合成箱子） | 附属侧：材料按配方界面**所见变体**记录（WYSIWYG），多候选时任务 description 自动附「存在多种可选物品，可在待办界面编辑触发目标」说明；**根治 = 主模组 tag 级收集触发器**（如"任意木板×8"），属触发器引擎扩展，需按需求准入三问在主模组侧立项 |

**附带发现（D4）**：JEI 对配方界面按钮的 `onPress` 存在**按下 + 释放双重回调**（一次物理点击触发两次，
首轮冒烟聊天栏"两组消息"、Toast 双弹均此根因）→ 控制器加 250ms 去抖窗口。

**实机复验**（verify1-tooltip / verify3-toast / verify4-toast-debounced 三轮截图 + 剪贴板 + config 目录 +
import.json description 四通道）：tooltip 新文案、单 Toast、单文件、tag 说明全部 PASS。

**环境操作注意（本轮踩坑）**：重启实例前必须确认旧的 MC 进程已全部退出（按 `MainWindowTitle -like
'*Minecraft*'` 定位游戏进程，StartTime 批量匹配不可靠），否则前实例持有世界锁，后实例卡在标题界面进不去世界。

## 8. 第三轮：直通导入通道（2026-11-28，实机 PASS）

**用户反馈**：还要手动粘贴命令导入太麻烦，要求后台直接调接口生成。

**实现（零编译耦合的直通模式）**：投递层加 `canAutoImport` 门控——`getSingleplayerServer() != null`
（单人/局域网主机，集成服务端同 JVM 才能读客户端本地文件）+ `isModLoaded("todolist")` + 玩家就绪 +
命令 ≤256 字符（聊天命令包上限）。通过后 `player.connection.sendCommand(去斜杠命令)` 程序化直发
`/todo import "<正斜杠路径>"`（等价玩家敲命令，不经聊天框），服务端读固定文件落库；Toast 第二行变
「已自动导入到待办列表，结果见聊天栏」。不满足门控（主模组缺失 / 专用服）回退剪贴板兜底。

**实机复验**（verify5-direct-import.png + mv.db mtime 22:15:28→22:17:07）：单次点击 → Toast「已自动导入」
+ 聊天栏仅一行结果回显「已导入 2 条任务（父任务 1 条、子任务 1 条）。」+ HUD 立即出现新任务组。
导入文件此时退化为命令传输载体（仍固定单文件）。

**附带修正**：L3 链路「轮询世界就绪」的日志 mtime 防呆条件移除——世界进入后日志转安静、mtime 不再
前进，轮询启动晚于该时刻会导致条件永不成立空转 200s；MC 每次启动重建 latest.log，grep 尾部即可。

**遗留**：导入结果回显仍是主模组的一行聊天消息；若要完全无声，需主模组提供导入 API 或静默参数
（属主模组侧改动，待评估）。剪贴板兜底文案已改为「未检测到待办列表主模组，导入命令已复制到剪贴板」。

## 9. 第四轮：触发时机修正 + 去重提示（2026-11-28，实机 PASS）

**用户反馈**：① 鼠标按下触发一次、松开又导入一次，应只在松开时触发（不要时间窗去抖）；
② 聊天已有导入结果回显，右上角 Toast 重复提示观感不好。

**修复**：
- **触发时机**：日志实测确认双回调路径——按下瞬间的**模拟路径**（`isSimulate()==true`，对应 JEI
  `IconButton.beginInput` 的 simulate 分支）+ 松开路径（`ButtonPress.complete`）。控制器改为
  **过滤 simulate 回调、只处理释放路径**，删除原 250ms 时间窗去抖。日志留两行标记
  （`onPress ignored (simulate path)` / `onPress handling (release path)`）便于后续排查。
  实测一次点击：simulate 忽略 1 行 + release 处理 1 行 + 服务端 `COMMAND_RESULT_TRIPLET
  code=1 messageKey=command.todolist.import.success` 各一条，导入仅执行一次。
- **去重提示**：直通模式不再弹 Toast（聊天回显即反馈）；Toast 仅保留在兜底模式（剪贴板）与
  错误场景（写文件失败）。`saved_direct` 文案键删除。

**实机复验**（verify6-release-only.png + 日志）：单次点击单次导入、无 Toast、聊天一行回显。
**另注**：本机 Git Bash 的 grep 是 ugrep 别名，对 latest.log 检索会静默失败，日志检索用 python。

## 10. 第五轮：数量档位按钮组（2026-11-28，实机 PASS）

**用户需求**：生成时指定目标物品数量。用户原始设想「悬停按钮弹出可调数量小组件（默认 1、
键盘直输 / 滚轮调整、与按钮同组件无空隙）」。

**API 约束（调研结论，三条硬边界）**：
1. JEI 1.20.1 第三方 API 无滚轮 / 键盘通路——`IIconButtonController` 仅点击回调 + tooltip + 图标；
   `IRecipeCategoryDecorator` 只有 draw/tooltips（纯视觉，收不到输入）；
2. **鼠标事件 modifiers 恒为 0**——`UserInput.fromVanilla(鼠标路径)` 构造时硬编码
   （键盘路径才带真实 mods），`IJeiUserInput.getModifiers()` 对任何鼠标点击恒 0，
   Shift/Ctrl 修饰键分支对真实玩家同样无效；
3. 侧边按钮堆叠为纵向且坐标由 JEI 内部按可见性分配（`updateBounds` 只在布局定位时执行），
   隐藏→显示的按钮拿不到坐标（实测悬停浮现失败），且横排无自由度。

**最终落地（用户逐轮拍板：步进三键 → 单键+Shift → 两键）**：**生成 + 档位 两按钮**——
- `[×N]` 生成（上方，注册顺序后）——普通点击按当前倍率生成；
- `[×N]` 档位（下方，先注册）——点击循环 1 → 10 → 64 → 1；
- 两键图标均为自实现 `IDrawable`（`QtyTextDrawable`，原版字体实时渲染 ×N，超宽自动缩小），
  档位切换时同步刷新；
- 倍率语义 =「按该配方做 N 次」：目标与材料同步 ×N、精确整除（`RecipeTaskJsonBuilder` 增
  multiplier 参数）；
- 数量状态 `RecipeQuantityState`：WeakHashMap 按布局弱引用（界面切换重置 1），档位即倍率值；
- 两键相邻常驻（2px 间距），无悬停生命周期 → 无鼠标跨空隙问题；比三键方案少占 1 个堆叠位。

**实机复验**（verify15 两键 ×1 → verify16 点档位后两键同步 ×10 → verify17 生成 ×10 + mv.db +
HUD「收集 箱子×10 0/10 → 收集 诡异木板×80 0/80」+ 聊天一行回显）：全链路 PASS。

**实现坑**：1.20.1 `PoseStack.translate/scale` 需三参（含 z 轴）。

**后续可选**：若需要任意精确数量（非 1/10/64 档位），两条路径——主模组导入命令支持数量覆盖参数，
或 JEI 升级后 API 具备输入通路时重评估；当前档位 + 导入后编辑（主模组触发器编辑已有）已覆盖主要场景。

## 11. 数量调整交互（最终形态，2026-11-29 实机验证）

**用户定稿交互**：**单按钮 + 悬停提示框展示目标数量 + 三种调整方式（滚轮 ±1 / 上下方向键 ±1（按住连续） /
数字键直接输入（"1"、"6" 连输 → 16，1.5s 空闲重开））+ 点击生成**；数量只在悬停存活期有效，
离开后重悬停即重置 1（非全局参数）。提示文案精简为单行
「目标数量 %s（可通过滚轮、上下箭头、数字键进行调整）」。

**实现**：
- 滚轮：mixin 进原版 `MouseHandler.onScroll(JDD)V`（HEAD 可取消）——fabric ScreenMouseEvents
  滚动事件在 1.20.1 实测不触发（AFTER_INIT 挂接成功但事件不来），改原版 mixin（稳定目标）；
  PostMessage WM_MOUSEWHEEL 不被 GLFW 处理，自动化注入需 SendInput；
- 方向键 / 数字键：mixin 进原版 `KeyboardHandler.keyPress(JIIII)V`（HEAD 可取消）——方向键
  PRESS+REPEAT 均生效（按住连续调整）；数字键仅 PRESS 生效（防长按重输），1.5s 空闲重开拼接，
  上限 99,999,999 钳制（原 9999 为防御性拍脑袋值，已放宽；输入缓冲与数量乘法均需防 int 溢出：
  缓冲 min(99,999,999, base×10+d)，配方数量乘法用 long 运算 + 饱和钳制 Integer.MAX_VALUE）；
  方向键调整会清空数字缓冲（切换调整方式）；
- 悬停会话：`touchHover` 每帧续期 + 新会话检测（离开超 300ms 重悬停 → 数量重置 1、缓冲清空）；
- 构建坑：loom 1.17 起 mixin AP 默认关闭，须 `loom { mixin { useLegacyMixinAp = true } }`
  显式开启（否则 refmap 不生成、运行期解析失败）；注入目标描述符务必与实际方法一致
  （keyPress 实为 JIIII 五参，写 JIII 导致 refmap 映射失败、运行期崩溃一次）。

**验证记录**：滚轮链路 PASS（提示框回显 ×3、生成 ×3 落库、用户自行实测确认）；数字键 D6 事件
到达确认（tooltip 显示 6）；**大数量全链路 PASS**——postkeys 新增 seq 连发模式（单次调用内
40ms 间隔连发多键，解决跨 powershell 调用间隔超 1.5s 导致数字缓冲重置的自动化问题），
连输 "5","0","0","0","0" → 50000 → 生成 → HUD「收集 箱子×50000 0/50000 → 收集 竹板×400000
0/400000」+ mvdb 写入。方向键 PRESS/REPEAT 链路与数字键同路径（代码共用），按住方向键
连续调整经用户手工确认 PASS。数量上限放宽至 99,999,999（原 9999 为防御性拍脑袋值），
数量乘法改 long 运算 + 饱和钳制 Integer.MAX_VALUE，大数量 50000×8=400000 落库实测无溢出。

**环境坑追加**：验证期间用户可能手动还原/调整游戏窗口，自动化驱动前须用 `kill-mc.ps1`
清场并重启（窗口尺寸/焦点状态不可假设）；postkeys 键表 UP/DOWN 的 vk 必须用 GLFW 键码
（265/264），scancode 才是 0x48/0x50。

## 12. P0 收尾实机：无主模组 / 非 OP / 专用服（2026-12-01，实机 PASS）

> 2026-11-29 接入导入包与 tag / NBT 目标、2026-11-30 三模块拆分与 Forge 实机两轮的过程记录在
> `dev/smoke-reports/20261129-addon-import/README.md`，本文未单列。本轮同时完成的 P1 代码与工程清理、
> P2 离线单测（`RecipeImportDocumentBuilder`，7/7）记在附属仓库 `TODO.md` 已完成区；本节只记实机与顺带发现的缺陷。

**范围**：补齐此前未覆盖的场景——无主模组（§0 第 4 项验收）、非作弊单人、专用服跨端导入包，以及 Forge 侧的滚轮 / 按键调整。

**环境**：附属 Fabric jar sha256 前 24 位 `2160fc1786fe016fe112e94e`、Forge jar `43fb67c8247079bfe8133a35`（MixinConfigs 修复后重建）；
主模组 `todolist-*-1.20.1-1.4.3.jar`（11-29 本地构建）；客户端实例 `1.20.1-Fabric 0.19.5` / `1.20.1-Forge_47.2.0`；
专用服 `E:\MC\server\fabric-1.20.1`（25565）、`E:\MC\server\forge-1.20.1`（25566）。
报告与证据：`dev/smoke-reports/20261201-addon-p0-verify/`。

**实机结果**：

| 场景 | 结果 | 证据 |
|---|---|---|
| A1 Fabric 无主模组 | PASS | 按钮可用；滚轮 1→2；点击落 `config/jei_todolist/import.json`（箱子 ×2 + `#minecraft:planks` ×16）、命令进剪贴板、系统 Toast；`NoClassDefFoundError=0` |
| A2 Forge 无主模组 | PASS（修复后） | 同上，另验数字键 →5；`NoClassDefFoundError=0` |
| B Fabric 非作弊单人（`allowCommands=0`） | PASS | 点击后走导入包，服务端 `imported 2 personal tasks`，回执 `success=true code=ok`，HUD 刷新 |
| C1 Fabric 专用服（`commandAccessMode=OP_ONLY`，非 OP 账号 `EC_XY_SUB`） | PASS | 服务端只装主模组；跨 TCP 导入包落库 2 条，回执 `success=true`，HUD 出现 `收集 箱子 ×2` / `任意木板 ×16` |
| C2 Forge 专用服 | 未覆盖 | 三次尝试均卡在联机阶段，见下 |

权限场景的说明：B、C1 都没有做「同一账号同一配置下 `/todo import` 被拒」的反向对照；「导入包不经命令权限」
依据的是主模组文档的权限语义（`docs/in-progress/feat-task-import-network-packet.md`）加上述正向结果。
局域网客机、大清单分块仍未覆盖。

**顺带发现并修复（高优先级）——Forge 产物未声明 `MixinConfigs`**：11-30 的 Forge 实机只测了默认 ×1 点击，没覆盖滚轮 / 按键。
本轮 A2 首跑发现 Forge 下滚轮与数字键都不生效（且不崩溃）。查产物 jar：`META-INF/MANIFEST.MF` 只有 `Manifest-Version`，
`jei_todolist.mixins.json` 里也没有 `refmap` 字段。修复：`forge/build.gradle.kts` 增加
`loom { forge { mixinConfig("jei_todolist.mixins.json") } }`，重建后 MANIFEST 含 `MixinConfigs`、mixin 配置关联 refmap，A2 复验 PASS。
机制（2026-12-05 反汇编 47.2.0 的库核实）：Forge 的 `MixinPlatformAgentMinecraftForge` 只改写了 `getSideName()`，
`prepare()` 继承 Mixin 原版 `MixinPlatformAgentDefault`，只读 jar **MANIFEST** 的 `MixinConfigs` 等属性；
加载器各 jar（fmlloader / fmlcore / javafmllanguage / forgespi / securejarhandler）里没有读取 `mods.toml` `[[mixins]]` 的代码。
所以 Forge 47 只认 MANIFEST，附属 `mods.toml` 里的 `[[mixins]]` 声明单独存在时不生效（实测）。
附带发现：主模组 Forge jar 自带的 `todolist.mixins.json` 既不在 MANIFEST 也不在 `mods.toml` 里，从未被加载——目前列表为空所以无害，
但今后若往里加 mixin 会踩同一个坑。Fabric 走 `fabric.mod.json`，不受影响。

**Forge 专用服卡点（C2，未覆盖）**：附属是 client-only、服务端不装附属，卡点与附属无关。
1. 服务端只装主模组：客户端的 `mezz_config:server_config` 渠道被拒 → `mismatched mod channel list`（提示服务器缺少 MezzConfig）。
   Forge 握手要求两端网络渠道一致，JEI 的硬依赖 `mezz_config` 在客户端注册了渠道。
2. 服务端补装 JEI Forge 15.75.0.244 + mezz_config 0.7.1 后 Quick Play 直连：当时在两端 `debug.log` 看到服务端走 modded 握手并派发
   22 条消息，客户端却按原版握手起步，之后无回应直至超时（这两行日志已被后续启动覆盖，无法从留档复核）。Forge 客户端靠服务器列表
   ping 回的 `forgeData` 决定走 modded 握手，直连跳过了这步。
3. 改走服务器列表：本机直启环境下列表 ping 显示「无法连接至服务器」，未跑通。

覆盖缺口评估：跨 TCP 导入包链路已由 C1 覆盖，Forge 侧 `ClientImportSupport` 调用已由 11-30 Forge 单机覆盖；残余的是
「Forge 专用服 + 主模组导入包」这一组合本身，主仓库此前也没跑过 Forge 专用服。

**驱动流程教训（本轮多次点偏，被用户中断指正后纠正）**：
- **窗口必须最大化**：小窗口（870x519）与最大化后的 JEI 布局坐标差异很大，沿用估算坐标会点偏；
- **进服后等提示框消失再取坐标**：`jei-client.ini` 的 `toastReflowEnabled = true`，初次进入多人游戏的右上角提示会把 JEI 物品列表往下挤；
- **发送字母键前确认输入法**：`R`（JEI 查看配方）被中文输入法拦截，需先用 `ImmSetConversionMode` / `ImmSetOpenStatus` 切到英文；
- **打开配方的方式随背包类型而变**：单机测试存档是创造模式（`level.dat` 的 `GameType = 1`），JEI 列表左键点物品即切配方；
  专用服上是生存模式背包，左键只悬停，要悬停 + `R`；
- **用日志判定**：`onPress handling (release path…)`、`[task-import] imported …`、`Task import result: success=true` 是硬信号，
  截图上的悬停不等于点击生效；
- 全新离线名（`NonOpPlayer`）首次进专用服超时（原因未深究），改用服务端 `usercache.json` 里已有的 `EC_XY_SUB`
  （不在 `ops.json`，非 OP）。

**环境还原**：测试中移动过的主模组 jar、改过的 `level.dat`（`allowCommands`）、专用服 mods 与 `config/todolist.json` 均已还原。

## 13. 去掉成功路径的 Toast（2026-12-05，实机 PASS）

**用户反馈**：「点击生成按钮后右上角还会弹出提示，之前不是说去掉这个提示吗」。

**核对**：§9 第四轮的定稿是「直通模式不再弹 Toast（聊天回显即反馈）；Toast 仅保留在兜底模式（剪贴板）与错误场景」。
2026-11-29 把投递切到导入网络包时，在成功回执上加回了「已导入 N 条待办任务」Toast（`TodoDelivery.onImportReceipt`），
理由是包通道不跑命令、没有聊天回显——这与 §9 相悖，且当时没有单独向用户确认。

**修复**：`onImportReceipt` 成功时直接返回，失败仍按结果码弹系统 Toast；剪贴板兜底、「该配方没有产物」、「导入文件写入失败」
三类提示不变；删除不再使用的语言键 `gui.jei_todolist.message.import_success`。包通道成功时主模组只写服务端日志、不发聊天消息
（`TaskImportPackets` → `TaskImportService.importJson`；聊天回显只有 `/todo import` 命令通道才有），所以成功路径现在完全无声，
反馈只靠 HUD 即时刷新。

**实机**（单机、主模组在场，箱子配方滚轮到 ×2 后点击，点击后把光标移开再截图）：

| 加载器 | 日志 | 截图 |
|---|---|---|
| Fabric | `onPress handling (release path, quantity x2)` → `[task-import] imported 2 personal tasks` → `Task import result: success=true, code=ok, total=2` | 点击后约 0.6 s、2.3 s 右上角均无 Toast；HUD 出现 `收集 箱子 ×2 1/2`、`收集 任意木板 ×16 0/16` |
| Forge | 同上 | 右上角均无 Toast；HUD 出现 `收集 箱子 ×2 0/2`、`收集 任意木板 ×16 0/16` |

证据：`dev/smoke-reports/20261201-addon-p0-verify/fabric-sp-toast-2-after-click.png`、`forge-sp-toast-2-after-click.png`
及各自的 `-3-after-2s.png`。

- **失败 Toast 分支未实机触发**（需构造失败回执），只过了构建与代码走查。
- **主模组自己的「任务完成」通知不是附属提示**：按 ×1 点击时屏幕上方中间出现「任务完成 / 收集 箱子 ×1」（`TodoToastRenderer`），
  因为该存档的玩家身上已有箱子，导入的收集任务瞬间判定完成。任何任务完成时它都会出现；验证时改用 ×2 让任务保持未完成。

**驱动流程补充教训**：
- **JEI 按钮列的纵向位置不固定**：同一个最大化窗口下，成书按钮在专用服场景位于 (1108, 355)，单机场景位于 (1108, 385)。
  首次沿用旧坐标时点击落在空白处，靠日志里没有 `onPress` 发现。坐标必须从点击前的实时截图量取；
- **`latest.log` 是上一轮的残留**：新进程启动后才重写，启动后立刻轮询就绪标记会误判（实测 `JEI ready in 0.1s` 而窗口还不存在）。
  需同时满足「日志内容相对启动前已变化」且含就绪标记，并等窗口标题进入世界。

**同日决定**：附属暂不发布，发布准备保持未启动（见附属仓库 `TODO.md`）。

## 14. 多分支同步：附属五线移植与构建验证（2026-12-19，构建口径）

主模组 2026-12-14 完成导入类能力八分支同步、2026-12-15 全量在线构建补验 PASS 后，附属 jei-for-todolist 于 2026-12-19 按 JEI 按钮 API 覆盖面完成五条同名分支移植与构建验证（分支均自近线切出，全部仅本地提交未推送）：

- **1.21.1**（Fabric + Forge + NeoForge，JEI 19.76.1.484，Gradle 8.11.1 / loom 1.13.467 / Java 21）：首个移植线，建立移植范式——变体目标改 1.21 数据组件语法 `id[组件ID=SNBT,...]`（主模组 1.21+ `TriggerTarget` 判 `id{nbt}` 非法）、`ResourceLocation.fromNamespaceAndPath`、Toast 改 `SystemToastId`、新增 neoforge 模块（`loom.platform=neoforge` + `neoforge.mods.toml [[mixins]]`）。`:common:check` 自测 7/7 + 三加载器 build 全绿。
- **1.21.9-1.21.11**（仅 1.21.11 档，Fabric + NeoForge，JEI 27.55.0.122，Gradle 9.5.0 / loom 1.17.491）：`ResourceLocation` 改名 `Identifier`；键盘 mixin 换 `keyPress(long,int,KeyEvent)`（反汇编 GLFW 接线确认第二参仍为动作值；refmap 正确产出 intermediary 映射）；Toast 访问器 `getToasts` → `getToastManager`；按线裁剪 forge 模块。构建全绿。
- **26.1.x**（26.1 / 26.1.1 / 26.1.2 三档全构建，Java 25）：MC 26.1+ 去混淆——全部模块改 `dev.architectury.loom-no-remap`，无 mappings / refmap / `mod*` 依赖配置；三档矩阵 `gradle/version-matrix.properties` + `build-local-26x.bat <档>`（findstr 键匹配带尾随 `=` 防前缀串扰、-P 整引号转发防 `<`/`>` 被当重定向）；元数据占位符按档展开；JEI 构件名随线不随档（29.54.0.123 只发布在 `jei-26.1.2-*` 构件名下，附属用 `jei_mc` 属性解耦）。三档全绿。
- **26.2**（Fabric + NeoForge，JEI 30.48.0.244）：Toast 静态工厂 `multiline(Minecraft,…)` 移除，`addOrUpdate` 直接收 `ToastManager`（经 `Minecraft.gui` 字段）。构建全绿。
- **26.3**（Fabric + NeoForge，JEI 31.25.0.136，SDL 输入世代）：GLFW 从 MC 移除——输入常量改 `InputConstants`（SDL 扫描码域，数字键非 ASCII 顺序改逐键判等），键盘 mixin 取 `KeyEvent.shortcutKey()`（vanilla 与 KeyMapping 同域）；组件补丁 `entrySet()` 移除改 `split().added()` + `TypedDataComponent.encodeValue`。构建全绿。

网络环境记录：`maven.neoforged.net` 存在 DNS 污染（连接超时会中断整条 Gradle 解析），附属仓库列表已做内容过滤（blamejared 提前 + 平台仓库排除 loom 本地组）；26.x 三线 JEI 按钮 API 已下载 `-common-api` jar javap 实证（此前 ROADMAP 附录 A 为发布日期推断）。

实机验证未做（口径对齐主模组八分支同步轮＝构建验证）；各线实例已具备（1.21.1 三平台、其余线双平台），实机排期待定。附属侧 as-built 细节见 `dev/jei-for-todolist/docs/in-progress/feat-jei-addon.md` §12。

### 14.1 五线实机核心冒烟（2026-12-26，11/11 PASS）

附属五分支实机验证完成（Quick Play 单机核心冒烟：直启 + 悬停+R + 数字键/滚轮/点击 + 导入包回执与落库断言），证据 `dev/smoke-reports/20261226-addon-multiline-verify/`（逐轮截图、log-hits、README 含完整差异记录）：

- **1.21.1**：Fabric PASS、Forge PASS（首把遇 Forge 52.1.10 开局 `LootModifierManager` 竞态崩——Forge 自身 bug 与附属无关，重试通过）、NeoForge PASS（实例经用户升级至 NeoForge 21.1.268 后于同日补跑；此前在 21.1.220 上的失败尝试反向实证了 `neoforge.mods.toml [[mixins]]` 真实生效——崩溃堆栈可见附属 mixin）。
- **1.21.11 / 26.1.2 / 26.2 / 26.3**：Fabric + NeoForge 双平台全 PASS（26.1.x 跑 26.1.2 代表档；26.3 为 SDL 输入世代，`InputConstants.shortcutKey()` 域的数字键与滚轮移植实机生效）。
- 每轮落库证据：`imported 2 personal tasks (1 subtasks)`（礼盒箱父目标 + `#minecraft:planks` tag 子目标）+ `Task import result: success=true`。

实机发现并已修复（各分支已提交）：① 附属 1.21.1 分支 JEI 下限低于 getTagKey 引入版本（19.52）——中间版本 JEI 点击即崩，元数据提限；② Fabric Loader 不认 Maven 区间写法 `[x,)` 与 JEI 四段版本号的比较（26.x 线模组解析直接失败）——三分支 `jei_dependency` 改 `>=` 写法；③ 附属驱动层适配：SDL 世代 `keybd_event` 注入失效需走 `PostMessage`/`mouse_event`、12 月圣诞礼盒箱子渲染干扰按钮像素扫描、NeoForge 线主模组 HUD 大面板遮挡 JEI 列表时需临时 `enableHud=false`。

26.1 / 26.1.1 Fabric 抽查（2026-12-26）＝环境不可行：JEI 29.54 依赖栈断在 mezz_config（全部版本精确锁 minecraft 26.1.2、blamejared 无 26.1/26.1.1 构件；Modrinth game_versions 声称覆盖与真实依赖链矛盾）——这两版本上附属因 JEI 缺席静默不激活，无害，实例已回滚。其余未覆盖：专用服 / 无主模组兜底 / 局域网客机（沿用 1.20.1 验收梯度）。本轮网络环境记录：blamejared 间歇极慢且下载任务曾两次被中止（Forge jar 截断损坏，从 Modrinth CDN 重下解决）；`maven.neoforged.net` DNS 污染导致 1.21.1-NeoForge 实例 loader 升级被阻（待用户处理）。

### 14.2 26.4 线：附属移植 + 实机（2026-12-26，4/4 PASS）

主模组 `26.4.x` 分支适配 MC 26.4 / 26.4.1（680431f）后，附属同日完成移植与实机验证（分支 `dev/jei-for-todolist` `26.4.x`，自 26.3 切出）：

- **源码零改动**：26.4.1 merged jar javap 实证 vanilla API 与 26.3 全对齐（`keyPress(long,int,KeyEvent)` / `onScroll(JDD)V` / `Gui.toastManager()` / `getComponentsPatch().split()` / `Identifier` / `InputConstants` SDL 常量同值）；JEI 32.5.0.18 附属用到的全部 API 签名兼容。
- **JEI 26.4 线渠道变化**：不再发布 blamejared maven（pom/jar 404），附属编译期改本地 jar 供给（`jei_devlibs` / `-Pjei_api_jar`，同 `todolist_devlibs` 范式）；JEI 与 mezz_config 的 minecraft 依赖均为范围 pin `>=26.4 <26.5`（26.1 时代的精确锁问题已由上游修复），双档通用。
- **构建**：26.4 / 26.4.1 双档 `:common:check` 7/7 + Fabric / NeoForge build 全绿（loom 1.17.495）。
- **实机**：26.4 / 26.4.1 × Fabric / NeoForge 四轮核心冒烟全 PASS（`imported 2 personal tasks` + `success=true`，含 `#minecraft:planks` tag 子目标），证据 `dev/smoke-reports/20261226-addon-264-verify/`。
- 过程坑：实例根目录部署的 jar 不被游戏加载（核对 `Loading N mods` 清单可发现）；SDL 世代 R 需走 `PostMessage`（`keybd_event` 失效）；JEI 列表行位置按截图标定。

未覆盖：专用服 / 无主模组兜底 / 局域网客机（沿用验收梯度）。
