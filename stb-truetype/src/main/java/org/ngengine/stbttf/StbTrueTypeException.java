package org.ngengine.stbttf;

/**
 * Runtime failure raised by the Java-friendly STB TrueType API.
 */
public class StbTrueTypeException extends RuntimeException {

    public StbTrueTypeException(String message) {
        super(message);
    }

    public StbTrueTypeException(String message, Throwable cause) {
        super(message, cause);
    }
}
