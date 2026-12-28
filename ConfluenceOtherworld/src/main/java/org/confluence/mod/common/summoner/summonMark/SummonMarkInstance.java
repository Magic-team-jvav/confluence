package org.confluence.mod.common.summoner.summonMark;

public class SummonMarkInstance {
    private final SummonMarkType type;
    private int duration;
    private int chargeTicks;

    public SummonMarkInstance(SummonMarkType type, int duration) {
        this.type = type;
        this.duration = duration;
    }

    public SummonMarkType getType() {
        return type;
    }

    public int getDuration() {
        return duration;
    }

    public void setDuration(int duration) {
        this.duration = duration;
    }

    /// 基础标记和一次性蓄能各自计时。续期基础标记不会顺延旧蓄能。
    public void charge() {
        this.chargeTicks = type.duration();
    }

    public boolean isCharged() {
        return chargeTicks > 0;
    }

    public void discharge() {
        this.chargeTicks = 0;
    }

    public boolean tick() {
        if (chargeTicks > 0) this.chargeTicks--;
        return --this.duration <= 0;
    }
}
