package org.confluence.mod.common.entity.monster;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.random.SimpleWeightedRandomList;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SeededContainerLoot;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTRoot;
import org.confluence.mod.common.entity.ai.bt.BTStatus;
import org.confluence.mod.common.entity.projectile.boulder.BoulderEntity;
import org.confluence.mod.common.init.ModLootTables;
import org.confluence.mod.common.init.ModSecretSeeds;
import org.confluence.mod.common.init.ModSoundEvents;
import org.confluence.mod.common.init.block.FunctionalBlocks;
import org.confluence.mod.common.init.entity.MonsterEntities;
import org.confluence.mod.common.wind.WindField;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

public final class WindyBalloon extends BaseFlyingMonster {
    private static final EntityDataAccessor<Integer> CARGO = SynchedEntityData.defineId(WindyBalloon.class, EntityDataSerializers.INT);
    private static final SimpleWeightedRandomList<Cargo> NORMAL = weights(95, 3, 2);
    private static final SimpleWeightedRandomList<Cargo> TRAPS = weights(80, 5, 15);
    private static final SimpleWeightedRandomList<Cargo> SKYBLOCK = weights(90, 8, 2);

    /// 史莱姆作为乘客随气球移动，箱子与巨石在气球破裂时才生成实体。
    public enum Cargo {
        SLIME, CHEST, BOULDER;

        private static final Cargo[] VALUES = values();
    }

    private static SimpleWeightedRandomList<Cargo> weights(int slime, int chest, int boulder) {
        return SimpleWeightedRandomList.<Cargo>builder().add(Cargo.SLIME, slime).add(Cargo.CHEST, chest).add(Cargo.BOULDER, boulder).build();
    }

    private static SimpleWeightedRandomList<Cargo> cargoPool(ServerLevel level) {
        if (ModSecretSeeds.SKYBLOCK.match(level)) return SKYBLOCK;
        if (ModSecretSeeds.BOULDER_WORLD.match(level) || ModSecretSeeds.NO_TRAPS.match(level))
            return TRAPS;
        return NORMAL;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CARGO, Cargo.SLIME.ordinal());
    }

    public Cargo cargo() {
        return Cargo.VALUES[entityData.get(CARGO)];
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Cargo", cargo().name());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        String name = tag.getString("Cargo");
        for (Cargo cargo : Cargo.VALUES) {
            if (cargo.name().equals(name)) entityData.set(CARGO, cargo.ordinal());
        }
    }

    public WindyBalloon(EntityType<? extends WindyBalloon> type, Level level) {
        super(type, level);
    }

    @Override
    protected boolean hasEntityContactAttack() {
        return false;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData group) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, group);
        if (reason == MobSpawnType.NATURAL && level.getLevel().noCollision(this, getBoundingBox().move(0.0, 6.0, 0.0)))
            setPos(getX(), getY() + 6.0, getZ());
        Cargo cargo = cargoPool(level.getLevel()).getRandomValue(random).orElseThrow();
        entityData.set(CARGO, cargo.ordinal());
        if (cargo != Cargo.SLIME) return result;
        var slime = MonsterEntities.BLUE_SLIME.get().create(level.getLevel());
        if (slime != null) {
            slime.moveTo(getX(), getY() - 1.5, getZ(), getYRot(), 0.0F);
            slime.finalizeSpawn(level, difficulty, MobSpawnType.JOCKEY, null);
            slime.startRiding(this, true);
        }
        return result;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation fly = RawAnimation.begin().thenLoop("move.fly");
        controllers.add(new AnimationController<>(this, state -> state.setAndContinue(fly)));
    }

    @Override
    protected BTRoot createBT() {
        return new BTRoot() {
            @Override
            protected BTNode createTree() {
                return new BTNode() {
                    @Override
                    public BTStatus execute() {
                        Vec3 wind = WindField.windAt((ServerLevel) level(), position()).scale(0.27);
                        setDeltaMovement(wind.x, -0.025, wind.z);
                        if (onGround() || cargoTouchesGround() || isInWaterOrBubble() || isInLava() || level().getNearestPlayer(WindyBalloon.this, 4.0) != null)
                            pop();
                        return BTStatus.RUNNING;
                    }
                };
            }
        };
    }

    private boolean cargoTouchesGround() {
        Entity passenger = getFirstPassenger();
        if (cargo() == Cargo.SLIME) {
            return passenger == null || passenger.isInWaterOrBubble() || passenger.isInLava()
                    || !level().noCollision(passenger, passenger.getBoundingBox().move(0.0, -0.05, 0.0));
        }
        AABB box = AABB.ofSize(position().add(0, -1, 0), 1, 1, 1).move(0, -0.05, 0);
        return !level().noCollision(this, box) || level().containsAnyLiquid(box);
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        move.accept(passenger, getX(), getY() - passenger.getBbHeight() - 0.5, getZ());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source) || amount <= 0.0F) return false;
        if (!level().isClientSide) pop();
        return true;
    }

    private void pop() {
        if (isRemoved()) return;
        for (Entity passenger : getPassengers()) {
            Vec3 location = passenger.position();
            passenger.stopRiding();
            passenger.setPos(location);
            passenger.setDeltaMovement(getDeltaMovement());
        }
        if (cargo() == Cargo.CHEST) {
            ItemStack chest = new ItemStack(Items.CHEST);
            chest.set(DataComponents.CONTAINER_LOOT, new SeededContainerLoot(ModLootTables.WINDY_BALLOON, random.nextLong()));
            spawnAtLocation(chest, -1.0F);
        } else if (cargo() == Cargo.BOULDER) {
            BoulderEntity boulder = new BoulderEntity(level(), position().add(0, -1.5, 0), FunctionalBlocks.NORMAL_BOULDER.get().defaultBlockState());
            boulder.setDeltaMovement(getDeltaMovement());
            level().addFreshEntity(boulder);
        }
        playSound(getDeathSound(), 1.0F, 1.0F);
        discard();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSoundEvents.WINDY_BALLOON_DEATH.get();
    }

}
