package org.confluence.mod.util;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.objects.Object2IntLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntSortedMap;
import org.confluence.mod.common.init.item.ModItems;
import org.confluence.mod.common.item.common.CoinItem;

public final class Coins {
//    public static final Codec<Coins> CODEC = RecordCodecBuilder.create(instance -> instance.group(
//            Codec.INT.fieldOf("copper").forGetter(Coins::copper),
//            Codec.INT.fieldOf("silver").forGetter(Coins::silver),
//            Codec.INT.fieldOf("gold").forGetter(Coins::gold),
//            Codec.INT.fieldOf("platinum").forGetter(Coins::platinum)
//    ).apply(instance, Coins::new));
//    public static final StreamCodec<ByteBuf, Coins> STREAM_CODEC = StreamCodec.composite(
//            ByteBufCodecs.VAR_INT, Coins::copper,
//            ByteBufCodecs.VAR_INT, Coins::silver,
//            ByteBufCodecs.VAR_INT, Coins::gold,
//            ByteBufCodecs.VAR_INT, Coins::platinum,
//            Coins::new
//    );

    private final int copper;
    private final int silver;
    private final int gold;
    private final int platinum;

    private IntArrayList copper2Platinum;
    private IntArrayList platinum2Copper;
    private Object2IntLinkedOpenHashMap<CoinItem> copper2PlatinumMap;
    private Object2IntLinkedOpenHashMap<CoinItem> platinum2CopperMap;

    public Coins(int copper, int silver, int gold, int platinum) {
        this.copper = copper;
        this.silver = silver;
        this.gold = gold;
        this.platinum = platinum;
    }

    public int copper() {
        return copper;
    }

    public int silver() {
        return silver;
    }

    public int gold() {
        return gold;
    }

    public int platinum() {
        return platinum;
    }

    public IntList copper2Platinum() {
        if (copper2Platinum == null) {
            this.copper2Platinum = IntArrayList.of(copper, silver, gold, platinum);
        }
        return copper2Platinum;
    }

    public IntList platinum2Copper() {
        if (platinum2Copper == null) {
            this.platinum2Copper = IntArrayList.of(platinum, gold, silver, copper);
        }
        return platinum2Copper;
    }

    public Object2IntSortedMap.FastSortedEntrySet<CoinItem> copper2PlatinumEntries() {
        if (copper2PlatinumMap == null) {
            this.copper2PlatinumMap = new Object2IntLinkedOpenHashMap<>();
            copper2PlatinumMap.put(ModItems.COPPER_COIN.get(), copper);
            copper2PlatinumMap.put(ModItems.SILVER_COIN.get(), silver);
            copper2PlatinumMap.put(ModItems.GOLD_COIN.get(), gold);
            copper2PlatinumMap.put(ModItems.PLATINUM_COIN.get(), platinum);
        }
        return copper2PlatinumMap.object2IntEntrySet();
    }

    public Object2IntSortedMap.FastSortedEntrySet<CoinItem> platinum2CopperEntries() {
        if (platinum2CopperMap == null) {
            this.platinum2CopperMap = new Object2IntLinkedOpenHashMap<>();
            platinum2CopperMap.put(ModItems.PLATINUM_COIN.get(), platinum);
            platinum2CopperMap.put(ModItems.GOLD_COIN.get(), gold);
            platinum2CopperMap.put(ModItems.SILVER_COIN.get(), silver);
            platinum2CopperMap.put(ModItems.COPPER_COIN.get(), copper);
        }
        return platinum2CopperMap.object2IntEntrySet();
    }

    @Override
    public boolean equals(Object o) {
        return o == this || (o instanceof Coins that &&
                this.copper == that.copper &&
                this.silver == that.silver &&
                this.gold == that.gold &&
                this.platinum == that.platinum);
    }

    @Override
    public int hashCode() {
        int result = copper;
        result = 31 * result + silver;
        result = 31 * result + gold;
        result = 31 * result + platinum;
        return result;
    }

    @Override
    public String toString() {
        return "Coins[copper=" + copper +
                ", silver=" + silver +
                ", golden=" + gold +
                ", platinum=" + platinum + ']';
    }
}
