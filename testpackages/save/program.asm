; SAVE: writes A to address 80, read back with LOAD
SET 5
SET 9
LOAD FF
SAVE 80
LOAD FE
LOAD 80
halt:
JUMP halt
