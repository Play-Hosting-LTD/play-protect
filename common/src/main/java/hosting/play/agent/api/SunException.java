package hosting.play.agent.api;

import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.checkerframework.checker.nullness.qual.Nullable;

/**
 * Thrown when sun answers a request with an error status
 * @author santio
 */
@Getter
@Accessors(fluent = true)
public final class SunException extends RuntimeException {
    public static final int UNAUTHORIZED = 401;
    public static final int SUSPENDED = 403;
    public static final int NOT_FOUND = 404;
    public static final int RATE_LIMITED = 429;

    private final int status;

    public SunException(int status, String message) {
        super(message);
        this.status = status;
    }

    /**
     * Unwraps the cause of a failed future
     * @param error the error a future completed with
     * @return the underlying cause
     */
    public static Throwable unwrap(Throwable error) {
        Throwable current = error;

        while ((current instanceof CompletionException || current instanceof ExecutionException) && current.getCause() != null) {
            current = current.getCause();
        }

        return current;
    }

    /**
     * Gets the status of a failed sun request
     * @param error the error a future completed with
     * @return the status sun answered with, or null if the request did not reach sun
     */
    public static @Nullable Integer statusOf(Throwable error) {
        return unwrap(error) instanceof SunException exception ? exception.status : null;
    }
}
