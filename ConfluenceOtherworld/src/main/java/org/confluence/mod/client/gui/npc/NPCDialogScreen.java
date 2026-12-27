package org.confluence.mod.client.gui.npc;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.ModClientConfigs;
import org.confluence.mod.client.handler.ClientNPCDialogs;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.entity.npc.NurseNPC;
import org.confluence.mod.common.entity.npc.OldManNPC;
import org.confluence.mod.common.entity.npc.mood.NPCMood;
import org.confluence.mod.common.init.entity.NpcEntities;
import org.confluence.mod.network.c2s.NPCDialogSessionPacketC2S;
import org.confluence.mod.network.c2s.OpenNPCServicePacketC2S;
import org.confluence.mod.network.c2s.SummonSkeletronPacketC2S;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.List;


/// NPC 对话界面基类 —— 渲染对话文本、商店入口与对话刷新按钮，按 E 关闭。
public class NPCDialogScreen extends Screen {
    private static final ResourceLocation PANEL = ResourceLocation.withDefaultNamespace("popup/background");

    /// 对话框的最大宽度。
    private static final int PANEL_WIDTH = 388;
    /// 短台词使用的最小框高。
    private static final int PANEL_MIN_HEIGHT = 102;
    /// 台词末行与按钮上缘之间至少留出的距离。
    private static final int DIALOG_BUTTON_GAP = 10;
    /// 正文相邻两行之间额外留出的像素。面板高度随行距同步变化。
    private static final int DIALOG_LINE_GAP = 4;
    /// 窄窗口下对话框距屏幕左右边缘的最小距离。
    private static final int SCREEN_SIDE_MARGIN = 4;
    /// 对话框底部的基础留白上限。
    private static final int MAX_BOTTOM_MARGIN = 23;
    /// 小窗口下按屏幕高度缩减底部基础留白。
    private static final int BOTTOM_MARGIN_DIVISOR = 12;
    /// 额外上移屏幕高度的九分之一，数值越小越靠上。
    private static final int PANEL_LIFT_DIVISOR = 9;
    /// 头像 PNG 的画布边长，含透明留白。
    private static final int PORTRAIT_TEXTURE_SIZE = 112;
    /// 头像画布相对对话框左边缘的偏移。
    private static final int PORTRAIT_X_OFFSET = -3;
    /// 头像相对垂直居中位置的偏移，负数向上。
    private static final int PORTRAIT_Y_OFFSET = -4;
    /// 无头像时左侧文字留白，同时用于右侧文字留白。
    private static final int CONTENT_INSET = 14;
    /// 有头像时文字和按钮距对话框左边缘的距离。
    private static final int CONTENT_INSET_WITH_PORTRAIT = 102;
    /// 姓名和心情距对话框顶部的距离。
    private static final int HEADER_Y_OFFSET = 12;
    /// 标题行中姓名和状态之间，以及相邻状态之间的水平留白。
    private static final int HEADER_TEXT_GAP = 8;
    /// 第一行台词距对话框顶部的距离。
    private static final int DIALOG_TEXT_Y_OFFSET = 28;
    /// 按钮上缘距对话框底边的距离。
    private static final int BUTTON_ROW_BOTTOM_INSET = 32;
    /// 用于划分按钮宽度的区域右侧留白。
    private static final int BUTTON_AREA_RIGHT_INSET = 12;
    /// 相邻按钮之间的间距。
    private static final int BUTTON_GAP = 3;
    /// NPC 姓名使用的暖黄色。
    private static final int NAME_COLOR = 0xFFE7A1;
    /// 台词正文使用的白色。
    private static final int DIALOG_COLOR = 0xFFFFFF;
    /// 心情低于基准时使用的粉色。
    private static final int LOW_MOOD_COLOR = 0xFFA5BF;
    /// 心情等于基准时使用的浅粉色。
    private static final int NEUTRAL_MOOD_COLOR = 0xF6C7E0;
    /// 心情高于基准时使用的浅绿色。
    private static final int HIGH_MOOD_COLOR = 0xA6E4B0;
    /// NPC 心情的基准值。
    private static final int NEUTRAL_MOOD = 100;
    /// 向服务端续期对话会话的间隔，单位为刻。
    private static final int SESSION_REFRESH_TICKS = 20;
    /// 可维持对话的最大距离平方，对应八格。
    private static final double MAX_DIALOG_DISTANCE_SQUARED = 64.0D;

    protected final int entityId;
    protected final boolean canTrade;
    /// 打开对话时服务端下发的心情，本次交谈和商店共用。
    protected NPCMood mood = NPCMood.NONE;
    protected Component dialogText = Component.empty();
    private @Nullable ResourceLocation portrait;
    private boolean rescued;
    private boolean homeless;
    private int deaths;
    private int sessionTicks;
    private int panelOffsetX;
    private int panelOffsetY;
    private double dragStartX;
    private double dragStartY;
    private int dragStartOffsetX;
    private int dragStartOffsetY;
    private boolean draggingPanel;

    public NPCDialogScreen(int entityId) {
        this(entityId, false);
    }

    public NPCDialogScreen(int entityId, boolean canTrade) {
        super(Component.empty());
        this.entityId = entityId;
        this.canTrade = canTrade;
    }

    @Override
    public void tick() {
        super.tick();
        if (minecraft == null || minecraft.level == null || minecraft.player == null) return;
        if (
                !(minecraft.level.getEntity(entityId) instanceof BaseNPC npc)
                        || !npc.isAlive() || npc.hurtTime > 0
                        || minecraft.player.distanceToSqr(npc) > MAX_DIALOG_DISTANCE_SQUARED
        ) {
            onClose();
            return;
        }
        if (sessionTicks++ % SESSION_REFRESH_TICKS == 0) {
            NPCDialogSessionPacketC2S.send(entityId, true);
        }
    }

    @Override
    public void removed() {
        finishPanelDrag();
        super.removed();
        if (minecraft != null && minecraft.getConnection() != null) {
            NPCDialogSessionPacketC2S.send(entityId, false);
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {}

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int top = bottom() - panelHeight(dialogLines());
        if (
                button == GLFW.GLFW_MOUSE_BUTTON_LEFT && mouseX >= left()
                        && mouseX < right() && mouseY >= top
                        && mouseY < top + DIALOG_TEXT_Y_OFFSET
        ) {
            this.draggingPanel = true;
            this.dragStartX = mouseX;
            this.dragStartY = mouseY;
            this.dragStartOffsetX = panelOffsetX;
            this.dragStartOffsetY = panelOffsetY;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (!draggingPanel || button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
        }
        movePanel(dragStartOffsetX + (int) Math.round(mouseX - dragStartX),
                dragStartOffsetY + (int) Math.round(mouseY - dragStartY), panelHeight(dialogLines()));
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingPanel && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            finishPanelDrag();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (
                minecraft == null || minecraft.level == null
                        || !(minecraft.level.getEntity(entityId) instanceof BaseNPC npc)
        ) {
            return;
        }
        List<FormattedCharSequence> lines = dialogLines();
        int panelHeight = panelHeight(lines);
        movePanel(panelOffsetX, panelOffsetY, panelHeight);
        int top = bottom() - panelHeight;
        graphics.blitSprite(PANEL, left(), top, right() - left(), bottom() - top);
        if (portrait != null) {
            int portraitY = top + (bottom() - top - PORTRAIT_TEXTURE_SIZE) / 2 + PORTRAIT_Y_OFFSET;
            graphics.blit(portrait, left() + PORTRAIT_X_OFFSET, portraitY, 0, 0,
                    PORTRAIT_TEXTURE_SIZE, PORTRAIT_TEXTURE_SIZE, PORTRAIT_TEXTURE_SIZE, PORTRAIT_TEXTURE_SIZE);
        }
        int headerY = top + HEADER_Y_OFFSET;
        int nameRight = right() - CONTENT_INSET;
        boolean hoveringMood = false;
        if (mood.active()) {
            int moodValue = mood.getValue();
            Component moodText = Component.translatable("gui.confluence.mood.value", moodValue);
            int moodColor = moodValue < NEUTRAL_MOOD ? LOW_MOOD_COLOR : moodValue == NEUTRAL_MOOD ? NEUTRAL_MOOD_COLOR : HIGH_MOOD_COLOR;
            int moodX = nameRight - font.width(moodText);
            graphics.drawString(font, moodText, moodX, headerY, moodColor);
            hoveringMood = mouseX >= moodX && mouseX < nameRight && mouseY >= headerY && mouseY < headerY + font.lineHeight;
            nameRight = moodX - HEADER_TEXT_GAP;
        }
        Component status = headerStatus();
        int statusWidth = font.width(status);
        if (statusWidth > 0) {
            int statusX = nameRight - statusWidth;
            graphics.drawString(font, status, statusX, headerY, DIALOG_COLOR);
            nameRight = statusX - HEADER_TEXT_GAP;
        }
        int nameWidth = Math.max(0, nameRight - contentX());
        graphics.drawString(font, Language.getInstance().getVisualOrder(font.substrByWidth(npc.getDisplayName(), nameWidth)),
                contentX(), headerY, NAME_COLOR);
        int y = top + DIALOG_TEXT_Y_OFFSET;
        int textX = contentX();
        for (FormattedCharSequence line : lines) {
            renderDialogLine(graphics, line, textX, y);
            y += dialogLineStep();
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        if (hoveringMood && !mood.reasons().isEmpty()) {
            graphics.renderComponentTooltip(font, mood.reasons(), mouseX, mouseY);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (
                minecraft != null
                        && minecraft.options.keyInventory.isActiveAndMatches(InputConstants.getKey(keyCode, scanCode))
        ) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    public static void open(int entityId) {
        open(entityId, false);
    }

    public static void open(int entityId, boolean canTrade) {
        open(entityId, canTrade, false, false, 0, NPCMood.NONE);
    }

    public static void open(int entityId, boolean canTrade, boolean rescued, boolean homeless, int deaths, NPCMood mood) {
        Minecraft minecraft = Minecraft.getInstance();
        NPCDialogScreen screen;
        if (
                canTrade && minecraft.level != null
                        && minecraft.level.getEntity(entityId) instanceof BaseNPC npc
                        && npc.getType() == NpcEntities.GOBLIN_TINKERER.get()
        ) {
            screen = new GoblinTinkererDialogScreen(entityId);
        } else {
            screen = new NPCDialogScreen(entityId, canTrade);
        }
        screen.mood = mood;
        screen.rescued = rescued;
        screen.homeless = homeless;
        screen.deaths = deaths;
        minecraft.setScreen(screen);
    }

    @Override
    protected void init() {
        super.init();
        if (minecraft == null || minecraft.level == null) return;
        if (!(minecraft.level.getEntity(entityId) instanceof BaseNPC npc)) return;
        selectDialog(npc);
        if (npc instanceof OldManNPC oldMan && oldMan.canSummonSkeletron()) {
            addRenderableWidget(Button.builder(Component.translatable("dialogs.confluence.old_man.curse"), button -> {
                SummonSkeletronPacketC2S.sendToServer(entityId);
                onClose();
            }).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.confluence.dialog"), button -> selectDialog(npc)).build());
        } else if (npc.getType() == NpcEntities.LIAISON.get()) {
            addRenderableWidget(Button.builder(Component.translatable("gui.confluence.dialog"), button -> selectDialog(npc)).build());
            if (canTrade) {
                addRenderableWidget(Button.builder(Component.translatable("gui.confluence.shop"), button -> OpenNPCServicePacketC2S.sendToServer(entityId, OpenNPCServicePacketC2S.TRADE)).build());
            }
            addRenderableWidget(Button.builder(Component.translatable("gui.confluence.elite_raid.banner"), button -> {
                OpenNPCServicePacketC2S.sendToServer(entityId, OpenNPCServicePacketC2S.PLACE_BANNER);
                onClose();
            }).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.confluence.elite_raid.start"), button -> {
                OpenNPCServicePacketC2S.sendToServer(entityId, OpenNPCServicePacketC2S.START_RAID);
                onClose();
            }).build());
        } else if (npc instanceof NurseNPC) {
            addRenderableWidget(Button.builder(Component.translatable("gui.confluence.dialog"), button -> selectDialog(npc)).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.confluence.heal"), button -> OpenNPCServicePacketC2S.sendToServer(entityId, OpenNPCServicePacketC2S.HEAL)).build());
        } else if (canTrade) {
            addTradeButtons(npc);
        } else {
            addRenderableWidget(Button.builder(Component.translatable("gui.confluence.dialog"), button -> selectDialog(npc)).build());
        }
        layoutDialog(npc);
    }

    protected void selectDialog(BaseNPC npc) {
        String key = ClientNPCDialogs.getRandomDialogKey(npc, mood, rescued, homeless, deaths);
        this.rescued = false;
        if (key != null) this.dialogText = Component.translatable(key);
    }

    protected void addTradeButtons(BaseNPC npc) {
        addRenderableWidget(Button.builder(Component.translatable("gui.confluence.dialog"), button -> selectDialog(npc)).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.confluence.shop"), button -> OpenNPCServicePacketC2S.sendToServer(entityId, OpenNPCServicePacketC2S.TRADE)).build());
    }

    protected final void layoutDialog(BaseNPC npc) {
        String portraitName = BuiltInRegistries.ENTITY_TYPE.getKey(npc.getType()).getPath();
        if (
                npc.getType() == NpcEntities.ZOOLOGIST.get()
                        && ClientNPCDialogs.isZoologistTransformed(npc)
        ) {
            portraitName = "zoologist_beast";
        }
        ResourceLocation candidate = Confluence.asResource("textures/gui/npc/" + portraitName + ".png");
        this.portrait = minecraft.getResourceManager().getResource(candidate).isPresent() ? candidate : null;
        addRenderableWidget(Button.builder(Component.translatable("gui.confluence.dialog.leave"), button -> onClose()).build());
        layoutButtons();
        movePanel(ModClientConfigs.NPC_DIALOG_OFFSET_X.get(), ModClientConfigs.NPC_DIALOG_OFFSET_Y.get(), panelHeight(dialogLines()));
    }

    protected void renderDialogLine(GuiGraphics graphics, FormattedCharSequence line, int x, int y) {
        graphics.drawString(font, line, x, y, DIALOG_COLOR);
    }

    protected Component headerStatus() {
        return Component.empty();
    }

    private void layoutButtons() {
        List<Button> buttons = children().stream().filter(Button.class::isInstance).map(Button.class::cast).toList();
        int space = right() - contentX() - BUTTON_AREA_RIGHT_INSET;
        for (int i = 0; i < buttons.size(); i++) {
            Button button = buttons.get(i);
            button.setX(contentX() + i * space / buttons.size());
            button.setY(bottom() - BUTTON_ROW_BOTTOM_INSET);
            button.setWidth(space / buttons.size() - BUTTON_GAP);
        }
    }

    private int centeredLeft() {
        return Math.max(SCREEN_SIDE_MARGIN, (width - PANEL_WIDTH) / 2);
    }

    private int left() {
        return centeredLeft() + panelOffsetX;
    }

    private int right() {
        return width - centeredLeft() + panelOffsetX;
    }

    private int defaultBottom() {
        return height - Math.min(MAX_BOTTOM_MARGIN, height / BOTTOM_MARGIN_DIVISOR) - height / PANEL_LIFT_DIVISOR;
    }

    private int bottom() {
        return defaultBottom() + panelOffsetY;
    }

    private int contentX() {
        return left() + (portrait == null ? CONTENT_INSET : CONTENT_INSET_WITH_PORTRAIT);
    }

    private List<FormattedCharSequence> dialogLines() {
        return font.split(dialogText, right() - contentX() - CONTENT_INSET);
    }

    private int dialogLineStep() {
        return font.lineHeight + DIALOG_LINE_GAP;
    }

    private int panelHeight(List<FormattedCharSequence> lines) {
        int textHeight = lines.isEmpty() ? 0 : font.lineHeight + (lines.size() - 1) * dialogLineStep();
        return Math.max(PANEL_MIN_HEIGHT, DIALOG_TEXT_Y_OFFSET + textHeight + DIALOG_BUTTON_GAP + BUTTON_ROW_BOTTOM_INSET);
    }

    private void movePanel(int x, int y, int panelHeight) {
        int maxOffsetX = centeredLeft() - SCREEN_SIDE_MARGIN;
        int clampedX = Mth.clamp(x, -maxOffsetX, maxOffsetX);
        int maxOffsetY = height - defaultBottom();
        int minOffsetY = Math.min(maxOffsetY, panelHeight - defaultBottom());
        int clampedY = Mth.clamp(y, minOffsetY, maxOffsetY);
        if (panelOffsetX != clampedX || panelOffsetY != clampedY) {
            this.panelOffsetX = clampedX;
            this.panelOffsetY = clampedY;
            layoutButtons();
        }
    }

    private void finishPanelDrag() {
        if (!draggingPanel) return;
        this.draggingPanel = false;
        if (panelOffsetX == dragStartOffsetX && panelOffsetY == dragStartOffsetY) return;
        ModClientConfigs.NPC_DIALOG_OFFSET_X.set(panelOffsetX);
        ModClientConfigs.NPC_DIALOG_OFFSET_Y.set(panelOffsetY);
        ModClientConfigs.NPC_DIALOG_OFFSET_X.save();
    }
}
