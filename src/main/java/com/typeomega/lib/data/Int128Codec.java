package com.typeomega.lib.data;

import java.math.BigInteger;

/** Conversion between the signed 128-bit representation and external values. */
final class Int128Codec {

    private Int128Codec() {}

    static BigInteger toBigInteger(Int128 number) {
        if (number.isZero()) {
            return BigInteger.ZERO;
        } else {
            byte[] bytes = new byte[16];

            for (int i = 0; i < 8; ++i) {
                bytes[i] = (byte) ((int) (number.getHigh() >>> 56 - i * 8));
            }

            for (int i = 0; i < 8; ++i) {
                bytes[i + 8] = (byte) ((int) (number.getLow() >>> 56 - i * 8));
            }

            return new BigInteger(bytes);
        }
    }

    static Int128 fromBigInteger(BigInteger value) {
        if (value == null) {
            return Int128.ZERO();
        } else if (value.bitLength() > 127) {
            throw new ArithmeticException("BigInteger too large for Int128: " + String.valueOf(value));
        } else if (value.equals(BigInteger.ZERO)) {
            return new Int128(0L, 0L);
        } else if (value.equals(BigInteger.ONE)) {
            return new Int128(0L, 1L);
        } else {
            byte[] bytes = value.toByteArray();
            long high = 0L;
            long low = 0L;
            int len = bytes.length;

            for (int i = 0; i < Math.min(8, len); ++i) {
                int byteIndex = len - 1 - i;
                if (byteIndex >= 0) {
                    low |= (long) (bytes[byteIndex] & 255) << i * 8;
                }
            }

            for (int i = 8; i < Math.min(16, len); ++i) {
                int byteIndex = len - 1 - i;
                if (byteIndex >= 0) {
                    high |= (long) (bytes[byteIndex] & 255) << (i - 8) * 8;
                }
            }

            if (value.signum() < 0 && len < 16) {
                if (len <= 8) {
                    if (len < 8) {
                        low |= -1L << len * 8;
                    }

                    high = -1L;
                } else {
                    high |= -1L << (len - 8) * 8;
                }
            }

            return new Int128(high, low);
        }
    }

    // EN: Overflow can wrap during arithmetic, not when reading signed decimal data.
    // PT: O overflow pode dar a volta na aritmética, mas não na leitura de dados decimais.
    // ZH: 算术运算允许溢出回绕，读取有符号十进制数据时不允许。
    static Int128 fromString(String str) {
        BigInteger value = new BigInteger(str.trim());
        if (value.bitLength() > 127) throw new NumberFormatException("Decimal outside the signed 128-bit range");
        return fromBigInteger(value);
    }

    static Int128 fromString(String str, Int128 defaultValue) {
        if (str == null) return defaultValue;
        try {
            return fromString(str);
        } catch (NumberFormatException ignored) {
            return defaultValue;
        }
    }
}
