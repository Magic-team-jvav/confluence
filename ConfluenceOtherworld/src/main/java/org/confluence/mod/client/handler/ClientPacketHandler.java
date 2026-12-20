package org.confluence.mod.client.handler;

import it.unimi.dsi.fastutil.ints.Int2IntArrayMap;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.IntArraySet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundPlayerCombatKillPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.confluence.mod.client.event.ModClientSetups;
import org.confluence.mod.common.attachment.PlayerSpecialData;
import org.confluence.mod.common.data.saved.GlobalCloakData;
import org.confluence.mod.common.init.ModSecretSeeds;
import org.confluence.mod.mixed.IDeathScreen;
import org.confluence.mod.mixed.ILevelRenderer;
import org.confluence.mod.mixed.IWorldOptions;
import org.confluence.mod.network.s2c.FishingPowerInfoPacketS2C;
import org.confluence.mod.network.s2c.PlayerDeathInfoPacketS2C;
import org.confluence.mod.network.s2c.SecretFlagSyncPacketS2C;
import org.confluence.mod.network.s2c.VisibilityPacketS2C;
import org.confluence.mod.util.ClientUtils;
import org.confluence.terra_curio.common.init.TCItems;
import org.jetbrains.annotations.Nullable;

public final class ClientPacketHandler {
    private static float fishingPower = 0.0F;
    private static boolean echoVisible = false;
    private static long secretFlag = 0L;
    private static boolean showSignal = false;
    private static boolean sunglasses = false;

    public static @Nullable ResourceLocation sunTexture;

    private static int luminance = 0;
    private static final Int2IntMap remoteLuminance = new Int2IntArrayMap();
    private static final IntSet shimmerLakeMap = new IntArraySet();

    public static float getFishingPower() {
        return fishingPower;
    }

    public static boolean hasEchoVisible() {
        return echoVisible;
    }

    public static long getSecretFlag() {
        return secretFlag;
    }

    public static boolean isShowSignal() {
        return showSignal;
    }

    public static int getLuminance(Player player) {
        return player == Minecraft.getInstance().player ? luminance : remoteLuminance.getOrDefault(player.getId(), 0);
    }

    public static void setLuminance(Player player, PlayerSpecialData data) {
        if (player == Minecraft.getInstance().player) {
            luminance = data.getValue(TCItems.LUMINANCE);
        } else {
            remoteLuminance.put(player.getId(), (int) data.getValue(TCItems.LUMINANCE));
        }
    }

    public static void reset() {
        fishingPower = 0.0F;
        echoVisible = false;
        secretFlag = 0L;
        showSignal = false;
        luminance = 0;
        remoteLuminance.clear();
        shimmerLakeMap.clear();
    }

    public static void handleFishingPower(FishingPowerInfoPacketS2C packet) {
        fishingPower = packet.value();
    }

    public static void handleVisibility(byte mask, boolean visible) {
        if ((mask & VisibilityPacketS2C.ECHO) != 0) {
            if (echoVisible != visible) {
                ILevelRenderer.rebuildAllChunks();
                echoVisible = visible;
            }
        }
        if ((mask & VisibilityPacketS2C.THE_CONSTANT_POST_EFFECT) != 0) {
            ClientUtils.postTheConstantEffect(visible);
        }
        if ((mask & VisibilityPacketS2C.SIGNAL) != 0) {
            showSignal = visible;
        }
        if ((mask & VisibilityPacketS2C.SUNGLASSES) != 0) {
            sunglasses = visible;
        }
        chooseSunTexture();
    }

    public static void handleSecretFlag(SecretFlagSyncPacketS2C packet) {
        secretFlag = packet.flag();
        if ((secretFlag & IWorldOptions.HARDMODE) != 0) {
            ILevelRenderer.rebuildAllChunks();
        }
        chooseSunTexture();
    }

    public static void handleDeathInfo(PlayerDeathInfoPacketS2C packet, Player player) {
        ((LocalPlayer) player).connection.handlePlayerCombatKill(new ClientboundPlayerCombatKillPacket(player.getId(), packet.deathMessage()));
        if (!player.isCreative() && Minecraft.getInstance().screen instanceof IDeathScreen deathScreen) {
            deathScreen.confluence$setDelayTicker(0);
            deathScreen.confluence$setRespawnWaitTime(packet.respawnTime() * 20);
            if (packet.platinum() != 0 || packet.gold() != 0 || packet.silver() != 0 || packet.copper() != 0) {
                MutableComponent component = Component.translatable("info.confluence.drops_money");
                if (packet.platinum() > 0) {
                    component.append(Component.translatable("info.confluence.drops_money.platinum", packet.platinum()));
                }
                if (packet.gold() > 0) {
                    component.append(Component.translatable("info.confluence.drops_money.gold", packet.gold()));
                }
                if (packet.silver() > 0) {
                    component.append(Component.translatable("info.confluence.drops_money.silver", packet.silver()));
                }
                if (packet.copper() > 0) {
                    component.append(Component.translatable("info.confluence.drops_money.copper", packet.copper()));
                }
                deathScreen.confluence$setDropsMoney(component);
            }
        }
    }

    public static void handleFlushArmorSetBonus(Player localPlayer, int playerId) {
        if (localPlayer.level().getEntity(playerId) instanceof AbstractClientPlayer clientPlayer) {
            if (localPlayer == clientPlayer) {
                PlayerSpecialData.of(localPlayer).flushArmorSetBonus(localPlayer);
            } else {
                PlayerSpecialData.of(clientPlayer).flushArmorSetBonus(clientPlayer);
            }
        }
    }

    // 客户端同步过来的只有隐藏的
    public static void handleCloak() {
        GlobalCloakData.INSTANCE.rollbackAllProperties();
        ILevelRenderer.rebuildAllChunks();
    }

    private static void chooseSunTexture() {
        boolean boulderWorld = ModSecretSeeds.BOULDER_WORLD.match(ClientPacketHandler.getSecretFlag());
        if (sunglasses && boulderWorld) {
            sunTexture = ModClientSetups.SUNGLASSES_BOULDER_TEXTURE;
        } else if (sunglasses) {
            sunTexture = ModClientSetups.SUNGLASSES_TEXTURE;
        } else if (boulderWorld) {
            sunTexture = ModClientSetups.BOULDER_SUN_TEXTURE;
        } else {
            sunTexture = null;
        }
    }

    public static void handleShimmerLakeMap(int[] ids) {
        shimmerLakeMap.clear();
        for (int id : ids) {
            shimmerLakeMap.add(id);
        }
    }

    public static boolean isShimmerLakeMap(@Nullable Integer mapId) {
        return mapId != null && shimmerLakeMap.contains(mapId.intValue());
    }
}
