; JUMP backward: returns to LOAD FF
SET 5
SET 9
JUMP start
back:
LOAD FF
halt:
JUMP halt
start:
LOAD FE
JUMP back
