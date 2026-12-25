package org.confluence.mod.common.event.game.entity;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.ItemStackedOnOtherEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.LibAttributes;
import org.confluence.mod.Confluence;
import org.confluence.mod.api.event.ranged.GunEvent;
import org.confluence.mod.api.event.world.RegisterEvilMaterialReplacesEvent;
import org.confluence.mod.api.event.world.ShimmerItemTransmutationEvent;
import org.confluence.mod.common.attachment.ExtraInventory;
import org.confluence.mod.common.component.prefix.PrefixComponent;
import org.confluence.mod.common.component.prefix.PrefixType;
import org.confluence.mod.common.enchantment.SummonerPactEnchantment;
import org.confluence.mod.common.entity.TreasureBagItemEntity;
import org.confluence.mod.common.entity.npc.TownSlimeNPC;
import org.confluence.mod.common.gameevent.SlimeRainGameEvent;
import org.confluence.mod.common.init.ModEnchantments;
import org.confluence.mod.common.init.ModSoundEvents;
import org.confluence.mod.common.init.ModTags;
import org.confluence.mod.common.init.entity.NpcEntities;
import org.confluence.mod.common.init.item.AccessoryItems;
import org.confluence.mod.common.init.item.ConsumableItems;
import org.confluence.mod.common.init.item.GunItems;
import org.confluence.mod.common.init.item.MaterialItems;
import org.confluence.mod.common.item.accessory.GuideVooDooDollItem;
import org.confluence.mod.common.item.axe.LucyTheAxe;
import org.confluence.mod.common.item.gun.ManaGunItem;
import org.confluence.mod.mixed.IMinecraftServer;
import org.confluence.mod.mixed.IWorldOptions;
import org.confluence.mod.util.ModUtils;
import org.confluence.mod.util.PlayerUtils;
import org.confluence.mod.util.PrefixUtils;
import org.mesdag.portlib.event.PortEventBusSubscriber;
import org.mesdag.portlib.event.PortSubscribeEvent;
import org.mesdag.portlib.event.other.PortItemAttributeModifierEvent;
import org.mesdag.portlib.wrapper.world.entity.PortEquipmentSlotGroup;
import org.mesdag.portlib.wrapper.world.entity.ai.attributes.PortAttributeModifier;

import java.util.Collection;
import java.util.Map;

@PortEventBusSubscriber
public final class ItemEvents {
    @PortSubscribeEvent(receiveCanceled = true)
    private static void itemStackedOnOther(ItemStackedOnOtherEvent event) {
        ItemStack carried = event.getCarriedItem();
        ItemStack stackedOn = event.getStackedOnItem();
        Player player = event.getPlayer();
        if (event.getClickAction() == ClickAction.SECONDARY && ModUtils.useKey(carried, stackedOn, player)) {
            event.setCanceled(true);
        }
    }

    @PortSubscribeEvent
    private static void attributeModifier(PortItemAttributeModifierEvent event) {
        ItemStack itemStack = event.getItemStack();
        int summonerPactLevel = EnchantmentHelper.getTagEnchantmentLevel(ModEnchantments.SUMMONER_PACT.get(), itemStack);
        if (summonerPactLevel > 0) {
            event.addModifier(ConfluenceMagicLib.MINION_CAPACITY,
                    new PortAttributeModifier(SummonerPactEnchantment.MODIFIER_ID, 1.0 + 0.5 * (summonerPactLevel - 1), PortAttributeModifier.Operation.ADD_VALUE),
                    PortEquipmentSlotGroup.HEAD);
        }
        int beastLordLevel = EnchantmentHelper.getTagEnchantmentLevel(ModEnchantments.BEAST_LORD.get(), itemStack);
        if (beastLordLevel > 0) {
            event.addModifier(LibAttributes.getSummonDamage(),
                    new PortAttributeModifier(Confluence.asResource("enchantment.beast_lord"), 0.04 + 0.02 * (beastLordLevel - 1), PortAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                    PortEquipmentSlotGroup.CHEST);
        }
        int artifactCooldownLevel = EnchantmentHelper.getTagEnchantmentLevel(ModEnchantments.ARTIFACT_COOLDOWN.get(), itemStack);
        if (artifactCooldownLevel > 0) {
            event.addModifier(LibAttributes.getArtifactCooldownReduction(),
                    new PortAttributeModifier(Confluence.asResource("enchantment.artifact_cooldown"), 0.09 * artifactCooldownLevel, PortAttributeModifier.Operation.ADD_VALUE),
                    PortEquipmentSlotGroup.ARMOR);
        }
        PrefixComponent prefix = PrefixUtils.getPrefix(itemStack);
        if (prefix == null || prefix.type() == PrefixType.UNKNOWN
                || prefix.type() == PrefixType.ACCESSORY // 通过curios的事件添加
                || prefix.modifiers().isEmpty()) return;
        /// 召唤武器不给玩家加成，词缀的加成由召唤物自己持有，避免主手词缀与召唤物词缀重复生效
        if (itemStack.is(ModTags.Items.SUMMONER_WEAPON) && !itemStack.is(ModTags.Items.WHIP)) {
            return;
        }
        for (Map.Entry<Attribute, Collection<AttributeModifier>> entry : prefix.modifiers().get().asMap().entrySet()) {
            Attribute attribute = entry.getKey();
            for (AttributeModifier modifier : entry.getValue()) {
                event.addModifier(attribute, modifier, PortEquipmentSlotGroup.MAINHAND);
            }
        }
    }

    @PortSubscribeEvent
    private static void toss(ItemTossEvent event) {
        ItemEntity itemEntity = event.getEntity();
        ItemStack itemStack = itemEntity.getItem();
        if (itemStack.is(ModTags.Items.TREASURE_BAG)) {
            TreasureBagItemEntity.convert(itemEntity);
            event.setCanceled(true);
        } else if (itemStack.is(AccessoryItems.GUIDE_VOODOO_DOLL.get())) {
            GuideVooDooDollItem.setForward(event.getPlayer(), itemStack);
        } else if (itemStack.is(ModTags.Items.COINS)) {
            itemEntity.playSound(ModSoundEvents.COINS_SMALL.get());
        }
        ModUtils.makeItemAntigravity(itemEntity);
        if (event.getPlayer() instanceof ServerPlayer player) {
            LucyTheAxe.onToss(player, itemStack);
        }
    }

    @PortSubscribeEvent
    private static void gun$Fire(GunEvent.Fire event) {
        if (event.getGun() instanceof ManaGunItem) {
            event.setAmmo(ItemStack.EMPTY);
            event.setFire(true);
        }
    }

    @PortSubscribeEvent
    private static void gun$Use(GunEvent.Use event) {
        event.setCooldowns(PrefixUtils.calculateUseTime(event.getPlayer(), event.getCooldowns()));
        if (event.getGun() instanceof ManaGunItem manaGun && event.getPlayer() instanceof ServerPlayer player && !manaGun.consumeMana(player, player.getMainHandItem())) {
            event.setCanceled(true);
        }
    }

    @PortSubscribeEvent
    private static void gun$ShrinkBullet(GunEvent.ShrinkBullet event) {
        if (event.getGun() instanceof ManaGunItem) {
            event.setCanceled(true);
        } else if (!event.isInfinity() && PlayerUtils.shouldSkipConsumeAmmo(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @PortSubscribeEvent
    private static void gun$AmmoData(GunEvent.AmmoData event) {
        Player player = event.getPlayer();
        if (event.getGun() instanceof ManaGunItem manaGun) {
            event.setDamage(manaGun.getDamage());
            event.setInaccuracy(manaGun.getInaccuracy());
            event.setVelocity(manaGun.getVelocity());
            event.setPenetrate(manaGun.getPenetrate());
            event.setKnockback(manaGun.getKnockback());
            event.setCritical(manaGun.getCritical());
        }
        event.setVelocity(event.getVelocity() * (float) player.getAttributeValue(LibAttributes.getRangedVelocity()));
        event.setKnockback(event.getKnockback() * (float) player.getAttributeValue(Attributes.ATTACK_KNOCKBACK));
    }

    @PortSubscribeEvent
    private static void gun$AmmoSelection(GunEvent.AmmoSelection event) {
        if (GunItems.STAR_CANNON.get() == event.getGun()) {
            event.setSelected(event.getAmmo().is(MaterialItems.FALLING_STAR.get()));
        }
    }

    @PortSubscribeEvent
    private static void gun$InventoryExtra(GunEvent.InventoryExtra event) {
        event.addAmmoFirst(ExtraInventory.of(event.getPlayer()).getAllAmmo());
    }

    @PortSubscribeEvent
    private static void shimmerItemTransmutation$Pre(ShimmerItemTransmutationEvent.Pre event) {
        ItemEntity source = event.getSource();
        if (source.getItem().is(ConsumableItems.SPARKLE_SLIME_BALLOON.get()) && source.level() instanceof ServerLevel level) {
            if (TownSlimeNPC.unlock(level, NpcEntities.DIVA_SLIME.get(), source.position()) != null) {
                event.setShrink(1);
                level.playSound(null, source.blockPosition(), ModSoundEvents.SHIMMER_EVOLUTION.get(), SoundSource.AMBIENT, 0.5F, 1.0F);
            }
            event.setCanceled(true);
            return;
        }
        if (source.getItem().is(ConsumableItems.SLIME_CROWN.get()) && SlimeRainGameEvent.INSTANCE.forceStart()) {
            source.level().playSound(null, source.getX(), source.getY(), source.getZ(), ModSoundEvents.SHIMMER_EVOLUTION.get(), SoundSource.AMBIENT, 0.5F, 1.0F);
            source.discard();
            event.setCanceled(true);
        }
    }

    @PortSubscribeEvent
    private static void shimmerItemTransmutation$Post(ShimmerItemTransmutationEvent.Post event) {
        if (event.getTargets() == null) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;

        boolean corrupt = IMinecraftServer.of(server).matchesSecretFlag(IWorldOptions.THE_CORRUPTION);
        boolean crimson = IMinecraftServer.of(server).matchesSecretFlag(IWorldOptions.THE_CRIMSON);
        if (corrupt == crimson) return;

        event.setTargets(RegisterEvilMaterialReplacesEvent.replaceTargets(event.getTargets(), corrupt, crimson));
    }
}
