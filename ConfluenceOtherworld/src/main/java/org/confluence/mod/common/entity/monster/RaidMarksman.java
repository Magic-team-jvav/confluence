package org.confluence.mod.common.entity.monster;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.init.ModSoundEvents;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.entity.MonsterEntities;
import org.confluence.mod.common.init.item.GunItems;

public final class RaidMarksman extends CombatMonster {
    private int reinforcementDelay;

    public RaidMarksman(EntityType<? extends RaidMarksman> type, Level level) {
        super(type, level);
        equipWeapon(getType() == MonsterEntities.NAVIGATOR.get() ? GunItems.MUSKET.get() : Items.CROSSBOW);
    }

    @Override
    protected void fight(LivingEntity target) {
        keepDistance(target, 5, 14);
        if (reinforcementDelay > 0) reinforcementDelay--;
        if (getType() == MonsterEntities.NAVIGATOR.get()) {
            if (cooldown > 0 || !hasLineOfSight(target) || distanceToSqr(target) > 400 || !isAimingAt(target))
                return;
            fireGun(target);
            if (reinforcementDelay == 0) summonUsurper(target);
            cooldown = 18;
        } else {
            if (!prepareShot(target, 20)) return;
            int count = getType() == MonsterEntities.PILLAGER_GOLDEN.get() ? 2 : 3;
            for (int i = 0; i < count; i++) launch(target, (i - (count - 1) * 0.5) * 0.12, false);
            playSound(SoundEvents.CROSSBOW_SHOOT, 1, 1);
            cooldown = count == 2 ? 36 : 26;
        }
    }

    private void fireGun(LivingEntity target) {
        var bullet = ModEntities.BASE_BULLET_ENTITY.get().create(level());
        if (bullet == null) return;
        var origin = getEyePosition();
        bullet.setOwner(this);
        bullet.setPos(origin);
        bullet.setBullet(GunItems.MUSKET_BULLET.toStack());
        bullet.setDamage((float) getAttributeValue(Attributes.ATTACK_DAMAGE));
        bullet.setPenetrate(0);
        bullet.setInitialVelocity(target.getBoundingBox().getCenter().subtract(origin).normalize().scale(1.5));
        level().addFreshEntity(bullet);
        playSound(ModSoundEvents.GUN_GENERIC.get(), 1, 1);
    }

    private void summonUsurper(LivingEntity target) {
        reinforcementDelay = 160;
        if (level().getEntitiesOfClass(Usurper.class, getBoundingBox().inflate(24)).size() >= 3)
            return;
        var ally = MonsterEntities.USURPER.get().create(level());
        if (ally == null) return;
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            ally.moveTo(position().add(Math.cos(angle) * 2, 0, Math.sin(angle) * 2));
            if (!level().noCollision(ally) || level().noCollision(ally, ally.getBoundingBox().move(0, -0.25, 0)))
                continue;
            ally.setTarget(target);
            level().addFreshEntity(ally);
            return;
        }
    }
}
