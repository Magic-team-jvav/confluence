package org.confluence.mod.common.data.saved;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.confluence.mod.common.block.functional.TemplePortalFrame;
import org.confluence.mod.util.OverworldUtils;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** 一份主世界 SavedData 保存双向索引；不持有 Level，不依赖方块实体或轮询。 */
public final class TemplePortalLinks extends SavedData {
    private static final Factory<TemplePortalLinks> FACTORY = new Factory<>(TemplePortalLinks::new, TemplePortalLinks::load);
    private final Map<TemplePortalFrame, TemplePortalFrame> toXen = new HashMap<>();
    private final Map<TemplePortalFrame, TemplePortalFrame> toOverworld = new HashMap<>();

    public static TemplePortalLinks get(ServerLevel level) {
        return OverworldUtils.getLevel(level.getServer()).getDataStorage().computeIfAbsent(FACTORY, "confluence_temple_portals");
    }

    public @Nullable TemplePortalFrame target(TemplePortalFrame frame, boolean fromXen) {
        return (fromXen ? toOverworld : toXen).get(frame);
    }

    public void unlink(TemplePortalFrame frame, boolean fromXen) {
        var target = (fromXen ? toOverworld : toXen).remove(frame);
        if (target != null) {
            (fromXen ? toXen : toOverworld).remove(target);
            setDirty();
        }
    }

    public void link(TemplePortalFrame overworld, TemplePortalFrame xen) {
        unlink(overworld, false);
        unlink(xen, true);
        toXen.put(overworld, xen);
        toOverworld.put(xen, overworld);
        setDirty();
    }

    private static TemplePortalLinks load(CompoundTag tag, HolderLookup.Provider registries) {
        var data = new TemplePortalLinks();
        for (Tag entry : tag.getList("pairs", Tag.TAG_COMPOUND)) {
            CompoundTag pair = (CompoundTag) entry;
            int width = pair.getInt("width"), depth = pair.getInt("depth");
            if (width < TemplePortalFrame.MIN_INTERIOR || width > TemplePortalFrame.MAX_INTERIOR
                    || depth < TemplePortalFrame.MIN_INTERIOR || depth > TemplePortalFrame.MAX_INTERIOR) continue;
            BlockPos from = BlockPos.of(pair.getLong("overworld")), to = BlockPos.of(pair.getLong("xen"));
            if (from.getX() != to.getX() || from.getZ() != to.getZ()) continue;
            data.link(new TemplePortalFrame(from, width, depth), new TemplePortalFrame(to, width, depth));
        }
        data.setDirty(false);
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag pairs = new ListTag();
        toXen.forEach((from, to) -> {
            CompoundTag pair = new CompoundTag();
            pair.putLong("overworld", from.origin().asLong());
            pair.putLong("xen", to.origin().asLong());
            pair.putInt("width", from.innerWidth());
            pair.putInt("depth", from.innerDepth());
            pairs.add(pair);
        });
        tag.put("pairs", pairs);
        return tag;
    }
}
