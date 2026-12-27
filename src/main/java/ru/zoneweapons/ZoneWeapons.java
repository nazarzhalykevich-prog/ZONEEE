package ru.zoneweapons;

import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;
import ru.zoneweapons.net.ServerNetworking;
import ru.zoneweapons.registry.ModItems;
import ru.zoneweapons.registry.ModSounds;
import ru.zoneweapons.weapon.WeaponController;

public class ZoneWeapons implements ModInitializer {
    public static final String MOD_ID = "zoneweapons";

    public static Identifier id(String path) {
        return new Identifier(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModSounds.init();
        ModItems.init();
        ServerNetworking.init();
        WeaponController.init();
    }
}
