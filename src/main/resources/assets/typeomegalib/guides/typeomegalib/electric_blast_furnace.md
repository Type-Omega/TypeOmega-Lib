---
navigation:
  title: Electric Blast Furnace
  icon: gtceu:electric_blast_furnace
---

# Electric Blast Furnace

The **Electric Blast Furnace (EBF)** is your first high-temperature multiblock, required for smelting Aluminium, Stainless Steel, Titanium, and higher-tier alloys.

<MultiblockScene machine="gtceu:electric_blast_furnace" />

## Construction

1. Place the **Electric Blast Furnace** controller on the front center of the bottom layer.
2. Surround the hollow 3x4x3 interior with **Heat Proof Machine Casings** on the top and bottom layers.
3. Fill the middle two layers with **Heating Coils** (starting with Cupronickel).
4. Add an **Input Bus**, **Output Bus**, **Energy Hatch** (two LV hatches or one MV hatch), and **Maintenance Hatch** on the casings.

## Coil Heat Bonus

Higher-tier coils reduce energy consumption and speed up recipes when the coil temperature <Latex expr="T_{coil}" /> exceeds the recipe temperature <Latex expr="T_{recipe}" />:

<Latex expr="\Delta T = T_{coil} - T_{recipe}, \quad E_{eff} = E_{base} \cdot 0.95^{\lfloor \Delta T / 900 \rfloor}" />
