package project;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import project.exceptions.SyntaxException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs the whole assembler from source file to output file.
 * The addresses in the expected machine code are counted by hand.
 */
class AssemblerTest {

    private static final int MEMORY_SIZE = 256;

    @TempDir
    private Path dir;

    private List<String> assemble(String... lines) throws Exception {
        Path source = Files.write(dir.resolve("program.asm"), List.of(lines));
        Path output = dir.resolve("program.hex");
        new Assembler().assemble(source, output);
        return Files.readAllLines(output);
    }

    // Compares the first cells, written as one string: "CF0" are the three cells C, F, 0
    private void assertCode(String expected, String... lines) throws Exception {
        List<String> code = assemble(lines);
        assertEquals(expected, String.join("", code.subList(0, expected.length())));
    }

    private void assertSingleErrorInLine(int lineNumber, String... lines) {
        List<String> errors = assertThrows(SyntaxException.class, () -> assemble(lines)).getErrors();
        assertEquals(1, errors.size(), "expected exactly one error, got " + errors);
        assertTrue(errors.getFirst().startsWith("Line " + lineNumber + ":"), errors.getFirst());
    }

    // ---------- Output format: one hex digit per line ----------

    @Test
    void outputHasOneUpperCaseHexDigitPerMemoryCell() throws Exception {
        List<String> code = assemble("load af", "set b");

        assertEquals(MEMORY_SIZE, code.size());
        assertEquals(List.of("C", "A", "F"), code.subList(0, 3));
        assertEquals("B", code.getLast());
        assertTrue(code.stream().allMatch(cell -> cell.matches("[0-9A-F]")), code.toString());
    }

    // ---------- Labels: addresses ----------

    // 00 ADD, 01 SUB (loop), 02 JUMP 01
    @Test
    void backwardLabel() throws Exception {
        assertCode("34801", "ADD", "loop:", "SUB", "JUMP loop");
    }

    // 00 JUMP 04, 03 ADD, 04 SUB (end)
    @Test
    void forwardLabel() throws Exception {
        assertCode("804" + "3" + "4", "JUMP end", "ADD", "end:", "SUB");
    }

    // In Turkish the upper case of "i" is a dotted "I"
    @Test
    void labelsDoNotDependOnTheSystemLanguage() throws Exception {
        Locale original = Locale.getDefault();
        Locale.setDefault(Locale.of("tr", "TR"));
        try {
            assertCode("F06" + "806" + "F", "call Init", "jump INIT", "init:", "call");
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    void labelAtTheFirstAddress() throws Exception {
        assertCode("800", "start:", "JUMP start");
    }

    // Used as "halt" in test programs: 00 ADD, 01 JUMP 01
    @Test
    void jumpToItself() throws Exception {
        assertCode("3801", "ADD", "halt:", "JUMP halt");
    }

    // 00 JUMP 07, 03 ADD (first), 04 JUMP 03, 07 SUB (second)
    @Test
    void severalLabelsInBothDirections() throws Exception {
        assertCode("807" + "3" + "803" + "4",
                "JUMP second", "first:", "ADD", "JUMP first", "second:", "SUB");
    }

    @Test
    void twoLabelsCanNameTheSameAddress() throws Exception {
        assertCode("3" + "801" + "801", "ADD", "one:", "two:", "JUMP one", "JUMP two");
    }

    // CALL with a label: 00 CALL 06, 03 JUMP 03, 06 ADD, 07 CALL (return)
    @Test
    void callWithLabel() throws Exception {
        assertCode("F06" + "803" + "3" + "F",
                "CALL routine", "halt:", "JUMP halt", "routine:", "ADD", "CALL");
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({"JUMP, 8", "JUMPC, 9", "JUMPO, A", "JUMPZ, B", "LOAD, C", "SAVE, E"})
    void everyAddressInstructionAcceptsALabel(String mnemonic, String opcode) throws Exception {
        assertCode("3" + opcode + "01", "ADD", "target:", mnemonic + " target");
    }

    // 31 cells before the label: 1F in hexadecimal, a decimal conversion would give 31
    @Test
    void labelAddressIsHexadecimal() throws Exception {
        String[] lines = new String[33];
        Arrays.fill(lines, "ADD");
        lines[31] = "target:";
        lines[32] = "JUMP target";

        assertCode("3".repeat(31) + "81F", lines);
    }

    // Comments, blank lines, label lines and SET produce no code in front of the label
    @Test
    void linesWithoutCodeDoNotShiftTheAddress() throws Exception {
        assertCode("3801", "; comment", "", "SET 5", "ADD", "  ; comment", "loop:", "JUMP loop");
    }

    @Test
    void labelsAreCaseInsensitive() throws Exception {
        assertCode("3801", "ADD", "Loop:", "JUMP LOOP");
    }

    // 253 cells before the label, JUMP fills the last three cells FD to FF
    @Test
    void labelNearTheEndOfTheMemory() throws Exception {
        String[] lines = Collections.nCopies(255, "ADD").toArray(String[]::new);
        lines[253] = "target:";
        lines[254] = "JUMP target";

        assertEquals(List.of("8", "F", "D"), assemble(lines).subList(253, 256));
    }

    // ---------- Labels: errors ----------

    @Test
    void undefinedLabel() {
        assertSingleErrorInLine(2, "ADD", "JUMP nowhere");
    }

    @Test
    void labelDefinedTwice() {
        assertSingleErrorInLine(3, "loop:", "ADD", "loop:");
    }

    @Test
    void labelNamedLikeAnInstruction() {
        assertSingleErrorInLine(1, "ADD:");
    }

    @ParameterizedTest
    @ValueSource(strings = {"loop: ADD", "loop :", "1loop:", "my-loop:", ":", "L1:", "x:", "AB:"})
    void invalidLabelDefinition(String line) {
        assertSingleErrorInLine(2, "ADD", line);
    }

    @Test
    void everyUseOfAnUndefinedLabelIsReported() {
        List<String> errors = assertThrows(SyntaxException.class,
                () -> assemble("JUMP nowhere", "JUMP nowhere")).getErrors();

        assertEquals(2, errors.size(), errors.toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"JUMP L1", "CALL x", "LOAD go"})
    void shortLabelNameIsRejectedWhereItIsUsed(String line) {
        List<String> errors = assertThrows(SyntaxException.class, () -> assemble("ADD", line)).getErrors();

        assertTrue(errors.getFirst().startsWith("Line 2:"), errors.toString());
    }

    @Test
    void threeCharactersAreEnoughForALabel() throws Exception {
        assertCode("3801", "ADD", "abc:", "JUMP abc");
    }

    // ---------- Comments: only allowed on their own line ----------

    @ParameterizedTest
    @ValueSource(strings = {"ADD ; text", "ADD ;text", "SET 5 ; text", "SET 5;text",
            "LOAD F0 ; text", "LOAD F0;text", "loop: ; text", "CALL 20 ; text"})
    void commentBehindAnInstructionIsRejected(String line) {
        assertSingleErrorInLine(2, "ADD", line);
    }

    @ParameterizedTest
    @ValueSource(strings = {"CALL ; text", "CALL 30 31", "CALL ZZ QQ"})
    void returnWithExtraOperandsIsRejected(String line) {
        assertSingleErrorInLine(2, "CALL 20", line);
    }
}
