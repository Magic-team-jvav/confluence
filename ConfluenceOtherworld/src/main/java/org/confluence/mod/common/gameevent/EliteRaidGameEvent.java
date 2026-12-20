package org.confluence.mod.common.gameevent;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import org.confluence.lib.util.LibDateUtils;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.data.GamePhase;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.init.entity.MonsterEntities;
import org.confluence.mod.common.init.item.ModItems;
import org.confluence.mod.util.ModUtils;
import org.confluence.mod.util.OverworldUtils;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.wrapper.world.entity.ai.attributes.PortAttributeModifier;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public enum EliteRaidGameEvent implements GameEvent {
    INSTANCE;

    public static final ResourceKey<EliteRaidGameEvent> KEY = GameEvent.createKey(Confluence.asResource("elite_raid"));
    private static final String TEXT = "gui.confluence.elite_raid.";
    private final ServerBossEvent bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    private final Map<UUID, Set<Item>> selections = new Object2ObjectOpenHashMap<>();
    private final Map<UUID, EntityType<?>> living = new Object2ObjectOpenHashMap<>();
    private final List<List<EntityType<?>>> waves = new ObjectArrayList<>();
    private ServerLevel level;
    private EliteRaidRules requestedRules;
    private EliteRaidRules.Settlement settlement;
    private UUID leader;
    private BlockPos center;
    private boolean omen;
    private int bannerBonus;
    private int wave;
    /// 世界共享的开启次数，在游戏时间跨过 04:30 时重置。
    private long raidDay = Long.MIN_VALUE;
    private int starts;
    private int deaths;
    private int score;
    private int delay;
    private int combatTicks;
    private int stalled;
    private int absentTicks;
    @Nullable
    private UUID herald;

    /// 集结等待事件系统确认，战斗期间只统计本轮登记的敌怪。两个终态由事件系统统一结算。
    private enum Phase {
        IDLE, REQUESTED, FIGHTING, WON, LOST
    }

    private Phase phase = Phase.IDLE;
    private boolean victory;

    @Override
    public void open(MinecraftServer server) {
        level = OverworldUtils.getLevel(server);
    }

    @Override
    public void close(MinecraftServer server) {
        bar.removeAllPlayers();
        selections.clear();
        level = null;
    }

    private boolean available(ServerPlayer player) {
        if (player.level() != level || player.isSpectator() || phase != Phase.IDLE || GameEventSystem.anyInvasionStarted() || EliteRaidRules.current() == null) {
            player.sendSystemMessage(Component.translatable(TEXT + "busy"));
            return false;
        }
        if (KillBoard.INSTANCE.getDefeatedBosses().stream().noneMatch(KillBoard.INSTANCE::isDefeated)) {
            player.sendSystemMessage(Component.translatable(TEXT + "locked"));
            return false;
        }
        return true;
    }

    /// 联络员登记手持旗帜，每种最多一面，开战时再次核对背包。
    public void toggleBanner(ServerPlayer player) {
        if (!available(player)) return;
        var config = EliteRaidRules.current();
        Item held = player.getMainHandItem().getItem();
        if (!config.banners().containsKey(held)) {
            player.sendSystemMessage(Component.translatable(TEXT + "invalid"));
            return;
        }
        Set<Item> flags = selections.computeIfAbsent(player.getUUID(), id -> new ReferenceOpenHashSet<>());
        if (!flags.remove(held)) flags.add(held);
        int bonus = flags.stream().mapToInt(item -> config.banners().getOrDefault(item, 0)).sum();
        player.sendSystemMessage(Component.translatable(TEXT + "bonus", bonus));
    }

    public void request(ServerPlayer player, BlockPos rallyPoint) {
        if (!available(player)) return;
        long day = Math.floorDiv(level.getDayTime() - LibDateUtils._04$30, 24000L);
        if (raidDay != day) {
            raidDay = day;
            starts = 0;
        }
        if (starts >= 2) {
            player.sendSystemMessage(Component.translatable(TEXT + "limit"));
            return;
        }
        var rules = EliteRaidRules.current();
        leader = player.getUUID();
        center = rallyPoint;
        Set<Item> flags = selections.getOrDefault(leader, Set.of());
        if (flags.stream().anyMatch(item -> !rules.banners().containsKey(item) || player.getInventory().countItem(item) == 0)) {
            selections.remove(leader);
            player.sendSystemMessage(Component.translatable(TEXT + "invalid"));
            return;
        }
        bannerBonus = flags.stream().mapToInt(rules.banners()::get).sum();
        omen = player.hasEffect(MobEffects.BAD_OMEN);
        requestedRules = rules;
        phase = Phase.REQUESTED;
    }

    @Override
    public boolean canStart() {
        if (phase != Phase.REQUESTED) return false;
        if (GameEventSystem.anyInvasionStarted() || level.getPlayerByUUID(leader) == null) {
            phase = Phase.IDLE;
            return false;
        }
        return true;
    }

    @Override
    public void onStart() {
        selections.remove(leader);
        waves.clear();
        var progress = KillBoard.INSTANCE.getGamePhase();
        if (ModUtils.isHardmode() && !progress.isAtLeast(GamePhase.WALL_OF_FLESH))
            progress = GamePhase.WALL_OF_FLESH;
        var stage = requestedRules.stage(progress);
        waves.addAll(stage.plan(level.random));
        settlement = new EliteRaidRules.Settlement(stage.enemies(), requestedRules.rewards(), requestedRules.pointsPerCoin(), requestedRules.omenBonus());
        requestedRules = null;
        living.clear();
        wave = deaths = score = combatTicks = stalled = absentTicks = 0;
        starts++;
        delay = 53 * 20;
        phase = Phase.FIGHTING;
        var player = (ServerPlayer) level.getPlayerByUUID(leader);
        if (omen) player.removeEffect(MobEffects.BAD_OMEN);
        updateBar(player);
    }

    private void showHerald(ServerPlayer player) {
        var arch = MonsterEntities.ARCH_ILLAGER.get().create(level);
        if (arch == null) return;
        arch.moveTo(center.above(6), player.getYRot(), 0);
        arch.setNoAi(true);
        arch.setInvulnerable(true);
        if (level.addFreshEntity(arch)) herald = arch.getUUID();
    }

    private void dismissHerald() {
        if (herald != null && level.getEntity(herald) instanceof Mob mob) mob.discard();
        herald = null;
    }

    @Override
    public void tick() {
        if (phase != Phase.FIGHTING) return;
        if (!(level.getPlayerByUUID(leader) instanceof ServerPlayer player) || player.distanceToSqr(center.getCenter()) > 96 * 96) {
            if (++absentTicks >= 6000) phase = Phase.LOST;
            return;
        }
        absentTicks = 0;
        if (!player.isAlive()) return;
        if (level.getGameTime() % 20 == 0) updateBar(player);
        if (delay > 0) {
            if (wave == 0 && delay == 60) showHerald(player);
            if (--delay == 0) {
                dismissHerald();
                if (omen) {
                    var effect = Util.getRandom(List.of(MobEffects.WEAKNESS, MobEffects.MOVEMENT_SLOWDOWN, MobEffects.DIG_SLOWDOWN), level.random);
                    player.addEffect(new MobEffectInstance(effect, 400));
                }
            }
            return;
        }
        combatTicks++;
        List<EntityType<?>> pending = waves.get(wave);
        if (level.getGameTime() % 20 == 0) {
            living.entrySet().removeIf(entry -> {
                var entity = level.getEntity(entry.getKey());
                if (entity instanceof Mob mob && mob.isAlive() && mob.distanceToSqr(center.getCenter()) < 96 * 96) {
                    if (mob.getTarget() == null) mob.setTarget(player);
                    return false;
                }
                if (entity != null) entity.discard();
                pending.add(entry.getValue());
                return true;
            });
        }
        if (pending.isEmpty() && living.isEmpty()) {
            if (++wave == waves.size()) phase = Phase.WON;
            else delay = 60;
        } else if (!pending.isEmpty() && living.size() < 24 && combatTicks % 5 == 0) {
            if (spawn(pending.get(pending.size() - 1), player)) {
                pending.remove(pending.size() - 1);
                stalled = 0;
            } else if (++stalled >= 120) phase = Phase.LOST;
        }
    }

    /// 在集结点周围已加载的地表查找出生点。失败时保留本波名额，不提前计分。
    private boolean spawn(EntityType<?> type, ServerPlayer player) {
        for (int attempt = 0; attempt < 8; attempt++) {
            double angle = level.random.nextDouble() * (2 * Math.PI);
            int radius = 16 + level.random.nextInt(13);
            BlockPos column = center.offset((int) (radius * Math.cos(angle)), 0, (int) (radius * Math.sin(angle)));
            if (!LibUtils.hasChunk(level, column.getX() >> 4, column.getZ() >> 4)) continue;
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            if (!level.getWorldBorder().isWithinBounds(pos) || !level.getFluidState(pos.below()).isEmpty() || level.getBlockState(pos.below()).isAir())
                continue;
            if (!level.noCollision(type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5)))
                continue;
            if (!(type.spawn(level, pos, MobSpawnType.EVENT) instanceof Mob mob)) continue;
            mob.setTarget(player);
            if (bannerBonus > 0) {
                var boost = new PortAttributeModifier(KEY.location(), bannerBonus / 100.0, PortAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL).unwrap();
                var attack = mob.getAttribute(Attributes.ATTACK_DAMAGE);
                if (attack != null) attack.addPermanentModifier(boost);
                var health = mob.getAttribute(Attributes.MAX_HEALTH);
                if (health != null) health.addPermanentModifier(boost);
                mob.setHealth(mob.getMaxHealth());
            }
            living.put(mob.getUUID(), type);
            return true;
        }
        return false;
    }

    @Override
    public void countKilled(LivingEntity victim) {
        if (phase != Phase.FIGHTING) return;
        if (victim.getUUID().equals(leader)) {
            if (++deaths > 3) phase = Phase.LOST;
            return;
        }
        var type = living.remove(victim.getUUID());
        if (type != null) score += settlement.costs().get(type);
    }

    private int finalScore() {
        return (int) ((long) score * (100 + bannerBonus + (omen ? settlement.omenBonus() : 0)) / 100);
    }

    private void updateBar(ServerPlayer player) {
        bar.addPlayer(player);
        if (wave == 0 && delay > 0) {
            bar.setName(Component.translatable(TEXT + "ready", (delay + 19) / 20));
            bar.setProgress(1 - delay / (53 * 20F));
            return;
        }
        bar.setName(Component.translatable(TEXT + "progress", wave + 1, waves.size(), deaths, finalScore()));
        bar.setProgress((float) wave / waves.size());
    }

    @Override
    public boolean canEnd() {
        return phase == Phase.WON || phase == Phase.LOST;
    }

    @Override
    public boolean completedSuccessfully() {
        return victory;
    }

    @Override
    public void onEnd() {
        victory = phase == Phase.WON;
        phase = Phase.IDLE;
        dismissHerald();
        for (UUID id : living.keySet()) {
            if (level.getEntity(id) instanceof Mob mob) mob.discard();
        }
        living.clear();
        bar.removeAllPlayers();
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(leader);
        if (player != null) {
            if (completedSuccessfully()) {
                player.sendSystemMessage(Component.translatable(TEXT + "success", finalScore()));
                player.getInventory().placeItemBackInInventory(reward());
            } else player.sendSystemMessage(Component.translatable(TEXT + "failed"));
        }
    }

    private ItemStack reward() {
        var chest = new ItemStack(Items.CHEST);
        chest.setHoverName(Component.translatable(TEXT + "chest", finalScore()));
        var items = net.minecraft.core.NonNullList.<ItemStack>create();
        int coins = finalScore() / settlement.pointsPerCoin();
        for (var pool : settlement.rewards()) {
            if (finalScore() < pool.threshold()) continue;
            for (int i = 0; i < pool.rolls(); i++)
                items.add(Util.getRandom(pool.items(), level.random).getDefaultInstance());
        }
        while (coins > 0) {
            int count = Math.min(coins, ModItems.EMERALD_COIN.get().getDefaultMaxStackSize());
            if (items.size() == 27) playerCoins(count);
            else items.add(new ItemStack(ModItems.EMERALD_COIN.get(), count));
            coins -= count;
        }
        net.minecraft.world.ContainerHelper.saveAllItems(chest.getOrCreateTagElement("BlockEntityTag"), items);
        return chest;
    }

    private void playerCoins(int count) {
        var player = level.getServer().getPlayerList().getPlayer(leader);
        if (player != null)
            player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.EMERALD_COIN.get(), count));
    }

    @Override
    public boolean started() {
        return phase == Phase.FIGHTING || canEnd();
    }

    @Override
    public boolean forceStart() {
        return false;
    }

    @Override
    public void forceEnd() {
        if (started()) phase = Phase.LOST;
        else phase = Phase.IDLE;
    }

    @Override
    public boolean isInvasion() {
        return true;
    }

    @Override
    public ResourceKey<EliteRaidGameEvent> key() {
        return KEY;
    }

    @Override
    public void encode(CompoundTag tag) {
        tag.putLong("RaidDay", raidDay);
        tag.putInt("Starts", starts);
        if (phase != Phase.FIGHTING) return;
        tag.putUUID("Leader", leader);
        tag.putLong("Center", center.asLong());
        tag.putBoolean("Omen", omen);
        tag.putInt("Bonus", bannerBonus);
        tag.putInt("Deaths", deaths);
        tag.putInt("Score", score);
        tag.putInt("Wave", wave);
        tag.putInt("Delay", delay);
        if (herald != null) tag.putUUID("Herald", herald);
        tag.put("Rules", EliteRaidRules.Settlement.CODEC.encodeStart(NbtOps.INSTANCE, settlement).getOrThrow(false, message -> {
            throw new IllegalStateException(message);
        }));
        ListTag batches = new ListTag();
        for (var batch : waves) {
            ListTag ids = new ListTag();
            for (var type : batch)
                ids.add(StringTag.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString()));
            batches.add(ids);
        }
        tag.put("Waves", batches);
        CompoundTag active = new CompoundTag();
        living.forEach((id, type) -> active.putString(id.toString(), BuiltInRegistries.ENTITY_TYPE.getKey(type).toString()));
        tag.put("Living", active);
    }

    @Override
    public void decode(CompoundTag tag) {
        phase = Phase.IDLE;
        stalled = absentTicks = 0;
        waves.clear();
        living.clear();
        raidDay = tag.getLong("RaidDay");
        starts = tag.getInt("Starts");
        if (!tag.hasUUID("Leader")) return;
        leader = tag.getUUID("Leader");
        center = BlockPos.of(tag.getLong("Center"));
        omen = tag.getBoolean("Omen");
        bannerBonus = tag.getInt("Bonus");
        deaths = tag.getInt("Deaths");
        score = tag.getInt("Score");
        wave = tag.getInt("Wave");
        delay = tag.getInt("Delay");
        herald = tag.hasUUID("Herald") ? tag.getUUID("Herald") : null;
        settlement = EliteRaidRules.Settlement.CODEC.parse(NbtOps.INSTANCE, tag.get("Rules")).getOrThrow(false, message -> {
            throw new IllegalStateException(message);
        });
        for (Tag batch : tag.getList("Waves", Tag.TAG_LIST)) {
            List<EntityType<?>> enemies = new ObjectArrayList<>();
            for (Tag id : (ListTag) batch)
                enemies.add(BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(id.getAsString())));
            waves.add(enemies);
        }
        CompoundTag active = tag.getCompound("Living");
        for (String id : active.getAllKeys())
            living.put(UUID.fromString(id), BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(active.getString(id))));
        phase = Phase.FIGHTING;
    }
}
