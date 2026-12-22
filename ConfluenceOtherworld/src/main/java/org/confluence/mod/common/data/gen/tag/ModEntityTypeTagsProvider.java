package org.confluence.mod.common.data.gen.tag;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.EntityTypeTagsProvider;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.confluence.lib.common.LibTags;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.init.ModTags;
import org.confluence.mod.common.init.entity.*;
import org.confluence.terra_curio.common.init.TCEntities;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

public class ModEntityTypeTagsProvider extends EntityTypeTagsProvider {
    public ModEntityTypeTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> provider, @Nullable ExistingFileHelper existingFileHelper) {
        super(output, provider, Confluence.MODID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        tag(ModTags.EntityTypes.EATER_RESISTED_PROJECTILES).add(
                ModEntities.BOMB_ENTITY.get(), ModEntities.BOUNCY_BOMB_ENTITY.get(), ModEntities.STICKY_BOMB_ENTITY.get(),
                ModEntities.SCARAB_BOMB_ENTITY.get(), ModEntities.BOMB_FISH_ENTITY.get(),
                ModEntities.GRENADE.get(), ModEntities.BOUNCY_GRENADE.get(), ModEntities.STICKY_GRENADE.get(), ModEntities.BEENADE.get(),
                ModEntities.DYNAMITE.get(), ModEntities.BOUNCY_DYNAMITE.get(), ModEntities.STICKY_DYNAMITE.get(), ModEntities.BEE_KEEPER.get(), ModEntities.BEE_GUN_BULLET.get(), TCEntities.BEE_PROJECTILE.get()
        );
        tag(ModTags.EntityTypes.SPAWN_AT_DUNGEON).add(
                MonsterEntities.ANGER_BONES.get(),
                MonsterEntities.SHORT_BONES.get(),
                MonsterEntities.BIG_BONES.get(),
                MonsterEntities.BIG_ANGER_BONES.get(),
                MonsterEntities.BIG_MUSCLE_ANGER_BONES.get(),
                MonsterEntities.BIG_HELMET_ANGER_BONES.get()
        );
        tag(ModTags.EntityTypes.LAVA_BUG_NET_ALLOWS).add(
                // todo 熔岩萤火虫
                CritterEntities.MAGMA_SNAIL.get(),
                CritterEntities.HELL_BUTTERFLY.get()
        );
        tag(ModTags.EntityTypes.FEALING_TRANSMUTATION).add(
                EntityType.DOLPHIN,
                EntityType.PARROT,
                EntityType.RABBIT,
                EntityType.COD,
                EntityType.SALMON,
                EntityType.TROPICAL_FISH,
                EntityType.TURTLE,
                EntityType.FROG,
                CritterEntities.EXPLOSIVE_BUNNY.get(),
                CritterEntities.BUNNY.get(),
                CritterEntities.BIRD.get(),
                CritterEntities.BLUE_JAY.get(),
                CritterEntities.CARDINAL.get(),
                CritterEntities.DUCK.get(),
                CritterEntities.SQUIRREL.get(),
                CritterEntities.HELL_BUTTERFLY.get(),
                CritterEntities.MAGMA_SNAIL.get(),
                CritterEntities.WORM.get(),
                CritterEntities.DRAGONFLY.get(),
                CritterEntities.BUTTERFLY.get(),
                CritterEntities.GRASSHOPPER.get(),
                CritterEntities.SCORPION.get(),
                CritterEntities.SLUGGY.get(),
                CritterEntities.SNAIL.get(),
                CritterEntities.GLOWING_SNAIL.get(),
                CritterEntities.MAGGOT.get(),
                CritterEntities.PRISMATIC_LACEWING.get(),
                CritterEntities.FAIRY.get()
        );
        // 墓地生成豁免沿用原有名单，僵尸分类还包含有独立生成条件的变种。
        EntityType<?>[] graveyardZombies = {
                MonsterEntities.SPORE_ZOMBIE.get(),
                MonsterEntities.BLOOD_ZOMBIE.get(),
                MonsterEntities.MUMMY.get(),
                MonsterEntities.DARK_MUMMY.get(),
                MonsterEntities.BLOOD_MUMMY.get(),
                MonsterEntities.LIGHT_MUMMY.get(),
                MonsterEntities.GHOUL.get(),
                MonsterEntities.TAINTED_GHOUL.get(),
                MonsterEntities.DREAMER_GHOUL.get(),
                MonsterEntities.VILE_GHOUL.get(),
                MonsterEntities.HAT_SPORE_ZOMBIE.get()
        };
        tag(ModTags.EntityTypes.SPAWN_AT_GRAVEYARD)
                .add(graveyardZombies)
                .add(EntityType.ZOMBIE_HORSE, EntityType.ZOMBIE, EntityType.ZOMBIE_VILLAGER,
                        EntityType.ZOMBIFIED_PIGLIN, EntityType.ZOGLIN, EntityType.DROWNED, EntityType.HUSK,
                        MonsterEntities.FACE_MONSTER.get(),
                        MonsterEntities.GHOST.get(), MonsterEntities.DEMON_EYE.get());
        // 恶魔眼按需求放开墓地放置限制；它白天主动飞走属于遗留 AI 行为，此处不改。
        tag(ModTags.EntityTypes.DO_NOT_DROPS_EVIL_SOUL).addTag(
                Tags.EntityTypes.BOSSES
        ).add(
                MonsterEntities.BLUE_SLIME.get(),
                MonsterEntities.GREEN_SLIME.get(),
                MonsterEntities.PINK_SLIME.get(),
                MonsterEntities.BLACK_SLIME.get(),
                MonsterEntities.MOTHER_SLIME.get(),
                MonsterEntities.BABY_SLIME.get(),
                MonsterEntities.PURPLE_SLIME.get(),
                MonsterEntities.RED_SLIME.get(),
                MonsterEntities.YELLOW_SLIME.get(),
                MonsterEntities.JUNGLE_SLIME.get(),
                MonsterEntities.SPIKED_ICE_SLIME.get(),
                MonsterEntities.SPIKED_JUNGLE_SLIME.get(),
                MonsterEntities.SPIKED_SLIME.get(),
                MonsterEntities.VARIANT_SLIME.get()
        );
        tag(ModTags.EntityTypes.CRITTER_COMPANIONSHIP_WHITELIST).add(
                EntityType.BAT
        );
        tag(ModTags.EntityTypes.CRITTER_COMPANIONSHIP_BLACKLIST).add(
                EntityType.HOGLIN,
                CritterEntities.CRAB.get(),
                MonsterEntities.PIRANHA.get()
        );
        tag(ModTags.EntityTypes.ENEMY_BANNER_BLACKLIST)
                .addTag(Tags.EntityTypes.BOSSES);
        tag(ModTags.EntityTypes.GORE_EFFECT_BLACKLIST)
                .addOptionalTag(LibTags.EntityTypes.SLIME);
        tag(ModTags.EntityTypes.GOLDEN_SLIME_REPLACEABLE).add(
                EntityType.SLIME,
                MonsterEntities.BLUE_SLIME.get(),
                MonsterEntities.GREEN_SLIME.get(),
                MonsterEntities.JUNGLE_SLIME.get(),
                MonsterEntities.PURPLE_SLIME.get(),
                MonsterEntities.RED_SLIME.get(),
                MonsterEntities.YELLOW_SLIME.get(),
                MonsterEntities.BLACK_SLIME.get()
        );
        IntrinsicTagAppender<EntityType<?>> npcInvulnerableToPlayer = tag(ModTags.EntityTypes.NPC_INVULNERABLE_TO_PLAYER);
        for (DeferredHolder<EntityType<?>, ? extends EntityType<?>> npc : NpcEntities.ENTITIES.getEntries()) {
            npcInvulnerableToPlayer.add(npc.get());
        }

        tag(LibTags.EntityTypes.SLIME).add(
                MonsterEntities.BLUE_SLIME.get(),
                MonsterEntities.GREEN_SLIME.get(),
                MonsterEntities.PINK_SLIME.get(),
                MonsterEntities.DUNGEON_SLIME.get(),
                MonsterEntities.CORRUPT_SLIME.get(),
                MonsterEntities.DESERT_SLIME.get(),
                MonsterEntities.JUNGLE_SLIME.get(),
                MonsterEntities.ICE_SLIME.get(),
                MonsterEntities.LAVA_SLIME.get(),
                MonsterEntities.LUMINOUS_SLIME.get(),
                MonsterEntities.CRIMSLIME.get(),
                MonsterEntities.PURPLE_SLIME.get(),
                MonsterEntities.RED_SLIME.get(),
                MonsterEntities.TROPIC_SLIME.get(),
                MonsterEntities.YELLOW_SLIME.get(),
                MonsterEntities.SWEET_SLIME.get(),
                MonsterEntities.BLACK_SLIME.get(),
                MonsterEntities.MOTHER_SLIME.get(),
                MonsterEntities.BABY_SLIME.get(),
                MonsterEntities.GOLDEN_SLIME.get(),
                MonsterEntities.SPIKED_JUNGLE_SLIME.get(),
                MonsterEntities.SPIKED_ICE_SLIME.get(),
                MonsterEntities.SPIKED_SLIME.get(),
                MonsterEntities.GREEN_DUMPLING_SLIME.get(),
                MonsterEntities.SWAMP_SLIME.get(),
                MonsterEntities.SLIMELING.get(),
                MonsterEntities.SLIMER.get(),
                MonsterEntities.WINGLESS_SLIMER.get(),
                MonsterEntities.GASTROPOD.get(),
                MonsterEntities.FLESH_SLIME.get(),
                MonsterEntities.VARIANT_SLIME.get(),
                EntityType.SLIME
        );

        tag(EntityTypeTags.ARTHROPOD).add(
                ModEntities.RIDEABLE_BEE.get(),
                BossEntities.QUEEN_BEE.get(),
                MonsterEntities.HORNET.get(),
                MonsterEntities.MOSS_HORNET.get(),
                MonsterEntities.LITTLE_HORNET.get(),
                MonsterEntities.BLOOD_CRAWLER.get(),
                MonsterEntities.WALL_CREEPER.get(),
                MonsterEntities.BLACK_RECLUSE.get(),
                MonsterEntities.JUNGLE_CREEPER.get(),
                MonsterEntities.ANTLION.get(),
                MonsterEntities.ANTLION_LARVA.get(),
                MonsterEntities.ANTLION_CHARGER.get(),
                MonsterEntities.ANTLION_SWARMER.get(),
                MonsterEntities.GIANT_ANTLION_SWARMER.get(),
                MonsterEntities.DERPLING.get(),
                MonsterEntities.SAND_POACHER.get(),
                MonsterEntities.CRAWDAD.get(),
                CritterEntities.CRAB.get(),
                CritterEntities.SCORPION.get(),
                CritterEntities.BUTTERFLY.get(),
                CritterEntities.HELL_BUTTERFLY.get(),
                CritterEntities.DRAGONFLY.get(),
                CritterEntities.FIREFLY.get(),
                CritterEntities.LIGHTNING_BUG.get(),
                CritterEntities.GRASSHOPPER.get(),
                CritterEntities.LADYBUG.get(),
                CritterEntities.STINKBUG.get(),
                CritterEntities.GRUBBY.get(),
                CritterEntities.BUGGY.get(),
                CritterEntities.MAGGOT.get(),
                CritterEntities.PRISMATIC_LACEWING.get()
        );
        tag(ModTags.EntityTypes.FLESH_ALLIANCE).add(
                MonsterEntities.LEECH.get(),
                MonsterEntities.FLESH_SLIME.get(),
                MonsterEntities.THE_HUNGRY.get(),
                MonsterEntities.HILL_HUNGRY.get(),
                BossEntities.HILL_OF_FLESH.get(),
                BossEntities.WALL_OF_FLESH.get()
        );
        tag(EntityTypeTags.AQUATIC).add(
                MonsterEntities.PIRANHA.get(),
                MonsterEntities.BLUE_JELLYFISH.get(),
                MonsterEntities.PINK_JELLYFISH.get(),
                MonsterEntities.GREEN_JELLYFISH.get(),
                MonsterEntities.ARAPAIMA.get(),
                CritterEntities.DUCK.get()
        );
        tag(EntityTypeTags.ZOMBIES).add(graveyardZombies).add(
                MonsterEntities.ZOMBIE.get(),
                MonsterEntities.RAINCOAT_ZOMBIE.get(),
                MonsterEntities.SLIME_ZOMBIE.get(),
                MonsterEntities.FROZEN_ZOMBIE.get(),
                MonsterEntities.PINK_FROZEN_ZOMBIE.get(),
                MonsterEntities.DOCTOR_BONES.get(),
                MonsterEntities.THE_GROOM.get(),
                MonsterEntities.THE_BRIDE.get(),
                MonsterEntities.ZOMBIE_MERMAN.get()
        );
        tag(EntityTypeTags.SKELETONS).add(
                MonsterEntities.DECAYEDER.get(),
                MonsterEntities.SPORE_SKELETON.get(),
                MonsterEntities.CURSED_SKULL.get(),
                MonsterEntities.BASE_BONES.get(),
                MonsterEntities.SHORT_BONES.get(),
                MonsterEntities.BIG_BONES.get(),
                MonsterEntities.ANGER_BONES.get(),
                MonsterEntities.BIG_ANGER_BONES.get(),
                MonsterEntities.BIG_HELMET_ANGER_BONES.get(),
                MonsterEntities.BIG_MUSCLE_ANGER_BONES.get(),
                MonsterEntities.UNDEAD_VIKING.get(),
                MonsterEntities.ARMORED_VIKING.get(),
                MonsterEntities.ARMORED_SKELETON.get(),
                MonsterEntities.UNDEAD_MINER.get(),
                MonsterEntities.BONE_LEE.get(),
                MonsterEntities.RUSTY_ARMORED_BONES_AXE.get(),
                MonsterEntities.RUSTY_ARMORED_BONES_FLAIL.get(),
                MonsterEntities.RUSTY_ARMORED_BONES_SWORD.get(),
                MonsterEntities.RUSTY_ARMORED_BONES_SWORD_NO_ARMOR.get(),
                MonsterEntities.BLUE_ARMORED_BONES.get(),
                MonsterEntities.BLUE_ARMORED_BONES_MACE.get(),
                MonsterEntities.BLUE_ARMORED_BONES_NO_PANTS.get(),
                MonsterEntities.BLUE_ARMORED_BONES_SWORD.get(),
                MonsterEntities.HELL_ARMORED_BONES.get(),
                MonsterEntities.HELL_ARMORED_BONES_SPIKE_SHIELD.get(),
                MonsterEntities.HELL_ARMORED_BONES_MACE.get(),
                MonsterEntities.HELL_ARMORED_BONES_SWORD.get(),
                MonsterEntities.SKELETON_SNIPER.get(),
                MonsterEntities.TACTICAL_SKELETON.get(),
                MonsterEntities.SKELETON_COMMANDO.get(),
                MonsterEntities.LIBRARIAN_SKELETON.get()
        );
        tag(EntityTypeTags.UNDEAD).add(
                MonsterEntities.GHOST.get(),
                MonsterEntities.WRAITH.get(),
                MonsterEntities.BONE_SERPENT.get(),
                MonsterEntities.BONE_SERPENT_SEGMENT.get(),
                MonsterEntities.WITHER_BONE_SERPENT.get(),
                MonsterEntities.WITHER_BONE_SERPENT_SEGMENT.get()
        );

        tag(EntityTypeTags.POWDER_SNOW_WALKABLE_MOBS).add(MonsterEntities.SNOW_FLINX.get(), MonsterEntities.ICE_MIMIC.get(), MonsterEntities.UNDEAD_VIKING.get());
        tag(EntityTypeTags.AXOLOTL_ALWAYS_HOSTILES).add(
                MonsterEntities.PIRANHA.get(),
                MonsterEntities.BLUE_JELLYFISH.get(),
                MonsterEntities.PINK_JELLYFISH.get(),
                MonsterEntities.GREEN_JELLYFISH.get(),
                MonsterEntities.CRAWDAD.get(),
                MonsterEntities.ARAPAIMA.get()
        );
        tag(EntityTypeTags.AXOLOTL_HUNT_TARGETS).add(MonsterEntities.PIRANHA.get(), MonsterEntities.ARAPAIMA.get(), MonsterEntities.CRAWDAD.get()).addTag(ModTags.EntityTypes.JELLY_FISH);
        tag(EntityTypeTags.FREEZE_IMMUNE_ENTITY_TYPES).add(MonsterEntities.SNOW_FLINX.get(), MonsterEntities.ICE_MIMIC.get(), MonsterEntities.UNDEAD_VIKING.get());
        tag(EntityTypeTags.CAN_BREATHE_UNDER_WATER).add(
                BossEntities.KING_SLIME.get(),
                BossEntities.EYE_OF_CTHULHU.get(),
                BossEntities.EATER_OF_WORLDS.get(),
                BossEntities.EATER_OF_WORLDS_SEGMENT.get(),
                BossEntities.BRAIN_OF_CTHULHU.get(),
                BossEntities.QUEEN_BEE.get(),
                BossEntities.SKELETRON.get(),
                BossEntities.SKELETRON_HAND.get(),
                BossEntities.DEERCLOPS.get(),
                BossEntities.DUNGEON_GUARDIAN.get(),
                BossEntities.WALL_OF_FLESH.get(),
                BossEntities.HILL_OF_FLESH.get(),
                BossEntities.QUEEN_SLIME.get(),
                BossEntities.THE_DESTROYER.get(),
                BossEntities.RETINAZER.get(),
                BossEntities.SPAZMATISM.get(),
                BossEntities.SKELETRON_PRIME.get(),
                BossEntities.SKELETRON_PRIME_PART.get(),
                BossEntities.PLANTERA.get(),
                BossEntities.PLANTERA_HOOK.get(),
                BossEntities.PLANTERA_TENTACLE.get(),
                BossEntities.EMPRESS_OF_LIGHT.get(),
                BossEntities.DUKE_FISHRON.get(),
                BossEntities.SHARKRON.get(),
                BossEntities.LUNATIC_CULTIST.get(),
                BossEntities.ANCIENT_DOOM.get(),
                BossEntities.ANCIENT_VISION.get(),
                BossEntities.PRIME_ENDER_DRAGON.get(),
                MonsterEntities.PIRANHA.get(),
                MonsterEntities.ARAPAIMA.get(),
                MonsterEntities.CRAWDAD.get()).addTag(ModTags.EntityTypes.JELLY_FISH);
        tag(EntityTypeTags.FALL_DAMAGE_IMMUNE).add(
                MonsterEntities.VULTURE.get(),
                MonsterEntities.GIANT_SHELLY.get(),
                MonsterEntities.POSSESSED_ARMOR.get(),
                MonsterEntities.DERPLING.get(),
                MonsterEntities.SAND_POACHER.get(),
                MonsterEntities.HERPLING.get(),
                MonsterEntities.WOODEN_MIMIC.get(),
                MonsterEntities.GOLDEN_MIMIC.get(),
                MonsterEntities.SHADOW_MIMIC.get(),
                MonsterEntities.ICE_MIMIC.get(),
                MonsterEntities.CRIMSON_MIMIC.get(),
                MonsterEntities.CORRUPT_MIMIC.get(),
                MonsterEntities.HALLOWED_MIMIC.get(),
                MonsterEntities.JUNGLE_MIMIC.get()
        );
        tag(ModTags.EntityTypes.JELLY_FISH).add(MonsterEntities.PINK_JELLYFISH.get(), MonsterEntities.GREEN_JELLYFISH.get(), MonsterEntities.BLUE_JELLYFISH.get(), MonsterEntities.BLOOD_JELLY.get(), MonsterEntities.FUNGO_FISH.get());

        tag(ModTags.EntityTypes.CORRUPT).add(
                MonsterEntities.EATER_OF_SOULS.get(),
                MonsterEntities.DECAYEDER.get(),
                MonsterEntities.DEVOURER.get()
        );

        tag(Tags.EntityTypes.BOSSES).add(
                BossEntities.EYE_OF_CTHULHU.get(),
                BossEntities.KING_SLIME.get(),
                BossEntities.EATER_OF_WORLDS.get(),
//                BossEntities.EATER_OF_WORLDS_SEGMENT.get(),
                BossEntities.BRAIN_OF_CTHULHU.get(),
//                BossEntities.BRAIN_FAKE.get(),
                BossEntities.QUEEN_BEE.get(),
                BossEntities.SKELETRON.get(),
                BossEntities.SKELETRON_HAND.get(),
                BossEntities.WALL_OF_FLESH.get(),
                BossEntities.HILL_OF_FLESH.get(),
                BossEntities.DUNGEON_GUARDIAN.get(),
                BossEntities.THE_DESTROYER.get(),
                BossEntities.RETINAZER.get(),
                BossEntities.SPAZMATISM.get(),
                BossEntities.SKELETRON_PRIME.get(),
                BossEntities.PLANTERA.get(),
                BossEntities.LUNATIC_CULTIST.get(),
                BossEntities.DEERCLOPS.get()
        );
        tag(ModTags.EntityTypes.TOWN_SUPPRESSED_CRITTERS).add(CritterEntities.SNAIL.get(),
                CritterEntities.GLOWING_SNAIL.get(), CritterEntities.TRUFFLE_WORM.get(), CritterEntities.PRISMATIC_LACEWING.get()
        );
        tag(ModTags.EntityTypes.TOWN_CRITTERS).add(
                CritterEntities.BUNNY.get(), CritterEntities.BIRD.get(), CritterEntities.BLUE_JAY.get(), CritterEntities.CARDINAL.get(),
                CritterEntities.SQUIRREL.get(), CritterEntities.DUCK.get(), CritterEntities.PENGUIN.get(),
                CritterEntities.BUTTERFLY.get(), CritterEntities.GRASSHOPPER.get(), CritterEntities.STINKBUG.get(),
                CritterEntities.FIREFLY.get(), CritterEntities.LIGHTNING_BUG.get(), CritterEntities.DRAGONFLY.get(), CritterEntities.LADYBUG.get(),
                CritterEntities.GOLDFISH.get(), CritterEntities.SCORPION.get(), CritterEntities.GRUBBY.get(), CritterEntities.SLUGGY.get(),
                CritterEntities.BUGGY.get(), CritterEntities.MYSTIC_FROG.get(), CritterEntities.WORM.get(), CritterEntities.MAGGOT.get(),
                CritterEntities.FAIRY.get(), CritterEntities.FEALING.get(),
                CritterEntities.HELL_BUTTERFLY.get(), CritterEntities.MAGMA_SNAIL.get()
        );
        tag(ModTags.EntityTypes.NO_BLOOD).add(
                EntityType.SKELETON,
                EntityType.SKELETON_HORSE,
                EntityType.WITHER_SKELETON,
                EntityType.WITHER,
                EntityType.IRON_GOLEM,
                EntityType.SNOW_GOLEM,
                BossEntities.RETINAZER.get(),
                BossEntities.SPAZMATISM.get(),
                BossEntities.THE_DESTROYER.get(),
                BossEntities.THE_DESTROYER_PROBE.get(),
                BossEntities.SKELETRON_PRIME.get(),
                BossEntities.SKELETRON_PRIME_PART.get(),
                BossEntities.PLANTERA.get(),
                BossEntities.PLANTERA_TENTACLE.get(),
                MonsterEntities.ANGRY_TUMBLER.get(),
                MonsterEntities.ANGRY_DANDELION.get(),
                MonsterEntities.SNATCHER.get(),
                MonsterEntities.MAN_EATER.get(),
                MonsterEntities.FUNGI_BULB.get(),
                MonsterEntities.GIANT_FUNGI_BULB.get(),
                MonsterEntities.PIXIE.get(),
                CritterEntities.FAIRY.get(),
                CritterEntities.FEALING.get(),
                CritterEntities.BUTTERFLY.get(),
                CritterEntities.GRASSHOPPER.get(),
                CritterEntities.STINKBUG.get(),
                CritterEntities.FIREFLY.get(),
                CritterEntities.LIGHTNING_BUG.get(),
                CritterEntities.DRAGONFLY.get(),
                CritterEntities.LADYBUG.get(),
                CritterEntities.BUGGY.get(),
                CritterEntities.GRUBBY.get(),
                CritterEntities.SLUGGY.get(),
                CritterEntities.MAGGOT.get(),
                CritterEntities.SNAIL.get(),
                CritterEntities.GLOWING_SNAIL.get(),
                CritterEntities.MAGMA_SNAIL.get(),
                CritterEntities.SCORPION.get(),
                CritterEntities.TRUFFLE_WORM.get(),
                CritterEntities.PRISMATIC_LACEWING.get(),
                CritterEntities.HELL_BUTTERFLY.get(),
                CritterEntities.WORM.get()
        );
    }
}
