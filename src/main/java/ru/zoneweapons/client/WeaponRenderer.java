package ru.zoneweapons.client;

import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import ru.zoneweapons.ZoneWeapons;

/**
 * 3D-модель «Полоза-9» из отдельных деталей. Ствол смотрит в -Z.
 * Материалы: 0 сталь, 1 воронёная сталь, 2 полимер, 3 дерево.
 */
public class WeaponRenderer implements BuiltinItemRendererRegistry.DynamicItemRenderer {
    private static final Identifier TEXTURE = ZoneWeapons.id("textures/entity/poloz9.png");
    private static final Identifier FLASH = ZoneWeapons.id("textures/entity/flash.png");

    // {материал, x1, y1, z1, x2, y2, z2}
    private static final float[][] BODY = {
            {1, 6.8f, 8, 4, 9.2f, 10.6f, 13},        // ствольная коробка
            {0, 7.2f, 10.6f, 4.5f, 8.8f, 11, 12.5f}, // крышка
            {3, 6.6f, 7.4f, 0.5f, 9.4f, 9.4f, 4.5f}, // деревянное цевьё
            {0, 6.9f, 7.2f, 8, 9.1f, 8, 11},         // спусковая коробка
            {1, 7.6f, 5.8f, 8.2f, 8.4f, 6.2f, 10.8f},// скоба
            {1, 7.6f, 6, 8, 8.4f, 7.4f, 8.4f},
            {0, 7.8f, 6.2f, 9.2f, 8.2f, 7.2f, 9.6f}, // спусковой крючок
            {1, 7.3f, 11, 11.2f, 8.7f, 12.2f, 12},   // целик
    };
    private static final float[][] BARREL = {
            {0, 7.3f, 8.8f, -1, 8.7f, 10.2f, 4.5f},
            {1, 7.1f, 8.6f, -2.5f, 8.9f, 10.4f, -1}, // дульный тормоз
            {1, 7.7f, 10.2f, 0, 8.3f, 12.2f, 0.7f},  // мушка
            {0, 7.4f, 10.4f, 0.5f, 8.6f, 11, 5},     // газовая трубка
    };
    private static final float[][] GRIP = {
            {2, 7, 5.6f, 10.8f, 9, 7.2f, 12.6f},
            {2, 7, 3.8f, 11.4f, 9, 5.6f, 13.2f},
    };
    private static final float[][] STOCK = {
            {0, 7.6f, 9.4f, 13, 8.4f, 10.2f, 18},
            {0, 7.6f, 7, 16.5f, 8.4f, 7.8f, 18},
            {2, 7.2f, 6, 18, 8.8f, 10.6f, 19},
    };
    private static final float[][] MAGAZINE = {
            {1, 7.2f, 4.6f, 5.4f, 8.8f, 7.4f, 7.6f},
            {1, 7.2f, 2.2f, 4.8f, 8.8f, 4.6f, 7},
            {0, 7, 1.6f, 4.6f, 9, 2.2f, 7},
    };
    private static final float[][] BOLT = {
            {0, 9.2f, 9.4f, 6, 9.4f, 10.2f, 9},
            {1, 9.4f, 9.5f, 6.4f, 10.4f, 10.1f, 7.2f}, // рукоять затвора
    };

    @Override
    public void render(ItemStack stack, ModelTransformationMode mode, MatrixStack matrices,
                       VertexConsumerProvider consumers, int light, int overlay) {
        MinecraftClient client = MinecraftClient.getInstance();
        // Сравниваем руку и предмет, а не объект стака: после синхронизации NBT объект меняется.
        boolean own = client.player != null
                && mode == (client.player.getMainArm() == Arm.RIGHT
                ? ModelTransformationMode.FIRST_PERSON_RIGHT_HAND : ModelTransformationMode.FIRST_PERSON_LEFT_HAND)
                && client.player.getMainHandStack().isOf(stack.getItem());
        float delta = client.getTickDelta();

        float magDrop = 0;
        float boltBack = 0;
        float kick = 0;

        matrices.push();
        if (own) {
            if (ClientState.drawLeft > 0) {
                float t = (ClientState.drawLeft - delta) / ClientState.drawTotal;
                t = MathHelper.clamp(t, 0, 1);
                matrices.translate(0, -0.6f * t, 0);
                rotate(matrices, -50 * t, 0, 0);
            }
            if (ClientState.reloadLeft > 0) {
                float p = MathHelper.clamp(1 - (ClientState.reloadLeft - delta) / ClientState.reloadTotal, 0, 1);
                float tilt = Math.min(1, Math.min(p, 1 - p) * 6);
                rotate(matrices, 10 * tilt, 0, 35 * tilt);
                magDrop = 12 * MathHelper.clamp(Math.min((p - 0.12f) * 5, (0.62f - p) * 5), 0, 1);
                boltBack = 3 * MathHelper.clamp(Math.min((p - 0.74f) * 14, (0.9f - p) * 14), 0, 1);
            } else if (ClientState.inspectLeft > 0) {
                float p = 1 - (ClientState.inspectLeft - delta) / ClientState.INSPECT_TICKS;
                float ease = MathHelper.clamp(Math.min(p, 1 - p) * 4, 0, 1);
                rotate(matrices, 15 * ease, MathHelper.sin(p * MathHelper.TAU) * 55 * ease, 25 * ease);
            }
            if (ClientState.shotTicks > 0) {
                kick = MathHelper.clamp((ClientState.shotTicks - delta) / 2, 0, 1);
                matrices.translate(0, 0, 0.08f * kick);
                rotate(matrices, 3 * kick, 0, 0);
                boltBack = 3 * kick;
            }
        }

        VertexConsumer vc = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(TEXTURE));
        part(matrices, vc, light, overlay, BODY, 0, 0);
        part(matrices, vc, light, overlay, BARREL, 0, 0);
        part(matrices, vc, light, overlay, GRIP, 0, 0);
        part(matrices, vc, light, overlay, STOCK, 0, 0);
        part(matrices, vc, light, overlay, MAGAZINE, -magDrop, 0);
        part(matrices, vc, light, overlay, BOLT, 0, boltBack);

        if (own && kick > 0) {
            VertexConsumer flash = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(FLASH));
            int full = LightmapTextureManager.MAX_LIGHT_COORDINATE;
            Boxes.draw(matrices, flash, full, overlay, 0, 6, 9.45f, -6, 10, 9.55f, -2.5f);
            Boxes.draw(matrices, flash, full, overlay, 0, 7.95f, 7.5f, -6, 8.05f, 11.5f, -2.5f);
        }
        matrices.pop();
    }

    /** Поворот вокруг центра модели. */
    private static void rotate(MatrixStack matrices, float x, float y, float z) {
        matrices.translate(0.5f, 0.5f, 0.5f);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(x));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(y));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(z));
        matrices.translate(-0.5f, -0.5f, -0.5f);
    }

    private static void part(MatrixStack matrices, VertexConsumer vc, int light, int overlay,
                             float[][] boxes, float dy, float dz) {
        for (float[] b : boxes) {
            Boxes.draw(matrices, vc, light, overlay, (int) b[0],
                    b[1], b[2] + dy, b[3] + dz, b[4], b[5] + dy, b[6] + dz);
        }
    }
}
