package org.confluence.mod.api.event;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.ApiStatus;
import org.mesdag.portlib.event.IPortModBusEvent;
import org.mesdag.portlib.event.PortEvent;
import org.mesdag.portlib.event.PortEventHooks;

import java.util.function.BiConsumer;
import java.util.function.ToIntFunction;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class RegisterCustomDeathEffectEvent extends PortEvent<org.confluence.mod.api.event.client.RegisterCustomDeathEffectEvent> implements IPortModBusEvent {
    public RegisterCustomDeathEffectEvent(org.confluence.mod.api.event.client.RegisterCustomDeathEffectEvent e) {
        super(e);
    }

    public void addBloodColor(EntityType<?> type, int color) {
        e.addBloodColor(type, color);
    }

    public <T extends LivingEntity> void addBloodColor(EntityType<T> type, ToIntFunction<T> color) {
        e.addBloodColor(type, color);
    }

    public void addCustomEffect(EntityType<?> type, BiConsumer<LivingEntity, ClientLevel> onDeath) {
        e.addCustomEffect(type, onDeath);
    }

    static {
        PortEventHooks.register();
    }
}
