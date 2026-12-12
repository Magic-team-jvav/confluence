package org.confluence.mod.api.event;

import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.function.BiConsumer;
import java.util.function.ToIntFunction;

/**
 * 在客户端注册生物死亡特效和血液颜色。颜色使用 RGB 格式。
 */
public class RegisterCustomDeathEffectEvent extends Event implements IModBusEvent {
    private final Reference2IntMap<EntityType<?>> bloodColor;
    private final Reference2ObjectMap<EntityType<?>, BiConsumer<LivingEntity, ClientLevel>> effects;
    private final Reference2ObjectMap<EntityType<?>, ToIntFunction<?>> bloodColorFunc;

    public RegisterCustomDeathEffectEvent(Reference2IntMap<EntityType<?>> bloodColor, Reference2ObjectMap<EntityType<?>, BiConsumer<LivingEntity, ClientLevel>> effects, Reference2ObjectMap<EntityType<?>, ToIntFunction<?>> bloodColorFunc) {
        this.bloodColor = bloodColor;
        this.effects = effects;
        this.bloodColorFunc = bloodColorFunc;
    }

    /** 指定该类实体死亡时的血液颜色，按 RGB 编码。 */
    public void addBloodColor(EntityType<?> type, int color) {
        bloodColor.put(type, color);
    }

    /** 指定该类实体死亡时的血液颜色，按 RGB 编码。 */
    public <T extends LivingEntity> void addBloodColor(EntityType<T> type, ToIntFunction<T> color) {
        bloodColorFunc.put(type, color);
    }

    /** 指定实体死亡时在客户端执行的特效回调。 */
    public void addCustomEffect(EntityType<?> type, BiConsumer<LivingEntity, ClientLevel> onDeath) {
        effects.put(type, onDeath);
    }
}
