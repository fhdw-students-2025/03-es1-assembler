package project.constants;

import project.records.InstructionDefinition;

import java.util.Map;

public final class InstructionSet {

    public static final Map<String, InstructionDefinition> INSTRUCTIONS = Map.ofEntries(
            Map.entry("AND", new InstructionDefinition("0", InstructionType.NO_OPERAND)),
            Map.entry("OR", new InstructionDefinition("1", InstructionType.NO_OPERAND)),
            Map.entry("NOT", new InstructionDefinition("2", InstructionType.NO_OPERAND)),
            Map.entry("ADD", new InstructionDefinition("3", InstructionType.NO_OPERAND)),
            Map.entry("SUB", new InstructionDefinition("4", InstructionType.NO_OPERAND)),
            Map.entry("MUL", new InstructionDefinition("5", InstructionType.NO_OPERAND)),

            Map.entry("RES1", new InstructionDefinition("6", InstructionType.NO_OPERAND)),
            Map.entry("RES2", new InstructionDefinition("7", InstructionType.NO_OPERAND)),

            Map.entry("JUMP", new InstructionDefinition("8", InstructionType.ADDRESS_OPERAND)),
            Map.entry("JUMPC", new InstructionDefinition("9", InstructionType.ADDRESS_OPERAND)),
            Map.entry("JUMPO", new InstructionDefinition("A", InstructionType.ADDRESS_OPERAND)),
            Map.entry("JUMPZ", new InstructionDefinition("B", InstructionType.ADDRESS_OPERAND)),

            Map.entry("LOAD", new InstructionDefinition("C", InstructionType.ADDRESS_OPERAND)),
            Map.entry("SWAP", new InstructionDefinition("D", InstructionType.NO_OPERAND)),
            Map.entry("SAVE", new InstructionDefinition("E", InstructionType.ADDRESS_OPERAND)),

            Map.entry("CALL", new InstructionDefinition("F", InstructionType.OPTIONAL_ADDRESS_OPERAND)),
            Map.entry("SET", new InstructionDefinition(null, InstructionType.VALUE_OPERAND))
    );

    private InstructionSet() {
    }
}
