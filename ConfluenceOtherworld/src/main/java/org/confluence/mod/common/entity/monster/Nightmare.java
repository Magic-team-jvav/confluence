package org.confluence.mod.common.entity.monster;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.init.ModEffects;
import org.mesdag.portlib.wrapper.world.entity.ai.attributes.PortAttributeModifier;

import java.util.List;

public final class Nightmare extends CombatMonster {
    private boolean firstStrike = true;
    private boolean scaled;

    public Nightmare(EntityType<? extends Nightmare> type, Level level) {
        super(type, level, Movement.FLY);
        setNoGravity(true);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("FirstStrike", firstStrike);
        tag.putBoolean("Scaled", scaled);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        firstStrike = tag.getBoolean("FirstStrike");
        scaled = tag.getBoolean("Scaled");
    }

    @Override
    protected boolean hasEntityContactAttack() {
        return true;
    }

    /// 以首次锁定玩家时的未眠时长为准，第三天为基础值，第六天达到三倍。
    private void scaleFromRest(ServerPlayer player) {
        double days = player.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST)) / 24000.0;
        double bonus = net.minecraft.util.Mth.clamp((days - 3) * 2 / 3, 0, 2);
        scaled = true;
        if (bonus == 0) return;
        float ratio = getHealth() / getMaxHealth();
        var modifier = new PortAttributeModifier(Confluence.asResource("nightmare_insomnia"), bonus, PortAttributeModifier.Operation.ADD_MULTIPLIED_BASE).unwrap();
        for (var attribute : List.of(Attributes.MAX_HEALTH, Attributes.ATTACK_DAMAGE, Attributes.ARMOR)) {
            getAttribute(attribute).addPermanentModifier(modifier);
        }
        setHealth(getMaxHealth() * ratio);
    }

    @Override
    protected void fight(LivingEntity target) {
        if (!scaled && target instanceof ServerPlayer player) scaleFromRest(player);
        flyTo(target.getEyePosition(), 0.5);
    }

    @Override
    public boolean doHurtTarget(Entity entity) {
        boolean critical = firstStrike && random.nextFloat() < 0.3F;
        boolean hit = critical ? entity.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 2) : super.doHurtTarget(entity);
        if (!hit) return false;
        firstStrike = false;
        if (entity instanceof LivingEntity victim)
            victim.addEffect(new MobEffectInstance(ModEffects.WATER_CANDLE.get(), 300), this);
        if (critical) kill();
        return true;
    }
}
