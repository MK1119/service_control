package com.sc.common.core.domain;

import lombok.Data;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * Pagination response result.
 *
 * @param <T> the type of the row data
 */
@Data
public class PageResult<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /** List of rows for the current page */
    private List<T> rows;

    /** Total number of records */
    private long total;

    /** Default constructor */
    public PageResult() {
        this.rows = Collections.emptyList();
        this.total = 0;
    }

    /**
     * Creates a page result with rows and total count.
     *
     * @param rows  the list of records
     * @param total the total number of records
     */
    public PageResult(List<T> rows, long total) {
        this.rows = rows;
        this.total = total;
    }
}
