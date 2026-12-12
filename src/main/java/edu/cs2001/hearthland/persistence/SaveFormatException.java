package edu.cs2001.hearthland.persistence;

/**
 * A save file is missing, unreadable, malformed, of an unsupported version, or describes an
 * inconsistent game. The message is user-facing.
 */
public class SaveFormatException extends Exception {

    private static final long serialVersionUID = 1L;

    public SaveFormatException(String message) {
        super(message);
    }

    public SaveFormatException(String message, Throwable cause) {
        super(message, cause);
    }
}
