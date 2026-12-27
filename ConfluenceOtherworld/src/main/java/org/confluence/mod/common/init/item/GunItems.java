package org.confluence.mod.common.init.item;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.confluence.lib.api.animation.first_person.HandAnimationChannel;
import org.confluence.lib.api.animation.first_person.HandAnimationProfile;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.item.BaseBullet;
import org.confluence.mod.common.item.gun.BaseGun;
import org.confluence.mod.common.item.gun.GravityGunItem;
import org.confluence.mod.common.item.gun.PirateWeaponItem;
import org.confluence.mod.common.item.gun.StarCannonItem;
import org.confluence.mod.common.item.gun.definition.BulletBehavior;
import org.confluence.mod.common.item.gun.definition.BulletDefinition;
import org.confluence.mod.common.item.gun.definition.BulletImpactEffect;
import org.confluence.mod.common.item.gun.definition.GunDefinition;
import software.bernie.geckolib.animation.Animation;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import static org.confluence.mod.common.item.gun.definition.BulletImpactEffect.*;

///
///
///
///
public class GunItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Confluence.MODID);
    public static final List<DeferredItem<BaseGun>> GUN_ITEMS = new ArrayList<>();
    public static final List<DeferredItem<BaseBullet>> BULLET_ITEMS = new ArrayList<>();

    /// 稀有度用的是泰拉瑞亚的稀有度色阶：`ModRarity` 的白/蓝/绿/橙/浅红/粉/浅紫/黄绿/黄/青/红/紫
    /// 对应泰拉瑞亚稀有度的第 0~11 层。
    public static final DeferredItem<BaseGun> STAR_CANNON = registerGun("star_cannon", "星星炮", StarCannonItem::new);
    public static final DeferredItem<BaseGun> BLOWGUN = registerGun("blowgun", "吹箭筒", properties -> new BaseGun(properties, GunDefinition.automatic(8, 2.8F, 1.4F, 0.17F, 0.04F, 0, 0.0F, ModRarity.WHITE).withGravity(0.08F)));
    public static final DeferredItem<BaseGun> SNOWBALL_CANNON = registerGun("snowball_cannon", "雪球炮", properties -> new BaseGun(
            properties,
            GunDefinition.automatic(3, 5.0F, 1.4F, 0.05F, 0.04F, 0, 3.0F, ModRarity.BLUE).withGravity(0.05F)));
    public static final DeferredItem<BaseGun> FLINTLOCK_PISTOL = registerGun("flintlock_pistol", "燧发枪", properties -> new BaseGun(properties, GunDefinition.manual(5, 7.0F, 0.7F, 0.05F, 0.10F, 0, 0.0F, ModRarity.BLUE)));
    public static final DeferredItem<BaseGun> THE_UNDERTAKER = registerGun("the_undertaker", "夺命枪", properties -> new BaseGun(properties, GunDefinition.manual(9, 5.5F, 0.75F, 0.1F, 0.04F, 0, 0.0F, ModRarity.BLUE)));
    public static final DeferredItem<BaseGun> MUSKET = registerGun("musket", "火枪", properties -> new BaseGun(properties, GunDefinition.manual(14, 16.0F, 1.1F, 0.25F, 0.12F, 0, 0.0F, ModRarity.BLUE)));
    public static final DeferredItem<BaseGun> MINISHARK = registerGun("minishark", "迷你鲨", properties -> new BaseGun(properties, GunDefinition.automatic(3, 3.4F, 1.0F, 0.0F, 0.04F, 0, 5.0F, ModRarity.GREEN)));
    public static final DeferredItem<BaseGun> BOOMSTICK = registerGun("boomstick", "三发猎枪", properties -> new BaseGun(
            properties,
            GunDefinition.manual(13, 7.0F, 0.66F, 0.28F, 0.04F, 0, 8.0F, ModRarity.GREEN).withShotgunPattern(3, 4)));
    public static final DeferredItem<BaseGun> HAND_GUN = registerGunWithEnglishName("hand_gun", "手枪", "Handgun", properties -> new BaseGun(
            properties,
            GunDefinition.manual(5, 13.0F, 1.25F, 0.15F, 0.04F, 0, 0.0F, ModRarity.GREEN),
            HandAnimationProfile.builder()
                    .channel(HandAnimationChannel.builder("hand_pose")
                            .idle("static_idle")
                            .animation(BaseGun.DRAW_ACTION, "draw", Animation.LoopType.PLAY_ONCE)
                            .animation(BaseGun.PUT_AWAY_ACTION, "put_away", Animation.LoopType.PLAY_ONCE)
                            .animation(BaseGun.INSPECT_ACTION, "inspect", Animation.LoopType.PLAY_ONCE)
                            .build())
                    .channel(HandAnimationChannel.builder("weapon_action")
                            .animation(BaseGun.SHOOT_ACTION, "shoot", Animation.LoopType.PLAY_ONCE)
                            .build())
                    .build()));
    public static final DeferredItem<BaseGun> PHOENIX_BLASTER = registerGun("phoenix_blaster", "凤凰爆破枪", properties -> new BaseGun(properties, GunDefinition.manual(4, 16.0F, 2.5F, 0.1F, 0.04F, 0, 2.5F, ModRarity.ORANGE)));
    public static final DeferredItem<BaseGun> SHOTGUN = registerGun("shotgun", "霰弹枪", properties -> new BaseGun(
            properties,
            GunDefinition.manual(15, 12.0F, 0.9F, 0.375F, 0.04F, 0, 10.0F, ModRarity.LIGHT_RED).withShotgunPattern(3, 5)));
    public static final DeferredItem<BaseGun> TACTICAL_SHOTGUN = registerGun("tactical_shotgun", "战术霰弹枪", properties -> new BaseGun(
            properties,
            GunDefinition.manual(11, 18.0F, 0.75F, 0.35F, 0.04F, 0, 12.0F, ModRarity.YELLOW).withShotgunPattern(6, 6)));

    public static final DeferredItem<BaseBullet> MUSKET_BULLET = registerBullet("musket_bullet", "火枪子弹", properties -> new BaseBullet(properties, new BulletDefinition(1.5F, 0.5F, 2.0F, 0.1F, 0, ModRarity.WHITE, false)));
    public static final DeferredItem<BaseBullet> SILVER_BULLET = registerBullet("silver_bullet", "银子弹", properties -> new BaseBullet(
            properties,
            new BulletDefinition(2.5F, 0.56F, 2.0F, 0.15F, 0, ModRarity.WHITE, false).withBehavior(BulletBehavior.SILVER_PARTICLES).withImpactEffect(SILVER_CROSS)));
    public static final DeferredItem<BaseBullet> TUNGSTEN_BULLET = registerBullet("tungsten_bullet", "钨子弹", properties -> new BaseBullet(properties, new BulletDefinition(2.5F, 0.56F, 2.0F, 0.2F, 0, ModRarity.WHITE, false)));
    public static final DeferredItem<BaseBullet> METEOR_SHOT = registerBullet("meteor_shot", "流星弹", properties -> new BaseBullet(
            properties,
            new BulletDefinition(2.0F, 0.37F, 2.0F, 0.05F, 2, ModRarity.BLUE, false).withBehavior(BulletBehavior.METEOR_RICOCHET)));
    public static final DeferredItem<BaseBullet> PARTY_BULLET = registerBullet("party_bullet", "派对弹", properties -> new BaseBullet(
            properties,
            new BulletDefinition(3.0F, 0.63F, 3.0F, 0.25F, 0, ModRarity.ORANGE, false)
                    .withBehavior(BulletBehavior.PARTY_CONFETTI)
                    .withImpactEffect(BulletImpactEffect.PARTY_CONFETTI)));
    public static final DeferredItem<BaseBullet> CRYSTAL_BULLET = registerBullet("crystal_bullet", "水晶子弹", properties -> new BaseBullet(
            properties,
            new BulletDefinition(2.5F, 0.62F, 2.0F, 0.05F, 0, ModRarity.ORANGE, false).withBehavior(BulletBehavior.CRYSTAL_SPLIT).withImpactEffect(CRYSTAL_IMPACT)));
    public static final DeferredItem<BaseBullet> ICHOR_BULLET = registerBullet("ichor_bullet", "灵液弹", properties -> new BaseBullet(
            properties,
            new BulletDefinition(4.5F, 0.65F, 3.0F, 0.2F, 0, ModRarity.ORANGE, false).withBehavior(BulletBehavior.ICHOR_DEBUFF)));
    public static final DeferredItem<BaseBullet> CURSED_BULLET = registerBullet("cursed_bullet", "诅咒弹", properties -> new BaseBullet(
            properties,
            new BulletDefinition(4.0F, 0.62F, 3.0F, 0.2F, 0, ModRarity.ORANGE, false).withBehavior(BulletBehavior.CURSED_DEBUFF)));
    public static final DeferredItem<BaseBullet> CHLOROPHYTE_BULLET = registerBullet("chlorophyte_bullet", "叶绿弹", properties -> new BaseBullet(
            properties,
            new BulletDefinition(2.5F, 0.62F, 3.0F, 0.22F, 0, ModRarity.LIME, false)
                    .withBehavior(BulletBehavior.CHLOROPHYTE_HOMING)
                    .withImpactEffect(CHLOROPHYTE_IMPACT)));
    public static final DeferredItem<BaseBullet> HIGH_VELOCITY_BULLET = registerBullet("high_velocity_bullet", "高速子弹", properties -> new BaseBullet(
            properties,
            new BulletDefinition(3.5F, 0.5F, 8.0F, 0.2F, 3, ModRarity.ORANGE, false).withBehavior(BulletBehavior.HIGH_VELOCITY_DAMAGE_DECAY)));
    public static final DeferredItem<BaseBullet> EXPLODING_BULLET = registerBullet("exploding_bullet", "爆破弹", properties -> new BaseBullet(
            properties,
            new BulletDefinition(3.0F, 0.58F, 3.0F, 0.33F, 0, ModRarity.ORANGE, false).withBehavior(BulletBehavior.EXPLOSIVE)));
    public static final DeferredItem<BaseBullet> GOLDEN_BULLET = registerBullet("golden_bullet", "金子弹", properties -> new BaseBullet(properties, new BulletDefinition(3.0F, 0.57F, 3.0F, 0.18F, 0, ModRarity.ORANGE, false)));
    public static final DeferredItem<BaseBullet> VENOM_BULLET = registerBullet("venom_bullet", "毒液弹", properties -> new BaseBullet(
            properties,
            new BulletDefinition(5.5F, 0.66F, 3.0F, 0.21F, 0, ModRarity.ORANGE, false).withBehavior(BulletBehavior.VENOM_DEBUFF)));
    public static final DeferredItem<BaseBullet> NANO_BULLET = registerBullet("nano_bullet", "纳米弹", properties -> new BaseBullet(
            properties,
            new BulletDefinition(5.5F, 0.57F, 3.0F, 0.18F, 0, ModRarity.ORANGE, false).withBehavior(BulletBehavior.NANO_RICOCHET)));
    /// 泰拉瑞亚里「无尽火枪袋」的稀有度是 Green（层 2）。
    public static final DeferredItem<BaseBullet> ENDLESS_MUSKET_POUCH = registerBullet("endless_musket_pouch", "无尽火枪袋", 1, properties -> new BaseBullet(properties,
                    new BulletDefinition(1.5F, 0.5F, 2.0F, 0.1F, 0, ModRarity.GREEN, true)));
    public static final DeferredItem<BaseBullet> LUMINITE_BULLET = registerBullet("luminite_bullet", "夜明弹", properties -> new BaseBullet(
            properties,
            new BulletDefinition(6.0F, 0.25F, 6.0F, 0.15F, -1, ModRarity.CYAN, false)
                    .withBehavior(BulletBehavior.LUMINITE_DAMAGE_DECAY)
                    .withImpactEffect(LUMINITE_IMPACT)));

    public static final DeferredItem<BaseBullet> DUMMY_BULLET = registerBullet("dummy_bullet", "占位子弹", BaseBullet.Dummy::new);

    public static final DeferredItem<PirateWeaponItem> PIRATE_DEADEYE_GUN = registerItem("pirate_deadeye_gun", "神射手火枪", () -> new PirateWeaponItem("pick up"));
    public static final DeferredItem<PirateWeaponItem> PIRATE_CAPTAIN_GUN = registerItem("pirate_captain_gun", "海盗船长机枪", () -> new PirateWeaponItem("pickup"));
    public static final DeferredItem<PirateWeaponItem> PIRATE_CAPTAIN_CANNON = registerItem("pirate_captain_cannon", "海盗船长手炮", PirateWeaponItem::new);

    /// 重力枪：只抓取掉落物和当前最高镐力可挖掘的方块。
    public static final DeferredItem<GravityGunItem> GRAVITY_GUN = registerItem("gravity_gun", "重力枪", GravityGunItem::new);

    private static DeferredItem<BaseGun> registerGun(String name, Function<Item.Properties, BaseGun> factory) {
        DeferredItem<BaseGun> item = ITEMS.register(name, () -> factory.apply(new Item.Properties()));
        GUN_ITEMS.add(item);
        return item;
    }

    private static DeferredItem<BaseBullet> registerBullet(String name, int maxStackSize, Function<Item.Properties, BaseBullet> function) {
        DeferredItem<BaseBullet> item = ITEMS.register(name, () -> function.apply(new Item.Properties().stacksTo(maxStackSize)));
        BULLET_ITEMS.add(item);
        return item;
    }

    private static DeferredItem<BaseGun> registerGun(String registryId, String chineseName, Function<Item.Properties, BaseGun> factory) {
        DeferredItem<BaseGun> entry = registerGun(registryId, factory);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static DeferredItem<BaseBullet> registerBullet(String registryId, String chineseName, Function<Item.Properties, BaseBullet> function) {
        DeferredItem<BaseBullet> entry = registerBullet(registryId, 99, function);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static DeferredItem<BaseBullet> registerBullet(String registryId, String chineseName, int maxStackSize, Function<Item.Properties, BaseBullet> function) {
        DeferredItem<BaseBullet> entry = registerBullet(registryId, maxStackSize, function);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static <T extends Item> DeferredItem<T> registerItem(String registryId, String chineseName, Supplier<T> factory) {
        DeferredItem<T> entry = ITEMS.register(registryId, factory);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), chineseName));
        return entry;
    }

    private static DeferredItem<BaseGun> registerGunWithEnglishName(String registryId, String chineseName, String englishName, Function<Item.Properties, BaseGun> factory) {
        DeferredItem<BaseGun> entry = registerGun(registryId, factory);
        Confluence.addLanguageProvider(language -> language.add(entry.get(), englishName, chineseName));
        return entry;
    }
}
