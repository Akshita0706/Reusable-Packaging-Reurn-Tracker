/**
 * Custom exception for packaging tracker validation and business rule errors.
 */
public class PackagingException extends Exception {
    public PackagingException(String message) {
        super(message);
    }
}
