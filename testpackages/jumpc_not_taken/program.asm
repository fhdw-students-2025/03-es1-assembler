; JUMPC: 5 + 4 does not set C, continues with LOAD FD
SET 4
SET 5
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
