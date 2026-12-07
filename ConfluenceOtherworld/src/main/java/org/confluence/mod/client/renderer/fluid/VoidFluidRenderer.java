package org.confluence.mod.client.renderer.fluid;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.block.LiquidBlockRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.textures.FluidSpriteCache;

/// Reuses vanilla fluid geometry with the same black-backed pattern on tops and vertical sides.
public final class VoidFluidRenderer {
    // Custom-fluid tessellation uses FluidSpriteCache, not the vanilla water/lava sprite fields.
    // Its tessellation methods hold only local state and can be called by parallel section builders.
    private static final LiquidBlockRenderer MESHER = new LiquidBlockRenderer();

    private VoidFluidRenderer() {}

    public static void render(FluidState fluid, BlockAndTintGetter level, BlockPos pos, VertexConsumer vertices, BlockState block) {
        int edges = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (!fluid.getType().isSame(level.getFluidState(pos.relative(side)).getType())) {
                edges |= 1 << side.get2DDataValue();
            }
        }
        TextureAtlasSprite surface = FluidSpriteCache.getSprite(VoidFluidSpriteSource.surface(edges));
        TextureAtlasSprite side = FluidSpriteCache.getSprite(VoidFluidSpriteSource.surface(0));
        MESHER.tesselate(level, pos, new SurfaceVertices(vertices, pos, surface, side), block, fluid);
    }

    /// LiquidBlockRenderer ends each vertex with setNormal; buffer one quad to identify sloping tops.
    static final class SurfaceVertices implements VertexConsumer {
        private final VertexConsumer target;
        private final TextureAtlasSprite surface;
        private final TextureAtlasSprite side;
        private final int originX;
        private final int originY;
        private final int originZ;
        private final float[] positions = new float[12];
        private final float[] uv = new float[8];
        private final float[] normals = new float[12];
        private final int[] colors = new int[12];
        private final int[] lights = new int[4];
        private int vertex;

        SurfaceVertices(VertexConsumer target, BlockPos pos, TextureAtlasSprite surface, TextureAtlasSprite side) {
            this.target = target;
            this.surface = surface;
            this.side = side;
            originX = pos.getX() & 15;
            originY = pos.getY() & 15;
            originZ = pos.getZ() & 15;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            positions[vertex * 3] = x;
            positions[vertex * 3 + 1] = y;
            positions[vertex * 3 + 2] = z;
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            colors[vertex * 3] = r;
            colors[vertex * 3 + 1] = g;
            colors[vertex * 3 + 2] = b;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            uv[vertex * 2] = u;
            uv[vertex * 2 + 1] = v;
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            // The block vertex format has no entity overlay attribute.
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            lights[vertex] = u | (v << 16);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            normals[vertex * 3] = x;
            normals[vertex * 3 + 1] = y;
            normals[vertex * 3 + 2] = z;
            if (++vertex == 4) {
                flushQuad();
                vertex = 0;
            }
            return this;
        }

        private void flushQuad() {
            float normalY = (positions[5] - positions[2]) * (positions[6] - positions[0])
                    - (positions[3] - positions[0]) * (positions[8] - positions[2]);
            float normalX = (positions[4] - positions[1]) * (positions[8] - positions[2])
                    - (positions[5] - positions[2]) * (positions[7] - positions[1])
                    + (positions[7] - positions[1]) * (positions[11] - positions[2])
                    - (positions[8] - positions[2]) * (positions[10] - positions[1]);
            float normalZ = (positions[3] - positions[0]) * (positions[7] - positions[1])
                    - (positions[4] - positions[1]) * (positions[6] - positions[0])
                    + (positions[6] - positions[0]) * (positions[10] - positions[1])
                    - (positions[7] - positions[1]) * (positions[9] - positions[0]);
            float maxY = Math.max(Math.max(positions[1], positions[4]), Math.max(positions[7], positions[10]));
            // Both windings of a top have XZ area. Vertical sides have none; a bottom is at y ~= 0.
            boolean top = Math.abs(normalY) > 0.000001F && maxY > originY + 0.002F;
            boolean vertical = Math.abs(normalY) <= 0.000001F
                    && Math.max(Math.abs(normalX), Math.abs(normalZ)) > 0.000001F;
            boolean patterned = top || vertical;
            TextureAtlasSprite sprite = top ? surface : side;
            float shrink = sprite.uvShrinkRatio();
            for (int i = 0; i < 4; i++) {
                float x = positions[i * 3];
                float y = positions[i * 3 + 1];
                float z = positions[i * 3 + 2];
                // Project each wall onto its horizontal axis and height. Both windings
                // use identical UVs, and shallow/flowing walls retain their actual height.
                float u = top || Math.abs(normalZ) >= Math.abs(normalX) ? x - originX : z - originZ;
                float v = top ? z - originZ : 1 - (y - originY);
                target.addVertex(x, y, z)
                        .setColor(patterned ? 255 : colors[i * 3], patterned ? 255 : colors[i * 3 + 1], patterned ? 255 : colors[i * 3 + 2], 255)
                        .setUv(patterned ? sprite.getU(Mth.lerp(shrink, Mth.clamp(u, 0, 1), 0.5F)) : uv[i * 2],
                                patterned ? sprite.getV(Mth.lerp(shrink, Mth.clamp(v, 0, 1), 0.5F)) : uv[i * 2 + 1])
                        .setLight(patterned ? LightTexture.FULL_BRIGHT : lights[i])
                        .setNormal(normals[i * 3], normals[i * 3 + 1], normals[i * 3 + 2]);
            }
        }
    }
}
