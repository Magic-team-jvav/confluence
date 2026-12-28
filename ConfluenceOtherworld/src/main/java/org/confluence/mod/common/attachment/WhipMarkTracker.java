package org.confluence.mod.common.attachment;

import it.unimi.dsi.fastutil.objects.Reference2ObjectLinkedOpenHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.Confluence;
import org.confluence.mod.api.event.summon.SummonMarkApplyEvent;
import org.confluence.mod.common.component.prefix.ModPrefix;
import org.confluence.mod.common.entity.projectile.whip.WhipEffectProjectile;
import org.confluence.mod.common.init.ModAttachmentTypes;
import org.confluence.mod.common.item.whip.WhipEffects;
import org.confluence.mod.common.summoner.attachmentEntity.AttachmentEntityDamageSource;
import org.confluence.mod.common.summoner.summonMark.SummonMarkInstance;
import org.confluence.mod.common.summoner.summonMark.SummonMarkType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.attachment.IPortAttachmentHolder;
import org.mesdag.portlib.attachment.PortAttachmentSyncHandler;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.network.PortRegistryFriendlyByteBuf;


public class WhipMarkTracker {
    public static final ResourceLocation TEXTURE = Confluence.asResource("textures/vfx/summon/summon_mark.png");
    private final Player owner;
    private final Reference2ObjectLinkedOpenHashMap<LivingEntity, SummonMarkInstance> marks = new Reference2ObjectLinkedOpenHashMap<>();
    private @Nullable LivingEntity target;
    private @Nullable WhipEffectProjectile companion;

    public WhipMarkTracker(IPortAttachmentHolder owner) {
        if (owner instanceof Player player) {
            this.owner = player;
        } else {
            throw new IllegalArgumentException(owner + " is not a valid WhipMarkTracker");
        }
    }

    /// 只计算本次攻击的数值，实际扣血后再消耗蓄能。
    public static float process(DamageSource source, LivingEntity victim, float amount) {
        if (amount <= 0 || !(source instanceof AttachmentEntityDamageSource summon)) return amount;
        Player player = summon.getOwner();
        if (!(player instanceof ServerPlayer) || player == victim) return amount;
        WhipMarkTracker tracker = player.getData(ModAttachmentTypes.SUMMON_MARK_DATA);
        SummonMarkInstance mark = tracker.marks.get(victim);
        if (mark == null || !mark.isCharged()) return amount;
        return WhipEffects.modifyHit(player, victim, mark, summon, amount);
    }

    public void afterHit(LivingEntity victim, AttachmentEntityDamageSource source, float damage) {
        SummonMarkInstance mark = marks.get(victim);
        if (mark != null && damage > 0 && source.getOwner() == owner) {
            WhipEffects.afterHit(owner, victim, mark, source, damage);
        }
    }

    public void tick() {
        if (owner.level().isClientSide()) {
            if (target != null && !target.isAlive()) this.target = null;
            return;
        }
        if (marks.isEmpty()) return;
        marks.reference2ObjectEntrySet().removeIf(entry -> {
            LivingEntity victim = entry.getKey();
            return !owner.isAlive() || !victim.isAlive() || victim.level() != owner.level() || entry.getValue().tick();
        });
        focus(marks.isEmpty() ? null : marks.lastKey());
    }

    /// 返回本目标更新后的标记。无效目标或事件被取消时返回 null，保留原来的集火和蓄能。
    public @Nullable SummonMarkInstance apply(LivingEntity victim, SummonMarkType type) {
        if (owner == victim || owner.level() != victim.level() || !victim.isAlive()) return null;
        if (victim instanceof Player && !LibEntityUtils.allowsAttack(owner, victim)) return null;
        SummonMarkInstance incoming = type.createInstance();
        if (PortEventHandler.postEventWithReturn(new SummonMarkApplyEvent(owner, victim, incoming)).isCanceled()) {
            return null;
        }
        if (!marks.isEmpty()) {
            SummonMarkType old = marks.get(marks.lastKey()).getType();
            if (old != type) {
                WhipEffects.onReplaced(owner, old.effect());
                if (companion != null) companion.discard();
                this.companion = null;
                marks.clear();
            }
        }
        SummonMarkInstance mark = marks.getAndMoveToLast(victim);
        if (mark == null) {
            mark = incoming;
            marks.put(victim, mark);
        } else {
            mark.setDuration(incoming.getDuration());
        }
        focus(victim);
        return mark;
    }

    public float getDamageModifier(LivingEntity victim, AttachmentEntityDamageSource source, float damage) {
        SummonMarkInstance mark = marks.get(victim);
        if (mark == null) return damage;
        SummonMarkType type = mark.getType();
        source.setArmorPenetration(source.getArmorPenetration() + type.additionalArmorPierce());
        source.setCriticalChance(source.getCriticalChance() + type.criticalHitRate());
        if (source.getAttachmentEntity().getPrefix() instanceof ModPrefix.Summon summon) {
            damage += summon.tagDamage();
        }
        return damage + type.additionalDamage();
    }

    public void dischargeAll() {
        marks.values().forEach(SummonMarkInstance::discharge);
    }

    public void summonCompanion(LivingEntity victim, EntityType<WhipEffectProjectile> type, float damage) {
        if (companion != null && companion.isAlive() && companion.level() == owner.level() && companion.getType() == type) {
            companion.refresh(victim);
        } else {
            this.companion = WhipEffectProjectile.spawn(owner, victim, type, damage);
        }
    }

    public Player getOwner() {
        return owner;
    }

    public @Nullable LivingEntity getMarkTarget() {
        return target;
    }

    private void focus(@Nullable LivingEntity victim) {
        if (target == victim) return;
        this.target = victim;
        owner.syncData(ModAttachmentTypes.SUMMON_MARK_DATA.get());
    }

    public static final class SyncHandler implements PortAttachmentSyncHandler<WhipMarkTracker> {

        @Override
        public void write(PortRegistryFriendlyByteBuf buf, WhipMarkTracker data, boolean initialSync) {
            buf.writeInt(data.target == null ? -1 : data.target.getId());
        }

        @Override
        public WhipMarkTracker read(@NotNull IPortAttachmentHolder holder, @NotNull PortRegistryFriendlyByteBuf buf, @Nullable WhipMarkTracker oldData) {
            WhipMarkTracker data = oldData == null ? new WhipMarkTracker(holder) : oldData;
            int id = buf.readInt();
            if (holder instanceof Entity entity && entity.level().getEntity(id) instanceof LivingEntity living) {
                data.target = living;
            } else {
                data.target = null;
            }
            return data;
        }
    }
}
