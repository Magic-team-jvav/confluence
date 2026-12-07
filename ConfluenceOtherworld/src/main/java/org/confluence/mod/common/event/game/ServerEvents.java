package org.confluence.mod.common.event.game;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.block.functional.network.NetworkService;
import org.confluence.mod.common.block.functional.network.PathService;
import org.confluence.mod.common.data.saved.GlobalCloakData;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.gameevent.GameEventSystem;
import org.confluence.mod.common.item.whip.FirecrackerItem;
import org.confluence.mod.common.wind.WindField;
import org.confluence.mod.common.worldgen.TheEndBiomeHolder;
import org.confluence.mod.common.worldgen.biome.injector.ConfluenceBiomeInjector;
import org.confluence.mod.util.OverworldUtils;

@EventBusSubscriber(modid = Confluence.MODID)
public final class ServerEvents {
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void serverAboutToStart$Lowest(ServerAboutToStartEvent event) {
        NetworkService.INSTANCE.onServerStart();
        MinecraftServer server = event.getServer();
        if (Confluence.THE_END_BIOMES) {
            TheEndBiomeHolder.open(server);
        }
        OverworldUtils.open(server);
        ConfluenceBiomeInjector.install(server);
    }

    @SubscribeEvent
    public static void serverStarted(ServerStartedEvent event) {
        GlobalCloakData.INSTANCE.fix(OverworldUtils.getLevel(event.getServer()));
        KillBoard.INSTANCE.updateProgressFromKills();
        GameEventSystem.INSTANCE.open(event.getServer());
        ServerLevel xen = OverworldUtils.getLevel(event.getServer(), OverworldUtils.xen());
        if (xen != null) {
            // Clear weather inherited during construction; skylight-free dimensions do not advance it.
            xen.setRainLevel(0.0F);
            xen.setThunderLevel(0.0F);
        }
    }

    @SubscribeEvent
    public static void serverStopping(ServerStoppingEvent event) {
        GameEventSystem.INSTANCE.close(event.getServer());
        if (Confluence.THE_END_BIOMES) {
            TheEndBiomeHolder.close();
        }
        ConfluenceBiomeInjector.uninstall();
        OverworldUtils.close();
        WindField.reset();
    }

    @SubscribeEvent
    public static void serverStopped(ServerStoppedEvent event) {
        PathService.INSTANCE.onServerStop();
        NetworkService.INSTANCE.onServerStop();
        FirecrackerItem.clearBlasts();
    }
}
