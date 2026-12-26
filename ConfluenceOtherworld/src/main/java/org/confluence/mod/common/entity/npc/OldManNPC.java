package org.confluence.mod.common.entity.npc;

import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import org.confluence.lib.common.worldgen.structure.SimpleTemplatePiece;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.ModCommonConfigs;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.entity.boss.BossSummons;
import org.confluence.mod.common.entity.boss.Skeletron;
import org.confluence.mod.common.entity.npc.house.House;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.common.init.entity.NpcEntities;
import org.confluence.mod.common.worldgen.structure.DungeonStructure;
import org.confluence.mod.network.s2c.OpenNPCDialogPacketS2C;
import org.confluence.mod.util.ModUtils;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.network.PortPacketDistributor;

import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/// 老人 —— 地牢入口的诅咒 NPC。
public class OldManNPC extends BaseNPC {
    @Nullable
    private GlobalPos dungeonEntrance;

    public OldManNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    /// 按模板旋转定位入口。同一轮只检查一次各玩家附近已加载的区块。
    public static void visitEntrances(ServerLevel level, Consumer<GlobalPos> visitor) {
        Set<ChunkPos> checked = new ObjectOpenHashSet<>();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) continue;
            ChunkPos center = player.chunkPosition();
            for (int x = center.x - 1; x <= center.x + 1; x++) {
                for (int z = center.z - 1; z <= center.z + 1; z++) {
                    ChunkPos chunk = new ChunkPos(x, z);
                    if (!checked.add(chunk) || !LibUtils.hasChunk(level, x, z)) continue;
                    DungeonStructure.iterateDungeon(level, chunk, start -> {
                        for (StructurePiece piece : start.getPieces()) {
                            if (!(piece instanceof SimpleTemplatePiece gate) || !DungeonStructure.GATE.equals(gate.templateName))
                                continue;
                            BlockPos entrance = switch (gate.getRotation()) {
                                case CLOCKWISE_90 -> gate.templatePosition().offset(-15, 6, 15);
                                case CLOCKWISE_180 -> gate.templatePosition().offset(-15, 6, -15);
                                case COUNTERCLOCKWISE_90 ->
                                        gate.templatePosition().offset(15, 6, -15);
                                default -> gate.templatePosition().offset(15, 6, 15);
                            };
                            visitor.accept(GlobalPos.of(level.dimension(), entrance));
                        }
                        return false;
                    });
                }
            }
        }
    }

    @Override
    public void setHouse(House house) {
        super.setHouse(House.EMPTY);
        if (dungeonEntrance != null) restrictTo(dungeonEntrance.pos(), 8);
    }

    @Nullable
    public GlobalPos getDungeonEntrance() {
        return dungeonEntrance;
    }

    public void setDungeonEntrance(GlobalPos entrance) {
        dungeonEntrance = entrance;
        spawnAtPos = entrance.pos();
        restrictTo(entrance.pos(), 8);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (dungeonEntrance != null)
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, dungeonEntrance).result().ifPresent(value -> tag.put("DungeonEntrance", value));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("DungeonEntrance"))
            GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get("DungeonEntrance")).result().ifPresent(this::setDungeonEntrance);
    }

    /// 老人免疫敌怪及其弹体造成的伤害，但仍会受到环境、陷阱和无主爆炸伤害。
    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !(source.getEntity() instanceof Enemy) && super.hurt(source, amount);
    }

    public boolean canSummonSkeletron() {
        long dayTime = level().dayTime() % 24000;
        return dayTime >= 12000 || dayTime < 200;
    }

    public void summonSkeletron(ServerPlayer player) {
        if (!canSummonSkeletron() || getInteractingPlayer() != player || player.level() != level() || !isAlive())
            return;
        ServerLevel serverLevel = (ServerLevel) level();
        if (!serverLevel.getEntitiesOfClass(Skeletron.class, getBoundingBox().inflate(256.0), Skeletron::isAlive).isEmpty())
            return;
        Skeletron skeletron = new Skeletron(BossEntities.SKELETRON.get(), level());
        skeletron.setPos(ModUtils.getBossSpawnPosition(serverLevel, blockPosition(), true));
        if (!BossSummons.summon(serverLevel, skeletron, MobSpawnType.EVENT, player)) return;
        NPCSpawner.INSTANCE.oldManSummoned(this, skeletron);
        NPCSpawner.INSTANCE.onNPCRemoved(this);
        discard();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new NPCTradeGoal(this));
        goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        registerDoorGoal();
    }

    /// 老人守在所属地牢入口，不参与城镇住房分配。
    @Override
    protected void tickFindHouse(ServerLevel level) {}

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (hand == InteractionHand.OFF_HAND || !canStartInteraction(serverPlayer))
                return InteractionResult.SUCCESS;
            recordInteraction(serverPlayer);
            PortPacketDistributor.sendToPlayer(serverPlayer, new OpenNPCDialogPacketS2C(getId()));
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /// 老人与骷髅王按入口共用一份重生记录，区块卸载保留 UUID。
    public static final class DungeonResident {
        private @Nullable UUID oldMan;
        private @Nullable UUID skeletron;
        private long respawnAfter;

        public void read(CompoundTag tag) {
            this.oldMan = tag.hasUUID("OldMan") ? tag.getUUID("OldMan") : null;
            this.skeletron = tag.hasUUID("Skeletron") ? tag.getUUID("Skeletron") : null;
            this.respawnAfter = tag.getLong("RespawnAfter");
        }

        public void write(CompoundTag tag) {
            if (oldMan != null) tag.putUUID("OldMan", oldMan);
            if (skeletron != null) tag.putUUID("Skeletron", skeletron);
            tag.putLong("RespawnAfter", respawnAfter);
        }

        public boolean hasOldMan() {
            return oldMan != null;
        }

        public void summoned(Skeletron boss, long time) {
            this.oldMan = null;
            this.skeletron = boss.getUUID();
            this.respawnAfter = nextOldManArrival(time);
        }

        public void removed(Entity entity) {
            if (entity.getUUID().equals(oldMan)) {
                this.oldMan = null;
                this.respawnAfter = nextOldManArrival(entity.level().getDayTime());
            }
            if (entity.getUUID().equals(skeletron)) this.skeletron = null;
        }

        public void trySpawn(ServerLevel level, GlobalPos entrance) {
            if (!entrance.dimension().equals(level.dimension())) return;
            BlockPos pos = entrance.pos();
            if (level.players().stream().noneMatch(player -> !player.isSpectator() && player.distanceToSqr(pos.getCenter()) < 64 * 64))
                return;
            // UUID 未加载不等于死亡；只由死亡或销毁事件清除，防止卸载期间复制老人。
            if (oldMan != null) return;
            if (skeletron != null && respawnAfter == 0) {
                // 旧存档可能只保留了已经离场的骷髅王 UUID。
                this.respawnAfter = nextOldManArrival(level.getDayTime());
            }
            if (!entranceEntitiesLoaded(level, pos)) return;
            // 兼容旧存档：按原始出生点认领老人，不读取旧 region 的存活布尔值。
            OldManNPC existing = null;
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof OldManNPC oldMan && oldMan.isAlive()
                        && (entrance.equals(oldMan.getDungeonEntrance())
                        || oldMan.getDungeonEntrance() == null && oldMan.getSpawnAtPos().equals(pos))) {
                    existing = oldMan;
                    break;
                }
            }
            if (existing != null) {
                existing.setDungeonEntrance(entrance);
                this.oldMan = existing.getUUID();
                return;
            }
            if (respawnAfter != 0 && (!ModCommonConfigs.NPC_AUTO_RESPAWN.get()
                    || level.getDayTime() < respawnAfter || !LibDateUtils.isDay(level)))
                return;
            OldManNPC oldMan = NpcEntities.OLD_MAN.get().create(level);
            if (oldMan == null) return;
            oldMan.setPos(pos.getBottomCenter());
            oldMan.setDungeonEntrance(entrance);
            oldMan.setRegion(new NPCSpawner.Region(pos));
            if (level.noCollision(oldMan) && level.addFreshEntity(oldMan)) {
                this.oldMan = oldMan.getUUID();
                this.skeletron = null;
                this.respawnAfter = 0;
            }
        }

        /// 入口附近的实体读盘完成后才能判断是否缺少老人，不强制加载区块。
        private static boolean entranceEntitiesLoaded(ServerLevel level, BlockPos pos) {
            for (int x = (pos.getX() - 16) >> 4; x <= (pos.getX() + 16) >> 4; x++) {
                for (int z = (pos.getZ() - 16) >> 4; z <= (pos.getZ() + 16) >> 4; z++) {
                    if (!LibUtils.hasChunk(level, x, z) || !level.areEntitiesLoaded(ChunkPos.asLong(x, z)))
                        return false;
                }
            }
            return true;
        }

        private static long nextOldManArrival(long now) {
            // 泰拉 06:30 比 04:30 日出晚两小时，对应 Minecraft 的 2000 刻。
            long nextDawn = now + 24000 - Math.floorMod(now - LibDateUtils._04$30, 24000);
            return nextDawn + 2000;
        }
    }
}
