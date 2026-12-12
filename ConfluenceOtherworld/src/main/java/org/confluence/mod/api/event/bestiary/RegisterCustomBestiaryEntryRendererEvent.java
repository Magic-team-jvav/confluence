package org.confluence.mod.api.event.bestiary;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.ModLoader;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.confluence.mod.client.renderer.entity.bestiary.GeoWormBestiaryEntryRenderer;
import org.confluence.mod.common.entity.monster.SimpleWormMonster;

import java.util.Map;

/**
 * 客户端创建图鉴渲染器时通过模组事件总线注册自定义渲染器。
 */
public class RegisterCustomBestiaryEntryRendererEvent extends Event implements IModBusEvent {
    private static final Map<String, EntityRenderer<LivingEntity>> RENDERERS = new Object2ObjectOpenHashMap<>();
    private final EntityRendererProvider.Context context;

    private RegisterCustomBestiaryEntryRendererEvent(EntityRendererProvider.Context context) {
        this.context = context;
    }

    public EntityRendererProvider.Context getContext() {
        return context;
    }

    /** 按图鉴键注册渲染器。同一键使用最后注册的渲染器。 */
    public <T extends LivingEntity, R extends EntityRenderer<T>> void register(String key, R renderer) {
        RENDERERS.put(key, (EntityRenderer<LivingEntity>) renderer);
    }

    /** 使用实体翻译键注册蠕虫图鉴渲染器。 */
    public void registerBaseWorm(DeferredHolder<EntityType<?>, EntityType<SimpleWormMonster>> holder) {
        register(holder.get().getDescriptionId(), new GeoWormBestiaryEntryRenderer(context, holder.getId()));
    }

    /** 沿用 {@link #registerBaseWorm} 的渲染方式。 */
    public void registeSurefaceWorm(DeferredHolder<EntityType<?>, EntityType<SimpleWormMonster>> holder) {
        registerBaseWorm(holder);
    }

    /** 沿用 {@link #registerBaseWorm} 的渲染方式。 */
    public void registerBoneSerpent(DeferredHolder<EntityType<?>, EntityType<SimpleWormMonster>> holder) {
        registerBaseWorm(holder);
    }

    /** 重新创建图鉴渲染器时清除上一轮注册结果并通知监听器。 */
    public static void postEvent(EntityRendererProvider.Context context) {
        RENDERERS.clear();
        ModLoader.postEvent(new RegisterCustomBestiaryEntryRendererEvent(context));
    }

    public static EntityRenderer<LivingEntity> getRenderer(String key) {
        EntityRenderer<LivingEntity> renderer = RENDERERS.get(key);
        if (renderer == null) throw new NullPointerException("No renderer registered for key: " + key);
        return renderer;
    }

    public static boolean hasRenderer(String key) {
        return RENDERERS.containsKey(key);
    }
}
