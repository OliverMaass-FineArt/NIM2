# Gerätetest – NIM 0.5.0

Die folgenden Punkte sind manuelle Abnahmetests, noch nicht als bestanden bestätigt.

| Test | Erwartung |
|---|---|
| Start auf Android 6+ / Android 15+ | Querformat, Menü, keine Internetanforderung |
| Intro | Mond niest, fünf Funken fallen; Tap überspringt |
| Bewegung | Beide Richtungen, Sprung, gleichzeitige Touch-Eingaben, Loslassen stoppt |
| Erstes Tor ohne Lösung | Passage bleibt gesperrt, Hinweis erscheint |
| Pilzfolge 1–3–2–1 | Exakt ein Funke; falsche Folge gibt keinen Funken |
| Vorspielen und Musik aus | Visuelle Symbole bleiben verständlich |
| Schatten | Drehung in beide Richtungen; Freigabe nur bei passender Orientierung |
| Waldwesen | Kurzes Antippen reicht nicht; Halten in Reichweite füllt drei Stufen |
| Pause und Rücksetzen | Eingabe stoppt, unvollständiges Rätsel kann erneut begonnen werden |
| Prozess beenden / neu starten | Gelöste Rätsel und Abschnitt bleiben erhalten |
| Hintergrund / Bildschirmwechsel | Audio pausiert, Rückkehr erlaubt Fortsetzung |
| Letztes Tor | Finale nur nach allen fünf Rätseln |
| Neues Spiel | Bestätigungsdialog; vollständiger Reset erst nach Zustimmung |
| Flugmodus | Alle Spielinhalte und Audio funktionieren offline |
| Kleine und große Displays | Inhalte vollständig sichtbar, Touch-Flächen erreichbar |
| Mehrere Minuten spielen | Keine auffälligen Ruckler, übermäßige Wärme oder Abstürze |

## Ergänzungen für 0.4.0

- In jedem Abschnitt prüfen, dass der zugehörige Waldhintergrund erscheint; bei Wechsel kurze Überblendung beobachten.
- Bei Annäherung an das erste Pilzrätsel muss Lumi die Melodie einmal automatisch vorspielen. Die Töne sollen nach Abschluss der Demonstration normal spielbar sein, erneutes Lichtsymbol spielt die Melodie wieder vor.
- NIM beim Anlaufen, Anhalten, Springen, Landen und Blinzeln beobachten.
- Drittes Rätsel: jeweils bis zu einem Lichtfunken halten, lösen, erneut halten. Das Wesen sollte mit wachsender Zuversicht sichtbar weiter auftauchen. Nach erfolgreicher Lösung und Neustart des Abschnitts soll das Wesen weiterhin hervortreten.
- Auf 16:9 und ca. 20:9 testen: angezeigte Bewegungs-, Sprung- und Lichtknöpfe müssen jeweils an ihren sichtbaren Positionen reagieren; Pause ebenfalls. Mehrfingersteuerung prüfen. Direkt antippbare Pilze und Schattenrad prüfen.
- Prüfen, ob Bild, Bodenkurve und Füße in jeder Szene zusammenpassen, insbesondere beim Laufen an den Bildrändern.
- Auflösung, Bildrate, Speicherverbrauch und Installationskompatibilität mit 0.2 prüfen. Bei anderer Debug-Signatur ist ein direktes Update nicht möglich.
- Lokaler Stand: 26 Rätselprüfungen, 674 Layout-/Bodenkurvenprüfungen und Java-Syntaxprüfung bestanden; Workflow/YAML und Bilddateien geprüft. Kein Android SDK, kein Emulator und keine Geräteprüfung verfügbar.

## Neu in 0.4.0: freiwillige Begegnungen (Gerätetest ausstehend)

- Auf eine Lichtblume zulaufen und beobachten, wie sie sich öffnet; wieder weggehen, bis sie sich schließt. Antippen aus der Nähe erzeugt Pollen. Aus der Ferne bleibt sie unverändert.
- Vor einem kleinen Mooswesen anhalten, auf Annäherung und Gruß achten. Bei erneutem Laufen weicht es zurück. In Nähe antippen. Kein Mondfunke darf vergeben werden.
- Außerhalb der Rätselzone stehenbleiben: Lumi erkundet Pflanzen bzw. kreist um NIM. Weiterlaufen: Lumi folgt erneut. In der ungelösten Rätselzone muss die Hilfestellung Vorrang behalten.
- Alle drei Pflichtaufgaben erneut lösen, vor und nach optionalen Begegnungen. Tore dürfen sich ausschließlich nach den ursprünglichen Lösungsbedingungen öffnen.
- Klang deaktivieren: Begrüßung bleibt stumm. Pausieren und App in den Hintergrund legen: Begegnungssimulation darf nicht weiterlaufen.
- Auf 16:9 und breitem Smartphone prüfen, dass Berührungen mit den gezeichneten Pflanzen/Mooswesen übereinstimmen und alle normalen Tasten funktionieren.
- Bestehenden Spielstand mit identischer APK-Signatur übernehmen: Fortschritt bleibt bestehen; optionale Begegnungen beginnen pro Raum neu.

## Neu in 0.5.0 (Gerätetest ausstehend)

- Mit bestehendem 0.4-Spielstand (Maske 7, Raum 3) bei identischer Signatur fortsetzen: vierter Abschnitt öffnet, drei Funken bleiben erhalten.
- Samen aufnehmen, pflanzen, Wasser holen, gießen; jeweils am Boden in Reichweite. Falsche Reihenfolge, Wiederholungen, Ferninteraktion und Sprung dürfen keinen Fortschritt bewirken. Baumwachstum und Tor prüfen.
- An drei Glühwürmchen ruhig stehen; bei Laufen und Sprung kein Vertrauen. Nach allen drei zur Laterne und Lichtsymbol drücken. Vorher kein Mondfunke. Finale erst nach dem fünften Tor.
- Erinnerung in jedem Abschnitt finden; keine Auswirkung auf Rätsel. Prozess neu starten, Märchenbuch öffnen, gespeicherte Einträge prüfen. Freigeschaltete Orte erneut besuchen und verpasste Erinnerungen nachholen. Gesperrte Orte dürfen nicht geöffnet werden.
- Pause, Rücksetzen, Audio aus und Touchsteuerung in neuen Abschnitten testen.
- Java-Regelprüfungen lokal erfolgreich: 26 + 674 + 24.114 + 211. Android-API-Typprüfung und Geräteprüfung nicht erfolgt.
