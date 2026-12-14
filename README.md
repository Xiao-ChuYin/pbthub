# Platinum Hub

一个只包含**单个多方块**的 GTNH 附属 mod：把 GTNotLeisure 的「铂处理综合枢纽」单独提取出来。

结构、配方与原 mod 一致；依赖已削减到 GTNH 本体自带的部分，**不需要安装 GTNotLeisure**。

## 构建

### 环境要求（重要）

GTNH 当前的构建插件 `gtnhgradle 2.0.x`（含 2.0.20 / 2.0.34）**要求 Gradle 本身跑在 JDK 25 上**。
这和编译目标无关：产物仍是 Java 8 字节码的 1.7.10 模组，只是 **Gradle 进程**需要 JDK 25。

如果你机器上只有 JDK 17/21，会直接报：

```
Dependency requires at least JVM runtime version 25. This build uses a Java 17 JVM.
```

解决办法（任选其一）：

```bash
# 方案 A（推荐）：用 .minecraft 里自带的 Java 25
set JAVA_HOME=C:\Users\28135\AppData\Roaming\.minecraft\runtime\java-25
gradle build

# 方案 B：不想用 JDK 25，就把构建插件降级
#   settings.gradle.kts 里 gtnhsettingsconvention 改成 1.1.x
#   同时 Gradle 降到 8.x
```

### 命令

```bash
gradle build          # 有 wrapper 时用 ./gradlew build
```

产物：`build/libs/pbthub-1.0.0.jar`，丢进 `mods/` 即可。

IntelliJ 直接 `Import Gradle Project` 打开本目录即可，GTNH 构建约定会自动配好依赖与运行配置。

> 说明：本工程是在没有完成 GTNH 首次反编译的机器上生成的，因此**未跑过完整构建**。
> 但所有用到的 GT5U API 都已用 `javap` 对着本地 `gregtech-5.09.54.277.jar` 逐个核对过**真实签名**：
>
> - `MTEMultiBlockBase#createProcessingLogic()` 返回 `gregtech.api.logic.ProcessingLogic` ✔
> - `ProcessingLogic#setEuModifier(double)` / `#setMaxParallelSupplier(Supplier<Integer>)` ✔
> - `ProcessingLogic` **没有** `setDurationModifier`，所以时长折扣改成覆写 `calculateDuration` ✔
> - `MTEEnhancedMultiBlockBase#checkCasingMin(List, int, int)` / `#checkHatchExact(List, HatchElement, int)` ✔
> - `#checkPiece(String,int,int,int,List<StructureError>)` ✔
> - `GTStructureUtility#ofCoil(BiConsumer, Function)` / `#activeCoils` / `#chainAllGlasses(int,BiConsumer,Function)` / `#ofFrame(Materials)` ✔
> - `ICasing#asElement()`、`IHatchElement#newAny(int,int)` / `#or(...)` ✔
> - `MultiblockTooltipBuilder#beginStructureBlock(int,int,int,boolean)` 等 ✔
>
> 与原版的两点差异：`getTexture()` 的正面高炉贴图没搬（纯外观，签名在本地 jar 里没追到）；
> `getPerfectOverclock()` 在 5.09.54.277 的基类里不存在，已去掉。

## 内容

| 文件 | 作用 |
|---|---|
| `PlatinumHubMod.java` | `@Mod` 主类：注册机器、加载配方 |
| `PlatinumBasedTreatment.java` | 多方块本体 |
| `PlatinumRecipeMaps.java` | 配方表 |
| `PlatinumBasedTreatmentRecipes.java` | 9 条配方 |
| `util/MbsStructureCodec.java` | `.mbs` 结构文件读取器 |
| `assets/pbthub/multiblock/platinum_based_treatment.mbs` | 结构数据 |

## 结构

尺寸 **17 × 18 × 15**，共 **1867 个方块**，控制器偏移 `(7, 15, 0)`。

| 字符 | 方块 | 数量 |
|---|---|---:|
| A | 任意玻璃 | 64 |
| B | 耐热机器外壳 | 110 |
| C | **IV** 超导线圈方块 | 7 |
| D | 固化器外壳 | 242 |
| E | 固化器散热器 | 26 |
| F | 坚固钨钢机器外壳 | 58 |
| G | 洁净不锈钢机器外壳 | 76 |
| H | 加热线圈 | 145 |
| I | 化学惰性机器外壳 | 625 |
| J | PTFE 管道外壳 | 25 |
| K | 黑钢框架 | 24 |
| L | 工业筛选机外壳 | 171 |
| M | 大型筛网格栅 | 54 |
| N | 热封闭外壳 | 48 |
| O | 仓室 / 多用途外壳 | 56 |
| P | 离心机外壳 | 25 |
| Q | 电解机外壳 | 104 |
| R | 消声仓 | 6（必须恰好 6 个） |

`O` 位共 56 个，判定下限 26，所以最多可放 30 个仓室。

搭好后用控制器自带的「结构提示 / 构造」功能可以自动摆放，不用手搭这 1867 个方块。

## 性能参数

- 线圈每提升一级：耗电 −5%、耗时 −5%
- 并行数 = 当前电压等级 × 4 + 8
- **C 位必须是 IV 超导线圈方块**，写死的，不能升级

## 注意

- 机器 ID 默认 `32000`，在 `PlatinumHubMod.MACHINE_ID` 里，若与其他 mod 冲突请改。
- 控制器本体**没有合成配方**（原 mod 用的是它自己的一整套装配配方，没有搬）。
  目前只能靠创造模式 / NEI 获取，或自己在 `PlatinumBasedTreatmentRecipes` 里加一条 assembling 配方。
- 加载顺序：机器在 `init` 阶段注册，配方在 `postInit` 阶段加载。

## 许可

结构、配方与逻辑来自 [GTNotLeisure/GT-Not-Leisure](https://github.com/GTNotLeisure/GT-Not-Leisure)，该仓库采用 **GPL-3.0**。
按 GPL-3.0 分发本 mod（或其衍生版本）时需要一并提供对应源代码。
