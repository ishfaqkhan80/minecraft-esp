# Minecraft spillersporing og ESP

Minecraft Java Edition 26.4.1 (utgitt 17. desember 2026) med Fabric. Research utført 26. desember 2026.

## Kort svar

**En ESP kan bare vise det serveren sender.** Ingen forskningsartikkel, AI-metode eller mod jeg fant, kommer utenom det. Den beste metoden er derfor å bruke *alle* datakildene serveren gir, og å regne godt på dem:

| Situasjon | Beste metode |
|---|---|
| **Du styrer serveren** | BlueMap 5.31, eller en egen servermod. Da får du alle spillere, også i andre dimensjoner |
| **Andres server, der det er lov** | Klientmod som kombinerer nær-ESP, locator bar og beregnet avstand. Den er bygget: [Spillersporing](../spillersporing/README.md) |

Jeg fant ingen åpen mod som samler nær-ESP, beregnet avstand, «sist sett»-område og piler. Søket var grundig på GitHub og Modrinth og tynt på CurseForge. Lukkede og betalte klienter er ikke undersøkt.

## Hva klienten får vite

Lest ut av koden til 26.4.1.

| Kilde | Rekkevidde | Nøyaktighet |
|---|---|---|
| **Entitet** | Vanilla: 160 blokker med standardoppsett. Paper: 128 | Eksakt, også gjennom vegger |
| **Locator bar, nær** | Inntil 332 blokker når forbindelsen opprettes | Blokk eller chunk |
| **Locator bar, fjern** | Resten av dimensjonen | Bare retning. Ny vinkel sendes etter 0,5° endring |
| **Spillerlisten** | Alle påloggede | Navn, ingen posisjon |

- Locator bar er på som standard, men serveren kan slå den av ([wiki](https://minecraft.wiki/w/Locator_Bar)).
- Sniking, usynlighet, hode og utskåret gresskar skjuler spilleren i locator bar. Som entitet sendes snikende og usynlige spillere likevel.
- Jeg fant ingen vanlig kanal som viser posisjonen til spillere i andre dimensjoner.

## Hva andre har bygget

- **Nær-ESP:** [Meteor](https://github.com/MeteorDevelopment/meteor-client) og [Wurst](https://github.com/Wurst-Imperium/Wurst7) støtter 26.4.1. [LiquidBounce](https://github.com/CCBlueX/LiquidBounce) er på 26.3.
- **Lang avstand:** Minst 14 prosjekter beregner posisjon ut fra retning. De tre beste:
  - [OfflineClient](https://github.com/Jelly-Pudding/OfflineClient) (MIT) har best beregning, men sier selv at den bare gjelder spillere som står stille.
  - [locator-triangulate](https://github.com/Un1q32/locator-triangulate) (GPL-3.0) har best visning på skjermen.
  - [Combatant Client](https://github.com/pivosos2007/combatant-client) (GPL-3.0) slår sammen flest kilder.
- Ingen av prosjektene oppgir målt nøyaktighet, og jeg fant ingen åpen kode som håndterer spillere i bevegelse godt.

## Hva forskningen sier

- **Grensen er data, ikke tegning.** [OpenConflict](https://www.ieee-security.org/TC/SP2011/PAPERS/2011/paper032.pdf) (IEEE S&P 2011) og [BlackMirror](https://lifeasageek.github.io/papers/seonghyun-blackmirror.pdf) (CCS 2020) løser wallhack ved å holde data tilbake fra klienten.
- **AI ser ikke gjennom vegger.** Den beste modellen jeg fant for å gjette skjulte motstandere fra video, traff med rundt 50 % F1 fordelt på 23 kartområder i Counter-Strike 2 ([X-Ego-CS](https://arxiv.org/abs/2510.19150), preprint).
- **Avstand krever at du beveger deg på tvers.** Er målet i bevegelse, må du også endre kurs ([Ristic og Arulampalam, 2026](https://arxiv.org/abs/2605.02120), preprint).
- **At det ikke kommer en ny vinkel, er også informasjon** ([Ruuskanen og Cervin, 2022](https://arxiv.org/abs/2209.14081), preprint). Modden bruker dette.
- **Minecraft:** Jeg fant ingen fagfellevurdert artikkel om ESP eller spillersporing i Minecraft.

Ingen artikler er lest ord for ord. Notatene viser hvor mye som er lest av hver.

## Slik virker modden

1. **Nær:** spillets egen glød gir silhuett gjennom vegger, også i huler klienten ikke har tegnet ennå. Navn, helse og avstand ligger i et skjermlag.
2. **Fjern:** et filter holder 320 hypoteser om avstand og bevegelse samtidig: i ro, jevn gange, svinger og raskt. Hver ny vinkel og hver stille periode endrer hvilke som er sannsynlige.
3. **Usikkerhet:** posisjonen vises først når den er rimelig sikker, og alltid med `±`. Ellers vises bare retningen.
4. **Mistet kontakt:** «sist sett» med et område som vokser.

### Målt nøyaktighet i simulering

Feil i blokker (median) for en spiller langt unna. 200 kjøringer per rad, med andre tilfeldige tall enn dem filteret ble justert mot. Du går eller flyr på tvers og snur etter 60 % av tiden.

| Spilleren | Avstand | Din fart og tid | Modden | To siktelinjer |
|---|---|---|---|---|
| Står stille | 1000 | Sprint, 60 s | **1,4** | 2,7 |
| Står stille | 5000 | Sprint, 120 s | **2,3** | 6,1 |
| Går rett fram | 1000 | Sprint, 60 s | **2,6** | 512 |
| Går rett fram | 3000 | Sprint, 120 s | **6,8** | 1433 |
| Stopper og går | 1000 | Sprint, 60 s | **26** | 277 |
| Stopper og går | 3000 | 30 blokker/s, 60 s | **10** | 264 |
| Svinger hele tiden | 1000 | Sprint, 60 s | **226** | 419 |

- Spilleren var innenfor den oppgitte `±`-radiusen i 77–100 % av kjøringene. Målet er 80 %.
- «To siktelinjer» er min egen forenklede utgave av metoden de fleste andre modsene bruker, ikke koden deres.
- **Spillere som svinger mye, er fortsatt vanskelige.** Da viser modden et stort område eller bare retningen.
- Enkelte kjøringer bommer mye også når spilleren går rett fram: i de dårligste 5 % var feilen 151 blokker eller mer i radene med sprint.
- Simuleringen dekker ikke elytra, portaler, teleportering eller ujevn nettforsinkelse hos den andre spilleren.
- Beregningen bruker 3,5 ms CPU per spillsteg (50 ms) med 100 spillere langt unna.

## Egen server: full sporing

- **[BlueMap](https://modrinth.com/project/bluemap) 5.31** støtter 26.4.1, oppdaterer omtrent hvert sekund og tar med andre dimensjoner. Kartet er åpent for alle med adressen til du begrenser det.
- **JourneyMap** med «Expanded Radar» på serveren viser alle i samme dimensjon.
- **Xaero's Minimap** har `everyoneTracksEveryone`, men jeg har ikke bekreftet hvor innstillingen ligger i dagens versjon.
- **Egen servermod** gir full kontroll. Anslått datamengde er 8 kB/s per mottaker for 50 spillere. Den er ikke bygget.

## Hva som stopper ESP

- Kortere sporingsavstand, avslått locator bar, eller plugins som [RaycastedAntiESP](https://github.com/Cubicake/RaycastedAntiESP), som ikke sender skjulte spillere. Da har ingen ESP noe å vise.
- Papers anti-xray skjuler blokker, ikke spillere.

## Regler og risiko

- **Bruk på andres servere kan gi utestengelse.** Hypixel oppgir at minikart ikke er tillatt, og [DonutSMP](https://donutsmp.wiki/client-integrity-checks) forbyr ESP og radar og kontrollerer klienten. Modden prøver ikke å skjule seg.
- **Ikke last ned ferdige juksklienter fra ukjente kilder.** Falske utgaver av Meteor og Wurst skal ha spredt skadevaren WeedHack i 2026 ([The Hacker News](https://thehackernews.com/2026/08/weedhack-malware-spreads-via-fake.html), bare sett i søketreff).

## Hva som ikke er dekket

- **Reddit** blokkerte både søk og lesing. Jeg vet derfor ikke hva som sies der.
- SpigotMC og Mojangs tilbakemeldingsside var bare synlige som søkeutdrag. PaperMC-forumet og AI-forumer ga ingen relevante treff.
- Modden er ikke prøvd på en server med ekte spillere og nettforsinkelse, på Paper, eller sammen med Sodium og Iris. En åpen feilmelding sier at glød kan gi svart skjerm med shaderpakker ([Iris #3556](https://github.com/IrisShaders/Iris/issues/3556)). Da kan gløden slås av med **H**.

## Notater med alle kilder

- [Protokoll og datakilder](<../research_notes/Minecraft spillersporing og ESP/protokoll_og_datakilder.md>)
- [Implementasjoner og rendering](<../research_notes/Minecraft spillersporing og ESP/implementasjoner_og_rendering.md>)
- [Langdistanse-prosjekter](<../research_notes/Minecraft spillersporing og ESP/langdistanse_prosjekter.md>)
- [Algoritmer og forumer](<../research_notes/Minecraft spillersporing og ESP/algoritmer_og_forumer.md>)
- [Forskning og community](<../research_notes/Minecraft spillersporing og ESP/forskning_og_community.md>)
- [Serverside og mottiltak](<../research_notes/Minecraft spillersporing og ESP/serverside_og_mottiltak.md>)
