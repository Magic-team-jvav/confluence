package org.confluence.mod.client.gui.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.handler.ClientNPCDialogs;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.init.entity.NpcEntities;

/// 渔夫对话界面 —— 任务按钮 + 对话按钮，无交易。
/// 三个状态: COMPLETED(今日已完成) / NO_QUEST(无可用任务) / SHOW_HINT(展示任务鱼提示)
/// CAN_SUBMIT 状态不经过此界面，AnglerNPC 直接处理。
public class AnglerDialogScreen extends NPCDialogScreen {
    public enum State {COMPLETED, NO_QUEST, SHOW_HINT, WAKE_UP}

    /// 透明字形为任务鱼物品图标预留行内宽度，使其参与台词换行。
    private static final ResourceLocation QUEST_ICON_FONT = Confluence.asResource("quest_fish_icon");
    private static final char QUEST_ICON_PLACEHOLDER = '\uE000';
    /// 图标相对鱼名文字向上的距离。
    private static final int QUEST_ICON_Y_OFFSET = -4;
    private static final int QUEST_COUNT_COLOR = 0xBBBBBB;

    private final State state;
    private final Component catchConditions;
    private final ItemStack questFish;
    private final String levelName;
    private final Component questCountText;

    public AnglerDialogScreen(int entityId, State state, Item questFish, String levelName, int questCount, Component catchConditions) {
        super(entityId);
        this.state = state;
        this.questFish = questFish.getDefaultInstance();
        this.levelName = levelName;
        this.catchConditions = catchConditions;
        this.questCountText = Component.translatable("gui.confluence.angler.quest_count", questCount)
                .withStyle(style -> style.withColor(QUEST_COUNT_COLOR));
    }

    @Override
    protected void init() {
        // 不调 super.init() —— 渔夫没有交易按钮
        Entity entity = minecraft.level.getEntity(entityId);
        if (entity instanceof BaseNPC npc) {
            initDialog(npc);
        }

        addRenderableWidget(Button.builder(Component.translatable("gui.confluence.quest"), b -> {
            showQuestText();
        }).build());

        // 对话按钮
        addRenderableWidget(Button.builder(Component.translatable("gui.confluence.dialog"), b -> {
            if (entity instanceof BaseNPC npc) {
                String key = ClientNPCDialogs.getRandomDialogKey(npc.getRandom1211(), npc.getType());
                if (key != null) {
                    dialogText = Component.translatable(key, levelName);
                }
            }
        }).build());
        if (entity instanceof BaseNPC npc) layoutDialog(npc);
    }

    private void initDialog(BaseNPC npc) {
        switch (state) {
            case COMPLETED -> {
                String key = ClientNPCDialogs.getRandomDialogKey(npc.getRandom1211(), npc.getType());
                dialogText = key != null ? Component.translatable(key, levelName) : Component.translatable("dialogs.confluence.angler.completed");
            }
            case NO_QUEST -> {
                String key = ClientNPCDialogs.getRandomDialogKey(npc.getRandom1211(), npc.getType());
                dialogText = key != null ? Component.translatable(key, levelName) : Component.translatable("dialogs.confluence.angler.no_quest");
            }
            case SHOW_HINT -> dialogText = questHint();
            case WAKE_UP ->
                    dialogText = Component.translatable(anglerDialogPrefix(npc) + ".wakeup." + npc.getRandom1211().nextInt(3));
        }
    }

    private void showQuestText() {
        switch (state) {
            case COMPLETED ->
                    dialogText = Component.translatable("dialogs.confluence.angler.completed");
            case NO_QUEST ->
                    dialogText = Component.translatable("dialogs.confluence.angler.no_quest");
            case SHOW_HINT -> dialogText = questHint();
            case WAKE_UP -> {
                Entity entity = minecraft.level.getEntity(entityId);
                if (entity instanceof BaseNPC npc) {
                    dialogText = Component.translatable(anglerDialogPrefix(npc) + ".wakeup." + npc.getRandom1211().nextInt(3));
                }
            }
        }
    }

    private Component questHint() {
        Component icon = Component.literal(String.valueOf(QUEST_ICON_PLACEHOLDER))
                .withStyle(style -> style.withFont(QUEST_ICON_FONT));
        Component fishName = Component.empty().append(icon).append(questFish.getHoverName());
        Component fish = Component.translatable("dialogs.confluence.angler.quest_fish", fishName);
        return Component.empty().append(fish).append("\n").append(catchConditions);
    }

    @Override
    protected Component headerStatus() {
        return questCountText;
    }

    /// 两种渔夫共用任务界面，但人物语气使用各自的翻译前缀。
    private static String anglerDialogPrefix(BaseNPC npc) {
        return npc.getType() == NpcEntities.FEMALE_ANGLER.get()
                ? "dialogs.confluence.female_angler"
                : "dialogs.confluence.angler";
    }

    @Override
    protected void renderDialogLine(GuiGraphics graphics, FormattedCharSequence line, int x, int y) {
        super.renderDialogLine(graphics, line, x, y);
        FormattedCharSequence beforeIcon = sink -> line.accept((index, style, codePoint) ->
                (codePoint != QUEST_ICON_PLACEHOLDER || !QUEST_ICON_FONT.equals(style.getFont()))
                        && sink.accept(index, style, codePoint));
        if (!beforeIcon.accept((index, style, codePoint) -> true)) {
            graphics.renderFakeItem(questFish, x + font.width(beforeIcon), y + QUEST_ICON_Y_OFFSET);
        }
    }

    public static void open(int entityId, State state, Item questFish, String levelName, int questCount, Component catchConditions) {
        Minecraft.getInstance().setScreen(new AnglerDialogScreen(entityId, state, questFish, levelName, questCount, catchConditions));
    }
}
