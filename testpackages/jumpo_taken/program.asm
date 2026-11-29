; JUMPO: 5 + 4 sets V, jumps over LOAD FD
SET 4
SET 5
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
