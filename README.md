# NIM – Die verlorenen Mondfunken

**Version 0.6.0 – Eine echte Freundschaft**

Native Android-App in Java mit eigener Canvas-Spielengine. Keine WebView, kein Server, keine Konten, keine KI-API, keine Internetberechtigung. Sämtliche Grafiken und Klänge sind im Projekt enthalten bzw. werden lokal gezeichnet. Android 6.0 (API 23) oder neuer; Querformat.

## APK mit GitHub Actions erstellen – ohne Android Studio

1. ZIP vollständig entpacken. Das bestehende GitHub-Repository `NIM2` öffnen; es ist kein neues Repository erforderlich. Die alten Projektdateien durch die neuen ersetzen (Dateien am selben Pfad überschreiben).
2. In das entpackte Projektverzeichnis wechseln. **Die Inhalte**, nicht den übergeordneten Ordner und nicht die ZIP, über `Add file → Upload files` hochladen. Im Repository-Hauptverzeichnis müssen `app/`, `tests/`, `build.gradle`, `settings.gradle`, `gradle.properties` und `README.md` liegen.
3. Besonders wichtig: Der Workflow muss unter **`.github/workflows/android.yml`** liegen. Beim Browser-Upload werden versteckte Verzeichnisse manchmal nicht übernommen. Auch einen alten Workflow aktualisieren. Wenn die Datei fehlt: `Add file → Create new file`, exakt `.github/workflows/android.yml` als Dateinamen eintragen, Inhalt der Workflow-Datei einfügen und committen. Eine separat bereitgestellte Kopie der Datei kann dazu genutzt werden.
4. Auf `Actions` wechseln, `NIM Android APK` auswählen, gegebenenfalls Workflows aktivieren und `Run workflow` anklicken. Ein Push auf `main` oder `master` startet den Build ebenfalls.
5. Nach erfolgreichem Build den Workflow-Lauf öffnen. Unter `Artifacts` das Paket `NIM-Android-0.6.0` laden. Das Artifact ist eine ZIP; darin liegt `NIM-0.6.0-debug.apk`.
6. Die APK auf das Android-Gerät übertragen, öffnen und gegebenenfalls die Installation aus dieser Quelle erlauben.

Der Workflow installiert Gradle 8.10.2, JDK 17 und Android SDK 35. Android Gradle Plugin 8.8.2. Kein Gradle-Wrapper nötig: Der Runner stellt Gradle explizit bereit. GitHub Actions benötigt Netzwerkzugriff für den Build; die installierte App nicht.

## Steuerung

- Links/rechts: Pfeile links unten; Sprung: Pfeil rechts unten.
- Lichtsymbol: situationsabhängige Interaktion (Melodie vorspielen, Schatten drehen, Lumi-Licht halten).
- Pilzkonzert: drei Pilze antippen oder die drei farbigen Symboltasten verwenden. Die vier Symbole am Rätsel zeigen die Melodie; Lichtsymbol spielt sie zusätzlich vor.
- Schattenrätsel: die beiden Drehpfeile bedienen, bis Vogelschatten und Vorlage übereinstimmen.
- Waldwesen: in die Nähe laufen und das Lichtsymbol gedrückt halten, bis alle drei Funken leuchten.
- Nach einem gelösten Rätsel rechts durch das Tor gehen. Ohne gelöstes Rätsel bleibt es gesperrt.
- Pause oben rechts; dort Musik, Rätsel zurücksetzen oder Hauptmenü. Die App speichert gelöste Rätsel und den aktuellen Abschnitt automatisch. Beim Fortsetzen beginnt der Abschnitt am sicheren Startpunkt. Ungelöste Teilschritte werden nach einem Prozessneustart nicht gespeichert.
- Optional externe Tastatur: A/D oder Pfeile, Leertaste/W zum Springen, E für Licht, 1–3 Pilztöne, Q Schatten zurückdrehen, Esc Pause.

## Eine echte Freundschaft

Bleib zum Beispiel nach dem Start kurz bei der ersten Blüte stehen. Springe abseits eines Rätsels und beobachte Lumi nach der Landung. Beim Pilzkonzert kann ein falscher Ton eine kleine Trostszene auslösen. Die freiwilligen Momente lassen sich jederzeit unterbrechen und vergeben keine Funken.

- In Abschnitt 3 kannst du auch den Freund selbst gedrückt halten. Jede volle Stufe bleibt bis zum Zurücksetzen oder Verlassen erhalten.
- In Abschnitt 4 nimmst du den Samen auf, pflanzt ihn, holst Wasser und gehst zurück zur Pflanzstelle. Benutze am Boden die Lichttaste oder tippe das Ziel an.
- In Abschnitt 5 bleibst du bei jedem der drei Glühwürmchen stehen. Bringe sie gemeinsam zur Laterne und betätige die Lichttaste.
- Kleine Bücher lassen sich in der Nähe am Boden antippen oder mit dem Licht entdecken. Im Märchenbuch kannst du freigeschaltete Orte besuchen. Ein bestätigtes neues Spiel löscht den Fortschritt und die Erinnerungen.

## Projekt

Die Paket-ID bleibt `de.olivermaass.nim`. Der Speicher `nim_save_v1` verwendet weiterhin `mask`, `room`, `memories`, `hasSave` und `audio`. VersionCode 6. Die Java-Klasse Friendship verwaltet freiwillige Momente, PuzzleState die fünf Aufgaben, MemoryBook das Buch, SceneLayout die Geometrie und LivingForest die Pflanzen und Mooswesen. NimView verbindet sie mit Android Canvas, Eingabe, Klang und Speicherung. MainActivity steuert den Lebenszyklus.

Siehe CHANGELOG.md, ART-NOTES.md und TESTPLAN.md. DESIGN-MASTERPROMPT.md beschreibt die langfristige Vision. Spielbar ist die erste Welt mit fünf Abschnitten und Finale. Der Build braucht keine externen Dienste zur Laufzeit.

## Updates und Signatur

Standardmäßig erzeugt GitHub eine Debug-APK. Der temporäre Debug-Schlüssel kann sich zwischen Builds ändern; dann kann Android die neue APK nicht über die alte installieren. Eine Deinstallation löscht den lokalen Spielstand.

Für dauerhafte Update-Kompatibilität unterstützt der Workflow optional einen **eigenen, dauerhaft gesicherten Test-Keystore**. Vor dem ersten APK-Build können unter Repository `Settings → Secrets and variables → Actions` vier Secrets angelegt werden: `NIM_KEYSTORE_BASE64` (Base64 des eigenen Keystores, ohne Zeilenumbrüche), `NIM_KEYSTORE_PASSWORD`, `NIM_KEY_ALIAS`, `NIM_KEY_PASSWORD`. Der Schlüssel wird auf dem Runner temporär geschrieben und entfernt. Ohne diese Secrets funktioniert der erste Debug-Build weiterhin. Niemals den privaten Schlüssel ins Repository hochladen. Für spätere Veröffentlichung einen gesonderten Release-Signaturprozess einrichten.
