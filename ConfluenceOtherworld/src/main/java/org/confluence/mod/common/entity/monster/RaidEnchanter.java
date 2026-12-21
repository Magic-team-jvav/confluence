package org.confluence.mod.common.entity.monster;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.api.entity.Boss;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.api.summon.OwnedSummon;
import org.confluence.mod.common.init.ModEffects;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

public final class RaidEnchanter extends CombatMonster {
    /// 连接期间每 5 刻刷新一次短效增益，施法者死亡、遮挡或超距后自动失效。
    private final List<Monster> links = new ObjectArrayList<>();
    /// 前摇只影响本批新增目标，补位期间继续维持已有光束。
    private final List<Monster> pending = new ObjectArrayList<>();
    @Nullable
    private Monster rendezvous;
    private int windup;

    public RaidEnchanter(EntityType<? extends RaidEnchanter> type, Level level) {
        super(type, level);
        equipWeapon(Items.ENCHANTED_BOOK);
    }

    @Override
    protected void stopCombat() {
        super.stopCombat();
        links.clear();
        pending.clear();
        windup = 0;
        rendezvous = null;
    }

    @Override
    protected void fight(LivingEntity target) {
        if (rendezvous != null && (!suitable(rendezvous) || eligible(rendezvous) || distanceToSqr(rendezvous) > 576))
            rendezvous = null;
        if (rendezvous == null || distanceToSqr(target) < 49) keepDistance(target, 7, 12);
        else approach(rendezvous, 10);
        ServerLevel server = (ServerLevel) level();
        int tier = LibUtils.switchByDifficulty(level(), 1, 2, 3);
        links.removeIf(mob -> !eligible(mob));
        pending.removeIf(mob -> !eligible(mob) || mob.hasEffect(ModEffects.RAID_ENCHANTMENT.get()));
        int vacant = 2 + tier - links.size();
        if (pending.isEmpty() && vacant > 0 && cooldown == 0) {
            var allies = server.getEntitiesOfClass(Monster.class, getBoundingBox().inflate(24), mob -> mob != target && suitable(mob)
                    && !links.contains(mob) && !mob.hasEffect(ModEffects.RAID_ENCHANTMENT.get()));
            allies.sort(Comparator.comparingDouble(this::distanceToSqr));
            var casters = server.getEntitiesOfClass(RaidEnchanter.class, getBoundingBox().inflate(33), other -> other != this && other.isAlive());
            for (Monster mob : allies) {
                if (casters.stream().anyMatch(other -> other.pending.contains(mob) || other.links.contains(mob)))
                    continue;
                if (eligible(mob)) pending.add(mob);
                else if (rendezvous == null && pending.isEmpty() && mob.distanceToSqr(target) > 49)
                    rendezvous = mob;
                if (pending.size() == vacant) break;
            }
            if (!pending.isEmpty()) rendezvous = null;
            windup = 20;
            cooldown = 15;
        }
        if (!pending.isEmpty()) {
            server.sendParticles(ParticleTypes.ENCHANT, getX(), getEyeY(), getZ(), 6, 0.4, 0.5, 0.4, 0.2);
            if (--windup == 0) {
                links.addAll(pending);
                pending.clear();
            }
        }
        if (tickCount % 5 != 0) return;
        for (Monster ally : links) {
            ally.addEffect(new MobEffectInstance(ModEffects.RAID_ENCHANTMENT.get(), 10, tier - 1, false, false, false), this);
            for (int i = 1; i <= 20; i++) {
                Vec3 point = getEyePosition().lerp(ally.getEyePosition(), i / 20.0);
                server.sendParticles(ParticleTypes.WITCH, point.x, point.y, point.z, 1, 0, 0, 0, 0);
            }
        }
    }

    private boolean eligible(Monster mob) {
        return suitable(mob) && distanceToSqr(mob) <= 256 && hasLineOfSight(mob);
    }

    private boolean suitable(Monster mob) {
        if (!mob.isAlive() || mob.level() != level() || mob instanceof RaidEnchanter || mob instanceof ArchIllager)
            return false;
        if (mob instanceof Boss || mob instanceof OwnedSummon || mob == getTarget() || mob.getTarget() == this)
            return false;
        if (mob instanceof SnowCreeper snow && snow.isFriendly()) return false;
        return true;
    }
}
