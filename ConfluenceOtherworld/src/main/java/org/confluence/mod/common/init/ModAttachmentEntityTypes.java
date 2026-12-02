package org.confluence.mod.common.init;

import PortLib.extensions.net.minecraftforge.registries.DeferredRegister.PortDeferredRegisterExtension;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.summoner.attachmentEntity.AttachmentEntity;
import org.confluence.mod.common.summoner.attachmentEntity.AttachmentEntityType;
import org.confluence.mod.common.summoner.minion.*;
import org.confluence.mod.common.summoner.projectile.*;
import org.mesdag.portlib.registries.PortCustomRegistration;
import org.mesdag.portlib.registries.PortRegisterHandler;

import java.util.function.Supplier;

/// 召唤物附件实体类型。注册表本体由 {@link #REGISTRY} 建立，条目由 {@link #TYPES} 在模组事件总线上注册。
public final class ModAttachmentEntityTypes {

    public static final ResourceKey<Registry<AttachmentEntityType<? extends AttachmentEntity>>> ATTACHMENT_ENTITY_TYPE_KEY = ResourceKey.createRegistryKey(Confluence.asResource("summoner_attachment_entity_types"));

    public static final PortCustomRegistration<AttachmentEntityType<? extends AttachmentEntity>> REGISTRY = PortRegisterHandler.custom(Confluence.MODID, ATTACHMENT_ENTITY_TYPE_KEY, maker -> maker.sync(true));

    public static final DeferredRegister<AttachmentEntityType<? extends AttachmentEntity>> TYPES = DeferredRegister.create(ATTACHMENT_ENTITY_TYPE_KEY, Confluence.MODID);

    public static final RegistryObject<AttachmentEntityType<HornetMinion>> HORNET = register("hornet", HornetMinion::new);

    public static final RegistryObject<AttachmentEntityType<HornetStinger>> HORNET_STINGER = register("hornet_stinger", HornetStinger::new);

    public static final RegistryObject<AttachmentEntityType<FinchMinion>> FINCH = register("finch", FinchMinion::new);

    public static final RegistryObject<AttachmentEntityType<IronGolemMinion>> IRON_GOLEM = register("iron_golem", IronGolemMinion::new);

    public static final RegistryObject<AttachmentEntityType<SculkWispMinion>> SCULK_WISP = register("sculk_wisp", SculkWispMinion::new);

    public static final RegistryObject<AttachmentEntityType<ImpMinion>> IMP = register("imp", ImpMinion::new);

    public static final RegistryObject<AttachmentEntityType<VexTotemMinion>> VEX_TOTEM = register("vex_totem", VexTotemMinion::new);

    public static final RegistryObject<AttachmentEntityType<ImpFireball>> IMP_FIREBALL = register("imp_fireball", ImpFireball::new);

    public static final RegistryObject<AttachmentEntityType<DeadlySphereMinion>> DEADLY_SPHERE = register("deadly_sphere", DeadlySphereMinion::new);

    public static final RegistryObject<AttachmentEntityType<SanguineBatMinion>> SANGUINE_BAT = register("sanguine_bat", SanguineBatMinion::new);

    public static final RegistryObject<AttachmentEntityType<EnchantedThrowingKnives>> ENCHANTED_THROWING_KNIVES = register("enchanted_throwing_knives", EnchantedThrowingKnives::new);
    public static final RegistryObject<AttachmentEntityType<TerraprismaMinion>> TERRAPRISMA = register("terraprisma", TerraprismaMinion::new);

    public static final RegistryObject<AttachmentEntityType<SlimeMinion>> SLIME = register("slime", SlimeMinion::new);

    public static final RegistryObject<AttachmentEntityType<SnowFlinxMinion>> SNOW_FLINX = register("snow_flinx", SnowFlinxMinion::new);

    public static final RegistryObject<AttachmentEntityType<VampireFrogMinion>> VAMPIRE_FROG = register("vampire_frog", VampireFrogMinion::new);

    public static final RegistryObject<AttachmentEntityType<DesertTigerMinion>> DESERT_TIGER = register("desert_tiger", DesertTigerMinion::new);

    public static final RegistryObject<AttachmentEntityType<SpiderMinion>> SPIDER = register("spider", SpiderMinion::new);

    public static final RegistryObject<AttachmentEntityType<RuinRelicMinion>> RUIN_RELIC = register("ruin_relic", RuinRelicMinion::new);

    public static final RegistryObject<AttachmentEntityType<EyeLaserTurretMinion>> EYE_LASER_TURRET = register("eye_laser_turret", EyeLaserTurretMinion::new);

    public static final RegistryObject<AttachmentEntityType<ForbiddenOrb>> FORBIDDEN_ORB = register("forbidden_orb", ForbiddenOrb::new);

    public static final RegistryObject<AttachmentEntityType<EyeFireball>> EYE_FIREBALL = register("eye_fireball", EyeFireball::new);

    /// 天顶剑飞剑。
    public static final RegistryObject<AttachmentEntityType<Zenith>> ZENITH = register("zenith", Zenith::new);

    public static final RegistryObject<AttachmentEntityType<MiniDestroyerMinion>> MINI_DESTROYER = register("mini_destroyer", MiniDestroyerMinion::new);

    public static final RegistryObject<AttachmentEntityType<MiniProbeMinion>> MINI_PROBE = register("mini_probe", MiniProbeMinion::new);

    public static final RegistryObject<AttachmentEntityType<DestructionOmen>> DESTRUCTION_OMEN = register("destruction_omen", DestructionOmen::new);

    public static final RegistryObject<AttachmentEntityType<ProbeLaser>> PROBE_LASER = register("probe_laser", ProbeLaser::new);

    public static final RegistryObject<AttachmentEntityType<Twins>> TWINS = register("twins", Twins::new);
    public static final RegistryObject<AttachmentEntityType<Laser>> LASER = register("laser", Laser::new);
    public static final RegistryObject<AttachmentEntityType<DemonFlame>> DEMON_FLAME = register("demon_flame", DemonFlame::new);

    private static <T extends AttachmentEntity> RegistryObject<AttachmentEntityType<T>> register(String name, Supplier<T> supplier) {
        return PortDeferredRegisterExtension.register(TYPES, name, id -> new AttachmentEntityType<T>(id, supplier));
    }

    public static void register(IEventBus eventBus) {
        TYPES.register(eventBus);
    }

    private ModAttachmentEntityTypes() {}
}
