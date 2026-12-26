package org.confluence.mod.common.entity.npc;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.mod.common.ModCommonConfigs;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;
import org.confluence.mod.common.entity.npc.trade.NPCTradeOffer;
import org.confluence.mod.common.gameevent.GameEventSystem;
import org.confluence.mod.common.gameevent.SolarEclipseGameEvent;
import org.confluence.mod.common.init.entity.NpcEntities;
import org.confluence.mod.common.init.item.GunItems;
import org.confluence.mod.util.ModUtils;

import java.util.ArrayList;
import java.util.List;

/// 旅商 —— 随机到访、黄昏后离开。
/// 黎明后有概率生成，18:00 后离开。
/// 商贩背包可使商品数 +1。
public class TravelingMerchantNPC extends BaseNPC {
    private static final String STOCK_INITIALIZED_TAG = "TradeStockInitialized";
    private static final String STOCK_TAG = "TradeStock";
    private static final Codec<List<NPCTradeOffer>> STOCK_CODEC = NPCTradeOffer.CODEC.listOf();

    private final List<NPCTradeOffer> tradeStock = new ArrayList<>();
    private long spawnDayTime;
    private boolean departing;
    private boolean tradeStockInitialized;

    public TravelingMerchantNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
        if (!level.isClientSide) {
            this.spawnDayTime = level.getDayTime();
        }
    }

    public static boolean tryVisit(ServerPlayer player, BlockPos pos, NPCSpawner.Region region) {
        NPCSpawner spawner = NPCSpawner.INSTANCE;
        var type = NpcEntities.TRAVELING_MERCHANT.get();
        if (spawner.hasNPCAlive(region, type) || GameEventSystem.INSTANCE.isEventStarted(SolarEclipseGameEvent.KEY)
                || !LibDateUtils.isWithinDayTime(LibDateUtils._04$30, LibDateUtils._12$00, player.level()))
            return false;
        int bound = 30000 / ModCommonConfigs.NPC_SPAWN_INTERVAL.get();
        return player.getRandom1211().nextInt(bound) == 0
                && spawner.getResidentProfessions(region).size() >= 2
                && spawner.spawnAtPos(player.serverLevel(), pos, type);
    }

    public int getTradeCount() {
        int base = level().getRandom().nextInt(4, 10);
        if (NPCSpawner.INSTANCE.isPeddlersSatchelUsed()) base += 1;
        return base;
    }

    /// 每次到访只抽取一次商品。重新打开商店时按当前售卖条件过滤原有库存。
    @Override
    public List<NPCTradeOffer> selectTradeOffers(List<NPCTradeOffer> offers) {
        if (!tradeStockInitialized && !level().isClientSide) {
            List<NPCTradeOffer> shuffled = new ArrayList<>(offers);
            for (int index = shuffled.size() - 1; index > 0; index--) {
                int swapIndex = random.nextInt(index + 1);
                NPCTradeOffer previous = shuffled.set(index, shuffled.get(swapIndex));
                shuffled.set(swapIndex, previous);
            }
            int count = Math.min(getTradeCount(), shuffled.size());
            tradeStock.clear();
            tradeStock.addAll(shuffled.subList(0, count));
            this.tradeStockInitialized = true;
            return tradeStock;
        }
        List<NPCTradeOffer> selected = new ArrayList<>(tradeStock.size());
        for (NPCTradeOffer saved : tradeStock) {
            offers.stream().filter(saved::sameGoods).findFirst().ifPresent(selected::add);
        }
        return selected;
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.spawnDayTime = tag.getLong("SpawnDayTime");
        tradeStockInitialized = tag.getBoolean(STOCK_INITIALIZED_TAG);
        tradeStock.clear();
        if (tag.contains(STOCK_TAG)) {
            STOCK_CODEC.parse(NbtOps.INSTANCE, tag.get(STOCK_TAG)).result().ifPresent(tradeStock::addAll);
        }
        if (tradeStockInitialized && tradeStock.isEmpty()) tradeStockInitialized = false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("SpawnDayTime", spawnDayTime);
        tag.putBoolean(STOCK_INITIALIZED_TAG, tradeStockInitialized);
        STOCK_CODEC.encodeStart(NbtOps.INSTANCE, tradeStock).result().ifPresent(stock -> tag.put(STOCK_TAG, stock));
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        if (ModUtils.isHardmode()) this.shootArrow(target, values, false);
        else this.shootBullet(target, values.damage(), values.projectileSpeed());
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        long dayTime = level().getDayTime();
        int time = LibDateUtils.getDayTime(dayTime);
        if (dayTime < spawnDayTime || dayTime - spawnDayTime >= 24000 || time >= LibDateUtils._18$00 && time < LibDateUtils._04$30) {
            if (!departing) {
                departing = true;
                NPCSpawner.INSTANCE.onNPCRemoved(this);
            }
            discard();
        }
    }

    @Override
    protected Item defenseWeapon() {
        return ModUtils.isHardmode() ? Items.BOW : GunItems.FLINTLOCK_PISTOL.get();
    }
}
