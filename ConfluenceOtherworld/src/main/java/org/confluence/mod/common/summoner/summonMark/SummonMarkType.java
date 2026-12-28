package org.confluence.mod.common.summoner.summonMark;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public record SummonMarkType(
        ResourceLocation location,
        float additionalDamage,
        float additionalArmorPierce,
        float criticalHitRate,
        Effect effect,
        int duration
) {
    /// 持续时间以游戏刻计。没有额外触发效果的鞭标仍提供数值加成和集火。
    public SummonMarkInstance createInstance() {
        return new SummonMarkInstance(this, duration);
    }

    public List<Component> getTooltips() {
        List<Component> tooltips = new ArrayList<>();
        if (additionalDamage > 0) {
            tooltips.add(Component.literal(String.format("%.1f ", additionalDamage))
                    .withStyle(ChatFormatting.BLUE)
                    .append(Component.translatable("mark.additional_damage").withStyle(ChatFormatting.GRAY)));
        }
        if (additionalArmorPierce > 0) {
            tooltips.add(Component.literal(String.format("%.1f ", additionalArmorPierce))
                    .withStyle(ChatFormatting.BLUE)
                    .append(Component.translatable("mark.additional_armor_pierce").withStyle(ChatFormatting.GRAY)));
        }
        if (criticalHitRate > 0) {
            tooltips.add(Component.literal(String.format("%.0f%% ", criticalHitRate * 100))
                    .withStyle(ChatFormatting.BLUE)
                    .append(Component.translatable("mark.critical_hit_rate").withStyle(ChatFormatting.GRAY)));
        }
        return tooltips;
    }

    public enum Effect {
        NONE,
        THORN,
        FIRECRACKER,
        SPIDER,
        SNOWFLAKE,
        DURENDAL,
        HARVEST,
        KALEIDOSCOPE,
        METEOR,
        PETAL,
        EEL,
        CONSTELLATION,
        POSSESSION,
        SLIME
    }
}
