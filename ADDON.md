# BlockBörse 0.2.0

LabyMod 4 · Minecraft Java 26.2

## Build

Im Repository unter Actions den Workflow „BlockBoerse Addon“ öffnen. Er verwendet JDK 25, testet die Preislogik und erzeugt das Artefakt BlockBoerse-0.2.0. Alternativ lokal mit JDK 25 in PowerShell im Projektordner bauen.

    .\gradlew.bat build
    .\gradlew.bat createReleaseJar

Bei erfolgreichem Build liegt die Addon-JAR in build/libs. Die Datei gradle/wrapper/gradle-wrapper.jar gehört nur zum Build.

## Installation und Test

1. Spiel schließen. Alte PreisHUD-JAR aus dem aktiven Addon-Ordner sichern und herausnehmen, damit die Widgets nicht doppelt erscheinen.
2. Die Datei mit der Endung -release.jar aus dem Build-Artefakt in den Addon-Ordner des verwendeten Profils kopieren. Standard unter Windows ist %APPDATA%\.minecraft\labymod-neo\addons.
3. Minecraft mit LabyMod starten und das BlockBörse-Widget im HUD-Editor positionieren. Dort ist der Preis ein Beispiel.
4. Im Spiel die Rypex Sneakers halten. Sind sie mit 7700 veröffentlicht, sollte der Einzelpreis 7.700 $ erscheinen. Bei leerer Hand oder einem unbekannten Item bleibt das Widget verborgen.
5. Unter den Addon-Einstellungen lassen sich Itembild, Beschriftung, Abkürzungen und Summenbildung ab zwei Items umschalten.
6. /blockboerse zeigt den Befehl für die Erfassung. /blockboerse kopieren kopiert die erkennbaren Itemdaten lokal in die Zwischenablage. Es erfolgt kein Upload.

## Preisquelle und Grenzen

Die öffentliche Liste https://blockboerse.github.io/blockboerse-data/prices.json wird im Spiel beim ersten Abruf und dann alle fünf Minuten asynchron geladen. Nur über die Administration veröffentlichte Preise kommen an. Bei Netzwerkfehlern bleibt der letzte erfolgreich geladene Stand bis zum nächsten erfolgreichen Abruf oder Spielende im Arbeitsspeicher. Es ist kein GitHub-Token erforderlich.

Der Abgleich nutzt ID, Namen und Beschreibungszeilen. Exakte Treffer haben Vorrang. Mehrere passende variable Regeln ergeben keine Anzeige. Beim zweiten Abgleich werden Leerzeilen und mehrfacher Leerraum vereinheitlicht. Separate 16-stellige alphanumerische Zeilen aus Buchstaben und Ziffern gelten als Seriennummern, auch in der Mitte. Direkt nach einer Signatur mit Datum werden außerdem reine Buchstabencodes dieser Länge toleriert. Zahlen, Kapazitäten und Stufen bleiben relevant. Die Heuristik und die Erkennung von Standardnamen müssen am jeweiligen Server geprüft werden. Der Katalog ist für GrieferGames gedacht. Es gibt keine Serverbeschränkung.
