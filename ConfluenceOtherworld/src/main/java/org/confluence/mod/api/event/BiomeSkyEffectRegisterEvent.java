package org.confluence.mod.api.event;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;
import org.confluence.mod.client.effect.biome.BiomeSkyEffect;

import java.util.Map;

/**
 * 在模组事件总线上按标识符注册群系天空效果。
 */
public class BiomeSkyEffectRegisterEvent extends Event implements IModBusEvent {
    private final Map<ResourceLocation, BiomeSkyEffect> effects;

    public BiomeSkyEffectRegisterEvent(Map<ResourceLocation, BiomeSkyEffect> effects) {
        this.effects = effects;
    }

    /** 注册群系天空效果。重复使用同一标识会抛出 {@link IllegalArgumentException}。 */
    public void register(ResourceLocation id, BiomeSkyEffect effect) {
        if (effects.containsKey(id)) {
            throw new IllegalArgumentException("Duplicated biome sky effect key: " + id);
        }
        effects.put(id, effect);
    }
}
