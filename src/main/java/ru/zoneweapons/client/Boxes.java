package ru.zoneweapons.client;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Рисует параллелепипед; координаты в пикселях (1/16 блока). */
public final class Boxes {
    /** Текстура-палитра разделена на 4 горизонтальных материала по 16 строк. */
    public static void draw(MatrixStack matrices, VertexConsumer vc, int light, int overlay, int material,
                            float x1, float y1, float z1, float x2, float y2, float z2) {
        Matrix4f m = matrices.peek().getPositionMatrix();
        Matrix3f n = matrices.peek().getNormalMatrix();
        x1 /= 16; y1 /= 16; z1 /= 16; x2 /= 16; y2 /= 16; z2 /= 16;
        float v1 = material / 4f + 0.01f;
        float v2 = (material + 1) / 4f - 0.01f;
        float lenX = Math.min(1f, (x2 - x1));
        float lenZ = Math.min(1f, (z2 - z1));

        quad(vc, m, n, light, overlay, v1, v2, lenZ, -1, 0, 0,
                x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1);
        quad(vc, m, n, light, overlay, v1, v2, lenZ, 1, 0, 0,
                x2, y1, z2, x2, y1, z1, x2, y2, z1, x2, y2, z2);
        quad(vc, m, n, light, overlay, v1, v2, lenX, 0, -1, 0,
                x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2);
        quad(vc, m, n, light, overlay, v1, v2, lenX, 0, 1, 0,
                x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1);
        quad(vc, m, n, light, overlay, v1, v2, lenX, 0, 0, -1,
                x2, y1, z1, x1, y1, z1, x1, y2, z1, x2, y2, z1);
        quad(vc, m, n, light, overlay, v1, v2, lenX, 0, 0, 1,
                x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f n, int light, int overlay,
                             float v1, float v2, float u, float nx, float ny, float nz, float... p) {
        float[] us = {0, u, u, 0};
        float[] vs = {v2, v2, v1, v1};
        for (int i = 0; i < 4; i++) {
            vc.vertex(m, p[i * 3], p[i * 3 + 1], p[i * 3 + 2])
                    .color(255, 255, 255, 255)
                    .texture(us[i], vs[i])
                    .overlay(overlay)
                    .light(light)
                    .normal(n, nx, ny, nz)
                    .next();
        }
    }

    private Boxes() {
    }
}
