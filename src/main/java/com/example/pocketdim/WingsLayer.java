package com.example.pocketdim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Seraph wings (Isaiah 6: six wings, two by the face, two by the feet, two to fly),
 * full of eyes (Ezekiel 10), with interlocking eyed wheels behind the head.
 * In this model space +Y points down and +Z is behind the player.
 */
public class WingsLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    static final Set<UUID> WINGED = new HashSet<>();
    private static final ResourceLocation FEATHER = PocketMod.id("textures/entity/feather.png");
    private static final ResourceLocation EYE = PocketMod.id("textures/entity/eye.png");

    public WingsLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbAmount, float partial, float age, float headYaw, float headPitch) {
        if (player.isInvisible() || !WINGED.contains(player.getUUID())) return;
        boolean flying = player.getAbilities().flying || !player.onGround();
        float beat = (float) Math.sin(age * (flying ? 0.3f : 0.07f)) * (flying ? 24f : 5f);

        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        for (int side = -1; side <= 1; side += 2) {
            // pair: {shoulder height, angle up from horizontal, sweep back, length}
            wing(pose, buffers, light, side, 0.08f, 62f + beat * 0.25f, 14f, 1.5f);
            wing(pose, buffers, light, side, 0.22f, 8f + beat, 24f, 2.1f);
            wing(pose, buffers, light, side, 0.45f, -58f + beat * 0.2f, 18f, 1.45f);
        }
        // Wheels within wheels
        pose.translate(0, -0.3, 0.3);
        for (int ring = 0; ring < 2; ring++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(ring == 0 ? 25f : -25f));
            pose.mulPose(Axis.ZP.rotationDegrees((ring == 0 ? 1 : -1) * age * 1.5f));
            float radius = 0.55f + ring * 0.12f;
            VertexConsumer gold = buffers.getBuffer(RenderType.entityCutoutNoCull(FEATHER));
            for (int i = 0; i < 32; i++) {
                pose.pushPose();
                pose.mulPose(Axis.ZP.rotationDegrees(i * 11.25f));
                // a small slice from the middle of the feather texture makes a solid band
                quad(gold, pose.last(), -0.06f, radius, 0.06f, radius + 0.06f, 0f,
                        0.3f, 0.45f, 0.7f, 0.55f, 255, 195, 60, LightTexture.FULL_BRIGHT);
                pose.popPose();
            }
            VertexConsumer eyes = buffers.getBuffer(RenderType.entityCutoutNoCull(EYE));
            for (int i = 0; i < 10; i++) {
                pose.pushPose();
                pose.mulPose(Axis.ZP.rotationDegrees(i * 36f));
                quad(eyes, pose.last(), -0.08f, radius - 0.05f, 0.08f, radius + 0.11f, 0.005f,
                        0, 0, 1, 1, 255, 255, 255, LightTexture.FULL_BRIGHT);
                pose.popPose();
            }
            pose.popPose();
        }
        pose.popPose();
    }

    private static void wing(PoseStack pose, MultiBufferSource buffers, int light, int side,
                             float height, float lift, float sweep, float length) {
        pose.pushPose();
        pose.translate(side * 0.1, height, 0.15);
        pose.mulPose(Axis.YP.rotationDegrees(-side * sweep));
        pose.mulPose(Axis.ZP.rotationDegrees(-side * lift));

        // Three overlapping rows: long flight feathers, then two rows of coverts
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(FEATHER));
        int[] counts = {22, 20, 18};
        for (int row = 0; row < 3; row++) {
            for (int i = 0; i < counts[row]; i++) {
                float t = i / (counts[row] - 1f);
                float size = length * (row == 0 ? 0.28f + 0.38f * t : row == 1 ? 0.24f + 0.1f * t : 0.15f);
                pose.pushPose();
                pose.translate(side * t * length * 0.82f, boneY(t, length), row * 0.015f + i * 0.0004f);
                pose.mulPose(Axis.ZP.rotationDegrees(-side * (8f + 68f * t * t)));
                float w = 0.075f * length * (row == 0 ? 1f : 0.85f);
                int tone = row == 0 ? 232 : 255;
                quad(out, pose.last(), -w, -0.03f, w, size, 0, 0, 0, 1, 1, tone, tone, tone, light);
                pose.popPose();
            }
        }
        VertexConsumer eyes = buffers.getBuffer(RenderType.entityCutoutNoCull(EYE));
        for (int i = 1; i <= 6; i++) {
            float t = i / 7f, x = side * t * length * 0.82f, y = boneY(t, length) + 0.1f * length;
            float s = 0.05f * length * (i % 2 == 0 ? 1f : 0.75f);
            for (float z : new float[]{0.055f, -0.02f}) {
                quad(eyes, pose.last(), x - s, y - s, x + s, y + s, z, 0, 0, 1, 1,
                        255, 255, 255, LightTexture.FULL_BRIGHT);
            }
        }
        pose.popPose();
    }

    /** The arched leading edge of a wing. */
    private static float boneY(float t, float length) {
        return -(float) Math.sin(t * Math.PI * 0.8) * 0.16f * length;
    }

    private static void quad(VertexConsumer out, PoseStack.Pose pose, float x0, float y0, float x1, float y1,
                             float z, float u0, float v0, float u1, float v1,
                             int r, int g, int b, int light) {
        float[][] p = {{x0, y0, u0, v0}, {x0, y1, u0, v1}, {x1, y1, u1, v1}, {x1, y0, u1, v0}};
        for (float[] q : p) {
            out.addVertex(pose.pose(), q[0], q[1], z).setColor(r, g, b, 255).setUv(q[2], q[3])
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
        }
    }
}
