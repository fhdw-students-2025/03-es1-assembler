package project.records;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public record Instruction(int lineNumber, String mnemonic, List<String> operands) {
    private static final String WHITESPACE = "\\s+";

    public static Instruction parse(SourceLine sourceLine) {
        String[] tokens = sourceLine.text().split(WHITESPACE);
        List<String> operands = List.of(Arrays.copyOfRange(tokens, 1, tokens.length));
        return new Instruction(sourceLine.lineNumber(), upperCase(tokens[0]), operands);
    }

    // Independent of the system language, Turkish would turn "i" into a dotted "I".
    // Other than ASCII text stays as it is, so that "ß" does not become a valid "SS".
    private static String upperCase(String text) {
        boolean isAscii = text.chars().allMatch(character -> character < 128);
        return isAscii ? text.toUpperCase(Locale.ROOT) : text;
    }

    public boolean hasOperand() {
        return !operands.isEmpty();
    }

    public String operand() {
        return operands.getFirst();
    }

}
