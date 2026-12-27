package ru.zoneweapons.net;

import net.minecraft.util.Identifier;
import ru.zoneweapons.ZoneWeapons;

public final class Packets {
    public static final Identifier TRIGGER = ZoneWeapons.id("trigger");
    public static final Identifier RELOAD = ZoneWeapons.id("reload");
    public static final Identifier SHOT = ZoneWeapons.id("shot");
    public static final Identifier RELOAD_STATE = ZoneWeapons.id("reload_state");
    public static final Identifier IMPACT = ZoneWeapons.id("impact");

    private Packets() {
    }
}
