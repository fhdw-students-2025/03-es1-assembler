; JUMPO: F + 2 does not set V, continues with LOAD FD
SET 2
SET F
SET C
LOAD FF
SWAP
LOAD FE
ADD
JUMPO target
LOAD FD
target:
halt:
JUMP halt
