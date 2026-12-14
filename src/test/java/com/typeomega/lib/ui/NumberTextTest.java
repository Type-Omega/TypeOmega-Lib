package com.typeomega.lib.ui;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.BigInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NumberTextTest {

    @Test
    void smallNumbersStayWhole() {
        assertEquals("0", NumberText.compact(0));
        assertEquals("950", NumberText.compact(950));
        assertEquals("-12", NumberText.compact(-12));
    }

    @Test
    void siPrefixes() {
        assertEquals("1.00 k", NumberText.compact(1000));
        assertEquals("1.25 M", NumberText.compact(1_250_000));
        assertEquals("9.22 E", NumberText.compact(Long.MAX_VALUE));
        assertEquals("-2.50 G", NumberText.compact(-2_500_000_000L));
    }

    @Test
    void roundingCarriesToTheNextPrefix() {
        assertEquals("1.00 M", NumberText.compact(999_999));
    }

    @Test
    void bigIntegersPastLongUseZettaYottaThenScientific() {
        assertEquals("1.00 Z", NumberText.compact(BigInteger.TEN.pow(21)));
        assertEquals("1.00 Y", NumberText.compact(BigInteger.TEN.pow(24)));
        assertEquals("1.20e27", NumberText.compact(new BigInteger("1200000000000000000000000000")));
        assertEquals("1.00e30", NumberText.scientific(new BigDecimal(BigInteger.TEN.pow(30))));
    }

    @Test
    void unitsFollowThePrefix() {
        assertEquals("2.00 MEU/t", NumberText.compact(BigInteger.valueOf(2_000_000), "EU/t"));
        assertEquals("512 EU/t", NumberText.compact(BigInteger.valueOf(512), "EU/t"));
    }
}
