# Emberforge: plan från start till endgame

24 december 2026. **Allt här är en plan. Inga siffror är provspelade än.** Säg ja, eller skriv vad du vill ändra.

## Hela resan på en sida

Akterna är till för att levla. Endgame är där spelet verkligen börjar.

| | Akt 1 | Akt 2 | Akt 3 | Endgame |
|---|---|---|---|---|
| **Level** | 1–10 | 11–20 | 21–30 | 30–40, maps 1–20 |
| **Tid** | 30–45 min | cirka 1 h | cirka 1½ h | 10–20 h och uppåt |
| **Slag per vanlig fiende** | 3 → 2 | 2,7 → 1,7 | 2,5 → 1,3 | cirka 1 |
| **Fiender per attack** | 1–2 | 3–4 | 5–8 | 10–15 |
| **Din skada** | 3 gånger | 8 gånger | 20 gånger | 200 gånger |
| **Resistance dras av** | 0–15 % | 20–30 % | 30–45 % | 45–75 % |
| **Nytt** | Värme, stats, sockets | Uniques, elddelen av resistance | Tredje länken, byggen blir färdiga | Maps, perfekt gear |

Känslan: långsamt och tydligt först. Hela horder på ett slag sist.

## Kraften genom hela spelet

Bestämt av Simon 24 december: endgame-känslan får inte komma i akt 1. Allt nytt måste passa in här. Siffrorna är mål och otestade.

| | Akt 1 | Akt 2 | Akt 3 | Endgame |
|---|---|---|---|---|
| **Level** | 1–10 | 10–20 | 20–30 | 30+ |
| **Känsla** | Smed med ett svärd | Får en stil | Bygget sitter ihop | Galet starkt |
| **Hur hårt man slår** | 1 → 3 gånger | upp till 8 | upp till 20 | 60 och uppåt |
| **Trädet** | En gren, högst 15 poäng | Första keystone | Två grenar | Fullt, 35 poäng |
| **Gear och gems** | Common, uncommon, någon rare. En epic från Warden | Rare, epic | Epic, en legendary från slutbossen | Legendary, unika, perfekta spann |
| **Gemhål per föremål** | 2 | 3 | 3 | 4 |
| **Abilities** | 3, kort Bladestorm sist | 4 | 4, starkare | 4 med unika gems |

- Varje akt öppnar något nytt, inte bara högre siffror.
- Inga legendaries eller unika i akt 1. Tills akt 2 och 3 finns faller de i stora smedjan.
- Hållen Bladestorm och kedjor av explosioner hör till endgame.
- När något nytt läggs till görs de gamla systemen om så att allt hänger ihop.

**Sprid ut det som finns (Simon 24 december 15:34).** Det som ligger i akt 1 i dag behöver inte stanna där. Supports, egenskaper, trädets noder och annat flyttas ut över akt 2, akt 3 och endgame, så att man inte kan vara så bra redan i akt 1. **Inget ändras än**, det görs när systemen byggs om. Den som redan har en sak i sin sparfil får behålla den.

**De fem valen är bestämda (Simon 24 december 21:11):** formen på Quench får egna hål, ett i akt 2 och två från akt 3. Quench räknar med den högsta av Strength och Focus. Fienderna i maps får 4–5 % mer liv per nivå och blir fler. Texterna i `docs/from_chatgpt/gems/gems.json` gäller för Backdraft, Afterglow och Cold Core. Running the Kiln och One Good Nail ger 1,6 gånger skada, Strength-taket är 160.

### Hur bra varje nivå är

100 är en common på samma level.

| | Styrka | Innehåll |
|---|---|---|
| **Common** | 100 | 1 stat |
| **Uncommon** | 108 | 2 stats |
| **Rare** (Marked i dag) | 118 | 2 stats + egenskap |
| **Epic** (Living i dag) | 130 | 3 stats + starkare egenskap |
| **Legendary** | 140 | 3 stats + ändrar en regel |
| **Unik** | 125 | 3 stats + egen kraft, modell och effekt |

| Passiv gem | Cooldown | Strength, Focus, Stamina | Crit | Resistance |
|---|---|---|---|---|
| **Common** | 1–1,5 % | 2–4 | 0,5–1 % | 1–2 % |
| **Uncommon** | 1,5–2 % | 4–7 | 1–1,5 % | 2–3 % |
| **Rare** | 2–3 % | 6–10 | 1,5–2,5 % | 3–5 % |
| **Epic** | 3–4 % | 9–14 | 2–3,5 % | 4–7 % |

- **Ability-gems:** common 100, uncommon 106, rare 112, epic 120 i skada. Legendary slår som epic och ändrar en regel. Unik är en egen attack.
- **Ett föremål i endgame har 4 hål:** en ability och tre supports eller passiva gems i valfri blandning. All cooldown tillsammans har taket 25 % och rör aldrig Cleave, Dash eller Quench.

## Stats

| Stat | Varje poäng eller rad | Gräns |
|---|---|---|
| **Strength** | 0,5 % skada med Cleave och Quench | 120 poäng |
| **Focus** | 0,4 % skada med Bolt och Flame Wave, och kortare väntetid på dem | 25 % kortare |
| **Stamina** | 0,5 % liv | 140 poäng |
| **Resistance** | Mindre skada, minus det som platsen drar av | 60 % |
| **Life leech** | Liv varje sekund medan du slåss | 1,2 % per sekund |
| **Crit chance** | Chans till hårdare slag, även för Quench | 50 % |
| **Heat** | Mer värme per slag | 60 % med trädet |

- **Cooldown gäller aldrig Cleave, Dash eller Quench.** Vår beräkning visar att spelet går sönder där: upp till dubbel skada på level 17.
- **Resistance är en enda stat i akt 1.** Från akt 2 delas den i slag, eld och mörker, när fienderna verkligen gör sådan skada.
- **Trädet:** noder för skada, magi, liv och skydd blir Strength, Focus, Stamina och Resistance. Du får 1 poäng per level och 1 för varje tjänst åt grannarna, alltså högst 15 i akt 1. Taket är 35 poäng, så man kan aldrig få allt.

## Slumpade stats på all gear

Varje rad slumpas, och du ser alltid spannet: **"Crit chance 7 % (1–10)"**. En perfekt rad får eget ljus och ljud.

| Rad | Akt 1 | Akt 2 / Akt 3 | Maps |
|---|---|---|---|
| **Crit chance** | 1–4 % | 1–6 / 1–8 % | 1–10 % |
| **Strength, Focus, Stamina** | 3–8 | 5–12 / 7–16 | 9–20 |
| **Resistance** | 2–6 % | 4–9 / 6–12 % | 8–16 % |
| **Life leech** | 0,1–0,2 % | 0,1–0,3 / 0,1–0,4 % | 0,1–0,5 % |
| **Heat** | 1–3 % | 1–4 / 2–5 % | 2–6 % |

- **Antal rader:** Plain 1, Marked 2, Living 3. Uniques har 3, och deras kraft är alltid densamma.
- **Högsta siffran är sällsynt:** ungefär 3 av 100 rader. Tre perfekta rader på samma föremål är en dröm, inte ett krav.
- **Skillnaden är lagom:** perfekt gear ska ge ungefär 10–15 % mer än vanlig bra gear. Tur ska aldrig avgöra om du klarar spelet.
- **Skydd mot otur:** en unique faller senast efter dubbla den väntade tiden, räknat i tid du slåss.
- **Hilda** kan slumpa om en rad per föremål, men aldrig till max. Det perfekta måste man hitta.
- **Dina gamla föremål** får slumpade rader första gången du startar.

## Abilities och sockets

**Bestämt:** hålen sitter på platsen på kroppen. Byter du vapen följer allt med.

- **Vapen, handskar, rustning och amulett** bär varsin ability. Dash och Quench har egna knappar.
- **Alla länkade supports fungerar alltid.** Färgen på bladet ger en av dem extra kraft: röd den första, orange den andra, vit den tredje.
- **Hålen är fria** (nytt 24 december): support eller passiv gem i valfri blandning. Tabellen nedan är äldre än den om kraften ovan, som gäller.

| | Länkar | Lösa hål |
|---|---|---|
| Slutet av akt 1 | 6 | 1 |
| Slutet av akt 2 | 8 | 2 |
| Slutet av akt 3 | 10 | 3 |
| Endgame | 12 | 4 |

**Fjärde ability: Bladestorm.** Den kommer i slutet av akt 1. Senare kommer Shockwave och de fyra bästa av Firepot, Nailwind Reel, Cinderstay, Heelbrand, Rivetwake och Slagstitch.

## Form-gems: Quench byter form

**Bestämt av Simon 24 december 15:23:** man har en form åt gången, och varje akt låser upp en ny. Formen är hjärtat i ett bygge. Grunden kom från Gemini, `docs/from_gemini/form_gems.md`.

| När | Form | Vad Quench blir | Nackdel |
|---|---|---|---|
| Akt 1 | Ingen | Den vanliga smällen | |
| Akt 2 | **Bladestorm** | En storm som snurrar så länge värmen räcker | Ingen Dash under tiden |
| Akt 3 | **Järnring** | Brinnande pålar stänger in fienderna, vid vit exploderar de inåt | Skyttar utanför når in |
| Endgame | **Spricka, Städ, Gnista** | En linje framåt, ett enda tungt slag, en blixt som hoppar | Var sin svaghet |

- **Ingen ny knapp.** Bladestorm är alltså en form och ingen egen ability. Där planen längre ner säger annat gäller det här.
- **Formen följer värmen:** röd, orange och vit gör olika saker, och vecken gör den större.
- **Stödgems ändrar formen**, så samma form kan bli flera byggen.
- **Byta** gör man gratis i The Casting, men inte mitt i en strid.
- **Quench får ingen väntetid.** Den kostar redan värme.
- **Inga nya stats** (Weapon Damage, Elemental Damage, Attack Speed).
- **Måste stämma med:** Far Quench, Boil Over, Held Breath, Undertow Trough, Shut the Valve och One Good Nail.
- Tills akt 2 och 3 finns låses formerna upp i stora smedjan, så att de går att prova.

**Effekter:** `docs/from_gemini/quench_forms_demo.html` (körd och granskad 24 december). Tiderna, rörelsen och den fasta mängden gnistor används. Pålarna, sprickan och städet är bara streck och ersätts av egna 3D-modeller. De ska också ritas i rätt ordning med fienderna, inte ovanpå alla.

## Kampanjidéer från ChatGPT (förslag 24 december, inte bestämt)

Hela listan: `docs/from_chatgpt/campaign_ideas.txt`. Min sortering:

- **Bäst: The Forge Within.** Ugnen i hjälten lever, och Forge Warden var en gång en smed som han. Efter varje boss väljer man: Consume, Temper eller Return. Blir den röda tråden genom akterna. Sista bossen är det man själv kunde ha blivit.
- **Overforge:** vit med fem veck, och ändå fortsätta slå. Mer kraft, men livet rinner bort tills man släpper. Passar White Heat helt. Endgame eller akt 3.
- **Living Armour:** rustningen spricker upp och glöder mer ju varmare vapnet är. Hör ihop med lavavingarna.
- **Bossar:** The Hollow Smith (tar spelarens egna abilities), The Ash King (stjäl värme) och Mother of Cinders (bon som måste slås sönder) är bäst. Akt 2 och 3.
- **The Last Ember** som unik, inte för alla. **Boss Remnants** som currency från bossar. **Byn i tre steg** finns redan i planen.
- **Tas inte med:** Bone Chapel (byta i trädet är gratis), blå och violetta rarity-effekter om de skymmer striden, oidentifierat gear.

## Akt 2: The Salt Stair (vald grund 24 december)

Grund: `docs/from_chatgpt/ACT-2.md`. Idéer: `docs/from_chatgpt/act2/ideas.txt`. Bilder i `docs/from_chatgpt/act2`, musik i `docs/from_gemini/music`. Mitt urval, Simon kan ändra:

- **Klart 25 december:** sex grader, passiva gems, supports i grader, Shockwave och Brinehook som droppar. Ability-gems har inga grader än, legendary och unika gems hör till endgame.
- **Läget 25 december:** The White Ford, The Mirror Pans och The Rope Mile går att spela, med saltskorpor, heta dammar, speglingar, mjuk mark, falska stolpar och Salt Leech. Kvar: The Empty Sluice, Nell och bossen. Striden och de åtta byggena balanseras först (docs/balance).
- **Zoner:** The White Ford (dränkt äppelträdgård), The Mirror Pans, The Rope Mile, The Empty Sluice. Nells sluss är platsen att vila på.
- **En ny sak per zon:** ford = salt som går sönder av tunga slag och visar gömda saker. Pans = turkosa dammar där Quench ger en ångsmäll, och spegelbilder som avslöjar Underwing. Rope Mile = gul duk visar den säkra vägen, och ibland har någon flyttat den. Sluice = vattnet stiger.
- **Fiender:** Tugmussel (Dash bryter repet), Panback (rusar in i väggen och tappar saltet), Underwing (syns först som spegelbild), Needlewife (strupen sväller före skottet).
- **Old Hinge i tre faser:** porten står (100–70 %), vattnet stiger och Tugmussels kommer (70–35 %), porten brister och svagheten syns (35–0 %).
- **Slutet:** vattnet rinner bort. Under terrasserna går hundratals glödande kedjor ner i mörkret. Nell: "Well. That explains why the water was warm." Det leder till akt 3.
- **Hemlig boss:** The Man Beneath the Water, spegelbilden som slutar följa dig. Byggs sist, efter Old Hinge.
- **Effekter:** ånga om stövlarna, regn som fräser mot vitt stål, vattenringar, salt som splittras.
- **Senare:** Brinehook, Steamstep och Iron Tide som abilities (akt 3), de sex unika föremålen (endgame), Salt Tempering slås ihop med currency.
- **Tas inte med:** regn som kyler bladet (värmen är spelets hjärta och ska inte tas av vädret), broar som rasar, åtta platser i stället för fyra, och rustning som växer när man står still.

## Akt 3: The Hanging Furnace (förslag)

Ett helt underjordiskt rike av järn, upphängt i kedjor över ett hav av smält metall. Kommer direkt ur slutet på akt 2, och passar The Forge Within och The Hollow Smith.

## Fler platser för gear (Simons idé 24 december 22:02, mitt förslag)

I dag finns fyra: vapen, rustning, handskar, amulett. Tre nya öppnas en i taget, så att varje akt ger något:

| När | Ny plats | Vad den bär |
|---|---|---|
| Akt 2, start | **Stövlar** | Dash flyttar hit från rustningen, och får egna hål |
| Akt 2, efter Old Hinge | **Hjälm** | Passiva gems och skydd |
| Akt 3 | **Ring** | Ingen ability. En stark egenskap |

- Rustningen får liv och Resistance som sin sak när Dash flyttar.
- **Den totala kraften ska vara densamma.** Raderna sprids på fler föremål, annars spricker kraft-tabellen.
- Högst sju platser. Fler blir för mycket att jämföra i mobilen.
- Gamla sparfiler: Dash följer med till stövlarna, inget försvinner.

## Set: åtta kompletta utrustningar i endgame (idé 24 december 22:07, från ChatGPT)

Allt om dem: `docs/from_chatgpt/sets/sets.txt`, bilden `eight_sets.webp`. Bara endgame, faller aldrig i akterna. Fyra delar var (vapen, handskar, rustning, amulett), bonus vid 2, 3 och 4 delar. Stövlar, hjälm och ring hör aldrig till ett set, så man har alltid tre egna val.

- **Byggs i den här ordningen, ett i taget:** 1 Heart of the Furnace, 2 Wings of the First Flame (får lavavingarna och Bladestorm), 3 Chains of the Drowned (Old Hinge), 4 Crown of the Ashen King, 5 Blood of the Blacksmith, 6 The Hollow Reflection, 7 The Last Mountain, 8 The Unfinished God.
- **Vingarna hör till ett set, inte två.** Heart of the Furnace får skorstenarna i lågor i stället.
- **Ändras:** två halva set samtidigt är tillåtet, men de räknas in i kraft-tabellen. Stenjätten och gudaformen får ingen odödlighet. Åtta fragment plus 40 fragment blir en enda sorts fragment. Fyra kvaliteter på set stryks först, eftersom raderna redan slumpas med perfekt som högst.
- **Sju folds** (The Unfinished God) krockar med noden som ger fler folds. Taket är sju totalt.
- **Drop:** måltavla per boss, 40 fragment ger en vald del, och nionde bossen utan set ger säkert en.
- **Krav innan:** rarities, maps med bossar och de nya bossarna. Varje set kräver en egen hjältemodell från tre håll.

## Byggen som växer i lager

Ett bygge ska inte vara klart från början. **Varje del låser upp nästa.**

**Bladestorm**

| Lager | Vad du hittar | Vad som ändras |
|---|---|---|
| 1 | Abilityn | En kort snurr med väntetid |
| 2 | Unique vapen | Du kan **hålla in** den så länge du har värme |
| 3 | Unique handskar | Varje kill ger värme, så stormen kan fortsätta |
| 4 | Keystone Mill of Blades | Större skada, men du måste gå nära |
| 5 | Länkar och runor | Gnistor, kedjor eller frost i virveln |

Bromsen: inga folds medan du snurrar, och stormen slocknar när värmen är slut.

**Shockwave**

| Lager | Vad du hittar | Vad som ändras |
|---|---|---|
| 1 | Abilityn | Ett slag i marken som ger en ring |
| 2 | Unique vapen | De som dör skickar ut egna ringar |
| 3 | Unique amulett | Orange Quench startar också en ring |
| 4 | Bell Runner i trädet | Större ringar när du dödar i rad |

Bromsen: högst tre ringar i följd.

**Dash**

| Lager | Vad du hittar | Vad som ändras |
|---|---|---|
| 1 | Hot Crossing i trädet | Dash genom attacker ger värme |
| 2 | Unique rustning | Du bränner det du dashar genom |
| 3 | Unique handskar | En kill ger dashen tillbaka |
| 4 | Unique amulett | Vid vitglöd slutar varje dash med en smäll |

Bromsen: en boss ger inga gratis dashar, och gratis dashar gör dig inte osårbar.

De åtta byggen som redan finns i trädet blir kvar och får egna uniques.

## Uniques

ChatGPT har ritat 24 stycken, sex för varje del av spelet. Var och en ändrar hur du spelar och har en nackdel.

- **Akt 1:** en säker, från Forge Warden.
- **Akt 2:** en säker från bossen, och ungefär en till.
- **Akt 3:** ungefär en var 45–60 minut.
- **Endgame:** ungefär en var 20–40 minut. Du kan märka den du jagar, så faller den oftare.

### Unika vapen ska synas

Den som bär ett unikt vapen ska kännas igen direkt.

- **Egen 3D-modell** för varje unikt vapen. Aldrig ett vanligt vapen i ny färg.
- **Eget liv:** ett svagt sken i vila, ett eget spår i luften vid varje hugg och ett eget ljud.
- **Tre steg med värmen:** vapnet ser olika ut vid röd, orange och vit. Vid vitglöd visar det sitt rätta jag.
- **Utseendet visar kraften.** Bladestorm-vapnet drar luften runt sig, bomb-vapnet bär på en låst glöd.
- **Egen stund när det faller:** ljuspelare, ljud och namnet stort på skärmen.
- **Andra unika delar** syns också: handskar som glöder, en rustning som ryker, en amulett med ljus i bröstet.
- **Senare: skins.** Hos Hilda kan du låta ett föremål se ut som ett annat du har hittat.
- **Gränsen:** gubben och fienderna ska alltid synas. Skenet dämpas i stora horder.

## Endgame: maps

Stora smedjan blir platsen där du tänder dina maps. **Gjutformar** är våra maps.

1. **En form faller** från fiender, kistor och bossar.
2. **Du ändrar den om du vill.** Farligare form, bättre byte.
3. **Du tänder den** i smedjan och springer igenom den på 2–4 minuter.
4. **Du får nya former.** Ofta samma nivå, ibland en högre. Bossen ger säkrast den högre.

- **20 nivåer.** Varje steg ger fienderna 12 % mer liv och 5,5 % mer skada.
- **En bossport på 5, 10, 15 och 20.** Första segern ger något för alltid, till exempel ett hål.
- **Du kan aldrig fastna.** Hilda gjuter alltid en form på din högsta klarade nivå minus ett.
- **Fart:** du blir snabbare ju fler du dödar i rad, bytet plockas upp när du springer förbi och du behöver aldrig gå tillbaka.

**Bossportarna** (nivå 5, 10, 15, 20): utseendet utgår från `docs/from_chatgpt/places/forge_gate_arena.webp`. Rund stenplan med solen i golvet, eldfat runt om och en ugn bakom galler där bossen kommer ut. Byggs i vår egen vinkel. Bilden själv kan bli laddskärm.

## Currency

Pengar som gör något. Shards betalar, resten är smedens saker. Bilder finns i `docs/from_chatgpt/currency`. De ligger i en egen ficka och tar ingen plats i väskan.

| Föremål | Vad det gör | Börjar falla |
|---|---|---|
| **Shards** | Betalar Hilda och Bram | Akt 1 |
| **Whetstone** | Common blir uncommon: en stat till | Akt 1 |
| **Hilda's Mark** | Slumpar om en rad. Man väljer sedan gammal eller ny | Akt 1, sent |
| **Trait Brand** | Uncommon blir rare: man väljer egenskapen | Akt 2 |
| **Rune Chisel** | Slumpar om en gems siffra. Man väljer sedan gammal eller ny | Akt 2 |
| **Ability Scroll** | Höjer en ability ett steg, högst fem | Akt 3 |
| **Slag** | Gör en map farligare och rikare | Endgame |
| **Bellows Dust** | Höjer en map en nivå | Endgame |
| **Warden's Seal** | Öppnar vägen till en boss | Endgame |

- **Ett föremål kan aldrig förstöras.** Slumpen får ge ett sämre förslag, aldrig ett sämre föremål.
- **Mark och Chisel ger aldrig den högsta siffran.** Det perfekta måste man hitta.
- **Högst två sorters material per jobb**, och bara det som går att använda just nu visas.
- Allt man smälter ger shards, och en liten chans till en Whetstone.

## Väska och valv

**Stil: Gjutningen** (Simons val 24 december, `docs/sketches/cast.py`). En degel med smält stål i mitten, kanaler i svart sand till varje föremål, dess ability och gems. Metallen rinner fram när en gem läggs i och stelnar när den tas bort. Unika abilities har egen metallfärg, legendary spräcker sanden, en full kedja får ett hammarslag. Currency dras till föremålet. Tryck på degeln för hela bygget. Stjärnorna och Korten (`wild.py`) är sparade som idéer.

**Lavavingar** (Simons idé 24 december, `docs/sketches/wings_src.html`): vingarna växer med värmen, och vecken ger det sista. Vid vit värme och fem veck är de fullt utslagna och lyser. Quench slår ihop dem, och smällen växer med dem. De är en belöning i endgame, från en unik gem eller ett legendary bröstpansar, och följer med i Bladestorm.

**Gems är klara som design:** `docs/from_chatgpt/gems/gems.json` med 24 ikoner. Där den skiljer sig från tabellerna i den här planen gäller planen. Life leech är liv per sekund, och högsta resistance är 60 %.


**Skiss 24 december:** `docs/sketches/bag_and_gems.html`. Väska och gems är en enda skärm: utrustningen med sina länkade hål överst, väskan med 40 platser under. Man drar en gem till ett hål, eller trycker på den och sedan på ett grönt hål. Ability är rund, support sexkantig, passiv en romb. Texten under varje kedja säger vad den gör. Skiss 2 slår ihop förslagen: hjälten visas för gear, och kedjorna fälls ut när man rör en gem. Länkarna är röd, orange och vit. Tryck på ett tomt hål visar bara det som passar. Valvet flyttar med ett tryck, och håll in väljer flera. Cooldown gäller den ability den är länkad till, övriga passiva hela hjälten.


- **Väskan** går från 12 till 40 platser. Ett föremål per ruta, automatisk sortering, och allt skräp smälts med ett tryck.
- **Valvet i Ashford** får 4 flikar med 50 platser var, och sökning på plats, stat och kraft.
- **Ljus på marken** bara för det som kan vara bättre än ditt, eller är unikt.

## Så bygger vi, ett steg i taget

Du testar varje steg i webbläsaren innan nästa börjar.

1. **Rätta kurvan.** Faran växer inte med level i dag, och fienderna får mindre liv mellan level 20 och 30. Kallade fiender slår för svagt.
2. **Stats med slumpade spann**, statsskärm och jämförelse.
3. **Väska och valv.**
4. **Sockets och länkar** på gearen. Dina supports flyttas med.
5. **Bladestorm** och dess första två lager.
6. **De sex uniques för akt 1**, med egna modeller och effekter.
7. **Maps** i stora smedjan, först 12 nivåer.
8. **Shockwave och Dash-bygget.**
9. **Akt 2 och 3** när du säger till.

Steg 1–6 gör akt 1 färdig.

## Idéer att välja bland

1. **Vik ihop två likadana uniques:** en rad höjs lite, aldrig över max. Liten att bygga.
2. **Quench-färgen bestämmer bytet:** röd, orange och vit ger olika material. Liten att bygga.
3. **Den jagade:** en fiende som dödade dig kommer tillbaka starkare. Mellanstor.
4. **Vapnet minns:** stora bedrifter ger det ett namn. Liten.
5. **Ashford växer** av bosstroféer. Stor.
6. **Boken** över alla uniques och dina bästa siffror. Liten.

## Det här behöver du bestämma

1. Är planen rätt i stort?
2. Vilka idéer vill du ha med?
3. Sex stridsknappar i stället för fem när den fjärde abilityn kommer. Är det okej?

## Var det kommer ifrån

- Path of Exile har 75 % som tak för resistance och drar av upp till 60 % under resan. Leech har också ett hårt tak.
- [Path of Exile tog bort färgkravet på sockets 2026](https://www.pathofexile.com/forum/view-thread/3985332/filter-account-type/staff). Därför har vi inga färgade hål.
- [Diablo 3 räknar tiden sedan förra legendaryn](https://diablowiki.net/Pity_timer) och hjälper till efter ungefär två timmar.
- Diablo 4 tog bort villkorade rader på gear för att det blev för rörigt.
- Beräkningen på Emberforge kommer från vår egen kod och en förenklad modell. Skillnader under 5 % säger inget.
- Speltider, slag per fiende, spann och hur ofta saker faller är våra egna mål.
