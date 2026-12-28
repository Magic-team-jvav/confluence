package org.confluence.mod.common.item.whip;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.LibAttributes;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.Confluence;
import org.confluence.mod.api.item.IWeaponTooltip;
import org.confluence.mod.api.whip.WhipAppearance;
import org.confluence.mod.api.whip.WhipDirectHitContext;
import org.confluence.mod.api.whip.WhipFriendlyHitContext;
import org.confluence.mod.api.whip.WhipSegment;
import org.confluence.mod.api.whip.curve.WhipCurve;
import org.confluence.mod.api.whip.curve.WhipCurves;
import org.confluence.mod.common.attachment.WhipMarkTracker;
import org.confluence.mod.common.entity.projectile.whip.WhipAttackEntity;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.summoner.summonMark.SummonMarkInstance;
import org.confluence.mod.common.summoner.summonMark.SummonMarkType;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.wrapper.world.entity.PortEquipmentSlotGroup;
import org.mesdag.portlib.wrapper.world.entity.ai.attributes.PortAttributeModifier;
import org.mesdag.portlib.wrapper.world.item.component.PortItemAttributeModifiers;

import java.util.Objects;
import java.util.function.ObjDoubleConsumer;
import java.util.function.Supplier;

// 鞭子的共享挥动流程；具体数值、命中行为和外观由各物品类提供。
public class BaseWhipItem extends Item implements IWeaponTooltip {
    private final float baseDamage;
    private final int durationTicks;
    private final int hitCooldownTicks;
    private final float retention;
    private final float minimumDamage;
    private final Supplier<? extends SummonMarkType> summonMarkType;
    private final WhipAppearance appearance;

    public BaseWhipItem(String name, ModRarity rarity, float baseDamage, float attackSpeedModifier, float range, int hitCooldownTicks, Supplier<? extends SummonMarkType> summonMarkType) {
        // 默认外观沿用 1.21 的十六像素分段模型。
        this(baseDamage, rarity, attackSpeedModifier, range, hitCooldownTicks, summonMarkType,
                WhipAppearance.segments(WhipSegment.fixedSpacing(Confluence.asResource("item/whip/" + name), 16)));
    }

    /// retention 为连续命中后保留的伤害比例，headName 为空时整条鞭子使用同一模型。
    public BaseWhipItem(
            String name, @Nullable String headName, ModRarity rarity, float baseDamage, float speed,
            float range, int cooldown, Supplier<? extends SummonMarkType> mark, float retention
    ) {
        this(
                baseDamage, rarity, speed, range, cooldown, mark,
                WhipAppearance.segments(headName == null
                        ? WhipSegment.fixedSpacing(Confluence.asResource("item/whip/" + name), 16)
                        : WhipSegment.fixedSpacing(Confluence.asResource("item/whip/" + name), 16, Confluence.asResource("item/whip/" + headName))),
                retention, 0
        );
    }

    public BaseWhipItem(
            float baseDamage, ModRarity rarity, float attackSpeedModifier, float range, int hitCooldownTicks,
            Supplier<? extends SummonMarkType> summonMarkType, WhipAppearance appearance
    ) {
        this(baseDamage, rarity, attackSpeedModifier, range, hitCooldownTicks, summonMarkType, appearance, 0.8F, 0.2F);
    }

    private BaseWhipItem(
            float baseDamage, ModRarity rarity, float attackSpeedModifier, float range, int hitCooldownTicks,
            Supplier<? extends SummonMarkType> summonMarkType, WhipAppearance appearance, float retention, float minimumDamage
    ) {
        super(createProperties(attackSpeedModifier, range, rarity));
        this.baseDamage = baseDamage;
        this.retention = retention;
        this.minimumDamage = minimumDamage;
        this.durationTicks = Math.max(1, (int) Math.ceil(80.0 / (4.0 * (1.0 + attackSpeedModifier))));
        this.hitCooldownTicks = hitCooldownTicks;
        this.summonMarkType = Objects.requireNonNull(summonMarkType);
        this.appearance = Objects.requireNonNull(appearance);
    }

    private static Properties createProperties(float attackSpeedModifier, float range, ModRarity rarity) {
        PortItemAttributeModifiers attributes = PortItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_SPEED, new PortAttributeModifier(Confluence.asResource("whip_attack_speed_modifier"), attackSpeedModifier, PortAttributeModifier.Operation.ADD_MULTIPLIED_BASE), PortEquipmentSlotGroup.MAINHAND)
                .add(ConfluenceMagicLib.WHIP_RANGE, new PortAttributeModifier(Confluence.asResource("whip_range_modifier"), range, PortAttributeModifier.Operation.ADD_MULTIPLIED_BASE), PortEquipmentSlotGroup.MAINHAND)
                .build();
        return new Properties().stacksTo(1).unbreakable().attributes(attributes).component(ConfluenceMagicLib.MOD_RARITY, rarity);
    }

    public SummonMarkType getSummonMarkType() {
        return summonMarkType.get();
    }

    public float baseDamage() {return baseDamage;}

    public int durationTicks() {return durationTicks;}

    public int hitCooldownTicks() {return hitCooldownTicks;}

    public float damageFalloff() {
        return retention;
    }

    public float minimumDamageMultiplier() {
        return minimumDamage;
    }

    public void onTagApplied(WhipAttackEntity attack, WhipDirectHitContext context, WhipMarkTracker tracker, SummonMarkInstance mark) {
        WhipEffects.apply(attack, context, tracker, mark);
    }

    public boolean penetratesBlocks() {return false;}

    public WhipCurve curve() {return WhipCurves.DEFAULT;}

    public void onDirectHit(WhipDirectHitContext context) {}

    /// 针对单个目标的额外伤害倍率，默认 1。风鞭按与目标的高度差加成。
    public float damageMultiplierForTarget(Player owner, LivingEntity target) {
        return 1.0F;
    }

    public boolean canHitFriendlySummons() {return false;}

    public void onFriendlyHit(WhipFriendlyHitContext context) {}

    public WhipAppearance appearance() {
        return appearance;
    }

    /// 鞭身分段是否使用自发光且不受光照影响的渲染方式。
    public boolean glowing() {
        return false;
    }

    /// 鞭身分段是否启用背面剔除（只绘制朝外表面）；负体积外壳模型需要开启。
    public boolean cullFaces() {
        return false;
    }

    /// 分段模型是否在渲染时上下翻转 180°，用于修正模型 Y 轴方向相反的情况。
    public boolean flipModelY() {
        return false;
    }

    /// 所有输入入口都经过服务端会话，不能通过连点或切换鞭子叠加攻击。
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            WhipSession.requestSwing(serverPlayer, hand);
        }
        // 仅在服务端实际创建攻击时挥手，拒绝续发时不能触发原版空挥动画。
        return InteractionResultHolder.consume(stack);
    }

    @Nullable WhipAttackEntity createAttack(ServerPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        WhipAttackEntity attack = new WhipAttackEntity(ModEntities.WHIP_ATTACK.get(), player.level());
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        attack.setOwner(player);
        attack.setDamage(baseDamage() * (float) player.getAttributeValue(LibAttributes.getSummonDamage()));
        attack.initialize(stack, player.getLookAngle(), arm, resolveDurationTicks(player), (float) player.getAttributeValue(ConfluenceMagicLib.WHIP_RANGE));
        attack.setPos(handPosition(player, arm, 1.0F));
        if (!player.level().addFreshEntity(attack)) return null;
        player.swing(hand, true);
        player.awardStat(Stats.ITEM_USED.get(this));
        return attack;
    }

    public static float swingStep(Player player) {
        double speed = player.getAttributeValue(Attributes.ATTACK_SPEED);
        // 仅影响挥鞭速度，不给近战武器添加攻速属性。
        speed *= WhipEffects.speedMultiplier(player);
        return (float) Mth.clamp(speed / 80.0, 0.0, 1.0);
    }

    /// 按 1.21 的公式把玩家当前攻击速度换算为一次完整挥鞭所需的 tick 数。
    /// 物品本身、词缀、盔甲和状态效果对攻击速度的修改都会在读取属性时自然合并。
    public static int resolveDurationTicks(Player player) {
        float step = swingStep(player);
        return step > 0.0F ? Math.max(1, (int) Math.ceil(1.0 / step)) : Integer.MAX_VALUE;
    }

    /// 将泰拉源码的 useTime（60 tick/秒）换算为 Minecraft 的攻速修饰符（20 tick/秒）。
    ///
    /// 玩家基础攻速为 4，挥鞭每 tick 推进 attackSpeed / 80，因此一次完整挥动耗时 useTime / 3 刻。
    public static float attackSpeedModifierForUseTime(int useTimeTicks) {
        if (useTimeTicks <= 0) {
            throw new IllegalArgumentException("Whip use time must be positive");
        }
        return 60.0F / useTimeTicks - 1.0F;
    }

    /// 逻辑与渲染共享持手锚点，避免第一人称另行变形鞭根。
    public static Vec3 handPosition(Player player, HumanoidArm arm, float partialTick) {
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float yaw = Mth.rotLerp(partialTick, player.yRotO, player.getYRot());
        float pitch = Mth.lerp(partialTick, player.xRotO, player.getXRot());
        Vec3 forward = Vec3.directionFromRotation(pitch, yaw);
        Vec3 right = Vec3.directionFromRotation(0.0F, yaw + 90.0F);
        Vec3 up = right.cross(forward).normalize();
        float scale = player.getScale();
        // 前后和高低偏移都跟随俯仰，直上直下时仍由 yaw 确定左右手方向。
        return player.getEyePosition(partialTick).add(right.scale(side * 0.25 * scale)).add(forward.scale(0.4 * scale)).add(up.scale(-0.45 * scale));
    }

    @Override
    public Attribute getTooltipDamageAttribute() {
        return LibAttributes.getSummonDamage().value();
    }

    @Override
    public double getTooltipDamage(ItemStack stack, double attributeValue) {
        return baseDamage * attributeValue;
    }

    @Override
    public void forEachTooltipStat(ItemStack stack, ObjDoubleConsumer<String> consumer) {
        float damage = getSummonMarkType().additionalDamage();
        if (damage > 0) {
            consumer.accept("prefix.confluence.tooltip.summon_tag_damage", damage);
        }
    }

    @Override
    public double getTooltipAttackSpeed(ItemStack stack, double attributeValue) {
        float step = (float) Mth.clamp(attributeValue / 80.0, 0.0, 1.0);
        return step > 0.0F ? 20.0 / Math.max(1, Math.ceil(1.0 / step)) : 0.0;
    }

    @Override
    public double getTooltipAttackSpeed(ItemStack stack, double attributeValue, Player player) {
        return getTooltipAttackSpeed(stack, player == null ? attributeValue : attributeValue * WhipEffects.speedMultiplier(player));
    }
}
