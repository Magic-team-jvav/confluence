package org.confluence.mod.api.event.summon;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.summoner.attachmentEntity.AttachmentEntityDamageSource;

/**
 * 召唤物已计算标记和玩家属性加成，尚未检查目标的受击间隔。取消会跳过本次攻击，事件触发并不保证实际造成伤害。
 */
public final class SummonAttackEvent extends PlayerEvent implements ICancellableEvent {
    private final Entity hitEntity;
    private final LivingEntity target;
    private final AttachmentEntityDamageSource source;
    private float damage;

    public SummonAttackEvent(Player owner, Entity hitEntity, LivingEntity target, AttachmentEntityDamageSource source, float damage) {
        super(owner);
        this.hitEntity = hitEntity;
        this.target = target;
        this.source = source;
        this.damage = damage;
    }

    /**
     * @return 实际碰到的实体，多部位生物可能返回其中一个部位
     */
    public Entity getHitEntity() {
        return hitEntity;
    }

    /**
     * @return 承受伤害的生物主体
     */
    public LivingEntity getTarget() {
        return target;
    }

    public AttachmentEntityDamageSource getSource() {
        return source;
    }

    public float getDamage() {
        return damage;
    }

    /**
     * @param damage 进入受击判定前的伤害值，尚未结算目标防御
     */
    public void setDamage(float damage) {
        this.damage = Math.max(0, damage);
    }
}
