package org.confluence.mod.common.effect.harmful;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.confluence.mod.common.entity.boss.WallOfFlesh;
import org.confluence.mod.common.init.ModEffects;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class HorrifiedEffect extends MobEffect {
    private static final String WALL_UUID_TAG = "ConfluenceWallOfFlesh";

    public HorrifiedEffect() {
        super(MobEffectCategory.HARMFUL, 0xAB1122);
    }

    public static void bind(LivingEntity living, WallOfFlesh wall) {
        living.getPersistentData().putUUID(WALL_UUID_TAG, wall.getUUID());
    }

    public static void clearBinding(LivingEntity living) {
        living.getPersistentData().remove(WALL_UUID_TAG);
        living.removeEffect(ModEffects.THE_TONGUE);
        living.removeEffect(ModEffects.HORRIFIED);
    }

    public static boolean isBoundTo(LivingEntity living, WallOfFlesh wall) {
        CompoundTag data = living.getPersistentData();
        return data.hasUUID(WALL_UUID_TAG) && wall.getUUID().equals(data.getUUID(WALL_UUID_TAG));
    }

    public static @Nullable WallOfFlesh resolve(LivingEntity living) {
        if (!(living.level() instanceof ServerLevel serverLevel)) {
            return null;
        }
        CompoundTag data = living.getPersistentData();
        if (!data.hasUUID(WALL_UUID_TAG)) {
            return null;
        }
        UUID uuid = data.getUUID(WALL_UUID_TAG);
        Entity entity = serverLevel.getEntity(uuid);
        return entity instanceof WallOfFlesh wall && wall.isAlive() ? wall : null;
    }

    @Override
    public boolean applyEffectTick(LivingEntity living, int amplifier) {
        if (living.level().isClientSide) {
            return true;
        }
        WallOfFlesh wall = resolve(living);
        if (wall == null || living instanceof Player player && (player.isCreative() || player.isSpectator())) {
            clearBinding(living);
            return true;
        }

        if (living.level().dimension() != wall.level().dimension()) {
            living.kill();
            return true;
        }
        if (wall.shouldStartTongue(living) && !living.hasEffect(ModEffects.THE_TONGUE)) {
            living.addEffect(new MobEffectInstance(ModEffects.THE_TONGUE, 60), wall);
        }
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 20 == 0;
    }
}
