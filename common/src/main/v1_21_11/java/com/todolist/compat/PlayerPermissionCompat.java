package com.todolist.compat;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

/**
 * 玩家权限判定的版本兼容入口（1.21.11 形态：Permissions 枚举判定）。
 */
public final class PlayerPermissionCompat {
    private PlayerPermissionCompat() {
    }

    /**
     * 判断玩家是否具备游戏管理员权限。
     *
     * @param player 目标玩家，可为 null
     * @return 具备时返回 true
     */
    public static boolean isGameMaster(ServerPlayer player) {
        return player != null && player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }
}
