package org.confluence.mod.api.event;

import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.confluence.mod.Confluence;
import org.jetbrains.annotations.ApiStatus;

import java.lang.invoke.*;
import java.lang.reflect.Constructor;
import java.util.function.Function;

@Deprecated(since = "1.2.15")
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public final class DeprecatedEventDispatch {
    private static final String BASE_PACKAGE = "org.confluence.mod.api.event";
    private static final String[] CLASSES = {
            "org.confluence.mod.api.event.AdditionalSoulEvent",
            "org.confluence.mod.api.event.AfterFlushArmorSetBonusEvent",
            "org.confluence.mod.api.event.BiomeSkyEffectRegisterEvent",
            "org.confluence.mod.api.event.BulletEvent$DamageEntityEvent",
            "org.confluence.mod.api.event.BulletEvent$HitEvent$Block",
            "org.confluence.mod.api.event.BulletEvent$HitEvent$Entity",
            "org.confluence.mod.api.event.BulletEvent$ImpactEffectEvent",
            "org.confluence.mod.api.event.BulletEvent$KnockbackEvent",
            "org.confluence.mod.api.event.BulletEvent$PenetrateEvent",
            "org.confluence.mod.api.event.BulletEvent$Tick$Post",
            "org.confluence.mod.api.event.BulletEvent$Tick$Pre",
            "org.confluence.mod.api.event.CustomMimicSummonKeyEvent",
            "org.confluence.mod.api.event.CustomWorldIconRegisterEvent",
            "org.confluence.mod.api.event.EnterHardmodeEvent",
            "org.confluence.mod.api.event.GetArmorSetBonusDataEvent",
            "org.confluence.mod.api.event.GetCustomDiggingPowerEvent",
            "org.confluence.mod.api.event.GunEvent$AmmoData",
            "org.confluence.mod.api.event.GunEvent$AmmoSelection",
            "org.confluence.mod.api.event.GunEvent$Fire",
            "org.confluence.mod.api.event.GunEvent$InventoryExtra",
            "org.confluence.mod.api.event.GunEvent$ProjectileCreation",
            "org.confluence.mod.api.event.GunEvent$ResolveAmmo",
            "org.confluence.mod.api.event.GunEvent$ShotConfirmed",
            "org.confluence.mod.api.event.GunEvent$ShotFired",
            "org.confluence.mod.api.event.GunEvent$ShrinkBullet",
            "org.confluence.mod.api.event.GunEvent$Use",
            "org.confluence.mod.api.event.MinecartAbilityEvent$DismountOnMinecart",
            "org.confluence.mod.api.event.MinecartAbilityEvent$RightClickRailBlock",
            "org.confluence.mod.api.event.PlayerAboutToEmptyTargetSweepEvent",
            "org.confluence.mod.api.event.RegisterArmorSetBonusEvent",
            "org.confluence.mod.api.event.RegisterCloakDataEvent",
            "org.confluence.mod.api.event.RegisterCustomDeathEffectEvent",
            "org.confluence.mod.api.event.RegisterEvilMaterialReplacesEvent",
            "org.confluence.mod.api.event.ShimmerEntityTransmutationEvent$Post",
            "org.confluence.mod.api.event.ShimmerEntityTransmutationEvent$Pre",
            "org.confluence.mod.api.event.ShimmerItemTransmutationEvent$Post",
            "org.confluence.mod.api.event.ShimmerItemTransmutationEvent$Pre",
            "org.confluence.mod.api.event.SoulCollectionEvent",
            "org.confluence.mod.api.event.SoulConsumeEvent",
            "org.confluence.mod.api.event.SoulOverdraftEvent",
            "org.confluence.mod.api.event.SoulRecoveryEvent",
            "org.confluence.mod.api.event.SoulSkillDamageEvent"
    };

    private static IEventBus modBus;

    private DeprecatedEventDispatch() {}

    public static void register(String packageName) {
        Class<?> caller = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE).getCallerClass();
        if (caller == null || !Event.class.isAssignableFrom(caller)) {
            throw new IllegalStateException("register() must be called from a static block of a deprecated event class");
        }
        if (!BASE_PACKAGE.equals(caller.getPackageName())) {
            throw new IllegalStateException("Deprecated event class must be declared in " + BASE_PACKAGE + ": " + caller.getName());
        }
        Class<? extends Event> eventType = eventType(caller, packageName);
        Function<Event, Event> wrapper = wrapperFactory(caller, eventType);
        IEventBus bus = bus(eventType);
        bus.addListener(EventPriority.LOWEST, true, eventType, event -> {
            Event wrapped = wrapper.apply(event);
            boolean canceled = event instanceof ICancellableEvent cancellable && cancellable.isCanceled();
            if (canceled && wrapped instanceof ICancellableEvent deprecated) {
                deprecated.setCanceled(true);
            }
            bus.post(wrapped);
            if (!canceled && event instanceof ICancellableEvent cancellable && wrapped instanceof ICancellableEvent deprecated && deprecated.isCanceled()) {
                cancellable.setCanceled(true);
            }
        });
    }

    public static void init(IEventBus modBus) {
        DeprecatedEventDispatch.modBus = modBus;
        for (String name : CLASSES) {
            try {
                Class.forName(name, true, DeprecatedEventDispatch.class.getClassLoader());
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException("Missing deprecated event class: " + name, e);
            }
        }
    }

    private static Class<? extends Event> eventType(Class<?> caller, String packageName) {
        String expectedPackage = BASE_PACKAGE + '.' + packageName;
        for (Constructor<?> constructor : caller.getDeclaredConstructors()) {
            Class<?>[] parameters = constructor.getParameterTypes();
            if (parameters.length == 1 && Event.class.isAssignableFrom(parameters[0]) && expectedPackage.equals(parameters[0].getPackageName())) {
                return parameters[0].asSubclass(Event.class);
            }
        }
        throw new IllegalStateException("No single-argument event constructor pointing to " + expectedPackage + " found in " + caller.getName());
    }

    @SuppressWarnings("unchecked")
    private static Function<Event, Event> wrapperFactory(Class<?> caller, Class<? extends Event> eventType) {
        try {
            Constructor<?> constructor = caller.getDeclaredConstructor(eventType);
            constructor.setAccessible(true);
            MethodHandles.Lookup lookup = MethodHandles.lookup();
            MethodHandle handle = lookup.unreflectConstructor(constructor);
            CallSite site = LambdaMetafactory.metafactory(
                    lookup, "apply",
                    MethodType.methodType(Function.class),
                    MethodType.methodType(Object.class, Object.class),
                    handle, handle.type()
            );
            return (Function<Event, Event>) site.getTarget().invoke();
        } catch (Throwable e) {
            throw new IllegalStateException("Failed to create wrapper factory for " + caller.getName(), e);
        }
    }

    private static IEventBus bus(Class<?> type) {
        if (IModBusEvent.class.isAssignableFrom(type)) {
            if (modBus != null) {
                return modBus;
            }
            return ModList.get().getModContainerById(Confluence.MODID)
                    .map(ModContainer::getEventBus)
                    .orElseThrow(() -> new IllegalStateException("Mod event bus is not available yet"));
        }
        return NeoForge.EVENT_BUS;
    }
}
