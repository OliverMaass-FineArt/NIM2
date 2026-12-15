# NIM – Die verlorenen Mondfunken

**Version 0.1.0 – Flüsterwald (spielbarer Vertical Slice)**

Native Android-App in Java mit eigener Canvas-Spielengine. Keine WebView, kein Server, keine Konten, keine KI-API, keine Internetberechtigung. Sämtliche Grafiken und Klänge sind im Projekt enthalten bzw. werden lokal gezeichnet. Android 6.0 (API 23) oder neuer; Querformat.

## APK mit GitHub Actions erstellen – ohne Android Studio

1. ZIP vollständig entpacken. In GitHub ein neues Repository erstellen, z. B. `NIM`. Falls gefragt, README initialisieren.
2. In das entpackte Projektverzeichnis wechseln. **Die Inhalte**, nicht den übergeordneten Ordner und nicht die ZIP, über `Add file → Upload files` hochladen. Im Repository-Hauptverzeichnis müssen `app/`, `tests/`, `build.gradle`, `settings.gradle`, `gradle.properties` und `README.md` liegen.
3. Besonders wichtig: Der Workflow muss unter **`.github/workflows/android.yml`** liegen. Beim Browser-Upload werden versteckte Verzeichnisse manchmal nicht übernommen. Wenn die Datei fehlt: `Add file → Create new file`, exakt `.github/workflows/android.yml` als Dateinamen eintragen, Inhalt der Workflow-Datei einfügen und committen. Eine separat bereitgestellte Kopie der Datei kann dazu genutzt werden.
4. Auf `Actions` wechseln, `NIM Android APK` auswählen, gegebenenfalls Workflows aktivieren und `Run workflow` anklicken. Ein Push auf `main` oder `master` startet den Build ebenfalls.
5. Nach erfolgreichem Build den Workflow-Lauf öffnen. Unter `Artifacts` das Paket `NIM-Android-0.1.0` laden. Das Artifact ist eine ZIP; darin liegt `NIM-0.1.0-debug.apk`.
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

## Inhalt dieser Version

- Animierter Märchenauftakt mit dem niesenden Mond, überspringbar.
- Drei zusammenhängende Waldabschnitte und ein Finale.
- Organische Silhouetten, Parallax-Ebenen, Mondlicht, bewegliche Pflanzen, Glühwürmchen, Leuchtpartikel.
- NIM mit Laufbewegung, Ohrenanimation, Blinzeln und Ruhepose.
- Lumi reagiert lokal auf Bewegung, Stillstand, Rätselnähe und Lichtaktion. Kein LLM.
- Drei unterschiedliche Rätselmechaniken, Fortschrittsprüfung, Rücksetzfunktion, visuelle Hinweise.
- Originale synthetisierte Hintergrundmusik und Ton-/Funken-Effekte; vollständig im Paket enthalten.
- Keine Werbung, Käufe, Registrierung, Ranglisten, Gewalt oder Zeitdruck.

Nicht enthalten: die vier späteren Welten, ein vollständiger 21-Level-Umfang, komplexe Lichtphysik, adaptive Mehrspurmusik, englische Übersetzung, umfassende Barrierefreiheit oder ein Play-Store-Release. Die erste Waldwelt ist eine technische und gestalterische Basis, nicht das vollständige Spiel des Masterprompts. Die Grafiken entstehen mit Code, nicht als handgemalte Assets. Es gibt keinen importierten Altstand; dies ist eine eigenständige Neuentwicklung.

## Struktur

- `MainActivity.java`: Android-Lebenszyklus und Vollbild.
- `NimView.java`: Canvas-Rendering, Eingabe, Kamera, Bewegung, Interaktion, Audio und lokale Speicherung.
- `PuzzleState.java`: Android-unabhängige Regeln für Rätsel und Fortschritt.
- `tests/PuzzleStateTest.java`: ausführbare Tests ohne Android SDK.
- `app/src/main/res/raw`: eigene Musik und Soundeffekte.
- `DESIGN-MASTERPROMPT.md`: langfristige Vision; kein Nachweis implementierter Features.

## Tests und Grenzen

Die reinen Java-Regeltests wurden ausgeführt (26 Prüfungen bestanden). Der Android-APK-Build und ein Test auf einem echten Gerät wurden in der Erstellungsumgebung nicht durchgeführt, da das Android SDK und Gradle fehlen. GitHub Actions führt die Regeltests, den Android-Build und Lint aus. Siehe `TESTPLAN.md` für den Gerätetest.

## Updates und Signatur

Standardmäßig erzeugt GitHub eine Debug-APK. Der temporäre Debug-Schlüssel kann sich zwischen Builds ändern; dann kann Android die neue APK nicht über die alte installieren. Eine Deinstallation löscht den lokalen Spielstand.

Für dauerhafte Update-Kompatibilität unterstützt der Workflow optional einen **eigenen, dauerhaft gesicherten Test-Keystore**. Vor dem ersten APK-Build können unter Repository `Settings → Secrets and variables → Actions` vier Secrets angelegt werden: `NIM_KEYSTORE_BASE64` (Base64 des eigenen Keystores, ohne Zeilenumbrüche), `NIM_KEYSTORE_PASSWORD`, `NIM_KEY_ALIAS`, `NIM_KEY_PASSWORD`. Der Schlüssel wird auf dem Runner temporär geschrieben und entfernt. Ohne diese Secrets funktioniert der erste Debug-Build weiterhin. Niemals den privaten Schlüssel ins Repository hochladen. Für spätere Veröffentlichung einen gesonderten Release-Signaturprozess einrichten.
