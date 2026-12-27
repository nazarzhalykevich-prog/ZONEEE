package ru.zoneweapons.weapon;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import ru.zoneweapons.net.ServerNetworking;
import ru.zoneweapons.registry.ModSounds;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Единственный источник истины о стрельбе и перезарядке: только сервер. */
public final class WeaponController {
    private static final class State {
        boolean trigger;
        boolean shotQueued;
        boolean emptyClicked;
        int cooldown;
        int reload;
        int slot = -1;
        WeaponItem weapon;
        float heat;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server ->
                server.getPlayerManager().getPlayerList().forEach(WeaponController::tick));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                STATES.remove(handler.player.getUuid()));
    }

    private static State state(ServerPlayerEntity player) {
        return STATES.computeIfAbsent(player.getUuid(), id -> new State());
    }

    public static void setTrigger(ServerPlayerEntity player, boolean down) {
        State s = state(player);
        if (down && !s.trigger) {
            // Короткий клик не должен теряться, даже если отпускание пришло в том же тике.
            s.shotQueued = true;
            s.emptyClicked = false;
        }
        s.trigger = down;
    }

    public static void startReload(ServerPlayerEntity player) {
        State s = state(player);
        ItemStack stack = player.getMainHandStack();
        if (!(stack.getItem() instanceof WeaponItem weapon) || s.reload > 0 || s.cooldown > 0
                || !player.isAlive() || player.isSpectator()) {
            return;
        }
        if (WeaponItem.getAmmo(stack) >= weapon.spec().magazineSize()) {
            return;
        }
        if (!player.isCreative() && player.getInventory().count(weapon.ammoItem()) == 0) {
            return;
        }
        s.weapon = weapon;
        s.slot = player.getInventory().selectedSlot;
        s.reload = weapon.spec().reloadTicks();
        play(player, ModSounds.RELOAD, 0.6f);
        ServerNetworking.sendReload(player, s.reload);
    }

    private static void tick(ServerPlayerEntity player) {
        State s = state(player);
        ItemStack stack = player.getMainHandStack();
        WeaponItem held = stack.getItem() instanceof WeaponItem w && player.isAlive() && !player.isSpectator()
                ? w : null;
        int slot = player.getInventory().selectedSlot;

        if (held != s.weapon || (held != null && slot != s.slot)) {
            if (s.reload > 0) {
                s.reload = 0;
                ServerNetworking.sendReload(player, 0);
            }
            if (s.weapon != null) {
                play(player, ModSounds.HOLSTER, 0.7f);
            }
            if (held != null) {
                play(player, ModSounds.DRAW, 0.8f);
                s.cooldown = held.spec().drawTicks();
            }
            s.weapon = held;
            s.slot = slot;
            s.heat = 0;
            s.shotQueued = false;
        }
        if (held == null) {
            return;
        }

        s.heat = Math.max(0, s.heat - 0.12f);
        if (s.cooldown > 0) {
            s.cooldown--;
        }
        if (s.reload > 0) {
            tickReload(player, stack, held, s);
            s.shotQueued = false;
            return;
        }
        if ((s.trigger || s.shotQueued) && s.cooldown == 0) {
            s.shotQueued = false;
            int ammo = WeaponItem.getAmmo(stack);
            if (ammo <= 0) {
                if (!s.emptyClicked) {
                    play(player, ModSounds.EMPTY, 1.0f);
                    s.emptyClicked = true;
                }
                return;
            }
            WeaponItem.setAmmo(stack, ammo - 1);
            s.cooldown = held.spec().fireIntervalTicks();
            Ballistics.fire(player, held.spec(), s.heat);
            s.heat = Math.min(held.spec().maxSpread(), s.heat + held.spec().spreadPerShot());
            ServerNetworking.sendShot(player);
        }
    }

    private static void tickReload(ServerPlayerEntity player, ItemStack stack, WeaponItem weapon, State s) {
        int total = weapon.spec().reloadTicks();
        int elapsed = total - s.reload;
        if (elapsed == total / 8) {
            play(player, ModSounds.MAG_OUT, 1.0f);
        } else if (elapsed == total * 6 / 10) {
            play(player, ModSounds.MAG_IN, 1.0f);
        } else if (elapsed == total * 8 / 10) {
            play(player, ModSounds.BOLT, 1.0f);
        }
        if (--s.reload > 0) {
            return;
        }
        int loaded = WeaponItem.getAmmo(stack);
        int need = weapon.spec().magazineSize() - loaded;
        if (!player.isCreative()) {
            int taken = 0;
            for (int i = 0; i < player.getInventory().size() && taken < need; i++) {
                ItemStack ammo = player.getInventory().getStack(i);
                if (ammo.isOf(weapon.ammoItem())) {
                    int n = Math.min(need - taken, ammo.getCount());
                    ammo.decrement(n);
                    taken += n;
                }
            }
            need = taken;
        }
        WeaponItem.setAmmo(stack, loaded + need);
    }

    private static void play(ServerPlayerEntity player, SoundEvent sound, float volume) {
        player.getWorld().playSound(null, player.getX(), player.getEyeY(), player.getZ(),
                sound, SoundCategory.PLAYERS, volume, 1.0f);
    }

    private WeaponController() {
    }
}
