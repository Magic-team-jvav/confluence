package org.confluence.mod.client.renderer.entity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.entity.boss.DungeonGuardian;

/// 地牢守卫复用骷髅王头部资源，但没有独立手臂实体。
public class DungeonGuardianRenderer extends BossGeoRenderer<DungeonGuardian> {
    public DungeonGuardianRenderer(EntityRendererProvider.Context context) {
        super(context, Confluence.asResource("boss/skeletron"), true, 1.0F, 0.0F);
    }

}
