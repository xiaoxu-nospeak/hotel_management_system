package com.hotel.management.util;

import java.math.BigDecimal;

/**
 * JPA 聚合查询结果安全转换工具。
 * <p>
 * MySQL + Hibernate 的 SUM()/AVG() 可能返回 Double、Long 或 BigDecimal，
 * 直接强转 (BigDecimal) 会抛 ClassCastException。
 * 本工具通过 Number 抽象基类安全转换。
 */
public final class BigDecimalHelper {

    private BigDecimalHelper() {}

    /**
     * 将 JPA Object[] 中的元素安全转为 BigDecimal。
     * null → BigDecimal.ZERO，Number 子类 → BigDecimal，其他 → toString 解析。
     */
    public static BigDecimal toBigDecimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal) return (BigDecimal) value;
        if (value instanceof Number) return BigDecimal.valueOf(((Number) value).doubleValue());
        try {
            return new BigDecimal(value.toString());
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }
}
