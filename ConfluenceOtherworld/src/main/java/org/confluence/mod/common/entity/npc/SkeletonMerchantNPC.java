package org.confluence.mod.common.entity.npc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import org.confluence.mod.common.init.entity.DevelopmentSpawnPolicy;
import org.confluence.mod.common.init.entity.NpcEntities;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

public class SkeletonMerchantNPC extends BaseNPC {
    public SkeletonMerchantNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    public static void trySpawnNearby(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        var type = NpcEntities.SKELETON_MERCHANT.get();
        if (!RescueEncounter.isUndergroundVisitorArea(player) || !DevelopmentSpawnPolicy.allowsAutomaticSpawn(type)
                || NPCSpawner.INSTANCE.isNpcAlreadyPresent(level, player.blockPosition(), type)
                || player.getRandom().nextInt(8) != 0) return;
        SkeletonMerchantNPC merchant = type.create(level);
        if (merchant == null || !placeNearby(player, merchant)) return;
        merchant.setShouldInteract(false);
        merchant.setRegion(new NPCSpawner.Region(player.blockPosition()));
        level.addFreshEntity(merchant);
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
    public void performFollowUp(NPCCombatTarget target, NPCCombatValues values) {
        throwWeapon(target, values, Items.BONE.getDefaultInstance(), NPCProjectileEffects.NONE);
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        triggerAnim("attack", "cast");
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

    private static boolean placeNearby(ServerPlayer player, SkeletonMerchantNPC npc) {
        ServerLevel level = player.serverLevel();
        BlockPos origin = player.blockPosition();
        var random = player.getRandom();
        for (int attempt = 0; attempt < 32; attempt++) {
            BlockPos candidate = origin.offset(random.nextInt(-20, 21), random.nextInt(-6, 7), random.nextInt(-20, 21));
            if (!level.isLoaded(candidate) || candidate.distSqr(origin) < 64 || level.canSeeSky(candidate)
                    || !level.getFluidState(candidate).isEmpty()
                    || !level.getBlockState(candidate.below()).isFaceSturdy(level, candidate.below(), Direction.UP))
                continue;
            npc.setPos(candidate.getBottomCenter());
            if (level.noCollision(npc)) return true;
        }
        return false;
    }
}
