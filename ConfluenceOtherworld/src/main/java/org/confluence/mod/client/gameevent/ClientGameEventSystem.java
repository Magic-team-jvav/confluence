package org.confluence.mod.client.gameevent;

import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModLoader;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.confluence.mod.api.event.gameevent.GameEventAfterRenderSkyRegisterEvent;
import org.confluence.mod.api.event.gameevent.GameEventSyncCallbackRegisterEvent;
import org.confluence.mod.common.data.SpecificMoonVariant;
import org.confluence.mod.common.gameevent.*;
import org.confluence.mod.util.OverworldUtils;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ClientGameEventSystem {
    static final Map<ResourceKey<? extends GameEvent>, GameEventSyncCallback> CALLBACKS = Util.make(new Reference2ObjectOpenHashMap<>(), map -> {
        map.put(SlimeRainGameEvent.KEY, SlimeRainSprite::handle);
        map.put(MeteorShowerGameEvent.KEY, MeteorShowerSprite::handle);
        map.put(LanternNightGameEvent.KEY, LanternNightSprite::handle);
        map.put(BloodMoonGameEvent.KEY, ClientGameEventSystem::handleBloodMoon);
        map.put(GoblinArmyGameEvent.KEY, GoblinArmyProgressRenderer::handleSync);
        map.put(SpecificMoonGameEvent.KEY, ClientGameEventSystem::handleSpecificMoon);
        ModLoader.postEvent(new GameEventSyncCallbackRegisterEvent(map));
    });

    static final Map<ResourceKey<? extends GameEvent>, AfterRenderSky> RENDERERS = Util.make(new Reference2ObjectOpenHashMap<>(), map -> {
        map.put(SlimeRainGameEvent.KEY, SlimeRainSprite::renderSlimeRain);
        map.put(MeteorShowerGameEvent.KEY, MeteorShowerSprite::renderMeteorShower);
        map.put(LanternNightGameEvent.KEY, LanternNightSprite::renderLanternNight);
        ModLoader.postEvent(new GameEventAfterRenderSkyRegisterEvent(map));
    });
    static final PoseStack poseStack = new PoseStack();
    public static @Nullable ResourceLocation moonTexture;
    public static @Nullable Vector3f lightTextureColor;
    static Map<ResourceKey<? extends GameEvent>, AfterRenderSky> afterRenderSky = Map.of();
    private static final Set<ResourceKey<? extends GameEvent>> RUNNING_EVENTS = new ReferenceOpenHashSet<>();

    public static void handle(LocalPlayer player) {
        if (!Minecraft.getInstance().isPaused() && player.clientLevel.tickRateManager().runsNormally()) {
            long gameTime = player.level().getGameTime();
            SlimeRainSprite.tick(gameTime);
            MeteorShowerSprite.tick(gameTime);
            LanternNightSprite.tick(player);
        }
    }

    public static void handlePacket(Player player, List<ResourceKey<? extends GameEvent>> keys, boolean start) {
        for (ResourceKey<? extends GameEvent> key : keys) {
            if (key == GameEventSystem.ALL_EVENT_KEY) {
                handleAllEvent(player, start);
            } else {
                synchronize(player, key, start);
            }
        }
    }

    public static void reset() {
        moonTexture = null;
        lightTextureColor = null;
        afterRenderSky = Map.of();
        SlimeRainSprite.reset();
        MeteorShowerSprite.reset();
        LanternNightSprite.reset();
        GoblinArmyProgressRenderer.reset();
        RUNNING_EVENTS.clear();
    }

    public static boolean isEventStarted(ResourceKey<? extends GameEvent> key) {
        return RUNNING_EVENTS.contains(key);
    }

    public static void afterRenderSky(RenderLevelStageEvent event, LocalPlayer player) {
        if (afterRenderSky.isEmpty()) return;
        for (AfterRenderSky renderSky : afterRenderSky.values()) {
            renderSky.render(player, event);
        }
    }

    public static void handleAllEvent(Player player, boolean start) {
        if (!start) {
            for (var key : List.copyOf(RUNNING_EVENTS)) synchronize(player, key, false);
            return;
        }
        for (var key : GameEventSystem.INSTANCE.getEvents().keySet())
            synchronize(player, key, true);
    }

    public static void handleBloodMoon(Player player, boolean start) {
        if (start && player.level().dimension() == OverworldUtils.dimension()) {
            moonTexture = SpecificMoonVariant.TR_BLOOD.texture;
            lightTextureColor = new Vector3f(1, 0, 0);
        } else {
            moonTexture = null;
            lightTextureColor = null;
        }
    }

    public static void handleSpecificMoon(Player player, boolean start) {
        if (start) {
            List<SpecificMoonVariant> variants = SpecificMoonVariant.getByGameEvent(SpecificMoonGameEvent.KEY);
            if (!variants.isEmpty()) {
                moonTexture = Util.getRandom(variants, player.getRandom()).texture;
            }
        } else {
            moonTexture = null;
        }
    }

    /// 返回当前客户端已收到的运行中事件标识快照。
    public static Set<ResourceKey<? extends GameEvent>> getRunningEvents() {
        return Set.copyOf(RUNNING_EVENTS);
    }

    static float random() {
        return (float) Math.random();
    }

    private static void synchronize(Player player, ResourceKey<? extends GameEvent> key, boolean start) {
        if (start) RUNNING_EVENTS.add(key);
        else RUNNING_EVENTS.remove(key);
        AfterRenderSky renderer = RENDERERS.get(key);
        if (renderer != null) {
            Map<ResourceKey<? extends GameEvent>, AfterRenderSky> map = new Reference2ObjectOpenHashMap<>(afterRenderSky);
            if (start) map.put(key, renderer);
            else map.remove(key);
            afterRenderSky = map;
        }
        GameEventSyncCallback callback = CALLBACKS.get(key);
        if (callback != null) callback.call(player, start);
    }
}
