# Forskning og community: ESP/wallhack og spillersporing (Minecraft Java Edition)

Merking av kilder: **[Fagfellevurdert]**, **[Preprint]**, **[Bransjeblogg]**, **[Sikkerhetsrapport]**, **[Utviklerdok]** (README eller prosjektside, altså utviklerens egne påstander), **[Anekdotisk]** (forumkommentarer), **[Kun søketreff]** (tallet er sett i søkeresultat, primærsiden er ikke lest). Research utført 2026-12-26.

## 1. Hva sier litteraturen om informasjonseksponering, server-side skjuling og deteksjon?

### Takeaway
ESP virker fordi klienten får data den ikke skal vise. Den eneste løsningen litteraturen beskriver som fjerner problemet ved roten, er å ikke gi klienten dataene. Nyere forskning (2024-2026) handler mest om å oppdage juksere ut fra atferd, ikke om bedre ESP. Jeg fant ingen artikkel som beskriver en metode som er bedre enn å lese dataene klienten allerede har.

### Cited Findings

**Informasjonseksponering**
- **OpenConflict** (Bursztein, Hamburg, Lagarenne, Boneh; IEEE Symposium on Security and Privacy 2011) **[Fagfellevurdert]**: Verktøyet Kartograph fjernet «fog of war» i alle de testede RTS-spillene ved å lese spillminnet. Forfatterne skriver at angrepet er passivt og ikke kan oppdages av en ekstern observatør. Årsaken er at hele spilltilstanden ligger på hver spillers maskin. Forsvaret deres gir hver klient bare data den har lov til å se. Det krevde 22 ms på én CPU-kjerne per synkronisering på toppen av et typisk spill, målt på 1000 StarCraft II-replayer. — [IEEE S&P-PDF](https://www.ieee-security.org/TC/SP2011/PAPERS/2011/paper032.pdf)
  - *Betydning for ESP:* Grensen settes av hva som sendes, ikke av hvor avansert visningen er.
- **BlackMirror** (Park, Ahmad, Lee; ACM CCS 2020) **[Fagfellevurdert]**: Legger sensitive spilldata i Intel SGX og gir GPU-en bare det som er synlig. Prototypen i Quake II ga 0,57 ms ekstra per bilde i snitt, mot 25 ms for en ren programvareløsning. — [Artikkel-PDF](https://lifeasageek.github.io/papers/seonghyun-blackmirror.pdf)
  - Senere arbeid påpeker at SGX ble faset ut i 2021, noe som begrenser praktisk bruk. — [HAWK, arXiv 2409.14830](https://arxiv.org/pdf/2409.14830)
- **VIC** (Karkallis, Blasco; februar 2025) **[Preprint]**: Viser at en radar, en wallhack og en triggerbot kan kjøre utenfor det virtuelle miljøet spillet kjører i, testet mot tre spill med til sammen fem anti-cheat-systemer. Forfatterne rapporterer at de ikke ble oppdaget da. — [arXiv 2502.12322](https://arxiv.org/abs/2502.12322)
  - *Betydning for ESP:* Dette er en annen måte å lese de samme dataene på. Den gir ikke mer informasjon enn klienten allerede har.
- **Systematisk oversikt** (Alangari, Alharbi; desember 2025) **[Preprint]**: Beskriver server-autoritativt design der serveren bare sender data som er strengt nødvendige for visningen. Den sier også at server-side-metoder ikke direkte kan se overlegg eller wallhacks som bare påvirker rendering, og at de er begrenset til statistiske avvik. — [arXiv 2512.21377](https://arxiv.org/pdf/2512.21377)

**Interest management og server-side synlighet**
- **Dyconits** (Donkervliet, Cuijpers, Iosup; ICDCS 2021) **[Fagfellevurdert]**, spesifikt for Minecraft-lignende spill: Reduserer nettverksbruken med opptil 85 % ved å tillate begrenset inkonsistens. Systemet støtter «area of interest»-policyer der oppdateringer prioriteres etter nærhet. — [Artikkel-PDF](https://atlarge-research.com/pdfs/icdcs21-dyconit-paper.pdf)
  - *Betydning for ESP:* Formålet er ytelse, ikke juksebeskyttelse. Kriteriet er avstand/interesse, ikke siktlinje.
- **Riot Games, VALORANT «Fog of War»** **[Bransjeblogg]**: Serveren holder tilbake fiendeposisjoner til klienten trenger dem. — [Riot](https://www.riotgames.com/en/news/demolishing-wallhacks-valorants-fog-war)
  - Prototypen sjekket siktlinje med opptil ti stråler per aktør og halverte tickraten fra 128 til 64. Løsningen ble forhåndsberegnet synlighet mellom kartceller (PVS), som bruker under 2 % av servertiden, ned fra 50 %. — [Riot](https://www.riotgames.com/en/news/demolishing-wallhacks-valorants-fog-war)
  - Data sendes litt før fienden blir synlig, basert på fart og forventet ping, for å unngå «pop-in». Riot sier systemet «drastically reduces» eksponeringen, ikke at den fjernes. — [Riot](https://www.riotgames.com/en/news/demolishing-wallhacks-valorants-fog-war)
- **CS2FOW** (community-plugin for CS2, 2026) **[Utviklerdok]**: Sender ikke fiender som er helt skjult. README-en oppgir at lyd (fottrinn, skudd), granater og droppede våpen fortsatt sendes, at en spiller forblir synlig i omtrent ett sekund etter å ha vært sett, og at tvilstilfeller vises. Prosjektet beskrives nå som ikke vedlikeholdt. — [GitHub](https://github.com/karola3vax/CS2FOW)

**Deteksjon fra spilleratferd**

| Arbeid | Status | Metode | Resultat |
|---|---|---|---|
| [HAWK](https://arxiv.org/pdf/2409.14830) (Zhang m.fl., CS:GO) | Akseptert i IEEE TIFS, november 2025, ifølge preprinten | Server-side, tre delsystemer: synsfelt, statistikk og konsistens i spillforståelse | 56 041 spillere, hvorav 2 971 wallhack-brukere. «At most» 84 % recall og 80 % accuracy |
| [XGuardian](https://arxiv.org/html/2601.18068) (Zhang, Sun, Qian, CS2, januar 2026) | Preprint. Et artefaktvedlegg nevner USENIX Security '26, men venue er ikke bekreftet | Bare pitch og yaw, altså siktebanen | Recall 0,889, FPR 0,062, F1 0,907 **samlet for sikte- og wallhack-juks**, ikke for wallhack alene |
| [AntiCheatPT](https://arxiv.org/abs/2508.06348) (Loo, Lužkov, Burelli, CS2, august 2025) | Preprint | Transformer på spilldata, 795 kamper | 89,17 % accuracy, AUC 93,36 % for juks generelt |
| [VADNet](https://doi.org/10.18280/ts.410137) (Nie, Ma, 2024) | Traitement du Signal 41(1) | Bildeanalyse av spillvideo | F1 0,63, mAP50 0,729 |

- I HAWKs wallhack-testsett gir en av de rapporterte terskelinnstillingene 803 sanne positive, 222 falske negative, 1 743 falske positive og 7 506 sanne negative. Det tilsvarer 78 % recall og omtrent 19 % falske positive (FPR er egen utregning fra tallene). — [HAWK](https://arxiv.org/pdf/2409.14830)
- HAWK rapporterer at hver økning på cirka 5 % i recall øker FPR med 10 % i snitt, og behovet for manuell kontroll med 20,00 % for aimbot og 20,84 % for wallhack. — [HAWK](https://arxiv.org/pdf/2409.14830)
- XGuardian forklarer at en wallhack-bruker avslører seg ved unormalt sikte før en kamp, fordi vedkommende vet hvor motstanderen er. Wallhack alene er vist som ett casestudium, uten egne tall. Forfatterne oppgir også at metoden ikke gjelder juks som ikke påvirker siktebanen. — [XGuardian](https://arxiv.org/html/2601.18068)

### Inferences
- Ren visning av entitetsdata er vanskelig å se fra serveren. Det som oppdages, er hvordan spilleren handler på informasjonen.
- Tallene over gjelder taktiske skytespill med store datasett. De kan ikke overføres direkte til Minecraft.
- Forskningsfronten går mot at serveren sender mindre. Det svekker ESP, uansett hvor god klienten er.

### Gaps
- Jeg fant **ingen fagfellevurdert artikkel om ESP, wallhack eller spillersporing i Minecraft spesifikt**.
- Det finnes hobby- og kommersielle prosjekter med ML mot X-ray i Minecraft, for eksempel [DeepGuard-XRay](https://github.com/JasemiJasaz/DeepGurad-Xray) og [OverWatch-ML](https://github.com/denfry/OverWatch-ML) **[Kun søketreff]**. Jeg fant ingen uavhengig måling av dem.
- To nyere preprinter dukket opp i søk, men er ikke lest og handler etter tittelen om aimbot: [2607.04336](https://arxiv.org/abs/2607.04336) og [2606.07650](https://arxiv.org/pdf/2606.07650).

## 2. Kan datasyn, lyd eller AI spore spillere bedre?

### Takeaway
Nei, ikke sammenlignet med å lese entitetsdata. Datasyn finner bare det som er tegnet på skjermen. Modeller som gjetter skjulte motstandere gir grove sannsynligheter. Lyd er det eneste av disse signalene som faktisk kan bære informasjon gjennom vegger, men bare når noen lager lyd.

### Cited Findings

**Datasyn på skjermbilde**
- Det finnes små YOLO-datasett for Minecraft: ett med 281 spillerbilder og ett med 178 bilder som oppgir mAP@50 på 92,2 %. **[Kun søketreff]** — [Roboflow, 281 bilder](https://universe.roboflow.com/dasnakeallliu/minecraft-players-exhyc), [Roboflow, 178 bilder](https://universe.roboflow.com/bowser-04-qtf6a/minecraft-player-detector)
- [Ender](https://github.com/haiszxm/Ender) er et hobbyprosjekt som bruker skjermopptak og YOLO til å finne mobs. **[Kun søketreff]**

**Gjette skjulte motstandere fra video**
- **X-Ego-CS** (Wang, Hans, Ustun; oktober 2025) **[Preprint]**: 124 timer video fra 45 profesjonelle CS2-kamper. Modellene skal angi hvilke av 23 kartområder motstanderne er i, ut fra spillervideo. Spillerposisjonene på minikartet var skjult. Beste resultat for motstandere var 14,6 % eksakt treff på hele settet og cirka 50,5 % micro-F1. — [arXiv 2510.19150](https://arxiv.org/abs/2510.19150)
  - *Betydning:* Dette er statistisk gjetning på områdenivå, ikke posisjoner gjennom vegger.

**Lyd**
- **Enemy Spotted** (2022) **[Preprint]**: Klassifiserer skudd i PUBG etter våpen, avstand og retning. Beste modell fikk cirka 95 % på våpen, 92 % på avstand (sju klasser) og 93 % på retning (seks klasser) i et avgrenset datasett. Forfatterne sier selv at avstandsanslaget må bli bedre i praktisk bruk. — [arXiv 2210.05917](https://arxiv.org/pdf/2210.05917)

**Verdensmodeller (2026)**
- **OverSeer** (oktober 2026) **[Preprint]**: Verdensmodell for flere agenter, testet i Minecraft og Doom. Den genererer video som er konsistent mellom agentene. — [arXiv 2610.28554](https://arxiv.org/abs/2610.28554)
- **SWAM** (november 2026) **[Preprint]**: Holder en egen tilstandsmodell for figurer utenfor synsfeltet, fordi visuell historikk alene ikke er nok til å vite hvor de er. Testet i et eget skytespill laget i Godot, ikke i Minecraft. — [arXiv 2611.30042](https://arxiv.org/abs/2611.30042)
  - *Betydning:* Begge handler om å simulere eller generere spill, ikke om å finne virkelige spillere på en server.

**Ærlig sammenligning (egen vurdering ut fra kildene over)**

| Metode | Gjennom vegger? | Presisjon | Hovedbegrensning |
|---|---|---|---|
| Entitetsdata klienten har | Ja, hvis serveren sender dem | Posisjonen serveren sendte | Bare det serveren sender |
| Datasyn på skjermbilde | Nei, pikslene mangler informasjonen | Ramme rundt synlig spiller | Bare synlige spillere, treningsdata og ekstra forsinkelse |
| Lyd | Delvis, når det lages lyd | Retnings- og avstandsklasser | Stille spillere, og servere kan fjerne lyder |
| Lært gjetning av skjulte spillere | Nei, bare sannsynlighet | Kartområde | Krever mye data fra samme kart |

### Inferences
- «AI-ESP» basert på skjermbilde er i praksis et dårligere alternativ til data som allerede finnes i klienten. Det ser heller ikke gjennom vegger.
- I Minecraft får klienten lydhendelser som data. Da er det unødvendig å tolke lydbølger med en modell. Dette er en slutning, ikke noe jeg har kilde på.

### Gaps
- Jeg fant ingen artikkel som måler datasyn- eller lydbasert spillersporing i Minecraft.
- Jeg fant ingen relevante tråder på AI-forum om temaet.

## 3. Kan man anslå posisjonen etter at en spiller forsvinner?

### Takeaway
Ja, og dette er den ene reelle forbedringen forskningen peker på. Partikkelfiltre og lærte modeller kan vise et *sannsynlig område* etter siste observasjon. De kan ikke gi en sikker posisjon, og anslaget blir raskt dårligere uten nye observasjoner.

### Cited Findings
- **Hladky og Bulitko** (IEEE CIG 2008) **[Fagfellevurdert, kun sammendrag i søketreff]**: Testet skjulte semi-Markov-modeller og partikkelfiltre for å anslå motstanderposisjoner i Counter-Strike: Source. Modellene var omtrent like gode som eller bedre enn en gjennomsnittlig menneskelig ekspert, og brukte bare informasjon en spiller ville hatt. — [ResearchGate](https://www.researchgate.net/publication/224491321_An_Evaluation_of_Models_for_Predicting_Opponent_Positions_in_First-Person_Shooter_Video_Games)
- **Partikkelmodell for StarCraft** **[Kun søketreff]**: En lært partikkelmodell for fiendtlige enheter forbedret boten EISBot med cirka 10 %. — [ResearchGate](https://www.researchgate.net/publication/220978539_A_Particle_Model_for_State_Estimation_in_Real-Time_Strategy_Games)
- **StarCraft Defogger** (Synnaeve m.fl., Facebook; NeurIPS 2018) **[Fagfellevurdert]**: Nevrale nett anslår skjult tilstand fra tidligere, delvise observasjoner. Seiersraten til en regelbasert bot økte fra 61 % til 66 %. — [arXiv 1812.00054](https://arxiv.org/abs/1812.00054)
- **MLMove** (Durst m.fl.; Symposium on Computer Animation 2024) **[Fagfellevurdert]**: Modell for menneskelig bevegelse, trent på 123 timer profesjonell CS:GO. Den bruker 0,5 ms per steg på én CPU-kjerne. — [Artikkel-PDF](https://d1qx31qr3h6wln.cloudfront.net/publications/v43i8_cgf15173.pdf)
  - *Betydning:* Lærte bevegelsesmodeller kan være raske nok for sanntid, men denne er knyttet til ett spill og trent på bevegelsesdata derfra.
- **Nocom på 2b2t** **[Utviklerdok fra dem som utførte angrepet]**: Det tydeligste Minecraft-eksemplet. Gruppen brukte et Monte Carlo-partikkelfilter med 1000 mulige posisjoner og hastigheter per spiller. Det nådde nøyaktighet på under én chunk etter noen få runder. — [nocom-explanation](https://github.com/nerdsinspace/nocom-explanation/blob/main/README.md)
  - Filteret virket fordi en feil i serveren stadig ga nye målinger, typisk litt over to sjekker per sekund. Uten treff i fem sekunder ble sporet avsluttet og et nytt søk startet. Feilen ble rettet 15. juli 2021. — [nocom-explanation](https://github.com/nerdsinspace/nocom-explanation/blob/main/README.md)
- **Randar** **[Utviklerdok]**: En annen historisk koordinatlekkasje, som gjaldt Beta 1.8 til 1.12.2. Den er ikke relevant for 26.x, men gamle opptak fra slike servere kan fortsatt avsløre posisjoner. — [randar-explanation](https://github.com/spawnmason/randar-explanation)

### Inferences
- En legitim tracker kan lagre siste posisjon, fart og tidspunkt, og vise et område som vokser med tiden. Den bør merke dette tydelig som et anslag.
- Terreng, portaler, elytra og teleportering gjør enkel framskriving upålitelig. Et partikkelfilter kan håndtere flere hypoteser, men må ha nye observasjoner for å bli mer presist.
- Locator bar-retningen kan være en slik lovlig observasjon når serveren sender den (se del 4). Jeg fant ingen som har målt denne kombinasjonen.
- Nocom viser forskjellen: partikkelfilteret var ikke kilden til informasjonen. Serverfeilen var det.

### Gaps
- Jeg fant ingen publisert måling av hvor raskt feilen vokser i Minecraft etter at en spiller forsvinner.
- Fulltekst av Hladky og Bulitko var ikke tilgjengelig, så nøyaktige feiltall mangler.

## 4. Hva sier communityet i 2025-2026?

### Takeaway
Det som virker, er fortsatt å vise entitetene klienten har. Det nye er mottiltakene: plugins for Paper som ikke sender skjulte spillere, og servere som sjekker klienten. Locator bar gir retning til spillere over svært lang avstand når den er på. Falske juksklienter er en dokumentert og stor malwarekilde i 2026.

### Cited Findings

**Locator bar (vanilla siden 1.21.6)**
- Spillere sender og mottar waypoints som standard, med en rekkevidde på 60 000 000 blokker. Serveren styrer systemet med attributtene `waypoint_transmit_range` og `waypoint_receive_range` og en gamerule. Ved deaktivering fjernes alle waypoints. — [Minecraft.net, 1.21.6](https://www.minecraft.net/en-us/article/minecraft-java-edition-1-21-6)
- Spillere kan skjule seg ved å snike, bruke mob-hode eller utskåret gresskar, eller drikke Invisibility. — [Minecraft.net, 1.21.6](https://www.minecraft.net/en-us/article/minecraft-java-edition-1-21-6)
- Koden har konstanten `AZIMUTH_THRESHOLD = 332`. — [Yarn 1.21.6, konstanter](https://maven.fabricmc.net/docs/yarn-1.21.6+build.1/constant-values.html)
- Pakken har egne metoder for å sende bare en retning (azimut). — [Yarn 1.21.6, WaypointS2CPacket](https://maven.fabricmc.net/docs/yarn-1.21.6+build.1/net/minecraft/network/packet/s2c/play/WaypointS2CPacket.html) **[Kun søketreff]**
- Plugins som [LocatorToggle](https://hangar.papermc.io/Axyss/LocatorToggle) og [LocationBarRemover](https://hangar.papermc.io/Larrox/LocationBarRemover) lar servere skjule spillere eller fjerne baren. **[Kun søketreff]**

**Plugins som skjuler entiteter**
- **RaycastedAntiESP** **[Utviklerdok]**: Blokkerer pakker om entiteter, inkludert spillere, til de er bekreftet synlige. Utvikleren kaller den «unbypassable by design». Det er en egen påstand, ikke en uavhengig test. Entiteter kan «poppe» inn, og innstillinger som demper dette svekker beskyttelsen. — [GitHub](https://github.com/Cubicake/RaycastedAntiESP)
  - Versjonsstøtte oppgis ulikt: README sier 1.21.4+, mens listesider i søketreff oppgir opp til 26.2 eller 26.3. — [Modrinth](https://modrinth.com/project/bCjNZu0C)
- **Raytrace** (mishakorzik) **[Utviklerdok]**: Skjulte entiteter annonseres aldri til klienten. Den fjerner også partikler og fjerne lyder med skjult opphav, men eksplosjoner og andre viktige lyder sendes. README oppgir 1.18+ og 26.x, mens et søketreff oppga 1.21.4+. — [GitHub](https://github.com/mishakorzik/Raytrace)
- **AntiEntityXray** er laget for Paper 26.2 og bruker siktlinje med Papers egne skjulefunksjoner. **[Kun søketreff]** — [GitHub](https://github.com/winter0203/AntiEntityXray)

**Hva endret seg med 26.x**
- Meteor Client sin oppdatering til 26.3 ble slått sammen 17. oktober 2026. En tidlig commit beskrev renderingen som ødelagt, og senere commits rettet blant annet feil i Vulkan- og OpenGL-delen. ESP nevnes ikke. — [Meteor PR #6728](https://github.com/MeteorDevelopment/meteor-client/pull/6728)
- Et Meteor-tillegg måtte rette feil på 26.1.2 fordi interne klasser hadde fått nye navn, blant annet `EntityRenderer`. **[Kun søketreff]** — [Wurstmeteor-utgivelser](https://github.com/njlent/Wurstmeteor-Meteor-client-addon/releases)
- Et Meteor-bygg for 26.1.x laster ikke på 26.2. **[Kun søketreff]** — [Meteor issue #6546](https://github.com/MeteorDevelopment/meteor-client/issues/6546)

**Regler**
- DonutSMP forbyr ESP, radar og freecam, og kontrollerer klienten ved tilkobling og under spill. Siden er oppdatert 7. september 2026. — [DonutSMP Wiki](https://donutsmp.wiki/client-integrity-checks)
- Modrinth forbyr prosjekter som markedsføres som juks, og X-ray («seeing through opaque blocks») uten at serveren har godkjent det. ESP og radar nevnes ikke ved navn. — [Modrinth-regler](https://modrinth.com/legal/rules)

**Hacker News**
- En tråd om CS2FOW (juli 2026, 104 poeng) er uenig om nytten av server-side skjuling. Noen peker på forsinkelse og hakking rundt hjørner, andre mener tidlig utsending løser det. Flere nevner at lyd fortsatt lekker posisjon. **[Anekdotisk]** — [HN 48805965](https://news.ycombinator.com/item?id=48805965)
- Nocom ble også diskutert der, med tittelen «Monte-Carlo localization». **[Anekdotisk]** — [HN 29615428](https://news.ycombinator.com/item?id=29615428)

**Malware i falske klienter og mods**
- **WeedHack (2026)**: Over 116 000 infiserte systemer siden januar 2026, ifølge omtale av McAfees rapport. Falske utgaver av blant annet Meteor, Wurst, LiquidBounce, Impact og Future brukes som lokkemiddel. Spredning skjer blant annet via YouTube, falske nettsteder som rangerer høyt i søk, Discord, MediaFire og GitHub. **[Kun søketreff: McAfee svarte ikke og BleepingComputer ga 403]** — [McAfee](https://www.mcafee.com/blogs/other-blogs/mcafee-labs/weedhack-minecraft-malware-as-a-service-campaign-research/), [BleepingComputer](https://www.bleepingcomputer.com/news/security/over-116-000-minecraft-systems-infected-in-weedhack-malware-campaign/), [The Hacker News](https://thehackernews.com/2026/08/weedhack-malware-spreads-via-fake.html)
- **SilentNet (2026)** **[Sikkerhetsrapport]**: Falsk Fabric-mod som leser Minecraft-økten fra minnet og henter en Python-basert stealer. SonicWall oppgir over 1 200 *prøver*, ikke infeksjoner. Rapporten nevner ikke juksklienter. — [SonicWall, 20. november 2026](https://www.sonicwall.com/blog/fake-minecraft-mod-uses-the-polygon-blockchain-to-deliver-a-python-infostealer)
  - Donutscan skriver at den ofte deles som en «cracked» betalt klient på Discord. **[Kun søketreff]** — [Donutscan](https://donutscan.org/malware/silent-net/)
- **Stargazers (2025)** **[Sikkerhetsrapport]**: Etterlignet blant annet Oringo og Taunahi på GitHub. Stjal Minecraft- og Discord-tokens, nettleserpassord og kryptolommebøker. Tallet 1 500 er treff på angripernes Pastebin-sider, ikke bekreftede infeksjoner. — [Check Point Research, 18. juni 2025](https://research.checkpoint.com/2025/minecraft-mod-malware-stargazers/)

### Inferences
- **Svar på hovedspørsmålet:** Jeg fant ingenting nyere eller bedre enn å tegne entitetsdataene klienten har. Mulige tillegg er locator bar-retning utenfor entitetsrekkevidde og et tydelig merket anslag etter siste observasjon.
- Terskelen på 332 og azimut-metodene tyder på at klienten bare får retning, ikke posisjon, på lang avstand. Jeg har ikke lest logikken som velger mellom dem. Terskelen må ikke forveksles med `far_distance` 332, som bare velger ikon.
- Når en server bruker en plugin som holder tilbake skjulte spillere, har ESP ingenting å tegne for dem. Et bedre grensesnitt endrer ikke det.
- 26.x ser ut til å ha brutt rendering og interne navn i klientmods, ikke selve prinsippet.
- Egen kode, eller åpen kildekode bygget fra det offisielle repoet, unngår den vanligste smitteveien: ferdige JAR-filer fra Discord, YouTube og falske nettsteder.

### Gaps
- **Reddit er ikke undersøkt.** Både henting og søk mot reddit.com ble blokkert. Jeg kan derfor ikke si hva r/fabricmc, r/Minecraft, r/admincraft, r/2b2t eller r/CompetitiveMinecraft mener.
- Jeg fant ingen relevante SpigotMC- eller PaperMC-forumtråder. Funnene kommer fra plugin-sider, GitHub og Hacker News, som ikke er representative for communityet.
- Nøyaktig avstand der vanilla og Paper slutter å sende spillerentiteter er ikke undersøkt her.
- Jeg fant ingen bekreftet rapport om at spiller-ESP som funksjon sluttet å virke i 26.x, og ingen kilde på hvordan Vulkan-overgangen påvirker ESP spesielt.
- Ingen uavhengig test av hvor tette anti-ESP-pluginene er. Status for Xaero's Minimap og CurseForges regler er ikke avklart.
