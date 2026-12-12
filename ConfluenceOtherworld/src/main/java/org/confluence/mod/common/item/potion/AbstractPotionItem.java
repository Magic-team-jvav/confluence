package org.confluence.mod.common.item.potion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import org.confluence.mod.api.event.item.PotionUseEvent;
import org.confluence.mod.api.event.item.PotionUseEvent.QuickUse.Candidate;
import org.confluence.mod.common.ModCommonConfigs;
import org.confluence.mod.common.attachment.PlayerVoidVaultContainer;
import org.confluence.mod.common.block.conversion.natural.MoistenConversionTable;
import org.confluence.mod.common.init.item.PotionItems;
import org.confluence.mod.common.item.storage.VoidBagItem;
import org.confluence.mod.util.ModUtils;

import java.util.Comparator;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;

public abstract class AbstractPotionItem extends Item {
    public AbstractPotionItem(Properties properties) {
        super(properties.stacksTo(16));
    }

    @Override
    public int getUseDuration(ItemStack itemStack, LivingEntity entity) {
        return 20;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack itemStack) {
        return UseAnim.DRINK;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!canUse(stack, level, player)) return InteractionResultHolder.fail(stack);
        var result = NeoForge.EVENT_BUS.post(new PotionUseEvent.Drink(player, hand)).getResult();
        if (result != null) return result;
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack itemStack, Level level, LivingEntity living) {
        apply(itemStack, level, living);

        if (living instanceof Player player && !player.hasInfiniteMaterials()) {
            itemStack.shrink(1); // 创造模式不消耗
        }

        if (!ModCommonConfigs.RETURN_POTION_GLASS_BOTTLE.get()) {
            return itemStack.isEmpty() ? ItemStack.EMPTY : itemStack;
        }

        if (itemStack.isEmpty()) {
            return getReturnItem();
        }

        if (!(living instanceof Player player) || player.hasInfiniteMaterials()) {
            return itemStack;
        }

        ItemStack itemstack = getReturnItem();
        if (player.getInventory().add(itemstack)) {
            return itemStack;
        }

        player.drop(itemstack, false);
        return itemStack;
    }

    protected ItemStack getReturnItem() {
        return PotionItems.BOTTLE.toStack();
    }

    protected boolean canUse(ItemStack itemStack, Level level, Player player) {
        return true;
    }

    protected abstract void apply(ItemStack itemStack, Level level, LivingEntity living);

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        if (player instanceof ServerPlayer serverPlayer &&
                context.getClickedFace() != Direction.DOWN &&
                stack.is(PotionItems.BOTTLED_WATER.get())
        ) {
            BlockPos pos = context.getClickedPos();
            BlockState source = level.getBlockState(pos);
            BlockState target = MoistenConversionTable.INSTANCE.get(source, ModUtils.isHardmode());
            if (target != null) {
                level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 1.0F, 1.0F);
                player.setItemInHand(context.getHand(), ItemUtils.createFilledResult(stack, player, PotionItems.BOTTLE.toStack()));
                player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
                level.setBlockAndUpdate(pos, target);
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    protected static void finishQuickUse(ItemStack stack, Player player) {
        PlayerVoidVaultContainer vault = PlayerVoidVaultContainer.of(player);
        for (int slot = 0; slot < vault.getContainerSize(); slot++) {
            if (vault.getItem(slot) == stack) {
                vault.setItem(slot, stack.finishUsingItem(player.level(), player));
                return;
            }
        }
        ItemStack result = stack.finishUsingItem(player.level(), player);
        if (result != stack && !result.isEmpty() && !player.getInventory().add(result))
            player.drop(result, false);
    }

    public static <T extends AbstractPotionItem> void use(Player player, float required, Class<T> type, ToIntFunction<T> function) {
        if (required <= 0.0F) return;
        var event = new PotionUseEvent.QuickUse(player, type, required);
        var potions = event.getCandidates();
        Consumer<ItemStack> consume = stack -> finishQuickUse(stack, player);
        ItemStack offhand = player.getOffhandItem();
        if (type.isInstance(offhand.getItem())) {
            potions.add(new Candidate(offhand, function.applyAsInt(type.cast(offhand.getItem())), consume));
        }
        for (ItemStack stack : VoidBagItem.accessibleItems(player)) {
            if (type.isInstance(stack.getItem())) {
                potions.add(new Candidate(stack, function.applyAsInt(type.cast(stack.getItem())), consume));
            }
        }
        NeoForge.EVENT_BUS.post(event);
        potions.removeIf(candidate -> candidate.stack().isEmpty());
        if (potions.isEmpty()) return;
        potions.sort(Comparator.comparingInt(Candidate::amount));
        Candidate selected = potions.getLast();
        for (Candidate choice : potions) {
            if (choice.amount() >= required) {
                selected = choice;
                break;
            }
        }
        selected.consume().accept(selected.stack());
    }
}
