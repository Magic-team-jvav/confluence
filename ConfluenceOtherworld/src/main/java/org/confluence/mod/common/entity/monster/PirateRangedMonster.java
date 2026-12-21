package org.confluence.mod.common.entity.monster;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTRoot;
import org.confluence.mod.common.entity.ai.bt.BTStatus;
import org.confluence.mod.common.entity.ai.bt.composite.ConditionalSwitchNode;
import org.confluence.mod.common.entity.ai.bt.leaf.VanillaGoalAction;
import org.confluence.mod.common.entity.projectile.BaseBulletEntity;
import org.confluence.mod.common.entity.projectile.PirateShot;
import org.confluence.mod.common.gameevent.PirateInvasionGameEvent;
import org.confluence.mod.common.init.ModSoundEvents;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.entity.MonsterEntities;
import org.confluence.mod.common.init.item.GunItems;
import org.confluence.mod.common.item.gun.PirateWeaponItem;

import java.util.function.Supplier;

public class PirateRangedMonster extends BaseMonster {
    private static final int CAPTAIN_BURST_SIZE = 20;
    private static final double GRIP_HEIGHT_FRACTION = 0.72;
    private static final double GRIP_SIDE_OFFSET = 0.24;
    private static final double MUZZLE_BLOCK_CLEARANCE = 0.04;

    private final Profile profile;
    private int interruption;
    private int cooldown = 10;
    private int bullets;
    private int chargeReduction;
    private boolean recovering;

    @Override
    protected boolean shouldFloatInWater() {
        return true;
    }

    public PirateRangedMonster(EntityType<? extends PirateRangedMonster> type, Level level, Profile profile) {
        super(type, level);
        this.profile = profile;
        equipWeapon(currentWeapon());
        setDropChance(EquipmentSlot.MAINHAND, 0);
    }

    private Weapon currentWeapon() {
        return switch (profile) {
            case CROSSBOWER -> Weapon.CROSSBOW;
            case DEADEYE -> Weapon.DEADEYE_GUN;
            case CAPTAIN ->
                    bullets == CAPTAIN_BURST_SIZE ? Weapon.CAPTAIN_CANNON : Weapon.CAPTAIN_GUN;
        };
    }

    private boolean equipWeapon(Weapon weapon) {
        Item item = weapon.item.get();
        if (getMainHandItem().is(item)) return false;
        setItemSlot(EquipmentSlot.MAINHAND, item.getDefaultInstance());
        return true;
    }

    private void animateWeapon(PirateWeaponItem.Action action) {
        var stack = getMainHandItem();
        if (stack.getItem() instanceof PirateWeaponItem item) {
            item.playAnimation(this, stack, action);
        }
    }

    @Override
    protected boolean hasEntityContactAttack() {
        return true;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide && profile == Profile.CAPTAIN) {
            PirateFlyingMonster curse = MonsterEntities.PIRATES_CURSE.get().create(level());
            if (curse != null) {
                curse.moveTo(getX(), getY(), getZ(), getYRot(), 0);
                curse.setTarget(getTarget());
                if (getTags().contains(PirateInvasionGameEvent.ENTITY_TAG))
                    curse.addTag(PirateInvasionGameEvent.ENTITY_TAG);
                level().addFreshEntity(curse);
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && profile == Profile.CAPTAIN) {
            interruption = 10;
            if (recovering || bullets < CAPTAIN_BURST_SIZE) {
                recovering = false;
                cooldown = 2;
            } else {
                chargeReduction = Math.min(20, chargeReduction + 3);
                cooldown = Math.max(1, cooldown - 3);
            }
        }
        return hurt;
    }

    @Override
    protected BTRoot createBT() {
        return new BTRoot() {
            @Override
            protected BTNode createTree() {
                return ConditionalSwitchNode.forTarget(PirateRangedMonster.this,
                        new BTNode() {
                            @Override
                            public boolean canStart() {
                                LivingEntity target = getTarget();
                                return target != null && target.isAlive() && canAttack(target);
                            }

                            @Override
                            public BTStatus execute() {
                                LivingEntity target = getTarget();
                                if (!canStart()) {
                                    getNavigation().stop();
                                    return BTStatus.FAILURE;
                                }
                                if (interruption > 0 || distanceToSqr(target) > 900 || !hasLineOfSight(target)) {
                                    stopUsingItem();
                                    setAggressive(false);
                                    if (interruption > 0) interruption--;
                                    getNavigation().moveTo(target, 1);
                                    return BTStatus.RUNNING;
                                }
                                stopInPlace();
                                aimAt(target, 10, 10);
                                Weapon weapon = currentWeapon();
                                if (equipWeapon(weapon) || !isAggressive())
                                    animateWeapon(PirateWeaponItem.Action.RAISE);
                                setAggressive(true);
                                if (weapon == Weapon.CROSSBOW && cooldown <= 25 && !isUsingItem())
                                    startUsingItem(InteractionHand.MAIN_HAND);
                                if (cooldown > 0) cooldown--;
                                if (cooldown == 0 && isAimingAt(target)) {
                                    stopUsingItem();
                                    fire(weapon, target);
                                    finishShot(weapon);
                                }
                                return BTStatus.RUNNING;
                            }

                            @Override
                            public void stop() {
                                getNavigation().stop();
                                stopUsingItem();
                                setAggressive(false);
                            }
                        },
                        new VanillaGoalAction(new WaterAvoidingRandomStrollGoal(PirateRangedMonster.this, 0.7)));
            }
        };
    }

    private void fire(Weapon weapon, LivingEntity target) {
        Projectile shot = weapon.projectile.get().create(level());
        if (shot == null) return;
        Vec3 targetPosition = target.getEyePosition();
        Vec3 origin = getMuzzlePosition(weapon, targetPosition);
        Vec3 aim = targetPosition.subtract(origin);
        Vec3 velocity = aim.normalize().scale(weapon.speed)
                .add(0, aim.horizontalDistance() * weapon.liftPerBlock, 0);
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (shot instanceof BaseBulletEntity bullet) {
            bullet.setOwner(this);
            bullet.setPos(origin);
            bullet.setBullet(GunItems.MUSKET_BULLET.toStack());
            bullet.setDamage(damage);
            bullet.setPenetrate(0);
            bullet.setInitialVelocity(velocity);
        } else if (shot instanceof PirateShot pirateShot) {
            pirateShot.configure(this, origin, velocity, damage, 100);
        }
        if (level().addFreshEntity(shot)) {
            playSound(weapon.sound.get(), 0.8F, 1);
            animateWeapon(PirateWeaponItem.Action.FIRE);
        }
    }

    private void finishShot(Weapon weapon) {
        switch (weapon) {
            case CROSSBOW -> cooldown = 60;
            case DEADEYE_GUN -> cooldown = 45;
            case CAPTAIN_CANNON -> {
                bullets = 0;
                cooldown = Math.max(9, 29 - chargeReduction);
                recovering = true;
            }
            case CAPTAIN_GUN -> {
                recovering = false;
                bullets++;
                if (bullets == CAPTAIN_BURST_SIZE) chargeReduction = 0;
                cooldown = bullets == CAPTAIN_BURST_SIZE ? 32 : 3;
            }
        }
    }

    private Vec3 getMuzzlePosition(Weapon weapon, Vec3 target) {
        float yaw = getYHeadRot();
        Vec3 lateral = Vec3.directionFromRotation(0.0F, yaw + 90.0F);
        double gripSide = isLeftHanded() ? -GRIP_SIDE_OFFSET : GRIP_SIDE_OFFSET;
        Vec3 chest = position().add(0.0, getBbHeight() * GRIP_HEIGHT_FRACTION, 0.0);
        Vec3 grip = chest.add(lateral.scale(gripSide * getScale()));
        double reach = Math.min(weapon.muzzleReach * getScale(), grip.distanceTo(target));
        Vec3 muzzle = grip.add(Vec3.directionFromRotation(getXRot(), yaw).scale(reach));
        var obstruction = level().clip(new ClipContext(chest, muzzle, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (obstruction.getType() == HitResult.Type.MISS) return muzzle;
        Vec3 barrel = muzzle.subtract(chest);
        double distance = Math.max(0.0, chest.distanceTo(obstruction.getLocation()) - MUZZLE_BLOCK_CLEARANCE);
        return chest.add(barrel.normalize().scale(distance));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ShotCooldown", cooldown);
        tag.putInt("BurstBullets", bullets);
        tag.putInt("ShotInterruption", interruption);
        tag.putInt("ChargeReduction", chargeReduction);
        tag.putBoolean("ShotRecovery", recovering);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        cooldown = tag.contains("ShotCooldown") ? Mth.clamp(tag.getInt("ShotCooldown"), 0, 60) : 10;
        bullets = Mth.clamp(tag.getInt("BurstBullets"), 0, CAPTAIN_BURST_SIZE);
        interruption = Mth.clamp(tag.getInt("ShotInterruption"), 0, 10);
        chargeReduction = Mth.clamp(tag.getInt("ChargeReduction"), 0, 20);
        recovering = tag.getBoolean("ShotRecovery");
        equipWeapon(currentWeapon());
    }

    public enum Profile {DEADEYE, CROSSBOWER, CAPTAIN}

    /// 同一武器定义持械物品、弹种、声音、弹速、抬升补偿和枪口前伸距离。
    private enum Weapon {
        CROSSBOW(() -> Items.CROSSBOW, ModEntities.PIRATE_FLAMING_ARROW, () -> SoundEvents.CROSSBOW_SHOOT, 1.0, 0.0125, 0.65),
        DEADEYE_GUN(GunItems.PIRATE_DEADEYE_GUN, ModEntities.BASE_BULLET_ENTITY, ModSoundEvents.GUN_GENERIC, 1.5, 0.0, 0.9),
        CAPTAIN_GUN(GunItems.PIRATE_CAPTAIN_GUN, ModEntities.BASE_BULLET_ENTITY, ModSoundEvents.GUN_GENERIC, 1.5, 0.0, 1.0),
        CAPTAIN_CANNON(GunItems.PIRATE_CAPTAIN_CANNON, ModEntities.PIRATE_CANNONBALL, SoundEvents.GENERIC_EXPLODE::value, 0.8, 0.0125 / 0.8, 1.4);

        private final Supplier<? extends Item> item;
        private final Supplier<? extends EntityType<? extends Projectile>> projectile;
        private final Supplier<SoundEvent> sound;
        private final double speed;
        private final double liftPerBlock;
        private final double muzzleReach;

        Weapon(Supplier<? extends Item> item, Supplier<? extends EntityType<? extends Projectile>> projectile,
               Supplier<SoundEvent> sound, double speed, double liftPerBlock, double muzzleReach) {
            this.item = item;
            this.projectile = projectile;
            this.sound = sound;
            this.speed = speed;
            this.liftPerBlock = liftPerBlock;
            this.muzzleReach = muzzleReach;
        }
    }
}
