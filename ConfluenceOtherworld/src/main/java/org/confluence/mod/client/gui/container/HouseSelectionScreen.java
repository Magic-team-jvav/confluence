package org.confluence.mod.client.gui.container;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.effect.ModRenderTypes;
import org.confluence.mod.client.effect.camera.SceneCamera;
import org.confluence.mod.client.gui.GuiSprite;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.entity.npc.house.HouseValidater;
import org.confluence.mod.network.c2s.HouseSelectPacketC2S;
import org.confluence.mod.network.c2s.OpenMenuPacketC2S;
import org.confluence.mod.network.s2c.AvailableHouseSelectPacketS2C;
import org.confluence.mod.network.s2c.AvailableHouseSelectPacketS2C.RoomMarker;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class HouseSelectionScreen extends Screen {
    private static final Component REGION = Component.translatable("message.confluence.house_select.region");
    private static final Component CHECK = Component.translatable("message.confluence.house_select.check");
    private static final Component PAN_HINT = Component.translatable("message.confluence.house_select.controls.pan");
    private static final Component CURSOR_HINT = Component.translatable("message.confluence.house_select.controls.cursor");
    private static final Component LOOK_HINT = Component.translatable("message.confluence.house_select.controls.mouse_look");
    private static final Component ORBIT_HINT = Component.translatable("message.confluence.house_select.controls.orbit");
    private static final Component ZOOM_HINT = Component.translatable("message.confluence.house_select.controls.zoom");
    private static final Component HEIGHT_HINT = Component.translatable("message.confluence.house_select.controls.height");
    private static final Component CHECK_HINT = Component.translatable("message.confluence.house_select.controls.check");
    private static final Component ASSIGN_HINT = Component.translatable("message.confluence.house_select.controls.assign");
    private static final Component EXIT_HINT = Component.translatable("message.confluence.house_select.controls.exit");
    private static final int ICON_SIZE = 24;
    private static final int PANEL_PADDING = 8;
    private static final int PANEL_TOP = 8;
    private static final int REGION_BLOCK_SIZE = NPCSpawner.Region.SIZE_IN_CHUNKS * 16;
    private static final double MAX_SELECTION_DISTANCE = 64.0;
    /// 平移与升降以当前镜头距离的倍数每秒计，环绕速度以度每秒计。
    private static final double MOVE_SPEED = 0.8;
    private static final double ORBIT_SPEED = 80.0;
    private static final int PREVIEW_INTERVAL = 3;
    private static final int PREVIEW_REFRESH = 10;

    private static final GuiSprite[] sprites = Util.make(new GuiSprite[AvailableHouseSelectPacketS2C.SIZE], a -> {
        ResourceLocation i = Confluence.asResource("hud/house_select/npc_head");
        int w = 128, h = 128;
        a[0] = new GuiSprite(i, w, h, 0, 0, 8, 12);
        a[1] = new GuiSprite(i, w, h, 9, 0, 12, 11);
        a[2] = new GuiSprite(i, w, h, 22, 0, 15, 14);
        a[3] = new GuiSprite(i, w, h, 38, 0, 14, 11);
        a[4] = new GuiSprite(i, w, h, 53, 0, 9, 13);
        a[5] = new GuiSprite(i, w, h, 63, 0, 13, 11);
        a[6] = new GuiSprite(i, w, h, 77, 0, 11, 11);
        a[7] = new GuiSprite(i, w, h, 89, 0, 14, 13);
        a[8] = new GuiSprite(i, w, h, 104, 0, 11, 10);
        a[9] = new GuiSprite(i, w, h, 116, 0, 11, 9);

        a[10] = new GuiSprite(i, w, h, 0, 15, 17, 21);
        a[11] = new GuiSprite(i, w, h, 59, 15, 11, 11);
        a[12] = new GuiSprite(i, w, h, 31, 15, 15, 15);
        a[13] = new GuiSprite(i, w, h, 47, 15, 11, 12);
        a[14] = new GuiSprite(i, w, h, 71, 15, 15, 10);
        a[15] = new GuiSprite(i, w, h, 87, 15, 11, 12);
        a[16] = new GuiSprite(i, w, h, 99, 15, 10, 10);
        a[17] = new GuiSprite(i, w, h, 110, 15, 16, 12);

        a[18] = new GuiSprite(i, w, h, 0, 37, 13, 17);
        a[19] = new GuiSprite(i, w, h, 14, 37, 15, 15);
        a[20] = new GuiSprite(i, w, h, 18, 15, 12, 17);
        a[21] = new GuiSprite(i, w, h, 46, 37, 12, 12);
        a[22] = new GuiSprite(i, w, h, 59, 37, 12, 14);
        a[23] = new GuiSprite(i, w, h, 72, 37, 10, 10);
        a[24] = new GuiSprite(i, w, h, 94, 37, 14, 14);
        a[25] = new GuiSprite(i, w, h, 83, 37, 10, 10);

        // 城镇史莱姆的图标依次对应 NpcEntities.TOWN_SLIMES。
        a[26] = new GuiSprite(i, w, h, 0, 55, 16, 12);
        a[27] = new GuiSprite(i, w, h, 17, 55, 18, 15);
        a[28] = new GuiSprite(i, w, h, 36, 55, 16, 17);
        a[29] = new GuiSprite(i, w, h, 53, 55, 18, 16);
        a[30] = new GuiSprite(i, w, h, 72, 55, 17, 14);
        a[31] = new GuiSprite(i, w, h, 90, 55, 14, 15);
        a[32] = new GuiSprite(i, w, h, 105, 55, 20, 17);
        a[33] = new GuiSprite(i, w, h, 0, 73, 26, 15);
    });

    private static final GuiSprite HOUSE_FLAG = new GuiSprite(Confluence.asResource("world_icon/normal_crimson"), 64, 64, 1, 0, 20, 29);
    private static final GuiSprite QUERY_ITEM_BACKPLATE = new GuiSprite(Confluence.asResource("hud/house_select/query_item_backplate"), 24, 24);
    private static final int FEEDBACK_DURATION_MS = 4000;
    private static final double QUERY_CUBE_HALF_SIZE = 0.13;
    private static final int QUERY_DURATION_MS = 3000;

    private final ClientLevel level;
    private final Set<BlockPos> sharedRooms = new ObjectOpenHashSet<>();
    private final boolean previousHideGui;
    private final SceneCamera.Scene camera = new SceneCamera.Scene() {
        @Override
        public void updateInput(double deltaSeconds) {
            if (
                    minecraft == null
                            || minecraft.level != level
                            || minecraft.player == null
                            || !minecraft.isWindowActive()
            ) {
                return;
            }
            moveCamera(deltaSeconds);
        }

        @Override
        public SceneCamera.View view(float partialTick) {
            return cameraView();
        }

        @Override
        public SceneCamera.View constrain(SceneCamera.View view, float partialTick) {
            if (minecraft == null || minecraft.level != level || minecraft.player == null) {
                return view;
            }
            Vec3 anchor = minecraft.player.getEyePosition(partialTick);
            lastCameraPosition = HouseCameraBounds.move(level, anchor, lastCameraPosition, view.position());
            return new SceneCamera.View(lastCameraPosition, view.yaw(), view.pitch());
        }
    };
    private NPCSpawner.Region cameraRegion;
    private List<RoomMarker> rooms = List.of();
    private boolean[] available = new boolean[AvailableHouseSelectPacketS2C.SIZE];
    private List<FormattedCharSequence> regionLines = List.of();
    private int regionPanelWidth;
    private @Nullable Vec3 lastCameraPosition;
    private double focusX;
    private double focusY;
    private double focusZ;
    private boolean pickingThroughWall;
    private @Nullable BlockPos checkedFloor;
    private boolean floorEnclosed;
    private long nextFloorCheck;
    private float yaw;
    private float pitch = 76.0F;
    private double distance = 20.0;
    private int selected;
    private @Nullable CameraFrame frame;
    private @Nullable BlockPos hovered;
    private @Nullable HouseValidater.Result preview;
    private Component feedback;
    private long feedbackUntil;
    private List<QueryMarker> queryMarkers = List.of();
    private BlockPos queryOrigin;
    private long queryStarted;
    private boolean looking;
    private double previousMouseX = Double.NaN;
    private double previousMouseY;
    private Set<BlockPos> roomInterior = Set.of();
    private Set<BlockPos> fadedInterior = Set.of();
    private BlockHitResult surface;
    private BlockHitResult fadedSurface;

    private long nextPreview;
    private long lastPreview;

    public HouseSelectionScreen(ClientLevel level, Vec3 origin, float yaw) {
        super(Component.translatable("message.confluence.house_select.title"));
        this.level = level;
        this.previousHideGui = Minecraft.getInstance().options.hideGui;
        this.cameraRegion = new NPCSpawner.Region(BlockPos.containing(origin));
        this.focusX = origin.x;
        this.focusY = origin.y + 0.5;
        this.focusZ = origin.z;
        this.yaw = yaw;
    }

    @Override
    protected void init() {
        requestHousing();
        Minecraft.getInstance().options.hideGui = true;
        SceneCamera.enter(camera);
        setLooking(true);
    }

    @Override
    public void removed() {
        Minecraft.getInstance().options.hideGui = previousHideGui;
        setLooking(false);
        SceneCamera.exit(camera);
        HouseOcclusion.finish(level);
        frame = null;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        if (minecraft == null || minecraft.level != level || minecraft.player == null || !minecraft.player.isAlive()
                || minecraft.getCameraEntity() != minecraft.player) {
            onClose();
            return;
        }
        if (!cameraRegion.isOnRegion(minecraft.player.chunkPosition())) {
            cameraRegion = new NPCSpawner.Region(minecraft.player.chunkPosition());
            available = new boolean[AvailableHouseSelectPacketS2C.SIZE];
            rooms = List.of();
            selected = 0;
            requestHousing();
        }
        setLooking(!hasAltDown() && minecraft.isWindowActive());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (minecraft == null || minecraft.player == null) return;

        if (looking) {
            mouseX = width / 2;
            mouseY = height / 2;
            graphics.fill(mouseX - 2, mouseY, mouseX + 3, mouseY + 1, 0xFFFFFFFF);
            graphics.fill(mouseX, mouseY - 2, mouseX + 1, mouseY + 3, 0xFFFFFFFF);
        }
        drawRoomQuery(graphics);
        drawRoomMarkers(graphics);
        drawRegionPanel(graphics);

        List<FormattedCharSequence> feedbackLines = feedback != null && Util.getMillis() < feedbackUntil
                ? font.split(feedback, Math.max(1, width - 2 * PANEL_PADDING)) : List.of();
        drawControls(graphics, feedbackLines.size());
        if (!feedbackLines.isEmpty()) {
            int y = height - PANEL_PADDING - feedbackLines.size() * (font.lineHeight + 2);
            for (var line : feedbackLines) {
                int x = (width - font.width(line)) / 2;
                graphics.fill(x - 4, y - 2, x + font.width(line) + 4, y + font.lineHeight + 2, 0xC0000000);
                graphics.drawString(font, line, x, y, 0xFFFFFF);
                y += font.lineHeight + 2;
            }
        }
        Component tooltip = null;
        for (int index = 0, slot = 0; index < available.length; index++) {
            if (!shown(index)) continue;
            int x = iconLeft(slot);
            int y = iconTop(slot++);
            if (index == selected) {
                graphics.renderOutline(x, y, ICON_SIZE, ICON_SIZE, 0xFFFFFFFF);
            }
            drawOccupant(graphics, index, x, y, ICON_SIZE, ICON_SIZE);
            if (insideIcon(mouseX, mouseY, x, y)) {
                tooltip = index == 0 ? CHECK : AvailableHouseSelectPacketS2C.getType(index).getDescription();
            }
        }

        BlockPos pos = overRegion(mouseX, mouseY) || overTray(mouseX, mouseY) ? null : pick(mouseX, mouseY);
        updatePreview(pos);
        updateSurfaceFade(pos);
        if (tooltip != null) graphics.renderTooltip(font, tooltip, mouseX, mouseY);
        else if (pos != null && (!pickingThroughWall || canInspectThroughWall(pos))) {
            Component status = roomStatus(pos);
            if (status != null) graphics.renderTooltip(font, status, mouseX, mouseY);
        }

    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button != 0) return button == 2 || super.mouseClicked(x, y, button);
        if (looking) {
            x = width / 2;
            y = height / 2;
        }
        if (overRegion(x, y)) return true;
        if (overTray(x, y)) {
            for (int index = 0, slot = 0; index < available.length; index++) {
                if (!shown(index)) continue;
                int iconX = iconLeft(slot);
                int iconY = iconTop(slot++);
                if (insideIcon(x, y, iconX, iconY)) {
                    selected = index;
                    break;
                }
            }
        } else {
            BlockPos pos = pick(x, y);
            if (pos != null && shown(selected)) {
                if (pickingThroughWall) {
                    updatePreview(pos);
                    if (!canInspectThroughWall(pos)) return true;
                }
                if (selected == 0) startRoomQuery(pos);
                HouseSelectPacketC2S.sendToServer(selected, pos);
            }
        }
        return true;
    }

    private void setLooking(boolean enabled) {
        if (looking == enabled) return;
        looking = enabled;
        previousMouseX = Double.NaN;
        GLFW.glfwSetInputMode(minecraft.getWindow().getWindow(), GLFW.GLFW_CURSOR,
                enabled ? GLFW.GLFW_CURSOR_DISABLED : GLFW.GLFW_CURSOR_NORMAL);
    }

    @Override
    public void mouseMoved(double x, double y) {
        if (!looking) return;
        double dx = x - previousMouseX;
        double dy = y - previousMouseY;
        previousMouseX = x;
        previousMouseY = y;
        if (Double.isNaN(dx) || GLFW.glfwGetMouseButton(minecraft.getWindow().getWindow(), GLFW.GLFW_MOUSE_BUTTON_MIDDLE) == GLFW.GLFW_PRESS)
            return;
        Vec3 eye = cameraInputPosition();
        double sensitivity = minecraft.options.sensitivity().get() * 0.6 + 0.2;
        double degrees = sensitivity * sensitivity * sensitivity * 8.0 * 0.15;
        var window = minecraft.getWindow();
        yaw = Mth.wrapDegrees(yaw + (float) (dx * window.getScreenWidth() / width * degrees));
        double vertical = dy * window.getScreenHeight() / height * degrees;
        pitch = Mth.clamp(pitch + (float) (minecraft.options.invertYMouse().get() ? -vertical : vertical), -90, 90);
        setCameraPosition(eye);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (button == 2) {
            double scale = distance / Math.max(1, height);
            pan(dy * scale, -dx * scale, 0.0);
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    private void moveCamera(double deltaSeconds) {
        long window = minecraft.getWindow().getWindow();
        int orbit = keyAxis(window, InputConstants.KEY_E, InputConstants.KEY_Q);
        if (orbit != 0) {
            this.yaw = Mth.wrapDegrees(yaw + (float) (ORBIT_SPEED * orbit * deltaSeconds));
        }

        int advance = keyAxis(window, InputConstants.KEY_W, InputConstants.KEY_S);
        int strafe = keyAxis(window, InputConstants.KEY_D, InputConstants.KEY_A);
        int rise = (InputConstants.isKeyDown(window, GLFW.GLFW_KEY_SPACE) ? 1 : 0) - (hasShiftDown() ? 1 : 0);
        if (advance == 0 && strafe == 0 && rise == 0) return;

        double travel = distance * MOVE_SPEED * deltaSeconds;
        double step = travel / Math.max(1.0, Math.hypot(advance, strafe));
        pan(advance * step, strafe * step, rise * travel);
    }

    private static int keyAxis(long window, int positive, int negative) {
        return (InputConstants.isKeyDown(window, positive) ? 1 : 0)
                - (InputConstants.isKeyDown(window, negative) ? 1 : 0);
    }

    private void pan(double advance, double strafe, double rise) {
        Vec3 forward = Vec3.directionFromRotation(0, yaw);
        moveFocus(forward.x * advance - forward.z * strafe, rise, forward.z * advance + forward.x * strafe);
    }

    private void moveFocus(double dx, double dy, double dz) {
        Vec3 eye = cameraInputPosition();
        setCameraPosition(HouseCameraBounds.move(level, minecraft.player.getEyePosition(), eye, eye.add(dx, dy, dz)));
    }

    private Vec3 cameraInputPosition() {
        return HouseCameraBounds.move(level, minecraft.player.getEyePosition(), lastCameraPosition, cameraView().position());
    }

    private void setCameraPosition(Vec3 position) {
        Vec3 focus = position.add(Vec3.directionFromRotation(pitch, yaw).scale(distance));
        focusX = focus.x;
        focusY = focus.y;
        focusZ = focus.z;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double vertical) {
        if (looking) {
            mouseX = width / 2;
            mouseY = height / 2;
        }
        if (vertical == 0 || minecraft.player == null) return false;
        double next = Mth.clamp(distance * Math.pow(0.85, vertical), 3.0, 48.0);
        if (frame != null && next < distance && !overTray(mouseX, mouseY)) {
            float x = (float) (mouseX * 2.0 / width - 1.0);
            float y = (float) (1.0 - mouseY * 2.0 / height);
            Vec3 near = frame.unproject(x, y, -1.0F);
            Vec3 far = frame.unproject(x, y, 1.0F);
            if (far.y < near.y) {
                double t = (focusY - near.y) / (far.y - near.y);
                if (t >= 0 && t <= 1) {
                    Vec3 anchor = near.lerp(far, t);
                    double fraction = 1.0 - next / distance;
                    moveFocus((anchor.x - focusX) * fraction, 0.0, (anchor.z - focusZ) * fraction);
                }
            }
        }
        Vec3 eye = cameraInputPosition();
        Vec3 target = eye.add(Vec3.directionFromRotation(pitch, yaw).scale(distance - next));
        distance = next;
        setCameraPosition(HouseCameraBounds.move(level, minecraft.player.getEyePosition(), eye, target));
        return true;
    }

    public static void open(Minecraft minecraft) {
        if (minecraft.player != null && minecraft.level != null && minecraft.getCameraEntity() == minecraft.player) {
            minecraft.setScreen(new HouseSelectionScreen(minecraft.level, minecraft.player.position(), minecraft.player.getYRot()));
        }
    }

    public static void showFeedback(Component message) {
        if (Minecraft.getInstance().screen instanceof HouseSelectionScreen screen) {
            screen.feedback = message;
            screen.feedbackUntil = Util.getMillis() + FEEDBACK_DURATION_MS;
        }
    }

    public static void handlePacket(boolean[] choices, List<RoomMarker> markers) {
        if (!(Minecraft.getInstance().screen instanceof HouseSelectionScreen screen)) return;
        screen.available = choices;
        screen.rooms = markers;
        if (!screen.shown(screen.selected)) screen.selected = 0;
        screen.sharedRooms.clear();
        Set<BlockPos> seen = new ObjectOpenHashSet<>();
        for (RoomMarker marker : markers) {
            if (!seen.add(marker.center())) screen.sharedRooms.add(marker.center());
        }
    }

    public static void renderWorld(Minecraft minecraft, Camera camera, Matrix4f projection, Matrix4f view, PoseStack poseStack, float partialTick) {
        Vec3 position = camera.getPosition();
        if (minecraft.screen instanceof HouseSelectionScreen screen && minecraft.player != null) {
            Vec3 playerEye = minecraft.player.getEyePosition(partialTick);
            screen.frame = new CameraFrame(position, playerEye, new Matrix4f(projection).mul(view).invert());
            HouseCameraBounds.render(minecraft, playerEye, position, poseStack);
            screen.renderRegionBoundary(minecraft, position, poseStack);
            screen.renderQueryCubes(minecraft, position, poseStack);
        }
        HouseOcclusion.render(minecraft, position, poseStack, partialTick);
    }

    private void renderRegionBoundary(Minecraft minecraft, Vec3 camera, PoseStack poses) {
        float minX = (float) (cameraRegion.x() * 16 - camera.x);
        float minZ = (float) (cameraRegion.z() * 16 - camera.z);
        float maxX = minX + REGION_BLOCK_SIZE;
        float maxZ = minZ + REGION_BLOCK_SIZE;
        float bottom = (float) (level.getMinBuildHeight() - camera.y);
        float top = (float) (level.getMaxBuildHeight() - camera.y);

        var buffers = minecraft.renderBuffers().bufferSource();
        var layer = ModRenderTypes.NPC_REGION_BOUNDARY;
        var vertices = buffers.getBuffer(layer);
        Matrix4f pose = poses.last().pose();
        drawBoundaryWall(vertices, pose, minX, minZ, minX, maxZ, bottom, top, Math.abs(minX));
        drawBoundaryWall(vertices, pose, maxX, maxZ, maxX, minZ, bottom, top, Math.abs(maxX));
        drawBoundaryWall(vertices, pose, maxX, minZ, minX, minZ, bottom, top, Math.abs(minZ));
        drawBoundaryWall(vertices, pose, minX, maxZ, maxX, maxZ, bottom, top, Math.abs(maxZ));
        buffers.endBatch(layer);
    }

    private static void drawBoundaryWall(VertexConsumer vertices, Matrix4f pose,
                                         float x1, float z1, float x2, float z2, float bottom, float top, float distance) {
        float proximity = 1.0F - Mth.clamp(distance / (REGION_BLOCK_SIZE / 2.0F), 0.0F, 1.0F);
        int alpha = Math.round(Mth.lerp(proximity * proximity, 21.0F, 72.0F));
        vertices.vertex(pose, x1, bottom, z1).color(153, 255, 70, alpha).endVertex();
        vertices.vertex(pose, x2, bottom, z2).color(153, 255, 70, alpha).endVertex();
        vertices.vertex(pose, x2, top, z2).color(153, 255, 70, alpha).endVertex();
        vertices.vertex(pose, x1, top, z1).color(153, 255, 70, alpha).endVertex();
    }

    private SceneCamera.View cameraView() {
        return SceneCamera.View.lookingAt(new Vec3(focusX, focusY, focusZ), yaw, pitch, distance);
    }

    private @Nullable BlockPos pick(double mouseX, double mouseY) {
        pickingThroughWall = false;
        if (frame == null || minecraft == null || minecraft.player == null || !SceneCamera.isSettled(camera))
            return null;
        float x = (float) (mouseX * 2.0 / width - 1.0);
        float y = (float) (1.0 - mouseY * 2.0 / height);
        Vec3 near = frame.unproject(x, y, -1.0F);
        Vec3 ray = frame.unproject(x, y, 1.0F).subtract(near).normalize();
        surface = level.clip(new ClipContext(frame.position(), frame.position().add(ray.scale(MAX_SELECTION_DISTANCE)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, minecraft.player));
        if (surface.getType() != HitResult.Type.BLOCK) return null;

        BlockPos wall = surface.getBlockPos();
        Direction face = surface.getDirection();
        BlockPos visible = findRoomFloor(wall.relative(face));
        if (face == Direction.DOWN || !HouseOcclusion.canCutAway(level, wall)) return visible;

        BlockPos inside = findRoomFloor(wall.relative(face.getOpposite()));
        if (inside == null) return visible;
        // 屋檐下也有顶盖，只有外侧确实封闭时才优先选择近侧房间。
        if (visible != null && isEnclosed(visible)) return visible;
        pickingThroughWall = true;
        return inside;
    }

    private boolean isEnclosed(BlockPos pos) {
        if (roomInterior.contains(pos) && level.getGameTime() < lastPreview + PREVIEW_REFRESH)
            return true;
        if (!pos.equals(checkedFloor) || level.getGameTime() >= nextFloorCheck) {
            checkedFloor = pos;
            floorEnclosed = HouseValidater.scan(level, pos, null).hasBounds();
            nextFloorCheck = level.getGameTime() + PREVIEW_REFRESH;
        }
        return floorEnclosed;
    }

    private @Nullable BlockPos findRoomFloor(BlockPos pos) {
        int low = Math.max(level.getMinBuildHeight() + 1, Mth.floor(frame.playerEye().y) - 16);
        if (pos.getY() < low || !LibUtils.hasChunkAt(level, pos) || !level.getBlockState(pos).isAir()
                || level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) <= pos.getY()) {
            return null;
        }
        while (pos.getY() > low && level.getBlockState(pos.below()).isAir()) pos = pos.below();
        BlockPos below = pos.below();
        return !level.getBlockState(below).getCollisionShape(level, below).isEmpty()
                && frame.playerEye().distanceToSqr(Vec3.atCenterOf(pos)) <= MAX_SELECTION_DISTANCE * MAX_SELECTION_DISTANCE ? pos : null;
    }

    private boolean canInspectThroughWall(BlockPos pos) {
        return pos.equals(hovered) && preview != null && preview.hasBounds() && roomInterior.contains(pos)
                && (preview.isValid() || preview.fixtures().door() != null)
                && surface != null && surface.getType() == HitResult.Type.BLOCK && surface.getDirection() != Direction.DOWN
                && HouseOcclusion.canCutAway(level, surface.getBlockPos())
                && roomInterior.contains(surface.getBlockPos().relative(surface.getDirection().getOpposite()));
    }

    private BlockHitResult findMarkerObstruction(Vec3 target) {
        return level.clip(new ClipContext(frame.position(), target,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, minecraft.player) {
            @Override
            public VoxelShape getBlockShape(BlockState state, BlockGetter getter, BlockPos pos) {
                return HouseOcclusion.isCurrentCutaway(level, pos) ? Shapes.empty() : super.getBlockShape(state, getter, pos);
            }
        });
    }

    private @Nullable Component roomStatus(BlockPos pos) {
        for (RoomMarker marker : rooms) {
            if (marker.contains(pos)) return null;
        }
        return preview == null ? null : preview.message();
    }

    private void startRoomQuery(BlockPos origin) {
        List<QueryMarker> markers = new ArrayList<>();
        HouseValidater.Result result = HouseValidater.scan(level, origin, interior -> {
            for (BlockPos pos : interior) {
                if (level.getBlockState(pos).isAir())
                    markers.add(new QueryMarker(pos, ItemStack.EMPTY));
            }
        });
        if (result.fixtures() != null) {
            var fixtures = result.fixtures();
            Set<BlockPos> positions = new LinkedHashSet<>();
            positions.add(fixtures.light());
            positions.add(fixtures.table());
            positions.add(fixtures.chair());
            positions.add(fixtures.door());
            positions.remove(null);
            for (BlockPos pos : positions) {
                ItemStack item = new ItemStack(level.getBlockState(pos).getBlock());
                if (!item.isEmpty()) markers.add(new QueryMarker(pos, item));
            }
        }
        queryMarkers = markers;
        queryOrigin = origin;
        queryStarted = Util.getMillis();
    }

    private void renderQueryCubes(Minecraft minecraft, Vec3 camera, PoseStack poses) {
        long elapsed = Util.getMillis() - queryStarted;
        if (queryMarkers.isEmpty() || elapsed >= QUERY_DURATION_MS) return;

        var buffers = minecraft.renderBuffers().bufferSource();
        var lines = buffers.getBuffer(ModRenderTypes.HOUSE_QUERY_LINES);
        double size = QUERY_CUBE_HALF_SIZE;
        for (QueryMarker marker : queryMarkers) {
            if (!marker.icon().isEmpty()) continue;
            double age = queryMarkerAge(marker, elapsed);
            if (age < 0) continue;
            float alpha = (float) (0.8 * Math.min(Mth.clamp(age / 150.0, 0, 1),
                    Mth.clamp((QUERY_DURATION_MS - elapsed) / 500.0, 0, 1)));
            Vec3 center = Vec3.atCenterOf(marker.pos()).subtract(camera);
            AABB box = new AABB(center.x - size, center.y - size, center.z - size,
                    center.x + size, center.y + size, center.z + size);
            LevelRenderer.renderLineBox(poses, lines, box, 0.45F, 0.89F, 0.77F, alpha);
        }
        buffers.endBatch(ModRenderTypes.HOUSE_QUERY_LINES);
    }

    private void drawRoomQuery(GuiGraphics graphics) {
        long elapsed = Util.getMillis() - queryStarted;
        if (frame == null || queryMarkers.isEmpty() || elapsed >= QUERY_DURATION_MS) return;
        Matrix4f projection = new Matrix4f(frame.inverse()).invert();
        for (QueryMarker marker : queryMarkers) {
            if (marker.icon().isEmpty()) continue;
            double age = queryMarkerAge(marker, elapsed);
            if (age < 0) continue;

            Vec3 anchor = Vec3.atCenterOf(marker.pos()).add(0, 0.7 + Math.sin(age * 0.006) * 0.12, 0);
            Vec3 relative = anchor.subtract(frame.position());
            Vector4f clip = projection.transform(new Vector4f((float) relative.x, (float) relative.y, (float) relative.z, 1));
            if (clip.w <= 0 || Math.abs(clip.z) > clip.w || Math.abs(clip.x) > clip.w || Math.abs(clip.y) > clip.w)
                continue;
            BlockHitResult obstruction = findMarkerObstruction(anchor);
            if (obstruction.getType() == HitResult.Type.BLOCK && !obstruction.getBlockPos().equals(marker.pos()))
                continue;
            int x = Math.round((1 + clip.x / clip.w) * width / 2);
            int y = Math.round((1 - clip.y / clip.w) * height / 2);
            RenderSystem.enableBlend();
            QUERY_ITEM_BACKPLATE.setPos(x - QUERY_ITEM_BACKPLATE.getW() / 2, y - QUERY_ITEM_BACKPLATE.getH() / 2).render(graphics);
            RenderSystem.disableBlend();
            graphics.renderItem(marker.icon(), x - 8, y - 8);
        }
    }

    private double queryMarkerAge(QueryMarker marker, long elapsed) {
        return elapsed - Math.min(600, Math.sqrt(marker.pos().distSqr(queryOrigin)) * 55);
    }

    private void updatePreview(@Nullable BlockPos pos) {
        if (pos == null) {
            hovered = null;
            preview = null;
            return;
        }

        long now = level.getGameTime();
        if (pos.equals(hovered) && now < lastPreview + PREVIEW_REFRESH) return;
        if (roomInterior.contains(pos) && preview != null && preview.hasBounds() && now < lastPreview + PREVIEW_REFRESH) {
            hovered = pos;
            return;
        }
        if (!pos.equals(hovered) && now < nextPreview) {
            hovered = null;
            preview = null;
            return;
        }
        hovered = pos;
        roomInterior = Set.of();
        preview = HouseValidater.scan(level, pos, interior -> roomInterior = interior);
        lastPreview = now;
        nextPreview = now + PREVIEW_INTERVAL;
    }

    private void updateSurfaceFade(@Nullable BlockPos pos) {
        if (pos == null || !canInspectThroughWall(pos)) {
            HouseOcclusion.finish(level);
            fadedSurface = null;
            return;
        }
        if (fadedInterior == roomInterior && fadedSurface != null && fadedSurface.getDirection() == surface.getDirection()
                && fadedSurface.getBlockPos().equals(surface.getBlockPos())) return;
        HouseOcclusion.update(level, roomInterior, surface.getDirection(), surface.getBlockPos());
        fadedInterior = roomInterior;
        fadedSurface = surface;
    }

    private void requestHousing() {
        int minX = cameraRegion.x() * 16;
        int minZ = cameraRegion.z() * 16;
        Component bounds = Component.translatable("message.confluence.house_select.region_bounds",
                minX, minX + REGION_BLOCK_SIZE - 1, minZ, minZ + REGION_BLOCK_SIZE - 1);
        regionPanelWidth = Math.max(font.width(REGION), Math.min(font.width(bounds), width / 2 - PANEL_PADDING));
        regionLines = font.split(bounds, regionPanelWidth);
        OpenMenuPacketC2S.sendToServer(OpenMenuPacketC2S.HOUSE_SELECTION, ItemStack.EMPTY);
    }

    /// 宽于按钮或房旗的图标（如侍卫史莱姆的剑）按比例缩小，其余保持原始像素。
    private static void drawOccupant(GuiGraphics graphics, int slot, int x, int y, int w, int h) {
        GuiSprite icon = sprites[slot];
        if (icon.getW() <= w && icon.getH() <= h) {
            icon.setPos(x, y).renderAligned(graphics, w, h);
            return;
        }
        float scale = Math.min((w - 2.0F) / icon.getW(), (h - 2.0F) / icon.getH());
        graphics.pose().pushPose();
        graphics.pose().translate(x + (w - icon.getW() * scale) / 2, y + (h - icon.getH() * scale) / 2, 0);
        graphics.pose().scale(scale, scale, 1);
        icon.setPos(0, 0).render(graphics);
        graphics.pose().popPose();
    }

    private boolean shown(int index) {
        return index == 0 || available[index];
    }

    private int rowsPerColumn() {
        return Math.max(1, (height - trayTop() - 24) / ICON_SIZE);
    }

    private int visibleCount() {
        int count = 0;
        for (int i = 0; i < available.length; i++) if (shown(i)) count++;
        return Math.max(1, count);
    }

    private int trayLeft() {
        int columns = (visibleCount() + rowsPerColumn() - 1) / rowsPerColumn();
        return width - 3 * PANEL_PADDING - columns * ICON_SIZE;
    }

    private int iconTop(int slot) {
        return trayTop() + slot % rowsPerColumn() * ICON_SIZE;
    }

    private int iconLeft(int slot) {
        return width - 2 * PANEL_PADDING - (slot / rowsPerColumn() + 1) * ICON_SIZE;
    }

    private int trayBottom() {
        return trayTop() + PANEL_PADDING + Math.min(visibleCount(), rowsPerColumn()) * ICON_SIZE;
    }

    private boolean overTray(double x, double y) {
        return x >= trayLeft() && x < width - PANEL_PADDING && y >= trayTop() && y < trayBottom();
    }

    private int regionPanelBottom() {
        return PANEL_TOP + (regionLines.size() + 1) * (font.lineHeight + 2);
    }

    private int trayTop() {
        return regionPanelBottom() + PANEL_PADDING;
    }

    private boolean overRegion(double x, double y) {
        int right = width - PANEL_PADDING;
        return x >= right - regionPanelWidth - 3 && x < right + 3 && y >= PANEL_TOP - 2 && y < regionPanelBottom();
    }

    private void drawRegionPanel(GuiGraphics graphics) {
        int right = width - PANEL_PADDING;
        graphics.fill(right - regionPanelWidth - 3, PANEL_TOP - 2, right + 3, regionPanelBottom(), 0xB0182420);
        graphics.drawString(font, REGION, right - font.width(REGION), PANEL_TOP, 0xB5E5A1);
        int y = PANEL_TOP + font.lineHeight + 2;
        for (FormattedCharSequence line : regionLines) {
            graphics.drawString(font, line, right - font.width(line), y, 0xFFFFFF);
            y += font.lineHeight + 2;
        }
    }

    private static boolean insideIcon(double x, double y, int iconX, int iconY) {
        return x >= iconX && y >= iconY && x < iconX + ICON_SIZE && y < iconY + ICON_SIZE;
    }

    private void drawRoomMarkers(GuiGraphics graphics) {
        if (frame == null || rooms.isEmpty()) return;
        Matrix4f projection = new Matrix4f(frame.inverse()).invert();
        for (RoomMarker marker : rooms) {
            if (marker.slot() <= 0 || marker.slot() >= available.length) continue;
            Vec3 center = Vec3.atCenterOf(marker.center());
            if (frame.playerEye().distanceToSqr(center) > MAX_SELECTION_DISTANCE * MAX_SELECTION_DISTANCE)
                continue;
            Vec3 relative = center.subtract(frame.position());
            Vector4f clip = projection.transform(new Vector4f((float) relative.x, (float) relative.y, (float) relative.z, 1));
            if (clip.w <= 0 || Math.abs(clip.z) > clip.w || Math.abs(clip.x) > clip.w || Math.abs(clip.y) > clip.w)
                continue;
            BlockHitResult obstruction = findMarkerObstruction(center);
            if (obstruction.getType() == HitResult.Type.BLOCK) {
                BlockPos wall = obstruction.getBlockPos();
                if (!HouseOcclusion.canCutAway(level, wall)
                        || !marker.contains(wall.relative(obstruction.getDirection().getOpposite())))
                    continue;
            }
            int x = Math.round((1 + clip.x / clip.w) * width / 2) - 10;
            int y = Math.round((1 - clip.y / clip.w) * height / 2) - 29;
            if (sharedRooms.contains(marker.center())) {
                x += marker.slot() < AvailableHouseSelectPacketS2C.PET_OFFSET ? -11 : 11;
            }
            HOUSE_FLAG.setPos(x, y).render(graphics);
            graphics.fill(x + 4, y + 5, x + 17, y + 21, 0xFF64C653);
            drawOccupant(graphics, marker.slot(), x, y + 2, 20, 22);
        }
    }

    private void drawControls(GuiGraphics graphics, int feedbackLineCount) {
        int maxWidth = Math.max(1, width - 2 * PANEL_PADDING);
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (Component hint : List.of(CURSOR_HINT, LOOK_HINT, PAN_HINT, HEIGHT_HINT, ORBIT_HINT, ZOOM_HINT,
                selected == 0 ? CHECK_HINT : ASSIGN_HINT, EXIT_HINT)) {
            lines.addAll(font.split(hint, maxWidth));
        }

        int x = PANEL_PADDING;
        int lineHeight = font.lineHeight + 2;
        int y = height - PANEL_PADDING - (lines.size() + feedbackLineCount) * lineHeight;
        if (feedbackLineCount > 0) y -= PANEL_PADDING;
        for (var line : lines) {
            graphics.fill(x - 2, y - 1, x + font.width(line) + 2, y + font.lineHeight + 1, 0x90000000);
            graphics.drawString(font, line, x, y, 0xFFFFFF);
            y += lineHeight;
        }
    }

    private record QueryMarker(BlockPos pos, ItemStack icon) {}

    private record CameraFrame(Vec3 position, Vec3 playerEye, Matrix4f inverse) {
        Vec3 unproject(float x, float y, float depth) {
            Vector4f vertex = inverse.transform(new Vector4f(x, y, depth, 1.0F));
            return position.add(vertex.x / vertex.w, vertex.y / vertex.w, vertex.z / vertex.w);
        }
    }
}
