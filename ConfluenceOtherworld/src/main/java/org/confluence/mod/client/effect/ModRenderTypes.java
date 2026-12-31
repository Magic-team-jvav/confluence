package org.confluence.mod.client.effect;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.ForgeHooksClient;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.effect.voidsea.VoidSeaRenderer;
import org.mesdag.portlib.diff.Diff;

import java.util.OptionalDouble;
import java.util.function.BiFunction;
import java.util.function.Function;

public class ModRenderTypes extends RenderStateShard {
    public static final RenderType ENVIRONMENT_FACES = RenderType.create(
            "confluence_environment_faces", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
            RenderType.CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(NO_TRANSPARENCY)
                    .setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_DEPTH_WRITE).setCullState(NO_CULL).createCompositeState(false)
    );
    public static final RenderType ENVIRONMENT_LINES = RenderType.create(
            "confluence_environment_lines", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.DEBUG_LINES, 1536, false, false,
            RenderType.CompositeState.builder().setShaderState(POSITION_COLOR_SHADER)
                    .setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).createCompositeState(false)
    );
    public static final RenderType HOUSE_QUERY_LINES = RenderType.create("confluence_house_query_lines",
            DefaultVertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.LINES, 1536, false, false,
            RenderType.CompositeState.builder()
                    .setShaderState(RENDERTYPE_LINES_SHADER)
                    .setLineState(new LineStateShard(OptionalDouble.of(2.5)))
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .createCompositeState(false));

    public static final RenderType HOUSE_CAMERA_BOUNDARY = RenderType.create("confluence_house_camera_boundary",
            DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 256, false, false,
            RenderType.CompositeState.builder()
                    .setShaderState(new ShaderStateShard(GameRenderer::getPositionTexColorShader))
                    .setTextureState(new TextureStateShard(ResourceLocation.withDefaultNamespace("textures/misc/forcefield.png"), false, false))
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setTransparencyState(LIGHTNING_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .createCompositeState(false));

    public static final RenderType NPC_REGION_BOUNDARY = RenderType.create("confluence_npc_region_boundary",
            DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, false,
            RenderType.CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .createCompositeState(false));

    public static final RenderType LASER = RenderType.create("confluence_laser", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, false,
            RenderType.CompositeState.builder().setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader))
                    .setCullState(CULL).setLightmapState(NO_LIGHTMAP).setWriteMaskState(COLOR_DEPTH_WRITE).createCompositeState(false));
    public static final RenderType TRANSLUCENT_LASER = RenderType.create("confluence_translucent_laser", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, true,
            RenderType.CompositeState.builder().setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader))
                    .setCullState(CULL).setLightmapState(NO_LIGHTMAP).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    public static final RenderType TRANSLUCENT_LASER_NO_CULL = RenderType.create("confluence_translucent_laser_no_cull", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, true,
            RenderType.CompositeState.builder().setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader))
                    .setCullState(NO_CULL).setLightmapState(NO_LIGHTMAP).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    public static final RenderType ARC_SURGE_CORE = RenderType.create("confluence_arc_surge_core", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, false,
            RenderType.CompositeState.builder().setShaderState(POSITION_COLOR_SHADER)
                    .setDepthTestState(LEQUAL_DEPTH_TEST).setCullState(CULL)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setWriteMaskState(COLOR_DEPTH_WRITE).createCompositeState(false));
    public static final RenderType ARC_SURGE_GLOW = RenderType.create("confluence_arc_surge_glow", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, false,
            RenderType.CompositeState.builder().setShaderState(POSITION_COLOR_SHADER)
                    .setDepthTestState(LEQUAL_DEPTH_TEST).setCullState(CULL)
                    .setTransparencyState(LIGHTNING_TRANSPARENCY).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    public static final RenderType HILL_OF_FLESH_BOUNDARY = RenderType.entityTranslucentEmissive(Confluence.asResource("textures/vfx/hill_of_flesh_noise.png"));
    public static final RenderType TRAIL_RENDER_TYPE = RenderType.create(
            "trail_render_type",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            1536,
            false,
            true,
            RenderType.CompositeState.builder()
                    .setShaderState(RENDERTYPE_LIGHTNING_SHADER)
                    .setWriteMaskState(COLOR_DEPTH_WRITE)
                    .setTransparencyState(LIGHTNING_TRANSPARENCY)
                    .setLightmapState(NO_LIGHTMAP)
                    .setOutputState(WEATHER_TARGET)
                    .createCompositeState(false));
    public static final RenderType ENTITY_TRANSLUCENT_EMISSIVE = RenderType.create("entity_translucent_emissive", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, true, false,
            RenderType.CompositeState.builder()
                    .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                    .setTextureState(new TextureStateShard(Confluence.asResource("textures/mask/sword.png"), true, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .setOverlayState(OVERLAY)
                    .createCompositeState(false));
    public static final BiFunction<ResourceLocation, TransparencyStateShard, RenderType> EYES = Util.memoize(
            (texture, transparencyStateShard) -> {
                RenderStateShard.TextureStateShard textureStateShard = new RenderStateShard.TextureStateShard(texture, false, false);
                return RenderType.create("confluence_eyes", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, true,
                        RenderType.CompositeState.builder()
                                .setShaderState(RENDERTYPE_EYES_SHADER)
                                .setTextureState(textureStateShard)
                                .setTransparencyState(transparencyStateShard)
                                .setWriteMaskState(COLOR_WRITE)
                                .createCompositeState(false));
            });
    // 屏幕矩形必须逐个按四边形提交，不能使用会连接相邻矩形的三角带调试管线。
    public static final RenderType MACHINE_SCREEN = RenderType.create("confluence_machine_screen",
            DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, false,
            RenderType.CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_DEPTH_WRITE)
                    .createCompositeState(false));

    public static final RenderType SPELUNKER_SPARKLE = RenderType.create(
            "confluence_spelunker_sparkle", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 4096, false, false,
            RenderType.CompositeState.builder()
                    .setShaderState(new ShaderStateShard(GameRenderer::getPositionTexColorShader))
                    .setTextureState(new TextureStateShard(ResourceLocation.withDefaultNamespace("textures/particle/glow.png"), false, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(COLOR_WRITE)
                    .setCullState(NO_CULL)
                    .createCompositeState(false)
    );

    public static final ShaderStateShard VOID_SEA_SHADER = new ShaderStateShard(() -> VoidSeaRenderer.voidSeaShader);
    public static final RenderType SEA_RENDER_TYPE = RenderType.create("void_sea", DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP, VertexFormat.Mode.QUADS, 256, false, false,
            RenderType.CompositeState.builder()
                    .setShaderState(VOID_SEA_SHADER)
                    .setTextureState(new TextureStateShard(ResourceLocation.withDefaultNamespace("textures/entity/end_portal.png"), false, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setCullState(NO_CULL)
                    .setLightmapState(LIGHTMAP)
                    .setWriteMaskState(COLOR_DEPTH_WRITE)
                    .createCompositeState(false));
    public static final RenderType MAP_DECORATION_SPARKLING_EXPLORER = RenderType.text(Confluence.asResource("textures/map/decorations/sparkling_explorer.png"));

    // 光之女皇的弹幕按场景深度分两次绘制，遮挡部分半透明显示。
    private static ShaderInstance empressPrismShader;

    public static void setEmpressPrismShader(ShaderInstance shader) {
        empressPrismShader = shader;
    }

    public static final RenderType EMPRESS_PRISM = createPrism("confluence_empress_prism", LEQUAL_DEPTH_TEST);
    public static final RenderType EMPRESS_PRISM_OCCLUDED = createPrism("confluence_empress_prism_occluded", GREATER_DEPTH_TEST);

    private static RenderType createPrism(String name, DepthTestStateShard depth) {
        return RenderType.create(name, DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 65536, false, false,
                RenderType.CompositeState.builder().setShaderState(new ShaderStateShard(() -> empressPrismShader))
                        .setDepthTestState(depth).setCullState(NO_CULL)
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));
    }

    private static ShaderInstance primeVortexShader;

    public static void setPrimeVortexShader(ShaderInstance shader) {
        primeVortexShader = shader;
    }

    public static void bindVortexScene(int color, int depth) {
        primeVortexShader.setSampler("SceneColor", color);
        primeVortexShader.setSampler("SceneDepth", depth);
    }

    // 视界写入深度，让之后绘制的发光层及半透明物体也能正确被挡住。
    public static final RenderType PRIME_VORTEX_CORE = RenderType.create("confluence_prime_vortex_core",
            DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1024, false, false,
            RenderType.CompositeState.builder().setShaderState(new ShaderStateShard(() -> primeVortexShader))
                    .setDepthTestState(LEQUAL_DEPTH_TEST).setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_DEPTH_WRITE).createCompositeState(false));

    public static final RenderType PRIME_VORTEX = RenderType.create("confluence_prime_vortex",
            DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1024, false, true,
            RenderType.CompositeState.builder().setShaderState(new ShaderStateShard(() -> primeVortexShader))
                    .setDepthTestState(LEQUAL_DEPTH_TEST).setCullState(NO_CULL)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));

    private static final Function<ResourceLocation, RenderType> ENTITY_GLOW = Util.memoize(texture -> createEntityGlow(texture, NO_LAYERING));
    private static final Function<ResourceLocation, RenderType> DESTROYER_GLOW = Util.memoize(texture -> createEntityGlow(texture, POLYGON_OFFSET_LAYERING));

    public static RenderType destroyerGlow(ResourceLocation texture) {
        return DESTROYER_GLOW.apply(texture);
    }

    private static RenderType createEntityGlow(ResourceLocation texture, LayeringStateShard layering) {
        return RenderType.create("confluence_entity_glow", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, true,
                    RenderType.CompositeState.builder()
                            .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setTransparencyState(ADDITIVE_TRANSPARENCY)
                            .setCullState(CULL).setWriteMaskState(COLOR_WRITE)
                            .setOverlayState(OVERLAY)
                            .setLayeringState(layering)
                            .createCompositeState(false));
    }

    private static final Function<ResourceLocation, RenderType> ENTITY_UNSHADED_GLOW = Util.memoize(texture ->
            RenderType.create("confluence_entity_unshaded_glow", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, true,
                    RenderType.CompositeState.builder()
                            .setShaderState(RENDERTYPE_EYES_SHADER)
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setTransparencyState(ADDITIVE_TRANSPARENCY)
                            .setCullState(CULL).setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false)));

    public static RenderType entityUnshadedGlow(ResourceLocation texture) {
        return ENTITY_UNSHADED_GLOW.apply(texture);
    }

    public static RenderType entityGlow(ResourceLocation texture) {
        return ENTITY_GLOW.apply(texture);
    }

    // entityTranslucentCull 不读取叠色，改用普通实体着色器并保留背面剔除。
    private static final Function<ResourceLocation, RenderType> ENTITY_TRANSLUCENT_CULL_OVERLAY = Util.memoize(texture ->
            RenderType.create("confluence_entity_translucent_cull_overlay", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, true, true,
                    RenderType.CompositeState.builder()
                            .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .setCullState(CULL).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY)
                            .createCompositeState(true)));

    public static RenderType entityTranslucentCullOverlay(ResourceLocation texture) {
        return ENTITY_TRANSLUCENT_CULL_OVERLAY.apply(texture);
    }

    // 封闭射弹模型剔除背面，避免背面的花纹透过贴图镂空叠到正面。
    private static final Function<ResourceLocation, RenderType> ENTITY_NO_SHADE_CULL = Util.memoize(texture ->
            RenderType.create("confluence_entity_no_shade_cull", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, true,
                    RenderType.CompositeState.builder()
                            .setShaderState(new ShaderStateShard(ForgeHooksClient.ClientEvents::getEntityTranslucentUnlitShader))
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .setCullState(CULL).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY)
                            .createCompositeState(true)));

    public static RenderType entityNoShadeCull(ResourceLocation texture) {
        return ENTITY_NO_SHADE_CULL.apply(texture);
    }

    // 半透明 + 自发光 + 背面剔除：原版 entityTranslucentEmissive 是不剔除的，这里补上剔除，
    // 供负体积（外部朝内）模型的「外部剔除 + 发光」使用。
    /// 仅含全透明和不透明像素的自发光模型。写入深度，保留面部贴片与主体之间的遮挡关系。
    private static final Function<ResourceLocation, RenderType> ENTITY_EMISSIVE_CUTOUT = Util.memoize(texture ->
            RenderType.create("confluence_entity_emissive_cutout", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, true, false,
                    RenderType.CompositeState.builder()
                            .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setCullState(NO_CULL)
                            .setWriteMaskState(COLOR_DEPTH_WRITE)
                            .setOverlayState(OVERLAY)
                            .createCompositeState(true)));

    public static RenderType entityEmissiveCutout(ResourceLocation texture) {
        return ENTITY_EMISSIVE_CUTOUT.apply(texture);
    }

    private static final Function<ResourceLocation, RenderType> ENTITY_EMISSIVE_CULL = Util.memoize(texture ->
            RenderType.create("confluence_entity_emissive_cull", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, true, true,
                    RenderType.CompositeState.builder()
                            .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .setCullState(CULL)
                            .setWriteMaskState(COLOR_WRITE)
                            .setOverlayState(OVERLAY)
                            .createCompositeState(true)));

    public static RenderType entityEmissiveCull(ResourceLocation texture) {
        return ENTITY_EMISSIVE_CULL.apply(texture);
    }

    /// 无光照 + 不剔除的自发光类型：给禁戒标记这类「零厚度贴片」用。
    ///
    /// `NO_LIGHTMAP` 关掉世界光照带来的明暗（shade），`NO_CULL` 让正反两面都可见。
    private static final Function<ResourceLocation, RenderType> ENTITY_EMISSIVE_NO_CULL_UNSHADED = Util.memoize(texture ->
            RenderType.create("confluence_entity_emissive_no_cull_unshaded", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, true, true,
                    RenderType.CompositeState.builder()
                            .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                            .setTextureState(new TextureStateShard(texture, false, false))
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setLightmapState(NO_LIGHTMAP)
                            .setWriteMaskState(COLOR_WRITE)
                            .setOverlayState(OVERLAY)
                            .createCompositeState(true)));

    public static RenderType entityEmissiveNoCullUnshaded(ResourceLocation texture) {
        return ENTITY_EMISSIVE_NO_CULL_UNSHADED.apply(texture);
    }

    private ModRenderTypes() {
        super(null, null, null);
    }

    @Diff
    public static ColoredGlintContext create(String name, float red, float green, float blue) {
        float[] glintColor = {red, green, blue};
        ColoredGlintContext context = new ColoredGlintContext(RenderType.create(
                "colored_glint_" + name,
                DefaultVertexFormat.POSITION_TEX,
                VertexFormat.Mode.QUADS,
                1536,
                false,
                false,
                RenderType.CompositeState.builder()
                        .setShaderState(RENDERTYPE_GLINT_SHADER)
                        .setTextureState(ColoredGlintContext.COLORED_GLINT_TEXTURE_STATE_SHARD)
                        .setWriteMaskState(COLOR_WRITE)
                        .setCullState(NO_CULL)
                        .setDepthTestState(EQUAL_DEPTH_TEST)
                        .setTransparencyState(GLINT_TRANSPARENCY)
                        .setTexturingState(GLINT_TEXTURING)
                        .setColorLogicState(new ColorLogicStateShard("set_color",
                                () -> RenderSystem.setShaderColor(glintColor[0], glintColor[1], glintColor[2], 1.0F),
                                () -> RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F)))
                        .createCompositeState(false)), glintColor);
        ColoredGlintContext.COLORED_GLINT_CONTEXTS.add(context);
        return context;
    }
}
