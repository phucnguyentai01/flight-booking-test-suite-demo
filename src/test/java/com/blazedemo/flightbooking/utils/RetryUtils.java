package com.blazedemo.flightbooking.utils;

import java.time.Duration;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Utility class for retrying operations with configurable attempts and delays.
 * <p>
 * This class provides retry mechanisms for flaky operations such as:
 * <ul>
 *   <li>API calls that may fail due to network issues</li>
 *   <li>UI interactions that may fail due to timing issues</li>
 *   <li>Any operation that may need multiple attempts to succeed</li>
 * </ul>
 * </p>
 * <p>
 * Usage examples:
 * <pre>
 * // Retry a supplier operation
 * String result = RetryUtils.retry(() -> performOperation(), 3);
 *
 * // Retry with custom delay
 * boolean success = RetryUtils.retry(() -> checkCondition(), 3, Duration.ofSeconds(2));
 *
 * // Retry with exception handling
 * try {
 *   RetryUtils.retry(() -> riskyOperation(), 5, Duration.ofMillis(500));
 * } catch (RetryException e) {
 *   // Handle final failure
 * }
 * </pre>
 * </p>
 */
public final class RetryUtils {

  private static final Logger logger = LoggerFactory.getLogger(RetryUtils.class);
  private static final int DEFAULT_MAX_ATTEMPTS = 3;
  private static final Duration DEFAULT_DELAY = Duration.ofSeconds(1);

  private RetryUtils() {
  }

  /**
   * Retries a supplier operation with default settings (3 attempts, 1 second delay).
   *
   * @param <T>      the type of result
   * @param supplier the operation to retry
   * @return the result of the operation
   * @throws RetryException if all attempts fail
   */
  public static <T> T retry(Supplier<T> supplier) {
    return retry(supplier, DEFAULT_MAX_ATTEMPTS, DEFAULT_DELAY);
  }

  /**
   * Retries a supplier operation with specified max attempts and default delay.
   *
   * @param <T>          the type of result
   * @param supplier     the operation to retry
   * @param maxAttempts  the maximum number of attempts
   * @return the result of the operation
   * @throws RetryException if all attempts fail
   */
  public static <T> T retry(Supplier<T> supplier, int maxAttempts) {
    return retry(supplier, maxAttempts, DEFAULT_DELAY);
  }

  /**
   * Retries a supplier operation with specified max attempts and delay.
   *
   * @param <T>          the type of result
   * @param supplier     the operation to retry
   * @param maxAttempts  the maximum number of attempts
   * @param delay        the delay between attempts
   * @return the result of the operation
   * @throws RetryException if all attempts fail
   */
  public static <T> T retry(Supplier<T> supplier, int maxAttempts, Duration delay) {
    Exception lastException = null;

    for (int attempt = 1; attempt <= maxAttempts; attempt++) {
      try {
        logger.debug("Retry attempt {}/{}", attempt, maxAttempts);
        return supplier.get();
      } catch (Exception e) {
        lastException = e;
        logger.warn("Attempt {}/{} failed: {}", attempt, maxAttempts, e.getMessage());

        if (attempt < maxAttempts) {
          try {
            Thread.sleep(delay.toMillis());
          } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new RetryException("Retry interrupted", ie);
          }
        }
      }
    }

    throw new RetryException(
        String.format("Operation failed after %d attempts", maxAttempts), lastException);
  }

  /**
   * Retries a boolean supplier operation until it returns true or max attempts reached.
   *
   * @param supplier    the condition to check
   * @param maxAttempts the maximum number of attempts
   * @param delay       the delay between attempts
   * @return true if condition becomes true, false if all attempts exhausted
   */
  public static boolean retryUntilTrue(Supplier<Boolean> supplier, int maxAttempts,
      Duration delay) {
    for (int attempt = 1; attempt <= maxAttempts; attempt++) {
      try {
        if (Boolean.TRUE.equals(supplier.get())) {
          logger.debug("Condition met on attempt {}/{}", attempt, maxAttempts);
          return true;
        }
        logger.debug("Condition not met on attempt {}/{}, retrying...", attempt, maxAttempts);
      } catch (Exception e) {
        logger.warn("Attempt {}/{} threw exception: {}", attempt, maxAttempts, e.getMessage());
      }

      if (attempt < maxAttempts) {
        try {
          Thread.sleep(delay.toMillis());
        } catch (InterruptedException ie) {
          Thread.currentThread().interrupt();
          return false;
        }
      }
    }

    logger.warn("Condition not met after {} attempts", maxAttempts);
    return false;
  }

  /**
   * Exception thrown when all retry attempts are exhausted.
   */
  public static class RetryException extends RuntimeException {

    public RetryException(String message) {
      super(message);
    }

    public RetryException(String message, Throwable cause) {
      super(message, cause);
    }
  }
}

