# Schweizerle Patches für Morphe

Mit **Studio** kannst du das Aussehen von Beeper 4.64.0 anpassen. Das Projekt ist unabhängig von Beeper und Morphe. Die Oberfläche des Editors ist auf Deutsch.

Öffne in Beeper **Einstellungen → Schweizerle patches** unter „Labs“. Alle sechs Vorlagen findest du unter **Looks**. Oben wechselst du zwischen Postfach und Chat. Unten kannst du über die fünf Tabs mehrere Bereiche desselben Entwurfs anpassen.

Die gebogenen Pfeile nehmen einen Bearbeitungsschritt zurück oder wiederholen ihn. Der halb gefüllte Kreis wechselt zwischen dem aktiven Look („Vorher“) und dem Entwurf. Mit **Übernehmen** speicherst du alle Änderungen gemeinsam. Beeper baut die Ansicht neu auf, der App-Prozess läuft weiter. Mit der Android-Zurück-Geste kannst du einen Entwurf auch verwerfen.

| Welle | Spur | Linse |
| --- | --- | --- |
| ![Weiche Lichtwellen](docs/design/studio/welle.png) | ![Verbundene Profilbilder](docs/design/studio/spur-astral.png) | ![Zeilen mit Glaslinse](docs/design/studio/linse.png) |
| **Seide** | **Fokus** | **Ambient** |
| ![Leicht getönte Zeilen](docs/design/studio/seide.png) | ![Lichtstreifen bei ungelesenen Chats](docs/design/studio/fokus.png) | ![Weiche Farbflächen](docs/design/studio/ambient.png) |

Die Vorschau verwendet Beispieldaten und greift in Beeper auf die Grund- und Akzentfarbe des Themes zu. Mit dem Symbol oben im Studio wechselt die Vorschau zwischen Hell und Dunkel. Farben, Avatare und Abstände in Beeper hängen auch vom gewählten Beeper-Theme ab.

## In Morphe patchen

1. Öffne im [Morphe Manager](https://github.com/MorpheApp/morphe-manager/blob/main/docs/patch-sources.md) die **Patch-Quellen**. Wähle **+ → Remote** und füge `github.com/Schweitzerle/schweizerle-studio` ein. Neue Versionen holt Morphe dann selbst. Danach patchst du Beeper neu, damit sie in der App ankommen. Eine einzelne `.mpp`-Datei fügst du über **+ → Lokal** hinzu. Aktiviere nur eine der beiden Quellen.
2. Wähle als Eingabe die unveränderte **Beeper 4.64.0** im Format **APKM**. Die acht empfohlenen Schweizerle-Patches sind vorausgewählt.
3. Für eine zweite Installation neben Beeper zusätzlich **Clone app** aus den Morphe-Patches und **Rename permission group** aus diesem Bundle aktivieren. **Change app name** ist optional und verwendet standardmäßig „Beeper Liquid“.
4. Zum Aktualisieren eines vorhandenen Klons müssen Paketname und Android-Signaturschlüssel passen. Ein in Morphe Desktop signierter Klon kann einen anderen Schlüssel als der Manager auf dem Handy haben. Bei Konflikten den bestehenden Klon installiert lassen. Die Bundle-Signatur ist unabhängig von der Android-App-Signatur.

## Eigenen Look erstellen

- **Motive** bietet für Postfach und Chat getrennte Hintergründe. Opal legt bewegte Lichtbänder über einen dunklen Grund. Opal, Fjord und Düne teilen sich die Motivdeckkraft. Fjord und Düne bieten zusätzlich Papierkörnung. Die Bewegung läuft im Chat und respektiert deaktivierte Android-Animationen. Für die Motive und transparenten Leisten wird Android 13 oder höher benötigt.
- **Liste** bietet neun Zeilenstile. Welle legt zwei versetzte Lichtbögen unter jede Nachrichtenvorschau. Spur verbindet die Profilbilder mit zwei geschwungenen Lichtfäden, Linse fasst sie mit einer Glaskante ein. Seide hebt alle Zeilen leicht an, Fokus nur die ungelesenen. Ambient lässt die Farbe hinter dem Bild auslaufen. Linien und Glas haben feine Trennlinien, Beeper zeigt die Originalzeilen.
- **Kopfzeile im Postfach** findest du unter **Liste** und **Layout → Leisten**, wenn transparente Flächen aktiv sind. Bei „Kontakt“ folgen die Farben den sichtbaren Zeilen. Im Chat reicht das Kontaktbild oder Motiv bis an den oberen Rand. Die Kopfleiste übernimmt dort keinen Postfachverlauf.
- **Blasen** steuert Material, Deckkraft und die Farbe gesendeter Nachrichten. Unter **Datum & Antwort** wählst du die Datumskapsel und das Zeichen beim Antworten. Explizite Blasenfarben in Beeper können die Vorgaben überschreiben.
- **Layout → Menüs** zeigt Beepers Einstellungen und ein geöffnetes Dropdown zusammen. „Liste“ übernimmt den Zeilenstil mit den Farben des Beeper-Themes. Für unabhängige Kacheln gibt es Seide und Karten, für Dropdowns Opal und Astral. Mit „Beeper“ lässt sich pro Bereich die bisherige Darstellung wählen. Die Akzentstärke gilt für beide.
- **Layout → Leisten** steuert Transparenz, Kopfzeile und Eckenradien.
- **Favoriten** speichert drei Entwürfe auf dem Gerät. Laden ersetzt den aktuellen Entwurf. Du erreichst die Favoriten über das Lesezeichen in der Kopfzeile.

### Das Kontaktbild als Hintergrund

Unter **Motive → Chat → Profilbild** stehen Unschärfe und Intensität gleich unter der Auswahl. Helligkeit und Sättigung folgen darunter. Bei deaktiviertem Hintergrund wähle **Profilbild als Chat-Hintergrund**. Unter **Blasen** führt der obere Knopf ebenfalls direkt zu den Reglern. Die übrigen Einstellungen bleiben erhalten.

Das Studio zeigt das gezeichnete Profilbild von Mila. Im Chat nutzt der Patch das Bild im Chatkopf und sucht lokal im Avatar-Cache nach einer höher aufgelösten Version. Bei einem fehlenden Treffer bleibt nur der kleine Ausschnitt aus dem Chatkopf. Je stärker die Unschärfe, desto mehr Farbe aus den Randbereichen fließt ein. Prisma steuert nur die Blasen. Für Lichtbänder im Hintergrund wähle ausdrücklich Opal.

| Fast scharf | 55 % Unschärfe | Weicher Farbverlauf |
| --- | --- | --- |
| ![Ein Prozent](docs/design/studio/sharp.png) | ![55 Prozent](docs/design/studio/moreblur.png) | ![100 Prozent](docs/design/studio/blur.png) |

**Sanfte Bewegung** schaltet auch die Lichtreflexe beim Scrollen und den kurzen Lichtimpuls bei einer neuen Nachricht am aktuellen Ende des Chats. Der Impuls reagiert auf einen neuen Zeitstempel und kann auch bei eigenen Nachrichten erscheinen.

### Glas im Chat

Wenn dein Look deckende Flächen nutzt oder der Chat-Hintergrund abgeschaltet ist, tippe auf **Blasen → Opal und Prisma testen**. Der Entwurf aktiviert das Motiv, sanfte Bewegung, Glas und Prisma. Die vorhandenen Regler für Deckkraft und die Auswahl der Listenansicht bleiben erhalten. Einmal **Rückgängig** stellt den vorherigen Entwurf wieder her.

Für die manuelle Anpassung öffne **Blasen → Glas**. Ab Android 13 gibt es drei Varianten. **Klar** behält den bisherigen feinen Glanz. **Satin** streut das Licht über eine matte, leicht gekörnte Fläche. **Prisma** simuliert die Brechung einer virtuellen Lichtquelle an der Glaskante. Die Mitte bleibt unter heller Schrift abgedunkelt. Die Lichtberechnung verwendet keine Chatbilder oder Nachrichtentexte.

Mit **Licht und Tiefe** steuerst du die Stärke der Beleuchtung unabhängig von der Deckkraft. Bestehende Glaseinstellungen starten mit Prisma bei 68 %. Unter **Sanfte Bewegung** kannst du die langsame Bewegung anhalten. Die Kontur der einzelnen Blase bleibt beim Lesen ruhig.

| Satin | Prisma | Opal |
| --- | --- | --- |
| ![Mattes Glas](docs/design/studio/satin.png) | ![Lichtkanten und Tiefe](docs/design/studio/sprechblasen.png) | ![Opal im Chat](docs/design/studio/opal.png) |

Fjord, Düne und Opal benötigen kein Profilbild.

### Dynamische Kopfzeile

Wähle **Liste → Kopfzeile → Kontakt**. Der linke Farbton kommt vom ersten sichtbaren Chat mit lokalem Bild, der rechte vom nächsten. Je weiter die oberste Zeile nach oben verschwindet, desto mehr übernimmt die nächste. Angeheftete Gruppen, Platzhalter und unsichtbare Zeilen liefern keine Farben. Die Vorschau wechselt beim Antippen zwischen drei Beispielkontakten.

- **Nebel** verwendet einen ruhigen Verlauf aus den Themefarben. **Welle** ist der bisherige „Verlauf“. Bestehende Einstellungen bleiben erhalten.
- **Lichtstärke** und **Reichweite** steuern bei Kontakt, Nebel und Welle die Intensität und die Ausdehnung über die Liste.
- **Deckend** und **Frei** bieten eine geschlossene oder schwebende Leiste. **Klar** zeigt das Motiv ohne zusätzliche Kopfzeilenebene.
- Unter **Liste → Material** sind die Zeilenform und der Rahmen frei kombinierbar. Der Sofortbildrahmen liegt hinter dem unveränderten Beeper-Avatar. Bei Papier erscheinen Falten und Klebestreifen, bei Filz eine Naht. Neon zeichnet Leiterbahnen, Astral goldene Sterne und Umlaufbahnen.
- Schalte unter **Kopfzeile** den Schalter **Material der Liste** aus, um oben ein eigenes Dekor mit separater Stärke zu wählen. Mit **Pur** bleiben die ausgewählten Farben ohne Dekor.

| Sofortbild | Papier | Filz |
| --- | --- | --- |
| ![Sofortbild](docs/design/studio/foto.png) | ![Papier](docs/design/studio/papier.png) | ![Filz](docs/design/studio/filz.png) |
| **Neon** | **Astral** | **Kombiniert** |
| ![Neon](docs/design/studio/neon.png) | ![Astral](docs/design/studio/astral.png) | ![Neon und Astral](docs/design/studio/independent.png) |

### Farben im Postfach

Unter **Liste → Zeilen → Profilfarben** bestimmst du, wie stark die Farben des Kontaktbilds in die Zeile einfließen. Bei 0 % bleibt die Themefarbe, bei 100 % bestimmen die Bildfarben den Verlauf. Der Startwert beträgt 85 %. **Leuchtkraft** regelt die Stärke der Flächen und Lichtkanten. Die Einstellung „Beeper“ lässt die Zeilen im Original.

Der Patch wählt zwei Farbtöne aus lokal vorhandenen Profilbildern aus. Auch gelesene Chats übernehmen die Farben. Ungelesene Chats leuchten stärker, stummgeschaltete behalten die Helligkeit gelesener Chats. Fehlt das Bild, bleibt die Themefarbe. Die Vorschau verwendet die Farben ihrer Beispielbilder.

Wenn transparente Flächen aktiv sind, bleibt die Ebene für Wischaktionen in Ruhe durchsichtig. So reicht der Verlauf bis in die ersten Chats. Beim Wischen verwendet Beeper weiterhin die jeweilige Aktionsfarbe.

## Stile vergleichen

Unter **Liste** kannst du durch Zeilenstile, Materialien, Kopfzeilen und das separate Dekor wischen. Tippe auf eine Miniatur, um den Stil im Entwurf zu sehen. Die große Vorschau kombiniert ihn mit deinen anderen Einstellungen. **Alle** öffnet die Gesamtansicht, **Kompakt** führt zurück zur Auswahl. Die Pfeile machen Änderungen rückgängig oder wiederholen sie. Erst **Übernehmen** speichert den Entwurf.

| Karussell | Alle Materialien |
| --- | --- |
| ![Ausgewähltes Material und Regler](docs/design/studio/karussell.png) | ![Alle acht Miniaturen](docs/design/studio/alle-materialien.png) |

## Beepers Einstellungen an die Chatliste anpassen

Wähle **Layout → Menüs → Beeper-Einstellungen → Liste** und tippe auf **Übernehmen**. Bei „Spur“ verbinden jetzt zwei geschwungene Lichtfäden die Symbole. Mit Astral leuchten kleine Sterne an den Übergängen. Ist bereits ein anderer Kachelstil gespeichert, bleibt er bis zur Auswahl von „Liste“ aktiv.

[Beispiel mit Spur und Astral](docs/design/studio/spur-astral.png) · [Vorschau der Einstellungen](docs/design/studio/einstellungen-liste.png)

## Bewegung und Menüs

**Liste → Material** bietet bei Astral, Sakura und Riff den Schalter **Partikel bewegen** unter der Materialstärke. Wische zum Testen durch die Vorschau. Die Dichte regelt die Anzahl. Bei 0 % Fingerkraft bleibt nur die Eigenbewegung. Die kleinen Sterne an den Umlaufbahnen bleiben als festes Detail sichtbar. Deaktivierte Systemanimationen schalten die Bewegung aus. Bei unabhängigem Kopfzeilendekor erscheinen dieselben Regler auch unter **Liste → Kopfzeile**, wenn dort ein bewegtes Material ausgewählt ist.

| Sakura | Riff |
| --- | --- |
| ![Kirschblüten](docs/design/studio/sakura.png) | ![Luftblasen](docs/design/studio/reef.png) |

| Seide und Opal | Karten und Astral |
| --- | --- |
| ![Sanfte Einstellungen](docs/design/studio/seide-opal.png) | ![Karten mit Sternenmenü](docs/design/studio/karten-astral.png) |

Die Vorschau verwendet Beispieldaten. Der Patch gestaltet Beepers gemeinsame Einstellungskacheln und Material-Dropdowns. Eigene Popups einzelner Funktionen und Android-Systemmenüs können anders aussehen.

## Lokal bauen und prüfen

- Mit eingerichtetem JDK, Android SDK und Morphe-Abhängigkeiten erzeugt `./gradlew buildAndroid` die Datei `patches/build/libs/patches-*.mpp`. Die Patches sind auf Beeper **4.64.0** abgestimmt. Andere Versionen sind ungeprüft.
- `tools/preview.sh` prüft die Einstellungen und baut `build/preview/studio.apk` aus demselben Menücode. Die separate Demo hat keine Netzwerkberechtigung und braucht kein Beeper-Konto. Sie verwendet einen lokalen Android-Debugschlüssel, JDK 17 oder neuer, SDK 36 und Build Tools 36.0.0.
- Für einen Testklon neben der Original-App mit Morphe Desktop zusätzlich „Clone app“ aus dem offiziellen Bundle sowie „Rename permission group“ und „Change app name“ aus diesem Bundle wählen. Der Klon heißt „Beeper Liquid“. Für ein Update des Klons denselben Signaturschlüssel behalten. Die [Release-Anleitung](docs/RELEASE.md) beschreibt die Signatur und die Einrichtung einer eigenen Quelle.

## Enthaltene Patches

<!-- PATCHES_START EXPANDED -->
> **Schweizerle Patches v1.1.0** · 10 Patches

<details open>
<summary>📦 Beeper&nbsp;&nbsp;•&nbsp;&nbsp;10 Patches</summary>
<br>

**Paket** `com.beeper.android`

**Unterstützte Versionen**

| 4.64.0 |
| :---: |

| Patch | Beschreibung | Optionen |
|----------|----------------|-----------|
| Avatar backdrop | Choose a local illustrated landscape or the blurred chat picture. Adjust grain, light and motion in settings. |  |
| Change app name | Changes the name shown in the launcher, so a patched clone can be told apart from the original. | • App name |
| Chat list glass | Inbox materials, interactive particles, preference tiles and dropdown menus. |  |
| Chat moments | A date capsule that carries the light of the hour while you scroll, a horizon above new messages, and a glass sign that grows while you pull a message to reply. |  |
| Glass bubbles | Choose the tint and opacity of outgoing bubbles. Explicit bubble colors in Beeper take precedence. |  |
| Messenger badge | Turns the messenger logo at the corner of each avatar into frosted glass, or hides it. The style is set in the patch settings. |  |
| Patch settings | Adds a "Schweizerle patches" entry to the settings of the app. |  |
| Rename permission group | Renames the permission group of the app so a clone can be installed next to the original. Enable it together with "Clone app". |  |
| Scale corner radius | Makes the corners of bubbles, cards, fields and buttons rounder or sharper. The amount is set in the patch settings. |  |
| Translucent surfaces | Makes bubbles, fields and cards see-through so the chat background shines through, like glass without the blur. The opacity is set in the patch settings. |  |

</details>

<details open>
<summary>📦 BeReal&nbsp;&nbsp;•&nbsp;&nbsp;2 Patches</summary>
<br>

**Paket** `com.bereal.ft`

**Unterstützte Versionen**

| 3.98.0 |
| :---: |

| Patch | Beschreibung | Optionen |
|----------|----------------|-----------|
| Change app name | Changes the name shown in the launcher, so a patched clone can be told apart from the original. | • App name |
| Rename permission group | Renames the permission group of the app so a clone can be installed next to the original. Enable it together with "Clone app". |  |

</details>

<!-- PATCHES_END -->

## Lizenz

[GNU General Public License v3.0](LICENSE) · [Hinweise](NOTICE)
