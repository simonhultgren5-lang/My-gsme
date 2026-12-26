# SPECIFIKATION: Form-gems, Tag-arkitektur & Systemsynergier (Emberforge)

## 1. Princip & UI-integration
- **Plats i UI:** En ny slot i *The Casting*-skärmen: `formGem` (max **1 aktiv** åt gången).
- **Inga nya knappar:** `formGem` ersätter beteendet på den befintliga **Quench**-knappen.
- **Fallback:** Om `formGem === null`, kör original-Quench (rund smäll i marken).
- **Värmeregel:** Alla 5 former läser av aktuell värmenivå (`red` / `orange` / `white`) och antal `folds` vid knapptryck, och nollställer värmen efteråt (om inte en *Keystone* ändrar regeln).

## 2. De 5 Form-gemsen & Tag-arkitektur
Alla stats, passive tree-noder och support gems kopplas via **tags** så att systemen skalar automatiskt.

| Form-gem | Tags | Beteende & Värmeskalning | Nackdel | Upplåsning |
| :--- | :--- | :--- | :--- | :--- |
| **Super-Bladestorm** | `Quench`, `Melee`, `Area`, `Channel` | Suger in fiender och snurrar en snabb storm i vapnets värmefärg. Varje `fold` ökar radie och varaktighet. | Kan inte använda `Dash` medan stormen pågår. | Slutet av Akt 1 / Tidig Akt 2 |
| **Sprick-våg** | `Quench`, `Projectile`, `Line`, `ArmorBreak` | Skickar en lång, smal lava-spricka framåt. `orange` spräcker sköldar längs linjen; `white` spränger marken i kedja. | Nästan ingen skada bredvid eller bakom hjälten. | Akt 2 |
| **Städet (Anvil Drop)** | `Quench`, `Melee`, `Slam`, `SingleTarget` | Hoppar rakt upp (undviker attacker) och slår ner hårt på en liten punkt. Alla `folds` slås ihop till **ett** tungt kritiskt slag. | Mycket liten träffyta – missar du är all värme förlorad. | Akt 2 / 3 |
| **Järn-fängelse** | `Quench`, `Area`, `Duration`, `Control` | Skapar en ring av brinnande järnpålar i 3 sek. `red` ger snabb smal mur; `white` gör att pålarna exploderar inåt vid slut. | Fiender utanför kan fortfarande skjuta in genom gallret. | Akt 2 / 3 |
| **Åter-smide** | `Quench`, `Chain`, `Elemental`, `Range` | Glödande gnista/blixt hoppar mellan fiender (`red`=3, `orange`=5, `white`=8 hopp). Bränner marken under varje träff på `white`. | Svag mot ensamma bossar (inga mål att hoppa till). | The Great Forge / Endgame |

### Stat-skalning via Tags
- `Melee` / `Slam`: skalar med **Strength** och **Weapon Damage**.
- `Projectile` / `Elemental` / `Chain`: skalar med **Focus** och **Elemental Damage**.
- `Channel`: skalar med **Attack Speed** (snabbare ticks).
- `Area`: skalar med **Widen** och area-noder.
- `Control` / `Duration`: skalar med **Stamina**, **Resistance** och **Cooldown Reduction**.

## 3. Cooldown Reduction (CDR) kopplat till Värme
Grund-cooldown för `Quench` styrs av spenderad värme:
- **Red Heat:** 3.0s base CD (panikknapp / snabb utility)
- **Orange Heat:** 5.0s base CD (sköldkrossare)
- **White Heat:** 8.0s base CD (rumsrensare)

`Cooldown Reduction` (från gear, passive tree och keystones) minskar dessa tider direkt. Hög CDR möjliggör "spammande" `Orange`-builds utan att behöva vänta på 5 `folds`.

## 4. Koppling till de 9 befintliga Support Gemsen
| Support Gem | Effekt på Form-gems |
| :--- | :--- |
| **Kindle** | Fungerar på alla 5 (lägger på burn). Starkast på *Super-Bladestorm* och *Järn-fängelse*. |
| **Split** | *Sprick-våg* skjuter 3 sprickor i solfjäder. *Åter-smide* skapar 2 separata kedjor. |
| **Echo** | Upprepar *Städet* eller *Sprick-våg* en andra gång med 50% styrka. |
| **Widen** | Ökar radie på *Super-Bladestorm*/*Järn-fängelse* och bredd på *Sprick-våg*. |
| **Chain** | *Åter-smide* får +2 hopp. *Städet* studsar en gnista till närmaste elit vid nedslag. |
| **Backdraft** | *Sprick-våg* skickar en kortare spricka bakåt också. |
| **Homeward** | *Sprick-våg* drar sig tillbaka mot hjälten efter 0.5s (skadar två gånger). |
| **Afterglow** | Direkt efter `Quench` upprepas spelarens förra skill (t.ex. *Flame Wave*). |
| **Cold Core** | Konverterar del av värmen till kyla – saktar ner träffade fiender. |

## 5. Keystones (Passive Tree) för Form-gems
1. **Slagg-hjärta** *(Passar Järn-fängelse & Städet)*
   - **Fördel:** +30% CDR på `Quench`, och spenderade `folds` ger en sköld.
   - **Nackdel:** `Life Leech` är avstängt.
2. **Överhettad** *(Passar Super-Bladestorm)*
   - **Fördel:** Form-gems gör +25% skada och träffar snabbare.
   - **Nackdel:** `Quench` ger ingen kort odödlighet/avbrottsskydd under animationen.
3. **Kall Hårdhet** *(Passar Sprick-våg & Åter-smide)*
   - **Fördel:** `Quench` på **Red** och **Orange** förbrukar bara **50%** av värmemätaren.
   - **Nackdel:** Max antal `folds` på **White Heat** sänks från 5 till **2**.

## 6. Implementeringsordning (Rekommendation)
1. Lägg till `formGem`-slot och tag-systemet i *The Casting*.
2. Koppla `Quench`-cooldown till `red`/`orange`/`white` + CDR-staten.
3. Bygg de två första formerna (**Super-Bladestorm** och **Sprick-våg**) för att testa tag-skalning och support-gem-kopplingar.
4. Lägg in resterande 3 former och de 3 keystonesen för Endgame/*The Great Forge*.
