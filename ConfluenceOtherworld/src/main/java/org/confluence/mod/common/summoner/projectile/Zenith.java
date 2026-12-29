package org.confluence.mod.common.summoner.projectile;

import io.netty.buffer.ByteBuf;
import net.minecraft.Util;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.lib.util.LibEntityUtils.TargetPolicy;
import org.confluence.lib.util.LibEntityUtils.WeaponTargeting;
import org.confluence.lib.util.LibStreamCodecUtils;
import org.confluence.mod.common.init.ModAttachmentEntityTypes;
import org.confluence.mod.common.summoner.attachmentEntity.*;
import org.confluence.mod.mixed.Immunity;
import org.confluence.mod.util.EasingCurve;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

public class Zenith extends AttachmentEntity implements IEntityCollision<Zenith> {
    public static final WeaponTargeting TARGETING = new WeaponTargeting(TargetPolicy.ENEMY_FACTION);

    public static final int MIN_FLIGHT_TICKS = 5;
    public static final int MAX_FLIGHT_TICKS = 10;
    private static final double MIN_FLIGHT_DISTANCE = 4.0;
    private static final double MAX_FLIGHT_DISTANCE = 32.0;

    private int flightTicks = MAX_FLIGHT_TICKS;
    public int lastDropletTick;
    public Vec3 offest;
    public Entity target;
    public PowerSource powerSource;
    public RandomSource random;
    public float alpha;
    public static final EasingCurve ZENITH_EASING_CURVE = EasingCurve.bezier().control(0.1f).control(0.2f).control(0.3f).control(0.4f).control(0.45f).control(0.475f).control(0.5f).control(0.5f).control(0.525f).control(0.575f).control(0.6f).control(0.7f).control(0.8f).control(0.9f).control(1f).build();
    private static final StreamCodec<ByteBuf, PowerSource> ZENITH_RENDER_TYPE = ByteBufCodecs.STRING_UTF8.map(PowerSource::valueOf, Enum::name);

    private Vec3 previousOwnerPos;
    private Vec3 previousTargetPos;
    private Vec3 lastTargetPos;
    private Vec3 fixedPlaneNormal;
    private float fixedCurvatureBase = Float.NaN;

    private final ArrayDeque<KeyframeSample> keyframeHistory = new ArrayDeque<>();
    private int recordedKeyframeTick = -1;
    private int keyframeClientTick;

    public Zenith() {
        super(ModAttachmentEntityTypes.ZENITH);
        this.random = RandomSource.create();
        this.powerSource = Util.getRandom(PowerSource.values(), random);
        this.alpha = Mth.randomBetween(random, 0.2f, 1);
        if (alpha > 0.75) {
            alpha = 1;
        }
    }

    public static int computeFlightTicks(double distance) {
        double t = Mth.clamp((distance - MIN_FLIGHT_DISTANCE) / (MAX_FLIGHT_DISTANCE - MIN_FLIGHT_DISTANCE), 0.0, 1.0);
        return (int) Math.round(MIN_FLIGHT_TICKS + t * (MAX_FLIGHT_TICKS - MIN_FLIGHT_TICKS));
    }

    /** 保持整圈椭圆约 60~80 段关键帧且每 tick 细分数为偶数，确保短飞行时间（5 tick）与折返顶点均不变形。 */
    public static int keyframeSubdivisions(int flightTicks) {
        int duration = Math.max(1, flightTicks);
        int raw = Math.max(8, (60 + duration - 1) / duration);
        return (raw + 1) & ~1;
    }

    @Override
    protected void registerSyncFields(SyncFieldDispatcher fields) {
        super.registerSyncFields(fields);
        fields.field(LibStreamCodecUtils.VEC_3, () -> offest, value -> offest = value);
        fields.field(ByteBufCodecs.VAR_INT, () -> flightTicks, value -> flightTicks = Mth.clamp(value, MIN_FLIGHT_TICKS, MAX_FLIGHT_TICKS));
        fields.field(ZENITH_RENDER_TYPE, () -> powerSource, value -> powerSource = value);
        fields.field(ByteBufCodecs.INT, () -> target != null ? target.getId() : -1, (level, value) -> target = LibEntityUtils.getEntityOrPart(level, value));
    }

    public void startFlight() {
        Vec3 ownerPos = ownerCenter(1.0F);
        Vec3 targetPos = resolveTargetPos(ownerPos);
        this.flightTicks = computeFlightTicks(ownerPos.distanceTo(targetPos));
        this.previousOwnerPos = ownerPos;
        this.previousTargetPos = targetPos;
        this.fixedPlaneNormal = null;
        this.fixedCurvatureBase = Float.NaN;
        Ellipse startEllipse = createEllipse(ownerPos, targetPos);
        init(getRenderNode(startEllipse, 0.0F));
        setPlannedPath(new FlightPath());
    }

    @Override
    public void tick() {
        super.tick();
        if (!getLevel().isClientSide() && getCurrentPath() == null && tickCount < getFlightTicks() && offest != null) {
            setPlannedPath(new FlightPath());
        }
    }

    @Override
    public boolean canCollideAttack() {
        return tickCount >= 2;
    }

    @Override
    public boolean isAlive() {
        return tickCount <= getFlightTicks();
    }

    public int getFlightTicks() {
        return Math.max(1, flightTicks);
    }

    public Ellipse getRenderEllipse(float partialTick) {
        Vec3 currentPos = ownerCenter(partialTick);
        Vec3 pointA = TARGETING.canKeep(owner, target) ? target.getPosition(partialTick).add(0, target.getBbHeight() / 2, 0) : currentPos.add(offest);
        return createEllipse(currentPos, pointA);
    }

    private Vec3 ownerCenter(float partialTick) {
        return owner.getPosition(partialTick).add(0, owner.getBbHeight() / 2, 0);
    }

    private Vec3 resolveTargetPos(Vec3 ownerPos) {
        if (TARGETING.canKeep(owner, target)) {
            lastTargetPos = target.getPosition(1.0F).add(0, target.getBbHeight() / 2, 0);
            return lastTargetPos;
        }
        if (lastTargetPos != null) {
            return lastTargetPos;
        }
        return ownerPos.add(offest);
    }

    private Ellipse createEllipse(Vec3 currentPos, Vec3 rawPointA) {
        Vec3 pointA = rawPointA;
        Vec3 diff = currentPos.subtract(pointA);
        Vec3 backDir;
        if (diff.lengthSqr() > 1.0E-8) {
            backDir = diff.normalize();
        } else if (owner != null) {
            backDir = owner.getLookAngle().scale(-1.0);
        } else {
            backDir = new Vec3(0.0, 0.0, -1.0);
        }
        Vec3 pointB = currentPos.add(backDir.scale(4.0));
        double axisLen = pointA.distanceTo(pointB);
        if (axisLen < 8.0) {
            pointA = pointB.add(backDir.scale(-8.0));
            axisLen = 8.0;
        }
        Vec3 majorDir = pointB.subtract(pointA).normalize();
        Vec3 normal;
        if (fixedPlaneNormal == null || Float.isNaN(fixedCurvatureBase)) {
            RandomSource random = RandomSource.create(getUuid().hashCode());
            normal = Ellipse.randomPlaneNormal(random, pointA, pointB);
            fixedPlaneNormal = normal;
            fixedCurvatureBase = 0.1f + random.nextFloat() * 0.4f;
        } else {
            Vec3 projected = fixedPlaneNormal.subtract(majorDir.scale(fixedPlaneNormal.dot(majorDir)));
            if (projected.lengthSqr() > 1.0E-6) {
                normal = projected.normalize();
                fixedPlaneNormal = normal;
            } else {
                RandomSource random = RandomSource.create(getUuid().hashCode());
                normal = Ellipse.randomPlaneNormal(random, pointA, pointB);
                fixedPlaneNormal = normal;
            }
        }
        float curvature = fixedCurvatureBase + Math.min(0.6f, 6 / (float) (axisLen + 1));
        return new Ellipse(pointA, pointB, normal, curvature);
    }

    @Override
    public PathNode getRenderNode(float partialTick) {
        if (tickCount == 0 && getRenderKeyframes().isEmpty() && owner != null && offest != null) {
            return getRenderNode(getRenderEllipse(partialTick), 0.0F);
        }
        return super.getRenderNode(partialTick);
    }

    public PathNode getRenderNode(Ellipse renderEllipse, float progress) {
        Vec3 point = renderEllipse.getPoint(progress);
        Vec3 focusNearA = renderEllipse.getFocusNearA();
        Vec3 focusNearB = renderEllipse.getFocusNearB();
        Vec3 normal = renderEllipse.getPlaneNormal();
        Vec3 centerPoint;
        if (progress < 0.5) {
            centerPoint = focusNearB.lerp(focusNearA, progress * 2);
        } else {
            centerPoint = focusNearA.lerp(focusNearB, progress * 2 - 1);
        }
        Vec3 tipPoint = centerPoint.lerp(renderEllipse.getPoint(progress + 0.5f), 0.25f);
        Vec3 tipDir = point.subtract(tipPoint).normalize();
        return getEulerNode(point, tipDir, normal);
    }

    @Override
    public void setRenderKeyframes(List<RenderKeyframe> frames) {
        super.setRenderKeyframes(frames);
        if (owner != null && owner.level().isClientSide() && !frames.isEmpty() && getTickCount() >= 1) {
            recordClientKeyframes(getTickCount(), frames);
        }
    }

    public void recordClientKeyframes() {
        int tick = getTickCount();
        if (tick < 1 || tick == recordedKeyframeTick) {
            return;
        }
        List<RenderKeyframe> frames = getRenderKeyframes();
        if (frames.isEmpty()) {
            ArrayList<PathNode> history = getHistoryNodes();
            PathNode prev = history.size() > 1 ? history.get(1) : getCurrentPathNode();
            frames = List.of(new RenderKeyframe(0.0F, prev), new RenderKeyframe(1.0F, getCurrentPathNode()));
        }
        recordClientKeyframes(tick, frames);
    }

    private void recordClientKeyframes(int tick, List<RenderKeyframe> frames) {
        if (tick == recordedKeyframeTick) {
            return;
        }
        if (tick < recordedKeyframeTick) {
            keyframeHistory.clear();
        }
        for (RenderKeyframe frame : frames) {
            double time = (tick - 1.0) + frame.partialTick();
            while (!keyframeHistory.isEmpty() && keyframeHistory.getLast().time() >= time - 1.0E-5) {
                keyframeHistory.removeLast();
            }
            keyframeHistory.addLast(new KeyframeSample(time, frame.node()));
        }
        while (keyframeHistory.size() > 128) {
            keyframeHistory.removeFirst();
        }
        recordedKeyframeTick = tick;
        keyframeClientTick = owner != null ? owner.tickCount : 0;
    }

    public ArrayDeque<KeyframeSample> getKeyframeHistory() {
        recordClientKeyframes();
        return keyframeHistory;
    }

    public float getFlightTick(float partialTick) {
        if (tickCount <= 0) {
            return 0.0F;
        }
        float effectivePartial = partialTick;
        if (owner != null && owner.level().isClientSide()) {
            recordClientKeyframes();
            effectivePartial = Mth.clamp(owner.tickCount - keyframeClientTick + partialTick, 0.0F, 1.0F);
        }
        return Math.max(0.0F, tickCount - 1.0F + effectivePartial);
    }

    public float getFlightFraction(float partialTick) {
        return Mth.clamp(getFlightTick(partialTick) / getFlightTicks(), 0.0F, 1.0F);
    }

    public float getProgress(float partialTick) {
        return ZENITH_EASING_CURVE.apply(getFlightFraction(partialTick));
    }

    @Override
    public @NotNull AABB getHitbox() {
        return new AABB(-0.35, -0.1, -3.2, 0.35, 0.1, 0.2);
    }

    @Override
    public boolean isValidCollisionTarget(Zenith zenith, Entity target) {
        return TARGETING.canAcquire(owner, target);
    }

    @Override
    public boolean attack(@NotNull Entity target, float damageAmount, int invincibleTime) {
        LivingEntity logicalTarget = LibEntityUtils.logicalLivingTarget(target);
        if (logicalTarget != null && LibEntityUtils.allowsAttack(owner, target)) {
            DamageSource damageSource = owner.damageSources().playerAttack(owner);
            immunityDuration = invincibleTime;
            try {
                return Immunity.hurt(this, target, logicalTarget, damageSource, damageAmount);
            } finally {
                immunityDuration = 0;
            }
        }
        return false;
    }

    @Override
    public void onCollisionAttack(List<HitContext> hitContexts) {
        for (HitContext hit : hitContexts) {
            attack(hit.entity(), getDamage(), 1);
        }
    }

    public record KeyframeSample(double time, PathNode node) {
    }

    private final class FlightPath extends PlannedPath {

        private int step;
        private int sampledStep = -1;
        private List<RenderKeyframe> cachedFrames = List.of();
        private PathNode cachedEnd;
        private Vec3 sampledOwnerPos;
        private Vec3 sampledTargetPos;

        private FlightPath() {
            super("zenith", List.of());
        }

        private void ensureSampled(int index) {
            if (sampledStep == index) {
                return;
            }
            int duration = getFlightTicks();
            int subdivisions = keyframeSubdivisions(duration);
            Vec3 currOwner = ownerCenter(1.0F);
            Vec3 currTarget = resolveTargetPos(currOwner);
            Vec3 prevOwner = previousOwnerPos != null ? previousOwnerPos : currOwner;
            Vec3 prevTarget = previousTargetPos != null ? previousTargetPos : currTarget;
            boolean stationary = prevOwner.distanceToSqr(currOwner) < 1.0E-8 && prevTarget.distanceToSqr(currTarget) < 1.0E-8;
            Ellipse staticEllipse = stationary ? createEllipse(currOwner, currTarget) : null;

            List<RenderKeyframe> frames = new ArrayList<>(subdivisions - 1);
            PathNode endNode = null;
            for (int j = 1; j <= subdivisions; j++) {
                float pt = (float) j / subdivisions;
                Ellipse ellipse = staticEllipse != null ? staticEllipse
                        : createEllipse(prevOwner.lerp(currOwner, pt), prevTarget.lerp(currTarget, pt));
                float progress = ZENITH_EASING_CURVE.apply(Mth.clamp((index + pt) / duration, 0.0F, 1.0F));
                PathNode node = getRenderNode(ellipse, progress);
                if (j < subdivisions) {
                    frames.add(new RenderKeyframe(pt, node));
                } else {
                    endNode = node;
                }
            }
            sampledStep = index;
            cachedFrames = frames;
            cachedEnd = endNode;
            sampledOwnerPos = currOwner;
            sampledTargetPos = currTarget;
        }

        @Override
        public boolean isFinished() {
            return step >= getFlightTicks();
        }

        @Override
        public int getCurrentIndex() {
            return step;
        }

        @Override
        public List<RenderKeyframe> getRenderKeyframes(int index) {
            if (index < 0 || index >= getFlightTicks()) {
                return List.of();
            }
            ensureSampled(index);
            return cachedFrames;
        }

        @Override
        public PathNode advance() {
            if (isFinished()) {
                return null;
            }
            ensureSampled(step);
            previousOwnerPos = sampledOwnerPos;
            previousTargetPos = sampledTargetPos;
            step++;
            return cachedEnd;
        }
    }

    public enum PowerSource {
        COPPER_SHORT_SWORD(0xEBA687),
        LIGHTS_BANE(0x7A42BF),
        MURAMASA(0x384ED2),
        BLOOD_BUTCHERER(0xED1C24),
        STARFURY(0xEC3EC0),
        ENCHANTED_SWORD(0x5B9EE8),
        BEE_KEEPER(0xFFE745),
        BLADE_OF_GRASS(0x6BCB00),
        FIERY_GREATSWORD(0xFE9E23),
        NIGHTS_EDGE(0xB336C9),
        TRUE_NIGHTS_EDGE(0xB336C9),
        EXCALIBUR(0xECC813),
        TRUE_EXCALIBUR(0xECC813),
        TERRAGRIM(0xB2FFB4),
        THE_HORSEMANS_BLADE(0xFC5F04),
        TERRA_BLADE(0x50DE7A),
        SEEDLER(0x8FD71D),
        INFLUX_WAVER(0x54EAF5),
        STAR_WRATH(0xED3F85),
        MEOWMERE(0xFEC2FA),
        ZENITH(0xB2FFB4);

        private final int rgb;

        PowerSource(int rgb) {
            this.rgb = rgb;
        }

        public int getColorRGB() {
            return rgb;
        }

        public int getColorARBG(float alpha) {
            return FastColor.ARGB32.color((int) (alpha * 255), rgb);
        }
    }
}
