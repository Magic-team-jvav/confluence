package org.confluence.mod.client.effect;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.confluence.mod.common.item.mana.ArcSurgePattern;
import org.confluence.mod.common.particle.ZenithParticleOptions;
import org.confluence.mod.network.s2c.ArcSurgePacketS2C;

import org.mesdag.opallight.light.color.OpalColor;
import org.mesdag.opallight.light.engine.DynamicLights;

import java.util.*;

public final class ArcSurgeVfx {
    private static final int LIFETIME_TICKS = 8;
    private static final boolean DEBUG = Boolean.getBoolean("confluence.arcSurge.probe");
    private static volatile int renderedFrames, lateVisibleFrames, followedFrames;
    private static int receivedPackets, spawnedZenithParticles;
    private static long clockDelta;
    private static long localTick;
    private static long nextLightId;
    private static int submittedLights;
    private static final int LIGHT_BUDGET = 24;
    private static final OpalColor LIGHT_COLOR = OpalColor.of(1.0F, 0.13F, 0.18F);

    private static final class Cast {
        final long tick;
        final long seed;
        final long receivedTick;
        final long lightId = nextLightId++ << 4;
        final int casterId;
        final Vec3 origin;
        ArcSurgeMotion motion;
        final List<ArcSurgePattern.Path> particlePaths = new ArrayList<>();
        boolean particlesEmitted;

        Cast(ArcSurgePacketS2C packet) {
            tick = packet.tick();
            seed = packet.seed();
            receivedTick = localTick;
            casterId = packet.casterId();
            origin = new Vec3(packet.origin());
        }
    }

    private static final Map<Integer, Cast> CASTS = new LinkedHashMap<>();
    private static final List<Cast> AFTERIMAGES = new ArrayList<>();
    private static Level level;
    private static final List<Particle> SPARKS = new ArrayList<>();

    public static void receive(Player player, ArcSurgePacketS2C packet) {
        if (level != player.level()) {
            clear();
            level = player.level();
        }
        if (DEBUG) {
            receivedPackets++;
            clockDelta = level.getGameTime() - packet.tick();
        }
        Cast current = CASTS.get(packet.casterId());
        if (current != null && current.tick > packet.tick()) return;
        if (current == null || current.tick < packet.tick()) {
            if (current != null) AFTERIMAGES.add(current);
            current = new Cast(packet);
            CASTS.put(packet.casterId(), current);
        }
        current.particlePaths.addAll(packet.paths());
        current.motion = null; // 路径补齐后重新计算分支接点。
    }

    public static void tick(Minecraft mc) {
        if (level == null) return;
        if (mc.level != level) {
            clear();
            return;
        }
        if (mc.isPaused()) return;
        localTick++;
        CASTS.values().removeIf(c -> localTick - c.receivedTick >= LIFETIME_TICKS);
        AFTERIMAGES.removeIf(c -> localTick - c.receivedTick >= LIFETIME_TICKS);
        SPARKS.removeIf(particle -> !particle.isAlive());
        int remaining = ArcSurgeSparks.PER_TICK;
        for (Cast cast : CASTS.values()) remaining -= emitParticles(mc, cast, remaining);
        for (int i = AFTERIMAGES.size() - 1; i >= 0 && remaining > 0; i--)
            remaining -= emitParticles(mc, AFTERIMAGES.get(i), remaining);
    }

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || level == null)
            return;
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        boolean rendered = false;
        for (Cast cast : AFTERIMAGES) rendered |= renderCast(cast, partialTick, event, true);
        for (Cast cast : CASTS.values()) rendered |= renderCast(cast, partialTick, event, true);
        if (rendered) {
            // 白芯绘制时写一次深度，淡出的白芯和加法混合的红光只写颜色。
            buffers.endBatch(ModRenderTypes.ARC_SURGE_CORE);
            buffers.endBatch(ModRenderTypes.TRANSLUCENT_LASER);
            for (Cast cast : AFTERIMAGES) renderCast(cast, partialTick, event, false);
            for (Cast cast : CASTS.values()) renderCast(cast, partialTick, event, false);
            buffers.endBatch(ModRenderTypes.ARC_SURGE_GLOW);
            if (DEBUG) renderedFrames++;
        }
    }

    private record SparkSegment(Vec3 a, Vec3 b, double length) {}

    private static ArcSurgeMotion motion(Cast cast) {
        if (cast.motion == null) cast.motion = new ArcSurgeMotion(cast.particlePaths);
        return cast.motion;
    }

    private static Vec3 displacement(Cast cast, float partialTick) {
        if (!(level.getEntity(cast.casterId) instanceof Player caster)) return Vec3.ZERO;
        return ArcSurgePattern.emissionOrigin(caster, partialTick).subtract(cast.origin);
    }

    private static boolean renderCast(Cast cast, float partialTick, RenderLevelStageEvent event, boolean corePass) {
        double age = Math.max(0, localTick - cast.receivedTick + partialTick);
        Vec3 delta = displacement(cast, partialTick);
        if (age >= LIFETIME_TICKS) return false;
        var paths = motion(cast).paths(delta);
        if (paths.isEmpty()) return false;

        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        float fade = 1.0F - (float) (age / LIFETIME_TICKS);
        ArcSurgeMesh.draw(paths, event.getCamera().getPosition(), event.getPoseStack().last().pose(),
                buffers.getBuffer(corePass ? (fade >= 0.65F ? ModRenderTypes.ARC_SURGE_CORE : ModRenderTypes.TRANSLUCENT_LASER) : ModRenderTypes.ARC_SURGE_GLOW),
                fade, cast.seed, corePass);
        if (DEBUG && corePass) {
            if (age >= LIFETIME_TICKS / 2.0) lateVisibleFrames++;
            if (delta.lengthSqr() > 0.25) followedFrames++;
        }
        return true;
    }

    private static int emitParticles(Minecraft mc, Cast cast, int budget) {
        if (cast.particlesEmitted || budget <= 0) return 0;
        cast.particlesEmitted = true;
        if (localTick - cast.receivedTick > 4) return 0;
        List<SparkSegment> segments = new ArrayList<>();
        double length = 0;
        for (var path : motion(cast).paths(displacement(cast, 1)))
            for (int i = 1; i < path.points().size(); i++) {
                Vec3 a = path.points().get(i - 1), b = path.points().get(i);
                double size = a.distanceTo(b);
                if (size > 1.0E-6) {
                    segments.add(new SparkSegment(a, b, size));
                    length += size;
                }
            }
        if (segments.isEmpty()) return 0;
        int count = Math.min(ArcSurgeSparks.PER_CAST, budget);
        var random = new SplittableRandom(cast.seed);
        int segment = 0, emitted = 0;
        double passed = 0;
        for (int i = 0; i < count; i++) {
            double distance = (i + random.nextDouble(0.15, 0.85)) * length / count;
            while (segment + 1 < segments.size() && passed + segments.get(segment).length < distance)
                passed += segments.get(segment++).length;
            SparkSegment line = segments.get(segment);
            Vec3 pos = line.a.lerp(line.b, Math.max(0, Math.min(1, (distance - passed) / line.length)));
            Vec3 velocity = ArcSurgeSparks.velocity(line.b.subtract(line.a), random);
            int color = ArcSurgeSparks.color(random);
            var options = new ZenithParticleOptions(color, random.nextInt(5, 15),
                    (float) random.nextDouble(0.5, 0.75), (float) random.nextDouble(0.01, 0.03));
            Particle particle = mc.particleEngine.createParticle(options, pos.x, pos.y, pos.z, velocity.x, velocity.y, velocity.z);
            if (particle != null) {
                if (SPARKS.size() >= ArcSurgeSparks.CAPACITY) SPARKS.remove(0).remove();
                SPARKS.add(particle);
                emitted++;
                spawnedZenithParticles++;
            }
        }
        return emitted;
    }

    public static void collectLights(ClientLevel world, DynamicLights.Sink sink) {
        if (world != level) return;
        submittedLights = 0;
        for (Cast cast : CASTS.values()) {
            int strength = 10 - (int) (localTick - cast.receivedTick) * 2;
            if (strength <= 0) continue;
            int slot = 0;
            for (var path : cast.particlePaths) {
                if (path.depth() != 0 || path.points().size() < 2) continue;
                for (int sample = 1; sample <= 3; sample++) {
                    if (submittedLights >= LIGHT_BUDGET) return;
                    int last = path.points().size() - 1;
                    int index = (last * sample + 2) / 3;
                    if (sample > 1 && index == (last * (sample - 1) + 2) / 3) continue;
                    sink.point(cast.lightId | slot++, path.points().get(index), LIGHT_COLOR, strength);
                    submittedLights++;
                }
                if (slot >= 12) break;
            }
        }
    }

    public static Map<String, Object> debugSnapshot() {
        return Map.ofEntries(Map.entry("receivedPackets", receivedPackets), Map.entry("renderedFrames", renderedFrames),
                Map.entry("activeCasters", CASTS.size()), Map.entry("afterimages", AFTERIMAGES.size()),
                Map.entry("activeSegments", CASTS.values().stream().flatMap(c -> c.particlePaths.stream())
                        .mapToInt(p -> p.points().size() - 1).sum()), Map.entry("submittedLights", submittedLights),
                Map.entry("lifetimeTicks", LIFETIME_TICKS),
                Map.entry("particlesPerCast", ArcSurgeSparks.PER_CAST),
                Map.entry("zenithParticles", SPARKS.size()), Map.entry("spawnedZenithParticles", spawnedZenithParticles),
                Map.entry("lateVisibleFrames", lateVisibleFrames), Map.entry("followedFrames", followedFrames),
                Map.entry("rawClientServerClockDelta", clockDelta));
    }

    public static int renderedFrameCount() {return renderedFrames;}

    public static int lateVisibleFrameCount() {return lateVisibleFrames;}

    public static int followedFrameCount() {return followedFrames;}


    public static void clear() {
        CASTS.clear();
        AFTERIMAGES.clear();
        SPARKS.forEach(Particle::remove);
        SPARKS.clear();
        level = null;
        localTick = 0;
        submittedLights = 0;
    }
}
