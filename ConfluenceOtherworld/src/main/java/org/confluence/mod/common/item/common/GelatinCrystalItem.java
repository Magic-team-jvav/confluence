package org.confluence.mod.common.item.common;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.init.ModDynamicBiomes;
import org.confluence.mod.common.init.ModSoundEvents;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.util.ModUtils;

public class GelatinCrystalItem extends BossSummoningItem {
    public GelatinCrystalItem() {
        super(player -> ModDynamicBiomes.HALLOW.matches(player.level(), player.blockPosition()), level -> BossEntities.QUEEN_SLIME.get().create(level));
    }

    @Override
    protected Vec3 getSpawnPosition(ServerLevel level, Player player) {
        return ModUtils.getBossSpawnPosition(level, player.blockPosition(), true);
    }

    @Override
    protected void onSummoned(ServerLevel level, Player player, Mob boss) {
        level.playSound(null, player.blockPosition(), ModSoundEvents.ITEM_QUEEN_SLIME.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        player.getCooldowns().addCooldown(this, 20);
    }
}
