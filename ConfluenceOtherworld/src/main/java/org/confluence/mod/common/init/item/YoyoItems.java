package org.confluence.mod.common.init.item;

import net.minecraft.world.item.Item;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.item.yoyo.*;
import org.mesdag.portlib.registries.PortDeferredItem;
import org.mesdag.portlib.registries.PortItemRegistration;
import org.mesdag.portlib.registries.PortRegisterHandler;

import java.util.function.Supplier;


public class YoyoItems {
    public static void init() {}

    public static final PortItemRegistration ITEMS = PortRegisterHandler.item(Confluence.MODID);
    public static final PortDeferredItem<YoyoItem> AMAZON = register("amazon", "亚马逊球", ModRarity.ORANGE, 7F, 13.4375F, 2.4375F, 8, 3.75F);
    public static final PortDeferredItem<YoyoItem> ARTERY = register("artery", "血脉球", ModRarity.BLUE, 6.5F, 12.9375F, 2.25F, 6, 4F);
    public static final PortDeferredItem<YoyoItem> CASCADE = registerItem("cascade", "喷流球", () -> new CascadeYoyoItem(
            ModRarity.ORANGE, 11.5F, 14.6875F, 2.625F, 260, 4.3F,
            2, 3, 1, 4, 2.0F, 0.8, 13
    ));
    public static final PortDeferredItem<YoyoItem> CODE_1 = register("code_1", "代码1球", ModRarity.GREEN, 8F, 13.75F, 2.4375F, 9, 3.25F);
    public static final PortDeferredItem<YoyoItem> HIVE_FIVE = registerItemWithEnglishName("hive_five", "蜂巢球", "Hive-Five", () -> new HiveFiveYoyoItem(
            ModRarity.ORANGE, 10F, 14.0625F, 2.625F, 220, 3.75F,
            3, 0.5F
    ));
    public static final PortDeferredItem<YoyoItem> MALAISE = register("malaise", "抑郁球", ModRarity.BLUE, 7F, 12.1875F, 2.34375F, 7, 4.5F);
    public static final PortDeferredItem<YoyoItem> RALLY = register("rally", "对打球", ModRarity.BLUE, 5F, 10.625F, 2.0625F, 5, 3.5F);
    public static final PortDeferredItem<YoyoItem> VALOR = register("valor", "英勇球", ModRarity.ORANGE, 12F, 14.0625F, 2.625F, 11, 3.85F);
    public static final PortDeferredItem<YoyoItem> WOODEN_YOYO = register("wooden_yoyo", "木悠悠球", ModRarity.WHITE, 2.3F, 8.125F, 1.6875F, 3, 2.5F);
    public static final PortDeferredItem<YoyoItem> CHIK = registerItem("chik", "吉克球", () -> new ChikYoyoItem(
            ModRarity.LIGHT_RED, 19F, 17.1875F, 2.8125F, 320, 3.3F,
            3, 5, 2, 1.0F, 0.8, 7
    ));
    public static final PortDeferredItem<YoyoItem> FORMAT_C = registerItemWithEnglishName("format_c", "好胜球", "Format:C", () -> new FormatCYoyoItem(
            ModRarity.PINK, 19, 20, 3.1875F, 320, 3.25F,
            0.2F, 2.5F
    ));
    public static final PortDeferredItem<YoyoItem> HEL_FIRE = registerItemWithEnglishName("hel_fire", "狱火球", "Hel-Fire", () -> new HelFireYoyoItem(
            ModRarity.LIGHT_RED, 19F, 20.625F, 2.8125F, 240, 4.5F,
            60, 160
    ));
    public static final PortDeferredItem<YoyoItem> AMAROK = registerItem("amarok", "冰雪悠悠球", () -> new AmarokYoyoItem(
            ModRarity.LIGHT_RED, 21F, 16.875F, 2.625F, 300, 2.8F,
            3, 40, 100
    ));
    public static final PortDeferredItem<YoyoItem> GRADIENT = register("gradient", "渐变球", ModRarity.LIGHT_RED, 25F, 15.625F, 3F, 30, 3.8F);
    public static final PortDeferredItem<YoyoItem> CODE_2 = register("code_2", "代码2球", ModRarity.PINK, 27F, 17.5F, 3.1875F, 0, 3.8F);
    public static final PortDeferredItem<YoyoItem> YELETS = registerItem("yelets", "叶列茨球", () -> new YeletsYoyoItem(
            ModRarity.PINK, 28, 18.125F, 3F, 280, 3.1F,
            40
    ));
    public static final PortDeferredItem<YoyoItem> THE_EYE_OF_CTHULHU = registerItemWithEnglishName("the_eye_of_cthulhu", "克苏鲁之眼悠悠球", "The Eye of Cthulhu", () -> new EyeOfCthulhuYoyoItem(
            ModRarity.YELLOW, 55F, 22.5F, 3.09375F, 0, 3.5F,
            7, 2, 2.0F, 1.2, 5
    ));
    public static final PortDeferredItem<YoyoItem> KRAKEN = registerItem("kraken", "克拉肯球", () -> new KrakenYoyoItem(
            ModRarity.YELLOW, 47, 23.75F, 4.125F, 0, 4.3F,
            4, 3, 1.85, 0.75F, 0.1F, 0.5F, 0.8
    ));
    public static final PortDeferredItem<YoyoItem> TERRARIAN = registerItem("terrarian", "泰拉悠悠球", () -> new TerrarianYoyoItem(
            ModRarity.RED, 95F, 25, 3.28125F, 0, 6.5F,
            2, 4, 0.1F, 1.0F, 0.8, 25
    ));

    /// @param registryId  物品注册名。
    /// @param chineseName 物品中文名。
    /// @param rarity      物品稀有度。
    /// @param damage      球体的基础接触伤害。
    /// @param range       基础绳长，单位为格。
    /// @param speed       追踪速度上限，单位为格/刻。
    /// @param lifetime    基础滞空时间，单位为秒。0 表示不限时。
    /// @param knockback   基础击退值，抛出时除以 6 再加上玩家的击退属性。
    private static PortDeferredItem<YoyoItem> register(
            String registryId, String chineseName, ModRarity rarity,
            float damage, float range, float speed, int lifetime, float knockback
    ) {
        PortDeferredItem<YoyoItem> entry = ITEMS.register(registryId, () -> new YoyoItem(new Item.Properties().unbreakable(), rarity,
                damage, range, speed, lifetime * 20, knockback));
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static <T extends Item> PortDeferredItem<T> registerItem(String registryId, String chineseName, Supplier<T> factory) {
        PortDeferredItem<T> entry = ITEMS.register(registryId, factory::get);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static <T extends Item> PortDeferredItem<T> registerItemWithEnglishName(String registryId, String chineseName, String englishName, Supplier<T> factory) {
        PortDeferredItem<T> entry = ITEMS.register(registryId, factory::get);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), englishName, chineseName));
        return entry;
    }
}
