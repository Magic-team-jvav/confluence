package org.confluence.mod.api.event.bestiary;

import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.VariantHolder;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.Map;
import java.util.function.Function;

/**
 * 为需要区分变种的实体注册图鉴键。相同实体类型只接受第一次注册。
 */
public class RegisterBestiaryKeyEvent extends Event implements IModBusEvent {
    private static final Map<EntityType<?>, Factory<?>> factories = new Reference2ObjectOpenHashMap<>();

    /** 为实体类型指定图鉴键生成方式。同一类型保留首次注册的实现。 */
    public <T extends LivingEntity> void register(EntityType<T> type, Factory<T> factory) {
        if (!factories.containsKey(type)) {
            factories.put(type, factory);
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static String getKey(LivingEntity living) {
        EntityType type = living.getType();
        Factory factory = factories.get(type);
        if (factory == null) {
            if (living instanceof VariantHolder<?> holder && holder.getVariant() instanceof StringRepresentable variant) {
                return type.getDescriptionId() + '.' + variant.getSerializedName();
            }
            return type.getDescriptionId();
        }
        return factory.get(type, living);
    }

    /** 将变种名称追加到实体翻译键后，用点号分隔。 */
    public static <V, T extends LivingEntity & VariantHolder<V>> Factory<T> vanillaVariant(Function<V, String> toString) {
        return (type, living) -> type.getDescriptionId() + '.' + toString.apply(living.getVariant());
    }

    /** 为指定实体生成图鉴键，返回值应在相同变种的不同实例间保持一致。 */
    @FunctionalInterface
    public interface Factory<T extends Entity> {
        String get(EntityType<T> type, T living);
    }
}
