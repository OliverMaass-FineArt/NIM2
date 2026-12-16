# Grafikupdate 0.4.0 – Drei Schauplätze

- `forest.jpg`: überarbeiteter vorhandener Pilzwald.
- `ruins.jpg`: neu erzeugte, eigenständige Illustration der Ruinenlichtung.
- `waterfall.jpg`: Montage aus dem gespiegelten Wald und einem UI-freien Ausschnitt einer separaten Wasserfallillustration. Keine fest eingebrannten Spielfiguren oder Bedienelemente.
- Die Bodenhöhe aller drei Bilder wurde spaltenweise an die gemeinsame Physik-Kurve angepasst. Laufweg und Rätselpositionen bleiben erhalten.
- Alle 3 Hintergründe: 1920 × 720, JPEG; je 5,27 MiB bei ARGB_8888-Dekodierung (zusammen ca. 15,8 MiB), exklusive Sprites und Canvas.
- NIM und Waldwesen: neue lokale Blink-Sprites aus den vorhandenen Figuren; weichere Bewegungsübergänge und veränderliche Körperhaltung. Keine vollwertige Skelett- oder vollständige Frame-by-Frame-Animation.
- Lumi: dynamische Spur, Blinzeln, weiche Lichtaura. Waldwesen: mit Fortschritt aus der Deckung hervortreten. Schattenrätsel: mondsteinartiges Medaillon. Neue Rätselhinweise ohne Zwang zum Lesen.
- HUD bleibt kompakt, äußere Bedienelemente und zugehörige Touch-Zonen rücken gemeinsam an den Rand bei breiten Displays.
- Illustrationen sind KI-generiert bzw. bearbeitet. Alle Ressourcen sind im Paket enthalten. Die separate Waldwelten-Vorschau zeigt echte Hintergrunddateien, keinen Android-Screenshot.

## Grenzen

Die Bilddateien sind statische Hauptillustrationen mit separat gezeichnetem Nebel, Licht, Vordergrund und Figuren. Eine echte, vollständig getrennte gemalte Parallax-Landschaft sowie fließend animierte Wasserfälle sind noch nicht umgesetzt. Die Passung von Füßen, Boden, Licht und Bild muss auf dem Gerät bewertet werden.

## 0.4: Lebendiger Wald
Die vorhandenen illustrierten Hintergründe und Figurenassets bleiben unverändert. Kleine Lichtblumen und Mooswesen werden als native Canvas-Formen mit weichen Farbverläufen, bewegten Blatt-Ohren, Licht und Partikeln gezeichnet. Die großformatige handgemalte Charakter-/Hintergrundästhetik bleibt bestehen. Keine neuen handgemalten Sprite-Sequenzen.

## 0.5: Neue Rätselgeschichten
Zwei neu abgestimmte Farbvarianten der vorhandenen Hintergrunddateien (`seed_grove.jpg`, `firefly_grove.jpg`), unveränderte Bodenkurve. Keine neuen handgemalten Landschaften. Samen, Wasser, wachsender Baum, Glühwürmchen, Laterne und Erinnerungsbuch sind separat gezeichnete und animierte Canvas-Objekte. Fünf Hintergrundbitmaps benötigen bei 1920 × 720 ARGB_8888 etwa 26,4 MiB, zusätzlich zu anderen Ressourcen. Geräteperformance bleibt zu prüfen.
