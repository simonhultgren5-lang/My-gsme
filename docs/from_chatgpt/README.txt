EMBERFORGE   /   ASHFORD
Öppna index.html i webbläsaren efter att du packat upp mappen.
Om din mobil inte öppnar lokala mappar kan du använda den separata filen Emberforge.html.

Armoury   Tryck på ett föremål för effekt och nedladdning.
White Heat   Strike ökar värmen ett steg åt gången. Vid vitt ger slag en fold.
Take a hit tar bort folds. Quench tömmer värmen. Det här är en UI-demo.
Icon shelf   Tryck på en ikon för att spara den.

Till Claude
• web/ innehåller 31 transparenta WebP-filer i 256 × 256 plus en skiss av stridsvyn.
  Använd små webbilder i spelet. Ladda endast de föremål som visas.
• png/ innehåller 31 större individuella transparenta PNG-filer. art/ har hela arken
  samt två exempel på gränssnittet. Stridsbilden är en målbild med inbyggda kontroller.
• icons/ innehåller 16 SVG-symboler. Kombinera breath, crack och release med
  respektive värmefärg för att göra tillstånden tydliga även utan färgseende.
• data/items.json är källan för 22 designförslag. items.js är en kopia för offlinevisning.
  Effekterna är inte balanserade eller kopplade till stridsmotorn. Testa ett vapen åt
  gången. Sekundära träffar bör inte aktivera samma effekt igen.
• Behåll spelets riktiga värmegränser, folds och sparformat. De tre diamanterna
  i stridsskissen är ett exempel. Läs antalet från spelet.
• styles/forge.css har färger, knappar och typografi. Avgränsa globala stilar före
  integrering. Cinzel för namn, Source Sans 3 för brödtext och siffror.
  Typsnitten hämtades från github.com/google/fonts, ofl/cinzel och ofl/sourcesans3.
  Bifoga respektive OFL-licens vid distribution.
• data/Emberforge-repliker.txt innehåller de 18 replikerna.
