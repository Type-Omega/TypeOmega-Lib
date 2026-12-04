---
navigation:
  title: 电力高炉
  icon: gtceu:electric_blast_furnace
---

# 电力高炉

**电力高炉（EBF）** 是你的第一个高温多方块机器，用于冶炼铝、不锈钢、钛以及更高电压等级的合金。

<MultiblockScene machine="gtceu:electric_blast_furnace" />

## 建造步骤

1. 将 **电力高炉** 控制器放置在底层正面的中心位置。
2. 使用 **耐热机械方块** 搭建顶层和底层的外壳。
3. 在中间两层放置 **加热线圈**（初期使用白铜线圈）。
4. 在外壳上安装 **输入总线**、**输出总线**、**能源仓**（两个 LV 或一个 MV）以及 **维护仓**。

## 线圈温度加成

当线圈温度 <Latex expr="T_{coil}" /> 高于配方所需温度 <Latex expr="T_{recipe}" /> 时，高等级线圈可降低耗电量并加快加工速度：

<Latex expr="\Delta T = T_{coil} - T_{recipe}, \quad E_{eff} = E_{base} \cdot 0.95^{\lfloor \Delta T / 900 \rfloor}" />
