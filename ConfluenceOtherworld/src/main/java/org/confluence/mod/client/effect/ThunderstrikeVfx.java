package org.confluence.mod.client.effect;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.summoner.LyraRenderTypes;
import org.confluence.mod.client.summoner.rendererHelper.LightningRendererHelper;
import org.confluence.mod.common.item.mana.ArcSurgePattern;
import org.confluence.mod.common.item.mana.ThunderstrikeItem;
import org.confluence.mod.common.item.mana.ThunderstrikePattern;
import org.confluence.mod.network.c2s.ThunderstrikeRangePacketC2S;
import org.confluence.mod.network.s2c.ThunderstrikePacketS2C;
import org.mesdag.opallight.light.color.OpalColor;
import org.mesdag.opallight.light.engine.DynamicLights;
import org.mesdag.particlestorm.particle.MolangParticleEngine;
import org.mesdag.particlestorm.particle.ParticleEmitter;

import java.util.ArrayList;
import java.util.List;

public final class ThunderstrikeVfx {
    private static final int STRIKE_TICKS = 8;
    private static final int LIGHT_BUDGET = 64;
    private static final OpalColor LIGHT_COLOR = OpalColor.of(0.28F, 0.59F, 1.0F);

    private record Strike(List<ArcSurgePattern.Path> paths, long seed, long lightId, long tick) {
        float intensity(float partialTick) {
            float remaining = Mth.clamp(1.0F - (ticks - tick + partialTick) / STRIKE_TICKS, 0.0F, 1.0F);
            return remaining * remaining;
        }
    }

    private static final List<Strike> STRIKES = new ArrayList<>();
    private static final List<ParticleEmitter> IMPACTS = new ArrayList<>();
    private static ClientLevel level;
    private static ParticleEmitter preview;
    private static long ticks;
    private static long nextLightId = 1;
    private static double lastSentRange = Double.NaN;
    private static int receivedPackets, renderedFrames, submittedLights;

    private ThunderstrikeVfx() {}

    public static boolean scroll(double delta) {
        var mc = Minecraft.getInstance();
        if (mc.screen != null || mc.player == null || !Screen.hasShiftDown()
                || !ThunderstrikeItem.held(mc.player) || delta == 0) return false;
        double range = Mth.clamp(ThunderstrikeItem.range(mc.player) + Math.signum(delta), 1, ThunderstrikeItem.maxRange(mc.player));
        mc.player.getPersistentData().putDouble(ThunderstrikeItem.RANGE_KEY, range);
        sendRange(range);
        return true;
    }

    private static void sendRange(double range) {
        PacketDistributor.sendToServer(new ThunderstrikeRangePacketC2S(range));
        lastSentRange = range;
    }

    public static void tick(Minecraft mc) {
        if (mc.level != level) { clear(); level = mc.level; }
        if (mc.level == null || mc.isPaused()) return;
        ticks++;
        IMPACTS.removeIf(ParticleEmitter::isRemoved);
        STRIKES.removeIf(s -> ticks - s.tick >= STRIKE_TICKS);
        if (mc.player == null || !mc.player.isAlive() || mc.player.isSpectator() || !ThunderstrikeItem.held(mc.player)) {
            if (preview != null) { preview.remove(); preview = null; }
            lastSentRange = Double.NaN;
            return;
        }
        double range = ThunderstrikeItem.range(mc.player);
        if (range != lastSentRange) sendRange(range);
        var target = ThunderstrikeItem.target(mc.player);
        if (preview == null || preview.isRemoved()) {
            preview = new ParticleEmitter(level, target, Confluence.asResource("thunderstrike_preview"));
            MolangParticleEngine.INSTANCE.addEmitter(preview);
        }
        preview.setPos(target);
    }

    public static void receive(ThunderstrikePacketS2C packet) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        receivedPackets++;
        if (level != mc.level) { clear(); level = mc.level; }
        // 限制同屏雷击数量。
        if (STRIKES.size() >= 64) STRIKES.removeFirst();
        Vec3 end = new Vec3(packet.end());
        var paths = ThunderstrikePattern.paths(new Vec3(packet.start()), end, packet.seed(), new Vec3(packet.spreadAxis()));
        STRIKES.add(new Strike(paths, packet.seed(), nextLightId++ << 8, ticks));
        var flash = new ParticleEmitter(level, end, Confluence.asResource("thunderstrike_impact"));
        if (IMPACTS.size() >= 64) IMPACTS.removeFirst().remove();
        IMPACTS.add(flash);
        MolangParticleEngine.INSTANCE.addEmitter(flash);
    }

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || level == null || STRIKES.isEmpty())
            return;
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        Vec3 camera = event.getCamera().getPosition();
        for (Strike strike : STRIKES) {
            float intensity = strike.intensity(partialTick);
            if (intensity <= 0) continue;
            var random = RandomSource.create(strike.seed);
            for (var path : strike.paths) {
                float scale = switch (path.depth()) {
                    case 0 -> 1.0F;
                    case 1 -> 0.55F;
                    default -> 0.28F;
                };
                LightningRendererHelper.builder().path(path.points()).renderOrigin(camera)
                        .radius(0.045F * scale, (0.07F + 0.16F * intensity) * scale).innerRatio(0.06F)
                        .layers(3).coreColor(0xFFF5FBFF).color(0xFF308DFF)
                        .alpha(intensity * (path.depth() == 0 ? 1.0F : 0.72F))
                        .render(event.getPoseStack(), buffers, random);
            }
        }
        buffers.endBatch(LyraRenderTypes.getTrail());
        renderedFrames++;
    }

    public static void collectLights(ClientLevel world, DynamicLights.Sink sink) {
        if (world != level) return;
        float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        submittedLights = 0;
        // 优先照亮每道雷的落点，再沿主雷向上布光。
        for (int slot = 0; slot < 16 && submittedLights < LIGHT_BUDGET; slot++) {
            for (Strike strike : STRIKES) {
                if (submittedLights >= LIGHT_BUDGET) break;
                int brightness = Math.round((slot == 0 ? 15 : 11) * strike.intensity(partialTick));
                if (brightness <= 0) continue;
                var trunk = strike.paths.get(0).points();
                int index = (trunk.size() - 1) * (15 - slot) / 15;
                sink.point(strike.lightId | slot, trunk.get(index), LIGHT_COLOR, brightness);
                submittedLights++;
            }
        }
    }

    public static java.util.Map<String, Object> debugSnapshot() {
        return java.util.Map.of("receivedPackets", receivedPackets, "renderedFrames", renderedFrames,
                "activeStrikes", STRIKES.size(), "submittedLights", submittedLights,
                "preview", preview != null && !preview.isRemoved());
    }

    public static void clear() {
        STRIKES.clear();
        IMPACTS.forEach(ParticleEmitter::remove);
        IMPACTS.clear();
        if (preview != null) preview.remove();
        preview = null; level = null; ticks = 0; lastSentRange = Double.NaN;
    }
}
