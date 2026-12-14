package com.todolist.client;

import com.todolist.TodoConstants;
import com.todolist.network.TaskImportPackets;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * 客户端导入能力门面：供 JEI 附属等外部模组把任务导入 JSON 发往服务端，
 * 并接收服务端回执。
 *
 * <p>common 侧不直接依赖平台网络 API：平台客户端初始化时注入
 * {@link RequestSender}（负责实际发包）并把收到的回执转交
 * {@link #dispatchReceipt}。外部模组只需要调用 {@link #requestImport}，
 * 不必关心 Fabric / Forge 的通道差异。
 *
 * <p>回执不携带本地化文案，只携带结果码与计数；调用方按
 * {@link TaskImportPackets.Receipt#code()} 自行映射提示。
 */
public final class ClientImportSupport {

    /**
     * 平台发包器：判断服务端是否支持导入通道，并实际发送请求。
     */
    public interface RequestSender {
        /**
         * 判断当前连接是否支持导入请求通道（服务端已注册对应通道）。
         *
         * @return 支持时返回 true
         */
        boolean canSend();

        /**
         * 发送导入请求；负载大小由公共实现决定走单包还是分块。
         *
         * @param json            导入文档 JSON 文本
         * @param projectSelector 目标项目选择器（可为 null）
         */
        void send(String json, String projectSelector);
    }

    private static volatile RequestSender requestSender;
    private static final List<Consumer<TaskImportPackets.Receipt>> RECEIPT_LISTENERS =
            new CopyOnWriteArrayList<>();

    /**
     * 工具类不允许实例化。
     */
    private ClientImportSupport() {
    }

    /**
     * 注入平台发包器（由平台客户端初始化时调用）。
     *
     * @param sender 发包器；null 表示清除
     */
    public static void setRequestSender(RequestSender sender) {
        requestSender = sender;
    }

    /**
     * 判断当前客户端是否具备导入能力（平台已初始化且服务端支持通道）。
     *
     * @return 可发送导入请求时返回 true
     */
    public static boolean isAvailable() {
        RequestSender sender = requestSender;
        if (sender == null) {
            return false;
        }
        try {
            return sender.canSend();
        } catch (RuntimeException exception) {
            return false;
        }
    }

    /**
     * 发送导入请求。
     *
     * @param json            导入文档 JSON 文本
     * @param projectSelector 目标项目选择器（项目 ID 或名称）；null 表示按服务端默认规则落项目
     * @return 请求已交给平台发送时返回 true；客户端未初始化、服务端不支持通道或 JSON 为空时返回 false
     */
    public static boolean requestImport(String json, String projectSelector) {
        if (json == null || json.isEmpty()) {
            return false;
        }
        RequestSender sender = requestSender;
        if (sender == null) {
            return false;
        }
        try {
            if (!sender.canSend()) {
                return false;
            }
            sender.send(json, projectSelector);
            return true;
        } catch (RuntimeException exception) {
            TodoConstants.LOGGER.warn("Failed to send task import request", exception);
            return false;
        }
    }

    /**
     * 注册导入回执监听器。
     *
     * @param listener 监听器；null 忽略
     */
    public static void addReceiptListener(Consumer<TaskImportPackets.Receipt> listener) {
        if (listener != null && !RECEIPT_LISTENERS.contains(listener)) {
            RECEIPT_LISTENERS.add(listener);
        }
    }

    /**
     * 移除导入回执监听器。
     *
     * @param listener 监听器
     */
    public static void removeReceiptListener(Consumer<TaskImportPackets.Receipt> listener) {
        if (listener != null) {
            RECEIPT_LISTENERS.remove(listener);
        }
    }

    /**
     * 分发导入回执：记录日志并依次通知监听器；单个监听器异常不影响其他监听器。
     *
     * @param receipt 服务端回执
     */
    public static void dispatchReceipt(TaskImportPackets.Receipt receipt) {
        if (receipt == null) {
            return;
        }
        TodoConstants.LOGGER.info(
                "Task import result: success={}, code={}, total={} (parent={}, subtask={}), project={}",
                receipt.success(), receipt.code(), receipt.total(), receipt.parentCount(),
                receipt.subtaskCount(), receipt.projectId() == null ? "<ungrouped>" : receipt.projectId());
        for (Consumer<TaskImportPackets.Receipt> listener : new ArrayList<>(RECEIPT_LISTENERS)) {
            try {
                listener.accept(receipt);
            } catch (RuntimeException exception) {
                TodoConstants.LOGGER.warn("Task import receipt listener failed", exception);
            }
        }
    }
}
