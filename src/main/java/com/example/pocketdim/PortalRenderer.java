package com.example.pocketdim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/** All geometry is generated in code: dark core, 3D vortex, gyroscope rings, orbiting shards. */
public class PortalRenderer extends EntityRenderer<PortalEntity> {
    private static final int SEGMENTS = 48;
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

        pose.pushPose();
        pose.translate(0, 1.35, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-portal.getYRot()));
        pose.scale(open, open, open);

        // Dark heart of the portal
        VertexConsumer solid = buffers.getBuffer(RenderType.debugQuads());
        Matrix4f m = pose.last().pose();
        for (int i = 0; i < SEGMENTS; i++) {
            float a = TAU * i / SEGMENTS, b = TAU * (i + 1) / SEGMENTS;
            vertex(solid, m, 0, 0, 0, 10, 0, 25, 245);
            vertex(solid, m, 0, 0, 0, 10, 0, 25, 245);
            vertex(solid, m, cos(b) * 0.82f, sin(b) * 1.17f, 0, 45, 5, 90, 220);
            vertex(solid, m, cos(a) * 0.82f, sin(a) * 1.17f, 0, 45, 5, 90, 220);
        }

        VertexConsumer glow = buffers.getBuffer(RenderType.lightning());

        // Vortex: spiral arms that bulge out of both faces
        for (int arm = 0; arm < 6; arm++) {
            for (int side = -1; side <= 1; side += 2) {
                for (int i = 0; i < 24; i++) {
                    float t0 = i / 24f, t1 = (i + 1) / 24f;
                    float a0 = TAU * arm / 6 + t0 * 4f - time * 0.12f;
                    float a1 = TAU * arm / 6 + t1 * 4f - time * 0.12f;
                    float z0 = side * (0.03f + (1 - t0) * (1 - t0) * 0.45f);
                    float z1 = side * (0.03f + (1 - t1) * (1 - t1) * 0.45f);
                    int alpha = (int) (200 * t0) + 30;
                    quad(glow, m,
                            cos(a0) * t0 * 0.8f, sin(a0) * t0 * 1.15f, z0,
                            cos(a1) * t1 * 0.8f, sin(a1) * t1 * 1.15f, z1,
                            cos(a1 + 0.28f) * t1 * 0.8f, sin(a1 + 0.28f) * t1 * 1.15f, z1,
                            cos(a0 + 0.28f) * t0 * 0.8f, sin(a0 + 0.28f) * t0 * 1.15f, z0,
                            150, 60, 255, alpha);
                }
            }
        }

        // Pulsing frame
        float pulse = 1f + 0.025f * sin(time * 0.25f);
        ring(glow, m, 0.82f * pulse, 1.17f * pulse, 0.10f, 0.10f, 190, 100, 255, 230);

        // Two rings tumbling in 3D
        for (int r = 0; r < 2; r++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees((r == 0 ? 1 : -1) * time * 3f));
            pose.mulPose(Axis.XP.rotationDegrees(20 + r * 30));
            ring(glow, pose.last().pose(), 1.02f + r * 0.14f, 1.32f + r * 0.1f, 0.035f, 0.035f,
                    r == 0 ? 80 : 255, r == 0 ? 220 : 90, 255, 180);
            pose.popPose();
        }

        // Orbiting crystal shards
        for (int i = 0; i < 10; i++) {
            float a = TAU * i / 10 + time * 0.05f;
            pose.pushPose();
            pose.translate(cos(a) * 1.1f, sin(a) * 1.4f, sin(a * 3 + time * 0.1f) * 0.25f);
            pose.mulPose(Axis.YP.rotationDegrees(time * 8 + i * 36));
            pose.mulPose(Axis.ZP.rotationDegrees(time * 5));
            ring(glow, pose.last().pose(), 0.05f, 0.09f, 0.04f, 0.05f, 220, 170, 255, 220);
            pose.popPose();
        }
        pose.popPose();
        super.render(portal, yaw, partial, pose, buffers, light);
    }

    /** An elliptical ring with real thickness (front, back, inner and outer walls). */
    private static void ring(VertexConsumer out, Matrix4f m, float rx, float ry, float width, float depth,
                             int r, int g, int b, int alpha) {
        for (int i = 0; i < SEGMENTS; i++) {
            float a = TAU * i / SEGMENTS, n = TAU * (i + 1) / SEGMENTS;
            float c0 = cos(a), s0 = sin(a), c1 = cos(n), s1 = sin(n);
            float ox = rx + width, oy = ry + width, d = depth / 2;
            for (float z : new float[]{-d, d}) {
                quad(out, m, c0 * rx, s0 * ry, z, c0 * ox, s0 * oy, z, c1 * ox, s1 * oy, z,
                        c1 * rx, s1 * ry, z, r, g, b, alpha);
            }
            quad(out, m, c0 * rx, s0 * ry, -d, c1 * rx, s1 * ry, -d, c1 * rx, s1 * ry, d,
                    c0 * rx, s0 * ry, d, r, g, b, alpha);
            quad(out, m, c0 * ox, s0 * oy, -d, c1 * ox, s1 * oy, -d, c1 * ox, s1 * oy, d,
                    c0 * ox, s0 * oy, d, r, g, b, alpha);
        }
    }

    /** Draws both windings so the face is visible from either side. */
    private static void quad(VertexConsumer out, Matrix4f m,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             float x3, float y3, float z3, float x4, float y4, float z4,
                             int r, int g, int b, int a) {
        vertex(out, m, x1, y1, z1, r, g, b, a);
        vertex(out, m, x2, y2, z2, r, g, b, a);
        vertex(out, m, x3, y3, z3, r, g, b, a);
        vertex(out, m, x4, y4, z4, r, g, b, a);
        vertex(out, m, x4, y4, z4, r, g, b, a);
        vertex(out, m, x3, y3, z3, r, g, b, a);
        vertex(out, m, x2, y2, z2, r, g, b, a);
        vertex(out, m, x1, y1, z1, r, g, b, a);
    }

    private static void vertex(VertexConsumer out, Matrix4f m, float x, float y, float z,
                               int r, int g, int b, int a) {
        out.addVertex(m, x, y, z).setColor(r, g, b, a);
    }

    private static float cos(float a) { return (float) Math.cos(a); }
    private static float sin(float a) { return (float) Math.sin(a); }

    @SuppressWarnings("deprecation")
    @Override
    public ResourceLocation getTextureLocation(PortalEntity portal) {
        return TextureAtlas.LOCATION_BLOCKS; // unused: the portal is untextured
    }
}
