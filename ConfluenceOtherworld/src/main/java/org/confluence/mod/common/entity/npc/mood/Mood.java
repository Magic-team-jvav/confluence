package org.confluence.mod.common.entity.npc.mood;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

public enum Mood implements StringRepresentable {
    LOVER(0.88F),
    LIKE(0.94F),
    NEUTRAL(1.0F),
    HATE(1.12F),
    DISLIKE(1.06F);

    public static final Codec<Mood> CODEC = StringRepresentable.fromEnum(Mood::values);

    /// 从玩家买入的角度计算。群系重叠时倍率越低，偏好越高。
    public final float priceMultiplier;

    Mood(float priceMultiplier) {
        this.priceMultiplier = priceMultiplier;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
