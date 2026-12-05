package org.confluence.mod.common.entity.npc.ai;

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.TranslatableEnum;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.mod.common.ModCommonConfigs;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

public enum NPCNightRoutine implements TranslatableEnum {
    OFF,
    RETURN_HOME,
    REST_AT_HOME;

    private static final int MORNING_WINDOW = 250;

    public static NPCNightRoutine activeAt(Level level) {
        NPCNightRoutine configured = ModCommonConfigs.NPC_NIGHT_ROUTINE.get();
        if (configured == OFF) return OFF;

        int end = endTime();
        int now = LibDateUtils.getDayTime(level);
        // 结束时刻恢复日常活动，起止相同表示全天照常活动。
        return now != end && LibDateUtils.isWithinDayTime(startTime(), end, now) ? configured : OFF;
    }

    static boolean isMorning(Level level) {
        if (ModCommonConfigs.NPC_NIGHT_ROUTINE.get() == OFF) return false;
        int end = endTime();
        if (startTime() == end) return false;
        int elapsed = LibDateUtils.getDayTime((long) LibDateUtils.getDayTime(level) - end + 24000L);
        return elapsed < MORNING_WINDOW && activeAt(level) == OFF;
    }

    private static int startTime() {
        return LibDateUtils.getDayTime(ModCommonConfigs.NPC_REST_START_HOUR.get(), ModCommonConfigs.NPC_REST_START_MINUTE.get());
    }

    private static int endTime() {
        return LibDateUtils.getDayTime(ModCommonConfigs.NPC_REST_END_HOUR.get(), ModCommonConfigs.NPC_REST_END_MINUTE.get());
    }

    @Override
    public @NotNull Component getTranslatedName() {
        return Component.translatable("confluence.configuration.npcNightRoutine." + name().toLowerCase(Locale.ROOT));
    }
}
