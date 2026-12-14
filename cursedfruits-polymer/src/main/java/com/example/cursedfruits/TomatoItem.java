package com.example.cursedfruits;

import eu.pb4.polymer.core.api.item.SimplePolymerItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public class TomatoItem extends SimplePolymerItem {
    /** 5 минут = 6000 тиков */
    public static final int FREEZE_TICKS = 5 * 60 * 20;

    public TomatoItem(Item.Properties settings) {
        // клиент видит яблоко с кастомной моделью cursedfruits:tomato
        super(settings, Items.APPLE, true);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (entity instanceof ServerPlayer player) {
            FreezeManager.freeze(player, FREEZE_TICKS);
        }
        return result;
    }
}
