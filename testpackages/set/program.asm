; SET: first value at FF, the next at FE, then FD
SET 1
SET 2
SET 3
LOAD FF
SWAP
LOAD FD
halt:
JUMP halt
