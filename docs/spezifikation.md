# Spezifikation des Assemblers

**Teil 1: Funktionale Spezifikation**

Gruppe KWWP, Eingebettete Systeme 1, FHDW Hannover

| | |
|---|---|
| Gültig für | Assembler v1.0.0 |
| Stand | 29.11.2026 |
| Versionierung | Die Spezifikation trägt die Version des Git-Tags, unter dem sie veröffentlicht ist. Autoren und Änderungshistorie stehen im Git-Log. |

## 1.1 Einsatzbereich

Der Assembler übersetzt Programme in den Maschinencode des in ES1 entwickelten Prozessors (ALU+ und Steuerwerk). Er richtet sich an die Hardwaregruppen und setzt nur die gemeinsame Befehlscodierung voraus. Die interne Realisierung der Hardware ist für ihn ohne Bedeutung.

Eingabe ist eine Textdatei mit Assemblerbefehlen, Ausgabe eine Textdatei mit dem Speicherinhalt des Zielrechners. Der Assembler führt das Programm nicht aus und prüft nicht dessen Verhalten zur Laufzeit.

## 1.2 Begriffe

Tabelle 1: Begriffe

| Begriff | Bedeutung |
|---|---|
| Zelle | Speicherplatz des Zielrechners mit 4 Bit, dargestellt als eine Hexadezimalziffer |
| Adresse | Nummer einer Zelle, `00` bis `FF` |
| Befehlsname | Name eines Befehls, z. B. `ADD` (engl. *mnemonic*) |
| Opcode | Codierung eines Befehls als eine Hexadezimalziffer |
| Operand | Adresse, Sprungmarke oder Wert hinter dem Befehlsnamen |
| Sprungmarke | Name für die Adresse des nachfolgenden Befehls |
| Anweisung | Zeile für den Assembler, die keinen Opcode erzeugt (`SET`) |
| Routine | Programmabschnitt, der mit `CALL adr` aufgerufen wird und mit `CALL` zurückkehrt |

## 1.3 Features

- 16 Befehle der gemeinsamen Befehlscodierung sowie die Anweisung `SET`
- Sprungmarken für Vorwärts- und Rückwärtssprünge
- Kommentare in eigenen Zeilen
- Alle Syntaxfehler eines Programms in einem Durchlauf, jeweils mit Zeilennummer
- Meldung jeder Verwendung einer nicht definierten Sprungmarke
- Erkennung verschachtelter Aufrufe
- Speicherabbild mit 256 Zellen zu je 4 Bit als Textdatei
- Rückfrage vor dem Überschreiben einer vorhandenen Ausgabedatei

## 1.4 Übersicht

Abbildung 1: Blockschaltbild des Assemblers

```
                 +--------------------------------------------------+
                 |                    Assembler                     |
                 |                                                  |
 Quelldatei ---->|  Einlesen ---> Prüfen ---> Übersetzen ---> Aus-  |----> Ausgabedatei
                 |      |            |            |         geben   |
 Argumente ----->|      |            |            |           |     |----> Rückgabewert
                 |      v            v            v           v     |
 Bestätigung --->|      +-------- Fehlermeldungen ------------+     |----> Meldungen
                 +--------------------------------------------------+
```

- **Einlesen:** liest die Quelldatei und verwirft Leerzeilen und Kommentare.
- **Prüfen:** kontrolliert Befehlsnamen, Operanden, Sprungmarken und Aufrufe.
- **Übersetzen:** ersetzt Befehle durch Opcodes und Sprungmarken durch Adressen.
- **Ausgeben:** schreibt die 256 Zellen in die Ausgabedatei.

## 1.5 Schnittstellen

Tabelle 2: Äußere Schnittstellen

| Name | Richtung | Format | Beschreibung |
|---|---|---|---|
| Quelldatei | Eingang | Text, UTF-8 | Assemblerprogramm nach Abschnitt 1.7 |
| Argumente | Eingang | Kommandozeile | Pfade und Optionen nach Abschnitt 1.6 |
| Bestätigung | Eingang | Standardeingabe | Antwort auf die Rückfrage vor dem Überschreiben |
| Ausgabedatei | Ausgang | Text | Maschinencode nach Abschnitt 1.11 |
| Meldungen | Ausgang | Standardfehlerausgabe | Fehlermeldungen und Rückfrage |
| Rückgabewert | Ausgang | Zahl 0 bis 2 | Ergebnis des Aufrufs nach Tabelle 8 |

Die Hilfe und die Programmversion erscheinen auf der Standardausgabe.

## 1.6 Voraussetzungen und Aufruf

Jedes [Release](https://github.com/fhdw-students-2025/03-es1-assembler/releases) enthält drei Dateien:

Tabelle 3: Dateien eines Releases

| Datei | Voraussetzung | Inhalt |
|---|---|---|
| `assembler.exe` | Windows | Assembler, läuft ohne Java |
| `assembler.jar` | Java 25 | Assembler für alle Betriebssysteme |
| `testpackages.zip` | – | Testpakete nach Abschnitt 1.14 |

Der Aufruf hat zwei Argumente in fester Reihenfolge:

```
assembler.exe <Quelldatei> <Ausgabedatei>
java -jar assembler.jar <Quelldatei> <Ausgabedatei>
```

Relative und absolute Pfade sind zulässig. Pfade mit Leerzeichen stehen in Anführungszeichen. Quell- und Ausgabedatei müssen verschieden sein. Die Dateiendung ist beliebig, empfohlen sind `.asm` und `.hex`.

Die Option `-h` bzw. `--help` zeigt die Hilfe, `-V` bzw. `--version` die Programmversion. Beide benötigen keine Pfade.

Bedienungsablauf:

1. Quelldatei in einem Texteditor erstellen und speichern.
2. Assembler mit Quell- und Ausgabepfad aufrufen.
3. Existiert die Ausgabedatei bereits, die Rückfrage beantworten.
4. Bei einer Fehlermeldung die Ursache beheben und den Aufruf wiederholen.
5. Ausgabedatei in den Programmspeicher des Zielrechners laden.

## 1.7 Aufbau der Quelldatei

Jede Zeile enthält genau eines der folgenden Elemente:

- einen Befehl mit seinem Operanden, falls er einen hat
- eine Anweisung `SET`
- die Definition einer Sprungmarke
- einen Kommentar, der mit `;` beginnt
- nichts (Leerzeile)

Befehlsname und Operand sind durch mindestens ein Leerzeichen oder einen Tabulator getrennt. Einrückungen sind zulässig. Groß- und Kleinschreibung sind bei Befehlsnamen, Sprungmarken und Hexadezimalziffern gleichwertig.

Ein Kommentar hinter einem Befehl, einer Anweisung oder einer Sprungmarke ist ein Syntaxfehler. Eine UTF-8-Kennung (Byte Order Mark) am Dateianfang wird ignoriert.

Tabelle 4: Operanden

| Operand | Schreibweise | Beispiel |
|---|---|---|
| Adresse | genau zwei Hexadezimalziffern, `00` bis `FF`, ohne Präfix | `LOAD 3A` |
| Sprungmarke | Name nach Abschnitt 1.9, ohne Doppelpunkt | `JUMP loop` |
| Wert | genau eine Hexadezimalziffer, `0` bis `F` | `SET 5` |

## 1.8 Befehle

Tabelle 5: Befehle und Anweisungen. `adr` ist eine Adresse oder eine Sprungmarke, `wert` ein Wert.

| Syntax | Opcode (hex) | Opcode (binär) | Zellen | Bedeutung |
|---|---|---|---|---|
| `AND` | 0 | 0000 | 1 | bitweises Und |
| `OR` | 1 | 0001 | 1 | bitweises Oder |
| `NOT` | 2 | 0010 | 1 | bitweise Negation |
| `ADD` | 3 | 0011 | 1 | Addition |
| `SUB` | 4 | 0100 | 1 | Subtraktion |
| `MUL` | 5 | 0101 | 1 | Multiplikation |
| `RES1` | 6 | 0110 | 1 | reserviert |
| `RES2` | 7 | 0111 | 1 | reserviert |
| `JUMP adr` | 8 | 1000 | 3 | unbedingter Sprung |
| `JUMPC adr` | 9 | 1001 | 3 | Sprung, wenn Carry = 1 |
| `JUMPO adr` | A | 1010 | 3 | Sprung, wenn Overflow = 1 |
| `JUMPZ adr` | B | 1011 | 3 | Sprung, wenn Zero = 1 |
| `LOAD adr` | C | 1100 | 3 | Zelle in Register A lesen |
| `SWAP` | D | 1101 | 1 | Register A und B tauschen |
| `SAVE adr` | E | 1110 | 3 | Register A in Zelle speichern |
| `CALL adr` | F | 1111 | 3 | Routine aufrufen |
| `CALL` | F | 1111 | 1 | aus Routine zurückkehren |
| `SET wert` | – | – | 1 (Daten) | Zelle vorbelegen |

Die genaue Wirkung auf Register und Flags legt die Spezifikation des jeweiligen Zielrechners fest. Welches Verhalten die Testpakete annehmen, steht in [`testpackages/README.md`](../testpackages/README.md).

## 1.9 Sprungmarken

Eine Sprungmarke wird in einer eigenen Zeile definiert, ihr Name endet dort mit einem Doppelpunkt. Sie steht für die Adresse des nächsten Befehls und belegt selbst keine Zelle. Überall, wo eine Adresse erlaubt ist, kann stattdessen der Name ohne Doppelpunkt stehen. Die Definition darf vor oder nach der Verwendung stehen.

Regeln für Namen:

- mindestens drei Zeichen
- Buchstaben `A` bis `Z`, Ziffern und Unterstrich, keine Ziffer am Anfang
- nicht gleich einem Befehlsnamen
- im Programm nur einmal definiert

Durch die Mindestlänge lässt sich ein Name nie mit einer Adresse verwechseln: `AB` ist immer eine Adresse.

Tabelle 6: Beispiel mit Vorwärts- und Rückwärtssprung

| Quelltext | Adresse | Zellen |
|---|---|---|
| `JUMP second` | `00` | `8 0 7` |
| `first:` | – | – |
| `ADD` | `03` | `3` |
| `JUMP first` | `04` | `8 0 3` |
| `second:` | – | – |
| `SUB` | `07` | `4` |

Ein Programm endet üblicherweise mit einem Sprung auf sich selbst:

```
halt:
JUMP halt
```

## 1.10 Besondere Befehle

### Routinen (CALL)

`CALL adr` ruft eine Routine auf, `CALL` ohne Operand kehrt hinter den Aufruf zurück. Beide haben den Opcode `F`. Die Rücksprungadresse speichert die Hardware. Sie speichert nur eine, deshalb sind verschachtelte Aufrufe nicht zulässig.

Eine Routine steht zusammenhängend im Quelltext, von ihrer Sprungmarke bis zu ihrem `CALL` ohne Operand. Sie darf vor oder nach dem Aufruf stehen und mehrfach aufgerufen werden.

Der Assembler meldet einen Syntaxfehler, wenn

- zwischen Sprungmarke und Rückkehr ein weiterer Aufruf steht,
- zu einer aufgerufenen Sprungmarke die Rückkehr fehlt,
- ein Programm eine Rückkehr, aber keinen Aufruf enthält,
- ein Programm eine feste Adresse aufruft (z. B. `CALL 20`), aber keine Rückkehr enthält.

Grenzen der Prüfung: Sprünge innerhalb einer Routine werden nicht verfolgt. Routinen, die über eine feste Adresse aufgerufen werden, werden nicht auf Verschachtelung geprüft.

```
CALL routine
halt:
JUMP halt
routine:
ADD
CALL
```

### Vorbelegung von Zellen (SET)

`SET` erzeugt keinen Befehl, sondern belegt eine Zelle mit einem Wert. Die erste Anweisung `SET` belegt die Adresse `FF`, die zweite `FE` und jede weitere die nächstniedrigere. Maßgeblich ist nur die Reihenfolge der `SET`-Anweisungen, nicht ihre Position zwischen den Befehlen.

```
SET 5
SET 7
ADD
```

Hier enthält Adresse `00` den Opcode `3`, Adresse `FF` den Wert `5` und Adresse `FE` den Wert `7`. Alle anderen Zellen enthalten `0`. Der Wert `5` wird mit `LOAD FF` gelesen. Ein `SAVE` auf eine dieser Adressen überschreibt den Wert zur Laufzeit.

## 1.11 Ausgabeformat

Die Ausgabedatei enthält genau 256 Zeilen mit je einer Hexadezimalziffer (`0` bis `F`, Großbuchstaben), ohne Kopfzeile. Das Befehlswort des Zielrechners ist 4 Bit breit und entspricht einer Zeile. Die erste Zeile gehört zur Adresse `00`, die letzte zur Adresse `FF`. Das Zeilenende entspricht dem Betriebssystem, auf dem der Assembler läuft.

Befehle liegen ab Adresse `00` in der Reihenfolge des Quelltexts. Bei einem Befehl mit Adresse folgt auf den Opcode erst die höherwertige, dann die niederwertige Ziffer: `LOAD 3A` ergibt die Zellen `C`, `3`, `A`. Unbelegte Zellen enthalten `0`.

Befehle und `SET`-Werte belegen zusammen höchstens 256 Zellen. Eine leere Quelldatei ist zulässig und ergibt 256 Zeilen mit `0`.

## 1.12 Anwendungsbeispiel

Das Programm [`examples/add.asm`](../examples/add.asm) addiert die Werte der Adressen `F0` und `F1` und speichert die Summe in `F2`. Der letzte Befehl springt auf sich selbst. Ohne Kommentare lautet es:

```
LOAD F0
SWAP
LOAD F1
ADD
SAVE F2
JUMP 0B
```

```
assembler.exe examples/add.asm add.hex
```

Die ersten 14 Zellen enthalten `C F 0 D C F 1 3 E F 2 8 0 B`, die übrigen 242 Zellen `0`. Das Beispiel belegt die Summanden nicht vor.

## 1.13 Verhalten im Fehlerfall

Existiert die Ausgabedatei, fragt der Assembler vor der Übersetzung, ob sie überschrieben werden soll. `y` oder `yes` (Groß- und Kleinschreibung gleichwertig) bestätigt. Jede andere oder leere Eingabe bricht ab, die Datei bleibt unverändert.

Fehler im Programm haben die Form `Line <Zeilennummer>: <Meldung>`. Die Zeilennummer bezieht sich auf die Quelldatei, Leerzeilen und Kommentare zählen mit. Alle Syntaxfehler werden gemeinsam ausgegeben. Speicherfehler werden erst geprüft, wenn es keine Syntaxfehler gibt, und einzeln gemeldet. Bei jedem Fehler im Programm wird keine Ausgabedatei geschrieben.

Tabelle 7: Fehler im Programm

| Fehler | Art | Gemeldete Zeile |
|---|---|---|
| unbekannter Befehl | Syntax | Zeile des Befehls |
| fehlender, überzähliger oder ungültiger Operand | Syntax | Zeile des Befehls |
| Wert oder Adresse außerhalb des Wertebereichs | Syntax | Zeile des Befehls |
| Kommentar hinter einem Befehl | Syntax | Zeile des Befehls |
| ungültiger oder doppelter Name einer Sprungmarke | Syntax | Zeile der Definition |
| nicht definierte Sprungmarke | Syntax | jede Zeile mit Verwendung |
| verschachtelter Aufruf | Syntax | Zeile des inneren Aufrufs |
| Routine ohne Rückkehr | Syntax | Zeile der Sprungmarke, bei fester Adresse Zeile des Aufrufs |
| Rückkehr ohne Aufruf im Programm | Syntax | Zeile der Rückkehr |
| mehr als 256 belegte Zellen | Speicher | erste Zeile, die nicht mehr passt |
| verwendete Sprungmarke hinter der letzten Zelle | Speicher | Zeile der Verwendung |

Tabelle 8: Rückgabewerte

| Wert | Bedeutung |
|---|---|
| 0 | Übersetzung erfolgreich, oder Hilfe bzw. Version angezeigt |
| 1 | Fehler im Programm, Quelldatei fehlt, Fehler beim Dateizugriff oder Überschreiben abgelehnt |
| 2 | Quell- und Ausgabedatei identisch, oder ungültiger Aufruf |

## 1.14 Testpakete

Die 28 Testpakete dienen den Hardwaregruppen zur Verifikation. Jedes prüft gezielt eine Funktion und besteht aus Quelltext (`program.asm`), Maschinencode (`program.hex`) sowie den erwarteten Registern und Flags nach Programmende (`expected.txt`). Anleitung und Annahmen über die Hardware stehen in [`testpackages/README.md`](../testpackages/README.md). Weicht eine Hardware davon ab, passt die Gruppe die erwarteten Werte an.

## 1.15 Abnahme und Testabdeckung

Tabelle 9: Abnahmekriterien des Pflichtenhefts (Stand 29.11.2026)

| Nr. | Kriterium | Nachweis | Status |
|---|---|---|---|
| 1 | Jeder Befehl wird korrekt übersetzt | automatisierte Tests für alle 16 Befehle und `SET` | erfüllt |
| 2 | Sprungmarken ergeben die richtigen Adressen | automatisierte Tests, vorwärts und rückwärts | erfüllt |
| 3 | Fehler führen zu einer Meldung mit Zeilennummer, nicht zum Absturz | automatisierte Tests der Fehler aus Tabelle 7 | erfüllt |
| 4 | Ausgabedatei lässt sich in den Programmspeicher laden | Laden auf der Hardware | offen |
| 5 | Übersetzung der Testpakete als JUnit-Test | automatisierter Test aller 28 Testpakete | erfüllt |

Tabelle 10: Testabdeckung, gemessen mit JaCoCo 0.8.16 bei 204 bestandenen Tests

| Maß | Abgedeckt | Anteil |
|---|---|---|
| Zeilen | 274 von 276 | 99,3 % |
| Zweige | 132 von 134 | 98,5 % |

Die Messung wird mit `mvn test` wiederholt, der Bericht liegt danach in `target/site/jacoco/index.html`. Die Abdeckung gibt an, welcher Code in Tests ausgeführt wurde. Das Verhalten der Hardware ist darin nicht enthalten.

## 1.16 Grundlagen

- Angebot: Assembler, Pflichtenheft der Gruppe KWWP, 23.11.2026
- Gemeinsame Befehlscodierung aus der Vorlesung ES1, mit `CALL` auf dem Opcode `F`
- Spezifikation ALU+ der Gruppe KKKLPR, Version 1.0.1, 29.11.2026 (Grundlage der erwarteten Werte in den Testpaketen)
