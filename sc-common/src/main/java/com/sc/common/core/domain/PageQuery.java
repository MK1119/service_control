package com.sc.common.core.domain;

import lombok.Data;

import java.io.Serializable;

/**
 * Pagination request parameters.
 */
@Data
public class PageQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Page number (1-based) */
    private Integer pageNum = 1;

    /** Page size */
    private Integer pageSize = 10;
}
