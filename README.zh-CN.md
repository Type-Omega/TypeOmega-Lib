<p align="center">
  <img src="docs/assets/logo.png" width="340" alt="TypeOmega Lib logo" />
</p>

# TypeOmega Lib

[English](README.md) · [Português](README.pt-BR.md) · **中文**

[Type Omega](https://github.com/Type-Omega) 系列模组（TypeOmegaCore、GTNA、Agronomica 及未来附属）的共享库。适用于 Minecraft 1.20.1、Forge 47、GTCEu 7.5.3。

> **状态：0.6.0。** API 在 1.0 之前仍可能调整。

社区：[Discord](https://discord.gg/TW5vugknk5) · 提问、反馈 Bug 与参与测试。

## 包含内容

| 包名 | 功能 |
| --- | --- |
| `lang` | `Tr.of(key, en, pt, zh)` 一次声明英文、葡萄牙语与中文文本。`TrLanguageProvider` 在 datagen 中写出三份语言文件，确保不会遗漏任何语言 |
| `tooltip` | `MultiblockTooltip.builder()`：GTNH 风格的多方块结构 tooltip（机器类型、彩色行、分隔线、表格行、模式、污染、“Supports ...!” 提示行、模组名称）。其结构部分（尺寸、控制器、方块数量、仓室数量与位置、蓝图通道）始终显示；`GtceuPatterns.of(definition)` 从 GTCEu 结构模板读取，因此数量直接来源于模板。`MultiblockTooltip.section()` 将其追加到已有 tooltip；`MultiblockTooltip.of(...)` 保留旧版 GTNA 布局 |
| `data` | `Int128`（128 位计数，来自 GTLCore via GTNA）、`BlockPosLongSet`、`BlockPosHashing` 与 `BlockPosHashMap`（面向大型结构的快速位置集合与映射；最后一个继承自 `HashMap` 以兼容强转代码） |
| `preview` | 大型多方块结构预览辅助工具：`PreviewCells` 遍历 `BlockInfo[x][y][z]` 结构而不为空气格付出开销，`BlockInfoCache` 实现 `BlockState -> BlockInfo` 映射而不必为每个格点创建临时方块实体，`PreviewLayers` 选择全息层与方块上限回退 |
| `module` | `ModuleRegistry`：多方块模块（匹配时解锁能力的附属结构），可通过 Java 或 KubeJS 注册。GTNA 会在每个多方块结构上检查它们；其 `GTNASubPatterns` 会转发至此 |
| `perf` | `/typeomegalib bench grid <machine> <count> [input]` 放置一片强加载的 GT 机器阵列（提供输入物品时保持运行），`/typeomegalib bench mspt <ticks>` 记录平均 tick 耗时；供整合包的 `tools/perf_bench.py` 使用 |
| `ui` | GTNH 风格的插画配方界面：`PanelLayout` 将槽位、储罐与标记放置在工艺像素画背景上；`IllustratedPanel` 将其绘制在 GTCEu 斜角灰底上并在下方附带文本行（`InfoLines`：总耗电、带电压等级颜色的功耗、耗时，随后是配方类型自有行）。`IllustratedRecipeUI` 是用于 `setRecipeUI` 的 `GTRecipeTypeUI`；`IllustratedRecipeUI.rtuiLines` 为使用 `.rtui` 界面的配方类型提供相同文本行；`DisplaySlots` 为独立 EMI 页面创建只读槽位（LDLib `ModularEmiRecipe`）；`IllustratedTab` 将同一面板放到机器 GUI 中。组件：`ParticleWidget`、`ArrowWidget`、`ProgressBarWidget`、`InfoLinesWidget`。`ui.tool.ToolWindow` 为手持工具的多标签窗口，支持 `ToolTheme`：`DEFAULT` 为 GTNH 灰风格，`NEXUS_PURPLE` 为纯代码绘制的紫黑扁平风格（`PixelFrame`，无 PNG），带标题栏（`header`）、按钮样式（`ToolStyle`）、悬停/激活/禁用状态（`SyncedFlag` 将服务端状态同步到客户端）。`ToolControls` 按主题构建标签、按钮、开关和数字输入框 |
| `ui.hud` | 共享可移动 HUD 叠加层（`MoveableHud`、`HudRegistry`、`HudEditorScreen`、`HudPositionStore`）：任何模组按稳定 id 注册 HUD，位置以 0..100% 锚点持久化在 `config/typeomegalib-huds.json`，并使用一个共享按键（默认 `H`，位于 `TypeOmega Lib` 按键分类下）打开拖拽编辑器 |
| `test` | GameTest 工具包：`Previews.place` 根据预览图建造多方块结构；`Sweeps` 检查模组的每个多方块结构、GT 配方、机器 tooltip 与翻译；`GameTestFilter`（`-Dtypeomega.tests=...`）按方法、类或批次过滤测试，默认跳过 `TestBatches.HEAVY`（`@HeavyTest`）；`-Dtypeomegalib.junitReport=<file>` 输出供 CI 使用的 JUnit XML |

计划中：注册辅助工具、批量字段同步、配方辅助工具与实测性能优化。参见[开发者文档](https://type-omega.github.io/TypeOmega-Dev-Doc/)。

## 使用方法

```groovy
repositories {
    maven { url = 'https://type-omega.github.io/maven/' }
}
dependencies {
    modImplementation("com.typeomega:typeomega-lib:0.7.0") { transitive = false }
}
```

更名前发布的版本使用旧坐标 `com.gtinfinityascension:gtialib`，仍可在同一 Maven 仓库获取。

```java
Tr name = Tr.of("mymod.thing", "Thing", "Coisa", "东西");

Component[] tooltip = MultiblockTooltip.of("mymod", "big_furnace")
        .fact("Blast furnaces are older than steel", "Altos-fornos são mais antigos que o aço", "高炉比钢更古老")
        .main("Smelts 16 ores at once", "Funde 16 minérios de uma vez", "一次熔炼16个矿石")
        .requirement("Needs a Maintenance Hatch", "Precisa de um Maintenance Hatch", "需要维护仓")
        .build();

MultiblockTooltipBuilder b = MultiblockTooltip.builder().machineType(MACERATOR).line(PURPOSE);
StructureInfo structure = GtceuPatterns.of(MY_MACHINE);
List<Component> lines = b.modes(GtceuPatterns.modes(MY_MACHINE)).separator()
        .structure(structure).hatches(structure).mod("My Mod").build();

@GameTest(template = "empty_16", timeoutTicks = 6000)
public static void everyMultiblockForms(GameTestHelper h) {
    Sweeps.multiblocksFormFromPreview(h, "mymod", 40).assertClean(h, 1);
    h.succeed();
}
```

在 datagen 中：`TrLanguageProvider.addAll(event, "mymod", "mymod.", true)`（若 Registrate 已写出 `en_us` 请传入 `false`，并调用 `TrRegistrate.feedEnglish(REGISTRATE, "mymod.")`）。

## 过滤 GameTest

任何依赖 `typeomegalib` 的模组都会通过 `-Dtypeomega.tests=<terms>` 自动获得 GameTest 过滤功能（逗号分隔，对方法名、简单类名或批次名进行不区分大小写的子串匹配）。

使用 `batch = TestBatches.HEAVY`（或在方法/类上使用 `@HeavyTest`）标记耗时测试。heavy 测试默认排除，仅当 `typeomega.tests` 包含 `heavy` 或 `typeomega.tests=all` 时运行。

要在 Gradle 中传入 `-Ptests=...`，请在 ModDevGradle（`net.neoforged.moddev.legacyforge`）的 `gameTestServer` 配置块中添加：

```groovy
runs {
    gameTestServer {
        systemProperty('typeomega.tests', project.findProperty('tests') ?: '')
    }
}
```

然后运行：

```sh
./gradlew runGameTestServer -Ptests=nanoforge
./gradlew runGameTestServer -Ptests=nanoforge,tooltip
./gradlew runGameTestServer -Ptests=heavy
./gradlew runGameTestServer -Ptests=all
```

## 构建

```sh
./gradlew build runGameTestServer
```

## 许可证

[LGPL-3.0](LICENSE.MD)。从零编写；不包含任何反编译源码。
