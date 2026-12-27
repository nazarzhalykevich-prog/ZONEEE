package ru.zoneweapons.registry;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import ru.zoneweapons.ZoneWeapons;
import ru.zoneweapons.weapon.WeaponItem;
import ru.zoneweapons.weapon.WeaponSpec;

public final class ModItems {
    public static final Item AMMO_9X19 = register("ammo_9x19", new Item(new Item.Settings()));
    public static final WeaponItem POLOZ9 = register("poloz9",
            new WeaponItem(WeaponSpec.POLOZ9, AMMO_9X19, new Item.Settings().maxCount(1)));

    private static <T extends Item> T register(String name, T item) {
        return Registry.register(Registries.ITEM, ZoneWeapons.id(name), item);
    }

    public static void init() {
        ItemGroup group = FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.zoneweapons"))
                .icon(() -> new ItemStack(POLOZ9))
                .entries((context, entries) -> {
                    entries.add(POLOZ9);
                    entries.add(AMMO_9X19);
                })
                .build();
        Registry.register(Registries.ITEM_GROUP, ZoneWeapons.id("weapons"), group);
    }

    private ModItems() {
    }
}
