package org.confluence.mod.common.item.flail;

import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.registries.ForgeRegistries;
import org.confluence.lib.common.LibAttributes;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.lib.common.item.TooltipItem;
import org.confluence.mod.Confluence;
import org.confluence.mod.api.item.IWeaponTooltip;
import org.confluence.mod.client.renderer.item.BaseFlailItemRenderer;
import org.confluence.mod.common.entity.flail.BaseFlailEntity;
import org.confluence.mod.common.init.ModSoundEvents;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.item.ModItems;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.wrapper.world.entity.PortEquipmentSlotGroup;
import org.mesdag.portlib.wrapper.world.entity.ai.attributes.PortAttributeModifier;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;
import java.util.function.Supplier;

/// 链锤的固定属性、实体创建和物品效果。
///
/// 按下主动作键时创建并旋转链锤，松开时投出；再次按下可让投出或回收中的链锤落入停留阶段，
/// 再次松开则收回。
public class BaseFlailItem extends TooltipItem implements GeoItem, IWeaponTooltip {
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final Parameters parameters;

    public BaseFlailItem(Parameters parameters, ModRarity rarity) {
        super(new Properties().stacksTo(1), rarity, "");
        this.parameters = parameters;
        addAttributeModifiers(builder -> builder.add(
                LibAttributes.getAttackDamage(),
                new PortAttributeModifier(ModItems.BASE_ATTACK_DAMAGE_ID, parameters.baseDamage() - 1.0, PortAttributeModifier.Operation.ADD_VALUE),
                PortEquipmentSlotGroup.MAINHAND
        ));
    }

    public Parameters parameters() {
        return parameters;
    }

    /// 创建本次控制的链球。实体类型无效或世界拒绝生成时返回 null。
    public @Nullable BaseFlailEntity spawnFlail(ServerPlayer player, ItemStack stack) {
        EntityType<?> type = getFlailEntityType(parameters);
        if (type == null || !(type.create(player.level()) instanceof BaseFlailEntity flail)) {
            return null;
        }
        flail.init(player, stack, this);
        if (!player.level().addFreshEntity(flail)) {
            return null;
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), parameters.getSoundEvent(), SoundSource.PLAYERS, 1.0F, 1.0F);
        return flail;
    }

    public boolean canSwitchMode() {
        return false;
    }

    public void switchMode(ItemStack stack) {
    }

    public boolean isAutoSwing() {
        return parameters.behavior().autoSwing();
    }

    public boolean isProjectileMode(ItemStack stack) {
        return false;
    }

    public float getLaunchDamageRatio(ItemStack stack) {
        return 1.0F;
    }

    /// 链锤实体成功造成伤害后的物品扩展点。
    ///
    /// 普通链锤保持空实现；拥有点燃、减益或附属弹幕的链锤通过具体物品子类覆盖。
    /// 该回调只在服务端真实伤害成功后执行一次，不参与组件序列化。
    public void onFlailHit(Player owner, LivingEntity target, BaseFlailEntity flail) {
    }

    /// 服务端在位移前后调用，物品可更新本次链锤的命中效果状态。
    public void onFlailTick(Player owner, BaseFlailEntity flail) {
    }

    /// 根据本次链锤的同步状态选择贴图，不改变武器参数或模型。
    public @Nullable ResourceLocation getFlailTexture(BaseFlailEntity flail) {
        Parameters parameters = flail.parameters();
        return parameters == null ? null : parameters.ballTexture();
    }

    /// 链锤从旋转阶段投出的瞬间触发的物品扩展点。
    ///
    /// 普通链锤保持空实现；需要在投出时附带效果的链锤通过具体物品子类覆盖，
    /// 例如风锚在投出位置召唤一枚痛苦飓风。只在服务端真正投出时调用一次。
    public void onFlailLaunch(Player owner, BaseFlailEntity flail) {
    }

    /// 持有连枷时始终禁用挖掘
    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    @Override
    public boolean onEntitySwing(ItemStack stack, LivingEntity entity) {
        return true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    /// 手持时仅由公共 Geo 渲染器绘制连枷手柄。
    ///
    /// 弹头和锁链属于世界中的连枷实体，不能再次作为完整物品贴在玩家手上；物品栏、掉落物
    /// 与展示框仍由物品模型中的二维图标负责。
    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private BaseFlailItemRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    this.renderer = new BaseFlailItemRenderer(BaseFlailItem.this);
                }
                return renderer;
            }
        });
    }

    @Override
    public double getTooltipAttackSpeed(ItemStack stack, double attributeValue) {
        int interval = isAutoSwing() ? parameters.getAutoSwingInterval(attributeValue) : parameters.getCooldown(attributeValue);
        return interval > 0 ? 20.0 / interval : 0.0;
    }

    protected @Nullable EntityType<?> getFlailEntityType(Parameters parameters) {
        return ForgeRegistries.ENTITY_TYPES.getValue(parameters.projType());
    }

    /// 链锤的固定物品参数；由物品持有，不写入 ItemStack 数据组件。
    ///
    /// @param baseDamage 基础攻击伤害，包含玩家默认的 1 点攻击力
    /// @param spinRadius   旋转阶段绕玩家手部运动的半径
    /// @param spinSpeed    每 tick 增加的旋转弧度
    /// @param throwSpeed   投出时的初始速度
    /// @param maxDistance  自动进入收回阶段的最大距离
    /// @param retractSpeed 收回速度
    /// @param gravity      停留阶段的重力加速度
    /// @param cooldown     投出后的物品冷却 tick
    /// @param bounceFactor 普通链球碰墙转入停留阶段时的反弹速度比例
    /// @param soundEvent   使用音效
    /// @param projType     链锤实体类型
    /// @param ballTexture  球体模型纹理
    /// @param chainTexture 链条分段纹理
    /// @param behavior     发射与自动挥舞行为
    public record Parameters(
            float baseDamage,
            float spinRadius,
            float spinSpeed,
            float throwSpeed,
            float maxDistance,
            float retractSpeed,
            float gravity,
            int cooldown,
            float bounceFactor,
            ResourceLocation soundEvent,
            ResourceLocation projType,
            ResourceLocation ballTexture,
            ResourceLocation chainTexture,
            Behavior behavior) {

        public static final Supplier<Parameters> MACE = preset("mace", 11.0F, 1.2F, 1.2F, 1.2F, 8.0F, 1.0F, 0.05F, false);
        public static final Supplier<Parameters> FLAMING_MACE = preset("flaming_mace", 11.0F, 1.2F, 1.2F, 1.2F, 8.0F, 1.0F, 0.05F, false);
        public static final Supplier<Parameters> WIND_ANCHOR = preset("wind_anchor", 13.0F, 1.2F, 0.9F, 1.0F, 10.0F, 0.9F, 0.05F, true);
        public static final Supplier<Parameters> GUARDIAN_FLAIL = preset("guardian_flail", 15.0F, 1.3F, 1.3F, 1.3F, 11.0F, 1.2F, 0.04F, true, ModEntities.GUARDIAN_FLAIL_ENTITY.getId());
        public static final Supplier<Parameters> ANCIENT_GUARDIAN_FLAIL = preset("ancient_guardian_flail", 15.0F, 1.3F, 1.3F, 1.3F, 14.0F, 1.2F, 0.04F, true, ModEntities.ANCIENT_GUARDIAN_FLAIL_ENTITY.getId());
        public static final Supplier<Parameters> BALL_O_HURT = preset("ball_o_hurt", 17.0F, 1.2F, 1.5F, 1.3F, 11.0F, 1.0F, 0.2F, true);
        public static final Supplier<Parameters> THE_MEATBALL = preset("the_meatball", 19.0F, 1.2F, 1.5F, 1.3F, 13.0F, 1.0F, 0.2F, true);
        public static final Supplier<Parameters> BLUE_MOON = preset("blue_moon", 29.0F, 1.2F, 1.5F, 1.3F, 20.0F, 1.0F, 0.2F, true);
        public static final Supplier<Parameters> SUNFURY = preset("sunfury", 34.0F, 1.2F, 1.5F, 1.3F, 23.0F, 1.0F, 0.2F, true);
        public static final Supplier<Parameters> DAO_OF_POW = preset("dao_of_pow", 52.0F, 1.2F, 1.5F, 1.3F, 26.0F, 1.0F, 0.2F, true);
        public static final Supplier<Parameters> FLOWER_POWER = preset("flower_power", 67.0F, 1.2F, 1.5F, 1.3F, 26.0F, 1.0F, 0.2F, true, ModEntities.FLOWER_POWER_FLAIL.getId());
        public static final Supplier<Parameters> DRIPPLER_CRIPPLER = preset("drippler_crippler", 55.0F, 1.2F, 1.5F, 1.3F, 20.0F, 1.0F, 0.2F, true, ModEntities.DRIPPLER_CRIPPLER_FLAIL.getId());
        public static final Supplier<Parameters> FLAIRON = preset("flairon", 67.0F, 1.2F, 1.8F, 1.8F, 25.0F, 1.5F, 0.2F, true, ModEntities.FLAIRON_FLAIL.getId());
        public static final Supplier<Parameters> CHAIN_KNIFE = () -> new Parameters(
                6.0F, 1.2F, 1.2F, 1.3F, 10.0F, 1.0F, 0.0F,
                20, 0.3F, ModSoundEvents.REGULAR_STAFF_SHOOT_2.getId(),
                ModEntities.CHAIN_KNIFE_FLAIL.getId(), Confluence.asResource("textures/entity/projectile/chain_knife.png"),
                Confluence.asResource("textures/block/decorative/chain_knife.png"),
                new Behavior(0.3F, true, 13, false, 0, false));
        public static final Supplier<Parameters> CHAIN_GUILLOTINES = launchedPreset(
                "chain_guillotines", 30.0F, 0.3F, 1.5F, 1.3F, 32.0F, 2.6F,
                new Behavior(0.3F, true, 13, true, 0, false));
        public static final Supplier<Parameters> GOLEM_FIST = launchedPreset(
                "golem_fist", 45.0F, 1.0F, 2.5F, 1.75F, 31.25F, 2.5F,
                new Behavior(1.0F, true, 8, true, 1, true));
        public static final Supplier<Parameters> KO_CANNON = launchedPreset(
                "ko_cannon", 20.0F, 0.45F, 2.0F, 0.95F, 17.0F, 2.5F,
                new Behavior(0.45F, true, 0, true, 1, true));
        public static final Supplier<Parameters> ANCHOR = () -> new Parameters(
                35.0F, 1.2F, 1.2F, 1.3F, 100.0F, 1.0F, 0.05F,
                20, 0.3F, ModSoundEvents.REGULAR_STAFF_SHOOT_2.getId(),
                ModEntities.ANCHOR_FLAIL.getId(), Confluence.asResource("textures/entity/projectile/anchor.png"),
                Confluence.asResource("textures/block/decorative/anchor.png"),
                new Behavior(0.8F, true, 13, false, 0, false));

        public SoundEvent getSoundEvent() {
            return BuiltInRegistries.SOUND_EVENT.get(soundEvent);
        }

        /// 获取修正后的投掷速度（受远程速度属性影响）
        public float getVelocity(LivingEntity living) {
            float velocity = throwSpeed;
            AttributeInstance instance = living.getAttribute(LibAttributes.getRangedVelocity().value());
            if (instance != null) {
                return velocity * (float) instance.getValue();
            }
            return velocity;
        }

        /// 获取修正后的冷却时间（受攻击速度属性影响）
        public int getCooldown(LivingEntity living) {
            return getCooldown(living.getAttributeValue(Attributes.ATTACK_SPEED));
        }

        /// 获取修正后的挥舞速度（受近战速度属性影响）
        public float getSpinSpeed(LivingEntity living) {
            AttributeInstance instance = living.getAttribute(Attributes.ATTACK_SPEED);
            if (instance != null) {
                return spinSpeed * (float) instance.getValue() / 4.0f;
            }
            return spinSpeed;
        }

        /// 获取自动挥舞间隔；0 表示由射弹回收时机限制射速。
        public int getAutoSwingInterval(LivingEntity living) {
            return getAutoSwingInterval(living.getAttributeValue(Attributes.ATTACK_SPEED));
        }

        private static Supplier<Parameters> preset(String id, float baseDamage, float spinRadius, float spinSpeed, float throwSpeed, float maxDistance, float retractSpeed, float gravity, boolean customChain) {
            return preset(id, baseDamage, spinRadius, spinSpeed, throwSpeed, maxDistance, retractSpeed, gravity, customChain, ModEntities.FLAIL_ENTITY.getId());
        }

        private static Supplier<Parameters> preset(
                String id,
                float baseDamage,
                float spinRadius,
                float spinSpeed,
                float throwSpeed,
                float maxDistance,
                float retractSpeed,
                float gravity,
                boolean customChain,
                ResourceLocation entityType) {
            ResourceLocation ballTexture = Confluence.asResource("textures/entity/projectile/" + id + ".png");
            ResourceLocation chainTexture = customChain
                    ? Confluence.asResource("textures/block/decorative/" + id + ".png")
                    : ResourceLocation.withDefaultNamespace("textures/block/chain.png");
            return () -> new Parameters(baseDamage, spinRadius, spinSpeed, throwSpeed, maxDistance, retractSpeed, gravity, 20, 0.3F, ModSoundEvents.REGULAR_STAFF_SHOOT_2.getId(), entityType, ballTexture, chainTexture, Behavior.NORMAL);
        }

        private static Supplier<Parameters> launchedPreset(
                String id,
                float baseDamage,
                float knockback,
                float spinSpeed,
                float throwSpeed,
                float maxDistance,
                float retractSpeed,
                Behavior behavior) {
            ResourceLocation ballTexture = Confluence.asResource("textures/entity/projectile/" + id + ".png");
            ResourceLocation chainTexture = Confluence.asResource("textures/block/decorative/" + id + ".png");
            return () -> new Parameters(
                    baseDamage, 1.2F, spinSpeed, throwSpeed, maxDistance, retractSpeed, 0.0F,
                    20, 0.3F, ModSoundEvents.REGULAR_STAFF_SHOOT_2.getId(),
                    ModEntities.FLAIL_ENTITY.getId(), ballTexture, chainTexture,
                    new Behavior(knockback, behavior.launchMode(), behavior.autoSwingInterval(), behavior.autoSwing(), behavior.autoSwingMaxActive(), behavior.retractOnHitEntity()));
        }

        private int getCooldown(double attackSpeed) {
            return Math.max(cooldown - (int) (attackSpeed / 3.0), 0);
        }

        private int getAutoSwingInterval(double attackSpeed) {
            if (behavior.autoSwingInterval() <= 0) {
                return 0;
            }
            return Math.max(2, Math.round(behavior.autoSwingInterval() / Math.max(0.05F, (float) attackSpeed / 4.0F)));
        }
    }

    /// 链锤的发射、自动挥舞与命中收回规则。
    public record Behavior(
            float knockback,
            boolean launchMode,
            int autoSwingInterval,
            boolean autoSwing,
            int autoSwingMaxActive,
            boolean retractOnHitEntity) {
        public static final Behavior NORMAL = new Behavior(0.3F, false, 13, false, 0, false);
    }
}
