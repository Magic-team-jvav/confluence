package org.confluence.mod.common.init.item;

import net.minecraft.world.item.Item;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.lib.common.item.CustomRarityItem;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.item.mount.MountItem;
import org.confluence.mod.common.item.mount.RollerSkatesItem;
import org.mesdag.portlib.registries.PortDeferredItem;
import org.mesdag.portlib.registries.PortItemRegistration;
import org.mesdag.portlib.registries.PortRegisterHandler;

import java.util.function.Supplier;

public final class MountItems {
    public static final PortItemRegistration ITEMS = PortRegisterHandler.item(Confluence.MODID);

    public static final PortDeferredItem<Item> FUZZY_CARROT = registerItem("fuzzy_carrot", "绒毛胡萝卜", () -> new CustomRarityItem(new Item.Properties().stacksTo(1), ModRarity.ORANGE));
    public static final PortDeferredItem<Item> SLIMY_SADDLE = registerItem("slimy_saddle", "粘鞍", () -> new MountItem<>(ModEntities.RIDEABLE_SLIME));
    public static final PortDeferredItem<Item> HONEYED_GOGGLES = registerItem("honeyed_goggles", "涂蜜护目镜", () -> new MountItem<>(ModEntities.RIDEABLE_BEE));
    public static final PortDeferredItem<Item> BLESSED_APPLE = registerItem("blessed_apple", "恩赐苹果", () -> new MountItem<>(ModEntities.RIDEABLE_UNICORN));
    public static final PortDeferredItem<Item> SUPERHEATED_BLOOD = registerItem("superheated_blood", "过热的血", () -> new MountItem<>(ModEntities.RIDEABLE_LAVA_SHARK));

    // TODO 等待坐骑获取清单后补充掉落或配方。
    public static final PortDeferredItem<Item> ANCIENT_HORN = registerItem("ancient_horn", "远古号角", () -> new MountItem<>(ModEntities.RIDEABLE_BASILISK));
    public static final PortDeferredItem<Item> GLIDER_SADDLE = registerItem("glider_saddle", "滑行怪鞍", () -> new MountItem<>(ModEntities.RIDEABLE_GLIDER));
    public static final PortDeferredItem<RollerSkatesItem> BLUE_ROLLER_SKATES = registerItem("blue_roller_skates", "蓝色轮滑鞋", () -> new RollerSkatesItem(ModEntities.BLUE_ROLLER_SKATES));
    public static final PortDeferredItem<RollerSkatesItem> GREEN_ROLLER_SKATES = registerItem("green_roller_skates", "绿色轮滑鞋", () -> new RollerSkatesItem(ModEntities.GREEN_ROLLER_SKATES));
    public static final PortDeferredItem<RollerSkatesItem> CLASSIC_ROLLER_SKATES = registerItem("classic_roller_skates", "经典轮滑鞋", () -> new RollerSkatesItem(ModEntities.CLASSIC_ROLLER_SKATES));
    public static final PortDeferredItem<RollerSkatesItem> PARTY_ROLLER_SKATES = registerItem("party_roller_skates", "派对轮滑鞋", () -> new RollerSkatesItem(ModEntities.PARTY_ROLLER_SKATES));

    private static <T extends Item> PortDeferredItem<T> registerItem(String registryId, String chineseName, Supplier<T> factory) {
        PortDeferredItem<T> entry = ITEMS.register(registryId, factory::get);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }
}
