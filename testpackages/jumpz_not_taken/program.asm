; JUMPZ: F + 2 does not set Z, continues with LOAD FD
SET 2
SET F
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
