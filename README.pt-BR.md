<p align="center">
  <img src="docs/assets/logo.png" width="340" alt="TypeOmega Lib logo" />
</p>

# TypeOmega Lib

[English](README.md) · **Português** · [中文](README.zh-CN.md)

Biblioteca compartilhada dos mods do [Type Omega](https://github.com/Type-Omega) (TypeOmegaCore, GTNA, Agronomica e addons futuros). Minecraft 1.20.1, Forge 47, GTCEu 7.5.3.

> **Status: 0.6.0.** A API ainda pode mudar antes da 1.0.

Comunidade: [Discord](https://discord.gg/TW5vugknk5) · dúvidas, relatos de bugs e playtest.

## O que inclui

| Pacote | O que faz |
| --- | --- |
| `lang` | `Tr.of(key, en, pt, zh)` declara um texto em inglês, português e chinês de uma só vez. `TrLanguageProvider` grava os três arquivos de idioma no datagen, para que nenhum texto falte em um idioma |
| `tooltip` | `MultiblockTooltip.builder()`: tooltip de multiblock no estilo GTNH (Machine Type, linhas coloridas, separadores, linhas de tabela, modos, poluição, a linha "Supports ...!", nome do mod). Sua seção de estrutura (dimensões, controlador, contagem de blocos, hatches com quantidade e posição, canais de blueprint) é sempre exibida; `GtceuPatterns.of(definition)` lê isso do pattern do GTCEu, então as contagens vêm do pattern. `MultiblockTooltip.section()` anexa a uma tooltip existente. `MultiblockTooltip.of(...)` mantém o layout antigo do GTNA |
| `data` | `Int128` (contagens de 128 bits, do GTLCore via GTNA), `BlockPosLongSet`, `BlockPosHashing` e `BlockPosHashMap` (conjuntos e mapas rápidos de posições para estruturas enormes; o último é um `HashMap` para código que faz cast para ele) |
| `preview` | Utilitários para previews de multiblocks de estruturas enormes: `PreviewCells` percorre o formato `BlockInfo[x][y][z]` sem pagar custo de ar, `BlockInfoCache` faz `BlockState -> BlockInfo` sem criar block entities descartáveis por célula, `PreviewLayers` escolhe a camada do holograma e o fallback do limite de blocos |
| `module` | `ModuleRegistry`: módulos de multiblocks (estruturas extras que liberam habilidades quando combinam), via Java ou KubeJS. O GTNA verifica em todo multiblock; seu `GTNASubPatterns` encaminha para cá |
| `perf` | `/typeomegalib bench grid <machine> <count> [input]` posiciona uma grade com chunk carregado de máquinas GT (mantida funcionando quando um item de entrada é dado) e `/typeomegalib bench mspt <ticks>` registra o tempo médio de tick; usado pelo `tools/perf_bench.py` do modpack |
| `ui` | Telas ilustradas de receitas no estilo GTNH: `PanelLayout` posiciona slots, tanques e marcas sobre uma imagem em pixel art do processo; `IllustratedPanel` desenha sobre o cinza chanfrado do GTCEu com as linhas de texto abaixo (`InfoLines`: Total, Usage com a cor do tier, Time, e depois as linhas próprias do tipo de receita). `IllustratedRecipeUI` é um `GTRecipeTypeUI` para `setRecipeUI`; `IllustratedRecipeUI.rtuiLines` dá as mesmas linhas a um tipo de receita cuja tela é um `.rtui`; `DisplaySlots` cria slots somente leitura para uma página EMI própria (LDLib `ModularEmiRecipe`); `IllustratedTab` coloca o mesmo painel na GUI da máquina. Widgets: `ParticleWidget`, `ArrowWidget`, `ProgressBarWidget`, `InfoLinesWidget`. `ui.tool.ToolWindow` é a janela com abas de ferramentas de mão; aceita um `ToolTheme`: `DEFAULT` é o cinza do GTNH, `NEXUS_PURPLE` é um visual roxo e preto plano desenhado em código (`PixelFrame`, sem PNG) com barra de título (`header`), estilos de botão (`ToolStyle`), estados hover, ativo e desabilitado (`SyncedFlag` leva o estado do servidor ao cliente). `ToolControls` constrói os rótulos, botões, alternadores e campos numéricos em um tema |
| `ui.hud` | Overlays de HUD móveis compartilhados (`MoveableHud`, `HudRegistry`, `HudEditorScreen`, `HudPositionStore`): qualquer mod registra HUDs por id estável, posições persistem como âncoras 0..100% em `config/typeomegalib-huds.json`, e uma única tecla compartilhada (`H` por padrão, na categoria `TypeOmega Lib`) abre o editor por arraste |
| `test` | Kit de GameTest: `Previews.place` constrói um multiblock a partir do seu preview; `Sweeps` verifica todo multiblock, receita GT, tooltip de máquina e tradução de um mod; `GameTestFilter` (`-Dtypeomega.tests=...`) filtra testes por método, classe ou batch e pula `TestBatches.HEAVY` (`@HeavyTest`) por padrão; `-Dtypeomegalib.junitReport=<file>` grava JUnit XML para o CI |

Planejado: auxiliares de registro, sincronização em lote de campos, auxiliares de receitas e trabalho medido de desempenho. Veja a [documentação de desenvolvimento](https://type-omega.github.io/TypeOmega-Dev-Doc/).

## Como usar

```groovy
repositories {
    maven { url = 'https://type-omega.github.io/maven/' }
}
dependencies {
    modImplementation("com.typeomega:typeomega-lib:0.7.0") { transitive = false }
}
```

Releases publicadas antes da renomeação usam as coordenadas legadas `com.gtinfinityascension:gtialib` e continuam disponíveis no mesmo Maven.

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

No datagen: `TrLanguageProvider.addAll(event, "mymod", "mymod.", true)` (passe `false` quando o Registrate já grava seu `en_us`, e chame `TrRegistrate.feedEnglish(REGISTRATE, "mymod.")`).

## Filtrando GameTests

Qualquer mod que dependa de `typeomegalib` recebe filtragem de GameTest automaticamente via `-Dtypeomega.tests=<terms>` (separados por vírgula, busca por substring sem diferenciar maiúsculas/minúsculas no nome do método, nome simples da classe ou batch).

Marque testes lentos com `batch = TestBatches.HEAVY` (ou `@HeavyTest` em um método/classe). Testes heavy são excluídos por padrão e só rodam quando `typeomega.tests` inclui `heavy` ou `typeomega.tests=all`.

Para passar `-Ptests=...` do Gradle, adicione esta linha ao bloco `gameTestServer` no ModDevGradle (`net.neoforged.moddev.legacyforge`):

```groovy
runs {
    gameTestServer {
        systemProperty('typeomega.tests', project.findProperty('tests') ?: '')
    }
}
```

Depois execute:

```sh
./gradlew runGameTestServer -Ptests=nanoforge
./gradlew runGameTestServer -Ptests=nanoforge,tooltip
./gradlew runGameTestServer -Ptests=heavy
./gradlew runGameTestServer -Ptests=all
```

## Compilação

```sh
./gradlew build runGameTestServer
```

## Licença

[LGPL-3.0](LICENSE.MD). Escrito do zero; nenhum código de fontes descompiladas.
