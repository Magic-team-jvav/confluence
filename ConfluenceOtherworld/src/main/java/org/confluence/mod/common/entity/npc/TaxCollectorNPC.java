package org.confluence.mod.common.entity.npc;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.init.entity.MonsterEntities;
import org.confluence.mod.common.init.entity.NpcEntities;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

import java.util.UUID;

public final class TaxCollectorNPC extends MeleeNPC {
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("attack");

    public TaxCollectorNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    /// 净化成功时只移除亡魂，等投掷者回到主世界再安排入住。
    public static void purify(Level level, AABB area, UUID thrower) {
        var souls = level.getEntities(MonsterEntities.TORTURED_SOUL.get(), area, Entity::isAlive);
        if (!souls.isEmpty() && NPCSpawner.INSTANCE.unlockForRescuer(NpcEntities.TAX_COLLECTOR.get(), thrower)) {
            souls.get(0).discard();
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        controllers.add(new AnimationController<>(this, "cane", 0, state -> PlayState.STOP).triggerableAnim("attack", ATTACK));
    }

    @Override
    public void beginAttack() {
        triggerAnim("cane", "attack");
    }
}
