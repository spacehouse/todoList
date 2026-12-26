# Roadmap

This roadmap now focuses on work that is still planned after the `1.4.4` release, while keeping the multi-loader maintenance context for the `1.21.1` branch.

## 1.4.0 Delivered Baseline

- `/todo` now covers task, project, HUD, join-approval, admin, and H2 maintenance flows
- H2 now includes `NBT -> H2` migration, online backup, health checks, and database reload (TCP external access was removed in 1.4.2)
- H2 mode now includes query optimization for GUI/HUD paths and key lifecycle fixes
- The GUI now includes one-click cleanup for completed tasks and an auto-save toggle for detail editing

## 1.4.3 Delivered Baseline

- Full task-trigger pipeline: five event types with auto-completion, GUI trigger editor, team-claim semantics, and parent-completion cascading
- Material reverse-derivation task generation (experimental): one-click collect-task generation with recipe-tree preview
- Item markup in task titles (`[item:<id>]` icons) and the `/todo selftest` server self-test command
- Complete H2 TCP removal (external inspection via backup copies) and trigger-data reliability fixes
- H2 engine repackaged as Jar-in-Jar; HUD defaults adjusted (12 pending entries, current-project source)

## 1.4.4 Delivered Baseline

- Minecraft 26.4 / 26.4.1 support on Fabric and NeoForge (Java 25), including GUI extraction and HUD layer API migrations
- Task batch import (JSON format v1) and team-project import (format v2): `/todo import` command and task-import network channels (experimental)
- Trigger targets support item tags and NBT / component variants (experimental; collect and craft triggers)
- Storage pipeline converged to H2-only (remaining NBT file storage removed; legacy NBT data migrates automatically on first access)
- `/todo selftest` expanded to 18 server-side scenarios

## 26.4 – 26.4.1 Support

- Ported the 1.4.3 feature set to Minecraft 26.4 / 26.4.1 on Fabric and NeoForge (Java 25)
- Migrated command arguments/suggestions to the 26.4 serializable argument system and GUI/HUD rendering to the single-argument extraction API

## Phase 4: Gamification

- Task book item: represent the todo list as an in-game item; hold/right-click to open GUI; enable sharing and delivery flows
- Task rewards: grant XP, items, or scoreboard points on completion; support configurable reward rules
- Achievements & milestones: unlock badges/titles by completion count, streak days, or themed goals
- Public task board: integrate with signs/specific blocks to display team tasks, announcements, and progress
- Notifications & feedback: show key events (claim/assign/complete) via chat or on-screen prompts
- Stats & insights: provide completion trends and personal/team contribution overviews

## 1.4.x Follow-up Work

- H2 operations UX: improve status visibility, connection examples, backup guidance, and troubleshooting docs
- Command usability: add more batch operations, clearer help output, and more consistent permission messaging
- GUI/HUD stability: continue tightening regressions around cross-project switching, multiplayer sync, and high-frequency editing flows

