package org.confluence.mod.common.item.mana;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.confluence.lib.common.LibAttributes;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.lib.common.item.CustomRarityItem;
import org.confluence.mod.Confluence;
import org.confluence.mod.api.item.IWeaponTooltip;
import org.confluence.mod.common.entity.projectile.DamageSettableProjectile;
import org.confluence.mod.common.entity.projectile.mana.BaseManaStaffProjectileEntity;
import org.confluence.mod.common.init.ModSoundEvents;
import org.confluence.mod.util.PlayerUtils;
import org.confluence.mod.util.PrefixUtils;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

public class ManaStaffItem<E extends DamageSettableProjectile> extends CustomRarityItem implements IWeaponTooltip {
    public static final ResourceLocation ID = Confluence.asResource("mana_staff");
    protected final ProjectileFactory<E> factory;
    protected final float damage;
    protected final int manaCost;
    protected final float velocity;
    protected final int cooldown;
    private @Nullable List<Component> tooltips;

    public ManaStaffItem(Properties properties, ModRarity rarity, ProjectileFactory<E> factory, float damage, int manaCost, float rawVelocity, int cooldown) {
        super(properties, rarity);
        this.damage = damage;
        this.factory = factory;
        this.manaCost = manaCost;
        this.velocity = rawVelocity / 8.0F;
        this.cooldown = cooldown;
    }

    public ManaStaffItem(ModRarity rarity, ProjectileFactory<E> factory, float damage, int manaCost, float rawVelocity, int cooldown, Consumer<ItemAttributeModifiers.Builder> consumer) {
        this(new Properties().stacksTo(1), rarity, factory, damage, manaCost, rawVelocity, cooldown);
        addAttributeModifiers(consumer);
    }

    /// @param rawVelocity 换算前的射弹速度
    public ManaStaffItem(ModRarity rarity, ProjectileFactory<E> factory, float damage, int manaCost, float rawVelocity, int cooldown, double critChance) {
        this(new Properties().stacksTo(1), rarity, factory, damage, manaCost, rawVelocity, cooldown);
        if (critChance == 0.0) return;
        addAttributeModifiers(builder -> builder.add(LibAttributes.getCriticalChance(), new AttributeModifier(ID, critChance, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND));
    }

    public ManaStaffItem<E> withTooltip(Component... tooltips) {
        this.tooltips = Arrays.asList(tooltips);
        return this;
    }

    @Override
    public int getEnchantmentValue(ItemStack stack) {
        return 20;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BLOCK;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        if (player instanceof ServerPlayer serverPlayer && couldShoot(serverPlayer, stack)) {
            serverPlayer.awardStat(Stats.ITEM_USED.get(this));
            E projectile = factory.create(serverPlayer);
            if (projectile instanceof BaseManaStaffProjectileEntity gemProjectile && gemProjectile.isGemProjectile()) {
                int useCooldown = cooldown > 0 ? PrefixUtils.calculateUseTime(serverPlayer, cooldown) : 0;
                GemStaffCastHandler.castGemStaff(
                        serverPlayer,
                        gemProjectile,
                        damage,
                        velocity * 8.0F,
                        cooldown,
                        useCooldown,
                        () -> (BaseManaStaffProjectileEntity) factory.create(serverPlayer),
                        () -> serverPlayer.level().playSound(null, serverPlayer.getX(), serverPlayer.getEyeY(), serverPlayer.getZ(), getShootSound(), SoundSource.PLAYERS, 1.0F, 1.0F)
                );
                afterShoot(serverPlayer, stack, projectile);
            } else {
                beforeShoot(serverPlayer, stack, projectile);
                level.addFreshEntity(projectile);
                afterShoot(serverPlayer, stack, projectile);
                rayTrace(serverPlayer, stack, projectile);
            }
        }
        return InteractionResultHolder.success(stack);
    }

    protected boolean couldShoot(ServerPlayer player, ItemStack stack) {
        return PlayerUtils.extractMana(player, stack, () -> PrefixUtils.calculateManaCost(stack, manaCost));
    }

    protected void beforeShoot(ServerPlayer player, ItemStack stack, E projectile) {
        projectile.setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
        projectile.setDamage(damage);
        projectile.setDefaultVelocity(velocity);
        projectile.setOwner(player);
        projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, velocity, 0.0F);
    }

    protected void afterShoot(ServerPlayer player, ItemStack stack, E projectile) {
        if (cooldown > 0) {
            player.getCooldowns().addCooldown(this, PrefixUtils.calculateUseTime(player, cooldown));
        }
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), getShootSound(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    protected SoundEvent getShootSound() {
        return ModSoundEvents.REGULAR_STAFF_SHOOT.get();
    }

    /// 1tick内弹速过快的射弹会穿过近距离实体，所以需要一段射线检测
    protected void rayTrace(ServerPlayer player, ItemStack stack, E projectile) {
        Vec3 viewVector = player.getViewVector(1.0F);
        Vec3 startVec = new Vec3(player.getX(), player.getEyeY() - 0.1, player.getZ());
        Vec3 endVec = startVec.add(viewVector.scale(velocity));

        for (Entity victim : player.level().getEntities(player, new AABB(startVec, endVec), projectile::canHitEntity)) {
            if (victim.getBoundingBox().inflate(0.3).clip(startVec, endVec).isEmpty()) continue;
            player.setLastHurtMob(victim);
            if (victim instanceof PartEntity<?> partEntity) {
                victim = partEntity.getParent();
            }
            victim.hurt(projectile.getDamageSource(), projectile.getCalculatedDamage());
        }
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return stack.getMaxStackSize() == 1;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable("tooltip.confluence.mana_cost", manaCost).withStyle(ChatFormatting.GRAY));
        tooltipComponents.add(Component.translatable("tooltip.confluence.velocity", velocity).withStyle(ChatFormatting.GRAY));
        if (tooltips != null) {
            tooltipComponents.addAll(tooltips);
        }
    }

    @FunctionalInterface
    public interface ProjectileFactory<E extends Projectile> {
        E create(ServerPlayer player);
    }

    @Override
    public Holder<Attribute> getTooltipDamageAttribute() {
        return LibAttributes.getMagicDamage();
    }

    @Override
    public double getTooltipDamage(ItemStack stack, double attributeValue) {
        return damage * attributeValue;
    }

    @Override
    public double getTooltipAttackSpeed(ItemStack stack, double attributeValue) {
        return IWeaponTooltip.speedFromCooldown(cooldown, attributeValue);
    }

    @Override
    public double getTooltipAttackSpeed(ItemStack stack, double attributeValue, @Nullable Player player) {
        return IWeaponTooltip.speedFromCooldown(cooldown, attributeValue, player);
    }
}
