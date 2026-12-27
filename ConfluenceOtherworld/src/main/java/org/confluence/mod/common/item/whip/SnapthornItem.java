package org.confluence.mod.common.item.whip;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.api.whip.WhipDirectHitContext;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.summoner.summonMark.SummonMarkType;

import java.util.function.Supplier;

public final class SnapthornItem extends BaseWhipItem {
    public static final float TAG_DAMAGE = 3.0F;

    public SnapthornItem(Supplier<? extends SummonMarkType> summonMarkType) {
        super("snapthorn", ModRarity.ORANGE, 15F, BaseWhipItem.attackSpeedModifierForUseTime(30), 1.85F, 15, summonMarkType);
    }

    @Override
    public float damageFalloff() {return 0.6F;}

    @Override
    public float minimumDamageMultiplier() {return 0.0F;}

    @Override
    public void onDirectHit(WhipDirectHitContext context) {
        context.owner().addEffect(new MobEffectInstance(ModEffects.JUNGLES_FURY.get(), 60));
        if (context.owner().getRandom().nextInt(5) == 0) {
            context.target().addEffect(new MobEffectInstance(MobEffects.POISON, 60), context.owner());
        }
    }
}
