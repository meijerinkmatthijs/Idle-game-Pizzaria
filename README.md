# Pizza & Döner Empire

Een kleine idle game voor **Android** en **iOS**, gemaakt met Kotlin en Compose
Multiplatform. Dezelfde code en dezelfde interface worden op beide platformen
gebruikt.

> **Status:** speelbaar prototype. Er zijn nog geen automatische tests.

## De pagina's

| Tab              | Wat het doet                                                                 |
| ---------------- | ---------------------------------------------------------------------------- |
| **Keuken**       | Tik om gerechten te koken en koop keukenstations die daarna vanzelf koken.    |
| **Serveren**     | Verkoop de gerechten op de toonbank voor geld. Dit is de enige inkomstenbron. |
| **Onderzoek**    | Investeer geld om nieuwe stations en bonussen vrij te spelen.                |
| **Filiaal**      | Reset je huidige run voor een permanente productievermenigvuldiger.          |
| **Statistieken** | Een overzicht van je geld, productie, onderzoek en stations.                 |

Het spelverloop is kort samen te vatten:

**koken → serveren → geld verdienen → stations kopen → onderzoek doen →
een filiaal openen → opnieuw beginnen met een multiplier.**

Een paar basisregels:

- Alleen de **pizzaoven** is aan het begin beschikbaar. Andere stations moet je
  eerst vrijspelen met onderzoek.
- Elk **50e station van hetzelfde type** verdubbelt de productie van dat type.
- **Ober** heeft vijf niveaus. Elk niveau verkoopt automatisch 20% van nieuw
  gekookte gerechten; op niveau 5 wordt alles automatisch verkocht.
- **Onderzoek verdwijnt** als je een filiaal opent. Je levenslange statistieken
  en de filiaalmultiplier blijven bewaard.
- Je verdient ook geld terwijl de app dicht is, tot maximaal **8 uur**.

## Project starten

### Wat je nodig hebt

- **JDK 17 of nieuwer** (JDK 21 aanbevolen).
- **Android SDK** via Android Studio, of `ANDROID_HOME` ingesteld.
- **macOS met Xcode 16 of nieuwer** voor de iOS-versie.
- Internet bij de eerste build, zodat Gradle de dependencies kan downloaden.

### Android

Open de projectmap in Android Studio en start de `androidApp`-configuratie, of
gebruik de terminal:

```bash
./gradlew :androidApp:assembleDebug
```

De APK komt in `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.

### iOS

```bash
open iosApp/iosApp.xcodeproj
```

Kies het `iosApp`-schema en een iPhone-simulator, en druk op Run. Voor een echt
toestel vul je je Apple Team ID in `iosApp/Configuration/Config.xcconfig` in en
kies je een eigen bundle identifier.

## Projectstructuur

```text
.
├── shared/     # alle gamecode en schermen (gedeeld door Android en iOS)
├── androidApp/ # Android-startpunt
└── iosApp/     # iOS-startpunt en Xcode-project
```

De belangrijkste bestanden in `shared/src/commonMain/kotlin/com/example/idlegame/`:

| Bestand            | Functie                                                   |
| ------------------ | --------------------------------------------------------- |
| `Game.kt`          | Alle spelregels, getallen en berekeningen.                |
| `App.kt`           | De app zelf: game-loop, opslaan, tabs en dialogen.        |
| `save.kt`          | Voortgang opslaan, laden en offline-inkomsten berekenen.  |
| `GamePage.kt`      | Gedeelde layout voor alle pagina's.                       |
| `KitchenScreen.kt` | De Keuken-pagina.                                         |
| `ServeScreen.kt`   | De Serveren-pagina.                                       |
| `ResearchScreen.kt`| De Onderzoek-pagina.                                      |
| `BranchScreen.kt`  | De Filiaal-pagina.                                        |
| `StatsScreen.kt`   | De Statistieken-pagina.                                   |

## Hoe de code werkt

De code scheidt de **spelregels** van de **schermen**.

1. **`Game.kt` bevat de regels.** `GameState` is één momentopname van het hele
   restaurant: geld, gerechten, stations, onderzoek en filiaalniveau. Functies
   zoals `tap()`, `buyStation()` en `fundResearch()` veranderen niets direct,
   maar geven een **nieuwe** `GameState` terug. Daardoor weet Compose dat het
   scherm opnieuw getekend moet worden.
2. **De schermbestanden tekenen alleen de interface.** Elk scherm krijgt de
   huidige `GameState` en een callback zoals `onGameChange`. Als de speler op
   een knop drukt, roept het scherm een spelfunctie aan en stuurt het resultaat
   terug naar `App.kt`.
3. **`App.kt` verbindt alles.** Het laadt de save, houdt de huidige state bij,
   laat de game elke 100 ms opschieten, slaat elke 2 seconden op en toont de
   gekozen tab en eventuele dialogen.
4. **`save.kt` bewaart de voortgang** lokaal op het toestel en berekent wat je
   hebt verdiend terwijl de app dicht was.
5. **`GamePage.kt` zorgt voor dezelfde titel, padding en scrollbaarheid** op
   elke pagina.

Een handige leesvolgorde is: `Game.kt` → één schermbestand → `App.kt` →
`save.kt`.

## Privacy

- Geen login, geen analytics en geen internettoestemming.
- Je voortgang staat alleen op je eigen toestel.
- De opgeslagen voortgang is niet versleuteld. Bij een singleplayer-game is dat
  bewust, maar iemand met toegang tot het toestel kan de voortgang aanpassen.

## Licentie

Dit project valt onder de MIT-licentie. Zie `LICENSE` voor de volledige tekst.
