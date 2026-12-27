package org.confluence.mod.common.component.prefix;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.Util;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import org.confluence.lib.common.LibAttributes;
import org.confluence.mod.Confluence;
import org.confluence.mod.api.event.item.PrefixPoolEvent;
import org.confluence.mod.common.init.ModTags;
import org.confluence.mod.common.init.item.YoyoItems;
import org.confluence.mod.common.item.crossbow.BaseTerraRepeaterItem;
import org.confluence.mod.common.item.gun.BaseGun;
import org.confluence.mod.common.item.summon.SummonerWeaponItem;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.network.codec.PortByteBufCodecs;
import org.mesdag.portlib.network.codec.PortStreamCodec;

import java.util.*;
import java.util.function.Predicate;

import static org.confluence.mod.common.component.prefix.ModPrefix.*;

public enum PrefixType implements StringRepresentable {
    UNIVERSAL("universal"),
    MELEE(prefix -> prefix != Melee.LEGENDARY2, "universal", "common", "melee"),
    RANGED(prefix -> prefix != Common.DEADLY, "universal", "common", "ranged"),
    MAGIC("universal", "common", "magic"),
    SUMMON(prefix -> !(prefix instanceof Universal universal) || universal.criticalChance() == 0, "universal", "summon"),
    ACCESSORY("accessory"),
    UNKNOWN,
    SOUL("universal", "soul");

    public static final Codec<PrefixType> CODEC = StringRepresentable.fromEnum(PrefixType::values);
    public static final PortStreamCodec<ByteBuf, PrefixType> STREAM_CODEC = PortStreamCodec.composite(PortByteBufCodecs.VAR_INT, PrefixType::ordinal, PrefixType::byId);
    private static final PrefixType[] VALUES = values();
    private final List<ModPrefix> available;
    private final List<ModPrefix> withoutKnockback;

    PrefixType(String... groups) {
        this(prefix -> true, groups);
    }

    PrefixType(Predicate<ModPrefix> eligible, String... groups) {
        List<ModPrefix> prefixes = new ArrayList<>();
        for (String group : groups) {
            Map<String, ? extends ModPrefix> members = GROUPS.get(group);
            if (members == null) {
                Confluence.LOGGER.warn("Unknown group for prefix type: {}", group);
                continue;
            }
            members.values().stream().filter(eligible).forEach(prefixes::add);
        }
        available = List.copyOf(prefixes);
        withoutKnockback = available.stream().filter(prefix -> prefix.knockBack() == 0).toList();
    }

    /// 重铸抽取和定轨选项共用这个词条池。
    public List<ModPrefix> getRollablePrefixes(ItemStack stack) {
        if (this == UNKNOWN) return List.of();
        var event = new PrefixPoolEvent(stack, this, new ArrayList<>(defaultPrefixes(stack)));
        return List.copyOf(PortEventHandler.postEventWithReturn(event).getPrefixes());
    }

    public @Nullable ModPrefix randomPrefix(RandomSource random, ItemStack stack) {
        List<ModPrefix> prefixes = getRollablePrefixes(stack);
        return prefixes.isEmpty() ? null : prefixes.get(random.nextInt(prefixes.size()));
    }

    public @Nullable ModPrefix bestPrefix(RandomSource random, ItemStack stack) {
        List<ModPrefix> pool = getRollablePrefixes(stack);
        if (pool.isEmpty()) return null;
        float highestValue = Collections.max(pool, Comparator.comparingDouble(ModPrefix::value)).value();
        List<ModPrefix> best = pool.stream().filter(prefix -> prefix.value() == highestValue).toList();
        return best.get(random.nextInt(best.size()));
    }

    /// 十周年宝箱只从该类别的指定词缀中抽取，仍受物品自身和附属词缀池限制。
    public @Nullable ModPrefix celebrationPrefix(RandomSource random, ItemStack stack) {
        List<ModPrefix> options = switch (this) {
            case ACCESSORY ->
                    List.of(Accessory.WARDING, Accessory.LUCKY, Accessory.MENACING, Accessory.QUICK, Accessory.HAUNTING);
            case MELEE, UNIVERSAL -> List.of(Melee.LEGENDARY, Universal.GODLY, Universal.RUTHLESS);
            case RANGED -> List.of(Ranged.UNREAL, Universal.RUTHLESS, Universal.DEMONIC);
            case MAGIC -> List.of(Magic.MYTHICAL, Universal.RUTHLESS, Universal.DEMONIC);
            case SUMMON ->
                    List.of(Summon.FABLED, Universal.GODLY, Summon.EAGER, Summon.BALLISTIC, Summon.SCRAGGLING);
            case SOUL -> List.of(Soul.TRANSCENDENT);
            case UNKNOWN -> List.of();
        };
        if (options.isEmpty()) return bestPrefix(random, stack);
        List<ModPrefix> pool = getRollablePrefixes(stack);
        List<ModPrefix> eligible = options.stream().filter(pool::contains).toList();
        return eligible.isEmpty() ? null : Util.getRandom(eligible, random);
    }

    @NotNull
    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static PrefixType byId(int id) {
        if (id < 0 || id >= VALUES.length) return UNKNOWN;
        return VALUES[id];
    }

    /// 跨职业词缀按物品所属的词缀池选择伤害属性。通用池使用近战伤害，鞭子使用召唤伤害。
    /// 饰品单独处理各职业加成，未知类型也不指定伤害属性。
    @Nullable Attribute getDamageAttribute(ItemStack stack) {
        return switch (this) {
            case UNIVERSAL, MELEE ->
                    stack.is(ModTags.Items.WHIP) ? LibAttributes.getSummonDamage().value() : LibAttributes.getAttackDamage().value();
            case RANGED -> LibAttributes.getRangedDamage().value();
            case MAGIC -> LibAttributes.getMagicDamage().value();
            case SUMMON -> LibAttributes.getSummonDamage().value();
            case SOUL -> LibAttributes.getSoulDamage().value();
            case ACCESSORY, UNKNOWN -> null;
        };
    }

    private List<ModPrefix> defaultPrefixes(ItemStack stack) {
        // 法器的击退由射弹结算；重铸仅检查该武器是否允许带击退的修饰语。
        if (this == MAGIC)
            return stack.is(ModTags.Items.PREFIX_NO_KNOCKBACK) ? withoutKnockback : available;
        if (this == RANGED || this == SUMMON) {
            return hasKnockback(stack) ? available : withoutKnockback;
        }
        if (this == UNIVERSAL && stack.is(ModTags.Items.YOYO) && stack.is(YoyoItems.TERRARIAN)) {
            List<ModPrefix> prefixes = new ArrayList<>(available);
            prefixes.add(Melee.LEGENDARY2);
            return prefixes;
        }
        return available;
    }

    private static boolean hasKnockback(ItemStack stack) {
        if (stack.getItem() instanceof SummonerWeaponItem<?> summon)
            return summon.getBaseSummonKnockback() > 0;
        if (stack.getItem() instanceof BaseGun gun) return gun.getDefinition().knockback() > 0;
        if (stack.getItem() instanceof BaseTerraRepeaterItem repeater)
            return repeater.getBaseKnockback() > 0;
        return stack.getAttributeModifiers(EquipmentSlot.MAINHAND).containsKey(Attributes.ATTACK_KNOCKBACK);
    }

}
