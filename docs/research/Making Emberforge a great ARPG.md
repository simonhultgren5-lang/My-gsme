# Så blir Emberforge en riktigt bra ARPG

Emberforge känns platt för att nästan allt utanför striden bara ändrar siffror. Smeden, gems, stats och level-ups svarar alla på samma fråga: "hur gör jag mer skada?" Inget svarar på "hur vill jag slåss?" Dessutom är figurerna ritade med enkla former, så det ser inte ut som Diablo.

Du har valt **White Heat**: vapnet hettas upp av varje slag, och du bestämmer när värmen ska släppas lös. Det är också den idé vi rekommenderar, för den ändrar vad tummarna gör redan första minuten.

**Fyra ändringar betyder mest:**

1. Bygg striden, lootet och smeden runt White Heat.
2. Låt fiender reagera på slag och attackera på olika sätt.
3. Byt de ritade figurerna mot bilder gjorda från 3D-modeller. Det arbetet har börjat.
4. Ta bort tomma saker och gör färre föremål som ändrar hur du spelar.

Börja inte om från noll. Byt en del i taget, så att spelet alltid går att spela.

**Så läser du rapporten:**
- **Utvecklare** = sagt av folk som gjort spel.
- **Spelare och guider** = wikis, guider, recensioner och kritiker.
- **Vårt test** = mätt av oss, ofta med bottar.
- **Vårt förslag** = vår idé, inte bevisad.

En bot siktar bra och reagerar snabbt. **Bottens tider är inte mänskliga tider.**

## Grunden är bra, men lagren ovanpå är tomma

**Vårt test.** Granskningen använde delvis en äldre version. Bossens skada och pilen är redan rättade. Det här finns kvar:

- **Tomt loot:** ungefär 6 av 16 föremål per genomspelning gör ingenting alls. Detsamma gäller 42 % av köpmannens varor.
- **Smeden är för stark:** 495 shards tog startyxan från 17–25 till 116–190 skada. En genomspelning ger 656.
- **Level-up-valen försvinner** när zonen är slut.
- **Eld är svagt:** Kindle gjorde en zon högst 5 % snabbare. Force gav 12 %.
- **Lite variation:** hela Act 1 tog en bot ungefär tre minuters strid.

Det bästa i spelet är att ducka. I Old Mine sjönk bottens dödsfall från 9,4 till 0 när den gjorde det.

**Spelare och guider:** i 4 490 Steam-recensioner av tolv små action-RPG var klumpig strid det största enskilda klagomålet ([Steam Page Analyzer](https://www.steampageanalyzer.com/blog/indie-action-rpg-mistakes-steam-reviews)). En AI sorterade dem, så se det som en fingervisning.

## White Heat binder ihop hela spelet

Det här är **vårt förslag**.

**Så fungerar det:** varje träff gör vapnet hetare, från rött till orange till vitt. Hetare vapen slår bredare och sätter eld på fiender. En ny knapp, **Quench**, kyler vapnet och släpper all värme i en smäll. Färgen avgör hur stor smällen blir.

**Valet du gör hela tiden:** släppa nu, eller vänta lite till? Ett vitglödgat vapen bränner också dig långsamt. Om det irriterar mer än det lockar är det första vi tar bort.

**Det här ändras runt idén:**

- **Fiender:** imps äter värme. Kalla brutes spräcks med Quench. Warlocks stjäl värme.
- **Loot:** föremål ändrar reglerna för värme.
- **Mindre att hålla reda på:** Kindle, Chill, Force och Swift blir egenskaper för värme. Dexterity försvinner.
- **Byn:** smedjan lyser starkare efter varje zon.

**Världen** kan vara liten men märka dig. Imps är misslyckade gjutningar från den stora smedjan. Tre röster räcker: Brannoc, Elder Maren och Forge Warden. De har korta repliker som beror på vad du gjort.

**Utvecklare:** Hades väljer mellan färdiga händelser efter hur rundan går, så att spelet verkar lägga märke till spelaren ([Game Developer](https://gamedeveloper.com/design/how-supergiant-weaves-narrative-rewards-into-i-hades-i-cycle-of-perpetual-death)).

**Risker:** du har redan fyra knappar, så en femte kan bli trång. Värmemätare finns i andra spel. Det egna ska vara kopplingen mellan timing, vapen och fiendetyp.

**Valdes bort:** *The Last Fire*, där du bär byns sista eld, men straffas när du använder de roliga attackerna. *One Blade*, där du har samma vapen hela livet, men med långsam start och mycket ny grafik.

## Behåll fem saker, bygg om sju, slå ihop eller stryk resten

**Vårt förslag:**

| Del | Beslut | Varför |
|---|---|---|
| Sikte, dash, varningar | Behåll | Fungerar bra |
| Kartor, minimap | Behåll | Zonerna behöver egna utseenden |
| Sparning, tester | Behåll | Skyddar det du har |
| Ramen för gems | Behåll | Innehållet byts |
| Effekter på legendaries | Behåll | De ändrar striden |
| Fiender och boss | Bygg om | För lika varandra |
| Item-stats, item power | Bygg om | Ändrar bara siffror |
| Köpman | Bygg om | Säljer tomma saker |
| Smed | Bygg om | Ska bli spelets hjärta |
| Byn | Bygg om | Är en meny, inte en plats |
| Bilder | Bygg om | Störst synlig vinst |
| Ljud | Bygg om | Bara pip i dag |
| Level-up-val, masteries | Slå ihop | Ett val som sitter kvar |
| Fem rarities | Slå ihop | Tre räcker |
| Quests | Slå ihop | Alla betyder "töm zonen" |
| Grå föremål | Ta bort | Har inga stats |
| Fria arenan | Ta bort | Ger mer XP och shards än zonerna |
| Score, magic find | Ta bort | Syns inte eller gör inget |
| Armor-, Ward-, Resist-text | Ta bort | Ingen regel använder dem |
| Codex, Analyst, Vault med flera | Ta bort | Inte ett spel |

De gamla verktygsskärmarna är 46 % av Kotlin-koden. Spara dem i historiken och frys Android-appen.

**Vänta med** Act 2, rifts, passive board, enchanter och gambler.

## Striden ska få rytm och svar

I dag gör varje Cleave samma sak. Ett slag avbryter aldrig fiendens attack. En fiende som laddar en attack flyttar sig inte ens när du träffar den.

### Dina slag

**Vårt förslag:** håll in Cleave och få en kedja på tre slag. De två första är snabba. Det tredje är tungt, når längre och knuffar bort fiender. Skadan över tid blir densamma som nu. Varje träff ger värme.

Skills ska också hjälpa varandra. Flame Wave tänder eld. Bolt förbrukar elden och hoppar till tre grannar. Cleaves tredje slag ger dig plats.

### Fiendernas svar

**Vårt förslag:** imps avbryts av varje träff. Brutes har en **balansmätare**. När den är full faller de i 1,4 sekunder. Quench fyller den mest. Träffar du under deras uppladdning fylls den också snabbare, så det lönar sig att våga gå in.

**Spelare och guider:** tiden är lånad från Dead Cells ([Dead Cells Wiki](https://deadcells.wiki.gg/wiki/Mechanics)).

### Fem fiender med varsitt jobb

**Vårt förslag:**

| Fiende | Gör | Ditt svar |
|---|---|---|
| Imp | Hoppar i en linje | Kliv åt sidan |
| Brute | Svingar eller rusar | Locka in den i väggen |
| Warlock | Skjuter på avstånd | Ta dig nära |
| Sköldbärare (ny) | Skyddar framåt | Gå runt |
| Helare (ny) | Läker en vän | Döda den först |

**Utvecklare:** Kingdoms of Amalur gav varje attack ett pris och hela gruppen en budget. Då kan många vara nära utan att alla slår samtidigt. Vi vill göra likadant, och låta dem som väntar cirkla ([Game AI Pro](http://www.gameaipro.com/GameAIPro/GameAIPro_Chapter28_Beyond_the_Kung-Fu_Circle_A_Flexible_System_for_Managing_NPC_Attacks.pdf)).

### Forge Warden

**Vårt test:** med livet ×4 och skadan ×1,25 vann en bot med bra gear 40 av 40 försök, på ungefär 11–14 sekunder. Bossen är rättvisare nu, men har fortfarande bara en närattack. Under halva livet skjuter den också fyra skott som saknar varning på marken.

**Vårt förslag:** ge den tre tydliga attacker från start:
- en hammarkombo
- ett markslag där hammaren fastnar
- en rusning som du kan locka in i en pelare

Glödregn och brinnande golv kommer senare i fighten. Målet är 60–90 sekunder för en människa.

**Utvecklare:** en stridsdesigner på Vigil Games skrev att bossvarningar fungerar bäst runt 1–1,5 sekunder. Öppningen efteråt måste räcka för att springa fram och göra en hel kombo ([Game Developer](https://gamedeveloper.com/design/opinion-boss-design---tips-from-a-combat-designer)).

## Utseendet löses med 3D-modeller som blir bilder

Vi tar gratis 3D-modeller, ger dem mörkt ljus och smuts, och sparar bilder från åtta håll. Sådana bilder kallas sprites.

**Utvecklare:** nästan all grafik i Diablo 2 byggdes i 3D och gjordes om till bilder ([tillbakablick av Schaefer](https://www.cs.hmc.edu/~markk/SWE_copies/postmortem__diablo_ii.html)). I Dead Cells gjorde en enda person all grafik första året med samma metod ([WN Hub](https://wnhub.io/news/art/item-13775)).

**Vårt test:** en färdig hjälte med huva och svärd finns redan. Den har 320 bilder, väger 464 KB och kostade inget. Arbetet med att få in den i dagens spel har börjat. **Ingen människa har bedömt det nya utseendet än.**

Risken är att gratis modeller ser ut som leksaker. Därför ska du godkänna en figur innan vi gör resten.

**Vårt förslag för ordningen:**

1. Hjälte och imp.
2. Golv, väggar och pelare.
3. Varma ljuspölar i kallt mörker, och mjuka skuggor.
4. Dova färger. Starka färger sparas till vapnets glöd, eld, loot och fara.
5. Partiklar sist.

## Loot ska ändra vad du gör

**Utvecklare:** studion bakom Path of Exile vill att varje unikt föremål ska möjliggöra eller förbättra ett sätt att spela ([GameBanshee](https://gamebanshee.com/36ryk)). Diablo 4 minskade antalet drops och gjorde varje föremål starkare ([GameSpot](https://gamespot.com/articles/how-diablo-4-loot-reborn-update-will-make-its-items-and-players-more-powerful-than-ever/1100-6523061/)).

**Spelare och guider:** en kritiker skilde mellan föremål som *definierar* en build och sådana som bara *förstärker* den. De udda var de man mindes ([PC Gamer](https://www.pcgamer.com/games/rpg/unique-items-in-path-of-exile-2-need-to-take-more-inspiration-from-grim-dawns-diarrhea-pants/)).

**Vår regel:** varje föremål har en vanlig stat och en mening som börjar med ett verb. Tolv bra egenskaper räcker långt. Exempel:

- **Hjälm:** håller vapnet vitglödgat i sex sekunder, men du tar mer skada.
- **Handskar:** kastar gnistor framåt vid var femte träff.
- **Ring:** lämnar en brinnande linje efter Flame Wave.
- **Svärdsfäste:** skjuter din Bolt när en het Cleave träffar.
- **Sprucken gjutform:** ger två extra platser för supports, men inga stats.

**Smeden:** smält ett föremål och lär Brannoc dess egenskap. Sätt sedan den på ett annat. Ge uppgraderingar ett tak som följer din level.

**Tre builds att sikta på i Act 1** (vårt förslag):
- **Härdaren** bygger värme och tömmer allt i ett stort slag.
- **Glödhållaren** stannar vitglödgad länge och tål sin egen eld.
- **Eldkastaren** tänder med Flame Wave och skördar med Bolt.

**Vårt test:** botten dog för ofta med bara Bolt eller bara Flame Wave. Den håller avstånd dåligt, så det är en varning, inget bevis.

En trigger, alltså en effekt som startar av sig själv, ska ha väntetid och aldrig starta en ny trigger. **Utvecklare:** Path of Exile 2 stoppade en liknande blixt från att ladda andra triggers ([GGG](https://www.pathofexile.com/forum/view-thread/3826682)).

## Tekniken byts bit för bit

**1. Nya bilder läggs in på dagens sida först.** Det pågår. Sidan ritar med **Canvas**, webbläsarens enkla ritverktyg.

**2. Sedan testar vi din telefon.** En sida visar samma rum i Canvas och i **Phaser**, ett gratis spelverktyg för webben.

**3. Phaser används bara om telefonen klarar det.** Vår gräns är minst 30 bilder per sekund med 40 fiender, helst med 60. Annars provar vi färre lampor. Räcker inte det stannar vi i Canvas. **Samma bilder används i båda, så inget arbete går förlorat.**

Phaser är värt försöket för att ljuset faller på rätt sida av figurer och golv när elden rör sig. I Canvas färgar ljuset bara bilden.

**Vårt test:** med 100 fiender på en konstgjort långsam dator tog Canvas 17,4 millisekunder per bild och Phaser 6,9. Det var få mätningar. **Farten på din telefon är omätt.**

**4. Stridsreglerna skrivs om en gång.** Det sker när White Heat-testet är godkänt, och då i TypeScript, som går snabbare att ändra och testa. Fastnar det behåller vi dagens regler bakom den nya grafiken.

**5. Ljudet byts mot riktiga inspelningar i lager:** sving, träff och en låg duns. Kenneys ljud är fria att använda ([Kenney](https://kenney.nl/assets/rpg-audio)).

**Varför en sak i taget?** I ett forskningstest klarade AI-agenter regler bättre än djup och grafik, och byggde ofta halva spel ([GameCraft-Bench](https://arxiv.org/html/2606.17861)).

## Planen: nio steg som alla går att spela

Ordningen är **vårt förslag**.

1. **Ny hjälte i dagens spel (påbörjat).** Den gamla versionen sparas.
   *Du bedömer:* ser det mer ut som Diablo, ja eller nej?

2. **Minsta testet av White Heat.** En zon med värmemätare, tre färger och Quench. Imps och brutes reagerar olika. Inget nytt loot. Quench tar Flame Waves plats i testet, så knapparna blir inte fler.
   *Du bedömer:* använder du Quench vid olika tillfällen utan att bli tillsagd? Vill du köra en gång till efter fem minuter?
   *Bottar kontrollerar:* bra timing ska vinna tydligt över att alltid trycka direkt och över att aldrig trycka.
   Misslyckas testet två gånger stannar vi och väljer om, innan mer byggs.

3. **Rensning.** Grå föremål, tomma varor, fria arenan och score försvinner. Smeden får ett tak och level-up-valen sparas.
   *Du bedömer:* saknar du något?

4. **Ett helt rum med nya imps, golv och väggar, plus telefontestet.**
   *Du bedömer:* gillar du rummet, och vilka siffror visar telefonen?

5. **Den nya striden på riktigt.** Kedjan med tre slag, fiendernas roller och nya regler i koden. Gamla sparningar ska fungera.
   *Du bedömer:* känns varje fiende olika?

6. **Alla figurer, ljus och ljud.** I Phaser eller Canvas, beroende på steg 4.
   *Du bedömer:* är det tydligt vad som händer när skärmen är full?

7. **Nya Forge Warden.**
   *Du bedömer:* förstod du varför du dog?

8. **Loot, smed och by.** Tolv egenskaper, tre builds och Brannoc på en riktig plats.
   *Du bedömer:* fick ett fynd dig att spela annorlunda?

9. **Ashford Fields och bossen helt färdiga.**
   *Du bedömer:* vill du spela igen utan belöning?

Först efter ett ja i steg 9 bygger vi ut de andra zonerna, och sedan Act 2. **Inga nya system före det.**

**Ett beslut väntar, före steg 8:** får en legendary-effekt finnas redan i Act 1? Din nuvarande regel säger Act 2. Vi föreslår en enda, som försmak.

## Det här vet vi inte

- **Känslan:** ingen människa hade spelat versionen med kartor när vi skrev detta.
- **White Heat:** idén är inte provad av någon, inte ens av en bot.
- **Telefonen:** farten är inte mätt.
- **Våra siffror** för slagtider, balansmätare och budget är startvärden och otestade.
- **Licenser:** hjälten och flera monster kommer från Quaternius. Att de är fria (CC0) läste vi bara i en [paketfil](https://www.npmjs.com/package/@netforge/asset-library-files), inte på modellernas egna sidor. Kontrollera det innan spelet sprids. Licensen för ljudpaketet Sonniss är inte heller läst.
- **Vibration** fungerar inte i webbläsaren på iPhone ([Can I use](https://caniuse.com/vibration)). På Android kan den vara ett extra tillval, men aldrig den enda signalen.
- **Phaser 4** är bara åtta månader gammalt. Därför låser vi versionen.
- **Källorna** lästes genom ett verktyg som sammanfattar. Därför finns inga ordagranna citat, och detaljer kan ha missats.

## Källor

**Utvecklare**
- [Game AI Pro: Amalurs attackbudget](http://www.gameaipro.com/GameAIPro/GameAIPro_Chapter28_Beyond_the_Kung-Fu_Circle_A_Flexible_System_for_Managing_NPC_Attacks.pdf)
- [Game Developer: bossdesign](https://gamedeveloper.com/design/opinion-boss-design---tips-from-a-combat-designer)
- [Game Developer: Hades berättande](https://gamedeveloper.com/design/how-supergiant-weaves-narrative-rewards-into-i-hades-i-cycle-of-perpetual-death)
- [Schaefer: Diablo 2](https://www.cs.hmc.edu/~markk/SWE_copies/postmortem__diablo_ii.html)
- [WN Hub: Dead Cells grafik](https://wnhub.io/news/art/item-13775)
- [GameBanshee: unika föremål i Path of Exile](https://gamebanshee.com/36ryk)
- [GameSpot: Diablo 4:s nya loot](https://gamespot.com/articles/how-diablo-4-loot-reborn-update-will-make-its-items-and-players-more-powerful-than-ever/1100-6523061/)
- [GGG: ändrade triggers](https://www.pathofexile.com/forum/view-thread/3826682)

**Spelare, guider och kritiker**
- [Steam Page Analyzer](https://www.steampageanalyzer.com/blog/indie-action-rpg-mistakes-steam-reviews)
- [Dead Cells Wiki](https://deadcells.wiki.gg/wiki/Mechanics)
- [PC Gamer om unika föremål](https://www.pcgamer.com/games/rpg/unique-items-in-path-of-exile-2-need-to-take-more-inspiration-from-grim-dawns-diarrhea-pants/)

**Teknik, forskning och licenser**
- [Phaser på npm](https://www.npmjs.com/package/phaser)
- [GameCraft-Bench](https://arxiv.org/html/2606.17861)
- [Can I use: vibration](https://caniuse.com/vibration)
- [Kenney RPG Audio](https://kenney.nl/assets/rpg-audio)
- [Paketet med Quaternius-modeller](https://www.npmjs.com/package/@netforge/asset-library-files)

**Våra egna tester:** granskningen av spelet, bottkörningarna, jämförelsen mellan Canvas och Phaser och provbilderna, 22–23 december 2026.
