package com.todolist.network;

import com.todolist.TodoConstants;
import com.todolist.importer.TaskImportService;
import com.todolist.importer.TaskImporter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * 任务导入网络包定义：客户端 → 服务端的导入请求（单包 / 分块）与服务端 → 客户端的结果回执。
 *
 * <p>请求只携带导入 JSON 文本与可选项目选择器，不携带作用域与格式版本：
 * 格式版本由 JSON 文档自身的 {@code formatVersion} 决定，个人 / 团队由文档内容与
 * 服务端校验决定——导入格式升级到 v2 时本协议不变。
 *
 * <p>服务端处理复用 {@link TaskImportService}，与 {@code /todo import} 命令共用同一落库入口；
 * 权限沿用现有 GUI 网络包语义（不检查命令权限）。个人作用域写入玩家个人任务桶，
 * 团队作用域（文档 {@code scope=team}）写入团队桶并广播给所有在线玩家；
 * 团队项目的创建权限仍由服务端按项目角色校验。
 */
public final class TaskImportPackets {

    /** 客户端 → 服务端：短导入请求（编码后不超过分块阈值）。 */
    public static final ResourceLocation IMPORT_TASKS_ID = ResourceLocation.fromNamespaceAndPath(TodoConstants.MOD_ID, "import_tasks");
    /** 客户端 → 服务端：分块导入请求。 */
    public static final ResourceLocation IMPORT_TASKS_CHUNKED_ID =
            ResourceLocation.fromNamespaceAndPath(TodoConstants.MOD_ID, "import_tasks_chunked");
    /** 服务端 → 客户端：导入结果回执。 */
    public static final ResourceLocation IMPORT_TASKS_RESULT_ID =
            ResourceLocation.fromNamespaceAndPath(TodoConstants.MOD_ID, "import_tasks_result");

    /** 项目选择器（项目 ID 或名称）的字符数上限，防止畸形包构造超长字符串。 */
    public static final int MAX_PROJECT_SELECTOR_CHARS = 512;
    /** 导入 JSON 的字节数上限，与文件导入上限一致。 */
    public static final int MAX_IMPORT_JSON_BYTES = (int) TaskImporter.MAX_FILE_BYTES;
    /** 回执结果码的最大字符数。 */
    public static final int MAX_CODE_CHARS = 64;
    /** 单条错误明细的最大字符数（解析器已截断到 60 字符，这里留足余量）。 */
    public static final int MAX_ERROR_CHARS = 1024;

    /** 成功结果码。 */
    public static final String CODE_SUCCESS = "ok";
    /** 字段级校验失败结果码。 */
    public static final String CODE_VALIDATION_FAILED = "validation_failed";
    /** 项目不存在结果码。 */
    public static final String CODE_PROJECT_NOT_FOUND = "project_not_found";
    /** 目标项目不是个人项目结果码。 */
    public static final String CODE_PROJECT_NOT_PERSONAL = "project_not_personal";
    /** 目标个人项目属于他人结果码。 */
    public static final String CODE_PROJECT_NOT_ALLOWED = "project_not_allowed";
    /** 团队导入未指定项目结果码。 */
    public static final String CODE_PROJECT_REQUIRED = "project_required";
    /** 文档作用域与目标项目不一致结果码。 */
    public static final String CODE_SCOPE_MISMATCH = "scope_mismatch";
    /** 解析器未预见异常结果码。 */
    public static final String CODE_PARSE_FAILED = "parse_failed";
    /** 存储写失败结果码。 */
    public static final String CODE_STORAGE_FAILED = "storage_failed";
    /** 存储维护中结果码。 */
    public static final String CODE_STORAGE_UNAVAILABLE = "storage_unavailable";
    /** 非法调用结果码。 */
    public static final String CODE_INVALID_REQUEST = "invalid_request";

    /** 服务端发送回执的出口，由平台注册器注入。 */
    private static volatile TaskPackets.ServerPacketSender serverPacketSender = (player, channelId, buf) -> { };
    /** 服务端分块累积器：接收客户端发来的分块导入请求。 */
    private static final TaskPacketChunking.ChunkAccumulator importChunkAccumulator =
            new TaskPacketChunking.ChunkAccumulator();

    /**
     * 工具类不允许实例化。
     */
    private TaskImportPackets() {
    }

    /**
     * 注入服务端回执发送器（由平台注册器调用）。
     *
     * @param sender 发送器；null 表示恢复为空实现
     */
    public static void setServerPacketSender(TaskPackets.ServerPacketSender sender) {
        serverPacketSender = sender == null ? (player, channelId, buf) -> { } : sender;
    }

    /**
     * 导入请求：JSON 文档原文 + 可选项目选择器。
     *
     * @param json            导入文档 JSON 文本
     * @param projectSelector 目标项目 ID 或名称；null 表示按默认规则解析
     */
    public record ImportRequest(String json, String projectSelector) {
    }

    /**
     * 导入结果回执。
     *
     * @param success      是否成功
     * @param code         机器可读结果码
     * @param projectId    实际落库的目标项目 ID（未分组时为 null）
     * @param total        导入任务总数（失败为 0）
     * @param parentCount  顶层任务数
     * @param subtaskCount 子任务数
     * @param errors       技术格式错误明细（面向 JSON 生产者排错）
     */
    public record Receipt(boolean success,
                          String code,
                          String projectId,
                          int total,
                          int parentCount,
                          int subtaskCount,
                          List<String> errors) {
    }

    /**
     * 客户端发送数据包的出口（Fabric 的 ClientPlayNetworking / Forge 的网络桥接）。
     */
    @FunctionalInterface
    public interface ClientPacketSender {
        /**
         * 发送一个自定义负载包。
         *
         * @param channelId 通道 ID
         * @param buf       负载缓冲
         */
        void send(ResourceLocation channelId, FriendlyByteBuf buf);
    }

    /**
     * 处理客户端发来的单包导入请求。
     *
     * @param server 当前服务端
     * @param player 发包玩家
     * @param buf    网络缓冲
     */
    public static void onImportTasksPacket(MinecraftServer server, ServerPlayer player, FriendlyByteBuf buf) {
        ImportRequest request;
        try {
            request = readRequest(buf);
        } catch (RuntimeException exception) {
            PacketGuards.logDrop(IMPORT_TASKS_ID.toString(), exception);
            return;
        }
        server.execute(() -> handleImport(server, player, request));
    }

    /**
     * 处理客户端发来的分块导入请求：全部到齐后重组并落库。
     *
     * @param server 当前服务端
     * @param player 发包玩家
     * @param buf    网络缓冲
     */
    public static void onImportTasksChunkedPacket(MinecraftServer server, ServerPlayer player, FriendlyByteBuf buf) {
        TaskPacketChunking.ChunkData chunk;
        try {
            chunk = TaskPacketChunking.readChunk(buf);
        } catch (RuntimeException exception) {
            PacketGuards.logDrop(IMPORT_TASKS_CHUNKED_ID.toString(), exception);
            return;
        }
        byte[] assembled = importChunkAccumulator.accept(chunk);
        if (assembled == null) {
            return;
        }
        ImportRequest request;
        try {
            request = decodeRequest(assembled);
        } catch (RuntimeException exception) {
            PacketGuards.logDrop(IMPORT_TASKS_CHUNKED_ID.toString(), exception);
            return;
        }
        server.execute(() -> handleImport(server, player, request));
    }

    /**
     * 在服务端线程执行导入并回执；成功后按作用域同步：个人任务全量下发，团队任务广播。
     *
     * @param server  当前服务端
     * @param player  发包玩家
     * @param request 导入请求
     */
    private static void handleImport(MinecraftServer server, ServerPlayer player, ImportRequest request) {
        TaskImportService.ImportResult result = TaskImportService.importJson(
                server, player, request.json(), request.projectSelector());
        if (result.isSuccess()) {
            if (result.isTeamImport()) {
                TaskPackets.broadcastTeamTasks(server);
            } else {
                TaskPackets.syncTasksToPlayer(player);
            }
        }
        sendReceipt(player, toReceipt(result));
    }

    /**
     * 把服务层导入结果转换为回执。
     *
     * @param result 服务层结果
     * @return 回执对象
     */
    public static Receipt toReceipt(TaskImportService.ImportResult result) {
        if (result == null) {
            return new Receipt(false, CODE_INVALID_REQUEST, null, 0, 0, 0, List.of());
        }
        if (result.isSuccess()) {
            return new Receipt(true, CODE_SUCCESS, result.projectId(),
                    result.total(), result.parentCount(), result.subtaskCount(), List.of());
        }
        return new Receipt(false, resultCode(result), result.projectId(), 0, 0, 0, result.errors());
    }

    /**
     * 映射服务层状态到协议结果码；文档级错误沿用解析器错误码。
     *
     * @param result 服务层结果
     * @return 结果码
     */
    private static String resultCode(TaskImportService.ImportResult result) {
        switch (result.status()) {
            case INVALID_DOCUMENT:
                String documentCode = result.documentErrorCode();
                return documentCode == null ? CODE_VALIDATION_FAILED : documentCode;
            case PROJECT_NOT_FOUND:
                return CODE_PROJECT_NOT_FOUND;
            case PROJECT_NOT_PERSONAL:
                return CODE_PROJECT_NOT_PERSONAL;
            case PROJECT_NOT_ALLOWED:
                return CODE_PROJECT_NOT_ALLOWED;
            case PROJECT_REQUIRED:
                return CODE_PROJECT_REQUIRED;
            case SCOPE_MISMATCH:
                return CODE_SCOPE_MISMATCH;
            case PARSE_FAILED:
                return CODE_PARSE_FAILED;
            case STORAGE_UNAVAILABLE:
                return CODE_STORAGE_UNAVAILABLE;
            case STORAGE_FAILED:
                return CODE_STORAGE_FAILED;
            case INVALID_REQUEST:
                return CODE_INVALID_REQUEST;
            case SUCCESS:
            default:
                return CODE_SUCCESS;
        }
    }

    /**
     * 向玩家发送结果回执。
     *
     * @param player  目标玩家
     * @param receipt 回执
     */
    public static void sendReceipt(ServerPlayer player, Receipt receipt) {
        if (player == null || receipt == null) {
            return;
        }
        FriendlyByteBuf buf = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        writeReceipt(buf, receipt);
        serverPacketSender.send(player, IMPORT_TASKS_RESULT_ID, buf);
    }

    /**
     * 把导入请求编码为独立字节数组（分块通道的重组单元）。
     *
     * @param request 导入请求
     * @return 编码后的字节数组
     */
    public static byte[] encodeRequest(ImportRequest request) {
        FriendlyByteBuf buf = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        writeRequest(buf, request);
        byte[] data = new byte[buf.readableBytes()];
        buf.readBytes(data);
        return data;
    }

    /**
     * 从重组后的字节数组解出导入请求。
     *
     * @param data 编码后的字节数组
     * @return 导入请求
     */
    public static ImportRequest decodeRequest(byte[] data) {
        if (data == null) {
            throw PacketGuards.malformedPacket("Import request payload is null", null);
        }
        return readRequest(new FriendlyByteBuf(io.netty.buffer.Unpooled.wrappedBuffer(data)));
    }

    /**
     * 写出导入请求。
     *
     * @param buf     目标缓冲
     * @param request 导入请求
     */
    public static void writeRequest(FriendlyByteBuf buf, ImportRequest request) {
        String selector = request == null || request.projectSelector() == null
                ? "" : request.projectSelector();
        byte[] jsonBytes = (request == null || request.json() == null
                ? "" : request.json()).getBytes(StandardCharsets.UTF_8);
        buf.writeUtf(selector, MAX_PROJECT_SELECTOR_CHARS);
        buf.writeVarInt(jsonBytes.length);
        buf.writeBytes(jsonBytes);
    }

    /**
     * 读入导入请求，对长度字段做上限校验。
     *
     * @param buf 来源缓冲
     * @return 导入请求
     */
    public static ImportRequest readRequest(FriendlyByteBuf buf) {
        try {
            String selector = buf.readUtf(MAX_PROJECT_SELECTOR_CHARS);
            int jsonLength = buf.readVarInt();
            if (jsonLength < 0 || jsonLength > MAX_IMPORT_JSON_BYTES) {
                throw PacketGuards.malformedPacket(
                        "Import JSON length out of range: " + jsonLength + ", max=" + MAX_IMPORT_JSON_BYTES, null);
            }
            byte[] jsonBytes = new byte[jsonLength];
            buf.readBytes(jsonBytes);
            return new ImportRequest(
                    new String(jsonBytes, StandardCharsets.UTF_8),
                    selector.isBlank() ? null : selector);
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw PacketGuards.malformedPacket("Invalid import request packet", exception);
        }
    }

    /**
     * 写出结果回执。
     *
     * @param buf     目标缓冲
     * @param receipt 回执
     */
    public static void writeReceipt(FriendlyByteBuf buf, Receipt receipt) {
        List<String> errors = receipt.errors() == null ? List.of() : receipt.errors();
        buf.writeBoolean(receipt.success());
        buf.writeUtf(receipt.code() == null ? "" : receipt.code(), MAX_CODE_CHARS);
        buf.writeUtf(receipt.projectId() == null ? "" : receipt.projectId(), MAX_PROJECT_SELECTOR_CHARS);
        buf.writeVarInt(Math.max(0, receipt.total()));
        buf.writeVarInt(Math.max(0, receipt.parentCount()));
        buf.writeVarInt(Math.max(0, receipt.subtaskCount()));
        buf.writeVarInt(errors.size());
        for (String error : errors) {
            buf.writeUtf(error == null ? "" : error, MAX_ERROR_CHARS);
        }
    }

    /**
     * 读入结果回执，对计数与明细条数做上限校验。
     *
     * @param buf 来源缓冲
     * @return 回执对象
     */
    public static Receipt readReceipt(FriendlyByteBuf buf) {
        try {
            boolean success = buf.readBoolean();
            String code = buf.readUtf(MAX_CODE_CHARS);
            String projectId = buf.readUtf(MAX_PROJECT_SELECTOR_CHARS);
            int total = buf.readVarInt();
            int parentCount = buf.readVarInt();
            int subtaskCount = buf.readVarInt();
            int errorCount = buf.readVarInt();
            if (total < 0 || parentCount < 0 || subtaskCount < 0) {
                throw PacketGuards.malformedPacket("Negative import receipt count", null);
            }
            if (errorCount < 0 || errorCount > TaskImporter.MAX_ERRORS_REPORTED + 2) {
                throw PacketGuards.malformedPacket("Import receipt error count out of range: " + errorCount, null);
            }
            List<String> errors = new ArrayList<>(errorCount);
            for (int i = 0; i < errorCount; i++) {
                errors.add(buf.readUtf(MAX_ERROR_CHARS));
            }
            return new Receipt(success, code, projectId.isBlank() ? null : projectId,
                    total, parentCount, subtaskCount, errors);
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw PacketGuards.malformedPacket("Invalid import receipt packet", exception);
        }
    }

    /**
     * 客户端发送导入请求：按负载大小自动选择单包或分块通道。
     *
     * @param json            导入文档 JSON 文本
     * @param projectSelector 目标项目选择器（可为 null）
     * @param sender          平台发包出口
     * @param canSend         平台通道可用性判断（可为 null，表示不检查）
     * @return 请求已交给平台发送时返回 true；负载为空、通道不可用或超出分块上限时返回 false
     */
    public static boolean sendRequest(String json,
                                      String projectSelector,
                                      ClientPacketSender sender,
                                      Predicate<ResourceLocation> canSend) {
        if (json == null || json.isEmpty() || sender == null) {
            return false;
        }
        byte[] data = encodeRequest(new ImportRequest(json, projectSelector));
        if (data.length <= TaskPacketChunking.MAX_CHUNK_BYTES) {
            if (canSend != null && !canSend.test(IMPORT_TASKS_ID)) {
                return false;
            }
            sender.send(IMPORT_TASKS_ID, new FriendlyByteBuf(io.netty.buffer.Unpooled.wrappedBuffer(data)));
            return true;
        }
        List<byte[]> chunks = TaskPacketChunking.splitPayload(data);
        if (chunks.size() > TaskPacketChunking.MAX_TOTAL_CHUNKS) {
            TodoConstants.LOGGER.warn("Import request too large to chunk: {} bytes, {} chunks",
                    data.length, chunks.size());
            return false;
        }
        if (canSend != null && !canSend.test(IMPORT_TASKS_CHUNKED_ID)) {
            return false;
        }
        String sessionId = TaskPacketChunking.newSessionId();
        for (int index = 0; index < chunks.size(); index++) {
            FriendlyByteBuf buf = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
            TaskPacketChunking.writeChunk(buf, sessionId, chunks.size(), index, chunks.get(index));
            sender.send(IMPORT_TASKS_CHUNKED_ID, buf);
        }
        return true;
    }
}
