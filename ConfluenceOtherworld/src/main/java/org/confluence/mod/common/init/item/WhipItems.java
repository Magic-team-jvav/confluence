package org.confluence.mod.common.init.item;

import net.minecraft.world.item.Item;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.init.ModSummonMarkTypes;
import org.confluence.mod.common.item.whip.*;
import org.mesdag.portlib.registries.PortDeferredItem;
import org.mesdag.portlib.registries.PortItemRegistration;
import org.mesdag.portlib.registries.PortRegisterHandler;

import java.util.function.Supplier;


public final class WhipItems {
    public static final PortItemRegistration ITEMS = PortRegisterHandler.item(Confluence.MODID);

    public static final PortDeferredItem<LeatherWhipItem> LEATHER_WHIP = registerItem("leather_whip", "皮鞭", () -> new LeatherWhipItem(ModSummonMarkTypes.LEATHER_WHIP));
    public static final PortDeferredItem<BaseWhipItem> SLUB_WHIP = registerItem("slub_whip", "竹节鞭", () -> new BaseWhipItem("slub_whip", ModRarity.WHITE, 5F, 0.2F, 0.5F, 15, ModSummonMarkTypes.SLUB_WHIP));
    public static final PortDeferredItem<BaseWhipItem> RUBY_WHIP = registerItem("ruby_whip", "红玉鞭", () -> new BaseWhipItem("ruby_whip", ModRarity.BLUE, 9.7F, 0.5F, 0.8F, 15, ModSummonMarkTypes.RUBY_WHIP));
    public static final PortDeferredItem<BaseWhipItem> AMBER_WHIP = registerItem("amber_whip", "琥珀鞭", () -> new BaseWhipItem("amber_whip", ModRarity.BLUE, 9.7F, 0.5F, 0.8F, 15, ModSummonMarkTypes.AMBER_WHIP));
    public static final PortDeferredItem<BaseWhipItem> TOPAZ_WHIP = registerItem("topaz_whip", "黄玉鞭", () -> new BaseWhipItem("topaz_whip", ModRarity.BLUE, 9.5F, 0.5F, 0.8F, 15, ModSummonMarkTypes.TOPAZ_WHIP));
    public static final PortDeferredItem<BaseWhipItem> JADE_WHIP = registerItem("jade_whip", "翡翠鞭", () -> new BaseWhipItem("jade_whip", ModRarity.BLUE, 9.6F, 0.5F, 0.8F, 15, ModSummonMarkTypes.JADE_WHIP));
    public static final PortDeferredItem<BaseWhipItem> DIAMOND_WHIP = registerItem("diamond_whip", "钻石鞭", () -> new BaseWhipItem("diamond_whip", ModRarity.BLUE, 9.8F, 0.5F, 0.8F, 15, ModSummonMarkTypes.DIAMOND_WHIP));
    public static final PortDeferredItem<BaseWhipItem> SAPPHIRE_WHIP = registerItem("sapphire_whip", "蓝玉鞭", () -> new BaseWhipItem("sapphire_whip", ModRarity.BLUE, 9.6F, 0.5F, 0.8F, 15, ModSummonMarkTypes.SAPPHIRE_WHIP));
    public static final PortDeferredItem<BaseWhipItem> AMETHYST_WHIP = registerItem("amethyst_whip", "紫晶鞭", () -> new BaseWhipItem("amethyst_whip", ModRarity.BLUE, 9.5F, 0.5F, 0.8F, 15, ModSummonMarkTypes.AMETHYST_WHIP));
    public static final PortDeferredItem<SwampWhipItem> SWAMP_WHIP = registerItem("swamp_whip", "沼泽藤蔓", () -> new SwampWhipItem(ModSummonMarkTypes.SWAMP_WHIP));
    public static final PortDeferredItem<SnapthornItem> SNAPTHORN = registerItem("snapthorn", "荆鞭", () -> new SnapthornItem(ModSummonMarkTypes.SNAPTHORN));
    public static final PortDeferredItem<BaseWhipItem> SPINAL_TAP = registerItem("spinal_tap", "脊柱骨鞭", () -> new BaseWhipItem("spinal_tap", ModRarity.GREEN, 26F, BaseWhipItem.attackSpeedModifierForUseTime(30), 1.6F, 13, ModSummonMarkTypes.SPINAL_TAP) {
        @Override
        public float damageFalloff() {
            return 0.9F;
        }

        @Override
        public float minimumDamageMultiplier() {
            return 0.0F;
        }
    });
    public static final PortDeferredItem<FirecrackerItem> FIRECRACKER = registerItem("firecracker", "鞭炮", () -> new FirecrackerItem(ModSummonMarkTypes.FIRECRACKER));
    /// 风鞭：与目标高度差越大伤害越高。
    public static final PortDeferredItem<WindWhipItem> WIND_WHIP = registerItem("wind_whip", "风鞭", () -> new WindWhipItem(ModSummonMarkTypes.WIND_WHIP));
    /// 星惧：命中后冒出可追逐的坠星，接住获得「摘星」。
    public static final PortDeferredItem<StarFearWhipItem> STAR_FEAR = registerItem("star_fear", "星惧", () -> new StarFearWhipItem(ModSummonMarkTypes.STAR_FEAR));
    /// 以下为泰拉源码白板鞭子：伤害取源码 -3，攻速按 useTime 统一换算，其余数值拟合；特殊效果暂未实现。
    public static final PortDeferredItem<BaseWhipItem> COB_WHIP = registerItem(
            "cob_whip", "蛛网鞭", () -> new BaseWhipItem(
                    "cob_whip", null, ModRarity.BLUE, 6F, BaseWhipItem.attackSpeedModifierForUseTime(35),
                    1.3875F, 15, ModSummonMarkTypes.COB_WHIP, 0.4F
            )
    );
    public static final PortDeferredItem<BaseWhipItem> COOL_WHIP = registerItem(
            "cool_whip", "冷鞭", () -> new BaseWhipItem(
                    "cool_whip", "cool_whip_head", ModRarity.LIGHT_RED, 42F, BaseWhipItem.attackSpeedModifierForUseTime(30),
                    2.775F, 15, ModSummonMarkTypes.COOL_WHIP, 0.7F
            )
    );
    public static final PortDeferredItem<BaseWhipItem> DURENDAL = registerItem(
            "durendal", "迪朗达尔", () -> new BaseWhipItem(
                    "durendal", null, ModRarity.PINK, 52F, BaseWhipItem.attackSpeedModifierForUseTime(28),
                    3.2375F, 15, ModSummonMarkTypes.DURENDAL, 0.8F
            ) {
                @Override
                public boolean flipModelY() {
                    return true;
                }
            }
    );
    public static final PortDeferredItem<BaseWhipItem> DARK_HARVEST = registerItem(
            "dark_harvest", "暗黑收割", () -> new BaseWhipItem(
                    "dark_harvest", null, ModRarity.YELLOW, 107F, BaseWhipItem.attackSpeedModifierForUseTime(27),
                    3.9775F, 15, ModSummonMarkTypes.DARK_HARVEST, 0.9F
            ) {
                @Override
                public boolean flipModelY() {
                    return true;
                }
            }
    );
    public static final PortDeferredItem<BaseWhipItem> MORNING_STAR = registerItem(
            "morning_star", "晨星", () -> new BaseWhipItem(
                    "morning_star", "morning_star_head", ModRarity.YELLOW, 157F, BaseWhipItem.attackSpeedModifierForUseTime(35),
                    2.96F, 15, ModSummonMarkTypes.MORNING_STAR, 0.95F
            )
    );
    public static final PortDeferredItem<BaseWhipItem> KALEIDOSCOPE = registerItem(
            "kaleidoscope", "万花筒", () -> new BaseWhipItem(
                    "kaleidoscope", "kaleidoscope_head", ModRarity.YELLOW, 167F, BaseWhipItem.attackSpeedModifierForUseTime(30),
                    4.07F, 15, ModSummonMarkTypes.KALEIDOSCOPE, 0.8F
            ) {
                @Override
                public boolean glowing() {
                    return true;
                }
            }
    );
    public static final PortDeferredItem<BaseWhipItem> SOULSCOURGE = registerItem(
            "soulscourge", "魂笞", () -> new BaseWhipItem(
                    "soulscourge", "soulscourge_head", ModRarity.BLUE, 14F, BaseWhipItem.attackSpeedModifierForUseTime(30),
                    1.7575F, 15, ModSummonMarkTypes.SOULSCOURGE, 0.6F
            )
    );
    public static final PortDeferredItem<BaseWhipItem> VASCULASH = registerItem(
            "vasculash", "脉鞭", () -> new BaseWhipItem(
                    "vasculash", "vasculash_head", ModRarity.BLUE, 16F, BaseWhipItem.attackSpeedModifierForUseTime(30),
                    1.5725F, 15, ModSummonMarkTypes.VASCULASH, 0.6F
            )
    );
    public static final PortDeferredItem<BaseWhipItem> STARCRASH = registerItem(
            "starcrash", "星坠", () -> new BaseWhipItem(
                    "starcrash", null, ModRarity.GREEN, 15F, BaseWhipItem.attackSpeedModifierForUseTime(30),
                    2.035F, 15, ModSummonMarkTypes.STARCRASH, 0.7F
            ) {
                @Override
                public boolean glowing() {
                    return true;
                }

                @Override
                public boolean cullFaces() {
                    return true;
                }
            }
    );
    public static final PortDeferredItem<BaseWhipItem> VULGAR_DISPLAY_OF_FLOWER = registerItem(
            "vulgar_display_of_flower", "花之粗鄙展示", () -> new BaseWhipItem(
                    "vulgar_display_of_flower", "vulgar_display_of_flower_head", ModRarity.LIME, 47F, BaseWhipItem.attackSpeedModifierForUseTime(30),
                    3.33F, 15, ModSummonMarkTypes.VULGAR_DISPLAY_OF_FLOWER, 0.85F
            )
    );
    public static final PortDeferredItem<BaseWhipItem> ELECTRIC_EEL = registerItem(
            "electric_eel", "电鳗", () -> new BaseWhipItem(
                    "electric_eel", "electric_eel_head", ModRarity.YELLOW, 147F, BaseWhipItem.attackSpeedModifierForUseTime(30),
                    3.7F, 15, ModSummonMarkTypes.ELECTRIC_EEL, 0.95F
            )
    );
    public static final PortDeferredItem<BaseWhipItem> CONSTELLATION = registerItem(
            "constellation", "星座", () -> new BaseWhipItem(
                    "constellation", "constellation_head", ModRarity.RED, 127F, BaseWhipItem.attackSpeedModifierForUseTime(30),
                    4.07F, 15, ModSummonMarkTypes.CONSTELLATION, 0.9F
            ) {
                @Override
                public boolean glowing() {
                    return true;
                }
            }
    );
    public static final PortDeferredItem<BaseWhipItem> POSSESSION = registerItem(
            "possession", "私有物", () -> new BaseWhipItem(
                    "possession", "possession_head", ModRarity.RED, 107F, BaseWhipItem.attackSpeedModifierForUseTime(30),
                    4.07F, 15, ModSummonMarkTypes.POSSESSION, 0.95F
            )
    );
    public static final PortDeferredItem<BaseWhipItem> SLIME_WHIP = registerItem(
            "slime_whip", "史莱姆鞭子", () -> new BaseWhipItem(
                    "slime_whip", "slime_whip_head", ModRarity.BLUE, 12F, BaseWhipItem.attackSpeedModifierForUseTime(30),
                    1.3875F, 15, ModSummonMarkTypes.SLIME_WHIP, 0.4F
            )
    );

    private WhipItems() {}

    private static <T extends Item> PortDeferredItem<T> registerItem(String registryId, String chineseName, Supplier<T> factory) {
        PortDeferredItem<T> entry = ITEMS.register(registryId, factory::get);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }
}
