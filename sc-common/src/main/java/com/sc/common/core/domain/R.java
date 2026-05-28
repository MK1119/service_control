package com.sc.common.core.domain;

import lombok.Data;

import java.io.Serializable;

/**
 * Unified response wrapper.
 *
 * @param <T> the type of the response data
 */
@Data
public class R<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Success code */
    public static final int SUCCESS_CODE = 200;

    /** Failure code */
    public static final int FAIL_CODE = 500;

    /** Response code */
    private int code;

    /** Response message */
    private String msg;

    /** Response data */
    private T data;

    /**
     * Creates a successful response with no data.
     */
    public static <T> R<T> success() {
        return success(null);
    }

    /**
     * Creates a successful response with data.
     *
     * @param data the response data
     */
    public static <T> R<T> success(T data) {
        R<T> r = new R<>();
        r.setCode(SUCCESS_CODE);
        r.setMsg("success");
        r.setData(data);
        return r;
    }

    /**
     * Creates a successful response with a custom message and data.
     *
     * @param msg  the response message
     * @param data the response data
     */
    public static <T> R<T> success(String msg, T data) {
        R<T> r = new R<>();
        r.setCode(SUCCESS_CODE);
        r.setMsg(msg);
        r.setData(data);
        return r;
    }

    /**
     * Creates a failed response with the default failure code.
     *
     * @param msg the error message
     */
    public static <T> R<T> error(String msg) {
        return error(FAIL_CODE, msg);
    }

    /**
     * Creates a failed response with a custom code and message.
     *
     * @param code the error code
     * @param msg  the error message
     */
    public static <T> R<T> error(int code, String msg) {
        R<T> r = new R<>();
        r.setCode(code);
        r.setMsg(msg);
        return r;
    }
}
