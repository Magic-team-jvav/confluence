package org.confluence.mod.api.event.player;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.init.armor.ArmorSetBonusData;
import org.confluence.mod.common.init.armor.ArmorSetBonusKey;
import org.jetbrains.annotations.Nullable;

/**
 * 根据套装键查询玩家的套装效果。可替换本次结果，返回空值表示该套装没有效果。
 */
public class GetArmorSetBonusDataEvent extends PlayerEvent {
    private final ArmorSetBonusKey key;
    private final @Nullable ArmorSetBonusData originalData;
    private @Nullable ArmorSetBonusData neoData;

    public GetArmorSetBonusDataEvent(Player player, ArmorSetBonusKey key, @Nullable ArmorSetBonusData originalData) {
        super(player);
        this.key = key;
        this.originalData = originalData;
        this.neoData = originalData;
    }

    public ArmorSetBonusKey getKey() {
        return key;
    }

    public @Nullable ArmorSetBonusData getOriginalData() {
        return originalData;
    }

    /** 替换本次查询的套装加成。传入 {@code null} 可取消本次加成。 */
    public void setNeoData(@Nullable ArmorSetBonusData neoData) {
        this.neoData = neoData;
    }

    public @Nullable ArmorSetBonusData getNeoData() {
        return neoData;
    }
}
