package org.confluence.mod.common.summoner.attachmentEntity;

import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class AttachmentEntityDamageSource extends DamageSource {

    private final AttachmentEntity attachmentEntity;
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
}
