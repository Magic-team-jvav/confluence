该项目是JDK21项目，所以你应该使用相应API，如List#getFirst, switch case Record(), instanceof Record()

游戏时间用LibDateUtils
节日时间用DateUtils
高度、群系、维度用OverworldUtils，且高度范围尽量用返回boolean的方法而不是返回int的方法
游戏阶段用Killboard.INSTANCE.isDefeated衍生而不是Killboard.INSTANCE.getGamePhase衍生
服务端游戏事件用GameEventSystem，客户端游戏事件用ClientGameEventSystem
少用neoforge事件判断模组内实体，改用实体的类中判断
困难模式用ModUtils.isHardmode判断
游戏难度用LibUtils

# 注释与文档

- 不能使用 Javadoc（`/** ... */`）。事件说明触发时机、逻辑端、取消后果和可修改的结果。注册与查询接口说明参数含义、返回值和空值约定。
- 都用 `///`，方法内的局部说明用 `//`。`public` 成员不一定是对外 API。
- 注释写清单位、条件、用途或这样处理的原因。名称已经表达清楚的内容不用重复写。

# 对于相同事件，在一个逻辑端内不要有重复的事件订阅

- 已经有一个death(LivingDeathEvent event)了，就不许出现deathSoul(LivingDeathEvent event)

# 不要有单独的事件注册总线，全部集中到一个类里订阅

- 方法名必须满足：fooBar$Post(FooBarEvent.Post event)
- 如果注册的事件用了EventPriority，那就写成fooBar\$Post\$\<EventPriority in BigCamelCase\>(
  FooBarEvent.Post event)
- 如果类名里有Living，就不用写livingDeath可以写death

事件订阅类里不要写非事件订阅方法，如各类工具方法
事件的订阅位置要看该事件继承自什么类，如果是PlayerEvent，就必须在PlayerEvents订阅
没有设置receiveCanceled=true的事件，不用写if (event.isCanceled()) return

套装奖励见ModArmorBonus，判断玩家有没有套装奖励见PlayerSpecialData.of(player).getArmorSetBonusKey()
对于已存在的旧列表式代码，不允许把列表式的新增代码插到列表头
自定义RenderType写到ModRenderTypes中

# 粒子效果

- 能用 ParticleStorm 实现的粒子效果优先使用 ParticleStorm。先检查已有粒子定义和纹理，避免在 Java
  中逐个生成粒子。
- 粒子数量、寿命、速度、阻力、颜色和渐隐等参数写入 `assets/confluence/particle_definitions` 下的
  `.particle.json`。客户端负责创建发射器，随实体变化的半径等参数通过 Molang 变量传入。
- 战斗状态、伤害和无敌判定由服务端控制，不依赖客户端粒子的播放进度。
- 需要连续表面和深度遮挡的部分可由渲染器绘制。例如机械骷髅王转阶段时，渲染器绘制外壳，ParticleStorm
  负责外壳消散时的粒子。

# 新增生物与敌怪数值

新生物默认体型按 1 设计。缺少的战利品、对应的物品解封图鉴条目及图鉴翻译，应在对应实现处注明。

以 Terraria Wiki 专家模式为普通难度基准。生命、攻击和普通敌怪的特殊攻击取原值的
26%，向上取整后作为微调基础。护甲取专家防御的 45% 向上取整，击退抗性采用专家模式数据。

| 难度      | 普通敌怪生命 |   普通攻击 | 普通敌怪特殊攻击 | Boss 生命 | Boss 攻击 | 全敌怪护甲 |     全敌怪护甲穿透 |       全敌怪韧性 |
|---------|-------:|-------:|---------:|--------:|--------:|------:|------------:|------------:|
| 经典 / 简单 |  ×0.50 |  ×0.50 |    ×0.50 |   ×0.50 |   ×0.50 |    ×1 | 基础值 −1，保留 1 | 基础值 −2，保留 1 |
| 专家 / 普通 |     ×1 |     ×1 |       ×1 |      ×1 |      ×1 |    ×1 |         基础值 |         基础值 |
| 大师 / 困难 |  ×1.50 |  ×1.50 |    ×1.50 |  ×1.275 |   ×1.50 |    ×1 |      基础值 +1 |      基础值 +2 |
| 传奇      |  ×2.00 | ×2.667 |    ×1.50 |  ×1.700 |  ×2.667 |    ×1 |      基础值 +2 |      基础值 +2 |

护甲穿透初值为转换后的伤害乘以 35% 再向上取整。基础值取初值减 2，初值为 1 时保留 1，上限为
12。韧性基础值取专家防御的 20% 向下取整，上限为 8。

# 关于ModClient/Common/StartupConfigs

- 静态字段的定义顺序必须和赋值顺序相匹配
- 配置静态字段必须写成蛇形大写，缓存静态字段写成小驼峰
- 有缓存静态字段的，配置静态字段访问性为private，

非必要不用new ItemStack(item)，改用Item#getDefaultInstance()

杜绝任何形式的build.gradle任务修改（模组依赖除外）

使用it.unimi.dsi.fastutil的数据结构，对于ResourceKey、Item、Block、BlockState、EntityType等单例，用Reference，其它用Object，如
`Reference2IntMap<ResourceKey<Item>>`

对于简单的表达式，尽量只占一行，如需多行，请让括号单独一行：

```
AccessoryMovementModifiers.registerFlightDurationModifier(
    (player, item) -> player.hasEffect(ModEffects.DOWNY_SKIN) && ElixirEffects.isFlightAccessory(item) ? 1.2 : 1.0
);
AccessoryMovementModifiers.registerExtraJumpStrengthModifier((player, jumpType) -> player.hasEffect(ModEffects.DOWNY_SKIN) ? 1.5 : 1.0);
```

在类的开头与结尾，不要有空行；
静态字段与实例字段之间要隔开；
final字段在上；
public在protected上，protected在package-private上，package-private在private上，也就是说按访问性排序；
构造方法始终在字段定义下，方法定义上；
字段初始化时final在上；
字段设置值时要用this.field = value，获取值时直接用field；
对于较短的条件加表达式可写一行，但较长的就必须用花括号且写多行，如果条件较长，则让if的括号也换行；
方法定义中的方括号不能在一行，如`public BlockPos getPos() {return pos;}`就是非法的；
枚举类定义也必须让其元素各自占一行，且统一大写；
内部类只能在类结尾：

```java
public class A {
    public static final int a = 1;
    public static int b = 2;
    protected static final int c = 3;
    static int d = 4;
    private static int e = 5;

    private final int f;
    private int g;

    public A(int f) {
        this.f = f;
        this.g = 7;
    }

    public void foo() {
        this.g = 9;
    }

    void bar() {
        if (f == 6) {
            foo();
        }
    }

    static boolean theCakeIsALie() {
        if (d == 4) {
            doSomthingLoooooooooooooooooooooooooooooooooooooooooooooooooooooooong();
        }
        if (SomethingHasVeryLongNameClass.andHasVeryLongMethodName(
            withVeryLongParameters,
            one,
            two,
            three,
            four
        ) || AndMoreConditions.likeThis
            && andSomethingLikeThis
        ) doSomethingShort();
        return true;
    }

    public record B(int value) {}

    public enum Cause {
        RANDOM_TICK,
        BONEMEAL
    }
}
```

类的静态初始化时不许调用模组注册项的get方法，如ModItems.XXX.get()，
如确实需要写静态字段，请使用com.google.common.base.Suppliers.memoize
或使用私有静态类延迟加载

LibUtils.getChunkIfLoaded获取区块的速度很快
不用serverLevel.hasChunk等查询是否有区块的方法，而是用LibUtils.getChunk等，因为更快
不用clientLevel.hasChunk等查询是否有区块的方法，因为恒为true

如果要给某个方法返回一个可能为null的值，必须加上@org.jetbrains.annotations.Nullable，同理方法参数、字段也要加

### 避免过度防御性编程

- 在数据入口和对象初始化时保证约定成立。调用方可以信任明确的非空约定和数值范围，避免逐层重复判空、调用
  `Objects.requireNonNull()` 或 `isFinite()`。
- 外部输入、标有 `@Nullable` 的值、对象可能已卸载的场景以及算法要求的边界条件，仍需按实际情况处理。
- 如果异常来自初始化顺序、对象生命周期或上游计算错误，优先修正源头，避免用默认值、静默返回或吞掉异常来掩盖问题。

### 其他编码规范

非必要不许写全限定类名，要写类名

不用Direction.values()而是用LibUtils.DIRECTIONS

不允许用new ResourceLocation，而是用其内的静态方法，对于模组内id要用Confluence.asResource

ServerPlayer的deltaMovement没有作用，LocalPlayer的才有用
