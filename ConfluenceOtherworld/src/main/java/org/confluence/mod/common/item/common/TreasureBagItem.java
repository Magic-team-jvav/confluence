package org.confluence.mod.common.item.common;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.lib.common.item.CustomRarityItem;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.api.event.loot.ItemLootEvent;
import org.confluence.mod.common.component.LootComponent;
import org.confluence.mod.common.data.map.TreasureBagDrop;
import org.confluence.mod.common.entity.TreasureBagItemEntity;
import org.confluence.mod.common.entity.boss.BaseBoss;
import org.confluence.mod.common.init.ModDataComponentTypes;
import org.confluence.mod.common.init.ModSoundEvents;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiFunction;

public class TreasureBagItem extends CustomRarityItem {
    public final ResourceLocation lootTable;
    public final ModRarity innerRarity; // 目前不知道有什么用
    public final BiFunction<ServerLevel, BlockPos, String> suffix;

    public TreasureBagItem(ResourceLocation lootTable, ModRarity innerRarity, BiFunction<ServerLevel, BlockPos, String> suffix) {
        super(new Properties().fireResistant(), ModRarity.EXPERT);
        this.lootTable = lootTable;
        this.innerRarity = innerRarity;
        this.suffix = suffix;
    }

    public TreasureBagItem(ResourceLocation lootTable, ModRarity innerRarity) {
        this(lootTable, innerRarity, (level, pos) -> LibUtils.switchByDifficulty(level, "/classic", "/expert", "/master"));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack itemStack = player.getItemInHand(hand);
        if (level instanceof ServerLevel serverLevel) {
            LootParams lootparams = new LootParams.Builder(serverLevel)
                    .withParameter(LootContextParams.ORIGIN, player.position())
                    .withParameter(LootContextParams.THIS_ENTITY, player)
                    .withLuck(player.getLuck())
                    .create(LootContextParamSets.GIFT);
            LootComponent component = itemStack.get(ModDataComponentTypes.LOOT);
            ResourceKey<LootTable> table = component == null ? null : component.value();
            if (table == null) {
                // todo 1.3.0时移除string变量
                String string = LibUtils.getItemStackNbtNoCopy(itemStack).getString("lootTable");
                if (string.isEmpty() || player.isCreative()) {
                    table = ResourceKey.create(Registries.LOOT_TABLE, lootTable.withSuffix(suffix.apply(serverLevel, player.blockPosition())));
                } else {
                    table = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(string));
                }
            }
            LootTable loottable = serverLevel.getServer().reloadableRegistries().getLootTable(table);
            int count = 1;
            if (player.isCrouching()) count = itemStack.getCount();
            for (int i = 0; i < count; i++) {
                ObjectArrayList<ItemStack> items = loottable.getRandomItems(lootparams);
                collectItems(serverLevel, player, itemStack, items);
                NeoForge.EVENT_BUS.post(new ItemLootEvent(player, itemStack.copyWithCount(1), table, items));
                for (ItemStack reward : items) {
                    if (reward.isEmpty()) continue;
                    ItemStack loot = reward.copy();
                    if (!player.addItem(loot)) player.drop(loot, false, true);
                }
            }
            itemStack.shrink(count);
        } else {
            player.playSound(ModSoundEvents.TERRA_OPERATION.get(), 0.5F, 1.0F);
        }
        return InteractionResultHolder.success(itemStack);
    }

    protected void collectItems(ServerLevel serverLevel, Player player, ItemStack itemStack, ObjectArrayList<ItemStack> items) {}

    /// 归属按玩家 UUID 判定，掉落位置始终在战斗维度。没有对应宝藏袋或生成失败时返回 null。
    public static @Nullable TreasureBagItemEntity createItemEntity(LivingEntity living, ServerPlayer owner) {
        if (!(living.level() instanceof ServerLevel level)) return null;
        ItemStack stack = TreasureBagDrop.getTreasureBag(living);
        if (stack == null) return null;

        Vec3 position = living instanceof BaseBoss boss ? boss.getRewardPosition(owner) : living.position();
        TreasureBagItemEntity bag = new TreasureBagItemEntity(level, position, stack, owner);
        if (
                level.isOutsideBuildHeight(bag.blockPosition())
                        || !LibUtils.hasChunkAt(level, bag.blockPosition())
                        || level.getBlockCollisions(bag, bag.getBoundingBox()).iterator().hasNext()
        ) {
            // 跨维度复活后，玩家坐标不再对应战场位置。
            bag.setPos(owner.level() == level ? owner.position() : living.position());
        }
        return level.addFreshEntity(bag) ? bag : null;
    }
}
