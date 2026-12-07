package org.confluence.mod.client.renderer;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.init.block.FunctionalBlocks;
import org.confluence.mod.common.block.functional.TemplePortalBlock;
import org.confluence.mod.common.block.functional.TemplePortalTravel;
import org.confluence.mod.util.OverworldUtils;

import java.util.function.BooleanSupplier;

/** 沿用原生地形就绪回调，拦截加载界面，使 HUD、聊天和鼠标捕获保持连续。 */
public final class TemplePortalTransition {
    private static final Blackout BLACKOUT = new Blackout();
    private static BooleanSupplier pendingReady;
    private static boolean hudDrawn;
    private static boolean rejectedEntry;
    private static PendingLaunch pendingLaunch;

    private record PendingLaunch(Player owner, Vec3 position, Vec3 velocity) {}
    private static final Overlay LOADING_HUD = new Overlay() {
        @Override
        public boolean isPauseScreen() { return false; }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            if (!isLoading() || hudDrawn) return;
            var minecraft = Minecraft.getInstance();
            TemplePortalTransition.render(graphics);
            // setLevel 会强制 runTick(false)，那一帧原版不画 HUD；在这里补画一次。
            if (minecraft.player != null && minecraft.level != null && minecraft.gameMode != null) {
                var camera = minecraft.cameraEntity;
                try {
                    if (camera == null) minecraft.cameraEntity = minecraft.player;
                    minecraft.gui.render(graphics, minecraft.getTimer());
                } finally {
                    minecraft.cameraEntity = camera;
                }
            }
        }
    };

    private TemplePortalTransition() {}

    public static void beginFrame() {
        hudDrawn = false;
        var minecraft = Minecraft.getInstance();
        if (isLoading() && minecraft.getOverlay() == null) minecraft.setOverlay(LOADING_HUD);
        else if (!isLoading() && minecraft.getOverlay() == LOADING_HUD) minecraft.setOverlay(null);
    }

    public static void hudRendered() { hudDrawn = true; }

    public static void tick(Minecraft minecraft) {
        if (pendingReady != null) {
            if (pendingReady.getAsBoolean()) {
                pendingReady = null;
                BLACKOUT.reveal(Util.getMillis());
                releaseLaunch(minecraft);
            }
            return;
        }
        releaseLaunch(minecraft);
        if (minecraft.screen instanceof BlackScreen) return;
        var player = minecraft.player;
        if (player == null || minecraft.level == null) return;
        boolean touching = false;
        if (!player.isOnPortalCooldown() && player.canUsePortal(false)) {
            var box = player.getBoundingBox();
            for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ),
                    BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
                var state = minecraft.level.getBlockState(pos);
                if (state.is(FunctionalBlocks.TEMPLE_PORTAL.get()) && TemplePortalTravel.canEnter(minecraft.level, state, player)
                        && Shapes.joinIsNotEmpty(
                        Shapes.create(box.move(-pos.getX(), -pos.getY(), -pos.getZ())),
                        TemplePortalBlock.getTriggerShape(state), BooleanOp.AND)
                        && (OverworldUtils.isXen(minecraft.level)
                        || TemplePortalTravel.findFrame(minecraft.level, pos, state.getValue(TemplePortalBlock.HANGING)).isPresent())) {
                    touching = true;
                    break;
                }
            }
        }
        long now = Util.getMillis();
        if (!touching) rejectedEntry = false;
        if (touching && !rejectedEntry) BLACKOUT.enter(now);
        else BLACKOUT.cancelEntry(now);
    }

    public static void render(GuiGraphics graphics) {
        int alpha = Math.round(BLACKOUT.opacity(Util.getMillis()) * 255);
        if (alpha == 0) return;
        // 在 HUD 前绘制，且不写深度；快捷栏、聊天和模组 HUD 随后正常显示。
        graphics.fill(RenderType.guiOverlay(), 0, 0, graphics.guiWidth(), graphics.guiHeight(), alpha << 24);
        graphics.flush();
    }

    public static boolean isLoading() { return pendingReady != null; }

    public static void queueLaunch(Player owner, Vec3 position, Vec3 velocity) {
        pendingLaunch = new PendingLaunch(owner, position, velocity);
    }

    private static void releaseLaunch(Minecraft minecraft) {
        if (pendingLaunch == null) return;
        var launch = pendingLaunch;
        if (minecraft.player != launch.owner) {
            pendingLaunch = null;
            return;
        }
        if (isLoading() || minecraft.screen != null || minecraft.level == null
                || !minecraft.level.hasChunkAt(BlockPos.containing(launch.position))) return;
        pendingLaunch = null;
        // 原版可能在加载时更新运动、但尚不接受正常玩家位移；直接在传送时赋速会先衰减。
        // 目标地形就绪后才恢复求解时的起点并释放一次初速度，后续全交给原版物理。
        minecraft.player.setPos(launch.position);
        minecraft.player.setDeltaMovement(launch.velocity);
        minecraft.player.setOnGround(false);
        minecraft.player.fallDistance = 0;
    }

    public static void rejectEntry() {
        if (isLoading()) return;
        rejectedEntry = true;
        BLACKOUT.cancelEntry(Util.getMillis());
    }

    public static void interceptLoadingScreen(ScreenEvent.Opening event) {
        // 与原版加载界面一样暂不打开暂停菜单，避免隐藏的菜单暂停单人服加载。
        if (isLoading() && event.getNewScreen() instanceof PauseScreen) {
            event.setCanceled(true);
            return;
        }
        if (!(event.getNewScreen() instanceof BlackScreen screen)) {
            // 新加载界面或其他模组接管后，旧的 LevelLoadStatusManager 可能不再更新。
            // 交回原生/模组界面处理，避免旧回调让黑幕与输入拦截永久挂住。
            if (isLoading() && event.getNewScreen() != null) reset();
            return;
        }
        pendingReady = screen.ready;
        BLACKOUT.hold();
        // Opening 在 Minecraft.releaseMouse / KeyMapping.releaseAll 之前发生。
        event.setCanceled(true);
    }

    public static void preservePlayerState(ClientPlayerNetworkEvent.Clone event) {
        if (event.getOldPlayer().isDeadOrDying()) return;
        var previous = event.getOldPlayer();
        var current = event.getNewPlayer();
        if (!OverworldUtils.isSameDimension(previous.level(), current.level())
                && (OverworldUtils.isXen(previous.level()) || OverworldUtils.isXen(current.level()))) {
            // 服务端跨维度沿用原玩家；客户端却会新建 LocalPlayer，把蓄力和物品基准清零。
            // 只复制计时仍不够：下一 tick 会把武器与 EMPTY 比较，再次重置。
            // 仅在进出 Xen 时连同原始物品基准和临时背包一起保留；其他跨维度沿用原版。
            // 真正换武器仍会正常触发原版重置。
            current.getInventory().replaceWith(previous.getInventory());
            current.attackStrengthTicker = previous.attackStrengthTicker;
            current.lastItemInMainHand = previous.lastItemInMainHand.copy();
        }
        if (!isLoading()) return;
        // 神庙门另外填充过渡 HUD，服务器后续同步仍会覆盖这些临时客户端数据。
        current.setHealth(previous.getHealth());
        current.getFoodData().setFoodLevel(previous.getFoodData().getFoodLevel());
        current.getFoodData().setSaturation(previous.getFoodData().getSaturationLevel());
        current.experienceLevel = previous.experienceLevel;
        current.totalExperience = previous.totalExperience;
        current.experienceProgress = previous.experienceProgress;
    }

    public static void reset() {
        pendingReady = null;
        pendingLaunch = null;
        BLACKOUT.reset();
        hudDrawn = false;
        rejectedEntry = false;
        var minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.getOverlay() == LOADING_HUD) minecraft.setOverlay(null);
    }

    public static final class BlackScreen extends ReceivingLevelScreen {
        private final BooleanSupplier ready;
        private boolean completed;

        public BlackScreen(BooleanSupplier ready, Reason reason) {
            super(ready, reason);
            this.ready = ready;
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            graphics.fill(0, 0, width, height, 0xFF000000);
        }

        @Override
        public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            graphics.fill(0, 0, width, height, 0xFF000000);
        }

        @Override
        public void tick() {
            // 不使用原版 30 秒超时来揭开未就绪的世界；连接失败仍可正常显示断线界面。
            if (ready.getAsBoolean()) onClose();
        }

        @Override
        public void onClose() {
            if (!ready.getAsBoolean() || completed) return;
            completed = true;
            BLACKOUT.reveal(Util.getMillis());
            minecraft.setScreen(null);
        }

        @Override
        public void removed() {
            if (!completed) BLACKOUT.reset();
            super.removed();
        }
    }

    static final class Blackout {
        private long started;
        private float initial;
        private boolean active;
        private boolean entering;
        private boolean loading;

        void enter(long now) {
            if (loading || entering) return;
            float current = opacity(now);
            started = now;
            initial = current;
            active = entering = true;
        }

        void hold() { active = loading = true; entering = false; }

        void reveal(long now) {
            loading = entering = false;
            active = true;
            initial = 1;
            started = now;
        }

        void cancelEntry(long now) {
            if (!entering) return;
            initial = opacity(now);
            entering = false;
            started = now;
        }

        float opacity(long now) {
            if (!active) return 0;
            if (loading) return 1;
            float progress = Mth.clamp((now - started) / (entering ? 250.0F : 500.0F), 0, 1);
            float eased = progress * progress * (3 - 2 * progress);
            if (entering) return initial + (1 - initial) * eased;
            if (progress >= 1) reset();
            return initial * (1 - eased);
        }

        void reset() { active = entering = loading = false; initial = 0; }
    }
}
