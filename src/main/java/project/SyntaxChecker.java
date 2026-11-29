package project;

import project.constants.InstructionType;
import project.records.Instruction;
import project.records.InstructionDefinition;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static project.constants.InstructionSet.*;

public class SyntaxChecker {

    private final Map<InstructionType, Consumer<Instruction>> validateStrategies = Map.of(
            InstructionType.NO_OPERAND, this::validateNoOperand,
            InstructionType.ADDRESS_OPERAND, this::validateAddress,
            InstructionType.VALUE_OPERAND, this::validateValue,
            InstructionType.OPTIONAL_ADDRESS_OPERAND, this::validateOptionalAddress,
            InstructionType.JUMP_TOKEN, this::validateTokenDefinition
    );

    private final Map<String, Integer> definedLabels = new HashMap<>();
    private final Map<String, Integer> usedLabels = new LinkedHashMap<>();

    private static final String LABEL_NAME_PATTERN = "[A-Za-z_][A-Za-z0-9_]{2,}";
    private static final String LABEL_DEFINITION_PATTERN = LABEL_NAME_PATTERN + ":";
    private static final String ADDRESS_PATTERN = "[0-9A-Fa-f]{2}";
    private static final String VALUE_PATTERN = "[0-9A-Fa-f]";
    private static final String ERROR_PREFIX = "Line ";

    private boolean isCallOpen = false;

    private final List<String> errors = new ArrayList<>();

    public void checkSyntax(List<Instruction> instructions) {
        definedLabels.clear();
        usedLabels.clear();
        errors.clear();
        isCallOpen = false;

        for (Instruction instruction : instructions) {
            checkInstruction(instruction);
        }

        if (isCallOpen) {
            errors.add("EOF reached with no closing \"call\"");
        }

        usedLabels.forEach((name, lineNumber) -> {
            if (!definedLabels.containsKey(name)) {
                addError(lineNumber, "undefined label \"" + name + "\"");
            }
        });
    }

    private void checkInstruction(Instruction instruction) {
        String mnemonic = instruction.mnemonic();
        InstructionType instructionType = resolveType(mnemonic);

        if (instructionType == null) {
            addError(instruction.lineNumber(), "unknown mnemonic \"" + mnemonic + "\"");
            return;
        }

        validateStrategies.get(instructionType).accept(instruction);
    }

    private InstructionType resolveType(String mnemonic) {
        if (mnemonic.matches(LABEL_DEFINITION_PATTERN)) {
            return InstructionType.JUMP_TOKEN;
        }
        InstructionDefinition definition = INSTRUCTIONS.get(mnemonic);
        return definition == null ? null : definition.instructionType();
    }

    //CALL can't be called without operand, before being called exactly once with adr operand
    private void validateOptionalAddress(Instruction instruction) {
        int lineNumber = instruction.lineNumber();
        String mnemonic = instruction.mnemonic();

        if (instruction.operands().size() != 1) {
            if (!isCallOpen) {
                addError(lineNumber, "\"" + mnemonic + "\" requires one address operand");
            } else {
                isCallOpen = false;
            }
            return;
        }

        if (isCallOpen) {
            addError(lineNumber, "\"" + mnemonic + "\" cannot be called with an address twice");
            return;
        }

        checkAddressOrLabel(instruction);
        isCallOpen = true;
    }

    private void validateValue(Instruction instruction) {
        if (instruction.operands().size() != 1) {
            addError(instruction.lineNumber(), "\"" + instruction.mnemonic() + "\" requires exactly one value operand");
            return;
        }

        String value = instruction.operand();
        if (!value.matches(VALUE_PATTERN)) {
            addError(instruction.lineNumber(), "invalid value \"" + value + "\" (expected one hex digit 0-F)");
        }
    }

    private void validateAddress(Instruction instruction) {
        if (instruction.operands().size() != 1) {
            addError(instruction.lineNumber(), "\"" + instruction.mnemonic() + "\" requires exactly one address operand");
            return;
        }
        checkAddressOrLabel(instruction);
    }

    private void validateNoOperand(Instruction instruction) {
        if (instruction.hasOperand()) {
            addError(instruction.lineNumber(), "\"" + instruction.mnemonic() + "\" takes no operand");
        }
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private boolean isValidAddress(String adr) {
        return adr.matches(ADDRESS_PATTERN);
    }

    private void validateTokenDefinition(Instruction instruction) {
        int lineNumber = instruction.lineNumber();
        String mnemonic = instruction.mnemonic();
        String name = mnemonic.substring(0, mnemonic.length() - 1).toUpperCase();

        if (INSTRUCTIONS.containsKey(name)) {
            addError(lineNumber, "label \"" + mnemonic + "\" must not be named like an instruction");
        }
        Integer previousLine = definedLabels.putIfAbsent(name, lineNumber); //putIfAbsent returns value if key is not absent
        if (previousLine != null) {
            addError(lineNumber, "label \"" + mnemonic + "\" is already defined in line " + previousLine);
        }
        if (instruction.hasOperand()) {
            addError(lineNumber, "label definition \"" + mnemonic + "\" takes no operand");
        }
    }

    private void checkAddressOrLabel(Instruction instruction) {
        String operand = instruction.operand();

        if (operand.matches(LABEL_NAME_PATTERN)) {
            usedLabels.putIfAbsent(operand.toUpperCase(), instruction.lineNumber());
        } else if (!isValidAddress(operand)) {
            addError(instruction.lineNumber(),
                    "invalid address \"" + operand + "\" (expected two hex digits 00-FF or a label name)");
        }
    }

    private void addError(int lineNumber, String message) {
        errors.add(ERROR_PREFIX + lineNumber + ": " + message);
    }

    public List<String> getErrors() {
        return List.copyOf(errors);
    }
}