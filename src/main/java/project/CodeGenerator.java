package project;

import project.constants.InstructionType;
import project.exceptions.GenerationException;
import project.records.Instruction;
import project.records.InstructionDefinition;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static project.constants.InstructionSet.INSTRUCTIONS;

public class CodeGenerator {

    @FunctionalInterface
    private interface Generator {
        void generate(Instruction instruction) throws GenerationException;
    }

    private static final int HEX_RADIX = 16;
    private static final int MEMORY_SIZE = 256;
    private static final int VALUES_START = MEMORY_SIZE - 1;
    private static final String LABEL_SUFFIX = ":";

    List<String> machineCode;

    private List<String> values;
    private Map<String, Integer> labels;
    private boolean collectingLabels;

    private final Map<InstructionType, Generator> generateStrategies = Map.of(
            InstructionType.NO_OPERAND, this::generateNoOp,
            InstructionType.ADDRESS_OPERAND, this::generateAdr,
            InstructionType.VALUE_OPERAND, this::generateValueOp,
            InstructionType.OPTIONAL_ADDRESS_OPERAND, this::generateOptional
    );

    public List<String> generate(List<Instruction> instructions) throws GenerationException {
        labels = new HashMap<>();

        collectingLabels = true;
        encodeAll(instructions);

        collectingLabels = false;
        encodeAll(instructions);

        while (machineCode.size() < MEMORY_SIZE) {
            machineCode.add("0");
        }

        generateValues();

        return machineCode;
    }

    private void encodeAll(List<Instruction> instructions) throws GenerationException {
        values = new ArrayList<>();
        machineCode = new ArrayList<>();
        for (Instruction instruction : instructions) {
            encodeInstruction(instruction);
            checkMemorySize(instruction);
        }
    }

    private void checkMemorySize(Instruction instruction) throws GenerationException {
        if (machineCode.size() + values.size() > MEMORY_SIZE) {
            throw new GenerationException(instruction.lineNumber(),
                    "program does not fit into the memory (" + MEMORY_SIZE + " cells)");
        }
    }

    private void generateValues() {
        int valIndex = VALUES_START;
        for (String value : values) {
            machineCode.set(valIndex, value);
            valIndex--;
        }
    }

    private void encodeInstruction(Instruction instruction) throws GenerationException {
        if (instruction.mnemonic().endsWith(LABEL_SUFFIX)) {
            generateLabel(instruction);
            return;
        }

        InstructionDefinition definition = INSTRUCTIONS.get(instruction.mnemonic());
        if (definition == null) {
            throw new GenerationException(instruction.lineNumber(), "CodeGenerator received unchecked instruction: " + instruction);
        }
        generateStrategies.get(definition.instructionType()).generate(instruction);
    }

    // A label produces no code, it only remembers the address of the next instruction
    // here, machinecode.size() is the next address being written to
    private void generateLabel(Instruction instruction) {
        if (collectingLabels) {
            String mnemonic = instruction.mnemonic();
            String name = mnemonic.substring(0, mnemonic.length() - LABEL_SUFFIX.length()).toUpperCase(Locale.ROOT);
            labels.put(name, machineCode.size());
        }
    }

    private void generateOptional(Instruction instruction) throws GenerationException {
        if (instruction.hasOperand()) {
            generateAdr(instruction);
        } else {
            generateNoOp(instruction);
        }
    }

    private void generateValueOp(Instruction instruction) {
        values.add(instruction.operand().toUpperCase(Locale.ROOT));
    }

    private void generateAdr(Instruction instruction) throws GenerationException {
        generateNoOp(instruction);
        emitAddress(collectingLabels ? 0 : resolveAddress(instruction));
    }

    private void generateNoOp(Instruction instruction) {
        machineCode.add(INSTRUCTIONS.get(instruction.mnemonic()).opcode());
    }

    //if operand is registered in labels, label address is used
    private int resolveAddress(Instruction instruction) throws GenerationException {
        String operand = instruction.operand();
        Integer labelAddress = labels.get(operand.toUpperCase(Locale.ROOT));
        int address = labelAddress != null ? labelAddress : Integer.parseInt(operand, HEX_RADIX);

        if (address >= MEMORY_SIZE) {
            throw new GenerationException(instruction.lineNumber(), "\"" + operand + "\" points behind the memory (address " + address + ")");
        }
        return address;
    }

    private void emitAddress(int address) {
        String hex = String.format("%02X", address); // always two uppercase digits
        machineCode.add(String.valueOf(hex.charAt(0)));
        machineCode.add(String.valueOf(hex.charAt(1)));
    }
}