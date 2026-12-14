package com.example.cursedfruits;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;

/**
 * Съел лимон:
 *  1) на экране картинка BOOM (лимон застрял в горле)
 *  2) после картинки: если креатив -> выживание, отравление VII
 *  3) сразу после этого мгновенная смерть
 */
public final class LemonManager {
    /** сколько тиков показывается картинка (60 = 3 сек) */
    private static final int PICTURE_TICKS = 60;
    /** через сколько тиков после отравления наступает смерть */
    private static final int DEATH_DELAY_TICKS = 10;

    private static final class Pending {
        final int startTick;
        boolean poisoned;

        Pending(int startTick) {
            this.startTick = startTick;
        }
    }

    private static final Map<UUID, Pending> PENDING = new ConcurrentHashMap<>();

    public static void trigger(ServerPlayer player) {
        PENDING.put(player.getUUID(), new Pending(player.level().getServer().getTickCount()));

        Component boom = Component.literal("\uE000")
                .withStyle(Style.EMPTY.withoutShadow()
                        .withFont(new FontDescription.Resource(CursedFruits.id("boom"))));

        player.connection.send(new ClientboundSetTitlesAnimationPacket(0, PICTURE_TICKS, 10));
        player.connection.send(new ClientboundSetTitleTextPacket(boom));

        ((ServerLevel) player.level()).playSound(null, player.blockPosition(),
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0f, 1.0f);
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (PENDING.isEmpty()) {
                return;
            }
            int now = server.getTickCount();
            for (Map.Entry<UUID, Pending> entry : PENDING.entrySet()) {
                ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
                if (player == null) {
                    continue; // подождём, пока зайдёт обратно
                }
                if (!player.isAlive()) {
                    PENDING.remove(entry.getKey());
                    continue;
                }

                Pending pending = entry.getValue();
                int elapsed = now - pending.startTick;

                if (elapsed >= PICTURE_TICKS && !pending.poisoned) {
                    pending.poisoned = true;
                    if (player.isCreative()) {
                        player.setGameMode(GameType.SURVIVAL);
                    }
                    player.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 6)); // уровень VII
                }

                if (elapsed >= PICTURE_TICKS + DEATH_DELAY_TICKS) {
                    PENDING.remove(entry.getKey());
                    player.kill((ServerLevel) player.level());
                }
            }
        });
    }

    private LemonManager() {}
}
