package org.confluence.mod.common.data.gen;

import com.google.gson.JsonElement;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.registries.RegistryObject;
import org.confluence.mod.common.entity.npc.mood.Mood;
import org.confluence.mod.common.entity.npc.mood.MoodData;
import org.confluence.mod.common.init.ModTags;
import org.mesdag.portlib.wrapper.common.PortTags;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.confluence.mod.common.entity.npc.mood.Mood.*;
import static org.confluence.mod.common.init.entity.NpcEntities.*;
/// 生成 NPC 邻居与群系偏好；两者写入同一份 NPC 配置。
///
/// 运行时按 NPC 实体 ID 读取独立文件，附属模组可在自己的命名空间提供同格式文件
public final class NPCMoodProvider implements DataProvider {
    private final PackOutput.PathProvider pathProvider;

    public NPCMoodProvider(PackOutput output) {
        this.pathProvider = output.createPathProvider(PackOutput.Target.DATA_PACK, "npc/moods");
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        Map<ResourceLocation, MoodData.Profile> profiles = new Object2ObjectLinkedOpenHashMap<>();
        put(
                profiles, GUIDE,
                List.of(biome(LIKE, PortTags.Biomes.IS_FOREST), biome(DISLIKE, PortTags.Biomes.IS_OCEAN)),
                entry(LIKE, CLOTHIER), entry(LIKE, ZOOLOGIST),
                entry(DISLIKE, STEAMPUNKER),
                entry(HATE, PAINTER)
        );
        put(
                profiles, MERCHANT,
                List.of(biome(LIKE, PortTags.Biomes.IS_FOREST), biome(DISLIKE, PortTags.Biomes.IS_DESERT)),
                entry(LIKE, NURSE), entry(LIKE, FEMALE_ANGLER), entry(LIKE, GOLFER),
                entry(DISLIKE, TAX_COLLECTOR),
                entry(HATE, ANGLER)
        );
        put(
                profiles, NURSE,
                List.of(biome(LIKE, ModTags.Biomes.THE_HALLOW), biome(DISLIKE, PortTags.Biomes.IS_SNOWY)),
                entry(LOVER, ARMS_DEALER),
                entry(LIKE, WIZARD),
                entry(DISLIKE, DRYAD), entry(DISLIKE, PARTY_GIRL),
                entry(HATE, ZOOLOGIST)
        );
        put(
                profiles, DEMOLITIONIST,
                List.of(biome(LIKE, PortTags.Biomes.IS_UNDERGROUND), biome(DISLIKE, PortTags.Biomes.IS_OCEAN)),
                entry(LIKE, MECHANIC),
                entry(DISLIKE, ARMS_DEALER), entry(DISLIKE, GOBLIN_TINKERER)
        );
        put(
                profiles, ARMS_DEALER,
                List.of(biome(LIKE, PortTags.Biomes.IS_DESERT), biome(DISLIKE, PortTags.Biomes.IS_SNOWY)),
                entry(LOVER, NURSE),
                entry(LIKE, STEAMPUNKER),
                entry(DISLIKE, GOLFER),
                entry(HATE, DEMOLITIONIST)
        );
        put(
                profiles, DYE_TRADER,
                List.of(biome(LIKE, PortTags.Biomes.IS_DESERT), biome(DISLIKE, PortTags.Biomes.IS_FOREST)),
                entry(LIKE, ARMS_DEALER), entry(LIKE, PAINTER),
                entry(DISLIKE, STEAMPUNKER),
                entry(HATE, PIRATE)
        );
        put(
                profiles, PAINTER,
                List.of(biome(LIKE, PortTags.Biomes.IS_JUNGLE), biome(DISLIKE, PortTags.Biomes.IS_FOREST)),
                entry(LOVER, DRYAD),
                entry(LIKE, PARTY_GIRL),
                entry(DISLIKE, TRUFFLE), entry(DISLIKE, CYBORG)
        );
        put(
                profiles, ZOOLOGIST,
                List.of(biome(LIKE, PortTags.Biomes.IS_FOREST), biome(DISLIKE, PortTags.Biomes.IS_DESERT)),
                entry(LOVER, WITCH_DOCTOR),
                entry(LIKE, FEMALE_ANGLER), entry(LIKE, GOLFER),
                entry(DISLIKE, ANGLER),
                entry(HATE, ARMS_DEALER)
        );
        put(
                profiles, DRYAD,
                List.of(biome(LIKE, PortTags.Biomes.IS_JUNGLE), biome(DISLIKE, PortTags.Biomes.IS_DESERT)),
                entry(LIKE, FEMALE_ANGLER), entry(LIKE, WITCH_DOCTOR), entry(LIKE, TRUFFLE),
                entry(DISLIKE, ANGLER),
                entry(HATE, GOLFER)
        );
        put(
                profiles, WITCH_DOCTOR,
                List.of(biome(LIKE, PortTags.Biomes.IS_JUNGLE), biome(DISLIKE, ModTags.Biomes.THE_HALLOW)),
                entry(LIKE, DRYAD), entry(LIKE, GUIDE),
                entry(DISLIKE, NURSE),
                entry(HATE, TRUFFLE)
        );
        put(
                profiles, CLOTHIER,
                List.of(biome(LIKE, PortTags.Biomes.IS_UNDERGROUND), biome(DISLIKE, ModTags.Biomes.THE_HALLOW)),
                entry(LOVER, TRUFFLE),
                entry(LIKE, TAX_COLLECTOR),
                entry(DISLIKE, NURSE),
                entry(HATE, MECHANIC)
        );
        put(
                profiles, PARTY_GIRL,
                List.of(biome(LIKE, ModTags.Biomes.THE_HALLOW), biome(DISLIKE, PortTags.Biomes.IS_UNDERGROUND)),
                entry(LOVER, ZOOLOGIST), entry(LOVER, WIZARD),
                entry(LIKE, STYLIST),
                entry(DISLIKE, MERCHANT),
                entry(HATE, TAX_COLLECTOR)
        );
        put(
                profiles, ANGLER,
                List.of(biome(LIKE, PortTags.Biomes.IS_OCEAN), biome(DISLIKE, PortTags.Biomes.IS_DESERT)),
                entry(LIKE, DEMOLITIONIST), entry(LIKE, PARTY_GIRL), entry(LIKE, TAX_COLLECTOR)
        );
        // 渔女和渔夫共用职业与群系，保留各自的邻居偏好。
        put(
                profiles, FEMALE_ANGLER,
                List.of(biome(LIKE, PortTags.Biomes.IS_OCEAN), biome(DISLIKE, PortTags.Biomes.IS_DESERT)),
                entry(DISLIKE, DEMOLITIONIST), entry(DISLIKE, PARTY_GIRL)
        );
        put(
                profiles, STYLIST,
                List.of(biome(LIKE, PortTags.Biomes.IS_OCEAN), biome(DISLIKE, PortTags.Biomes.IS_SNOWY)),
                entry(LOVER, DYE_TRADER),
                entry(LIKE, PIRATE),
                entry(HATE, GOBLIN_TINKERER)
        );
        put(
                profiles, GOBLIN_TINKERER,
                List.of(biome(LIKE, PortTags.Biomes.IS_UNDERGROUND), biome(DISLIKE, PortTags.Biomes.IS_JUNGLE)),
                entry(LOVER, MECHANIC),
                entry(LIKE, DYE_TRADER),
                entry(DISLIKE, CLOTHIER),
                entry(HATE, STYLIST)
        );
        put(
                profiles, MECHANIC,
                List.of(biome(LIKE, PortTags.Biomes.IS_SNOWY), biome(DISLIKE, PortTags.Biomes.IS_UNDERGROUND)),
                entry(LOVER, GOBLIN_TINKERER),
                entry(LIKE, CYBORG),
                entry(DISLIKE, ARMS_DEALER),
                entry(HATE, CLOTHIER)
        );
        put(
                profiles, GOLFER,
                List.of(biome(LIKE, PortTags.Biomes.IS_FOREST), biome(DISLIKE, PortTags.Biomes.IS_UNDERGROUND)),
                entry(LOVER, ANGLER),
                entry(LIKE, PAINTER), entry(LIKE, ZOOLOGIST),
                entry(DISLIKE, PIRATE),
                entry(HATE, MERCHANT)
        );
        // 保留汇流中对染料商的额外偏好。
        put(
                profiles, WIZARD,
                List.of(biome(LIKE, ModTags.Biomes.THE_HALLOW), biome(DISLIKE, PortTags.Biomes.IS_OCEAN)),
                entry(LOVER, GOLFER),
                entry(LIKE, MERCHANT),
                entry(DISLIKE, DYE_TRADER), entry(DISLIKE, WITCH_DOCTOR),
                entry(HATE, CYBORG)
        );
        put(
                profiles, TAX_COLLECTOR,
                List.of(biome(LIKE, PortTags.Biomes.IS_SNOWY), biome(DISLIKE, ModTags.Biomes.THE_HALLOW)),
                entry(LOVER, MERCHANT),
                entry(LIKE, PARTY_GIRL),
                entry(DISLIKE, DEMOLITIONIST), entry(DISLIKE, MECHANIC),
                entry(HATE, SANTA_CLAUS)
        );
        // 保留汇流中对染料商的额外偏好。
        put(
                profiles, TRUFFLE,
                List.of(biome(LIKE, PortTags.Biomes.IS_MUSHROOM)),
                entry(LOVER, GUIDE),
                entry(LIKE, DYE_TRADER), entry(LIKE, DRYAD),
                entry(DISLIKE, CLOTHIER),
                entry(HATE, WITCH_DOCTOR)
        );
        put(
                profiles, STEAMPUNKER,
                List.of(biome(LIKE, PortTags.Biomes.IS_DESERT), biome(DISLIKE, PortTags.Biomes.IS_JUNGLE)),
                entry(LOVER, CYBORG),
                entry(LIKE, PAINTER),
                entry(DISLIKE, PARTY_GIRL), entry(DISLIKE, WIZARD), entry(DISLIKE, DRYAD)
        );
        put(
                profiles, CYBORG,
                List.of(biome(LIKE, PortTags.Biomes.IS_SNOWY), biome(DISLIKE, PortTags.Biomes.IS_JUNGLE)),
                entry(LIKE, STYLIST), entry(LIKE, PIRATE), entry(LIKE, STEAMPUNKER),
                entry(DISLIKE, ZOOLOGIST),
                entry(HATE, WIZARD)
        );
        put(
                profiles, PIRATE,
                List.of(biome(LIKE, PortTags.Biomes.IS_OCEAN), biome(LIKE, PortTags.Biomes.IS_BEACH), biome(DISLIKE, PortTags.Biomes.IS_UNDERGROUND)),
                entry(LOVER, ANGLER), entry(LOVER, FEMALE_ANGLER),
                entry(DISLIKE, STYLIST),
                entry(HATE, GUIDE)
        );
        // 联络员沿用汇流自己的邻居关系。
        put(
                profiles, LIAISON,
                List.of(),
                entry(LOVER, MERCHANT),
                entry(LIKE, GUIDE), entry(LIKE, GOBLIN_TINKERER),
                entry(DISLIKE, TAX_COLLECTOR), entry(DISLIKE, WITCH_DOCTOR),
                entry(HATE, PIRATE)
        );
        put(
                profiles, SANTA_CLAUS,
                List.of(biome(LOVER, PortTags.Biomes.IS_SNOWY), biome(HATE, PortTags.Biomes.IS_DESERT)),
                entry(HATE, TAX_COLLECTOR)
        );

        // 只在生成阶段展开公主与全体居民的双向关系，数据包仍能逐项覆盖。
        List<MoodData.Entry> favorites = new ObjectArrayList<>();
        for (var resident : ENTITIES.getEntries()) {
            if (resident.get() == PRINCESS.get() || !isResident(resident.get())) {
                continue;
            }
            favorites.add(entry(LOVER, resident));
            if (!profiles.containsKey(resident.getId())) {
                put(profiles, resident, List.of());
            }
        }
        profiles.put(PRINCESS.getId(), new MoodData.Profile(favorites, List.of(), new MoodData.Population(2, 3, 0, 0)));

        return CompletableFuture.allOf(profiles.entrySet().stream()
                .map(entry -> save(output, entry.getKey(), entry.getValue()))
                .toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Confluence NPC Moods";
    }

    private CompletableFuture<?> save(CachedOutput output, ResourceLocation npcId, MoodData.Profile profile) {
        DataResult<JsonElement> encoded = MoodData.Profile.CODEC.encodeStart(JsonOps.INSTANCE, profile);
        JsonElement json = encoded.result().orElseThrow(() ->
                new IllegalStateException("Unable to encode NPC mood " + npcId + ": "
                        + encoded.error().map(DataResult.PartialResult::message)
                        .orElse("unknown error")));
        Path path = pathProvider.json(npcId);
        return DataProvider.saveStable(output, json, path);
    }

    private static void put(
            Map<ResourceLocation, MoodData.Profile> profiles, RegistryObject<? extends EntityType<?>> owner,
            List<MoodData.BiomeEntry> biomes, MoodData.Entry... neighbors
    ) {
        List<MoodData.Entry> entries = new ObjectArrayList<>(neighbors);
        entries.add(entry(LIKE, PRINCESS));
        profiles.put(owner.getId(), new MoodData.Profile(entries, biomes));
    }

    private static MoodData.Entry entry(Mood mood, RegistryObject<? extends EntityType<?>> target) {
        return new MoodData.Entry(mood, target.get());
    }

    private static MoodData.BiomeEntry biome(Mood mood, TagKey<Biome> tag) {
        return new MoodData.BiomeEntry(mood, tag);
    }
}
