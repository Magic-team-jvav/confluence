package org.confluence.mod.client.effect;

import com.mojang.blaze3d.platform.NativeImage;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import org.confluence.mod.Confluence;

import java.io.IOException;
import java.util.Arrays;
import java.util.function.IntUnaryOperator;

/// 从当前资源包的原图生成染色底图，保留 UV 和逐像素透明度。重载资源时一并释放。
public enum SlimeTintTexture {
    /// 天后史莱姆沿用 HSV 的明度。
    VALUE(pixel -> Math.max(FastColor.ABGR32.red(pixel), Math.max(FastColor.ABGR32.green(pixel), FastColor.ABGR32.blue(pixel)))),
    /// 彩虹史莱姆的蓝通道在外壳上恒为 255，按亮度加权才能区分原画的高光和暗部。
    LUMINANCE(pixel -> (54 * FastColor.ABGR32.red(pixel) + 183 * FastColor.ABGR32.green(pixel) + 19 * FastColor.ABGR32.blue(pixel) + 128) >> 8);

    private final IntUnaryOperator brightness;
    private final Object2ObjectMap<ResourceLocation, ResourceLocation> textures = new Object2ObjectOpenHashMap<>();

    SlimeTintTexture(IntUnaryOperator brightness) {
        this.brightness = brightness;
    }

    /// 返回同一来源和取色方式共用的灰度图。资源读取失败时沿用原图。
    public ResourceLocation texture(ResourceLocation source) {
        return textures.computeIfAbsent(source, this::create);
    }

    private ResourceLocation create(ResourceLocation source) {
        Minecraft minecraft = Minecraft.getInstance();
        try (var input = minecraft.getResourceManager().open(source)) {
            NativeImage image = NativeImage.read(input);
            // 用整张图的高光归一化，内外层保留相同的亮度比例。天后史莱姆沿用原亮度。
            int peak = this == VALUE ? 255 : Arrays.stream(image.getPixelsRGBA())
                    .filter(pixel -> FastColor.ABGR32.alpha(pixel) > 0)
                    .map(brightness).max().orElse(255);
            image.applyToAllPixels(pixel -> {
                int gray = Math.min(255, brightness.applyAsInt(pixel) * 255 / Math.max(1, peak));
                return FastColor.ABGR32.color(FastColor.ABGR32.alpha(pixel), gray, gray, gray);
            });
            return minecraft.getTextureManager().register("slime_tint", new DynamicTexture(image));
        } catch (IOException exception) {
            Confluence.LOGGER.warn("Unable to prepare slime tint texture: {}", source, exception);
            return source;
        }
    }

    public static void clearTextures() {
        for (SlimeTintTexture mode : values()) {
            mode.textures.forEach((source, generated) -> {
                if (!source.equals(generated))
                    Minecraft.getInstance().getTextureManager().release(generated);
            });
            mode.textures.clear();
        }
    }
}
