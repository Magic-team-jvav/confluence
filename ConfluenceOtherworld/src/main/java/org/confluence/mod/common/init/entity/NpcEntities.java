package org.confluence.mod.common.init.entity;

import it.unimi.dsi.fastutil.objects.Reference2ObjectLinkedOpenHashMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.data.saved.Bestiary;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.data.spawner.NPCSpawner.Region;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.entity.npc.*;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static org.confluence.mod.common.init.entity.ModEntities.withAttributes;

public class NpcEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Confluence.MODID);

    // 常驻城镇：向导
    public static final DeferredHolder<EntityType<?>, EntityType<GuideNPC>> GUIDE = withAttributes(
            register("guide", "向导", GuideNPC::new, 0.6F, 1.85F, (player, region) -> GuideNPC.canMoveIn(player)),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(3)
                    .defense(30)
                    .projectileSpeed(1.5)
                    .healthRegeneration(2)
                    .build()
    );

    // 常驻城镇：商人与护士
    public static final DeferredHolder<EntityType<?>, EntityType<MerchantNPC>> MERCHANT = withAttributes(
            register("merchant", "商人", MerchantNPC::new, 0.6F, 1.85F, MerchantNPC::canMoveIn),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(4)
                    .projectileSpeed(1.2)
                    .build()
    );
    public static final DeferredHolder<EntityType<?>, EntityType<NurseNPC>> NURSE = withAttributes(
            register("nurse", "护士", NurseNPC::new, 0.6F, 1.85F, NurseNPC::canMoveIn),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(3)
                    .attackRange(5)
                    .attackInterval(35)
                    .projectileSpeed(1.1)
                    .build()
    );

    // 常驻城镇：爆破专家与军火商
    public static final DeferredHolder<EntityType<?>, EntityType<DemolitionistNPC>> DEMOLITIONIST = withAttributes(
            register("demolitionist", "爆破专家", DemolitionistNPC::new, 0.6F, 1.85F, DemolitionistNPC::canMoveIn),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(6)
                    .attackRange(8)
                    .retreatRange(5)
                    .attackInterval(45)
                    .projectileSpeed(0.8)
                    .build()
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ArmsDealerNPC>> ARMS_DEALER = withAttributes(
            register("arms_dealer", "军火商", ArmsDealerNPC::new, 0.6F, 1.85F, (player, region) -> ArmsDealerNPC.canMoveIn(player)),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(7)
                    .attackRange(13)
                    .attackInterval(30)
                    .projectileSpeed(2)
                    .npcBalance(new ArmsDealerNPC.Balance(15F / 24))
                    .build()
    );

    // 常驻城镇：染料商与油漆工
    public static final DeferredHolder<EntityType<?>, EntityType<DyeTraderNPC>> DYE_TRADER = withAttributes(
            register("dye_trader", "染料商", DyeTraderNPC::new, 0.6F, 1.85F, DyeTraderNPC::canMoveIn),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(3)
                    .attackRange(3)
                    .retreatRange(1.5)
                    .attackInterval(25)
                    .build()
    );
    public static final DeferredHolder<EntityType<?>, EntityType<PainterNPC>> PAINTER = withAttributes(
            register("painter", "油漆工", PainterNPC::new, 0.6F, 1.85F, (player, region) -> PainterNPC.canMoveIn(region)),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(3)
                    .attackInterval(20)
                    .projectileSpeed(1.5)
                    .build()
    );

    // 常驻城镇：动物学家与树妖
    public static final DeferredHolder<EntityType<?>, EntityType<MeleeNPC>> ZOOLOGIST = withAttributes(
            register("zoologist", "动物学家", MeleeNPC::new, 0.6F, 1.85F, (player, region) -> Bestiary.INSTANCE.getUnlockedCount() >= 34),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(4)
                    .attackRange(3)
                    .retreatRange(1.5)
                    .attackInterval(20)
                    .build()
    );
    public static final DeferredHolder<EntityType<?>, EntityType<DryadNPC>> DRYAD = withAttributes(
            register("dryad", "树妖", DryadNPC::new, 0.6F, 1.85F, (player, region) -> DryadNPC.canMoveIn()),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(2)
                    .attackRange(18.75)
                    .retreatRange(4)
                    .attackInterval(200)
                    .build()
    );

    // 常驻城镇：巫医与服装商
    public static final DeferredHolder<EntityType<?>, EntityType<WitchDoctorNPC>> WITCH_DOCTOR = withAttributes(
            register("witch_doctor", "巫医", WitchDoctorNPC::new, 0.6F, 1.85F, (player, region) -> WitchDoctorNPC.canMoveIn()),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(6)
                    .attackRange(12)
                    .attackInterval(25)
                    .projectileSpeed(1.6)
                    .build()
    );
    public static final DeferredHolder<EntityType<?>, EntityType<ClothierNPC>> CLOTHIER = withAttributes(
            register("clothier", "服装商", ClothierNPC::new, 0.6F, 1.85F, (player, region) -> ClothierNPC.canMoveIn()),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(5)
                    .attackRange(12)
                    .attackInterval(35)
                    .projectileSpeed(0.7)
                    .build()
    );

    // 常驻城镇：派对女孩
    public static final DeferredHolder<EntityType<?>, EntityType<PartyGirlNPC>> PARTY_GIRL = withAttributes(
            register("party_girl", "派对女孩", PartyGirlNPC::new, 0.6F, 1.85F, (player, region) -> PartyGirlNPC.canMoveIn(player)),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(8)
                    .attackRange(9)
                    .retreatRange(5)
                    .attackInterval(50)
                    .projectileSpeed(0.9)
                    .build()
    );

    // 海洋救援：渔夫及女性变种
    public static final DeferredHolder<EntityType<?>, EntityType<AnglerNPC>> ANGLER = withAttributes(
            register("angler", "渔夫", AnglerNPC::new, 0.6F, 1.4F),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .projectileSpeed(1.3)
                    .build()
    );
    public static final DeferredHolder<EntityType<?>, EntityType<AnglerNPC>> FEMALE_ANGLER = withAttributes(
            register("female_angler", "渔女", AnglerNPC::new, 0.45F, 1.45F),
            () -> CreatureAttributeBuilder.npc()
                    .projectileSpeed(1.3)
                    .build()
    );

    // 蜘蛛洞救援：发型师
    public static final DeferredHolder<EntityType<?>, EntityType<StylistNPC>> STYLIST = withAttributes(
            register("stylist", "发型师", StylistNPC::new, 0.6F, 1.85F),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(4)
                    .attackRange(3)
                    .retreatRange(1.5)
                    .attackInterval(20)
                    .build()
    );

    // 地下救援：哥布林工匠
    public static final DeferredHolder<EntityType<?>, EntityType<GoblinTinkererNPC>> GOBLIN_TINKERER = withAttributes(
            register("goblin_tinkerer", "哥布林工匠", GoblinTinkererNPC::new, 0.6F, 1.85F),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(4)
                    .attackRange(9)
                    .projectileSpeed(0.75)
                    .npcBalance(new GoblinTinkererNPC.Balance(8 * 20, 0.5F))
                    .build()
    );

    // 地牢救援：机械师
    public static final DeferredHolder<EntityType<?>, EntityType<MechanicNPC>> MECHANIC = withAttributes(
            register("mechanic", "机械师", MechanicNPC::new, 0.6F, 1.85F),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(3)
                    .projectileSpeed(1.4)
                    .npcBalance(new MechanicNPC.Balance(1.5F, 12, 1, 1))
                    .build()
    );

    // 地下沙漠救援：高尔夫球手
    public static final DeferredHolder<EntityType<?>, EntityType<GolferNPC>> GOLFER = withAttributes(
            register("golfer", "高尔夫球手", GolferNPC::new, 0.6F, 1.85F),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(10)
                    .attackRange(8)
                    .attackInterval(35)
                    .projectileSpeed(1.2)
                    .npcBalance(new GolferNPC.Balance(8 * 20))
                    .build()
    );

    // 困难模式地下救援：巫师
    public static final DeferredHolder<EntityType<?>, EntityType<WizardNPC>> WIZARD = withAttributes(
            register("wizard", "巫师", WizardNPC::new, 0.6F, 1.85F),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(5)
                    .attackRange(12)
                    .attackInterval(35)
                    .projectileSpeed(0.75)
                    .build()
    );

    // 净化痛苦亡魂后解锁，随主世界城镇居民入住。
    public static final DeferredHolder<EntityType<?>, EntityType<TaxCollectorNPC>> TAX_COLLECTOR = withAttributes(
            register("tax_collector", "税收官", TaxCollectorNPC::new, 0.6F, 1.85F),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(4)
                    .attackRange(3)
                    .windupTicks(8)
                    .retreatRange(1.5)
                    .build()
    );

    // 发光蘑菇城镇：松露人
    public static final DeferredHolder<EntityType<?>, EntityType<TruffleNPC>> TRUFFLE = withAttributes(
            register("truffle", "松露人", TruffleNPC::new, 0.6F, 1.85F, (player, region) -> TruffleNPC.canMoveIn()),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(4)
                    .attackRange(8)
                    .attackInterval(25)
                    .projectileSpeed(0.8)
                    .npcBalance(new TruffleNPC.Balance(3, 1.0))
                    .build()
    );

    // 困难模式城镇：蒸汽朋克人与机器侠
    public static final DeferredHolder<EntityType<?>, EntityType<SteampunkerNPC>> STEAMPUNKER = withAttributes(
            register("steampunker", "蒸汽朋克人", SteampunkerNPC::new, 0.6F, 1.85F, (player, region) -> SteampunkerNPC.canMoveIn()),
            () -> CreatureAttributeBuilder.npc()
                    .followUpTicks(3, 6)
                    .maxHealth(65)
                    .weaponDamage(8)
                    .attackRange(14)
                    .attackInterval(30)
                    .projectileSpeed(2.0)
                    .build()
    );
    public static final DeferredHolder<EntityType<?>, EntityType<CyborgNPC>> CYBORG = withAttributes(
            register("cyborg", "机器侠", CyborgNPC::new, 0.6F, 1.85F, (player, region) -> CyborgNPC.canMoveIn()),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(10)
                    .attackRange(14)
                    .retreatRange(4)
                    .attackInterval(40)
                    .projectileSpeed(1.2)
                    .npcBalance(new CyborgNPC.Balance(0.65))
                    .build()
    );

    // 临时访客：旅商
    public static final DeferredHolder<EntityType<?>, EntityType<TravelingMerchantNPC>> TRAVELING_MERCHANT = withAttributes(
            register("traveling_merchant", "旅商", TravelingMerchantNPC::new, 0.6F, 1.85F),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(4)
                    .attackRange(12)
                    .attackInterval(25)
                    .projectileSpeed(2)
                    .build()
    );

    // 地下游商：骷髅商人
    public static final DeferredHolder<EntityType<?>, EntityType<SkeletonMerchantNPC>> SKELETON_MERCHANT = withAttributes(
            register("skeleton_merchant", "骷髅商人", SkeletonMerchantNPC::new, 0.6F, 1.85F),
            () -> CreatureAttributeBuilder.npc()
                    .followUpTicks(12)
                    .maxHealth(65)
                    .defense(30)
                    .weaponDamage(10)
                    .attackRange(8)
                    .attackInterval(30)
                    .projectileSpeed(1.2)
                    .build()
    );

    // 地牢入口：老人
    public static final DeferredHolder<EntityType<?>, EntityType<OldManNPC>> OLD_MAN = withAttributes(
            register("old_man", "老人", OldManNPC::new, 0.6F, 1.85F),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(0)
                    .attackRange(0)
                    .retreatRange(6)
                    .attackInterval(Integer.MAX_VALUE)
                    .healthRegeneration(0)
                    .build()
    );

    // 城镇史莱姆：书呆子、酷酷、长者与笨拙
    public static final DeferredHolder<EntityType<?>, EntityType<TownSlimeNPC>> NERDY_SLIME = withAttributes(
            register("nerdy_slime", "书呆子史莱姆", TownSlimeNPC::new, 0.8F, 0.7F),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(0)
                    .build()
    );
    public static final DeferredHolder<EntityType<?>, EntityType<TownSlimeNPC>> COOL_SLIME = withAttributes(
            register("cool_slime", "酷酷史莱姆", TownSlimeNPC::new, 0.8F, 0.7F),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(0)
                    .build()
    );
    public static final DeferredHolder<EntityType<?>, EntityType<TownSlimeNPC>> ELDER_SLIME = withAttributes(
            register("elder_slime", "长者史莱姆", TownSlimeNPC::new, 0.8F, 0.7F),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(0)
                    .build()
    );
    public static final DeferredHolder<EntityType<?>, EntityType<TownSlimeNPC>> CLUMSY_SLIME = withAttributes(
            register("clumsy_slime", "笨拙史莱姆", TownSlimeNPC::new, 0.8F, 0.7F),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(0)
                    .build()
    );

    // 城镇史莱姆：天后、暴躁、神秘与侍卫
    public static final DeferredHolder<EntityType<?>, EntityType<TownSlimeNPC>> DIVA_SLIME = withAttributes(
            register("diva_slime", "天后史莱姆", TownSlimeNPC::new, 0.8F, 0.7F),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(0)
                    .build()
    );
    public static final DeferredHolder<EntityType<?>, EntityType<TownSlimeNPC>> SURLY_SLIME = withAttributes(
            register("surly_slime", "暴躁史莱姆", TownSlimeNPC::new, 0.8F, 0.7F),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(0)
                    .build()
    );
    public static final DeferredHolder<EntityType<?>, EntityType<TownSlimeNPC>> MYSTIC_SLIME = withAttributes(
            register("mystic_slime", "神秘史莱姆", TownSlimeNPC::new, 0.8F, 0.7F),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(0)
                    .build()
    );
    public static final DeferredHolder<EntityType<?>, EntityType<TownSlimeNPC>> SQUIRE_SLIME = withAttributes(
            register("squire_slime", "侍卫史莱姆", TownSlimeNPC::new, 0.8F, 0.7F),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(0)
                    .build()
    );

    public static final DeferredHolder<EntityType<?>, EntityType<PirateNPC>> PIRATE = withAttributes(
            register("pirate", "海盗", PirateNPC::new, 0.6F, 1.85F),
            () -> CreatureAttributeBuilder.npc()
                    .followUpTicks(5, 8, 11, 13, 16)
                    .maxHealth(65)
                    .defense(15)
                    .weaponDamage(6)
                    .attackRange(19)
                    .attackInterval(36)
                    .projectileSpeed(2.0)
                    .npcBalance(new PirateNPC.Balance(18.75, 24.0 / 14, 50F / 24, 60))
                    .build()
    );
    public static final DeferredHolder<EntityType<?>, EntityType<MeleeNPC>> LIAISON = withAttributes(
            register("liaison", "联络员", MeleeNPC::new, 0.6F, 1.85F),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(5)
                    .attackRange(3)
                    .retreatRange(1.5)
                    .build()
    );
    public static final DeferredHolder<EntityType<?>, EntityType<SantaClausNPC>> SANTA_CLAUS = withAttributes(
            register("santa_claus", "圣诞老人", SantaClausNPC::new, 0.6F, 1.85F),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(6)
                    .attackRange(10)
                    .attackInterval(30)
                    .projectileSpeed(1.2)
                    .build()
    );

    // 公主只在首次到来时检查其他职业，回归时仍需空房。
    public static final DeferredHolder<EntityType<?>, EntityType<PrincessNPC>> PRINCESS = withAttributes(
            register("princess", "公主", PrincessNPC::new, 0.6F, 1.85F, (player, region) -> PrincessNPC.canMoveIn(player.serverLevel())),
            () -> CreatureAttributeBuilder.npc()
                    .maxHealth(65)
                    .weaponDamage(6)
                    .attackRange(12)
                    .windupTicks(5)
                    .followUpTicks(3, 7, 10, 13)
                    .attackInterval(35)
                    .build()
    );

    /// 固定八种城镇史莱姆的选房顺序，避免客户端与服务端使用不同的槽位。
    public static final List<DeferredHolder<EntityType<?>, EntityType<TownSlimeNPC>>> TOWN_SLIMES = List.of(
            NERDY_SLIME, COOL_SLIME, ELDER_SLIME, CLUMSY_SLIME, DIVA_SLIME, SURLY_SLIME, MYSTIC_SLIME, SQUIRE_SLIME);
    private static final Map<EntityType<?>, BiPredicate<ServerPlayer, Region>> FIRST_ARRIVALS = new Reference2ObjectLinkedOpenHashMap<>();
    private static final Set<Supplier<? extends EntityType<?>>> VISITORS = Set.of(TRAVELING_MERCHANT, SKELETON_MERCHANT, OLD_MAN);

    /// 首次到访条件只决定新候选，已经解锁的居民可以通过回归流程加入。
    public static void collectResidents(ServerPlayer player, Region region, Set<EntityType<?>> candidates) {
        FIRST_ARRIVALS.forEach((type, condition) -> {
            if (!candidates.contains(type) && condition.test(player, region)) {
                candidates.add(type);
            }
        });
        Professions.REQUIRED.forEach((type, condition) -> {
            if (condition.getAsBoolean()) candidates.add(type);
        });
    }

    /// 首次入住、重生和请柬均需满足的进度或节日条件。
    public static boolean allowsArrival(EntityType<?> type) {
        BooleanSupplier condition = Professions.REQUIRED.get(type);
        return condition == null || condition.getAsBoolean();
    }

    /// 返回变种所属职业，生成、救援与选房共用这一归属，不合并性别专属对话与偏好。
    public static EntityType<?> getProfession(EntityType<?> type) {
        return type == null ? null : Professions.VARIANTS.getOrDefault(type, type);
    }

    /// 比较职业身份；普通 NPC 和未登记额外变种的类型默认只与自身同族。
    public static boolean isSameProfession(EntityType<?> first, EntityType<?> second) {
        return first != null && second != null && getProfession(first) == getProfession(second);
    }

    /// 必须有空房才能入住的职业不参与每日无房到访。
    public static boolean requiresVacantHouse(EntityType<?> type) {
        return type == PIRATE.get() || type == SANTA_CLAUS.get() || type == LIAISON.get()
                || type == PRINCESS.get() || type == PARTY_GIRL.get();
    }

    /// 访客不参与常住居民的回归和幸福度计算。
    public static boolean isVisitor(EntityType<?> type) {
        for (var visitor : VISITORS) {
            if (visitor.get() == type) return true;
        }
        return false;
    }

    /// 常驻职业不含访客、城镇宠物和重复的职业变种。
    public static Set<EntityType<?>> residentProfessions() {
        return Professions.RESIDENTS;
    }

    public static boolean isResident(EntityType<?> type) {
        return residentProfessions().contains(getProfession(type));
    }

    /// 城镇人口包含老人、旅商和城镇宠物，排除骷髅商人。
    public static boolean countsForTown(EntityType<?> type) {
        return type != SKELETON_MERCHANT.get();
    }

    /// 常规 NPC（含老人和游商）支持微光外观，城镇史莱姆保留自身的宠物转换规则。
    public static boolean hasShimmerAppearance(EntityType<?> type) {
        return TOWN_SLIMES.stream().noneMatch(entry -> entry.get() == type)
                && ENTITIES.getEntries().stream().anyMatch(entry -> entry.get() == type);
    }

    private static <T extends BaseNPC> DeferredHolder<EntityType<?>, EntityType<T>> register(
            String id, String chineseName, EntityType.EntityFactory<T> factory, float width, float height
    ) {
        return register(id, chineseName, factory, width, height, null);
    }

    /// 在延迟注册回调内绑定职业与首次入住条件，避免提前读取注册项。
    private static <T extends BaseNPC> DeferredHolder<EntityType<?>, EntityType<T>> register(
            String id, String chineseName, EntityType.EntityFactory<T> factory, float width, float height,
            @Nullable BiPredicate<ServerPlayer, Region> firstArrival
    ) {
        DeferredHolder<EntityType<?>, EntityType<T>> entry = ENTITIES.register(id, key -> {
            EntityType<T> type = EntityType.Builder.of(factory, MobCategory.CREATURE)
                    .sized(width, height).clientTrackingRange(10).build(key.toString());
            if (firstArrival != null) FIRST_ARRIVALS.put(type, firstArrival);
            return type;
        });
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    /// 等注册完成后再解析职业归属和持续生效的入住条件。
    private static final class Professions {
        private static final Map<EntityType<?>, EntityType<?>> VARIANTS = Map.of(FEMALE_ANGLER.get(), ANGLER.get());
        private static final Set<EntityType<?>> RESIDENTS = ENTITIES.getEntries().stream()
                .filter(entry -> !TOWN_SLIMES.contains(entry))
                .map(entry -> entry.get())
                .filter(type -> !isVisitor(type) && !VARIANTS.containsKey(type))
                .collect(Collectors.toUnmodifiableSet());
        private static final Map<EntityType<?>, BooleanSupplier> REQUIRED = Map.of(
                PIRATE.get(), PirateNPC::canMoveIn,
                LIAISON.get(), NPCSpawner.INSTANCE::hasWonRaid,
                SANTA_CLAUS.get(), SantaClausNPC::canMoveIn
        );
    }
}
