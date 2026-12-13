package org.confluence.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec.*;
import net.neoforged.neoforge.common.TranslatableEnum;
import org.confluence.mod.client.gui.hud.*;
import org.confluence.mod.client.handler.soulcerer.ClientSoulHandler;
import org.confluence.mod.common.entity.npc.trade.NPCTradeMenu;
import org.confluence.mod.common.init.ModTags;
import org.confluence.mod.util.ModUtils;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public final class ModClientConfigs {
    public static Set<Item> crosshairAnimationBlacklist = Set.of();
    public static Set<Item> hitMarkerBlacklist = Set.of();

    public static BooleanValue WEAPON_TOOLTIP_BASE_STATS;
    public static EnumValue<SellPriceDisplay> SELL_PRICE_DISPLAY;

    public static BooleanValue ACHIEVEMENT_TOAST;
    public static ConfigValue<List<? extends String>> CUSTOM_TITLE;

    public static IntValue SOULCERER_BACKGROUND_HUE;
    public static IntValue SOULCERER_BACKGROUND_CONTRAST;
    /// 魂师技能总览界面的背景总开关：关掉后整层背景不画。
    public static BooleanValue SOULCERER_BACKGROUND_ENABLED;

    public static EnumValue<CustomBossBarRenderer.Style> BOSS_BAR_STYLE;
    public static IntValue bossLayoutX;
    public static IntValue bossLayoutY;
    public static IntValue bossBarNameX;
    public static IntValue bossBarNameY;
    public static IntValue bossBarValueX;
    public static IntValue bossBarValueY;
    public static EnumValue<CustomBossBarRenderer.NamePosition> BOSS_BAR_NAME_POSITION;
    public static EnumValue<CustomBossBarRenderer.NumberPosition> BOSS_BAR_NUMBER_POSITION;
    public static BooleanValue BOSS_BAR_NUMBERS_VISIBLE;

    public static BooleanValue TERRA_STYLE_HEALTH;
    public static EnumValue<TerraStyleHealthHud.Health> HEALTH_STYLE;
    public static IntValue HEALTH_OFFSET_X;
    public static IntValue HEALTH_OFFSET_Y;

    public static IntValue foodLayoutX;
    public static IntValue foodLayoutY;
    public static BooleanValue TERRA_STYLE_FOOD;
    public static EnumValue<TerraStyleFoodHud.Food> FOOD_STYLE;

    public static EnumValue<TerraStyleManaHud.Mana> MANA_STYLE;
    public static IntValue MANA_OFFSET_X;
    public static IntValue MANA_OFFSET_Y;

    public static IntValue soulLayoutX;
    public static IntValue soulLayoutY;
    public static EnumValue<TerraStyleManaHud.Soul> SOUL_STYLE;
    public static EnumValue<ClientSoulHandler.Type> SOUL_QUICK_SKILL_STYLE;

    public static IntValue armorLayoutX;
    public static IntValue armorLayoutY;
    public static BooleanValue TERRA_STYLE_ARMOR;
    public static EnumValue<TerraStyleArmorHud.Armor> ARMOR_STYLE;

    public static BooleanValue CROSSHAIR_ANIMATION;
    private static ConfigValue<List<? extends String>> CROSSHAIR_ANIMATION_BLACKLIST;
    public static BooleanValue BOW_CROSSHAIR_ANIMATION;
    public static BooleanValue CROSSBOW_CROSSHAIR_ANIMATION;
    public static BooleanValue GUN_CROSSHAIR_ANIMATION;
    public static BooleanValue REPEATER_CROSSHAIR_ANIMATION;

    public static BooleanValue HIT_MARKER;
    private static ConfigValue<List<? extends String>> HIT_MARKER_BLACKLIST;
    public static BooleanValue HIT_MARKER_MELEE;
    public static BooleanValue HIT_MARKER_RANGED;
    public static BooleanValue HIT_MARKER_MAGIC;
    public static BooleanValue HIT_MARKER_SUMMON;
    public static BooleanValue HIT_MARKER_OTHER;

    public static BooleanValue LEFT_EFFECT_ICON;
    public static IntValue NPC_DIALOG_OFFSET_X;
    public static IntValue NPC_DIALOG_OFFSET_Y;
    public static IntValue EXTRA_INVENTORY_BUTTON_OFFSET_X;
    public static IntValue EXTRA_INVENTORY_BUTTON_OFFSET_Y;

    public static BooleanValue ENABLE_NON_SPIDER_MODEL;
    public static BooleanValue MUTE_WARDEN_SOUND;
    public static BooleanValue BLOODY_EFFECT;
    public static EnumValue<ShellBurstMode> DESTROYER_SHELL_BURST_MODE;
    public static EnumValue<GoreEffect> GORE_EFFECT;
    public static EnumValue<IndicatorMode> DAMAGE_INDICATOR;
    public static EnumValue<IndicatorMode> HEAL_INDICATOR;
    public static BooleanValue WEAPON_PLAYER_ANIMATION;
    public static BooleanValue VIRTUAL_ENTITY_FIRST_PERSON_FADE;

    public static IntValue MIN_ECTO_MIST_EFFECT_RADIUS;

    public static IntValue RAINBOW_COUNT;
    public static BooleanValue RAINBOW_GRADIENT;

    private static EnumValue<WeaponUseButton> STAFF_USE_BUTTON;
    private static EnumValue<WeaponUseButton> WHIP_USE_BUTTON;
    private static EnumValue<WeaponUseButton> YOYO_USE_BUTTON;
    private static EnumValue<WeaponUseButton> GUN_USE_BUTTON;
    private static EnumValue<WeaponUseButton> FLAIL_USE_BUTTON;

    public static IntValue SHOW_WIND_PARTICLES;
    public static BooleanValue WIND_SLANTS_RAIN_CLOUDS;
    public static BooleanValue BLIZZARD_AMBIENCE;

    public static BooleanValue NIGHTS_EDGE_ANIMATION;

    public static void onLoad() {
        crosshairAnimationBlacklist = CROSSHAIR_ANIMATION_BLACKLIST.get().stream().map(id -> BuiltInRegistries.ITEM.getOptional(ResourceLocation.tryParse(id))).filter(Optional::isPresent).map(Optional::get).collect(Collectors.toUnmodifiableSet());
        CrosshairHud.clear();
        hitMarkerBlacklist = HIT_MARKER_BLACKLIST.get().stream().map(id -> BuiltInRegistries.ITEM.getOptional(ResourceLocation.tryParse(id))).filter(Optional::isPresent).map(Optional::get).collect(Collectors.toUnmodifiableSet());
        if (HIT_MARKER.isFalse()) {
            HitMarkerHud.clear();
        }
    }

    public static void register(ModContainer container) {
        Builder builder = new Builder();

        {
            builder.push("GUI");
            {
                builder.push("ItemTooltips");
                WEAPON_TOOLTIP_BASE_STATS = builder.comment("Show weapon / soul skill damage and cooldown with base stats, excluding player equipment and effects. Disabled by default to show the final values with player bonuses and cooldown reductions.").define("weaponTooltipBaseStats", false);
                SELL_PRICE_DISPLAY = builder.defineEnum("sellPriceDisplay", SellPriceDisplay.EVERYWHERE);
                builder.pop();
            }
            NPC_DIALOG_OFFSET_X = builder.comment("Saved horizontal NPC dialog position relative to its default.").defineInRange("npcDialogOffsetX", 0, -8192, 8192);
            NPC_DIALOG_OFFSET_Y = builder.comment("Saved vertical NPC dialog position relative to its default.").defineInRange("npcDialogOffsetY", 0, -8192, 8192);
            ACHIEVEMENT_TOAST = builder.define("achievementToast", true);
            CUSTOM_TITLE = builder.defineListAllowEmpty("customTitle", List.of(), ()->"Your Custom Title", o -> o instanceof String);
            {
                builder.push("Soulcerer");
                /// 总开关放在同一分组的最前面，与色相 / 对比度 / 树木 / 魔法效果一起。
                SOULCERER_BACKGROUND_ENABLED = builder.comment("Draw the dynamic background of the Soul Skill Overview screen. Disable to keep only the widgets.").define("soulcererBackgroundEnabled", true);
                SOULCERER_BACKGROUND_HUE = builder.defineInRange("soulcererBackgroundHue", 270, 0, 360);
                SOULCERER_BACKGROUND_CONTRAST = builder.defineInRange("soulcererBackgroundContrast", 255, 0, 255);
                builder.pop();
            }
            builder.pop();
        }
        {
            builder.push("HUD");
            {
                builder.push("Boss");
                bossLayoutX = builder.defineInRange("bossLayoutX", 0, -8192, 8192);
                bossLayoutY = builder.defineInRange("bossLayoutY", 0, -8192, 8192);
                BOSS_BAR_STYLE = builder.defineEnum("bossBarStyle", CustomBossBarRenderer.Style.STATIC);
                bossBarNameX = builder.defineInRange("bossBarNameX", 0, -8192, 8192);
                bossBarNameY = builder.defineInRange("bossBarNameY", 0, -8192, 8192);
                bossBarValueX = builder.defineInRange("bossBarValueX", 0, -8192, 8192);
                bossBarValueY = builder.defineInRange("bossBarValueY", 0, -8192, 8192);
                BOSS_BAR_NAME_POSITION = builder.comment("Position of boss names around custom boss bars.").defineEnum("bossBarNamePosition", CustomBossBarRenderer.NamePosition.TOP);
                BOSS_BAR_NUMBER_POSITION = builder.comment("Position of health values around custom boss bars.").defineEnum("bossBarNumberPosition", CustomBossBarRenderer.NumberPosition.BOTTOM);
                BOSS_BAR_NUMBERS_VISIBLE = builder.comment("Show exact health values on custom boss bars.").define("bossBarNumbersVisible", true);
                builder.pop();
            }
            {
                builder.push("Health");
                TERRA_STYLE_HEALTH = builder.define("terraStyleHealth", true);
                HEALTH_STYLE = builder.defineEnum("healthStyle", TerraStyleHealthHud.Health.OVERLAY);
                HEALTH_OFFSET_X = builder.defineInRange("healthOffsetX", 0, -256, 256);
                HEALTH_OFFSET_Y = builder.defineInRange("healthOffsetY", 0, -256, 256);
                builder.pop();
            }
            {
                builder.push("Food");
                foodLayoutX = builder.defineInRange("foodLayoutX", 0, -8192, 8192);
                foodLayoutY = builder.defineInRange("foodLayoutY", 0, -8192, 8192);
                TERRA_STYLE_FOOD = builder.define("terraStyleFood", true);
                FOOD_STYLE = builder.defineEnum("foodStyle", TerraStyleFoodHud.Food.OVERLAY);
                builder.pop();
            }
            {
                builder.push("Mana");
                MANA_STYLE = builder.defineEnum("manaStyle", TerraStyleManaHud.Mana.OVERLAY);
                MANA_OFFSET_X = builder.defineInRange("manaOffsetX", 0, -256, 256);
                MANA_OFFSET_Y = builder.defineInRange("manaOffsetY", 0, -256, 256);
                builder.pop();
            }
            {
                builder.push("Soulcerer");
                soulLayoutX = builder.defineInRange("soulLayoutX", 0, -8192, 8192);
                soulLayoutY = builder.defineInRange("soulLayoutY", 0, -8192, 8192);
                SOUL_STYLE = builder.defineEnum("soulStyle", TerraStyleManaHud.Soul.OVERLAY);
                SOUL_QUICK_SKILL_STYLE = builder.defineEnum("soulcererQuickSkillStyle", ClientSoulHandler.Type.ROULETTE_WHEEL_SMALL);
                builder.pop();
            }
            {
                builder.push("Armor");
                armorLayoutX = builder.defineInRange("armorLayoutX", 0, -8192, 8192);
                armorLayoutY = builder.defineInRange("armorLayoutY", 0, -8192, 8192);
                TERRA_STYLE_ARMOR = builder.define("terraStyleArmor", true);
                ARMOR_STYLE = builder.defineEnum("armorStyle", TerraStyleArmorHud.Armor.OVERLAY);
                builder.pop();
            }
            {
                builder.push("Crosshair");
                CROSSHAIR_ANIMATION = builder.define("crosshairAnimation", true);
                CROSSHAIR_ANIMATION_BLACKLIST = builder.defineListAllowEmpty("crosshairAnimationBlacklist", List.of(), () -> BuiltInRegistries.ITEM.getKey(Items.BOW).toString(), value -> value instanceof String id && ResourceLocation.tryParse(id) != null);
                BOW_CROSSHAIR_ANIMATION = builder.define("bowCrosshairAnimation", true);
                CROSSBOW_CROSSHAIR_ANIMATION = builder.define("crossbowCrosshairAnimation", true);
                GUN_CROSSHAIR_ANIMATION = builder.define("gunCrosshairAnimation", true);
                REPEATER_CROSSHAIR_ANIMATION = builder.define("repeaterCrosshairAnimation", true);
                builder.pop();
            }
            {
                builder.push("HitMarker");
                HIT_MARKER = builder.define("hitMarker", true);
                HIT_MARKER_BLACKLIST = builder.defineListAllowEmpty("hitMarkerBlacklist", List.of(), () -> BuiltInRegistries.ITEM.getKey(Items.BOW).toString(), value -> value instanceof String id && ResourceLocation.tryParse(id) != null);
                HIT_MARKER_MELEE = builder.define("hitMarkerMelee", true);
                HIT_MARKER_RANGED = builder.define("hitMarkerRanged", true);
                HIT_MARKER_MAGIC = builder.define("hitMarkerMagic", true);
                HIT_MARKER_SUMMON = builder.define("hitMarkerSummon", true);
                HIT_MARKER_OTHER = builder.define("hitMarkerOther", true);
                builder.pop();
            }
            LEFT_EFFECT_ICON = builder.define("leftEffectIcon", true);
            EXTRA_INVENTORY_BUTTON_OFFSET_X = builder.defineInRange("extraInventoryButtonOffsetX", 0, -256, 256);
            EXTRA_INVENTORY_BUTTON_OFFSET_Y = builder.defineInRange("extraInventoryButtonOffsetY", 0, -256, 256);
            builder.pop();
        }
        {
            builder.push("Entity");
            ENABLE_NON_SPIDER_MODEL = builder.gameRestart().define("enableNonSpiderModel", false);
            MUTE_WARDEN_SOUND = builder.define("muteWardenSound", false);
            BLOODY_EFFECT = builder.define("bloodyEffect", true);
            GORE_EFFECT = builder.defineEnum("goreEffect", GoreEffect.CONFLUENCE_VANILLA);
            DESTROYER_SHELL_BURST_MODE = builder.defineEnum("destroyerShellBurstMode", ShellBurstMode.SIMULTANEOUS);
            DAMAGE_INDICATOR = builder.defineEnum("damageIndicator", IndicatorMode.VIRTUAL);
            HEAL_INDICATOR = builder.defineEnum("healIndicator", IndicatorMode.VIRTUAL);
            VIRTUAL_ENTITY_FIRST_PERSON_FADE = builder.comment("Fade nearby virtual entities in first person.").define("virtualEntityFirstPersonFade", true);
            builder.pop();
        }
        {
            builder.push("Biome");
            MIN_ECTO_MIST_EFFECT_RADIUS = builder.defineInRange("minEctoMistEffectRadius", 10, 0, 100);
            {
                builder.push("The Hallow");
                RAINBOW_COUNT = builder.defineInRange("rainbowCount", 3, 0, 20);
                RAINBOW_GRADIENT = builder.define("rainbowGradient", false);
                builder.pop();
            }
            builder.pop();
        }
        {
            builder.push("WeaponInput");
            STAFF_USE_BUTTON = builder.defineEnum("staffUseButton", WeaponUseButton.RIGHT);
            WHIP_USE_BUTTON = builder.defineEnum("whipUseButton", WeaponUseButton.LEFT);
            YOYO_USE_BUTTON = builder.defineEnum("yoyoUseButton", WeaponUseButton.LEFT);
            GUN_USE_BUTTON = builder.defineEnum("gunUseButton", WeaponUseButton.LEFT);
            FLAIL_USE_BUTTON = builder.defineEnum("flailUseButton", WeaponUseButton.LEFT);
            builder.pop();
        }
        {
            // 风系统里**纯视听**的两项放这里；影响玩法的那几项（风速频率、局地风向偏差、
            // 沙尘暴/暴风雪的实体受力）属于服务端行为，留在 CommonConfigs。
            builder.push("Weather");
            SHOW_WIND_PARTICLES = builder.defineInRange("showWindParticles", 90, 0, 100);
            WIND_SLANTS_RAIN_CLOUDS = builder.define("windSlantsRainClouds", true);
            BLIZZARD_AMBIENCE = builder.define("blizzardAmbience", true);
            builder.pop();
        }
        {
            builder.push("PlayerAnimation");
            WEAPON_PLAYER_ANIMATION = builder.gameRestart().define("weaponPlayerAnimation", true);
            NIGHTS_EDGE_ANIMATION = builder.define("nightsEdgeAnimation", true);
            builder.pop();
        }

        container.registerConfig(ModConfig.Type.CLIENT, builder.build());
    }

    /// 返回当前物品配置的主要动作键；不属于这五类武器时返回 {@code null}。
    public static @Nullable WeaponUseButton weaponUseButton(ItemStack stack) {
        Holder<Item> holder = stack.getItem().builtInRegistryHolder();
        if (holder.is(ModTags.Items.MANA_WEAPON)) {
            return STAFF_USE_BUTTON.get();
        } else if (holder.is(ModTags.Items.WHIP)) {
            return WHIP_USE_BUTTON.get();
        } else if (holder.is(ModTags.Items.YOYO)) {
            return YOYO_USE_BUTTON.get();
        } else if (holder.is(ModTags.Items.GUN)) {
            return GUN_USE_BUTTON.get();
        } else if (holder.is(ModTags.Items.FLAIL)) {
            return FLAIL_USE_BUTTON.get();
        }
        return null;
    }

    public static boolean usesLeftWeaponButton(ItemStack stack) {
        return weaponUseButton(stack) == WeaponUseButton.LEFT;
    }

    public enum WeaponUseButton implements TranslatableEnum {
        LEFT,
        RIGHT;

        @Override
        public Component getTranslatedName() {
            return Component.translatable("confluence.configuration.weaponInputButton." + name().toLowerCase(Locale.ROOT));
        }
    }

    public enum GoreEffect implements TranslatableEnum {
        OFF {
            @Override
            public boolean isInvalidFor(@Nullable LivingEntity living, @Nullable Item item) {
                return true;
            }
        },
        CONFLUENCE {
            @Override
            public boolean isInvalidFor(@Nullable LivingEntity living, @Nullable Item item) {
                if (living != null) {
                    EntityType<?> type = living.getType();
                    if (type.is(ModTags.EntityTypes.GORE_EFFECT_BLACKLIST)) {
                        return true;
                    }
                    return !ModUtils.isFromConfluence(BuiltInRegistries.ENTITY_TYPE, type);
                }
                if (item != null) {
                    return !ModUtils.isFromConfluence(BuiltInRegistries.ITEM, item);
                }
                return true;
            }
        },
        CONFLUENCE_VANILLA {
            @Override
            public boolean isInvalidFor(@Nullable LivingEntity living, @Nullable Item item) {
                String namespace;
                if (living != null) {
                    EntityType<?> type = living.getType();
                    if (type.is(ModTags.EntityTypes.GORE_EFFECT_BLACKLIST)) {
                        return true;
                    }
                    namespace = BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace();
                } else if (item != null) {
                    namespace = BuiltInRegistries.ITEM.getKey(item).getNamespace();
                } else {
                    return true;
                }
                return !ResourceLocation.DEFAULT_NAMESPACE.equals(namespace) && !ModUtils.CONFLUENCE_NAMESPACES.contains(namespace);
            }
        },
        ALL {
            @Override
            public boolean isInvalidFor(@Nullable LivingEntity living, @Nullable Item item) {
                return living != null && living.getType().is(ModTags.EntityTypes.GORE_EFFECT_BLACKLIST);
            }
        };

        @Override
        public Component getTranslatedName() {
            return Component.translatable("confluence.configuration.goreEffect." + name().toLowerCase(Locale.ROOT));
        }

        public abstract boolean isInvalidFor(@Nullable LivingEntity living, @Nullable Item item);
    }

    public enum SellPriceDisplay implements TranslatableEnum {
        NEVER {
            @Override
            public boolean test() {
                return false;
            }
        },
        EVERYWHERE {
            @Override
            public boolean test() {
                return true;
            }
        },
        TRADE_SCREEN {
            @Override
            public boolean test() {
                return Minecraft.getInstance().player != null
                        && Minecraft.getInstance().player.containerMenu instanceof NPCTradeMenu;
            }
        };

        public abstract boolean test();

        @Override
        public Component getTranslatedName() {
            return Component.translatable("confluence.configuration.sellPriceDisplay." + name().toLowerCase(Locale.ROOT));
        }
    }

    public enum ShellBurstMode implements TranslatableEnum {
        SIMULTANEOUS,
        SEQUENTIAL;

        @Override
        public Component getTranslatedName() {
            return Component.translatable("confluence.configuration.destroyerShellBurstMode." + name().toLowerCase(Locale.ROOT));
        }
    }

    public enum IndicatorMode implements TranslatableEnum {
        VIRTUAL,
        /// 关闭：既不生成原版伤害指示粒子，也不显示虚拟信息
        OFF;

        public boolean isVirtual() {
            return this == VIRTUAL;
        }

        /// 关闭时伤害 / 治疗数值完全不显示
        public boolean isOff() {
            return this == OFF;
        }

        @Override
        public Component getTranslatedName() {
            return Component.translatable("confluence.configuration.indicatorMode." + name().toLowerCase(Locale.ROOT));
        }
    }
}
