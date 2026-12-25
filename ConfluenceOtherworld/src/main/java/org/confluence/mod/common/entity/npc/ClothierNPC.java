package org.confluence.mod.common.entity.npc;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.boss.BossSummons;
import org.confluence.mod.common.entity.boss.Skeletron;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;
import org.confluence.mod.common.entity.projectile.mana.NPCShadowflameSkullProjectile;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.item.AccessoryItems;
import org.confluence.mod.common.init.item.ManaWeaponItems;
import org.confluence.mod.util.ModUtils;
import org.confluence.terra_curio.util.TCUtils;

public class ClothierNPC extends BaseNPC {
    public ClothierNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    public static boolean canMoveIn() {
        return KillBoard.INSTANCE.isDefeated(BossEntities.SKELETRON.get());
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        NPCShadowflameSkullProjectile projectile = new NPCShadowflameSkullProjectile(
                ModEntities.NPC_SHADOWFLAME_SKULL.get(), this.level());
        projectile.setOwner(this);
        projectile.setTarget(target.hitbox());
        projectile.setPos(this.getX(), this.getEyeY() - 0.1, this.getZ());
        projectile.setDamage(values.damage());
        Vec3 direction = target.aim(this).subtract(projectile.position());
        projectile.shoot(direction.x, direction.y, direction.z, (float) values.projectileSpeed(), 1);
        this.level().addFreshEntity(projectile);
    }

    @Override
    protected void onResidentDeath(ServerLevel level, DamageSource source) {
        super.onResidentDeath(level, source);
        if (LibEntityUtils.getOwner(source) instanceof Player player && LibDateUtils.isNight(level)
                && TCUtils.hasType(player, AccessoryItems.CLOTHIER$KILLER)) {
            Skeletron skeletron = new Skeletron(BossEntities.SKELETRON.get(), level);
            skeletron.setPos(ModUtils.getBossSpawnPosition(level, player.blockPosition(), true));
            BossSummons.summon(level, skeletron, MobSpawnType.EVENT, player);
        }
    }

    @Override
    protected Item defenseWeapon() {
        return ManaWeaponItems.BOOK_OF_SKULLS.get();
    }
}
