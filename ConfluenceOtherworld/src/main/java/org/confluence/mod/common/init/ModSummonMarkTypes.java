package org.confluence.mod.common.init;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraftforge.eventbus.api.IEventBus;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.item.whip.FirecrackerItem;
import org.confluence.mod.common.summoner.summonMark.SummonMarkType;
import org.mesdag.portlib.registries.PortCustomRegistration;
import org.mesdag.portlib.registries.PortRegisterHandler;
import org.mesdag.portlib.registries.PortRegistration;
import org.mesdag.portlib.registries.PortRegistryEntry;

/// 鞭类武器的召唤印记类型。注册表本体由 {@link #REGISTRY} 建立，条目由 {@link #TYPES} 注册。
public final class ModSummonMarkTypes {
    public static final ResourceKey<Registry<SummonMarkType>> SUMMON_MARK_TYPE_KEY = ResourceKey.createRegistryKey(Confluence.asResource("summon_mark"));

    public static final PortCustomRegistration<SummonMarkType> REGISTRY = PortRegisterHandler.custom(Confluence.MODID, SUMMON_MARK_TYPE_KEY, maker -> maker.sync(true));

    public static final PortRegistration<SummonMarkType> TYPES = PortRegisterHandler.create(Confluence.MODID, SUMMON_MARK_TYPE_KEY);

    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> LEATHER_WHIP = TYPES.register("leather_whip", location -> new SummonMarkType(location, 1.0F, 0, 0, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> SLUB_WHIP = TYPES.register("slub_whip", location -> new SummonMarkType(location, 1.0F, 0, 0, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> RUBY_WHIP = TYPES.register("ruby_whip", location -> new SummonMarkType(location, 1.0F, 0, 0, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> AMBER_WHIP = TYPES.register("amber_whip", location -> new SummonMarkType(location, 1.0F, 0, 0, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> TOPAZ_WHIP = TYPES.register("topaz_whip", location -> new SummonMarkType(location, 1.0F, 0, 0, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> JADE_WHIP = TYPES.register("jade_whip", location -> new SummonMarkType(location, 1.0F, 0, 0, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> DIAMOND_WHIP = TYPES.register("diamond_whip", location -> new SummonMarkType(location, 1.0F, 0, 0, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> SAPPHIRE_WHIP = TYPES.register("sapphire_whip", location -> new SummonMarkType(location, 1.0F, 0, 0, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> AMETHYST_WHIP = TYPES.register("amethyst_whip", location -> new SummonMarkType(location, 1.0F, 0, 0, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> SWAMP_WHIP = TYPES.register("swamp_whip", location -> new SummonMarkType(location, 2.0F, 0, 0, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> SNAPTHORN = TYPES.register("snapthorn", location -> new SummonMarkType(location, 3.0F, 0, 0, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> SPINAL_TAP = TYPES.register("spinal_tap", location -> new SummonMarkType(location, 4.0F, 0, 0, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> WIND_WHIP = TYPES.register("wind_whip", location -> new SummonMarkType(location, 2.0F, 0, 0, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> STAR_FEAR = TYPES.register("star_fear", location -> new SummonMarkType(location, 3.0F, 0, 0, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> COB_WHIP = TYPES.register("cob_whip", location -> new SummonMarkType(location, 0.0F, 0, 0, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> COOL_WHIP = TYPES.register("cool_whip", location -> new SummonMarkType(location, 3.0F, 0, 0, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> DURENDAL = TYPES.register("durendal", location -> new SummonMarkType(location, 6.0F, 0, 0, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> DARK_HARVEST = TYPES.register("dark_harvest", location -> new SummonMarkType(location, 12.0F, 0, 0, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> MORNING_STAR = TYPES.register("morning_star", location -> new SummonMarkType(location, 5.0F, 0, 0.10F, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> KALEIDOSCOPE = TYPES.register("kaleidoscope", location -> new SummonMarkType(location, 17.0F, 0, 0.10F, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> SOULSCOURGE = TYPES.register("soulscourge", location -> new SummonMarkType(location, 2.0F, 0, 0, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> VASCULASH = TYPES.register("vasculash", location -> new SummonMarkType(location, 2.0F, 0, 0, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> STARCRASH = TYPES.register("starcrash", location -> new SummonMarkType(location, 0.0F, 0, 0, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> VULGAR_DISPLAY_OF_FLOWER = TYPES.register("vulgar_display_of_flower", location -> new SummonMarkType(location, 6.0F, 0, 0, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> ELECTRIC_EEL = TYPES.register("electric_eel", location -> new SummonMarkType(location, 9.0F, 0, 0.05F, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> CONSTELLATION = TYPES.register("constellation", location -> new SummonMarkType(location, 12.0F, 0, 0.15F, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> POSSESSION = TYPES.register("possession", location -> new SummonMarkType(location, 22.0F, 0, 0.10F, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> SLIME_WHIP = TYPES.register("slime_whip", location -> new SummonMarkType(location, 0.0F, 0, 0, null, null, null, null));
    public static final PortRegistryEntry<SummonMarkType, SummonMarkType> FIRECRACKER = TYPES.register("firecracker", location -> new SummonMarkType(location,
            0,
            0,
            0,
            null,
            (tracker, markInstance, target, source, damage) -> {
                if (!markInstance.isUsed() && damage > 0.0F) {
                    markInstance.setUsed(true);
                    FirecrackerItem.explode(source.getAttachmentEntity().getOwner(), target, target, damage, source.getArmorPenetration());
                    return damage * 2.75F;
                }
                return damage;
            },
            null,
            null));

    /// 注册表本体在类初始化时建立，条目由 {@code PortRegisterHandler} 在注册事件中写入。
    public static void register(IEventBus eventBus) {
    }

    private ModSummonMarkTypes() {}
}
