package org.confluence.mod.common.entity.npc;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;
import org.confluence.mod.common.gameevent.PirateInvasionGameEvent;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.item.GunItems;
import org.confluence.mod.common.item.gun.PirateWeaponItem;
import software.bernie.geckolib.animation.AnimatableManager;

public final class PirateNPC extends BaseNPC {
    public PirateNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    public static boolean canMoveIn() {
        return KillBoard.INSTANCE.isDefeated(PirateInvasionGameEvent.KEY);
    }

    @Override
    public void setAggressive(boolean aggressive) {
        if (aggressive && !isAggressive() && !level().isClientSide) {
            var stack = getMainHandItem();
            if (stack.getItem() instanceof PirateWeaponItem weapon)
                weapon.playAnimation(this, stack, PirateWeaponItem.Action.RAISE);
        }
        super.setAggressive(aggressive);
    }

    /// 海盗船长模型由原版人形骨骼驱动行走和手臂姿势。
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

    @Override
    public void performFollowUp(NPCCombatTarget target, NPCCombatValues values) {
        this.shootBullet(target, values);
        animateGun();
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        Balance balance = npcBalance(Balance.class);
        if (target.distanceSqr(this) >= balance.cannonRange() * balance.cannonRange()) {
            performFollowUp(target, values);
            return;
        }
        var shell = ModEntities.PIRATE_CANNONBALL.get().create(this.level());
        if (shell == null) return;
        var origin = this.getEyePosition();
        var delta = target.aim(this).subtract(origin);
        double speed = values.projectileSpeed() * balance.speedScale();
        double ticks = delta.length() / speed;
        var velocity = delta.add(0, 0.0125 * ticks * ticks, 0).normalize().scale(speed);
        shell.configure(this, origin, velocity, values.damage() * balance.damageScale(), balance.lifetime());
        if (this.level().addFreshEntity(shell))
            this.playSound(SoundEvents.GENERIC_EXPLODE.value(), 0.6F, 1.3F);
        animateGun();
    }

    @Override
    protected Item defenseWeapon() {
        return GunItems.PIRATE_CAPTAIN_GUN.get();
    }

    private void animateGun() {
        var stack = getMainHandItem();
        if (stack.getItem() instanceof PirateWeaponItem weapon)
            weapon.playAnimation(this, stack, PirateWeaponItem.Action.FIRE);
    }

    /// @param cannonRange 首发使用炮弹的距离上限（格）
    /// @param speedScale  炮弹相对枪弹的速度倍率
    /// @param damageScale 炮弹相对枪弹的伤害倍率
    /// @param lifetime    弹体寿命（刻）
    public record Balance(double cannonRange, double speedScale, float damageScale,
                          int lifetime) implements CreatureAttributeBuilder.NpcBalance {}
}
