package ru.zoneweapons.net;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import ru.zoneweapons.weapon.WeaponController;

public final class ServerNetworking {
    public static void init() {
        ServerPlayNetworking.registerGlobalReceiver(Packets.TRIGGER, (server, player, handler, buf, sender) -> {
            boolean down = buf.readBoolean();
            server.execute(() -> WeaponController.setTrigger(player, down));
        });
        ServerPlayNetworking.registerGlobalReceiver(Packets.RELOAD, (server, player, handler, buf, sender) ->
                server.execute(() -> WeaponController.startReload(player)));
    }

    /** Стрелку и всем, кто его видит: вспышка и гильза; стрелку ещё и отдача. */
    public static void sendShot(ServerPlayerEntity shooter) {
        send(shooter, shooter);
        for (ServerPlayerEntity other : PlayerLookup.tracking(shooter)) {
            if (other != shooter) {
                send(other, shooter);
            }
        }
    }

    private static void send(ServerPlayerEntity to, ServerPlayerEntity shooter) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(shooter.getId());
        ServerPlayNetworking.send(to, Packets.SHOT, buf);
    }

    public static void sendReload(ServerPlayerEntity player, int ticks) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(ticks);
        ServerPlayNetworking.send(player, Packets.RELOAD_STATE, buf);
    }

    public static void sendImpact(ServerWorld world, Vec3d pos, Direction side) {
        for (ServerPlayerEntity player : PlayerLookup.around(world, pos, 64.0)) {
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeDouble(pos.x);
            buf.writeDouble(pos.y);
            buf.writeDouble(pos.z);
            buf.writeEnumConstant(side);
            ServerPlayNetworking.send(player, Packets.IMPACT, buf);
        }
    }

    private ServerNetworking() {
    }
}
