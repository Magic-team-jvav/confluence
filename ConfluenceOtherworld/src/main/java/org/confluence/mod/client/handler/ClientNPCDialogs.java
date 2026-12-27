package org.confluence.mod.client.handler;

import it.unimi.dsi.fastutil.objects.Object2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.mod.api.SecretFlagMatcher;
import org.confluence.mod.api.event.client.NPCDialogEvent;
import org.confluence.mod.client.effect.EctoMistHelper;
import org.confluence.mod.client.gameevent.ClientGameEventSystem;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.entity.npc.OldManNPC;
import org.confluence.mod.common.entity.npc.dialog.NPCDialog;
import org.confluence.mod.common.entity.npc.mood.NPCMood;
import org.confluence.mod.common.gameevent.*;
import org.confluence.mod.mixed.IWorldOptions;
import org.confluence.mod.util.ModUtils;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.Map;

/// 对话界面只使用当前服务器下发的对话表，与本地资源重载和集成服务器数据隔离。
public final class ClientNPCDialogs {
    /// 同伴台词取距谈话 NPC 48 格内、客户端已加载的获救角色。
    private static final int NEIGHBOR_DISTANCE = 48;

    private static Map<EntityType<?>, NPCDialog> dialogs = Map.of();

    private ClientNPCDialogs() {}

    public static void update(Map<EntityType<?>, NPCDialog> value) {
        dialogs = Collections.unmodifiableMap(new Reference2ObjectOpenHashMap<>(value));
    }

    public static void clear() {
        dialogs = Map.of();
    }

    public static @Nullable String getRandomDialogKey(BaseNPC npc, NPCMood mood, boolean rescued, boolean homeless, int deaths) {
        NPCDialog dialog = dialogs.get(npc.getType());
        Player player = Minecraft.getInstance().player;
        if (player == null) return null;
        // 同一条件可能出现在多条台词里，抽取时每个条件只查询一次。
        var evaluated = new Object2BooleanOpenHashMap<String>();
        String key = dialog == null ? null : dialog.select(npc.getRandom(), rule -> evaluated.computeBooleanIfAbsent(rule,
                value -> matches(value, npc, player, mood, rescued, homeless, deaths)));
        return NeoForge.EVENT_BUS.post(new NPCDialogEvent(player, npc, rescued, homeless, deaths, key)).getDialogKey();
    }

    public static boolean isZoologistTransformed(BaseNPC npc) {
        return LibDateUtils.isNight(npc.level())
                && (npc.level().getMoonPhase() == 0 || ClientGameEventSystem.isEventStarted(BloodMoonGameEvent.KEY));
    }

    private static boolean matches(String rule, BaseNPC npc, Player player, NPCMood mood, boolean rescued, boolean homeless, int deaths) {
        var level = npc.level();
        int time = LibDateUtils.getDayTime(level);
        return switch (rule) {
            case "rescued" -> rescued;
            case "homeless" -> homeless;
            case "morning" ->
                    LibDateUtils.isWithinDayTime(LibDateUtils._04$30, LibDateUtils._12$00 - 1, time);
            case "afternoon" ->
                    LibDateUtils.isWithinDayTime(LibDateUtils._12$00, LibDateUtils._18$00 - 1, time);
            case "evening" ->
                    LibDateUtils.isWithinDayTime(LibDateUtils._18$00, LibDateUtils._19$30 - 1, time);
            case "day" -> LibDateUtils.isDay(level);
            case "night" -> LibDateUtils.isNight(level);
            case "full_moon" -> level.getMoonPhase() == 0;
            case "new_moon" -> level.getMoonPhase() == 4;
            case "rain" -> level.isRainingAt(npc.blockPosition()) && !level.isThundering();
            case "storm" -> level.isRainingAt(npc.blockPosition()) && level.isThundering();
            case "graveyard" -> EctoMistHelper.isGraveyard();
            case "wind" -> ClientGameEventSystem.isEventStarted(WindyDayGameEvent.KEY);
            case "party" -> ClientGameEventSystem.isEventStarted(PartyGameEvent.KEY);
            case "blood_moon" -> ClientGameEventSystem.isEventStarted(BloodMoonGameEvent.KEY);
            case "eclipse" -> ClientGameEventSystem.isEventStarted(SolarEclipseGameEvent.KEY);
            case "slime_rain" -> ClientGameEventSystem.isEventStarted(SlimeRainGameEvent.KEY);
            case "lanterns" -> ClientGameEventSystem.isEventStarted(LanternNightGameEvent.KEY);
            case "beast" -> isZoologistTransformed(npc);
            case "hardmode" -> ModUtils.isHardmode();
            case "pre_hardmode" -> !ModUtils.isHardmode();
            case "crimson" -> SecretFlagMatcher.matchesSecretFlag(IWorldOptions.THE_CRIMSON);
            case "corruption" -> SecretFlagMatcher.matchesSecretFlag(IWorldOptions.THE_CORRUPTION);
            case "happy" -> mood.active() && mood.pricePercent() < 100;
            case "unhappy" -> mood.active() && mood.pricePercent() > 100;
            case "low_health" -> player.getHealth() < player.getMaxHealth() / 3;
            case "injured" ->
                    player.getHealth() >= player.getMaxHealth() / 3 && player.getHealth() < player.getMaxHealth() * 2 / 3;
            case "healthy" -> player.getHealth() >= player.getMaxHealth() * 2 / 3;
            case "deaths_low" -> deaths >= 2 && deaths < 25;
            case "deaths_medium" -> deaths >= 25 && deaths < 100;
            case "deaths_high" -> deaths >= 100;
            case "curse_day" -> npc instanceof OldManNPC oldMan && !oldMan.canSummonSkeletron();
            case "curse_weak" ->
                    npc instanceof OldManNPC oldMan && oldMan.canSummonSkeletron() && (player.getMaxHealth() <= 30 || player.getArmorValue() <= 10);
            case "curse_ready" ->
                    npc instanceof OldManNPC oldMan && oldMan.canSummonSkeletron() && player.getMaxHealth() > 30 && player.getArmorValue() > 10;
            default -> matchesEntity(rule, npc);
        };
    }

    private static boolean matchesEntity(String rule, BaseNPC npc) {
        int separator = rule.indexOf(':');
        if (separator < 0) return false;
        ResourceLocation id = ResourceLocation.tryParse(rule.substring(separator + 1));
        if (id == null) return false;
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
        if (type == null) return false;
        return switch (rule.substring(0, separator)) {
            case "before" -> !KillBoard.INSTANCE.isDefeated(type);
            case "after" -> KillBoard.INSTANCE.isDefeated(type);
            case "near" ->
                    !npc.level().getEntitiesOfClass(BaseNPC.class, npc.getBoundingBox().inflate(NEIGHBOR_DISTANCE),
                            other -> other != npc && other.getType() == type && other.isAlive() && !other.requiresRescue()
                                    && npc.distanceToSqr(other) <= NEIGHBOR_DISTANCE * NEIGHBOR_DISTANCE).isEmpty();
            default -> false;
        };
    }
}
