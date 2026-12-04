package com.winterheart.thermal;

import com.winterheart.config.WinterheartConfig;
import com.winterheart.item.WinterAttireItem;
import com.winterheart.network.WinterheartNetworking;
import com.winterheart.registry.WinterheartAdvancements;
import com.winterheart.registry.WinterheartEffects;
import com.winterheart.registry.WinterheartItems;
import com.winterheart.weather.BlizzardManager;
import com.winterheart.weather.BlizzardPhase;
import com.winterheart.weather.BlizzardStateMachine;
import com.winterheart.world.HearthTracker;
import com.winterheart.world.biome.WinterheartBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ThermalPlayerHandler {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private record SyncSnapshot(float chill, float cozy, boolean sheltered, boolean nearHearth) {
    }

    private static final Map<UUID, SyncSnapshot> LAST_SYNC = new ConcurrentHashMap<>();

    private ThermalPlayerHandler() {
    }

    public static void clearPlayer(UUID uuid) {
        if (uuid != null) {
            LAST_SYNC.remove(uuid);
        }
    }

    public static void clearAll() {
        LAST_SYNC.clear();
    }

    public static void boostCozy(ServerPlayer player, float amount) {
        if (player == null || player.isSpectator()) return;
        if (!WinterheartConfig.get().thermalComfortEnabled
                || !player.level().dimension().equals(Level.OVERWORLD)
                || player.isCreative()) {
            return;
        }
        WinterPlayerData current = player.getAttachedOrCreate(WinterPlayerData.ATTACHMENT);
        float newChill = ThermalComfortCalculator.clamp(current.chill() - amount * 0.6f);
        float newCozy = ThermalComfortCalculator.clamp(current.cozy() + amount);
        player.setAttached(WinterPlayerData.ATTACHMENT, new WinterPlayerData(newChill, newCozy));
        sync(player, newChill, newCozy, !player.level().canSeeSky(player.blockPosition().above()),
                HearthTracker.isNearLitHearth(player.level(), player.blockPosition(), HearthTracker.HEARTH_WARMTH_RADIUS), false);
    }

    public static void resetThermal(ServerPlayer player) {
        if (player == null) return;
        player.setAttached(WinterPlayerData.ATTACHMENT, new WinterPlayerData(0.0f, 0.0f));
        player.removeEffect(WinterheartEffects.CHILLED);
        player.removeEffect(WinterheartEffects.COZY);
        sync(player, 0.0f, 0.0f, false, false, true);
    }

    public static void tickServer(MinecraftServer server) {
        if (server.getTickCount() % 10 != 0) return;

        boolean enabled = WinterheartConfig.get().thermalComfortEnabled;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!(player.level() instanceof ServerLevel level)) continue;

            if (!enabled || !level.dimension().equals(Level.OVERWORLD) || player.isCreative() || player.isSpectator()) {
                WinterPlayerData existing = player.getAttachedOrCreate(WinterPlayerData.ATTACHMENT);
                if (existing.chill() > 0.0f || existing.cozy() > 0.0f) {
                    player.setAttached(WinterPlayerData.ATTACHMENT, new WinterPlayerData(0.0f, 0.0f));
                }
                if (player.hasEffect(WinterheartEffects.CHILLED)) {
                    player.removeEffect(WinterheartEffects.CHILLED);
                }
                sync(player, 0.0f, 0.0f, !level.dimension().equals(Level.OVERWORLD), false, false);
                continue;
            }

            BlockPos pos = player.blockPosition();
            Holder<Biome> biome = level.getBiome(pos);
            boolean exposed = level.canSeeSky(pos.above());
            boolean nearHearth = HearthTracker.isNearLitHearth(level, pos, HearthTracker.HEARTH_WARMTH_RADIUS);
            boolean nearChime = HearthTracker.isNearFrostChime(level, pos, HearthTracker.CHIME_WARD_RADIUS);
            boolean holdingLantern = player.getMainHandItem().is(WinterheartItems.ETERNAL_HEARTH_LANTERN)
                    || player.getOffhandItem().is(WinterheartItems.ETERNAL_HEARTH_LANTERN);

            int attireCount = countWinterAttire(player);
            BlizzardStateMachine machine = BlizzardManager.getMachine(level);
            float blizzardIntensity = machine.getIntensity();

            if (exposed && machine.getPhase() == BlizzardPhase.BLIZZARD) {
                WinterheartAdvancements.award(player, "first_blizzard");
            }

            WinterPlayerData current = player.getAttachedOrCreate(WinterPlayerData.ATTACHMENT);
            ThermalComfortCalculator.ThermalInput input = new ThermalComfortCalculator.ThermalInput(
                    blizzardIntensity,
                    level.isNight(),
                    exposed,
                    WinterheartBiomes.isFrostDunes(biome),
                    WinterheartBiomes.isGeothermalSprings(biome),
                    nearHearth,
                    nearChime,
                    holdingLantern,
                    attireCount,
                    current.chill(),
                    current.cozy()
            );

            ThermalComfortCalculator.ThermalOutput out = ThermalComfortCalculator.step(input);
            player.setAttached(WinterPlayerData.ATTACHMENT, new WinterPlayerData(out.newChill(), out.newCozy()));

            if (out.applyCozy()) {
                player.addEffect(new MobEffectInstance(WinterheartEffects.COZY, 60, out.cozyAmplifier(), true, false, true));
                player.removeEffect(WinterheartEffects.CHILLED);
            } else if (out.applyChilled() && !player.hasEffect(WinterheartEffects.COZY)) {
                player.addEffect(new MobEffectInstance(WinterheartEffects.CHILLED, 60, out.chilledAmplifier(), true, false, true));
            } else if (!out.applyChilled()) {
                player.removeEffect(WinterheartEffects.CHILLED);
            }

            sync(player, out.newChill(), out.newCozy(), !exposed, nearHearth, false);
        }
    }

    private static int countWinterAttire(ServerPlayer player) {
        int count = 0;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.getItem() instanceof WinterAttireItem) {
                count++;
            }
        }
        return count;
    }

    private static void sync(ServerPlayer player, float chill, float cozy, boolean sheltered, boolean nearHearth, boolean force) {
        UUID id = player.getUUID();
        SyncSnapshot prev = LAST_SYNC.get(id);
        if (!force && prev != null
                && Math.abs(chill - prev.chill()) < 0.5f
                && Math.abs(cozy - prev.cozy()) < 0.5f
                && sheltered == prev.sheltered()
                && nearHearth == prev.nearHearth()) {
            return;
        }
        LAST_SYNC.put(id, new SyncSnapshot(chill, cozy, sheltered, nearHearth));
        WinterheartNetworking.sendThermalSync(player, chill, cozy, sheltered, nearHearth);
    }
}
