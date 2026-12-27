package org.confluence.mod.client.effect;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.confluence.lib.util.LibRenderUtils;
import org.confluence.mod.common.entity.projectile.GlowstickProjectile;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.block.ChestBlocks;
import org.confluence.mod.common.init.block.OreBlocks;
import org.confluence.mod.common.init.item.ConsumableItems;
import org.confluence.mod.common.item.common.GlowstickItem;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.mesdag.portlib.client.PortDeltaTicker;
import org.mesdag.portlib.wrapper.common.PortTags;

import java.util.Comparator;
import java.util.function.Consumer;

import static org.confluence.mod.client.ModKeyBindings.SHOW_DETAIL_SPECULAR;
import static org.confluence.mod.common.init.block.FunctionalBlocks.*;
import static org.confluence.mod.common.init.block.NatureBlocks.LIFE_CRYSTAL_BLOCK;
import static org.confluence.mod.common.init.block.NatureBlocks.LIFE_FRUIT;
import static org.confluence.mod.common.init.block.OreBlocks.*;
import static org.confluence.mod.common.init.item.MaterialItems.*;

/// 药水和荧光棒共享已加载区段的候选方块，各自决定范围和显示方式。
public final class SpelunkerHelper extends AbstractBufferManager {
    /// 同种方块间距平方小于 50 时合并。8 格分桶只需检查相邻的 26 个桶和自身。
    private static final int CENTER_SPACING_SQR = 50;
    private static final int BIN_SIZE = 8;
    /// 每 tick 最多展开 6 个可能有目标的区段。已扫区段 20 tick 后重新排队，发现新增方块。
    private static final int SCANS_PER_TICK = 6;
    private static final int RESCAN_TICKS = 20;
    /// 每处宝藏错开闪烁的起始时刻，周期和持续时间均以 tick 计。
    private static final int SPARKLE_PERIOD = 16;
    private static final int SPARKLE_DURATION = 7;
    private static final Comparator<ScanSection> SCAN_ORDER = Comparator.comparingLong((ScanSection s) -> s.nextScan)
            .thenComparingDouble(s -> s.distance);
    private static final Comparator<Marker> CENTER_ORDER = Comparator.comparing((Marker m) -> !m.center)
            .thenComparingInt(m -> -m.alpha).thenComparingLong(m -> m.pos.asLong());
    private static @Nullable SpelunkerHelper active;

    private final Reference2ObjectOpenHashMap<Block, Target> targets = new Reference2ObjectOpenHashMap<>();
    private final Long2ObjectOpenHashMap<ScanSection> sections = new Long2ObjectOpenHashMap<>();
    private final ObjectArrayList<ScanSection> queue = new ObjectArrayList<>();
    private final Long2ObjectOpenHashMap<Marker> visible = new Long2ObjectOpenHashMap<>();
    private final ObjectArrayList<Marker> centers = new ObjectArrayList<>();
    private final LongArrayList sparkles = new LongArrayList();
    private final Matrix4f viewProjection = new Matrix4f();
    private final Matrix4f modelView = new Matrix4f();
    private BlockPos origin = BlockPos.ZERO;
    private Vec3 camera = Vec3.ZERO;
    private long tick;
    private boolean centersDirty;
    private boolean meshDirty;
    private boolean overlayReady;

    private SpelunkerHelper() {
        super(VertexFormat.Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR, VertexBuffer.Usage.DYNAMIC);
        registerTargets();
    }

    /// 客户端 tick 结束时收集来源。重叠的药水、双手及射弹共用候选，每格只显示一次。
    public static void tick(LocalPlayer player) {
        ClientLevel level = (ClientLevel) player.level();
        if (active != null) active.sections.values().forEach(ScanSection::resetSources);
        if (player.hasEffect(ModEffects.SPELUNKER.get())) {
            int range = ModEffects.SPELUNKER.get().range;
            getOrCreate().include(level, player.position(), range, section -> section.treasureRangeSqr = range * range);
        }
        if (player.hasEffect(ModEffects.DANGER_SENSE.get())) {
            int range = ModEffects.DANGER_SENSE.get().range;
            getOrCreate().include(level, player.position(), range, section -> section.dangerRangeSqr = range * range);
        }
        int heldRange = Math.max(detectionRange(player.getMainHandItem()), detectionRange(player.getOffhandItem()));
        if (heldRange > 0) {
            getOrCreate().includeGlowstick(level, player.position(), heldRange);
        }
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof GlowstickProjectile stick && !stick.isRemoved()) {
                int range = stick.glowstick().detectionRange;
                if (range > 0) {
                    getOrCreate().includeGlowstick(level, stick.position(), range);
                }
            }
        }
        if (active == null) return;
        active.sections.values().removeIf(section -> section.treasureRangeSqr == 0 && section.dangerRangeSqr == 0 && section.glowsticks.isEmpty());
        if (active.sections.isEmpty()) {
            clear();
        } else {
            active.update(level, player.position());
        }
    }

    /// 只在世界半透明方块阶段调用。投影矩阵与相机位置在这一帧一起保存。
    public static void renderLevel(RenderLevelStageEvent event) {
        if (active != null) active.renderFrame(event);
    }

    public static void renderOverlay(GuiGraphics graphics, PortDeltaTicker deltaTicker) {
        SpelunkerHelper helper = active;
        if (helper == null || !helper.overlayReady) return;
        helper.overlayReady = false;
        if (Minecraft.getInstance().options.hideGui) return;
        if (!helper.sparkles.isEmpty()) {
            helper.renderSparkles(graphics, deltaTicker.getGameTimeDeltaPartialTick(false));
        }
        if (!SHOW_DETAIL_SPECULAR.get().isDown()) return;

        Vector4f clip = new Vector4f();
        for (Marker marker : helper.centers) {
            ItemStack icon = marker.target.icon;
            if (icon.isEmpty()) continue;
            Vec3 relative = marker.pos.getCenter().subtract(helper.camera);
            if (!helper.project(graphics, relative, clip)) continue;
            float scale = Mth.clamp(12.0F / (float) relative.length(), 0.4F, 1.5F);
            if (overlapsHotbar(graphics, clip, 8.0F * scale)) continue;
            graphics.pose().pushPose();
            // renderFakeItem 自带 +150 的深度，快捷栏背景位于 -90，图标连同立体模型都应留在 HUD 后面。
            graphics.pose().translate(clip.x, clip.y, -300.0F);
            graphics.pose().scale(scale, scale, 1);
            graphics.renderFakeItem(icon, -8, -8);
            graphics.pose().popPose();
        }
    }

    public static void clear() {
        if (active != null) {
            active.close();
            active = null;
        }
    }

    private void buildBuffer(BufferBuilder buffer) {
        // 同种矿物只合并图标，描边仍覆盖每个方块的外露边缘。
        for (Marker marker : visible.values()) {
            BlockPos pos = marker.pos;
            int rgb = marker.target.color;
            LibRenderUtils.renderDebugBlock(
                    buffer, pos.subtract(origin), 1, rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, marker.alpha,
                    exposed(marker, pos.above()), exposed(marker, pos.below()),
                    exposed(marker, pos.north()), exposed(marker, pos.south()),
                    exposed(marker, pos.east()), exposed(marker, pos.west())
            );
        }
    }

    private static int detectionRange(ItemStack stack) {
        return stack.getItem() instanceof GlowstickItem stick ? stick.detectionRange : 0;
    }

    private static SpelunkerHelper getOrCreate() {
        if (active == null) active = new SpelunkerHelper();
        return active;
    }

    private void renderFrame(RenderLevelStageEvent event) {
        this.overlayReady = false;
        if (visible.isEmpty() && sparkles.isEmpty()) return;

        if (meshDirty && !visible.isEmpty()) {
            this.origin = centers.get(0).pos;
            rebuild(this::buildBuffer);
            this.meshDirty = false;
        }

        Matrix4f view = event.getPoseStack().last().pose();
        Matrix4f projection = event.getProjectionMatrix();
        this.camera = event.getCamera().getPosition();
        if (!sparkles.isEmpty() || SHOW_DETAIL_SPECULAR.get().isDown()) {
            viewProjection.set(projection).mul(view);
            this.overlayReady = true;
        }
        if (visible.isEmpty()) return;

        // 双精度求出锚点相对相机的位置，避免在远坐标下丢失相机的小数位。
        modelView.set(view).translate((float) (origin.getX() - camera.x), (float) (origin.getY() - camera.y), (float) (origin.getZ() - camera.z));
        draw(buffer -> {
            boolean depth = LibRenderUtils.isDepthTestEnabled();
            boolean blend = LibRenderUtils.isBlendEnabled();
            if (depth) RenderSystem.disableDepthTest();
            if (!blend) RenderSystem.enableBlend();
            try {
                buffer.drawWithShader(modelView, projection, GameRenderer.getPositionColorShader());
            } finally {
                if (!blend) RenderSystem.disableBlend();
                if (depth) RenderSystem.enableDepthTest();
            }
        });
    }

    private boolean project(GuiGraphics graphics, Vec3 relative, Vector4f clip) {
        clip.set((float) relative.x, (float) relative.y, (float) relative.z, 1).mul(viewProjection);
        if (
                !clip.isFinite()
                        || clip.w <= 0
                        || Math.abs(clip.x) > clip.w
                        || Math.abs(clip.y) > clip.w
                        || Math.abs(clip.z) > clip.w
        ) {
            return false;
        }
        clip.x = (1 + clip.x / clip.w) * graphics.guiWidth() * 0.5F;
        clip.y = (1 - clip.y / clip.w) * graphics.guiHeight() * 0.5F;
        return true;
    }

    /// 沿用涂蜡粒子的灰白十字纹理。投影后统一绘制，埋在石头里的宝藏也能闪烁。
    private void renderSparkles(GuiGraphics graphics, float partialTick) {
        VertexConsumer vertices = graphics.bufferSource().getBuffer(ModRenderTypes.SPELUNKER_SPARKLE);
        Matrix4f pose = graphics.pose().last().pose();
        Vector4f clip = new Vector4f();
        for (int i = 0; i < sparkles.size(); i++) {
            BlockPos pos = BlockPos.of(sparkles.getLong(i));
            long seed = Mth.getSeed(pos);
            float age = sparkleAge(seed) + partialTick;
            float pulse = Mth.sin(Mth.PI * age / SPARKLE_DURATION);
            double dx = ((seed >> 8 & 255) / 255.0 - 0.5) * 0.7;
            double dy = ((seed >> 16 & 255) / 255.0 - 0.5) * 0.7;
            Vec3 relative = pos.getCenter().add(dx, dy + age * 0.018, 0).subtract(camera);
            if (!project(graphics, relative, clip)) continue;

            float size = Mth.clamp(48.0F / clip.w, 1.8F, 6.0F) * (0.45F + 0.55F * pulse);
            if (overlapsHotbar(graphics, clip, size)) continue;
            int alpha = (int) (255 * pulse);
            sparkleVertex(vertices, pose, clip.x - size, clip.y - size, 0, 0, alpha);
            sparkleVertex(vertices, pose, clip.x - size, clip.y + size, 0, 1, alpha);
            sparkleVertex(vertices, pose, clip.x + size, clip.y + size, 1, 1, alpha);
            sparkleVertex(vertices, pose, clip.x + size, clip.y - size, 1, 0, alpha);
        }
        graphics.bufferSource().endBatch(ModRenderTypes.SPELUNKER_SPARKLE);
    }

    /// 快捷栏底图半透明。按 GUI 坐标避开 182 像素主栏、两侧各 29 像素的副手和攻击指示区域。
    private static boolean overlapsHotbar(GuiGraphics graphics, Vector4f center, float halfSize) {
        return center.y + halfSize > graphics.guiHeight() - 23
                && Math.abs(center.x - graphics.guiWidth() / 2) < 91 + 29 + halfSize;
    }

    private int sparkleAge(long seed) {
        return Math.floorMod(tick + seed, SPARKLE_PERIOD);
    }

    private static void sparkleVertex(VertexConsumer vertices, Matrix4f pose, float x, float y, float u, float v, int alpha) {
        vertices.vertex(pose, x, y, 0).uv(u, v).color(255, 232, 137, alpha).endVertex();
    }

    private boolean exposed(Marker marker, BlockPos neighbor) {
        Marker other = visible.get(neighbor.asLong());
        return other == null || other.block != marker.block;
    }

    private void includeGlowstick(ClientLevel level, Vec3 position, int range) {
        include(level, position, range, section -> {
            section.glowsticks.add(position);
            section.glowstickRangeSqr = range * range;
        });
    }

    private void include(ClientLevel level, Vec3 center, int range, Consumer<ScanSection> register) {
        if (range <= 0) return;
        int minY = Math.max(level.getMinSection(), SectionPos.blockToSectionCoord(Mth.floor(center.y - range)));
        int maxY = Math.min(level.getMaxSection() - 1, SectionPos.blockToSectionCoord(Mth.floor(center.y + range)));
        int maxX = SectionPos.blockToSectionCoord(Mth.floor(center.x + range));
        int maxZ = SectionPos.blockToSectionCoord(Mth.floor(center.z + range));
        for (int x = SectionPos.blockToSectionCoord(Mth.floor(center.x - range)); x <= maxX; x++) {
            double dx = distanceToSection(center.x, x);
            for (int z = SectionPos.blockToSectionCoord(Mth.floor(center.z - range)); z <= maxZ; z++) {
                double dz = distanceToSection(center.z, z);
                for (int y = minY; y <= maxY; y++) {
                    double dy = distanceToSection(center.y, y);
                    double distance = dx * dx + dy * dy + dz * dz;
                    if (distance > (double) range * range) continue;
                    long key = SectionPos.asLong(x, y, z);
                    ScanSection section = sections.get(key);
                    if (section == null) {
                        section = new ScanSection(key, tick);
                        sections.put(key, section);
                    }
                    register.accept(section);
                    section.distance = Math.min(section.distance, distance);
                }
            }
        }
    }

    private static double distanceToSection(double coordinate, int section) {
        int min = SectionPos.sectionToBlockCoord(section);
        return coordinate - Mth.clamp(coordinate, min + 0.5, min + 15.5);
    }

    private void update(ClientLevel level, Vec3 player) {
        this.tick++;
        this.overlayReady = false;
        sparkles.clear();
        queue.clear();
        queue.addAll(sections.values());
        queue.sort(SCAN_ORDER);
        int remaining = SCANS_PER_TICK;
        for (ScanSection section : queue) {
            int x = SectionPos.x(section.key);
            int y = SectionPos.y(section.key);
            int z = SectionPos.z(section.key);
            LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
            if (chunk == null) {
                sections.remove(section.key);
                continue;
            }
            LevelChunkSection data = chunk.getSection(level.getSectionIndexFromSectionY(y));
            if (data.hasOnlyAir()) {
                section.positions.clear();
                continue;
            }
            if (section.nextScan <= tick && remaining > 0) {
                section.positions.clear();
                if (data.maybeHas(this::isTarget)) {
                    scan(data, section.positions, x, y, z);
                    remaining--;
                }
                section.nextScan = tick + RESCAN_TICKS;
            }
            collect(level, player, section, data);
        }
        if (visible.values().removeIf(marker -> marker.lastSeen != tick)) {
            this.centersDirty = true;
        }
        if (centersDirty) {
            selectCenters();
            this.centersDirty = false;
            this.meshDirty = true;
            if (visible.isEmpty()) close();
        }
    }

    private boolean isTarget(BlockState state) {
        return targets.containsKey(state.getBlock()) || state.is(PortTags.Blocks.ORES);
    }

    private void scan(LevelChunkSection data, LongArrayList positions, int sectionX, int sectionY, int sectionZ) {
        int minX = SectionPos.sectionToBlockCoord(sectionX);
        int minY = SectionPos.sectionToBlockCoord(sectionY);
        int minZ = SectionPos.sectionToBlockCoord(sectionZ);
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    BlockState state = data.getBlockState(x, y, z);
                    if (!state.isAir() && isTarget(state)) {
                        positions.add(BlockPos.asLong(minX + x, minY + y, minZ + z));
                    }
                }
            }
        }
    }

    private void collect(ClientLevel level, Vec3 player, ScanSection section, LevelChunkSection data) {
        for (int index = 0; index < section.positions.size(); index++) {
            long key = section.positions.getLong(index);
            int x = BlockPos.getX(key);
            int y = BlockPos.getY(key);
            int z = BlockPos.getZ(key);
            // 已有位置每 tick 复核，挖空或换矿不必等下次区段扫描。
            BlockState state = data.getBlockState(x & 15, y & 15, z & 15);
            Block block = state.getBlock();
            Target target = targets.get(block);
            if (state.isAir() || (target == null && !state.is(PortTags.Blocks.ORES))) continue;
            boolean danger = target != null && target.danger;
            // 荧光棒只产生十字闪烁。只有药水范围内的方块才能进入描边和详情图标集合。
            if (
                    !danger
                            && !section.glowsticks.isEmpty()
                            && sparkleAge(Mth.getSeed(x, y, z)) < SPARKLE_DURATION
            ) {
                for (Vec3 source : section.glowsticks) {
                    if (
                            source.distanceToSqr(x + 0.5, y + 0.5, z + 0.5) <= section.glowstickRangeSqr
                    ) {
                        sparkles.add(key);
                        break;
                    }
                }
            }
            int rangeSqr = danger ? section.dangerRangeSqr : section.treasureRangeSqr;
            if (rangeSqr == 0) continue;
            double distanceSqr = player.distanceToSqr(x + 0.5, y + 0.5, z + 0.5);
            int alpha = (int) (204 * (1 - distanceSqr / rangeSqr));
            if (alpha <= 0) continue;

            Marker marker = visible.get(key);
            if (marker == null || marker.block != block) {
                BlockPos pos = new BlockPos(x, y, z);
                if (target == null) {
                    int color = state.getMapColor(level, pos).calculateRGBColor(MapColor.Brightness.HIGH);
                    target = new Target(color, block.asItem().getDefaultInstance(), false);
                }
                marker = new Marker(pos, block, target);
                visible.put(key, marker);
                this.centersDirty = true;
            }
            marker.lastSeen = tick;
            if (marker.alpha != alpha) {
                marker.alpha = alpha;
                this.meshDirty = true;
            }
        }
    }

    private void selectCenters() {
        // 先沿用仍有效的中心。其余位置优先选择近处，同距离按坐标固定顺序。
        centers.clear();
        centers.addAll(visible.values());
        centers.sort(CENTER_ORDER);
        Long2ObjectOpenHashMap<ObjectArrayList<Marker>> bins = new Long2ObjectOpenHashMap<>();
        for (Marker marker : centers) {
            if (marker.target.danger) {
                marker.center = true;
                continue;
            }
            int x = Math.floorDiv(marker.pos.getX(), BIN_SIZE);
            int y = Math.floorDiv(marker.pos.getY(), BIN_SIZE);
            int z = Math.floorDiv(marker.pos.getZ(), BIN_SIZE);
            marker.center = !hasNearbyCenter(bins, marker, x, y, z);
            if (marker.center) {
                bins.computeIfAbsent(BlockPos.asLong(x, y, z), key -> new ObjectArrayList<>()).add(marker);
            }
        }
        centers.removeIf(marker -> !marker.center);
    }

    private static boolean hasNearbyCenter(Long2ObjectOpenHashMap<ObjectArrayList<Marker>> bins, Marker marker, int x, int y, int z) {
        for (int i = x - 1; i <= x + 1; i++) {
            for (int j = y - 1; j <= y + 1; j++) {
                for (int k = z - 1; k <= z + 1; k++) {
                    ObjectArrayList<Marker> bucket = bins.get(BlockPos.asLong(i, j, k));
                    if (bucket == null) continue;
                    for (Marker center : bucket) {
                        if (
                                center.block == marker.block
                                        && center.pos.distSqr(marker.pos) < CENTER_SPACING_SQR
                        ) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private void treasure(int color, Item icon, Block... blocks) {
        Target target = new Target(color, icon.getDefaultInstance(), false);
        for (Block block : blocks) targets.put(block, target);
    }

    private void danger(Block block, Item icon) {
        targets.put(block, new Target(0xff4600, icon.getDefaultInstance(), true));
    }

    private void registerTargets() {
        treasure(0x5f2000, Items.NETHERITE_SCRAP, Blocks.ANCIENT_DEBRIS);
        treasure(
                0xbdfeff, Items.DIAMOND,
                Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE,
                CORRUPTION_DIAMOND_ORE.get(), SANCTIFICATION_DIAMOND_ORE.get(), FLESHIFICATION_DIAMOND_ORE.get()
        );
        treasure(
                0xa80000, RUBY.get(),
                RUBY_ORE.get(), DEEPSLATE_RUBY_ORE.get(),
                CORRUPTION_RUBY_ORE.get(), SANCTIFICATION_RUBY_ORE.get(), FLESHIFICATION_RUBY_ORE.get()
        );
        treasure(0xa85c00, AMBER.get(), AMBER_ORE.get(), CORRUPTION_AMBER_ORE.get(), SANCTIFICATION_AMBER_ORE.get(), FLESHIFICATION_AMBER_ORE.get());
        treasure(
                0xa88300, TOPAZ.get(),
                TOPAZ_ORE.get(), DEEPSLATE_TOPAZ_ORE.get(),
                CORRUPTION_TOPAZ_ORE.get(), SANCTIFICATION_TOPAZ_ORE.get(), FLESHIFICATION_TOPAZ_ORE.get()
        );
        treasure(
                0x00a87b, JADE.get(),
                OreBlocks.JADE_ORE.get(), OreBlocks.DEEPSLATE_JADE_ORE.get(),
                OreBlocks.CORRUPTION_JADE_ORE.get(), OreBlocks.SANCTIFICATION_JADE_ORE.get(), OreBlocks.FLESHIFICATION_JADE_ORE.get()
        );
        treasure(
                0x0052a8, SAPPHIRE.get(),
                SAPPHIRE_ORE.get(), DEEPSLATE_SAPPHIRE_ORE.get(),
                CORRUPTION_SAPPHIRE_ORE.get(), SANCTIFICATION_SAPPHIRE_ORE.get(), FLESHIFICATION_SAPPHIRE_ORE.get()
        );
        treasure(
                0x7d00a8, AMETHYST.get(),
                OreBlocks.AMETHYST_ORE.get(), OreBlocks.DEEPSLATE_AMETHYST_ORE.get(),
                OreBlocks.CORRUPTION_AMETHYST_ORE.get(), OreBlocks.SANCTIFICATION_AMETHYST_ORE.get(), OreBlocks.FLESHIFICATION_AMETHYST_ORE.get()
        );
        treasure(
                0xa3ff75, Items.EMERALD,
                Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE,
                CORRUPTION_EMERALD_ORE.get(), SANCTIFICATION_EMERALD_ORE.get(), FLESHIFICATION_EMERALD_ORE.get()
        );
        treasure(
                0xbfae8f, Items.RAW_IRON,
                Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE,
                CORRUPTION_IRON_ORE.get(), SANCTIFICATION_IRON_ORE.get(), FLESHIFICATION_IRON_ORE.get()
        );
        treasure(
                0xccbe20, Items.RAW_GOLD,
                Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE,
                CORRUPTION_GOLD_ORE.get(), SANCTIFICATION_GOLD_ORE.get(), FLESHIFICATION_GOLD_ORE.get(), Blocks.GILDED_BLACKSTONE, Blocks.NETHER_GOLD_ORE
        );
        treasure(
                0x555555, Items.COAL,
                Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE,
                CORRUPTION_COAL_ORE.get(), SANCTIFICATION_COAL_ORE.get(), FLESHIFICATION_COAL_ORE.get()
        );
        treasure(
                0x97502d, Items.RAW_COPPER,
                Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE,
                CORRUPTION_COPPER_ORE.get(), SANCTIFICATION_COPPER_ORE.get(), FLESHIFICATION_COPPER_ORE.get()
        );
        treasure(
                0x96926e, RAW_TIN.get(),
                TIN_ORE.get(), DEEPSLATE_TIN_ORE.get(),
                CORRUPTION_TIN_ORE.get(), SANCTIFICATION_TIN_ORE.get(), FLESHIFICATION_TIN_ORE.get()
        );
        treasure(
                0x304963, RAW_LEAD.get(),
                LEAD_ORE.get(), DEEPSLATE_LEAD_ORE.get(),
                CORRUPTION_LEAD_ORE.get(), SANCTIFICATION_LEAD_ORE.get(), FLESHIFICATION_LEAD_ORE.get()
        );
        treasure(
                0x6a737c, RAW_SILVER.get(),
                SILVER_ORE.get(), DEEPSLATE_SILVER_ORE.get(),
                CORRUPTION_SILVER_ORE.get(), SANCTIFICATION_SILVER_ORE.get(), FLESHIFICATION_SILVER_ORE.get()
        );
        treasure(
                0x86be9c, RAW_TUNGSTEN.get(),
                TUNGSTEN_ORE.get(), DEEPSLATE_TUNGSTEN_ORE.get(),
                CORRUPTION_TUNGSTEN_ORE.get(), SANCTIFICATION_TUNGSTEN_ORE.get(), FLESHIFICATION_TUNGSTEN_ORE.get()
        );
        treasure(
                0x81b9dd, RAW_PLATINUM.get(),
                PLATINUM_ORE.get(), DEEPSLATE_PLATINUM_ORE.get(),
                CORRUPTION_PLATINUM_ORE.get(), SANCTIFICATION_PLATINUM_ORE.get(), FLESHIFICATION_PLATINUM_ORE.get()
        );
        treasure(0xec173e, ConsumableItems.LIFE_CRYSTAL.get(), LIFE_CRYSTAL_BLOCK.get());
        treasure(0xe8c314, ConsumableItems.LIFE_FRUIT.get(), LIFE_FRUIT.get());
        for (var chest : ChestBlocks.NORMAL_CHESTS) {
            treasure(0xe8c314, Items.CHEST, chest.get());
        }
        treasure(0xe8c314, Items.CHEST, Blocks.CHEST);
        treasure(
                0x687bff, Items.LAPIS_LAZULI,
                Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE,
                CORRUPTION_LAPIS_ORE.get(), SANCTIFICATION_LAPIS_ORE.get(), FLESHIFICATION_LAPIS_ORE.get()
        );
        treasure(
                0x7d0000, Items.REDSTONE,
                Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE,
                CORRUPTION_REDSTONE_ORE.get(), SANCTIFICATION_REDSTONE_ORE.get(), FLESHIFICATION_REDSTONE_ORE.get()
        );
        treasure(0x3db7b0, COLD_CRYSTAL.get(), COLD_CRYSTAL_ORE.get());
        treasure(0x62b73d, GELSTONE.get(), GELSTONE_ORE.get());
        treasure(0x4bbcff, OPAL.get(), OPAL_ORE.get());
        treasure(0xea650e, RAW_HELLSTONE.get(), HELLSTONE.get(), ASH_HELLSTONE.get());
        treasure(0xe2ccbc, Items.QUARTZ, Blocks.NETHER_QUARTZ_ORE);
        treasure(0x4bbcff, LUNARTEAR.get(), LUNARTEAR_ORE.get());
        treasure(0xe300e9, DRAGONSAL.get(), DRAGONSAL_ORE.get());
        treasure(0x0060e9, RAW_COBALT.get(), DEEPSLATE_COBALT_ORE.get());
        treasure(0xe97500, RAW_PALLADIUM.get(), DEEPSLATE_PALLADIUM_ORE.get());
        treasure(0x00e9ae, RAW_MYTHRIL.get(), DEEPSLATE_MYTHRIL_ORE.get());
        treasure(0xe300e9, RAW_ORICHALCUM.get(), DEEPSLATE_ORICHALCUM_ORE.get());
        treasure(0xe90056, RAW_ADAMANTITE.get(), DEEPSLATE_ADAMANTITE_ORE.get());
        treasure(0xf5dcff, RAW_TITANIUM.get(), DEEPSLATE_TITANIUM_ORE.get());
        treasure(0x00a41b, RAW_CHLOROPHYTE.get(), CHLOROPHYTE_ORE.get());

        danger(Blocks.POLISHED_BLACKSTONE_PRESSURE_PLATE, Items.POLISHED_BLACKSTONE_PRESSURE_PLATE);
        danger(Blocks.STONE_PRESSURE_PLATE, Items.STONE_PRESSURE_PLATE);
        danger(STONE_PRESSURE_PLATE.get(), STONE_PRESSURE_PLATE.get().asItem());
        danger(INSTANTANEOUS_EXPLOSION_TNT.get(), INSTANTANEOUS_EXPLOSION_TNT.get().asItem());
        danger(SWITCH.get(), SWITCH.get().asItem());
        danger(DART_TRAP.get(), DART_TRAP.get().asItem());
        danger(STONE_DART_TRAP.get(), STONE_DART_TRAP.get().asItem());
        danger(DEEPSLATE_DART_TRAP.get(), DEEPSLATE_DART_TRAP.get().asItem());
        danger(DEEPSLATE_PRESSURE_PLATE.get(), DEEPSLATE_PRESSURE_PLATE.get().asItem());
        danger(Blocks.TNT, Items.TNT);
        danger(Blocks.TRIPWIRE, Items.TRIPWIRE_HOOK);
        danger(Blocks.SCULK_SHRIEKER, Items.SCULK_SHRIEKER);
        danger(Blocks.SCULK_SENSOR, Items.SCULK_SENSOR);
        danger(Blocks.DETECTOR_RAIL, Items.DETECTOR_RAIL);
        danger(Blocks.ACTIVATOR_RAIL, Items.ACTIVATOR_RAIL);
        danger(Blocks.ACACIA_PRESSURE_PLATE, Items.ACACIA_PRESSURE_PLATE);
        danger(Blocks.BAMBOO_PRESSURE_PLATE, Items.BAMBOO_PRESSURE_PLATE);
        danger(Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE, Items.HEAVY_WEIGHTED_PRESSURE_PLATE);
        danger(Blocks.BIRCH_PRESSURE_PLATE, Items.BIRCH_PRESSURE_PLATE);
        danger(Blocks.CRIMSON_PRESSURE_PLATE, Items.CRIMSON_PRESSURE_PLATE);
        danger(Blocks.CHERRY_PRESSURE_PLATE, Items.CHERRY_PRESSURE_PLATE);
        danger(Blocks.WARPED_PRESSURE_PLATE, Items.WARPED_PRESSURE_PLATE);
        danger(Blocks.SPRUCE_PRESSURE_PLATE, Items.SPRUCE_PRESSURE_PLATE);
        danger(Blocks.DARK_OAK_PRESSURE_PLATE, Items.DARK_OAK_PRESSURE_PLATE);
        danger(Blocks.OAK_PRESSURE_PLATE, Items.OAK_PRESSURE_PLATE);
        danger(Blocks.JUNGLE_PRESSURE_PLATE, Items.JUNGLE_PRESSURE_PLATE);
        danger(Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE, Items.LIGHT_WEIGHTED_PRESSURE_PLATE);
        danger(Blocks.MANGROVE_PRESSURE_PLATE, Items.MANGROVE_PRESSURE_PLATE);
        danger(Blocks.COBWEB, Items.COBWEB);
        danger(Blocks.DISPENSER, Items.DISPENSER);
        danger(PLAYER_PRESSURE_PLATE.get(), PLAYER_PRESSURE_PLATE.get().asItem());
        danger(NORMAL_BOULDER.get(), NORMAL_BOULDER.get().asItem());
        danger(OAK_LOG_BOULDER.get(), OAK_LOG_BOULDER.get().asItem());
        danger(FOLLOWER_BOULDER.get(), FOLLOWER_BOULDER.get().asItem());
        danger(EXPLODE_BOULDER.get(), EXPLODE_BOULDER.get().asItem());
        danger(ROLLING_CACTUS_BOULDER.get(), ROLLING_CACTUS_BOULDER.get().asItem());
        danger(MECHANICAL_FRAGILE_SANDSTONE.get(), MECHANICAL_FRAGILE_SANDSTONE.get().asItem());
        danger(MECHANICAL_FRAGILE_OBSIDIAN_BRICKS.get(), MECHANICAL_FRAGILE_OBSIDIAN_BRICKS.get().asItem());
        danger(SCULK_TRAP.get(), SCULK_TRAP.get().asItem());
        danger(SHIMMER_TRAP.get(), SHIMMER_TRAP.get().asItem());
        danger(GRAVITATION_TRAP.get(), GRAVITATION_TRAP.get().asItem());
        danger(PNEUMATIC_TRAP.get(), PNEUMATIC_TRAP.get().asItem());
        danger(SPIKE.get(), SPIKE.get().asItem());
        danger(ChestBlocks.DEATH_GOLDEN_CHEST.get(), ChestBlocks.DEATH_GOLDEN_CHEST.asItem());
        danger(ChestBlocks.DEATH_WOODEN_CHEST.get(), ChestBlocks.DEATH_WOODEN_CHEST.asItem());
    }

    private record Target(int color, ItemStack icon, boolean danger) {}

    private static final class Marker {
        private final BlockPos pos;
        private final Block block;
        private final Target target;
        private long lastSeen;
        private int alpha;
        private boolean center;

        private Marker(BlockPos pos, Block block, Target target) {
            this.pos = pos;
            this.block = block;
            this.target = target;
        }
    }

    private static final class ScanSection {
        private final long key;
        private final LongArrayList positions = new LongArrayList();
        private final ObjectArrayList<Vec3> glowsticks = new ObjectArrayList<>();
        private long nextScan;
        private double distance = Double.MAX_VALUE;
        private int treasureRangeSqr;
        private int dangerRangeSqr;
        private int glowstickRangeSqr;

        private ScanSection(long key, long nextScan) {
            this.key = key;
            this.nextScan = nextScan;
        }

        private void resetSources() {
            glowsticks.clear();
            this.treasureRangeSqr = 0;
            this.dangerRangeSqr = 0;
            this.glowstickRangeSqr = 0;
            this.distance = Double.MAX_VALUE;
        }
    }
}
