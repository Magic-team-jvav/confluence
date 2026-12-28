package org.confluence.mod.common.entity.boss;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTRoot;
import org.confluence.mod.common.entity.ai.bt.leaf.WaitAction;
import org.confluence.mod.common.entity.boss.EmpressOfLightProjectile.Kind;
import org.confluence.mod.common.init.ModSoundEvents;
import org.confluence.mod.common.init.item.SummonItems;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

import java.util.List;

import static org.confluence.mod.common.entity.boss.BattlePlane.*;
import static org.confluence.mod.common.entity.boss.EmpressOfLight.Move.*;

public class EmpressOfLight extends BaseBoss {
    public enum Move {
        OPEN(180), REST(45), CHANGE(180), BOLTS(150), DASH(110), SUN(300), RAINBOW(72),
        LANCES(120), WALLS(240), TRAIL(120), SPIRAL(150);

        final int frames;

        Move(int frames) {
            this.frames = frames;
        }
    }

    private static final Move[] FIRST = {BOLTS, DASH, SUN, DASH, RAINBOW, BOLTS, DASH, LANCES, DASH, RAINBOW};
    private static final Move[] SECOND = {WALLS, BOLTS, DASH, TRAIL, RAINBOW, BOLTS, SUN, LANCES, DASH, SPIRAL};
    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(EmpressOfLight.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> PHASE_TWO = SynchedEntityData.defineId(EmpressOfLight.class, EntityDataSerializers.BOOLEAN);
    // 创造模式只接管开发工具指定的玩家，其他观察者保留自由视角。
    private static final EntityDataAccessor<Integer> CREATIVE_TARGET = SynchedEntityData.defineId(EmpressOfLight.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ACTIVE = SynchedEntityData.defineId(EmpressOfLight.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("idle_fly");
    private static final RawAnimation FAST = RawAnimation.begin().thenLoop("idle_fly_quick");
    private static final RawAnimation PRAYER = RawAnimation.begin().thenPlay("prayer_opening").thenLoop("prayer_opening_hold");
    private static final RawAnimation CAST = RawAnimation.begin().thenPlay("divine_raise");
    private static final RawAnimation CHARGE = RawAnimation.begin().thenPlay("dashing").thenLoop("dash");
    private int frame;
    private int index;
    private int side = 1;
    private boolean daylight;
    private boolean summonedDuringDay;
    private boolean loaded;
    private List<LivingEntity> fighters = List.of();
    private Vec3 dashDirection = Vec3.ZERO;
    private Vec3 targetMotion = Vec3.ZERO;

    /// 本轮主弹幕出手时的目标位置。只用它固定纵深，玩家仍可前后离开弹幕。
    private Vec3 volleyAnchor = Vec3.ZERO;
    private Vec3 lastTarget;

    Vec3 targetMotion() {
        return targetMotion;
    }

    boolean firingSpiral() {
        return move() == SPIRAL;
    }


    public EmpressOfLight(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
        xpReward = 100;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(MOVE, OPEN.ordinal());
        entityData.define(PHASE_TWO, false);
        entityData.define(ACTIVE, false);
        entityData.define(CREATIVE_TARGET, -1);
    }

    @Override
    protected BTRoot createBT() {
        return new BTRoot() {
            @Override
            protected BTNode createTree() {
                return new WaitAction(Integer.MAX_VALUE);
            }
        };
    }

    public boolean secondPhase() {
        return entityData.get(PHASE_TWO);
    }

    public boolean inBattle(Player player) {
        return isAlive() && level() == player.level() && entityData.get(ACTIVE)
                && player.isAlive() && !player.isSpectator() && distanceToSqr(player) < 48 * 48
                && (!player.isCreative() || player.getId() == entityData.get(CREATIVE_TARGET));
    }

    List<LivingEntity> fighters() {
        return fighters;
    }

    float damage(Kind kind) {
        return daylight ? 9999 : specialAttackDamage(kind);
    }

    @Override
    protected boolean hasEntityContactAttack() {
        return false;
    }

    private Move move() {
        return Move.values()[entityData.get(MOVE)];
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && (move() == OPEN || move() == CHANGE && frame >= 30 && frame < 170);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        LivingEntity target = getTarget();
        daylight = LibDateUtils.isDay(level());
        if (tickCount == 1 && !loaded) summonedDuringDay = daylight;
        boolean active = isAlive() && !isDisengageRetreating() && target != null && (!summonedDuringDay || daylight);
        entityData.set(CREATIVE_TARGET, active && target instanceof Player player && isDeveloperTarget(player) ? player.getId() : -1);
        entityData.set(ACTIVE, active);
        if (!active) {
            fighters = List.of();
            lastTarget = null;
            if (summonedDuringDay && !daylight && isAlive()) discard();
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        Vec3 center = target.getBoundingBox().getCenter();
        fighters = level().getEntitiesOfClass(
                LivingEntity.class, getBoundingBox().inflate(48),
                entity -> entity instanceof Player player
                        ? inBattle(player) && isEligibleCombatPlayer(player)
                        : distanceToSqr(entity) < 48 * 48 && canAttack(entity)
        );
        targetMotion = lastTarget == null || lastTarget.distanceToSqr(center) > 4 ? Vec3.ZERO : center.subtract(lastTarget);
        lastTarget = center;
        boolean expert = isExpert() || daylight;
        // 泰拉每秒 60 帧，每个游戏刻推进三帧，保留非整刻的发射间隔。
        for (int i = 0; i < 3; i++) advance(center, expert);
    }

    /// 推进一帧招式，按每秒 60 帧计算发射间隔和阶段时长。
    ///
    /// @param target 目标中心的世界坐标
    /// @param expert 专家模式或白天激怒时启用强化招式
    private void advance(Vec3 target, boolean expert) {
        Move action = move();
        int delay = (secondPhase() ? 15 : 0) + (expert ? 5 : 0);
        int duration = switch (action) {
            case OPEN -> 180;
            case REST -> (secondPhase() ? 20 : 45) / (isFtw() ? 2 : 1);
            case CHANGE -> 200 - delay;
            default -> action.frames - delay;
        };
        playMoveSound(action, expert);
        Vec3 center = getBoundingBox().getCenter();
        if (frame == 0) this.volleyAnchor = target;
        // 休息时提前靠近下一轮出手的纵深，避免开火时从远处瞬移到玩家面前。
        Vec3 goal = target.add(offset(side * 5, 6));
        switch (action) {
            case BOLTS, RAINBOW, SUN -> {
                center = atDepth(center, volleyAnchor);
                goal = action == SUN ? volleyAnchor.add(0, 7, 0) : atDepth(goal, volleyAnchor);
            }
            case OPEN, CHANGE -> goal = target.add(0, 7, 0).add(NORMAL.scale(7));
            case DASH -> goal = target.add(offset(side * 11, 1)).add(NORMAL.scale(side * 4));
            case REST -> center = center.lerp(atDepth(center, target), 0.15);
            default -> goal = goal.add(NORMAL.scale(5));
        }
        if (action == OPEN && frame == 0 || action == CHANGE && frame == 90) center = goal;
        // 蓄力期间追踪目标，出手后沿锁定方向穿过目标，避免越过玩家时反身。
        if (action == DASH && frame == 40) {
            Vec3 aim = target.add(targetMotion.scale(4)).subtract(center);
            dashDirection = aim.lengthSqr() < 0.01 ? RIGHT.scale(-side) : aim.normalize();
        }
        Vec3 facing = action == DASH && frame >= 40 ? dashDirection : target.subtract(center);
        float yaw = action == DASH ? (float) Math.toDegrees(Math.atan2(-facing.x, facing.z)) : YAW - 180;
        float pitch = action == DASH ? (float) -Math.toDegrees(Math.atan2(facing.y, facing.horizontalDistance())) : 0;
        setYRot(Mth.approachDegrees(getYRot(), yaw, 7.5F));
        setXRot(Mth.approachDegrees(getXRot(), pitch, 6));
        setYHeadRot(getYRot());
        setYBodyRot(getYRot());
        if (action == DASH && frame >= 40) {
            if (frame < 90) {
                center = center.add(dashDirection.scale(0.48));
                for (LivingEntity victim : fighters) {
                    if (victim.getBoundingBox().distanceToSqr(center) < 2.56) {
                        victim.hurt(damageSources().mobAttack(this), daylight ? 9999 : specialAttackDamage(DASH));
                    }
                }
            }
        } else {
            center = center.lerp(goal, action == DASH ? 0.14 : 0.045);
        }
        setPos(center.subtract(0, getBbHeight() * 0.5, 0));
        switch (action) {
            case BOLTS -> {
                if (frame < 60 && frame % (expert ? 2 : 3) == 0)
                    fire(Kind.BOLT, center, random.nextDouble() * Math.PI * (expert && secondPhase() ? 2 : 1));
            }
            case SPIRAL -> {
                if (frame >= 10 && frame < 60 && (frame - 10) % (expert ? 4 : 6) == 0)
                    fire(Kind.BOLT, center, Math.PI / 2 - (Math.PI * 2) * (frame - 10) / 50);
            }
            case SUN -> {
                if (frame <= 120 && frame % 60 == 0) {
                    int count = expert ? 8 : 6;
                    for (int i = 0; i < count; i++)
                        fire(Kind.SUN, center, (Math.PI * 2) * (i + frame / 180.0) / count);
                }
            }
            case RAINBOW -> {
                if (frame == 0)
                    for (int i = 0; i < 13; i++) fire(Kind.RAINBOW, center, (Math.PI * 2) * i / 13);
            }
            case LANCES, TRAIL -> {
                if (frame < 100 && frame % (action == TRAIL ? 3 : 4) == 0) {
                    // 追迹矛沿玩家实际三维轨迹出手，环形矛在同一竖直面内交叉。
                    Vec3 aim = target.add(targetMotion.scale(22));
                    Vec3 from;
                    if (action == TRAIL) {
                        from = target.subtract(targetMotion.scale(6));
                        if (from.distanceToSqr(aim) < 1)
                            from = target.add(direction(frame * 2.4).scale(3));
                    } else {
                        from = atDepth(target, volleyAnchor).add(direction(frame * 2.4).scale(10));
                        aim = atDepth(aim, volleyAnchor);
                    }
                    lance(from, aim.subtract(from));
                }
            }
            case WALLS -> {
                int interval = expert ? 40 : 60;
                if (frame % interval == 0) wall(target, frame / interval, expert);
            }
            default -> {}
        }
        if (++frame >= duration) {
            frame = 0;
            Move next = REST;
            if (action == DASH) side *= -1;
            if (action == CHANGE) {
                entityData.set(PHASE_TWO, true);
                setSpecialState(CHANGE, true);
                index = 0;
            } else if (action == REST) {
                Move[] order = secondPhase() ? SECOND : FIRST;
                do next = order[index++ % order.length]; while (!expert && next == TRAIL);
            } else if (!secondPhase() && getHealth() <= getMaxHealth() / 2) {
                next = CHANGE;
                broadcastPhaseTransition();
            }
            entityData.set(MOVE, next.ordinal());
        }
    }

    /// 在目标外围生成一排先预警再发射的光矛。
    ///
    /// @param target 光矛墙瞄准的世界坐标
    /// @param wave   从 0 开始的波次，决定入射方向
    /// @param expert 强化时增加波次和矛数，并向中心收束
    private void wall(Vec3 target, int wave, boolean expert) {
        // 左右交替斜向下扫。每波单独锁定纵深，沿面内的垂线排矛，留一个缺口。
        double tilt = (wave % 3 + 1) * Math.PI / 8;
        double x = (wave % 2 == 0 ? 1 : -1) * Math.cos(tilt);
        double y = -Math.sin(tilt);
        Vec3 axis = offset(x, y);
        Vec3 across = offset(-y, x);
        Vec3 aim = atDepth(target.add(targetMotion.scale(10)), target);
        Vec3 origin = aim.subtract(axis.scale(15));
        int span = expert ? 8 : 6;
        int gap = wave % 2 == 0 ? -1 : 1;
        for (int row = -span; row <= span; row++) {
            if (row == gap) continue;
            Vec3 displacement = across.scale(row * 2.3);
            lance(origin.add(displacement), axis.scale(15).subtract(displacement.scale(expert ? 0.17 : 0)));
        }
    }

    private void lance(Vec3 from, Vec3 delta) {
        EmpressOfLightProjectile.spawn(this, Kind.LANCE, from, Math.atan2(delta.z, delta.x), Math.atan2(delta.y, delta.horizontalDistance()));
    }

    /// 在服务端按招式帧触发，每次齐射只播一次，避免多枚射弹叠音。
    ///
    /// @param action 当前招式
    /// @param expert 强化光矛墙的波次间隔更短
    private void playMoveSound(Move action, boolean expert) {
        SoundEvent sound = switch (action) {
            case OPEN -> frame == 10 ? ModSoundEvents.EMPRESS_OF_LIGHT_SUMMON.get() : null;
            case CHANGE -> frame == 0 ? ModSoundEvents.EMPRESS_OF_LIGHT_SUMMON.get() : null;
            case DASH -> frame == 20 ? ModSoundEvents.EMPRESS_OF_LIGHT_DASH.get() : null;
            case SUN ->
                    frame <= 120 && frame % 60 == 0 ? ModSoundEvents.EMPRESS_OF_LIGHT_SUN.get() : null;
            case WALLS ->
                    frame % (expert ? 40 : 60) == 0 ? ModSoundEvents.EMPRESS_OF_LIGHT_LANCE.get() : null;
            case LANCES, TRAIL -> frame == 0 ? ModSoundEvents.EMPRESS_OF_LIGHT_LANCE.get() : null;
            case RAINBOW -> frame == 0 ? ModSoundEvents.EMPRESS_OF_LIGHT_RAINBOW.get() : null;
            case BOLTS -> frame == 0 ? ModSoundEvents.EMPRESS_OF_LIGHT_BOLT.get() : null;
            case SPIRAL -> frame == 0 ? ModSoundEvents.EMPRESS_OF_LIGHT_SPIRAL.get() : null;
            default -> null;
        };
        if (sound != null) playSound(sound, 2.0F, 1.0F);
    }

    private void fire(Kind kind, Vec3 origin, double angle) {
        EmpressOfLightProjectile.spawn(this, kind, origin, angle, 0);
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSoundEvents.EMPRESS_OF_LIGHT_DEATH.get();
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (summonedDuringDay && daylight) spawnAtLocation(SummonItems.TERRAPRISMA.get());
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "wings", 2, state -> state.setAndContinue(secondPhase() ? FAST : FLY)));
        controllers.add(new AnimationController<>(this, "cast", 3, state -> !entityData.get(ACTIVE) ? PlayState.STOP : switch (move()) {
            case OPEN, CHANGE, SUN -> state.setAndContinue(PRAYER);
            case BOLTS, SPIRAL, LANCES, WALLS, TRAIL, RAINBOW -> state.setAndContinue(CAST);
            case DASH -> state.setAndContinue(CHARGE);
            default -> PlayState.STOP;
        }));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("SecondPhase", secondPhase());
        tag.putBoolean("DaySummon", summonedDuringDay);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(PHASE_TWO, tag.getBoolean("SecondPhase"));
        loaded = true;
        summonedDuringDay = tag.getBoolean("DaySummon");
        setSpecialState(CHANGE, secondPhase());
    }
}
