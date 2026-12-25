package org.confluence.mod.common.entity.npc;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.common.worldgen.structure.SimpleTemplatePiece;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.data.spawner.NPCSpawner.Region;
import org.confluence.mod.common.entity.boss.DestroyerPart;
import org.confluence.mod.common.entity.boss.MechanicalBoss;
import org.confluence.mod.common.entity.boss.SkeletronPrimeArm;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;
import org.confluence.mod.common.entity.projectile.BoomerangProjectile;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.entity.NpcEntities;
import org.confluence.mod.common.init.item.BoomerangItems;
import org.confluence.mod.common.worldgen.structure.DungeonStructure;
import org.confluence.mod.network.s2c.EmpPulsePacketS2C;
import org.mesdag.portlib.network.PortPacketDistributor;

import java.util.HashSet;
import java.util.Set;

/// 未获救时留在地牢中的机械师。
public class MechanicNPC extends BaseNPC {
    /// 地牢可能跨区，额外检查房间沿各轴向外 128 格内已加载的机械师。
    private static final int PRESENCE_CHECK_RADIUS = 128;
    // 两轮脉冲之间留出完整的攻击窗口，单位 tick。
    private static final int EMP_INTERVAL = 200;
    // 电磁脉冲的球形作用半径，单位为格。
    private static final double EMP_RADIUS = 63.75;
    private static final int MIN_EMP_TICKS = 20, MAX_EMP_TICKS = 60;

    public MechanicNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    /// 只在地牢的机械师房间生成待救实例，获救后走城镇居民回归流程。
    public static boolean trySpawnRescue(ServerPlayer player) {
        NPCSpawner spawner = NPCSpawner.INSTANCE;
        var type = NpcEntities.MECHANIC.get();
        if (spawner.isNPCUnlocked(type)) return false;
        ServerLevel level = player.serverLevel();
        return DungeonStructure.iterateDungeon(level, player.chunkPosition(), start -> {
            if (!start.getBoundingBox().isInside(player.blockPosition())) return false;
            for (StructurePiece piece : start.getPieces()) {
                if (!(piece instanceof SimpleTemplatePiece room) || !DungeonStructure.UG.equals(room.templateName))
                    continue;
                BlockPos pos = room.templatePosition().offset(119, 6, 58);
                if (!LibUtils.hasChunkAt(level, pos)) return false;
                Region region = new Region(pos);
                // 区域登记包含暂时卸载的居民，附近检查补上跨区的实例。
                if (spawner.hasNPCAlive(region, type)) return false;
                if (NPCSpawner.isNpcNearby(level, pos, type, PRESENCE_CHECK_RADIUS)) return false;
                MechanicNPC mechanic = type.create(level);
                if (mechanic == null) return false;
                mechanic.setPos(pos.getBottomCenter());
                mechanic.setRegion(region);
                mechanic.setShouldInteract(true);
                if (!level.noCollision(mechanic) || !level.addFreshEntity(mechanic)) return false;
                spawner.trackNPC(mechanic);
                return true;
            }
            return false;
        });
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return shouldInteract();
    }

    @Override
    public void checkDespawn() {
        super.checkDespawn();
        if (isRemoved()) {
            NPCSpawner.INSTANCE.forgetNPC(this);
        }
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        Balance balance = npcBalance(Balance.class);
        BoomerangProjectile projectile = new BoomerangProjectile(ModEntities.BOOMERANG_PROJECTILE.get(), this.level());
        projectile.configure(this, BoomerangItems.COMBAT_WRENCH.toStack(), values.damage(), balance.returnSpeed(), balance.forwardTicks(), balance.penetration());
        Vec3 direction = target.aim(this).subtract(projectile.position());
        projectile.shoot(direction.x, direction.y, direction.z, (float) values.projectileSpeed(), balance.spread());
        this.level().addFreshEntity(projectile);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (shouldInteract() || tickCount % EMP_INTERVAL != 0) return;
        Set<MechanicalBoss> targets = new HashSet<>();
        for (Entity entity : level().getEntities((Entity) null, getBoundingBox().inflate(EMP_RADIUS),
                entity -> entity instanceof MechanicalBoss || entity instanceof DestroyerPart || entity instanceof SkeletronPrimeArm)) {
            if (distanceToSqr(entity) > EMP_RADIUS * EMP_RADIUS) continue;
            if (entity instanceof MechanicalBoss boss) targets.add(boss);
            if (entity instanceof DestroyerPart part) targets.add(part.getParent());
            if (entity instanceof SkeletronPrimeArm arm && arm.getOwner() != null)
                targets.add(arm.getOwner());
        }
        targets.removeIf(boss -> !boss.isAlive() || boss.getTarget() == null);
        if (targets.isEmpty()) return;
        PortPacketDistributor.sendToPlayersTrackingEntity(this, new EmpPulsePacketS2C(getX(), getY(), getZ(), (float) EMP_RADIUS));
        for (MechanicalBoss boss : targets) {
            boss.addEffect(new MobEffectInstance(ModEffects.EMP.get(), random.nextIntBetweenInclusive(MIN_EMP_TICKS, MAX_EMP_TICKS)), this);
        }
    }

    @Override
    protected Item defenseWeapon() {
        return BoomerangItems.COMBAT_WRENCH.get();
    }

    /// @param returnSpeed  回程速度（格/刻）
    /// @param forwardTicks 去程时间（刻）
    /// @param penetration  穿透次数
    /// @param spread       投射散布系数
    public record Balance(float returnSpeed, int forwardTicks, int penetration,
                          float spread) implements CreatureAttributeBuilder.NpcBalance {}
}
