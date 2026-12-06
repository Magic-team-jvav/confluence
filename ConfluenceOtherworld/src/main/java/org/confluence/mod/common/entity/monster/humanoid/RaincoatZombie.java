package org.confluence.mod.common.entity.monster.humanoid;

import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.common.init.item.ArmorItems;

public class RaincoatZombie extends Zombie {
    public RaincoatZombie(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        LibEntityUtils.setItemAndDropChance(this, difficulty, EquipmentSlot.HEAD, ArmorItems.RAIN_CAP.get(), 0.003F);
        LibEntityUtils.setItemAndDropChance(this, difficulty, EquipmentSlot.CHEST, ArmorItems.RAINCOAT.get(), 0.003F);
    }
}
