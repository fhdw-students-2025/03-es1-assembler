# Spezifikation des Assemblers
## Zweck und Funktionsumfang

Der Assembler übersetzt Programme in den gemeinsamen Maschinencode des in ES1 entwickelten Prozessors.
Er setzt die gemeinsame Befehlscodierung voraus.
Als Eingabe dient eine Textdatei mit Assemblerbefehlen, als Ausgabe entsteht eine Textdatei mit dem Maschinencode.
Der Assembler führt das Programm nicht aus und überprüft nicht dessen Verhalten zur Laufzeit.

Der Funktionsumfang umfasst:

- alle 16 Befehle der gemeinsamen Befehlscodierung und die Direktive `SET`
- Sprungmarken (Labels) für Vorwärts- und Rückwärtssprünge
- Unterprogramme mit Prüfung auf verschachtelte Aufrufe
- gesammelte Ausgabe der Syntaxfehler mit Zeilennummer, nach Zeilennummern sortiert
- Rückfrage vor dem Überschreiben einer vorhandenen Ausgabedatei

## Voraussetzungen und Aufruf

Die Bedienung erfolgt über die Kommandozeile.
Unter Windows genügt `assembler.exe`, auf allen anderen Systemen wird `assembler.jar` mit Java 25 oder neuer verwendet.
Beide Dateien sind Teil jedes [Releases](https://github.com/fhdw-students-2025/03-es1-assembler/releases).

```
assembler [-hV] <Quelldatei> <Ausgabedatei>
```

| Argument | Bedeutung |
|---|---|
| `Quelldatei` | Pfad zur vorhandenen Textdatei (UTF-8) mit dem Assemblerprogramm |
| `Ausgabedatei` | Pfad zur zu erzeugenden Maschinencodedatei |
| `-h`, `--help` | zeigt die Hilfe an, ohne zu übersetzen |
| `-V`, `--version` | zeigt die Programmversion an, ohne zu übersetzen |

Quell- und Ausgabedatei müssen unterschiedliche Dateien sein.
Eine bestimmte Dateiendung wird nicht erzwungen.
Hilfe und Version erscheinen auf der Standardausgabe, Fehlermeldungen und Rückfragen auf der Standardfehlerausgabe.

### Ablauf

Eine Übersetzung besteht aus fünf Schritten:

1. **Argument Parsing:** wertet die Argumente aus und fragt vor dem Überschreiben nach.
2. **Parsing:** liest die Quelldatei, verwirft Leerzeilen und Kommentare und zerlegt jede Zeile in Mnemonic und Operanden.
3. **Syntax Check:** prüft Mnemonics, Operanden, Labels und Aufrufe von Unterprogrammen.
4. **Code Generation:** ersetzt Mnemonics durch Opcodes und Labels durch Adressen.
5. **Output:** schreibt den Maschinencode in die Ausgabedatei.

## Aufbau der Quelldatei

Jede nicht leere Programmzeile enthält genau einen Befehl, eine `SET`-Direktive oder die Definition einer Sprungmarke.
Ein Befehl besteht aus einem Befehlsnamen (Mnemonic) und, abhängig vom Befehl, einem Operanden.
Befehlsname und Operand werden durch mindestens ein Leerzeichen oder einen Tabulator getrennt.
Einrückungen sind zulässig.
Groß- und Kleinschreibung sind bei Befehlsnamen, Sprungmarken und Hexadezimalziffern gleichwertig.

Leerzeilen und Zeilen, deren erstes Nicht-Leerzeichen ein Semikolon (`;`) ist, werden ignoriert.
Kommentare stehen in eigenen Zeilen, ein Kommentar hinter einem Befehl, einer Direktive oder einer Sprungmarke ist ein Syntaxfehler.
Eine UTF-8-Kennung (Byte Order Mark) am Dateianfang wird ignoriert.

| Operand | Schreibweise | Beispiel |
|---|---|---|
| Adresse | genau zwei Hexadezimalziffern, `00` bis `FF`, ohne Präfix wie `0x` | `LOAD 3A` |
| Sprungmarke | Name ohne Doppelpunkt | `JUMP loop` |
| Wert | genau eine Hexadezimalziffer, `0` bis `F` | `SET 5` |

## Unterstützte Befehle

`adr` steht für eine Adresse oder eine Sprungmarke, `wert` für einen Wert.
Eine Speicherzelle umfasst 4 Bit, also eine Hexadezimalziffer.

| Befehl / Syntax | Opcode (hexadezimal) | Speicherzellen | Bedeutung |
|---|---|---|---|
| `AND` / `OR` / `NOT` | `0` / `1` / `2` | je 1 | logische Operationen |
| `ADD` / `SUB` / `MUL` | `3` / `4` / `5` | je 1 | arithmetische Operationen |
| `RES1` / `RES2` | `6` / `7` | je 1 | reservierte Befehle |
| `JUMP adr` | `8` | 3 | unbedingter Sprung |
| `JUMPC adr` | `9` | 3 | bedingter Sprung (Carry) |
| `JUMPO adr` | `A` | 3 | bedingter Sprung (Overflow) |
| `JUMPZ adr` | `B` | 3 | bedingter Sprung (Zero) |
| `LOAD adr` | `C` | 3 | Wert laden |
| `SWAP` | `D` | 1 | Registerinhalte tauschen |
| `SAVE adr` | `E` | 3 | Wert speichern |
| `CALL adr` | `F` | 3 | Unterprogrammaufruf |
| `CALL` | `F` | 1 | Rückkehr aus Unterprogramm |
| `SET wert` | – | 1 (Daten) | Speicherwert vorbelegen |

Die genaue Wirkung auf Register und Flags richtet sich nach der Spezifikation des jeweiligen Prozessors.

## Besondere Anweisungen und Ausgabeformat

### Sprungmarken (Labels)

Eine Sprungmarke wird in einer eigenen Zeile definiert, ihrem Namen folgt dort unmittelbar ein Doppelpunkt.
Sie steht für die Adresse des nächsten Befehls und belegt selbst keine Speicherzelle.
Folgt kein Befehl mehr, steht sie für die Adresse direkt hinter dem letzten Befehl.
Überall, wo eine Adresse erlaubt ist, kann stattdessen der Name ohne Doppelpunkt stehen.
Die Definition darf vor oder nach der Verwendung stehen.

Für Namen gelten folgende Regeln:

- mindestens drei Zeichen, dadurch ist eine Verwechslung mit Adressen wie `AB` ausgeschlossen
- nur Buchstaben `A` bis `Z`, Ziffern und Unterstrich, keine Ziffer am Anfang
- nicht gleich einem Befehlsnamen oder `SET`
- im Programm nur einmal definiert

```
JUMP second
first:
ADD
JUMP first
second:
SUB
```

### Unterprogramme (CALL)

`CALL` mit Adresse oder Sprungmarke ruft ein Unterprogramm auf, `CALL` ohne Operand kehrt hinter den Aufruf zurück.
Ein Unterprogramm steht zusammenhängend im Quelltext, von seiner Sprungmarke bis zur Rückkehr.
Es darf vor oder nach dem Aufruf stehen und mehrfach aufgerufen werden.
Verschachtelte Aufrufe sind unzulässig.

Der Assembler meldet einen Syntaxfehler, wenn

- zwischen einer aufgerufenen Sprungmarke und der nächsten Rückkehr ein weiterer Aufruf steht,
- nach einer aufgerufenen Sprungmarke keine Rückkehr mehr folgt,
- ein Programm eine Rückkehr, aber keinen Aufruf enthält,
- ein Programm eine feste Adresse aufruft (z. B. `CALL 20`), aber keine Rückkehr enthält.

Die Prüfung bezieht sich auf die Quelltextreihenfolge, nicht auf den tatsächlichen Kontrollfluss.
Über feste Adressen aufgerufene Unterprogramme werden nicht auf Verschachtelung geprüft.
Bei einem `CALL`, dessen erster Operand weder eine Adresse noch der Name einer Sprungmarke sein kann (z. B. `CALL ;return`), ist unklar, ob ein Aufruf oder eine Rückkehr gemeint ist.
Er wird als Fehler gemeldet, die Prüfung des betroffenen Unterprogramms endet dort.
Enthält das Programm ein solches `CALL` oder eines mit mehreren Operanden, werden ein im Programm fehlender Aufruf und eine fehlende Rückkehr zu einer festen Adresse erst nach der Korrektur gemeldet.

```
CALL routine
halt:
JUMP halt
routine:
ADD
CALL
```

### Vorbelegung von Speicherzellen (SET)

`SET` erzeugt keinen ausführbaren Befehl.
Die erste `SET`-Direktive belegt die Adresse `FF`, die zweite `FE` und weitere entsprechend absteigend.
Die Position im Quelltext ändert diese Zuordnung nicht, maßgeblich ist die Reihenfolge der `SET`-Direktiven.

```
SET 5
SET 7
ADD
```

Bei diesem Beispiel steht an Adresse `00` der Opcode `3`, an Adresse `FF` der Wert `5` und an Adresse `FE` der Wert `7`.
Alle übrigen Zellen enthalten `0`.

### Maschinencodedatei

Die Ausgabedatei enthält genau 256 Zeilen mit jeweils einer Hexadezimalziffer in Großschreibung.
Die erste Zeile entspricht der Adresse `00`, die letzte der Adresse `FF`.
Das Zeilenende entspricht dem Betriebssystem, auf dem der Assembler läuft.

Befehle werden ab Adresse `00` in Quelltextreihenfolge abgelegt.
Bei einem Befehl mit Adresse folgt auf den Opcode zuerst die höherwertige und anschließend die niederwertige Hexadezimalziffer der Adresse.
Beispielsweise erzeugt `LOAD 3A` die drei Zellen `C`, `3` und `A`.

Nicht belegte Zellen werden mit `0` aufgefüllt.
Befehle einschließlich ihrer Adressoperanden sowie `SET`-Werte dürfen zusammen höchstens 256 Zellen beanspruchen.
Eine leere Quelldatei ist zulässig und erzeugt 256 Nullwerte.

## Verhalten im Fehlerfall

Ist die Ausgabedatei bereits vorhanden, fragt der Assembler vor der Übersetzung nach, ob sie überschrieben werden soll.
Mit `y` oder `yes` (unabhängig von Groß-/Kleinschreibung) wird das Überschreiben bestätigt.
Jede andere sowie eine leere Eingabe brechen den Vorgang ab.
Die vorhandene Datei bleibt dabei unverändert.
Ist die Quelldatei nicht lesbar oder der Ausgabepfad nicht beschreibbar, bricht der Assembler ohne Rückfrage ab.

| Fehlersituation | Gemeldete Zeile | Abhilfe |
|---|---|---|
| Quelldatei fehlt | – | Quellpfad überprüfen |
| Quelle und Ziel identisch | – | anderen Ausgabepfad wählen |
| Dateizugriffsfehler | – | Pfade und Zugriffsrechte prüfen |
| unbekannter Befehl, fehlender, überzähliger oder ungültiger Operand | betroffene Zeile | Eingabe korrigieren |
| Kommentar hinter einem Befehl, einer Direktive oder einer Sprungmarke | betroffene Zeile | Kommentar in eine eigene Zeile schreiben |
| ungültiger oder doppelter Name einer Sprungmarke | Definition | Sprungmarke umbenennen |
| nicht definierte Sprungmarke | jede Verwendung | Sprungmarke definieren |
| verschachtelter Aufruf | innerer Aufruf | Unterprogramme nacheinander aufrufen |
| Unterprogramm ohne Rückkehr | Sprungmarke, bei fester Adresse der Aufruf | `CALL` ohne Operand ergänzen |
| Rückkehr ohne Aufruf im Programm | Rückkehr | Aufruf ergänzen oder Rückkehr entfernen |
| mehr als 256 belegte Zellen | erste Zeile, die nicht mehr passt | Programm oder `SET`-Daten verkleinern |
| verwendete Sprungmarke hinter der letzten Zelle | erste Verwendung | Programm verkleinern |

Meldungen mit Zeilennummer haben die Form `Line <Zeilennummer>: <Meldung>`.
Die Zeilennummer bezieht sich auf die Quelldatei, Leerzeilen und Kommentare zählen mit.
Syntaxfehler werden gesammelt und nach Zeilennummern aufsteigend sortiert ausgegeben, Einschränkungen bei fehlerhaften `CALL` stehen unter [Unterprogramme](#unterprogramme-call).
Speicherfehler, also die letzten beiden Zeilen der Tabelle, werden erst nach fehlerfreiem Syntax Check geprüft und einzeln gemeldet.
Bei Syntax- oder Speicherfehlern wird keine Ausgabedatei geschrieben.

| Exit-Code | Bedeutung |
|---|---|
| 0 | Übersetzung erfolgreich, oder Hilfe bzw. Version angezeigt |
| 1 | Verarbeitungsfehler oder Überschreiben abgelehnt |
| 2 | Quell- und Ausgabedatei identisch, oder ungültiger Kommandozeilenaufruf |

## Geltungsbereich und Abnahme

### Auslegung des Pflichtenhefts

Das Pflichtenheft legt die folgenden Punkte nicht im Detail fest, sie sind hier verbindlich geregelt:

- **Kommentare:** Unterstützt werden Kommentare in eigenen Zeilen. Kommentare hinter einem Befehl, einer Direktive oder einer Sprungmarke gehören nicht zum Sprachumfang und werden als Syntaxfehler mit Zeilennummer gemeldet.
- **Adressen:** Adressen werden ohne Präfix geschrieben, also `LOAD 3A`. Die Schreibweise `LOAD 0x3A` wird als Syntaxfehler mit Zeilennummer gemeldet.
- **Befehlswort:** Ein Befehlswort ist der Inhalt einer 4-Bit-Speicherzelle, also eine Hexadezimalziffer. „Ein Befehlswort pro Zeile“ bedeutet daher eine Speicherzelle pro Zeile. Ein Befehl mit Adresse besteht aus drei Befehlswörtern und belegt drei Zeilen.

### Abnahmekriterien

Die 28 [Testpakete](../testpackages) enthalten jeweils Quelltext, erwarteten Maschinencode und erwartete Register- und Flag-Werte nach Programmende.
Jedes Testpaket prüft gezielt eine Funktion, die Anleitung steht in [`testpackages/README.md`](../testpackages/README.md).

| Nr. | Abnahmekriterium gemäß Pflichtenheft | Nachweis | Status |
|---|---|---|---|
| 1 | Jeder Befehl wird korrekt übersetzt | automatisierte Tests für alle 16 Befehle und `SET` | erfüllt |
| 2 | Sprungmarken vorwärts und rückwärts ergeben die richtigen Adressen | automatisierte Tests in beide Richtungen | erfüllt |
| 3 | Fehlerhafte Eingaben führen zu einer Meldung mit Zeilennummer, nicht zum Absturz | automatisierte Tests der Fehler im Programm | erfüllt |
| 4 | Die Ausgabedatei lässt sich in den Programmspeicher laden | Laden auf der Hardware | offen |
| 5 | Die Übersetzung aller Testpakete läuft als JUnit-Test und ergibt den erwarteten Maschinencode | automatisierter Test aller 28 Testpakete | erfüllt |

Die 222 automatisierten Tests decken 99,3 % der Zeilen (296 von 298) und 98,8 % der Zweige (168 von 170) ab, gemessen mit JaCoCo 0.8.16.
Die Messung wird mit `mvn test` wiederholt, der Bericht liegt danach in `target/site/jacoco/index.html`.
