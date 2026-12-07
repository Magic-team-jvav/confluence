package org.confluence.mod;

import net.minecraft.resources.ResourceLocation;
import org.mesdag.portlib.config.PortConfigSpec;

import java.util.List;

public final class ModStartupConfigs {
    private static PortConfigSpec.BooleanValue PAINTS_REPLACE_TEXTURE;
    private static PortConfigSpec.ListValue<String> BANNED_MOD_FOR_PAINTS;
    private static PortConfigSpec.BooleanValue FORCE_ALLOW_WIP_ITEMS_DISPLAY_IN_CREATIVE_MODE_TAB;
    private static PortConfigSpec.BooleanValue BREWING_STAND_RECIPE;

    public static void register() {
        PortConfigSpec.Builder builder = PortConfigSpec.builder(Confluence.MODID);

        builder.push("Paints");
        PAINTS_REPLACE_TEXTURE = builder.define("paintsReplaceTexture", false);
        BANNED_MOD_FOR_PAINTS = builder.defineListAllowEmpty("bannedModForPaints", List.of(), () -> "modid", o -> o instanceof String s && ResourceLocation.isValidNamespace(s));
        builder.pop();

        FORCE_ALLOW_WIP_ITEMS_DISPLAY_IN_CREATIVE_MODE_TAB = builder.define("forceAllowWipItemsDisplayInCreativeModeTab", false);
        BREWING_STAND_RECIPE = builder.define("brewingStandRecipe", true);

        PortConfigSpec spec = builder.build();
        spec.load();
    }

    public static boolean paintsReplaceTexture() {
        return PAINTS_REPLACE_TEXTURE != null && PAINTS_REPLACE_TEXTURE.get();
    }

    public static List<? extends String> bannedModForPaints() {
        return BANNED_MOD_FOR_PAINTS == null ? List.of() : BANNED_MOD_FOR_PAINTS.get();
    }

    public static boolean forceAllowWipItemsDisplayInCreativeModeTab() {
        return FORCE_ALLOW_WIP_ITEMS_DISPLAY_IN_CREATIVE_MODE_TAB != null && FORCE_ALLOW_WIP_ITEMS_DISPLAY_IN_CREATIVE_MODE_TAB.get();
    }

    public static boolean brewingStandRecipe() {
        return BREWING_STAND_RECIPE == null || BREWING_STAND_RECIPE.get();
    }
}
