package org.confluence.mod.common.summoner.attachmentEntity;

import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class AttachmentEntityDamageSource extends DamageSource {

    private final AttachmentEntity attachmentEntity;
    private float untaggedDamage;
    private List<LivingEntity> lightningTargets = List.of();
    private float armorPenetration;
    private float criticalChance;
    private boolean appliesKnockback = true;

    public AttachmentEntityDamageSource(Holder<DamageType> type, @Nullable Entity directEntity, @Nullable Entity causingEntity, @Nullable Vec3 damageSourcePosition, @NotNull AttachmentEntity attachmentEntity) {
        super(type, directEntity, causingEntity, damageSourcePosition);
        this.attachmentEntity = attachmentEntity;
        this.armorPenetration = attachmentEntity.getArmorPierce();
    }

    public AttachmentEntity getAttachmentEntity() {
        return attachmentEntity;
    }

    public Player getOwner() {
        return attachmentEntity.getOwner();
    }

    public float getArmorPenetration() {
        return armorPenetration;
    }

    public void setArmorPenetration(float armorPenetration) {
        this.armorPenetration = armorPenetration;
    }

    public float getCriticalChance() {
        return criticalChance;
    }

    public void setCriticalChance(float criticalChance) {
        this.criticalChance = criticalChance;
    }

    public boolean appliesKnockback() {
        return appliesKnockback;
    }

    public void setAppliesKnockback(boolean appliesKnockback) {
        this.appliesKnockback = appliesKnockback;
    }

    /// 本次召唤物命中的基础伤害，供陨石和花瓣计算倍率，避免重复计入标记加成。
    public void setUntaggedDamage(float damage) {
        this.untaggedDamage = damage;
    }

    public float untaggedDamage() {
        return untaggedDamage;
    }

    public void setLightningTargets(List<LivingEntity> targets) {
        this.lightningTargets = targets;
    }

    public List<LivingEntity> lightningTargets() {
        return lightningTargets;
    }
}
