package org.confluence.mod.common.entity.npc;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;
import org.confluence.mod.common.entity.projectile.NPCProjectileEffects;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

public class SkeletonMerchantNPC extends BaseNPC {
    public SkeletonMerchantNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        controllers.add(
                new AnimationController<>(this, "attack", 0, state -> PlayState.STOP)
                        .triggerableAnim("cast", RawAnimation.begin().thenPlay("attack.cast"))
        );
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !target.getType().is(EntityTypeTags.SKELETONS) && super.canAttack(target);
    }

    @Override
    protected void customServerAiStep() {
        if (getInteractingPlayer() == null && level().getNearestPlayer(this, 48) == null) {
            NPCSpawner.INSTANCE.onNPCRemoved(this);
            discard();
            return;
        }
        super.customServerAiStep();
    }

    @Override
    protected void tickFindHouse(ServerLevel level) {}

    @Override
    protected Item defenseWeapon() {
        return Items.BONE;
    }

    @Override
    public void performFollowUp(NPCCombatTarget target, NPCCombatValues values) {
        throwWeapon(target, values, Items.BONE.getDefaultInstance(), NPCProjectileEffects.NONE);
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        triggerAnim("attack", "cast");
    }
}
