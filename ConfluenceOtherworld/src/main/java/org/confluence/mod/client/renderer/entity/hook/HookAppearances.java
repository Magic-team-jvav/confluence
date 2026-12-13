package org.confluence.mod.client.renderer.entity.hook;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.model.ChainModelRegister;
import org.confluence.mod.common.entity.hook.AbstractHookEntity;
import org.confluence.mod.common.entity.hook.DualHookEntity;
import org.confluence.mod.common.entity.hook.LunarHookEntity;
import org.confluence.mod.common.entity.hook.MimicHookEntity;
import org.confluence.mod.common.init.block.DecorativeBlocks;
import org.jetbrains.annotations.Nullable;

/// 钩爪头部的外观表：geo 模型 + 头部贴图 + 链条样式，全部按实体类型（含变体）一一对应。
///
/// `base_hook`（抓钩与七种宝石钩）没有 geo 模型，仍由 `BaseHookRenderer` + 手写 `BaseHookModel` 负责，
/// 这里返回 null。
public final class HookAppearances {
    /// 一个钩爪的完整外观。
    ///
    /// @param model      头部 geo 模型（`geo/entity/hook/<name>.geo.json`）
    /// @param texture    头部贴图（`textures/entity/hook/<name>.png`）
    /// @param chainModel 链条模型（`models/chain/<name>.json`），与 `chainBlock` 二选一
    /// @param chainBlock 锁链方块（宝石链 / 骨链 / 丝链 / 原版锁链），与 `chainModel` 二选一
    public record Appearance(ResourceLocation model, ResourceLocation texture,
                             @Nullable ResourceLocation chainModel, @Nullable BlockState chainBlock) {
    }

    private HookAppearances() {
    }

    public static @Nullable Appearance resolve(AbstractHookEntity entity) {
        if (entity instanceof DualHookEntity dual) {
            return switch (dual.getVariant()) {
                case RED -> new Appearance(geo("dual_hook"), texture("dual_hook_red"), ChainModelRegister.location("dual_hook_chain_red"), null);
                case BLUE -> new Appearance(geo("dual_hook"), texture("dual_hook_blue"), ChainModelRegister.location("dual_hook_chain_blue"), null);
            };
        }
        if (entity instanceof MimicHookEntity mimic) {
            return switch (mimic.getVariant()) {
                case ILLUMINANT -> chainHook("illuminant_hook");
                case WORM -> chainHook("worm_hook");
                case TENDON -> chainHook("tendon_hook");
            };
        }
        if (entity instanceof LunarHookEntity lunar) {
            return switch (lunar.getVariant()) {
                case NEBULA -> chainHook("lunar_hook_nebula", "lunar_hook_chain_nebula");
                case SOLAR -> chainHook("lunar_hook_solar", "lunar_hook_chain_solar");
                case STARDUST -> chainHook("lunar_hook_stardust", "lunar_hook_chain_stardust");
                case VORTEX -> chainHook("lunar_hook_vortex", "lunar_hook_chain_vortex");
            };
        }

        String path = EntityType.getKey(entity.getType()).getPath();
        if (path.equals("base_hook")) return null;
        if (path.equals("bat_hook")) {
            /// 蝙蝠钩没有专属链条贴图，沿用原版锁链方块。
            return new Appearance(geo("bat_hook"), texture("bat_hook"), null, Blocks.CHAIN.defaultBlockState());
        }
        if (path.equals("candy_cane_hook")) {
            return new Appearance(geo("candycane_hook"), texture("candycane_hook_head"), ChainModelRegister.location("candycane_hook_chain"), null);
        }
        if (path.equals("hook_of_dissonance")) {
            return new Appearance(geo("hoof_of_dissonance"), texture("hoof_of_dissonance"), ChainModelRegister.location("dissonance_hook_chain"), null);
        }
        if (path.equals("skeletron_hand_hook")) {
            return new Appearance(geo("skeleton_hand"), texture("skeleton_hand"), null, DecorativeBlocks.BONE_CHAIN.get().defaultBlockState());
        }
        if (path.equals("web_slinger")) {
            return new Appearance(geo("web_slinger"), texture("web_slinger"), null, DecorativeBlocks.SILK_CHAIN.get().defaultBlockState());
        }
        if (path.equals("anti_gravity_hook")) {
            return new Appearance(geo("anti_gravity_hook"), texture("anti_gravity_hook"), ChainModelRegister.location("antigravity_hook_chain"), null);
        }
        return chainHook(path);
    }

    /// 模型、贴图、链条都同名的常规钩爪。
    private static Appearance chainHook(String name) {
        return chainHook(name, name + "_chain");
    }

    /// 链条模型名与头部不同名的钩爪，如月球钩的 `lunar_hook_chain_nebula`。
    private static Appearance chainHook(String name, String chainModel) {
        return new Appearance(geo(name), texture(name), ChainModelRegister.location(chainModel), null);
    }

    private static ResourceLocation geo(String name) {
        return Confluence.asResource("geo/entity/hook/" + name + ".geo.json");
    }

    private static ResourceLocation texture(String name) {
        return Confluence.asResource("textures/entity/hook/" + name + ".png");
    }
}
