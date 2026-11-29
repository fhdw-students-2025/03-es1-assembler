# Test packages

Each folder tests one function and contains:

| File | Content |
|---|---|
| `program.asm` | source code, the first line describes the test |
| `program.hex` | machine code, one hex digit per line, addresses `00` to `FF` |
| `expected.txt` | registers and flags after the end of the program, `x` = ignore |

## Running a package

1. Load `program.hex` into the memory.
2. Reset the processor, so that A, B and the flags are 0.
3. Let the program run until it reaches `halt: JUMP halt`, a jump to itself.
4. Compare A and B (hexadecimal) and the flags C, V, Z and E (0 or 1).

## Expected behaviour

The expected values follow the ALU+ specification 1.0.1 (group KKKLPR).
If your ALU behaves differently, replace the value in `expected.txt`, or ignore it with `x`.

| Instruction | A | B | C | V | Z | E |
|---|---|---|---|---|---|---|
| `AND`, `OR`, `NOT` | result | unchanged | `x` | `x` | result = 0 | A = B |
| `ADD` | A + B | unchanged | carry | signed overflow | result = 0 | A = B |
| `SUB` | A - B | unchanged | borrow (A < B) | signed overflow | result = 0 | A = B |
| `MUL` (unsigned) | high digit | low digit | 0 | 0 | 0 (`x` in `mul_zero`) | 0 (`x` in `mul_high`) |
| `LOAD` | memory cell | unchanged | `x` | `x` | `x` | `x` |
| `SAVE` | unchanged | unchanged | `x` | `x` | `x` | `x` |
| `SWAP` | B | A | `x` | `x` | `x` | `x` |

- E compares A and B before the operation.
- `JUMP` does not change the flags.
- `RES1` and `RES2` are not tested.
