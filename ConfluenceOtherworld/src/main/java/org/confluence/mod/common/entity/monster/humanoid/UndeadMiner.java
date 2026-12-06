package org.confluence.mod.common.entity.monster.humanoid;

import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.level.Level;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.common.init.item.ArmorItems;
import org.confluence.mod.common.init.item.PickaxeItems;

public class UndeadMiner extends Skeleton {
    public UndeadMiner(EntityType<? extends Skeleton> type, Level level) {
        super(type, level);
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        LibEntityUtils.setItemAndDropChance(this, difficulty, EquipmentSlot.HEAD, ArmorItems.MINING_HELMET.get(), 1.0F);
        LibEntityUtils.setItemAndDropChance(this, difficulty, EquipmentSlot.CHEST, ArmorItems.MINING_CHESTPLATE.get(), 1.0F);
        LibEntityUtils.setItemAndDropChance(this, difficulty, EquipmentSlot.LEGS, ArmorItems.MINING_LEGGINGS.get(), 1.0F);
        LibEntityUtils.setItemAndDropChance(this, difficulty, EquipmentSlot.FEET, ArmorItems.MINING_BOOTS.get(), 1.0F);
        LibEntityUtils.setItemAndDropChance(this, difficulty, EquipmentSlot.MAINHAND, PickaxeItems.BONE_PICKAXE.get(), 0.25F);
    }
}
