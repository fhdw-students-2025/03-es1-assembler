; JUMPC: F + 2 sets C, jumps over LOAD FD
SET 2
SET F
SET C
LOAD FF
SWAP
LOAD FE
ADD
JUMPC target
LOAD FD
target:
halt:
JUMP halt
