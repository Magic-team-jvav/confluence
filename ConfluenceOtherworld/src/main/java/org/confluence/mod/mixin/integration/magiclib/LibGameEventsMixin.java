package org.confluence.mod.mixin.integration.magiclib;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.confluence.lib.common.event.LibGameEvents;
import org.confluence.lib.mixed.ILibDamageSource;
import org.confluence.mod.common.item.whip.WhipDamageSource;
import org.confluence.mod.common.summoner.attachmentEntity.AttachmentEntityDamageSource;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/// 召唤伤害不套用玩家通用暴击率，改按暴击事件结算结果补发暴击粒子。
@Mixin(value = LibGameEvents.class, remap = false)
public abstract class LibGameEventsMixin {
    @WrapOperation(
            method = "livingDamage$Pre$Lowest",
            at = @At(value = "INVOKE", target = "Lorg/confluence/lib/mixed/ILibDamageSource;processCritical(Lnet/minecraft/world/entity/Entity;FLnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;)F")
    )
    private static float processCritical(@Nullable Entity attacker, float amount, LivingEntity victim, DamageSource damageSource, Operation<Float> original) {
        if (damageSource instanceof AttachmentEntityDamageSource || damageSource instanceof WhipDamageSource) {
            float result = original.call(null, amount, victim, damageSource);
            ILibDamageSource lds = ILibDamageSource.of(damageSource);
            if (attacker instanceof Player player && lds != null && lds.confluence$isCritical()) {
                player.crit(victim);
            }
            return result;
        }
        return original.call(attacker, amount, victim, damageSource);
    }
}
