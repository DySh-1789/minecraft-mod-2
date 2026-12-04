package com.winterheart.thermal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.winterheart.WinterheartMod;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

public record WinterPlayerData(float chill, float cozy) {
    public static final Codec<WinterPlayerData> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.FLOAT.fieldOf("chill").orElse(0.0f).forGetter(WinterPlayerData::chill),
                    Codec.FLOAT.fieldOf("cozy").orElse(0.0f).forGetter(WinterPlayerData::cozy)
            ).apply(instance, WinterPlayerData::new)
    );

    public static final AttachmentType<WinterPlayerData> ATTACHMENT = AttachmentRegistry.create(
            WinterheartMod.id("player_thermal"),
            builder -> builder
                    .initializer(() -> new WinterPlayerData(0.0f, 0.0f))
                    .persistent(CODEC)
                    .copyOnDeath()
    );

    public static void init() {
        // Ensures static AttachmentType registration during mod init
    }
}
