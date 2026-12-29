package org.confluence.mod.client.event;

import com.cooobird.datatip.internal.variable.VariableRegistry;
import com.google.common.collect.Iterables;
import com.google.common.collect.Streams;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.RecipeBookCategories;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.blockentity.SignRenderer;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.SpiderRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.DefaultedMappedRegistry;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.confluence.lib.api.animation.first_person.use_third_person_animation.FirstPersonHandConfig;
import org.confluence.lib.api.animation.third_person.AddPlayerGeoModelEvent;
import org.confluence.lib.api.animation.third_person.PlayerGeoAnimatable;
import org.confluence.lib.client.render.item.SimpleClientItemExtensions;
import org.confluence.lib.common.item.ColoredItem;
import org.confluence.mod.Confluence;
import org.confluence.mod.ModStartupConfigs;
import org.confluence.mod.api.event.bestiary.RegisterCustomBestiaryEntryRendererEvent;
import org.confluence.mod.client.ModClientConfigs;
import org.confluence.mod.client.effect.*;
import org.confluence.mod.client.effect.biome.ClientBiomeEffectSystem;
import org.confluence.mod.client.effect.connected.CustomBlockModels;
import org.confluence.mod.client.effect.connected.ModConnectives;
import org.confluence.mod.client.effect.connected.ModelSwapper;
import org.confluence.mod.client.effect.connected.StitchedSprite;
import org.confluence.mod.client.effect.particle.*;
import org.confluence.mod.client.effect.textures.GrayBlockModelSwapper;
import org.confluence.mod.client.effect.textures.GraySpriteShifterEntry;
import org.confluence.mod.client.effect.voidsea.VoidSeaFilterRenderer;
import org.confluence.mod.client.effect.voidsea.VoidSeaRenderSettings;
import org.confluence.mod.client.effect.voidsea.VoidSeaRenderer;
import org.confluence.mod.client.gameevent.GoblinArmyProgressRenderer;
import org.confluence.mod.client.gui.container.*;
import org.confluence.mod.client.gui.container.npc_screen.NPCReforgeScreen;
import org.confluence.mod.client.gui.container.npc_screen.NPCTradeItemOutline;
import org.confluence.mod.client.gui.container.npc_screen.NPCTradeScreens;
import org.confluence.mod.client.gui.hud.*;
import org.confluence.mod.client.handler.SwordProjectileVisualHandler;
import org.confluence.mod.client.handler.WormholeHandlerClient;
import org.confluence.mod.client.handler.bestiary.ClientBestiary;
import org.confluence.mod.client.handler.soulcerer.ClientSoulHandler;
import org.confluence.mod.client.model.ChainModelRegister;
import org.confluence.mod.client.model.WhipModelRegister;
import org.confluence.mod.client.model.block.*;
import org.confluence.mod.client.model.entity.*;
import org.confluence.mod.client.model.entity.bomb.*;
import org.confluence.mod.client.model.entity.fishing.BaseFishingHookModel;
import org.confluence.mod.client.model.entity.fishing.BloodyFishingHookModel;
import org.confluence.mod.client.model.entity.fishing.GlowingFishingHookModel;
import org.confluence.mod.client.model.entity.fishing.HotlineFishingHookModel;
import org.confluence.mod.client.model.entity.hook.BaseHookModel;
import org.confluence.mod.client.model.entity.projectile.*;
import org.confluence.mod.client.model.entity.summon.TerraprismaModel;
import org.confluence.mod.client.model.item.SparklingExplorerMapModel;
import org.confluence.mod.client.renderer.accessory.AccessoryRenderers;
import org.confluence.mod.client.renderer.block.*;
import org.confluence.mod.client.renderer.entity.*;
import org.confluence.mod.client.renderer.entity.BatRenderer;
import org.confluence.mod.client.renderer.entity.bestiary.BestiaryEntryDisplayRenderer;
import org.confluence.mod.client.renderer.entity.bestiary.SlimeZombieRenderer;
import org.confluence.mod.client.renderer.entity.bullet.BulletRenderer;
import org.confluence.mod.client.renderer.entity.fishing.BaseFishingHookRenderer;
import org.confluence.mod.client.renderer.entity.fishing.BloodyFishingHookRenderer;
import org.confluence.mod.client.renderer.entity.fishing.GlowingFishingHookRenderer;
import org.confluence.mod.client.renderer.entity.fishing.HotlineFishingHookRenderer;
import org.confluence.mod.client.renderer.entity.flail.BaseFlailRenderer;
import org.confluence.mod.client.renderer.entity.hook.BaseHookRenderer;
import org.confluence.mod.client.renderer.entity.hook.HookGeoRenderer;
import org.confluence.mod.client.renderer.entity.projectile.*;
import org.confluence.mod.client.renderer.entity.projectile.bomb.*;
import org.confluence.mod.client.renderer.entity.projectile.sword.NightEdgeProjectileRenderer;
import org.confluence.mod.client.renderer.entity.projectile.sword.SwordProjectileRenderer;
import org.confluence.mod.client.renderer.entity.slime.GeoSlimeRenderer;
import org.confluence.mod.client.renderer.entity.slime.KingSlimeRenderer;
import org.confluence.mod.client.renderer.entity.slime.QueenSlimeRenderer;
import org.confluence.mod.client.renderer.entity.slime.SlimeRenderer;
import org.confluence.mod.client.renderer.entity.yoyo.CthulhuEyeProjectileRenderer;
import org.confluence.mod.client.renderer.entity.yoyo.TerrarianProjectileRenderer;
import org.confluence.mod.client.renderer.entity.yoyo.YoyoRenderer;
import org.confluence.mod.client.renderer.item.*;
import org.confluence.mod.client.renderer.tooltip.AltImageTooltip;
import org.confluence.mod.client.renderer.tooltip.ClientRepeaterContentsTooltip;
import org.confluence.mod.client.renderer.tooltip.NoopTooltip;
import org.confluence.mod.client.summoner.AttachmentEntityRenderDispatcher;
import org.confluence.mod.client.summoner.WholeModelTransparency;
import org.confluence.mod.client.summoner.renderer.layer.BirdNestLayer;
import org.confluence.mod.client.summoner.renderer.minion.*;
import org.confluence.mod.client.summoner.renderer.projectile.*;
import org.confluence.mod.common.block.functional.BasePylonBlock;
import org.confluence.mod.common.block.functional.SafeBlock;
import org.confluence.mod.common.block.functional.boulder.GeoBoulderBlock;
import org.confluence.mod.common.block.functional.crafting.CookingPotBlock;
import org.confluence.mod.common.block.natural.CompositeDecorationBlock;
import org.confluence.mod.common.data.LucyTheAxeDialogCategory;
import org.confluence.mod.common.entity.animal.Fairy;
import org.confluence.mod.common.entity.boss.EmpressOfLight;
import org.confluence.mod.common.entity.boss.EyeOfCthulhu;
import org.confluence.mod.common.entity.minecart.BaseMinecartEntity;
import org.confluence.mod.common.entity.monster.*;
import org.confluence.mod.common.entity.monster.slime.SpikedSlime;
import org.confluence.mod.common.entity.npc.TownSlimeNPC;
import org.confluence.mod.common.entity.projectile.MonsterLaser;
import org.confluence.mod.common.entity.projectile.sword.BeeKeeperProjectile;
import org.confluence.mod.common.init.*;
import org.confluence.mod.common.init.block.*;
import org.confluence.mod.common.init.entity.*;
import org.confluence.mod.common.init.item.*;
import org.confluence.mod.common.item.common.BaseDyeItem;
import org.confluence.mod.common.item.common.GlowstickItem;
import org.confluence.mod.common.item.crossbow.BaseTerraRepeaterItem;
import org.confluence.mod.common.item.mount.RollerSkatesItem;
import org.confluence.mod.common.item.paint.PaintItem;
import org.confluence.mod.common.item.sword.BasePhasebladeItem;
import org.confluence.mod.common.item.tooltipcomponent.AltImageComponent;
import org.confluence.mod.common.item.tooltipcomponent.RepeaterComponent;
import org.confluence.mod.common.summoner.projectile.Zenith;
import org.confluence.mod.integration.appleskin.AppleskinHelper;
import org.confluence.mod.integration.create.ponder.PonderHelper;
import org.confluence.mod.integration.opallight.OpalLightIntegration;
import org.confluence.mod.integration.prism_lib.PrismLibHelper;
import org.confluence.mod.util.ClientUtils;
import org.confluence.terra_curio.client.renderer.entity.BeeProjectileRenderer;
import org.jetbrains.annotations.Nullable;
import org.mesdag.particlestorm.api.geckolib.RegisterLocatorPreTransformerEvent;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

import java.io.IOException;
import java.util.*;

import static org.confluence.mod.client.event.ModClientSetups.VOID_B;
import static org.confluence.mod.common.init.entity.ModEntities.*;

@EventBusSubscriber(value = Dist.CLIENT, modid = Confluence.MODID)
public final class ModClientEvents {
    @SubscribeEvent
    public static void fmlClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ModDynamicLights.register();
            OpalLightIntegration.register();
            ModClientSetups.registerBowProperties();
            ModClientSetups.registerFishingPoleProperties();
            ArrowInBowRenderer.initAdaptionMap();
            SwordProjectileVisualHandler.install();

            ModClientSetups.registerItemProperties();
            ModClientSetups.setRenderLayers();

            PonderHelper.registerPlugin();
            AppleskinHelper.addListeners();

            ClientBestiary.getInstance().registerCustomFilter();

            VariableRegistry.register("confluence_book_descriptions", ClientUtils::enchantmentBookDescriptions);
            ClientBiomeEffectSystem.registerEffects();
            AccessoryRenderers.register();

            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.FINCH.get(), new FinchRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.HORNET.get(), new HornetRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.HORNET_STINGER.get(), new HornetStingerRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.IRON_GOLEM.get(), new org.confluence.mod.client.summoner.renderer.minion.IronGolemRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.SCULK_WISP.get(), new SculkWispRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.IMP.get(), new ImpRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.VEX_TOTEM.get(), new VexTotemRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.IMP_FIREBALL.get(), new ImpFireballRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.DEADLY_SPHERE.get(), new DeadlySphereRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.SANGUINE_BAT.get(), new SanguineBatRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.ENCHANTED_THROWING_KNIVES.get(), new EnchantedThrowingKnivesRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.TERRAPRISMA.get(), new TerraprismaRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.SLIME.get(), new SlimeMinionRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.SNOW_FLINX.get(), new SnowFlinxRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.VAMPIRE_FROG.get(), new VampireFrogRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.DESERT_TIGER.get(), new DesertTigerRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.SPIDER.get(), new org.confluence.mod.client.summoner.renderer.minion.SpiderRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.MINI_DESTROYER.get(), new MiniDestroyerRenderer<>());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.MINI_PROBE.get(), new MiniDestroyerRenderer<>());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.DESTRUCTION_OMEN.get(), new DestructionOmenRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.PROBE_LASER.get(), new ProbeLaserRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.RUIN_RELIC.get(), new RuinRelicRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.EYE_LASER_TURRET.get(), new EyeLaserTurretRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.EYE_FIREBALL.get(), new EyeFireballRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.ZENITH.get(), new ZenithRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.TWINS.get(), new TwinsRenderer());
            AttachmentEntityRenderDispatcher.register(ModAttachmentEntityTypes.LASER.get(), new LaserRenderer());
        });
    }

    @SubscribeEvent
    public static void modConfig$Loading(ModConfigEvent.Loading event) {
        if (event.getConfig().getType() == ModConfig.Type.CLIENT && Confluence.MODID.equals(event.getConfig().getModId())) {
            ModClientConfigs.onLoad();
        }
    }

    @SubscribeEvent
    public static void modConfig$Reloading(ModConfigEvent.Reloading event) {
        if (event.getConfig().getType() == ModConfig.Type.CLIENT && Confluence.MODID.equals(event.getConfig().getModId())) {
            ModClientConfigs.onLoad();
        }
    }

    @SubscribeEvent
    public static void registerMenuScreens(RegisterMenuScreensEvent event) {
        /// block
        event.register(ModMenuTypes.SKY_MILL.get(), SkyMillScreen::new);
        event.register(ModMenuTypes.HEAVY_WORK_BENCH.get(), HeavyWorkBenchScreen::new);
        event.register(ModMenuTypes.HELLFORGE.get(), HellforgeScreen::new);
        event.register(ModMenuTypes.FLETCHING_TABLE.get(), FletchingTableScreen::new);
        event.register(ModMenuTypes.ALCHEMY_TABLE.get(), AlchemyTableScreen::new);
        event.register(ModMenuTypes.BREWING_VIAL.get(), BrewingVialScreen::new);
        event.register(ModMenuTypes.EXTRA_INVENTORY.get(), ExtraInventoryScreen::new);
        event.register(ModMenuTypes.COOKING_POT.get(), CookingPotScreen::new);
        event.register(ModMenuTypes.SAWMILL.get(), SawmillScreen::new);
        event.register(ModMenuTypes.SOLIDIFIER.get(), SolidifierScreen::new);
        event.register(ModMenuTypes.CRYSTAL_BALL.get(), CrystalBallScreen::new);
        event.register(ModMenuTypes.HARDMODE_ANVIL.get(), HardmodeAnvilScreen::new);
        event.register(ModMenuTypes.HARDMODE_FORGE.get(), HardmodeForgeScreen::new);
        event.register(ModMenuTypes.LOOM.get(), LoomScreen::new);
        event.register(ModMenuTypes.DYE_VAT.get(), DyeVatScreen::new);
        event.register(ModMenuTypes.DYE_MIX.get(), DyeMixScreen::new);
        event.register(ModMenuTypes.PIGGY_BANK.get(), PiggyBankScreen::new);
        event.register(ModMenuTypes.VOID_VAULT.get(), VoidVaultScreen::new);
        /// npc
        event.register(ModMenuTypes.NPC_TRADE.get(), NPCTradeScreens::create);
        event.register(ModMenuTypes.REFORGE_MENU.get(), NPCReforgeScreen::new);
    }

    @SubscribeEvent
    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.CAMERA_OVERLAYS, Confluence.asResource("void_sea_filter"), VoidSeaFilterRenderer::renderFilter);
        ResourceLocation repeaterHud = Confluence.asResource("repeater_hud");
        event.registerAbove(VanillaGuiLayers.CROSSHAIR, repeaterHud, new RepeaterHud());
        event.registerAbove(repeaterHud, Confluence.asResource("hit_marker"), new HitMarkerHud());
        ResourceLocation healthHud = Confluence.asResource("health_hud");
        event.registerBelow(VanillaGuiLayers.ARMOR_LEVEL, healthHud, new TerraStyleHealthHud());
        ResourceLocation armorHud = Confluence.asResource("armor_hud");
        event.registerAbove(healthHud, armorHud, new TerraStyleArmorHud());
        ResourceLocation manaHud = Confluence.asResource("mana_hud");
        event.registerAbove(VanillaGuiLayers.FOOD_LEVEL, manaHud, new TerraStyleManaHud());
        ResourceLocation foodHud = Confluence.asResource("food_hud");
        event.registerBelow(manaHud, foodHud, new TerraStyleFoodHud());

        event.registerBelow(VanillaGuiLayers.BOSS_OVERLAY, Confluence.asResource("goblin_army"), new GoblinArmyProgressRenderer());

        event.registerAbove(VanillaGuiLayers.SUBTITLE_OVERLAY, Confluence.asResource("card_horizontal_l_hud"), ClientSoulHandler.CARD_HORIZONTAL_L_HUD_INSTANCE);
        event.registerAbove(VanillaGuiLayers.SUBTITLE_OVERLAY, Confluence.asResource("card_horizontal_r_hud"), ClientSoulHandler.CARD_HORIZONTAL_R_HUD_INSTANCE);
        event.registerBelow(VanillaGuiLayers.HOTBAR, Confluence.asResource("roulette_wheel_small_hud"), ClientSoulHandler.ROULETTE_WHEEL_SMALL_HUD_INSTANCE);
        event.registerBelow(VanillaGuiLayers.HOTBAR, Confluence.asResource("current_selected_skill_hud"), ClientSoulHandler.CURRENT_SELECTED_SKILL_HUD_INSTANCE);
        event.registerBelowAll(Confluence.asResource("spelunker"), SpelunkerHelper::renderOverlay);
        event.registerAbove(VanillaGuiLayers.SUBTITLE_OVERLAY, Confluence.asResource("roulette_wheel_big_hud"), ClientSoulHandler.ROULETTE_WHEEL_BIG_HUD_INSTANCE);
        ClientSoulHandler.initSoulSkills();
    }

    @SubscribeEvent
    public static void entityRenderers$RegisterEntityLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(BaseBombEntityModel.LAYER_LOCATION, BaseBombEntityModel::createBodyLayer);
        event.registerLayerDefinition(BouncyBombEntityModel.LAYER_LOCATION, BouncyBombEntityModel::createBodyLayer);
        event.registerLayerDefinition(ScarabBombEntityModel.LAYER_LOCATION, ScarabBombEntityModel::createBodyLayer);
        event.registerLayerDefinition(StickyBombEntityModel.LAYER_LOCATION, StickyBombEntityModel::createBodyLayer);
        event.registerLayerDefinition(BombFishEntityModel.LAYER_LOCATION, BombFishEntityModel::createBodyLayer);
        event.registerLayerDefinition(DirtBombEntityModel.LAYER_LOCATION, DirtBombEntityModel::createBodyLayer);
        event.registerLayerDefinition(StickyDirtBombEntityModel.LAYER_LOCATION, StickyDirtBombEntityModel::createBodyLayer);
        event.registerLayerDefinition(BaseDynamiteEntityModel.LAYER_LOCATION, BaseDynamiteEntityModel::createBodyLayer);
        event.registerLayerDefinition(StickyDynamiteEntityModel.LAYER_LOCATION, StickyDynamiteEntityModel::createBodyLayer);
        event.registerLayerDefinition(BouncyDynamiteEntityModel.LAYER_LOCATION, BouncyDynamiteEntityModel::createBodyLayer);
        event.registerLayerDefinition(BaseGrenadeEntityModel.LAYER_LOCATION, BaseGrenadeEntityModel::createBodyLayer);
        event.registerLayerDefinition(DryBombEntityModel.LAYER_LOCATION, DryBombEntityModel::createBodyLayer);
        event.registerLayerDefinition(WetBombEntityModel.LAYER_LOCATION, WetBombEntityModel::createBodyLayer);
        event.registerLayerDefinition(LavaBombEntityModel.LAYER_LOCATION, LavaBombEntityModel::createBodyLayer);
        event.registerLayerDefinition(HoneyBombEntityModel.LAYER_LOCATION, HoneyBombEntityModel::createBodyLayer);
        event.registerLayerDefinition(StickyGrenadeEntityModel.LAYER_LOCATION, StickyGrenadeEntityModel::createBodyLayer);
        event.registerLayerDefinition(BouncyGrenadeEntityModel.LAYER_LOCATION, BouncyGrenadeEntityModel::createBodyLayer);
        event.registerLayerDefinition(BeenadeEntityModel.LAYER_LOCATION, BeenadeEntityModel::createBodyLayer);
        event.registerLayerDefinition(TitaniumShardsProjectileModel.LAYER_LOCATION, TitaniumShardsProjectileModel::createBodyLayer);
        event.registerLayerDefinition(CannonballModel.LAYER_LOCATION, CannonballModel::createBodyLayer);
        event.registerLayerDefinition(HarpyFeatherProjectileModel.LAYER_LOCATION, HarpyFeatherProjectileModel::createBodyLayer);
        event.registerLayerDefinition(HornetStingerProjectileModel.LAYER_LOCATION, HornetStingerProjectileModel::createBodyLayer);
        event.registerLayerDefinition(BeeProjectileModel.LAYER_LOCATION, BeeProjectileModel::createBodyLayer);

        event.registerLayerDefinition(BaseFishingHookModel.WOOD, BaseFishingHookModel::createWoodLayer);
        event.registerLayerDefinition(BaseFishingHookModel.REINFORCED, BaseFishingHookModel::createReinforcedLayer);
        event.registerLayerDefinition(BaseFishingHookModel.FISHER_OF_SOULS, BaseFishingHookModel::createFisherOfSoulsLayer);
        event.registerLayerDefinition(BaseFishingHookModel.FLESHCATCHER, BaseFishingHookModel::createFleshcatcherLayer);
        event.registerLayerDefinition(BaseFishingHookModel.SCARAB, BaseFishingHookModel::createScarabLayer);
        event.registerLayerDefinition(BloodyFishingHookModel.LAYER_LOCATION, BloodyFishingHookModel::createBodyLayer);
        event.registerLayerDefinition(BaseFishingHookModel.FIBERGLASS, BaseFishingHookModel::createFiberglassLayer);
        event.registerLayerDefinition(BaseFishingHookModel.MECHANICS, BaseFishingHookModel::createMechanicsLayer);
        event.registerLayerDefinition(BaseFishingHookModel.SITTING_DUCKS, BaseFishingHookModel::createSittingDucksLayer);
        event.registerLayerDefinition(HotlineFishingHookModel.LAYER_LOCATION, HotlineFishingHookModel::createBodyLayer);
        event.registerLayerDefinition(BaseFishingHookModel.GOLDEN, BaseFishingHookModel::createGoldenLayer);
        event.registerLayerDefinition(GlowingFishingHookModel.MOSS, GlowingFishingHookModel::createMossLayer);
        event.registerLayerDefinition(GlowingFishingHookModel.COMMON, GlowingFishingHookModel::createCommonLayer);
        event.registerLayerDefinition(GlowingFishingHookModel.GLOWING, GlowingFishingHookModel::createGlowingLayer);

        event.registerLayerDefinition(IceBladeSwordProjectileModel.LAYER_LOCATION, IceBladeSwordProjectileModel::createBodyLayer);
        event.registerLayerDefinition(EnchantedSwordProjectileModel.LAYER_LOCATION, EnchantedSwordProjectileModel::createBodyLayer);
        event.registerLayerDefinition(ShurikenProjectileModel.LAYER_LOCATION, ShurikenProjectileModel::createBodyLayer);
        event.registerLayerDefinition(ThrownKniveProjectileModel.LAYER_LOCATION, ThrownKniveProjectileModel::createBodyLayer);
        event.registerLayerDefinition(BoneThrownKnivesProjectileModel.LAYER_LOCATION, BoneThrownKnivesProjectileModel::createBodyLayer);
        event.registerLayerDefinition(DungeonDemonBoneProjectileModel.LAYER_LOCATION, DungeonDemonBoneProjectileModel::createBodyLayer);
        event.registerLayerDefinition(FrostDaggerfishProjectileModel.LAYER_LOCATION, FrostDaggerfishProjectileModel::createBodyLayer);
        event.registerLayerDefinition(VilethronProjectileModel.LAYER_LOCATION, VilethronProjectileModel::createBodyLayer);
        event.registerLayerDefinition(DemonScytheProjectileModel.LAYER_LOCATION, DemonScytheProjectileModel::createBodyLayer);
        event.registerLayerDefinition(SpikyBallProjectileModel.LAYER_LOCATION, SpikyBallProjectileModel::createBodyLayer);
        event.registerLayerDefinition(HurtnadoProjectileModel.LAYER_LOCATION, HurtnadoProjectileModel::createBodyLayer);
        event.registerLayerDefinition(RollingCactusSpikeModel.LAYER_LOCATION, RollingCactusSpikeModel::createBodyLayer);
        event.registerLayerDefinition(RainProjectileModel.LAYER_LOCATION, RainProjectileModel::createBodyLayer);
        event.registerLayerDefinition(SkullProjectileModel.LAYER_LOCATION, SkullProjectileModel::createBodyLayer);
        event.registerLayerDefinition(SpearProjectileModels.STORM, SpearProjectileModels::createSpearLayer);
        event.registerLayerDefinition(SpearProjectileModels.NORTH_POLE, SpearProjectileModels::createSpearLayer);

        event.registerLayerDefinition(BaseHookModel.LAYER_LOCATION, BaseHookModel::createBodyLayer);

        event.registerLayerDefinition(WeatherVaneBlockModel.LAYER_LOCATION, WeatherVaneBlockModel::createBodyLayer);

        event.registerLayerDefinition(RainbowSheepModel.LAYER_LOCATION, RainbowSheepModel::createBodyLayer);
        event.registerLayerDefinition(RainbowSheepFurModel.LAYER_LOCATION, RainbowSheepFurModel::createFurLayer);

        event.registerLayerDefinition(BaseSlimeModel.INNER_LAYER, BaseSlimeModel::createInnerBodyLayer);
        event.registerLayerDefinition(BaseSlimeModel.OUTER_LAYER, BaseSlimeModel::createOuterBodyLayer);
        event.registerLayerDefinition(SlimeSpikeProjectileModel.LAYER_LOCATION, SlimeSpikeProjectileModel::createBodyLayer);
        event.registerLayerDefinition(CrystalSpikeProjectileModel.LAYER_LOCATION, CrystalSpikeProjectileModel::createBodyLayer);
        event.registerLayerDefinition(TerraprismaModel.LAYER_LOCATION, TerraprismaModel::createBodyLayer);
        event.registerLayerDefinition(FireworksRocketModel.LAYER_LOCATION, FireworksRocketModel::createBodyLayer);
        event.registerLayerDefinition(PetrifiedPlayerLayer.WIDE, () -> PetrifiedPlayerLayer.createLayer(false));
        event.registerLayerDefinition(PetrifiedPlayerLayer.SLIM, () -> PetrifiedPlayerLayer.createLayer(true));
    }

    @SubscribeEvent
    public static void entityRenderers$RegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EMPTY_ENTITY.get(), EmptyEntityRenderer::new); // 牢枕专用
        event.registerEntityRenderer(SEABED_WATER_COLUMN.get(), InvisibleEntityRenderer::new); // 海床崩裂者水柱
        event.registerEntityRenderer(OPAL_STAFF_PROJECTILE.get(), InvisibleEntityRenderer::new); // 欧泊法杖洪流弹幕
        event.registerEntityRenderer(ICHOR_STREAM.get(), InvisibleEntityRenderer::new); // 舌锋剑灵液流
        event.registerEntityRenderer(MURAMASA_SLASH.get(), InvisibleEntityRenderer::new); // 村正刀光
        event.registerEntityRenderer(CHESTER.get(), context -> new GeoNormalRenderer<>(context, new ExplicitGeoModel<>(Confluence.asResource("geo/entity/summon/chester.geo.json"), Confluence.asResource("textures/entity/summon/chester.png"), Confluence.asResource("animations/entity/summon/chester.animation.json"))));
        event.registerEntityRenderer(FLYING_PIGGY_BANK.get(), context -> new GeoNormalRenderer<>(context, new ExplicitGeoModel<>(Confluence.asResource("geo/entity/summon/piggy_bank.geo.json"), Confluence.asResource("textures/entity/summon/piggy_bank.png"), Confluence.asResource("animations/entity/summon/piggy_bank.animation.json"))));
        event.registerEntityRenderer(RIDEABLE_SLIME.get(), MountGeoRenderer::slime);
        event.registerEntityRenderer(RIDEABLE_BEE.get(), context -> new MountGeoRenderer<>(context, new ExplicitGeoModel<>(Confluence.asResource("geo/entity/rideable/rideable_bee.geo.json"), Confluence.asResource("textures/entity/rideable/rideable_bee.png"), Confluence.asResource("animations/entity/rideable/rideable_bee.animation.json"))).withScale(1.15F).setShadowRadius(0.35F));
        event.registerEntityRenderer(MonsterEntities.VULTURE.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.VULTURE.getId())));
        event.registerEntityRenderer(MonsterEntities.CLOWN.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.CLOWN.getId())));
        event.registerEntityRenderer(MonsterEntities.SKELETON_ARCHER.get(), c -> new VanillaHumanoidRenderer<>(c, VanillaHumanoidGeoModel.ranged(c, MonsterEntities.SKELETON_ARCHER.getId()), "LeftArm", "RightArm"));
        event.registerEntityRenderer(MonsterEntities.FLOATY_GROSS.get(), FloatyGrossRenderer::new);
        event.registerEntityRenderer(MonsterEntities.MOTH.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.MOTH.getId())));
        event.registerEntityRenderer(MonsterEntities.ANOMURA_FUNGUS.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.ANOMURA_FUNGUS.getId())));
        event.registerEntityRenderer(MonsterEntities.ICHOR_STICKER.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.ICHOR_STICKER.getId())));
        event.registerEntityRenderer(MonsterEntities.GIANT_CURSED_SKULL.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.GIANT_CURSED_SKULL.getId())));
        event.registerEntityRenderer(MonsterEntities.RUSTY_ARMORED_BONES_AXE.get(), c -> new GeoNormalRenderer<>(c, VanillaHumanoidGeoModel.standalone(c, MonsterEntities.RUSTY_ARMORED_BONES_AXE.getId().withPrefix("geo/entity/").withSuffix(".geo.json"), MonsterEntities.RUSTY_ARMORED_BONES_AXE.getId().withPrefix("textures/entity/monster/").withSuffix(".png"))));
        event.registerEntityRenderer(MonsterEntities.RUSTY_ARMORED_BONES_FLAIL.get(), c -> new GeoNormalRenderer<>(c, VanillaHumanoidGeoModel.standalone(c, MonsterEntities.RUSTY_ARMORED_BONES_FLAIL.getId().withPrefix("geo/entity/").withSuffix(".geo.json"), MonsterEntities.RUSTY_ARMORED_BONES_FLAIL.getId().withPrefix("textures/entity/monster/").withSuffix(".png"))));
        event.registerEntityRenderer(MonsterEntities.RUSTY_ARMORED_BONES_SWORD.get(), c -> new GeoNormalRenderer<>(c, VanillaHumanoidGeoModel.standalone(c, MonsterEntities.RUSTY_ARMORED_BONES_SWORD.getId().withPrefix("geo/entity/").withSuffix(".geo.json"), MonsterEntities.RUSTY_ARMORED_BONES_SWORD.getId().withPrefix("textures/entity/monster/").withSuffix(".png"))));
        event.registerEntityRenderer(MonsterEntities.RUSTY_ARMORED_BONES_SWORD_NO_ARMOR.get(), c -> new GeoNormalRenderer<>(c, VanillaHumanoidGeoModel.standalone(c, MonsterEntities.RUSTY_ARMORED_BONES_SWORD_NO_ARMOR.getId().withPrefix("geo/entity/").withSuffix(".geo.json"), MonsterEntities.RUSTY_ARMORED_BONES_SWORD_NO_ARMOR.getId().withPrefix("textures/entity/monster/").withSuffix(".png"))));
        event.registerEntityRenderer(MonsterEntities.BLUE_ARMORED_BONES.get(), c -> new GeoNormalRenderer<>(c, VanillaHumanoidGeoModel.standalone(c, MonsterEntities.BLUE_ARMORED_BONES.getId().withPrefix("geo/entity/").withSuffix(".geo.json"), MonsterEntities.BLUE_ARMORED_BONES.getId().withPrefix("textures/entity/monster/").withSuffix(".png"))));
        event.registerEntityRenderer(MonsterEntities.BLUE_ARMORED_BONES_MACE.get(), c -> new GeoNormalRenderer<>(c, VanillaHumanoidGeoModel.standalone(c, MonsterEntities.BLUE_ARMORED_BONES_MACE.getId().withPrefix("geo/entity/").withSuffix(".geo.json"), MonsterEntities.BLUE_ARMORED_BONES_MACE.getId().withPrefix("textures/entity/monster/").withSuffix(".png"))));
        event.registerEntityRenderer(MonsterEntities.BLUE_ARMORED_BONES_NO_PANTS.get(), c -> new GeoNormalRenderer<>(c, VanillaHumanoidGeoModel.standalone(c, MonsterEntities.BLUE_ARMORED_BONES_NO_PANTS.getId().withPrefix("geo/entity/").withSuffix(".geo.json"), MonsterEntities.BLUE_ARMORED_BONES_NO_PANTS.getId().withPrefix("textures/entity/monster/").withSuffix(".png"))));
        event.registerEntityRenderer(MonsterEntities.BLUE_ARMORED_BONES_SWORD.get(), c -> new GeoNormalRenderer<>(c, VanillaHumanoidGeoModel.standalone(c, MonsterEntities.BLUE_ARMORED_BONES_SWORD.getId().withPrefix("geo/entity/").withSuffix(".geo.json"), MonsterEntities.BLUE_ARMORED_BONES_SWORD.getId().withPrefix("textures/entity/monster/").withSuffix(".png"))));
        event.registerEntityRenderer(MonsterEntities.HELL_ARMORED_BONES.get(), c -> new GeoNormalRenderer<>(c, VanillaHumanoidGeoModel.standalone(c, MonsterEntities.HELL_ARMORED_BONES.getId().withPrefix("geo/entity/").withSuffix(".geo.json"), MonsterEntities.HELL_ARMORED_BONES.getId().withPrefix("textures/entity/monster/").withSuffix(".png"))));
        event.registerEntityRenderer(MonsterEntities.HELL_ARMORED_BONES_SPIKE_SHIELD.get(), c -> new GeoNormalRenderer<>(c, VanillaHumanoidGeoModel.standalone(c, MonsterEntities.HELL_ARMORED_BONES_SPIKE_SHIELD.getId().withPrefix("geo/entity/").withSuffix(".geo.json"), MonsterEntities.HELL_ARMORED_BONES_SPIKE_SHIELD.getId().withPrefix("textures/entity/monster/").withSuffix(".png"))));
        event.registerEntityRenderer(MonsterEntities.HELL_ARMORED_BONES_MACE.get(), c -> new GeoNormalRenderer<>(c, VanillaHumanoidGeoModel.standalone(c, MonsterEntities.HELL_ARMORED_BONES_MACE.getId().withPrefix("geo/entity/").withSuffix(".geo.json"), MonsterEntities.HELL_ARMORED_BONES_MACE.getId().withPrefix("textures/entity/monster/").withSuffix(".png"))));
        event.registerEntityRenderer(MonsterEntities.HELL_ARMORED_BONES_SWORD.get(), c -> new GeoNormalRenderer<>(c, VanillaHumanoidGeoModel.standalone(c, MonsterEntities.HELL_ARMORED_BONES_SWORD.getId().withPrefix("geo/entity/").withSuffix(".geo.json"), MonsterEntities.HELL_ARMORED_BONES_SWORD.getId().withPrefix("textures/entity/monster/").withSuffix(".png"))));
        event.registerEntityRenderer(MonsterEntities.RAGGED_CASTER.get(), c -> new GeoNormalRenderer<>(c, new GeoNormalModel<>(MonsterEntities.RAGGED_CASTER.getId())));
        event.registerEntityRenderer(MonsterEntities.RAGGED_CASTER_OPEN_COAT.get(), c -> new GeoNormalRenderer<>(c, new GeoNormalModel<>(MonsterEntities.RAGGED_CASTER_OPEN_COAT.getId())));
        event.registerEntityRenderer(MonsterEntities.NECROMANCER.get(), c -> new GeoNormalRenderer<>(c, new GeoNormalModel<>(MonsterEntities.NECROMANCER.getId())));
        event.registerEntityRenderer(MonsterEntities.NECROMANCER_ARMORED.get(), c -> new GeoNormalRenderer<>(c, new GeoNormalModel<>(MonsterEntities.NECROMANCER_ARMORED.getId())));
        event.registerEntityRenderer(MonsterEntities.DIABOLIST.get(), c -> new GeoNormalRenderer<>(c, new GeoNormalModel<>(MonsterEntities.DIABOLIST.getId())));
        event.registerEntityRenderer(MonsterEntities.DIABOLIST_WHITE.get(), c -> new GeoNormalRenderer<>(c, new GeoNormalModel<>(MonsterEntities.DIABOLIST_WHITE.getId())));
        event.registerEntityRenderer(MonsterEntities.BONE_LEE.get(), c -> new GeoNormalRenderer<>(c, VanillaHumanoidGeoModel.standalone(c, MonsterEntities.BONE_LEE.getId().withPrefix("geo/entity/").withSuffix(".geo.json"), MonsterEntities.BONE_LEE.getId().withPrefix("textures/entity/monster/").withSuffix(".png"))));
        event.registerEntityRenderer(MonsterEntities.PALADIN.get(), c -> new GeoNormalRenderer<>(c, VanillaHumanoidGeoModel.standalone(c, MonsterEntities.PALADIN.getId().withPrefix("geo/entity/").withSuffix(".geo.json"), MonsterEntities.PALADIN.getId().withPrefix("textures/entity/monster/").withSuffix(".png"))));
        event.registerEntityRenderer(MonsterEntities.SKELETON_SNIPER.get(), c -> new GeoNormalRenderer<>(c, new DungeonGunnerModel(c, MonsterEntities.SKELETON_SNIPER.getId())));
        event.registerEntityRenderer(MonsterEntities.TACTICAL_SKELETON.get(), c -> new GeoNormalRenderer<>(c, new DungeonGunnerModel(c, MonsterEntities.TACTICAL_SKELETON.getId())));
        event.registerEntityRenderer(MonsterEntities.SKELETON_COMMANDO.get(), c -> new GeoNormalRenderer<>(c, new DungeonGunnerModel(c, MonsterEntities.SKELETON_COMMANDO.getId())));
        event.registerEntityRenderer(MonsterEntities.BLOOD_SQUID.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.BLOOD_SQUID.getId())));
        event.registerEntityRenderer(MonsterEntities.DREADNAUTILUS.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.DREADNAUTILUS.getId()), false, 0.85F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.HEMOGOBLIN_SHARK.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.HEMOGOBLIN_SHARK.getId())));
        event.registerEntityRenderer(MonsterEntities.WANDERING_EYE.get(), c -> new GeoNormalRenderer<>(c, new WanderingEyeModel(), true, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.PIGRON_CORRUPTION.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.PIGRON_CORRUPTION.getId(), Confluence.asResource("pigron"))));
        event.registerEntityRenderer(MonsterEntities.PIGRON_CRIMSON.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.PIGRON_CRIMSON.getId(), Confluence.asResource("pigron"))));
        event.registerEntityRenderer(MonsterEntities.PIGRON_HALLOW.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.PIGRON_HALLOW.getId(), Confluence.asResource("pigron"))));
        event.registerEntityRenderer(MonsterEntities.SNOW_BALLA.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.SNOW_BALLA.getId())));
        event.registerEntityRenderer(MonsterEntities.MISTER_STABBY.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.MISTER_STABBY.getId())));
        event.registerEntityRenderer(MonsterEntities.SNOWMAN_GANGSTA.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.SNOWMAN_GANGSTA.getId())));
        event.registerEntityRenderer(MonsterEntities.GLARE.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.GLARE.getId())));
        event.registerEntityRenderer(MonsterEntities.HALLOW_GLARE.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.HALLOW_GLARE.getId())));
        event.registerEntityRenderer(MonsterEntities.BLAST_SPIRIT.get(), c -> new GeoNormalRenderer<BlastSpirit>(c, new CreatureModel<>(MonsterEntities.BLAST_SPIRIT.getId())).withEmissiveCull());
        event.registerEntityRenderer(MonsterEntities.ICE_MELON_GOLEM.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.ICE_MELON_GOLEM.getId())));
        event.registerEntityRenderer(MonsterEntities.PARROTERA.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.PARROTERA.getId())));
        event.registerEntityRenderer(MonsterEntities.EBONY_LORD.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.EBONY_LORD.getId()), true, EbonyLord.MODEL_SCALE, 0.0F));
        event.registerEntityRenderer(BLOOD_SHOT.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(LEGION_SNOWBALL.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(LEGION_BULLET.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(BLAST_BOLT.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(GLARE_CRYSTAL.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(MELON_ICE_BALL.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(PLANTERA_BUD.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(BUD_PETAL.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(BUD_THORN.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(MonsterEntities.EBONY_LORD_SEGMENT.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.EBONY_LORD_SEGMENT.getId()), true, EbonyLord.MODEL_SCALE, 0.0F));
        event.registerEntityRenderer(MonsterEntities.LIBRARIAN_SKELETON.get(), c -> new GeoNormalRenderer<>(c, new GeoNormalModel<>(MonsterEntities.LIBRARIAN_SKELETON.getId())));
        event.registerEntityRenderer(MonsterEntities.TORTURED_SOUL.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.TORTURED_SOUL.getId())));
        event.registerEntityRenderer(MonsterEntities.GLIDER.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.GLIDER.getId())));
        event.registerEntityRenderer(MonsterEntities.NIGHTMARE.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.NIGHTMARE.getId())));
        event.registerEntityRenderer(MonsterEntities.SNOWPER.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.SNOWPER.getId())));
        event.registerEntityRenderer(MonsterEntities.SNOW_CREEPER_GOLEM.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.SNOW_CREEPER_GOLEM.getId())));
        event.registerEntityRenderer(MonsterEntities.SENIOR_WITCH.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.SENIOR_WITCH.getId())));
        event.registerEntityRenderer(MonsterEntities.SHAPESHIFT_WITCH.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.SHAPESHIFT_WITCH.getId())));
        event.registerEntityRenderer(MonsterEntities.DEMONIZED_WITCH.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.DEMONIZED_WITCH.getId())));
        event.registerEntityRenderer(MonsterEntities.FLYING_BROOM.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.FLYING_BROOM.getId())));
        event.registerEntityRenderer(MonsterEntities.BOUNCY_WITCH.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.BOUNCY_WITCH.getId())));
        event.registerEntityRenderer(MonsterEntities.BERSERK_CAULDRON.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.BERSERK_CAULDRON.getId())));
        event.registerEntityRenderer(MonsterEntities.ARCH_ILLAGER.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.ARCH_ILLAGER.getId())));
        event.registerEntityRenderer(MonsterEntities.ICEOLOGER.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.ICEOLOGER.getId())));
        event.registerEntityRenderer(MonsterEntities.GEOMANCER.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.GEOMANCER.getId())));
        event.registerEntityRenderer(MonsterEntities.RAID_ILLUSIONER.get(), c -> new VanillaHumanoidRenderer<>(c, VanillaHumanoidGeoModel.ranged(c, MonsterEntities.RAID_ILLUSIONER.getId()), "LeftArm", "RightArm"));
        event.registerEntityRenderer(MonsterEntities.USURPER.get(), c -> new VanillaHumanoidRenderer<>(c, VanillaHumanoidGeoModel.ranged(c, MonsterEntities.USURPER.getId()), "LeftArm", "RightArm"));
        event.registerEntityRenderer(MonsterEntities.MOUNTAINEER.get(), c -> new VanillaHumanoidRenderer<>(c, new CreatureModel<>(MonsterEntities.MOUNTAINEER.getId()), "LeftArm", "RightArm"));
        event.registerEntityRenderer(MonsterEntities.MOUNTAINEER_GOLDEN.get(), c -> new VanillaHumanoidRenderer<>(c, new CreatureModel<>(MonsterEntities.MOUNTAINEER_GOLDEN.getId()), "LeftArm", "RightArm"));
        event.registerEntityRenderer(MonsterEntities.MOUNTAINEER_DIAMOND.get(), c -> new VanillaHumanoidRenderer<>(c, new CreatureModel<>(MonsterEntities.MOUNTAINEER_DIAMOND.getId()), "LeftArm", "RightArm"));
        event.registerEntityRenderer(MonsterEntities.ROYAL_GUARD.get(), c -> new VanillaHumanoidRenderer<>(c, new CreatureModel<>(MonsterEntities.ROYAL_GUARD.getId()), "LeftArm", "RightArm"));
        event.registerEntityRenderer(MonsterEntities.AIR_RAIDER.get(), c -> new VanillaHumanoidRenderer<>(c, VanillaHumanoidGeoModel.ranged(c, MonsterEntities.AIR_RAIDER.getId()), "LeftArm", "RightArm"));
        event.registerEntityRenderer(MonsterEntities.VINDICATOR_DIAMOND.get(), c -> new VanillaHumanoidRenderer<>(c, new CreatureModel<>(MonsterEntities.VINDICATOR_DIAMOND.getId()), "LeftArm", "RightArm"));
        event.registerEntityRenderer(MonsterEntities.VINDICATOR_GOLDEN.get(), c -> new VanillaHumanoidRenderer<>(c, new CreatureModel<>(MonsterEntities.VINDICATOR_GOLDEN.getId()), "LeftArm", "RightArm"));
        event.registerEntityRenderer(MonsterEntities.PILLAGER_DIAMOND.get(), c -> new VanillaHumanoidRenderer<>(c, VanillaHumanoidGeoModel.ranged(c, MonsterEntities.PILLAGER_DIAMOND.getId()), "LeftArm", "RightArm"));
        event.registerEntityRenderer(MonsterEntities.PILLAGER_GOLDEN.get(), c -> new VanillaHumanoidRenderer<>(c, VanillaHumanoidGeoModel.ranged(c, MonsterEntities.PILLAGER_GOLDEN.getId()), "LeftArm", "RightArm"));
        event.registerEntityRenderer(MonsterEntities.ENCHANTER.get(), c -> new VanillaHumanoidRenderer<>(c, new CreatureModel<>(MonsterEntities.ENCHANTER.getId()), "LeftArm", "RightArm"));
        event.registerEntityRenderer(MonsterEntities.NAVIGATOR.get(), c -> new VanillaHumanoidRenderer<>(c, new CreatureModel<>(MonsterEntities.NAVIGATOR.getId()), "LeftArm", "RightArm"));
        event.registerEntityRenderer(NpcEntities.LIAISON.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/liaison")));
        event.registerEntityRenderer(NpcEntities.SANTA_CLAUS.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/santa_claus")));
        event.registerEntityRenderer(NpcEntities.PRINCESS.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/princess")));
        for (var item : MountItems.ITEMS.getEntries()) {
            if (item.get() instanceof RollerSkatesItem skates)
                event.registerEntityRenderer(skates.entityType(), NoopRenderer::new);
        }
        event.registerEntityRenderer(RIDEABLE_GLIDER.get(), c -> new MountGeoRenderer<>(c, new ExplicitGeoModel<>(
                Confluence.asResource("geo/entity/rideable/glider.geo.json"), Confluence.asResource("textures/entity/rideable/glider.png"),
                Confluence.asResource("animations/entity/rideable/glider.animation.json"))));
        event.registerEntityRenderer(RIDEABLE_BASILISK.get(), c -> new MountGeoRenderer<>(c, new ExplicitGeoModel<>(
                Confluence.asResource("geo/entity/rideable/rideable_basilisk.geo.json"), Confluence.asResource("textures/entity/rideable/rideable_basilisk.png"),
                Confluence.asResource("animations/entity/rideable/rideable_basilisk.animation.json"))));
        event.registerEntityRenderer(GEOMANCER_PILLAR.get(), GeomancerPillarRenderer::new);
        event.registerEntityRenderer(HOSTILE_ICHOR_STREAM.get(), NoopRenderer::new);
        event.registerEntityRenderer(GIANT_SKULL_SHADOWFLAME.get(), NoopRenderer::new);
        event.registerEntityRenderer(WITCH_CURSE.get(), NoopRenderer::new);
        event.registerEntityRenderer(DEMON_RAY.get(), NoopRenderer::new);
        event.registerEntityRenderer(POLYMORPH_RAY.get(), NoopRenderer::new);
        event.registerEntityRenderer(HAPPY_BOMB.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(HAPPY_BOMB.getId())));
        event.registerEntityRenderer(MonsterEntities.CHATTERING_TEETH_BOMB.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.CHATTERING_TEETH_BOMB.getId())));
        event.registerEntityRenderer(RIDEABLE_UNICORN.get(), context -> new MountGeoRenderer<>(context, new UnicornMountModel()));
        event.registerEntityRenderer(RIDEABLE_LAVA_SHARK.get(), context -> new MountGeoRenderer<>(context, new ExplicitGeoModel<>(
                Confluence.asResource("geo/entity/rideable/lava_shark.geo.json"),
                Confluence.asResource("textures/entity/rideable/lava_shark.png"),
                Confluence.asResource("animations/entity/rideable/lava_shark.animation.json"))));
        event.registerEntityRenderer(BOMB_ENTITY.get(), BaseBombEntityRenderer::new);
        event.registerEntityRenderer(BOUNCY_BOMB_ENTITY.get(), BouncyBombEntityRenderer::new);
        event.registerEntityRenderer(SCARAB_BOMB_ENTITY.get(), ScarabBombEntityRenderer::new);
        event.registerEntityRenderer(STICKY_BOMB_ENTITY.get(), StickyBombEntityRenderer::new);
        event.registerEntityRenderer(SMOKE_BOMB_ENTITY.get(), NoopRenderer::new);
        event.registerEntityRenderer(BOMB_FISH_ENTITY.get(), BombFishEntityRenderer::new);
        event.registerEntityRenderer(DIRT_BOMB.get(), DirtBombEntityRenderer::new);
        event.registerEntityRenderer(STICKY_DIRT_BOMB.get(), StickyDirtBombEntityRenderer::new);
        event.registerEntityRenderer(GRENADE.get(), BaseGrenadeEntityRenderer::new);
        event.registerEntityRenderer(BOUNCY_GRENADE.get(), BouncyGrenadeEntityRenderer::new);
        event.registerEntityRenderer(STICKY_GRENADE.get(), StickyGrenadeEntityRenderer::new);
        event.registerEntityRenderer(BEENADE.get(), BeenadeEntityRenderer::new);
        event.registerEntityRenderer(DYNAMITE.get(), BaseDynamiteEntityRenderer::new);
        event.registerEntityRenderer(BOUNCY_DYNAMITE.get(), BouncyDynamiteEntityRenderer::new);
        event.registerEntityRenderer(STICKY_DYNAMITE.get(), StickyDynamiteEntityRenderer::new);
        event.registerEntityRenderer(DRY_BOMB.get(), DryBombEntityRenderer::new);
        event.registerEntityRenderer(WET_BOMB.get(), WetBombEntityRenderer::new);
        event.registerEntityRenderer(LAVA_BOMB.get(), LavaBombEntityRenderer::new);
        event.registerEntityRenderer(HONEY_BOMB.get(), HoneyBombEntityRenderer::new);

        event.registerEntityRenderer(BASE_MANA_STAFF.get(), NoopRenderer::new);
        event.registerEntityRenderer(SOUL_LURE_PROJECTILE.get(), SoulLureProjectileRenderer::new);
        event.registerEntityRenderer(SOUL_STING.get(), SoulStingProjectileRenderer::new);
        event.registerEntityRenderer(FIREWORKS_ROCKET.get(), FireworksRocketRenderer::new);
        event.registerEntityRenderer(SPIRIT_SURGE.get(), NoopRenderer::new);
        event.registerEntityRenderer(VILETHRON.get(), VilethronProjectileRenderer::new);
        event.registerEntityRenderer(CRYSTAL_VILE_SHARD.get(), CrystalVileShardProjectileRenderer::new);
        event.registerEntityRenderer(HURTNADO.get(), HurtnadoProjectileRenderer::new);
        event.registerEntityRenderer(WATER_STREAM.get(), NoopRenderer::new);
        event.registerEntityRenderer(WATER_BOLT.get(), NoopRenderer::new);
        event.registerEntityRenderer(BALL_OF_FIRE.get(), NoopRenderer::new);
        event.registerEntityRenderer(EFFECT_THROWN_POTION.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(GEO_SWORD.get(), SwordProjectileRenderer::new);
        event.registerEntityRenderer(ICE_BLADE.get(), SwordProjectileRenderer::new);
        event.registerEntityRenderer(STAR_FURY.get(), SwordProjectileRenderer::new);
        event.registerEntityRenderer(ENCHANTED_SWORD.get(), SwordProjectileRenderer::new);
        event.registerEntityRenderer(LIGHTS_BANE.get(), SwordProjectileRenderer::new);
        event.registerEntityRenderer(GRASS_SWORD.get(), SwordProjectileRenderer::new);
        event.registerEntityRenderer(BEE_KEEPER.get(), context -> new ForwardProjectileRenderer<BeeKeeperProjectile, BeeProjectileModel<BeeKeeperProjectile>>(context, new BeeProjectileModel<>(context.bakeLayer(BeeProjectileModel.LAYER_LOCATION)), Confluence.asResource("textures/entity/projectile/bee_projectile.png")) {
            @Override
            public void render(BeeKeeperProjectile bee, float yaw, float partialTick, PoseStack poses, MultiBufferSource buffers, int light) {
                poses.pushPose();
                if (bee.isGiant()) poses.scale(1.5F, 1.5F, 1.5F);
                super.render(bee, yaw, partialTick, poses, buffers, light);
                poses.popPose();
            }
        });
        event.registerEntityRenderer(NIGHTS_EDGE.get(), ModClientConfigs.WEAPON_PLAYER_ANIMATION.isTrue() ? NoopRenderer::new : NightEdgeProjectileRenderer::new);
        event.registerEntityRenderer(PHASEBLADE.get(), PhasebladeProjectileRenderer::new);
        event.registerEntityRenderer(PHASESABER.get(), PhasebladeProjectileRenderer::new);

        event.registerEntityRenderer(BASE_ARROW.get(), TerraArrowRenderer::new);
        event.registerEntityRenderer(BEE_ARROW.get(), context -> new ForwardProjectileRenderer<>(context, new BeeProjectileModel<>(context.bakeLayer(BeeProjectileModel.LAYER_LOCATION)), Confluence.asResource("textures/entity/projectile/bee_projectile.png")));
        event.registerEntityRenderer(HELL_BAT_ARROW.get(), context -> new GeoArrowRenderer(context, MonsterEntities.HELL_BAT.getId(), 0.5f, 0));
        event.registerEntityRenderer(FLAMING_ARROW.get(), TerraArrowRenderer::new);
        event.registerEntityRenderer(UNHOLY_ARROW.get(), TerraArrowRenderer::new);
        event.registerEntityRenderer(STAR_ARROW.get(), TerraArrowRenderer::new);
        event.registerEntityRenderer(HELLFIRE_ARROW.get(), TerraArrowRenderer::new);
        event.registerEntityRenderer(FROSTBURN_ARROW.get(), TerraArrowRenderer::new);
        event.registerEntityRenderer(BONE_ARROW.get(), TerraArrowRenderer::new);
        event.registerEntityRenderer(SHIMMER_ARROW.get(), TerraArrowRenderer::new);
        event.registerEntityRenderer(FOSSIL_ARROW.get(), TerraArrowRenderer::new);
        event.registerEntityRenderer(FLY_FISH_ARROW.get(), TerraArrowRenderer::new);
        event.registerEntityRenderer(DEVELOPER_ARROW.get(), TerraArrowRenderer::new);
        // 风与星系列
        event.registerEntityRenderer(WIND_ARROW.get(), TerraArrowRenderer::new);
        // 困难模式箭矢：贴图先沿用邪箭的实体贴图
        event.registerEntityRenderer(CHLOROPHYTE_ARROW.get(), TerraArrowRenderer::new);
        event.registerEntityRenderer(HOLY_ARROW.get(), TerraArrowRenderer::new);
        event.registerEntityRenderer(CURSED_ARROW.get(), TerraArrowRenderer::new);
        event.registerEntityRenderer(ICHOR_ARROW.get(), TerraArrowRenderer::new);
        event.registerEntityRenderer(VENOM_ARROW.get(), TerraArrowRenderer::new);
        event.registerEntityRenderer(LUMINITE_ARROW.get(), TerraArrowRenderer::new);
        event.registerEntityRenderer(LUMINITE_ARROW_TRAIL.get(), TerraArrowRenderer::new);
        // 神圣之星：沿用星怒坠星的交叉面片，换成神圣之星贴图
        event.registerEntityRenderer(HALLOW_STAR.get(), HallowStarRenderer::new);
        event.registerEntityRenderer(SHADOWFLAME_ARROW.get(), TerraArrowRenderer::new);
        event.registerEntityRenderer(FROST_ARROW.get(), TerraArrowRenderer::new);
        // 血雨：箭矢结算 + 雨滴外观
        event.registerEntityRenderer(BLOOD_RAIN_ARROW.get(), context -> new RainProjectileRenderer<>(context, RainProjectileRenderer.BLOOD_RAIN));
        // 昏晓：小日光 / 小月光
        event.registerEntityRenderer(LITTLE_SUN.get(), LittleSunRenderer::new);
        event.registerEntityRenderer(LITTLE_MOON.get(), LittleMoonRenderer::new);
        event.registerEntityRenderer(WIND_BULLET.get(), NoopRenderer::new);
        event.registerEntityRenderer(STELLAR_STUDIES_PROJECTILE.get(), NoopRenderer::new);
        event.registerEntityRenderer(HOMING_FALLING_STAR.get(), FallingStarCrossRenderer::new);
        event.registerEntityRenderer(STAR_MUSIC_CHARGE.get(), StarMusicChargeRenderer::new);
        event.registerEntityRenderer(STAR_FEAR_STAR.get(), FallingStarCrossRenderer::new);
        event.registerEntityRenderer(WIND_EYE_TORNADO.get(), NoopRenderer::new);
        event.registerEntityRenderer(BOULDER.get(), BoulderRenderer::new);
        event.registerEntityRenderer(FOLLOWER_BOULDER.get(), BoulderRenderer::new);
        event.registerEntityRenderer(EXPLODE_BOULDER.get(), BoulderRenderer::new);
        event.registerEntityRenderer(ROLLING_CACTUS_BOULDER.get(), BoulderRenderer::new);
        event.registerEntityRenderer(ROLLING_CACTUS_SPIKE.get(), RollingCactusSpikeRenderer::new);
        event.registerEntityRenderer(TOMBSTONE_BOULDER.get(), BoulderRenderer::new);
        event.registerEntityRenderer(BOUNCY_BOULDER.get(), BoulderRenderer::new);
        event.registerEntityRenderer(GHOULDER.get(), BoulderRenderer::new);
        event.registerEntityRenderer(LAVA_BOULDER.get(), BoulderRenderer::new);
        event.registerEntityRenderer(POO_BOULDER.get(), BoulderRenderer::new);
        event.registerEntityRenderer(SPIDER_BOULDER.get(), BoulderRenderer::new);
        event.registerEntityRenderer(RAINBOW_BOULDER.get(), RainbowBoulderRenderer::new);
        event.registerEntityRenderer(LIFECRYSTAL_BOULDER.get(), LifecrystalBoulderRenderer::new);
        event.registerEntityRenderer(BOULDER_3X.get(), BoulderRenderer::new);
        event.registerEntityRenderer(THROWN_KNIVE.get(), ThrownKniveProjectileRenderer::new);
        event.registerEntityRenderer(NPC_WEAPON_PROJECTILE.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(PIRATE_BULLET.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(PIRATE_FLAMING_ARROW.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(PIRATE_CANNONBALL.get(), CannonballRenderer::new);
        event.registerEntityRenderer(CYBORG_EXPLOSIVE.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(BONE_THROWN_KNIVE.get(), BoneThrownKniveProjectileRenderer::new);
        event.registerEntityRenderer(FROST_DAGGERFISH.get(), FrostDaggerfishProjectileRenderer::new);
        event.registerEntityRenderer(DUNGEON_DEMON_BONE.get(), DungeonDemonBoneProjectileRenderer::new);
        event.registerEntityRenderer(JAVELIN.get(), c -> new SpearRenderer<>(c));
        event.registerEntityRenderer(HOPLITE_JAVELIN.get(), c -> new SpearRenderer<>(c));
        event.registerEntityRenderer(SHURIKEN.get(), ShurikenProjectileRenderer::new);
        event.registerEntityRenderer(SPIKY_BALL.get(), SpikyBallProjectileRenderer::new);
        event.registerEntityRenderer(THROWN_WATER.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(SPARKLE_SLIME_BALLOON.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(GLOWSTICK.get(), GlowstickRenderer::new);
        event.registerEntityRenderer(MAGIC_DAGGER.get(), MagicDaggerRenderer::new);
        event.registerEntityRenderer(FLYING_KNIFE.get(), FlyingKnifeRenderer::new);
        event.registerEntityRenderer(CRYSTAL_STORM.get(), NoopRenderer::new);
        event.registerEntityRenderer(THUNDERSTRIKE_SPARK.get(), NoopRenderer::new);
        event.registerEntityRenderer(CURSED_FLAMES.get(), NoopRenderer::new);
        event.registerEntityRenderer(FLOWER_PETAL.get(), NoopRenderer::new);
        event.registerEntityRenderer(SKELETRON_SKULL.get(), SkullProjectileRenderer::new);
        event.registerEntityRenderer(NPC_SHADOWFLAME_SKULL.get(), SkullProjectileRenderer::new);
        event.registerEntityRenderer(HILL_LAVA_PILLAR.get(), NoopRenderer::new);
        event.registerEntityRenderer(WALL_OF_FLESH_LASER.get(), c -> new LaserProjectileRenderer<>(c, 0xDD52FF, 0xA238DD, 0x6E09A6));
        event.registerEntityRenderer(HILL_FIRE_BOUND.get(), NoopRenderer::new);
        event.registerEntityRenderer(DESTROYER_LASER.get(), DestroyerLaserRenderer::new);
        event.registerEntityRenderer(PRIME_VORTEX.get(), PrimeVortexProjectileRenderer::new);
        event.registerEntityRenderer(PRIME_LASER.get(), c -> new LaserProjectileRenderer<>(c, 0xFF0000, 0x8E0000, 0x4D0000));
        event.registerEntityRenderer(PLANTERA_SEED.get(), NoopRenderer::new);
        event.registerEntityRenderer(PLANTERA_THORN_BALL.get(), NoopRenderer::new);
        event.registerEntityRenderer(PLANTERA_SPORE.get(), NoopRenderer::new);
        event.registerEntityRenderer(RETINAZER_LASER.get(), c -> new LaserProjectileRenderer<>(c,
                new LaserProjectileRenderer.Style(0xF5DFFF, 0xC449FF, 0x6420A0, 2.5F, 3.0F / 32.0F * 1.3F, 3.0F, 1.5F)));
        event.registerEntityRenderer(SPAZMATISM_FLAME.get(), NoopRenderer::new);
        event.registerEntityRenderer(DARK_CASTER_PROJECTILE.get(), NoopRenderer::new);
        event.registerEntityRenderer(RUNE_BLAST.get(), NoopRenderer::new);
        event.registerEntityRenderer(DESERT_SPIRIT_CURSE.get(), NoopRenderer::new);
        event.registerEntityRenderer(CLINGER_FLAME.get(), NoopRenderer::new);
        event.registerEntityRenderer(FUNGI_SPORE.get(), NoopRenderer::new);
        event.registerEntityRenderer(CHAOS_BALL_PROJECTILE.get(), NoopRenderer::new);
        event.registerEntityRenderer(SHADOW_BEAM_PROJECTILE.get(), NoopRenderer::new);
        event.registerEntityRenderer(INFERNO_BOLT_PROJECTILE.get(), NoopRenderer::new);
        event.registerEntityRenderer(LOST_SOUL_PROJECTILE.get(), NoopRenderer::new);
        event.registerEntityRenderer(VILE_SPIT_PROJECTILE.get(), NoopRenderer::new);
        event.registerEntityRenderer(FIRE_IMP_PROJECTILE.get(), NoopRenderer::new);
        event.registerEntityRenderer(GASTROPOD_PROJECTILE.get(), c -> new LaserProjectileRenderer<>(c, 0xFFFFFF, 0xF091CF, 0xF44BB9));
        event.registerEntityRenderer(FROST_BEAM.get(), c -> new LaserProjectileRenderer<>(c, 0xFFFFFF, 0xA7E9FF, 0x408EFF));
        event.registerEntityRenderer(FROST_BLAST.get(), NoopRenderer::new);
        event.registerEntityRenderer(THROWN_ROCK.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ANTLION_SAND_BALL.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(SPIDER_WEB_SPIT.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ICEWATER_SPIT.get(), NoopRenderer::new);
        event.registerEntityRenderer(ANCIENT_LIGHT.get(), NoopRenderer::new);
        event.registerEntityRenderer(PROPHECYS_END.get(), NoopRenderer::new);
        event.registerEntityRenderer(BossEntities.ANCIENT_DOOM.get(), CultistSummonRenderer::new);
        event.registerEntityRenderer(BossEntities.ANCIENT_VISION.get(), CultistSummonRenderer::new);
        event.registerEntityRenderer(CULTIST_FIREBALL.get(), NoopRenderer::new);
        event.registerEntityRenderer(CULTIST_ICE_MIST.get(), NoopRenderer::new);
        event.registerEntityRenderer(CULTIST_LIGHTNING_ORB.get(), NoopRenderer::new);
        event.registerEntityRenderer(PRIME_CANNONBALL.get(), NoopRenderer::new);
        event.registerEntityRenderer(TITANIUM_SHARDS.get(), TitaniumShardsProjectileRenderer::new);
        event.registerEntityRenderer(FALLING_STAR.get(), FallingStarRenderer::new);
        event.registerEntityRenderer(TREASURE_BAG.get(), TreasureBagRenderer::new);
        event.registerEntityRenderer(COIN_PORTAL.get(), NoopRenderer::new);
        event.registerEntityRenderer(THROWN_POWDER.get(), NoopRenderer::new);
        event.registerEntityRenderer(ROPE_COILS.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ICE_TOFU_BRICK.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(BODY_PART.get(), BodyPartRenderer::new);
        event.registerEntityRenderer(FLAME_CLOUD.get(), NoopRenderer::new); // todo 模型
        event.registerEntityRenderer(SUPER_SPIKY_BALL.get(), SuperSpikyBallProjectileRenderer::new);
        event.registerEntityRenderer(SPEAR.get(), NoopRenderer::new); // todo 模型
        event.registerEntityRenderer(BALL_OF_FROST.get(), NoopRenderer::new);
        event.registerEntityRenderer(DEMON_SCYTHE.get(), DemonScytheProjectileRenderer::new);
        event.registerEntityRenderer(SKULL.get(), SkullProjectileRenderer::new);
        event.registerEntityRenderer(BLOOD_CLOUD.get(), context -> new GeoNegativeVolumeRenderer<>(context, new BloodCloudProjectileModel(), false, 2, -0.2F));
        event.registerEntityRenderer(BLOOD_RAIN.get(), context -> new RainProjectileRenderer<>(context, RainProjectileRenderer.BLOOD_RAIN));
        event.registerEntityRenderer(RAIN_CLOUD.get(), context -> new GeoNegativeVolumeRenderer<>(context, new RainCloudProjectileModel(), false, 2, -0.2F));
        event.registerEntityRenderer(RAIN.get(), context -> new RainProjectileRenderer<>(context, RainProjectileRenderer.RAIN));
        event.registerEntityRenderer(GALE_CHARGE.get(), WindChargeRenderer::new);
        event.registerEntityRenderer(NIMBUS_RAIN.get(), context -> new RainProjectileRenderer<>(context, RainProjectileRenderer.RAIN, -0.5F));
        event.registerEntityRenderer(STORM_SPEAR_SHOT.get(), context -> new SpearProjectileRenderer(context, SpearProjectileModels.STORM));
        event.registerEntityRenderer(MARTIAN_ELECTRIC_BOLT.get(), MartianElectricBoltRenderer::new);
        event.registerEntityRenderer(SPORE_CLOUD.get(), NoopRenderer::new);//todo 贴图模型粒子
        event.registerEntityRenderer(NORTH_POLE.get(), context -> new SpearProjectileRenderer(context, SpearProjectileModels.NORTH_POLE));
        event.registerEntityRenderer(NORTH_POLE_SUB.get(), NoopRenderer::new);
        event.registerEntityRenderer(GHASTLY.get(), NoopRenderer::new);
        event.registerEntityRenderer(MUSHROOM.get(), NoopRenderer::new);
        event.registerEntityRenderer(GOLDEN_SHOWER.get(), NoopRenderer::new);
        event.registerEntityRenderer(MAGIC_MISSILE.get(), NoopRenderer::new);
        event.registerEntityRenderer(FLAMELASH.get(), NoopRenderer::new);
        event.registerEntityRenderer(RAINBOW.get(), NoopRenderer::new); // todo 粒子
        event.registerEntityRenderer(SKY_FRACTURE.get(), NoopRenderer::new); // todo 模型
        event.registerEntityRenderer(CRYSTAL_CHARGE_1.get(), NoopRenderer::new); // todo 粒子
        event.registerEntityRenderer(CRYSTAL_CHARGE_2.get(), NoopRenderer::new); // todo 粒子
        event.registerEntityRenderer(BOOMERANG_PROJECTILE.get(), BoomerangProjectileRenderer::new);
        event.registerEntityRenderer(HARPY_FEATHER.get(), HarpyFeatherProjectileRenderer::new);
        event.registerEntityRenderer(HOSTILE_DEMON_SCYTHE.get(), HostileDemonScytheProjectileRenderer::new);
        event.registerEntityRenderer(HORNET_STINGER.get(), HornetStingerProjectileRenderer::new);
        event.registerEntityRenderer(UNHOLY_TRIDENT.get(), UnholyTridentRenderer::new);
        event.registerEntityRenderer(PALADIN_HAMMER_PROJECTILE.get(), PaladinHammerProjectileRenderer::new);
        event.registerEntityRenderer(LIBRARIAN_BOOK.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(DUNGEON_BULLET.get(), c -> new ThrownItemRenderer<>(c, 0.35F, false));
        event.registerEntityRenderer(DUNGEON_ROCKET.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(THROWN_ICE_PROJECTILE.get(), DeerclopsThrownIceRenderer::new);
        event.registerEntityRenderer(ICE_PILLAR.get(), DeerclopsIcePillarRenderer::new);
        event.registerEntityRenderer(DANDELION_SEED.get(), c -> new GeoNormalRenderer<>(c, new ExplicitGeoModel<>(Confluence.asResource("geo/entity/proj/angry_dandelion.geo.json"), Confluence.asResource("textures/entity/projectile/angry_dandelion.png"), Confluence.asResource("animations/entity/proj/angry_dandelion.animation.json")), false, 1.0F, 0.0F));

        event.registerEntityRenderer(HOTLINE_FISHING_HOOK.get(), HotlineFishingHookRenderer::new);
        event.registerEntityRenderer(BASE_FISHING_HOOK.get(), BaseFishingHookRenderer::new);
        event.registerEntityRenderer(BLOODY_FISHING_HOOK.get(), BloodyFishingHookRenderer::new);
        event.registerEntityRenderer(CURIO_FISHING_HOOK.get(), GlowingFishingHookRenderer::new);

        event.registerEntityRenderer(BASE_HOOK.get(), BaseHookRenderer::new);
        event.registerEntityRenderer(WEB_SLINGER.get(), HookGeoRenderer::new);
        event.registerEntityRenderer(SKELETRON_HAND.get(), HookGeoRenderer::new);
        event.registerEntityRenderer(SLIME_HOOK.get(), HookGeoRenderer::new);
        event.registerEntityRenderer(FISH_HOOK.get(), HookGeoRenderer::new);
        event.registerEntityRenderer(IVY_WHIP.get(), HookGeoRenderer::new);
        event.registerEntityRenderer(BAT_HOOK.get(), HookGeoRenderer::new);
        event.registerEntityRenderer(CANDY_CANE_HOOK.get(), HookGeoRenderer::new);
        event.registerEntityRenderer(DUAL_HOOK.get(), HookGeoRenderer::new);
        event.registerEntityRenderer(HOOK_OF_DISSONANCE.get(), HookGeoRenderer::new);
        event.registerEntityRenderer(THORN_HOOK.get(), HookGeoRenderer::new);
        event.registerEntityRenderer(MIMIC_HOOK.get(), HookGeoRenderer::new);
        event.registerEntityRenderer(ANTI_GRAVITY_HOOK.get(), HookGeoRenderer::new);
        event.registerEntityRenderer(SPOOKY_HOOK.get(), HookGeoRenderer::new);
        event.registerEntityRenderer(CHRISTMAS_HOOK.get(), HookGeoRenderer::new);
        event.registerEntityRenderer(LUNAR_HOOK.get(), HookGeoRenderer::new);
        /* todo 静止钩 */

        event.registerEntityRenderer(FLAIL_ENTITY.get(), BaseFlailRenderer::new);
        event.registerEntityRenderer(SKELETON_FLAIL.get(), BaseFlailRenderer::new);
        event.registerEntityRenderer(GUARDIAN_FLAIL_ENTITY.get(), BaseFlailRenderer::new);
        event.registerEntityRenderer(ANCIENT_GUARDIAN_FLAIL_ENTITY.get(), BaseFlailRenderer::new);
        event.registerEntityRenderer(FLOWER_POWER_FLAIL.get(), BaseFlailRenderer::new);
        event.registerEntityRenderer(DRIPPLER_CRIPPLER_FLAIL.get(), BaseFlailRenderer::new);
        event.registerEntityRenderer(FLAIRON_FLAIL.get(), BaseFlailRenderer::new);
        event.registerEntityRenderer(CHAIN_KNIFE_FLAIL.get(), BaseFlailRenderer::new);
        event.registerEntityRenderer(ANCHOR_FLAIL.get(), BaseFlailRenderer::new);
        event.registerEntityRenderer(FLOWER_POWER_PETAL.get(), FlailAuxiliaryProjectileRenderer::new);
        event.registerEntityRenderer(DRIPPLER_CRIPPLER_PROJECTILE.get(), DripplerCripplerProjectileRenderer::new);
        event.registerEntityRenderer(FLAIRON_BUBBLE.get(), FlailAuxiliaryProjectileRenderer::new);

        EntityRendererProvider<BaseMinecartEntity> vanillaMinecart = context -> new MinecartRenderer<>(context, ModelLayers.MINECART);
        EntityRendererProvider<BaseMinecartEntity> minecart = MinecartGeoRenderer::create;
        event.registerEntityRenderer(VANILLA_MINECART.get(), minecart);
        event.registerEntityRenderer(WOODEN_MINECART.get(), minecart);
        event.registerEntityRenderer(GENERIC_MINECART.get(), minecart);
        event.registerEntityRenderer(MECHANICAL_CART.get(), vanillaMinecart); // todo 模型
        event.registerEntityRenderer(MINECARP.get(), minecart);
        event.registerEntityRenderer(DEMONIC_HELLCART.get(), minecart);
        event.registerEntityRenderer(MEOWMERE_MINECART.get(), vanillaMinecart); // todo 模型
        event.registerEntityRenderer(DIGGING_MOLECART.get(), minecart);

        event.registerEntityRenderer(BESTIARY_ENTRY_DISPLAY.get(), BestiaryEntryDisplayRenderer::new);

        event.registerEntityRenderer(STAR_CANNON_BULLET.get(), StarCannonBulletRenderer::new);
        event.registerEntityRenderer(BEE_GUN_BULLET.get(), BeeProjectileRenderer::new);
        event.registerEntityRenderer(BASE_BULLET_ENTITY.get(), BulletRenderer::new);
        event.registerEntityRenderer(GRAVITY_BULLET_ENTITY.get(), ThrownItemRenderer::new);

        event.registerEntityRenderer(RAINBOW_SHEEP.get(), RainbowSheepRenderer::new);
        event.registerEntityRenderer(INVERSE_ENDERMAN.get(), EndermanRenderer::new);

        // 方块史莱姆共用五官和外壳，变体、雨伞和彩虹按注册时选定的图层绘制。
        event.registerEntityRenderer(MonsterEntities.GREEN_SLIME.get(), c -> new SlimeRenderer<>(c, "green"));
        event.registerEntityRenderer(MonsterEntities.BLUE_SLIME.get(), c -> new SlimeRenderer<>(c, "blue"));
        event.registerEntityRenderer(MonsterEntities.JUNGLE_SLIME.get(), c -> new SlimeRenderer<>(c, "jungle"));
        event.registerEntityRenderer(MonsterEntities.PURPLE_SLIME.get(), c -> new SlimeRenderer<>(c, "purple"));
        event.registerEntityRenderer(MonsterEntities.GREEN_DUMPLING_SLIME.get(), c -> new SlimeRenderer<>(c, "green_dumpling"));
        event.registerEntityRenderer(MonsterEntities.SWAMP_SLIME.get(), c -> new SlimeRenderer<>(c, "swamp"));
        event.registerEntityRenderer(MonsterEntities.DESERT_SLIME.get(), c -> new SlimeRenderer<>(c, "desert"));
        event.registerEntityRenderer(MonsterEntities.RED_SLIME.get(), c -> new SlimeRenderer<>(c, "red"));
        event.registerEntityRenderer(MonsterEntities.YELLOW_SLIME.get(), c -> new SlimeRenderer<>(c, "yellow"));
        event.registerEntityRenderer(MonsterEntities.DUNGEON_SLIME.get(), c -> new SlimeRenderer<>(c, "dungeon"));
        event.registerEntityRenderer(MonsterEntities.PINK_SLIME.get(), c -> new SlimeRenderer<>(c, "pink"));
        event.registerEntityRenderer(MonsterEntities.RAINBOW_SLIME.get(), SlimeRenderer::rainbow);
        event.registerEntityRenderer(MonsterEntities.UMBRELLA_SLIME.get(), SlimeRenderer::umbrella);
        event.registerEntityRenderer(MonsterEntities.VARIANT_SLIME.get(), SlimeRenderer::variant);
        event.registerEntityRenderer(MonsterEntities.ICE_SLIME.get(), c -> new SlimeRenderer<>(c, "ice"));
        event.registerEntityRenderer(MonsterEntities.LAVA_SLIME.get(), c -> new SlimeRenderer<>(c, "lava"));
        event.registerEntityRenderer(MonsterEntities.TROPIC_SLIME.get(), c -> new SlimeRenderer<>(c, "tropic"));
        event.registerEntityRenderer(MonsterEntities.CORRUPT_SLIME.get(), c -> new SlimeRenderer<>(c, "corrupted"));
        event.registerEntityRenderer(MonsterEntities.SLIMELING.get(), c -> new SlimeRenderer<>(c, "corrupted"));
        event.registerEntityRenderer(MonsterEntities.WINGLESS_SLIMER.get(), c -> new SlimeRenderer<>(c, "corrupted"));
        event.registerEntityRenderer(MonsterEntities.CRIMSLIME.get(), c -> new SlimeRenderer<>(c, "crimson"));
        event.registerEntityRenderer(MonsterEntities.LUMINOUS_SLIME.get(), c -> new SlimeRenderer<>(c, "luminous"));
        event.registerEntityRenderer(MonsterEntities.BLACK_SLIME.get(), c -> new SlimeRenderer<>(c, "black"));
        event.registerEntityRenderer(MonsterEntities.MOTHER_SLIME.get(), c -> new SlimeRenderer<>(c, "black"));
        event.registerEntityRenderer(MonsterEntities.BABY_SLIME.get(), c -> new SlimeRenderer<>(c, "black"));
        event.registerEntityRenderer(MonsterEntities.SWEET_SLIME.get(), c -> new SlimeRenderer<>(c, "honey"));
        event.registerEntityRenderer(MonsterEntities.GOLDEN_SLIME.get(), c -> new SlimeRenderer<>(c, "gold"));
        event.registerEntityRenderer(MonsterEntities.FLESH_SLIME.get(), c -> new SlimeRenderer<>(c, "flesh"));
        event.registerEntityRenderer(SLIME_SPIKE.get(), SlimeSpikeProjectileRenderer::new);

        // 史莱姆王和皇后的王冠均来自各自模型的 crown 骨骼。
        event.registerEntityRenderer(BossEntities.KING_SLIME.get(), KingSlimeRenderer::new);

        event.registerEntityRenderer(BossEntities.EYE_OF_CTHULHU.get(), context ->
                new BossGeoRenderer<EyeOfCthulhu>(context, Confluence.asResource("boss/eye_of_cthulhu"), true, 1.0F, 1.5F)
                        .withAfterimages(EyeOfCthulhu::shouldLeaveAfterimage, 1.25, 8, 16, 0.5F));
        event.registerEntityRenderer(BossEntities.SERVANT_OF_CTHULHU.get(), c -> new BossGeoRenderer<>(c, new GeoNormalModel<>(Confluence.asResource("servant_of_cthulhu"), true, Confluence.asResource("servant_of_cthulhu").withPrefix("boss/"))));

        event.registerEntityRenderer(BossEntities.EATER_OF_WORLDS_SEGMENT.get(), BossWormPartRenderer::new);
        event.registerEntityRenderer(BossEntities.EATER_OF_WORLDS.get(), c -> new BossGeoRenderer<>(c, Confluence.asResource("boss/eater_of_worlds"), true, 2.2F, 0.0F));

        event.registerEntityRenderer(BossEntities.QUEEN_SLIME.get(), QueenSlimeRenderer::new);
        event.registerEntityRenderer(BossEntities.CRYSTAL_SLIME.get(), ctx -> new GeoSlimeRenderer<>(ctx, new QueenSlimePartModel<>("crystal_slime"), 2.0F));
        event.registerEntityRenderer(BossEntities.BOUNCY_SLIME.get(), ctx -> new GeoSlimeRenderer<>(ctx, new QueenSlimePartModel<>("bouncy_slime"), 2.0F));
        event.registerEntityRenderer(BossEntities.HEAVENLY_SLIME.get(), ctx -> new GeoSlimeRenderer<>(ctx, new QueenSlimePartModel<>("heavenly_slime"), 2.0F));
        event.registerEntityRenderer(BossEntities.ROYAL_GEL.get(), ctx -> new GeoNoShadeRenderer<>(ctx, new QueenSlimePartModel<>("queen_slime_projectile")));
        event.registerEntityRenderer(BossEntities.CRYSTAL_SPIKE.get(), CrystalSpikeProjectileRenderer::new);
        event.registerEntityRenderer(BossEntities.BOUNCY_GEL.get(), ctx -> new GeoNormalRenderer<>(ctx, new QueenSlimePartModel<>("bouncy_gel")));

        event.registerEntityRenderer(BossEntities.THE_DESTROYER.get(), DestroyerRenderer::new);

        event.registerEntityRenderer(MonsterEntities.SPIKED_SLIME.get(), c -> new GeoSlimeRenderer<>(c, Confluence.asResource("slime/spiked_slime"), false, SpikedSlime.MODEL_SCALE));
        event.registerEntityRenderer(MonsterEntities.SPIKED_JUNGLE_SLIME.get(), c -> new GeoSlimeRenderer<>(c, Confluence.asResource("slime/spiked_jungle_slime"), false, SpikedSlime.MODEL_SCALE));
        event.registerEntityRenderer(MonsterEntities.SPIKED_ICE_SLIME.get(), c -> new GeoSlimeRenderer<>(c, Confluence.asResource("slime/spiked_ice_slime"), false, SpikedSlime.MODEL_SCALE));
        event.registerEntityRenderer(MonsterEntities.SLIMER.get(), c -> new GeoSlimeRenderer<>(c, MonsterEntities.SLIMER.getId(), true, 1.2F));

        event.registerEntityRenderer(NpcEntities.NERDY_SLIME.get(), c -> new GeoSlimeRenderer<>(c, Confluence.asResource("npc/nerdy_slime")));
        event.registerEntityRenderer(NpcEntities.COOL_SLIME.get(), c -> new GeoSlimeRenderer<>(c, Confluence.asResource("npc/cool_slime")));
        event.registerEntityRenderer(NpcEntities.ELDER_SLIME.get(), c -> new GeoSlimeRenderer<>(c, Confluence.asResource("npc/elder_slime")));
        event.registerEntityRenderer(NpcEntities.CLUMSY_SLIME.get(), c -> new GeoSlimeRenderer<>(c, Confluence.asResource("npc/clumsy_slime")));
        event.registerEntityRenderer(NpcEntities.DIVA_SLIME.get(), c -> new GeoSlimeRenderer<TownSlimeNPC>(c, Confluence.asResource("npc/diva_slime")).withRainbowGel());
        event.registerEntityRenderer(NpcEntities.SURLY_SLIME.get(), c -> new GeoSlimeRenderer<>(c, Confluence.asResource("npc/surly_slime")));
        event.registerEntityRenderer(NpcEntities.MYSTIC_SLIME.get(), c -> new GeoSlimeRenderer<>(c, Confluence.asResource("npc/mystic_slime")));
        event.registerEntityRenderer(NpcEntities.SQUIRE_SLIME.get(), c -> new GeoSlimeRenderer<>(c, Confluence.asResource("npc/squire_slime")));
        event.registerEntityRenderer(MonsterEntities.ANGRY_DANDELION.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.ANGRY_DANDELION.getId(), false, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.WINDY_BALLOON.get(), WindyBalloonRenderer::new);
        event.registerEntityRenderer(MonsterEntities.WEREWOLF.get(), c -> new GeoNormalRenderer<>(c, VanillaHumanoidGeoModel.armor(c, Confluence.asResource("geo/entity/werewolf.geo.json"), Confluence.asResource("textures/entity/monster/werewolf.png"), true), false, 1.0F, -0.015625F));
        event.registerEntityRenderer(MonsterEntities.CAVE_BAT.get(), c -> new GeoNormalRenderer<CaveBat>(c, MonsterEntities.CAVE_BAT.getId()));
        event.registerEntityRenderer(MonsterEntities.JUNGLE_BAT.get(), c -> new GeoNormalRenderer<CaveBat>(c, MonsterEntities.JUNGLE_BAT.getId()));
        event.registerEntityRenderer(MonsterEntities.ICE_BAT.get(), c -> new GeoNormalRenderer<CaveBat>(c, MonsterEntities.ICE_BAT.getId()));
        /// 巨型蝙蝠复用夜明蝙蝠的模型与动画，只换成自己的贴图。
        event.registerEntityRenderer(MonsterEntities.GIANT_BAT.get(), c -> new GeoNormalRenderer<CaveBat>(c,
                new GeoNormalModel<>(MonsterEntities.ILLUMINANT_BAT.getId(), false) {
                    @Override
                    public ResourceLocation getTextureResource(CaveBat bat) {
                        return Confluence.asResource("textures/entity/monster/giant_bat.png");
                    }
                }));
        event.registerEntityRenderer(MonsterEntities.GIANT_FLYING_FOX.get(), c -> new GeoNormalRenderer<CaveBat>(c, new GeoNormalModel<>(MonsterEntities.GIANT_FLYING_FOX.getId(), false)));
        event.registerEntityRenderer(MonsterEntities.HELL_BAT.get(), c -> new GeoNormalRenderer<CaveBat>(c, MonsterEntities.HELL_BAT.getId()));
        event.registerEntityRenderer(MonsterEntities.LAVA_BAT.get(), c -> new BatRenderer(c, MonsterEntities.LAVA_BAT.getId(), false));
        event.registerEntityRenderer(MonsterEntities.ILLUMINANT_BAT.get(), c -> new BatRenderer(c, MonsterEntities.ILLUMINANT_BAT.getId(), true, Confluence.asResource("animations/entity/illuminant_bat.animation.json")));
        event.registerEntityRenderer(MonsterEntities.SPORE_BAT.get(), c -> new GeoNormalRenderer<CaveBat>(c, MonsterEntities.SPORE_BAT.getId()));
        event.registerEntityRenderer(MonsterEntities.WOODEN_MIMIC.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.WOODEN_MIMIC.getId()));
        event.registerEntityRenderer(MonsterEntities.GOLDEN_MIMIC.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.GOLDEN_MIMIC.getId()));
        event.registerEntityRenderer(MonsterEntities.ICE_MIMIC.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.ICE_MIMIC.getId()));
        event.registerEntityRenderer(MonsterEntities.SHADOW_MIMIC.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.SHADOW_MIMIC.getId()));
        event.registerEntityRenderer(MonsterEntities.CRIMSON_MIMIC.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.CRIMSON_MIMIC.getId()).withScale(2.0F));
        event.registerEntityRenderer(MonsterEntities.CORRUPT_MIMIC.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.CORRUPT_MIMIC.getId()).withScale(2.0F));
        event.registerEntityRenderer(MonsterEntities.HALLOWED_MIMIC.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.HALLOWED_MIMIC.getId()).withScale(2.0F));
        event.registerEntityRenderer(MonsterEntities.JUNGLE_MIMIC.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.JUNGLE_MIMIC.getId()).withScale(2.0F));
        event.registerEntityRenderer(MonsterEntities.SPORE_SKELETON.get(), c -> new VanillaHumanoidRenderer<>(c, VanillaHumanoidGeoModel.skeleton(c, MonsterEntities.SPORE_SKELETON.getId())));
        event.registerEntityRenderer(MonsterEntities.BASE_BONES.get(), c -> new VanillaHumanoidRenderer<>(c, VanillaHumanoidGeoModel.skeleton(c, MonsterEntities.BASE_BONES.getId())).withScale(0.9F));
        event.registerEntityRenderer(MonsterEntities.ANGER_BONES.get(), c -> new VanillaHumanoidRenderer<>(c, VanillaHumanoidGeoModel.skeleton(c, MonsterEntities.ANGER_BONES.getId())).withScale(0.9F));
        event.registerEntityRenderer(MonsterEntities.SHORT_BONES.get(), c -> new VanillaHumanoidRenderer<>(c, VanillaHumanoidGeoModel.skeleton(c, MonsterEntities.SHORT_BONES.getId())).withScale(0.8F));
        event.registerEntityRenderer(MonsterEntities.BIG_BONES.get(), c -> new VanillaHumanoidRenderer<>(c, VanillaHumanoidGeoModel.skeleton(c, MonsterEntities.ANGER_BONES.getId())).withScale(1.1F));
        event.registerEntityRenderer(MonsterEntities.BIG_ANGER_BONES.get(), c -> new VanillaHumanoidRenderer<>(c, VanillaHumanoidGeoModel.skeleton(c, MonsterEntities.BIG_ANGER_BONES.getId())).withScale(1.15F));
        event.registerEntityRenderer(MonsterEntities.BIG_MUSCLE_ANGER_BONES.get(), c -> new VanillaHumanoidRenderer<>(c, VanillaHumanoidGeoModel.skeleton(c, MonsterEntities.BIG_MUSCLE_ANGER_BONES.getId())).withScale(1.2F));
        event.registerEntityRenderer(MonsterEntities.BIG_HELMET_ANGER_BONES.get(), c -> new VanillaHumanoidRenderer<>(c, VanillaHumanoidGeoModel.skeleton(c, MonsterEntities.BIG_HELMET_ANGER_BONES.getId())).withScale(1.25F));
        event.registerEntityRenderer(MonsterEntities.UNDEAD_VIKING.get(), c -> new VanillaHumanoidRenderer<>(c, VanillaHumanoidGeoModel.skeleton(c, MonsterEntities.UNDEAD_VIKING.getId())));
        event.registerEntityRenderer(MonsterEntities.ARMORED_VIKING.get(), c -> new GeoNormalRenderer<>(c, VanillaHumanoidGeoModel.armor(c, Confluence.asResource("geo/entity/armored_viking.geo.json"), Confluence.asResource("textures/entity/monster/armored_viking.png"), true)));
        event.registerEntityRenderer(MonsterEntities.ARMORED_SKELETON.get(), c -> new GeoNormalRenderer<>(c, VanillaHumanoidGeoModel.armor(c, Confluence.asResource("geo/entity/armored_skeleton.geo.json"), Confluence.asResource("textures/entity/monster/armored_skeleton.png"), true)));
        event.registerEntityRenderer(MonsterEntities.DECAYEDER.get(), c -> new VanillaHumanoidRenderer<>(c, VanillaHumanoidGeoModel.skeleton(c, MonsterEntities.DECAYEDER.getId())));
        event.registerEntityRenderer(MonsterEntities.GOBLIN_ARCHER.get(), c -> new VanillaHumanoidRenderer<>(c, new VanillaHumanoidGeoModel<>(c, MonsterEntities.GOBLIN_ARCHER.getId().withPrefix("goblin/"))));
        event.registerEntityRenderer(MonsterEntities.GOBLIN_PEON.get(), c -> new VanillaHumanoidRenderer<>(c, new VanillaHumanoidGeoModel<>(c, MonsterEntities.GOBLIN_PEON.getId().withPrefix("goblin/"))));
        event.registerEntityRenderer(MonsterEntities.GOBLIN_WARRIOR.get(), c -> new VanillaHumanoidRenderer<>(c, new VanillaHumanoidGeoModel<>(c, MonsterEntities.GOBLIN_WARRIOR.getId().withPrefix("goblin/"))));
        event.registerEntityRenderer(MonsterEntities.GOBLIN_THIEF.get(), c -> new VanillaHumanoidRenderer<>(c, new VanillaHumanoidGeoModel<>(c, MonsterEntities.GOBLIN_THIEF.getId().withPrefix("goblin/"))));
        event.registerEntityRenderer(MonsterEntities.GOBLIN_SCOUT.get(), c -> new VanillaHumanoidRenderer<>(c, new VanillaHumanoidGeoModel<>(c, MonsterEntities.GOBLIN_SCOUT.getId().withPrefix("goblin/"))));
        event.registerEntityRenderer(MonsterEntities.ANGER_GOBLIN.get(), c -> new VanillaHumanoidRenderer<>(c, new VanillaHumanoidGeoModel<>(c, Confluence.asResource("goblin/anger_goblin"))));
        /// 孢子僵尸与帽子蘑菇僵尸沿用僵尸新娘/僵尸新郎的人形动画，随原版僵尸摆臂与迈步。
        // 两种孢子僵尸的六个骨骼均由 move.walk / move.run 驱动，保留手持层即可。
        event.registerEntityRenderer(MonsterEntities.SPORE_ZOMBIE.get(), c -> new VanillaHumanoidRenderer<>(c, new GeoNormalModel<>(MonsterEntities.SPORE_ZOMBIE.getId(), false)));
        event.registerEntityRenderer(MonsterEntities.HAT_SPORE_ZOMBIE.get(), c -> new VanillaHumanoidRenderer<>(c, new GeoNormalModel<>(MonsterEntities.HAT_SPORE_ZOMBIE.getId(), false)));
        event.registerEntityRenderer(MonsterEntities.ZOMBIE.get(), c -> new VanillaHumanoidRenderer<>(c, new ZombieGeoModel(c)));
        // 原版僵尸/骷髅转换来的独立类型：沿用原版模型与装备渲染
        event.registerEntityRenderer(MonsterEntities.RAINCOAT_ZOMBIE.get(), ZombieRenderer::new);
        event.registerEntityRenderer(MonsterEntities.FROZEN_ZOMBIE.get(), ZombieRenderer::new);
        event.registerEntityRenderer(MonsterEntities.PINK_FROZEN_ZOMBIE.get(), ZombieRenderer::new);
        event.registerEntityRenderer(MonsterEntities.SLIME_ZOMBIE.get(), SlimeZombieRenderer::new);
        event.registerEntityRenderer(MonsterEntities.UNDEAD_MINER.get(), net.minecraft.client.renderer.entity.SkeletonRenderer::new);
        event.registerEntityRenderer(MonsterEntities.DOCTOR_BONES.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.DOCTOR_BONES.getId(), false, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.THE_GROOM.get(), c -> new GeoNormalRenderer<>(c, VanillaHumanoidGeoModel.zombie(c, MonsterEntities.THE_GROOM.getId()), false, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.THE_BRIDE.get(), c -> new GeoNormalRenderer<>(c, VanillaHumanoidGeoModel.zombie(c, MonsterEntities.THE_BRIDE.getId()), false, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.FLYING_FISH.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.FLYING_FISH.getId(), false, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.ANTLION_LARVA.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.ANTLION_LARVA.getId(), false, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.SNOW_FLINX.get(), SnowFlinxMonsterRenderer::new);
        event.registerEntityRenderer(MonsterEntities.BASILISK.get(), c -> new GeoNormalRenderer<>(c, new GeoNormalModel<>(MonsterEntities.BASILISK.getId(), false)));
        event.registerEntityRenderer(MonsterEntities.BLOOD_ZOMBIE.get(), c -> new VanillaHumanoidRenderer<>(c, new GeoNormalModel<>(MonsterEntities.BLOOD_ZOMBIE.getId(), false)));
        event.registerEntityRenderer(MonsterEntities.MUMMY.get(), c -> new GeoNormalRenderer<>(c, new ContactHumanoidGeoModel<>(MonsterEntities.MUMMY.getId(), "RightArm", "LeftArm")));
        event.registerEntityRenderer(MonsterEntities.DARK_MUMMY.get(), c -> new GeoNormalRenderer<>(c, new ContactHumanoidGeoModel<>(MonsterEntities.DARK_MUMMY.getId(), "RightArm", "LeftArm")));
        event.registerEntityRenderer(MonsterEntities.BLOOD_MUMMY.get(), c -> new GeoNormalRenderer<>(c, new ContactHumanoidGeoModel<>(MonsterEntities.BLOOD_MUMMY.getId(), "RightArm", "LeftArm")));
        event.registerEntityRenderer(MonsterEntities.LIGHT_MUMMY.get(), c -> new GeoNormalRenderer<>(c, new ContactHumanoidGeoModel<>(MonsterEntities.LIGHT_MUMMY.getId(), "RightArm", "LeftArm")));
        event.registerEntityRenderer(MonsterEntities.DARK_LAMIA.get(), c -> new GeoNormalRenderer<>(c, new ContactHumanoidGeoModel<>(MonsterEntities.DARK_LAMIA.getId(), "right_arm", "left_arm")));
        event.registerEntityRenderer(MonsterEntities.LIGHT_LAMIA.get(), c -> new GeoNormalRenderer<>(c, new ContactHumanoidGeoModel<>(MonsterEntities.LIGHT_LAMIA.getId(), "right_arm", "left_arm")));
        event.registerEntityRenderer(MonsterEntities.GHOUL.get(), c -> new GeoNormalRenderer<>(c, new ContactHumanoidGeoModel<>(MonsterEntities.GHOUL.getId(), "hand_right", "hand_left")));
        event.registerEntityRenderer(MonsterEntities.TAINTED_GHOUL.get(), c -> new GeoNormalRenderer<>(c, new ContactHumanoidGeoModel<JumpingWarriorMonster>(MonsterEntities.TAINTED_GHOUL.getId(), "hand_right", "hand_left").withAltAnimations(Confluence.asResource("ghoul"))));
        event.registerEntityRenderer(MonsterEntities.VILE_GHOUL.get(), c -> new GeoNormalRenderer<>(c, new ContactHumanoidGeoModel<JumpingWarriorMonster>(MonsterEntities.VILE_GHOUL.getId(), "hand_right", "hand_left").withAltAnimations(Confluence.asResource("ghoul"))));
        event.registerEntityRenderer(MonsterEntities.DREAMER_GHOUL.get(), c -> new GeoNormalRenderer<>(c, new ContactHumanoidGeoModel<JumpingWarriorMonster>(MonsterEntities.DREAMER_GHOUL.getId(), "hand_right", "hand_left").withAltAnimations(Confluence.asResource("ghoul"))));
        event.registerEntityRenderer(MonsterEntities.WYVERN.get(), c -> new WyvernRenderer<>(c, 1.0F));
        event.registerEntityRenderer(MonsterEntities.WYVERN_SEGMENT.get(), c -> new WormPartRenderer(c, MonsterEntities.WYVERN.get(), 1.0F, true));
        event.registerEntityRenderer(MonsterEntities.ARCH_WYVERN.get(), c -> new WyvernRenderer<>(c, 1.25F));
        event.registerEntityRenderer(MonsterEntities.ARCH_WYVERN_SEGMENT.get(), c -> new WormPartRenderer(c, MonsterEntities.ARCH_WYVERN.get(), 1.25F, true));
        event.registerEntityRenderer(MonsterEntities.DEVOURER.get(), c -> new WormHeadRenderer<>(c, MonsterEntities.DEVOURER.getId(), 2.0F));
        event.registerEntityRenderer(MonsterEntities.DEVOURER_SEGMENT.get(), c -> new WormPartRenderer(c, MonsterEntities.DEVOURER.get(), 2.0F, false));
        event.registerEntityRenderer(MonsterEntities.WORLD_FEEDER.get(), c -> new WormHeadRenderer<>(c, MonsterEntities.WORLD_FEEDER.getId(), 1.0F));
        event.registerEntityRenderer(MonsterEntities.WORLD_FEEDER_SEGMENT.get(), c -> new WormPartRenderer(c, MonsterEntities.WORLD_FEEDER.get(), 1.0F, false));
        event.registerEntityRenderer(MonsterEntities.GIANT_WORM.get(), c -> new WormHeadRenderer<>(c, MonsterEntities.GIANT_WORM.getId(), 2.0F));
        event.registerEntityRenderer(MonsterEntities.GIANT_WORM_SEGMENT.get(), c -> new WormPartRenderer(c, MonsterEntities.GIANT_WORM.get(), 2.0F, false));
        event.registerEntityRenderer(MonsterEntities.DIGGER.get(), c -> new WormHeadRenderer<>(c, MonsterEntities.DIGGER.getId(), 1.0F));
        event.registerEntityRenderer(MonsterEntities.DIGGER_SEGMENT.get(), c -> new WormPartRenderer(c, MonsterEntities.DIGGER.get(), 1.0F, false));
        event.registerEntityRenderer(MonsterEntities.LEECH.get(), c -> new WormHeadRenderer<>(c, MonsterEntities.LEECH.getId(), 2.0F));
        event.registerEntityRenderer(MonsterEntities.LEECH_SEGMENT.get(), c -> new WormPartRenderer(c, MonsterEntities.LEECH.get(), 2.0F, false));
        event.registerEntityRenderer(MonsterEntities.BONE_SERPENT.get(), c -> new WormHeadRenderer<>(c, MonsterEntities.BONE_SERPENT.getId(), 2.0F));
        event.registerEntityRenderer(MonsterEntities.BONE_SERPENT_SEGMENT.get(), c -> new WormPartRenderer(c, MonsterEntities.BONE_SERPENT.get(), 2.0F, false));
        event.registerEntityRenderer(MonsterEntities.WITHER_BONE_SERPENT.get(), c -> new WormHeadRenderer<>(c, MonsterEntities.WITHER_BONE_SERPENT.getId(), 2.0F));
        event.registerEntityRenderer(MonsterEntities.WITHER_BONE_SERPENT_SEGMENT.get(), c -> new WormPartRenderer(c, MonsterEntities.WITHER_BONE_SERPENT.get(), 2.0F, false));
        event.registerEntityRenderer(MonsterEntities.CURSED_SKULL.get(), c -> new GeoNegativeVolumeRenderer<>(c, new GeoNormalModel<>(MonsterEntities.CURSED_SKULL.getId()), true, 1.0F, 0.0F).addBoneToGlow("outline"));
        event.registerEntityRenderer(MonsterEntities.ICE_TORTOISE.get(), c -> new GeoNormalRenderer<>(c, new ExplicitGeoModel<>(Confluence.asResource("geo/entity/giant_tortoise.geo.json"), Confluence.asResource("textures/entity/monster/ice_tortoise.png"), Confluence.asResource("animations/entity/giant_tortoise.animation.json"))));
        event.registerEntityRenderer(MonsterEntities.DRIPPLER.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.DRIPPLER.getId(), false, 2.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.GHOST.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.GHOST.getId()));
        event.registerEntityRenderer(MonsterEntities.DERPLING.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.DERPLING.getId()));
        event.registerEntityRenderer(MonsterEntities.HERPLING.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.HERPLING.getId()));
        event.registerEntityRenderer(MonsterEntities.METEOR_HEAD.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.METEOR_HEAD.getId(), true, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.GRANITE_GOLEM.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.GRANITE_GOLEM.getId(), false, 1.3F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.SAND_POACHER.get(), c -> ModClientConfigs.ENABLE_NON_SPIDER_MODEL.get()
                ? new ReplacedSpiderRenderer<>(c, "spider", MonsterEntities.SAND_POACHER.get())
                : new GeoNormalRenderer<>(c, MonsterEntities.SAND_POACHER.getId()));
        event.registerEntityRenderer(MonsterEntities.SHARK.get(), c -> new GeoNormalRenderer<>(c, new GeoNormalModel<>(MonsterEntities.SHARK.getId(), true, MonsterEntities.SHARK.getId().withPrefix("shark/")), true, 1.0F, -0.10625F));
        event.registerEntityRenderer(MonsterEntities.GRANITE_ELEMENTAL.get(), c -> new GeoNegativeVolumeRenderer<>(c, new GeoNormalModel<>(MonsterEntities.GRANITE_ELEMENTAL.getId()), true, 1.0F, 0.0F).addBoneToGlow("Core"));
        event.registerEntityRenderer(MonsterEntities.ANGLER_FISH.get(), c -> new GeoNegativeVolumeRenderer<>(c, new GeoNormalModel<>(MonsterEntities.ANGLER_FISH.getId(), false), true, 1.0F, -0.1875F).addBoneToGlow("light"));
        event.registerEntityRenderer(MonsterEntities.GIANT_SHELLY.get(), c -> new GeoNormalRenderer<>(c, new VariantTextureGeoModel<>(Confluence.asResource("geo/entity/giant_shelly.geo.json"), Confluence.asResource("animations/entity/giant_shelly.animation.json"), shelly -> Confluence.asResource(shelly.getVariant() == 0 ? "textures/entity/giant_shelly/purple.png" : "textures/entity/giant_shelly/yellow.png"))));
        event.registerEntityRenderer(MonsterEntities.CRAWDAD.get(), c -> new GeoNormalRenderer<>(c, new VariantTextureGeoModel<>(Confluence.asResource("geo/entity/crawdad.geo.json"), Confluence.asResource("animations/entity/crawdad.animation.json"), crawdad -> Confluence.asResource(crawdad.getVariant() == 0 ? "textures/entity/crawdad/blue.png" : "textures/entity/crawdad/red.png"))));
        event.registerEntityRenderer(MonsterEntities.CLUMSY_BALLOON_SLIME.get(), MissingModelRenderer::new); // todo 专用模型
        event.registerEntityRenderer(BossEntities.THE_DESTROYER_PROBE.get(), DestroyerProbeRenderer::new);
        event.registerEntityRenderer(BossEntities.QUEEN_BEE.get(), QueenBeeRenderer::new);
        event.registerEntityRenderer(BossEntities.BRAIN_OF_CTHULHU.get(), BrainOfCthulhuRenderer::new);
        event.registerEntityRenderer(BossEntities.BRAIN_FAKE.get(), BrainFakeRenderer::new);
        event.registerEntityRenderer(BossEntities.SKELETRON.get(), SkeletronBossRenderer::new);
        event.registerEntityRenderer(BossEntities.SKELETRON_HAND.get(), SkeletronBossHandRenderer::new);
        event.registerEntityRenderer(BossEntities.DUNGEON_GUARDIAN.get(), DungeonGuardianRenderer::new);
        event.registerEntityRenderer(BossEntities.RETINAZER.get(), TwinEyeDissolveRenderer::retinazer);
        event.registerEntityRenderer(BossEntities.SPAZMATISM.get(), TwinEyeDissolveRenderer::spazmatism);
        event.registerEntityRenderer(BossEntities.SKELETRON_PRIME.get(), SkeletronPrimeBossRenderer::new);
        event.registerEntityRenderer(BossEntities.SKELETRON_PRIME_PART.get(), SkeletronPrimeArmRenderer::new);
        event.registerEntityRenderer(BossEntities.WALL_OF_FLESH.get(), WallOfFleshRenderer::new);
        event.registerEntityRenderer(BossEntities.PLANTERA.get(), PlanteraRenderer::new);
        event.registerEntityRenderer(BossEntities.EMPRESS_OF_LIGHT.get(), ctx -> new BossGeoRenderer<>(ctx, new GeoNormalModel<EmpressOfLight>(Confluence.asResource("boss/empress_of_light"), false) {
            @Override
            public ResourceLocation getTextureResource(EmpressOfLight queen) {
                return queen.secondPhase() ? Confluence.asResource("textures/entity/boss/empress_of_light_2.png") : super.getTextureResource(queen);
            }

            @Override
            public RenderType getRenderType(EmpressOfLight queen, ResourceLocation texture) {
                return ModRenderTypes.entityEmissiveCutout(texture);
            }
        }, true, 0.75F, 0F));
        event.registerEntityRenderer(BossEntities.EMPRESS_OF_LIGHT_PROJECTILE.get(), EmpressOfLightProjectileRenderer::new);
        event.registerEntityRenderer(BossEntities.DUKE_FISHRON.get(), ctx -> new FishronGeoRenderer<>(ctx, "duke_fishron", new DukeFishronGeoModel()));
        event.registerEntityRenderer(BossEntities.SHARKRON.get(), ctx -> new FishronGeoRenderer<>(ctx, "sharkron"));
        event.registerEntityRenderer(BossEntities.FISHRON_TORNADO.get(), NoopRenderer::new);
        event.registerEntityRenderer(BossEntities.FISHRON_FLOOD.get(), NoopRenderer::new);
        event.registerEntityRenderer(BossEntities.DETONATING_BUBBLE.get(), ctx -> new GeoNoShadeRenderer<>(ctx, new QueenSlimePartModel<>("queen_slime_projectile", Confluence.asResource("textures/entity/boss/detonating_bubble.png"))));
        event.registerEntityRenderer(BossEntities.RAZORBLADE_TYPHOON.get(), NoopRenderer::new);
        event.registerEntityRenderer(BossEntities.SMALL_RAZORBLADE_TYPHOON.get(), NoopRenderer::new);
        event.registerEntityRenderer(BossEntities.PLANTERA_HOOK.get(), context -> new PlanteraPartRenderer<>(context, "plantera_hook"));
        event.registerEntityRenderer(BossEntities.PLANTERA_TENTACLE.get(), context -> new PlanteraPartRenderer<>(context, "plantera_tentacle"));
        event.registerEntityRenderer(BossEntities.LUNATIC_CULTIST.get(), MissingModelRenderer::new); // todo 专用模型
        event.registerEntityRenderer(BossEntities.LUNATIC_CULTIST_CLONE.get(), MissingModelRenderer::new); // todo 专用模型
        event.registerEntityRenderer(BossEntities.PHANTASM_DRAGON.get(), MissingModelRenderer::new); // todo 专用模型
        event.registerEntityRenderer(BossEntities.DEERCLOPS.get(), DeerclopsRenderer::new);
        event.registerEntityRenderer(BossEntities.HILL_OF_FLESH.get(), HillOfFleshRenderer::new);
        event.registerEntityRenderer(BossEntities.PRIME_ENDER_DRAGON.get(), PrimeEnderDragonRenderer::new);
        event.registerEntityRenderer(BossEntities.PRIME_ENDER_DRAGON_PART.get(), NoopRenderer::new);

        event.registerEntityRenderer(ACCUMULATING_ENERGY.get(), NoopRenderer::new);

        event.registerEntityRenderer(WHIP_ATTACK.get(), WhipAttackRenderer::new);
        event.registerEntityRenderer(COB_WHIP_SPIDER.get(), WhipEffectRenderer::new);
        event.registerEntityRenderer(COOL_WHIP_SNOWFLAKE.get(), WhipEffectRenderer::new);
        event.registerEntityRenderer(STARCRASH_METEOR.get(), WhipEffectRenderer::new);
        event.registerEntityRenderer(VULGAR_DISPLAY_OF_FLOWER_PETAL.get(), WhipEffectRenderer::new);
        event.registerEntityRenderer(DARK_HARVEST_SCYTHE.get(), WhipEffectRenderer::new);
        event.registerEntityRenderer(CONSTELLATION_STAR.get(), WhipEffectRenderer::new);
        event.registerEntityRenderer(POSSESSION_EYE.get(), WhipEffectRenderer::new);
        event.registerEntityRenderer(YOYO.get(), YoyoRenderer::new);
        event.registerEntityRenderer(CHIK_CRYSTAL.get(), NoopRenderer::new);
        event.registerEntityRenderer(KRAKEN_WAVE.get(), NoopRenderer::new);
        event.registerEntityRenderer(CTHULHU_EYE_PROJECTILE.get(), CthulhuEyeProjectileRenderer::new);
        event.registerEntityRenderer(CASCADE_FIRE.get(), NoopRenderer::new);
        event.registerEntityRenderer(TERRARIAN_PROJECTILE.get(), TerrarianProjectileRenderer::new);

        event.registerEntityRenderer(MonsterEntities.ANGRY_NIMBUS.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.ANGRY_NIMBUS.getId(), false, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.GALE.get(), c -> new GeoNormalRenderer<>(c, new CreatureModel<>(MonsterEntities.GALE.getId())));
        event.registerEntityRenderer(MonsterEntities.ANGRY_TUMBLER.get(), c -> new GeoNormalRenderer<>(c, new AngryTumblerModel(), false, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.ANTLION.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.ANTLION.getId(), false, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.ANTLION_CHARGER.get(), c -> new GeoNormalRenderer<>(c, new ExplicitGeoModel<>(Confluence.asResource("geo/entity/antlion.geo.json"), Confluence.asResource("textures/entity/monster/antlion.png"), Confluence.asResource("animations/entity/antlion_charger.animation.json")), false, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.ANTLION_SWARMER.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.ANTLION_SWARMER.getId(), true, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.ARAPAIMA.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.ARAPAIMA.getId(), true, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.BLACK_RECLUSE.get(), c -> ModClientConfigs.ENABLE_NON_SPIDER_MODEL.get()
                ? new ReplacedSpiderRenderer<>(c, "spider", MonsterEntities.BLACK_RECLUSE.get())
                : new ClimbingSpiderRenderer(c, "spider/black_recluse"));
        event.registerEntityRenderer(MonsterEntities.BLOODY_SPORE.get(), c -> new BloodySporeRenderer(c, MonsterEntities.BLOODY_SPORE.getId()));
        event.registerEntityRenderer(EntityType.SPIDER, c -> ModClientConfigs.ENABLE_NON_SPIDER_MODEL.get()
                ? new ReplacedSpiderRenderer<>(c, "spider", EntityType.SPIDER)
                : new SpiderRenderer<>(c));
        event.registerEntityRenderer(EntityType.CAVE_SPIDER, c -> ModClientConfigs.ENABLE_NON_SPIDER_MODEL.get()
                ? new ReplacedSpiderRenderer<>(c, "cave_spider", EntityType.CAVE_SPIDER)
                : new CaveSpiderRenderer(c));
        event.registerEntityRenderer(MonsterEntities.BLOOD_CRAWLER.get(), c -> ModClientConfigs.ENABLE_NON_SPIDER_MODEL.get()
                ? new ReplacedSpiderRenderer<>(c, "blood_crawler", MonsterEntities.BLOOD_CRAWLER.get())
                : new GeoNormalRenderer<>(c, MonsterEntities.BLOOD_CRAWLER.getId()));
        event.registerEntityRenderer(MonsterEntities.BLOOD_FEEDER.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.BLOOD_FEEDER.getId(), true, 1.2F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.BLOOD_JELLY.get(), c -> new JellyFishRenderer(c, new ExplicitGeoModel<>(Confluence.asResource("geo/entity/blood_jelly.geo.json"), Confluence.asResource("textures/entity/monster/blood_jelly.png"), Confluence.asResource("animations/entity/blood_jelly.animation.json")), 0.0F, true));
        event.registerEntityRenderer(MonsterEntities.BLOOD_TUMORS.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.BLOOD_TUMORS.getId()));
        event.registerEntityRenderer(MonsterEntities.BLUE_JELLYFISH.get(), c -> new JellyFishRenderer(c, ModClientSetups.jellyfishModel("blue")));
        event.registerEntityRenderer(MonsterEntities.BONE_BITER.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.BONE_BITER.getId(), true, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.CHAOS_ELEMENTAL.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.CHAOS_ELEMENTAL.getId()));
        event.registerEntityRenderer(MonsterEntities.CLINGER.get(), c -> new TetheredPlantRenderer(c, MonsterEntities.CLINGER.get()));
        event.registerEntityRenderer(MonsterEntities.CORRUPTOR.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.CORRUPTOR.getId(), true, 1.15F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.CORRUPT_GOLDFISH.get(), c -> new GeoNormalRenderer<>(c, new ExplicitGeoModel<>(Confluence.asResource("geo/entity/animal/goldfish.geo.json"), Confluence.asResource("textures/entity/monster/corrupt_goldfish.png"), Confluence.asResource("animations/entity/animal/goldfish.animation.json"))));
        event.registerEntityRenderer(MonsterEntities.CORRUPT_PENGUIN.get(), c -> new GeoNormalRenderer<>(c, new ExplicitGeoModel<>(Confluence.asResource("geo/entity/animal/penguin.geo.json"), Confluence.asResource("textures/entity/monster/corrupt_penguin.png"), Confluence.asResource("animations/entity/animal/penguin.animation.json"))));
        event.registerEntityRenderer(MonsterEntities.CRIMERA.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.CRIMERA.getId(), true, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.CRYSTAL_THRESHER.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.CRYSTAL_THRESHER.getId(), true, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.DARK_CASTER.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.DARK_CASTER.getId()));
        event.registerEntityRenderer(MonsterEntities.DEMON.get(), c -> new DemonRenderer(c, MonsterEntities.DEMON.getId(), 1.0F));
        event.registerEntityRenderer(MonsterEntities.DEMON_EYE.get(), DemonEyeRenderer::new);
        event.registerEntityRenderer(MonsterEntities.DESERT_SPIRIT.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.DESERT_SPIRIT.getId(), false, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.EATER_OF_SOULS.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.EATER_OF_SOULS.getId(), true, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.ENCHANTED_SWORD.get(), MissingModelRenderer::new); // todo 专用模型
        event.registerEntityRenderer(MonsterEntities.FACE_MONSTER.get(), c -> new GeoNormalRenderer<>(c, new ContactHumanoidGeoModel<>(MonsterEntities.FACE_MONSTER.getId(), "RightArm", "LeftArm")));
        event.registerEntityRenderer(MonsterEntities.FIRE_IMP.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.FIRE_IMP.getId()));
        event.registerEntityRenderer(MonsterEntities.FLESH_REAVER.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.FLESH_REAVER.getId(), true, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.FUNGI_BULB.get(), c -> new TetheredPlantRenderer(c, MonsterEntities.FUNGI_BULB.get()));
        event.registerEntityRenderer(MonsterEntities.FUNGO_FISH.get(), c -> new JellyFishRenderer(c, new ExplicitGeoModel<>(Confluence.asResource("geo/entity/fungo_fish.geo.json"), Confluence.asResource("textures/entity/monster/fungo_fish.png"), Confluence.asResource("animations/entity/fungo_fish.animation.json")), 0.0F, true));
        event.registerEntityRenderer(MonsterEntities.GASTROPOD.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.GASTROPOD.getId(), false, 1.0F, -0.1875F));
        event.registerEntityRenderer(MonsterEntities.GIANT_ANTLION_SWARMER.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.ANTLION_SWARMER.getId(), true, 1.25F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.GIANT_FUNGI_BULB.get(), c -> new TetheredPlantRenderer(c, MonsterEntities.GIANT_FUNGI_BULB.get()));
        event.registerEntityRenderer(MonsterEntities.GIANT_TORTOISE.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.GIANT_TORTOISE.getId()));
        event.registerEntityRenderer(MonsterEntities.GNOME.get(), c -> new VanillaHumanoidRenderer<>(c,
                VanillaHumanoidGeoModel.standalone(c, Confluence.asResource("geo/entity/gnome.geo.json"), Confluence.asResource("textures/entity/monster/gnome.png"))));
        event.registerEntityRenderer(MonsterEntities.GOBLIN_SORCERER.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.GOBLIN_SORCERER.getId().withPrefix("goblin/")));
        event.registerEntityRenderer(MonsterEntities.GOBLIN_WARLOCK.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.GOBLIN_WARLOCK.getId().withPrefix("goblin/")));
        event.registerEntityRenderer(SHADOW_HAND.get(), c -> new GeoNormalRenderer<>(c, new ExplicitGeoModel<>(Confluence.asResource("geo/entity/proj/shadow_hand.geo.json"), Confluence.asResource("textures/entity/projectile/shadow_hand.png"), null)));
        event.registerEntityRenderer(MonsterEntities.GREEN_JELLYFISH.get(), c -> new JellyFishRenderer(c, ModClientSetups.jellyfishModel("green")));
        event.registerEntityRenderer(MonsterEntities.HARPY.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.HARPY.getId()));
        event.registerEntityRenderer(MonsterEntities.HOPLITE.get(), c -> new GeoNormalRenderer<>(c, new HopliteModel(c)));
        event.registerEntityRenderer(MonsterEntities.HORNET.get(), c -> new GeoNormalRenderer<>(c, new GeoNormalModel<>(MonsterEntities.HORNET.getId(), false), true, 1.0F, 0.2F));
        event.registerEntityRenderer(ModEntities.FORBIDDEN_SIGN.get(), ForbiddenSignRenderer::new);
        event.registerEntityRenderer(ModEntities.CRYSTAL_LEAF.get(), CrystalLeafRenderer::new);
        event.registerEntityRenderer(ModEntities.CRYSTAL_LEAF_SHOT.get(), c -> new LaserProjectileRenderer<>(c, 0xE8FFD8, 0x65D64D, 0x1F7A1F));
        event.registerEntityRenderer(ModEntities.FORBIDDEN_DUST_BEAM.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.ANCIENT_STORM.get(), NoopRenderer::new);
        event.registerEntityRenderer(MonsterEntities.ICE_ELEMENTAL.get(), c -> new FullbrightGeoRenderer<IceElemental>(c, MonsterEntities.ICE_ELEMENTAL.getId()));
        event.registerEntityRenderer(MonsterEntities.ICE_GOLEM.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.ICE_GOLEM.getId(), false, 2.0F, -0.021875F));
        event.registerEntityRenderer(MonsterEntities.ICY_MERMAN.get(), c -> new GeoNormalRenderer<>(c, VanillaHumanoidGeoModel.armor(c, Confluence.asResource("geo/entity/icy_merman.geo.json"), Confluence.asResource("textures/entity/monster/icy_merman.png"), true), false, 1.0F, 0.015625F));
        event.registerEntityRenderer(MonsterEntities.JUNGLE_CREEPER.get(), c -> ModClientConfigs.ENABLE_NON_SPIDER_MODEL.get()
                ? new ReplacedSpiderRenderer<>(c, "spider", MonsterEntities.JUNGLE_CREEPER.get())
                : new ClimbingSpiderRenderer(c, "spider/jungle"));
        event.registerEntityRenderer(MonsterEntities.LITTLE_HORNET.get(), c -> new GeoNormalRenderer<>(c, new GeoNormalModel<>(MonsterEntities.LITTLE_HORNET.getId(), false), true, 1.0F, 0.1F));
        event.registerEntityRenderer(MonsterEntities.MAN_EATER.get(), c -> new SnatcherRenderer(c, MonsterEntities.MAN_EATER.getId()));
        event.registerEntityRenderer(MonsterEntities.MARTIAN_PROBE.get(), MartianProbeRenderer::new);
        event.registerEntityRenderer(MonsterEntities.MARTIAN_ENGINEER.get(), c -> new GeoNormalRenderer<>(c,
                new ExplicitGeoModel<>(Confluence.asResource("geo/entity/martian_engineer.geo.json"),
                        Confluence.asResource("textures/entity/monster/martian_engineer.png"),
                        Confluence.asResource("animations/entity/martian_engineer.animation.json"))));
        event.registerEntityRenderer(MonsterEntities.MARTIAN_OFFICER.get(), MartianOfficerRenderer::new);
        event.registerEntityRenderer(MonsterEntities.MARTIAN_WALKER.get(), MartianWalkerRenderer::new);
        event.registerEntityRenderer(MonsterEntities.BRAIN_SCRAMBLER.get(), c -> new GeoNormalRenderer<>(c, new ExplicitGeoModel<>(Confluence.asResource("geo/entity/brain_scrambler.geo.json"), Confluence.asResource("textures/entity/monster/brain_scrambler.png"), Confluence.asResource("animations/entity/brain_scrambler.animation.json")), false, 1.3F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.GRAY_GRUNT.get(), c -> new GeoNormalRenderer<>(c, new ExplicitGeoModel<>(Confluence.asResource("geo/entity/gray_grunt.geo.json"), Confluence.asResource("textures/entity/monster/gray_grunt.png"), Confluence.asResource("animations/entity/gray_grunt.animation.json")), false, 1.3F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.GIGAZAPPER_AF2.get(), c -> new GeoNormalRenderer<>(c, new ExplicitGeoModel<>(Confluence.asResource("geo/entity/gigazapper_af2.geo.json"), Confluence.asResource("textures/entity/monster/gigazapper_af2.png"), Confluence.asResource("animations/entity/gigazapper_af2.animation.json")), false, 1.3F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.GIGAZAPPER.get(), c -> new GeoNormalRenderer<>(c, new ExplicitGeoModel<>(Confluence.asResource("geo/entity/gigazapper.geo.json"), Confluence.asResource("textures/entity/monster/gigazapper.png"), Confluence.asResource("animations/entity/gigazapper.animation.json")), false, 1.3F, 0.0F));
        event.registerEntityRenderer(ELECTRIC_SPEAR.get(), NoopRenderer::new);
        Map<MonsterLaser.Variant, LaserProjectileRenderer.Style> laserStyles = new EnumMap<>(MonsterLaser.Variant.class);
        for (MonsterLaser.Variant variant : MonsterLaser.Variant.values()) {
            laserStyles.put(variant, new LaserProjectileRenderer.Style(variant.innerColor(), variant.middleColor(), variant.outerColor()));
        }
        event.registerEntityRenderer(MARTIAN_REINFORCEMENT.get(), MartianReinforcementRenderer::new);
        event.registerEntityRenderer(MONSTER_LASER.get(), c -> new LaserProjectileRenderer<MonsterLaser>(c, laser -> laserStyles.get(laser.variant())));
        event.registerEntityRenderer(MonsterEntities.TESLA_TURRET.get(), c -> new GeoNormalRenderer<>(c,
                new ExplicitGeoModel<>(Confluence.asResource("geo/entity/tesla_turret.geo.json"),
                        Confluence.asResource("textures/entity/monster/tesla_turret.png"),
                        Confluence.asResource("animations/entity/tesla_turret.animation.json"))));
        event.registerEntityRenderer(MonsterEntities.RAY_GUNNER.get(), c -> new GeoNormalRenderer<>(c,
                new ExplicitGeoModel<RayGunner>(Confluence.asResource("geo/entity/ray_gunner.geo.json"),
                        Confluence.asResource("textures/entity/monster/ray_gunner.png"),
                        Confluence.asResource("animations/entity/ray_gunner.animation.json")).setHeadName("head")));
        event.registerEntityRenderer(MonsterEntities.SCUTLIX.get(), c -> new GeoNormalRenderer<>(c,
                new ExplicitGeoModel<>(Confluence.asResource("geo/entity/scutlix.geo.json"),
                        Confluence.asResource("textures/entity/monster/scutlix.png"),
                        Confluence.asResource("animations/entity/scutlix.animation.json"))));
        event.registerEntityRenderer(MonsterEntities.MOSS_HORNET.get(), c -> new GeoNormalRenderer<>(c, new GeoNormalModel<>(MonsterEntities.MOSS_HORNET.getId(), false), true, 1.0F, -0.085108F));
        event.registerEntityRenderer(MonsterEntities.NYMPH.get(), c -> new GeoNormalRenderer<>(c, new NymphModel(MonsterEntities.NYMPH.getId())));
        event.registerEntityRenderer(MonsterEntities.OLD_SHAKING_CHEST.get(), OldShakingChestRenderer::new);
        event.registerEntityRenderer(MonsterEntities.PINK_JELLYFISH.get(), c -> new JellyFishRenderer(c, ModClientSetups.jellyfishModel("pink")));
        event.registerEntityRenderer(MonsterEntities.PIRANHA.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.PIRANHA.getId(), true, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.PIRATES_CURSE.get(), c -> new FullbrightGeoRenderer<PirateFlyingMonster>(c, MonsterEntities.PIRATES_CURSE.getId(), -0.75F));
        event.registerEntityRenderer(NpcEntities.PIRATE.get(), c -> new VanillaHumanoidRenderer<>(c,
                VanillaHumanoidGeoModel.standalone(c, Confluence.asResource("geo/entity/npc/pirate.geo.json"),
                        Confluence.asResource("textures/entity/npc/pirate.png")), "Left Arm", "Right Arm"));
        event.registerEntityRenderer(MonsterEntities.PIRATE_CAPTAIN.get(), c -> new VanillaHumanoidRenderer<>(c,
                VanillaHumanoidGeoModel.standalone(c, Confluence.asResource("geo/entity/pirate_captain.geo.json"),
                        Confluence.asResource("textures/entity/monster/pirate_captain.png")), "Left Arm", "Right Arm"));
        event.registerEntityRenderer(MonsterEntities.PIRATE_CORSAIR.get(), c -> new VanillaHumanoidRenderer<>(c,
                VanillaHumanoidGeoModel.standalone(c, Confluence.asResource("geo/entity/pirate_corsair.geo.json"),
                        Confluence.asResource("textures/entity/monster/pirate_corsair.png")), "Left Arm", "Right Arm"));
        event.registerEntityRenderer(MonsterEntities.PIRATE_CROSSBOWER.get(), c -> new VanillaHumanoidRenderer<>(c,
                VanillaHumanoidGeoModel.standalone(c, Confluence.asResource("geo/entity/pirate_crossbower.geo.json"),
                        Confluence.asResource("textures/entity/monster/pirate_crossbower.png")), "Left Arm", "Right Arm"));
        event.registerEntityRenderer(MonsterEntities.PIRATE_DEADEYE.get(), c -> new VanillaHumanoidRenderer<>(c,
                VanillaHumanoidGeoModel.standalone(c, Confluence.asResource("geo/entity/pirate_deadeye.geo.json"),
                        Confluence.asResource("textures/entity/monster/pirate_deadeye.png")), "LeftArm", "RightArm"));
        event.registerEntityRenderer(MonsterEntities.PIRATE_DECKHAND.get(), c -> new VanillaHumanoidRenderer<>(c,
                VanillaHumanoidGeoModel.standalone(c, Confluence.asResource("geo/entity/pirate_corsair.geo.json"),
                        Confluence.asResource("textures/entity/monster/pirate_deckhand.png")), "Left Arm", "Right Arm"));
        event.registerEntityRenderer(MonsterEntities.PIRATE_PARROT.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.PIRATE_PARROT.getId()));
        event.registerEntityRenderer(MonsterEntities.PIXIE.get(), c -> new FullbrightGeoRenderer<>(c, MonsterEntities.PIXIE.getId()).setBoneToGlow(List.of("Outline", "Outline2", "Outline3"), List.of("bone", "bone2", "bone3")));
        event.registerEntityRenderer(MonsterEntities.POSSESSED_ARMOR.get(), c -> new GeoNormalRenderer<>(c, VanillaHumanoidGeoModel.standalone(c, Confluence.asResource("geo/entity/possessed_armor.geo.json"), Confluence.asResource("textures/entity/monster/possessed_armor.png"))));
        event.registerEntityRenderer(MonsterEntities.RED_DEVIL.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.RED_DEVIL.getId(), false, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.ROCK_GOLEM.get(), c -> new GeoNormalRenderer<>(c, new GeoNormalModel<>(MonsterEntities.ROCK_GOLEM.getId(), false), false, 1.3F, -0.05F));
        event.registerEntityRenderer(MonsterEntities.RUNE_WIZARD.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.RUNE_WIZARD.getId(), false, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.SAND_SHARK.get(), c -> new GeoNormalRenderer<>(c, new GeoNormalModel<>(MonsterEntities.SAND_SHARK.getId(), true, MonsterEntities.SAND_SHARK.getId().withPrefix("shark/")), true, 1.0F, 0.0F));
        /// 幻鬼整体就是一根 `head` 骨骼，关闭头部朝向追踪，避免整只随玩家相对视角俯仰/偏航。
        event.registerEntityRenderer(MonsterEntities.SHADOWFLAME_APPARITION.get(), c -> new GeoNormalRenderer<>(c, new GeoNormalModel<>(MonsterEntities.SHADOWFLAME_APPARITION.getId(), false, MonsterEntities.SHADOWFLAME_APPARITION.getId().withPrefix("goblin/"))));
        event.registerEntityRenderer(MonsterEntities.SNATCHER.get(), c -> new SnatcherRenderer(c, MonsterEntities.SNATCHER.getId()));
        event.registerEntityRenderer(MonsterEntities.TIM.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.TIM.getId(), false, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.TOMB_CRAWLER.get(), c -> new WormHeadRenderer<>(c, MonsterEntities.TOMB_CRAWLER.getId(), 2.0F));
        event.registerEntityRenderer(MonsterEntities.TOMB_CRAWLER_SEGMENT.get(), c -> new WormPartRenderer(c, MonsterEntities.TOMB_CRAWLER.get(), 2.0F, false));
        event.registerEntityRenderer(MonsterEntities.UNICORN.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.UNICORN.getId()));
        event.registerEntityRenderer(MonsterEntities.VICIOUS_GOLDFISH.get(), c -> new GeoNormalRenderer<>(c, new ExplicitGeoModel<>(Confluence.asResource("geo/entity/animal/goldfish.geo.json"), Confluence.asResource("textures/entity/monster/vicious_goldfish.png"), Confluence.asResource("animations/entity/animal/goldfish.animation.json"))));
        event.registerEntityRenderer(MonsterEntities.VICIOUS_PENGUIN.get(), c -> new GeoNormalRenderer<>(c, new ExplicitGeoModel<>(Confluence.asResource("geo/entity/animal/penguin.geo.json"), Confluence.asResource("textures/entity/monster/vicious_penguin.png"), Confluence.asResource("animations/entity/animal/penguin.animation.json"))));
        event.registerEntityRenderer(MonsterEntities.VOODOO_DEMON.get(), c -> new DemonRenderer(c, MonsterEntities.VOODOO_DEMON.getId(), 1.1F));
        event.registerEntityRenderer(MonsterEntities.WALL_CREEPER.get(), c -> ModClientConfigs.ENABLE_NON_SPIDER_MODEL.get()
                ? new ReplacedSpiderRenderer<>(c, "spider", MonsterEntities.WALL_CREEPER.get())
                : new ClimbingSpiderRenderer(c, "spider/wall_creeper"));
        event.registerEntityRenderer(MonsterEntities.WANDERING_EYE_FISH.get(), c -> new GeoNormalRenderer<>(c, new GeoNormalModel<>(MonsterEntities.WANDERING_EYE_FISH.getId(), false), true, 1.2F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.WATER_BOLT_MIMIC.get(), c -> new GeoNormalRenderer<>(c, MonsterEntities.WATER_BOLT_MIMIC.getId(), false, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.WRAITH.get(), c -> new GeoNormalRenderer<>(c, VanillaHumanoidGeoModel.armor(c, Confluence.asResource("geo/item/armor/wraith_armor.geo.json"), Confluence.asResource("textures/item/armor/model/wraith_armor.png"), false)));
        event.registerEntityRenderer(MonsterEntities.ZOMBIE_MERMAN.get(), c -> new GeoNormalRenderer<>(c, VanillaHumanoidGeoModel.armor(c, Confluence.asResource("geo/entity/zombie_merman.geo.json"), Confluence.asResource("textures/entity/monster/zombie_merman.png"), true), false, 1.0F, 0.0F));
        event.registerEntityRenderer(CritterEntities.BUNNY.get(), context -> new BunnyRenderer<>(context));
        event.registerEntityRenderer(CritterEntities.PENGUIN.get(), CritterRenderer::new);
        event.registerEntityRenderer(CritterEntities.MYSTIC_FROG.get(), c -> new GeoNormalRenderer<>(c, new MysticFrogModel(c)));
        event.registerEntityRenderer(CritterEntities.GOLDFISH.get(), c -> new GeoNormalRenderer<>(c, new ExplicitGeoModel<>(Confluence.asResource("geo/entity/animal/goldfish.geo.json"), Confluence.asResource("textures/entity/animal/goldfish.png"), Confluence.asResource("animations/entity/animal/goldfish.animation.json")), false, 1.0F, 0.1875F));
        event.registerEntityRenderer(CritterEntities.EXPLOSIVE_BUNNY.get(), context -> new BunnyRenderer<>(context));
        event.registerEntityRenderer(CritterEntities.HOSTILE_BUNNY.get(), context -> new BunnyRenderer<>(context));
        event.registerEntityRenderer(CritterEntities.BIRD.get(), CritterRenderer::new);
        event.registerEntityRenderer(CritterEntities.BLUE_JAY.get(), CritterRenderer::new);
        event.registerEntityRenderer(CritterEntities.CARDINAL.get(), CritterRenderer::new);
        event.registerEntityRenderer(CritterEntities.SQUIRREL.get(), CritterRenderer::new);
        event.registerEntityRenderer(CritterEntities.DUCK.get(), CritterRenderer::new);
        event.registerEntityRenderer(CritterEntities.CRAB.get(), CritterRenderer::new);
        event.registerEntityRenderer(CritterEntities.WORM.get(), CritterRenderer::new);
        event.registerEntityRenderer(CritterEntities.BUTTERFLY.get(), CritterRenderer::new);
        event.registerEntityRenderer(CritterEntities.FAIRY.get(), c -> FullbrightGeoRenderer.<Fairy>forCritter(c).setBoneToGlow(List.of("Outline", "Outline2", "Outline3", "Outline4", "Outline5"), List.of("Body", "Internal", "Internal2", "Internal3", "Internal4")));
        event.registerEntityRenderer(CritterEntities.FEALING.get(), FealingRenderer::new);
        event.registerEntityRenderer(CritterEntities.GLOWING_SNAIL.get(), SnailRenderer::new);
        event.registerEntityRenderer(CritterEntities.GRUBBY.get(), CritterRenderer::new);
        event.registerEntityRenderer(CritterEntities.BUGGY.get(), CritterRenderer::new);
        event.registerEntityRenderer(CritterEntities.GLOWING_MOOSHROOM.get(), c -> new MushroomAnimalRenderer<>(c, Confluence.asResource("animal/glowing_mooshroom")));
        event.registerEntityRenderer(CritterEntities.CLOUD_SHEEP.get(), CritterRenderer::new);
        event.registerEntityRenderer(CritterEntities.CLUCKSHROOM.get(), c -> new MushroomAnimalRenderer<>(c, Confluence.asResource("animal/cluckshroom")));
        event.registerEntityRenderer(CritterEntities.GLOWING_CLUCKSHROOM.get(), c -> new MushroomAnimalRenderer<>(c, Confluence.asResource("animal/cluckshroom")));
        event.registerEntityRenderer(CritterEntities.FIREFLY.get(), FullbrightGeoRenderer::forCritter);
        event.registerEntityRenderer(CritterEntities.LIGHTNING_BUG.get(), FullbrightGeoRenderer::forCritter);
        event.registerEntityRenderer(CritterEntities.TRUFFLE_WORM.get(), CritterRenderer::new);
        event.registerEntityRenderer(CritterEntities.MAGGOT.get(), CritterRenderer::new);
        event.registerEntityRenderer(CritterEntities.SCORPION.get(), CritterRenderer::new);
        event.registerEntityRenderer(CritterEntities.HELL_BUTTERFLY.get(), CritterRenderer::new);
        event.registerEntityRenderer(CritterEntities.PRISMATIC_LACEWING.get(), FullbrightGeoRenderer::forCritter);
        event.registerEntityRenderer(CritterEntities.DRAGONFLY.get(), CritterRenderer::new);
        event.registerEntityRenderer(CritterEntities.GRASSHOPPER.get(), CritterRenderer::new);
        event.registerEntityRenderer(CritterEntities.STINKBUG.get(), CritterRenderer::new);
        event.registerEntityRenderer(CritterEntities.LADYBUG.get(), CritterRenderer::new);
        event.registerEntityRenderer(CritterEntities.MAGMA_SNAIL.get(), SnailRenderer::new);
        event.registerEntityRenderer(CritterEntities.SLUGGY.get(), c -> new GeoNormalRenderer<>(c, Confluence.asResource("animal/sluggy")));
        event.registerEntityRenderer(CritterEntities.SNAIL.get(), SnailRenderer::new);
        event.registerEntityRenderer(NpcEntities.GUIDE.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/guide")));
        event.registerEntityRenderer(NpcEntities.MERCHANT.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/merchant")));
        event.registerEntityRenderer(NpcEntities.NURSE.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/nurse")));
        event.registerEntityRenderer(NpcEntities.DEMOLITIONIST.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/demolitionist")));
        event.registerEntityRenderer(NpcEntities.DYE_TRADER.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/dye_trader")));
        event.registerEntityRenderer(NpcEntities.PAINTER.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/painter")));
        event.registerEntityRenderer(NpcEntities.DRYAD.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/dryad")));
        event.registerEntityRenderer(NpcEntities.ARMS_DEALER.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/arms_dealer")));
        event.registerEntityRenderer(NpcEntities.GOBLIN_TINKERER.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/goblin_tinkerer")));
        event.registerEntityRenderer(NpcEntities.WITCH_DOCTOR.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/witch_doctor")));
        event.registerEntityRenderer(NpcEntities.CLOTHIER.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/clothier")));
        event.registerEntityRenderer(NpcEntities.MECHANIC.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/mechanic")));
        event.registerEntityRenderer(NpcEntities.PARTY_GIRL.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/party_girl")));
        event.registerEntityRenderer(NpcEntities.STYLIST.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/stylist")));
        event.registerEntityRenderer(NpcEntities.TAX_COLLECTOR.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/tax_collector")));
        event.registerEntityRenderer(NpcEntities.TRUFFLE.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/truffle")));
        event.registerEntityRenderer(NpcEntities.WIZARD.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/wizard")));
        event.registerEntityRenderer(NpcEntities.ZOOLOGIST.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/zoologist")));
        event.registerEntityRenderer(NpcEntities.ANGLER.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/angler")));
        event.registerEntityRenderer(NpcEntities.FEMALE_ANGLER.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/female_angler")).withScale(0.78F));
        event.registerEntityRenderer(NpcEntities.TRAVELING_MERCHANT.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/traveling_merchant")));
        event.registerEntityRenderer(NpcEntities.OLD_MAN.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/old_man")));
        event.registerEntityRenderer(NpcEntities.STEAMPUNKER.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/steampunker")));
        event.registerEntityRenderer(NpcEntities.CYBORG.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/cyborg")));
        event.registerEntityRenderer(NpcEntities.GOLFER.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/golfer")));
        event.registerEntityRenderer(NpcEntities.SKELETON_MERCHANT.get(), c -> new NPCEntityRenderer<>(c, Confluence.asResource("npc/skeleton_merchant")));
        event.registerEntityRenderer(MonsterEntities.VISUAL_NEURON.get(), c -> new GeoNormalRenderer<>(c, new GeoNormalModel<>(Confluence.asResource("visual_neuron"), true, Confluence.asResource("visual_neuron").withPrefix("boss/")), true, 1.0F, 0.0F));
        event.registerEntityRenderer(MonsterEntities.DUNGEON_SPIRIT.get(), c -> new GeoNormalRenderer<DungeonSpirit>(c, MonsterEntities.DUNGEON_SPIRIT.getId(), false, 1.0F, 0.015625F) {
            @Override
            protected int getBlockLightLevel(DungeonSpirit entity, BlockPos pos) {
                return 15;
            }
        });
        event.registerEntityRenderer(MonsterEntities.THE_HUNGRY.get(), HungryRenderer::new);
        event.registerEntityRenderer(MonsterEntities.HILL_HUNGRY.get(), HungryRenderer::new);
        event.registerEntityRenderer(GRAVITY_GUN_ITEM.get(), ItemEntityRenderer::new);
        event.registerEntityRenderer(GRAVITY_GUN_FALLING_BLOCK.get(), FallingBlockRenderer::new);

        event.registerBlockEntityRenderer(FunctionalBlocks.ALTAR_BLOCK_ENTITY.get(), ClientUtils.rendererProvider(AltarBlockRenderer::new));
        event.registerBlockEntityRenderer(FunctionalBlocks.SKY_MILL_ENTITY.get(), ClientUtils.rendererProvider(SkyMillBlockRenderer::new));
        event.registerBlockEntityRenderer(FunctionalBlocks.ENVIRONMENTAL_MACHINE_ENTITY.get(), context -> new EnvironmentalMachineRenderer());
        event.registerBlockEntityRenderer(FunctionalBlocks.EXTRACTINATOR_ENTITY.get(), ClientUtils.rendererProvider(ExtractinatorBlockRenderer::new));
        event.registerBlockEntityRenderer(FunctionalBlocks.MECHANICAL_BLOCK_ENTITY.get(), ClientUtils.rendererProvider(MechanicalBlockRenderer::new));
        event.registerBlockEntityRenderer(FunctionalBlocks.SILLY_BALLOON_MACHINE_ENTITY.get(), ClientUtils.rendererProvider(MechanicalBlockRenderer::new));
        event.registerBlockEntityRenderer(FunctionalBlocks.WEATHER_VANE_ENTITY.get(), WeatherVaneBlockRenderer::new);
        event.registerBlockEntityRenderer(FunctionalBlocks.BOSS_CONJURING_ENTITY.get(), context -> new BossConjuringDeviceRenderer());
        event.registerBlockEntityRenderer(ChestBlocks.BASE_CHEST_ENTITY.get(), BaseChestBlockRenderer::new);
        event.registerBlockEntityRenderer(ChestBlocks.DEATH_CHEST_ENTITY.get(), DeathChestBlockRenderer::new);
        event.registerBlockEntityRenderer(NatureBlocks.LIFE_CRYSTAL_BLOCK_ENTITY.get(), context -> new GeoBlockRenderer<>(new LifeCrystalBlockModel()));
        event.registerBlockEntityRenderer(NatureBlocks.PLANTERA_BULB_ENTITY.get(), context -> new GeoBlockRenderer<>(new PlanteraBulbBlockModel<>()));
        event.registerBlockEntityRenderer(FunctionalBlocks.LIFECRYSTAL_BOULDER_ENTITY.get(), context -> new GeoBlockRenderer<GeoBoulderBlock.BEntity>(new LifeCrystalBlockModel()));
        event.registerBlockEntityRenderer(DecorativeBlocks.RELIC_ENTITY.get(), context -> new IgnoreEnvironmentLightGeoBlockRenderer<>(new RelicBlockModel()));
        event.registerBlockEntityRenderer(DecorativeBlocks.GARDEN_GNOME_ENTITY.get(), context -> new GeoBlockRenderer<>(new GardenGnomeBlockModel()));
        event.registerBlockEntityRenderer(StatueBlocks.BLOCK_ENTITY.get(), ClientUtils.rendererProvider(MechanicalBlockRenderer::new));
        event.registerBlockEntityRenderer(FunctionalBlocks.COOKING_POT_ENTITY.get(), context -> new GeoBlockRenderer<>(new DefaultedBlockGeoModel<CookingPotBlock.BEntity>(Confluence.asResource("cooking_pot")).withAltTexture(Confluence.asResource("functional/cooking_pot"))));
        event.registerBlockEntityRenderer(FunctionalBlocks.ANNOUNCEMENT_BOX_ENTITY.get(), SignRenderer::new);
        event.registerBlockEntityRenderer(FunctionalBlocks.VOID_VAULT_ENTITY.get(), context -> new GeoBlockRenderer<>(new VoidVaultModel<>()));
        event.registerBlockEntityRenderer(FunctionalBlocks.SAFE_ENTITY.get(), context -> new GeoBlockRenderer<>(new DefaultedBlockGeoModel<SafeBlock.BEntity>(Confluence.asResource("safe")).withAltTexture(Confluence.asResource("functional/safe"))));
        event.registerBlockEntityRenderer(DecorativeBlocks.MURAL_ENTITY_BLOCK.get(), ClientUtils.rendererProvider(MuralBlockRenderer::new));
        event.registerBlockEntityRenderer(FunctionalBlocks.BEWITCHING_TABLE_ENTITY.get(), ClientUtils.rendererProvider(BewitchingTableBlockRenderer::new));
        event.registerBlockEntityRenderer(FunctionalBlocks.LOOM_ENTITY.get(), ClientUtils.rendererProvider(LoomBlockRenderer::new));
        event.registerBlockEntityRenderer(FunctionalBlocks.SOUL_BOTTLE_ENTITY.get(), ClientUtils.rendererProvider(SoulBottleBlockRenderer::new));
        event.registerBlockEntityRenderer(FunctionalBlocks.TUFF_BOOTH_ENTITY.get(), ClientUtils.rendererProvider(TuffBoothBlockRenderer::new));
        event.registerBlockEntityRenderer(ModBlocks.VOID_BLOCK_ENTITY.get(), ClientUtils.rendererProvider(VoidBlockRenderer::new));
        event.registerBlockEntityRenderer(NatureBlocks.VOID_TREE_ROOT_BLOCK_ENTITY.get(), ClientUtils.rendererProvider(VoidTreeRootBlockRenderer::new));
        event.registerBlockEntityRenderer(ModBlocks.ENEMY_BANNER_ENTITY.get(), EnemyBannerBlockRenderer::new);
        event.registerBlockEntityRenderer(PylonBlocks.PYLON_ENTITY.get(), context -> new GeoBlockRenderer<>(new BasePylonModel()) {
            @Override
            public void defaultRender(PoseStack poseStack, BasePylonBlock.BEntity animatable, MultiBufferSource bufferSource, @Nullable RenderType renderType, @Nullable VertexConsumer buffer, float yaw, float partialTick, int packedLight) {
                if (animatable.isBase) {
                    super.defaultRender(poseStack, animatable, bufferSource, renderType, buffer, yaw, partialTick, packedLight);
                }
            }
        });
    }

    @SubscribeEvent
    public static void entityRenderers$AddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : PlayerSkin.Model.values()) {
            PlayerRenderer playerRenderer = event.getSkin(skin);
            if (playerRenderer != null) {
                playerRenderer.addLayer(new BirdNestLayer(playerRenderer));
                playerRenderer.addLayer(new ClawWeaponLayer(playerRenderer));
                playerRenderer.addLayer(new RollerSkatesLayer(playerRenderer));
                boolean slim = skin == PlayerSkin.Model.SLIM;
                playerRenderer.addLayer(new PetrifiedPlayerLayer(playerRenderer,
                        event.getEntityModels().bakeLayer(slim ? PetrifiedPlayerLayer.SLIM : PetrifiedPlayerLayer.WIDE), slim));
            }
        }
    }

    @SubscribeEvent
    public static void registerColorHandlers$Block(RegisterColorHandlersEvent.Block event) {
        event.register(ModClientSetups.HALLOW_LEAVES_COLOR, NatureBlocks.PEARL_LOG_BLOCKS.LEAVES.get());
        event.register(ModClientSetups.VOID_LEAVES_COLOR, NatureBlocks.VOID_LOG_BLOCKS.LEAVES.get());
        event.register(ModClientSetups.VOID_WEAVE_COLOR, NatureBlocks.VOID_WEAVE.get());
        event.register(ModClientSetups.DREAM_BUBBLE_COLOR, NatureBlocks.DREAM_BUBBLE.get());
        event.register((state, level, pos, tintIndex) -> level != null && pos != null ? BiomeColors.getAverageFoliageColor(level, pos) : FoliageColor.getDefaultColor(), NatureBlocks.BAOBAB_LOG_BLOCKS.LEAVES.get());
        event.register((state, level, pos, tintIndex) -> level != null && pos != null ? BiomeColors.getAverageGrassColor(level, pos) : GrassColor.getDefaultColor(), NatureBlocks.JUNGLE_GRASS_BLOCK.get());
    }

    @SubscribeEvent
    public static void registerColorHandlers$Item(RegisterColorHandlersEvent.Item event) {
        event.register((pStack, pTintIndex) -> VOID_B.get(), NatureBlocks.VOID_LOG_BLOCKS.LEAVES.get());
        event.register((pStack, pTintIndex) -> ColoredItem.getRGBA(pStack), MaterialItems.GEL.get());
        event.register((pStack, pTintIndex) -> GrassColor.getDefaultColor(), NatureBlocks.JUNGLE_GRASS_BLOCK.get());
        event.register((stack, tintIndex) -> tintIndex == 1 ? PaintItem.getARGB(stack) : 0xFFFFFFFF, PaintItems.PAINT_ITEMS.toArray(new Item[0]));
        event.register((stack, tintIndex) -> tintIndex == 1 ? BaseDyeItem.getARGB(stack) : 0xFFFFFFFF, VanityArmorItems.COLORED_DYE_ITEMS.toArray(new Item[0]));
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(ModClientSetups.HONEY_CLIENT_EXTENSIONS, ModFluids.HONEY.type());
        event.registerFluidType(ModClientSetups.VOID_CLIENT_EXTENSIONS, ModFluids.VOID.type());
        event.registerFluidType(ModClientSetups.SHIMMER_CLIENT_EXTENSIONS, ModFluids.SHIMMER.type());
        event.registerBlock(ModClientSetups.NO_HIT_EFFECTS, ModBlocks.ROPE.get(), ModBlocks.VINE_ROPE.get(), ModBlocks.SILK_ROPE.get(), ModBlocks.WEB_ROPE.get(), ModBlocks.PINE_NEEDLE_HANDMADE_ROPE_SET.get());
        event.registerItem(ModClientSetups.ENTITY_DISPLAY, ModItems.ENTITY_DISPLAY.get());
        event.registerItem(new SimpleClientItemExtensions().customRenderer((minecraft, stack, displayContext, poseStack, buffer, packedLight, packedOverlay) -> {
            SimpleClientItemExtensions.renderSimpleItem(minecraft, stack, poseStack, buffer, packedLight, packedOverlay);
            if (LucyTheAxeDialogRenderer.dialog != null && displayContext == ItemDisplayContext.GUI) {
                LucyTheAxeDialogRenderer.renderInGui(minecraft, poseStack);
            }
        }), AxeItems.LUCY_THE_AXE.get());
        event.registerItem(ModClientSetups.BREATHING_REED, SwordItems.BREATHING_REED);
        event.registerItem(ModClientSetups.ZENITH, SwordItems.ZENITH, SwordItems.TRUE_COPPER_SHORTSWORD);
        event.registerItem(ModClientSetups.SPEAR, SpearItems.ITEMS.getEntries().stream().map(DeferredHolder::get).toArray(Item[]::new));
        event.registerItem(ModClientSetups.UMBRELLA, SwordItems.UMBRELLA, SwordItems.TRAGIC_UMBRELLA);
        event.registerItem(ModClientSetups.DRILL_O_CHAINSAW, Streams.stream(Iterables.concat(
                DrillItems.ITEMS.getEntries(),
                ChainsawItems.ITEMS.getEntries()
        )).filter(Objects::nonNull).map(DeferredHolder::get).toArray(Item[]::new));
        event.registerItem(ModClientSetups.LANCE, LanceItems.ITEMS.getEntries().stream().map(DeferredHolder::get).toArray(Item[]::new));
        for (DeferredHolder<Item, ? extends Item> holder : SwordItems.ITEMS.getEntries()) {
            if (holder.get() instanceof BasePhasebladeItem blade) {
                event.registerItem(new SimpleClientItemExtensions()
                        .armPose((entity, hand, stack) -> BasePhasebladeItem.isThrown(stack) ? HumanoidModel.ArmPose.EMPTY : null)
                        .customRenderer((minecraft, stack, context, poses, buffers, light, overlay) ->
                                GeoRenderProvider.of(blade).getGeoItemRenderer().renderByItem(stack, context, poses, buffers, light, overlay)), blade);
            } else if (SwordItems.isShortSword(holder)) {
                event.registerItem(ShortSwordInHandRenderer.INSTANCE, holder.get());
            }
        }
        /// 祈灵之刃按短剑手持姿态渲染
        event.registerItem(ShortSwordInHandRenderer.INSTANCE, SoulItems.SPIRITWARD_BLADE.get());
        /// 大马林鱼刺剑同样是短剑手持姿态
        event.registerItem(ShortSwordInHandRenderer.INSTANCE, SwordItems.MARLIN_SPIKE_SWORD.get());
        event.registerItem(ModClientSetups.NOOP_ITEM, SwordItems.ZOMBIE_ARM);
        event.registerItem(ModClientSetups.GUIDE_VOODOO_DOLL, AccessoryItems.GUIDE_VOODOO_DOLL);
        event.registerItem(ModClientSetups.FULL_LIGHT, MaterialItems.SOUL_OF_FRIGHT);
        event.registerItem(ModClientSetups.FULL_LIGHT, MaterialItems.SOUL_OF_MIGHT);
        event.registerItem(ModClientSetups.FULL_LIGHT, MaterialItems.SOUL_OF_SIGHT);
        event.registerItem(ModClientSetups.FULL_LIGHT, MaterialItems.SOUL_OF_LIGHT);
        event.registerItem(ModClientSetups.FULL_LIGHT, MaterialItems.SOUL_OF_NIGHT);
        event.registerItem(ModClientSetups.FULL_LIGHT, MaterialItems.SOUL_OF_FLIGHT);
        event.registerItem(ModClientSetups.FULL_LIGHT, MaterialItems.SOUL_OF_VOIGHT);
        event.registerItem(ModClientSetups.FULL_LIGHT, MaterialItems.SOUL_OF_BRIGHT);

        event.registerItem(ModClientSetups.FULL_LIGHT, MaterialItems.SOLAR_FRAGMENT);
        event.registerItem(ModClientSetups.FULL_LIGHT, MaterialItems.VORTEX_FRAGMENT);
        event.registerItem(ModClientSetups.FULL_LIGHT, MaterialItems.NEBULA_FRAGMENT);
        event.registerItem(ModClientSetups.FULL_LIGHT, MaterialItems.STARDUST_FRAGMENT);

        event.registerItem(ModClientSetups.GLINT_RAINBOW_EXTENSIONS, TreasureBagItems.ITEMS.getEntries().stream().map(DeferredHolder::get).toArray(Item[]::new));
        event.registerItem(new EnemyBannerItemRenderer(), ModItems.ENEMY_BANNER);
        for (var item : ConsumableItems.ITEMS.getEntries()) {
            if (item.get() instanceof GlowstickItem stick) {
                event.registerItem(new GlowstickItemRenderer(item.getId(), stick), stick);
            }
        }
        registerGunModel(event, ManaWeaponItems.BEE_GUN);
        registerGunModel(event, ManaWeaponItems.SPACE_GUN);
        event.registerItem(new SimpleGeoItemRenderer<>(Confluence.asResource("geo/entity/projectile/flying_knife.geo.json"),
                Confluence.asResource("textures/entity/projectile/flying_knife.png"), null), ModItems.FLYING_KNIFE.get());
        for (var item : MountItems.ITEMS.getEntries()) {
            if (!(item.get() instanceof RollerSkatesItem skates)) continue;
            event.registerItem(new SimpleGeoItemRenderer<>(RollerSkatesLayer.MODEL, RollerSkatesLayer.texture(item.getId()), null), skates);
        }
        event.registerItem(new SimpleGeoItemRenderer<>(Confluence.asResource("geo/item/gun/pirate_deadeye_gun.geo.json"),
                Confluence.asResource("textures/item/weapon/ranged/pirate_deadeye_gun.png"),
                Confluence.asResource("animations/item/gun/pirate_deadeye_gun.animation.json")), GunItems.PIRATE_DEADEYE_GUN.get());
        event.registerItem(new SimpleGeoItemRenderer<>(Confluence.asResource("geo/item/gun/pirate_captain_gun.geo.json"),
                Confluence.asResource("textures/item/weapon/ranged/pirate_captain_gun.png"),
                Confluence.asResource("animations/item/gun/pirate_captain_gun.animation.json")), GunItems.PIRATE_CAPTAIN_GUN.get());
        event.registerItem(new SimpleGeoItemRenderer<>(Confluence.asResource("geo/item/gun/pirate_captain_cannon.geo.json"),
                Confluence.asResource("textures/item/weapon/ranged/pirate_captain_cannon.png"), null), GunItems.PIRATE_CAPTAIN_CANNON.get());
        event.registerItem(new SimpleGeoItemRenderer<>(Confluence.asResource("geo/item/gun/gravity_gun.geo.json"),
                Confluence.asResource("textures/item/weapon/ranged/gravity_gun.png"),
                Confluence.asResource("animations/item/gun/gravity_gun.animation.json")), GunItems.GRAVITY_GUN.get());
        GunItems.GUN_ITEMS.forEach(holder -> registerGunModel(event, holder));
        event.registerMobEffect(ModClientSetups.TRANSLUCENT_EFFECT_ICON, ModEffects.LUCK_EFFECT.get());
    }

    private static void registerGunModel(RegisterClientExtensionsEvent event, DeferredHolder<Item, ? extends Item> gunSupplier) {
        ResourceLocation loc = Confluence.asResource("gun/" + gunSupplier.getId().getPath());
        ResourceLocation texture = Confluence.asResource("textures/item/weapon/ranged/" + gunSupplier.getId().getPath() + ".png");
        event.registerItem(new SimpleGeoItemRenderer<>(new DefaultedItemGeoModel<>(loc), texture), gunSupplier.get());
    }

    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpecial(ModParticleTypes.WHOLE_ITEM.get(), new WholeItemParticle.Provider());
        event.registerSpecial(ModParticleTypes.KING_SLIME_CROWN.get(), KingSlimeCrownParticle::new);
        event.registerSpecial(ModParticleTypes.NO_TRAIL.get(), (type, level, x, y, z, xSpeed, ySpeed, zSpeed) -> null);
        event.registerSpriteSet(ModParticleTypes.LUMINITE_IMPACT.get(), LuminiteImpactParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.LEAVES.get(), BiomeColorParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.RED_SAND.get(), SimpleTextureSheetParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.SAND.get(), SimpleTextureSheetParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.SNOW.get(), SimpleTextureSheetParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.YELLOW_WILLOW.get(), SimpleTextureSheetParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.LIGHT_BANE.get(), LightBaneParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.LIGHT_BANE_DUST.get(), SimpleTextureSheetParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.LIGHT_BANE_FADE.get(), SimpleTextureSheetParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.ECTO_MIST.get(), EctoMistParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.GARDEN_GNOME_PARTICLE.get(), SimpleTextureSheetParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.VOID_SEA_SUSPENDED.get(), VoidSeaSuspendedParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.SPIT_GLOW.get(), SpitParticle.EmissiveProvider::new);
        event.registerSpriteSet(ModParticleTypes.GENERIC.get(), GenericParticle.GenericParticleProvider::new);
        event.registerSpriteSet(ModParticleTypes.ZENITH.get(), ZenithParticle.ZenithParticleProvider::new);
    }

    @SubscribeEvent
    public static void textureAtlasStitched(TextureAtlasStitchedEvent event) {
        TextureAtlas atlas = event.getAtlas();
        StitchedSprite.onTextureStitchPost(atlas);

        if (ModClientSetups.VANILLA_BLOCK_ATLAS.equals(atlas.location())) {
            Map<ResourceLocation, TextureAtlasSprite> textures = atlas.getTextures();
            for (ResourceLocation key : ClientUtils.ORIGINAL) {
                TextureAtlasSprite sprite = textures.get(key);
                TextureAtlasSprite gray = textures.get(key.withSuffix(ClientUtils.GRAY_SUFFIX));
                TextureAtlasSprite negative = textures.get(key.withSuffix(ClientUtils.NEGATIVE_SUFFIX));
                if (sprite != null) {
                    GraySpriteShifterEntry.ALL.put(key, new GraySpriteShifterEntry(sprite, gray, negative));
                }
            }
            ClientUtils.ORIGINAL.clear();
        }
    }

    @SubscribeEvent
    public static void model$RegisterAdditional(ModelEvent.RegisterAdditional event) {
        event.register(TongueRenderer.SEGMENT_MODEL);
        WhipModelRegister.register(event);
        ChainModelRegister.register(event);
        CompositeDecorationModel.registerParts(event);
        event.register(ZenithRenderer.model(Zenith.PowerSource.LIGHTS_BANE));
        event.register(ZenithRenderer.model(Zenith.PowerSource.BLOOD_BUTCHERER));
        // 闪耀探险家地图的独立物品模型，供 filled_map 的物品模型覆写使用。
        event.register(ModelResourceLocation.standalone(Confluence.asResource("sparkling_explorer_map")));
    }

    @SubscribeEvent
    public static void model$ModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        Map<ModelResourceLocation, BakedModel> modelRegistry = event.getModels();

        ModClientSetups.asCustomModel(modelRegistry,
                AccessoryItems.GUIDE_VOODOO_DOLL,
                MaterialItems.SOUL_OF_FRIGHT,
                MaterialItems.SOUL_OF_MIGHT,
                MaterialItems.SOUL_OF_SIGHT,
                MaterialItems.SOUL_OF_LIGHT,
                MaterialItems.SOUL_OF_NIGHT,
                MaterialItems.SOUL_OF_FLIGHT,
                MaterialItems.SOUL_OF_BRIGHT,
                MaterialItems.SOUL_OF_VOIGHT,

                MaterialItems.SOLAR_FRAGMENT,
                MaterialItems.VORTEX_FRAGMENT,
                MaterialItems.NEBULA_FRAGMENT,
                MaterialItems.STARDUST_FRAGMENT,

                AxeItems.LUCY_THE_AXE
        );
        ModClientSetups.asCustomModel(modelRegistry, TreasureBagItems.ITEMS.getEntries().toArray(DeferredHolder[]::new));

        ModConnectives.MODEL_SWAPPER.onModelBake(modelRegistry);
        ModelSwapper.swapModels(modelRegistry, ModelSwapper.getAllBlockStateModelLocations(DecorativeBlocks.MURAL_BLOCK.getId(), DecorativeBlocks.MURAL_BLOCK.get()), MuralBlockModel::new);
        for (var entry : ModBlocks.BLOCKS.getEntries()) {
            if (entry.get() instanceof CompositeDecorationBlock decoration) {
                ModelSwapper.swapModels(modelRegistry, ModelSwapper.getAllBlockStateModelLocations(entry.getId(), decoration), CompositeDecorationModel::new);
            }
        }
        // 只替换带闪耀探险家标记的 filled_map，其他地图继续使用原版模型。
        ModelResourceLocation vanillaMap = ModelResourceLocation.inventory(ResourceLocation.withDefaultNamespace("filled_map"));
        ModelResourceLocation sparklingExplorerMap = ModelResourceLocation.standalone(Confluence.asResource("sparkling_explorer_map"));
        BakedModel vanillaMapModel = modelRegistry.get(vanillaMap);
        BakedModel sparklingExplorerMapModel = modelRegistry.get(sparklingExplorerMap);
        if (vanillaMapModel != null && sparklingExplorerMapModel != null) {
            modelRegistry.put(vanillaMap, new SparklingExplorerMapModel(vanillaMapModel, sparklingExplorerMapModel));
        }

        if (ModClientSetups.SHOULD_NOT_GENERATE_BLOCK_GRAY_TEXTURE || !ModStartupConfigs.paintsReplaceTexture())
            return;

        CustomBlockModels customBlockModels = ModConnectives.MODEL_SWAPPER.getCustomBlockModels();
        Set<String> bannedModForPaints = new HashSet<>(ModStartupConfigs.bannedModForPaints());
        for (Map.Entry<Block, Holder.Reference<Block>> entry : ((DefaultedMappedRegistry<Block>) BuiltInRegistries.BLOCK).byValue.entrySet()) {
            Block block = entry.getKey();
            ResourceLocation id = entry.getValue().key().location();
            if (customBlockModels.containsBlock(block) || bannedModForPaints.contains(id.getNamespace())) {
                continue;
            }
            for (ModelResourceLocation modelLocation : ModelSwapper.getAllBlockStateModelLocations(id, block)) {
                BakedModel bakedModel = modelRegistry.get(modelLocation);
                if (bakedModel != null) {
                    modelRegistry.put(modelLocation, new GrayBlockModelSwapper(bakedModel));
                }
            }
        }
    }

    @SubscribeEvent
    public static void registerRecipeBookCategories(RegisterRecipeBookCategoriesEvent event) {
        ModRecipes.TYPES.getEntries().forEach(holder -> event.registerRecipeCategoryFinder(holder.get(), recipeHolder -> RecipeBookCategories.UNKNOWN));
    }

    @SubscribeEvent
    public static void registerRenderBuffers(RegisterRenderBuffersEvent event) {
        for (ColoredGlintContext context : ColoredGlintContext.COLORED_GLINT_CONTEXTS) {
            event.registerRenderBuffer(context.renderType());
        }
    }

    @SubscribeEvent
    public static void registerClientCommands(RegisterClientCommandsEvent event) {
        VoidSeaRenderSettings.registerCommand(event.getDispatcher());
    }

    @SubscribeEvent
    public static void registerClientTooltipComponentFactories(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(AltImageComponent.class, component -> PrismLibHelper.shouldDisableAltImageTooltip() ? NoopTooltip.INSTANCE : new AltImageTooltip(component));
        event.register(RepeaterComponent.class, ClientRepeaterContentsTooltip::new);
    }

    @SubscribeEvent
    public static void registerClientReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(BossBarStyles.INSTANCE);
        event.registerReloadListener((ResourceManagerReloadListener) manager -> DestroyerRenderer.clearConnectorBuffers());
        event.registerReloadListener((ResourceManagerReloadListener) manager -> SlimeTintTexture.clearTextures());
        event.registerReloadListener((ResourceManagerReloadListener) manager -> BrainDissolveTexture.clearTextures());
        event.registerReloadListener(ClientBestiary.getInstance());
        event.registerReloadListener(LucyTheAxeDialogCategory.Loader.getInstance());
        event.registerReloadListener(WormholeHandlerClient::reload);
        event.registerReloadListener((ResourceManagerReloadListener) manager -> SpelunkerHelper.clear());
        event.registerReloadListener((ResourceManagerReloadListener) manager -> SharedMeshes.clear());
    }

    @SubscribeEvent
    public static void registerCustomBestiaryEntryModel(RegisterCustomBestiaryEntryRendererEvent event) {
        event.registeSurefaceWorm(MonsterEntities.DEVOURER);
        event.registeSurefaceWorm(MonsterEntities.WORLD_FEEDER);
        event.registerBaseWorm(MonsterEntities.TOMB_CRAWLER);
        event.registerBaseWorm(MonsterEntities.GIANT_WORM);
        event.registerBaseWorm(MonsterEntities.DIGGER);
        event.registerBaseWorm(MonsterEntities.LEECH);
        event.registerBoneSerpent(MonsterEntities.BONE_SERPENT);
        event.registerBoneSerpent(MonsterEntities.WITHER_BONE_SERPENT);
    }

    @SubscribeEvent
    public static void registerItemDecorations(RegisterItemDecorationsEvent event) {
        for (DeferredHolder<Item, ? extends Item> entry : FishingPoleItems.ITEMS.getEntries()) {
            event.register(entry.get(), ModClientSetups.FISHING_POLE_DECORATOR);
        }
        for (DeferredHolder<Item, ? extends Item> entry : CrossbowItems.ITEMS.getEntries()) {
            Item item = entry.get();
            if (item instanceof BaseTerraRepeaterItem) {
                event.register(item, ModClientSetups.REPEATER_AMMO);
                event.register(item, ModClientSetups.LEFT_CLICK_COOLDOWN);
            }
        }
    }

    @SubscribeEvent
    public static void addPlayerGeoModel(AddPlayerGeoModelEvent event) {
        if (ModClientConfigs.WEAPON_PLAYER_ANIMATION.isFalse()) return;
        RawAnimation idle = RawAnimation.begin().thenLoop("greatsword-idle");
        RawAnimation attack = RawAnimation.begin().then("greatsword-attack-1", Animation.LoopType.PLAY_ONCE);
        RawAnimation attackEnd = RawAnimation.begin().then("greatsword-attack-end", Animation.LoopType.PLAY_ONCE);
        AddPlayerGeoModelEvent.Group group = new AddPlayerGeoModelEvent.Group(
                Confluence.asResource("geo/item/nights_edge.geo.json"),
                Confluence.asResource("animations/item/nights_edge.animation.json"),
                state -> {
                    AnimationController<PlayerGeoAnimatable> controller = state.getController();
                    RawAnimation currentRawAnimation = controller.getCurrentRawAnimation();
                    if (state.consumeAttackRequest()) {
                        state.isAttacking = true;
                    }
                    if (state.isAttacking) {
                        if (!attack.equals(currentRawAnimation)) {
                            state.setAnimation(attack);
                        } else if (controller.hasAnimationFinished()) {
                            state.setAnimation(attackEnd);
                            state.isAttacking = false;
                        }
                    } else if (attackEnd.equals(currentRawAnimation)) {
                        if (controller.hasAnimationFinished()) {
                            state.setAnimation(idle);
                        }
                    } else if (currentRawAnimation == null) {
                        controller.setAnimation(idle);
                    }
                    return PlayState.CONTINUE;
                },
                FirstPersonHandConfig.DEFAULT
        );
        event.add(SwordItems.NIGHTS_EDGE.getId(), player -> ModClientConfigs.NIGHTS_EDGE_ANIMATION.isTrue() && player.getMainHandItem().is(SwordItems.NIGHTS_EDGE) ? group : null);
    }

    @SubscribeEvent
    public static void registerLocatorPreTransformer(RegisterLocatorPreTransformerEvent event) {
        event.register(BossEntities.THE_DESTROYER.get(), DestroyerRenderer.locatorTransformer());
    }

    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) throws IOException {
        ResourceProvider provider = event.getResourceProvider();
        event.registerShader(new ShaderInstance(provider, Confluence.asResource("zenith_trail"), DefaultVertexFormat.POSITION_TEX_COLOR), ZenithEffectPass::setShader);
        event.registerShader(new ShaderInstance(provider, Confluence.asResource("zenith_droplet"), DefaultVertexFormat.POSITION), ZenithDropletPass::setShader);
        event.registerShader(new ShaderInstance(provider, Confluence.asResource("void_sea"), DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP), shader -> VoidSeaRenderer.voidSeaShader = shader);
        event.registerShader(new ShaderInstance(provider, Confluence.asResource("void_sea_submerged_surface"), DefaultVertexFormat.POSITION), shader -> VoidSeaRenderer.voidSeaSubmergedSurfaceShader = shader);
        event.registerShader(new ShaderInstance(provider, Confluence.asResource("void_sea_refraction"), DefaultVertexFormat.POSITION), shader -> VoidSeaFilterRenderer.voidSeaRefractionShader = shader);
        event.registerShader(new ShaderInstance(provider, Confluence.asResource("empress_prism"), DefaultVertexFormat.POSITION_TEX_COLOR), ModRenderTypes::setEmpressPrismShader);
        event.registerShader(new ShaderInstance(provider, Confluence.asResource("prime_vortex"), DefaultVertexFormat.POSITION_TEX_COLOR), ModRenderTypes::setPrimeVortexShader);
        event.registerShader(new ShaderInstance(provider, Confluence.asResource("prime_vortex_bloom"), DefaultVertexFormat.POSITION),
                WorldBloom::setBloomShader);
        event.registerShader(new ShaderInstance(provider, Confluence.asResource("boss_bar_flow"), DefaultVertexFormat.POSITION_TEX), CustomBossBarRenderer::setShader);
        event.registerShader(new ShaderInstance(provider, Confluence.asResource("trade_item_outline"), DefaultVertexFormat.POSITION_TEX_COLOR), NPCTradeItemOutline::setShader);
        event.registerShader(new ShaderInstance(provider, Confluence.asResource("model_transparency"), DefaultVertexFormat.PARTICLE), WholeModelTransparency::setShader);
        event.registerShader(new ShaderInstance(provider, Confluence.asResource("prime_vortex_post"), DefaultVertexFormat.POSITION),
                PrimeVortexRenderer::setVortexPostShader);
    }
}
