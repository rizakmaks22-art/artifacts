package com.example.cursedfruits;

import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;

/**
 * Предметы НЕ добавлены ни в одну вкладку креатива -> получать только командой:
 *   /give @s cursedfruits:tomato
 *   /give @s cursedfruits:lemon
 *   /give @s cursedfruits:soul_lantern
 */
public final class ModItems {
    public static final Item TOMATO = register("tomato", s -> new TomatoItem(
            s.food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3f).alwaysEdible().build())));

    public static final Item LEMON = register("lemon", s -> new LemonItem(
            s.food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.1f).alwaysEdible().build())));

    public static final Item SOUL_LANTERN = register("soul_lantern", s -> new SoulLanternItem(s.stacksTo(1)));

    private static <T extends Item> T register(String name, Function<Item.Properties, T> factory) {
        Identifier id = CursedFruits.id(name);
        Item.Properties props = new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id));
        return Registry.register(BuiltInRegistries.ITEM, id, factory.apply(props));
    }

    public static void init() {
        // статические поля регистрируются при загрузке класса
    }
}
