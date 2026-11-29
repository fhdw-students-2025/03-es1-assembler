package project;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import project.records.Instruction;
import project.records.SourceLine;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SyntaxCheckerTest {

    private final SyntaxChecker checker = new SyntaxChecker();

    // Builds the instructions the same way the Assembler does, line numbers start at 1
    private static List<Instruction> program(String... lines) {
        List<Instruction> instructions = new ArrayList<>();
        for (int i = 0; i < lines.length; i++) {
            instructions.add(Instruction.parse(new SourceLine(i + 1, lines[i])));
        }
        return instructions;
    }

    private List<String> errorsFor(String... lines) {
        checker.checkSyntax(program(lines));
        return checker.getErrors();
    }

    private static void assertSingleErrorInLine(int lineNumber, List<String> errors) {
        assertEquals(1, errors.size(), "expected exactly one error, got " + errors);
        assertTrue(errors.getFirst().startsWith("Line " + lineNumber + ":"), errors.getFirst());
    }

    // ---------- Valid programs ----------

    @Test
    void programUsingEveryInstructionHasNoErrors() {
        List<String> errors = errorsFor(
                "AND", "OR", "NOT", "ADD", "SUB", "MUL", "RES1", "RES2",
                "JUMP 00", "JUMPC 00", "JUMPO 00", "JUMPZ 00",
                "LOAD 00", "SWAP", "SAVE 00",
                "CALL 00", "CALL",
                "SET 0");

        assertEquals(List.of(), errors);
    }

    @Test
    void emptyProgramHasNoErrors() {
        assertEquals(List.of(), errorsFor());
    }

    // Edge cases: lowest and highest address and value, lower case hex digits
    @ParameterizedTest
    @ValueSource(strings = {"LOAD 00", "LOAD FF", "LOAD ff", "SET 0", "SET F", "SET f"})
    void operandsAtTheBoundariesAreValid(String line) {
        assertEquals(List.of(), errorsFor(line));
    }

    // ---------- Wrong mnemonic or operands ----------

    @Test
    void unknownMnemonicIsReportedWithLineNumber() {
        assertEquals(List.of("Line 2: unknown mnemonic \"NOP\""), errorsFor("ADD", "NOP"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"AND", "OR", "NOT", "ADD", "SUB", "MUL", "RES1", "RES2", "SWAP"})
    void instructionWithoutOperandRejectsOperand(String mnemonic) {
        assertSingleErrorInLine(1, errorsFor(mnemonic + " 05"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"JUMP", "JUMPC", "JUMPO", "JUMPZ", "LOAD", "SAVE"})
    void instructionWithAddressRequiresOperand(String mnemonic) {
        assertSingleErrorInLine(1, errorsFor(mnemonic));
    }

    // too short, too long, not hex, two operands
    @ParameterizedTest
    @ValueSource(strings = {"LOAD F", "LOAD 100", "LOAD G0", "LOAD F0 F1"})
    void invalidAddressIsRejected(String line) {
        assertSingleErrorInLine(1, errorsFor(line));
    }

    // two digits, not hex, missing, two operands
    @ParameterizedTest
    @ValueSource(strings = {"SET 10", "SET G", "SET", "SET 1 2"})
    void invalidSetValueIsRejected(String line) {
        assertSingleErrorInLine(1, errorsFor(line));
    }

    // ---------- CALL: "CALL adr" calls, "CALL" returns ----------

    @Test
    void twoCallsOneAfterAnotherAreValid() {
        assertEquals(List.of(), errorsFor("CALL 20", "ADD", "CALL", "CALL 30", "CALL"));
    }

    @Test
    void returnWithoutCallIsRejected() {
        assertSingleErrorInLine(1, errorsFor("CALL"));
    }

    @Test
    void callThatIsNeverClosedIsRejected() {
        assertEquals(List.of("Line 1: \"CALL\" has no returning \"CALL\" in the program"), errorsFor("CALL 20"));
    }

    @Test
    void severalRoutinesAndCallsAreValid() {
        assertEquals(List.of(), errorsFor(
                "CALL first", "CALL second", "CALL first", "halt:", "JUMP halt",
                "first:", "ADD", "CALL", "second:", "SUB", "CALL"));
    }

    @Test
    void routineMayStandBeforeItsCall() {
        assertEquals(List.of(), errorsFor(
                "JUMP main", "routine:", "ADD", "CALL", "main:", "CALL routine", "halt:", "JUMP halt"));
    }

    @Test
    void nestedCallIsRejectedOuterRoutineFirst() {
        assertEquals(List.of("Line 5: nested \"CALL\" inside routine \"OUTER\" is not supported"), errorsFor(
                "CALL outer", "halt:", "JUMP halt",
                "outer:", "CALL inner", "CALL", "inner:", "ADD", "CALL"));
    }

    @Test
    void nestedCallIsRejectedInnerRoutineFirst() {
        assertSingleErrorInLine(8, errorsFor(
                "CALL outer", "halt:", "JUMP halt",
                "inner:", "ADD", "CALL", "outer:", "CALL inner", "CALL"));
    }

    @Test
    void recursionIsRejected() {
        assertSingleErrorInLine(4, errorsFor(
                "CALL routine", "JUMP 03", "routine:", "CALL routine", "CALL"));
    }

    // The return of the first routine must not count for the second one
    @Test
    void everyRoutineNeedsItsOwnReturn() {
        assertEquals(List.of("Line 7: routine \"SECOND\" has no returning \"CALL\""), errorsFor(
                "CALL first", "CALL second", "JUMP 06", "first:", "ADD", "CALL", "second:", "SUB"));
    }

    @Test
    void routineThatIsCalledTwiceReportsItsErrorOnce() {
        assertSingleErrorInLine(4, errorsFor("CALL routine", "CALL routine", "JUMP 06", "routine:", "ADD"));
    }

    // The line could be the return, so neither a nested call nor a missing return may be reported
    @ParameterizedTest
    @ValueSource(strings = {"CALL ;return", "CALL ; return", "CALL ZZ", "CALL ZZ QQ"})
    void unclearCallInsideARoutineOnlyHasItsOwnError(String line) {
        assertSingleErrorInLine(6, errorsFor("CALL routine", "halt:", "JUMP halt", "routine:", "ADD", line));
    }

    @ParameterizedTest
    @ValueSource(strings = {"CALL", "CALL 20"})
    void unclearCallMayBeTheMissingCounterpart(String line) {
        assertSingleErrorInLine(2, errorsFor(line, "CALL ;text"));
    }

    @Test
    void unclearCallDoesNotHideErrorsOfOtherRoutines() {
        assertEquals(List.of("Line 5", "Line 6", "Line 7"), errorsFor(
                "CALL first", "CALL second", "JUMP 06", "first:", "CALL ;return", "second:", "CALL first")
                .stream().map(error -> error.split(":")[0]).toList());
    }

    // The first operand shows that line 5 is a call
    @Test
    void callWithSurplusOperandDoesNotHideOtherCallErrors() {
        assertEquals(List.of(
                "Line 4: routine \"ROUTINE\" has no returning \"CALL\"",
                "Line 5: \"CALL\" takes at most one address operand",
                "Line 5: nested \"CALL\" inside routine \"ROUTINE\" is not supported",
                "Line 6: nested \"CALL\" inside routine \"ROUTINE\" is not supported"), errorsFor(
                "CALL routine", "halt:", "JUMP halt", "routine:", "CALL 20 30", "CALL routine"));
    }

    // ---------- Upper case: only ASCII letters, independent of the system language ----------

    // In upper case these would be STRASSE, HAST and FIRST
    @ParameterizedTest
    @ValueSource(strings = {"stra\u00DFe:", "ha\u017Ft:", "\uFB01rst:"})
    void labelNameIsCheckedInItsOriginalSpelling(String line) {
        List<String> errors = errorsFor(line);

        assertSingleErrorInLine(1, errors);
        assertTrue(errors.getFirst().contains("invalid label name"), errors.getFirst());
    }

    @Test
    void undefinedRoutineIsOnlyReportedAsUndefinedLabel() {
        assertSingleErrorInLine(1, errorsFor("CALL nowhere", "CALL"));
    }

    // ---------- Behaviour of the checker itself ----------

    @Test
    void allErrorsAreCollectedNotOnlyTheFirst() {
        List<String> errors = errorsFor("NOP", "ADD 1", "LOAD");

        assertEquals(3, errors.size(), errors.toString());
        assertTrue(errors.get(0).startsWith("Line 1:"));
        assertTrue(errors.get(1).startsWith("Line 2:"));
        assertTrue(errors.get(2).startsWith("Line 3:"));
    }

    // The errors come from three checks that run one after another: instructions (2, 10), labels (1), calls (6, 4).
    // Line 10 comes after line 6 only if the numbers are not compared as text.
    @Test
    void errorsAreSortedByLineNumber() {
        assertEquals(List.of(
                "Line 1: undefined label \"nowhere\"",
                "Line 2: unknown mnemonic \"NOP\"",
                "Line 4: routine \"OUTER\" has no returning \"CALL\"",
                "Line 6: nested \"CALL\" inside routine \"OUTER\" is not supported",
                "Line 10: \"ADD\" takes no operand"), errorsFor(
                "JUMP nowhere", "NOP", "CALL outer", "outer:", "ADD",
                "CALL outer", "ADD", "ADD", "ADD", "ADD 1"));
    }

    // Line 2 has three errors, they keep the order in which they were found
    @Test
    void errorsInTheSameLineKeepTheirOrder() {
        assertEquals(List.of(
                "Line 1: label \"ADD:\" must not be named like an instruction",
                "Line 2: label \"ADD:\" must not be named like an instruction",
                "Line 2: label \"ADD:\" is already defined in line 1",
                "Line 2: label definition \"ADD:\" takes no operand"), errorsFor("ADD:", "ADD: x"));
    }

    // The first run leaves an error and an open CALL behind, the second run must not see either
    @Test
    void checkerCanBeReused() {
        errorsFor("NOP", "CALL 20");

        assertEquals(List.of(), errorsFor("ADD"));
    }
}
