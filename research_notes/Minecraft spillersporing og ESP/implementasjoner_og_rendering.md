# Implementasjoner og rendering av spiller-ESP i Minecraft Java 26.x (per 26.12.2026)

**Versjonsgrunnlag og metode** (gjelder hele notatet)
- Nyeste versjon er **26.4.1**, utgitt 17.12.2026. 26.4 kom 08.12.2026 — [Mojang version manifest](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)
- «[JAR 26.4.1]» betyr at jeg har lest klassesignaturer eller bytekode med `javap` i den offisielle, uobfuskerte klienten (sha1 `c51ee711a01fe08367403248f57ab6be85b372ac`) — [client.jar](https://piston-data.mojang.com/v1/objects/c51ee711a01fe08367403248f57ab6be85b372ac/client.jar)
- Alt er kildelesing. Ingen mod er kjørt, og ingen kode i notatet er kompilert eller testet av meg.
- Hvert kodeutdrag er merket med versjonen til commiten det er lest fra. Den kan være eldre enn prosjektets nyeste utgivelse.

## 1. Hvilke klienter og mods med spiller-ESP, tracers, navnelapper eller radar er vedlikeholdt på 26.x?

### Takeaway
Meteor, Wurst, Xaero's Minimap, JourneyMap og VoxelMap (Updated) støtter alle 26.4.1. LiquidBounce ligger på 26.3. Blant små mods med åpen kildekode er Vibe (26.4) og ESP-Mod (26.3) de nyttigste å lese, fordi de bruker spillets eget gizmo-API og er langt mindre enn klientene.

### Cited Findings

**Store klienter**

| Prosjekt | Spillversjon | Siste aktivitet | Lisens / stjerner | ESP-kildefiler |
|---|---|---|---|---|
| [Meteor Client](https://github.com/MeteorDevelopment/meteor-client) | 26.4.1 | commit 25.12.2026 | GPL-3.0 / 4090 | `ESP.java`, `Tracers.java`, `Nametags.java`, `Chams.java`, `LogoutSpots.java`, `EntityRendererMixin`, `LevelRendererMixin`, `LevelExtractorMixin` |
| [Wurst 7](https://github.com/Wurst-Imperium/Wurst7) | 26.4.1 (egen gren) | 26.4.1-gren 17.12.2026 | GPL-3.0 / 1408 | `PlayerEspHack.java`, `RenderUtils.java`, `WurstShaderPipelines.java`, `WurstRenderLayers.java`, `RadarHack.java`, `HealthTagsHack.java` |
| [LiquidBounce](https://github.com/CCBlueX/LiquidBounce) | **26.3** | commit 26.12.2026, v0.43.0 20.11.2026 | GPL-3.0 / 2485 | `ModuleESP.kt`, `esp/modes/*`, `ModuleTracers.kt`, `ModuleRadar.kt`, `nametags/*`, `OutlineGlow.kt` |

- Meteor bygger mot `minecraft = "26.4.1"` og Sodium 0.9.4 — [libs.versions.toml](https://github.com/MeteorDevelopment/meteor-client/blob/d55aa7ab3a5f44d4d2d150abc4af78d5ae8ffda7/gradle/libs.versions.toml). Oppdateringen til 26.4/26.4.1 kom 23.12.2026 — [PR #6877](https://github.com/MeteorDevelopment/meteor-client/pull/6877)
- Meteors statistikk viste 3 bygg for 26.4.1 den 26.12.2026. Porten er altså svært fersk — [meteorclient.com/api/stats](https://meteorclient.com/api/stats)
- Wurst har en egen 26.4.1-gren — [gradle.properties](https://github.com/Wurst-Imperium/Wurst7/blob/d59644b8ca2b15486e5e864d70663abe4b404199/gradle.properties). Mellom `master` (26.4) og denne grenen er bare to filer endret, ingen av dem rendering — [sammenligning](https://github.com/Wurst-Imperium/Wurst7/compare/3fc9e15dd83ac1cd32e7511dc831d9578f1ce249...d59644b8ca2b15486e5e864d70663abe4b404199)
- Wurst v7.58 finnes ferdigbygd for 26.4.1, med kildekode-jar — [Wurst-MCX2 releases](https://github.com/Wurst-Imperium/Wurst-MCX2/releases)
- LiquidBounce bygger mot `minecraft = "26.3"` — [libs.versions.toml](https://github.com/CCBlueX/LiquidBounce/blob/d7ec989112e9fb3c3a1e76f24a2af6c7de13a89a/gradle/libs.versions.toml)
- Asteroid er en Meteor-avledning uten kampmoduler, for 26.4.1, GPL-3.0, oppdatert 21.12.2026 — [Modrinth](https://modrinth.com/mod/asteroid), [GitHub](https://github.com/moxvallix/asteroid)

**Minimap og radar**

| Mod | Fabric-støtte | Lisens på Modrinth | Kilde |
|---|---|---|---|
| Xaero's Minimap | 26.4 og 26.4.1 (14.12.2026) | Alle rettigheter forbeholdt, ingen kildelenke | [Modrinth](https://modrinth.com/mod/xaeros-minimap) |
| JourneyMap (152 stjerner) | 26.4.1 (18.12.2026) | Alle rettigheter forbeholdt | [Modrinth](https://modrinth.com/mod/journeymap), [GitHub](https://github.com/TeamJM/journeymap) (sist oppdatert 10.04.2026, altså eldre enn utgivelsen) |
| VoxelMap Updated (51 stjerner) | 26.4.1 (17.12.2026) | Alle rettigheter forbeholdt, men kildekoden kan leses | [Modrinth](https://modrinth.com/mod/voxelmap-updated), [GitHub](https://github.com/Updated-VoxelMap/VoxelMap) |
| MintyRadar | 26.3 (24.10.2026) | MIT | [Modrinth](https://modrinth.com/mod/mintyradar) |
| Player Radar | 26.3 (27.07.2026) | MIT | [Modrinth](https://modrinth.com/mod/player-radar) |

- VoxelMaps radar ligger i `Radar.java` og `RadarSimple.java` — [repo, `master` uten låst commit](https://github.com/Updated-VoxelMap/VoxelMap/tree/master/common/src/main/java/com/mamiyaotaru/voxelmap)

**Små, lesbare ESP-mods**
- **Vibe**: 26.4, GPL-3.0, 12 stjerner, commit 25.12.2026. 3D-bokser, 2D-bokser og skjelett. Merk: repoet inneholder også en ferdigbygd `launcher/VibeLauncher.jar`. Les kilden, ikke kjør binærfilen — [EspRenderer.java](https://github.com/SkidderClub/Vibe/blob/99253f46ad8b729cdd8827071a108357c412dcb2/fabric/src/main/java/dev/vibe/fabric/render/EspRenderer.java), [build.gradle](https://github.com/SkidderClub/Vibe/blob/99253f46ad8b729cdd8827071a108357c412dcb2/fabric/build.gradle)
- **ESP-Mod**: 26.3, MIT, 1 stjerne, commit 07.11.2026. Glød pluss hitboks — [HitboxRenderer.java](https://github.com/godblessmerica/ESP-Mod/blob/6f478c8204b074f981493ffa247fa2885a728311/src/client/java/com/espmod/client/HitboxRenderer.java)
- **light-esp**: 26.2, ingen lisens, 0 stjerner. Hele glød-delen er to små mixins — [Esp.java](https://github.com/Aksh124/light-esp/blob/49c0813d937d58248df5465e2a72a92749c0067e/src/client/java/lightesp/Esp.java)
- **orangepulse**: 26.1, MIT. Tegner bare spillere med fri sikt, altså ikke gjennom vegger — [PlayerOutline.java](https://github.com/orngcatllc/orangepulse/blob/1fd9eeb080ab61dd40d0c62a7e3747c3b31a8d66/26.1/src/main/java/ru/orngesquad/orangepulse/outline/PlayerOutline.java)
- Mange «player ESP»-treff er for gamle for 26.x: [serptail/minecraft-PlayerESP](https://github.com/serptail/minecraft-PlayerESP) er på 1.21.4 og [YunLv-L/PlayerESP-Fabric](https://github.com/YunLv-L/PlayerESP-Fabric) på 1.21.11

**Advarsel: mistenkelige prosjekter (signaler jeg observerte, ikke bekreftet skadevare)**
- [YarnKeeperRestore/Feather-Minecraft-Client](https://github.com/YarnKeeperRestore/Feather-Minecraft-Client): påstår «19.2k downloads» med 7 stjerner. Repoet er en nettside med tilfeldig navngitte filer, uten modkode, og ber deg pakke ut et arkiv.
- [DesireTreasurer/Speed-Boost-Vape](https://github.com/DesireTreasurer/Speed-Boost-Vape): samme mønster («33.9k downloads», 1 stjerne). Ber deg kjøre en fil som heter `setup`.
- [Eclipseweb44065/novautils-resp](https://github.com/Eclipseweb44065/novautils-resp) og [UnderAvalancheGod/novautils-resp](https://github.com/UnderAvalancheGod/novautils-resp): nesten identiske repoer uten kildekode, med samme beskrivelse som [Baltazarexe/novautils](https://github.com/Baltazarexe/novautils), som har kildekode.
- [havilry-alt/Minecraft-Oreca-Mod-Menu](https://github.com/havilry-alt/Minecraft-Oreca-Mod-Menu-for-PC-V7-): inneholder `.lnk`-snarveier og ingen kildekode.
- [OnlyForCheaters/DonutSMP-…](https://github.com/OnlyForCheaters/DonutSMP-Base-finder-Xray-Item-dupe): bare README og en utgivelse med `KeybindTester.jar`, altså lukket binærfil.
- [TrueSight](https://github.com/eternity4719/TrueSight) og [ClaudeMC](https://github.com/ClaudeMC-Client/ClaudeMC.v1) markedsfører omgåelse av serververn eller utnyttelse av servere. Utenfor omfanget, ikke undersøkt.

### Inferences
- For læring: les Vibe eller ESP-Mod for den korte veien, og Meteor for den mest komplette.
- GPL-3.0-kode (Meteor, Wurst, LiquidBounce, Vibe) smitter lisensen over på en mod som kopierer den. MIT (ESP-Mod) er friere. light-esp uten lisens bør bare leses, ikke kopieres.

### Gaps
- Meteor, Wurst og LiquidBounce ble ikke funnet under de åpenbare prosjektnavnene på Modrinth. Jeg har ikke undersøkt hvorfor.
- Radarkoden i Xaero's og JourneyMap er ikke lest.
- Små mods med få stjerner er ikke kvalitetssikret. Jeg har bare lest filene som er lenket.

## 2. Hvilke teknikker brukes, og hvordan er de sammenlignet?

### Takeaway
Beste kombinasjon for en liten egen mod er **vanilla glød (silhuett) + 2D-lag på HUD for navn, helse, avstand og piler**. Gizmo-bokser er enklest å kode, men mister «gjennom vegg»-effekten når en shaderpack er på i Iris. Meteors egen shader-outline er penest og mest fleksibel, men klart dyrest å vedlikeholde.

### Cited Findings

**Hva prosjektene faktisk gjør**
- Meteor har modusene Box, Wireframe, 2D, Shader (standard) og Glow — [ESP.java, 26.4.1](https://github.com/MeteorDevelopment/meteor-client/blob/d55aa7ab3a5f44d4d2d150abc4af78d5ae8ffda7/src/main/java/meteordevelopment/meteorclient/systems/modules/render/ESP.java)
- Meteors Shader-modus tegner modellene på nytt til en egen framebuffer og kjører en egen outline-shader med justerbar bredde, fyll og glød — [LevelRendererMixin, 26.4.1](https://github.com/MeteorDevelopment/meteor-client/blob/d55aa7ab3a5f44d4d2d150abc4af78d5ae8ffda7/src/main/java/meteordevelopment/meteorclient/mixin/LevelRendererMixin.java), [EntityOutlineShader](https://github.com/MeteorDevelopment/meteor-client/blob/d55aa7ab3a5f44d4d2d150abc4af78d5ae8ffda7/src/main/java/meteordevelopment/meteorclient/utils/render/postprocess/EntityOutlineShader.java)
- Meteors Tracers har linjer og en «Offscreen»-stil med trekanter som peker mot spillere utenfor skjermen — [Tracers.java, 26.4.1](https://github.com/MeteorDevelopment/meteor-client/blob/d55aa7ab3a5f44d4d2d150abc4af78d5ae8ffda7/src/main/java/meteordevelopment/meteorclient/systems/modules/render/Tracers.java)
- Wurst bruker 3D-bokser og tracer-linjer uten dybdetest — [PlayerEspHack.java, 26.4](https://github.com/Wurst-Imperium/Wurst7/blob/3fc9e15dd83ac1cd32e7511dc831d9578f1ce249/src/main/java/net/wurstclient/hacks/PlayerEspHack.java)
- LiquidBounce har Glow (standard), Box, 2D (med helsestolpe) og Legacy2D — [ModuleESP.kt, 26.3](https://github.com/CCBlueX/LiquidBounce/blob/d7ec989112e9fb3c3a1e76f24a2af6c7de13a89a/src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules/render/esp/ModuleESP.kt), [Esp2DMode.kt](https://github.com/CCBlueX/LiquidBounce/blob/d7ec989112e9fb3c3a1e76f24a2af6c7de13a89a/src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules/render/esp/modes/Esp2DMode.kt)
- LiquidBounce bytter ut spillets post-chain for entity-outline med egne stiler — [OutlineGlow.kt, 26.3](https://github.com/CCBlueX/LiquidBounce/blob/d7ec989112e9fb3c3a1e76f24a2af6c7de13a89a/src/main/kotlin/net/ccbluex/liquidbounce/render/effect/OutlineGlow.kt)
- LiquidBounces «Radar» er piler rundt siktet med spillerhode og navn, ikke et kart — [ModuleRadar.kt, 26.3](https://github.com/CCBlueX/LiquidBounce/blob/d7ec989112e9fb3c3a1e76f24a2af6c7de13a89a/src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules/render/ModuleRadar.kt)

**Kompatibilitet med Sodium**
- Sodiums entity-culling slipper alltid gjennom entiteter der `Minecraft.shouldEntityAppearGlowing(entity)` er sann, eller der navnet vises. En glød-mixin på akkurat den metoden respekteres derfor av Sodium — [SodiumWorldRenderer.java, 26.4](https://github.com/CaffeineMC/sodium/blob/aa9d23a023b9d501198eae4eca17d676ad8d8e94/common/src/main/java/net/caffeinemc/mods/sodium/client/render/SodiumWorldRenderer.java#L453-L473)
- Sodium erstatter `isSectionCompiledAndVisible` med «er seksjonen bygget?». Fallgruven med ubygde seksjoner (del 3) gjelder derfor også med Sodium — [LevelRendererMixin, 26.4](https://github.com/CaffeineMC/sodium/blob/aa9d23a023b9d501198eae4eca17d676ad8d8e94/common/src/main/java/net/caffeinemc/mods/sodium/mixin/core/render/world/LevelRendererMixin.java#L159)
- Åpen feilrapport: ESP og lignende moduler i Meteor er ødelagt sammen med Sodium på 26.3 (rapportert 19.12.2026) — [Meteor #6900](https://github.com/MeteorDevelopment/meteor-client/issues/6900)

**Kompatibilitet med Iris (shaderpacks)**
- Åpen feil: en glødende entitet i bildet gir **svart skjerm** med enhver shaderpack. Rapportert 17.12.2026 for 26.3 og Iris 1.12.3, én rapportør, ingen svar fra utviklerne — [Iris #3556](https://github.com/IrisShaders/Iris/issues/3556)
- Åpen feil fra 26.1.2/26.2: med shaderpack forsvinner fyllet i gizmo-bokser, og omrisset skjules bak vegger selv med `setAlwaysOnTop()` — [Iris #3297](https://github.com/IrisShaders/Iris/issues/3297)
- Fyll-delen ser ut til å være rettet: Iris' 26.4-gren kobler nå debug-pipelines til et fargeprogram — [IrisPipelines.java#L79](https://github.com/IrisShaders/Iris/blob/82c5f0ad25004af665a20058226500df035c232e/common/src/main/java/net/irisshaders/iris/pipeline/IrisPipelines.java#L79-L80), [#3420](https://github.com/IrisShaders/Iris/issues/3420)
- Vegg-delen gjenstår: årsaken til at «alltid øverst» svikter ligger fortsatt i Iris' 26.4-gren. Den hopper over dybde-tømmingen når en shaderpack er aktiv (med mindre `consistentDepthRequired` er satt) — [MixinLevelRenderer.java#L306](https://github.com/IrisShaders/Iris/blob/82c5f0ad25004af665a20058226500df035c232e/common/src/main/java/net/irisshaders/iris/mixin/MixinLevelRenderer.java#L306-L313)
- Egne pipelines som ikke er registrert hos Iris, faller tilbake til vanilla-shader. Rapporten viser at dette ga strukne trekanter for et entity-vertexformat på 26.3 — [Iris #3482](https://github.com/IrisShaders/Iris/issues/3482). Iris har `IrisApi.assignPipeline(...)` for å koble en pipeline til et program — [IrisApi.java, 26.3-gren](https://github.com/IrisShaders/Iris/blob/a396565ebed5bf46c8156c64a720a7b0e5526dc6/common/src/api/java/net/irisshaders/iris/api/v0/IrisApi.java#L126)

**Vedlikeholdskostnad i praksis**
- Meteors Shader-modus sluttet å virke på 26.3 fordi den er avhengig av vanillas outline-tilstand, mens Box-modus virket — [Meteor #6762](https://github.com/MeteorDevelopment/meteor-client/issues/6762). En retting ble flettet inn 10.11.2026 ([#6779](https://github.com/MeteorDevelopment/meteor-client/issues/6779)), og 26.4.1-koden overstyrer nå den tilstanden ([LevelRendererMixin](https://github.com/MeteorDevelopment/meteor-client/blob/d55aa7ab3a5f44d4d2d150abc4af78d5ae8ffda7/src/main/java/meteordevelopment/meteorclient/mixin/LevelRendererMixin.java)). #6762 sto fortsatt åpen 26.12.2026

### Inferences

Sammenligningen er min vurdering ut fra kildekoden. Den er ikke målt.

| Teknikk | Visuelt | Ytelse | Kodemengde | Sodium | Iris med shaderpack |
|---|---|---|---|---|---|
| Vanilla glød med egen farge | Presis silhuett | Ekstra tegning av modell + ett postprosess-pass | 2–3 små mixins | God | Risiko: #3556 |
| Gizmo-boks + gizmo-tekst | Enkel, ryddig | Svært lav | Ca. 20–40 linjer, ingen mixin | God | Ikke gjennom vegg: #3297 |
| Egen `RenderPipeline` uten dybdetest | Fritt valg | Svært lav | Ca. 200 linjer i Fabric-eksempelet | God | Usikker, test selv |
| 2D-boks/etikett på HUD | God lesbarhet på avstand | Svært lav | Middels (projeksjon) | God | Trolig best, tegnes i HUD-laget |
| Egen outline-shader / chams | Penest, mest fleksibel | Høyest | Stor, mange mixins | Sårbar | Sårbar |
| Tracers / piler / radar | Retning, ikke form | Svært lav | Liten | God | Piler på HUD er trygge |

- 2D-laget har ingen dybdetest og bruker ikke verdens-pipelines. Derfor bør det være mest robust mot Iris, Improved Transparency og nye render-pass-endringer.
- Med et titalls spillere er kostnaden for bokser og HUD neglisjerbar. Glød og egne shadere har fast kostnad per bilde (fullskjerm-pass) i tillegg.

### Gaps
- Fant ingen ytelsesmålinger av ESP-teknikker på 26.x.
- Iris #3556 er ikke bekreftet på 26.4.1 eller av Iris-teamet. Den må testes før glød velges som eneste metode for shaderbrukere.
- Om en egen dybdeløs pipeline virker gjennom vegger med shaderpack på 26.4.1, er ikke verifisert.

## 3. Hvordan fungerer rendering i nyeste versjon, og hva er utdatert?

### Takeaway
26.x skiller strengt mellom «extract» (les verden, lag render states) og «draw» (tegn fra states). Dybde og blending ligger i en uforanderlig `RenderPipeline`, ikke i globale `RenderSystem`-kall. Fra 26.4 er **Vulkan standard**, så rå OpenGL-kall er i praksis ubrukelige i en ny mod.

### Cited Findings

**Vulkan og OpenGL**
- 26.4: «Vulkan is now the default graphics backend, rather than being randomized, and is no longer considered experimental» — [Minecraft Wiki, 26.4](https://minecraft.wiki/w/Java_Edition_26.4)
- Bekreftet i koden: `PreferredGraphicsApi.getBackendsToTry()` prøver Vulkan først og OpenGL som reserve for `DEFAULT` og `VULKAN`. `OPENGL` snur rekkefølgen — [JAR 26.4.1](https://piston-data.mojang.com/v1/objects/c51ee711a01fe08367403248f57ab6be85b372ac/client.jar)
- 26.2 innførte valgfri, eksperimentell Vulkan. OpenGL skal fjernes når Vulkan er stabilt — [Fabric for 26.2](https://fabricmc.net/2026/06/15/262.html)
- Fabric-dokumentasjonen: rå OpenGL støttes ikke, bruk Blaze3D-laget — [Basic Rendering Concepts](https://docs.fabricmc.net/develop/rendering/basic-concepts)
- **Kildekonflikt:** Javadoc i `LevelRenderEvents` sier fortsatt at «drawing»-hendelsene støtter OpenGL-kall — [LevelRenderEvents.java, 26.4.1](https://github.com/FabricMC/fabric-api/blob/005c6718f5bbd3ac6214bcee6911586a837ea006/fabric-rendering-v1/src/client/java/net/fabricmc/fabric/api/client/rendering/v1/level/LevelRenderEvents.java). Følg dokumentasjonen, siden Vulkan er standard.
- Iris støtter shaderpacks på Vulkan fra 1.12.3 (05.12.2026) — [Iris på Modrinth](https://modrinth.com/mod/iris/versions)

**Rekkefølgen i ett bilde [JAR 26.4.1]**
1. `LevelExtractor.extract(...)` samler synlige entiteter til `LevelRenderState.entityRenderStates` og tømmer gizmoer fra hovedtråden — [JAR 26.4.1](https://piston-data.mojang.com/v1/objects/c51ee711a01fe08367403248f57ab6be85b372ac/client.jar)
2. Fabric kaller `LevelExtractionEvents.END_EXTRACTION` når `extract` returnerer, altså **etter** at gizmoene er tømt — [LevelExtractorMixin](https://github.com/FabricMC/fabric-api/blob/005c6718f5bbd3ac6214bcee6911586a837ea006/fabric-rendering-v1/src/client/java/net/fabricmc/fabric/mixin/client/rendering/LevelExtractorMixin.java)
3. `LevelRenderer.submitFeatures` sender inn entiteter. Fabric kaller `BEFORE_GIZMOS` rett før `finalizeGizmoCollection()`, deretter `COLLECT_SUBMITS` — [LevelRendererMixin](https://github.com/FabricMC/fabric-api/blob/005c6718f5bbd3ac6214bcee6911586a837ea006/fabric-rendering-v1/src/client/java/net/fabricmc/fabric/mixin/client/rendering/LevelRendererMixin.java)
4. Hovedpass → outline (`executeOutline`) → see-through → always-on-top — [JAR 26.4.1](https://piston-data.mojang.com/v1/objects/c51ee711a01fe08367403248f57ab6be85b372ac/client.jar)
- `Gizmos.addGizmo` kaster `IllegalStateException` hvis ingen `GizmoCollector` er aktiv på tråden. `Minecraft.renderFrame` har render-trådens samler åpen under `GameRenderer.render()`, så `BEFORE_GIZMOS` er et gyldig sted — [JAR 26.4.1](https://piston-data.mojang.com/v1/objects/c51ee711a01fe08367403248f57ab6be85b372ac/client.jar)

**Fallgruven med glød: entiteten må først bli «extracted» [JAR 26.4.1]**
- `LevelExtractor.isEntityVisible` krever både `EntityRenderDispatcher.shouldRender(...)` og at seksjonen er kompilert og synlig (`isSectionCompiledAndVisible`), med mindre entiteten er utenfor byggehøyden. Ellers lages ingen render state, og dermed ingen glød — [JAR 26.4.1](https://piston-data.mojang.com/v1/objects/c51ee711a01fe08367403248f57ab6be85b372ac/client.jar)
- Meteor omgår dette med en `@ModifyExpressionValue` på akkurat det kallet — [LevelExtractorMixin, 26.4.1](https://github.com/MeteorDevelopment/meteor-client/blob/d55aa7ab3a5f44d4d2d150abc4af78d5ae8ffda7/src/main/java/meteordevelopment/meteorclient/mixin/LevelExtractorMixin.java)

**Improved Transparency (OIT)**
- Når den er på, kalles de gjennomsiktige Fabric-hendelsene én gang per OIT-steg. Fabrics egen eksempelkode hopper da over tegningen (`if (context.oitStage() != null) return;`) — [CustomRenderPipeline.java, 26.4.1](https://github.com/FabricMC/fabric-docs/blob/211e8fd83ac66b5a6dc759741cba979da3469ea7/reference/latest/src/client/java/com/example/docs/rendering/CustomRenderPipeline.java)
- `AFTER_RENDER_PASS` kjører etter at hovedpasset er lukket og er stedet for å åpne sitt eget `RenderPass`. Med OIT på tegnes gjennomsiktig geometri etterpå — [LevelRenderEvents.java, 26.4.1](https://github.com/FabricMC/fabric-api/blob/005c6718f5bbd3ac6214bcee6911586a837ea006/fabric-rendering-v1/src/client/java/net/fabricmc/fabric/api/client/rendering/v1/level/LevelRenderEvents.java). Hendelsen kom i november 2026 — [PR #5670](https://github.com/FabricMC/fabric-api/pull/5670)

**Gammelt → nytt**

| Gammel kode | Status i 26.4.1 | Erstatning | Kilde |
|---|---|---|---|
| `RenderSystem.disableDepthTest()`, `enableBlend()`, `setShader()` | Finnes ikke i `RenderSystem` | `.withDepthStencilState(Optional.empty())` og `.withColorTargetState(...)` på pipelinen | [JAR 26.4.1](https://piston-data.mojang.com/v1/objects/c51ee711a01fe08367403248f57ab6be85b372ac/client.jar), [Fabric docs](https://docs.fabricmc.net/develop/rendering/world) |
| `WorldRenderEvents` | Finnes ikke i Fabric API 26.4.1 | `LevelRenderEvents` + `LevelExtractionEvents` | [1.21.11-eksempel](https://github.com/FabricMC/fabric-docs/blob/211e8fd83ac66b5a6dc759741cba979da3469ea7/reference/1.21.11/src/client/java/com/example/docs/rendering/CustomRenderPipeline.java), [26.4.1-eksempel](https://github.com/FabricMC/fabric-docs/blob/211e8fd83ac66b5a6dc759741cba979da3469ea7/reference/latest/src/client/java/com/example/docs/rendering/CustomRenderPipeline.java) |
| `HudRenderCallback` | Fjernet i 26.1 | `HudElementRegistry` | [Fabric for 26.1](https://fabricmc.net/2026/03/14/261.html) |
| `GuiGraphics` | Klassen finnes ikke | `GuiGraphicsExtractor` | [JAR 26.4.1](https://piston-data.mojang.com/v1/objects/c51ee711a01fe08367403248f57ab6be85b372ac/client.jar) |
| `MultiBufferSource`, `OutlineBufferSource`, `Tesselator` | Klassene finnes ikke | `SubmitNodeCollector`, `StagedVertexBuffer`, `Gizmos` | [JAR 26.4.1](https://piston-data.mojang.com/v1/objects/c51ee711a01fe08367403248f57ab6be85b372ac/client.jar) |
| Yarn-navn | Ikke lenger offisielt støttet | Mojangs offisielle navn, spillet er uobfuskert fra 26.1 | [Fabric for 26.1](https://fabricmc.net/2026/03/14/261.html) |

**Klasser som flyttet seg bare mellom 26.2 og 26.4.1** (lest i de tre JAR-ene)

| Klasse | 26.2 | 26.3 | 26.4.1 |
|---|---|---|---|
| `RenderPipeline` | `com.mojang.blaze3d.pipeline` | `com.mojang.renderpearl.api.pipeline` | `com.mojang.blaze3d.pipeline` |
| `DepthStencilState` | `com.mojang.blaze3d.pipeline` | `com.mojang.renderpearl.api.pipeline` | `com.mojang.renderpearl.api.pipeline` |
| `RenderPipelines` | `net.minecraft.client.renderer` | `net.minecraft.client.renderer` | `net.minecraft.client.renderer.pipeline` |
| `Gizmos` | `net.minecraft.gizmos` | `net.minecraft.gizmos` | `net.minecraft.gizmos` |

- Kilder: [26.2](https://piston-data.mojang.com/v1/objects/2dc72797acbc1b63fc16a11c4ac393605f453754/client.jar), [26.3](https://piston-data.mojang.com/v1/objects/e877b6a07acd633fb3bb475002175cec036e7b87/client.jar), [26.4.1](https://piston-data.mojang.com/v1/objects/c51ee711a01fe08367403248f57ab6be85b372ac/client.jar)
- 26.4 bygger de fleste vanilla-pipelines via `RenderPipelines#dynamicPipeline`, og GUI-metoder tar nå `GuiPipeline` — [NeoForge-primer 26.3→26.4](https://docs.neoforged.net/primer/docs/26.4/), [Fabric for 26.4](https://fabricmc.net/2026/12/08/264.html)

### Inferences
- `Gizmos` og `shouldEntityAppearGlowing` er de mest stabile festepunktene. Egne pipelines måtte endre importer i både 26.3 og 26.4.
- Spillere i huler du aldri har sett, er nettopp tilfellet der ren glød svikter, fordi seksjonen gjerne ikke er kompilert. Bokser og HUD som itererer over `level.players()` rammes ikke.
- Å legge til gizmoer i `END_EXTRACTION` vil trolig gi ett bildes forsinkelse. Bruk `BEFORE_GIZMOS`.

### Gaps
- Fabric-bloggen for 26.4 har lite om rendering og viser videre til NeoForge-primeren.
- Dato for endelig fjerning av OpenGL er ikke funnet.

## 4. Hvilke API-navn er riktige i 26.x for en minimal implementasjon?

### Takeaway
Tre byggeklosser dekker behovet: `Minecraft.shouldEntityAppearGlowing` + `EntityRenderState.outlineColor` for silhuett, `Gizmos.cuboid(...).setAlwaysOnTop()` i `LevelRenderEvents.BEFORE_GIZMOS` for bokser, og `HudElementRegistry` + `GuiGraphicsExtractor` for tekst.

### Cited Findings

**A. Glød med egen farge (Meteor, verifisert mot 26.4.1)**

```java
// MinecraftMixin
@ModifyReturnValue(method = "shouldEntityAppearGlowing", at = @At("RETURN"))
private boolean shouldEntityAppearGlowingModifyIsOutline(boolean original, Entity entity)

// EntityRendererMixin: rett etter at vanilla har satt fargen
@Inject(method = "extractRenderState", at = @At(value = "FIELD",
    target = "Lnet/minecraft/client/renderer/entity/state/EntityRenderState;outlineColor:I",
    shift = At.Shift.AFTER, opcode = Opcodes.PUTFIELD))
private void onGetOutlineColor(T entity, S state, float partialTicks, CallbackInfo ci) {
    ... state.outlineColor = color.getPacked();
}

// LevelExtractorMixin: vis også spillere i ubygde seksjoner
@ModifyExpressionValue(method = "isEntityVisible", at = @At(value = "INVOKE",
    target = "Lnet/minecraft/client/renderer/LevelRenderer;isSectionCompiledAndVisible(Lnet/minecraft/core/BlockPos;J)Z"))
```
- Kilder: [MinecraftMixin](https://github.com/MeteorDevelopment/meteor-client/blob/d55aa7ab3a5f44d4d2d150abc4af78d5ae8ffda7/src/main/java/meteordevelopment/meteorclient/mixin/MinecraftMixin.java#L249-L258), [EntityRendererMixin](https://github.com/MeteorDevelopment/meteor-client/blob/d55aa7ab3a5f44d4d2d150abc4af78d5ae8ffda7/src/main/java/meteordevelopment/meteorclient/mixin/EntityRendererMixin.java), [LevelExtractorMixin](https://github.com/MeteorDevelopment/meteor-client/blob/d55aa7ab3a5f44d4d2d150abc4af78d5ae8ffda7/src/main/java/meteordevelopment/meteorclient/mixin/LevelExtractorMixin.java)
- Vanilla setter `outlineColor` til `ARGB.opaque(entity.getTeamColor())` når `shouldEntityAppearGlowing` er sann, ellers 0. Lagfarge er altså standardfargen — [JAR 26.4.1](https://piston-data.mojang.com/v1/objects/c51ee711a01fe08367403248f57ab6be85b372ac/client.jar)
- Enklere fargevariant: inject i `Entity.getTeamColor` i stedet for `extractRenderState` — [light-esp, 26.2](https://github.com/Aksh124/light-esp/blob/49c0813d937d58248df5465e2a72a92749c0067e/src/client/java/lightesp/mixin/EntityMixin.java)

**B. Boks gjennom vegger med gizmoer (ESP-Mod, 26.3, MIT)**

```java
LevelRenderEvents.BEFORE_GIZMOS.register(context -> {
    ...
    try (var collection = context.levelRenderer().collectPerFrameRenderThreadGizmos()) {
        for (Entity entity : mc.level.entitiesForRendering()) {
            ...
            Gizmos.cuboid(entity.getBoundingBox(), GizmoStyle.stroke(entry.color, 2.5f)).setAlwaysOnTop();
```
- Kilde: [HitboxRenderer.java, 26.3](https://github.com/godblessmerica/ESP-Mod/blob/6f478c8204b074f981493ffa247fa2885a728311/src/client/java/com/espmod/client/HitboxRenderer.java)
- Denne varianten interpolerer ikke posisjonen. Vibe (26.4) gjør det:

```java
float partial = context.levelState().worldPartialTicks;
Vec3 offset = player.getPosition(partial).subtract(player.position());
draw(player.getBoundingBox().move(offset), appearance);
```
- Kilde: [EspRenderer.java, 26.4](https://github.com/SkidderClub/Vibe/blob/99253f46ad8b729cdd8827071a108357c412dcb2/fabric/src/main/java/dev/vibe/fabric/render/EspRenderer.java)
- Signaturene finnes uendret i 26.4.1: `Gizmos.cuboid(AABB, GizmoStyle)`, `Gizmos.line(Vec3, Vec3, int[, float])`, `Gizmos.billboardText(String, Vec3, TextGizmo.Style)`, `GizmoStyle.stroke/fill/strokeAndFill`, `GizmoProperties.setAlwaysOnTop()`, `LevelRenderer.collectPerFrameRenderThreadGizmos()`, `LevelRenderState.worldPartialTicks` — [JAR 26.4.1](https://piston-data.mojang.com/v1/objects/c51ee711a01fe08367403248f57ab6be85b372ac/client.jar)

- Kallet til `collectPerFrameRenderThreadGizmos()` er trygt, men trolig overflødig i `BEFORE_GIZMOS`: samleren er allerede åpen, og `TemporaryCollection.close()` setter den forrige tilbake — [JAR 26.4.1](https://piston-data.mojang.com/v1/objects/c51ee711a01fe08367403248f57ab6be85b372ac/client.jar). orangepulse (26.1) klarer seg uten — [PlayerOutline.java](https://github.com/orngcatllc/orangepulse/blob/1fd9eeb080ab61dd40d0c62a7e3747c3b31a8d66/26.1/src/main/java/ru/orngesquad/orangepulse/outline/PlayerOutline.java)

**Alternativ til B: submit-veien (Fabrics egen test, 26.4.1)**
- `LevelRenderEvents.COLLECT_SUBMITS` + `context.submitNodeCollector().submitCustomGeometry(poseStack, RenderTypes.debugFilledBox(), (pose, buffer) -> ...)`. Vanillas debug-pipeline tegner ikke gjennom vegger ([Fabric-guiden](https://docs.fabricmc.net/develop/rendering/world)), så denne holder ikke alene — [LevelRenderEventsTests.java](https://github.com/FabricMC/fabric-api/blob/005c6718f5bbd3ac6214bcee6911586a837ea006/fabric-rendering-v1/src/testmodClient/java/net/fabricmc/fabric/test/rendering/client/LevelRenderEventsTests.java)
- Fabric har også fasen `SubmitRenderPhases.ALWAYS_ON_TOP`, brukt via `submitCustom(...)` — [SubmitRenderPhases.java](https://github.com/FabricMC/fabric-api/blob/005c6718f5bbd3ac6214bcee6911586a837ea006/fabric-rendering-v1/src/client/java/net/fabricmc/fabric/api/client/rendering/v1/SubmitRenderPhases.java)

**C. Egen pipeline uten dybdetest (Fabric-dokumentasjonen, 26.4.1)**

```java
RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
    .withLocation(ExampleMod.id("pipeline/debug_filled_box_through_walls"))
    .withBindGroupLayout(BindGroupLayouts.PROJECTION)
    .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
    .withVertexShader("core/position_color").withFragmentShader("core/position_color")
    .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
    .withPrimitiveTopology(PrimitiveTopology.QUADS)
    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
    .withDepthStencilState(Optional.empty())   // = tegnes gjennom vegger
    .withCull(false).build();
```
- Hele eksempelet (201 linjer, rekkefølgen av kallene er forkortet her) bruker `END_EXTRACTION` → `BEFORE_RENDER_PASS` → `AFTER_TRANSLUCENT_TERRAIN` → `AFTER_RENDER_PASS`, og krever en mixin på `GameRenderer#close` for opprydding — [CustomRenderPipeline.java](https://github.com/FabricMC/fabric-docs/blob/211e8fd83ac66b5a6dc759741cba979da3469ea7/reference/latest/src/client/java/com/example/docs/rendering/CustomRenderPipeline.java), [guide](https://docs.fabricmc.net/develop/rendering/world)
- Meteor bruker i stedet `new DepthStencilState(CompareOp.ALWAYS_PASS, false)` — [MeteorRenderPipelines.java, 26.4.1](https://github.com/MeteorDevelopment/meteor-client/blob/d55aa7ab3a5f44d4d2d150abc4af78d5ae8ffda7/src/main/java/meteordevelopment/meteorclient/renderer/MeteorRenderPipelines.java)
- Wurst pakker dybdeløse pipelines i en `RenderType` med `RenderSetup.nonOitBuilder(...)` — [WurstRenderLayers.java, 26.4](https://github.com/Wurst-Imperium/Wurst7/blob/3fc9e15dd83ac1cd32e7511dc831d9578f1ce249/src/main/java/net/wurstclient/WurstRenderLayers.java)

**D. HUD-lag (26.4.1)**
- `HudElementRegistry.addLast(Identifier, HudElement)`, der `HudElement` har én metode: `void extractRenderState(GuiGraphicsExtractor graphics)` — [HudElement.java](https://github.com/FabricMC/fabric-api/blob/005c6718f5bbd3ac6214bcee6911586a837ea006/fabric-rendering-v1/src/client/java/net/fabricmc/fabric/api/client/rendering/v1/hud/HudElement.java), [HudElementRegistry.java](https://github.com/FabricMC/fabric-api/blob/005c6718f5bbd3ac6214bcee6911586a837ea006/fabric-rendering-v1/src/client/java/net/fabricmc/fabric/api/client/rendering/v1/hud/HudElementRegistry.java)
- `GuiGraphicsExtractor` har `text(...)`, `centeredText(...)`, `fill(...)`, `pose()` (`Matrix3x2fStack`) og `partialTicks()` — [JAR 26.4.1](https://piston-data.mojang.com/v1/objects/c51ee711a01fe08367403248f57ab6be85b372ac/client.jar)
- `GameRenderer.projectPointToScreen(Vec3)` er offentlig og gir normaliserte koordinater, men sjekker ikke om punktet er bak kameraet — [JAR 26.4.1](https://piston-data.mojang.com/v1/objects/c51ee711a01fe08367403248f57ab6be85b372ac/client.jar)
- Meteor forkaster punkter med `w <= 0` — [NametagUtils.java, 26.4.1](https://github.com/MeteorDevelopment/meteor-client/blob/d55aa7ab3a5f44d4d2d150abc4af78d5ae8ffda7/src/main/java/meteordevelopment/meteorclient/utils/render/NametagUtils.java). LiquidBounce har en egen variant som gir riktig retning også bak kameraet, nyttig for piler — [WorldToScreen.kt, 26.3](https://github.com/CCBlueX/LiquidBounce/blob/d7ec989112e9fb3c3a1e76f24a2af6c7de13a89a/src/main/kotlin/net/ccbluex/liquidbounce/utils/render/WorldToScreen.kt)

### Inferences
- **Anbefalt minste oppsett:** A for silhuett, D for navn/helse/avstand/piler, og B som valgbar boksmodus. C trengs bare hvis B ikke strekker til.
- **Renere variant av B:** ESP-Mod og Vibe leser verden direkte i `BEFORE_GIZMOS`, som hører til submit-fasen. Fabric ber om at tegnehendelser bruker render states i stedet for verden. Ta derfor et øyeblikksbilde (boks, farge, navn) i `END_EXTRACTION`, og tegn det i `BEFORE_GIZMOS`. Det tåler bedre at Mojang flytter tegningen til en egen tråd.
- For shaderbrukere: tilby 2D-boks (D) som reserve og slå av glød, på grunn av Iris #3556 og #3297.
- `Entity.isCurrentlyGlowing` (brukt av ESP-Mod) virker også, men endrer en delt spillmetode. `shouldEntityAppearGlowing` er smalere og er den Sodium spør etter.

### Gaps
- Utdragene er ikke kompilert av meg. B er lest på 26.3 og 26.4, og jeg har bare bekreftet at signaturene finnes i 26.4.1.

## 5. Hvordan håndteres interpolasjon, avstand, vennefarger, helse/rustning og sist kjente posisjon?

### Takeaway
Alle de tre klientene interpolerer med `xOld/yOld/zOld` og partial ticks. Vennefarge overstyrer andre farger. Meteors LogoutSpots husker bare spillere som **logger ut**. Jeg fant ingen kode som husker spillere som bare forlater sporingsrekkevidden, så det må bygges selv.

### Cited Findings

**Interpolasjon**
- Vanilla gjør `Mth.lerp(partialTicks, entity.xOld, entity.getX())` for x, y og z i `EntityRenderer.extractRenderState` — [JAR 26.4.1](https://piston-data.mojang.com/v1/objects/c51ee711a01fe08367403248f57ab6be85b372ac/client.jar)
- Wurst bruker samme formel, men returnerer rå posisjon for fjernede entiteter fordi de gamle verdiene da ikke oppdateres — [EntityUtils.java, 26.4](https://github.com/Wurst-Imperium/Wurst7/blob/3fc9e15dd83ac1cd32e7511dc831d9578f1ce249/src/main/java/net/wurstclient/util/EntityUtils.java#L107-L140)
- LiquidBounce returnerer rå posisjon når `tickCount == 0`, altså for nylig dukkede entiteter — [EntityExtensions.kt, 26.3](https://github.com/CCBlueX/LiquidBounce/blob/d7ec989112e9fb3c3a1e76f24a2af6c7de13a89a/src/main/kotlin/net/ccbluex/liquidbounce/utils/entity/EntityExtensions.kt#L457)

**Avstandsgrenser**
- Vanilla tegner en entitet bare når avstanden er under `boks-størrelse × 64 × viewScale`. `viewScale` er `clamp(renderdistanse/8, 1, 2.5) × entity distance` — [JAR 26.4.1](https://piston-data.mojang.com/v1/objects/c51ee711a01fe08367403248f57ab6be85b372ac/client.jar)
- LiquidBounce: `MaximumDistance` standard 128 blokker, 1–512 — [ModuleESP.kt, 26.3](https://github.com/CCBlueX/LiquidBounce/blob/d7ec989112e9fb3c3a1e76f24a2af6c7de13a89a/src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules/render/esp/ModuleESP.kt)
- Meteor begrenser ESP til renderdistansen og toner ut entiteter som er *nær* kameraet (standard 3 blokker) — [ESP.java, 26.4.1](https://github.com/MeteorDevelopment/meteor-client/blob/d55aa7ab3a5f44d4d2d150abc4af78d5ae8ffda7/src/main/java/meteordevelopment/meteorclient/systems/modules/render/ESP.java)
- Wurst har ingen horisontal grense i PlayerESP. Den ignorerer bare høydeforskjeller over 1 000 000 blokker — [PlayerEspHack.java, 26.4](https://github.com/Wurst-Imperium/Wurst7/blob/3fc9e15dd83ac1cd32e7511dc831d9578f1ce249/src/main/java/net/wurstclient/hacks/PlayerEspHack.java)

**Farger**
- Wurst: venner er blå, andre går fra rød (nær) til grønn (langt unna, skala 20 blokker) — [PlayerEspHack.java, 26.4](https://github.com/Wurst-Imperium/Wurst7/blob/3fc9e15dd83ac1cd32e7511dc831d9578f1ce249/src/main/java/net/wurstclient/hacks/PlayerEspHack.java)
- Meteor: vennefarge først, deretter eventuell lagfarge fra visningsnavnet, så standardfarge — [PlayerUtils.java, 26.4.1](https://github.com/MeteorDevelopment/meteor-client/blob/d55aa7ab3a5f44d4d2d150abc4af78d5ae8ffda7/src/main/java/meteordevelopment/meteorclient/utils/player/PlayerUtils.java#L50-L60)
- LiquidBounce prioriterer: skadet (rød) → usynlig → venn → merkelapp → valgt fargemodus (avstand, helse, statisk, regnbue) — [ModuleESP.kt, 26.3](https://github.com/CCBlueX/LiquidBounce/blob/d7ec989112e9fb3c3a1e76f24a2af6c7de13a89a/src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules/render/esp/ModuleESP.kt)

**Helse, rustning og annen info**
- LiquidBounce leser helse fra scoreboard når det finnes, ellers `getHealth()` — [EntityExtensions.kt, 26.3](https://github.com/CCBlueX/LiquidBounce/blob/d7ec989112e9fb3c3a1e76f24a2af6c7de13a89a/src/main/kotlin/net/ccbluex/liquidbounce/utils/entity/EntityExtensions.kt#L757). Navnelappen kan vise avstand, ping, helse, absorpsjon og spillmodus — [NametagTextFormatter.kt](https://github.com/CCBlueX/LiquidBounce/blob/d7ec989112e9fb3c3a1e76f24a2af6c7de13a89a/src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules/render/nametags/NametagTextFormatter.kt)
- Meteors navnelapper har valg for helse, spillmodus, avstand, ping, gjenstander, holdbarhet og fortryllelser — [Nametags.java, 26.4.1](https://github.com/MeteorDevelopment/meteor-client/blob/d55aa7ab3a5f44d4d2d150abc4af78d5ae8ffda7/src/main/java/meteordevelopment/meteorclient/systems/modules/render/Nametags.java)
- Wurst HealthTags legger helsetallet til navnet med farge: ≤5 mørkerød, ≤10 gull, ≤15 gul, ellers grønn — [HealthTagsHack.java, 26.4](https://github.com/Wurst-Imperium/Wurst7/blob/3fc9e15dd83ac1cd32e7511dc831d9578f1ce249/src/main/java/net/wurstclient/hacks/HealthTagsHack.java)

**Sist kjente posisjon**
- Meteor LogoutSpots tar et øyeblikksbilde av spillerne omtrent hvert 10. tick. Når noen forsvinner fra spillerlisten, lagres posisjon, navn og helse, og det tegnes en boks — [LogoutSpots.java, 26.4.1](https://github.com/MeteorDevelopment/meteor-client/blob/d55aa7ab3a5f44d4d2d150abc4af78d5ae8ffda7/src/main/java/meteordevelopment/meteorclient/systems/modules/render/LogoutSpots.java)
- Meteors Notifier kan melde i chat når en spiller forlater synsrekkevidden, men tegner ingen markør — [Notifier.java, 26.4.1](https://github.com/MeteorDevelopment/meteor-client/blob/d55aa7ab3a5f44d4d2d150abc4af78d5ae8ffda7/src/main/java/meteordevelopment/meteorclient/systems/modules/misc/Notifier.java)
- Merket fjernes når samme UUID dukker opp igjen, og alle tømmes ved bytte av dimensjon — [samme fil](https://github.com/MeteorDevelopment/meteor-client/blob/d55aa7ab3a5f44d4d2d150abc4af78d5ae8ffda7/src/main/java/meteordevelopment/meteorclient/systems/modules/render/LogoutSpots.java)

### Inferences
- En vanlig spillerboks gir størrelse ca. 1, altså en vanilla-grense på rundt 64–160 blokker ved 100 % «Entity Distance». Glød og andre modellbaserte metoder stopper der, mens bokser og HUD følger alt serveren sender.
- **Forslag til «spøkelse» for spillere ute av rekkevidde:** hold et `Map<UUID, Snapshot(pos, tid, dimensjon, helse)>`, oppdater det hvert tick fra `level.players()`, og tegn en falmende boks når UUID-en er borte fra verden, men fortsatt i spillerlisten. Gi oppføringene utløpstid og tøm ved dimensjonsbytte. Det er samme mønster som LogoutSpots med ett annet vilkår.
- Vis alderen på et spøkelse («12 s siden»), slik at det ikke forveksles med en levende posisjon.

### Gaps
- Jeg søkte ikke uttømmende etter «forlot rekkevidden»-funksjoner i alle klienter og tillegg. Slike kan finnes.
- Serverens faktiske sporingsrekkevidde er ikke undersøkt her.
