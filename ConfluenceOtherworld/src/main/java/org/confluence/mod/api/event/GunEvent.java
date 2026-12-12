package org.confluence.mod.api.event;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import org.confluence.mod.common.item.gun.BaseGun;
import org.confluence.mod.common.item.gun.ShotContext;
import org.jetbrains.annotations.ApiStatus;

import java.util.Collection;
import java.util.List;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class GunEvent<E extends org.confluence.mod.api.event.ranged.GunEvent> extends Event {
    protected final E e;

    public GunEvent(E e) {
        this.e = e;
    }

    public BaseGun getGun() {
        return e.getGun();
    }

    public Player getPlayer() {
        return e.getPlayer();
    }

    public static class Use extends GunEvent<org.confluence.mod.api.event.ranged.GunEvent.Use> implements ICancellableEvent {
        public Use(org.confluence.mod.api.event.ranged.GunEvent.Use e) {
            super(e);
        }

        public int getCooldowns() {
            return e.getCooldowns();
        }

        public void setCooldowns(int cooldowns) {
            e.setCooldowns(cooldowns);
        }

        static {
            DeprecatedEventDispatch.register("ranged");
        }
    }

    public static class ShotConfirmed extends Event {
        private final org.confluence.mod.api.event.ranged.GunEvent.ShotConfirmed e;

        public ShotConfirmed(org.confluence.mod.api.event.ranged.GunEvent.ShotConfirmed e) {
            this.e = e;
        }

        public Player getPlayer() {
            return e.getPlayer();
        }

        static {
            DeprecatedEventDispatch.register("ranged");
        }
    }

    public static class Fire extends GunEvent<org.confluence.mod.api.event.ranged.GunEvent.Fire> {
        public Fire(org.confluence.mod.api.event.ranged.GunEvent.Fire e) {
            super(e);
        }

        public ItemStack getAmmo() {
            return e.getAmmo();
        }

        public void setAmmo(ItemStack bullet) {
            e.setAmmo(bullet);
        }

        public boolean isFire() {
            return e.isFire();
        }

        public void setFire(boolean fire) {
            e.setFire(fire);
        }

        static {
            DeprecatedEventDispatch.register("ranged");
        }
    }

    public static class ResolveAmmo extends GunEvent<org.confluence.mod.api.event.ranged.GunEvent.ResolveAmmo> {
        public ResolveAmmo(org.confluence.mod.api.event.ranged.GunEvent.ResolveAmmo e) {
            super(e);
        }

        public ItemStack getWeapon() {
            return e.getWeapon();
        }

        public ItemStack getAmmo() {
            return e.getAmmo();
        }

        public void setAmmo(ItemStack ammo) {
            e.setAmmo(ammo);
        }

        static {
            DeprecatedEventDispatch.register("ranged");
        }
    }

    public static class ShotFired extends GunEvent<org.confluence.mod.api.event.ranged.GunEvent.ShotFired> {
        public ShotFired(org.confluence.mod.api.event.ranged.GunEvent.ShotFired e) {
            super(e);
        }

        public ItemStack getWeapon() {
            return e.getWeapon();
        }

        public ItemStack getAmmoSample() {
            return e.getAmmoSample();
        }

        public int getProjectileCount() {
            return e.getProjectileCount();
        }

        static {
            DeprecatedEventDispatch.register("ranged");
        }
    }

    public static class AmmoSelection extends GunEvent<org.confluence.mod.api.event.ranged.GunEvent.AmmoSelection> {
        public AmmoSelection(org.confluence.mod.api.event.ranged.GunEvent.AmmoSelection e) {
            super(e);
        }

        public ItemStack getAmmo() {
            return e.getAmmo();
        }

        public boolean isSelected() {
            return e.isSelected();
        }

        public void setSelected(boolean selected) {
            e.setSelected(selected);
        }

        static {
            DeprecatedEventDispatch.register("ranged");
        }
    }

    public static class InventoryExtra extends GunEvent<org.confluence.mod.api.event.ranged.GunEvent.InventoryExtra> {
        public InventoryExtra(org.confluence.mod.api.event.ranged.GunEvent.InventoryExtra e) {
            super(e);
        }

        public List<ItemStack> getAmmoList() {
            return e.getAmmoList();
        }

        public void addBulletFirst(ItemStack bullet) {
            e.addBulletFirst(bullet);
        }

        public void addBulletLast(ItemStack bullet) {
            e.addBulletLast(bullet);
        }

        public void addAmmoFirst(List<ItemStack> ammo) {
            e.addAmmoFirst(ammo);
        }

        public void addAmmoLast(List<ItemStack> ammo) {
            e.addAmmoLast(ammo);
        }

        static {
            DeprecatedEventDispatch.register("ranged");
        }
    }

    public static class AmmoData extends GunEvent<org.confluence.mod.api.event.ranged.GunEvent.AmmoData> {
        public AmmoData(org.confluence.mod.api.event.ranged.GunEvent.AmmoData e) {
            super(e);
        }

        public ItemStack getGunStack() {
            return e.getGunStack();
        }

        public float getDamage() {
            return e.getDamage();
        }

        public float getCritical() {
            return e.getCritical();
        }

        public float getKnockback() {
            return e.getKnockback();
        }

        public float getVelocity() {
            return e.getVelocity();
        }

        public int getPenetrate() {
            return e.getPenetrate();
        }

        public void setDamage(float damage) {
            e.setDamage(damage);
        }

        public void setCritical(float critical) {
            e.setCritical(critical);
        }

        public void setKnockback(float knockback) {
            e.setKnockback(knockback);
        }

        public void setVelocity(float velocity) {
            e.setVelocity(velocity);
        }

        public void setPenetrate(int penetrate) {
            e.setPenetrate(penetrate);
        }

        public float getInaccuracy() {
            return e.getInaccuracy();
        }

        public void setInaccuracy(float inaccuracy) {
            e.setInaccuracy(inaccuracy);
        }

        static {
            DeprecatedEventDispatch.register("ranged");
        }
    }

    public static class ProjectileCreation extends GunEvent<org.confluence.mod.api.event.ranged.GunEvent.ProjectileCreation> {
        public ProjectileCreation(org.confluence.mod.api.event.ranged.GunEvent.ProjectileCreation e) {
            super(e);
        }

        public ShotContext getContext() {
            return e.getContext();
        }

        public List<Projectile> getProjectiles() {
            return e.getProjectiles();
        }

        public void setProjectiles(Collection<? extends Projectile> projectiles) {
            e.setProjectiles(projectiles);
        }

        static {
            DeprecatedEventDispatch.register("ranged");
        }
    }

    public static class ShrinkBullet extends GunEvent<org.confluence.mod.api.event.ranged.GunEvent.ShrinkBullet> implements ICancellableEvent {
        public ShrinkBullet(org.confluence.mod.api.event.ranged.GunEvent.ShrinkBullet e) {
            super(e);
        }

        public void setShrink(int shrink) {
            e.setShrink(shrink);
        }

        public int getShrink() {
            return e.getShrink();
        }

        public boolean isInfinity() {
            return e.isInfinity();
        }

        public void setInfinity(boolean infinity) {
            e.setInfinity(infinity);
        }

        public ItemStack getBulletStack() {
            return e.getBulletStack();
        }

        public void setBulletStack(ItemStack bullet) {
            e.setBulletStack(bullet);
        }

        public ItemStack getGunStack() {
            return e.getGunStack();
        }

        static {
            DeprecatedEventDispatch.register("ranged");
        }
    }
}
