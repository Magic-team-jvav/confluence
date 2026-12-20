package org.confluence.mod.common.entity.monster;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

import static org.confluence.mod.common.init.entity.MonsterEntities.RAID_ILLUSIONER;

public final class RaidIllusioner extends CombatMonster {
    public RaidIllusioner(EntityType<? extends RaidIllusioner> type, Level level) {
        super(type, level);
        equipWeapon(Items.BOW);
    }

    @Nullable
    private UUID owner;
    private boolean firedOpeningVolley;
    private boolean teleported;
    private int unharmedTicks;
    private int lifeTicks;

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner != null) tag.putUUID("IllusionOwner", owner);
        tag.putBoolean("OpeningVolley", firedOpeningVolley);
        tag.putInt("UnharmedTicks", unharmedTicks);
        tag.putBoolean("Teleported", teleported);
        tag.putInt("LifeTicks", lifeTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        owner = tag.hasUUID("IllusionOwner") ? tag.getUUID("IllusionOwner") : null;
        firedOpeningVolley = tag.getBoolean("OpeningVolley");
        unharmedTicks = tag.getInt("UnharmedTicks");
        teleported = tag.getBoolean("Teleported");
        lifeTicks = tag.getInt("LifeTicks");
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        if (owner == null) {
            if (unharmedTicks < 200) unharmedTicks++;
        } else if (--lifeTicks <= 0 || !(server.getEntity(owner) instanceof RaidIllusioner original) || !original.isAlive()) {
            server.sendParticles(ParticleTypes.WITCH, getX(), getY(0.5), getZ(), 12, 0.3, 0.6, 0.3, 0.02);
            discard();
        }
    }

    @Override
    public boolean hurt(DamageSource source, float damage) {
        if (!super.hurt(source, damage)) return false;
        unharmedTicks = 0;
        if (!level().isClientSide && isAlive() && owner == null && !teleported && getHealth() <= getMaxHealth() / 3) {
            for (int i = 0; i < 8; i++) {
                if (randomTeleport(getX() + random.nextDouble() * 16 - 8, getY() + 3, getZ() + random.nextDouble() * 16 - 8, true)) {
                    teleported = true;
                    break;
                }
            }
        }
        return true;
    }

    /// 首批分身齐射烟花，后续批次只射箭。沿同心圆寻找空位，避免在墙内或其他生物身上生成。
    private void summonIllusions(LivingEntity target) {
        int count = 6 + random.nextInt(3);
        int spawned = 0;
        for (int i = 0; i < count * 4 && spawned < count; i++) {
            RaidIllusioner copy = RAID_ILLUSIONER.get().create(level());
            if (copy == null) break;
            double angle = 2 * Math.PI * i / count;
            double radius = 3 + i / count;
            copy.moveTo(position().add(radius * Math.cos(angle), 0, radius * Math.sin(angle)));
            if (!level().noCollision(copy) || !copy.hasLineOfSight(target)) continue;
            if (!level().getEntities(copy, copy.getBoundingBox(), LivingEntity.class::isInstance).isEmpty())
                continue;
            copy.owner = getUUID();
            copy.lifeTicks = 160;
            copy.setTarget(target);
            if (!level().addFreshEntity(copy)) continue;
            copy.setHealth(1);
            copy.launch(target, 0, !firedOpeningVolley);
            copy.cooldown = 40;
            spawned++;
        }
        if (spawned > 0) firedOpeningVolley = true;
        unharmedTicks = spawned == 0 ? 180 : 0;
    }

    @Override
    protected void fight(LivingEntity target) {
        if (owner == null && unharmedTicks >= 200 && distanceToSqr(target) <= 400 && hasLineOfSight(target))
            summonIllusions(target);
        keepDistance(target, 5, 12);
        if (!prepareShot(target, 20)) return;
        launch(target, 0, owner == null && random.nextInt(4) == 0);
        cooldown = 40;
    }

    @Override
    protected boolean shouldDropLoot() {
        return owner == null && super.shouldDropLoot();
    }

    @Override
    public boolean shouldDropExperience() {
        return owner == null && super.shouldDropExperience();
    }
}
