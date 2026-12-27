package org.confluence.mod.common.block.common;

import PortLib.extensions.com.mojang.serialization.Codec.PortCodecExtension;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.item.GroupItem;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.init.block.DecorativeBlocks;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.network.chat.PortComponentSerialization;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class MuralBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final String TAG_DISPLAY_STATE = "displayState";
    public static final String TAG_MURAL_WIDTH = "muralWidth";
    public static final String TAG_MURAL_HEIGHT = "muralHeight";
    private static final String TAG_HEAD_POS = "headPos";
    private static final BlockState DEFAULT_DISPLAY_STATE = Blocks.STONE_BRICKS.defaultBlockState();
    private static final Map<GlobalPos, BEntity> BE_CACHE = new Object2ObjectOpenHashMap<>();

    public MuralBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.WEST));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide || !(level.getBlockEntity(pos) instanceof BEntity muralEntity)) {
            return;
        }

        int width = muralEntity.getMuralWidth();
        int height = muralEntity.getMuralHeight();
        if (width == -1 || height == -1) return;

        // 从 NBT 获取 lore
        CompoundTag displayTag = stack.getTagElement("display");
        if (displayTag != null && displayTag.contains("Lore", Tag.TAG_LIST)) {
            ListTag loreTag = displayTag.getList("Lore", Tag.TAG_STRING);
            if (!loreTag.isEmpty()) {
                List<Component> loreList = new ArrayList<>();
                for (int i = 0; i < loreTag.size(); i++) {
                    try {
                        Component comp = Component.Serializer.fromJson(loreTag.getString(i));
                        if (comp != null) loreList.add(comp);
                    } catch (Exception ignored) {}
                }
                if (!loreList.isEmpty()) {
                    muralEntity.setLore(loreList);
                }
            }
        }

        GroupItem.BelongsTo group = stack.get(ConfluenceMagicLib.BELONGS_TO_GROUP);
        if (group != null) {
            muralEntity.setBelongsToGroup(group);
        }

        Direction facing = state.getValue(FACING);
        int xOffset = -facing.getStepZ();
        int zOffset = facing.getStepX();

        for (int w = 0; w < width; w++) {
            for (int h = 0; h < height; h++) {
                if (w == 0 && h == 0) continue;
                BlockPos targetPos = pos.offset(xOffset * w, h, zOffset * w);
                BlockState targetState = level.getBlockState(targetPos);
                if (!targetState.isAir() && !targetState.canBeReplaced()) continue;

                level.setBlockAndUpdate(targetPos, defaultBlockState().setValue(FACING, facing));
                if (level.getBlockEntity(targetPos) instanceof BEntity newMuralEntity) {
                    newMuralEntity.setMuralWidth(-1);
                    newMuralEntity.setMuralHeight(-1);
                    newMuralEntity.setHeadPos(new BlockPos(w, h, 0));
                    newMuralEntity.setDisplayState(muralEntity.getDisplayState());
                    newMuralEntity.setChanged();
                }
            }
        }
        muralEntity.setHeadPos(BlockPos.ZERO);
        muralEntity.setChanged();
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, @Nullable BlockEntity be, ItemStack tool) {
        BEntity head = findHeadEntity(level, pos, state, be, true);
        if (EnchantmentHelper.hasSilkTouch(tool)) {
            popResource(level, pos, createMuralStack(head));
        } else {
            BlockState displayState = head == null ? DEFAULT_DISPLAY_STATE : head.getDisplayState();
            int count = head == null ? 1 : head.getBlockCount();
            ItemStack drop = displayState.getBlock().asItem().getDefaultInstance();
            if (!drop.isEmpty()) {
                popResource(level, pos, drop.copyWithCount(count));
            }
        }
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return createMuralStack(findHeadEntity(level, pos, state, level.getBlockEntity(pos), false));
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (state.is(newState.getBlock())) {
            super.onRemove(state, level, pos, newState, isMoving);
            return;
        }
        if (!(level.getBlockEntity(pos) instanceof BEntity muralEntity)) {
            super.onRemove(state, level, pos, newState, isMoving);
            return;
        }
        if (muralEntity.isChild()) {
            BlockPos headPos = getHeadWorldPos(pos, state, muralEntity.getHeadPos());
            if (!level.isClientSide && level.getBlockEntity(headPos) instanceof BEntity head) {
                BE_CACHE.put(GlobalPos.of(level.dimension(), headPos), head);
            }
            if (level.getBlockState(headPos).is(this)) {
                level.removeBlock(headPos, false);
            }
        } else {
            int width = muralEntity.getMuralWidth();
            int height = muralEntity.getMuralHeight();
            int xOffset = -state.getValue(FACING).getStepZ();
            int zOffset = state.getValue(FACING).getStepX();
            for (int w = 0; w < width; w++) {
                for (int h = 0; h < height; h++) {
                    if (w == 0 && h == 0) continue;
                    BlockPos targetPos = pos.offset(xOffset * w, h, zOffset * w);
                    if (level.getBlockState(targetPos).is(this)) {
                        level.removeBlock(targetPos, false);
                    }
                }
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction facing = context.getHorizontalDirection();
        ItemStack stack = context.getItemInHand();
        int width = getMuralWidth(stack);
        int height = getMuralHeight(stack);
        int xOffset = -facing.getStepZ();
        int zOffset = facing.getStepX();
        for (int w = 0; w < width; w++) {
            for (int h = 0; h < height; h++) {
                if (w == 0 && h == 0) continue;
                BlockPos targetPos = pos.offset(xOffset * w, h, zOffset * w);
                if (!level.getBlockState(targetPos).canBeReplaced(context)) {
                    return null;
                }
            }
        }
        return defaultBlockState().setValue(FACING, facing);
    }

    public static int getMuralWidth(ItemStack stack) {
        return getMuralSize(stack, TAG_MURAL_WIDTH);
    }

    public static int getMuralHeight(ItemStack stack) {
        return getMuralSize(stack, TAG_MURAL_HEIGHT);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    private static int getMuralSize(ItemStack stack, String key) {
        CompoundTag tag = BlockItem.getBlockEntityData(stack);
        return tag == null ? 1 : Math.max(1, tag.getInt(key));
    }

    private ItemStack createMuralStack(@Nullable BEntity head) {
        ItemStack stack = asItem().getDefaultInstance();
        if (head != null) {
            head.saveToItem(stack);
            head.restoreItemComponents(stack);
        }
        return stack;
    }

    private static @Nullable BEntity findHeadEntity(BlockGetter level, BlockPos pos, BlockState state, @Nullable BlockEntity be, boolean useCache) {
        if (!(be instanceof BEntity mural)) return null;
        if (!mural.isChild()) return mural;

        BlockPos headPos = getHeadWorldPos(pos, state, mural.getHeadPos());
        if (useCache && level instanceof Level world) {
            BEntity head = BE_CACHE.remove(GlobalPos.of(world.dimension(), headPos));
            if (head != null) return head;
        }
        return level.getBlockEntity(headPos) instanceof BEntity head ? head : null;
    }

    private static BlockPos getHeadWorldPos(BlockPos pos, BlockState state, BlockPos offset) {
        Direction facing = state.getValue(FACING);
        return pos.offset(facing.getStepZ() * offset.getX(), -offset.getY(), -facing.getStepX() * offset.getX());
    }

    private static BlockState sanitizeDisplayState(BlockState state) {
        if (state.isAir() || state.getBlock() instanceof MuralBlock || state.getRenderShape() != RenderShape.MODEL) {
            return DEFAULT_DISPLAY_STATE;
        }
        return state;
    }

    public static class BEntity extends BlockEntity {
        private Optional<List<MuralData>> back = Optional.empty();
        private Optional<List<MuralData>> left = Optional.empty();
        private Optional<List<MuralData>> right = Optional.empty();
        private Optional<List<MuralData>> front = Optional.empty();
        private int muralWidth = 1;
        private int muralHeight = 1;
        private BlockPos headPos = BlockPos.ZERO;
        private BlockState displayState = DEFAULT_DISPLAY_STATE;
        private @Nullable List<Component> lore;
        private GroupItem.@Nullable BelongsTo belongsToGroup;
        /// Vanilla 区块恢复会先构造方块实体并调用 load，随后才把它安装进 LevelChunk。
        /// 壁画数据的 Component/物品组件 codec 需要动态注册表，因此 level 尚为空时先保存原始标签，
        /// 等 onLoad 获得 registryAccess 后再一次性解码。
        private @Nullable CompoundTag pendingLoadTag;

        public BEntity(BlockPos pos, BlockState blockState) {
            super(DecorativeBlocks.MURAL_ENTITY_BLOCK.get(), pos, blockState);
        }

        public Optional<List<MuralData>> getBack() {
            return back;
        }

        public Optional<List<MuralData>> getLeft() {
            return left;
        }

        public Optional<List<MuralData>> getRight() {
            return right;
        }

        public Optional<List<MuralData>> getFront() {
            return front;
        }

        public int getMuralWidth() {
            return muralWidth;
        }

        public int getMuralHeight() {
            return muralHeight;
        }

        public BlockPos getHeadPos() {
            return headPos;
        }

        public void setMuralWidth(int w) {
            this.muralWidth = w;
        }

        public void setMuralHeight(int h) {
            this.muralHeight = h;
        }

        public void setHeadPos(BlockPos p) {
            this.headPos = p;
        }

        public BlockState getDisplayState() {
            return displayState;
        }

        public void setDisplayState(BlockState state) {
            this.displayState = sanitizeDisplayState(state);
            if (level != null && level.isClientSide) {
                requestModelDataUpdate();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
        }

        public boolean isChild() {
            return muralWidth == -1 || muralHeight == -1;
        }

        public int getBlockCount() {
            return Math.max(1, muralWidth) * Math.max(1, muralHeight);
        }

        public @Nullable List<Component> getLore() {
            return lore;
        }

        public void setLore(List<Component> l) {
            this.lore = l;
        }

        public GroupItem.@Nullable BelongsTo getBelongsToGroup() {
            return belongsToGroup;
        }

        public void setBelongsToGroup(GroupItem.BelongsTo group) {
            this.belongsToGroup = group;
        }

        public void restoreItemComponents(ItemStack stack) {
            if (lore != null && !lore.isEmpty()) {
                ListTag loreTag = new ListTag();
                for (Component comp : lore) {
                    loreTag.add(StringTag.valueOf(Component.Serializer.toJson(comp)));
                }
                CompoundTag displayTag = stack.getOrCreateTagElement("display");
                displayTag.put("Lore", loreTag);
            }
            if (belongsToGroup != null) {
                stack.set(ConfluenceMagicLib.BELONGS_TO_GROUP, belongsToGroup);
            }
        }

        @Override
        public CompoundTag getUpdateTag() {
            CompoundTag tag = new CompoundTag();
            encode(tag);
            return tag;
        }

        @Override
        public void handleUpdateTag(CompoundTag tag) {
            decodeOrDefer(tag);
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            decodeOrDefer(tag);
        }

        @Override
        public void onLoad() {
            super.onLoad();
            if (pendingLoadTag != null && level != null) {
                decode(pendingLoadTag, level.registryAccess());
                this.pendingLoadTag = null;
            }
        }

        @Override
        public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            encode(tag);
        }

        private void encode(CompoundTag tag) {
            if (level == null) {
                if (pendingLoadTag != null) {
                    tag.merge(pendingLoadTag);
                }
                return;
            }
            HolderLookup.Provider registries = level.registryAccess();
            tag.put("back", MuralData.encode(back, registries));
            tag.put("left", MuralData.encode(left, registries));
            tag.put("right", MuralData.encode(right, registries));
            tag.put("front", MuralData.encode(front, registries));
            tag.putInt(TAG_MURAL_WIDTH, muralWidth);
            tag.putInt(TAG_MURAL_HEIGHT, muralHeight);
            tag.putLong(TAG_HEAD_POS, headPos.asLong());
            BlockState.CODEC.encodeStart(NbtOps.INSTANCE, displayState)
                    .resultOrPartial(err -> Confluence.LOGGER.warn("Failed to encode mural display state: {}", err))
                    .ifPresent(value -> tag.put(TAG_DISPLAY_STATE, value));
            if (lore != null && !lore.isEmpty()) {
                ListTag loreTag = new ListTag();
                for (Component comp : lore) {
                    PortComponentSerialization.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), comp)
                            .resultOrPartial(err -> Confluence.LOGGER.warn("Failed to encode mural lore: {}", err))
                            .ifPresent(loreTag::add);
                }
                tag.put("lore", loreTag);
            }
            if (belongsToGroup != null) {
                GroupItem.BelongsTo.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), belongsToGroup)
                        .resultOrPartial(err -> Confluence.LOGGER.warn("Failed to encode mural group: {}", err))
                        .ifPresent(groupTag -> tag.put("belongs_to_group", groupTag));
            }
        }

        private void decode(CompoundTag tag, HolderLookup.Provider registries) {
            this.back = MuralData.decode(tag.getList("back", Tag.TAG_COMPOUND), registries);
            this.left = MuralData.decode(tag.getList("left", Tag.TAG_COMPOUND), registries);
            this.right = MuralData.decode(tag.getList("right", Tag.TAG_COMPOUND), registries);
            this.front = MuralData.decode(tag.getList("front", Tag.TAG_COMPOUND), registries);
            this.muralWidth = tag.contains(TAG_MURAL_WIDTH, Tag.TAG_INT) ? tag.getInt(TAG_MURAL_WIDTH) : 1;
            this.muralHeight = tag.contains(TAG_MURAL_HEIGHT, Tag.TAG_INT) ? tag.getInt(TAG_MURAL_HEIGHT) : 1;
            this.headPos = BlockPos.of(tag.getLong(TAG_HEAD_POS));
            BlockState material = DEFAULT_DISPLAY_STATE;
            if (tag.contains(TAG_DISPLAY_STATE, Tag.TAG_COMPOUND)) {
                material = BlockState.CODEC.parse(NbtOps.INSTANCE, tag.getCompound(TAG_DISPLAY_STATE))
                        .resultOrPartial(err -> Confluence.LOGGER.warn("Failed to decode mural display state: {}", err))
                        .orElse(DEFAULT_DISPLAY_STATE);
            }
            setDisplayState(material);

            this.lore = null;
            this.belongsToGroup = null;
            if (tag.contains("lore", Tag.TAG_LIST)) {
                ListTag loreTag = tag.getList("lore", Tag.TAG_COMPOUND);
                List<Component> loreList = new ArrayList<>();
                for (Tag value : loreTag) {
                    PortComponentSerialization.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), value)
                            .resultOrPartial(err -> Confluence.LOGGER.warn("Failed to decode mural lore: {}", err))
                            .ifPresent(loreList::add);
                }
                this.lore = loreList.isEmpty() ? null : loreList;
            }

            if (tag.contains("belongs_to_group")) {
                GroupItem.BelongsTo.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get("belongs_to_group"))
                        .resultOrPartial(err -> Confluence.LOGGER.warn("Failed to decode mural group: {}", err))
                        .ifPresent(group -> this.belongsToGroup = group);
            }
        }

        private void decodeOrDefer(CompoundTag tag) {
            if (level == null) {
                this.pendingLoadTag = tag.copy();
            } else {
                this.pendingLoadTag = null;
                decode(tag, level.registryAccess());
            }
        }
    }

    public record MuralData(float x, float y, float z, float roll, float scale, Optional<Icon> icon,
                            Optional<Text> text) {
        public static final Codec<MuralData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                PortCodecExtension.lenientOptionalFieldOf(Codec.FLOAT, "x", 0.0F).forGetter(MuralData::x),
                PortCodecExtension.lenientOptionalFieldOf(Codec.FLOAT, "y", 0.0F).forGetter(MuralData::y),
                PortCodecExtension.lenientOptionalFieldOf(Codec.FLOAT, "z", 0.0F).forGetter(MuralData::z),
                PortCodecExtension.lenientOptionalFieldOf(Codec.FLOAT, "roll", 0.0F).forGetter(MuralData::roll),
                PortCodecExtension.lenientOptionalFieldOf(Codec.FLOAT, "scale", 1.0F).forGetter(MuralData::scale),
                PortCodecExtension.lenientOptionalFieldOf(Icon.CODEC, "icon").forGetter(MuralData::icon),
                PortCodecExtension.lenientOptionalFieldOf(Text.CODEC, "text").forGetter(MuralData::text)
        ).apply(instance, MuralData::new));
        public static final Codec<List<MuralData>> LIST_CODEC = CODEC.listOf();

        public static Tag encode(Optional<List<MuralData>> datas, HolderLookup.Provider registries) {
            return datas.flatMap(data -> LIST_CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), data).result()).orElseGet(ListTag::new);
        }

        public static Optional<List<MuralData>> decode(ListTag tag, HolderLookup.Provider registries) {
            return LIST_CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag).result();
        }
    }

    public record Icon(ResourceLocation atlasLocation, int x, int y, float uOffset, float vOffset,
                       int uWidth, int vHeight, int textureWidth, int textureHeight) {
        public static final Codec<Icon> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("atlasLocation").forGetter(Icon::atlasLocation),
                PortCodecExtension.lenientOptionalFieldOf(Codec.INT, "x", 0).forGetter(Icon::x),
                PortCodecExtension.lenientOptionalFieldOf(Codec.INT, "y", 0).forGetter(Icon::y),
                PortCodecExtension.lenientOptionalFieldOf(Codec.FLOAT, "uOffset", 0.0F).forGetter(Icon::uOffset),
                PortCodecExtension.lenientOptionalFieldOf(Codec.FLOAT, "vOffset", 0.0F).forGetter(Icon::vOffset),
                Codec.INT.fieldOf("uWidth").forGetter(Icon::uWidth),
                Codec.INT.fieldOf("vHeight").forGetter(Icon::vHeight),
                PortCodecExtension.lenientOptionalFieldOf(Codec.INT, "textureWidth", 256).forGetter(Icon::textureWidth),
                PortCodecExtension.lenientOptionalFieldOf(Codec.INT, "textureHeight", 256).forGetter(Icon::textureHeight)
        ).apply(instance, Icon::new));
    }

    public record Text(Component component, float x, float y, int color, int backgroundColor,
                       boolean dropShadow) {
        public static final Codec<Text> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                PortComponentSerialization.CODEC.fieldOf("component").forGetter(Text::component),
                PortCodecExtension.lenientOptionalFieldOf(Codec.FLOAT, "x", 0.0F).forGetter(Text::x),
                PortCodecExtension.lenientOptionalFieldOf(Codec.FLOAT, "y", 0.0F).forGetter(Text::y),
                PortCodecExtension.lenientOptionalFieldOf(Codec.INT, "color", -1).forGetter(Text::color),
                PortCodecExtension.lenientOptionalFieldOf(Codec.INT, "backgroundColor", 0).forGetter(Text::backgroundColor),
                PortCodecExtension.lenientOptionalFieldOf(Codec.BOOL, "dropShadow", false).forGetter(Text::dropShadow)
        ).apply(instance, Text::new));
    }
}
