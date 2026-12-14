package com.example.cursedfruits;

import eu.pb4.polymer.core.api.item.SimplePolymerItem;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Фонарь душ: обычный предмет (не блок), выглядит на клиенте как стрела с кастомной моделью.
 * ПКМ -> телепорт на точку последней смерти игрока. Стоит SoulCounter.COST душ (убийств мобов),
 * есть кулдаун, без каких-либо надписей.
 */
public class SoulLanternItem extends SimplePolymerItem {
    /** кулдаун в секундах */
    private static final int COOLDOWN_SECONDS = 30;
    /** true = фонарь тратится после использования */
    private static final boolean CONSUME_ON_USE = false;

    /** UUID игрока -> тик сервера, когда можно использовать снова */
    private static final Map<UUID, Integer> READY_AT = new ConcurrentHashMap<>();

    public SoulLanternItem(Item.Properties settings) {
        super(settings, Items.ARROW, true);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer sp)) {
            return InteractionResult.SUCCESS;
        }

        int now = sp.level().getServer().getTickCount();
        Integer readyAt = READY_AT.get(sp.getUUID());
        if (readyAt != null && now < readyAt) {
            return InteractionResult.FAIL; // кулдаун, молча
        }

        if (SoulCounter.get(sp) < SoulCounter.COST) {
            return InteractionResult.FAIL; // не хватает душ, молча
        }

        GlobalPos death = DeathPoint.get(sp);
        if (death == null) {
            return InteractionResult.FAIL;
        }

        ServerLevel target = sp.level().getServer().getLevel(death.dimension());
        if (target == null) {
            return InteractionResult.FAIL;
        }

        sp.teleportTo(target,
                death.pos().getX() + 0.5, death.pos().getY(), death.pos().getZ() + 0.5,
                Set.of(), sp.getYRot(), sp.getXRot(), true);

        READY_AT.put(sp.getUUID(), now + COOLDOWN_SECONDS * 20);
        SoulCounter.spend(sp, SoulCounter.COST);
        SoulCounter.show(sp);

        if (CONSUME_ON_USE) {
            player.getItemInHand(hand).shrink(1);
        }
        return InteractionResult.SUCCESS_SERVER;
    }
}
