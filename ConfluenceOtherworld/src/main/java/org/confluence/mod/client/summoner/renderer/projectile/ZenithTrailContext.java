package org.confluence.mod.client.summoner.renderer.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.confluence.mod.client.summoner.RenderContext;
import org.confluence.mod.client.summoner.trail.RibbonTrailContext;
import org.confluence.mod.common.summoner.attachmentEntity.PathNode;
import org.confluence.mod.util.EasingCurve;
import org.confluence.mod.common.summoner.projectile.Zenith;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

public class ZenithTrailContext extends RibbonTrailContext<Zenith> {

    @Override
    protected List<InterpolatedNode> buildSmoothNodes(Zenith entity, PathNode visualNode, float partialTick) {
        ArrayDeque<Zenith.KeyframeSample> history = entity.getKeyframeHistory();
        if (history.isEmpty()) {
            return List.of();
        }
        double time = entity.getFlightTick(partialTick);
        float duration = entity.getFlightTicks();
        float endScale = Math.min(1.0F, Math.max(0.0F, (duration - (float) time) / (duration * 0.35F)));
        double span = duration * 0.30 * endScale;
        if (span <= 1.0E-4) {
            return List.of();
        }
        double tail = Math.max(0.0, time - span);
        List<InterpolatedNode> raw = new ArrayList<>();
        raw.add(new InterpolatedNode(visualNode.pos(), visualNode.toQuaternion()));
        Zenith.KeyframeSample newer = new Zenith.KeyframeSample(time, visualNode);
        var samples = history.descendingIterator();
        while (samples.hasNext()) {
            Zenith.KeyframeSample sample = samples.next();
            if (sample.time() < time - 1.0E-5) {
                boolean end = sample.time() <= tail;
                PathNode node = end && newer.time() - sample.time() > 1.0E-6
                        ? sample.node().lerp(newer.node(), (float) ((tail - sample.time()) / (newer.time() - sample.time())))
                        : sample.node();
                raw.add(new InterpolatedNode(node.pos(), node.toQuaternion()));
                if (end) {
                    break;
                }
                newer = sample;
            }
        }
        int count = raw.size();
        if (count < 4) {
            return raw;
        }
        // 在相邻等距同步关键帧间插入 Catmull-Rom 中点与最短弧四元数球面插值，近贴镜头也无折面。
        List<InterpolatedNode> result = new ArrayList<>(count * 2 - 1);
        for (int i = 0; i < count - 1; i++) {
            InterpolatedNode n1 = raw.get(i);
            InterpolatedNode n2 = raw.get(i + 1);
            result.add(n1);
            if (i >= 1 && i + 2 < count) {
                Vec3 p0 = raw.get(i - 1).pos();
                Vec3 p1 = n1.pos();
                Vec3 p2 = n2.pos();
                Vec3 p3 = raw.get(i + 2).pos();
                Vec3 midPos = new Vec3(
                        (-p0.x + 9.0 * p1.x + 9.0 * p2.x - p3.x) * 0.0625,
                        (-p0.y + 9.0 * p1.y + 9.0 * p2.y - p3.y) * 0.0625,
                        (-p0.z + 9.0 * p1.z + 9.0 * p2.z - p3.z) * 0.0625);
                Quaternionf q1 = new Quaternionf(n1.rot());
                Quaternionf q2 = new Quaternionf(n2.rot());
                if (q1.dot(q2) < 0.0F) {
                    q2.set(-q2.x, -q2.y, -q2.z, -q2.w);
                }
                result.add(new InterpolatedNode(midPos, q1.slerp(q2, 0.5F)));
            }
        }
        result.add(raw.get(count - 1));
        return result;
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource bufferSource, RenderContext<Zenith> context) {
        float opacity = context.color.getAlphaFloat();
        if (opacity <= 0.0F) {
            return;
        }
        List<InterpolatedNode> nodes = buildSmoothNodes(context.entity, context.visualNode, context.partialTick);
        int nodeCount = nodes.size();
        if (nodeCount > 1) {
            double[] lengths = new double[nodeCount];
            for (int i = 1; i < nodeCount; i++) {
                lengths[i] = lengths[i - 1] + nodes.get(i - 1).pos().distanceTo(nodes.get(i).pos());
            }
            double totalLength = lengths[nodeCount - 1];
            VertexConsumer buffer = ZenithEffectPass.ribbon(bufferSource);
            PoseStack.Pose pose = poseStack.last();
            Vec3 origin = context.visualNode.pos();
            Vector3f axis = new Vector3f();
            Vector3f tip = new Vector3f();
            Vector3f base = new Vector3f();
            Vector3f lastTip = new Vector3f();
            Vector3f lastBase = new Vector3f();
            int lastColor = 0;
            float lastProgress = 0;
            float baseWidth = upOffset - downOffset;
            for (int i = 0; i < nodeCount; i++) {
                InterpolatedNode node = nodes.get(i);

                Vec3 pos = node.pos().subtract(origin);
                float progress = totalLength > 1.0E-6 ? (float) (lengths[i] / totalLength) : (float) i / (nodeCount - 1);
                axis.set(0, 0, 1).rotate(node.rot());
                float width = baseWidth * (1.0F - progress);
                tip.set(axis).mul(upOffset).add((float) pos.x, (float) pos.y, (float) pos.z);
                base.set(axis).mul(upOffset - width).add((float) pos.x, (float) pos.y, (float) pos.z);
                int rgb = colorFunction.getColor(context.entity, progress, context.partialTick);
                float alpha = fadeOut.getFade(progress) * opacity;
                int color = packColor(rgb, alpha);
                if (i > 0) {
                    emissiveVertex(buffer, pose, lastTip, lastColor, -2, lastProgress);
                    emissiveVertex(buffer, pose, lastBase, lastColor, -1, lastProgress);
                    emissiveVertex(buffer, pose, base, color, -1, progress);
                    emissiveVertex(buffer, pose, tip, color, -2, progress);
                }
                lastTip.set(tip);
                lastBase.set(base);
                lastColor = color;
                lastProgress = progress;
            }

            float progress = context.entity.getProgress(context.partialTick);
            float flash = 1 - Math.abs(progress - 0.5f) / 0.2f;
            if (context.entity.alpha > 0.75f && flash > 0) {
                flash = EasingCurve.EASE_IN_OUT_QUAD.apply(flash);
                int color = packColor(colorRGB, flash * opacity);
                var rotation = Minecraft.getInstance().gameRenderer.getMainCamera().rotation();
                float w = 2.0f * flash;
                float h = 0.7f * flash;

                emissiveVertex(buffer, pose, tip.set(-w, h, 0).rotate(rotation), color, 2, 0);
                emissiveVertex(buffer, pose, tip.set(-w, -h, 0).rotate(rotation), color, 2, 1);
                emissiveVertex(buffer, pose, tip.set(w, -h, 0).rotate(rotation), color, 3, 1);
                emissiveVertex(buffer, pose, tip.set(w, h, 0).rotate(rotation), color, 3, 0);
            }
        }
    }

    private void emissiveVertex(VertexConsumer buffer, PoseStack.Pose pose, Vector3f pos, int color, float u, float v) {
        buffer.vertex(pose.pose(), pos.x, pos.y, pos.z).color(color).uv(u, v)
                .overlayCoords(-1, 10).uv2(LightTexture.FULL_BRIGHT).normal(0, 0, 1).endVertex();
    }
}
