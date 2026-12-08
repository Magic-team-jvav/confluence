package org.confluence.mod.common.worldgen.biome.injector;

import net.minecraft.core.Holder;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.SurfaceRules;
import org.confluence.mod.util.OverworldUtils;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReferenceArray;

public final class SurfaceRuleRegistry {
    public enum Stage {
        PREPEND,
        APPEND
    }

    public enum Category {
        OVERWORLD,
        NETHER,
        END
    }

    private record Rule(String owner, Stage stage, int priority, SurfaceRules.RuleSource source) {}

    /// 缓存条目。`vanilla` 用**身份**比较：`NoiseGeneratorSettings#surfaceRule()` 每次返回的是
    /// 字段里存的同一个对象，别人改写字段则换成新对象，身份比较正好区分「有没有变」。
    private record Composition(SurfaceRules.RuleSource vanilla, long version, SurfaceRules.RuleSource composed) {}

    private static final Map<Category, List<Rule>> RULES = new EnumMap<>(Category.class);

    /// 规则表每次增删都自增。缓存靠它判断「注册表有没有变」，避免在 `add` / `remove` 里
    /// 逐个去清理缓存（注册表本身不是热路径，缓存是）。
    private static final AtomicLong VERSION = new AtomicLong();

    /// 下标 = {@link Category#ordinal()}。用 `AtomicReferenceArray` 而不是 `Map`：
    /// 读路径无锁、无哈希、无装箱，写入也只是一次 CAS。
    private static final AtomicReferenceArray<Composition> COMPOSITIONS = new AtomicReferenceArray<>(Category.values().length);

    static {
        for (Category category : Category.values()) {
            RULES.put(category, new CopyOnWriteArrayList<>());
        }
    }

    private SurfaceRuleRegistry() {}

    /// 注册一条规则。
    ///
    /// ## 替换语义
    ///
    /// 重复注册的判定键是 **(owner, stage, priority)** 三元组，不是单独的 owner。
    /// 这一点很关键：同一个模组在同一维度上经常要注册多条规则
    /// （例如「本模组群系的地表」和「改写原版群系的地表」），
    /// 如果只按 owner 去重，后一条会把前一条静默删掉。
    /// 按三元组去重则既能容纳多条，又能让重复调用 `bootstrap()` 不会累积重复项。
    ///
    /// @param owner    注册方标识，用于成组移除
    /// @param priority 越大越先被求值（优先级越高）
    public static void add(Category category, String owner, Stage stage, int priority, SurfaceRules.RuleSource source) {
        List<Rule> rules = RULES.get(category);
        rules.removeIf(rule -> rule.owner().equals(owner) && rule.stage() == stage && rule.priority() == priority);
        rules.add(new Rule(owner, stage, priority, source));
        VERSION.incrementAndGet();
    }

    /// 移除某个注册方在该类别下的**全部**规则。
    public static void remove(Category category, String owner) {
        if (RULES.get(category).removeIf(rule -> rule.owner().equals(owner))) {
            VERSION.incrementAndGet();
        }
    }

    /// 移除某个注册方在该类别下指定优先级的那一条。
    public static void remove(Category category, String owner, Stage stage, int priority) {
        if (RULES.get(category).removeIf(rule -> rule.owner().equals(owner) && rule.stage() == stage && rule.priority() == priority)) {
            VERSION.incrementAndGet();
        }
    }

    /// 供启动日志使用的描述，用来确认「到底注册进去了几条」。
    public static String describe(Category category) {
        List<Rule> rules = RULES.get(category);
        if (rules.isEmpty()) return "<none>";
        StringBuilder builder = new StringBuilder();
        for (Rule rule : rules) {
            if (!builder.isEmpty()) builder.append(", ");
            builder.append(rule.owner()).append('(').append(rule.stage()).append(",p=").append(rule.priority()).append(')');
        }
        return builder.toString();
    }

    public static boolean hasRules(Category category) {
        return !RULES.get(category).isEmpty();
    }

    /// 把**此刻的**原版规则与注册的规则拼成最终规则源。没有任何注册时直接返回传入对象。
    ///
    /// 参数必须传读取现场拿到的那份规则（而不是 install 时缓存下来的），否则晚到的
    /// 地表规则注入会被丢掉，见类文档。可以按区块反复调用：命中缓存时只有两次指针比较
    /// 加一次 `long` 比较。
    public static SurfaceRules.RuleSource compose(Category category, SurfaceRules.RuleSource vanilla) {
        List<Rule> rules = RULES.get(category);
        if (rules.isEmpty()) return vanilla;

        long version = VERSION.get();
        Composition cached = COMPOSITIONS.get(category.ordinal());
        if (cached != null && cached.vanilla() == vanilla && cached.version() == version) {
            return cached.composed();
        }

        List<SurfaceRules.RuleSource> prepend = collect(rules, Stage.PREPEND);
        List<SurfaceRules.RuleSource> append = collect(rules, Stage.APPEND);
        if (prepend.isEmpty() && append.isEmpty()) return vanilla;

        List<SurfaceRules.RuleSource> sequence = new ArrayList<>(prepend.size() + append.size() + 1);
        sequence.addAll(prepend);
        sequence.add(vanilla);
        sequence.addAll(append);
        SurfaceRules.RuleSource composed = SurfaceRules.sequence(sequence.toArray(SurfaceRules.RuleSource[]::new));
        COMPOSITIONS.set(category.ordinal(), new Composition(vanilla, version, composed));
        return composed;
    }

    private static List<SurfaceRules.RuleSource> collect(List<Rule> rules, Stage stage) {
        return rules.stream()
                .filter(rule -> rule.stage() == stage)
                .sorted(Comparator.comparingInt(Rule::priority).reversed())
                .map(Rule::source)
                .toList();
    }

    /// 按维度类型解析类别。`ConfluenceBiomeInjector#install` 用它给每个 `LevelStem`
    /// 生成器登记规则类别；返回 `null` 表示该维度不在本框架覆盖范围内，规则源保持原样。
    @Nullable
    public static Category categoryOf(Holder<DimensionType> dimensionType) {
        if (dimensionType.is(OverworldUtils.dimensionType())) return Category.OVERWORLD;
        if (dimensionType.is(OverworldUtils.underworldType())) return Category.NETHER;
        if (dimensionType.is(BuiltinDimensionTypes.END)) return Category.END;
        return null;
    }
}
