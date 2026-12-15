package org.confluence.mod;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.data.loading.DatagenModLoader;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.recipe.EnvironmentLevelAccess;
import org.confluence.lib.common.worldgen.biome.DynamicBiomeUtils;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.lib.util.LibUtils;
import org.confluence.lib.util.consumer.Consumer3;
import org.confluence.mod.client.ModClientConfigs;
import org.confluence.mod.client.gui.MergedConfigurationScreen;
import org.confluence.mod.client.handler.ClientWeaponInputManager;
import org.confluence.mod.common.ModCommonConfigs;
import org.confluence.mod.common.advancement.ShimmerTransmutationTrigger;
import org.confluence.mod.common.attachment.PlayerSpecialData;
import org.confluence.mod.common.component.prefix.ModPrefix;
import org.confluence.mod.common.data.TranslationConsumer;
import org.confluence.mod.common.init.*;
import org.confluence.mod.common.init.block.ModBlocks;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.item.ModItems;
import org.confluence.mod.common.worldgen.secret_seed.ForTheWorthy;
import org.confluence.mod.integration.terra_furniture.TFReferences;
import org.mesdag.portlib.event.PortEventHooks;
import org.mesdag.portlib.wrapper.PortEnvironment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

@Mod(Confluence.MODID)
public final class Confluence {
    public static final String MODID = ConfluenceMagicLib.CONFLUENCE_ID;
    public static final Logger LOGGER = LoggerFactory.getLogger("Confluence");
    public static final boolean JEI_LOADED = PortEnvironment.isModLoaded("jei");
    public static GameRules.Key<GameRules.IntegerValue> SPREADABLE_CHANCE;

    // todo 1.3.0
    public static final boolean THE_END_BIOMES = LibUtils.isDev();
    public static final boolean UNRELEASED_EVENTS = LibUtils.isDev();

    public Confluence(FMLJavaModLoadingContext context) {
        PortEventHooks.autoSubscribe(this);
        IEventBus eventBus = context.getModEventBus();
        {
            LibUtils.setForTheWorthyPredicate(ForTheWorthy::isEnabled);
            EnvironmentLevelAccess.setGraveyardPredicate((player, level, pos) -> ModBlockCounters.isGraveyard(level, pos) || ModBlockCounters.isGraveyard(level, player.blockPosition()));
            LibEntityUtils.setTeamGetter(player -> PlayerSpecialData.of(player).getTeam());
        }
        ModDynamicBiomes.init();
        ModMiniBiomes.init();
        DynamicBiomeUtils.enable();
        ModStartupConfigs.register();
        ModCommonConfigs.register(context);
        if (LibUtils.isPhysicalClient()) {
            ModClientConfigs.register(context);
            ClientWeaponInputManager.init();
            context.registerExtensionPoint(
                    ConfigScreenHandler.ConfigScreenFactory.class,
                    () -> new ConfigScreenHandler.ConfigScreenFactory(MergedConfigurationScreen::factory)
            );
        }

        ModBlocks.register(eventBus);
        ModItems.register();
        ModVillagers.register(eventBus);
        ModRecipes.register(eventBus);
        ModFeatures.register(eventBus);
        ModEnchantments.ENCHANTMENTS.register(eventBus);
        CriteriaTriggers.register(ShimmerTransmutationTrigger.INSTANCE);

        ModCustomRegistries.register(eventBus);
        TFReferences.init();
        ModFluids.initialize();
        ModPrefix.initialize();

        ModTabs.TABS.register(eventBus);
        ModEntities.register(eventBus);
        ModDataComponentTypes.TYPES.register();
        ModSoundEvents.EVENTS.register(eventBus);
        ModAttachmentTypes.TYPES.register();
        ModSoulSkills.register(eventBus);
        ModAttachmentEntityTypes.register(eventBus);
        ModSummonMarkTypes.register(eventBus);
        ModEffects.EFFECTS.register(eventBus);
        ModMenuTypes.TYPES.register(eventBus);
        ModParticleTypes.PARTICLES.register();
        ModChunkGenerators.GENERATORS.register(eventBus);
        ModCarvers.CARVERS.register(eventBus);
        ModStructures.TYPES.register(eventBus);
        ModLootTables.EntryTypes.TYPES.register(eventBus);
        ModLootTables.ItemConditions.TYPES.register(eventBus);
        ModLootTables.ItemFunctions.TYPES.register(eventBus);
        ModCommands.ARGUMENT_TYPE_INFOS.register(eventBus);
        ModDensityFunctionTypes.TYPES.register(eventBus);

//        MixinEnvironment.getCurrentEnvironment().setOption(MixinEnvironment.Option.DUMP_TARGET_ON_FAILURE, true);
    }

    public static void registerGameRules() {
        if (SPREADABLE_CHANCE == null) {
            SPREADABLE_CHANCE = GameRules.register("confluenceSpreadableChance", GameRules.Category.MISC, new GameRules.Type<>(
                    () -> IntegerArgumentType.integer(0, 100),
                    type -> new GameRules.IntegerValue(type, 10),
                    (server, value) -> {},
                    GameRules.GameRuleTypeVisitor::visitInteger
            ));
        }
    }

    public static ResourceLocation asResource(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    public static String asPlainId(String path) {
        return MODID + ':' + path;
    }

    public static <T> ResourceKey<T> asResourceKey(ResourceKey<? extends Registry<T>> registryKey, String path) {
        return ResourceKey.create(registryKey, asResource(path));
    }

    public static <T> ResourceKey<Registry<T>> asResourceKey(String path) {
        return ResourceKey.createRegistryKey(asResource(path));
    }

    public static <T> TagKey<T> asTagKey(ResourceKey<Registry<T>> registryKey, String path) {
        return TagKey.create(registryKey, asResource(path));
    }

    private static final List<Consumer<TranslationConsumer>> LANGUAGE_PROVIDERS = new ArrayList<>();

    public static void addLanguageProvider(Consumer<TranslationConsumer> consumer) {
        if (DatagenModLoader.isRunningDataGen()) {
            LANGUAGE_PROVIDERS.add(consumer);
        }
    }

    public static void forEachLanguageProvider(Consumer3<String, String, String> consumer3) {
        for (Consumer<TranslationConsumer> provider : LANGUAGE_PROVIDERS) {
            provider.accept(consumer3::accept);
        }
    }
}
