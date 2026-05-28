package com.sc.common.exception;

import lombok.Getter;

/**
 * Business-level exception thrown when a service rule is violated.
 */
@Getter
public class ServiceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Error code identifying the type of failure */
    private final int code;

    /**
     * Creates a ServiceException with a message and the default error code (500).
     *
     * @param message the error message
     */
    public ServiceException(String message) {
        this(500, message);
    }

    /**
     * Creates a ServiceException with a code and message.
     *
     * @param code    the error code
     * @param message the error message
     */
    public ServiceException(int code, String message) {
        super(message);
        this.code = code;
    }
}
