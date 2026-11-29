# assembler

Assembles a source file into machine code. Built for the ES1 lecture at FHDW Hannover.

## Usage

```
assembler <source> <output>
```

Download `assembler.exe` from the [releases](../../releases), or build it yourself (Java 25):

```
mvn package
java -jar target/assembler.jar <source> <output>
```

Run `assembler --help` for all options.

## Features

- All syntax errors of a program are reported at once, each with its line number.
- Jump labels, forward and backward. Names have at least three characters.
- Every use of an undefined label is reported, not only the first one.
- A UTF-8 byte order mark at the beginning of the source file is ignored.
- Comments start with `;` and need their own line. Behind an instruction they are an error.
