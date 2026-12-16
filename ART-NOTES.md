# Bild und Klang · 0.6.0

NIM, Schal, beide Körperbilder, Füße, Waldwesen, Stein, Pilze und die ersten drei Landschaften stammen aus dem übergebenen Projekt. Die Originalfigur nim.png bleibt als Referenz enthalten. Die Ansicht nutzt nim_body.png oder nim_blink.png mit zwei separaten Füßen. Beide Körperbilder haben dieselbe Unterkante. Ein gemeinsames 24 × 24-Verformungsgitter bewegt die Ohrspitzen unterschiedlich stark. Der Blick folgt der Höhe von Lumi und NIM dreht sich im Stand zu ihr. Das ist eine Sprite-Animation mit interpolierten Bewegungen.

## Gemalte Ebenen

- forest.jpg, ruins.jpg und waterfall.jpg bleiben bei 1920 × 720. Die Wasserfallmontage erhält bewegte Strähnen und Gischt. Drei Zeichen über dem Freund und der Lichtknopf zeigen das Halten. Der Freund hebt sich aus der Deckung und blinzelt bei einem Vertrauensschritt.
- seed_grove.jpg und firefly_grove.jpg sind zwei neu KI-illustrierte Panoramen nach der vorhandenen Waldreferenz. Die Hälften des neuen Bildbogens wurden getrennt exportiert (1448 × 541). Ein 9 × 4-Gitter legt die helle Wegkante auf die zehn Stützstellen von SceneLayout.ground. Nur die Landschaft wird angepasst. Fußpunkte, Sprungphysik und Welt-Trefferzonen verwenden dieselbe Bodenkurve.
- arch.png, fern.png, lantern.png und sapling.png sind einzeln exportierte transparente Motive eines neuen KI-illustrierten Bogens. Der Farn bewegt sich mit dem 1,22-Fachen der Kamera. Tor und Laterne wechseln die Beleuchtung mit der Lösung, der Baum wächst und erscheint im Finale wieder.
- Die fünf decodierten Landschaften belegen rechnerisch rund 21,8 MiB bei vier Bytes pro Pixel. Sprites und GPU-Speicher kommen hinzu. Die Farbverläufe der Lichtquellen werden pro Farbton wiederverwendet. Landschaften bleiben überwiegend statisch, die Nebel-, Licht- und Vordergrundebenen bewegen sich getrennt.

## Musik

Vier selbst synthetisierte, kurze Mono-WAVs mit 22.050 Hz ergänzen die sechs vorhandenen Aufnahmen. echo antwortet auf den Sprung, peek auf das Wiederauftauchen, petals begleitet die Blüte und nestle die Nähe nach einem falschen Ton. Stimmen und Hintergrundmusik respektieren die lokale Toneinstellung und die Pause. Kein Streaming.
