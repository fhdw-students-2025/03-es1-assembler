# assembler

Assembles a source file into machine code. Built for the ES1 lecture at FHDW Hannover.

## Usage

```
assembler <source> <output>
```

Download one of these files from the [releases](../../releases):

- `assembler.exe` for Windows, runs without Java
- `assembler.jar` for every system with Java 25, start it with `java -jar assembler.jar <source> <output>`
- `testpackages.zip`, the [test packages](testpackages/README.md) to verify your hardware

Or build it yourself (Java 25):

```
mvn package
java -jar target/assembler.jar <source> <output>
```

Run `assembler --help` for all options.

## Features

- Jump labels, forward and backward. Names have at least three characters.
- Routines: `CALL xx` calls a routine, `CALL` without an operand returns from it.
  - A routine stands in one piece, from its label to its returning `CALL`. The check does not follow jumps.
  - Nested calls are an error, because the hardware stores only one return address.
  - Calls to a fixed address like `CALL 20` are not checked for nesting.
- Comments start with `;` and need their own line. Behind an instruction they are an error.
- All syntax errors of a program are reported at once, each with its line number and sorted by it.
- Every use of an undefined label is reported, not only the first one.
- A UTF-8 byte order mark at the beginning of the source file is ignored.

## Documentation

- [Functional specification](docs/spezifikation.md) (German)
- [Test packages](testpackages/README.md)