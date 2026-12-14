package com.example.cursedfruits;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

/**
 * Счётчик душ: +1 за каждого убитого моба (души копятся, сохраняются после смерти и рестарта).
 * Один телепорт фонаря стоит COST душ. Счётчик рисуется в правом нижнем углу через action bar,
 * сдвинутый вправо пустыми символами из шрифта cursedfruits:hud.
 */
public final class SoulCounter {
    /** сколько душ тратит одно использование фонаря */
    public static final int COST = 100;

    /** показывать счётчик только когда фонарь в руке (false = всегда) */
    private static final boolean SHOW_ONLY_WHEN_HELD = true;
    /**
     * Сдвиг счётчика вправо: каждый символ = 100 пикселей GUI, текст уезжает вправо на половину суммы.
     * Больше число -> ближе к правому краю. Если у тебя большой масштаб интерфейса и надпись
     * не видна, уменьши; если маленький и надпись не доезжает до угла, увеличь.
     */
    private static final int SHIFT_REPEATS = 7;

    private static final AttachmentType<Integer> TYPE = AttachmentRegistry.create(
            CursedFruits.id("souls"),
            builder -> builder.persistent(Codec.INT).copyOnDeath());

    public static int get(ServerPlayer player) {
        return player.getAttachedOrElse(TYPE, 0);
    }

    public static void add(ServerPlayer player, int amount) {
        player.setAttached(TYPE, get(player) + amount);
    }

    /** списывает души, если их хватает */
    public static boolean spend(ServerPlayer player, int amount) {
        int have = get(player);
        if (have < amount) {
            return false;
        }
        player.setAttached(TYPE, have - amount);
        return true;
    }

    public static void show(ServerPlayer player) {
        if (SHOW_ONLY_WHEN_HELD
                && !player.getMainHandItem().is(ModItems.SOUL_LANTERN)
                && !player.getOffhandItem().is(ModItems.SOUL_LANTERN)) {
            return;
        }

        Component shift = Component.literal("\uE100".repeat(SHIFT_REPEATS))
                .withStyle(Style.EMPTY.withFont(new FontDescription.Resource(CursedFruits.id("hud"))));
        Component text = Component.literal("Души: " + get(player)).withStyle(ChatFormatting.AQUA);

        player.sendSystemMessage(Component.empty().append(shift).append(text), true);
    }

    public static void init() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof Mob && source.getEntity() instanceof ServerPlayer killer) {
                add(killer, 1);
                show(killer);
            }
        });

        // обновляем счётчик раз в секунду, пока фонарь в руке
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 != 0) {
                return;
            }
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                show(player);
            }
        });
    }

    private SoulCounter() {}
}
