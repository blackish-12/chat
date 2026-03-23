package common;

/**
 * Custom exceptions for KYU Chat Application
 * @author SPC 2206 - Case Study 3
 */
public class ChatExceptions {

    /** Thrown when a username is already in use */
    public static class DuplicateUsernameException extends Exception {
        public DuplicateUsernameException(String username) {
            super("Username '" + username + "' is already taken.");
        }
    }

    /** Thrown when a username contains invalid characters */
    public static class InvalidUsernameException extends Exception {
        public InvalidUsernameException(String username) {
            super("Username '" + username + "' is invalid. Use 3-20 alphanumeric characters or underscores.");
        }
    }

    /** Thrown when attempting to message a user who doesn't exist */
    public static class UserNotFoundException extends Exception {
        public UserNotFoundException(String username) {
            super("User '" + username + "' is not currently online.");
        }
    }

    /** Thrown when server cannot be reached */
    public static class ServerUnavailableException extends Exception {
        public ServerUnavailableException(String host, int port) {
            super("Cannot connect to server at " + host + ":" + port + ". Server may be offline.");
        }
    }

    /** Thrown when a message is empty or too long */
    public static class InvalidMessageException extends Exception {
        private static final int MAX_LENGTH = 2000;
        public InvalidMessageException(String reason) {
            super("Invalid message: " + reason);
        }
        public static void validate(String message) throws InvalidMessageException {
            if (message == null || message.trim().isEmpty()) {
                throw new InvalidMessageException("Message cannot be empty.");
            }
            if (message.length() > MAX_LENGTH) {
                throw new InvalidMessageException("Message exceeds maximum length of " + MAX_LENGTH + " characters.");
            }
        }
    }

    /** Thrown when a file transfer fails */
    public static class FileTransferException extends Exception {
        public FileTransferException(String filename, String reason) {
            super("File transfer failed for '" + filename + "': " + reason);
        }
    }
}
