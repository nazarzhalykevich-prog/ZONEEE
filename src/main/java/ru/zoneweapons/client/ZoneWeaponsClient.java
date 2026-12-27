package ru.zoneweapons.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;
import ru.zoneweapons.net.Packets;
import ru.zoneweapons.registry.ModItems;
import ru.zoneweapons.weapon.WeaponItem;

public class ZoneWeaponsClient implements ClientModInitializer {
    private static boolean triggerDown;

    @Override
    public void onInitializeClient() {
        KeyBinding reload = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.zoneweapons.reload", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "category.zoneweapons"));
        KeyBinding inspect = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.zoneweapons.inspect", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "category.zoneweapons"));

        BuiltinItemRendererRegistry.INSTANCE.register(ModItems.POLOZ9, new WeaponRenderer());
        WorldRenderEvents.AFTER_ENTITIES.register(WorldEffects::render);
        HudRenderCallback.EVENT.register((context, tickDelta) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.options.hudHidden) {
                return;
            }
            ItemStack stack = client.player.getMainHandStack();
            if (stack.getItem() instanceof WeaponItem weapon) {
                Text text = ClientState.reloadLeft > 0
                        ? Text.translatable("hud.zoneweapons.reloading")
                        : Text.translatable("hud.zoneweapons.ammo", WeaponItem.getAmmo(stack),
                        weapon.spec().magazineSize(),
                        client.player.getInventory().count(weapon.ammoItem()));
                int x = context.getScaledWindowWidth() - client.textRenderer.getWidth(text) - 10;
                context.drawTextWithShadow(client.textRenderer, text, x,
                        context.getScaledWindowHeight() - 30, 0xE8D9A0);
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.world == null) {
                return;
            }
            boolean holding = client.player.getMainHandStack().getItem() instanceof WeaponItem;
            boolean down = holding && client.currentScreen == null && client.options.useKey.isPressed();
            if (down != triggerDown) {
                triggerDown = down;
                PacketByteBuf buf = PacketByteBufs.create();
                buf.writeBoolean(down);
                ClientPlayNetworking.send(Packets.TRIGGER, buf);
            }
            while (reload.wasPressed()) {
                if (holding) {
                    ClientPlayNetworking.send(Packets.RELOAD, PacketByteBufs.create());
                }
            }
            while (inspect.wasPressed()) {
                if (holding && ClientState.reloadLeft == 0) {
                    ClientState.inspectLeft = ClientState.INSPECT_TICKS;
                }
            }
            ClientState.tick(client);
            if (!client.isPaused()) {
                WorldEffects.tick(client.world);
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(Packets.SHOT, (client, handler, buf, sender) -> {
            int shooterId = buf.readVarInt();
            client.execute(() -> {
                if (client.world == null || client.player == null) {
                    return;
                }
                Entity shooter = client.world.getEntityById(shooterId);
                if (shooter == null) {
                    return;
                }
                WorldEffects.ejectCasing(shooter);
                if (shooter == client.player) {
                    ClientState.onShot(client.player);
                }
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(Packets.RELOAD_STATE, (client, handler, buf, sender) -> {
            int ticks = buf.readVarInt();
            client.execute(() -> {
                ClientState.reloadLeft = ticks;
                ClientState.reloadTotal = Math.max(1, ticks);
                ClientState.inspectLeft = 0;
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(Packets.IMPACT, (client, handler, buf, sender) -> {
            Vec3d pos = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
            Direction side = buf.readEnumConstant(Direction.class);
            client.execute(() -> WorldEffects.addHole(pos, side));
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            triggerDown = false;
            ClientState.reset();
            WorldEffects.clear();
        });
    }
}
