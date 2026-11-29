package project;

import project.constants.InstructionType;
import project.records.Instruction;
import project.records.InstructionDefinition;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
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
    private final List<Instruction> labelUses = new ArrayList<>();

    private static final String LABEL_NAME_PATTERN = "[A-Za-z_][A-Za-z0-9_]{2,}";
    private static final String LABEL_SUFFIX = ":";
    private static final String HEX_PATTERN = "[0-9A-Fa-f]+";
    private static final String ADDRESS_PATTERN = "[0-9A-Fa-f]{2}";
    private static final String VALUE_PATTERN = "[0-9A-Fa-f]";
    private static final String ERROR_PREFIX = "Line ";

    private record SyntaxError(int lineNumber, String message) {}

    private final List<SyntaxError> errors = new ArrayList<>();

    public void checkSyntax(List<Instruction> instructions) {
        definedLabels.clear();
        labelUses.clear();
        errors.clear();

        for (Instruction instruction : instructions) {
            checkInstruction(instruction);
        }

        checkLabelUses();
        checkCalls(instructions);
    }

    // Runs last, because a label may be defined after its use
    private void checkLabelUses() {
        for (Instruction instruction : labelUses) {
            String name = instruction.operand();
            if (!definedLabels.containsKey(name.toUpperCase(Locale.ROOT))) {
                String hint = name.matches(HEX_PATTERN) ? " (an address has exactly two hex digits 00-FF)" : "";
                addError(instruction.lineNumber(), "undefined label \"" + name + "\"" + hint);
            }
        }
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
        if (mnemonic.endsWith(LABEL_SUFFIX)) {
            return InstructionType.JUMP_TOKEN;
        }
        InstructionDefinition definition = INSTRUCTIONS.get(mnemonic);
        return definition == null ? null : definition.instructionType();
    }

    // Only the operand is checked here, calls and returns are matched in checkCalls
    private void validateOptionalAddress(Instruction instruction) {
        if (instruction.operands().size() > 1) {
            addError(instruction.lineNumber(),
                    "\"" + instruction.mnemonic() + "\" takes at most one address operand");
        } else if (instruction.hasOperand()) {
            checkAddressOrLabel(instruction);
        }
    }

    // The hardware stores one return address, so a called routine must not call another one.
    // Runs last, because a routine may stand before or after its call.
    private void checkCalls(List<Instruction> instructions) {
        List<Instruction> calls = instructions.stream().filter(this::isCall).toList();
        List<Instruction> returns = instructions.stream().filter(this::isReturn).toList();
        // It could be the call or the return that is missing, and it already has its own error
        boolean hasMalformedCall = instructions.stream().anyMatch(this::isMalformedCall);

        if (calls.isEmpty() && !hasMalformedCall) {
            returns.forEach(instruction -> addError(instruction.lineNumber(),
                    "\"CALL\" without an address returns from a routine, but no routine is called"));
        }

        Set<String> checkedRoutines = new HashSet<>();
        Set<Integer> nestedCallLines = new HashSet<>();
        for (Instruction call : calls) {
            String name = call.operand().toUpperCase(Locale.ROOT);
            if (definedLabels.containsKey(name)) {
                if (checkedRoutines.add(name)) {
                    checkRoutine(name, instructions, nestedCallLines);
                }
            } else if (isValidAddress(call.operand()) && returns.isEmpty() && !hasMalformedCall) {
                addError(call.lineNumber(), "\"CALL\" has no returning \"CALL\" in the program");
            }
        }
    }

    // Reads from the label to the first return. Jumps inside the routine are not followed.
    // Also stops at an unclear CALL: if it is meant as the return, the routine ends there.
    private void checkRoutine(String name, List<Instruction> instructions, Set<Integer> nestedCallLines) {
        int labelLine = definedLabels.get(name);

        for (Instruction instruction : instructions) {
            if (instruction.lineNumber() < labelLine) {
                continue;
            }
            if (isReturn(instruction) || isUnclearCall(instruction)) {
                return;
            }
            if (isCall(instruction) && nestedCallLines.add(instruction.lineNumber())) {
                addError(instruction.lineNumber(),
                        "nested \"CALL\" inside routine \"" + name + "\" is not supported");
            }
        }
        addError(labelLine, "routine \"" + name + "\" has no returning \"CALL\"");
    }

    // Surplus operands are reported in validateOptionalAddress, the first one shows that it is a call
    private boolean isCall(Instruction instruction) {
        return isOptionalAddress(instruction) && instruction.hasOperand() && isAddressOrLabelName(instruction.operand());
    }

    private boolean isReturn(Instruction instruction) {
        return isOptionalAddress(instruction) && !instruction.hasOperand();
    }

    // Neither a call nor a return, e.g. "CALL ;return"
    private boolean isUnclearCall(Instruction instruction) {
        return isOptionalAddress(instruction) && instruction.hasOperand() && !isAddressOrLabelName(instruction.operand());
    }

    private boolean isMalformedCall(Instruction instruction) {
        return isOptionalAddress(instruction) && (instruction.operands().size() > 1 || isUnclearCall(instruction));
    }

    private boolean isOptionalAddress(Instruction instruction) {
        return resolveType(instruction.mnemonic()) == InstructionType.OPTIONAL_ADDRESS_OPERAND;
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

    private boolean isAddressOrLabelName(String operand) {
        return isValidAddress(operand) || operand.matches(LABEL_NAME_PATTERN);
    }

    private void validateTokenDefinition(Instruction instruction) {
        int lineNumber = instruction.lineNumber();
        String mnemonic = instruction.mnemonic();
        String name = mnemonic.substring(0, mnemonic.length() - LABEL_SUFFIX.length());

        if (!name.matches(LABEL_NAME_PATTERN)) {
            addError(lineNumber, "invalid label name \"" + name
                    + "\" (at least three letters, digits or underscores, not starting with a digit)");
            return;
        }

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
            labelUses.add(instruction);
        } else if (!isValidAddress(operand)) {
            addError(instruction.lineNumber(),
                    "invalid address \"" + operand + "\" (expected two hex digits 00-FF or a label name with at least three characters)");
        }
    }

    private void addError(int lineNumber, String message) {
        errors.add(new SyntaxError(lineNumber, message));
    }

    public List<String> getErrors() {
        return errors.stream()
                .sorted(Comparator.comparingInt(SyntaxError::lineNumber))
                .map(error -> ERROR_PREFIX + error.lineNumber() + ": " + error.message())
                .toList();
    }
}