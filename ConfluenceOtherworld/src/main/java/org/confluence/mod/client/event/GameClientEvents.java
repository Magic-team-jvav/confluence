package org.confluence.mod.client.event;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.datafixers.util.Either;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.LevelEvent;
import org.confluence.lib.api.animation.third_person.PlayerAttackingStatePacket;
import org.confluence.lib.api.event.OnGatherEffectScreenTooltipsEvent;
import org.confluence.lib.api.event.RenderSelectedItemNameEvent;
import org.confluence.lib.client.color.ExpertColorAnimation;
import org.confluence.lib.util.LibClientUtils;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.api.event.player.AfterFlushArmorSetBonusEvent;
import org.confluence.mod.api.event.ranged.BulletEvent;
import org.confluence.mod.api.item.ILeftClickStateItem;
import org.confluence.mod.client.ModClientConfigs;
import org.confluence.mod.client.ModKeyBindings;
import org.confluence.mod.client.effect.*;
import org.confluence.mod.client.effect.biome.ClientBiomeEffectSystem;
import org.confluence.mod.client.effect.biome.DukeFishronSkyRenderer;
import org.confluence.mod.client.effect.camera.EmpressOfLightCamera;
import org.confluence.mod.client.effect.camera.SceneCamera;
import org.confluence.mod.client.effect.info.InfoRenderDispatcher;
import org.confluence.mod.client.effect.textures.LocalBrushData;
import org.confluence.mod.client.effect.voidsea.VoidSeaFilterRenderer;
import org.confluence.mod.client.effect.voidsea.VoidSeaRenderer;
import org.confluence.mod.client.effect.voidsea.VoidSeaSwimEffects;
import org.confluence.mod.client.gameevent.ClientGameEventSystem;
import org.confluence.mod.client.gui.AchievementScreen;
import org.confluence.mod.client.gui.BackgroundLayer;
import org.confluence.mod.client.gui.container.ExtraInventoryScreen;
import org.confluence.mod.client.gui.container.HouseOcclusion;
import org.confluence.mod.client.gui.container.HouseSelectionScreen;
import org.confluence.mod.client.gui.hud.CrosshairHud;
import org.confluence.mod.client.gui.hud.CustomBossBarRenderer;
import org.confluence.mod.client.handler.*;
import org.confluence.mod.client.handler.bestiary.ClientBestiary;
import org.confluence.mod.client.handler.soulcerer.ClientSoulHandler;
import org.confluence.mod.client.renderer.block.MuralPlacementPreviewRenderer;
import org.confluence.mod.client.renderer.entity.*;
import org.confluence.mod.client.renderer.entity.bullet.BulletVfxManager;
import org.confluence.mod.client.renderer.item.*;
import org.confluence.mod.client.renderer.tooltip.WeaponTooltip;
import org.confluence.mod.client.summoner.AfterimageManager;
import org.confluence.mod.client.summoner.AttachmentEntityRenderDispatcher;
import org.confluence.mod.client.summoner.RenderUtil;
import org.confluence.mod.client.summoner.WholeModelTransparency;
import org.confluence.mod.client.summoner.renderer.projectile.ZenithDropletPass;
import org.confluence.mod.client.summoner.renderer.projectile.ZenithEffectPass;
import org.confluence.mod.common.attachment.PlayerSpecialData;
import org.confluence.mod.common.attachment.WhipMarkTracker;
import org.confluence.mod.common.component.ValueComponent;
import org.confluence.mod.common.component.prefix.PrefixComponent;
import org.confluence.mod.common.component.prefix.PrefixType;
import org.confluence.mod.common.data.map.DiggingPower;
import org.confluence.mod.common.data.map.ExtractinatorData;
import org.confluence.mod.common.init.ModAttachmentTypes;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.ModTags;
import org.confluence.mod.common.init.armor.ModArmorBonus;
import org.confluence.mod.common.init.block.NatureBlocks;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.item.BowItems;
import org.confluence.mod.common.init.item.SwordItems;
import org.confluence.mod.common.item.gun.BaseGun;
import org.confluence.mod.common.item.spear.AbstractSpearItem;
import org.confluence.mod.common.item.summon.SummonerWeaponItem;
import org.confluence.mod.mixed.ILocalPlayer;
import org.confluence.mod.network.c2s.ElectrifiedInputPacketC2S;
import org.confluence.mod.network.c2s.EmptyTargetSweepPacketC2S;
import org.confluence.mod.network.c2s.SpearAttackPacketC2S;
import org.confluence.mod.util.ClientUtils;
import org.confluence.mod.util.ModAttributeUtils;
import org.confluence.mod.util.PlayerUtils;
import org.confluence.mod.util.PrefixUtils;
import org.confluence.terra_curio.api.event.PlayerAboutToAutoAttackEvent;
import org.confluence.terra_curio.api.event.PlayerEmptyAutoAttackEvent;
import org.lwjgl.glfw.GLFW;
import org.mesdag.portlib.client.gui.components.PortImageButton;
import org.mesdag.portlib.event.PortEventBusSubscriber;
import org.mesdag.portlib.event.PortEventPriority;
import org.mesdag.portlib.event.PortSubscribeEvent;
import org.mesdag.portlib.event.client.PortAddAttributeTooltipsEvent;
import org.mesdag.portlib.event.client.PortInputEvent;
import org.mesdag.portlib.wrapper.PortEnvironment;
import software.bernie.geckolib.event.GeoRenderEvent;

import java.util.Iterator;
import java.util.List;
import java.util.Optional;

@PortEventBusSubscriber(value = PortEnvironment.CLIENT)
public final class GameClientEvents {
    private static Silverfish silverfishForm;

    @PortSubscribeEvent
    private static void renderZenithHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.getHand() == InteractionHand.MAIN_HAND && player != null && LeftClickItemHandler.hidesZenith(player, event.getItemStack())) {
            event.setCanceled(true);
        }
    }

    @PortSubscribeEvent
    private static void customizeGuiOverlay$BossEventProgress(CustomizeGuiOverlayEvent.BossEventProgress event) {
        CustomBossBarRenderer.render(event);
    }

    @PortSubscribeEvent
    private static void clientTick$Pre(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            VoidSeaSwimEffects.reset();
            return;
        }

        VoidSeaSwimEffects.tick(player);

        if (minecraft.gameMode != null && !minecraft.gameMode.isDestroying() && minecraft.options.keyAttack.isDown()) {
            ItemStack itemStack = player.getMainHandItem();
            if (!itemStack.isEmpty() && itemStack.getItem() instanceof AbstractSpearItem spearItem) {
                CompoundTag tag = LibUtils.getItemStackNbtIfPresent(itemStack);
                if (tag != null && player.level().getGameTime() - tag.getLong(AbstractSpearItem.LAST_ATTACK_TIME_KEY) > spearItem.getAttackDuration()) {
                    SpearAttackPacketC2S.sendToServer();
                }
            }
        }

        EctoMistHelper.tick(minecraft, player);

        ModClientSetups.GLINT_RAINBOW.setGlintColor(ExpertColorAnimation.INSTANCE.getRed(), ExpertColorAnimation.INSTANCE.getGreen(), ExpertColorAnimation.INSTANCE.getBlue());

        if (ExtraInventoryScreen.teamCooldown > 0) {
            --ExtraInventoryScreen.teamCooldown;
        }
    }

    @PortSubscribeEvent
    private static void clientTick$Post(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        EmpressOfLightCamera.tick(minecraft);
        ArcSurgeVfx.tick(minecraft);
        ThunderstrikeVfx.tick(minecraft);
        WormDigSoundHandler.tick(minecraft);
        LocalPlayer player = minecraft.player;

        boolean attackHeld = minecraft.options.keyAttack.isDown();
        if (player != null) {
            BowHandler.releaseFullyDrawnBow(minecraft, player);
            LucyTheAxeHandler.handle(player.getId());
            SwordProjectileInputHandler.handle(player, attackHeld);
            LeftClickItemHandler.tick(minecraft, player, attackHeld);
            ClientWeaponInputManager.tick(player);
            if (minecraft.level != null) HouseOcclusion.tick(minecraft.level);
            ClientBiomeEffectSystem.tick(player);
            DukeFishronSkyRenderer.tick(player);
            ScryingOrbHandler.handle(minecraft, player);
            ClientSoulHandler.handleSoulSkills(minecraft);
            if (!minecraft.isPaused()) {
                if (player.hasEffect(ModEffects.ELECTRIFIED.get())) {
                    boolean moving = minecraft.screen == null && (player.input.forwardImpulse != 0.0F
                            || player.input.leftImpulse != 0.0F || minecraft.options.keyUp.isDown()
                            || minecraft.options.keyDown.isDown() || minecraft.options.keyLeft.isDown()
                            || minecraft.options.keyRight.isDown());
                    ElectrifiedInputPacketC2S.send(moving);
                }
                if (minecraft.level != null) {
                    ZenithDropletPass.tick(minecraft.level);
                }
                MeteorLandingHandler.handle(player);
                HookThrowingHandler.handle(player);
                WindPushHandler.handle(player);
                BlizzardAmbienceHandler.tick(player);
                KeyRequestHandler.handle();
                DropletsHandler.handle(player);
                ClientGameEventSystem.handle(player);
                SpelunkerHelper.tick(player);
            }
        }
        GunHandler.handle(player, attackHeld);
        CrosshairHud.tick(player);
        DeathEffectHandler.tick(minecraft.level);
        DestroyerShellEffectHandler.tick(minecraft.level);
        BackgroundLayer.tickLayers();
        WeatherHandler.handle();
    }

    @PortSubscribeEvent(priority = PortEventPriority.LOWEST)
    private static void livingEntityUseItem$Stop$Lowest(LivingEntityUseItemEvent.Stop event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && event.getEntity() == player) {
            CrosshairHud.onBowRelease(player, event.getItem(), event.getDuration());
        }
    }

    @PortSubscribeEvent
    private static void clientPlayerNetwork$LoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        WeatherHandler.initialize(event.getPlayer());
    }

    @PortSubscribeEvent
    private static void playerTick$Post(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        AfterimageHelper.tick(event.player);
        if (event.player instanceof AbstractClientPlayer player) VortexPlayerEffect.tick(player);
    }

    @PortSubscribeEvent
    private static void level$Unload(LevelEvent.Unload event) {
        if (!event.getLevel().isClientSide()) return;
        EnvironmentDebugRenderer.clear();
        silverfishForm = null;
        ZenithDropletPass.close();
        ClientUtils.clearClientWorldReferences();
    }

    @PortSubscribeEvent
    private static void clientPlayerNetwork$LoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientUtils.clearClientWorldReferences();
        CrystalAssassinDashHandler.reset();
        LeftClickItemHandler.reset();
        ClientNPCDialogs.clear();
        ClientWeaponInputManager.reset();
        GunHandler.reset();
        WeatherHandler.reset();
        BlizzardAmbienceHandler.reset();
        MeteorLandingHandler.reset();
        LocalBrushData.reset();
        ClientPacketHandler.reset();
//        CompatibilityHandler.reset();
        DropletsHandler.reset();
        EctoMistHelper.reset();
        PrimeVortexRenderer.clearInterior();
        AfterimageHelper.reset();
        ClientBestiary.getInstance().reset();
        LucyTheAxeHandler.reset();
        ClientGameEventSystem.reset();
        ClientBossBarTracker.clear();
        SceneCamera.reset();
        HouseOcclusion.reset();
//        AchievementUtils.saveData();
    }

    @PortSubscribeEvent
    private static void input$InteractionKeyMappingTriggered(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        if (event.isUseItem() || event.isAttack() || event.isPickBlock()) {
            if (!ILocalPlayer.of(player).confluence$isCanMove() || player.hasEffect(ModEffects.CURSED.get())) {
                event.setCanceled(true);
                event.setSwingHand(false);
            }
        }

        if (event.getHand() == InteractionHand.MAIN_HAND) {
            ItemStack stack = player.getMainHandItem();
            if (event.isUseItem() && ClientWeaponInputManager.holdingUse()) {
                event.setCanceled(true);
                event.setSwingHand(false);
                return;
            }
            if (stack.is(ModTags.Items.SPEAR) || stack.is(ModTags.Items.FLAIL) || stack.is(ModTags.Items.YOYO)) {
                if (event.isAttack()) {
                    event.setCanceled(true);
                }
                event.setSwingHand(false);
            } else if (event.isAttack() && (stack.getItem() instanceof ILeftClickStateItem || ClientWeaponInputManager.blocksAttack(stack))) {
                event.setCanceled(true);
                event.setSwingHand(false);
            }
        }

        if (player.getItemInHand(event.getHand()).getItem() instanceof BaseGun) {
            event.setSwingHand(false);
            if (event.isAttack()) event.setCanceled(true);
        }
    }

    @PortSubscribeEvent
    private static void input$MouseButtonPre(PortInputEvent.PortMouseButton.Pre event) {
        if (event.getButton() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && (event.getAction() == InputConstants.PRESS || event.getAction() == InputConstants.RELEASE)) {
            LeftClickItemHandler.mouseButton(player, event.getAction() == InputConstants.PRESS);
        }
    }

    @PortSubscribeEvent
    private static void input$MouseScrolling(PortInputEvent.MouseScrollingEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        double scrollDeltaY = event.getScrollDeltaY();
        if (ThunderstrikeVfx.scroll(scrollDeltaY) || LeftClickItemHandler.scroll(player, scrollDeltaY > 0 ? 1 : -1) || ClientWeaponInputManager.scroll(player, scrollDeltaY)) {
            event.setCanceled(true);
        } else if (ClientSoulHandler.scrollSoulSkills(scrollDeltaY)) {
            event.setCanceled(true);
        }
    }

    @PortSubscribeEvent
    private static void renderGuiLayer$Pre(RenderGuiOverlayEvent.Pre event) {
        ResourceLocation name = event.getOverlay().id();
        if (VanillaGuiOverlay.CROSSHAIR.id().equals(name) && EmpressOfLightCamera.drawCursor(event.getGuiGraphics())) {
            event.setCanceled(true);
            return;
        }
        if ((ModClientConfigs.TERRA_STYLE_HEALTH.get() && VanillaGuiOverlay.PLAYER_HEALTH.id().equals(name)) ||
                (ModClientConfigs.TERRA_STYLE_FOOD.get() && VanillaGuiOverlay.FOOD_LEVEL.id().equals(name)) ||
                (ModClientConfigs.TERRA_STYLE_ARMOR.get() && VanillaGuiOverlay.ARMOR_LEVEL.id().equals(name)) ||
                (Minecraft.getInstance().screen instanceof HouseSelectionScreen && VanillaGuiOverlay.CROSSHAIR.id().equals(name))
        ) {
            event.setCanceled(true);
        }
    }

    @PortSubscribeEvent(priority = PortEventPriority.LOWEST)
    private static void renderTooltip$GatherComponents$Lowest(RenderTooltipEvent.GatherComponents event) {
        ItemStack itemStack = event.getItemStack();
        if (itemStack.isEmpty()) return;
        List<Either<FormattedText, TooltipComponent>> tooltipElements = event.getTooltipElements();
        if (tooltipElements.isEmpty()) {
            return;
        }
        Optional<FormattedText> displayName = tooltipElements.get(0).left();
        if (displayName.isPresent() && displayName.get() instanceof Component component) {
            PrefixComponent prefix = PrefixUtils.getPrefix(itemStack);
            if (prefix != null && prefix.type() != PrefixType.UNKNOWN) {
                tooltipElements.set(0, Either.left(
                        prefix.getName().setStyle(component.getStyle()).append(Component.translatable("confluence.prefix_separator")).append(component)
                ));
            }
        }
    }

    @PortSubscribeEvent
    private static void renderSelectedItemName(RenderSelectedItemNameEvent event) {
        PrefixComponent prefix = PrefixUtils.getPrefix(event.getStack());
        if (prefix != null && prefix.type() != PrefixType.UNKNOWN) {
            event.setOverride(prefix.getName().setStyle(event.getOverride().getStyle()).append(Component.translatable("confluence.prefix_separator")).append(event.getOverride()));
        }
    }

    @PortSubscribeEvent
    private static void itemToolTip(ItemTooltipEvent event) {
        List<Component> toolTip = event.getToolTip();
        ItemStack stack = event.getItemStack();
        Holder<Item> holder = stack.getItemHolder();
        Player player = event.getEntity();

        if (ModClientConfigs.SELL_PRICE_DISPLAY.get().test()) {
            ValueComponent.addTooltip(stack, toolTip, player);
        }
        ModArmorBonus.addTooltip(player, stack, toolTip);
        DiggingPower.addTooltip(stack, holder, toolTip);
        ExtractinatorData.addTooltip(holder, toolTip);

        if (player != null && stack.getItem() instanceof SummonerWeaponItem<?> summonerWeaponItem) {
            event.getToolTip().addAll(summonerWeaponItem.getTooltips(stack, player));
        }
    }

    @PortSubscribeEvent(priority = PortEventPriority.LOWEST)
    private static void itemTooltip$Lowest(ItemTooltipEvent event) {
        WeaponTooltip.update(event);
    }

    @PortSubscribeEvent(priority = PortEventPriority.LOW)
    private static void addAttributeTooltips$Low(PortAddAttributeTooltipsEvent event) {
        ModAttributeUtils.addPrefixTooltips(event);
    }

    @PortSubscribeEvent
    private static void movementInputUpdate(MovementInputUpdateEvent event) {
        Input input = event.getInput();
        LocalPlayer player = (LocalPlayer) event.getEntity();
        boolean cannotMove = player.hasEffect(ModEffects.TEMPLE_PETRIFICATION) || player.hasEffect(ModEffects.STONED) || player.hasEffect(ModEffects.FROZEN) || player.hasEffect(ModEffects.STUN.get()) || player.hasEffect(ModEffects.WEBBED) || ScryingOrbHandler.spectatingPlayer != null;
        ILocalPlayer.of(player).confluence$setCanMove(!cannotMove);
        if (!player.hasInfiniteMaterials()) {
            if (cannotMove || player.hasEffect(ModEffects.SHIMMER.get()) || player.getInBlockState().is(NatureBlocks.CRIMSON_VENUS_FLYTRAP_BLOCK.get())) {
                input.jumping = false;
                input.forwardImpulse = 0.0F;
                input.leftImpulse = 0.0F;
            }
        }
        EmpressOfLightCamera.move(player, input);
        CrystalAssassinDashHandler.handle(player, input);
    }

    @PortSubscribeEvent
    private static void renderLevelStage(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        ArcSurgeVfx.render(event);
        ThunderstrikeVfx.render(event);
        BulletVfxManager.render(event);
        LocalPlayer player = minecraft.player;
        if (player == null) return;
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            MeteorLandingHandler.render(event, player);
            ClientGameEventSystem.afterRenderSky(event, player);
            ClientBiomeEffectSystem.renderSky(player, event);
            DukeFishronSkyRenderer.render(event);
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            WallOfFleshRenderer.renderWalls(event);
            DestroyerRenderer.renderDestroyers(event);
            TongueRenderer.renderFirstPerson(event, minecraft, player);

            float partialTick = event.getPartialTick();
            MultiBufferSource.BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
            PoseStack poseStack = event.getPoseStack();
            Camera camera = event.getCamera();
            InfoRenderDispatcher.render(player.level(), camera, poseStack, bufferSource, partialTick);
            if (!AttachmentEntityRenderDispatcher.isShadowPass()) {
                AfterimageManager.render(minecraft.level, camera, poseStack, partialTick);
                AttachmentEntityRenderDispatcher.render(minecraft.level, camera, poseStack, bufferSource, partialTick);
                bufferSource.endBatch();
            }
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            EnvironmentDebugRenderer.render(event);
            SpelunkerHelper.renderLevel(event);
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            float partialTick = event.getPartialTick();
            PoseStack poseStack = event.getPoseStack();
            ZenithDropletPass.draw(event, false);
            EmpPulseRenderer.render(poseStack, event.getCamera().getPosition(), minecraft);
            MartianOfficerRenderer.renderShields(event);
            DungeonCompassRenderer.renderInWorld(poseStack, player, minecraft);
            HomingBeeRenderer.renderInWorld(poseStack, player, minecraft, partialTick);
            LucyTheAxeDialogRenderer.renderInWorld(minecraft, poseStack);
            HouseSelectionScreen.renderWorld(minecraft, event.getCamera(), event.getProjectionMatrix(),
                    poseStack.last().pose(), poseStack, partialTick);
            MuralPlacementPreviewRenderer.render(minecraft, player, event);
            VoidSeaRenderer.render(event, minecraft, player);

            LivingEntity target = player.getData(ModAttachmentTypes.SUMMON_MARK_DATA).getMarkTarget();
            if (target != null) {
                Vec3 targetPos = target.getPosition(partialTick).add(0, target.getBbHeight() + 0.25, 0);
                RenderUtil.renderImageInWorld(WhipMarkTracker.TEXTURE, targetPos, poseStack, 0.25F, 0.25F, minecraft.renderBuffers().bufferSource(), true, FastColor.ARGB32.color(191, 255, 255, 255));
            }
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            if (!AttachmentEntityRenderDispatcher.isShadowPass()) {
                WholeModelTransparency.finishFrame();
                EmpressOfLightProjectileRenderer.finishBloom();
                ZenithEffectPass.finishBloom(event);
                PrimeVortexRenderer.renderEffects(event);
            }
        }
    }

    @PortSubscribeEvent
    private static void screen$Render$Post(ScreenEvent.Render.Post event) {
        LucyTheAxeDialogRenderer.renderDelayed(event.getGuiGraphics());
    }

    @PortSubscribeEvent
    private static void renderGui$Post(RenderGuiEvent.Post event) {
        if (Minecraft.getInstance().screen == null) {
            LucyTheAxeDialogRenderer.renderDelayed(event.getGuiGraphics());
        }
    }

    @PortSubscribeEvent
    private static void screen$Init$Post(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();
        boolean isInventoryScreen = screen instanceof InventoryScreen;
        // 额外槽
        if (isInventoryScreen || screen instanceof CreativeModeInventoryScreen) {
            event.addListener(ExtraInventoryScreen.getExtraInventoryButton((EffectRenderingInventoryScreen<?>) screen, isInventoryScreen));
        }

        if (screen instanceof TitleScreen) {
            for (GuiEventListener listener : event.getListenersList()) {
                if (listener instanceof AbstractWidget widget &&
                        widget.getMessage().getContents() instanceof TranslatableContents contents &&
                        "fml.menu.mods".equals(contents.getKey())
                ) {
                    event.addListener(new PortImageButton(widget.getX() - 24, widget.getY(), 20, 20, AchievementScreen.SPRITES, button -> {
                        Minecraft.getInstance().pushGuiLayer(new AchievementScreen());
                    }) {
                        @Override
                        public void setFocused(boolean focused) {}
                    });
                    break;
                }
            }
        }
    }

    @PortSubscribeEvent
    private static void renderLiving$Post(RenderLivingEvent.Post<?, ?> event) {
        TongueRenderer.render(event);
        LivingEntity living = event.getEntity();
        DeathEffectHandler.onRendered(living);
    }

    @PortSubscribeEvent
    private static void geoRender$Entity$Post(GeoRenderEvent.Entity.Post event) {
        // 渲染这个实体结束的时候检测是不是刚死，这时候方便获取到这个实体的姿势
        if (event.getEntity() instanceof LivingEntity living) {
            DeathEffectHandler.onRendered(living);
        }
    }

    @PortSubscribeEvent
    private static void renderPlayer$Pre(RenderPlayerEvent.Pre event) {
        var player = event.getEntity();
        if (player.hasEffect(ModEffects.SILVERFISH_FORM.get())) {
            if (silverfishForm == null || silverfishForm.level() != player.level())
                silverfishForm = net.minecraft.world.entity.EntityType.SILVERFISH.create(player.level());
            Silverfish fish = silverfishForm;
            if (fish == null) return;
            fish.copyPosition(player);
            fish.yBodyRotO = fish.yBodyRot = player.yBodyRot;
            fish.yHeadRotO = fish.yHeadRot = player.yHeadRot;
            fish.tickCount = player.tickCount;

            Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(fish).render(fish, player.getYRot(), event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
            event.setCanceled(true);
            return;
        }
        ZombieArmRenderer.getInstance().render(event.getRenderer(), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), event.getEntity(), event.getPartialTick());
        AfterimageHelper.render(event);
    }

    @PortSubscribeEvent
    private static void renderArm(RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        if (player.hasEffect(ModEffects.SILVERFISH_FORM.get())) {
            event.setCanceled(true);
            return;
        }
        ClawWeaponLayer.renderHand(event);
        PlayerRenderer renderer = (PlayerRenderer) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player);
        if (ZombieArmRenderer.getInstance().renderHand(renderer, event.getPoseStack(), event.getMultiBufferSource(),
                event.getPackedLight(), player, event.getArm())) event.setCanceled(true);
    }

    @PortSubscribeEvent
    private static void onGatherEffectScreenTooltips(OnGatherEffectScreenTooltipsEvent event) {
        MobEffect effect = event.getEffect();
        if (effect.equals(ModEffects.ENEMY_BANNER.get())) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player == null) return;
            Iterator<String> iterator = PlayerSpecialData.of(player).getEnemyBannerEntries().iterator();
            if (!iterator.hasNext()) return;
            MutableComponent component = Component.translatable(iterator.next()).withStyle(ChatFormatting.GREEN);
            while (iterator.hasNext()) {
                component.append(Component.literal(", "));
                component.append(Component.translatable(iterator.next()));
            }
            event.append(Component.translatable(event.getKey(), component).withStyle(ChatFormatting.GRAY));
            event.setCanceled(true);
        } else if (effect.equals(ModEffects.DANGER_SENSE.get()) || effect.equals(ModEffects.SPELUNKER.get())) {
            event.append(Component.translatable(event.getKey(), LibClientUtils.keyMappingComponent(ModKeyBindings.SHOW_DETAIL_SPECULAR.get())));
            event.setCanceled(true);
        }
    }

    @PortSubscribeEvent
    private static void playerInteract$LeftClickEmpty(PlayerInteractEvent.LeftClickEmpty event) {
        Player player = event.getEntity();
        if (!player.getMainHandItem().is(ModTags.Items.AUTO_ATTACK_WHITELIST) && PlayerUtils.couldPerformEmptyTargetSweep(player)) {
            EmptyTargetSweepPacketC2S.send2Server();
        }
    }

    @PortSubscribeEvent
    private static void playerInteract$LeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        Player player = event.getEntity();
        /// 刃弓的左键是近战攻击，创造模式下不该顺手把准星对着的方块挖掉。
        if (player.isCreative() && player.getMainHandItem().is(BowItems.BLADE_BOW.get())) {
            event.setCanceled(true);
            return;
        }
        if (!player.getMainHandItem().is(ModTags.Items.AUTO_ATTACK_WHITELIST) && PlayerUtils.couldPerformEmptyTargetSweep(player)) {
            EmptyTargetSweepPacketC2S.send2Server();
        }
    }

    @PortSubscribeEvent
    private static void playerInteract$RightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (ClientWeaponInputManager.blocksUse(event.getItemStack())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        } else if (event.getEntity() instanceof LocalPlayer player && ClientWeaponInputManager.beginUse(player, event.getItemStack())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.CONSUME);
        }
    }

    @PortSubscribeEvent(priority = PortEventPriority.LOWEST)
    private static void playerAboutToAutoAttack$Lowest(PlayerAboutToAutoAttackEvent event) {
        /// 自动攻击直接调用 gameMode.attack，不经过原版按键流程，也就不会触发
        /// InputEvent.InteractionKeyMappingTriggered，这里补发一次攻击动画
        if (!event.isCouldPerform() || event.getAction().isFalse()) return;
        PlayerAttackingStatePacket.sendToServer(event.getEntity());
    }

    @PortSubscribeEvent
    private static void playerEmptyAutoAttack(PlayerEmptyAutoAttackEvent event) {
        Player player = event.getEntity();
        ItemStack itemStack = event.getItemStack();
        if (itemStack.is(SwordItems.NIGHTS_EDGE)) {
            if (!player.getCooldowns().isOnCooldown(itemStack.getItem())) {
                player.resetAttackStrengthTicker();
                PlayerAttackingStatePacket.sendToServer(player);
            }
            event.setCanceled(true);
        } else if (PlayerUtils.couldPerformEmptyTargetSweep(player)) {
            EmptyTargetSweepPacketC2S.send2Server();
        }
    }

    @PortSubscribeEvent
    private static void afterFlushArmorSetBonus(AfterFlushArmorSetBonusEvent event) {
        ClientPacketHandler.setLuminance(event.getEntity(), event.getData());
    }

    @PortSubscribeEvent
    private static void viewport$ComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        CameraShake.cameraAngles(event);
    }

    @PortSubscribeEvent
    private static void viewport$RenderFog(ViewportEvent.RenderFog event) {
        VoidSeaFilterRenderer.renderFog(event);
        EctoMistHelper.renderFog(event);
    }

    @PortSubscribeEvent(priority = PortEventPriority.LOWEST)
    private static void viewport$RenderFog$Lowest(ViewportEvent.RenderFog event) {
        Camera camera = event.getCamera();
        if (camera.getFluidInCamera() == FogType.LAVA) {
            Entity vehicle = camera.getEntity().getVehicle();
            if (vehicle != null && vehicle.getType() == ModEntities.RIDEABLE_LAVA_SHARK.get()) {
                event.setNearPlaneDistance(0.0F);
                event.setFarPlaneDistance(32.0F);
                event.setFogShape(FogShape.SPHERE);
                event.setCanceled(true);
            }
        }
    }

    @PortSubscribeEvent
    private static void viewport$ComputeFogColor(ViewportEvent.ComputeFogColor event) {
        VoidSeaFilterRenderer.computeFogColor(event);
        EctoMistHelper.fogColor(event);
    }

    @PortSubscribeEvent
    private static void bullet$ImpactEffect(BulletEvent.ImpactEffectEvent event) {
        BulletVfxManager.play(event.getEffect(), event.getPosition());
    }

    @PortSubscribeEvent
    private static void playSound(PlaySoundEvent event) {
        if (event.getSound() != null && ModClientConfigs.MUTE_WARDEN_SOUND.get()) {
            ResourceLocation location = event.getSound().getLocation();
            if (ResourceLocation.DEFAULT_NAMESPACE.equals(location.getNamespace()) && location.getPath().startsWith("entity.warden")) {
                event.setSound(null);
            }
        }
    }
}
