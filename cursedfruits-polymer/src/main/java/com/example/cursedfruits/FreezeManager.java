package com.example.cursedfruits;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * "Заморозка" движения без клиентского мода:
 *  - скорость движения и сила прыжка -> 0 (WASD и пробел ничего не делают)
 *  - скорость ходьбы/полёта в abilities -> 0: клиент в этом случае не меняет угол обзора (FOV)
 * Чат и команды НЕ блокируются. Никаких надписей и иконок эффектов.
 */
public final class FreezeManager {
    private static final Identifier SPEED_ID = CursedFruits.id("freeze_speed");
    private static final Identifier JUMP_ID = CursedFruits.id("freeze_jump");
    private static final float DEFAULT_WALK_SPEED = 0.1f;
    private static final float DEFAULT_FLY_SPEED = 0.05f;

    /** UUID игрока -> тик сервера, когда заморозка заканчивается */
    private static final Map<UUID, Integer> UNTIL = new ConcurrentHashMap<>();

    public static boolean isFrozen(UUID id) {
        return UNTIL.containsKey(id);
    }

    public static void freeze(ServerPlayer player, int ticks) {
        UNTIL.put(player.getUUID(), player.level().getServer().getTickCount() + ticks);
        apply(player);
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (UNTIL.isEmpty()) {
                return;
            }
            int now = server.getTickCount();
            for (Map.Entry<UUID, Integer> entry : UNTIL.entrySet()) {
                ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
                if (now >= entry.getValue()) {
                    if (player != null) {
                        release(player);
                    }
                    UNTIL.remove(entry.getKey());
                } else if (player != null && now % 10 == 0) {
                    // повторно накладываем (после входа в игру / респавна)
                    apply(player);
                }
            }
        });

        // при выходе возвращаем нормальные значения, чтобы нули не сохранились в данных игрока
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> release(handler.getPlayer()));
    }

    private static void apply(ServerPlayer player) {
        addModifier(player, Attributes.MOVEMENT_SPEED, SPEED_ID);
        addModifier(player, Attributes.JUMP_STRENGTH, JUMP_ID);

        var abilities = player.getAbilities();
        if (abilities.getWalkingSpeed() != 0.0f || abilities.getFlyingSpeed() != 0.0f) {
            abilities.setWalkingSpeed(0.0f);
            abilities.setFlyingSpeed(0.0f);
            player.onUpdateAbilities();
        }
    }

    private static void release(ServerPlayer player) {
        removeModifier(player, Attributes.MOVEMENT_SPEED, SPEED_ID);
        removeModifier(player, Attributes.JUMP_STRENGTH, JUMP_ID);

        var abilities = player.getAbilities();
        if (abilities.getWalkingSpeed() == 0.0f || abilities.getFlyingSpeed() == 0.0f) {
            abilities.setWalkingSpeed(DEFAULT_WALK_SPEED);
            abilities.setFlyingSpeed(DEFAULT_FLY_SPEED);
            player.onUpdateAbilities();
        }
    }

    private static void addModifier(ServerPlayer player, Holder<Attribute> attribute, Identifier id) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null && instance.getModifier(id) == null) {
            instance.addTransientModifier(
                    new AttributeModifier(id, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private static void removeModifier(ServerPlayer player, Holder<Attribute> attribute, Identifier id) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(id);
        }
    }

    private FreezeManager() {}
}
