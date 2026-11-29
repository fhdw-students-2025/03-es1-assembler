; MUL: F * F = E1, result uses both registers
SET F
SET F
LOAD FF
SWAP
LOAD FE
MUL
halt:
JUMP halt
