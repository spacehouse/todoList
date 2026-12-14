package com.todolist.compat;

import net.minecraft.server.level.ServerPlayer;

/**
 * 玩家权限判定的版本兼容入口（1.21.9~1.21.10 形态：hasPermissions 等级判定）。
 *
 * <p>1.21.11 起玩家权限改为 Permissions 枚举接口，由 {@code v1_21_11} 覆盖目录提供同名实现。
 */
public final class PlayerPermissionCompat {
    private PlayerPermissionCompat() {
    }

    /**
     * 判断玩家是否具备游戏管理员（权限等级 2）能力。
     *
     * @param player 目标玩家，可为 null
     * @return 具备时返回 true
     */
    public static boolean isGameMaster(ServerPlayer player) {
        return player != null && player.hasPermissions(2);
    }
}
