package org.confluence.mod.common.event.game;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.enchanting.EnchantedBlockLootEvent;
import net.neoforged.neoforge.event.level.*;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.attachment.ChunkBrushData;
import org.confluence.mod.common.attachment.PlayerSpecialData;
import org.confluence.mod.common.block.functional.crafting.AltarBlock;
import org.confluence.mod.common.block.natural.LogBlockSet;
import org.confluence.mod.common.data.BrushData;
import org.confluence.mod.common.data.map.BlockBreakSpawns;
import org.confluence.mod.common.data.saved.MeteoriteTracker;
import org.confluence.mod.common.data.spawner.MeteoriteSpawner;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.data.spawner.SpaceSpawner;
import org.confluence.mod.common.data.spawner.TownCritterSpawner;
import org.confluence.mod.common.entity.projectile.bomb.BaseBombEntity;
import org.confluence.mod.common.gameevent.BloodMoonGameEvent;
import org.confluence.mod.common.gameevent.GoblinArmyGameEvent;
import org.confluence.mod.common.gameevent.MeteorShowerGameEvent;
import org.confluence.mod.common.gameevent.PirateInvasionGameEvent;
import org.confluence.mod.common.init.ModTags;
import org.confluence.mod.common.init.armor.ModArmorBonus;
import org.confluence.mod.common.init.block.ModBlocks;
import org.confluence.mod.common.init.entity.CreatureSpawnPlacements;
import org.confluence.mod.common.init.item.AccessoryItems;
import org.confluence.mod.common.item.axe.LucyTheAxe;
import org.confluence.mod.common.item.common.StaffOfRegrowth;
import org.confluence.mod.common.worldgen.secret_seed.BoulderWorld;
import org.confluence.mod.common.worldgen.secret_seed.NoTraps;
import org.confluence.mod.network.s2c.BrushingColorPacketS2C;
import org.confluence.mod.util.AchievementUtils;
import org.confluence.mod.util.OverworldUtils;
import org.confluence.terra_curio.util.TCUtils;

@EventBusSubscriber(modid = Confluence.MODID)
public final class LevelEvents {
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void level$PotentialSpawns(LevelEvent.PotentialSpawns event) {
        CreatureSpawnPlacements.INSTANCE.select(event);
    }

    @SubscribeEvent
    public static void explosion$Detonate(ExplosionEvent.Detonate event) {
        BaseBombEntity.itemInvulnerableToExplosion(event.getExplosion().getDirectSourceEntity(), event.getAffectedEntities());
        NoTraps.entityInvulnerableToExplosion(event.getLevel(), event.getAffectedEntities());
    }

    @SubscribeEvent
    public static void block$ToolModification(BlockEvent.BlockToolModificationEvent event) {
        if (event.getItemAbility() == ItemAbilities.AXE_STRIP) {
            BlockState originalState = event.getState();
            Block block = LogBlockSet.WRAPPED_STRIP_TABLE.get(originalState.getBlock());
            if (block != null) {
                event.setFinalState(block.defaultBlockState().trySetValue(RotatedPillarBlock.AXIS, originalState.getValue(RotatedPillarBlock.AXIS)));
            }
        }
    }

    @SubscribeEvent
    public static void blockDrops(BlockDropsEvent event) {
        ItemStack tool = event.getTool();
        Entity breaker = event.getBreaker();
        BlockState state = event.getState();
        if (breaker instanceof LivingEntity living && !tool.is(Items.SHEARS)) {
            if (state.is(ModTags.Blocks.VINES) && TCUtils.hasType(living, AccessoryItems.VINE$ROPE)) {
                event.setCanceled(true);
                Block.popResource(event.getLevel(), event.getPos(), ModBlocks.VINE_ROPE.get().asItem().getDefaultInstance());
            }
        }
        // 再生法杖/再生之斧 时运
        if (tool.is(ModTags.Items.CROP_FORTUNE) && breaker != null && (state.is(BlockTags.CROPS) || state.getBlock() instanceof CropBlock)) {
            StaffOfRegrowth.increaseDrops(breaker, tool, event.getDrops().stream().map(ItemEntity::getItem));
        }
        int experience = event.getDroppedExperience();
        if (experience >= 0 && breaker instanceof Player player) {
            event.setDroppedExperience(experience + EnchantmentHelper.processBlockExperience(
                    event.getLevel(),
                    event.getTool(),
                    ModArmorBonus.getValue(player, ModArmorBonus.FORTUNE)
            ));
        }
    }

    @SubscribeEvent
    public static void enchantedBlockLootEvent(EnchantedBlockLootEvent event) {
        if (event.getEnchantment().is(Enchantments.FORTUNE) && event.getEntity() instanceof Player player) {
            event.setEnchantmentLevel(event.getEnchantmentLevel() + ModArmorBonus.getValue(player, ModArmorBonus.FORTUNE));
        }
    }

    @SubscribeEvent
    public static void block$EntityPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getPlacedBlock().is(BlockTags.SAPLINGS)) {
            AchievementUtils.conservationist(player);
        }
    }

    @SubscribeEvent
    public static void chunkWatch$Watch(ChunkWatchEvent.Watch event) {
        ChunkPos pos = event.getPos();

        BrushData data = ChunkBrushData.of(event.getLevel()).getDataMap().get(pos);
        if (data != null && !data.colors().isEmpty()) {
            data.ensureValid(event.getLevel());
            BrushingColorPacketS2C.sendToClient(event.getPlayer(), pos, data, false);
        }

        MeteoriteTracker.INSTANCE.markUnavailable(NPCSpawner.Region.convertChunk2Region(pos));
    }

    @SubscribeEvent
    public static void block$Break(BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        BlockState state = event.getState();
        if (!PlayerSpecialData.of(player).isCouldDamageEnvironment() && state.is(ModTags.Blocks.ENVIRONMENTAL_PRESERVATION)) {
            event.setCanceled(true);
            return;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            if (AltarBlock.hurtPlayerIfBrokenNotAllowed(serverPlayer, state)) {
                event.setCanceled(true);
                return;
            }

            BlockPos pos = event.getPos();
            NoTraps.dropPoweredCreeperWhenLeavesDestroy(serverPlayer, state, pos);
            BoulderWorld.createBoulderWhenBlockDestroy(serverPlayer, state, pos);
            BlockBreakSpawns.spawn(serverPlayer.serverLevel(), pos, state);
            LucyTheAxe.onDestroyBlock(serverPlayer, state);
        }
    }

    @SubscribeEvent
    public static void farmlandTrample(BlockEvent.FarmlandTrampleEvent event) {
        if (event.getEntity() instanceof Player player && !PlayerSpecialData.of(player).isCouldDamageEnvironment()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void modifyCustomSpawners(ModifyCustomSpawnersEvent event) {
        event.addCustomSpawner(new TownCritterSpawner());
        if (event.getLevel().dimension() == OverworldUtils.dimension()) {
            event.addCustomSpawner(BloodMoonGameEvent.INSTANCE.spawner);
            event.addCustomSpawner(GoblinArmyGameEvent.INSTANCE.spawner);
            if (Confluence.UNRELEASED_EVENTS) {
                event.addCustomSpawner(PirateInvasionGameEvent.INSTANCE.spawner);
            }
            event.addCustomSpawner(MeteorShowerGameEvent.INSTANCE.spawner);
            event.addCustomSpawner(new SpaceSpawner("space_harpy", 22, 36, 8));
            event.addCustomSpawner(new SpaceSpawner("space_wyvern", 22, 36, 6));
            event.addCustomSpawner(new MeteoriteSpawner());
        }
    }
}
