package org.confluence.mod.common.item.mana;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.confluence.mod.common.entity.projectile.mana.BaseManaStaffProjectileEntity;
import org.confluence.mod.common.entity.projectile.mana.BaseManaStaffProjectileEntity.Variant;
import org.confluence.mod.common.entity.projectile.mana.GemStaffRules;
import org.confluence.mod.common.entity.projectile.mana.GemStaffRules.AimBasis;
import org.confluence.mod.common.entity.projectile.mana.GemStaffRules.GemAbility;
import org.confluence.mod.common.entity.projectile.mana.GemStaffRules.GemCastSnapshot;
import org.confluence.mod.common.entity.projectile.mana.GemStaffRules.SourceStaffStats;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/// 服务端宝石法杖施法快照与红玉延迟补射调度
@EventBusSubscriber(modid = "confluence")
public final class GemStaffCastHandler {
    private static final Map<UUID, Integer> CAST_SEQUENCES = new HashMap<>();
    private static final Map<UUID, List<PendingVolley>> PENDING_VOLLEYS = new HashMap<>();

    private GemStaffCastHandler() {}

    private record PendingVolley(
            long fireAtGameTime,
            Level level,
            GemCastSnapshot snapshot,
            @Nullable Variant staffVariant,
            Supplier<BaseManaStaffProjectileEntity> projectileFactory,
            Runnable playShootSound
    ) {}

    /// 按当前功能胸槽锁定施法快照，立即发射首波并按需预约红玉补射
    public static void castGemStaff(
            ServerPlayer player,
            BaseManaStaffProjectileEntity firstProjectile,
            float weaponDamage,
            float rawVelocity,
            int baseCooldownTicks,
            int useCooldownTicks,
            Supplier<BaseManaStaffProjectileEntity> extraFactory,
            Runnable playShootSound
    ) {
        UUID playerId = player.getUUID();
        int castSequence = CAST_SEQUENCES.getOrDefault(playerId, 0) + 1;
        CAST_SEQUENCES.put(playerId, castSequence);
        long castSeed = GemStaffRules.mixSeed(
                playerId.getMostSignificantBits()
                        ^ playerId.getLeastSignificantBits()
                        ^ (player.level().getGameTime() * 0x9E3779B97F4A7C15L)
                        ^ ((long) castSequence * 0xBF58476D1CE4E5B9L)
        );

        boolean allGems = firstProjectile.isAllGems();
        @Nullable Variant staffVariant = allGems ? null : firstProjectile.getVariant();
        GemAbility staffGem = allGems ? null : GemAbility.fromVariant(staffVariant);
        GemAbility robeGem = GemStaffRules.detectFunctionalChestRobe(player);
        SourceStaffStats sourceStats = GemStaffRules.resolveSourceStats(staffGem, allGems);

        firstProjectile.setOwner(player);
        firstProjectile.setDamage(weaponDamage);
        float modifiedWeaponDamage = firstProjectile.getCalculatedDamage();

        GemCastSnapshot snapshot = GemStaffRules.createSnapshot(
                staffGem,
                robeGem,
                allGems,
                sourceStats,
                weaponDamage,
                modifiedWeaponDamage,
                rawVelocity,
                castSequence,
                castSeed
        );

        spawnVolley(player, snapshot, staffVariant, firstProjectile, extraFactory, castSeed);

        if (snapshot.hasDelayedRubyShot()) {
            int sourceUseFrames = sourceStats != null ? sourceStats.useFrames() : 0;
            int delayTicks = GemStaffRules.computeDelayedShotDelayTicks(sourceUseFrames, baseCooldownTicks, useCooldownTicks);
            long fireAt = player.level().getGameTime() + delayTicks;
            PENDING_VOLLEYS.computeIfAbsent(playerId, key -> new ArrayList<>()).add(
                    new PendingVolley(fireAt, player.level(), snapshot, staffVariant, extraFactory, playShootSound)
            );
        }
    }

    private static void spawnVolley(
            ServerPlayer player,
            GemCastSnapshot snapshot,
            @Nullable Variant staffVariant,
            @Nullable BaseManaStaffProjectileEntity firstProjectile,
            Supplier<BaseManaStaffProjectileEntity> extraFactory,
            long volleySeed
    ) {
        Vec3 eyeOrigin = new Vec3(player.getX(), player.getEyeY() - 0.1, player.getZ());
        AimBasis basis = AimBasis.fromLook(player.getViewVector(1.0F), player.getYRot());
        int count = snapshot.volleySize();
        Variant visualVariant = (snapshot.isAllGems() || staffVariant == null)
                ? GemStaffRules.pickBejeweledVisualVariant(volleySeed)
                : staffVariant;

        for (int i = 0; i < count; i++) {
            BaseManaStaffProjectileEntity projectile = (i == 0 && firstProjectile != null) ? firstProjectile : extraFactory.get();
            long projectileSeed = GemStaffRules.mixSeed(volleySeed + (long) (i + 1) * 0x9E3779B97F4A7C15L);

            Vec3 direction;
            Vec3 waveAxis;
            double speedScale;
            double wavePhase;
            if (snapshot.isAllGems()) {
                double angleRad = Math.toRadians((i - 1) * 4.5);
                double cos = Math.cos(angleRad);
                double sin = Math.sin(angleRad);
                direction = basis.forward().scale(cos).add(basis.right().scale(sin)).normalize();
                waveAxis = basis.right().scale(cos).subtract(basis.forward().scale(sin)).normalize();
                speedScale = i == 1 ? 1.1 : 1.0;
                wavePhase = (i % 2 == 0) ? 0.0 : Math.PI;
            } else {
                direction = basis.forward();
                waveAxis = basis.right();
                speedScale = 1.0;
                wavePhase = i == 0 ? 0.0 : Math.PI;
            }

            Vec3 spawnPos = eyeOrigin;
            if (snapshot.has(GemAbility.RUBY)) {
                double theta = GemStaffRules.deterministicUnitDouble(projectileSeed) * (Math.PI * 2.0);
                double radius = 12.0 / 32.0;
                Vec3 offset = basis.right().scale(Math.cos(theta) * radius).add(basis.up().scale(Math.sin(theta) * radius));
                Vec3 candidate = eyeOrigin.add(offset);
                BlockHitResult clip = player.level().clip(new ClipContext(eyeOrigin, candidate, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, projectile));
                if (clip.getType() == HitResult.Type.BLOCK) {
                    Direction face = clip.getDirection();
                    spawnPos = clip.getLocation().add(face.getStepX() * 0.02, face.getStepY() * 0.02, face.getStepZ() * 0.02);
                } else {
                    spawnPos = candidate;
                }
            }

            projectile.setOwner(player);
            projectile.configureGemShot(snapshot, visualVariant, spawnPos, direction, speedScale, waveAxis, wavePhase, projectileSeed);
            player.level().addFreshEntity(projectile);
        }
    }

    /// 推进并触发到期的红玉补射，不重复扣魔或重置冷却
    public static void tickPlayer(ServerPlayer player) {
        UUID playerId = player.getUUID();
        List<PendingVolley> queue = PENDING_VOLLEYS.get(playerId);
        if (queue != null) {
            if (!player.isAlive() || player.isRemoved()) {
                PENDING_VOLLEYS.remove(playerId);
            } else {
                long gameTime = player.level().getGameTime();
                List<PendingVolley> due = null;
                Iterator<PendingVolley> iterator = queue.iterator();
                while (iterator.hasNext()) {
                    PendingVolley pending = iterator.next();
                    if (pending.level() != player.level()) {
                        iterator.remove();
                    } else if (gameTime >= pending.fireAtGameTime()) {
                        if (due == null) {
                            due = new ArrayList<>();
                        }
                        due.add(pending);
                        iterator.remove();
                    }
                }
                if (queue.isEmpty()) {
                    PENDING_VOLLEYS.remove(playerId);
                }
                if (due != null) {
                    for (PendingVolley pending : due) {
                        long delayedSeed = GemStaffRules.mixSeed(pending.snapshot().seed() ^ 0xD1B54A32D192ED03L);
                        spawnVolley(player, pending.snapshot(), pending.staffVariant(), null, pending.projectileFactory(), delayedSeed);
                        pending.playShootSound().run();
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            tickPlayer(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        PENDING_VOLLEYS.remove(id);
        CAST_SEQUENCES.remove(id);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        PENDING_VOLLEYS.clear();
        CAST_SEQUENCES.clear();
    }
}
