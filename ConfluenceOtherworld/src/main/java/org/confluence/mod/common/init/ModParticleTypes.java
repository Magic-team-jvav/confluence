package org.confluence.mod.common.init;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.particle.GenericParticleOptions;
import org.confluence.mod.common.particle.WholeItemParticleOptions;
import org.confluence.mod.common.particle.ZenithParticleOptions;

import java.util.function.Function;
import java.util.function.Supplier;

public final class ModParticleTypes {
    public static final DeferredRegister<ParticleType<?>> TYPES = DeferredRegister.create(BuiltInRegistries.PARTICLE_TYPE, Confluence.MODID);

    public static final DeferredHolder<ParticleType<?>, ParticleType<WholeItemParticleOptions>> WHOLE_ITEM = register("whole_item", WholeItemParticleOptions.CODEC, WholeItemParticleOptions.STREAM_CODEC);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> KING_SLIME_CROWN = register("king_slime_crown", true);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LUMINITE_IMPACT = register("luminite_impact", false);
    /// 满足原版弹丸的非空尾迹契约，但客户端不会为它创建可见粒子。
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> NO_TRAIL = register("no_trail", false);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LEAVES = register("leaves", true);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RED_SAND = register("red_sand", true);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SAND = register("sand", true);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SNOW = register("snow", true);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> YELLOW_WILLOW = register("yellow_willow", true);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LIGHT_BANE = register("lights_bane", true);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LIGHT_BANE_DUST = register("lights_bane_dust", true);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LIGHT_BANE_FADE = register("lights_bane_fade", true);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ECTO_MIST = register("ecto_mist", true);
    /// 花园侏儒的破坏粒子。
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GARDEN_GNOME_PARTICLE = register("garden_gnome_particle", true);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPORE_CLOUD = register("spore_cloud", true);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPIT_GLOW = register("spit_glow", true);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> VOID_SEA_SUSPENDED = register("void_sea_suspended", true);
    public static final Supplier<ParticleType<GenericParticleOptions>> GENERIC = register("generic", GenericParticleOptions.CODEC, GenericParticleOptions.STREAM_CODEC);
    /// 天顶剑粒子：水滴形头部与四棱锥拖尾。
    public static final Supplier<ParticleType<ZenithParticleOptions>> ZENITH = register("zenith", ZenithParticleOptions.CODEC, ZenithParticleOptions.STREAM_CODEC);

    // 原版用了Function获取codec，现在自己的用不到，要用了再改
    private static <T extends ParticleOptions> DeferredHolder<ParticleType<?>, ParticleType<T>> register(String id, MapCodec<T> mapCodec, StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec) {
        return TYPES.register(id, () -> new ParticleType<>(true) {
            @Override
            public MapCodec<T> codec() {
                return mapCodec;
            }

            @Override
            public StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec() {
                return streamCodec;
            }
        });
    }

    private static DeferredHolder<ParticleType<?>, SimpleParticleType> register(String id, boolean overrideLimiter) {
        return TYPES.register(id, () -> new SimpleParticleType(overrideLimiter));
    }

    private static <T extends ParticleOptions> DeferredHolder<ParticleType<?>, ParticleType<T>> register(String name, boolean overrideLimitter, final Function<ParticleType<T>, MapCodec<T>> codecGetter, final Function<ParticleType<T>, StreamCodec<? super RegistryFriendlyByteBuf, T>> streamCodecGetter) {
        return TYPES.register(name, () -> new ParticleType<T>(overrideLimitter) {
            @Override
            public MapCodec<T> codec() {
                return codecGetter.apply(this);
            }

            @Override
            public StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec() {
                return streamCodecGetter.apply(this);
            }
        });
    }
}
