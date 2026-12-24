package org.confluence.mod.common.init;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.particle.GenericParticleOptions;
import org.confluence.mod.common.particle.WholeItemParticleOptions;
import org.confluence.mod.common.particle.ZenithParticleOptions;
import org.mesdag.portlib.registries.PortParticleTypeRegistration;
import org.mesdag.portlib.registries.PortRegisterHandler;
import org.mesdag.portlib.registries.PortRegistryEntry;

public final class ModParticleTypes {
    public static final PortParticleTypeRegistration PARTICLES = PortRegisterHandler.particleType(Confluence.MODID);

    public static final PortRegistryEntry<ParticleType<?>, ParticleType<WholeItemParticleOptions>> WHOLE_ITEM = PARTICLES.register("whole_item", true, WholeItemParticleOptions.CODEC, WholeItemParticleOptions.STREAM_CODEC);
    /// 满足原版弹丸的非空尾迹契约，但客户端不会为它创建可见粒子。
    public static final PortRegistryEntry<ParticleType<?>, SimpleParticleType> NO_TRAIL = PARTICLES.register("no_trail", false);
    public static final PortRegistryEntry<ParticleType<?>, SimpleParticleType> KING_SLIME_CROWN = PARTICLES.register("king_slime_crown", true);
    public static final PortRegistryEntry<ParticleType<?>, SimpleParticleType> LUMINITE_IMPACT = PARTICLES.register("luminite_impact", false);
    public static final PortRegistryEntry<ParticleType<?>, SimpleParticleType> LEAVES = PARTICLES.register("leaves", true);
    public static final PortRegistryEntry<ParticleType<?>, SimpleParticleType> RED_SAND = PARTICLES.register("red_sand", true);
    public static final PortRegistryEntry<ParticleType<?>, SimpleParticleType> SAND = PARTICLES.register("sand", true);
    public static final PortRegistryEntry<ParticleType<?>, SimpleParticleType> SNOW = PARTICLES.register("snow", true);
    public static final PortRegistryEntry<ParticleType<?>, SimpleParticleType> YELLOW_WILLOW = PARTICLES.register("yellow_willow", true);
    public static final PortRegistryEntry<ParticleType<?>, SimpleParticleType> LIGHT_BANE = PARTICLES.register("lights_bane", true);
    public static final PortRegistryEntry<ParticleType<?>, SimpleParticleType> LIGHT_BANE_DUST = PARTICLES.register("lights_bane_dust", true);
    public static final PortRegistryEntry<ParticleType<?>, SimpleParticleType> LIGHT_BANE_FADE = PARTICLES.register("lights_bane_fade", true);
    public static final PortRegistryEntry<ParticleType<?>, SimpleParticleType> ECTO_MIST = PARTICLES.register("ecto_mist", true);
    /// 花园侏儒的破坏粒子。
    public static final PortRegistryEntry<ParticleType<?>, SimpleParticleType> GARDEN_GNOME_PARTICLE = PARTICLES.register("garden_gnome_particle", true);
    public static final PortRegistryEntry<ParticleType<?>, SimpleParticleType> SPORE_CLOUD = PARTICLES.register("spore_cloud", true);
    public static final PortRegistryEntry<ParticleType<?>, SimpleParticleType> SPIT_GLOW = PARTICLES.register("spit_glow", true);
    public static final PortRegistryEntry<ParticleType<?>, SimpleParticleType> VOID_SEA_SUSPENDED = PARTICLES.register("void_sea_suspended", true);
    public static final PortRegistryEntry<ParticleType<?>, ParticleType<GenericParticleOptions>> GENERIC = PARTICLES.register("generic", true, GenericParticleOptions.CODEC, GenericParticleOptions.STREAM_CODEC);

    /// 天顶剑粒子：水滴形头部与四棱锥拖尾。
    public static final PortRegistryEntry<ParticleType<?>, ParticleType<ZenithParticleOptions>> ZENITH = PARTICLES.register("zenith", true, ZenithParticleOptions.CODEC, ZenithParticleOptions.STREAM_CODEC);
}
