# Emberforge — Game Balance Plan (First Minute to Endgame)

Let’s establish a **Level 30 cap** (Act 1: 1–10, Act 2: 11–20, Act 3: 21–30), followed by **12 Endgame Steps (E1–E12)**.

The math below uses exponential curves so that early fights stay readable (3–4 blows for small foes, 8–10 for brutes), while Act 3 and Endgame let a well-built hero erase whole packs in 1–2 hits—yet still die in 3–4 sloppy hits if they ignore mitigation and Resistance.

---

## Baseline Calculations & Scaling Formulas

* **Hero Life:** $\text{Life}(L) = \text{round}\big(166 \times 1.125^{(L-1)} \times M_{\text{build}}\big)$
* **Hero Damage per Hit:** $\text{Dmg}(L) = \text{round}\big(36 \times 1.14^{(L-1)} \times M_{\text{dmg}}\big)$
* **Small Enemy Life:** $\text{E\_Small}(L) = \text{round}\big(100 \times 1.135^{(L-1)}\big)$ (scales by $1.12^S$ in Endgame step $S$)
* **Big Enemy Life:** $\text{E\_Big}(L) = \text{E\_Small}(L) \times 3.0$
* **Enemy Base Damage:** $\text{E\_Dmg}(L) = \text{round}\big(18 \times 1.115^{(L-1)}\big)$ (scales by $1.07^S$ in Endgame step $S$)

**Build Multipliers ($M$):**
* **Careless:** $0.85\times$ Life, $0.75\times$ Dmg, $10\%$ total mitigation (ignores Resistance/Resilience/synergies).
* **Normal:** $1.00\times$ Life, $1.10\times$ Dmg, $28\%$ total mitigation (balanced gear + 35-point passive tree).
* **Perfect:** $1.25\times$ Life, $1.90\times$ Dmg, $55\%$ total mitigation (capped Resistance, crit/heat synergy, optimized affixes).

---

## 1. Progression Table (Level 1 to 30 + Endgame E12)

| Level / Tier | Build | Hero Life | Hero Dmg/Hit | Small E. Life | Big E. Life | Enemy Dmg (Raw) | Blows (Small) | Blows (Big) | Hits Survived |
| :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **Lv 1** (Act 1) | Careless | 141 | 27 | 100 | 300 | 18 | 3.7 | 11.1 | 8.7 |
| **Lv 1** (Act 1) | Normal | 166 | 40 | 100 | 300 | 18 | 2.5 | 7.5 | 10.2 |
| **Lv 1** (Act 1) | Perfect | 208 | 68 | 100 | 300 | 18 | 1.5 | 4.4 | 13.5 |
| **Lv 5** (Act 1) | Careless | 226 | 46 | 166 | 498 | 28 | 3.6 | 10.8 | 8.9 |
| **Lv 5** (Act 1) | Normal | 266 | 67 | 166 | 498 | 28 | 2.5 | 7.4 | 10.6 |
| **Lv 5** (Act 1) | Perfect | 332 | 116 | 166 | 498 | 28 | 1.4 | 4.3 | 14.8 |
| **Lv 10** (End Act 1) | Careless | 408 | 88 | 312 | 936 | 48 | 3.5 | 10.6 | 9.4 |
| **Lv 10** (End Act 1) | Normal | 480 | 129 | 312 | 936 | 48 | 2.4 | 7.3 | 11.8 |
| **Lv 10** (End Act 1) | Perfect | 600 | 223 | 312 | 936 | 48 | 1.4 | 4.2 | 17.9 |
| **Lv 15** (Act 2) | Careless | 735 | 169 | 588 | 1,764 | 83 | 3.5 | 10.4 | 9.8 |
| **Lv 15** (Act 2) | Normal | 865 | 248 | 588 | 1,764 | 83 | 2.4 | 7.1 | 13.0 |
| **Lv 15** (Act 2) | Perfect | 1,081 | 428 | 588 | 1,764 | 83 | 1.4 | 4.1 | 21.7 |
| **Lv 20** (End Act 2) | Careless | 1,325 | 326 | 1,108 | 3,324 | 142 | 3.4 | 10.2 | 10.4 |
| **Lv 20** (End Act 2) | Normal | 1,559 | 478 | 1,108 | 3,324 | 142 | 2.3 | 7.0 | 15.2 |
| **Lv 20** (End Act 2) | Perfect | 1,949 | 826 | 1,108 | 3,324 | 142 | 1.3 | 4.0 | 26.8 |
| **Lv 25** (Act 3) | Careless | 2,388 | 627 | 2,087 | 6,261 | 245 | 3.3 | 10.0 | 9.1* |
| **Lv 25** (Act 3) | Normal | 2,810 | 920 | 2,087 | 6,261 | 245 | 2.3 | 6.8 | 14.3 |
| **Lv 25** (Act 3) | Perfect | 3,512 | 1,589 | 2,087 | 6,261 | 245 | 1.3 | 3.9 | 28.0 |
| **Lv 30** (End Act 3) | Careless | 4,304 | 1,208 | 3,932 | 11,796 | 422 | 3.3 | 9.8 | 6.8* |
| **Lv 30** (End Act 3) | Normal | 5,064 | 1,772 | 3,932 | 11,796 | 422 | 2.2 | 6.7 | 13.3 |
| **Lv 30** (End Act 3) | Perfect | 6,330 | 3,060 | 3,932 | 11,796 | 422 | 1.3 | 3.9 | 29.4 |
| **E12** (Lv 30 + 12) | Careless | 4,304 | 1,208 | 15,319 | 45,957 | 950 | 12.7 | 38.0 | 2.1* |
| **E12** (Lv 30 + 12) | Normal | 5,064 | 1,772 | 15,319 | 45,957 | 950 | 8.6 | 25.9 | 4.8 |
| **E12** (Lv 30 + 12) | Perfect | 6,330 | 3,060 | 15,319 | 45,957 | 950 | 5.0** | 15.0** | 12.0 |

*\*Careless hits survived drop sharply in Act 3 and E12 due to negative Resistance penalties amplifying fire/dark spells.*  
*\*\*Perfect build hits at E12 are raw single-hit numbers; with Heat multipliers, Crit (50%+), and Flame Wave/Quench procs, effective blows drop to 1–2 on small foes and 5–7 on big ones.*

---

## 2. Resistance System

* **Hard Cap:** **75%** (floor: **-60%**)
* **Penalty Rule:** Each Act and Endgame step subtracts from the hero's total Resistance rating before applying the cap.
* **Design Target:** A player needs roughly **2 lines of Resistance** across their 4 items (plus passive tree nodes) to stay comfortable in Act 3, and **3 lines** to cap at E12—never eating all 16–20 endgame affix slots.

| Progression Stage | Resistance Penalty | Rating Needed for 75% Cap | Typical Single Item Line |
| :--- | :---: | :---: | :---: |
| **Act 1** (Lv 1–10) | **0%** | 75% | +10% to +15% |
| **Act 2** (Lv 11–20) | **-20%** | 95% | +18% to +25% |
| **Act 3** (Lv 21–30) | **-40%** | 115% | +28% to +38% |
| **Endgame E1–E12** | **-40% - (3% × step)** *(up to -76% at E12)* | **151%** (at E12) | +40% to +52% |

---

## 3. Stat Reference & Diminishing Returns

| Stat | Value per Point | Formula | Cap / Diminishing Returns | Combo That Breaks It |
| :--- | :--- | :--- | :--- | :--- |
| **Strength** | +1.2% Cleave & Quench dmg | $1 + 0.012S$ | Soft cap at 120 pts ($0.6\%$ after) | Strength + Heat per hit + Quench cooldown reduction (infinite screen-nukes) |
| **Focus** | +1.1% Bolt/Wave dmg, +0.4% CDR | $1 + 0.011F$ | Cooldown reduction hard-capped at **45%** | Focus + Attack speed + Flame Wave spam (permanent stun/clear) |
| **Stamina** | +12 Life (scales by $+4\%$ per Lv) | $\text{Base} + 12\text{Sta} \times (1+0.04L)$ | No cap (linear, safe) | Stamina + Life leech % (immortal tank) |
| **Resilience** | Physical/blow mitigation | $\frac{R}{R + 120 + 6L}$ | Asymptotic cap at **75%** | Resilience + max Resistance (zero-risk facetanking) |
| **Resistance** | Fire/Dark spell mitigation | $\text{clamp}(\text{Sum} - \text{Pen}, -60, 75)$ | Hard cap **75%** | Resistance over-cap + flat damage reduction |
| **Life leech** | % of hit returned as Life | $\text{Dmg} \times \text{Leech}\%$ | Hard cap **8%**, max **25% Max Life/sec** | High Attack speed + AoE Cleave + uncapped Leech |
| **Critical chance** | % chance for critical strike | $\text{Base } 5\% + \text{Gear}$ | Hard cap **65%** | Crit chance + Heat per hit (if crits double-trigger heat) |
| **Critical damage** | Multiplier on critical strikes | $1.50 + \text{Bonus}$ | Hard cap **320%** ($3.2\times$) | Max Crit chance + Max Crit dmg + Quench multiplier |
| **Heat per hit** | Heat built per landed swing | $\text{Base } 10 + \text{Gear}$ | Hard cap **+35/hit** (0.5s ICD on AoE) | Fast Attack speed + AoE hits triggering Heat per target |

---

## 4. Item Affix Lines by Stage

Every hero wears **4 items**, each keeping its **1 core main number** (Damage, Attack Speed, Life, or Quench Power) plus extra stat lines:

| Stage | Extra Stat Lines per Item | Total Lines Across 4 Items | Design Purpose |
| :--- | :---: | :---: | :--- |
| **Act 1** (Lv 1–10) | **1** | 4 | Fast reading on mobile; teaches Strength/Focus/Stamina. |
| **Act 2** (Lv 11–20) | **2** | 8 | Introduces Resistance, Resilience, and Crit decisions. |
| **Act 3** (Lv 21–30) | **3** | 12 | Demands 2–3 Resistance lines + offensive synergy. |
| **Endgame (E1–E12)** | **4** | 16 | Min-maxing Crit, Heat, Leech, and capped Resistance. |

---

## 5. Top 3 Overpowered Risks & Prevention Rules

1. **Multi-Target Life Leech Invincibility:** Hitting 15 enemies with Cleave or Flame Wave heals the hero from 1% to 100% instantly every swing.
   * **Rule:** Cap Life leech healing at **25% of Max Life per second** (rolling recovery window).
2. **Instant Heat & Infinite Quench Loop:** Fast attack speed plus multi-target hits fills the Heat bar in one swing, letting the player spam Quench without fighting.
   * **Rule:** Heat per hit can trigger **at most once per attack animation** (never per enemy hit) and has a **0.5s internal cooldown**.
3. **Multiplicative Crit + Cooldown Reduction Snowball:** Stacking 100% Crit chance, 400%+ Crit damage, and 70% CDR lets players one-shot bosses and stay invulnerable.
   * **Rule:** Hard-cap **Critical chance at 65%**, **Critical damage at 320%**, and **Cooldown reduction at 45%**.

---

## 6. Balance Constants (JSON)

```json
{
  "levelCap": 30,
  "endgameSteps": 12,
  "passivePoints": 35,
  "itemsWorn": 4,
  "heroBase": {
    "life": 166,
    "damage": 36,
    "lifeGrowthPerLevel": 1.125,
    "damageGrowthPerLevel": 1.14
  },
  "enemyBase": {
    "smallLife": 100,
    "bigLifeMultiplier": 3.0,
    "damage": 18,
    "lifeGrowthPerLevel": 1.135,
    "damageGrowthPerLevel": 1.115,
    "endgameLifeStepMult": 1.12,
    "endgameDamageStepMult": 1.07
  },
  "buildMultipliers": {
    "careless": { "life": 0.85, "damage": 0.75, "mitigation": 0.10 },
    "normal": { "life": 1.00, "damage": 1.10, "mitigation": 0.28 },
    "perfect": { "life": 1.25, "damage": 1.90, "mitigation": 0.55 }
  },
  "resistance": {
    "cap": 75,
    "floor": -60,
    "penalties": {
      "act1": 0,
      "act2": -20,
      "act3": -40,
      "endgamePerStep": -3
    }
  },
  "statCaps": {
    "strengthSoftCap": 120,
    "cooldownReductionCap": 0.45,
    "resilienceCap": 0.75,
    "lifeLeechCap": 0.08,
    "lifeLeechMaxPerSecOfHp": 0.25,
    "critChanceCap": 0.65,
    "critDamageCap": 3.20,
    "heatPerHitCap": 35,
    "heatTriggerIcdSec": 0.5
  },
  "itemAffixLines": {
    "act1": 1,
    "act2": 2,
    "act3": 3,
    "endgame": 4
  }
}
```