package org.confluence.mod.api.event;

import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.init.armor.ArmorSetBonusData;
import org.confluence.mod.common.init.armor.ArmorSetBonusKey;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class GetArmorSetBonusDataEvent extends PlayerEvent {
    private final org.confluence.mod.api.event.player.GetArmorSetBonusDataEvent e;

    public GetArmorSetBonusDataEvent(org.confluence.mod.api.event.player.GetArmorSetBonusDataEvent e) {
        super(e.getEntity());
        this.e = e;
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
        DeprecatedEventDispatch.register("player");
    }
}
