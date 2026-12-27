package org.confluence.mod.client.gui.npc;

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
import org.confluence.mod.common.entity.npc.mood.NPCMood;
import org.confluence.mod.common.init.entity.NpcEntities;

public class AnglerDialogScreen extends NPCDialogScreen {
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

    public static void open(
            int entityId, NPCMood mood, State state, Item questFish, String levelName, int questCount, Component catchConditions
    ) {
        AnglerDialogScreen screen = new AnglerDialogScreen(entityId, state, questFish, levelName, questCount, catchConditions);
        screen.mood = mood;
        Minecraft.getInstance().setScreen(screen);
    }

    @Override
    protected void init() {
        if (minecraft == null || minecraft.level == null) return;
        Entity entity = minecraft.level.getEntity(entityId);
        if (entity instanceof BaseNPC npc) {
            showQuestText(npc, true);
            addRenderableWidget(Button.builder(Component.translatable("gui.confluence.quest"), b -> showQuestText(npc, false)).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.confluence.dialog"), b -> selectDialog(npc)).build());
            layoutDialog(npc);
        }
    }

    @Override
    protected void selectDialog(BaseNPC npc) {
        String key = ClientNPCDialogs.getRandomDialogKey(npc, mood, false, false, 0);
        if (key != null) dialogText = Component.translatable(key, levelName);
    }

    @Override
    protected Component headerStatus() {
        return questCountText;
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

    private void showQuestText(BaseNPC npc, boolean opening) {
        String prefix = anglerDialogPrefix(npc);
        boolean female = npc.getType() == NpcEntities.FEMALE_ANGLER.get();
        this.dialogText = switch (state) {
            case COMPLETED ->
                    female ? variedText(npc, prefix, "task_finished", 6) : Component.translatable(prefix + ".completed");
            case NO_QUEST -> Component.translatable(prefix + ".no_quest");
            case SHOW_HINT -> questHint();
            case WAKE_UP -> variedText(npc, prefix, "wakeup", 3);
            case TURNED_IN -> opening ? variedText(npc, prefix, "task_succeed", female ? 5 : 3)
                    : female ? variedText(npc, prefix, "task_finished", 6) : Component.translatable(prefix + ".completed");
        };
    }

    private Component variedText(BaseNPC npc, String prefix, String group, int count) {
        return Component.translatable(prefix + "." + group + "." + npc.getRandom1211().nextInt(count), levelName);
    }

    private Component questHint() {
        Component icon = Component.literal(String.valueOf(QUEST_ICON_PLACEHOLDER))
                .withStyle(style -> style.withFont(QUEST_ICON_FONT));
        Component fishName = Component.empty().append(icon).append(questFish.getHoverName());
        Component fish = Component.translatable("dialogs.confluence.angler.quest_fish", fishName);
        return Component.empty().append(fish).append("\n").append(catchConditions);
    }

    /// 两种渔夫共用任务界面，但人物语气使用各自的翻译前缀。
    private static String anglerDialogPrefix(BaseNPC npc) {
        return npc.getType() == NpcEntities.FEMALE_ANGLER.get()
                ? "dialogs.confluence.female_angler"
                : "dialogs.confluence.angler";
    }

    public enum State {
        COMPLETED,
        NO_QUEST,
        SHOW_HINT,
        WAKE_UP,
        TURNED_IN
    }
}
