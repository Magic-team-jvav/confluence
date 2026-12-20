package org.confluence.mod.client.model.entity;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.confluence.mod.common.entity.monster.SnowCreeper;
import software.bernie.geckolib.animatable.GeoEntity;

public class CreatureModel<T extends Entity & GeoEntity> extends GeoNormalModel<T> {
    private static final String[] COLORS = {"black", "blue", "brown", "cyan", "gray", "green", "light_blue", "light_gray", "lime", "magenta", "pink", "purple", "red", "white", "yellow"};

    public CreatureModel(ResourceLocation id) {
        super(id, false);
    }

    private String variant(T entity) {
        if (path.getPath().equals("clown") && (entity.getUUID().getLeastSignificantBits() & 1) != 0)
            return "clown_classic";
        return path.getPath();
    }

    @Override
    public ResourceLocation getTextureResource(T entity) {
        String texture = switch (path.getPath()) {
            case "snowper" ->
                    entity instanceof SnowCreeper snow && snow.isFriendly() ? "monster/snowper/snowper" : "monster/snowper/snowper_bad";
            case "windy_balloon" ->
                    "windy_balloon/" + COLORS[Math.floorMod(entity.getUUID().hashCode(), COLORS.length)];
            default -> "monster/" + variant(entity);
        };
        return path.withPath("textures/entity/" + texture + ".png");
    }

    @Override
    public ResourceLocation getModelResource(T entity) {
        return path.withPath("geo/entity/" + variant(entity) + ".geo.json");
    }

    @Override
    public ResourceLocation getAnimationResource(T entity) {
        return path.withPath("animations/entity/" + variant(entity) + ".animation.json");
    }
}
