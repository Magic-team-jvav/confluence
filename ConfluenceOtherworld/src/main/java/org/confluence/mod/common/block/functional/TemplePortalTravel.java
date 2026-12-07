package org.confluence.mod.common.block.functional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.confluence.mod.common.attachment.TemplePortalFallProtection;
import org.confluence.mod.common.data.saved.TemplePortalLinks;
import org.confluence.mod.common.init.block.FunctionalBlocks;
import org.confluence.mod.util.OverworldUtils;
import org.confluence.mod.network.s2c.TemplePortalLaunchPacketS2C;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.ArrayList;
import java.util.Optional;

/** 配对、建门与落点搜索均在开门/传送时执行，不为门注册 ticker。 */
public final class TemplePortalTravel {
    private TemplePortalTravel() {}

    public static boolean canEnter(Level level, BlockState state, Entity entity) {
        if (!(state.getBlock() instanceof TemplePortalBlock)) return false;
        boolean hanging = state.getValue(TemplePortalBlock.HANGING);
        if (OverworldUtils.isOverworld(level)) return !hanging;
        return OverworldUtils.isXen(level) && hanging
                && (entity instanceof Player || entity instanceof Mob mob && !mob.isNoAi());
    }

    public static Optional<TemplePortalFrame> findFrame(BlockGetter level, BlockPos pos, boolean hanging) {
        return TemplePortalFrame.find(pos, p -> level.getBlockState(p).is(FunctionalBlocks.TEMPLE_PORTAL_FRAME),
                p -> isPortal(level.getBlockState(p), hanging));
    }

    private static boolean isPortal(BlockState state, boolean hanging) {
        return state.is(FunctionalBlocks.TEMPLE_PORTAL) && state.getValue(TemplePortalBlock.HANGING) == hanging;
    }

    private static boolean complete(ServerLevel level, TemplePortalFrame frame, boolean hanging) {
        return frame.matches(pos -> level.getBlockState(pos).is(FunctionalBlocks.TEMPLE_PORTAL_FRAME),
                pos -> isPortal(level.getBlockState(pos), hanging));
    }

    public static boolean preparePair(ServerLevel overworld, TemplePortalFrame source) {
        return pairFromOverworld(overworld, source) != null;
    }

    private static @Nullable TemplePortalFrame pairFromOverworld(ServerLevel overworld, TemplePortalFrame source) {
        // 生成权限属于主世界入口，不能从 Xen 返回流程借用此方法补建任何门。
        if (!OverworldUtils.isOverworld(overworld)) return null;
        ServerLevel xen = OverworldUtils.getLevel(overworld.getServer(), OverworldUtils.xen());
        if (xen == null) return null;
        var links = TemplePortalLinks.get(overworld);
        var cached = links.target(source, false);
        if (cached != null && complete(xen, cached, true)) return cached;
        links.unlink(source, false);
        var target = findHighest(xen, source, true);
        if (target == null) target = buildXen(xen, source);
        if (target == null) return null;
        var owner = links.target(target, true);
        // 现存有效配对不可被另一扇同 XZ、不同高度的主世界门抢走，防止返回位置来回跳变。
        if (owner != null && !owner.equals(source) && complete(overworld, owner, false)) return null;
        links.link(source, target);
        return target;
    }

    static @Nullable TemplePortalFrame findHighest(ServerLevel level, TemplePortalFrame footprint, boolean hanging) {
        BlockPos anchor = footprint.position(1, 1);
        var chunk = level.getChunkAt(anchor);
        var sections = chunk.getSections();
        BlockPos.MutableBlockPos cursor = anchor.mutable();
        // 精确一一对应必然包含左上内格，故先查这一根锚柱，再验证整个矩形即可。
        // 由高到低遍历节段；调色板不含目标门面的节段整体跳过。空 Xen 不需逐 Y 读方块。
        // 复杂度为 O(节段数 + 锚柱候选数 × 门占地)，不会逐格扫描整个 XZ 柱体。
        for (int section = sections.length - 1; section >= 0; section--) {
            if (sections[section].hasOnlyAir() || !sections[section].maybeHas(state -> isPortal(state, hanging))) continue;
            int bottom = OverworldUtils.getMinBlockY(level) + section * 16;
            for (int y = bottom + 15; y >= bottom; y--) {
                cursor.setY(y);
                if (isPortal(chunk.getBlockState(cursor), hanging)) {
                    var candidate = footprint.atY(y);
                    if (complete(level, candidate, hanging)) return candidate;
                }
            }
        }
        return null;
    }

    private static @Nullable TemplePortalFrame buildXen(ServerLevel xen, TemplePortalFrame source) {
        if (!OverworldUtils.isXen(xen)) return null;
        int ceilingY = OverworldUtils.getMaxBlockY(xen);
        var frame = source.atY(ceilingY - 1);
        if (!OverworldUtils.isInBuildHeight(xen, frame.origin().getY())) return null;
        BlockState ceiling = FunctionalBlocks.STURDY_TEMPLE_BRICKS.get().defaultBlockState();
        BlockState rim = FunctionalBlocks.TEMPLE_PORTAL_FRAME.get().defaultBlockState();
        BlockState portal = FunctionalBlocks.TEMPLE_PORTAL.get().defaultBlockState().setValue(TemplePortalBlock.HANGING, true);
        // 按指定位置直接覆盖两层，不检查非空、可替换性或方块实体。
        // 先完成旧方块的移除回调，再建新门，防止旧门框的联动拆除把新放的门面一起清掉。
        for (int x = 0; x <= frame.innerWidth() + 1; x++) for (int z = 0; z <= frame.innerDepth() + 1; z++) {
            BlockPos pos = frame.position(x, z);
            xen.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            xen.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        for (int x = 0; x <= frame.innerWidth() + 1; x++) for (int z = 0; z <= frame.innerDepth() + 1; z++) {
            BlockPos pos = frame.position(x, z);
            boolean border = x == 0 || z == 0 || x == frame.innerWidth() + 1 || z == frame.innerDepth() + 1;
            xen.setBlock(pos.above(), ceiling, Block.UPDATE_ALL);
            xen.setBlock(pos, border ? rim : portal, Block.UPDATE_ALL);
        }
        return frame;
    }

    public static void forget(ServerLevel level, TemplePortalFrame frame) {
        if (OverworldUtils.isOverworld(level) || OverworldUtils.isXen(level)) {
            TemplePortalLinks.get(level).unlink(frame, OverworldUtils.isXen(level));
        }
    }

    public static @Nullable DimensionTransition destination(ServerLevel level, Entity entity, BlockPos pos) {
        boolean fromXen = OverworldUtils.isXen(level);
        if (!fromXen && !OverworldUtils.isOverworld(level)) return null;
        if (!canEnter(level, level.getBlockState(pos), entity)) return null;
        ServerLevel overworld = OverworldUtils.getLevel(level.getServer());
        if (overworld == null) return null;
        var source = findFrame(level, pos, fromXen).orElse(null);
        // Xen 残缺门面无法确定对应框架时，也给玩家提供出生点退路，非玩家不放行。
        if (source == null) return fromXen ? spawnFallback(overworld, entity) : null;
        if (!fromXen) {
            var target = pairFromOverworld(overworld, source);
            if (target == null) return null;
            ServerLevel xen = OverworldUtils.getLevel(level.getServer(), OverworldUtils.xen());
            // 保留精确 XZ；按实体实际高度放在门下，保证头所在格的上一格就是倒置门面。
            var dimensions = entity.getDimensions(Pose.STANDING);
            Vec3 arrival = new Vec3(entity.getX(), target.origin().getY() - Math.ceil(dimensions.height()), entity.getZ());
            if (!TemplePortalBallistics.clearPosition(xen, entity, dimensions.makeBoundingBox(arrival))) return null;
            return transition(xen, entity, arrival, Vec3.ZERO);
        }
        var target = returnTarget(overworld, level, TemplePortalLinks.get(level), source);
        if (target == null) return spawnFallback(overworld, entity);
        var launch = findLaunch(overworld, (LivingEntity) entity, target);
        if (launch != null) return transition(overworld, entity, launch.position(), launch.velocity());
        // 玩家无可达落点时回主世界出生点；非玩家生物留在 Xen，不扩大搜索上界。
        return spawnFallback(overworld, entity);
    }

    /** 返回方向只验证/匹配既有门及更新索引；这里不调用任何建门方法。 */
    static @Nullable TemplePortalFrame returnTarget(ServerLevel overworld, ServerLevel xen, TemplePortalLinks links, TemplePortalFrame source) {
        var target = links.target(source, true);
        if (target != null && complete(overworld, target, false)) return target;
        links.unlink(source, true);
        target = findHighest(overworld, source, false);
        if (target == null) return null;
        var paired = links.target(target, false);
        if (paired != null) {
            // 兼容旧存档的惰性恢复，但不能抢占另一扇仍完整的 Xen 门的配对。
            if (complete(xen, paired, true)) return source.equals(paired) ? target : null;
            links.unlink(target, false);
        }
        if (!source.equals(findHighest(xen, target, true))) return null;
        links.link(target, source);
        return target;
    }

    private static @Nullable DimensionTransition spawnFallback(ServerLevel overworld, Entity entity) {
        return entity instanceof Player ? new DimensionTransition(overworld, entity, afterArrival(Vec3.ZERO)) : null;
    }

    static @Nullable TemplePortalBallistics.Launch findLaunch(ServerLevel level, LivingEntity entity, TemplePortalFrame frame) {
        var columns = frame.rimWithoutCorners();
        // 以实际起飞的门中心为原点，比较目标方向与水平视线的夹角。
        // 用 yaw 构造水平单位向量，正上/正下看时也不会因投影接近零而翻转或失去朝向。
        Vec3 view = Vec3.directionFromRotation(0, entity.getYRot());
        columns.sort(Comparator.<BlockPos>comparingDouble(pos -> {
            double dx = pos.getX() + 0.5 - frame.centerX(), dz = pos.getZ() + 0.5 - frame.centerZ();
            return -(dx * view.x + dz * view.z) / Math.hypot(dx, dz);
        }).thenComparingDouble(pos -> Math.pow(pos.getX() + 0.5 - frame.centerX(), 2)
                + Math.pow(pos.getZ() + 0.5 - frame.centerZ(), 2)));
        boolean[] active = new boolean[columns.size()];
        java.util.Arrays.fill(active, true);
        boolean[] initialWall = new boolean[columns.size()];
        java.util.Arrays.fill(initialWall, true);
        int remaining = columns.size(), portalY = frame.origin().getY();
        int searchCeiling = OverworldUtils.getPortalSearchCeiling(level, portalY);
        int lastFloorY = Math.min(searchCeiling - 1,
                OverworldUtils.getMaxBlockY(level) - (int) Math.ceil(entity.getDimensions(Pose.STANDING).height()));
        BlockPos.MutableBlockPos floor = new BlockPos.MutableBlockPos();
        CollisionContext context = CollisionContext.of(entity);
        // 按 Y 扫描所有柱，而不是先把一根柱搜到底：第一个合格结果才是全局最低落点。
        // 同高度先检查最接近视线方向的门框格，夹角相同时再优先较近的格；四角直接排除。
        for (int y = portalY; y <= lastFloorY && remaining > 0; y++) {
            var landings = new ArrayList<Vec3>();
            for (int column = 0; column < columns.size(); column++) {
                if (!active[column]) continue;
                BlockPos rim = columns.get(column);
                floor.set(rim.getX(), y, rim.getZ());
                BlockState state = level.getBlockState(floor);
                VoxelShape collision = state.getCollisionShape(level, floor, context);
                if (collision.isEmpty()) {
                    initialWall[column] = false;
                    continue;
                }
                double top = supportHeight(collision);
                if (Double.isFinite(top) && !entity.getType().isBlockDangerous(state)) {
                    Vec3 landing = new Vec3(floor.getX() + 0.5, y + top, floor.getZ() + 0.5);
                    if (landing.y <= searchCeiling) landings.add(landing);
                }
                // 连着门框的初始连续管壁应沿墙找到管口，不能在墙的第一格就停掉。
                // 一旦经过空碰撞空间，再遇到障碍才是“中途阻断”；本层候选仍先验证，
                // 若不可达则此柱不再上搜。开启门的空碰撞形状也属于可穿越空间。
                if (!initialWall[column]) { active[column] = false; remaining--; }
            }
            // 同一方块层内，半砖等上表面高度仍不同，先按实际脚底 Y 排序再求弹道。
            // 稳定排序保留同高度的视线/距离次序，较高的平台不能抢占较低的安全落点。
            landings.sort(Comparator.comparingDouble(Vec3::y));
            for (Vec3 landing : landings) {
                Vec3 start = new Vec3(frame.centerX(), landing.y - portalY <= 3 ? portalY + 1 : landing.y - 3, frame.centerZ());
                var launch = TemplePortalBallistics.solve(level, entity, start, landing);
                if (launch != null) return launch;
            }
        }
        return null;
    }

    static double supportHeight(VoxelShape collision) {
        if (collision.isEmpty()) return Double.NaN;
        double top = Math.min(1, collision.max(Direction.Axis.Y));
        if (top <= 1.0E-6) return Double.NaN;
        // 以碰撞表面判定完整 1×1 支撑，底半砖也能落脚；不是简单要求“完整方块”。
        // 若碰撞还延伸到该格上方，后面的整个站姿体积检查会排除埋在墙内的假落点。
        VoxelShape surface = Shapes.box(0, top - 1.0E-6, 0, 1, top, 1);
        return Shapes.joinIsNotEmpty(surface, collision, BooleanOp.ONLY_FIRST) ? Double.NaN : top;
    }

    private static DimensionTransition transition(ServerLevel target, Entity entity, Vec3 position, Vec3 velocity) {
        return new DimensionTransition(target, position, velocity, entity.getYRot(), entity.getXRot(), afterArrival(velocity));
    }

    private static DimensionTransition.PostDimensionTransition afterArrival(Vec3 velocity) {
        return DimensionTransition.PLACE_PORTAL_TICKET.then(entity -> {
            TemplePortalFallProtection.grant(entity);
            entity.setOnGround(false);
            entity.setDeltaMovement(velocity);
            entity.hurtMarked = true;
            // ServerPlayer.changeDimension 不采用 DimensionTransition.speed，且客户端会重建玩家。
            // 必须在落位后另发速度包，否则服务端算对了初速度，玩家客户端仍会原地掉下去。
            if (entity instanceof ServerPlayer player) {
                if (velocity.lengthSqr() > 0) {
                    // 初次赋速时退出滑翔/创造飞行，使客户端采用已验证的重力弹道；不持续接管输入。
                    player.stopFallFlying();
                    if (player.getAbilities().flying) {
                        player.getAbilities().flying = false;
                        player.onUpdateAbilities();
                    }
                    player.setPose(Pose.STANDING);
                    // 玩家在载入时仍会更新速度、但暂不正常移动；立刻发原版速度包会消耗掉整条弧线。
                    // 用原生网络包交给客户端排队，沿用现有地形就绪回调，只在就绪后释放一次。
                    player.setDeltaMovement(Vec3.ZERO);
                    player.hurtMarked = false;
                    PacketDistributor.sendToPlayer(player, new TemplePortalLaunchPacketS2C(player.position(), velocity));
                    return;
                }
                player.connection.send(new ClientboundSetEntityMotionPacket(player));
            }
        });
    }
}
