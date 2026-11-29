package com.todolist.network;

import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/**
 * Fabric 平台任务相关数据包注册器：注册任务同步/替换与任务导入的服务端接收器。
 */
public final class FabricTaskPacketRegistrar {
    /**
     * 工具类不允许实例化。
     */
    private FabricTaskPacketRegistrar() {
    }

    /**
     * 注册任务相关数据包的服务端接收器与玩家加入同步钩子。
     */
    public static void register() {
        TaskPackets.setServerPacketSender(ServerPlayNetworking::send);
        TaskImportPackets.setServerPacketSender(ServerPlayNetworking::send);

        ServerPlayNetworking.registerGlobalReceiver(TaskImportPackets.IMPORT_TASKS_ID, (server, player, handler, buf, responseSender) ->
                TaskImportPackets.onImportTasksPacket(server, player, buf));
        ServerPlayNetworking.registerGlobalReceiver(TaskImportPackets.IMPORT_TASKS_CHUNKED_ID, (server, player, handler, buf, responseSender) ->
                TaskImportPackets.onImportTasksChunkedPacket(server, player, buf));

        ServerPlayNetworking.registerGlobalReceiver(TaskPackets.REPLACE_TASKS_ID, (server, player, handler, buf, responseSender) ->
                TaskPackets.onReplaceTasksPacket(server, player, buf));
        ServerPlayNetworking.registerGlobalReceiver(TaskPackets.TEAM_REPLACE_TASKS_ID, (server, player, handler, buf, responseSender) ->
                TaskPackets.onTeamReplaceTasksPacket(server, player, buf));
        ServerPlayNetworking.registerGlobalReceiver(TaskPackets.TEAM_REPLACE_TASKS_CHUNKED_ID, (server, player, handler, buf, responseSender) ->
                TaskPackets.onTeamReplaceTasksChunkedPacket(server, player, buf));
        ServerPlayNetworking.registerGlobalReceiver(TaskPackets.TEAM_REQUEST_SYNC_ID, (server, player, handler, buf, responseSender) ->
                TaskPackets.onTeamRequestSyncPacket(server, player, buf));
        ServerPlayNetworking.registerGlobalReceiver(TaskPackets.ADD_TASK_ID, (server, player, handler, buf, responseSender) ->
                TaskPackets.onAddTaskPacket(server, player, buf));
        ServerPlayNetworking.registerGlobalReceiver(TaskPackets.UPDATE_TASK_ID, (server, player, handler, buf, responseSender) ->
                TaskPackets.onUpdateTaskPacket(server, player, buf));
        ServerPlayNetworking.registerGlobalReceiver(TaskPackets.DELETE_TASK_ID, (server, player, handler, buf, responseSender) ->
                TaskPackets.onDeleteTaskPacket(server, player, buf));
        ServerPlayNetworking.registerGlobalReceiver(TaskPackets.TOGGLE_TASK_ID, (server, player, handler, buf, responseSender) ->
                TaskPackets.onToggleTaskPacket(server, player, buf));
        ServerPlayNetworking.registerGlobalReceiver(TaskPackets.TEAM_TOGGLE_TASK_ID, (server, player, handler, buf, responseSender) ->
                TaskPackets.onTeamToggleTaskPacket(server, player, buf));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                TaskPackets.onPlayerJoin(server, handler.getPlayer()));
    }
}
