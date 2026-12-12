package org.confluence.mod.common.attachment;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.util.supplier.FloatSupplier;
import org.confluence.mod.Confluence;
import org.confluence.mod.api.event.mana.ManaChangeEvent;
import org.confluence.mod.api.event.mana.ManaStarCountChangedEvent;
import org.confluence.mod.common.init.ModAttachmentTypes;
import org.confluence.mod.common.init.item.AccessoryItems;
import org.confluence.mod.util.EnchantmentUtils;
import org.confluence.mod.util.PlayerUtils;
import org.confluence.terra_curio.util.TCUtils;
import org.jetbrains.annotations.ApiStatus;
import org.mesdag.portlib.attachment.IPortAttachmentHolder;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.wrapper.IPortNBTSerializable;
import org.mesdag.portlib.wrapper.world.entity.ai.attributes.PortAttributeModifier;

import java.util.UUID;

public class ManaStorage implements IPortNBTSerializable<CompoundTag> {
    private final LivingEntity owner;
    private final UUID crystalModifierId = PortAttributeModifier.rl2uuid(Confluence.asResource("mana_crystal"));
    private int stars;
    private float currentMana;
    private transient int regenerateDelay;

    private boolean arcaneCrystalUsed;

    public ManaStorage(IPortAttachmentHolder owner) {
        this.stars = 1;
        this.currentMana = 20;
        this.regenerateDelay = 0;

        this.arcaneCrystalUsed = false;
        this.owner = (LivingEntity) owner;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag nbt = new CompoundTag();
        nbt.putInt("stars", stars);
        nbt.putFloat("currentMana", currentMana);
        nbt.putBoolean("arcaneCrystalUsed", arcaneCrystalUsed);
        return nbt;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag nbt) {
        this.stars = nbt.contains("stars") ? nbt.getInt("stars") : 1;
        this.currentMana = nbt.getFloat("currentMana");
        this.arcaneCrystalUsed = nbt.getBoolean("arcaneCrystalUsed");
    }

    public boolean receiveMana(FloatSupplier sup) {
        if (!canReceive()) return false;
        var event = PortEventHandler.postEventWithReturn(new ManaChangeEvent(owner, ManaChangeEvent.Action.RESTORE, sup.getAsFloat()));
        if (event.isCanceled()) return false;
        this.currentMana = Mth.clamp(event.getAmount() + currentMana, 0.0F, getMaxMana());
        return true;
    }

    public boolean extractMana(FloatSupplier sup, ServerPlayer serverPlayer) {
        return extractMana(sup, serverPlayer, ItemStack.EMPTY);
    }

    /// @param sup          计入饰品减免前的魔力消耗。
    /// @param serverPlayer 提供饰品减免和自动补蓝的玩家。
    /// @param sourceStack  触发消耗的物品，没有来源时传入 [ItemStack#EMPTY]。
    /// @return 本次消耗是否成功。
    public boolean extractMana(FloatSupplier sup, ServerPlayer serverPlayer, ItemStack sourceStack) {
        if (!canExtract()) return false;
        float extract = sup.getAsFloat() * (1.0F - TCUtils.getValue(serverPlayer, AccessoryItems.MANA$USE$REDUCE));
        var event = PortEventHandler.postEventWithReturn(new ManaChangeEvent(owner, ManaChangeEvent.Action.CONSUME, extract, sourceStack));
        if (event.isCanceled()) return false;
        extract = event.getAmount();
        if (PlayerUtils.applyAutoGetMana(serverPlayer, currentMana, extract)) return false;
        this.currentMana = Mth.clamp(currentMana - extract, 0.0F, getMaxMana());
        if (extract > 0.0F) setRegenerateDelay();
        EnchantmentUtils.repairPlayerItems(serverPlayer, extract);
        return true;
    }

    public boolean forceExtractMana(FloatSupplier sup) {
        if (!canExtract()) return false;
        var event = PortEventHandler.postEventWithReturn(new ManaChangeEvent(owner, ManaChangeEvent.Action.DIRECT_CONSUME, sup.getAsFloat()));
        if (event.isCanceled()) return false;
        float extract = event.getAmount();
        if (currentMana < extract) return false;
        this.currentMana = Mth.clamp(currentMana - extract, 0.0F, getMaxMana());
        if (extract > 0.0F) setRegenerateDelay();
        return true;
    }

    /// 读取当前魔力；数值在两种资源模式之间保留，是否显示由 UI 判断。
    public float getCurrentMana() {
        return currentMana;
    }

    /// 服务端按属性上限收敛；客户端保留同步值，避免属性包晚到时丢失魔力。
    public void setCurrentMana(float currentMana) {
        this.currentMana = owner.level().isClientSide ? currentMana : Mth.clamp(currentMana, 0.0F, getMaxMana());
    }

    public int getRegenerateDelay() {
        return regenerateDelay;
    }

    public void setRegenerateDelay(int regenerateDelay) {
        this.regenerateDelay = regenerateDelay;
    }

    public void setRegenerateDelay() {
        this.regenerateDelay = Mth.ceil(0.7F * ((1 - currentMana / getMaxMana()) * 240 + 45));
    }

    public float getMaxMana() {
        return (float) owner.getAttributeValue(ConfluenceMagicLib.MAX_MANA.get());
    }

    public boolean clampCurrentMana() {
        float maxMana = getMaxMana();
        if (currentMana > maxMana) {
            this.currentMana = maxMana;
            return true;
        }
        return false;
    }

    public boolean canExtract() {
        return !isSoulMode() && currentMana > 0;
    }

    public boolean canReceive() {
        return !isSoulMode() && currentMana < getMaxMana();
    }

    public boolean addStar() {
        if (!isStarMaximum()) {
            this.stars++;
            restoreCrystalModifier();
            notifyStarChange(stars - 1);
            return true;
        }
        return false;
    }

    public boolean decreaseStar() {
        if (stars <= 1) {
            return false;
        }
        this.stars--;
        restoreCrystalModifier();
        setCurrentMana(currentMana - 20.0F);
        notifyStarChange(stars + 1);
        return true;
    }

    @ApiStatus.Internal
    public void clearStars() {
        int previous = stars;
        this.stars = 1;
        restoreCrystalModifier();
        clampCurrentMana();
        notifyStarChange(previous);
    }

    public boolean isStarMaximum() {
        return stars >= 10;
    }

    public void restoreCrystalModifier() {
        AttributeInstance attribute = owner.getAttribute(ConfluenceMagicLib.MAX_MANA.get());
        AttributeModifier previous = attribute.getModifier(crystalModifierId);
        int amount = (stars - 1) * 20;
        if (amount == 0) {
            if (previous != null) {
                attribute.removeModifier(crystalModifierId);
            }
        } else if (previous == null || previous.getAmount() != amount) {
            if (previous != null) {
                attribute.removeModifier(crystalModifierId);
            }
            attribute.addPermanentModifier(new AttributeModifier(crystalModifierId, "mana_crystal", amount, AttributeModifier.Operation.ADDITION));
        }
    }

    public boolean setArcaneCrystalUsed() {
        if (arcaneCrystalUsed) return false;
        this.arcaneCrystalUsed = true;
        return true;
    }

    public boolean isArcaneCrystalUsed() {
        return arcaneCrystalUsed;
    }

    public static ManaStorage of(LivingEntity living) {
        return living.getData(ModAttachmentTypes.MANA_STORAGE);
    }

    /// 只读取已存在的灵魂附件，避免构造和读档阶段相互创建。
    /// 读档时灵魂附件可能还没创建。
    private boolean isSoulMode() {
        return owner.hasData(ModAttachmentTypes.SOUL_STORAGE) && SoulStorage.of(owner).isSoulMode();
    }

    private void notifyStarChange(int previous) {
        if (previous != stars && !owner.level().isClientSide) {
            PortEventHandler.postEvent(new ManaStarCountChangedEvent(owner, previous, stars));
        }
    }
}
