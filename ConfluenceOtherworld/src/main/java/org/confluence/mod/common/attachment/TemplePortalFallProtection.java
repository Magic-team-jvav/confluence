package org.confluence.mod.common.attachment;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.init.ModAttachmentTypes;

/** 门面接触即生效；计时随实体跨维度保留，不改变下落速度。 */
public final class TemplePortalFallProtection {
    private static final int DURATION = 80;
    private static final ResourceLocation MODIFIER_ID = Confluence.asResource("temple_portal_fall_protection");
    // 与幸运马蹄铁相同，借助原版属性把摔落伤害倍率压到 0。
    private static final AttributeModifier MODIFIER = new AttributeModifier(MODIFIER_ID, -100.0, AttributeModifier.Operation.ADD_VALUE);

    private TemplePortalFallProtection() {}

    public static void grant(Entity entity) {
        if (entity.level().isClientSide) return;
        entity.setData(ModAttachmentTypes.TEMPLE_PORTAL_FALL_PROTECTION, DURATION);
        apply(entity);
    }

    public static void tick(Entity entity) {
        if (entity.level().isClientSide || !entity.hasData(ModAttachmentTypes.TEMPLE_PORTAL_FALL_PROTECTION)) return;
        int remaining = entity.getData(ModAttachmentTypes.TEMPLE_PORTAL_FALL_PROTECTION);
        apply(entity);
        if (remaining <= 1) {
            entity.removeData(ModAttachmentTypes.TEMPLE_PORTAL_FALL_PROTECTION);
            if (entity instanceof LivingEntity living) {
                var attribute = living.getAttribute(Attributes.FALL_DAMAGE_MULTIPLIER);
                if (attribute != null) attribute.removeModifier(MODIFIER_ID);
            }
        } else {
            entity.setData(ModAttachmentTypes.TEMPLE_PORTAL_FALL_PROTECTION, remaining - 1);
        }
    }

    private static void apply(Entity entity) {
        // 船等非生物没有摔落伤害属性，但仍可能因累计下落距离而损坏。
        entity.resetFallDistance();
        if (entity instanceof LivingEntity living) {
            var attribute = living.getAttribute(Attributes.FALL_DAMAGE_MULTIPLIER);
            if (attribute != null && !attribute.hasModifier(MODIFIER_ID)) attribute.addTransientModifier(MODIFIER);
        }
    }
}
