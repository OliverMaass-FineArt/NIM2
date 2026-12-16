# NIM – Die verlorenen Mondfunken

**Version 0.5.0 – Die Magie des Entdeckens (spielbarer Vertical Slice)**

Native Android-App in Java mit eigener Canvas-Spielengine. Keine WebView, kein Server, keine Konten, keine KI-API, keine Internetberechtigung. Sämtliche Grafiken und Klänge sind im Projekt enthalten bzw. werden lokal gezeichnet. Android 6.0 (API 23) oder neuer; Querformat.

## APK mit GitHub Actions erstellen – ohne Android Studio

1. ZIP vollständig entpacken. Das bestehende GitHub-Repository `NIM2` öffnen; es ist kein neues Repository erforderlich. Die alten Projektdateien durch die neuen ersetzen (Dateien am selben Pfad überschreiben).
2. In das entpackte Projektverzeichnis wechseln. **Die Inhalte**, nicht den übergeordneten Ordner und nicht die ZIP, über `Add file → Upload files` hochladen. Im Repository-Hauptverzeichnis müssen `app/`, `tests/`, `build.gradle`, `settings.gradle`, `gradle.properties` und `README.md` liegen.
3. Besonders wichtig: Der Workflow muss unter **`.github/workflows/android.yml`** liegen. Beim Browser-Upload werden versteckte Verzeichnisse manchmal nicht übernommen. Wenn die Datei fehlt: `Add file → Create new file`, exakt `.github/workflows/android.yml` als Dateinamen eintragen, Inhalt der Workflow-Datei einfügen und committen. Eine separat bereitgestellte Kopie der Datei kann dazu genutzt werden.
4. Auf `Actions` wechseln, `NIM Android APK` auswählen, gegebenenfalls Workflows aktivieren und `Run workflow` anklicken. Ein Push auf `main` oder `master` startet den Build ebenfalls.
5. Nach erfolgreichem Build den Workflow-Lauf öffnen. Unter `Artifacts` das Paket `NIM-Android-0.5.0` laden. Das Artifact ist eine ZIP; darin liegt `NIM-0.5.0-debug.apk`.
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

## Neu in 0.5.0 – Die Magie des Entdeckens

- Fünf statt drei Pflichtabschnitte. „Ein winziger Samen“: Samen aufnehmen, in die Erde legen, Wasser an der Quelle holen, zum Samen zurückbringen; ein leuchtender Baum wächst. Lumi zeigt jeweils das nächste Ziel. Lichtsymbol oder Ziel antippen, während NIM in Reichweite am Boden ist.
- „Verirrte Glühwürmchen“: NIM bleibt ruhig bei jedem der drei Glühwürmchen stehen, bis es Vertrauen fasst und Lumi folgt. Danach mit allen drei Lichtern zur Laterne gehen und das Lichtsymbol antippen. Kein Zeitdruck.
- Fünf optionale Erinnerungen: in der Nähe eines kleinen Buchsymbols das Lichtsymbol drücken oder das Buch antippen. Sie werden getrennt gespeichert und schalten weder Tore noch Mondfunken frei. Im Hauptmenü öffnet „Märchenbuch“ die Erinnerungen; Tipp auf einen freigeschalteten Abschnitt ermöglicht einen erneuten Besuch. Ein neues Abenteuer setzt auch das Märchenbuch zurück.
- Alte Spielstände mit drei Mondfunken bleiben gültig; ein früherer abgeschlossener Spielstand setzt beim vierten Abschnitt fort. Paket-ID, Speicher-ID und Signaturkonfiguration bleiben unverändert. Unvollständige Rätsel werden beim erneuten Betreten zurückgesetzt.
- Zwei farblich bearbeitete Varianten der vorhandenen Waldillustrationen; neue Puzzleobjekte und Animationen werden mit Canvas gerendert. Keine zwei vollständig neuen gemalten Landschaften.
- Tests: 26 bestehende Rätsel-, 674 Layout-, 24.114 Umgebungssimulations- und 211 neue Regelprüfungen erfolgreich (wiederholte Prüfbedingungen, keine gleich große Zahl unabhängiger Testfälle). Java-Syntaxprüfung für zehn Dateien. Android-Build und Gerätetest weiterhin ausstehend.

## Neu in 0.4.0 – Der lebendige Flüsterwald

- Sechs interaktive Lichtblumen pro Abschnitt: öffnen sich bei Nähe und Licht, reagieren auf Berührung, verstreuen kleine Pollen und schließen sich wieder. Blütenfarben variieren je nach Schauplatz.
- Zwei optionale Mooswesen pro Abschnitt: wandern, hüpfen, blinzeln, weichen bei rascher Annäherung zurück und fassen Vertrauen, wenn NIM ruhig bleibt. Antippen löst einen kleinen Gruß aus.
- Lumi erkundet nach einer kurzen Ruhepause Pflanzen oder kreist um NIM. Die Rätselvorführung und Lichtaktion haben Vorrang. NIM wiegt sich in diesen Momenten sanft.
- Eigener leiser Begrüßungsklang bei optionalen Berührungen außerhalb ungelöster Rätsel. Die Lautstärkeeinstellung gilt weiterhin.
- Optionale Begegnungen haben keinen Einfluss auf Mondfunken, Tore, Fortschritt oder Spielstände. Die bisherige Spielstand-ID und Android-Paket-ID bleiben erhalten.
- Kleine Korrektur: Am gesperrten Tor wird NIM bei Bodenkontakt wieder auf der richtigen Bodenhöhe positioniert.

## Inhalt dieser Version

- Animierter Märchenauftakt mit dem niesenden Mond, überspringbar.
- Fünf zusammenhängende Waldabschnitte und ein Finale.
- Drei separate illustrierte Waldschauplätze (Pilzwald, Ruinenlichtung, Wasserfalllichtung), bewegte Vordergrundsilhouetten mit Parallax-Effekt, Mondlicht, Nebel, Glühwürmchen und Leuchtpartikel. Die Bodenlinie der Bilder ist auf die gemeinsame Physik-Kurve angepasst.
- NIM mit freigestellter illustrierter Figur, separat bewegten Füßen, weich ein- und ausblendender Laufanimation, Sprung-/Landeverformung, Blinzeln, Atembewegung und Ruhepose. Das Waldwesen hebt sich mit steigender Zuversicht hinter dem Felsen hervor.
- Lumi reagiert lokal auf Bewegung, Stillstand, Rätselnähe und Lichtaktion; leuchtende Bewegungsspur, Gesichtsausdruck und Blinzeln. Kein LLM.
- Fünf unterschiedliche Rätselgeschichten, Fortschrittsprüfung, Rücksetzfunktion, visuelle Hinweise und automatische erste Melodie-Demonstration in Rätselnähe; das Schattenrätsel hat ein mondsteinartiges Medaillon.
- Originale synthetisierte Hintergrundmusik und Ton-/Funken-/Gruß-Effekte; vollständig im Paket enthalten.
- Keine Werbung, Käufe, Registrierung, Ranglisten, Gewalt oder Zeitdruck.

Nicht enthalten: die vier späteren Welten, ein vollständiger 21-Level-Umfang, komplexe Lichtphysik, adaptive Mehrspurmusik, englische Übersetzung, umfassende Barrierefreiheit oder ein Play-Store-Release. Die erste Waldwelt ist eine technische und gestalterische Basis, nicht das vollständige Spiel des Masterprompts. Version 0.4 nutzt KI-generierte und bearbeitete Illustrationen, getrennte PNG-Sprites und native Canvas-Effekte. Der erste Wald und die Ruinenlichtung sind eigenständige Illustrationen; die Wasserfalllichtung ist eine digitale Montage aus mehreren Bildbestandteilen. Kein vollständig mehrschichtiger gemalter Hintergrund; Figurenanimationen bestehen aus Sprite-Transformationen und einzelnen Blink-Frames, nicht aus kompletten handgezeichneten Animationssequenzen. Die ursprünglichen drei Rätselregeln und die Speicher-ID bleiben unverändert; die Fortschrittsmaske ist auf fünf Abschnitte erweitert.

## Struktur

- `MainActivity.java`: Android-Lebenszyklus und Vollbild.
- `NimView.java`: Canvas-Rendering, Eingabe, Kamera, Bewegung, Interaktion, Audio und lokale Speicherung.
- `PuzzleState.java`: Android-unabhängige Regeln für Rätsel und Fortschritt.
- `LivingForest.java`: unabhängige Simulation optionaler Begegnungen.
- `SceneLayout.java`: gemeinsame Geometrie für Touch-Bedienung und Bodenkurve.
- `tests/PuzzleStateTest.java`, `tests/SceneLayoutTest.java`: ausführbare Tests ohne Android SDK.
- `app/src/main/res/raw`: eigene Musik und Soundeffekte.
- `DESIGN-MASTERPROMPT.md`: langfristige Vision; kein Nachweis implementierter Features.

## Tests und Grenzen

Die reinen Java-Regeltests wurden erneut ausgeführt (26 Prüfungen bestanden); die neue Layout-Testklasse prüft zusätzlich 674 Bedingungen für Hitboxen und Bodenkurve. Zusätzlich prüft LivingForestTest 24.114 Bedingungen (inklusive wiederholter Zustandsgrenzen über simulierte Frames, nicht 24.114 separate Testfälle). Acht Java-Dateien wurden syntaktisch geparst, alle 14 Bilddateien auf Lesbarkeit geprüft und die YAML-Datei geparst. Keine Android-Typprüfung oder APK-Kompilierung in dieser Umgebung. Der Android-APK-Build und ein Test auf einem echten Gerät wurden in der Erstellungsumgebung nicht durchgeführt, da das Android SDK und Gradle fehlen. GitHub Actions führt die Regel-, Layout- und Begegnungstests, den Android-Build und Lint aus. Siehe `TESTPLAN.md` für den Gerätetest.

## Updates und Signatur

Standardmäßig erzeugt GitHub eine Debug-APK. Der temporäre Debug-Schlüssel kann sich zwischen Builds ändern; dann kann Android die neue APK nicht über die alte installieren. Eine Deinstallation löscht den lokalen Spielstand.

Für dauerhafte Update-Kompatibilität unterstützt der Workflow optional einen **eigenen, dauerhaft gesicherten Test-Keystore**. Vor dem ersten APK-Build können unter Repository `Settings → Secrets and variables → Actions` vier Secrets angelegt werden: `NIM_KEYSTORE_BASE64` (Base64 des eigenen Keystores, ohne Zeilenumbrüche), `NIM_KEYSTORE_PASSWORD`, `NIM_KEY_ALIAS`, `NIM_KEY_PASSWORD`. Der Schlüssel wird auf dem Runner temporär geschrieben und entfernt. Ohne diese Secrets funktioniert der erste Debug-Build weiterhin. Niemals den privaten Schlüssel ins Repository hochladen. Für spätere Veröffentlichung einen gesonderten Release-Signaturprozess einrichten.
