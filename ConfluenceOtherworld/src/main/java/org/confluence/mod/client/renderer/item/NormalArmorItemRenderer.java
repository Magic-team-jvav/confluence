package org.confluence.mod.client.renderer.item;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.attachment.ExtraInventory;
import org.confluence.mod.util.ClientUtils;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.specialty.DyeableGeoArmorRenderer;
import software.bernie.geckolib.util.Color;

import static org.confluence.lib.util.LibUtils.getSlotIndex;

public class NormalArmorItemRenderer<T extends Item & GeoItem> extends DyeableGeoArmorRenderer<T> {
    public NormalArmorItemRenderer(String path) {
        super(new DefaultedItemGeoModel<T>(Confluence.asResource(path)).withAltTexture(Confluence.asResource("armor/model/" + path.substring(path.lastIndexOf('/') + 1))));
    }

    @Override
    protected boolean isBoneDyeable(GeoBone bone) {
        return true;
    }

    @Override
    protected Color getColorForBone(GeoBone bone) {
        if (currentSlot != null && currentEntity instanceof AbstractClientPlayer player) {
            int argb = ClientUtils.getVanityDyeARGB(ExtraInventory.of(player), getSlotIndex(currentSlot), player);
            if (argb != -1) return new Color(argb);
        }
        return Color.WHITE;
    }

    @Override
    public ResourceLocation getTextureLocation(T animatable) {
        ResourceLocation original = super.getTextureLocation(animatable);
        if (currentSlot != null && currentEntity instanceof AbstractClientPlayer player) {
            if (!ExtraInventory.of(player).getVanityArmor(getSlotIndex(currentSlot), true).isEmpty()) {
                return ClientUtils.getGrayTexture(original);
            }
        }
        return original;
    }

    @Override
    public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {}
}
