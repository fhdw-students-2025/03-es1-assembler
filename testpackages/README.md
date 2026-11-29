# Test packages

Each folder tests one function and contains:

| File | Content |
|---|---|
| `program.asm` | source code, the first line describes the test |
| `program.hex` | machine code, one hex digit (4-bit memory cell) per line, 256 lines, addresses `00` to `FF` |
| `expected.txt` | registers and flags after the end of the program, `x` = not specified, ignore it |

## Running a package

1. Load `program.hex` into the memory.
2. Reset the processor, so that A, B and the flags are 0.
3. Let the program run until it reaches `halt: JUMP halt`, a jump to itself.
4. Compare A and B (hexadecimal) and the flags C, V, Z and E (0 or 1).

## Assumptions

The groups use different ALU implementations. The expected values follow sections 1.3 and 1.3.1 of the
ALU+ specification, version 1.0.1 (group KKKLPR). If your hardware behaves differently, adapt the
packages listed here. A value in `expected.txt` can be replaced by the value of your hardware, or by `x`
to ignore it. This does not change the machine code. If you change `program.asm`, `program.hex` has to be
changed too.

"Arithmetic and logic packages" are `and`, `or`, `not`, `add`, `sub` and all `flag_*` packages.
"Conditional jump packages" are all `jumpc_*`, `jumpo_*` and `jumpz_*` packages.

### Registers and operations

| Assumption | Affected packages |
|---|---|
| A and B are 0 after the reset | B in `load`, `save`, `jump_forward`, `jump_backward` |
| `AND`, `OR`, `NOT`, `ADD` and `SUB` write the result to A | arithmetic and logic packages, conditional jump packages |
| These operations leave B unchanged | B in the arithmetic and logic packages and the conditional jump packages |
| `SUB` calculates A - B | `sub`, `flag_carry_sub`, `flag_overflow_sub` |
| `MUL` is unsigned, the high hex digit of the product is in A, the low one in B | `mul`, `mul_high`, `mul_zero` |
| `LOAD` reads into A and leaves B unchanged, `SAVE` writes A, `SWAP` exchanges A and B | all packages |
| `RES1` and `RES2` are undefined | no packages |

### Flags

| Assumption | Affected packages |
|---|---|
| C is the carry of `ADD` (A + B > F) | `add`, `flag_all` and `flag_*_add`, `jumpc_*` |
| C is the borrow of `SUB`: 1 if A < B. Some ALUs provide it inverted | `sub`, `flag_carry_sub`, `flag_overflow_sub` |
| V is 1 if the signed result of `ADD` or `SUB` is outside -8 to +7 | `add`, `sub`, `flag_all`, `flag_carry_*`, `flag_overflow_*`, `jumpo_*` |
| Z is 1 if the result is 0 | arithmetic and logic packages, `jumpz_*` |
| E is 1 if both operands were equal, compared before the operation | E in the arithmetic and logic packages |
| C and V are not specified after `AND`, `OR` and `NOT` | `x` in `and`, `or`, `not`, `flag_zero`, `flag_equal` |
| All flags are 0 after `MUL`. The specification contradicts itself: section 1.3.1 says 0, but test case SY13 expects E = 1 and SY14 expects Z = 1. These two values are `x` | `mul`, `mul_high` (E is `x`), `mul_zero` (Z is `x`) |
| `JUMP` does not change the flags (needed for `halt: JUMP halt`) | arithmetic and logic packages, `mul`, `mul_high`, `mul_zero` |
| It is not specified whether `LOAD`, `SAVE`, `SWAP`, `CALL` and the jumps change the flags | `x` in all other packages |

### Control flow and memory

| Assumption | Affected packages |
|---|---|
| `JUMPC` jumps if C = 1, `JUMPO` if V = 1 and `JUMPZ` if Z = 1 | conditional jump packages |
| `CALL xx` jumps to `xx`, `CALL` without an operand continues behind the `CALL xx`. The hardware stores the return address. Both are opcode `F`, the return is a single cell. Nested calls are not supported | `call` |
| The program starts at address `00` | all packages |
| In an address the high hex digit comes first | all packages |
| Program and data share one memory of 256 cells with 4 bits each | all packages |
| The memory is writable while the program runs, address `80` is free | `save` |
| `SET` is not an instruction. The assembler stores the first value at `FF`, the second at `FE` and so on | all packages with `SET` |
