package org.confluence.mod.client.renderer.fluid;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceMetadata;
import org.confluence.mod.Confluence;

import java.util.List;
import java.util.stream.IntStream;

/// Creates atlas sprites on resource reload, including resource-pack overrides, without extra draw layers.
public final class VoidFluidSpriteSource implements SpriteSource {
    public static final ResourceLocation ID = Confluence.asResource("void_fluid");
    public static final MapCodec<VoidFluidSpriteSource> CODEC = MapCodec.unit(VoidFluidSpriteSource::new);
    public static final SpriteSourceType TYPE = new SpriteSourceType(CODEC);
    public static final ResourceLocation STILL = Confluence.asResource("block/fluid/void_black_still");
    public static final ResourceLocation FLOWING = Confluence.asResource("block/fluid/void_black_flowing");
    private static final ResourceLocation TOP = Confluence.asResource("block/fluid/void_top");
    private static final ResourceLocation EDGE = Confluence.asResource("block/fluid/void_side");
    private static final Direction[] EDGE_ORDER = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
    private static final List<ResourceLocation> SURFACES = IntStream.range(0, 16)
            .mapToObj(mask -> Confluence.asResource("block/fluid/void_surface_" + mask)).toList();

    public static ResourceLocation surface(int edges) {
        return SURFACES.get(edges);
    }

    @Override
    public void run(ResourceManager resources, Output output) {
        addBlackBacked(resources, output, Confluence.asResource("block/fluid/void_still"), STILL);
        addBlackBacked(resources, output, Confluence.asResource("block/fluid/void_flowing"), FLOWING);
        Resource topResource = resources.getResource(TEXTURE_ID_CONVERTER.idToFile(TOP)).orElse(null);
        Resource edgeResource = resources.getResource(TEXTURE_ID_CONVERTER.idToFile(EDGE)).orElse(null);
        if (topResource == null || edgeResource == null) {
            LogUtils.getLogger().warn("Missing void fluid surface textures: {} or {}", TOP, EDGE);
            return;
        }
        for (int mask = 0; mask < 16; mask++) {
            int edges = mask;
            ResourceLocation id = surface(mask);
            output.add(id, loader -> {
                try (SpriteContents top = loader.loadSprite(TOP, topResource);
                     SpriteContents edge = loader.loadSprite(EDGE, edgeResource)) {
                    if (top == null || edge == null) return null;
                    NativeImage image = compose(top.getOriginalImage(), top.width(), top.height(),
                            edge.getOriginalImage(), edge.width(), edge.height(), edges);
                    return new SpriteContents(id, new FrameSize(image.getWidth(), image.getHeight()), image, ResourceMetadata.EMPTY);
                }
            });
        }
    }

    private static void addBlackBacked(ResourceManager resources, Output output, ResourceLocation original, ResourceLocation id) {
        resources.getResource(TEXTURE_ID_CONVERTER.idToFile(original)).ifPresentOrElse(resource -> output.add(id, loader -> {
            SpriteContents contents = loader.loadSprite(id, resource);
            if (contents != null) {
                NativeImage image = contents.getOriginalImage();
                for (int y = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++) {
                    image.setPixelRGBA(x, y, onBlack(image.getPixelRGBA(x, y)));
                }
            }
            // Preserve the original still/flowing animation metadata and frame layout.
            return contents;
        }), () -> LogUtils.getLogger().warn("Missing void fluid texture: {}", original));
    }

    static NativeImage compose(NativeImage top, int width, int height, NativeImage edge, int edgeWidth, int edgeHeight, int edges) {
        NativeImage result = new NativeImage(width, height, false);
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
            // Premultiplied RGB stays transparent through every layer; flatten onto black only once.
            int pixel = top.getPixelRGBA(x, y);
            float alpha = (pixel >>> 24) / 255.0F * (129.0F / 255.0F);
            float red = (pixel & 255) * alpha;
            float green = (pixel >> 8 & 255) * alpha;
            float blue = (pixel >> 16 & 255) * alpha;
            for (Direction side : EDGE_ORDER) {
                if ((edges & 1 << side.get2DDataValue()) == 0) continue;
                int ex = x * edgeWidth / width;
                int ey = y * edgeHeight / height;
                if (side == Direction.SOUTH) {
                    ex = edgeWidth - 1 - ex;
                    ey = edgeHeight - 1 - ey;
                } else if (side == Direction.WEST) {
                    ex = edgeWidth - 1 - y * edgeWidth / height;
                    ey = x * edgeHeight / width;
                } else if (side == Direction.EAST) {
                    ex = y * edgeWidth / height;
                    ey = edgeHeight - 1 - x * edgeHeight / width;
                }
                pixel = edge.getPixelRGBA(ex, ey);
                float a = (pixel >>> 24) / 255.0F;
                red = (pixel & 255) * a + red * (1.0F - a);
                green = (pixel >> 8 & 255) * a + green * (1.0F - a);
                blue = (pixel >> 16 & 255) * a + blue * (1.0F - a);
            }
            result.setPixelRGBA(x, y, opaque(red, green, blue));
        }
        return result;
    }

    static int onBlack(int rgba) {
        float a = (rgba >>> 24) / 255.0F;
        return opaque((rgba & 255) * a, (rgba >> 8 & 255) * a, (rgba >> 16 & 255) * a);
    }

    private static int opaque(float red, float green, float blue) {
        // NativeImage's RGBA pixels are packed as ABGR integers.
        return 0xFF000000 | Math.round(red) | Math.round(green) << 8 | Math.round(blue) << 16;
    }

    @Override
    public SpriteSourceType type() {
        return TYPE;
    }
}
