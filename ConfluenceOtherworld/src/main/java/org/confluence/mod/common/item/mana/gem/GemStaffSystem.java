package org.confluence.mod.common.item.mana.gem;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.confluence.mod.common.entity.projectile.mana.BaseManaStaffProjectileEntity;
import org.confluence.mod.common.item.mana.BejeweledStaffItem;
import org.confluence.mod.common.item.mana.ManaStaffItem;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 宝石法杖服务端施法、功能胸甲快照与红玉半程补射调度。
 */
@Mod.EventBusSubscriber(modid = "confluence", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GemStaffSystem {
    private static final Map<UUID, Long> CAST_SEQUENCES = new HashMap<>();
    private static final List<PendingRubyShot> PENDING_RUBY_SHOTS = new ArrayList<>();

    private GemStaffSystem() {}

    public static boolean isGemStaffCast(ManaStaffItem<?> item, BaseManaStaffProjectileEntity projectile) {
        return item instanceof BejeweledStaffItem || GemType.fromVariant(projectile.getVariant()) != null;
    }

    public static void shoot(
            ManaStaffItem<?> item,
            ServerPlayer player,
            ItemStack stack,
            BaseManaStaffProjectileEntity firstProjectile,
            float damage,
            float staffVelocity,
            int baseCooldown,
            int actualUseTicks,
            SoundEvent shootSound
    ) {
        boolean bejeweled = item instanceof BejeweledStaffItem;
        GemType staffGem = bejeweled ? null : GemType.fromVariant(firstProjectile.getVariant());
        GemType robeGem = GemType.fromRobeItem(player.getItemBySlot(EquipmentSlot.CHEST));

        firstProjectile.setDamage(damage);
        firstProjectile.setDefaultVelocity(staffVelocity);
        firstProjectile.setOwner(player);

        float modifiedDamage = firstProjectile.getEffectiveDamageInput();
        float baseKnockback = firstProjectile.getEffectiveBaseKnockBack();
        float rawVelocity = staffVelocity * 8.0F;
        long castSeq = CAST_SEQUENCES.merge(player.getUUID(), 1L, Long::sum);
        long castSeed = GemCastSnapshot.mixSeed(
                player.getUUID().getMostSignificantBits() ^ player.getUUID().getLeastSignificantBits(),
                player.level().getGameTime(),
                castSeq
        );

        GemCastSnapshot snapshot = GemCastSnapshot.resolve(
                staffGem,
                robeGem,
                bejeweled,
                damage,
                modifiedDamage,
                rawVelocity,
                baseKnockback,
                castSeq,
                castSeed
        );

        spawnWave(player, snapshot, firstProjectile, 0);
        if (snapshot.shouldScheduleDelayedRubyShot()) {
            int totalFrames = snapshot.computeRubyTotalFrames(baseCooldown, actualUseTicks);
            PENDING_RUBY_SHOTS.add(new PendingRubyShot(
                    player.getUUID(),
                    player.level().dimension(),
                    snapshot,
                    shootSound,
                    totalFrames,
                    totalFrames / 2
            ));
        }
    }

    private static void spawnWave(ServerPlayer player, GemCastSnapshot snapshot, @Nullable BaseManaStaffProjectileEntity reusableFirst, int waveIndex) {
        Vec3 dir = player.getViewVector(1.0F).normalize();
        float yawRad = player.getYRot() * Mth.DEG_TO_RAD;
        Vec3 right = new Vec3(-Mth.cos(yawRad), 0.0D, -Mth.sin(yawRad));
        Vec3 up = right.cross(dir).normalize();
        Vec3 eyePos = new Vec3(player.getX(), player.getEyeY() - 0.1D, player.getZ());
        Vec3 origin = resolveSpawnOrigin(player, eyePos, right, up, snapshot, waveIndex);

        if (snapshot.isBejeweled()) {
            double spreadRad = Math.toRadians(4.5D);
            double[] angles = { -spreadRad, 0.0D, spreadRad };
            double[] speedScales = { 1.0D, 1.1D, 1.0D };
            float[] phases = { 0.0F, (float) Math.PI, 0.0F };
            boolean hasSapphire = snapshot.hasFlag(GemType.SAPPHIRE);
            for (int i = 0; i < 3; i++) {
                Vec3 boltDir = dir.scale(Math.cos(angles[i])).add(right.scale(Math.sin(angles[i]))).normalize();
                Vec3 boltRight = right.subtract(boltDir.scale(right.dot(boltDir))).normalize();
                Vec3 initVel = boltDir.scale(snapshot.initialSpeedPerSubstep() * speedScales[i]);
                BaseManaStaffProjectileEntity bolt = i == 0 && reusableFirst != null && reusableFirst.getVariant() == snapshot.visualVariant()
                        ? reusableFirst
                        : new BaseManaStaffProjectileEntity(player, snapshot.visualVariant());
                bolt.setPos(origin.x, origin.y, origin.z);
                bolt.setOwner(player);
                long boltSeed = GemCastSnapshot.mixSeed(snapshot.castSeed(), waveIndex, i);
                bolt.configureGem(snapshot, initVel, boltRight, hasSapphire ? phases[i] : 0.0F, boltSeed);
                player.level().addFreshEntity(bolt);
            }
        } else {
            int count = snapshot.hasFlag(GemType.SAPPHIRE) ? 2 : 1;
            for (int i = 0; i < count; i++) {
                float phase = i == 1 ? (float) Math.PI : 0.0F;
                Vec3 initVel = dir.scale(snapshot.initialSpeedPerSubstep());
                BaseManaStaffProjectileEntity bolt = i == 0 && reusableFirst != null
                        ? reusableFirst
                        : new BaseManaStaffProjectileEntity(player, snapshot.visualVariant());
                bolt.setPos(origin.x, origin.y, origin.z);
                bolt.setOwner(player);
                long boltSeed = GemCastSnapshot.mixSeed(snapshot.castSeed(), waveIndex, i);
                bolt.configureGem(snapshot, initVel, right, phase, boltSeed);
                player.level().addFreshEntity(bolt);
            }
        }
    }

    private static Vec3 resolveSpawnOrigin(ServerPlayer player, Vec3 eyePos, Vec3 right, Vec3 up, GemCastSnapshot snapshot, int waveIndex) {
        if (!snapshot.hasFlag(GemType.RUBY)) {
            return eyePos;
        }
        long raw = GemCastSnapshot.mixSeed(snapshot.castSeed(), waveIndex, 0x52554259L);
        double unit = (double) (raw >>> 11) * (1.0D / (1L << 53));
        double theta = unit * (Math.PI * 2.0D);
        double radius = 12.0D / 32.0D;
        Vec3 desired = eyePos.add(right.scale(Math.cos(theta) * radius)).add(up.scale(Math.sin(theta) * radius));
        BlockHitResult hit = player.level().clip(new ClipContext(eyePos, desired, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() == HitResult.Type.BLOCK) {
            Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
            return hit.getLocation().add(normal.scale(0.02D));
        }
        return desired;
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel serverLevel && !PENDING_RUBY_SHOTS.isEmpty()) {
            ResourceKey<Level> dimension = serverLevel.dimension();
            Iterator<PendingRubyShot> iterator = PENDING_RUBY_SHOTS.iterator();
            while (iterator.hasNext()) {
                PendingRubyShot pending = iterator.next();
                if (pending.dimension.equals(dimension)) {
                    pending.remainingFrames -= 3;
                    if (pending.remainingFrames <= pending.triggerFrame) {
                        Player found = serverLevel.getPlayerByUUID(pending.playerId);
                        if (found instanceof ServerPlayer serverPlayer && serverPlayer.isAlive() && !serverPlayer.isRemoved()) {
                            spawnWave(serverPlayer, pending.snapshot, null, 1);
                            serverLevel.playSound(null, serverPlayer.getX(), serverPlayer.getEyeY(), serverPlayer.getZ(), pending.shootSound, SoundSource.PLAYERS, 1.0F, 1.0F);
                        }
                        iterator.remove();
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        PENDING_RUBY_SHOTS.clear();
        CAST_SEQUENCES.clear();
    }

    private static final class PendingRubyShot {
        private final UUID playerId;
        private final ResourceKey<Level> dimension;
        private final GemCastSnapshot snapshot;
        private final SoundEvent shootSound;
        private int remainingFrames;
        private final int triggerFrame;

        private PendingRubyShot(UUID playerId, ResourceKey<Level> dimension, GemCastSnapshot snapshot, SoundEvent shootSound, int remainingFrames, int triggerFrame) {
            this.playerId = playerId;
            this.dimension = dimension;
            this.snapshot = snapshot;
            this.shootSound = shootSound;
            this.remainingFrames = remainingFrames;
            this.triggerFrame = triggerFrame;
        }
    }
}
