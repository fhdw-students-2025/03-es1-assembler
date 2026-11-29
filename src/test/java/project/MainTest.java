package project;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import picocli.CommandLine;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Runs the command line program: exit code, messages and whether an output file is written. */
class MainTest {

    @TempDir
    private Path dir;

    private Path source;
    private Path output;

    private final ByteArrayOutputStream err = new ByteArrayOutputStream();
    private final PrintStream originalErr = System.err;
    private final InputStream originalIn = System.in;

    @BeforeEach
    void setUp() {
        source = dir.resolve("program.asm");
        output = dir.resolve("program.hex");
        System.setErr(new PrintStream(err, true, StandardCharsets.UTF_8));
        answerPrompt(""); // an unexpected prompt must not block the test run
    }

    @AfterEach
    void tearDown() {
        System.setErr(originalErr);
        System.setIn(originalIn);
    }

    private int run(String... lines) throws Exception {
        Files.write(source, List.of(lines));
        return execute();
    }

    private int execute() {
        return new CommandLine(new Main()).execute(source.toString(), output.toString());
    }

    private String messages() {
        return err.toString(StandardCharsets.UTF_8);
    }

    private void answerPrompt(String answer) {
        System.setIn(new ByteArrayInputStream(answer.getBytes(StandardCharsets.UTF_8)));
    }

    private void assertNoCrash() {
        assertFalse(messages().contains("\tat "), "stack trace printed:\n" + messages());
        assertFalse(messages().contains("Exception"), messages());
    }

    private void assertErrorInLine(int lineNumber, int exitCode) {
        assertNotEquals(0, exitCode);
        assertNoCrash();
        assertTrue(messages().contains("Line " + lineNumber + ":"), messages());
        assertFalse(Files.exists(output), "no output file may be written");
    }

    // ---------- Successful run ----------

    @Test
    void validProgramIsWritten() throws Exception {
        assertEquals(0, run("ADD"));
        assertEquals("", messages());
        assertEquals("3", Files.readAllLines(output).getFirst());
    }

    // ---------- Errors in the program: message with line number, no crash, no output ----------

    @ParameterizedTest
    @ValueSource(strings = {"NOP", "LOAD", "LOAD F", "LOAD 100", "LOAD GG", "SET 10", "SET -1",
            "ADD 05", "ADD ; text", "JUMP nowhere", "CALL", "ADD:", "loop: ADD"})
    void errorIsReportedWithItsLineNumber(String line) throws Exception {
        assertErrorInLine(3, run("ADD", "; comments count as lines", line));
    }

    @ParameterizedTest
    @ValueSource(strings = {"CALL ZZ QQ", "CALL ; text"})
    void returnWithExtraOperandsDoesNotCrash(String line) throws Exception {
        assertErrorInLine(2, run("CALL 20", line));
    }

    @Test
    void callThatIsNeverClosedHasALineNumber() throws Exception {
        assertErrorInLine(2, run("ADD", "CALL 20"));
    }

    // Cell 257 is the first that does not fit
    @Test
    void programThatIsTooLargeHasALineNumber() throws Exception {
        assertErrorInLine(257, run(Collections.nCopies(257, "ADD").toArray(String[]::new)));
    }

    // 255 instructions and one SET fill the memory, the second SET does not fit
    @Test
    void setThatDoesNotFitHasALineNumber() throws Exception {
        String[] lines = Collections.nCopies(257, "SET 1").toArray(String[]::new);
        Arrays.fill(lines, 0, 255, "ADD");

        assertErrorInLine(257, run(lines));
    }

    // The label stands behind the last cell, so its address 100 can't be encoded
    @Test
    void labelBehindTheMemoryHasALineNumber() throws Exception {
        String[] lines = Collections.nCopies(255, "ADD").toArray(String[]::new);
        lines[0] = "JUMP end";
        lines[254] = "end:";

        assertErrorInLine(1, run(lines));
    }

    // ---------- File handling ----------

    @Test
    void missingSourceFile() {
        assertEquals(1, execute());
        assertTrue(messages().contains("No file found"), messages());
        assertNoCrash();
    }

    @Test
    void missingArguments() {
        assertEquals(2, new CommandLine(new Main()).execute());
        assertNoCrash();
    }

    @Test
    void sourceAndOutputMustDiffer() throws Exception {
        Files.writeString(source, "ADD\n");

        assertEquals(2, new CommandLine(new Main()).execute(source.toString(), source.toString()));
        assertEquals("ADD\n", Files.readString(source));
    }

    // The overwrite prompt would be pointless, because the run can't succeed
    private void assertFailsWithoutPrompt(int exitCode, String message) {
        assertEquals(1, exitCode);
        assertNoCrash();
        assertTrue(messages().contains(message), messages());
        assertFalse(messages().contains("Overwrite?"), messages());
    }

    @Test
    void sourceIsADirectory() throws Exception {
        Files.writeString(output, "old");
        source = dir;

        assertFailsWithoutPrompt(execute(), "Source is a directory");
    }

    @Test
    void sourceIsNotReadable() throws Exception {
        Files.writeString(source, "ADD");
        Files.writeString(output, "old");
        assumeTrue(source.toFile().setReadable(false) && !Files.isReadable(source));

        assertFailsWithoutPrompt(execute(), "Source file is not readable");
    }

    @Test
    void outputIsADirectory() throws Exception {
        output = Files.createDirectory(dir.resolve("folder"));

        assertFailsWithoutPrompt(run("ADD"), "Output is a directory");
    }

    @Test
    void outputIsNotWritable() throws Exception {
        Files.writeString(output, "old");
        assumeTrue(output.toFile().setWritable(false) && !Files.isWritable(output));

        assertFailsWithoutPrompt(run("ADD"), "Output file is not writable");
        assertEquals("old", Files.readString(output));
    }

    @Test
    void outputFolderDoesNotExist() throws Exception {
        output = dir.resolve("missing").resolve("program.hex");

        assertFailsWithoutPrompt(run("ADD"), "Output folder does not exist");
    }

    @Test
    void outputFolderIsNotWritable() throws Exception {
        Path folder = Files.createDirectory(dir.resolve("folder"));
        output = folder.resolve("program.hex");
        assumeTrue(folder.toFile().setWritable(false) && !Files.isWritable(folder));

        assertFailsWithoutPrompt(run("ADD"), "I/O error");
    }

    @ParameterizedTest
    @ValueSource(strings = {"n\n", "\n", ""})
    void existingOutputIsKeptWithoutConfirmation(String answer) throws Exception {
        Files.writeString(output, "old");
        answerPrompt(answer);

        assertEquals(1, run("ADD"));
        assertEquals("old", Files.readString(output));
    }

    @ParameterizedTest
    @ValueSource(strings = {"y\n", "YES\n"})
    void existingOutputIsOverwrittenAfterConfirmation(String answer) throws Exception {
        Files.writeString(output, "old");
        answerPrompt(answer);

        assertEquals(0, run("ADD"));
        assertEquals("3", Files.readAllLines(output).getFirst());
    }

    // Windows editors may write a byte order mark in front of the first line
    @Test
    void byteOrderMarkIsIgnored() throws Exception {
        assertEquals(0, run("﻿ADD"));
    }
}
