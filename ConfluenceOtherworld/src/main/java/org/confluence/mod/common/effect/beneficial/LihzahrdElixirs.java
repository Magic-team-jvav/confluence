package org.confluence.mod.common.effect.beneficial;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.common.attachment.LihzahrdElixirState;
import org.confluence.mod.common.init.ModAttachmentTypes;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.ModTags;
import org.confluence.mod.util.OverworldUtils;
import org.confluence.terra_curio.util.CuriosUtils;
import net.minecraft.world.item.ItemStack;
import java.util.function.Predicate;

/** 秘药状态转换和最终伤害倍率；事件订阅留在既有集中入口。 */
public final class LihzahrdElixirs {
    private LihzahrdElixirs() {}

    public static float solarMultiplier(int dayTime) {
        // 日出/日落为 1，正午为 1.25，午夜为 0.75；时间相位由项目工具类定义。
        return 1 + 0.25F * (float) Math.sin((dayTime - LibDateUtils._06$00) * Math.TAU / 24000.0);
    }

    public static void tick(ServerPlayer player) {
        updateSkin(player);
        boolean photosynthesis = player.isAlive() && !player.isSpectator() && player.hasEffect(ModEffects.PHOTOSYNTHETIC_BLESSING);
        if (photosynthesis || player.hasEffect(ModEffects.TEMPLE_ROCK) || player.hasData(ModAttachmentTypes.LIHZAHRD_ELIXIR_STATE)) {
            var state = player.getData(ModAttachmentTypes.LIHZAHRD_ELIXIR_STATE);
            var overworld = photosynthesis ? OverworldUtils.getLevel(player.server) : null;
            // 只读取光合祝福自身的倍率，不把武器、饰品或其他增伤算进高倍率计时。
            state.tickPhotosynthesis(player, overworld == null ? 0 : solarMultiplier(LibDateUtils.getDayTime(overworld)));
            state.tick(player);
        }
    }

    private static void updateSkin(ServerPlayer player) {
        var scaly = player.getEffect(ModEffects.SCALY_SKIN);
        var downy = player.getEffect(ModEffects.DOWNY_SKIN);
        if (scaly == null && downy == null) return;
        boolean flyingAccessory = CuriosUtils.hasCurio(player, (Predicate<ItemStack>) stack -> stack.is(ModTags.Items.FLIGHT_ACCESSORIES));
        for (var armor : player.getArmorSlots()) {
            if (armor.is(ModTags.Items.FLIGHT_ACCESSORIES)) { flyingAccessory = true; break; }
        }
        if (flyingAccessory ? scaly == null : downy == null) return;
        // 重饮时可能暂时同时存在两个形态，取剩余时间较长者，既不缩短新药也不额外续时。
        MobEffectInstance source = scaly == null ? downy : downy == null ? scaly
                : downy.isInfiniteDuration() || !scaly.isInfiniteDuration() && downy.getDuration() > scaly.getDuration() ? downy : scaly;
        var target = flyingAccessory ? ModEffects.DOWNY_SKIN : ModEffects.SCALY_SKIN;
        var replacement = new MobEffectInstance(target, source.getDuration(), source.getAmplifier(), source.isAmbient(), source.isVisible(), source.showIcon());
        player.removeEffect(flyingAccessory ? ModEffects.SCALY_SKIN : ModEffects.DOWNY_SKIN);
        // 这是同一瓶秘药的形态转换，不重新触发「服药」时长加成，避免反复穿脱无限续杯。
        player.forceAddEffect(replacement, null);
    }

    public static float modifyDamage(LivingEntity victim, DamageSource source, float amount) {
        if (LibEntityUtils.getOwner(source) instanceof ServerPlayer attacker && attacker.hasEffect(ModEffects.PHOTOSYNTHETIC_BLESSING)) {
            var overworld = OverworldUtils.getLevel(attacker.server);
            if (overworld != null) amount *= solarMultiplier(LibDateUtils.getDayTime(overworld));
        }
        if (victim instanceof ServerPlayer player) {
            if (player.hasEffect(ModEffects.SCALY_SKIN)) amount *= 0.7F;
            else if (player.hasEffect(ModEffects.DOWNY_SKIN)) amount *= 1.2F;
            if (LihzahrdElixirState.isPetrified(player)) amount *= 0.1F;
        }
        return amount;
    }
}
