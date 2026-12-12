package org.confluence.mod.api.event.bestiary;

import net.minecraftforge.eventbus.api.Event;
import org.confluence.mod.client.handler.bestiary.ClientBestiary;
import org.confluence.mod.common.init.ModTags;

/**
 * 客户端图鉴检查当前条目能否使用旗帜时触发。界面刷新可能重复查询。
 */
public class CheckBannerAvailableEvent extends Event {
    private final ClientBestiary.Entry entry;
    private final boolean originalAvailalbe;
    private boolean available;

    public CheckBannerAvailableEvent(ClientBestiary.Entry entry) {
        this.entry = entry;
        this.originalAvailalbe = this.available = entry.isCompleted() &&
                !entry.type.is(ModTags.EntityTypes.ENEMY_BANNER_BLACKLIST) &&
                entry.type.is(ModTags.EntityTypes.ENEMY_BANNER_WHITELIST);
    }

    public ClientBestiary.Entry getEntry() {
        return entry;
    }

    public boolean isOriginalAvailable() {
        return originalAvailalbe;
    }

    public boolean isAvailable() {
        return available;
    }

    /** 指定当前图鉴条目是否有可用的旗帜。 */
    public void setAvailable(boolean available) {
        this.available = available;
    }
}
