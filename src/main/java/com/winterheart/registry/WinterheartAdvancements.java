package com.winterheart.registry;

import com.winterheart.WinterheartMod;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

public final class WinterheartAdvancements {
    private WinterheartAdvancements() {
    }

    public static void award(ServerPlayer player, String path) {
        if (player == null || player.getServer() == null) return;
        AdvancementHolder holder = player.getServer().getAdvancements().get(WinterheartMod.id(path));
        if (holder != null) {
            player.getAdvancements().award(holder, "unlock");
        }
    }
}
