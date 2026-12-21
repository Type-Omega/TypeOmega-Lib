package com.typeomega.lib.data;

import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class Int128DecimalTest {

    @Test
    void signedLimitsRoundTripAndInvalidFieldsUseTheFallback() {
        var limit = BigInteger.ONE.shiftLeft(127);
        var sentinel = new Int128(17);
        for (var value : List.of(limit.negate(), limit.subtract(BigInteger.ONE), BigInteger.valueOf(Long.MIN_VALUE),
                BigInteger.valueOf(Long.MAX_VALUE), BigInteger.ZERO, BigInteger.ONE.negate())) {
            var text = Int128.fromBigInteger(value).toString();
            assertEquals(value, Int128.fromString(text, sentinel).toBigInteger());
        }
        assertEquals(12L, Int128.fromString("  +0012  ", sentinel).longValue());
        for (String invalid : List.of("--1", "++1", "+-1", "-+1", "", "+", "-", "1.0", limit.toString(),
                limit.negate().subtract(BigInteger.ONE).toString(), limit.shiftLeft(1).toString())) {
            assertSame(sentinel, Int128.fromString(invalid, sentinel), invalid);
            assertThrows(NumberFormatException.class, () -> Int128.fromString(invalid), invalid);
        }
        assertEquals(Int128.MIN_VALUE, Int128.MAX_VALUE.copy().add(1L));
    }
}
