; JUMPZ: 0 + 0 sets Z, jumps over LOAD FD
SET 0
SET 0
SET C
LOAD FF
SWAP
LOAD FE
ADD
JUMPZ target
LOAD FD
target:
halt:
JUMP halt
