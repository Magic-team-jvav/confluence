package org.confluence.mod.common.data.gen;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.entity.monster.slime.WeatherSlime;
import org.confluence.mod.common.init.block.NatureBlocks;
import org.confluence.mod.common.init.block.TorchBlocks;
import org.confluence.mod.common.init.item.ConsumableItems;
import org.confluence.mod.common.item.common.GlowstickItem;
import org.mesdag.opallight.impl.OpalDataProvider;
import org.mesdag.opallight.light.color.OpalColor;
import org.mesdag.opallight.light.data.DynamicLightDefinition;
import org.mesdag.opallight.light.data.LightDataLoader;
import org.mesdag.opallight.light.data.LightStatePredicate;
import org.mesdag.portlib.registries.PortDeferredBlock;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/// 彩色光定义，产物是 `assets/confluence/opal_data/confluence.json`。
///
/// 这些定义原先散在 `src/main/resources/assets/confluence/opal_data/` 下的九个手写 JSON 里
/// （生物、方块、物品、效果、粒子各一组），现在全部收拢到本 provider：编码、按注册名排序、
/// 合并分区都交给 OpalLight 的 [OpalDataProvider]，JSON 只作为 datagen 产物存在。
///
/// ## 三个分区各自的规则
///
/// - `blocks`：**只登记颜色**。OpalLight 里方块光色由 `LightDataLoader.OpalData` 描述，
///   该结构只有 `color` / `state` / `cycle` 三个字段，没有 `light_level` —— 方块亮度取自
///   方块自身的光照等级。旧 JSON 里那些 `light_level` 在读取阶段一直是无效字段，这里不再写。
/// - `items` / `entities`：颜色 + `light_level`，可以带 `item_state` / `entity_state`。
///   相位刃的开关状态、妖精变体、相位刃射弹携带的物品都靠这两个条件区分。
/// - 命名分区 `effects` / `particles` / `attachments`：不挂在注册对象上，由
///   [org.confluence.mod.integration.opallight.OpalLightIntegration] 按 id 主动查询，
///   所以走 [OpalDataProvider#addNamed]。
///
/// 颜色一律用**原始浮点值**登记（而不是 `OpalColor.of(int)`）：手写 JSON 里不少值是
/// 0.980392 这类 8 位小数，按 0~255 取整再还原会引入肉眼可见的偏差，直接保留浮点值则
/// 生成结果与旧文件逐位一致。
///
/// ## 1.20.1 的差异
///
/// 1.20.1 没有数据组件，PortLib 把组件序列化进物品 NBT 的 `portlib:data_components` 里，
/// 所以相位刃的物品条件用 `nbt` 而不是 1.21 的 `component_fields`。射弹实体在本版注册名是
/// `confluence:phaseblade` / `confluence:phasesaber`（没有 `_projectile` 后缀）——旧 JSON 写的是
/// `_projectile`，匹配不到任何实体，这些规则此前实际上一直没生效。
public final class ModOpalDataProvider extends OpalDataProvider {
    private static final String PHASEBLADE_AVAILABLE = "confluence:phaseblade_available";
    private static final String PROJECTILE_ITEM = "confluence:projectile_item";
    private static final String FAIRY_VARIANT = "confluence:fairy_variant";
    /// PortLib 的伪数据组件序列化：`confluence_magic_lib:nbt` 组件里的 `isTurnOn` 为 1。
    private static final String PHASEBLADE_NBT =
            "{\"portlib:data_components\":{\"confluence_magic_lib:nbt\":{isTurnOn:1b}}}";

    private static final String[] PHASE_COLORS = {
            "red", "orange", "yellow", "green", "blue", "purple", "white", "pink"
    };
    private static final float[][] PHASE_RGB = {
            {1.0F, 0.30980392F, 0.36470588F},
            {1.0F, 0.66666667F, 0.30196078F},
            {1.0F, 0.90980392F, 0.42745098F},
            {0.44705882F, 1.0F, 0.55294118F},
            {0.4627451F, 0.66666667F, 1.0F},
            {0.74901961F, 0.51372549F, 1.0F},
            {0.94117647F, 0.96862745F, 1.0F},
            {1.0F, 0.51372549F, 0.80784314F}
    };

    public ModOpalDataProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, Confluence.MODID);
    }

    @Override
    public void gather() {
        torches();
        decorativeBlocks();
        functionalBlocks();
        naturalBlocks();
        items();
        creatures();
        phaseblades();
        glowsticks();
        effects();
        particles();
    }

    // ── 方块 ────────────────────────────────────────────────────────────────

    private void torches() {
        // 宝石火把
        addTorch(TorchBlocks.RED_TORCH, 0xFF1A1A);
        addTorch(TorchBlocks.ORANGE_TORCH, 0xFF8000);
        addTorch(TorchBlocks.GREEN_TORCH, 0x00FF1A);
        addTorch(TorchBlocks.BLUE_TORCH, 0x0014FF);
        addTorch(TorchBlocks.WHITE_TORCH, 0xFFFFFF);
        addTorch(TorchBlocks.PURPLE_TORCH, 0xFF00FF);
        addTorch(TorchBlocks.PINK_TORCH, 0xFF00FF);

        // 材料与特殊火把
        addTorch(TorchBlocks.ICE_TORCH, 0xB2D9FF);
        addTorch(TorchBlocks.BONE_TORCH, 0xBA80FF);
        addTorch(TorchBlocks.ULTRABRIGHT_TORCH, 0x95FFEF);
        /// 恶魔火把在 wiki 上是两组颜色线性循环，这里取中间的 (0.75, 0.3, 0.75)。
        addTorch(TorchBlocks.DEMON_TORCH, 0xFF66FF);
        addTorch(TorchBlocks.CURSED_TORCH, 0xD9FFB2);
        addTorch(TorchBlocks.ICHOR_TORCH, 0xFFFFA3);
        /// 彩虹火把在 wiki 上是虹色循环，没有固定值；OpalLight 的定义是静态色，这里按白色处理。
        addTorch(TorchBlocks.RAINBOW_TORCH, 0xFFFFFF);

        // 生物群系火把
        addTorch(TorchBlocks.DESERT_TORCH, 0xFF9B64);
        addTorch(TorchBlocks.CORAL_TORCH, 0x31FF9D);
        addTorch(TorchBlocks.CORRUPT_TORCH, 0xAD49FF);
        addTorch(TorchBlocks.CRIMSON_TORCH, 0xFF805B);
        addTorch(TorchBlocks.HALLOWED_TORCH, 0xFF7AF5);
        addTorch(TorchBlocks.JUNGLE_TORCH, 0x84FF9E);
        addTorch(TorchBlocks.MUSHROOM_TORCH, 0x40A6FF);
        /// 以太火把在 wiki 上只标注了「紫色」，这里取它贴图火焰的紫色。
        addTorch(TorchBlocks.AETHER_TORCH, 0xAE68FF);

        /// 世纪之花花苞：粉色，等级取方块自身的光照等级（4）。
        add(NatureBlocks.PLANTERA_BULB.get(), 0xFF69B4);
    }

    /// 墙挂形态与直立形态本就是同一根火把，注册名只差 `_torch` / `_wall_torch`，一并登记成同色。
    /// 物品形态手持时发光，颜色和光照等级都取方块形态的值。
    private void addTorch(PortDeferredBlock<?> torch, int color) {
        add(torch.get(), color);
        ResourceLocation wallId = Confluence.asResource(torch.getId().getPath().replace("_torch", "_wall_torch"));
        add(BuiltInRegistries.BLOCK.get(wallId), color);
        add(torch.get().asItem(), OpalColor.of(color), torch.get().defaultBlockState().getLightEmission());
    }

    /// 装饰性方块（南瓜灯、纸灯）。
    private void decorativeBlocks() {
        block("johnny_o_lantern", 1.0F, 0.66666667F, 0.33333333F);
        block("white_paper_pane_lamp", 1.0F, 0.94117647F, 0.8F);
        block("malachite_paper_pane_lamp", 0.52549F, 1.0F, 0.909804F);
    }

    /// 功能性方块（祭坛、熔炉、魂瓶）。
    private void functionalBlocks() {
        block("demon_altar", 0.67843137F, 0.28627451F, 1.0F);
        block("crimson_altar", 1.0F, 0.37647059F, 0.31372549F);
        block("hellforge", 1.0F, 0.50196078F, 0.2F);
        block("heart_lantern", 1.0F, 0.36078431F, 0.47058824F);
        block("water_candle", 0.4F, 0.54901961F, 1.0F);
        block("peace_candle", 1.0F, 0.56862745F, 0.78431373F);
        block("soul_of_flight_in_a_bottle", 0.50196078F, 0.9372549F, 1.0F);
        block("soul_of_light_in_a_bottle", 1.0F, 0.6F, 0.86666667F);
        block("soul_of_fright_in_a_bottle", 1.0F, 0.46666667F, 0.33333333F);
        block("soul_of_night_in_a_bottle", 0.67843137F, 0.4F, 1.0F);
        block("soul_of_might_in_a_bottle", 0.4F, 0.6F, 1.0F);
        block("soul_of_sight_in_a_bottle", 0.70196078F, 1.0F, 0.4F);
        block("soul_of_voight_in_a_bottle", 0.70196078F, 0.50196078F, 1.0F);
    }

    /// 自然方块（水晶、苔藓、珊瑚、咒火）。1.20.1 的咒火方块注册名是 `cursed_flame`。
    private void naturalBlocks() {
        block("aetherium_block", 0.76078431F, 0.54117647F, 1.0F);
        /// 以太砖系列与以太块同色；方块自身的微弱光照在注册处设为 2。
        block("aetherium_bricks", 0.76078431F, 0.54117647F, 1.0F);
        block("aetherium_bricks_slab", 0.76078431F, 0.54117647F, 1.0F);
        block("aetherium_bricks_stairs", 0.76078431F, 0.54117647F, 1.0F);
        block("aetherium_bricks_wall", 0.76078431F, 0.54117647F, 1.0F);
        block("life_crystal_block", 1.0F, 0.36078431F, 0.47058824F);
        block("crystal_shards", 0.93333333F, 0.6F, 1.0F);
        block("gelatin_crystal", 0.93333333F, 0.6F, 1.0F);
        block("glow_coralite", 0.50196078F, 0.90196078F, 1.0F);
        block("jungle_spore", 0.66666667F, 1.0F, 0.4F);
        block("shimmer_rice", 0.76078431F, 0.54117647F, 1.0F);
        block("shimmer_coral_tube", 0.76078431F, 0.54117647F, 1.0F);
        block("lava_moss", 1.0F, 0.50196078F, 0.2F);
        block("krypton_moss", 0.53333333F, 1.0F, 0.4F);
        block("xenon_moss", 0.4F, 0.86666667F, 1.0F);
        block("argon_moss", 1.0F, 0.50196078F, 0.8F);
        block("neon_moss", 0.8F, 0.53333333F, 1.0F);
        block("helium_moss", 1.0F, 0.90196078F, 0.66666667F);
        block("cursed_flame", 0.66666667F, 1.0F, 0.4F);
    }

    // ── 物品 ────────────────────────────────────────────────────────────────

    private void items() {
        item("bottomless_lava_bucket", 1.0F, 0.52941176F, 0.21960784F, 10);
        item("glowing_mushroom", 0.33333333F, 0.6F, 1.0F, 3);
        item("soul_of_light", 1.0F, 0.6F, 0.86666667F, 3);
        item("soul_of_night", 0.67843137F, 0.50196078F, 0.89803922F, 3);
        item("soul_of_flight", 0.63921569F, 0.8745098F, 1.0F, 3);
        item("soul_of_might", 0.4F, 0.61176471F, 1.0F, 3);
        item("soul_of_sight", 0.6F, 0.96078431F, 0.50196078F, 3);
        item("soul_of_fright", 1.0F, 0.66666667F, 0.4F, 3);
        item("soul_of_bright", 1.0F, 0.94117647F, 0.7372549F, 3);
        item("soul_of_voight", 0.66666667F, 0.53333333F, 0.9372549F, 3);
        /// 原版岩浆桶也带光，等级比无底桶低。
        add(Items.LAVA_BUCKET, OpalColor.of(1.0F, 0.52941176F, 0.21960784F), 6);
        /// 以太砖系列与以太块：手持时与方块同色，微弱发光（等级 2）。
        item("aetherium_block", 0.76078431F, 0.54117647F, 1.0F, 2);
        item("aetherium_bricks", 0.76078431F, 0.54117647F, 1.0F, 2);
        item("aetherium_bricks_slab", 0.76078431F, 0.54117647F, 1.0F, 2);
        item("aetherium_bricks_stairs", 0.76078431F, 0.54117647F, 1.0F, 2);
        item("aetherium_bricks_wall", 0.76078431F, 0.54117647F, 1.0F, 2);
    }

    // ── 生物 ────────────────────────────────────────────────────────────────

    private void creatures() {
        entity("dungeon_spirit", 0.56470588F, 0.8745098F, 1.0F, 6);
        entity("illuminant_bat", 0.980392F, 0.505882F, 0.843137F, 6);
        entity("glowing_mooshroom", 0.588235F, 0.752941F, 1.0F, 4);
        entity("glowing_cluckshroom", 0.592157F, 0.756863F, 1.0F, 4);
        entity("blood_jelly", 1.0F, 0.4F, 0.470588F, 5);
        entity("fungo_fish", 0.545098F, 0.72549F, 1.0F, 4);
        entity("ice_elemental", 0.60392157F, 0.8745098F, 1.0F, 6);
        entity("blue_jellyfish", 0.46666667F, 0.7254902F, 1.0F, 5);
        entity("green_jellyfish", 0.46666667F, 1.0F, 0.66666667F, 5);
        entity("pink_jellyfish", 1.0F, 0.6F, 0.8F, 5);
        entity("glowing_snail", 0.33333333F, 0.6F, 1.0F, 5);
        entity("magma_snail", 1.0F, 0.52941176F, 0.21960784F, 5);
        entity("hell_butterfly", 1.0F, 0.52941176F, 0.21960784F, 5);
        entity("lightning_bug", 1.0F, 0.94117647F, 0.60392157F, 5);
        entity("firefly", 1.0F, 0.807843F, 0.466667F, 4);
        entity("luminous_slime", 0.937255F, 0.333333F, 1.0F, 5);

        /// 彩虹循环：妖精（fealing）和棱彩蜻蜓（prismatic_lacewing）共用同一组颜色。
        OpalColor[] rainbow = {
                OpalColor.of(1.0F, 0.4F, 0.53333333F),
                OpalColor.of(1.0F, 0.85098039F, 0.4F),
                OpalColor.of(0.46666667F, 0.90196078F, 0.63921569F),
                OpalColor.of(0.4745098F, 0.8745098F, 1.0F),
                OpalColor.of(0.58823529F, 0.58039216F, 1.0F),
                OpalColor.of(0.9372549F, 0.6F, 1.0F)
        };
        entityCycle("fealing", 5, 120, rainbow);
        entityCycle("prismatic_lacewing", 5, 120, rainbow);

        // HSV 色相每六分之一圈切换一次主色，取这六个端点即可让彩光按体色插值。
        OpalColor[] slimeColors = new OpalColor[6];
        for (int i = 0; i < slimeColors.length; i++) {
            slimeColors[i] = OpalColor.of(WeatherSlime.rainbowColor((float) i / slimeColors.length));
        }
        entityCycle("rainbow_slime", WeatherSlime.RAINBOW_LIGHT_LEVEL, WeatherSlime.RAINBOW_PERIOD, slimeColors);

        /// 妖精按变体分三种颜色。
        EntityType<?> fairy = entity("fairy");
        fairy(fairy, "blue", 0.294118F, 0.635294F, 1.0F);
        fairy(fairy, "green", 0.258824F, 1.0F, 0.537255F);
        fairy(fairy, "pink", 1.0F, 0.32549F, 0.662745F);
    }

    private void fairy(EntityType<?> type, String variant, float r, float g, float b) {
        add(type, stateDefinition(OpalColor.of(r, g, b), 5, null, fairyVariantState(variant)));
    }

    // ── 相位刃 ──────────────────────────────────────────────────────────────

    /// 相位刃/相位剑：手持且开启时发光；射弹按携带的物品区分颜色。
    ///
    /// 物品条件是「`confluence_magic_lib:nbt` 组件里的 `isTurnOn` 为 1 且相位刃可用」，
    /// 后者由 `OpalLightIntegration` 注册的自定义条件实现（投掷出去后手上那把不再发光）。
    ///
    /// 注意两种射弹实体的规则里都同时登记了相位刃和相位剑的物品条件：射弹实体只负责发光，
    /// 具体颜色完全由它携带的物品决定，多登记另一套条件只是让匹配表更完整。
    private void phaseblades() {
        LightStatePredicate itemState = phasebladeItemState();
        Item[] blades = new Item[PHASE_COLORS.length];
        Item[] sabers = new Item[PHASE_COLORS.length];
        for (int i = 0; i < PHASE_COLORS.length; i++) {
            OpalColor color = OpalColor.of(PHASE_RGB[i][0], PHASE_RGB[i][1], PHASE_RGB[i][2]);
            blades[i] = item(PHASE_COLORS[i] + "_phaseblade");
            sabers[i] = item(PHASE_COLORS[i] + "_phasesaber");
            add(blades[i], stateDefinition(color, 12, itemState, null));
            add(sabers[i], stateDefinition(color, 12, itemState, null));
        }
        EntityType<?> bladeProjectile = entity("phaseblade");
        EntityType<?> saberProjectile = entity("phasesaber");
        for (Item[] group : new Item[][]{blades, sabers}) {
            for (int i = 0; i < group.length; i++) {
                DynamicLightDefinition definition = projectileDefinition(group[i], PHASE_RGB[i]);
                add(bladeProjectile, definition);
                add(saberProjectile, definition);
            }
        }
    }

    /// 物品与投出的棒共用光色，射弹按同步的物品栈匹配。
    private void glowsticks() {
        EntityType<?> projectile = entity("glowstick");
        for (var item : ConsumableItems.ITEMS.getEntries()) {
            if (!(item.get() instanceof GlowstickItem stick)) continue;
            GlowstickItem.Kind kind = stick.kind;
            if (kind == GlowstickItem.Kind.RAINBOW) {
                List<OpalColor> colors = new ArrayList<>();
                for (int i = 0; i < 6; i++) {
                    colors.add(OpalColor.of(GlowstickItem.rainbowColor(i * GlowstickItem.RAINBOW_PERIOD / 6.0F)));
                }
                var pattern = new LightDataLoader.CyclePattern(colors, GlowstickItem.RAINBOW_PERIOD, 2);
                add(stick, new DynamicLightDefinition(colors.get(0), kind.brightness, Optional.of(pattern), Optional.empty()));
                add(projectile, new DynamicLightDefinition(colors.get(0), kind.brightness, Optional.of(pattern), Optional.empty(),
                        Optional.empty(), Optional.of(projectileItemState(stick))));
            } else {
                OpalColor color = OpalColor.of(kind.color);
                add(stick, color, kind.brightness);
                add(projectile, stateDefinition(color, kind.brightness, null, projectileItemState(stick)));
            }
        }
    }

    private DynamicLightDefinition projectileDefinition(Item projectileItem, float[] rgb) {
        return stateDefinition(OpalColor.of(rgb[0], rgb[1], rgb[2]), 12, null, projectileItemState(projectileItem));
    }

    // ── 命名分区 ────────────────────────────────────────────────────────────

    /// 状态效果 / 爆炸 / 弹幕命中的闪光，由 `OpalLightIntegration#flash` 按 id 查询。
    private void effects() {
        named("effects", "effect_shine", 1.0F, 0.94901961F, 0.75294118F, 10);
        named("effects", "effect_glowing", 1.0F, 0.94901961F, 0.75294118F, 10);
        named("effects", "explosion", 1.0F, 0.70196078F, 0.4F, 15);
        named("effects", "silver_impact", 0.90980392F, 0.95686275F, 1.0F, 7);
        named("effects", "crystal_impact", 0.93333333F, 0.6F, 1.0F, 6);
        named("effects", "chlorophyte_impact", 0.53333333F, 0.91372549F, 0.43137255F, 6);
        named("effects", "luminite_impact", 0.56470588F, 1.0F, 0.80784314F, 12);
    }

    /// 粒子发射器的光，由 `OpalLightIntegration#collectParticleEmitters` 按粒子 id 查询。
    private void particles() {
        named("particles", "thunderstrike_spark", 0.16F, 0.55F, 1.0F, 9);
        named("particles", "thunderstrike_preview", 0.16F, 0.55F, 1.0F, 4);
        named("particles", "thunderstrike_impact", 0.16F, 0.55F, 1.0F, 13);
    }

    // ── 工具方法 ────────────────────────────────────────────────────────────

    private void block(String path, float r, float g, float b) {
        add(block(path), OpalColor.of(r, g, b));
    }

    private void item(String path, float r, float g, float b, int lightLevel) {
        add(item(path), OpalColor.of(r, g, b), lightLevel);
    }

    private void entity(String path, float r, float g, float b, int lightLevel) {
        add(entity(path), OpalColor.of(r, g, b), lightLevel);
    }

    private void named(String section, String path, float r, float g, float b, int lightLevel) {
        addNamed(section, Confluence.asResource(path), OpalColor.of(r, g, b), lightLevel);
    }

    private void entityCycle(String path, int lightLevel, int periodTicks, OpalColor... colors) {
        var pattern = new LightDataLoader.CyclePattern(List.of(colors), periodTicks, 2);
        add(entity(path), new DynamicLightDefinition(colors[0], lightLevel, Optional.of(pattern), Optional.empty()));
    }

    private static DynamicLightDefinition stateDefinition(OpalColor color, int lightLevel,
                                                          LightStatePredicate itemState, LightStatePredicate entityState) {
        return new DynamicLightDefinition(color, lightLevel, Optional.empty(), Optional.empty(),
                Optional.ofNullable(itemState), Optional.ofNullable(entityState));
    }

    /// 物品条件：PortLib 序列化出的 `confluence_magic_lib:nbt` 组件里 `isTurnOn` 为 1，且相位刃可用。
    private static LightStatePredicate phasebladeItemState() {
        JsonObject conditions = new JsonObject();
        conditions.addProperty(PHASEBLADE_AVAILABLE, true);
        JsonObject state = new JsonObject();
        state.addProperty("nbt", PHASEBLADE_NBT);
        state.add("conditions", conditions);
        return LightStatePredicate.ITEM_CODEC.parse(JsonOps.INSTANCE, state).result()
                .orElseThrow(() -> new IllegalStateException("Invalid item light state: " + state));
    }

    /// 实体条件：相位刃射弹携带的物品是 `projectileItem`。
    private static LightStatePredicate projectileItemState(Item projectileItem) {
        JsonObject conditions = new JsonObject();
        conditions.addProperty(PROJECTILE_ITEM, BuiltInRegistries.ITEM.getKey(projectileItem).toString());
        JsonObject state = new JsonObject();
        state.add("conditions", conditions);
        return LightStatePredicate.ENTITY_CODEC.parse(JsonOps.INSTANCE, state).result()
                .orElseThrow(() -> new IllegalStateException("Invalid entity light state: " + state));
    }

    /// 实体条件：妖精变体是 `variant`。
    private static LightStatePredicate fairyVariantState(String variant) {
        JsonObject conditions = new JsonObject();
        conditions.addProperty(FAIRY_VARIANT, variant);
        JsonObject state = new JsonObject();
        state.add("conditions", conditions);
        return LightStatePredicate.ENTITY_CODEC.parse(JsonOps.INSTANCE, state).result()
                .orElseThrow(() -> new IllegalStateException("Invalid entity light state: " + state));
    }

    private static Block block(String path) {
        ResourceLocation id = Confluence.asResource(path);
        Block block = BuiltInRegistries.BLOCK.get(id);
        if (block == Blocks.AIR) throw new IllegalArgumentException("Unknown block: " + id);
        return block;
    }

    private static Item item(String path) {
        ResourceLocation id = Confluence.asResource(path);
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == Items.AIR) throw new IllegalArgumentException("Unknown item: " + id);
        return item;
    }

    private static EntityType<?> entity(String path) {
        ResourceLocation id = Confluence.asResource(path);
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(id);
        if (type == null) throw new IllegalArgumentException("Unknown entity type: " + id);
        return type;
    }
}
