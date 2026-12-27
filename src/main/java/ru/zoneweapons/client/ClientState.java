package ru.zoneweapons.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import ru.zoneweapons.weapon.WeaponItem;
import ru.zoneweapons.weapon.WeaponSpec;

/** Состояние анимаций своего оружия. На игровую логику не влияет. */
public final class ClientState {
    public static final int INSPECT_TICKS = 50;

    public static int reloadLeft;
    public static int reloadTotal = 1;
    public static int inspectLeft;
    public static int drawLeft;
    public static int drawTotal = 1;
    public static int shotTicks;
    private static float recoilToReturn;
    private static int lastSlot = -1;
    private static boolean wasHolding;

    public static void onShot(ClientPlayerEntity player) {
        shotTicks = 2;
        inspectLeft = 0;
        if (player.getMainHandStack().getItem() instanceof WeaponItem weapon) {
            WeaponSpec spec = weapon.spec();
            float kick = spec.recoilPitch() * (player.isSneaking() ? 0.65f : 1.0f);
            player.setPitch(Math.max(-90.0f, player.getPitch() - kick));
            player.setYaw(player.getYaw() + (player.getRandom().nextFloat() - 0.5f) * 2 * spec.recoilYaw());
            recoilToReturn += kick * 0.5f;
        }
    }

    static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        WeaponItem weapon = player.getMainHandStack().getItem() instanceof WeaponItem w ? w : null;
        int slot = player.getInventory().selectedSlot;
        if (weapon != null && (!wasHolding || slot != lastSlot)) {
            drawTotal = weapon.spec().drawTicks();
            drawLeft = drawTotal;
            inspectLeft = 0;
        }
        wasHolding = weapon != null;
        lastSlot = slot;

        if (recoilToReturn > 0.01f) {
            float step = recoilToReturn * 0.3f;
            player.setPitch(Math.min(90.0f, player.getPitch() + step));
            recoilToReturn -= step;
        }
        if (reloadLeft > 0) reloadLeft--;
        if (inspectLeft > 0) inspectLeft--;
        if (drawLeft > 0) drawLeft--;
        if (shotTicks > 0) shotTicks--;
    }

    static void reset() {
        reloadLeft = inspectLeft = drawLeft = shotTicks = 0;
        recoilToReturn = 0;
        wasHolding = false;
    }

    private ClientState() {
    }
}
