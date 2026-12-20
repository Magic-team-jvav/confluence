package org.confluence.mod.common.data.saved;

import it.unimi.dsi.fastutil.ints.IntArraySet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import org.confluence.mod.Confluence;
import org.confluence.mod.api.event.world.EvilOrbBrokenEvent;
import org.confluence.mod.common.block.natural.StepRevealingBlock;
import org.confluence.mod.network.s2c.MarkShimmerLakeMapPacketS2C;
import org.confluence.mod.util.OverworldUtils;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.network.PortPacketDistributor;

public final class ConfluenceData extends SavedData {
    private int revealStep = -1;
    private int evilBrokenCount = 0;
    private boolean stopAskForSoftcore = false;
    private final IntSet shimmerLakeMaps = new IntArraySet();

    ConfluenceData() {}

    ConfluenceData(CompoundTag nbt) {
        this.revealStep = nbt.getInt("revealStep");
        this.evilBrokenCount = nbt.getInt("evilBrokenCount");
        this.stopAskForSoftcore = nbt.getBoolean("stopAskForSoftcore");
        for (int id : nbt.getIntArray("shimmerLakeMaps")) {
            shimmerLakeMaps.add(id);
        }
    }

    public static ConfluenceData get(ServerLevel serverLevel) {
        return OverworldUtils.getLevel(serverLevel.getServer()).getDataStorage().computeIfAbsent(ConfluenceData::new, ConfluenceData::new, Confluence.MODID);
    }

    @Override
    public CompoundTag save(CompoundTag nbt) {
        nbt.putInt("revealStep", revealStep);
        nbt.putInt("evilBrokenCount", evilBrokenCount);
        nbt.putBoolean("stopAskForSoftcore", stopAskForSoftcore);
        nbt.putIntArray("shimmerLakeMaps", shimmerLakeMaps.toIntArray());
        return nbt;
    }

    public boolean increaseRevealStep() {
        BlockState[][] pairs = StepRevealingBlock.PAIRS.get();
        if (revealStep < pairs.length - 1) {
            GlobalCloakData.INSTANCE.reveal(pairs[++this.revealStep]);
            setDirty();
            return true;
        }
        return false;
    }

    /// 一般为[-1, 8]
    public int getRevealStep() {
        return revealStep;
    }

    public boolean updateEvilBrokenCount() {
        this.evilBrokenCount++;
        setDirty();
        return evilBrokenCount % 3 == 0;
    }

    public boolean updateEvilBrokenCount(ServerLevel level, BlockPos pos, BlockState state) {
        boolean summon = updateEvilBrokenCount();
        return PortEventHandler.postEventWithReturn(new EvilOrbBrokenEvent(level, pos, state, evilBrokenCount, summon)).shouldSummonBoss();
    }

    public int getEvilBrokenCount() {
        return evilBrokenCount;
    }

    public void setStopAskForSoftcore(boolean stop) {
        this.stopAskForSoftcore = stop;
        setDirty();
    }

    public boolean isStopAskForSoftcore() {
        return stopAskForSoftcore;
    }

    public void markShimmerLakeMapId(int id) {
        shimmerLakeMaps.add(id);
        setDirty();
        PortPacketDistributor.sendToAllPlayers(new MarkShimmerLakeMapPacketS2C(shimmerLakeMaps.toIntArray()));
    }
}
