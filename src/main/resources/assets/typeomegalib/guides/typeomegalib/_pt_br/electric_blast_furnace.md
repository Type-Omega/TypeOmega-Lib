---
navigation:
  title: Alto-Forno Elétrico
  icon: gtceu:electric_blast_furnace
---

# Alto-Forno Elétrico

O **Alto-Forno Elétrico (EBF)** é o seu primeiro multibloco de alta temperatura, necessário para fundir Alumínio, Aço Inoxidável, Titânio e ligas de tiers superiores.

<MultiblockScene machine="gtceu:electric_blast_furnace" />

## Construção

1. Coloque o controlador do **Alto-Forno Elétrico** no centro frontal da camada inferior.
2. Monte as camadas superior e inferior com **Carcaças de Máquina à Prova de Calor**.
3. Preencha as duas camadas do meio com **Bobinas de Aquecimento** (começando com Cuproníquel).
4. Adicione um **Barramento de Entrada**, **Barramento de Saída**, **Escotilha de Energia** (duas de LV ou uma de MV) e **Escotilha de Manutenção** nas carcaças.

## Bônus Térmico das Bobinas

Bobinas de tier superior reduzem o consumo de energia quando a temperatura da bobina <Latex expr="T_{coil}" /> supera a temperatura da receita <Latex expr="T_{recipe}" />:

<Latex expr="\Delta T = T_{coil} - T_{recipe}, \quad E_{eff} = E_{base} \cdot 0.95^{\lfloor \Delta T / 900 \rfloor}" />
