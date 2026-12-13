package org.confluence.mod.api;

import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.ApiStatus;

@Deprecated(since = "1.2.16", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
@FunctionalInterface
public interface EffectStrategyComponent {
    void applyAll(LivingEntity owner, LivingEntity target);
}
