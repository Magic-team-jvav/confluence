package org.confluence.mod.common.effect.beneficial;

import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.common.attachment.PlayerSpecialData;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.util.OverworldUtils;
import org.confluence.terra_curio.common.init.TCItems;
import org.confluence.terra_curio.util.TCUtils;

public final class ElixirEffects {
    private static final int SUNBURN_THRESHOLD_TICKS = 75 * SharedConstants.TICKS_PER_SECOND;
    private static final int MIN_PETRIFICATION_TICKS = 3 * SharedConstants.TICKS_PER_SECOND;

    private ElixirEffects() {}

    public static void tick(ServerPlayer player) {
        updateSkin(player);
        updatePetrification(player);

        PlayerSpecialData data = PlayerSpecialData.of(player);
        if (!player.isAlive() || player.isSpectator() || !player.hasEffect(ModEffects.PHOTOSYNTHETIC_BLESSING.get()) || solarMultiplier(player) < 1.247F) {
            data.setSunExposureTicks(0);
            return;
        }
        int ticks = data.getSunExposureTicks();
        boolean startedBurning = ticks == SUNBURN_THRESHOLD_TICKS;
        if (ticks <= SUNBURN_THRESHOLD_TICKS) {
            data.setSunExposureTicks(++ticks);
        }
        if (ticks <= SUNBURN_THRESHOLD_TICKS) return;

        // 只在熄灭后重新点燃，保留原版的燃烧伤害间隔。
        if (!player.isOnFire() && !player.isInWaterRainOrBubble()) {
            player.setSecondsOnFire(2);
            player.setSharedFlagOnFire(true);
        }
        if (startedBurning || player.tickCount % 5 == 0) {
            player.displayClientMessage(Component.translatable("message.confluence.solar_elixir.sunburn").withColor(0xFFAA00), true);
        }
    }

    public static boolean usesUnderwaterFooting(LivingEntity entity) {
        return entity instanceof Player player && player.isInWater() && !player.isSwimming() && !player.getAbilities().flying
                && !player.isPassenger() && player.hasEffect(ModEffects.RIPPLE_BREATH.get());
    }

    /// 只在自由下落时恢复水阻，起跳和主动下潜沿用陆地重力。
    public static double underwaterFallSpeed(LivingEntity entity, double vertical) {
        if (vertical >= 0 || entity.isShiftKeyDown() || !usesUnderwaterFooting(entity))
            return vertical;
        Vec3 motion = entity.getDeltaMovement();
        if (motion.y > 0) return vertical;
        return entity.getFluidFallingAdjustedMovement(entity.getAttributeValue(ForgeMod.ENTITY_GRAVITY.get()), true, motion.multiply(1, 0.8F, 1)).y;
    }

    private static void updateSkin(ServerPlayer player) {
        if (!player.hasEffect(ModEffects.SCALY_SKIN.get()) && !player.hasEffect(ModEffects.DOWNY_SKIN.get()))
            return;
        boolean flying = hasFlightAccessory(player);
        var desired = flying ? ModEffects.DOWNY_SKIN.get() : ModEffects.SCALY_SKIN.get();
        var previous = flying ? ModEffects.SCALY_SKIN.get() : ModEffects.DOWNY_SKIN.get();
        MobEffectInstance active = player.getEffect(previous);
        if (active != null) {
            MobEffectInstance current = player.getEffect(desired);
            if (current == null || active.isInfiniteDuration()
                    || (!current.isInfiniteDuration() && active.getDuration() > current.getDuration())) {
                player.forceAddEffect(new MobEffectInstance(desired, active.getDuration(), active.getAmplifier(),
                        active.isAmbient(), active.isVisible(), active.showIcon()), null);
            }
            player.removeEffect(previous);
        }
    }

    private static void updatePetrification(ServerPlayer player) {
        if (!player.hasEffect(ModEffects.TEMPLE_ROCK.get()) || !player.isAlive() || player.isSpectator()) {
            player.removeEffect(ModEffects.TEMPLE_PETRIFICATION.get());
            return;
        }
        boolean crouching = player.onGround() && player.isShiftKeyDown();
        MobEffectInstance petrification = player.getEffect(ModEffects.TEMPLE_PETRIFICATION.get());
        if (petrification == null && crouching) {
            player.addEffect(new MobEffectInstance(ModEffects.TEMPLE_PETRIFICATION.get(), MIN_PETRIFICATION_TICKS, 0, false, false, false));
            player.stopUsingItem();
        } else if (petrification != null) {
            // 最短石化时间由效果时长记录。时间走完后，长按下蹲才继续维持石化。
            if (crouching && petrification.getDuration() == 1) {
                player.forceAddEffect(new MobEffectInstance(ModEffects.TEMPLE_PETRIFICATION.get(), -1, 0, false, false, false), null);
            } else if (!crouching && petrification.isInfiniteDuration()) {
                player.removeEffect(ModEffects.TEMPLE_PETRIFICATION.get());
            }
        }
        if (isPetrified(player)) {
            player.setDeltaMovement(0.0, player.getDeltaMovement().y, 0.0);
            player.setSprinting(false);
        }
    }

    public static boolean isPetrified(LivingEntity entity) {
        return entity.hasEffect(ModEffects.TEMPLE_PETRIFICATION.get());
    }

    public static float modifyDamage(DamageSource source, LivingEntity victim, float amount) {
        if (LibEntityUtils.getOwner(source) instanceof ServerPlayer player && player.hasEffect(ModEffects.PHOTOSYNTHETIC_BLESSING.get())) {
            amount *= solarMultiplier(player);
        }
        if (victim.hasEffect(ModEffects.DOWNY_SKIN.get())) amount *= 1.2F;
        else if (victim.hasEffect(ModEffects.SCALY_SKIN.get())) amount *= 0.7F;
        return isPetrified(victim) ? amount * 0.1F : amount;
    }

    private static float solarMultiplier(ServerPlayer player) {
        ServerLevel overworld = OverworldUtils.getLevel(player.server);
        if (overworld == null) return 1.0F;
        int time = LibDateUtils.getDayTime(overworld) - LibDateUtils._06$00;
        return (float) (1.0 + 0.25 * Math.sin((2.0 * Math.PI) * time / 24000.0));
    }

    public static boolean hasFlightAccessory(LivingEntity player) {
        return TCUtils.getValue(player, TCItems.MAY$FLY).keySet().stream().anyMatch(ElixirEffects::isFlightAccessory)
                || TCUtils.getValue(player, TCItems.CLOUD) > 0
                || TCUtils.getValue(player, TCItems.BLIZZARD).getA() > 0
                || TCUtils.getValue(player, TCItems.SAND$STORM).getA() > 0
                || TCUtils.getValue(player, TCItems.FART) > 0
                || TCUtils.getValue(player, TCItems.TSUNAMI) > 0;
    }

    public static boolean isFlightAccessory(ResourceKey<Item> item) {
        return !item.equals(TCItems.FLYING_CARPET.getKey());
    }

}
