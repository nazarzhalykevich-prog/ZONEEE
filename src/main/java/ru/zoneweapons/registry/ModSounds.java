package ru.zoneweapons.registry;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import ru.zoneweapons.ZoneWeapons;

public final class ModSounds {
    public static final SoundEvent SHOT = register("weapon.shot");
    public static final SoundEvent RELOAD = register("weapon.reload");
    public static final SoundEvent MAG_OUT = register("weapon.mag_out");
    public static final SoundEvent MAG_IN = register("weapon.mag_in");
    public static final SoundEvent BOLT = register("weapon.bolt");
    public static final SoundEvent EMPTY = register("weapon.empty");
    public static final SoundEvent DRAW = register("weapon.draw");
    public static final SoundEvent HOLSTER = register("weapon.holster");

    public static final SoundEvent IMPACT_METAL = register("impact.metal");
    public static final SoundEvent IMPACT_WOOD = register("impact.wood");
    public static final SoundEvent IMPACT_STONE = register("impact.stone");
    public static final SoundEvent IMPACT_GLASS = register("impact.glass");
    public static final SoundEvent IMPACT_SOFT = register("impact.soft");
    public static final SoundEvent IMPACT_FLESH = register("impact.flesh");

    private static SoundEvent register(String name) {
        Identifier id = ZoneWeapons.id(name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    public static void init() {
        // Обращение к классу выполняет статическую регистрацию.
    }

    private ModSounds() {
    }
}
