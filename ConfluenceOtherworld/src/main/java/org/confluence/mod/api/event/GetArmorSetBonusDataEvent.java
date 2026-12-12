package org.confluence.mod.api.event;

import org.confluence.mod.common.init.armor.ArmorSetBonusData;
import org.confluence.mod.common.init.armor.ArmorSetBonusKey;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.event.PortEventHooks;
import org.mesdag.portlib.event.entity.player.PortPlayerEvent;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class GetArmorSetBonusDataEvent extends PortPlayerEvent<org.confluence.mod.api.event.player.GetArmorSetBonusDataEvent> {
    public GetArmorSetBonusDataEvent(org.confluence.mod.api.event.player.GetArmorSetBonusDataEvent e) {
        super(e);
    }

    public ArmorSetBonusKey getKey() {
        return e.getKey();
    }

    public @Nullable ArmorSetBonusData getOriginalData() {
        return e.getOriginalData();
    }

    public void setNeoData(@Nullable ArmorSetBonusData neoData) {
        e.setNeoData(neoData);
    }

    public @Nullable ArmorSetBonusData getNeoData() {
        return e.getNeoData();
    }

    static {
        PortEventHooks.register();
    }
}
