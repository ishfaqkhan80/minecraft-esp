# Protokoll og datakilder: hvilke spillerposisjoner mottar en Minecraft Java-klient?

Dato: 2026-12-26. Mål: Java Edition 26.4.1, Fabric-klient.

## 1. Hva er nyeste versjon, og hva endret seg i 2026?

### Takeaway
Nyeste versjon er 26.4.1 (17. desember 2026, protokoll 779). Fra 26.1 er spillet ikke obfuskert, så klassenavnene under er de ekte navnene en Fabric-mod bruker direkte.

### Cited Findings
- **Metode for hele notatet:** «[Jar 26.4.1]» betyr at klassen er lest som bytekode (`javap`) i Mojangs offisielle [server.jar 26.4.1](https://piston-data.mojang.com/v1/objects/20079a472e74225dc17f924ae69eb7710b372f58/server.jar) (SHA-1 kontrollert). Jar-en er ikke kjørt. Installert JDK var 24, så versjonsnummeret i klassefilene ble senket i en kopi for at `javap` skulle lese dem; selve bytekoden er uendret. «[Paper 26.4.1]» betyr Papers `main`-gren, som hadde `mcVersion=26.4.1` og `channel=BETA`. Ingenting er testet mot en kjørende server. Sider fra Minecraft Wiki, Papers dokumentasjon og BlueMap er ikke låst til en spillversjon.
- `latest.release` og `latest.snapshot` er begge `26.4.1`, utgitt 2026-12-17 — [Mojangs versjonsmanifest](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)
- 26.4.1 har `protocol_version` 779 og krever Java 25 — `version.json` i [Jar 26.4.1](https://piston-data.mojang.com/v1/objects/20079a472e74225dc17f924ae69eb7710b372f58/server.jar)
- 26.4.1 er ikke kompatibel med 26.4-servere. Wikien nevner ingen endringer for waypoints — [Minecraft Wiki 26.4.1](https://minecraft.wiki/w/Java_Edition_26.4.1) (siden ble bare delvis lest)
- 26.1 er første versjon uten obfuskering. Fabric anbefaler Mojangs navn, og Yarn støttes ikke lenger offisielt. Mods for 1.21.11 og eldre må minst rekompileres — [Fabric, 14. mars 2026](https://fabricmc.net/2026/03/14/261.html)
- For 26.1 og nyere brukes Loom-pluginen `net.fabricmc.fabric-loom`, som ikke remapper — [Fabric, 14. mars 2026](https://fabricmc.net/2026/03/14/261.html)
- 26.1 endret renderingsmotoren mye, og ventes å være siste versjon med bare OpenGL. Mods med rå OpenGL-kall må flyttes til Blaze3D — [Fabric, 14. mars 2026](https://fabricmc.net/2026/03/14/261.html)

### Inferences
- ESP-kode og eksempler for 1.21.x kan ikke brukes uendret på 26.4.1, både på grunn av navn og rendering.

### Gaps
- Mojangs egen artikkel om fjerning av obfuskering lot seg ikke åpne (tidsavbrudd). Fabric er brukt som kilde.
- Endringer mellom 26.1, 26.2 og 26.3 er ikke gjennomgått versjon for versjon.

## 2. Entity tracking: når sendes andre spillere som entiteter?

### Takeaway
Serveren sender en annen spiller bare når den er innenfor det minste av sporingsrekkevidden og visningsavstanden, og chunken er sendt til klienten. Med standardoppsett er det 160 blokker på vanilla og 128 på Paper. En klient kan ikke utvide dette utover serverens grense.

### Cited Findings
**Vanilla 26.4.1** (alle fra [Jar 26.4.1](https://piston-data.mojang.com/v1/objects/20079a472e74225dc17f924ae69eb7710b372f58/server.jar))
- Spillertypen har `clientTrackingRange(32)` chunker, altså 512 blokker, og `updateInterval(2)`, altså hver andre tick — `EntityTypes.PLAYER`
- Synlig rekkevidde er `min(effektiv rekkevidde, spillerens visningsavstand × 16)`. Avstanden måles bare horisontalt (x og z); høydeforskjell teller ikke — `ChunkMap$TrackedEntity.updatePlayer`
- Chunken må også være sporet for mottakeren og ikke vente på sending — `ChunkMap.isChunkTracked`
- Visningsavstanden er det klienten ber om, begrenset til mellom 2 og serverens verdi — `ChunkMap.getPlayerViewDistance`
- Dedikert server ganger rekkevidden med `entity-broadcast-range-percentage / 100` — `DedicatedServer.getScaledTrackingDistance`
- Tilskuere (spectator) sendes ikke til vanlige spillere. Det finnes ingen sjekk for usynlighet i sporingen — `ServerPlayer.broadcastToPlayer` og `updatePlayer`
- Første pakke har x, y, z som `double` samt UUID (`ClientboundAddEntityPacket`). Bevegelse kodes i steg på 1/4096 blokk (`VecDeltaCodec`). Rotasjon sendes som én byte per vinkel (`Mth.packDegrees`)

**Innstillinger**
- `view-distance` 3–32, standard 10. `simulation-distance` 3–32, standard 10; den styrer hva serveren oppdaterer. `entity-broadcast-range-percentage` 10–1000, standard 100 — [Minecraft Wiki, server.properties](https://minecraft.wiki/w/Server.properties). Standardverdiene 10, 10 og 100 er bekreftet i `DedicatedServerProperties`, [Jar 26.4.1](https://piston-data.mojang.com/v1/objects/20079a472e74225dc17f924ae69eb7710b372f58/server.jar)

**Spigot/Paper**
- Papers dokumentasjon oppgir `players: 128` blokker i `spigot.yml` under `entity-tracking-range`, skalert av `entity-broadcast-range-percentage` — [Paper-dokumentasjon](https://docs.papermc.io/paper/reference/spigot-configuration/)
- **Avvik i 26.4.1:** koden leser nå `entities.trackingRange.player` (standard 128) fra Papers verdenskonfigurasjon — [TrackingRange.java, main](https://github.com/PaperMC/Paper/blob/main/paper-server/src/main/java/org/spigotmc/TrackingRange.java), [WorldConfiguration.java, main](https://github.com/PaperMC/Paper/blob/main/paper-server/src/main/java/io/papermc/paper/configuration/WorldConfiguration.java). I 26.3 leses fortsatt den gamle `playerTrackingRange` — [ver/26.3](https://github.com/PaperMC/Paper/blob/ver/26.3/paper-server/src/main/java/org/spigotmc/TrackingRange.java). Dokumentasjonen beskriver altså den gamle plasseringen. `entities.trackingRange.player` er feltstien i Java; nøkkelnavnet i YAML-filen er ikke kontrollert.
- Paper kan i tillegg begrense vertikalt med `tracking-range-y` (av som standard) — [Paper-dokumentasjon](https://docs.papermc.io/paper/reference/world-configuration/)
- Paper sender ikke spillere som er skjult med `hidePlayer`/vanish (`canSee`) — [ChunkMap-patch](https://github.com/PaperMC/Paper/blob/main/paper-server/patches/sources/net/minecraft/server/level/ChunkMap.java.patch)

### Inferences
- Regneeksempler for vanilla ved 100 %: visningsavstand 10 gir min(512, 160) = 160 blokker, og 32 gir 512 blokker. Høyere prosent enn 100 hjelper ikke når visningsavstanden er grensen.
- `simulation-distance` inngår ikke i sporingssjekken og begrenser derfor ikke direkte hvilke spillere som sendes.
- Usynlige og snikende spillere innenfor rekkevidde sendes fortsatt som entiteter. En ESP kan vise dem, med mindre en plugin skjuler dem.
- Vegger og terreng filtreres ikke i vanilla. Det er derfor ESP virker gjennom vegger.

### Gaps
- Anti-cheat-plugins som skjuler spillere uten fri sikt, er ikke undersøkt her.

## 3. Locator bar: hva sendes, og kan posisjonen beregnes?

### Takeaway
Dette er den eneste vanilla-kanalen som gir retning til spillere utenfor visningsavstand. Den er på som standard og dekker hele dimensjonen. En ny tilkobling gir eksakt blokk i visningsområdet, chunk ellers inntil 332 blokker, og bare retning over det. Særlig chunk-nivået kan henge igjen også når spilleren går lenger bort. Retning fra to steder kan gi posisjon, og nøyaktigheten avhenger mest av grunnlinjen og av om målet står stille.

### Cited Findings
**Hva som sendes** (fra [Jar 26.4.1](https://piston-data.mojang.com/v1/objects/20079a472e74225dc17f924ae69eb7710b372f58/server.jar))
- `LivingEntity.makeWaypointConnectionWith` velger nivå når en tilkobling opprettes, i denne rekkefølgen:
  1. Avstand > 332 blokker (`REALLY_FAR_DISTANCE = 332`): `EntityAzimuthConnection`, bare vinkel
  2. Ellers, hvis chunken er utenfor mottakerens visningsområde: `EntityChunkConnection`, chunk x og z
  3. Ellers: `EntityBlockConnection`, blokk x, y og z
- **Nivået velges ikke på nytt fortløpende.** Tilkoblingen beholdes til `isBroken()` er sann, og da velges nivå på nytt:
  - Blokk: brytes når senderen har flyttet seg mer enn 1 blokk (Manhattan-avstand) siden sist sendte posisjon, eller blir skjult. 332-grensen og visningsområdet sjekkes ikke — `BlockConnection.isBroken`, `EntityBlockConnection.isBroken`
  - Chunk: brytes når senderen har flyttet seg mer enn 1 chunk siden sist sendte posisjon, blir skjult, eller chunken blir synlig for mottakeren. 332-grensen sjekkes ikke — `ChunkConnection.isBroken`, `EntityChunkConnection.isBroken`
  - Azimut: brytes når avstanden ikke lenger er over 332 blokker, chunken blir synlig, eller senderen blir skjult — `EntityAzimuthConnection.isBroken`
- Pakken `ClientboundTrackedWaypointPacket` har UUID (eller tekst-ID), ikon (stil og valgfri farge), type og innhold. Azimut er én `float` i radianer — `TrackedWaypoint.write`, `TrackedWaypoint$AzimuthWaypoint.writeContents`
- Klienten setter selv avstanden til uendelig for azimut-waypoints — `AzimuthWaypoint.distanceSquared`
- Oppdatering vurderes hver gang sender eller mottaker endrer posisjon — `Entity.setPosRaw`. Ny azimut sendes først når vinkelen er endret mer enn 0,008726646 rad, altså 0,5° — `EntityAzimuthConnection.update`. Blokk og chunk sendes når de endres
- Azimut regnes fra mottakerens og senderens posisjon på serveren, bare x og z — `EntityAzimuthConnection`
- Det finnes én `ServerWaypointManager` per `ServerLevel`, så kanalen gjelder bare spillere i samme dimensjon

**Standard og gamerule**
- Gamerulen heter `locator_bar` og er registrert med standard `true` i 26.4.1 — `GameRules`. Settes den til `false`, brytes alle tilkoblinger — `MinecraftServer.onGameRuleChanged`
- Kom i 25w15a bak en eksperimentell datapakke, og ble vanlig fra 25w17a (1.21.6) — [Minecraft Wiki, Locator Bar](https://minecraft.wiki/w/Locator_Bar)

**Hva som skjuler en spiller** (fra jar-en, i tråd med [wikien](https://minecraft.wiki/w/Locator_Bar))
- Sniking, usynlighet, mob- eller spillerhode og utskåret gresskar: alle ganger `waypoint_transmit_range` med 0 — `ServerPlayer`, `MobEffects.INVISIBILITY`, `Waypoint.addHideAttribute` i `Items`
- Tilskuere er skjult for vanlige spillere. En mottaker som selv er tilskuer, slipper rekkevidde- og tilskuersjekken, men ser fortsatt ikke spillere med senderrekkevidde 0, fordi de ikke registreres som sendere — `WaypointTransmitter.doesSourceIgnoreReceiver`, `LivingEntity.onAttributeUpdated`
- `waypoint_transmit_range` og `waypoint_receive_range` er begge 60 000 000 for spillere (`Player.createAttributes`). Spilleren er skjult når avstanden er lik eller større enn den minste av dem. En server kan altså sette en kortere rekkevidde
- Paper skjuler også spillere som er skjult med `canSee`/vanish — [WaypointTransmitter-patch](https://github.com/PaperMC/Paper/blob/main/paper-server/patches/sources/net/minecraft/world/waypoints/WaypointTransmitter.java.patch)

**Eksisterende bruk**
- Vitek's Player Finder (Fabric 1.21.11, klientside) bruker to siktelinjer og lager et Xaero-waypoint i skjæringspunktet. Siden lover «exact coordinates», men oppgir ingen feilmargin — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/viteks-player-finder-triangulate-waypoints)

### Inferences
**Oversikt over alle kanaler** (sammenstilt fra de siterte funnene i del 2–5):

| Kanal | Når | Presisjon | Dekker alle spillere? |
|---|---|---|---|
| Entity tracking | Innenfor min(512 blokker × prosent, visningsavstand × 16). Standard: 160 blokker på vanilla, 128 på Paper | Nær eksakt x, y, z og rotasjon | Nei, bare nære |
| Locator bar: blokk | Valgt når avstanden er ≤ 332 og chunken er i visningsområdet; kan vare lenger | Eksakt blokk x, y, z | Ja, i samme dimensjon, hvis ikke skjult |
| Locator bar: chunk | Valgt når avstanden er ≤ 332 og chunken er utenfor visningsområdet; kan vare lenger | Chunk x, z, ingen høyde | Som over |
| Locator bar: azimut | Valgt over 332 blokker | Bare retning, ingen avstand | Som over |
| Tab-liste | Alltid | Ingen posisjon | Ja, men uten posisjon |

**Presisjonen kan henge igjen (lest ut av koden, ikke testet i spill).** 332 blokker er en grense for *valg* av nivå, ikke en hard grense for data:
- Vanlig gange flytter en spiller høyst én chunk om gangen. En chunk-tilkobling kan derfor følge spilleren langt utover 332 blokker, til spilleren skjuler seg, teleporterer, bytter dimensjon eller logger av, eller tilkoblingen lages på nytt (for eksempel ved lagendring).
- En blokk-tilkobling kan også overleve grensen, men brytes lett: det holder at spilleren krysser to blokkgrenser i samme oppdatering, for eksempel diagonalt.
- At mottakeren beveger seg bort, nedgraderer ikke blokk- eller chunk-nivået.
- En ESP bør derfor lese typen i hver pakke og ikke anta nivå ut fra avstand. Bare azimut sier noe om avstanden: over 332 blokker da nivået sist ble kontrollert.

**Triangulering er mulig.** Egen simulering (20 000 tilfeller per rad, grunnlinje vinkelrett på retningen, målet står stille). Tallene er median / 95-persentil av feilen i blokker:

| Avstand | Grunnlinje | Gammel vinkel (inntil 0,5° feil) | Fersk vinkel, egen posisjon ±0,5 blokk feil |
|---|---|---|---|
| 500 | 50 | 26 / 70 | 2,9 / 7,9 |
| 1 000 | 200 | 27 / 70 | 1,5 / 4,0 |
| 5 000 | 200 | 636 / 2 100 | 7,3 / 19 |
| 5 000 | 1 000 | 132 / 348 | 1,5 / 4,0 |
| 20 000 | 1 000 | 2 040 / 6 240 | 5,8 / 16 |

- Vinkelen er nøyaktig i det øyeblikket pakken sendes, og blir deretter opptil 0,5° gammel. Derfor er forskjellen mellom kolonnene så stor. `float`-avrunding alene ga under 0,1 blokk medianfeil ved grunnlinje 1 000 på alle avstandene.
- For å få en ny vinkel må man flytte seg sidelengs omtrent 9 blokker ved 1 000 blokkers avstand, 44 ved 5 000 og 175 ved 20 000 (målet i ro).
- Beveger målet seg mellom målingene, øker feilen. Simuleringen dekker ikke dette, så tallene er beste tilfelle.
- Kolonnen «fersk vinkel» forutsetter at egen posisjon er kjent på ±0,5 blokk. Serveren bruker sin egen kopi av posisjonen, som ligger etter med forsinkelse × fart. Med elytra eller båt kan feilen bli flere blokker.
- UUID-en i waypoint-pakken kan kobles mot tab-listen og gi navn, selv om locator bar bare viser prikker.
- Innenfor 332 blokker trengs ingen triangulering: posisjonen er allerede på chunk- eller blokknivå.

**Hva «spore alle spillere» betyr i praksis.** Full 3D-ESP er bare mulig innenfor sporingsrekkevidden. Et naturlig lagdelt design, fra best til dårligst data:
1. Sporet entitet: boks og linje på eksakt posisjon.
2. Waypoint med blokk: markør på blokken.
3. Waypoint med chunk: markør midt i chunken, merket som omtrentlig.
4. Waypoint med azimut: retningspil, eventuelt estimert posisjon med feilmargin.
5. Bare tab-liste: «pålogget, posisjon ukjent».

Serveren kan begrense dette med lavere visningsavstand eller sporingsrekkevidde, `locator_bar false`, lavere waypoint-attributter og, på Paper, `hidePlayer`. En klientmod kan ikke vise posisjoner serveren ikke sender.

### Gaps
- Trianguleringen er regnet ut, og nivåene som henger igjen er lest ut av koden. Ingen av delene er målt mot en ekte server.
- Spillere i andre dimensjoner: ingen vanilla-kanal med posisjon ble funnet. Webkart kan være et unntak.
- Når gamerulen byttet navn fra `locatorBar` til `locator_bar`, er ikke bekreftet. Navnet er bekreftet for 26.4.1.
- Det er ikke bekreftet at trianguleringsmods finnes for 26.4.1.

## 4. Tab-liste og player info

### Takeaway
Tab-listen forteller hvem som er på serveren, ikke hvor de er.

### Cited Findings
- `ClientboundPlayerInfoUpdatePacket$Entry` har UUID, profil, `listed`, latens, spillmodus, visningsnavn, hatt-flagg, sortering og chat-sesjon. Den har ingen felter for posisjon eller dimensjon — [Jar 26.4.1](https://piston-data.mojang.com/v1/objects/20079a472e74225dc17f924ae69eb7710b372f58/server.jar)
- Paper sender `ClientboundPlayerInfoRemovePacket` når en spiller skjules for en annen — [CraftPlayer.java](https://github.com/PaperMC/Paper/blob/main/paper-server/src/main/java/org/bukkit/craftbukkit/entity/CraftPlayer.java)
- `hide-online-players` gjelder bare statussvaret (serverlisten), ikke tab-listen i spillet — [Minecraft Wiki](https://minecraft.wiki/w/Server.properties)

### Inferences
- Listen passer til å vise «pålogget, posisjon ukjent» for spillere uten posisjonsdata. Spillmodus avslører også hvem som er tilskuer.
- En spiller i tab-listen uten waypoint kan være skjult, i en annen dimensjon, eller på en server med locator bar av. Klienten kan ikke uten videre skille disse.

### Gaps
- Plugins kan endre eller forfalske tab-listen. Omfanget er ikke undersøkt.

## 5. Andre kanaler med posisjon, og historiske lekkasjer

### Takeaway
De andre kanalene er enten korte, indirekte eller avhengige av serverens oppsett. Webkart er det viktigste unntaket: de kan vise alle spillere når serveren tillater det.

### Cited Findings
**Aktive kanaler i 26.4.1** (fra [Jar 26.4.1](https://piston-data.mojang.com/v1/objects/20079a472e74225dc17f924ae69eb7710b372f58/server.jar) der annet ikke står)
- **Lyder:** sendes bare i samme dimensjon og innenfor lydens rekkevidde, normalt 16 blokker (mer ved volum over 1 eller fast rekkevidde). Posisjonen har 1/8 blokks presisjon — `SoundEvent.getRange`, `PlayerList.broadcast`, `ClientboundSoundPacket.LOCATION_ACCURACY`
- **Globale hendelser** (wither, enderdrage, End-portal): er hendelsen minst 32 blokker unna, sendes et punkt 32 blokker fra mottakeren i riktig retning, ikke den ekte posisjonen — `ServerLevel.globalLevelEvent`. Paper bruker visningsavstanden i stedet — [WitherBoss-patch](https://github.com/PaperMC/Paper/blob/main/paper-server/patches/sources/net/minecraft/world/entity/boss/wither/WitherBoss.java.patch)
- **Kart:** en spillermarkør vises for andre som har samme kart i inventaret og er i samme dimensjon. Utstyr i taggen `MAP_INVISIBILITY_EQUIPMENT` skjuler den — `MapItemSavedData.tickCarriedBy`
- **Partikler:** pakken har x, y, z som `double` — `ClientboundLevelParticlesPacket`
- **BlueMap:** `live-player-markers` er på som standard. `hide-vanished` (usynlighet) er på, `hide-sneaking` er av — [BlueMap](https://bluemap.bluecolored.de/wiki/configs/Plugin.html)
- **Dynmap:** har egne valg for å skjule snikende og skjulte spillere — [Dynmap-wiki](https://github.com/webbukkit/dynmap/wiki/Component-Configuration) (bare sett i søkeresultat)

**Historiske lekkasjer (bare beskrivelse)**
- **Nocom (Paper 1.12.2):** en Paper-endring gjorde det mulig å se om fjerne chunker var lastet, og dermed følge spillere. Brukt på 2b2t fra juli 2018 og lukket der 15. juli 2021 — [nocom-explanation](https://github.com/nerdsinspace/nocom-explanation/blob/main/README.md)
- **Randar (Beta 1.8–1.12.2):** utledet posisjoner fra feil gjenbruk av en tilfeldighetsgenerator — [randar-explanation](https://github.com/spawnmason/randar-explanation/blob/master/README.md) (bare sett i søkeresultat)

### Inferences
- Glød og lagfarge er egenskaper ved en entitet klienten allerede har. De gir derfor ikke posisjon utenfor sporingsrekkevidden. Lag- og scoreboard-pakker gir navn og verdier, med mindre serveren selv legger koordinater der.
- Blokkoppdateringer viser aktivitet i lastede chunker, men ikke hvem som sto bak.
- Verken Nocom eller Randar er relevante for vanilla 26.4.1 ut fra versjonene kildene oppgir.

### Gaps
- Presisjonen til kartmarkører er ikke regnet ut.
- squaremap er ikke bekreftet. Dynmap og Randar er bare sett i søkeresultater, ikke lest i kilden.
- Det er ikke søkt systematisk etter nye, uoppdagede eller upatchede lekkasjer i 26.x.
