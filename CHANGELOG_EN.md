# Changelog (English)

All notable changes to this project will be documented in this file.

Date format: `YYYY-MM-DD`

## [1.4.4] - 2026-12-26

### New Features

- **Task batch import (JSON format v1, experimental)**: New `/todo import <file> [project]` command imports JSON task lists produced by external tools (JEI/EMI add-ons, AI output, or hand-written files) as a task tree, including parent/child tasks, triggers, and `[item:<id>]` markup. Imports are atomic per file and aggregate field errors; v1 covers personal tasks only, with exact project ID/name matching.
- **Import format v2 / team project import (experimental)**: The document top level accepts an optional `scope` (`personal` / `team`). With `scope=team`, task trees can be imported into team projects; imported team tasks start unassigned, and permissions reuse project roles (project manager / lead / OP, with regular members subject to `allowMemberCreate`). v1 documents remain fully compatible.
- **Trigger targets support item tags and NBT / component variants (experimental)**: Trigger targets follow `/give` syntax and support item tags (e.g. `#minecraft:planks`, counting any tag member) and item variants carrying NBT / component data (e.g. potions, enchanted books, matched by subset). Covers collect and craft triggers, and the trigger editor, material reverse-derivation, and import format all support the new targets; H2 schema upgraded to v4 with an automatic backup before upgrade.
- **Task import network channels**: New client → server import packets (`todolist:import_tasks` / `import_tasks_chunked` / `import_tasks_result`) let add-ons such as JEI/EMI push task trees in one click; they share `TaskImportService` parsing, validation, and persistence with `/todo import`.
- **Server self-test expanded to 18 scenarios**: `/todo selftest` adds import, team-import, and trigger tag/variant scenarios (12 → 18) for faster post-upgrade verification.

### Improvements & Fixes

- **Storage pipeline converged to H2-only**: Removed all remaining NBT file storage code (dead NBT file branches in task/project/player-state stores, `StorageBackendFactory`, config comments, and command fallback branches), so maintainers only need to understand one storage path; `storageBackend` accepts only `h2`, and legacy `nbt` values fall back automatically on load; legacy NBT data (`.dat`) still migrates into H2 on first access, and the Task NBT serialization format used by item title markup and network sync is unchanged.
- **H2 starred-project writes hardened**: HUD starred-project writes now deduplicate and trim blank entries automatically, aligning with the database unique index and avoiding unique-constraint conflicts from malformed data.
- **Test infrastructure migrated to H2-only**: GUI offline tests switched entirely from NBT paths to embedded H2, isolate storage namespaces per case, and wait for async loads to finish to avoid cross-case leakage; cases relying on NBT file semantics (NBT fallback writes, `.dat` backup recovery) were retired, with data-safety semantics covered by H2 availability handling (explicit errors instead of silent data loss) and `/todo h2 backup` / `restore`.
- **Documentation updates**: `docs/guides/storage-backend-h2-guide.md` was rewritten as an H2-only guide (removed NBT switching and deprecated TCP sections), and `docs/completed/nbt-storage-removal.md` was added to document the cleanup scope and decisions.
- **Override source-set fixes**: Fixed the NeoForge bridge local-server detection initialization in the `v1_21_2` override source set, and backfilled the missing `/todo import` command plus storage/HUD copy drift in the `v1_21_5` / `v1_21_6` override source sets.

## [1.4.3] - 2026-11-08

### New Features

- **Task triggers**: Tasks can now auto-complete via five event types — collect items, kill entities, break blocks, craft items, and earn advancements. A GUI trigger editor is included (add / edit / clear via the task right-click menu); team tasks must be claimed before they participate; completing a parent cascades to all unfinished descendants.
- **Material reverse-derivation task generation (experimental)**: Derive all required materials from a target item and generate collect tasks in one click, with a horizontal recipe-tree preview supporting node expansion, recipe switching, and held-item counts; accessible from the quick-add row.
- **Item markup in task titles**: Titles support `[item:<id>]` syntax and render the matching item icon in lists and HUD; the item picker supports searching by localized names; double-click a task row to quickly edit its title.
- **Server self-test command**: New `/todo selftest` command family (admin) covering storage round-trips and trigger semantics across 12 scenarios for quick post-upgrade verification.

### Improvements & Fixes

- **Fixed ghost tasks**: manually checking off or auto-completing a parent no longer leaves subtasks invisible in both the pending and done lists.
- **HUD default adjustments**: Pending visible count default 5 → 12 (done count unchanged); HUD list source now defaults to "current project", initially the default personal project; existing configs are unaffected.
- **H2 engine repackaged as Jar-in-Jar**: Delivered as a nested jar instead of a thousand loose classes — avoids class conflicts with other mods embedding H2 and reduces platform auto-scan false positives.


## [1.4.2] - 2026-10-28

### Improvements & Fixes

- **Removed world-entry system hints**: The mod no longer pushes H2 storage mode and admin command hints to admins after joining a world; the commands remain available via `/todolist h2 status`, `/todolist h2 backup`, `/todolist h2 reload-db`, and `/todolist h2 health`.
- **Removed H2 TCP external access**: To satisfy CurseForge security review requirements, the H2 TCP server and its external account system have been removed entirely, along with the `/todo h2 restart-tcp` and `/todo h2 reset-password` commands. Legacy fields (`tcpEnabled`, `port`, `accounts`, ...) in `config/todolist-h2.json` are deprecated and silently ignored (the `databasePathOverride` option is kept). To inspect data with external tools, use the backup-copy route: create a backup via `/todo h2 backup`, then open the extracted database copy read-only with H2 embedded mode (see `docs/guides/h2-external-client-guide.md` in the repository).
- **GUI auto-save enabled by default**: The GUI edit auto-save toggle now defaults to on.

## [1.4.1] - 2026-08-16

### New Features
- **Subtasks are now supported**: Tasks can now contain subtasks, making it much easier to break larger goals into smaller, manageable steps.
- **Parent-task actions are more convenient**: From a parent task, you can now complete or uncomplete its direct subtasks in one step, and in team projects you can also claim or assign direct subtasks that have not been assigned yet.

### Improvements & Fixes
- **H2 is now the default storage path**: The mod now uses H2 as the normal storage mode going forward instead of continuing day-to-day support for legacy NBT storage; existing old NBT data is still migrated automatically on first access.
- **Clearer in-game H2 guidance**: Players with management access now get clearer hints for common H2 commands such as checking status, creating backups, reloading the database, and running health checks.

## [1.4.0] - 2026-06-17

### New Features
- **H2 Storage Backend Delivered**: Added `storageBackend=h2` as a relational storage mode covering tasks, projects, player project state, legacy `.dat` migration, and SQL-backed GUI/HUD query paths.
- **H2 TCP Access & Maintenance Commands**: Added H2 TCP configuration, three account roles (`admin / readonly / readwrite`), online backup, health checks, database reload, TCP restart, and password reset for local or LAN maintenance workflows.
- **Expanded Command System**: `/todo` now covers task operations, project management, member management, HUD control, join approval, command-access mode switching, and H2 maintenance entry points, while keeping `/todolist` as an alias.
- **One-click Cleanup for Completed Tasks**: Added a current-project cleanup action in the GUI completed section, protected by a second confirmation step.
- **GUI Auto-save Toggle**: Added a GUI editing auto-save toggle in the config screen, allowing detail edits to be saved on blur, task switch, project switch, and screen close.

### Improvements & Fixes
- **HUD / GUI Query Optimization**: In H2 mode, project counts, HUD lists, and advanced GUI filters now increasingly use database queries instead of repeated full in-memory scans.
- **H2 Lifecycle Stability Fixes**: Fixed stale reusable connections being reused across LAN publish/exit/back-to-local transitions, reducing false “storage unavailable” failures.
- **H2 Write-path Reliability Fixes**: Fixed H2 lock waits being misclassified as storage-unavailable, restored personal-task save performance, and reduced stutter when switching back to personal projects after team saves.
- **HUD & Input Experience Fixes**: Fixed HUD quick-toggle flicker, improved expanded-state summary text, and clarified description/tag input placeholder behavior.
- **Task Interaction Stability Fixes**: Fixed async-save versus team-sync races, fast-operation flashing in team tasks, and delayed GUI/HUD refresh after synchronization.
- **Config Guidance Improvements**: Added bilingual explanatory comments for `storageBackend` and `h2BackupOnStart` to reduce configuration mistakes.

### Documentation & Operations
- **H2 Documentation Added**: Added dedicated guides for storage-mode switching and external-client access, covering `NBT/H2` switching, TCP access, account usage, and common troubleshooting.

## [1.3.0] - 2026-04-26

### New Features
- **Main Todo GUI Overhaul**: Reworked the main layout, project sidebar, task list, and task-detail drawer with clearer view switching and more responsive space allocation.
- **Drag Sorting for Open Tasks**: Added direct drag-and-drop reordering for unfinished tasks so personal and team backlogs can be reprioritized in-game.
- **Segmented Task List & Delete Confirmation**: Introduced a clearer open/done split with completed-section folding baseline, plus a dedicated delete confirmation flow to reduce accidental removals.
- **Team Project Search & Member Interaction Upgrade**: Added project search prefixes with dropdown hints and unified the member-selection / assignment dialog layout for faster multiplayer workflows.
- **Team All-player Mode**: Added an optional all-player mode for team projects, giving team tasks a more consistent collaboration model in shared environments.

### Improvements & Fixes
- **HUD / View Consistency**: Synchronized HUD priority color blocks, hidden-count semantics, and team-view display logic so the HUD follows the main GUI more consistently.
- **Team Interaction Feedback**: Improved feedback for claim, abandon, assign, and team-all-view interactions to reduce cases where actions succeed but the GUI feels stale.
- **Immediate Completion Persistence**: Fixed task completion toggles not being persisted quickly enough, reducing rollback-like behavior after refreshes or screen close.
- **Drag-sort Input Fix**: Fixed drag sorting occasionally requiring an extra click before it actually took effect.
- **Singleplayer Personal-task Restore Fix**: Fixed local singleplayer personal-task rollback/clearing caused by drift between the local task file and the per-player task file.

### Stability & Testing
- **Safer Persistence & Recovery**: Task, project, player-project-state, and config persistence now use temp writes, backup recovery, and corrupt-file preservation for much safer crash / power-loss handling.
- **Two-phase Project Reload**: Project reload now uses a two-phase flow so failed reads do not clear the in-memory project state before recovery completes.
- **Regression Coverage Expansion**: Added persistence safety regression tests and local-singleplayer dual-copy synchronization tests to improve release confidence.

## [1.2.2] - 2026-03-29

### Improvements & Fixes
- **HUD State Sync Improvements**: Strengthened HUD visibility synchronization to keep client and server display state more consistent.
- **LAN Team Sync Improvements**: Optimized team project and team task synchronization in published LAN worlds for more stable multiplayer collaboration.
- **Local Personal Task Isolation**: Refactored personal task storage to improve data isolation in local single-player environments and reduce cross-environment interference.
- **Cross-Project Save Fix**: Fixed save issues when switching across projects to avoid incorrect overwrites or missed changes.
- **LAN Personal Task Restore Fix**: Fixed incorrect personal task restoration in LAN scenarios, improving data stability when switching between local and networked sessions.
- **NeoForge Sync Chain Fix**: Completed HUD sync and LAN state restore handling on NeoForge, improving cross-loader behavior consistency.
- **Assign Dialog Member Source Fix**: Fixed the “Assign Others” dialog showing online players instead of the current team project members; offline members can now still be displayed and assigned correctly.
- **Assign Dialog Layout Fix**: Improved adaptive layout for the “Assign Others” dialog so the member list shrinks with the screen size and the Cancel button stays visible.

### Testing & Stability
- **Offline Self-Test Coverage**: Expanded offline self-test support for GUI components, command flows, and submission workflows to improve regression verification.
- **Integration Test Expansion**: Added and split command-system integration test entry points, with finer coverage for projects, tasks, and join approval flows.
- **1.21.1 Test Adaptation**: Adapted offline test stubs and GUI submission flow for the `1.21.1` branch to make future maintenance more stable.

## [1.2.1] - 2026-03-21

### Improvements & Fixes
- **Team Project Availability Fix**: Corrected the team project availability check logic on local single-player servers to ensure project states and permissions are displayed and handled correctly.

## [1.2.0] - 2026-03-19

### New Features
- **Platform Support Upgrade**: Officially supports Minecraft `1.21.1` client/server release and runtime on Fabric, Forge, and NeoForge.

### Improvements & Fixes
- **Forge Network Load Fix**: Fixed the `Failed to create Forge channel` startup failure by improving channel creation compatibility and diagnostic logging.
- **Fabric GUI Readability Fix**: Unified task/project related screens to use clear solid backgrounds, removing blurred overlays that reduced text readability.
- **NeoForge Key Binding Fix**: Restored `H/J/K` registration and trigger flow on NeoForge so bindings are visible in Controls and actions work in-game.
- **Release Pipeline Upgrade**: Added NeoForge publishing, updated Fabric/Forge game versions to `1.21.1`, unified GitHub release title to `TodoList-vX.Y.Z-release`, and fixed tag-based release note extraction from `CHANGELOG.md`.

## [1.1.2] - 2026-03-17

### Improvements & Fixes
- **[forge] Key Binding Fix**: Fixed Forge key mappings not being registered on the mod event bus. `K/H/J` now appear correctly in Controls and can be remapped.
- **Config UI Enhancement**: Added a new **HUD Visibility** toggle in the HUD config row, placed to the right of **Show HUD when empty**.
- **Input Consistency**: Unified key trigger behavior with `consumeClick()`, keeping repeat-trigger behavior consistent while holding a key.
- **Save Semantics Consistency (Forge/Fabric)**: Unified personal-task persistence so changes are written only when clicking **Save**; closing the screen now discards unsaved personal changes, fixing the previous Forge-only “auto-saved” behavior mismatch.
- **HUD Rendering Performance**: Refactored the HUD render pipeline with throttled model refresh and row layout caching to reduce per-frame allocations and text layout cost.
- **Forge Personal Sync Guard**: When local personal-task changes are unsaved, Forge client now skips writing incoming personal sync packets to local storage, preventing unsaved edits from being overwritten or appearing auto-applied.

## [1.1.1] - 2026-03-09

### Improvements & Fixes
- **Performance**: Significantly improved HUD rendering performance by reducing object creation and removing redundant render calls, addressing major FPS drops when HUD is enabled (especially on Forge).
- **Fabric Fix**: Further optimized HUD render performance on Fabric.

## [1.0.0] - 2026-02-21

### Capability Overview
- **Task Management**: In-game GUI to create/edit/delete/complete tasks; priorities (Low/Medium/High), tags, and search & filters (status/priority/text/tags).
- **Projects**: Personal and team projects; sidebar project list with search and switching; create/edit/delete projects, with team membership management and join requests.
- **HUD Display & Config**: Top-right HUD list for the current view with expand/collapse and count display; in true single-player, HUD is locked to Personal and hides team views; HUD config screen covers size, item limits, default view, show-when-empty, and draggable preview positioning.
- **Multiplayer Collaboration**: Per-player personal tasks persisted by player UUID; server-shared team tasks synchronized to players; team edits are submitted via Save, while Cancel/Esc discards local changes and refreshes from the server.
- **Assignment Workflow**: Team tasks support claim/abandon/assign and an “Assigned to Me” view; assignee names can fall back for offline players to keep labels readable.
- **Permissions & Audit**: A unified server-side Permission Center checks team operations based on role, view scope, completion state, and assignment; all effective team operations are logged in a unified `[TEAM_OP]` format.
- **Persistence & Localization**: File-based persistence for tasks and projects (single-player and multiplayer); bilingual UI/docs (ZH/EN).
