package ru.zoneweapons.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import ru.zoneweapons.ZoneWeapons;

import java.util.ArrayDeque;
import java.util.Deque;

/** Следы от пуль и вылетающие гильзы (только визуальные). */
public final class WorldEffects {
    private static final Identifier HOLE = ZoneWeapons.id("textures/entity/bullet_hole.png");
    private static final Identifier BRASS = ZoneWeapons.id("textures/entity/brass.png");

    private static final class Hole {
        final Vec3d pos;
        final Direction side;
        int age;

        Hole(Vec3d pos, Direction side) {
            this.pos = pos;
            this.side = side;
        }
    }

    private static final class Casing {
        Vec3d prev;
        Vec3d pos;
        Vec3d velocity;
        int age;

        Casing(Vec3d pos, Vec3d velocity) {
            this.prev = pos;
            this.pos = pos;
            this.velocity = velocity;
        }
    }

    private static final Deque<Hole> HOLES = new ArrayDeque<>();
    private static final Deque<Casing> CASINGS = new ArrayDeque<>();

    static void addHole(Vec3d pos, Direction side) {
        HOLES.add(new Hole(pos, side));
        while (HOLES.size() > 200) {
            HOLES.removeFirst();
        }
    }

    static void ejectCasing(Entity shooter) {
        Vec3d look = shooter.getRotationVec(1.0f);
        Vec3d right = look.crossProduct(new Vec3d(0, 1, 0)).normalize();
        Vec3d pos = shooter.getEyePos().add(look.multiply(0.45)).add(right.multiply(0.25)).add(0, -0.2, 0);
        CASINGS.add(new Casing(pos, right.multiply(0.14).add(0, 0.13, 0).add(shooter.getVelocity())));
        while (CASINGS.size() > 100) {
            CASINGS.removeFirst();
        }
    }

    static void tick(ClientWorld world) {
        HOLES.removeIf(h -> ++h.age > 600
                || world.getBlockState(BlockPos.ofFloored(h.pos.subtract(Vec3d.of(h.side.getVector()).multiply(0.01))))
                .isAir());
        CASINGS.removeIf(c -> ++c.age > 60);
        for (Casing c : CASINGS) {
            c.prev = c.pos;
            Vec3d next = c.pos.add(c.velocity);
            if (world.getBlockState(BlockPos.ofFloored(next)).isSolid()) {
                c.velocity = Vec3d.ZERO;
            } else {
                c.pos = next;
                c.velocity = c.velocity.add(0, -0.04, 0);
            }
        }
    }

    static void clear() {
        HOLES.clear();
        CASINGS.clear();
    }

    static void render(WorldRenderContext context) {
        VertexConsumerProvider consumers = context.consumers();
        if (consumers == null) {
            return;
        }
        MatrixStack matrices = context.matrixStack();
        Vec3d camera = context.camera().getPos();

        VertexConsumer vc = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(HOLE));
        for (Hole h : HOLES) {
            Vec3d out = Vec3d.of(h.side.getVector());
            Vec3d p = h.pos.add(out.multiply(0.005));
            int light = WorldRenderer.getLightmapCoordinates(context.world(), BlockPos.ofFloored(p));
            matrices.push();
            matrices.translate(p.x - camera.x, p.y - camera.y, p.z - camera.z);
            float tx = h.side.getAxis() == Direction.Axis.X ? 0.05f : 1.3f;
            float ty = h.side.getAxis() == Direction.Axis.Y ? 0.05f : 1.3f;
            float tz = h.side.getAxis() == Direction.Axis.Z ? 0.05f : 1.3f;
            Boxes.draw(matrices, vc, light, OverlayTexture.DEFAULT_UV, 0,
                    -tx / 2, -ty / 2, -tz / 2, tx / 2, ty / 2, tz / 2);
            matrices.pop();
        }

        vc = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(BRASS));
        for (Casing c : CASINGS) {
            Vec3d p = c.prev.lerp(c.pos, context.tickDelta());
            int light = WorldRenderer.getLightmapCoordinates(context.world(), BlockPos.ofFloored(p));
            matrices.push();
            matrices.translate(p.x - camera.x, p.y - camera.y, p.z - camera.z);
            if (c.velocity != Vec3d.ZERO) {
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(c.age * 40f));
            }
            Boxes.draw(matrices, vc, light, OverlayTexture.DEFAULT_UV, 0,
                    -0.25f, -0.25f, -0.6f, 0.25f, 0.25f, 0.6f);
            matrices.pop();
        }
    }

    private WorldEffects() {
    }
}
