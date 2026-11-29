package com.todolist.bootstrap;

import com.todolist.TodoListCommon;
import com.todolist.client.ClientImportSupport;
import com.todolist.config.ModConfig;
import com.todolist.gui.testsupport.GuiTestSupport;
import com.todolist.network.ProjectPackets;
import com.todolist.network.TaskImportPackets;
import com.todolist.network.TaskPacketChunking;
import com.todolist.network.TaskPackets;
import com.todolist.project.Project;
import com.todolist.storage.H2StorageBootstrap;
import com.todolist.task.Task;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * 任务导入网络包的离线集成测试入口。
 *
 * <p>覆盖：单包 / 分块请求的服务端处理、非 OP 权限语义、项目选择器与归属校验、
 * 成功与失败回执、损坏包丢弃、客户端发包辅助与回执分发。服务端处理直接调用
 * 网络包入口（{@link TaskImportPackets#onImportTasksPacket}），使用真实 H2 测试库
 * 与命令测试的假服务端 / 假玩家，因此不依赖游戏客户端。
 */
public final class TaskImportPacketIntegrationTestMain {

    /**
     * 工具类不允许实例化。
     */
    private TaskImportPacketIntegrationTestMain() {
    }

    /**
     * 程序入口：初始化命令测试环境后顺序执行导入网络包用例。
     *
     * @param args 命令行参数，当前未使用
     * @throws Exception 任一用例失败时向上抛出
     */
    public static void main(String[] args) throws Exception {
        CommandBootstrapIntegrationTestMain.bootstrapEnvironment();
        try {
            runCase("shouldImportWithoutCommandPermission",
                    TaskImportPacketIntegrationTestMain::shouldImportWithoutCommandPermission);
            runCase("shouldImportThroughChunkedChannel",
                    TaskImportPacketIntegrationTestMain::shouldImportThroughChunkedChannel);
            runCase("shouldFallbackToActivePersonalProject",
                    TaskImportPacketIntegrationTestMain::shouldFallbackToActivePersonalProject);
            runCase("shouldRejectOtherPlayersPersonalProject",
                    TaskImportPacketIntegrationTestMain::shouldRejectOtherPlayersPersonalProject);
            runCase("shouldRejectTeamProjectSelector",
                    TaskImportPacketIntegrationTestMain::shouldRejectTeamProjectSelector);
            runCase("shouldReturnValidationErrorsInReceipt",
                    TaskImportPacketIntegrationTestMain::shouldReturnValidationErrorsInReceipt);
            runCase("shouldDropMalformedRequestWithoutReceipt",
                    TaskImportPacketIntegrationTestMain::shouldDropMalformedRequestWithoutReceipt);
            runCase("shouldSendClientRequestByPayloadSize",
                    TaskImportPacketIntegrationTestMain::shouldSendClientRequestByPayloadSize);
            runCase("shouldDispatchReceiptToListeners",
                    TaskImportPacketIntegrationTestMain::shouldDispatchReceiptToListeners);
            runCase("shouldImportTeamTasksWithScopeTeam",
                    TaskImportPacketIntegrationTestMain::shouldImportTeamTasksWithScopeTeam);
            runCase("shouldRequireExplicitTeamProject",
                    TaskImportPacketIntegrationTestMain::shouldRequireExplicitTeamProject);
            runCase("shouldRejectTeamScopeWithPersonalProject",
                    TaskImportPacketIntegrationTestMain::shouldRejectTeamScopeWithPersonalProject);
            runCase("shouldRejectPersonalDocumentIntoTeamProject",
                    TaskImportPacketIntegrationTestMain::shouldRejectPersonalDocumentIntoTeamProject);
            runCase("shouldRejectTeamMemberWithoutCreatePermission",
                    TaskImportPacketIntegrationTestMain::shouldRejectTeamMemberWithoutCreatePermission);
            runCase("shouldAllowTeamMemberImportWhenMemberCreateAllowed",
                    TaskImportPacketIntegrationTestMain::shouldAllowTeamMemberImportWhenMemberCreateAllowed);
        } finally {
            TaskImportPackets.setServerPacketSender(null);
            ClientImportSupport.setRequestSender(null);
            H2StorageBootstrap.resetAllForTests();
            TaskPackets.setServerPacketSender(null);
        }
    }

    /**
     * 非 OP 玩家在 OP_ONLY 模式下来包仍能成功导入，验证“不经命令权限”的 GUI 网络包语义。
     */
    private static void shouldImportWithoutCommandPermission() throws Exception {
        CommandBootstrapIntegrationTestMain.resetState(ModConfig.CommandAccessMode.OP_ONLY);
        CommandBootstrapIntegrationTestMain.TestServerPlayer player = CommandBootstrapIntegrationTestMain.createPlayer(
                "00000000-0000-0000-0000-000000000901", "packet-importer", false);
        CommandBootstrapIntegrationTestMain.TestMinecraftServer server =
                CommandBootstrapIntegrationTestMain.createServer(player);
        CommandBootstrapIntegrationTestMain.addOwnedPersonalProject(player, "packet-project", "包导入项目");
        String json = """
                {
                  "formatVersion": 1,
                  "tasks": [
                    { "id": "parent", "title": "网络包父任务",
                      "trigger": { "type": "ITEM_COLLECT", "target": "minecraft:iron_ingot", "targetCount": 5 } },
                    { "title": "网络包子任务", "parentId": "parent" }
                  ]
                }
                """;
        ReceiptCapture capture = new ReceiptCapture();
        TaskImportPackets.setServerPacketSender(capture);
        try {
            sendImportPacket(server, player, json, "packet-project");

            TaskImportPackets.Receipt receipt = capture.singleReceipt("非 OP 导入应产生一条回执");
            GuiTestSupport.assertEquals(TaskImportPackets.IMPORT_TASKS_RESULT_ID, capture.channels.get(0),
                    "回执应走专用结果通道");
            GuiTestSupport.assertTrue(receipt.success(), "非 OP 玩家的导入回执应为成功");
            GuiTestSupport.assertEquals(TaskImportPackets.CODE_SUCCESS, receipt.code(), "成功回执码应为 ok");
            GuiTestSupport.assertEquals("packet-project", receipt.projectId(), "回执应带回目标项目 ID");
            GuiTestSupport.assertEquals(2, receipt.total(), "回执任务总数应为 2");
            GuiTestSupport.assertEquals(1, receipt.parentCount(), "回执顶层任务数应为 1");
            GuiTestSupport.assertEquals(1, receipt.subtaskCount(), "回执子任务数应为 1");

            List<Task> tasks = CommandBootstrapIntegrationTestMain.loadPersonalTasks(player);
            Task parent = findByTitle(tasks, "网络包父任务");
            Task child = findByTitle(tasks, "网络包子任务");
            GuiTestSupport.assertNotNull(parent, "网络包导入父任务未落库");
            GuiTestSupport.assertNotNull(child, "网络包导入子任务未落库");
            GuiTestSupport.assertEquals(player.getUUID().toString(), parent.getCreatorUuid(),
                    "导入任务创建者应为发包玩家");
            GuiTestSupport.assertEquals("packet-project", parent.getProjectId(), "导入任务应落到指定项目");
            GuiTestSupport.assertEquals(parent.getId(), child.getParentTaskId(), "导入子任务应挂接父任务");
            GuiTestSupport.assertTrue(parent.hasTrigger(), "导入父任务应带触发器");
            GuiTestSupport.assertEquals("minecraft:iron_ingot", parent.getTrigger().getTarget(),
                    "触发器目标应与文档一致");
        } finally {
            TaskImportPackets.setServerPacketSender(null);
        }
    }

    /**
     * 超过单包阈值的请求走分块通道，服务端重组后成功落库。
     */
    private static void shouldImportThroughChunkedChannel() throws Exception {
        CommandBootstrapIntegrationTestMain.resetState(ModConfig.CommandAccessMode.FULL);
        CommandBootstrapIntegrationTestMain.TestServerPlayer player = CommandBootstrapIntegrationTestMain.createPlayer(
                "00000000-0000-0000-0000-000000000902", "packet-chunk-importer", false);
        CommandBootstrapIntegrationTestMain.TestMinecraftServer server =
                CommandBootstrapIntegrationTestMain.createServer(player);
        CommandBootstrapIntegrationTestMain.addOwnedPersonalProject(player, "packet-chunk-project", "分块导入项目");
        String json = buildLongImportJson(3, 12_000);
        byte[] encoded = TaskImportPackets.encodeRequest(
                new TaskImportPackets.ImportRequest(json, "packet-chunk-project"));
        List<byte[]> chunks = TaskPacketChunking.splitPayload(encoded);
        GuiTestSupport.assertTrue(chunks.size() > 1, "长请求应被拆成多个分片，实际 " + chunks.size());

        ReceiptCapture capture = new ReceiptCapture();
        TaskImportPackets.setServerPacketSender(capture);
        try {
            String sessionId = TaskPacketChunking.newSessionId();
            for (int index = 0; index < chunks.size(); index++) {
                FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
                TaskPacketChunking.writeChunk(buf, sessionId, chunks.size(), index, chunks.get(index));
                TaskImportPackets.onImportTasksChunkedPacket(server, player, buf);
            }

            TaskImportPackets.Receipt receipt = capture.singleReceipt("分块导入应只产生一条完成回执");
            GuiTestSupport.assertTrue(receipt.success(), "分块导入回执应为成功");
            GuiTestSupport.assertEquals(3, receipt.total(), "分块导入任务数应为 3");
            GuiTestSupport.assertEquals("packet-chunk-project", receipt.projectId(),
                    "分块导入应落到指定项目");
            GuiTestSupport.assertEquals(3, CommandBootstrapIntegrationTestMain.loadPersonalTasks(player).size(),
                    "分块导入应写入 3 条任务");
        } finally {
            TaskImportPackets.setServerPacketSender(null);
        }
    }

    /**
     * 未指定项目时落到玩家当前激活的个人项目。
     */
    private static void shouldFallbackToActivePersonalProject() throws Exception {
        CommandBootstrapIntegrationTestMain.resetState(ModConfig.CommandAccessMode.FULL);
        CommandBootstrapIntegrationTestMain.TestServerPlayer player = CommandBootstrapIntegrationTestMain.createPlayer(
                "00000000-0000-0000-0000-000000000903", "packet-active-importer", false);
        CommandBootstrapIntegrationTestMain.TestMinecraftServer server =
                CommandBootstrapIntegrationTestMain.createServer(player);
        CommandBootstrapIntegrationTestMain.addOwnedPersonalProject(player, "packet-active-project", "激活导入项目");
        ProjectPackets.setActiveProjectId(player, "packet-active-project");

        ReceiptCapture capture = new ReceiptCapture();
        TaskImportPackets.setServerPacketSender(capture);
        try {
            sendImportPacket(server, player, """
                    { "formatVersion": 1, "tasks": [ { "title": "激活项目导入任务" } ] }
                    """, null);

            TaskImportPackets.Receipt receipt = capture.singleReceipt("激活项目导入应产生一条回执");
            GuiTestSupport.assertTrue(receipt.success(), "激活项目导入应成功");
            GuiTestSupport.assertEquals("packet-active-project", receipt.projectId(),
                    "回执应带回激活项目 ID");
            Task task = findByTitle(CommandBootstrapIntegrationTestMain.loadPersonalTasks(player),
                    "激活项目导入任务");
            GuiTestSupport.assertNotNull(task, "激活项目导入任务未落库");
            GuiTestSupport.assertEquals("packet-active-project", task.getProjectId(),
                    "任务应落到激活的个人项目");
        } finally {
            TaskImportPackets.setServerPacketSender(null);
        }
    }

    /**
     * 指定他人的个人项目应被拒绝，回执带 project_not_allowed 且不落库。
     */
    private static void shouldRejectOtherPlayersPersonalProject() throws Exception {
        CommandBootstrapIntegrationTestMain.resetState(ModConfig.CommandAccessMode.FULL);
        CommandBootstrapIntegrationTestMain.TestServerPlayer player = CommandBootstrapIntegrationTestMain.createPlayer(
                "00000000-0000-0000-0000-000000000904", "packet-other-project", false);
        CommandBootstrapIntegrationTestMain.TestMinecraftServer server =
                CommandBootstrapIntegrationTestMain.createServer(player);
        addPersonalProjectOwnedBy("00000000-0000-0000-0000-0000000009ff",
                "packet-other-project", "他人个人项目");

        ReceiptCapture capture = new ReceiptCapture();
        TaskImportPackets.setServerPacketSender(capture);
        try {
            sendImportPacket(server, player, """
                    { "formatVersion": 1, "tasks": [ { "title": "不应落库的他人项目任务" } ] }
                    """, "packet-other-project");

            TaskImportPackets.Receipt receipt = capture.singleReceipt("越权导入应产生一条回执");
            GuiTestSupport.assertFalse(receipt.success(), "他人个人项目导入不应成功");
            GuiTestSupport.assertEquals(TaskImportPackets.CODE_PROJECT_NOT_ALLOWED, receipt.code(),
                    "越权项目应返回 project_not_allowed");
            GuiTestSupport.assertNull(findByTitle(
                            CommandBootstrapIntegrationTestMain.loadPersonalTasks(player),
                            "不应落库的他人项目任务"),
                    "越权导入不得落库");
        } finally {
            TaskImportPackets.setServerPacketSender(null);
        }
    }

    /**
     * 指定团队项目应被拒绝，回执带 project_not_personal。
     */
    private static void shouldRejectTeamProjectSelector() throws Exception {
        CommandBootstrapIntegrationTestMain.resetState(ModConfig.CommandAccessMode.FULL);
        CommandBootstrapIntegrationTestMain.TestServerPlayer player = CommandBootstrapIntegrationTestMain.createPlayer(
                "00000000-0000-0000-0000-000000000905", "packet-team-project", false);
        CommandBootstrapIntegrationTestMain.TestMinecraftServer server =
                CommandBootstrapIntegrationTestMain.createServer(player);
        CommandBootstrapIntegrationTestMain.addTeamProject(player, "packet-team-project", "包导入团队项目");

        ReceiptCapture capture = new ReceiptCapture();
        TaskImportPackets.setServerPacketSender(capture);
        try {
            sendImportPacket(server, player, """
                    { "formatVersion": 1, "tasks": [ { "title": "不应落库的团队任务" } ] }
                    """, "包导入团队项目");

            TaskImportPackets.Receipt receipt = capture.singleReceipt("团队项目导入应产生一条回执");
            GuiTestSupport.assertFalse(receipt.success(), "团队项目导入不应成功");
            GuiTestSupport.assertEquals(TaskImportPackets.CODE_PROJECT_NOT_PERSONAL, receipt.code(),
                    "团队项目应返回 project_not_personal");
        } finally {
            TaskImportPackets.setServerPacketSender(null);
        }
    }

    /**
     * 字段校验失败时回执携带 validation_failed 与错误明细，且不落库。
     */
    private static void shouldReturnValidationErrorsInReceipt() throws Exception {
        CommandBootstrapIntegrationTestMain.resetState(ModConfig.CommandAccessMode.FULL);
        CommandBootstrapIntegrationTestMain.TestServerPlayer player = CommandBootstrapIntegrationTestMain.createPlayer(
                "00000000-0000-0000-0000-000000000906", "packet-invalid-import", false);
        CommandBootstrapIntegrationTestMain.TestMinecraftServer server =
                CommandBootstrapIntegrationTestMain.createServer(player);
        CommandBootstrapIntegrationTestMain.addOwnedPersonalProject(player, "packet-invalid-project", "校验失败项目");

        ReceiptCapture capture = new ReceiptCapture();
        TaskImportPackets.setServerPacketSender(capture);
        try {
            sendImportPacket(server, player, """
                    { "formatVersion": 1, "tasks": [ { "title": "  " } ] }
                    """, "packet-invalid-project");

            TaskImportPackets.Receipt receipt = capture.singleReceipt("校验失败应产生一条回执");
            GuiTestSupport.assertFalse(receipt.success(), "校验失败不应成功");
            GuiTestSupport.assertEquals(TaskImportPackets.CODE_VALIDATION_FAILED, receipt.code(),
                    "字段错误应返回 validation_failed");
            GuiTestSupport.assertTrue(!receipt.errors().isEmpty(), "回执应携带错误明细");
            GuiTestSupport.assertEquals(0, CommandBootstrapIntegrationTestMain.loadPersonalTasks(player).size(),
                    "校验失败不得落库");
        } finally {
            TaskImportPackets.setServerPacketSender(null);
        }
    }

    /**
     * 长度字段越界的畸形请求在读取阶段被丢弃，不产生回执也不影响数据。
     */
    private static void shouldDropMalformedRequestWithoutReceipt() throws Exception {
        CommandBootstrapIntegrationTestMain.resetState(ModConfig.CommandAccessMode.FULL);
        CommandBootstrapIntegrationTestMain.TestServerPlayer player = CommandBootstrapIntegrationTestMain.createPlayer(
                "00000000-0000-0000-0000-000000000907", "packet-malformed", false);
        CommandBootstrapIntegrationTestMain.TestMinecraftServer server =
                CommandBootstrapIntegrationTestMain.createServer(player);

        boolean readRejected = false;
        try {
            FriendlyByteBuf bad = new FriendlyByteBuf(Unpooled.buffer());
            bad.writeUtf("selector");
            bad.writeVarInt(-1);
            TaskImportPackets.readRequest(bad);
        } catch (IllegalArgumentException expected) {
            readRejected = true;
        }
        GuiTestSupport.assertTrue(readRejected, "越界长度字段应被读取防护拒绝");

        ReceiptCapture capture = new ReceiptCapture();
        TaskImportPackets.setServerPacketSender(capture);
        try {
            FriendlyByteBuf bad = new FriendlyByteBuf(Unpooled.buffer());
            bad.writeUtf("selector");
            bad.writeVarInt(-1);
            TaskImportPackets.onImportTasksPacket(server, player, bad);
            GuiTestSupport.assertEquals(0, capture.receipts.size(), "畸形请求不应产生回执");
            GuiTestSupport.assertEquals(0, CommandBootstrapIntegrationTestMain.loadPersonalTasks(player).size(),
                    "畸形请求不得落库");
        } finally {
            TaskImportPackets.setServerPacketSender(null);
        }
    }

    /**
     * 客户端发包辅助按负载大小选择通道，分块负载可被原样重组。
     */
    private static void shouldSendClientRequestByPayloadSize() {
        List<ResourceLocation> channels = new ArrayList<>();
        List<byte[]> payloads = new ArrayList<>();
        TaskImportPackets.ClientPacketSender sender = (channelId, buf) -> {
            channels.add(channelId);
            byte[] data = new byte[buf.readableBytes()];
            buf.readBytes(data);
            payloads.add(data);
        };

        String shortJson = "{ \"formatVersion\": 1, \"tasks\": [ { \"title\": \"短请求\" } ] }";
        GuiTestSupport.assertTrue(TaskImportPackets.sendRequest(shortJson, null, sender, channel -> true),
                "短请求应发送成功");
        GuiTestSupport.assertEquals(1, channels.size(), "短请求应只发送一个包");
        GuiTestSupport.assertEquals(TaskImportPackets.IMPORT_TASKS_ID, channels.get(0),
                "短请求应走单包通道");
        TaskImportPackets.ImportRequest shortRequest = TaskImportPackets.decodeRequest(payloads.get(0));
        GuiTestSupport.assertEquals(shortJson, shortRequest.json(), "单包请求内容应原样往返");
        GuiTestSupport.assertNull(shortRequest.projectSelector(), "未指定项目的请求选择器应为 null");

        channels.clear();
        payloads.clear();
        String longJson = buildLongImportJson(2, 12_000);
        GuiTestSupport.assertTrue(TaskImportPackets.sendRequest(longJson, "chunk-project", sender, channel -> true),
                "长请求应发送成功");
        GuiTestSupport.assertTrue(channels.size() > 1, "长请求应拆成多个分片");
        for (ResourceLocation channel : channels) {
            GuiTestSupport.assertEquals(TaskImportPackets.IMPORT_TASKS_CHUNKED_ID, channel,
                    "长请求应全部走分块通道");
        }
        TaskPacketChunking.ChunkAccumulator accumulator = new TaskPacketChunking.ChunkAccumulator();
        byte[] assembled = null;
        for (byte[] payload : payloads) {
            assembled = accumulator.accept(TaskPacketChunking.readChunk(
                    new FriendlyByteBuf(Unpooled.wrappedBuffer(payload))));
        }
        GuiTestSupport.assertNotNull(assembled, "分片应能重组为完整负载");
        TaskImportPackets.ImportRequest longRequest = TaskImportPackets.decodeRequest(assembled);
        GuiTestSupport.assertEquals(longJson, longRequest.json(), "分块请求内容应原样往返");
        GuiTestSupport.assertEquals("chunk-project", longRequest.projectSelector(),
                "分块请求应保留项目选择器");

        channels.clear();
        payloads.clear();
        GuiTestSupport.assertFalse(TaskImportPackets.sendRequest(shortJson, null, sender, channel -> false),
                "通道不可用时不应发送");
        GuiTestSupport.assertEquals(0, channels.size(), "通道不可用时不应产生任何包");
    }

    /**
     * 回执分发给监听器，监听器异常不影响后续监听器。
     */
    private static void shouldDispatchReceiptToListeners() {
        List<TaskImportPackets.Receipt> received = new ArrayList<>();
        Consumer<TaskImportPackets.Receipt> failing = receipt -> {
            throw new IllegalStateException("模拟监听器异常");
        };
        Consumer<TaskImportPackets.Receipt> listener = received::add;
        ClientImportSupport.addReceiptListener(failing);
        ClientImportSupport.addReceiptListener(listener);
        try {
            TaskImportPackets.Receipt receipt = new TaskImportPackets.Receipt(
                    true, TaskImportPackets.CODE_SUCCESS, "proj", 1, 1, 0, List.of());
            ClientImportSupport.dispatchReceipt(receipt);
            GuiTestSupport.assertEquals(1, received.size(), "回执应分发给监听器");
            GuiTestSupport.assertEquals("proj", received.get(0).projectId(), "监听器应收到完整回执");
        } finally {
            ClientImportSupport.removeReceiptListener(failing);
            ClientImportSupport.removeReceiptListener(listener);
        }
    }

    /**
     * v2 团队文档经网络包导入团队项目：团队桶追加、广播同步、个人桶不变。
     */
    private static void shouldImportTeamTasksWithScopeTeam() throws Exception {
        CommandBootstrapIntegrationTestMain.resetState(ModConfig.CommandAccessMode.FULL);
        CommandBootstrapIntegrationTestMain.TestServerPlayer player = CommandBootstrapIntegrationTestMain.createPlayer(
                "00000000-0000-0000-0000-000000000911", "packet-team-importer", false);
        CommandBootstrapIntegrationTestMain.TestMinecraftServer server =
                CommandBootstrapIntegrationTestMain.createServer(player);
        Project project = CommandBootstrapIntegrationTestMain.addTeamProject(
                player, "packet-team-import", "团队导入项目");

        ReceiptCapture receipts = new ReceiptCapture();
        TaskSyncCapture syncs = new TaskSyncCapture();
        TaskImportPackets.setServerPacketSender(receipts);
        TaskPackets.setServerPacketSender(syncs);
        try {
            sendImportPacket(server, player, teamImportJson("A"), "packet-team-import");

            TaskImportPackets.Receipt receipt = receipts.singleReceipt("团队导入应产生一条回执");
            GuiTestSupport.assertTrue(receipt.success(), "团队导入应成功");
            GuiTestSupport.assertEquals(TaskImportPackets.CODE_SUCCESS, receipt.code(), "成功回执码应为 ok");
            GuiTestSupport.assertEquals("packet-team-import", receipt.projectId(), "回执应带回团队项目 ID");
            GuiTestSupport.assertEquals(2, receipt.total(), "团队导入任务数应为 2");
            GuiTestSupport.assertEquals(1, receipt.parentCount(), "团队导入顶层任务数应为 1");
            GuiTestSupport.assertEquals(1, receipt.subtaskCount(), "团队导入子任务数应为 1");

            List<Task> teamTasks = TodoListCommon.getTaskStorage().loadTeamTasks();
            GuiTestSupport.assertEquals(2, teamTasks.size(), "团队桶应写入 2 条任务");
            Task parent = findByTitle(teamTasks, "团队父任务-A");
            Task child = findByTitle(teamTasks, "团队子任务-A");
            GuiTestSupport.assertNotNull(parent, "团队导入父任务未落库");
            GuiTestSupport.assertNotNull(child, "团队导入子任务未落库");
            GuiTestSupport.assertEquals(Task.Scope.TEAM, parent.getScope(), "任务作用域应为 TEAM");
            GuiTestSupport.assertEquals(project.getId(), parent.getProjectId(), "任务应落到指定团队项目");
            GuiTestSupport.assertEquals(player.getUUID().toString(), parent.getCreatorUuid(),
                    "团队任务创建者应为发包玩家");
            GuiTestSupport.assertTrue(parent.getAssigneeUuid() == null || parent.getAssigneeUuid().isEmpty(),
                    "导入任务不应自动指派");
            GuiTestSupport.assertEquals(parent.getId(), child.getParentTaskId(), "团队子任务应挂接父任务");
            GuiTestSupport.assertEquals(0, CommandBootstrapIntegrationTestMain.loadPersonalTasks(player).size(),
                    "团队导入不应写入个人桶");
            GuiTestSupport.assertEquals(1, syncs.channels.size(), "团队导入成功后应广播一次团队任务");
            GuiTestSupport.assertEquals(TaskPackets.TEAM_SYNC_TASKS_ID, syncs.channels.get(0),
                    "团队任务应走团队同步通道");
            GuiTestSupport.assertEquals(2, syncs.taskLists.get(0).size(), "广播应携带 2 条团队任务");
        } finally {
            TaskImportPackets.setServerPacketSender(null);
            TaskPackets.setServerPacketSender(null);
        }
    }

    /**
     * 团队文档未指定项目时应返回 project_required，且不落团队桶。
     */
    private static void shouldRequireExplicitTeamProject() throws Exception {
        CommandBootstrapIntegrationTestMain.resetState(ModConfig.CommandAccessMode.FULL);
        CommandBootstrapIntegrationTestMain.TestServerPlayer player = CommandBootstrapIntegrationTestMain.createPlayer(
                "00000000-0000-0000-0000-000000000912", "packet-team-required", false);
        CommandBootstrapIntegrationTestMain.TestMinecraftServer server =
                CommandBootstrapIntegrationTestMain.createServer(player);

        ReceiptCapture receipts = new ReceiptCapture();
        TaskImportPackets.setServerPacketSender(receipts);
        try {
            sendImportPacket(server, player, teamImportJson("B"), null);

            TaskImportPackets.Receipt receipt = receipts.singleReceipt("缺少团队项目应产生一条回执");
            GuiTestSupport.assertFalse(receipt.success(), "未指定团队项目的团队导入不应成功");
            GuiTestSupport.assertEquals(TaskImportPackets.CODE_PROJECT_REQUIRED, receipt.code(),
                    "应返回 project_required");
            GuiTestSupport.assertEquals(0, TodoListCommon.getTaskStorage().loadTeamTasks().size(),
                    "失败时团队桶不得变化");
        } finally {
            TaskImportPackets.setServerPacketSender(null);
        }
    }

    /**
     * 团队文档指定个人项目时应返回 scope_mismatch。
     */
    private static void shouldRejectTeamScopeWithPersonalProject() throws Exception {
        CommandBootstrapIntegrationTestMain.resetState(ModConfig.CommandAccessMode.FULL);
        CommandBootstrapIntegrationTestMain.TestServerPlayer player = CommandBootstrapIntegrationTestMain.createPlayer(
                "00000000-0000-0000-0000-000000000913", "packet-scope-mismatch", false);
        CommandBootstrapIntegrationTestMain.TestMinecraftServer server =
                CommandBootstrapIntegrationTestMain.createServer(player);
        CommandBootstrapIntegrationTestMain.addOwnedPersonalProject(player, "packet-personal-target", "个人目标项目");

        ReceiptCapture receipts = new ReceiptCapture();
        TaskImportPackets.setServerPacketSender(receipts);
        try {
            sendImportPacket(server, player, teamImportJson("C"), "packet-personal-target");

            TaskImportPackets.Receipt receipt = receipts.singleReceipt("作用域不一致应产生一条回执");
            GuiTestSupport.assertFalse(receipt.success(), "团队文档导入个人项目不应成功");
            GuiTestSupport.assertEquals(TaskImportPackets.CODE_SCOPE_MISMATCH, receipt.code(),
                    "应返回 scope_mismatch");
            GuiTestSupport.assertEquals(0, TodoListCommon.getTaskStorage().loadTeamTasks().size(),
                    "失败时团队桶不得变化");
            GuiTestSupport.assertEquals(0, CommandBootstrapIntegrationTestMain.loadPersonalTasks(player).size(),
                    "失败时个人桶不得变化");
        } finally {
            TaskImportPackets.setServerPacketSender(null);
        }
    }

    /**
     * 个人作用域文档（v1 / v2 缺省）指定团队项目时应返回 project_not_personal。
     */
    private static void shouldRejectPersonalDocumentIntoTeamProject() throws Exception {
        CommandBootstrapIntegrationTestMain.resetState(ModConfig.CommandAccessMode.FULL);
        CommandBootstrapIntegrationTestMain.TestServerPlayer player = CommandBootstrapIntegrationTestMain.createPlayer(
                "00000000-0000-0000-0000-000000000914", "packet-personal-into-team", false);
        CommandBootstrapIntegrationTestMain.TestMinecraftServer server =
                CommandBootstrapIntegrationTestMain.createServer(player);
        CommandBootstrapIntegrationTestMain.addTeamProject(player, "packet-team-target", "团队目标项目");

        ReceiptCapture receipts = new ReceiptCapture();
        TaskImportPackets.setServerPacketSender(receipts);
        try {
            sendImportPacket(server, player,
                    "{ \"formatVersion\": 1, \"tasks\": [ { \"title\": \"个人文档任务\" } ] }",
                    "packet-team-target");

            TaskImportPackets.Receipt receipt = receipts.singleReceipt("个人文档导入团队项目应产生一条回执");
            GuiTestSupport.assertFalse(receipt.success(), "个人文档导入团队项目不应成功");
            GuiTestSupport.assertEquals(TaskImportPackets.CODE_PROJECT_NOT_PERSONAL, receipt.code(),
                    "应返回 project_not_personal");
            GuiTestSupport.assertEquals(0, TodoListCommon.getTaskStorage().loadTeamTasks().size(),
                    "失败时团队桶不得变化");
        } finally {
            TaskImportPackets.setServerPacketSender(null);
        }
    }

    /**
     * 团队普通成员在 allowMemberCreate=false 时导入被拒绝。
     */
    private static void shouldRejectTeamMemberWithoutCreatePermission() throws Exception {
        CommandBootstrapIntegrationTestMain.resetState(ModConfig.CommandAccessMode.FULL);
        CommandBootstrapIntegrationTestMain.TestServerPlayer player = CommandBootstrapIntegrationTestMain.createPlayer(
                "00000000-0000-0000-0000-000000000915", "packet-team-member-no-create", false);
        CommandBootstrapIntegrationTestMain.TestMinecraftServer server =
                CommandBootstrapIntegrationTestMain.createServer(player);
        addTeamProjectWithMember(player, "packet-team-no-create", "禁止成员创建项目", false);

        ReceiptCapture receipts = new ReceiptCapture();
        TaskImportPackets.setServerPacketSender(receipts);
        try {
            sendImportPacket(server, player, teamImportJson("D"), "packet-team-no-create");

            TaskImportPackets.Receipt receipt = receipts.singleReceipt("成员无创建权限应产生一条回执");
            GuiTestSupport.assertFalse(receipt.success(), "无创建权限的成员不应导入成功");
            GuiTestSupport.assertEquals(TaskImportPackets.CODE_PROJECT_NOT_ALLOWED, receipt.code(),
                    "应返回 project_not_allowed");
            GuiTestSupport.assertEquals(0, TodoListCommon.getTaskStorage().loadTeamTasks().size(),
                    "失败时团队桶不得变化");
        } finally {
            TaskImportPackets.setServerPacketSender(null);
        }
    }

    /**
     * 团队普通成员在 allowMemberCreate=true 时可以导入，任务默认未指派。
     */
    private static void shouldAllowTeamMemberImportWhenMemberCreateAllowed() throws Exception {
        CommandBootstrapIntegrationTestMain.resetState(ModConfig.CommandAccessMode.FULL);
        CommandBootstrapIntegrationTestMain.TestServerPlayer player = CommandBootstrapIntegrationTestMain.createPlayer(
                "00000000-0000-0000-0000-000000000916", "packet-team-member-create", false);
        CommandBootstrapIntegrationTestMain.TestMinecraftServer server =
                CommandBootstrapIntegrationTestMain.createServer(player);
        Project project = addTeamProjectWithMember(player, "packet-team-create", "允许成员创建项目", true);

        ReceiptCapture receipts = new ReceiptCapture();
        TaskImportPackets.setServerPacketSender(receipts);
        try {
            sendImportPacket(server, player, teamImportJson("E"), "packet-team-create");

            TaskImportPackets.Receipt receipt = receipts.singleReceipt("成员可创建时应产生一条回执");
            GuiTestSupport.assertTrue(receipt.success(), "allowMemberCreate=true 时成员导入应成功");
            GuiTestSupport.assertEquals(project.getId(), receipt.projectId(), "回执应带回团队项目 ID");
            List<Task> teamTasks = TodoListCommon.getTaskStorage().loadTeamTasks();
            GuiTestSupport.assertEquals(2, teamTasks.size(), "团队桶应写入 2 条任务");
            for (Task task : teamTasks) {
                GuiTestSupport.assertTrue(task.getAssigneeUuid() == null || task.getAssigneeUuid().isEmpty(),
                        "导入的团队任务不应自动指派");
            }
        } finally {
            TaskImportPackets.setServerPacketSender(null);
        }
    }

    /**
     * 构造 v2 团队导入文档（父任务 + 子任务）。
     *
     * @param suffix 标题后缀，用于隔离不同用例的数据
     * @return 导入文档 JSON
     */
    private static String teamImportJson(String suffix) {
        return """
                {
                  "formatVersion": 2,
                  "scope": "team",
                  "tasks": [
                    { "id": "parent", "title": "团队父任务-%s",
                      "trigger": { "type": "ITEM_COLLECT", "target": "minecraft:iron_ingot", "targetCount": 5 } },
                    { "title": "团队子任务-%s", "parentId": "parent" }
                  ]
                }
                """.formatted(suffix, suffix);
    }

    /**
     * 注入一个玩家仅为普通成员、由他人所有的团队项目。
     *
     * @param player            普通成员
     * @param projectId         项目 ID
     * @param projectName       项目名称
     * @param allowMemberCreate 是否允许成员创建任务
     * @return 已加入项目管理器的团队项目
     */
    private static Project addTeamProjectWithMember(CommandBootstrapIntegrationTestMain.TestServerPlayer player,
                                                    String projectId,
                                                    String projectName,
                                                    boolean allowMemberCreate) {
        Project project = new Project(projectName, Project.Scope.TEAM,
                "00000000-0000-0000-0000-0000000009fe");
        project.setId(projectId);
        project.addMember("00000000-0000-0000-0000-0000000009fe",
                Project.ProjectRole.PROJECT_MANAGER, "other-owner");
        project.addMember(player.getStringUUID(), Project.ProjectRole.MEMBER, player.getName().getString());
        project.setAllowMemberCreate(allowMemberCreate);
        TodoListCommon.getProjectManager().addProject(project);
        return project;
    }

    /**
     * 通过单包入口发送一次导入请求。
     *
     * @param server   测试服务端
     * @param player   发包玩家
     * @param json     导入文档 JSON
     * @param selector 项目选择器
     */
    private static void sendImportPacket(CommandBootstrapIntegrationTestMain.TestMinecraftServer server,
                                         CommandBootstrapIntegrationTestMain.TestServerPlayer player,
                                         String json,
                                         String selector) {
        byte[] data = TaskImportPackets.encodeRequest(new TaskImportPackets.ImportRequest(json, selector));
        TaskImportPackets.onImportTasksPacket(server, player,
                new FriendlyByteBuf(Unpooled.wrappedBuffer(data)));
    }

    /**
     * 构造包含长描述的任务文档，使编码后的请求超过单包阈值。
     *
     * @param taskCount         任务数
     * @param descriptionLength 每个任务的描述字符数
     * @return 导入文档 JSON
     */
    private static String buildLongImportJson(int taskCount, int descriptionLength) {
        StringBuilder builder = new StringBuilder("{\"formatVersion\":1,\"tasks\":[");
        for (int index = 0; index < taskCount; index++) {
            if (index > 0) {
                builder.append(',');
            }
            builder.append("{\"title\":\"分块导入任务").append(index + 1).append("\",\"description\":\"")
                    .append("长".repeat(descriptionLength)).append("\"}");
        }
        return builder.append("]}").toString();
    }

    /**
     * 向项目管理器注入一个指定所有者 UUID 的个人项目。
     *
     * @param ownerUuid   所有者 UUID
     * @param projectId   项目 ID
     * @param projectName 项目名称
     */
    private static void addPersonalProjectOwnedBy(String ownerUuid, String projectId, String projectName) {
        Project project = new Project(projectName, Project.Scope.PERSONAL, ownerUuid);
        project.setId(projectId);
        TodoListCommon.getProjectManager().addProject(project);
    }

    /**
     * 按标题查找任务。
     *
     * @param tasks 任务列表
     * @param title 标题
     * @return 命中的任务；找不到时返回 null
     */
    private static Task findByTitle(List<Task> tasks, String title) {
        for (Task task : tasks) {
            if (title.equals(task.getTitle())) {
                return task;
            }
        }
        return null;
    }

    /**
     * 运行单个具名用例并输出统一的测试组日志。
     *
     * @param caseName 用例名称
     * @param action   用例逻辑
     * @throws Exception 用例失败时向上抛出
     */
    private static void runCase(String caseName, CommandTestSupport.ThrowingRunnable action) throws Exception {
        CommandTestSupport.runTestCase(
                TaskImportPacketIntegrationTestMain.class.getSimpleName() + "." + caseName, action);
    }

    /**
     * 回执捕获器：替换服务端回执发送器，解码每条回执供断言。
     */
    private static final class ReceiptCapture implements TaskPackets.ServerPacketSender {
        private final List<ResourceLocation> channels = new ArrayList<>();
        private final List<TaskImportPackets.Receipt> receipts = new ArrayList<>();

        /**
         * 捕获并解码一条回执。
         *
         * @param player    目标玩家
         * @param channelId 回执通道
         * @param buf       回执负载
         */
        @Override
        public void send(ServerPlayer player, ResourceLocation channelId, FriendlyByteBuf buf) {
            channels.add(channelId);
            byte[] data = new byte[buf.readableBytes()];
            buf.readBytes(data);
            receipts.add(TaskImportPackets.readReceipt(new FriendlyByteBuf(Unpooled.wrappedBuffer(data))));
        }

        /**
         * 断言恰好收到一条回执并返回。
         *
         * @param message 断言失败提示
         * @return 唯一回执
         */
        TaskImportPackets.Receipt singleReceipt(String message) {
            GuiTestSupport.assertEquals(1, receipts.size(), message + "（实际 " + receipts.size() + " 条）");
            return receipts.get(0);
        }
    }

    /**
     * 团队任务同步捕获器：只解码团队同步通道，记录广播次数与任务列表。
     */
    private static final class TaskSyncCapture implements TaskPackets.ServerPacketSender {
        private final List<ResourceLocation> channels = new ArrayList<>();
        private final List<List<Task>> taskLists = new ArrayList<>();

        /**
         * 捕获一条团队同步包并解码任务列表。
         *
         * @param player    目标玩家
         * @param channelId 通道 ID
         * @param buf       负载
         */
        @Override
        public void send(ServerPlayer player, ResourceLocation channelId, FriendlyByteBuf buf) {
            channels.add(channelId);
            if (TaskPackets.TEAM_SYNC_TASKS_ID.equals(channelId)) {
                taskLists.add(TaskPackets.readTaskList(buf));
            } else if (TaskPackets.TEAM_SYNC_TASKS_CHUNKED_ID.equals(channelId)) {
                taskLists.add(List.of());
            }
        }
    }
}
