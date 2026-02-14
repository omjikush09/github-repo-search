package com.example.springgithub.exception;

/**
 * Exception thrown when the GitHub API returns a rate limit exceeded error
 * (HTTP 403).
 */
public class GitHubRateLimitException extends RuntimeException {

    public GitHubRateLimitException(String message) {
        super(message);
    }

    public GitHubRateLimitException(String message, Throwable cause) {
        super(message, cause);
    }
}
