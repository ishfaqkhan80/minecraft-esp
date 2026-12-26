# Algoritmer for posisjonsestimat og bredere community-dekning

Dato: 2026-12-26. Bygger på `protokoll_og_datakilder.md` og `forskning_og_community.md`, som ikke gjentas her.

**Merking.** Type: **[Fagfellevurdert]**, **[Preprint]**, **[Utviklerdok]** (utviklerens egne påstander), **[Kildekode]**, **[Anekdotisk]** (forum og kommentarer). Lesedybde: **[S+R]** = sammendrag og resultatdel lest, **[Utdrag]** = bare enkelte avsnitt lest, **[Søk]** = bare sett i søkeresultat, **[Sitert via]** = lest om i en annen artikkel. Ingen artikkel er lest ord for ord fra start til slutt. Konferansenavn for FUSION og EUSIPCO er hentet fra nettadresser og filnavn.

## 1. Hvilke metoder anbefales når man bare måler retning (bearings-only)?

### Takeaway
Ingen metode vinner alltid. Et vanlig kartesisk EKF er den dokumenterte dårlige løsningen. Flere avstandshypoteser, partikkelfilter eller batch-glatting er de robuste valgene. Hvilken bevegelsesmodell man antar, betyr ofte mer enn hvilket filter man velger.

### Cited Findings

| Metode | Kilde | Målt resultat | Status |
|---|---|---|---|
| Faktorgraf (batch-glatting) mot RP-EKF og log-polar EKF | [Helgesen og Brekke, FUSION 2022](https://folk.ntnu.no/edmundfo/fusion2022preprints/HelgesenBrekkeBearingFactor.pdf) | Posisjons-RMSE 49,26 m mot 267,09 m (RP-EKF) og 175,67 m (log-polar EKF), 500 simuleringer. Glattet i ettertid: 31,66 m | Konferanseartikkel, forfatterkopi [S+R] |
| EKF, UKF, partikkelfilter (PF), Shifted Rayleigh-filter (SRF) | [Arulampalam, Clark og Vinter, FUSION 2007](http://fusion.isif.org/proceedings/fusion07CD/Fusion07/pdfs/Fusion2007_1489.pdf) | Divergerte spor i ett krevende scenario: 21 / 5 / 0 / 0 (antall kjøringer ikke lest). Relativ regnetid: 1,0 / 14,2 / 385,9 / 2,7 | Konferanseartikkel [S+R] |
| PLKF, IMM-PLKF, polynomtilpasning, Gaussisk prosess (GP) | [Fu m.fl., arXiv 2410.18669 v4, november 2025](https://arxiv.org/abs/2410.18669) | Gjennomsnittsfeil i 2D, tilfelle 1 / 2 / 3. PLKF: 0,010 / 2,993 / 4,225. IMM-PLKF: 0,010 / 0,412 / 0,226. Polynom: 0,011 / 0,311 / 0,053. GP: 0,026 / 0,059 / 0,052 | [Preprint] [S+R] |
| PF med flere bevegelsesmodeller mot IMM-EKF og IMM-UKF | [Arulampalam m.fl., 2004](https://www.semanticscholar.org/paper/Bearings-Only-Tracking-of-Manoeuvring-Targets-Using-Arulampalam-Ristic/dfb9cc9c5356a09e12061cedb464fa61a1c2f55c) | PF oppgis som best for manøvrerende mål. Tallene er ikke lest | [Fagfellevurdert] [Søk] |

- **Batch-glatting har en felle.** Faktorgrafen hadde lavest feil, men undervurderte usikkerheten ekstremt: ANEES for posisjon var over 10^12, der 95 %-intervallet er 1,53–2,54. — [Helgesen og Brekke](https://folk.ntnu.no/edmundfo/fusion2022preprints/HelgesenBrekkeBearingFactor.pdf)
- Samme artikkel sier at standard EKF er funnet uegnet for problemet, og at log-polare koordinater og en bank av EKF-er med ulik startavstand er utviklet for å bøte på det. — [Helgesen og Brekke](https://folk.ntnu.no/edmundfo/fusion2022preprints/HelgesenBrekkeBearingFactor.pdf)
- **Bevegelsesmodellen avgjør.** I tabellen over er tilfelle 1 et mål som passer modellene. PLKF med konstant fart er da best på linje med IMM, men feiler grovt når målet svinger (tilfelle 2 og 3). — [Fu m.fl.](https://arxiv.org/abs/2410.18669)
  - IMM-KF-F i samme artikkel er utelatt over, fordi den bruker fulle målinger og ikke bare retning.
- **PLKF** er rask og stabil, men har et kjent skjevhetsproblem som krever korreksjon. — [Nguyen og Dogancay, 2017](https://www.researchgate.net/publication/319476512_Improved_Pseudolinear_Kalman_Filter_Algorithms_for_Bearings-Only_Target_Tracking) [Søk]
- **CKF** brukes fortsatt som standardfilter i ny forskning, blant annet av Ristic og Arulampalam i 2026. De beskriver at filteret kan divergere når observatøren manøvrerer for hardt. — [arXiv 2605.02120](https://arxiv.org/abs/2605.02120) [Preprint] [S+R]
- **Lærte filtre 2023–2026:**
  - En LSTM anslår posisjon og fart fra retning for en agent som sirkler rundt målet. Dette er styring, ikke en filtertest. — [arXiv 2504.19463](https://arxiv.org/abs/2504.19463) [Preprint] [Søk]
  - Et CNN-BiLSTM styrt av partikkelfilter ga lavere feil enn PF alene (0,17–0,34° mot 0,61–1,38°). Det følger *vinkelsporet* i sonardata og anslår ikke avstand, så det løser ikke vårt problem. — [Sensors 2025](https://pmc.ncbi.nlm.nih.gov/articles/PMC12473789/) [Fagfellevurdert] [Utdrag]

### Inferences
- RMSE-tallene kommer fra sonar- og båtscenarier med støyende sensorer. De kan ikke overføres til blokker i Minecraft. Rangeringen og feiltypene er det nyttige.
- Fagfeltets normale problem er støy. Her er vinkelen nesten eksakt når den sendes. Hovedproblemene er at avstanden er ukjent og at målet kan flytte seg.

### Gaps
- Et søkesammendrag sa at PF var best og RP-EKF bare marginalt dårligere i en eldre artikkel av Arulampalam og Ristic. Jeg fant ikke lenken til artikkelen, så påstanden er ubekreftet.
- Jeg fant ingen artikkel fra 2023–2026 som sammenligner PLKF, CKF, PF, faktorgraf og lært filter på samme oppgave.
- Artikler hos PMC, ResearchGate, IRISA og EURASIP/SpringerOpen lot seg ikke åpne (se del 7).

## 2. Hvordan må observatøren bevege seg for at avstanden skal kunne beregnes?

### Takeaway
Du må bevege deg på tvers av siktelinjen. Er målet i bevegelse, må du også endre egen kurs eller fart. En rett strekning er nok bare hvis målet står stille.

### Cited Findings
- Observatøren må ha bevegelse av høyere orden enn målet, med komponenter på tvers av retningen til målet (Fogel og Gavish, 1988). — sitert via [Ning m.fl., arXiv 2401.17117](https://arxiv.org/abs/2401.17117) [Preprint] [Utdrag]
- Tverrgående bevegelse er en nødvendig betingelse for å observere avstand. — [Ristic og Arulampalam, arXiv 2605.02120](https://arxiv.org/abs/2605.02120) [Preprint] [S+R]
- **Den nyeste sammenligningen jeg fant (mai 2026, 5 000 simuleringer, vilkårlige enheter)** — [arXiv 2605.02120](https://arxiv.org/abs/2605.02120):

| Strategi for kursendring | Snittfeil | Standardavvik | Største feil |
|---|---|---|---|
| Vinkelrett på siktelinjen (enkel regel) | 3,343 | 4,445 | 49,0 |
| Mest Fisher-informasjon (D-optimal) | 2,243 | 5,951 | 246,1 |
| Dyp forsterkende læring, beste innstilling | 2,336 | 2,945 | 26,2 |

  - Testen har én kursbeslutning per kjøring. Den er altså ikke en test av lange ruter.
- Klassisk arbeid maksimerer determinanten til Fisher-informasjonsmatrisen for å finne beste rute. — [Oshman og Davidson, 1999](https://ieeexplore.ieee.org/document/784059/) [Fagfellevurdert] [Søk]
- Utviklere i Minecraft har kommet til det samme i praksis:
  - LocatorTriangulation oppgir 20–150° mellom siktelinjene som godt, 70–100° som nesten perfekt og under 20° som dårlig. — [Modrinth](https://modrinth.com/project/D4okKGI7) [Utviklerdok]
  - Last Seen sier at 20–60 blokker sidelengs sprint «vanligvis er nok», også mot spillere tusenvis av blokker unna. Ingen måling oppgis. — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/last-seen-player-locator-tracker) [Utviklerdok]

### Inferences
- Praktisk råd i en HUD: «gå på tvers av pilen». For et mål i bevegelse: «gå på tvers, og snu så tilbake». Dette er enkelt og nær det litteraturen støtter.
- Optimal ruteplanlegging er unødvendig. Den enkle regelen er dårligere enn de avanserte, men krever ingen beregning. Spilleren følger uansett ikke en optimal rute.
- Avstandsfeilen avhenger av *vinkelen* mellom siktelinjene. 60 blokker sidelengs ved 5 000 blokker gir bare omtrent 0,7°, altså omtrent én ny vinkel. Påstanden fra Last Seen virker derfor optimistisk på lang avstand.

### Gaps
- Fulltekst av Fogel og Gavish og av de klassiske artiklene om ruteoptimalisering er ikke lest.

## 3. Hvordan bør vinkler som bare sendes ved endring over 0,5° behandles?

### Takeaway
Behandle en ny vinkel som en nesten eksakt måling. Behandle stillhet som en egen måling: «vinkelen er fortsatt innenfor ±0,5° av den forrige, sett fra der jeg står nå». Metoden er veletablert, men kildene viser først og fremst bedre usikkerhetsanslag, ikke dokumentert lavere feil for retningsmålinger.

### Cited Findings
- **Sijs, Noack og Hanebeck (FUSION 2013)** [S+R]: Når ingen hendelse kommer, brukes det som «negativ informasjon»: verdien ligger i en avgrenset mengde. I simuleringen (1 000 kjøringer) var den faktiske feilen *omtrent lik* alternativet som behandler stillhet som en vanlig støyende måling. Gevinsten var at oppgitt feilgrense passet mye bedre med virkelig feil. — [PDF](https://isas.iar.kit.edu/pdf/Fusion13_Sijs.pdf)
- **Zheng, Shi og Chen (2022)** [Preprint] [Utdrag]: Definerer observerbarhet ut fra både mottatte målinger og den implisitte informasjonen i stillhet, og bygger en observatør som gir en *mengde* av mulige tilstander. Gjelder lineære systemer. — [arXiv 2203.16075](https://arxiv.org/abs/2203.16075)
- **Ruuskanen og Cervin (2022)** [Preprint] [S+R]: I et partikkelfilter blir sannsynligheten ved stillhet et integral over det tillatte intervallet. Utelates dette, sprer partiklene seg mellom hendelsene, og mange blir verdiløse når en ny måling kommer. Tas det med, holdes spredningen nede. Et hjelpepartikkelfilter (auxiliary PF) demper tapet ved nye hendelser. — [arXiv 2209.14081](https://arxiv.org/abs/2209.14081)
- **Karlsson og Gustafsson (EUSIPCO 2005)** [Fagfellevurdert] [S+R]: For kvantiserte målinger når et partikkelfilter med riktig intervallsannsynlighet den teoretiske nedre grensen (CRLB). En Kalman-tilnærming er dårligere. Eksempelet er et lineært system med fortegnskvantisering, ikke retningsmåling. — [PDF](https://www.eurasip.org/Proceedings/Eusipco/Eusipco2005/defevent/papers/cr1101.pdf)

### Inferences
- **Målemodell for locator bar:**
  1. Ny azimut: smal sannsynlighet rundt vinkelen. Feilen skyldes mest at serverens kopi av egen posisjon ligger litt etter.
  2. Stillhet: partikler eller hypoteser utenfor ±0,5° fra siste vinkel straffes hardt. Kilen flytter seg med egen posisjon, så stillhet mens du går på tvers utelukker korte avstander.
  3. Waypoint av typen azimut: startfordelingen for avstand begynner ved 332 blokker.
  4. Blokk- og chunk-waypoints og sporede entiteter: samme estimator, men med nær eksakt posisjon. Da nullstilles usikkerheten.
- Stillhet betyr ikke alltid det samme. Forsvinner waypointet, er spilleren skjult, frakoblet eller i en annen dimensjon. Da gjelder ikke ±0,5°-regelen.
- I min egen simulering ga stillhet ingen entydig gevinst (se del 5). Start derfor med de nye vinklene, og legg til stillhet senere.

### Gaps
- Ingen kilde behandler hendelsesstyrte *retningsmålinger* med én bevegelig observatør. Koblingen er min.

## 4. Hva er nyest på å forutsi skjulte spillere i spill (2024–2026)?

### Takeaway
Det beste konkrete resultatet jeg fant er et Bayes-filter med lært bevegelse, ikke et stort nevralt nett. Gevinsten over «sist sett» er reell, men moderat, og modellen er låst til ett kart. Det overføres ikke til en åpen Minecraft-verden uten bevegelsesdata.

### Cited Findings
- **cspredict (CS2, september–oktober 2026)** [Utviklerdok], hobbyprosjekt med 0 stjerner og egne målinger — [GitHub](https://github.com/akassh9/cspredict):

| Metode | Riktig område (av 23) | Riktig i topp 3 | Log-tap |
|---|---|---|---|
| cspredict | 48,2 % | 72,9 % | 1,66 |
| «Der jeg sist så dem» | 42,2 % | 58,4 % | 7,20 |
| «Der laget vanligvis er nå» | 21,3 % | 45,1 % | 2,61 |

  - Målt på 102 486 øyeblikk fra 16 kamper. Metoden er ett Bayes-filter per fiende hvert 0,25 s, med partikler som spiller av ekte bevegelser, pluss en rutenettmodell.
  - Utvikleren fant at lært bevegelse og bruk av «ingen ser noe der» betød mest. Generelle språkmodeller fikk samme data og ble slått av en formel med ni tall.
  - Grensene er tydelige: ett kart (Mirage), lyd er ikke brukt, og lag går igjen i trening og test.
- **PIP (KAIST, oktober 2026)** [Preprint] [Utdrag]: Anslår hvor en skjult medspiller er, i ruter på 2×2. Forfatterne oppgir at den slår blant annet dødregning, særlig rett etter at medspilleren forsvant. Tallene finnes bare i en figur og er ikke gjengitt her. — [arXiv 2610.08142](https://arxiv.org/abs/2610.08142)
- **ROTATE (2025)** [Preprint] [Utdrag]: En modell for skjult tilstand traff medspillerens posisjon med 36 %, mot 9 % for en tilfeldig modell. — [arXiv 2505.23686](https://arxiv.org/abs/2505.23686)
- **Petran og Edelkamp (artikkelhodet sier AAMAS 2027, ikke bekreftet)** [Preprint] [Utdrag]: En transformer anslår motstanderens mål som et varmekart. Gevinsten forsvinner mot en motstander med full informasjon som jakter på spilleren selv. Måltallene gjelder spillverdi, ikke posisjonsfeil. — [arXiv 2610.18229](https://arxiv.org/abs/2610.18229)
- **GrAMMI (2023)** [Preprint] [Utdrag]: Grafnettverk som forutsier en flyktende motstander. 31,68 % høyere log-likelihood enn sammenligningene i snitt, i to simulerte jaktspill. — [arXiv 2306.11168](https://arxiv.org/abs/2306.11168)

### Inferences
- Etter tapt kontakt bør kartet vise et *område*, ikke et punkt. cspredict viser at «sist sett» som punkt er overraskende treffsikkert, men svært overmodig (log-tap 7,20).
- Sannsynlig tilfluktssted er nyttig i Minecraft: en egen liste over steder der spilleren har stått lenge, er en billig erstatning for lært bevegelse. Dette er et forslag, ikke testet.

### Gaps
- Ingen kilde gir tall for Minecraft.
- Fulltekst av Hladky og Bulitkos arbeid lot seg fortsatt ikke åpne (403 på avhandlingen).

## 5. Hvilken metode passer best i en liten Java-klientmod for opptil 100 spillere?

### Takeaway
Bruk minste kvadraters tilpasning (batch) på vinklene fra omtrent de siste to minuttene, med to løsninger side om side: «hvis spilleren står stille» og «hvis spilleren går rett fram». Den andre kan først stoles på etter at du har snudd eller endret kurs. Svinger målet mye, var ingen av metodene jeg testet presise.

### Cited Findings
- Partikkelfilter med 1 000 partikler per spiller er brukt i Minecraft før, i Nocom. Det fikk nye målinger omtrent to ganger i sekundet fra en serverfeil, og det gjør ikke vi. — [nocom-explanation](https://github.com/nerdsinspace/nocom-explanation/blob/main/README.md) [Utviklerdok]
- Batch-glatting slo EKF-variantene i en publisert test, men med altfor lavt oppgitt usikkerhet. — [Helgesen og Brekke](https://folk.ntnu.no/edmundfo/fusion2022preprints/HelgesenBrekkeBearingFactor.pdf)

### Inferences

**Egen simulering (ikke en publisert kilde, ikke testet mot en server).** 200 kjøringer per rad, 120 sekunder. Observatøren går 5,6 blokker/s på tvers av startretningen. Ny vinkel sendes ved over 0,5° endring. Egen posisjon har omtrent 0,5 blokk feil. Tallene er feil i blokker etter 120 s, som median / 90-persentil. «Snur» betyr 60 s bort og 60 s tilbake.

| Målets bevegelse | Avstand | Observatør | To linjer | Batch, i ro | Batch, konstant fart | PF, 1 000 partikler med stillhet |
|---|---|---|---|---|---|---|
| Står stille | 1 000 | Rett fram | 1 / 1 | 0 / 1 | 3 305 / 3 619 | 272 / 1 253 |
| Står stille | 1 000 | Snur | 1 / 3 | 1 / 1 | 1 / 3 | 2 / 6 |
| Arbeider innenfor 30 blokker | 1 000 | Rett fram | 18 / 41 | 27 / 59 | 395 / 1 040 | 206 / 514 |
| Går rett fram | 1 000 | Rett fram | 698 / 5 460 | 698 / 5 453 | 2 386 / 5 077 | 341 / 5 827 |
| Går rett fram | 1 000 | Snur | 757 / 1 353 | 497 / 818 | **1 / 8** | 209 / 2 439 |
| Går rett fram | 3 000 | Snur | 1 525 / 3 315 | 1 077 / 1 659 | **4 / 21** | 475 / 1 377 |
| Svinger tilfeldig | 1 000 | Snur | 601 / 1 280 | 454 / 719 | 259 / 832 | 204 / 1 776 |
| Svinger tilfeldig | 3 000 | Snur | 1 324 / 3 404 | 1 076 / 1 709 | 801 / 2 238 | 533 / 1 392 |

Hva dette viser:
- **To linjer er godt nok mot et mål i ro.** Et avansert filter gir nesten ingen gevinst der.
- **Å anta at målet står stille er farlig når det går.** Typisk feil ble 500–1 500 blokker, uten at to-linjers-metoden kan varsle om det.
- **Å snu er viktigere enn valg av filter.** Mål som gikk rett fram på 1 000 blokker, falt fra 2 386 til 1 blokk i medianfeil med samme metode.
- **Mål som svinger, løses ikke.** Beste medianfeil etter 120 s og snuing var rundt 180–200 blokker på 1 000 blokkers avstand (RP-EKF og PF) og rundt 400 på 3 000 (RP-EKF). RP-EKF er en bank av 8 EKF-er med ulik startavstand, og står ikke i tabellen. Vis et stort område, ikke et punkt.
- **Feilmarginer kan lyve.** Partikkelfilterets 90 %-område inneholdt målet i bare 13–34 % av kjøringene når målet gikk eller svingte på 1 000 blokkers avstand (120 s). Både partikkelfilteret og RP-EKF er enkle versjoner som ikke er finjustert. RP-EKF bommet for eksempel med 174 blokker på et mål i ro etter snuing. Tallene er derfor ingen dom over metodene generelt.
- **Automatisk kvalitetskontroll var ikke nok alene.** Jeg testet å godta en løsning når restfeilen var under 1,5 blokk og avstandsusikkerheten under 15 %:
  - Etter snuing ble 97 % av målene som gikk rett fram, riktig merket (1 000 blokker, median 1 blokk).
  - Uten snuing ble 59 % av dem merket som sikre, med en medianfeil på 2 246 blokker.
  - Etter bare 30 sekunder ble 47 % feilaktig merket som «i ro».
- **Stillhet som måling ga ingen entydig gevinst** i min simulering. Den er riktig i teorien, men er et tillegg og ikke et krav.

**Målt regnetid** (Python med Numba på denne PC-en, én kjerne, ikke Java). Andelen gjelder 100 spillere og er regnet ut:

| Metode | Tid | 100 spillere |
|---|---|---|
| Bank av 8 EKF-er | cirka 30 µs per oppdatering | cirka 1 % av en kjerne ved 4 oppdateringer i sekundet |
| PF, 1 000 partikler | cirka 385 µs per oppdatering | cirka 15 % ved 4 i sekundet |
| PF, 5 000 partikler | cirka 2 060 µs per oppdatering | cirka 82 % ved 4 i sekundet |
| Batch med to løsninger, 118 vinkler | cirka 3 500 µs per beregning | cirka 7 % hvis hver spiller beregnes hvert 5. sekund |

**Anbefalt oppsett**
1. Bruk eksakt posisjon, blokk eller chunk når serveren sender det. Estimatoren trengs bare for azimut.
2. Lagre vinklene fra omtrent de siste to minuttene, med egen posisjon da vinkelen ble målt. Vinduet må dekke siste kursendring. Tynn ut gamle vinkler hvis det blir mange, men ikke kutt bort strekningen før du snudde.
3. Regn på nytt bare når en ny vinkel kommer, og ikke i renderingstråden.
4. Finn begge løsningene fra flere startavstander (for eksempel 500, 1 500, 4 500 og 12 000 blokker).
5. Vis «hvis i ro» som et foreløpig anslag. Vis «i bevegelse» som sikkert først når spilleren selv har endret kurs tydelig og restfeilen er lav.
6. Er løsningene uenige, vis retningen og et langstrakt område, med teksten «gå på tvers, og snu».
7. Etter tapt kontakt: vis siste posisjon, tid siden sist, og et område som vokser med mulig fart.

**Overkill nå:** nevrale nett og Gaussiske prosesser (ingen treningsdata, og konstant fart holder når målet går rett), faktorgraf-bibliotek (problemet har bare 2–4 ukjente per spiller), partikkelfilter med tusenvis av partikler, og optimal ruteplanlegging. Et partikkelfilter kan være et neste steg hvis målinger i spill viser at svingende mål er viktigst.

### Gaps
- Ingen publisert kilde har målt dette oppsettet.
- Simuleringen er 2D og dekker ikke elytra, hest, portaler, teleportering, sniking eller ujevn forsinkelse. Mine bevegelsesmodeller er antakelser.
- Kravet om kursendring i punkt 5 er utledet av resultatene. Det er ikke testet som en egen, ferdig regel.
- Et kort vindu på 40 sekunder ble prøvd i tolv kjøringer per rad. Det var klart dårligere for mål i bevegelse etter snuing (median 141 blokker mot 2 med hele historikken, på 1 000 blokker). Alle batch-tall i tabellen bruker hele historikken.
- Uttynning av gamle vinkler er ikke testet.
- En variant med avstandsrutenett ble prøvd i tolv kjøringer per rad. Den var ikke bedre og er derfor utelatt.
- Skriptet og rådataene er ikke tatt vare på.

## 6. Hva sier communityet i 2025–2026 om locator bar, ESP, radar og anti-ESP?

### Takeaway
Triangulering fra locator bar er allerede vanlig. Jeg fant fem klientmods eller tillegg. De tre jeg leste koden til, bruker bare to siktelinjer og antar at målet står stille. Serversiden svarer med å skjule spillere, avrunde retninger eller slå av baren.

### Cited Findings

**Eksisterende trianguleringsverktøy**

| Verktøy | Versjon | Metode | Feilanslag |
|---|---|---|---|
| [Trouser-Streak, WaypointCoordExploit](https://github.com/etianl/Trouser-Streak/blob/main/src/main/java/pwn/noobs/trouserstreak/modules/WaypointCoordExploit.java) (Meteor-tillegg, 739 stjerner) [Kildekode] | Sist oppdatert 4. november 2026 | To linjer. Standard: minst 20 blokker flytting og over 1° endring | Nei |
| [LocatorTriangulation](https://github.com/EgorKhabarov/LocatorTriangulation) [Kildekode] | 26.4, 8. desember 2026. 3,9 K nedlastinger på [Modrinth](https://modrinth.com/project/D4okKGI7) | To linjer, valgt manuelt | Fargekode ut fra vinkelen |
| [PlayerLocatorLocator](https://github.com/AnotherPillow/PlayerLocatorLocator) [Kildekode] | 1.21.8, september 2025 | To linjer | Nei |
| [Last Seen](https://www.curseforge.com/minecraft/mc-mods/last-seen-player-locator-tracker) [Utviklerdok] | 26.3, 6. november 2026. 163 nedlastinger | Mange linjer med vekt som halveres hvert 45. sekund. Retter for forsinkelse | Feilradius, «moving?» og «bearings disagree» |
| [Vitek's Player Finder](https://www.curseforge.com/minecraft/mc-mods/viteks-player-finder-triangulate-waypoints) [Søk] | 1.21.11 | To linjer | Ikke oppgitt |

- Last Seen er det mest avanserte jeg fant. Den antar likevel at målet «stort sett står stille», og kildekoden er ikke lest. — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/last-seen-player-locator-tracker)
- En gist fra august 2025 beskriver metoden og sier at den virker best mot AFK-spillere. Den oppgir «97 %» uten å forklare tallet. — [gist](https://gist.github.com/zribe/3fd72c0830a17c31ec07ba3ea50878db) [Anekdotisk]
  - **Motstrid:** Gisten sier at waypoint-ID-en bare er de første 32 bitene av UUID-en. Jar-lesingen i `protokoll_og_datakilder.md` viser full UUID i pakken. Stol på jar-lesingen.

**Meninger og ønsker**
- Meteor-brukere har bedt om triangulering to ganger, i august 2025 og april 2026. Begge sakene er åpne. Én kommentar sier at anslaget blir «a very rough estimate». — [#5652](https://github.com/MeteorDevelopment/meteor-client/issues/5652), [#6306](https://github.com/MeteorDevelopment/meteor-client/issues/6306) [Anekdotisk]
  - **Motstrid:** En kommentar i #5652 sier at pakken «vanligvis» gir eksakt avstand. Det stemmer ikke for azimut-typen ifølge jar-lesingen.
- Mojangs tilbakemeldingsside har innlegg som kaller baren dårlig for personvernet, ber om et valg per spiller, eller foreslår standard rekkevidde på rundt 300 blokker. — [personvern](https://feedback.minecraft.net/hc/en-us/community/posts/34964601166477-The-Player-Locator-Bar-is-a-bad-idea-for-player-privacy), [rekkevidde](https://feedback.minecraft.net/hc/en-us/community/posts/38364322452365-Limit-the-Default-Range-of-the-Locator-Bar) [Anekdotisk] [Søk]
- Reddit-brukere sitert av Sportskeeda var delt: noen likte baren, andre ville beholde XP-baren eller ha spillerhoder i stedet for prikker. — [Sportskeeda](https://sportskeeda.com/minecraft/seems-like-cool-feature-minecraft-fans-excited-new-locator-bar-feature) [Anekdotisk] [Søk, annenhånds]
- Et åpent Paper-forslag (desember 2025) vil gi en maksimal rekkevidde, fordi servere uten landbeskyttelse «don't want to leak the locations of bases». En innvending er at dette hører hjemme i plugins. — [Paper #13376](https://github.com/PaperMC/Paper/pull/13376) [Anekdotisk]
- Craftdex skriver at hardcore PvP-servere ofte slår baren av, mens vanlige SMP-spillere liker den. Ingen kilder oppgis. — [Craftdex, 14. juli 2026](https://craftdex.net/articles/the-locator-bar-and-multiplayer-tracking) [Anekdotisk]

**Mottiltak som påvirker estimatet**
- **Avrundede retninger:** Player Locator Plus deler retningen i 300 trinn som standard, og sier at færre trinn hindrer triangulering. — [GitHub](https://github.com/timas130/PlayerLocatorPlus) [Utviklerdok]. CrowBar har samme type innstilling, av som standard. — [GitHub](https://github.com/castledking/CrowBar) [Utviklerdok]
- **Skjuling:** PlayerCulling slår av spiller-waypoints som standard, fordi de ellers avslører posisjonen. — [GitHub](https://github.com/MinceraftMC/PlayerCulling) [Søk for denne påstanden]
- **Falske ID-er:** WaypointObfuscator gir hver mottaker egne ID-er. Utvikleren sier selv at det ikke stopper triangulering. — [SpigotMC](https://www.spigotmc.org/resources/waypointobfuscator.128111/) [Søk]
- **Nye anti-ESP-plugins:** SentinelAE (november 2026) sender ingen pakker om skjulte spillere, og begynner å skjule 0,3–0,4 s etter at målet går bak en vegg. Skjulte spillere blir stående i tab-listen. — [GitHub](https://github.com/dilmuratovv/SentinelAE) [Utviklerdok]. StopESP (juli 2026) fjerner også lyder og partikler fra skjulte steder. — [GitHub](https://github.com/TejasLamba2006/StopESP) [Utviklerdok]
- RaycastedAntiESP har 65 stjerner. Et forslag om 26.4-støtte ble lukket uten å bli slått sammen i desember 2026. Om 26.4 støttes på annen måte, er ikke kontrollert. — [#108](https://github.com/Cubicake/RaycastedAntiESP/issues/108)

**Feil og endringer**
- Et forslag om 26.4-støtte i Meteor (10. desember 2026) er lukket uten å være slått sammen. Om Meteor støtter 26.4 på annen måte, er ikke kontrollert. — [PR #6874](https://github.com/MeteorDevelopment/meteor-client/pull/6874)
- En bruker meldte at ESP i shader-modus krasjet på 26.2 (juli 2026). Vedkommende brukte et hjemmelaget bygg som ikke var støttet, så dette viser ikke at ESP var ødelagt i en offisiell utgave. — [#6525](https://github.com/MeteorDevelopment/meteor-client/issues/6525) [Anekdotisk]
- Paper viste skjulte entiteter i locator bar i 1.21.6. Saken er lukket. — [Paper #12714](https://github.com/PaperMC/Paper/issues/12714)
- Mojang-feilen MC-298658 gjorde at baren frøs på gammel posisjon etter respawn. Den er oppgitt som rettet i 1.21.6 RC1. — [Mojira](https://bugs.mojang.com/browse/MC/issues/MC-298658) [Søk]

**Eldre forum**
- Minecraft Forum hadde bare gamle tråder, stort sett fra 2014–2015. Der er meningene delt om minimap-radar er juks. — [tråd](https://www.minecraftforum.net/forums/minecraft-java-edition/survival-mode/2309759-do-you-think-minimaps-are-cheating) [Anekdotisk] [Søk]
- Hacker News hadde ingen tråd fra 2025–2026 om locator bar eller spiller-ESP i Minecraft. En tråd fra 2023 omtaler Nocom. — [HN 38409236](https://news.ycombinator.com/item?id=38409236) [Anekdotisk]

### Inferences
- Mot mål i ro er de eksisterende verktøyene allerede gode nok. Det som mangler i den åpne koden jeg leste, er å håndtere mål i bevegelse og si fra når anslaget er usikkert (se del 5).
- På servere som avrunder retninger, må intervallet i målemodellen utvides. 300 trinn tilsvarer 1,2° per trinn hvis de er jevnt fordelt over sirkelen.
- Antall stjerner og nedlastinger er lavt for de fleste verktøyene. Community-erfaringen er derfor tynn.

### Gaps
- Se del 7 for hva som ikke kunne undersøkes.
- Ingen av verktøyene er testet av meg, og ingen oppgir en målt feil.

## 7. Hvilke steder var utilgjengelige eller ga ingen treff?

### Takeaway
Reddit er fortsatt ikke undersøkt direkte; jeg fant bare annenhånds sitater. Flere andre sider var bare synlige gjennom søkeresultater. Ingen blokkering er forsøkt omgått.

### Cited Findings

| Sted | Resultat |
|---|---|
| Reddit | Søkeverktøyet nektet domenet: «not accessible to our user agent». Vanlige søk uten domenefilter ga heller ingen Reddit-tråder |
| Mojangs tilbakemeldingsside | 403 ved åpning. Bare søkeutdrag |
| SpigotMC, tråder | 403 ved åpning. Bare søkeutdrag |
| Sportskeeda (siterer Reddit-brukere) | 405 ved åpning |
| PMC | Nettleserkontroll på to av tre artikler |
| ResearchGate, IRISA, Library and Archives Canada | 403 |
| EURASIP/SpringerOpen | 503 |
| PaperMC-forumet, Fabric-diskusjoner, Arqade | Ingen relevante treff |
| Hacker News 2025–2026 | Ingen relevante treff om locator bar eller spiller-ESP |
| Mojira | Bare søkeutdrag. Ingen sak om azimut eller posisjonslekkasje funnet |

Tabellen beskriver egne forsøk 2026-12-26 og har derfor ingen lenker.

### Inferences
- Funnene i del 6 er vektet mot utviklere på GitHub. De sier lite om hva vanlige spillere mener.

### Gaps
- Ett søk etter diskusjoner på AI-forum (Hugging Face, LessWrong og lignende) ga ingen relevante tråder.
- MC-298745 (baren erstattes midlertidig av XP-baren) er oppgitt som åpen i ett søkeutdrag og rettet i 26.1 Snapshot 6 i et annet. Status er ikke avklart. — [mojira.dev](https://mojira.dev/MC-298745)
