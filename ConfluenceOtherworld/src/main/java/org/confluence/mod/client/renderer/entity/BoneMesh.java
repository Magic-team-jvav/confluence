package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.util.RenderUtils;

import java.io.IOException;
import java.util.*;

// 只烘焙相对于骨骼的固定变换，保留骨骼动画、显隐和定位器更新。
record BoneMesh(GeoCube[] cubes, Vector3f[] localPositions, Vector3f[] transformedPositions) {
    static BoneMesh bake(GeoBone bone, @Nullable GlowMask mask) {
        var cubes = new ArrayList<GeoCube>();
        // UV 和法线仍按面保存；共享同一角点的面复用变换后的坐标。
        Map<Vector3f, Vector3f> corners = new LinkedHashMap<>();
        PoseStack poses = new PoseStack();
        for (GeoCube cube : bone.getCubes()) {
            if (cube.quads() == null) continue;
            poses.pushPose();
            RenderUtils.translateToPivotPoint(poses, cube);
            RenderUtils.rotateMatrixAroundCube(poses, cube);
            RenderUtils.translateAwayFromPivotPoint(poses, cube);
            var faces = new ArrayList<GeoQuad>();
            for (GeoQuad face : cube.quads()) {
                if (face == null || (mask != null && !mask.visible(face))) continue;
                GeoVertex[] vertices = new GeoVertex[face.vertices().length];
                for (int i = 0; i < vertices.length; i++) {
                    GeoVertex source = face.vertices()[i];
                    Vector3f position = poses.last().pose().transformPosition(source.position(), new Vector3f());
                    Vector3f transformed = corners.computeIfAbsent(position, ignored -> new Vector3f());
                    vertices[i] = new GeoVertex(transformed, source.texU(), source.texV());
                }
                Vector3f normal = poses.last().normal().transform(face.normal(), new Vector3f());
                faces.add(new GeoQuad(vertices, normal, face.direction()));
            }
            poses.popPose();
            if (!faces.isEmpty())
                cubes.add(new GeoCube(faces.toArray(GeoQuad[]::new), Vec3.ZERO, Vec3.ZERO, cube.size(), cube.inflate(), cube.mirror()));
        }
        return new BoneMesh(cubes.toArray(GeoCube[]::new), corners.keySet().toArray(Vector3f[]::new),
                corners.values().toArray(Vector3f[]::new));
    }

    void draw(PoseStack poses, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        var pose = poses.last();
        Vector3f normal = new Vector3f();
        transform(pose.pose());
        for (GeoCube cube : cubes) {
            for (GeoQuad face : cube.quads()) {
                pose.normal().transform(face.normal(), normal);
                RenderUtils.fixInvertedFlatCube(cube, normal);
                for (GeoVertex vertex : face.vertices()) {
                    Vector3f position = vertex.position();
                    buffer.vertex(position.x, position.y, position.z, red, green, blue, alpha, vertex.texU(), vertex.texV(),
                            overlay, light, normal.x, normal.y, normal.z);
                }
            }
        }
    }

    void transform(Matrix4f pose) {
        for (int i = 0; i < localPositions.length; i++) {
            pose.transformPosition(localPositions[i], transformedPositions[i]);
        }
    }

    record GlowMask(int width, int height, BitSet pixels, Map<GeoBone, BoneMesh> bones) {
        static GlowMask load(ResourceLocation texture) {
            try (var input = Minecraft.getInstance().getResourceManager().open(texture);
                 NativeImage image = NativeImage.read(input)) {
                int width = image.getWidth(), height = image.getHeight();
                BitSet pixels = new BitSet();
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        if ((image.getPixelRGBA(x, y) >>> 24) != 0) pixels.set(y * width + x);
                    }
                }
                return new GlowMask(width, height, pixels, new IdentityHashMap<>());
            } catch (IOException exception) {
                return new GlowMask(0, 0, new BitSet(), new IdentityHashMap<>());
            }
        }

        boolean visible(GeoQuad quad) {
            if (width == 0) return true;
            float u0 = 1, v0 = 1, u1 = 0, v1 = 0;
            for (GeoVertex vertex : quad.vertices()) {
                u0 = Math.min(u0, vertex.texU());
                v0 = Math.min(v0, vertex.texV());
                u1 = Math.max(u1, vertex.texU());
                v1 = Math.max(v1, vertex.texV());
            }
            int left = (int) Math.floor(u0 * width) - 1, right = (int) Math.ceil(u1 * width);
            int top = (int) Math.floor(v0 * height) - 1, bottom = (int) Math.ceil(v1 * height);
            // 边缘可能环绕采样，保守保留。
            boolean visible = left < 0 || top < 0 || right >= width || bottom >= height;
            for (int y = top; !visible && y <= bottom; y++) {
                int first = pixels.nextSetBit(y * width + left);
                visible = first >= 0 && first <= y * width + right;
            }
            return visible;
        }
    }
}
