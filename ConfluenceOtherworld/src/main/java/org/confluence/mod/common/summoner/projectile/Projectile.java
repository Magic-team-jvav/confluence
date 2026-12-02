package org.confluence.mod.common.summoner.projectile;

import net.minecraft.core.Holder;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.common.LibDamageTypes;
import org.confluence.mod.common.summoner.attachmentEntity.AttachmentEntity;
import org.confluence.mod.common.summoner.attachmentEntity.AttachmentEntityDamageSource;
import org.confluence.mod.common.summoner.attachmentEntity.AttachmentEntityType;
import org.confluence.mod.common.summoner.attachmentEntity.MomentumAttachmentEntity;
import org.jetbrains.annotations.NotNull;

public abstract class Projectile extends MomentumAttachmentEntity {

    protected int maxTickCount = 200;

    public Projectile(Holder<AttachmentEntityType<? extends AttachmentEntity>> type) {
        super(type);
    }

    @Override
    public @NotNull AttachmentEntityDamageSource getDamageSource() {
        return new AttachmentEntityDamageSource(LibDamageTypes.of(getLevel(), LibDamageTypes.SUMMONER, null, owner).typeHolder(), null, owner, getPos(), this);
    }

    @Override
    public void tick() {
        super.tick();
        if (getMaxTickCount() > 0 && getTickCount() >= getMaxTickCount()) {
            setRemove();
        }
    }

    @Override
    public void tickPhysics() {
        super.tickPhysics();
        if (isPhysics()) {
            Vec3 velocity = getVelocity();
            setCurrentPathNode(getCurrentPathNode().faceDirection(velocity));
        }
    }

    @Override
    public void onLevelChange() {
        setRemove();
    }

    public void setMaxTickCount(int maxTickCount) {
        this.maxTickCount = maxTickCount;
    }

    public int getMaxTickCount() {
        return maxTickCount;
    }
}
