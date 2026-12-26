# Serverside og samarbeidende spillersporing, og mottiltak mot ESP (Minecraft Java Edition)

## 1. Hva kan vanilla gjøre på nyeste versjon (glowing, locator bar, /waypoint, team, spectator, data packs)?

### Takeaway
Nyeste release er 26.4.1 (17.12.2026). Vanilla har en innebygd spillersporer, locator bar, som er på som standard og i praksis dekker hele dimensjonen, men serveren gir bare retning når målet er mer enn 332 blokker unna. Nøyaktige koordinater for alle spillere i alle dimensjoner krever kommandoer/data pack, plugin eller mod på serveren.

### Cited Findings

**Slik er påstandene merket**
- **[A] = verifisert i 26.4.1:** lest i bytekoden (`javap`) til den offisielle serverfilen, sha1 `20079a472e74225dc17f924ae69eb7710b372f58` — [server.jar 26.4.1](https://piston-data.mojang.com/v1/objects/20079a472e74225dc17f924ae69eb7710b372f58/server.jar). Serveren ble ikke kjørt.
- **[B] = kilden oppgir selv versjonen** — brukes bl.a. for [versjonslisten på Modrinth](https://api.modrinth.com/v2/project/bluemap/version).
- **[C] = kilden oppgir ikke versjon**, hentet 26.12.2026 — brukes bl.a. for [minecraft.wiki](https://minecraft.wiki/w/Locator_Bar).

**Versjon**
- [B] 26.4.1 er både siste release og siste snapshot, utgitt 17.12.2026 — [Mojang version manifest](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)

**Locator bar: hva serveren sender**
- [A] Gamerule heter `locator_bar` og er `true` som standard (`GameRules`) — [server.jar 26.4.1](https://piston-data.mojang.com/v1/objects/20079a472e74225dc17f924ae69eb7710b372f58/server.jar)
- [A] Attributtene heter `waypoint_transmit_range` og `waypoint_receive_range`. De er registrert med standard 0, minimum 0 og maksimum 60 000 000. Spillere får grunnverdi 60 000 000 for begge (`Attributes`, `Player`) — [server.jar 26.4.1](https://piston-data.mojang.com/v1/objects/20079a472e74225dc17f924ae69eb7710b372f58/server.jar)
- [A] En spiller vises bare når avstanden er mindre enn den laveste av senderens transmit- og mottakerens receive-verdi (`WaypointTransmitter.doesSourceIgnoreReceiver`) — [server.jar 26.4.1](https://piston-data.mojang.com/v1/objects/20079a472e74225dc17f924ae69eb7710b372f58/server.jar)
- [A] Presisjonen avtar i tre trinn (`LivingEntity.makeWaypointConnectionWith`, `REALLY_FAR_DISTANCE = 332`) — [server.jar 26.4.1](https://piston-data.mojang.com/v1/objects/20079a472e74225dc17f924ae69eb7710b372f58/server.jar):

| Målets plassering | Hva serveren sender | Når det sendes på nytt |
|---|---|---|
| Mer enn 332 blokker unna | Bare retning (azimut) | Når vinkelen endres mer enn 0,0087 rad (ca. 0,5°) |
| Innen 332 blokker, chunken utenfor mottakerens view distance | Chunk-posisjon | Når målet bytter chunk |
| Chunken innenfor view distance | Blokkposisjon | Når målet bytter blokk |

- [A] Sniking og Invisibility legger begge en modifikator på −1,0 (`ADD_MULTIPLIED_TOTAL`) på `waypoint_transmit_range`, som gir rekkevidde 0 (`ServerPlayer`, `MobEffects`) — [server.jar 26.4.1](https://piston-data.mojang.com/v1/objects/20079a472e74225dc17f924ae69eb7710b372f58/server.jar)
- [A] En mottaker i spectator slipper avstandssjekken. En sender i spectator er skjult for alle som ikke selv er i spectator (`doesSourceIgnoreReceiver`) — [server.jar 26.4.1](https://piston-data.mojang.com/v1/objects/20079a472e74225dc17f924ae69eb7710b372f58/server.jar)
- [C] Mob-hode og utskåret gresskar skjuler også spilleren. Baren viser et synsfelt på 120 grader — [minecraft.wiki: Locator Bar](https://minecraft.wiki/w/Locator_Bar)
- [C] Locator bar kom i vanlig spill med Java 1.21.6 — [minecraft.wiki: Locator Bar](https://minecraft.wiki/w/Locator_Bar)

**/waypoint**
- [C] Tillatelsesnivå 2. Syntaks: `waypoint list`, `waypoint modify <waypoint> color <color>`, `... color hex <hex>`, `... color reset`, `... style set <style>`, `... style reset` — [minecraft.wiki: /waypoint](https://minecraft.wiki/w/Commands/waypoint)
- [C] Kommandoen endrer bare farge og stil. Rekkevidde styres med attributtene — [minecraft.wiki: /waypoint](https://minecraft.wiki/w/Commands/waypoint)

**Syntaks for de andre kommandoene**
- [C] `attribute <target> <attribute> base set <value>` og `... base reset`. Målet er én enkelt entity — [minecraft.wiki: /attribute](https://minecraft.wiki/w/Commands/attribute)
- [C] `effect give <targets> <effect> infinite [<amplifier>] [<hideParticles>]` — [minecraft.wiki: /effect](https://minecraft.wiki/w/Commands/effect)
- [C] `team add <team>`, `team join <team> [<members>]`, `team modify <team> color <value>`. Teamfargen styrer også fargen på Glowing-omrisset — [minecraft.wiki: /team](https://minecraft.wiki/w/Commands/team)
- [C] `gamerule <rule name> [<value>]` — [minecraft.wiki: /gamerule](https://minecraft.wiki/w/Commands/gamerule)
- [C] `spectate <target> [<player>]` krever spectator-modus. Den virker mellom dimensjoner siden 1.19.4 — [minecraft.wiki: /spectate](https://minecraft.wiki/w/Commands/spectate)
- [C] `data get entity <target> [<path>] [<scale>]` leser NBT fra en entity — [minecraft.wiki: /data](https://minecraft.wiki/w/Commands/data)

**Glowing og spectator**
- [C] Glowing gir et omriss som ses gjennom blokker, hvitt eller i teamfargen — [minecraft.wiki: Glowing](https://minecraft.wiki/w/Glowing)
- [C] Spectatorer kan binde tasten «Highlight Players (Spectator)», som viser andre spillere som om de hadde Glowing. Tasten er ikke bundet som standard — [minecraft.wiki: Spectator](https://minecraft.wiki/w/Spectator)
- [C] Spectatorer har en meny for å teleportere til en valgt spiller — [minecraft.wiki: Spectator](https://minecraft.wiki/w/Spectator)

**Hvor langt unna klienten får vite om en spiller-entity**
- [A] Spillere har `clientTrackingRange` 32 (chunks, ganges med 16 = 512 blokker) og `updateInterval` 2 ticks (`EntityTypes`) — [server.jar 26.4.1](https://piston-data.mojang.com/v1/objects/20079a472e74225dc17f924ae69eb7710b372f58/server.jar)
- [A] Faktisk rekkevidde er den laveste av sporingsavstanden (skalert med `entity-broadcast-range-percentage`, standard 100) og spillerens view distance × 16. Avstanden måles horisontalt, og chunken må være sendt til spilleren (`ChunkMap$TrackedEntity.updatePlayer`) — [server.jar 26.4.1](https://piston-data.mojang.com/v1/objects/20079a472e74225dc17f924ae69eb7710b372f58/server.jar)
- [A] `view-distance` er 10 som standard (`DedicatedServerProperties`) — [server.jar 26.4.1](https://piston-data.mojang.com/v1/objects/20079a472e74225dc17f924ae69eb7710b372f58/server.jar)

**Data packs**
- [C] `@a` velger alle spillere som er på. Argumentene `distance` og `x`/`y`/`z` begrenser søket til gjeldende dimensjon — [minecraft.wiki: Target selectors](https://minecraft.wiki/w/Target_selectors)
- [B] Ferdig eksempel: «Player tracking compass» 2.0 (23.12.2026) støtter 26.1–26.4.1. Den oppgir sporing på tvers av dimensjoner, sporing av frakoblede spillere og ubegrenset antall — [Modrinth: player-compass](https://modrinth.com/project/player-compass)
- [C] Data pack-formatet i 26.4 er 129.0 — [minecraft.wiki: Java Edition 26.4](https://minecraft.wiki/w/Java_Edition_26.4)

### Inferences
- **Locator bar krysser ikke dimensjoner.** Hver `ServerLevel` har sin egen `ServerWaypointManager` med egen spillerliste [A]. Dette er lest ut av kodestrukturen, ikke testet i spill.
- **Glowing og spectator-highlight rekker bare så langt som entity-sporingen.** Klienten kan ikke tegne et omriss på en entity den ikke har fått. Med standard view distance 10 blir det høyst ca. 160 blokker på en vanilla-server. Wikien sier ikke noe om rekkevidden.
- **Spiller-entities oppdateres opptil ca. 10 ganger i sekundet** (2 ticks ved 20 TPS).
- **Kommandosett for en server du styrer** (satt sammen fra syntaksen over, ikke kjørt på 26.4.1):

```mcfunction
gamerule locator_bar true
execute as @a run attribute @s minecraft:waypoint_transmit_range base set 60000000
execute as @a run attribute @s minecraft:waypoint_receive_range base set 60000000
team add sporet
team modify sporet color red
team join sporet @a
effect give @a minecraft:glowing infinite 0 true
execute as @a run data get entity @s Pos
execute as @a run data get entity @s Dimension
```

- **Slik gir du bare utvalgte mottakere tilgang:** sett `waypoint_receive_range` til 0 for alle andre. Da får de ingen waypoints.

### Gaps
- Kommandosettet er ikke kjørt på en 26.4.1-server.
- Syntaksen for `/scoreboard` ble ikke hentet. Teamfarger er dekket under `/team`.
- At hode og gresskar skjuler spilleren, er bare bekreftet av wikien, ikke i bytekoden.
- Wiki-siden for 26.4 ble bare delvis lest. Et tekstsøk i hele siden fant ingen treff på locator bar, waypoint eller Glowing.

## 2. Hvilke servermods og plugins gir live posisjon for alle spillere?

### Takeaway
For «alle spillere, alle dimensjoner, i nettleser» er BlueMap best dokumentert for 26.4.1: oppdatering omtrent hvert sekund, og spillere i andre verdener er med som standard. For visning inne i spillet er Xaero med «everyoneTracksEveryone» eller JourneyMap «Expanded Radar» på serveren de nærmeste alternativene, men JourneyMap viser bare spillere i samme dimensjon.

### Cited Findings

**Nettkart**

| Verktøy | Nyeste bygg funnet per 26.12.2026 | Oppdatering av spillere | Skjuling som standard |
|---|---|---|---|
| BlueMap | 5.31 (09.12.2026), Fabric/Paper/Spigot/NeoForge/Sponge, 26.4.1 | ca. 1 s | spectator, vanished, usynlige |
| Dynmap CE | 3.10.0 (10.12.2026), Spigot/Paper og Fabric til og med 26.4 | nettleseren spør hvert 2000 ms (3.0-konfig) | usynlige |
| Pl3xMap | 26.3-558 (14.12.2026), 26.3 | SSE (push) på som standard | usynlige og spectator |
| squaremap | 1.4.4 (17.11.2026), 26.3 | 1 s | usynlige og spectator |

- [B] BlueMap 5.31 for Fabric er merket 26.4 og 26.4.1 — [Modrinth: BlueMap-versjoner](https://api.modrinth.com/v2/project/bluemap/version)
- [C] BlueMap-serveren kringkaster spillerdata med intervall 1000 ms og bruker SSE når det er på — [MapRequestHandler.java](https://github.com/BlueMap-Minecraft/BlueMap/blob/master/common/src/main/java/de/bluecolored/bluemap/common/web/MapRequestHandler.java)
- [C] Uten SSE henter nettsiden spillerdata hvert 1000 ms — [BlueMapApp.js](https://github.com/BlueMap-Minecraft/BlueMap/blob/master/common/webapp/src/js/BlueMapApp.js)
- [C] BlueMap går gjennom alle påloggede spillere og merker dem i andre verdener som `foreign`. Hver post har navn, UUID, x/y/z og rotasjon — [LivePlayersDataSupplier.java](https://github.com/BlueMap-Minecraft/BlueMap/blob/master/common/src/main/java/de/bluecolored/bluemap/common/live/LivePlayersDataSupplier.java)
- [C] BlueMap-konfig: `live-player-markers: true`, `hidden-game-modes: ["spectator"]`, `hide-vanished: true`, `hide-invisible: true`, `hide-sneaking: false`, `hide-different-world: false` — [plugin.conf](https://github.com/BlueMap-Minecraft/BlueMap/blob/master/common/src/main/resources/de/bluecolored/bluemap/config/plugin.conf)
- [C] BlueMaps webserver er på som standard, lytter på alle nettverksgrensesnitt og bruker port 8100 — [Modrinth: BlueMap](https://modrinth.com/project/bluemap)
- [B] Dynmap CE 3.10.0: Spigot-bygget dekker alle versjoner til og med 26.4, og Fabric-bygget dekker 26.1–26.4 — [Dynmap releases](https://github.com/webbukkit/dynmap/releases)
- [C] Dynmap (3.0-grenen): `updaterate: 2000`, `hideifsneaking: false`, `hideifspectator: false`, `hide-if-invisiblity-potion: true`. `protected-player-info` kan kreve innlogging for å se andre — [configuration.txt](https://github.com/webbukkit/dynmap/blob/v3.0/spigot/src/main/resources/configuration.txt)
- [C] squaremap: `player-tracker` med `enabled: true` og `update-interval-seconds: 1` — [Default-config.yml](https://github.com/jpenilla/squaremap/wiki/Default-config.yml). Usynlige og spectatorer skjules som standard — [WorldConfig.java](https://github.com/jpenilla/squaremap/blob/master/common/src/main/java/xyz/jpenilla/squaremap/common/config/WorldConfig.java)
- [B] squaremap 1.4.4 er nyeste release — [squaremap releases](https://github.com/jpenilla/squaremap/releases)
- [C] Pl3xMap: `settings.layer.live-update` (SSE) er på, og usynlige og spectatorer skjules — [PlayersLayerConfig.java](https://github.com/granny/Pl3xMap/blob/v3/core/src/main/java/net/pl3x/map/core/configuration/PlayersLayerConfig.java)
- [B] Nyeste Pl3xMap-bygg er merket 26.3 — [Modrinth: Pl3xMap-versjoner](https://api.modrinth.com/v2/project/pl3xmap/version)

**Minikart med serverdel**
- [B] Xaero's Minimap 26.6.4 for Fabric er merket 26.4 og 26.4.1. Mod-teksten sier at en «common»-konfig har `everyoneTracksEveryone`, som slår på sporing av alle spillere. Sporede spillere kan vises på kartet og som markører i verden — [xaerominimap-fabric-26.4-26.6.4.jar](https://cdn.modrinth.com/data/1bokaNcj/versions/RtnsXSIr/xaerominimap-fabric-26.4-26.6.4.jar)
- [B] Sporingspakken i samme jar inneholder UUID, x/y/z og dimensjon. Serverens sporingsklasse har en konstant med verdien 250 — [xaerominimap-fabric-26.4-26.6.4.jar](https://cdn.modrinth.com/data/1bokaNcj/versions/RtnsXSIr/xaerominimap-fabric-26.4-26.6.4.jar)
- [B] JourneyMap 6.0.12 finnes for Fabric, Paper, Forge og NeoForge på 26.4.1 — [Modrinth: JourneyMap-versjoner](https://api.modrinth.com/v2/project/journeymap/version)
- [B] JourneyMaps «Expanded Radar» lar serveren spore spillere utenfor klientens rekkevidde: spillere ser hverandre uansett avstand «as long as they are in the same dimension» — [journeymap-fabric-26.4.1-6.0.12.jar](https://cdn.modrinth.com/data/lfHFW1mp/versions/HwW9Or0I/journeymap-fabric-26.4.1-6.0.12.jar)
- [B] Oppdateringstiden er oppgitt som «Ticks per player update», og feltet er opprettet med tallene 1, 20, 5 og 30. Radaren kan settes til alle, bare op eller ingen — [journeymap-fabric-26.4.1-6.0.12.jar](https://cdn.modrinth.com/data/lfHFW1mp/versions/HwW9Or0I/journeymap-fabric-26.4.1-6.0.12.jar)
- [C] JourneyMap på serveren tegner ikke kart. Klienten må ha moden for at noe skal vises — [Modrinth: JourneyMap](https://modrinth.com/project/journeymap)
- [B] XaeroTracker (Paper/Folia/Spigot) etterligner `everyoneTracksEveryone`. Den har `sync-cooldown` på 250 ms og lar spillere slå av at de spores. Nyeste bygg, 1.3.1, er merket til og med 26.2 — [Modrinth: XaeroTracker](https://modrinth.com/plugin/xaerotracker)

**Partier og team**
- [B] Open Parties and Claims 0.34.1 (30.11.2026) er merket til og med 26.3 og er integrert med Xaeros kartmods — [Modrinth: Open Parties and Claims](https://modrinth.com/project/open-parties-and-claims)
- [B] Xaero-jaren inneholder også integrasjoner for FTB Teams og Argonauts — [xaerominimap-fabric-26.4-26.6.4.jar](https://cdn.modrinth.com/data/1bokaNcj/versions/RtnsXSIr/xaerominimap-fabric-26.4-26.6.4.jar)
- [B] Better Player Locator Bar (26.1–26.3) bruker vanilla-waypoints fra og med 1.21.6 og sender ingen egne posisjonspakker, så serverens regler gjelder fortsatt — [Modrinth: BPLB](https://modrinth.com/project/bplb)

### Inferences
- Konstantene tyder på at Xaero sender sporede posisjoner ca. hvert 250 ms (4 ganger i sekundet), som stemmer med XaeroTrackers `sync-cooldown` på 250 ms, og at JourneyMap har standard 5 ticks (også ca. 4 ganger i sekundet) med 1–20 ticks som grenser. Dette er tolket fra bytekode, ikke målt.
- Siden Xaeros pakke har et dimensjonsfelt, kan klienten vite hvilken dimensjon en sporet spiller er i. Hvordan det vises på tvers av dimensjoner, er ikke testet.
- Et åpent nettkart gir alle med adressen samme informasjon som en ESP. Bruk innlogging, brannmur eller skjuling hvis det bare er for admins.

### Gaps
- Jeg fant ikke bygg merket 26.4.1 for squaremap, Pl3xMap, XaeroTracker eller Open Parties and Claims per 26.12.2026. Det betyr ikke at de er testet og feiler.
- «Alle dimensjoner» er bare bekreftet for BlueMap (`foreign`-feltet) og Xaeros pakkeformat, ikke for Dynmap, Pl3xMap eller squaremap.
- `everyoneTracksEveryone` ligger i en klasse for gammel konfig i 26.6.4. Eksakt filsti og nøkkelnavn i dagens versjon er ikke bekreftet.
- Dynmap-innstillingene er fra 3.0-grenen og kan være endret i CE 3.10.0.

## 3. Hvordan ville en liten paret server- og klientmod for Fabric virke i prinsippet?

### Takeaway
Serveren kjenner alle posisjoner i alle dimensjoner. En liten Fabric-mod kan sende dem i en egen payload noen ganger i sekundet til klienter som har moden og tillatelse. Datamengden er liten for vanlige servere.

### Cited Findings
- [B] Fabric API 0.170.1+26.4.1 kom 22.12.2026 — [Modrinth: Fabric API-versjoner](https://api.modrinth.com/v2/project/fabric-api/version)
- [B] En payload defineres som en `record` som implementerer `CustomPacketPayload`, med `Type` og `StreamCodec` (dokumentasjonen vises under 26.4.1) — [Fabric-dokumentasjon: Networking](https://docs.fabricmc.net/develop/networking)
- [B] Registrering: `PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC)` og `serverboundPlay()` for motsatt vei — [Fabric-dokumentasjon: Networking](https://docs.fabricmc.net/develop/networking)
- [B] Sending: `ServerPlayNetworking.send(player, payload)`. Mottak: `ClientPlayNetworking.registerGlobalReceiver(TYPE, ...)` — [Fabric-dokumentasjon: Networking](https://docs.fabricmc.net/develop/networking)
- [B] Dokumentasjonen understreker at serveren må validere innholdet i pakker fra klienten — [Fabric-dokumentasjon: Networking](https://docs.fabricmc.net/develop/networking)
- [A] En egen payload kan være opptil 1 048 576 byte fra server til klient og 32 767 byte fra klient til server — [server.jar 26.4.1](https://piston-data.mojang.com/v1/objects/20079a472e74225dc17f924ae69eb7710b372f58/server.jar)

### Inferences

**Mulig dataflyt**
1. Klienten sender en liten «hello» med protokollversjon når den kobler til.
2. Serveren sjekker tillatelse og om mottakeren støtter kanalen.
3. Hver 5. tick samler serveren UUID, dimensjon og posisjon for spillere som deler posisjonen sin.
4. Serveren sender listen bare til godkjente mottakere.
5. Klienten interpolerer mellom oppdateringene, tegner markører i samme dimensjon og viser en liste for de andre dimensjonene.

**Båndbredde (egen beregning)**
- En enkel post er ca. 41 byte: UUID 16 + tre `double` 24 + dimensjonsindeks 1.
- 50 spillere × 41 byte × 4 oppdateringer/s = ca. 8,2 kB/s per mottaker.
- Med alle 50 som mottakere blir det ca. 410 kB/s, altså ca. 3,3 Mbit/s ut fra serveren. Pakkehoder og komprimering er ikke medregnet.
- Kortere ID-er, heltallskoordinater og sending bare ved endring reduserer dette mye.

**Tillatelse og samtykke**
- La mottak kreve en egen tillatelse, og la bare admins se alle.
- La spillere velge om de vil dele med alle, med sitt parti eller med ingen, og vis tydelig når deling er på.
- Følg vanilla-forventningene: skjul spectatorer og eventuelt snikende og usynlige spillere for andre enn admins.
- Logg hvem som har full sporing, og ikke lagre posisjonshistorikk uten grunn.

**Fordel framfor klient-ESP:** moden virker utenfor entity-rekkevidden og på tvers av dimensjoner, fordi dataene kommer fra serveren.

### Gaps
- Ingen prototype er bygget eller målt.
- Fabric-siden omtaler ikke `canSend`-sjekk, tråding eller størrelsesgrenser. Grensene over er hentet fra server.jar.

## 4. Hvilke mottiltak finnes, og hvor mye kan en ESP da vise?

### Takeaway
En klient kan bare vise det serveren sender. Papers innebygde anti-xray skjuler blokker, ikke spillere. Det som faktisk stopper spiller-ESP, er redusert sporingsavstand og plugins som holder entities tilbake til de er synlige.

### Cited Findings

**Paper anti-xray**
- [C] Obfuskerer blokker i tre moduser. Den skjuler malm som er helt omsluttet, og kisteblokker i modus 1 hvis de ikke er eksponert — [PaperMC: Anti-Xray](https://docs.papermc.io/paper/anti-xray/)
- [C] Dekker ikke malm som er eksponert mot luft i modus 1, blokker over `max-block-height` eller seed-basert utregning. Siden nevner ingen skjuling av spillere eller andre entities — [PaperMC: Anti-Xray](https://docs.papermc.io/paper/anti-xray/)
- [B] Paper har bygg for 26.4.1. Build 90 (24.12.2026) er merket BETA — [PaperMC API](https://fill.papermc.io/v3/projects/paper/versions/26.4.1/builds/latest)

**Sporingsavstand**
- [C] `entity-tracking-range` på Spigot/Paper: spillere 128 blokker, dyr og monstre 96, `misc` 96, `other` 64. Verdiene skaleres av `entity-broadcast-range-percentage` — [PaperMC: Spigot-konfig](https://docs.papermc.io/paper/reference/spigot-configuration/)
- [C] Paper har egne vertikale grenser i `entities.tracking-range-y`, også for spillere. De er av som standard — [PaperMC: World-konfig](https://docs.papermc.io/paper/reference/world-configuration/)
- [C] `anticheat.obfuscation.items` kan skjule unødvendig informasjon om andres utstyr, som fortryllelser. Den er av som standard — [PaperMC: Global-konfig](https://docs.papermc.io/paper/reference/global-configuration/)

**Plugins og mods som holder data tilbake**
- [B] **RayTraceAntiXray (fork)** utvider Papers `engine-mode: 1` med synlighetssjekk for malm som er eksponert mot luft. Den gjelder blokker, ikke spillere. Merket til og med 26.3 — [Modrinth: RayTraceAntiXray (fork)](https://modrinth.com/project/forkedraytraceantixray)
- [B] **Raycasted Anti-ESP** (Paper/Folia) skjuler entities, spillere og tile entities til de er bekreftet synlige. Nyeste bygg, 0.8.0 alfa (24.12.2026), er merket 26.4.1 — [Modrinth: Raycasted Anti-ESP](https://modrinth.com/plugin/raycasted-anti-esp)
- [C] Kjente ulemper ved Raycasted Anti-ESP: entities «popper» fram med liten forsinkelse, og innstillingene som demper dette svekker beskyttelsen. Utvikleren kaller den «unbypassable», men det er deres egen påstand — [Modrinth: Raycasted Anti-ESP](https://modrinth.com/plugin/raycasted-anti-esp)
- [B] **Occlude** (Paper/Folia/Purpur, til og med 26.3) skjuler malm, entities og block entities. Spillere skjules bare «while sneaking», fordi navneskilt ellers ses gjennom vegger — [Modrinth: Occlude](https://modrinth.com/plugin/occlude)
- [B] **Anti Esp** (servermod for Fabric, med plugin-utgave) hevder å stoppe x-ray, chest-, entity- og block-ESP samt freecam. Prosjektet er merket 26.4.1 — [Modrinth: Anti Esp](https://modrinth.com/project/anti-esp)

- [B] **EntityCulling** er ikke et mottiltak på serveren: Modrinth oppgir at den kreves på klienten og ikke støttes på serveren. Den skjuler usynlige entities for bedre ytelse, og er merket 26.4.1 — [Modrinth: EntityCulling](https://modrinth.com/mod/entityculling)

**Locator bar**
- [B] Pluginen Locator Bar lar hver spiller skjule seg og setter transmit- og receive-verdier. Merket til og med 26.3 — [Modrinth: Locator Bar](https://modrinth.com/project/locator-bar)
- [A] `locator_bar false` gjør at serveren ikke oppretter waypoint-tilkoblinger for spillere (`ServerWaypointManager`) — [server.jar 26.4.1](https://piston-data.mojang.com/v1/objects/20079a472e74225dc17f924ae69eb7710b372f58/server.jar)

**Nytt i 26.4: modliste til serveren**
- [B] 26.4 la til payloaden `minecraft:mod_list`, ment å informere servere om klientmods for enklere feilsøking. Vanilla-klienten sender en tom liste, og det er opp til modplattformene å fylle den — [minecraft.wiki: Java Edition 26.4](https://minecraft.wiki/w/Java_Edition_26.4)

**Store servere**
- [C] **Hypixel:** Watchdog er helt serverbasert og ser etter avvik fra en vanilla-klient og usannsynlig oppførsel. Hypixel sier selv at systemet ikke er perfekt, og at spillerrapporter også brukes — [Hypixel: Watchdog](https://support.hypixel.net/hc/en-us/articles/360019613300-About-the-Hypixel-Watchdog-System)
- [B] **2b2t:** NoCom (Paper 1.12.2, 2018–2021) lot folk finne ut om en chunk var lastet på vilkårlig avstand. Serveren strammet først inn pakkegrensene og lukket hullet 15.07.2021 — [nocom-explanation](https://github.com/nerdsinspace/nocom-explanation)

### Inferences

**Hvor mye en klient-ESP kan vise**

| Serveroppsett | Det ESP-en kan vise av spillere |
|---|---|
| Vanilla 26.4.1, standard | Entities innen ca. 160 blokker (view distance 10), pluss retning/chunk fra locator bar i samme dimensjon |
| Paper, standard | Entities innen 128 blokker, pluss locator bar |
| Lavere sporingsavstand og `locator_bar false` | Bare spillere innen den reduserte avstanden |
| Plugin som skjuler det som ikke er synlig | I hovedsak spillere som likevel er i siktlinje, avhengig av oppsett |

- Ingen klientmod kan vise spillere i andre dimensjoner eller langt utenfor sporingsavstanden uten at serveren sender dataene.
- Locator bar bruker egne pakker, atskilt fra entity-pakkene. En server som vil skjule spillere, bør derfor behandle begge kanalene.
- En ren tegne-ESP sender i seg selv ikke noe til serveren, så atferdsbasert anti-cheat ser den dårligere enn f.eks. bevegelsesjuks. Å la være å sende dataene er derfor det sterkeste tiltaket.

### Gaps
- Jeg fant ingen pålitelig kilde om dagens 2b2t-innstillinger for view distance, sporingsavstand eller anti-ESP.
- Hypixel dokumenterer ikke offentlig om de holder tilbake entity-data. Offisiell dokumentasjon fra DonutSMP ble heller ikke funnet.
- Plugin-sidene sier ikke om de også filtrerer waypoint-pakker.
- Det er ikke undersøkt om Fabric eller NeoForge faktisk fyller ut `mod_list`.
- Effekten av anti-ESP-pluginene bygger på utviklernes egne beskrivelser. Uavhengige tester ble ikke funnet.

## 5. Hvilke regler gjelder, og hva er konsekvensene?

### Takeaway
Minecrafts EULA tillater mods og nevner ikke ESP eller juksemods i teksten jeg leste. Forbudet ligger i reglene til hver server. Hypixel forbyr uttrykkelig minikart og all informasjon spilleren normalt ikke har, og konsekvensen er utestengelse.

### Cited Findings

**Minecraft EULA og Usage Guidelines**
- [C] EULA: du kan endre Java Edition med mods, verktøy og plugins. Mods kan distribueres, men ikke hackede eller moddede utgaver av selve spillet, og Mojang ber om at mods ikke brukes til griefing — [Minecraft EULA](https://www.minecraft.net/en-us/eula)
- [C] Mojang forbeholder seg retten til å suspendere eller permanent utestenge den som bryter Community Standards eller EULA — [Minecraft EULA](https://www.minecraft.net/en-us/eula)
- [C] Usage Guidelines: den som driver server, må gjøre det klart at de selv har ansvar for personvern og databeskyttelse. De kan ikke distribuere skadevare eller spionprogramvare — [Usage Guidelines](https://www.minecraft.net/en-us/usage-guidelines)

**Hypixel**
- [C] HUD-mods kan ikke legge til informasjon som normalt er utilgjengelig. «mini-maps, other player health/armor indicators, player distance/range, etc.» er uttrykkelig ikke tillatt — [Hypixel Allowed Modifications](https://support.hypixel.net/hc/en-us/articles/6472550754962-Hypixel-Allowed-Modifications)
- [C] Mods som ikke klart passer i en tillatt kategori, skal regnes som forbudt. All bruk av mods er på eget ansvar — [Hypixel Allowed Modifications](https://support.hypixel.net/hc/en-us/articles/6472550754962-Hypixel-Allowed-Modifications)
- [C] **Kildekonflikt:** tredjepartsguider hevder at Xaero's Minimap er greit på Hypixel med entity-radaren av ([cyberpost.co](https://cyberpost.co/are-minimaps-banned-on-hypixel/), bare lest som søkeutdrag). Det strider mot den offisielle siden, som bør følges. Den offisielle siden var merket «3 years ago Updated».
- [C] Straffens lengde avhenger av alvorlighetsgrad og tidligere brudd — [Hypixel: appeals](https://support.hypixel.net/hc/en-us/articles/360019603500-How-to-Appeal-a-Hypixel-Punishment)
- [C] En Watchdog-straff fører også til at spilleren fjernes fra ledertavlene og får statistikken slettet. Mods som kjører, kan gi straff selv om funksjonene ikke brukes — [Hypixel: Watchdog](https://support.hypixel.net/hc/en-us/articles/360019613300-About-the-Hypixel-Watchdog-System)

**Xaero fair-play**
- [B] Fair-Play-utgaven har grottekart og entity-radar slått av. Nyeste bygg er FP24.2.1 fra 20.07.2024, for 1.21 — [Modrinth: Xaero's Minimap (Fair-Play)](https://modrinth.com/project/xaeros-minimap-fair)
- [B] I 26.6.4 (for 26.4/26.4.1) kan serveren håndheve fair-play: mod-teksten har meldingen «Disabled by fair-play mode enforced by the server!» — [xaerominimap-fabric-26.4-26.6.4.jar](https://cdn.modrinth.com/data/1bokaNcj/versions/RtnsXSIr/xaerominimap-fabric-26.4-26.6.4.jar)
- [B] «Fair Play for Xaero's Maps» tvinger fram fair-play fra serveren og er merket til og med 26.4 — [Modrinth: fair-play-for-xaeros-maps](https://modrinth.com/project/fair-play-for-xaeros-maps)

### Inferences
- På egen server, eller med tydelig ja fra admins, er full sporing uproblematisk etter EULA-teksten jeg leste. Informer likevel spillerne, siden serverdriveren har personvernansvaret.
- På andres servere avgjør serverreglene. Står det ikke noe om radar eller ESP, bør du spørre først.
- Server-håndhevet fair-play virker bare på klienter med Xaeros egne mods. Det stopper ikke andre klientmods.

### Gaps
- Jeg fant ingen offisiell Hypixel-kilde med faste utestengelseslengder for ESP eller radar.
- Bare Hypixels regler ble lest i originalkilden. Regler for andre store servere er ikke kontrollert.
- EULA-teksten ble lest fram til Realms-delen, ikke til siste avsnitt. Microsoft Services Agreement ble ikke lest.
