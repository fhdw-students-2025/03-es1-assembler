package project.exceptions;

public class GenerationException extends Exception{
    public GenerationException(int lineNumber, String message) {
        super("Line " + lineNumber + ": " + message);
    }
}
