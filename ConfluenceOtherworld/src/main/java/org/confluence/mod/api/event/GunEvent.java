package org.confluence.mod.api.event;

import PortLib.extensions.java.util.List.PortListExtension;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;
import org.confluence.mod.common.item.gun.BaseGun;
import org.confluence.mod.common.item.gun.ShotContext;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 枪械事件通过 Forge 游戏事件总线发布。
 */
public class GunEvent extends Event {
    private final Player player;
    private final BaseGun gun;

    public GunEvent(Player player, BaseGun gun) {
        this.player = player;
        this.gun = gun;
    }

    public BaseGun getGun() {
        return gun;
    }

    public Player getPlayer() {
        return player;
    }

    /** 尝试开火时触发。取消会中止本次尝试，冷却时间以游戏刻为单位。 */
    @Cancelable
    public static class Use extends GunEvent {
        private int cooldowns;

        public Use(Player player, BaseGun gun, int cooldowns) {
            super(player, gun);
            this.cooldowns = cooldowns;
        }

        public int getCooldowns() {
            return cooldowns;
        }

        /** 设置使用后的冷却刻数。 */
        public void setCooldowns(int cooldowns) {
            this.cooldowns = cooldowns;
        }
    }

    /** 客户端收到开火反馈时触发。服务端处理成功开火请监听 {@link ShotFired}。 */
    public static class ShotConfirmed extends Event {
        private final Player player;

        public ShotConfirmed(Player player) {
            this.player = player;
        }

        public Player getPlayer() {
            return player;
        }
    }

    /** 检查能否开火时触发。一次实际射击前可能查询多次，成功开火见 {@link ShotFired}。 */
    public static class Fire extends GunEvent {
        private ItemStack bullet;
        private boolean fire;

        public Fire(Player player, BaseGun gun, ItemStack bullet, boolean fire) {
            super(player, gun);
            this.bullet = bullet;
            this.fire = fire;
        }

        public ItemStack getAmmo() {
            return bullet;
        }

        /** 替换本次检查使用的弹药。是否允许开火由 {@link #setFire} 单独控制。 */
        public void setAmmo(ItemStack bullet) {
            this.bullet = bullet;
        }

        public boolean isFire() {
            return fire;
        }

        /** 指定本次检查是否允许开火。 */
        public void setFire(boolean fire) {
            this.fire = fire;
        }
    }

    /**
     * 枪械完成弹药查找后触发。客户端检查能否开火时也会查询，监听器应在两端给出一致的结果。
     */
    public static final class ResolveAmmo extends GunEvent {
        private final ItemStack weapon;
        private ItemStack ammo;

        public ResolveAmmo(Player player, BaseGun gun, ItemStack weapon, ItemStack ammo) {
            super(player, gun);
            this.weapon = weapon;
            this.ammo = ammo;
        }

        public ItemStack getWeapon() {
            return weapon;
        }

        public ItemStack getAmmo() {
            return ammo;
        }

        /**
         * @param ammo 供枪械使用的堆叠。空堆叠表示无弹药。
         *             开火时默认从传入的堆叠扣除弹药。传入副本时，原堆叠的数量保持不变。
         */
        public void setAmmo(ItemStack ammo) {
            this.ammo = ammo;
        }
    }

    /**
     * 服务端生成投射物并处理弹药消耗后触发。每次开火只发布一次，投射物数量见 {@link #getProjectileCount()}。
     */
    public static final class ShotFired extends GunEvent {
        private final ItemStack weapon;
        private final ItemStack ammoSample;
        private final int projectileCount;

        public ShotFired(Player player, BaseGun gun, ItemStack weapon, ItemStack ammoSample, int projectileCount) {
            super(player, gun);
            this.weapon = weapon;
            this.ammoSample = ammoSample;
            this.projectileCount = projectileCount;
        }

        public ItemStack getWeapon() {
            return weapon;
        }

        /**
         * @return 扣除弹药前复制的单份样本。发射无需弹药时返回空堆叠
         */
        public ItemStack getAmmoSample() {
            return ammoSample.copy();
        }

        public int getProjectileCount() {
            return projectileCount;
        }
    }

    /** 检查单个候选物品与当前枪械的兼容性。 */
    public static class AmmoSelection extends GunEvent {
        private final ItemStack ammo;
        private boolean selected;

        public AmmoSelection(Player player, BaseGun gun, ItemStack ammo, boolean selected) {
            super(player, gun);
            this.ammo = ammo;
            this.selected = selected;
        }

        public ItemStack getAmmo() {
            return ammo;
        }

        public boolean isSelected() {
            return selected;
        }

        /** 指定当前候选物品能否作为弹药。 */
        public void setSelected(boolean selected) {
            this.selected = selected;
        }
    }

    /** 扫描弹药前触发，按列表顺序查找第一份兼容的弹药。 */
    public static class InventoryExtra extends GunEvent {
        private final List<ItemStack> ammoList;

        public InventoryExtra(Player player, BaseGun gun, List<ItemStack> ammoList) {
            super(player, gun);
            this.ammoList = ammoList;
        }

        public List<ItemStack> getAmmoList() {
            return ammoList;
        }

        /** 将一份弹药放到查找顺序的首位。 */
        public void addBulletFirst(ItemStack bullet) {
            PortListExtension.addFirst(ammoList, bullet);
        }

        /** 在已有候选之后检查这份弹药。 */
        public void addBulletLast(ItemStack bullet) {
            PortListExtension.addLast(ammoList, bullet);
        }

        /** 按列表顺序优先检查这批弹药。 */
        public void addAmmoFirst(List<ItemStack> ammo) {
            this.ammoList.addAll(0, ammo);
        }

        /** 按列表顺序将这批弹药追加到候选末尾。 */
        public void addAmmoLast(List<ItemStack> ammo) {
            this.ammoList.addAll(ammo);
        }
    }

    /** 服务端合并枪械与弹药属性后、判定暴击前触发。 */
    public static class AmmoData extends GunEvent {
        private float damage;
        private float critical;
        private float knockback;
        private float velocity;
        private int penetrate;
        private float inaccuracy;
        private final ItemStack gunStack;

        public AmmoData(Player player, BaseGun gun, ItemStack gunStack, float damage, float critical, float knockback, float velocity, int penetrate, float inaccuracy) {
            super(player, gun);
            this.gunStack = gunStack;
            this.critical = critical;
            this.damage = damage;
            this.knockback = knockback;
            this.velocity = velocity;
            this.penetrate = penetrate;
            this.inaccuracy = inaccuracy;
        }

        public ItemStack getGunStack() {
            return gunStack;
        }

        public float getDamage() {
            return damage;
        }

        public float getCritical() {
            return critical;
        }

        public float getKnockback() {
            return knockback;
        }

        public float getVelocity() {
            return velocity;
        }

        public int getPenetrate() {
            return penetrate;
        }

        /** 设置暴击结算前的伤害。 */
        public void setDamage(float damage) {
            this.damage = damage;
        }

        /** 设置本次暴击判定使用的暴击率。 */
        public void setCritical(float critical) {
            this.critical = critical;
        }

        /** 设置本次发射的击退强度。 */
        public void setKnockback(float knockback) {
            this.knockback = knockback;
        }

        /** 设置本次发射的初速度。 */
        public void setVelocity(float velocity) {
            this.velocity = velocity;
        }

        /** 设置射弹初始穿透次数。 */
        public void setPenetrate(int penetrate) {
            this.penetrate = penetrate;
        }

        public float getInaccuracy() {
            return inaccuracy;
        }

        /** 设置射弹的散布参数。 */
        public void setInaccuracy(float inaccuracy) {
            this.inaccuracy = inaccuracy;
        }
    }

    /** 枪械在服务端选好默认投射物后触发。修改列表会改变随后应用发射参数并生成的投射物。 */
    public static class ProjectileCreation extends GunEvent {
        private final ShotContext context;
        private final List<Projectile> projectiles;

        public ProjectileCreation(BaseGun gun, ShotContext context, Collection<? extends Projectile> projectiles) {
            super(context.shooter(), gun);
            this.context = context;
            this.projectiles = new ArrayList<>(projectiles);
        }

        public ShotContext getContext() {
            return context;
        }

        public List<Projectile> getProjectiles() {
            return projectiles;
        }

        /** 替换本次待生成的射弹列表。 */
        public void setProjectiles(Collection<? extends Projectile> projectiles) {
            this.projectiles.clear();
            this.projectiles.addAll(projectiles);
        }
    }

    /** 射弹生成后扣除弹药前触发。取消只免除弹药消耗。 */
    @Cancelable
    public static class ShrinkBullet extends GunEvent {
        private int shrink = 1;
        private boolean infinity;
        private ItemStack bullet;
        private final ItemStack gun;

        public ShrinkBullet(Player player, BaseGun baseGun, ItemStack gun, ItemStack bullet, boolean infinity) {
            super(player, baseGun);
            this.gun = gun;
            this.infinity = infinity;
            this.bullet = bullet;
        }

        /** 设置本次从弹药堆叠中扣除的数量。 */
        public void setShrink(int shrink) {
            this.shrink = shrink;
        }

        public int getShrink() {
            return shrink;
        }

        public boolean isInfinity() {
            return infinity;
        }

        /** 指定本次发射是否免除弹药消耗。 */
        public void setInfinity(boolean infinity) {
            this.infinity = infinity;
        }

        public ItemStack getBulletStack() {
            return bullet;
        }

        /** 指定实际扣减的弹药堆叠。 */
        public void setBulletStack(ItemStack bullet) {
            this.bullet = bullet;
        }

        public ItemStack getGunStack() {
            return gun;
        }
    }
}
