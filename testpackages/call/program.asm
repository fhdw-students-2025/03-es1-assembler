; CALL: calls a routine and returns behind the call
SET 5
SET 9
CALL routine
LOAD FE
halt:
JUMP halt
routine:
LOAD FF
SWAP
CALL
