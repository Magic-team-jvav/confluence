package org.confluence.mod.client.model.entity;

import net.minecraft.resources.ResourceLocation;
import org.confluence.mod.Confluence;

public final class EntityTexturePaths {
    private static final String ROOT = "textures/entity/";

    private EntityTexturePaths() {}

    public static ResourceLocation resolve(ResourceLocation texture) {
        String path = texture.getPath();
        if (!Confluence.MODID.equals(texture.getNamespace()) || !path.startsWith(ROOT) || !path.endsWith(".png"))
            return texture;
        String name = path.substring(ROOT.length(), path.length() - ".png".length());
        String directory = switch (name) {
            case "anger_bones", "angler_fish", "angry_dandelion", "angry_nimbus", "angry_tumbler",
                 "antlion",
                 "antlion_charger", "antlion_larva", "antlion_swarmer", "arapaima",
                 "armored_skeleton", "armored_viking",
                 "base_bones", "basilisk", "big_anger_bones", "big_helmet_anger_bones",
                 "big_muscle_anger_bones",
                 "blood_crawler", "blood_feeder", "blood_jelly", "blood_mummy", "blood_tumors",
                 "blood_zombie", "bone_biter",
                 "bone_serpent", "bone_serpent_segment", "bone_serpent_tail", "brain_scrambler",
                 "cave_bat",
                 "chaos_elemental", "clinger", "clinger_segment", "corrupt_goldfish",
                 "corrupt_mimic", "corrupt_penguin",
                 "corruptor", "crimera", "crimson_mimic", "crystal_thresher", "cursed_skull",
                 "dark_caster", "dark_lamia",
                 "ragged_caster", "ragged_caster_open_coat", "necromancer", "necromancer_armored",
                 "diabolist", "diabolist_white", "librarian_skeleton",
                 "dark_mummy", "decayeder", "demon", "derpling", "desert_spirit", "devourer",
                 "devourer_segment",
                 "devourer_tail", "digger", "digger_segment", "digger_tail", "doctor_bones",
                 "dreamer_ghoul", "drippler",
                 "dungeon_spirit", "eater_of_souls", "evil_bunny", "face_monster", "fire_imp",
                 "flesh_reaver", "flying_fish",
                 "fungi_bulb", "fungi_bulb_segment", "fungo_fish", "gastropod", "ghost", "ghoul",
                 "giant_bat",
                 "giant_flying_fox", "giant_fungi_bulb", "giant_fungi_bulb_segment",
                 "giant_tortoise", "giant_worm",
                 "giant_worm_segment", "giant_worm_tail", "gigazapper", "gigazapper_af2", "gnome",
                 "golden_mimic",
                 "granite_elemental", "granite_golem", "gray_grunt", "hallowed_mimic", "harpy",
                 "hat_spore_zombie",
                 "hell_bat", "herpling", "hoplite", "hornet", "ice_bat", "ice_elemental",
                 "ice_golem", "ice_mimic",
                 "ice_tortoise", "icy_merman", "illuminant_bat", "jungle_bat", "jungle_mimic",
                 "lava_bat", "leech",
                 "leech_segment", "leech_tail", "light_lamia", "light_mummy", "little_hornet",
                 "man_eater",
                 "martian_engineer", "martian_officer", "martian_probe", "martian_probe_alert",
                 "martian_walker",
                 "meteor_head", "moss_hornet", "mummy", "nymph", "nymph_dark", "nymph_dark_blood",
                 "piranha",
                 "pirate_captain", "pirate_corsair", "pirate_crossbower", "pirate_deadeye",
                 "pirate_deckhand",
                 "pirate_parrot", "pirates_curse", "pixie", "possess_armor_void_vessel",
                 "possessed_armor", "ray_gunner",
                 "red_devil", "rock_golem", "rune_wizard", "sand_poacher", "scutlix",
                 "shadow_mimic", "short_bones", "slimer",
                 "snatcher", "snow_flinx", "spore_bat", "spore_skeleton", "spore_zombie",
                 "tainted_ghoul", "tesla_turret",
                 "the_bride", "the_groom", "tim", "tomb_crawler", "tomb_crawler_segment",
                 "tomb_crawler_tail",
                 "undead_viking", "unicorn", "vicious_goldfish", "vicious_penguin", "vile_ghoul",
                 "voodoo_demon",
                 "wandering_eye_fish", "water_bolt_mimic", "werewolf", "wither_bone_serpent",
                 "wither_bone_serpent_segment",
                 "wither_bone_serpent_tail", "wooden_mimic", "world_feeder", "world_feeder_segment",
                 "world_feeder_tail",
                 "wyvern", "zombie_merman" -> "monster";
            case "eye_of_cthulhu_gears_2", "servant_of_cthulhu", "the_hungry", "visual_neuron" ->
                    "boss";
            case "enemy_banner", "life_crystal_entity", "step_stool", "target_dummy", "waffle" ->
                    "model";
            case "goblin_warlock", "shadowflame_apparition" -> "goblin";
            case "bee_projectile", "blood_cloud_projectile", "blood_rain_projectile",
                 "bloody_spore",
                 "bone_thrown_knive_projectile", "crystal_vile_shard_projectile",
                 "demon_scythe_projectile",
                 "dungeon_demon_bone_projectile", "enchanted_sword_projectile", "forbidden_sign",
                 "frost_daggerfish_projectile", "hallow_star_projectile", "hurtnado_projectile",
                 "ice_blade_sword_projectile",
                 "lights_bane", "magic_dagger_projectile", "normal_boulder",
                 "rain_cloud_projectile", "rain_projectile",
                 "rolling_cactus_spike", "shuriken_projectile", "skull_projectile",
                 "spiky_ball_projectile",
                 "star_fury_projectile", "storm_spear_shot_projectile",
                 "super_spiky_ball_projectile",
                 "thrown_knive_projectile", "vilethron_projectile" -> "projectile";
            case "sand_shark", "shark" -> "shark";
            case "wall_creeper" -> "spider";
            case "windy_balloon" -> "windy_balloon";
            default -> "";
        };
        return directory.isEmpty() ? texture : texture.withPath(ROOT + directory + "/" + name + ".png");
    }
}
