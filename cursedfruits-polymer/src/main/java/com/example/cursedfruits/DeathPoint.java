package com.example.cursedfruits;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerPlayer;

/** Запоминает, где игрок умер последний раз (сохраняется в данных игрока, переживает респавн и рестарт). */
public final class DeathPoint {
    private static final AttachmentType<GlobalPos> TYPE = AttachmentRegistry.create(
            CursedFruits.id("death_point"),
            builder -> builder.persistent(GlobalPos.CODEC).copyOnDeath());

    public static GlobalPos get(ServerPlayer player) {
        return player.getAttached(TYPE);
    }

    public static void init() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer player) {
                player.setAttached(TYPE, GlobalPos.of(player.level().dimension(), player.blockPosition()));
            }
        });
    }

    private DeathPoint() {}
}
