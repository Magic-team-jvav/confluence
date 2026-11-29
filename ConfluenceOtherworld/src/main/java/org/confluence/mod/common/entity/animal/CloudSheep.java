package org.confluence.mod.common.entity.animal;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.init.ModLootTables;
import org.confluence.mod.common.init.block.NatureBlocks;
import org.confluence.mod.common.init.entity.CritterEntities;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public final class CloudSheep extends Sheep implements CritterVisual {
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int jumpCooldown = 40;

    public CloudSheep(EntityType<? extends Sheep> type, Level level) {
        super(type, level);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && !isNoAi() && onGround() && !isInWaterOrBubble()) {
            if (jumpCooldown > 0) jumpCooldown--;
            if (jumpCooldown == 0 && !getNavigation().isDone()) {
                getJumpControl().jump();
                jumpCooldown = 40 + random.nextInt(41);
            }
        }
        if (!onGround() && !isInWaterOrBubble() && !isInLava() && getDeltaMovement().y < 0.0) {
            setDeltaMovement(getDeltaMovement().multiply(1.0, 0.65, 1.0));
            fallDistance = 0.0F;
        }
    }

    @Override
    protected float getJumpPower() {
        return super.getJumpPower() * 2.0F;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public Sheep getBreedOffspring(ServerLevel level, AgeableMob other) {
        CloudSheep child = CritterEntities.CLOUD_SHEEP.get().create(level);
        if (child != null)
            child.setColor(other instanceof Sheep sheep && random.nextBoolean() ? sheep.getColor() : getColor());
        return child;
    }

    /// 未剪毛死亡时原版羊会改判到羊毛战利品表，这里换成云块表，避免尸体仍掉羊毛。
    ///
    /// 剪毛状态才回落到实体自身的表（`confluence:entities/cloud_sheep`）。
    @Override
    public ResourceLocation getDefaultLootTable() {
        return isSheared() ? getType().getDefaultLootTable() : ModLootTables.CLOUD_SHEEP_CLOUD_BLOCK;
    }

    /// 剪毛产出云块而不是羊毛。
    ///
    /// 1.20.1 的剪刀交互走 Forge 的 `IForgeShearable`，返回的列表由调用方
    /// 逐个生成物品实体，因此这里只改返回值，数量与散落方式仍与原版羊一致。
    @Override
    public List<ItemStack> onSheared(@Nullable Player player, ItemStack item, Level level, BlockPos pos, int fortune) {
        level.playSound(null, this, SoundEvents.SHEEP_SHEAR, player == null ? SoundSource.BLOCKS : SoundSource.PLAYERS, 1.0F, 1.0F);
        gameEvent(GameEvent.SHEAR, player);
        if (level.isClientSide) return List.of();
        setSheared(true);
        int count = 1 + random.nextInt(3);
        List<ItemStack> drops = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            drops.add(new ItemStack(NatureBlocks.CLOUD_BLOCK.get()));
        }
        return drops;
    }

    @Override
    public ResourceLocation getModelPath() {
        return Confluence.asResource(level().isRaining() ? "animal/cloud_sheep_rainy" : "animal/cloud_sheep");
    }

    @Override
    public ResourceLocation getTexturePath() {
        return getModelPath().withPrefix("textures/entity/").withSuffix(".png");
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "Movement", 4, state -> state.isMoving() ? state.setAndContinue(WALK) : PlayState.STOP));
    }
}
