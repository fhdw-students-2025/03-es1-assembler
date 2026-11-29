; fibonacci.asm - calculates the Fibonacci numbers 1, 1, 2, 3, 5, 8, D until the next one exceeds 4 bits
; The largest number (D) is stored at address 81

; Data: FF = first and second number
SET 1

; Variables: 80 = previous, 81 = current, 82 = next
LOAD FF
SAVE 80
SAVE 81

loop:
; A = previous + current
LOAD 80
SWAP
LOAD 81
ADD

; JUMPC has to follow ADD directly, SAVE may change the flags
JUMPC done
SAVE 82
CALL shift_values
JUMP loop

; A = largest number
done:
LOAD 81
halt:
JUMP halt

; Routine: previous = current, current = next
shift_values:
LOAD 81
SAVE 80
LOAD 82
SAVE 81
; Return
CALL
