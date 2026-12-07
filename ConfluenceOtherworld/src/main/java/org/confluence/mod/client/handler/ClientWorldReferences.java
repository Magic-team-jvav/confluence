package org.confluence.mod.client.handler;

import org.confluence.mod.client.effect.ArcSurgeVfx;
import org.confluence.mod.client.effect.CameraShake;
import org.confluence.mod.client.effect.EmpPulseRenderer;
import org.confluence.mod.client.effect.ThunderstrikeVfx;
import org.confluence.mod.client.effect.biome.DukeFishronSkyRenderer;
import org.confluence.mod.client.event.ModClientSetups;
import org.confluence.mod.client.gui.hud.CrosshairHud;
import org.confluence.mod.client.gui.hud.HitMarkerHud;
import org.confluence.mod.client.handler.bestiary.ClientBestiary;
import org.confluence.mod.client.handler.soulcerer.ClientSoulHandler;
import org.confluence.mod.client.renderer.TemplePortalTransition;
import org.confluence.mod.client.renderer.fluid.VoidFluidShaderRenderer;
import org.confluence.mod.client.summoner.AfterimageManager;
import org.confluence.mod.client.summoner.WholeModelTransparency;
import org.confluence.mod.client.summoner.model.virtual.VirtualEntityRenderer;
import org.confluence.mod.integration.opallight.OpalLightIntegration;

/** 释放会跨维度持有旧 ClientLevel / LocalPlayer 的客户端缓存。 */
public final class ClientWorldReferences {
    private ClientWorldReferences() {}

    public static void clear() {
        VoidFluidShaderRenderer.clear();
        DeathEffectHandler.reset();
        DestroyerShellEffectHandler.reset();
        CameraShake.clear();
        DukeFishronSkyRenderer.clear();
        EmpPulseRenderer.clear();
        ArcSurgeVfx.clear();
        ThunderstrikeVfx.clear();
        HitMarkerHud.clear();
        CrosshairHud.clear();
        ClientBestiary.getInstance().clearLevel();
        ParticleHandler.clear();
        ScryingOrbHandler.clear();
        VirtualEntityRenderer.clear();
        AfterimageManager.close();
        WholeModelTransparency.close();
        ModClientSetups.clearEntityDisplay();
        ClientSoulHandler.clearHudPlayers();
        OpalLightIntegration.clearWorld();
        TemplePortalTransition.reset();
    }
}
