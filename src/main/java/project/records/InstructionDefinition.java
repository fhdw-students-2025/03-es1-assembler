package project.records;

import project.constants.InstructionType;

public record InstructionDefinition(
        String opcode,
        InstructionType instructionType
) {}