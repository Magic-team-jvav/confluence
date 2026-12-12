package org.confluence.mod.api.event.loot;

import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.common.NeoForge;

import java.util.List;

/**
 * 百分比战利品条目完成条件检查和幸运值修正后，在抽签前通过 {@link NeoForge#EVENT_BUS} 发布。
 * {@link #getCandidates()} 中的概率是本次抽签的初始值。
 */
public final class PercentageLootRollEvent extends Event {
    private final LootContext context;
    private final List<Candidate> candidates;
    private final boolean exclusive;
    private final boolean guaranteed;
    private double[] probabilities;

    public PercentageLootRollEvent(LootContext context, List<Candidate> candidates, boolean exclusive, boolean guaranteed) {
        this.context = context;
        this.candidates = List.copyOf(candidates);
        this.exclusive = exclusive;
        this.guaranteed = guaranteed;
        this.probabilities = candidates.stream().mapToDouble(Candidate::probability).toArray();
    }

    public LootContext getContext() {
        return context;
    }

    public List<Candidate> getCandidates() {
        return candidates;
    }

    public boolean isExclusive() {
        return exclusive;
    }

    public boolean isGuaranteed() {
        return guaranteed;
    }

    /**
     * @return 当前概率的副本，顺序与 {@link #getCandidates()} 一致
     */
    public double[] getProbabilities() {
        return probabilities.clone();
    }

    /**
     * 初始概率为零的条目保持为零。互斥组的总概率上限为 1。
     *
     * @param values 按 {@link #getCandidates()} 顺序排列的概率，每项取值为 0 到 1
     * @throws IllegalArgumentException 概率数量与候选条目数量不一致
     */
    public void setProbabilities(double[] values) {
        if (values.length != candidates.size())
            throw new IllegalArgumentException("Expected one probability per loot candidate");
        this.probabilities = values.clone();
        for (int i = 0; i < probabilities.length; i++) {
            if (candidates.get(i).probability() == 0) probabilities[i] = 0;
        }
    }

    /**
     * 抽签前的候选条目及其经过幸运值修正的概率，概率取值为 0 到 1。
     */
    public record Candidate(LootPoolEntryContainer entry, double probability) {}
}
