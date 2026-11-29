package project;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import project.constants.InstructionSet;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Assembles every package in testpackages/ and compares the result with its program.hex. */
class TestPackagesTest {

    private static final Path PACKAGES = Path.of("testpackages");

    // Undefined in the ALU, so there are no expected values to test
    private static final Set<String> WITHOUT_PACKAGE = Set.of("RES1", "RES2");

    @TempDir
    private Path dir;

    static List<String> packages() throws IOException {
        try (Stream<Path> paths = Files.list(PACKAGES)) {
            return paths.filter(Files::isDirectory).map(path -> path.getFileName().toString()).sorted().toList();
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("packages")
    void packageIsTranslatedToTheExpectedMachineCode(String name) throws Exception {
        Path folder = PACKAGES.resolve(name);
        Path output = dir.resolve("program.hex");

        new Assembler().assemble(folder.resolve("program.asm"), output);

        assertEquals(Files.readAllLines(folder.resolve("program.hex")), Files.readAllLines(output));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("packages")
    void expectedValuesAreComplete(String name) throws IOException {
        String expected = String.join(" ", Files.readAllLines(PACKAGES.resolve(name).resolve("expected.txt")));

        assertTrue(expected.matches("A=[0-9A-Fx] B=[0-9A-Fx] C=[01x] V=[01x] Z=[01x] E=[01x]"), expected);
    }

    @Test
    void everyInstructionIsUsedByAPackage() throws IOException {
        Set<String> missing = new TreeSet<>(InstructionSet.INSTRUCTIONS.keySet());
        missing.removeAll(WITHOUT_PACKAGE);
        for (String name : packages()) {
            for (String line : Files.readAllLines(PACKAGES.resolve(name).resolve("program.asm"))) {
                missing.remove(line.split("\\s+")[0]);
            }
        }

        assertEquals(Set.of(), missing);
    }
}
