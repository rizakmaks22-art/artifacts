package com.example.cursedfruits;

import eu.pb4.polymer.resourcepack.api.PolymerResourcePackUtils;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;

public class CursedFruits implements ModInitializer {
    public static final String MOD_ID = "cursedfruits";

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        // Подключаем assets/cursedfruits в ресурспак Polymer (текстуры + картинка BOOM)
        PolymerResourcePackUtils.addModAssets(MOD_ID);

        ModItems.init();
        DeathPoint.init();
        SoulCounter.init();
        FreezeManager.init();
        LemonManager.init();
    }
}
