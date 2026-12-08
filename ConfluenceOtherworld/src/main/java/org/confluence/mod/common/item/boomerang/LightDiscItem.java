package org.confluence.mod.common.item.boomerang;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.common.entity.projectile.BoomerangProjectile;
import org.joml.Vector3f;

public final class LightDiscItem extends BoomerangItem {
    private static final int MAX_DISCS = 6;
    private static final DustParticleOptions TRAIL = new DustParticleOptions(new Vector3f(0.24F, 0.56F, 1.0F), 0.8F);

    public LightDiscItem(ModRarity rarity) {
        super(new Settings(25.0F, 2.0F, 1.8F, 15, 5, MAX_DISCS, 1, false,
                new Item.Properties().component(ConfluenceMagicLib.MOD_RARITY, rarity)));
    }

    @Override
    public boolean bouncesOffBlocks() {
        return true;
    }

    @Override
    protected int capActiveProjectiles(int maximumActive) {
        return MAX_DISCS;
    }

    @Override
    public void emitFlightParticles(BoomerangProjectile projectile, Vec3 movement) {
        for (int i = 0; i < 3; i++) {
            Vec3 point = projectile.position().add(movement.scale(i / 3.0));
            projectile.level().addParticle(TRAIL, point.x, point.y + projectile.getBbHeight() * 0.5, point.z, 0, 0, 0);
        }
    }
}
