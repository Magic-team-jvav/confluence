package org.confluence.mod.common.entity.boss;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.confluence.lib.common.entity.PartHitTarget;

/// 手掌或武器头使用自身受击箱，每段臂杆再分为两段，避免斜臂的空白区域也能受击。
public abstract class SegmentedBossArm<T extends BaseBoss> extends BaseLivingBossPart<T> {
    private final ArmHitbox[] hitboxes = new ArmHitbox[4];

    protected SegmentedBossArm(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        for (int i = 0; i < hitboxes.length; i++) hitboxes[i] = new ArmHitbox(this);
        setId(ENTITY_COUNTER.getAndAdd(hitboxes.length + 1) + 1);
    }

    @Override
    public boolean isMultipartEntity() {return true;}

    @Override
    public ArmHitbox[] getParts() {return hitboxes;}

    @Override
    public void setId(int id) {
        super.setId(id);
        for (int i = 0; i < hitboxes.length; i++) hitboxes[i].setId(id + i + 1);
    }

    protected void updateRodBoxes(Vec3 upperStart, Vec3 upperEnd, Vec3 lowerStart, Vec3 lowerEnd, double radius) {
        Vec3 upperMid = upperStart.lerp(upperEnd, 0.5);
        Vec3 lowerMid = lowerStart.lerp(lowerEnd, 0.5);
        hitboxes[0].place(upperStart, upperMid, radius);
        hitboxes[1].place(upperMid, upperEnd, radius);
        hitboxes[2].place(lowerStart, lowerMid, radius);
        hitboxes[3].place(lowerMid, lowerEnd, radius);
    }

    public static final class ArmHitbox extends PartEntity<SegmentedBossArm<?>> implements PartHitTarget {
        private ArmHitbox(SegmentedBossArm<?> arm) {
            super(arm);
            noPhysics = true;
        }

        private void place(Vec3 start, Vec3 end, double radius) {
            xo = xOld = getX();
            yo = yOld = getY();
            zo = zOld = getZ();
            setPos(start.lerp(end, 0.5));
            setBoundingBox(new AABB(start, end).inflate(radius));
        }

        @Override
        public boolean hurt(DamageSource source, float damage) {return acceptsDirectHit() && getParent().hurt(source, damage);}

        @Override
        public boolean isPickable() {return acceptsDirectHit();}

        @Override
        public boolean canBeHitByProjectile() {return acceptsDirectHit();}

        @Override
        public boolean is(Entity entity) {return entity == this || entity == getParent();}

        @Override
        public Entity encounterOwner() {return getParent().encounterOwner();}

        @Override
        public Entity dedupeIdentity() {return getParent();}

        @Override
        public boolean acceptsDirectHit() {return !isRemoved() && getParent().acceptsDirectHit();}

        @Override
        public boolean shouldBeSaved() {return false;}

        @Override
        protected void defineSynchedData(SynchedEntityData.Builder builder) {}

        @Override
        protected void readAdditionalSaveData(CompoundTag tag) {}

        @Override
        protected void addAdditionalSaveData(CompoundTag tag) {}
    }
}
