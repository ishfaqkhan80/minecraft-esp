# Langdistanse-sporing av spillere: hva andre faktisk har bygget

Dato: 2026-12-26. Mål: Minecraft Java Edition 26.4.1, Fabric-klient.

**Metode og forbehold.** Prosjektene er funnet via GitHubs kode- og repo-søk, Modrinths API og nettsøk. Kildekoden er lest, men ingen mod er bygget, kjørt eller testet i spill. «Virker på 26.x» betyr at prosjektet selv oppgir eller bygger mot versjonen. Stjerner, nedlastinger og datoer er avlest 2026-12-26. Tall merket «egen simulering» er regnet ut her og kommer ikke fra prosjektene.

## 1. Hvilke prosjekter bruker locator bar til å beregne, vise eller logge posisjoner?

### Takeaway
Det finnes minst 14 trianguleringsprosjekter. Ti av dem leser waypoint-dataene; de fire andre (Vitek, Triangulate, Player LocatorT og Python-skriptet) krever at du sikter selv. De tre beste er alle opprettet i andre halvår 2026. De tre mest interessante er **OfflineClient** (best gjennomtenkt estimering, MIT), **Un1q32/locator-triangulate** (nærmest det brukeren ber om på skjermen, GPL-3.0) og **Combatant Client** (mest komplett datalag, GPL-3.0). Alle tre bygger mot eller oppgir støtte for 26.4.1. Ingen av dem håndterer et mål i bevegelse skikkelig med bare én observatør.

### Cited Findings

**Oversikt**

| Prosjekt | Spillversjon | Sist endret | Lisens | Stjerner / nedlastinger | Algoritme | Mål i bevegelse |
|---|---|---|---|---|---|---|
| [Combatant Client](https://github.com/pivosos2007/combatant-client) | 26.4.1 på hovedgrenen; repoet beskriver seg som 26.3 | 2026-12-25 | GPL-3.0 | 60 ★ | Robust vektet minste kvadrater (Huber), 95 %-ellipse, pluss topunktsløsning mellom to klienter | Oppdager brudd og starter på nytt. Ingen fartsmodell |
| [Un1q32/locator-triangulate](https://github.com/Un1q32/locator-triangulate) (Meteor-addon) | 26.3 og 26.4.1 | 2026-12-24 | GPL-3.0 | 0 ★ | Aldersvektet minste kvadrater + nedre avstandsgrense når serveren er stille | Eldre peilinger mister vekt og forkastes. Ingen fartsmodell |
| [OfflineClient, `Locator`](https://github.com/Jelly-Pudding/OfflineClient) | 26.4.1 | 2026-12-19 (`Locator`: 2026-11-22) | MIT | 1 ★ | Vektet minste kvadrater, ±radius, pingkorrigert egen posisjon | Forkaster gamle linjer. Sier selv at bare spillere i ro gir riktig estimat |
| [LocatorTriangulation](https://github.com/EgorKhabarov/LocatorTriangulation) ([Modrinth](https://modrinth.com/mod/locator-triangulation)) | 1.21.8–26.4.1 | 2026-12-08 | MIT | 5 ★ / 3 889 | To punkter, manuelle kommandoer | Nei |
| [gohdeuf/locatorbar](https://github.com/gohdeuf/locatorbar) | 26.3 | 2026-11-05 | GPL-3.0 | 0 ★ | Aldersvektet minste kvadrater, HUD | Bare aldersvekting |
| [Trouser-Streak, `WaypointCoordExploit`](https://github.com/etianl/Trouser-Streak) (Meteor-addon) | 26.3 | 2026-11-04 (modulen: 2026-05-11) | Ingen oppgitt | 739 ★ (hele addonen) | To punkter | Nei |
| [Argus-Client, `WaypointCoords`](https://github.com/Boyonbike/Argus-Client) | 26.3 | 2026-11-25 | Ingen oppgitt | 1 ★ | To punkter, portet fra Trouser-Streak | Nei |
| [SpctreUtils, `PlayerTracker`](https://github.com/Spctre23/SpctreUtils) | 26.3 | 2026-11-21 | MIT | 3 ★ | To punkter, utskrift i chat | Nei |
| [Aksh124/locator-finder](https://github.com/Aksh124/locator-finder) | 26.2 | 2026-11-07 | Ingen oppgitt | 0 ★ | Minste kvadrater, ca. 95 % feilradius, med enhetstester | Forkaster eldste peilinger til resten stemmer |
| [PlayerLocatorLocator](https://github.com/AnotherPillow/PlayerLocatorLocator) | 1.21.8 | 2025-09-25 | «All rights reserved» | 2 ★ | To kommandoer (løseren er ikke lest) | Ikke undersøkt |
| [Vitek's Player Finder](https://modrinth.com/mod/triangulate_waypoints) | 1.21.11 | 2026-06-14 | MIT | 0 ★ / 339 | To siktelinjer fra egen synsretning, Xaero-waypoint | Nei |
| [Triangulate](https://modrinth.com/mod/triangulate) | 1.21.8, 26.1–26.2 | 2026-08-27 | CC-BY-NC-4.0, ingen kildelenke | 516 | Manuell sikting | Ikke kontrollerbart |
| [Player LocatorT](https://modrinth.com/mod/player-locatort) | 1.21.11 | 2026-08-22 | Alle rettigheter forbeholdt, ingen kildelenke | 79 | Manuell sikting på baren | Ikke kontrollerbart |
| [locator-bar-finder](https://github.com/mindcrafter129/locator-bar-finder) (Python) | 1.21.6+ (oppgitt) | 2026-06-10 | Ingen oppgitt | 1 ★ | Minste kvadrater på F3+C-tekst | Nei |

**Viser bare det serveren sender direkte (blokk/chunk), uten triangulering**
- [Ruby, `Tracers`](https://github.com/Usher5048/Ruby/blob/HEAD/src/main/java/ruby/systems/modules/render/Tracers.java) (26.3, GPL-3.0, 5 ★): tracer til blokk- og chunk-waypoints. Hopper over azimut, og hopper over spillere som allerede er lastet som entitet.
- [PlayerRadarMod](https://github.com/Quantum8060/PlayerRadarMod) (1.21.11, MIT, 0 ★): legger dem på JourneyMap. README sier at posisjonen ikke kan gjenskapes når bare retning sendes. Koden beholder sist kjente posisjon så lenge waypointen lever.
- Utseende-mods som bytter ut prikkene: [Locator Heads](https://modrinth.com/mod/locator-heads) (26.4.1, 924 242 nedlastinger) og [Better Player Locator Bar](https://modrinth.com/mod/bplb) (26.3, 13 000). Beskrivelsene nevner ingen posisjonsberegning.

**Navnelikhet som kan villede**
- [Player Finder (`player-finder`)](https://modrinth.com/mod/player-finder) og [Player Locator (`player-locator`)](https://modrinth.com/mod/player-locator) (begge til 26.3) viser bare spillere klienten har lastet. [Player Finder (`playerfinder`)](https://modrinth.com/mod/playerfinder) (26.1.2) må installeres på serveren.

**Søk uten treff**
- GitHub-kodesøk etter `ClientboundTrackedWaypointPacket kalman` og `WaypointS2CPacket kalman` ga 0 treff. Det ble altså ikke funnet noen åpen implementasjon med Kalman-filter.

### Inferences
- Feltet er ungt: fem av prosjektene med minste kvadrater (Combatant, Un1q32, OfflineClient, gohdeuf, locator-finder) er opprettet mellom juli og desember 2026. Lave stjernetall sier derfor lite om kvaliteten.
- Vitek's mod, som var kjent fra før, er blant de svakeste. Den bruker synsretningen din, ikke vinkelen i pakken.

### Gaps
- Lukkede mods (Triangulate, Player LocatorT) kan ikke vurderes og bør ikke brukes som grunnlag.
- Vitek's kildekode er ikke lest; beskrivelsen bygger på prosjektsiden.

## 2. Hvilke prosjekter slår sammen flere kilder, eller deler posisjoner mellom spillere?

### Takeaway
**Combatant Client** er det eneste funnet prosjektet som slår sammen entiteter, locator bar, webkart, triangulering, to klienter og historikk i ett system. Deling mellom venner er et modent felt, men ingen av delingsmodsene ser ut til å dele *peilinger* for felles triangulering. Den kombinasjonen er en åpen mulighet.

### Cited Findings

**Combatant Client: sammenslåing av kilder (26.4.1, GPL-3.0)**
- Kildene har fast prioritet: lokal entitet 100, webkart 95, locator-blokk 90, locator-chunk 85, to klienter 80, triangulert 65, bare retning 25, historikk 5 — [PlayerLocationSource.java](https://github.com/pivosos2007/combatant-client/blob/HEAD/src/main/java/combatant/client/features/map/location/PlayerLocationSource.java)
- Én tjeneste velger beste kilde per spiller, beholder de andre, og lager hendelser som «dukket opp», «forsvant» og «byttet kilde» — [PlayerLocationService.java](https://github.com/pivosos2007/combatant-client/blob/HEAD/src/main/java/combatant/client/features/map/location/PlayerLocationService.java)
- Hver posisjon har kilde, tidspunkt, usikkerhetsellipse og tillit. Et estimat som har mistet kilden, merkes som historisk — [PlayerLocationSnapshot.java](https://github.com/pivosos2007/combatant-client/blob/HEAD/src/main/java/combatant/client/features/map/location/PlayerLocationSnapshot.java), [MapLocationRuntime.java](https://github.com/pivosos2007/combatant-client/blob/HEAD/src/main/java/combatant/client/features/map/runtime/MapLocationRuntime.java)
- Webkart: egne koblinger for BlueMap, Dynmap, LiveAtlas, Pl3xMap og squaremap — [mappen `maplink`](https://github.com/pivosos2007/combatant-client/tree/HEAD/src/main/java/combatant/client/features/maplink)
- «Duplex» er triangulering mellom **to klienter på samme maskin**: koblingen lytter bare på `127.0.0.1` — [DuplexLocalTcpTransport.java](https://github.com/pivosos2007/combatant-client/blob/HEAD/src/main/java/combatant/client/features/map/duplex/DuplexLocalTcpTransport.java). Den parer to peilinger av samme spiller når tidspunktene ligger nær nok — [DuplexRuntime.java](https://github.com/pivosos2007/combatant-client/blob/HEAD/src/main/java/combatant/client/features/map/duplex/DuplexRuntime.java)

**Andre som slår sammen kilder**
- Un1q32 (26.3/26.4.1) bruker lastet entitet først, så blokk, chunk og azimut. Sist kjente posisjon er et mykt utgangspunkt som mister vekt med tiden — [TargetState.java](https://github.com/Un1q32/locator-triangulate/blob/HEAD/src/main/java/dev/uniq/locator/estimate/TargetState.java)
- OfflineClient (26.4.1) beholder siste blokk eller chunk som et svakt «last seen»-merke med alder, og henter navn fra tab-listen via UUID — [Locator.java](https://github.com/Jelly-Pudding/OfflineClient/blob/HEAD/src/main/java/com/jellypudding/offlineclient/modules/hunting/Locator.java)
- [Map Link](https://modrinth.com/mod/maplink) (til 26.3, GPL-3.0, 453 785 nedlastinger) viser spillere fra serverens webkart i Xaero.

**Deling der hver spiller deler sin egen posisjon (samtykke)**
- [Player Link](https://modrinth.com/mod/playerlink) (til 26.4, MIT, 577): begge må godta. Posisjonen sendes kryptert (X25519 + AES-256) gjennom serverens private meldinger. Vises i Xaero og på en liten HUD med pil.
- [Player Relay](https://modrinth.com/mod/player-relay) (1.21.6–1.21.9 i Modrinths metadata, AGPL-3.0, 2 036): egen relé-server. Deler posisjon, helse og XP, og vises i Xaero.
- [Better Party](https://modrinth.com/mod/better-party) (til 26.4.1, lukket lisens, 15 639): krever mod på serveren.

**Deling som også laster opp observasjoner av andre spillere**
- [OpenIntel](https://github.com/openintel-team/openintel) (26.3, MIT, 3 ★): klientene laster opp det de *ser*, 20 ganger i sekundet. En spillers egen rapport vinner over andres, med mindre den er over ett sekund eldre. Posisjoner droppes etter 10 sekunder uten oppdatering. Markører utenfor skjermen legges langs kantene.
- [TeamViewRelay](https://github.com/MC-TeamViewer/Minecraft_TeamViewer) (Fabric 1.18–26.4, MIT, 4 ★ / 1 076): deler posisjon, nærliggende entiteter, pinger og veipunkter i et rom. Hver posisjon merkes som egenrapport, spillerrapport eller ekstern kilde — [RemotePlayerPositionSourceKind.java](https://github.com/MC-TeamViewer/Minecraft_TeamViewer/blob/HEAD/common/src/main/java/fun/prof_chen/teamviewer/api/RemotePlayerPositionSourceKind.java). README advarer om at romkoden ikke er et passord.

**Flere botkontoer**
- [minecraft-player-finder-bot](https://github.com/lyuwenhan/minecraft-player-finder-bot) (Node.js, standard 1.21.11, MIT, 1 ★): logger inn flere boter og krysser peilingene deres. Dette er ikke deling mellom samtykkende spillere, og er bare tatt med som bevis på at metoden finnes.

### Inferences
- Kodesøk etter `waypoint azimuth` i TeamViewRelay og Player Relay, og etter `TrackedWaypoint` i OpenIntel, ga 0 treff. De ser derfor ikke ut til å bruke locator bar.
- For brukerens mod er det ryddigste delingsdesignet: del egen posisjon og egne peilinger bare med venner som har godtatt. Å laste opp observasjoner av tredjeparter er et annet personvernspørsmål, og mange servere vil trolig se på det som juks.

### Gaps
- Beacon Buddies, XaeroHeadTracker og Player Location Link er bare sett i et søkesammendrag og ikke kontrollert.
- Nettverkskoden til OpenIntel, TeamViewRelay, Player Relay og Player Link er ikke gjennomgått. Beskrivelsene bygger på prosjektenes egne sider.

## 3. Hvor gode er de beste, og hva er svakhetene?

### Takeaway
Ingen prosjekter oppgir målt nøyaktighet. Mot en spiller i ro kan metoden i prinsippet treffe på få blokker. Mot en spiller som går, ble medianfeilen i egen simulering rundt halve avstanden. To samtidige observatører løser det meste av dette problemet.

### Cited Findings

**OfflineClient `Locator` (26.4.1, MIT): best estimering**
- Leser waypoints hvert tick, men lagrer en peiling bare når vinkelen faktisk er ny. Den første vinkelen etter oppstart forkastes, fordi den kan være opptil 0,5° gammel — [Locator.java](https://github.com/Jelly-Pudding/OfflineClient/blob/HEAD/src/main/java/com/jellypudding/offlineclient/modules/hunting/Locator.java)
- Bruker sin egen posisjon slik serveren så den, omtrent én rundtur tilbake i tid — [PositionHistory.java](https://github.com/Jelly-Pudding/OfflineClient/blob/HEAD/src/main/java/com/jellypudding/offlineclient/util/PositionHistory.java)
- Filtrerer falske oppdateringer: vinkelen skifter fortegn når du krysser linjen rett nord for målet, og serveren sender da på nytt uten reell endring — [Locator.java](https://github.com/Jelly-Pudding/OfflineClient/blob/HEAD/src/main/java/com/jellypudding/offlineclient/modules/hunting/Locator.java)
- Krever at peilingene spriker minst 5° (standard) og møtes foran alle observasjonspunktene. Viser radius på omtrent to standardfeil — [BearingFix.java](https://github.com/Jelly-Pudding/OfflineClient/blob/HEAD/src/main/java/com/jellypudding/offlineclient/util/BearingFix.java)
- Får du en ny vinkel mens du selv står stille, må målet ha flyttet seg. Da tømmes sporet — [BearingTrail.java](https://github.com/Jelly-Pudding/OfflineClient/blob/HEAD/src/main/java/com/jellypudding/offlineclient/util/BearingTrail.java)

**Un1q32/locator-triangulate (26.3/26.4.1, GPL-3.0): best visning**
- Tracer, navneskilt og avstandsskilt for spillere utenfor synsvidde. Tracere går til skjermkanten også når målet er bak kameraet — [LocatorTriangulator.java](https://github.com/Un1q32/locator-triangulate/blob/HEAD/src/main/java/dev/uniq/locator/modules/LocatorTriangulator.java)
- Original idé: stillhet er informasjon. Går du B blokker sidelengs uten ny vinkel, er målet minst omtrent B / tan(0,5°) unna — [README](https://github.com/Un1q32/locator-triangulate/blob/HEAD/README.md)
- Uten avstandsdata gjettes 1 000 blokker, og y = 64 uten kjent høyde — [README](https://github.com/Un1q32/locator-triangulate/blob/HEAD/README.md)
- Svakheter lest i koden:
  - Azimut knyttes til egen posisjon i det pakken behandles, uten pingkorreksjon, selv om modulen har posisjonshistorikk — [LocatorTriangulator.java](https://github.com/Un1q32/locator-triangulate/blob/HEAD/src/main/java/dev/uniq/locator/modules/LocatorTriangulator.java)
  - Navn læres bare fra lastede entiteter, ikke fra tab-listen. Ukjente spillere får fargenavn som «Red» — samme fil
  - Kovarians regnes ut, men vises ikke. Brukeren ser en presis avstand selv når tallet er gjetning — samme fil
- README har også en del om hvordan en klient kan få serveren til å oppgi flere posisjoner ved å flytte seg uvanlig raskt. Addonen gjør det ikke, og delen er holdt utenfor her.

**Combatant Client (26.4.1, GPL-3.0): best datalag**
- Robust løser: Huber-vekting mot uteliggere, avstandsavhengig vekt, 95 %-ellipse og tillitstall — [HeuristicSolver.java](https://github.com/pivosos2007/combatant-client/blob/HEAD/src/main/java/combatant/client/features/map/heuristic/HeuristicSolver.java)
- Peilinger som ikke stemmer, legges til side til flere bekrefter at målet har flyttet seg. Først da starter et nytt spor — [HeuristicRuntime.java](https://github.com/pivosos2007/combatant-client/blob/HEAD/src/main/java/combatant/client/features/map/heuristic/HeuristicRuntime.java)
- Forkaster estimater nærmere enn det azimut tillater, justert for høydeforskjell — [LocatorRuntime.java](https://github.com/pivosos2007/combatant-client/blob/HEAD/src/main/java/combatant/client/features/map/locator/LocatorRuntime.java)
- Svakheter lest i koden:
  - Leser azimut hvert tick med nåværende egen posisjon. Når du har flyttet deg 8 blokker (standard), kan den gamle vinkelen bli lagret på nytt som en ny observasjon — [LocatorRuntime.java](https://github.com/pivosos2007/combatant-client/blob/HEAD/src/main/java/combatant/client/features/map/locator/LocatorRuntime.java), [HeuristicRuntime.java](https://github.com/pivosos2007/combatant-client/blob/HEAD/src/main/java/combatant/client/features/map/heuristic/HeuristicRuntime.java), [MapHeuristicConfig.java](https://github.com/pivosos2007/combatant-client/blob/HEAD/src/main/java/combatant/client/config/subsystem/MapHeuristicConfig.java). Ingen pingkorreksjon er sett i de leste filene.
  - Markøren i spillverdenen viser bare eksakte posisjoner. Estimater, og alt utenfor skjermen, utelates — [PlayerLocationHudOverlay.java](https://github.com/pivosos2007/combatant-client/blob/HEAD/src/main/java/combatant/client/render/map/PlayerLocationHudOverlay.java)
  - Estimatene vises i stedet på kartet i klientens egen meny, med usikkerhetsellipse, peilelinjer og nedtonet historikk — [XaeroMapSurface.java](https://github.com/pivosos2007/combatant-client/blob/HEAD/src/main/java/combatant/client/features/gui/clickgui/sections/XaeroMapSurface.java)
  - Siste utgivelse, [0.4.2](https://github.com/pivosos2007/combatant-client/releases), er fra 2026-11-29, før 26.4.1 kom. Støtte for 26.4.1 finnes derfor bare i kildekoden

**Feil og fallgruver i de andre**
- Bare LocatorTriangulation er bekreftet utgitt for 26.4.1 på en mod-side: versjon 1.6.0, 2026-12-08 — [Modrinth](https://modrinth.com/mod/locator-triangulation/versions)
- Trouser-Streak, Argus og SpctreUtils kobler gjeldende vinkel til gjeldende posisjon uten å vite om vinkelen er fersk — [WaypointCoordExploit.java](https://github.com/etianl/Trouser-Streak/blob/HEAD/src/main/java/pwn/noobs/trouserstreak/modules/WaypointCoordExploit.java), [WaypointCoordsModule.java](https://github.com/Boyonbike/Argus-Client/blob/HEAD/26.3/src/main/java/dev/argus/client/modules/basehunting/WaypointCoordsModule.java), [PlayerTracker.java](https://github.com/Spctre23/SpctreUtils/blob/HEAD/src/main/java/spctreutils/module/feature/impl/PlayerTracker.java)
- SpctreUtils bruker retningen (cos, sin). De andre leste løserne bruker (−sin, cos). Det er trolig en feil — [PlayerTracker.java](https://github.com/Spctre23/SpctreUtils/blob/HEAD/src/main/java/spctreutils/module/feature/impl/PlayerTracker.java) mot [LeastSquaresTriangulator.java](https://github.com/gohdeuf/locatorbar/blob/HEAD/src/main/java/de/gohdeuf/triangulator/triangulation/LeastSquaresTriangulator.java)
- «error» i LocatorTriangulation er avstanden mellom skjæringspunktet regnet ut fra hver av de to linjene — [Triangulation.java](https://github.com/EgorKhabarov/LocatorTriangulation/blob/HEAD/src/client/java/egorkhabarov/locator_triangulation/logic/Triangulation.java). «Restunsicherheit» i gohdeuf er RMS-avstanden fra linjene til estimatet — [LeastSquaresTriangulator.java](https://github.com/gohdeuf/locatorbar/blob/HEAD/src/main/java/de/gohdeuf/triangulator/triangulation/LeastSquaresTriangulator.java)

**Motstrid mellom kilder**
- Un1q32 skriver at blokk-waypoints aldri går utover 332 blokker — [README](https://github.com/Un1q32/locator-triangulate/blob/HEAD/README.md). Kommentaren i OfflineClient sier at en spiller som beveger seg sakte, beholder blokk- eller chunk-koblingen på enhver avstand — [Locator.java](https://github.com/Jelly-Pudding/OfflineClient/blob/HEAD/src/main/java/com/jellypudding/offlineclient/modules/hunting/Locator.java). OfflineClient stemmer med bytekoden fra 26.4.1 i `protokoll_og_datakilder.md`, og bør følges.

### Inferences
- «error» og RMS er **ikke** posisjonsfeil. To linjer som ikke er parallelle, møtes alltid i ett punkt, så begge tallene er omtrent 0 for to peilinger uansett hvor galt svaret er.

- Prosjektene deler seg i to grupper som svarer til de to kolonnene i trianguleringstabellen i `protokoll_og_datakilder.md`. «Fersk vinkel»: gohdeuf, Un1q32 og OfflineClient (bare OfflineClient korrigerer også for ping). «Gammel vinkel», inntil 0,5° feil: Trouser-Streak, Argus, SpctreUtils og delvis Combatant.

**Egen simulering av mål i bevegelse** (1 500 tilfeller per rad, median / 95-persentil i blokker). Målet går rett fram i tilfeldig retning, og server-regelen på 0,5° er etterlignet. Dette er forenklede modeller av metodene, ikke kjøring av prosjektenes kode, og uten reglene deres for å forkaste gamle peilinger.

*Én observatør som går sidelengs i 60 s (5,6 blokker/s, 100 ms forsinkelse):*

| Avstand | Målets fart | To punkter | Aldersvektet minste kvadrater | Modell med konstant fart |
|---|---|---|---|---|
| 1 000 | 0 | 1 / 1 | 1 / 1 | 0 / 0 |
| 1 000 | 4,3 (gange) | 486 / 3 209 | 484 / 3 210 | 458 / 2 413 |
| 1 000 | 5,6 (løp) | 556 / 5 646 | 551 / 5 616 | 574 / 694 |
| 3 000 | 4,3 | 1 266 / 8 936 | 1 262 / 8 948 | 1 253 / 7 108 |

Modellen med konstant fart fikk pingkorrigert egen posisjon; de to andre kolonnene fikk det ikke. Det betyr omtrent 0,5 blokk her.

*To observatører i ro som peiler samtidig (som «duplex»):*

| Avstand | Avstand mellom observatørene | Mål i ro | Målets fart 5,6 | Målets fart 30 (elytra) |
|---|---|---|---|---|
| 1 000 | 200 | 0 / 0 | 15 / 44 | 23 / 117 |
| 1 000 | 1 000 | 0 / 0 | 8 / 16 | 10 / 40 |
| 3 000 | 200 | 0 / 0 | 130 / 326 | 121 / 418 |
| 3 000 | 1 000 | 0 / 0 | 32 / 77 | 32 / 102 |

- Tallene for mål i ro er idealiserte. `protokoll_og_datakilder.md` har mer realistiske tall med posisjonsfeil og gamle vinkler.
- Mer avansert matematikk hjelper lite når én observatør går rett fram: fart og avstand kan da ikke skilles. En bedre løser alene fikser altså ikke mål i bevegelse. En ekstra observatør gjør det.
- Et estimat fra én klient bør derfor alltid merkes «hvis spilleren står stille», slik OfflineClient gjør.
- Med 5° krav til sprik må man omtrent 87 blokker sidelengs ved 1 000 blokkers avstand, og 437 ved 5 000.

**Verdt å gjenbruke**

| Idé | Fra | Lisens |
|---|---|---|
| Lagre peiling bare ved ny vinkel, pingkorrigert egen posisjon, filter for fortegnsskifte | OfflineClient | MIT: koden kan brukes hvis lisensteksten følger med |
| ±radius og «hvis i ro», «sist sett» med alder | OfflineClient | MIT |
| Prioritert kildeliste med tidspunkt, usikkerhet og hendelser | Combatant | GPL-3.0: ta idéen |
| Bekreft brudd med flere peilinger før nytt spor | Combatant | GPL-3.0: ta idéen |
| Stillhet gir minsteavstand | Un1q32 | GPL-3.0: ta idéen |
| Kantmarkører, egenrapport vinner over andres | OpenIntel | MIT |
| Kryptert deling med godkjenning fra begge | Player Link | MIT |

- GPL-kode kan også brukes, men da må modden distribueres under GPL. Prosjekter uten oppgitt lisens (Trouser-Streak, Argus, locator-finder, locator-bar-finder) bør bare brukes som inspirasjon.

### Gaps
- Ingen av prosjektene er målt mot en ekte server.
- Simuleringen har ikke pakketap, varierende ping, svinger eller stopp. Med svinger hos observatøren kan modellen med konstant fart gi bedre resultat; det er ikke testet.
- Feilen i SpctreUtils er lest ut av koden, ikke bekreftet i spill.

## 4. Finnes det ett prosjekt som gjør alt?

### Takeaway
**Nei, ikke funnet.** Combatant Client og Un1q32 kommer nærmest, men begge mangler minst én viktig del. En mod som kombinerer OfflineClients estimering, Combatants kildeprioritering, usikkerhet tegnet i verden og valgfri peilingsdeling mellom venner, ville etter det som er funnet her, være ny.

### Cited Findings

| Funksjon | [Combatant](https://github.com/pivosos2007/combatant-client) (26.4.1) | [Un1q32](https://github.com/Un1q32/locator-triangulate) (26.3/26.4.1) | [OfflineClient](https://github.com/Jelly-Pudding/OfflineClient) (26.4.1) | [OpenIntel](https://github.com/openintel-team/openintel) (26.3) |
|---|---|---|---|---|
| ESP på nært hold | Ja, egne moduler | Via Meteor | Ja, egen modul | Radar og markører |
| Estimat på lang avstand | Ja, i datalaget | Ja | Ja | Nei, bare delte posisjoner |
| Estimatet vises i spillverdenen | Nei, bare på kartet. Fjerne spillere i verden vises bare med eksakt posisjon | Ja | Ja, med radius | Ikke relevant |
| Usikkerhet vises | Ja, ellipse på kartet | Nei | Ja, ±radius | Nei, men gamle markører tones ned |
| Sist kjente posisjon | Ja, nedtonet på kartet i 30 s (standard). Lagring til disk er ikke gjennomgått | Delvis | Ja, med alder | Nei, droppes etter 10 s |
| Indikator utenfor skjermen | Piler i `Tracers`; ikke for fjerne markører | Ja, tracer til kanten | Kodesøk gir treff i klientens [`Tracers`](https://github.com/Jelly-Pudding/OfflineClient/blob/HEAD/src/main/java/com/jellypudding/offlineclient/modules/render/Tracers.java) (ikke lest); ikke sett i `Locator` | Ja, langs kantene |
| Flere klienter | To på samme maskin | Nei | Ikke sett | Ja, via relé |

Kilder i tillegg til lenkene over: [PlayerLocationHudOverlay.java](https://github.com/pivosos2007/combatant-client/blob/HEAD/src/main/java/combatant/client/render/map/PlayerLocationHudOverlay.java), [Tracers.java (Combatant)](https://github.com/pivosos2007/combatant-client/blob/HEAD/src/main/java/combatant/client/features/module/modules/visuals/Tracers.java), [LocatorTriangulator.java](https://github.com/Un1q32/locator-triangulate/blob/HEAD/src/main/java/dev/uniq/locator/modules/LocatorTriangulator.java), [Locator.java](https://github.com/Jelly-Pudding/OfflineClient/blob/HEAD/src/main/java/com/jellypudding/offlineclient/modules/hunting/Locator.java).

### Inferences
- Det enkleste å prøve i dag er Meteor + Un1q32 på 26.4.1. Den er ti dager gammel og har én utvikler, så les koden og bygg selv i stedet for å laste ned en ferdig jar.
- Beste grunnlag for egen mod er OfflineClients `Bearing`, `BearingFix`, `BearingTrail` og `PositionHistory`. De er små, nesten uavhengige av resten av klienten, og MIT-lisensiert.

### Gaps
**Hvor grundig søket var**
- Godt dekket: GitHub (rundt 40 kodesøk og 20 repo-søk, med både Mojang- og Yarn-navn) og Modrinth (24 søkeord).
- Tynt dekket: CurseForge (bare via nettsøk) og Reddit (ett nettsøk uten relevante treff).
- Ikke dekket: Discord, private eller betalte klienter, GitLab/Codeberg og kinesiske eller russiske forumer.
- GitHubs kodesøk indekserer ikke alle repoer og kuttet noen av resultatlistene. Ett søk feilet med HTTP 503.
- «Ikke funnet» betyr derfor «ikke funnet i åpne kilder», ikke at det beviselig ikke finnes.
