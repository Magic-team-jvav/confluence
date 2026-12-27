package org.confluence.mod.common.init;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.item.whip.FirecrackerItem;
import org.confluence.mod.common.summoner.summonMark.SummonMarkType;

public class ModSummonMarkTypes {
    public static final ResourceKey<Registry<SummonMarkType>> SUMMON_MARK_TYPE_KEY = ResourceKey.createRegistryKey(Confluence.asResource("summon_mark"));
    public static final DeferredRegister<SummonMarkType> TYPES = DeferredRegister.create(SUMMON_MARK_TYPE_KEY, Confluence.MODID);

    public static final DeferredHolder<SummonMarkType, SummonMarkType> LEATHER_WHIP = TYPES.register("leather_whip", location -> new SummonMarkType(location, 1.0F, 0, 0, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> SLUB_WHIP = TYPES.register("slub_whip", location -> new SummonMarkType(location, 1.0F, 0, 0, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> RUBY_WHIP = TYPES.register("ruby_whip", location -> new SummonMarkType(location, 1.0F, 0, 0, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> AMBER_WHIP = TYPES.register("amber_whip", location -> new SummonMarkType(location, 1.0F, 0, 0, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> TOPAZ_WHIP = TYPES.register("topaz_whip", location -> new SummonMarkType(location, 1.0F, 0, 0, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> JADE_WHIP = TYPES.register("jade_whip", location -> new SummonMarkType(location, 1.0F, 0, 0, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> DIAMOND_WHIP = TYPES.register("diamond_whip", location -> new SummonMarkType(location, 1.0F, 0, 0, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> SAPPHIRE_WHIP = TYPES.register("sapphire_whip", location -> new SummonMarkType(location, 1.0F, 0, 0, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> AMETHYST_WHIP = TYPES.register("amethyst_whip", location -> new SummonMarkType(location, 1.0F, 0, 0, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> SWAMP_WHIP = TYPES.register("swamp_whip", location -> new SummonMarkType(location, 2.0F, 0, 0, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> SNAPTHORN = TYPES.register("snapthorn", location -> new SummonMarkType(location, 3.0F, 0, 0, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> SPINAL_TAP = TYPES.register("spinal_tap", location -> new SummonMarkType(location, 4.0F, 0, 0, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> WIND_WHIP = TYPES.register("wind_whip", location -> new SummonMarkType(location, 2.0F, 0, 0, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> STAR_FEAR = TYPES.register("star_fear", location -> new SummonMarkType(location, 3.0F, 0, 0, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> COB_WHIP = TYPES.register("cob_whip", location -> new SummonMarkType(location, 0.0F, 0, 0, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> COOL_WHIP = TYPES.register("cool_whip", location -> new SummonMarkType(location, 3.0F, 0, 0, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> DURENDAL = TYPES.register("durendal", location -> new SummonMarkType(location, 6.0F, 0, 0, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> DARK_HARVEST = TYPES.register("dark_harvest", location -> new SummonMarkType(location, 12.0F, 0, 0, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> MORNING_STAR = TYPES.register("morning_star", location -> new SummonMarkType(location, 5.0F, 0, 0.10F, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> KALEIDOSCOPE = TYPES.register("kaleidoscope", location -> new SummonMarkType(location, 17.0F, 0, 0.10F, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> SOULSCOURGE = TYPES.register("soulscourge", location -> new SummonMarkType(location, 2.0F, 0, 0, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> VASCULASH = TYPES.register("vasculash", location -> new SummonMarkType(location, 2.0F, 0, 0, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> STARCRASH = TYPES.register("starcrash", location -> new SummonMarkType(location, 0.0F, 0, 0, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> VULGAR_DISPLAY_OF_FLOWER = TYPES.register("vulgar_display_of_flower", location -> new SummonMarkType(location, 6.0F, 0, 0, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> ELECTRIC_EEL = TYPES.register("electric_eel", location -> new SummonMarkType(location, 9.0F, 0, 0.05F, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> CONSTELLATION = TYPES.register("constellation", location -> new SummonMarkType(location, 12.0F, 0, 0.15F, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> POSSESSION = TYPES.register("possession", location -> new SummonMarkType(location, 22.0F, 0, 0.10F, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> SLIME_WHIP = TYPES.register("slime_whip", location -> new SummonMarkType(location, 0.0F, 0, 0, null, null, null, null));
    public static final DeferredHolder<SummonMarkType, SummonMarkType> FIRECRACKER = TYPES.register("firecracker", location -> new SummonMarkType(location,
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

    public static void register(IEventBus eventBus) {
        TYPES.makeRegistry(builder -> builder.sync(true));
        TYPES.register(eventBus);
    }
}
