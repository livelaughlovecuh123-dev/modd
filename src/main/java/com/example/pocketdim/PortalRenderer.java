package com.example.pocketdim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** A rippling, swirling energy surface inside a ring of floating rocks. */
public class PortalRenderer extends EntityRenderer<PortalEntity> {
    private static final ResourceLocation ENERGY = PocketMod.id("textures/entity/energy.png");
    private static final ResourceLocation ROCK =
            ResourceLocation.withDefaultNamespace("textures/block/deepslate.png");
    private static final int SEGMENTS = 48, RINGS = 14, STONES = 26;
    private static final float TAU = (float) (Math.PI * 2);

    public PortalRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(PortalEntity portal, float yaw, float partial, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        float open = portal.openAmount(partial);
        if (open <= 0.01f) return;
        float time = portal.tickCount + partial;
        int kind = portal.kind();

        pose.pushPose();
        pose.translate(0, 1.35, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-portal.getYRot()));

        // Rocks first: they fly in from outside and are lit by the world around them.
        VertexConsumer rock = buffers.getBuffer(RenderType.entityCutoutNoCull(ROCK));
        float gathered = Math.min(1f, open);
        float spread = 1f + (1f - gathered) * 1.5f;
        for (int i = 0; i < STONES; i++) {
            float a = TAU * i / STONES;
            float bob = sin(time * 0.08f + i * 1.7f) * 0.03f;
            float size = (0.11f + 0.05f * (float) Math.abs(Math.sin(i * 12.9))) * gathered;
            pose.pushPose();
            pose.translate(cos(a) * 1.0f * spread, sin(a) * 1.38f * spread + bob, sin(i * 4.3f) * 0.07f);
            pose.mulPose(Axis.ZP.rotationDegrees(i * 47 + sin(time * 0.03f + i) * 8));
            pose.mulPose(Axis.XP.rotationDegrees(i * 31));
            cube(rock, pose.last(), size, light);
            pose.popPose();
        }

        pose.scale(open, open, open);
        VertexConsumer surface = buffers.getBuffer(RenderType.entityTranslucentEmissive(ENERGY));
        disc(surface, pose.last(), time, 0f, 1f, 1f, 255, kind);

        // Additive layers, counter-swirling at different depths, give a sense of depth.
        VertexConsumer glow = buffers.getBuffer(RenderType.eyes(ENERGY));
        disc(glow, pose.last(), -time * 0.7f, 0.06f, 0.92f, 1.7f, 120, kind);
        disc(glow, pose.last(), -time * 0.7f, -0.06f, 0.92f, 1.7f, 120, kind);
        disc(glow, pose.last(), time * 1.8f, 0.11f, 0.6f, 2.4f, 90, kind);
        disc(glow, pose.last(), time * 1.8f, -0.11f, 0.6f, 2.4f, 90, kind);

        pose.popPose();
        super.render(portal, yaw, partial, pose, buffers, light);
    }

    private static void disc(VertexConsumer out, PoseStack.Pose pose, float time, float z,
                             float size, float zoom, int alpha, int kind) {
        for (int ring = 0; ring < RINGS; ring++) {
            float inner = (float) ring / RINGS, outer = (float) (ring + 1) / RINGS;
            for (int i = 0; i < SEGMENTS; i++) {
                float a = TAU * i / SEGMENTS, b = TAU * (i + 1) / SEGMENTS;
                // both windings, so it shows from the front and the back
                float[][] quad = {{inner, a}, {outer, a}, {outer, b}, {inner, b}};
                for (int k = 0; k < 4; k++) point(out, pose, quad[k], time, z, size, zoom, alpha, kind);
                for (int k = 3; k >= 0; k--) point(out, pose, quad[k], time, z, size, zoom, alpha, kind);
            }
        }
    }

    private static void point(VertexConsumer out, PoseStack.Pose pose, float[] p, float time, float z,
                              float size, float zoom, int alpha, int kind) {
        float r = p[0], a = p[1];
        // ragged, flickering edge
        float wobble = 1f + r * r * (0.04f * sin(a * 7 + time * 0.3f) + 0.03f * sin(a * 13 - time * 0.45f));
        float x = cos(a) * r * 0.9f * size * wobble;
        float y = sin(a) * r * 1.27f * size * wobble;
        // ripples that travel outward like water
        float depth = z + sin(r * 16f - time * 0.35f) * 0.045f * (1f - r);
        // the texture twists harder toward the middle, like a whirlpool
        float twist = a + (1f - r) * 3.5f + time * 0.035f;
        float u = 0.5f + cos(twist) * r * 0.5f * zoom;
        float v = 0.5f + sin(twist) * r * 0.5f * zoom - time * 0.002f;
        // dark centre, bright rim
        int red = (int) (60 + 180 * r * r);
        int green = (int) (30 + 130 * r * r * r);
        int blue = (int) (130 + 125 * r);
        if (kind == 1) { // heaven: white gold
            red = 255; green = (int) (200 + 55 * (1 - r)); blue = (int) (110 + 140 * (1 - r));
        } else if (kind == 2) { // hell: black heart, burning rim
            red = (int) (60 + 195 * r); green = (int) (110 * r * r * r); blue = 10;
        }
        out.addVertex(pose.pose(), x, y, depth).setColor(red, green, blue, alpha).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0, 1, 0);
    }

    private static void cube(VertexConsumer out, PoseStack.Pose pose, float s, int light) {
        float[][] faces = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        float[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (float[] n : faces) {
            for (float[] c : corners) {
                float x = n[0] != 0 ? n[0] : c[0];
                float y = n[1] != 0 ? n[1] : (n[0] != 0 ? c[0] : c[1]);
                float z = n[2] != 0 ? n[2] : c[1];
                out.addVertex(pose.pose(), x * s, y * s, z * s).setColor(255, 255, 255, 255)
                        .setUv((c[0] + 1) / 2, (c[1] + 1) / 2)
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                        .setNormal(pose, n[0], n[1], n[2]);
            }
        }
    }

    private static float cos(float a) { return (float) Math.cos(a); }
    private static float sin(float a) { return (float) Math.sin(a); }

    @Override
    public ResourceLocation getTextureLocation(PortalEntity portal) {
        return ENERGY;
    }
}
