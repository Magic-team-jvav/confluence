package org.confluence.mod.common.entity.spawn;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.AABB;
import org.confluence.lib.common.worldgen.biome.MiniBiomeType;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.ModCommonConfigs;
import org.confluence.mod.common.data.MoonPhase;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.gameevent.BlizzardGameEvent;
import org.confluence.mod.common.gameevent.BloodMoonGameEvent;
import org.confluence.mod.common.gameevent.SandstormGameEvent;
import org.confluence.mod.common.init.ModDynamicBiomes;
import org.confluence.mod.common.init.ModSecretSeeds;
import org.confluence.mod.common.wind.WindField;
import org.confluence.mod.common.wind.WindMath;
import org.confluence.mod.common.wind.WindState;
import org.confluence.mod.common.worldgen.structure.DungeonStructure;
import org.confluence.mod.util.DateUtils;
import org.confluence.mod.util.ModUtils;
import org.confluence.mod.util.OverworldUtils;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector2f;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/// 一次生成检查的输入。位置、玩家和环境均在调用判断方法时读取。
public record SpawnConditions(EntityType<? extends Mob> type, ServerLevelAccessor level,
                              MobSpawnType reason, BlockPos pos, RandomSource random) {
    public ServerLevel world() {
        return level.getLevel();
    }

    public Holder<Biome> biome() {
        return level.getBiome(pos);
    }

    /// 装备检查使用同一搜索原点和 128 格半径。
    public @Nullable Player nearestPlayer() {
        return level.getNearestPlayer(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 128, false);
    }

    public BlockState below() {
        return level.getBlockState(pos.below());
    }

    /// 当前为服务端世界且已进入困难模式。
    public boolean isHardmode() {
        return level() instanceof ServerLevel && ModUtils.isHardmode();
    }

    /// 已击败任意一个机械 Boss。
    public boolean afterMech() {
        return KillBoard.INSTANCE.isAnyMechBossDefeated();
    }

    /// 游戏内时间为白天。
    public boolean isDay() {
        return LibDateUtils.isDay(world());
    }

    /// 游戏内时间为夜晚。
    public boolean isNight() {
        return LibDateUtils.isNight(world());
    }

    /// 血月事件正在进行。
    public boolean isBloodMoon() {
        return BloodMoonGameEvent.INSTANCE.started();
    }

    /// 当前世界正在下雨，不检查生成点是否露天。
    public boolean isRaining() {
        return level() instanceof Level current && current.isRaining();
    }

    /// 生成点满足本地降雨判定。
    public boolean isRainingHere() {
        return ModUtils.isRainingAt(world(), pos());
    }

    /// 现实农历日期符合清明节判定。
    public boolean isQingming() {
        return DateUtils.isQingMing(DateUtils.getLunar());
    }

    /// 现实农历日期符合新年判定。
    public boolean isNewYear() {
        return DateUtils.isXinNian(DateUtils.getLunar());
    }

    /// 沙尘暴事件正在进行。
    public boolean isSandstorm() {
        return SandstormGameEvent.INSTANCE.started();
    }

    /// 暴雪事件正在进行。
    public boolean isBlizzard() {
        return BlizzardGameEvent.INSTANCE.started();
    }

    /// 生成点可直接看到天空。
    public boolean canSeeSky() {
        return level().canSeeSky(pos());
    }

    /// 生成点的天空光照为零，不检查方块光照。
    public boolean isDarkSky() {
        return level().getBrightness(LightLayer.SKY, pos()) == 0;
    }

    /// 附加环境只影响汇流自身的候选和放置检查。
    public boolean environment(MiniBiomeType type) {
        return type.matches(level, pos);
    }

    public boolean isUndergroundDesert() {
        return ModDynamicBiomes.sample(level, pos).isUndergroundDesert();
    }

    /// 生成点低于地牢一层上界，仅检查高度。
    public boolean isDungeonDepth() {
        return pos().getY() < DungeonStructure.getUpperBoundsFloor1();
    }

    /// 按当前维度和高度判断生成点是否处于地狱。
    public boolean isUnderworld() {
        return OverworldUtils.inUnderworld(world().dimension(), pos().getY());
    }

    /// 生成点位于洞穴层。
    public boolean isCavern() {
        return OverworldUtils.inCave(pos().getY());
    }

    /// 生成点位于地表层，低于太空层。
    public boolean isSurface() {
        return OverworldUtils.inSurface(pos().getY());
    }

    /// 生成点位于地下层，介于洞穴层与地表层之间。
    public boolean isUnderground() {
        return OverworldUtils.inUnderground(pos().getY());
    }

    /// 生成点位于洞穴层或地下层。
    public boolean isBelowSurface() {
        return OverworldUtils.belowSurface(pos().getY());
    }

    /// 生成点位于太空层，不含上方的超高空区域。
    public boolean isSpace() {
        return OverworldUtils.inSpace(pos().getY());
    }

    /// 生成点位于洞穴层、地下层或地表层。
    public boolean isBelowSpace() {
        return OverworldUtils.belowSpace(pos().getY());
    }

    /// 当前世界没有降雨，生成点是否有流体由 isFluidEmpty() 判断。
    public boolean isDry() {
        return !world().isRaining();
    }

    /// 当前瞬时风速达到大风天阈值。
    public boolean isWindy() {
        return WindState.INSTANCE.instantSpeed(world().getGameTime()) >= WindMath.WINDY_DAY_MIN;
    }

    /// 生成点位于最近玩家的上风侧，找不到玩家时不通过。
    public boolean isUpwind() {
        var player = nearestPlayer();
        if (player == null) return false;
        double x = pos().getX() + 0.5;
        double z = pos().getZ() + 0.5;
        Vector2f dir = WindField.direction(world(), WindState.INSTANCE, x, z);
        return (player.getX() - x) * dir.x + (player.getZ() - z) * dir.y > 0;
    }

    /// 当前世界启用了空岛种子。
    public boolean isSkyblock() {
        return ModSecretSeeds.SKYBLOCK.match(world());
    }

    /// 脚下方块的顶面能提供稳固支撑。
    public boolean hasSturdyGround() {
        return below().isFaceSturdy(level(), pos().below(), Direction.UP);
    }

    /// 生成点及其正上方一格均为空气。
    public boolean hasTwoAirBlocks() {
        return level().isEmptyBlock(pos()) && level().isEmptyBlock(pos().above());
    }

    /// 从生成点到建筑高度上限之间没有完整碰撞方块。
    public boolean hasClearColumn() {
        return level() instanceof Level current && hasClearColumn(current, pos());
    }

    /// 从脚下起，在水平各延伸 4 格、向下 5 层内至少有 40 个相连的沙类方块。
    public boolean hasConnectedSand() {
        return hasConnectedSand(level(), pos());
    }

    /// 执行原版 Mob 的基础生成检查。
    public boolean checkMobSpawnRules() {
        return Mob.checkMobSpawnRules(type(), level(), reason(), pos(), random());
    }

    /// 执行原版动物生成检查。
    @SuppressWarnings("unchecked")
    public boolean checkAnimalSpawnRules() {
        return Animal.checkAnimalSpawnRules((EntityType<? extends Animal>) type(), level(), reason(), pos(), random());
    }

    /// 执行原版怪物生成检查，开启忽略光照配置时改用 checkMobSpawnRules()。
    @SuppressWarnings("unchecked")
    public boolean checkMonsterSpawnRules() {
        if (ModCommonConfigs.SPAWN_WITHOUT_LIGHT.get()) return checkMobSpawnRules();
        return Monster.checkMonsterSpawnRules((EntityType<? extends Monster>) type(), level(), reason(), pos(), random());
    }

    /// 尚未进入困难模式。
    public boolean isPreHardmode() {
        return !ModUtils.isHardmode();
    }

    /// 当前维度是模组指定的主世界。
    public boolean isOverworld() {
        return world().dimension() == OverworldUtils.dimension();
    }

    /// 生成点的流体状态为空，不检查天气。
    public boolean isFluidEmpty() {
        return level().getFluidState(pos()).isEmpty();
    }

    /// 按 numerator / denominator 的概率通过，与池内抽选权重相互独立。
    public boolean chance(int numerator, int denominator) {
        return random().nextInt(denominator) < numerator;
    }

    /// 已接入人工环境的标签按生成点判定，其他标签查询真实群系。
    public boolean biome(TagKey<Biome> tag) {
        return ModDynamicBiomes.sample(level, pos).matches(tag);
    }

    /// 生成点符合指定环境或真实群系。
    public boolean biome(ResourceKey<Biome> biome) {
        return ModDynamicBiomes.sample(level, pos).matches(biome);
    }

    /// 生成点位于指定结构的某个拼接部件内。
    public boolean structure(ResourceKey<Structure> key) {
        var structure = world().registryAccess().registryOrThrow(Registries.STRUCTURE).get(key);
        return structure != null && world().structureManager().getStructureWithPieceAt(pos(), structure).isValid();
    }

    /// 生成点正下方是指定方块。
    public boolean ground(Block block) {
        return below().is(block);
    }

    /// 生成点正下方的方块带有指定标签。
    public boolean ground(TagKey<Block> tag) {
        return below().is(tag);
    }

    /// 检查 128 格内最近玩家指定装备槽的物品标签，找不到玩家时不通过。
    public boolean equipped(EquipmentSlot slot, TagKey<Item> tag) {
        var player = nearestPlayer();
        return player != null && player.getItemBySlot(slot).is(tag);
    }

    /// 检查 128 格内最近玩家指定装备槽的物品，找不到玩家时不通过。
    public boolean equipped(EquipmentSlot slot, ItemLike item) {
        var player = nearestPlayer();
        return player != null && player.getItemBySlot(slot).is(item.asItem());
    }

    /// 击杀记录中已击败指定 Boss。
    public boolean after(EntityType<?> boss) {
        return KillBoard.INSTANCE.isDefeated(boss);
    }

    /// 从生成格向水平和竖直方向分别扩展指定格数，范围内存活同类须少于 count。区块生成时跳过。
    public boolean localLimit(int count, int horizontal, int vertical) {
        if (!(level() instanceof ServerLevel server)) return true;
        AABB area = new AABB(pos()).inflate(horizontal, vertical, horizontal);
        return server.getEntities(type(), area, LivingEntity::isAlive).size() < count;
    }

    /// 当前维度已加载的存活同类少于 count。
    public boolean worldLimit(int count) {
        int found = 0;
        for (Entity entity : world().getAllEntities()) {
            if (entity.getType() == type() && entity.isAlive() && ++found >= count) return false;
        }
        return true;
    }

    /// 检查游戏日内的 tick 区间，包含两端，起点大于终点时跨日。
    public boolean time(int start, int end) {
        return LibDateUtils.isWithinDayTime(start, end, world());
    }

    /// 从生成点向上连续检查 depth 格水，包含生成点本身。
    public boolean waterDepth(int depth) {
        if (depth > level().getMaxBuildHeight() - pos().getY()) return false;
        for (int i = 0; i < depth; i++) {
            if (!level().getFluidState(pos().above(i)).is(FluidTags.WATER)) return false;
        }
        return true;
    }

    /// 当前月相与指定月相一致。
    public boolean moon(MoonPhase phase) {
        return phase.match(level().getMoonPhase());
    }

    /// 按世界种子与游戏日抽取 [0, period) 内的值，等于 offset 时通过。同一天结果固定。
    public boolean dayCycle(int period, int offset) {
        return RandomSource.create(world().getSeed() ^ (world().getDayTime() / 24000L)).nextInt(period) == offset;
    }

    /// 指定 NPC 尚未解锁，且所有区域均无该 NPC 存活。
    public boolean lockedNpc(EntityType<?> npc) {
        return !NPCSpawner.INSTANCE.isNPCUnlocked(npc) && !NPCSpawner.INSTANCE.isNpcAliveAnywhere(npc);
    }

    /// 指定 NPC 尚未解锁，且当前区域内既无该 NPC，也无存活的同类救援实体。
    public boolean rescue(EntityType<?> npc) {
        if (NPCSpawner.INSTANCE.isNPCUnlocked(npc)) return false;
        NPCSpawner.Region region = new NPCSpawner.Region(pos());
        if (NPCSpawner.INSTANCE.hasNPCAlive(region, npc)) return false;
        for (Entity entity : world().getAllEntities()) {
            if (entity.getType() == type() && entity.isAlive() && region.isOnRegion(entity.chunkPosition()))
                return false;
        }
        return true;
    }

    private static boolean hasConnectedSand(ServerLevelAccessor level, BlockPos pos) {
        ArrayDeque<BlockPos> pending = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        pending.add(pos.below());
        int count = 0;
        while (!pending.isEmpty()) {
            BlockPos next = pending.removeFirst();
            if (Math.abs(next.getX() - pos.getX()) > 4 || Math.abs(next.getZ() - pos.getZ()) > 4 || next.getY() >= pos.getY() || next.getY() < pos.getY() - 5
                    || !visited.add(next) || !level.getBlockState(next).is(BlockTags.SAND))
                continue;
            if (++count >= 40) return true;
            for (Direction direction : LibUtils.DIRECTIONS) pending.add(next.relative(direction));
        }
        return false;
    }

    private static boolean hasClearColumn(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos cursor = pos.mutable();
        while (cursor.getY() < level.getMaxBuildHeight()) {
            if (level.getBlockState(cursor).isCollisionShapeFullBlock(level, cursor)) return false;
            cursor.move(0, 1, 0);
        }
        return true;
    }
}
