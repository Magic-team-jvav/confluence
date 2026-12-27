package org.confluence.mod.common.item.hook;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.attachment.ExtraInventory;
import org.confluence.mod.common.entity.hook.AbstractHookEntity;
import org.confluence.mod.common.init.item.HookItems;
import org.jetbrains.annotations.Nullable;

public class BaseHookItem extends Item {
    protected final int amount;
    protected final float range;
    protected final float velocity;
    protected final HookType type;
    protected final HookEntityFactory factory;

    public BaseHookItem(Properties pProperties, ModRarity rarity, int amount, float range, float velocity, HookType type, HookEntityFactory factory) {
        super(pProperties.component(ConfluenceMagicLib.MOD_RARITY, rarity).stacksTo(1));
        this.amount = amount;
        this.range = range;
        this.velocity = velocity;
        this.type = type;
        this.factory = factory;
    }

    public BaseHookItem(ModRarity rarity, int amount, float range, float velocity, HookType type, HookEntityFactory factory) {
        this(new Properties(), rarity, amount, range, velocity, type, factory);
    }

    public int getHookAmount() {
        return amount;
    }

    public float getHookRange() {
        return range;
    }

    public float getHookVelocity() {
        return velocity;
    }

    public AbstractHookEntity getHook(ItemStack itemStack, BaseHookItem item, Player player, Level level) {
        return factory.create(itemStack, item, player, level);
    }

    public HookType getHookType() {
        return type;
    }

    public boolean canHook(ServerLevel level, ExtraInventory extraInventory, ItemStack itemStack) {
        ListTag list = LibUtils.getItemStackNbt(itemStack).getList("hooks", Tag.TAG_COMPOUND);
        if (!list.isEmpty()) list.removeIf(tag -> getHookEntity(tag, level) == null);
        LibUtils.updateItemStackNbt(itemStack, tag -> {
            tag.put("hooks", list);
            extraInventory.setChanged();
        });
        if (this instanceof IHookFastThrow) return list.size() <= getHookAmount();
        return list.isEmpty() || list.stream().allMatch(tag -> {
            AbstractHookEntity hookEntity = getHookEntity(tag, level);
            return hookEntity == null || hookEntity.getHookState() == AbstractHookEntity.HookState.HOOKED;
        });
    }

    public void onUnequip(ServerPlayer serverPlayer, ItemStack newStack, ItemStack stack) {
        if (!ItemStack.isSameItem(newStack, stack) && LibUtils.getItemStackNbtNoCopy(stack).get("hooks") instanceof ListTag list) {
            discardAllHooks(list, serverPlayer.serverLevel());
        }
    }

    public static void discardAllHooks(ListTag list, ServerLevel level) {
        if (!list.isEmpty()) list.removeIf(tag -> {
            AbstractHookEntity hookEntity = getHookEntity(tag, level);
            if (hookEntity != null) hookEntity.discard();
            return true;
        });
    }

    @Nullable
    public static AbstractHookEntity getHookEntity(Tag tag, Level level) {
        return level.getEntity(((CompoundTag) tag).getInt("id")) instanceof AbstractHookEntity hookEntity ? hookEntity : null;
    }

    /// 只解析当前玩家仍持有的钩爪，失效或被复用的实体编号返回 null。
    public static @Nullable AbstractHookEntity getHookEntity(Tag tag, Level level, Player player) {
        if (!(tag instanceof CompoundTag entry) || !entry.contains("id", Tag.TAG_INT)) {
            return null;
        }
        AbstractHookEntity hook = getHookEntity(entry, level);
        return hook != null && hook.getOwner() == player ? hook : null;
    }

    public static boolean hasAnyHooked(Player player) {
        ItemStack hook = ExtraInventory.of(player).getHook(false);
        if (hook.isEmpty()) return false;
        CompoundTag nbt = LibUtils.getItemStackNbtIfPresent(hook);
        if (nbt == null) return false;
        ListTag list = nbt.getList("hooks", Tag.TAG_COMPOUND);
        return !list.isEmpty() && list.stream().anyMatch(tag -> {
            AbstractHookEntity hookEntity = getHookEntity(tag, player.level(), player);
            return hookEntity != null && hookEntity.getHookState() == AbstractHookEntity.HookState.HOOKED;
        });
    }

    /// 每刻按已挂住的钩爪依次计算牵引。没有有效锚点时返回 null，让移动实体自行处理重力。
    public static @Nullable Vec3 pull(Player player, Vec3 motion, float strafe, float forward) {
        ItemStack stack = ExtraInventory.of(player).getHook(false);
        if (stack.isEmpty()) return null;
        CompoundTag tag = LibUtils.getItemStackNbtIfPresent(stack);
        if (tag == null) return null;

        boolean hooked = false;
        for (Tag entry : tag.getList("hooks", Tag.TAG_COMPOUND)) {
            AbstractHookEntity hook = getHookEntity(entry, player.level(), player);
            if (hook == null || hook.getHookState() != AbstractHookEntity.HookState.HOOKED) {
                continue;
            }
            if (stack.is(HookItems.ANTI_GRAVITY_HOOK.get())) {
                float yaw = player.getYRot() * Mth.DEG_TO_RAD;
                float cos = Mth.cos(yaw);
                float sin = Mth.sin(yaw);
                double vertical = -Mth.sin(player.getXRot() * Mth.DEG_TO_RAD) * forward;
                return new Vec3(strafe * cos - forward * sin, vertical, strafe * sin + forward * cos).normalize().scale(0.5);
            }
            Vec3 offset = hook.position().subtract(player.position());
            if (offset.lengthSqr() < 1.0) {
                motion = motion.multiply(0.05, 0, 0.05);
            } else {
                motion = motion.scale(0.96).add(offset.normalize().scale(hook.getPullVelocity()));
            }
            hooked = true;
        }
        return hooked ? motion : null;
    }

    /// 跳离时一次松开所有锚点。只处理装备中的钩爪，不影响尚在飞行的钩爪。
    public static boolean releaseHooks(Player player) {
        CompoundTag tag = LibUtils.getItemStackNbtIfPresent(ExtraInventory.of(player).getHook(false));
        if (tag == null) return false;
        boolean released = false;
        for (Tag entry : tag.getList("hooks", Tag.TAG_COMPOUND)) {
            AbstractHookEntity hook = getHookEntity(entry, player.level(), player);
            if (hook != null && hook.getHookState() == AbstractHookEntity.HookState.HOOKED) {
                hook.setHookState(AbstractHookEntity.HookState.POP);
                released = true;
            }
        }
        return released;
    }

    public enum HookType {
        SINGLE, // 只有一个钩爪
        SIMULTANEOUS, // 有多个钩爪,且可以同时保持
        INDIVIDUAL // 有多个钩爪,但只能保持其一
    }

    @FunctionalInterface
    public interface HookEntityFactory {
        AbstractHookEntity create(ItemStack itemStack, BaseHookItem item, Player player, Level level);
    }
}
