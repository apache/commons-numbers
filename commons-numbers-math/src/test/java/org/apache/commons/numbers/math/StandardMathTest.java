/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.commons.numbers.math;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.util.Arrays;
import java.util.SplittableRandom;
import java.util.function.DoubleBinaryOperator;
import java.util.function.DoubleUnaryOperator;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.EnumSource.Mode;

/**
 * Tests for {@link StandardMath}.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class StandardMathTest {
    /**
     * Flag set when reporting to the console. Used for testing.
     * If negative no output is printed.
     */
    private static int reporting = -1;

    /** pi (64 digits). */
    private static final BigDecimal PI =
        new BigDecimal("3.14159265358979323846264338327950288419716939937510582097494459");
    /** Short name for NaN. */
    private static final double nan = Double.NaN;
    /** NaN values: the canonical NaN, and NaNs with the sign bit set (quiet, quiet with all bits set, signalling). */
    private static final double[] NAN_VALUES = {
        nan,
        Double.longBitsToDouble(0xfff8_0000_0000_0000L),
        Double.longBitsToDouble(0xffff_ffff_ffff_ffffL),
        Double.longBitsToDouble(0xfff0_0000_0000_0001L),
    };
    /** NaN values for float (see {@link #NAN_VALUES}). */
    private static final float[] FLOAT_NAN_VALUES = {
        Float.NaN,
        Float.intBitsToFloat(0xffc0_0000),
        Float.intBitsToFloat(0xffff_ffff),
        Float.intBitsToFloat(0xff80_0001),
    };
    /** Short name for infinity. */
    private static final double inf = Double.POSITIVE_INFINITY;
    /** Short name for 0.0. */
    private static final double zero = 0.0;
    /** Short name for 1.0. */
    private static final double one = 1.0;
    /** atanh(1 - 2^-53) correctly rounded. */
    private static final double ATANH_MAX = 18.714973875118524;
    /** Positive integers representable as a double. */
    private static final double[] POSITIVE_INTEGERS = {
        1, 2, 3, 4,
        13, 14, 15, 16,
        42, 43, 44, 45,
        61782346816776L, 61782346816777L, 61782346816778L, 61782346816779L,
        0x1p52, 0x1p52 + 1, 0x1p52 + 2, 0x1p52 + 3,
        0x1p53 - 1, 0x1p53, 0x1p53 + 2, 0x1p53 + 4,
        0x1p54, 0x1p54 + 4,
        Double.MAX_VALUE
    };
    /** Special-case non-zero long integers. */
    private static final long[] LONG_SPECIAL_INTEGERS = {
        1, 2,
        (1L << 31) - 1, 1L << 31, (1L << 31) + 1,
        (1L << 53) - 1, 1L << 53, (1L << 53) + 1,
        Long.MAX_VALUE - 1, Long.MAX_VALUE,
        -1, -2,
        -(1L << 31) + 1, -(1L << 31), -(1L << 31) - 1,
        -(1L << 53) + 1, -(1L << 53), -(1L << 53) - 1,
        Long.MIN_VALUE + 1, Long.MIN_VALUE,
    };

    @FunctionalInterface
    public interface DoubleLongOperator {
        /**
         * Applies this operator to the given operands.
         *
         * @param left the first operand
         * @param right the second operand
         * @return the operator result
         */
        double applyAsDouble(double left, long right);
    }

    /** Define the expected error for a test. */
    private interface TestError {
        /**
         * @return maximum allowed error
         */
        double getTolerance();

        /**
         * @return maximum allowed RMS error
         */
        double getRmsTolerance();
    }

    /**
     * Define the test cases for each resource file.
     * This encapsulates the function to test, the expected maximum and RMS error, and
     * the resource file containing the data.
     *
     * <p>A maximum error of 0.5 ulp requires all results to be correctly rounded.
     */
    private enum TestCase implements TestError {
        SINPI(StandardMath::sinpi, "sincostanpi.csv", 1, 0.51, 0.05),
        COSPI(StandardMath::cospi, "sincostanpi.csv", 2, 0.51, 0.05),
        TANPI(StandardMath::tanpi, "sincostanpi.csv", 3, 0.51, 0.05),
        COTPI(StandardMath::cotpi, "sincostanpi.csv", 4, 0.52, 0.05),
        SINPI_TINY(StandardMath::sinpi, "sincostanpi_tiny.csv", 1, 0.5, 0.05),
        COSPI_TINY(StandardMath::cospi, "sincostanpi_tiny.csv", 2, 0.5, 0.05),
        TANPI_TINY(StandardMath::tanpi, "sincostanpi_tiny.csv", 3, 0.5, 0.05),
        COTPI_TINY(StandardMath::cotpi, "sincostanpi_tiny.csv", 4, 0.5, 0.05),
        SINPI_SUBNORMAL(StandardMath::sinpi, "sincostanpi_subnormal.csv", 1, 0.5, 0.05),
        COSPI_SUBNORMAL(StandardMath::cospi, "sincostanpi_subnormal.csv", 2, 0.5, 0.05),
        TANPI_SUBNORMAL(StandardMath::tanpi, "sincostanpi_subnormal.csv", 3, 0.5, 0.05),
        COTPI_SUBNORMAL(StandardMath::cotpi, "sincostanpi_subnormal.csv", 4, 0.5, 0.05),
        SINPI_LARGE(StandardMath::sinpi, "sincostanpi_large.csv", 1, 0.51, 0.05),
        COSPI_LARGE(StandardMath::cospi, "sincostanpi_large.csv", 2, 0.51, 0.05),
        TANPI_LARGE(StandardMath::tanpi, "sincostanpi_large.csv", 3, 0.51, 0.05),
        COTPI_LARGE(StandardMath::cotpi, "sincostanpi_large.csv", 4, 0.51, 0.05),
        ASINPI(StandardMath::asinpi, "arc_sincostanpi.csv", 1, 0.52, 0.05),
        ACOSPI(StandardMath::acospi, "arc_sincostanpi.csv", 2, 0.52, 0.05),
        ASINPI_TINY(StandardMath::asinpi, "asinpi_tiny.csv", 1, 0.5, 0.05),
        ACOSPI_TINY(StandardMath::acospi, "asinpi_tiny.csv", 2, 0.5, 0.05),
        ASINPI_ONE(StandardMath::asinpi, "asinpi_one.csv", 1, 0.52, 0.05),
        ACOSPI_ONE(StandardMath::acospi, "asinpi_one.csv", 2, 0.52, 0.05),
        ATANPI(StandardMath::atanpi, "arc_sincostanpi.csv", 3, 0.51, 0.05),
        ATANPI_TINY(StandardMath::atanpi, "atanpi_tiny.csv", 1, 0.5, 0.05),
        ATANPI_LARGE(StandardMath::atanpi, "atanpi_large.csv", 1, 0.51, 0.05),
        ACOSH(StandardMath::acosh, "acosh.csv", 1, 0.51, 0.05),
        ACOSH_ONE(StandardMath::acosh, "acosh_one.csv", 1, 0.51, 0.05),
        ACOSH_LARGE(StandardMath::acosh, "asinh_acosh_large.csv", 2, 0.51, 0.05),
        ASINH(StandardMath::asinh, "asinh.csv", 1, 0.51, 0.05),
        ASINH_SMALL(StandardMath::asinh, "asinh_atanh_small.csv", 1, 0.51, 0.05),
        ASINH_LARGE(StandardMath::asinh, "asinh_acosh_large.csv", 1, 0.51, 0.05),
        ATANH(StandardMath::atanh, "atanh.csv", 1, 0.51, 0.05),
        ATANH_SMALL(StandardMath::atanh, "asinh_atanh_small.csv", 2, 0.51, 0.05),
        ATANH_ONE(StandardMath::atanh, "atanh_one.csv", 1, 0.51, 0.05),
        EXP(StandardMath::exp, "exp.csv", 1, 0.505, 0.35),
        EXP10(StandardMath::exp10, "exp10.csv", 1, 0.505, 0.35),
        EXP2(StandardMath::exp2, "exp2.csv", 1, 0.505, 0.35),
        EXPM1(StandardMath::expm1, "expm1.csv", 1, 0.505, 0.35),
        EXP10M1(StandardMath::exp10m1, "exp10m1.csv", 1, 0.505, 0.35),
        EXP2M1(StandardMath::exp2m1, "exp2m1.csv", 1, 0.505, 0.35),
        LOG(StandardMath::log, "log.csv", 1, 0.505, 0.35),
        LOG1P(StandardMath::log1p, "log1p.csv", 1, 0.505, 0.35),
        LOG2(StandardMath::log2, "log2.csv", 1, 0.505, 0.35),
        LOG10(StandardMath::log10, "log10.csv", 1, 0.505, 0.35),
        LOG2P1(StandardMath::log2p1, "log2p1.csv", 1, 0.505, 0.35),
        LOG10P1(StandardMath::log10p1, "log10p1.csv", 1, 0.505, 0.35);

        /** The function. */
        private final DoubleUnaryOperator fun;

        /** The filename containing the test data. */
        private final String filename;

        /** The field containing the expected value. */
        private final int expected;

        /** The maximum allowed ulp. */
        private final double maxUlp;

        /** The maximum allowed RMS ulp. */
        private final double rmsUlp;

        /**
         * Instantiates a new test case.
         *
         * @param fun function to test
         * @param filename Filename of the test data
         * @param maxUlp maximum allowed ulp
         * @param rmsUlp maximum allowed RMS ulp
         */
        TestCase(DoubleUnaryOperator fun, String filename, double maxUlp, double rmsUlp) {
            this(fun, filename, 1, maxUlp, rmsUlp);
        }

        /**
         * Instantiates a new test case.
         *
         * @param fun function to test
         * @param filename Filename of the test data
         * @param expected Expected result field index
         * @param maxUlp maximum allowed ulp
         * @param rmsUlp maximum allowed RMS ulp
         */
        TestCase(DoubleUnaryOperator fun, String filename, int expected, double maxUlp, double rmsUlp) {
            this.fun = fun;
            this.filename = filename;
            this.expected = expected;
            this.maxUlp = maxUlp;
            this.rmsUlp = rmsUlp;
        }

        /**
         * @return function to test
         */
        DoubleUnaryOperator getFunction() {
            return fun;
        }

        /**
         * @return Filename of the test data
         */
        String getFilename() {
            return filename;
        }

        /**
         * @return Expected result field index
         */
        int getExpectedField() {
            return expected;
        }

        @Override
        public double getTolerance() {
            return maxUlp;
        }

        @Override
        public double getRmsTolerance() {
            return rmsUlp;
        }
    }

    /**
     * Define the test cases for each resource file for two argument functions.
     * This encapsulates the function to test, the expected maximum and RMS error, and
     * the resource file containing the data.
     *
     * <p>A maximum error of 0.5 ulp requires all results to be correctly rounded.
     */
    private enum BiTestCase implements TestError {
        ATAN2PI(StandardMath::atan2pi, "atan2pi.csv", 0.51, 0.05),
        ATAN2PI_EXTREME(StandardMath::atan2pi, "atan2pi_extreme.csv", 0.51, 0.05),
        HYPOT(StandardMath::hypot, "hypot.csv", 0.5, 0.05),
        HYPOT_EXTREME(StandardMath::hypot, "hypot_extreme.csv", 0.5, 0.05),
        HYPOT_OVERFLOW(StandardMath::hypot, "hypot_overflow.csv", 0.5, 0.05),
        POW(StandardMath::pow, "pow.csv", 0.505, 0.35),
        POW_GENERAL(StandardMath::pow, "powr.csv", 0.505, 0.35),
        POW_EXTREME(StandardMath::pow, "powr_extreme.csv", 0.505, 0.35),
        POW_ONE(StandardMath::pow, "powr_one.csv", 0.505, 0.35),
        POW_OVERFLOW(StandardMath::pow, "powr_overflow.csv", 0.5, 0.05),
        POWR(StandardMath::powr, "powr.csv", 0.505, 0.35),
        POWR_EXTREME(StandardMath::powr, "powr_extreme.csv", 0.505, 0.35),
        POWR_ONE(StandardMath::powr, "powr_one.csv", 0.505, 0.35),
        POWR_OVERFLOW(StandardMath::powr, "powr_overflow.csv", 0.5, 0.05),
        POW1P(StandardMath::pow1p, "pow1p.csv", 0.505, 0.35),
        POW1P_SMALL(StandardMath::pow1p, "pow1p_small.csv", 0.505, 0.35),
        POW1P_SWITCH(StandardMath::pow1p, "pow1p_switch.csv", 0.505, 0.35),
        POW1P_EXTREME(StandardMath::pow1p, "pow1p_extreme.csv", 0.505, 0.35),
        POW1P_LARGE(StandardMath::pow1p, "pow1p_large.csv", 0.505, 0.35),
        POW1P_OVERFLOW(StandardMath::pow1p, "pow1p_overflow.csv", 0.5, 0.05);

        /** The function. */
        private final DoubleBinaryOperator fun;

        /** The filename containing the test data. */
        private final String filename;

        /** The field containing the expected value. */
        private final int expected;

        /** The maximum allowed ulp. */
        private final double maxUlp;

        /** The maximum allowed RMS ulp. */
        private final double rmsUlp;

        /**
         * Instantiates a new test case.
         *
         * @param fun function to test
         * @param filename Filename of the test data
         * @param maxUlp maximum allowed ulp
         * @param rmsUlp maximum allowed RMS ulp
         */
        BiTestCase(DoubleBinaryOperator fun, String filename, double maxUlp, double rmsUlp) {
            this(fun, filename, 2, maxUlp, rmsUlp);
        }

        /**
         * Instantiates a new test case.
         *
         * @param fun function to test
         * @param filename Filename of the test data
         * @param expected Expected result field index
         * @param maxUlp maximum allowed ulp
         * @param rmsUlp maximum allowed RMS ulp
         */
        BiTestCase(DoubleBinaryOperator fun, String filename, int expected, double maxUlp, double rmsUlp) {
            this.fun = fun;
            this.filename = filename;
            this.expected = expected;
            this.maxUlp = maxUlp;
            this.rmsUlp = rmsUlp;
        }

        /**
         * @return function to test
         */
        DoubleBinaryOperator getFunction() {
            return fun;
        }

        /**
         * @return Filename of the test data
         */
        String getFilename() {
            return filename;
        }

        /**
         * @return Expected result field index
         */
        int getExpectedField() {
            return expected;
        }

        @Override
        public double getTolerance() {
            return maxUlp;
        }

        @Override
        public double getRmsTolerance() {
            return rmsUlp;
        }
    }

    /**
     * Define the test cases for each resource file for two argument functions.
     * This encapsulates the function to test, the expected maximum and RMS error, and
     * the resource file containing the data.
     *
     * <p>A maximum error of 0.5 ulp requires all results to be correctly rounded.
     */
    private enum BiTestCaseDL implements TestError {
        ROOTN(StandardMath::rootn, "rootn.csv", 0.505, 0.35),
        POWN(StandardMath::pown, "pown.csv", 0.505, 0.35),
        POWN_EXTREME(StandardMath::pown, "pown_extreme.csv", 0.505, 0.35),
        POWN_ONE(StandardMath::pown, "pown_one.csv", 0.505, 0.35),
        POWN_LARGE(StandardMath::pown, "pown_large.csv", 0.505, 0.35),
        POWN_OVERFLOW(StandardMath::pown, "pown_overflow.csv", 0.5, 0.05),
        COMPOUNDN(StandardMath::compoundn, "compoundn.csv", 0.505, 0.35),
        COMPOUNDN_SMALL(StandardMath::compoundn, "compoundn_small.csv", 0.505, 0.35),
        COMPOUNDN_SWITCH(StandardMath::compoundn, "compoundn_switch.csv", 0.505, 0.35),
        COMPOUNDN_EXTREME(StandardMath::compoundn, "compoundn_extreme.csv", 0.505, 0.35),
        COMPOUNDN_LARGE(StandardMath::compoundn, "compoundn_large.csv", 0.505, 0.35),
        COMPOUNDN_OVERFLOW(StandardMath::compoundn, "compoundn_overflow.csv", 0.5, 0.05);

        /** The function. */
        private final DoubleLongOperator fun;

        /** The filename containing the test data. */
        private final String filename;

        /** The field containing the expected value. */
        private final int expected;

        /** The maximum allowed ulp. */
        private final double maxUlp;

        /** The maximum allowed RMS ulp. */
        private final double rmsUlp;

        /**
         * Instantiates a new test case.
         *
         * @param fun function to test
         * @param filename Filename of the test data
         * @param maxUlp maximum allowed ulp
         * @param rmsUlp maximum allowed RMS ulp
         */
        BiTestCaseDL(DoubleLongOperator fun, String filename, double maxUlp, double rmsUlp) {
            this(fun, filename, 2, maxUlp, rmsUlp);
        }

        /**
         * Instantiates a new test case.
         *
         * @param fun function to test
         * @param filename Filename of the test data
         * @param expected Expected result field index
         * @param maxUlp maximum allowed ulp
         * @param rmsUlp maximum allowed RMS ulp
         */
        BiTestCaseDL(DoubleLongOperator fun, String filename, int expected, double maxUlp, double rmsUlp) {
            this.fun = fun;
            this.filename = filename;
            this.expected = expected;
            this.maxUlp = maxUlp;
            this.rmsUlp = rmsUlp;
        }

        /**
         * @return function to test
         */
        DoubleLongOperator getFunction() {
            return fun;
        }

        /**
         * @return Filename of the test data
         */
        String getFilename() {
            return filename;
        }

        /**
         * @return Expected result field index
         */
        int getExpectedField() {
            return expected;
        }

        @Override
        public double getTolerance() {
            return maxUlp;
        }

        @Override
        public double getRmsTolerance() {
            return rmsUlp;
        }
    }

    @Test
    void testSinCosTanPiPeriod() {
        final int n = 128;
        for (int i = -n; i <= n; i++) {
            double x = (double) i / n;
            assertSinCosTanPiClose(Math.sin(Math.PI * x), x, StandardMath::sinpi, "sinpi");
            assertSinCosTanPiClose(Math.cos(Math.PI * x), x, StandardMath::cospi, "cospi");
            assertSinCosTanPiClose(Math.tan(Math.PI * x), x, StandardMath::tanpi, "tanpi");
            assertSinCosTanPiClose(1 / Math.tan(Math.PI * x), x, StandardMath::cotpi, "cotpi");
        }
    }

    @Test
    public void testSinpiSpecialValues() {
        final DoubleUnaryOperator fun = StandardMath::sinpi;
        final String name = "sinpi";

        assertEquals(zero, 61782346816778L, fun, name);

        // Signed zero
        assertEquals(zero, zero, fun, name);
        assertEquals(-zero, -zero, fun, name);
        // Signed 1/2
        assertEquals(one, 0.5, fun, name);
        assertEquals(-one, -0.5, fun, name);

        for (final double n : POSITIVE_INTEGERS) {
            // returns +0 for positive integers
            assertEquals(zero, n, fun, name);
            assertEquals(-zero, -n, fun, name); // odd function: f(-x) = -f(x)
            // Positive integers + 1/2
            final double h = n + 0.5;
            if (h - Math.floor(h) == 0.5) {
                // Alternate (-1, +1) for odd / even half-integers
                final int sign = isOdd(n) ? -1 : 1;
                assertEquals(sign * one, h, fun, name);
                assertEquals(sign * -one, -h, fun, name);
            }
        }

        assertEquals(nan, inf, fun, name);
        assertEquals(nan, -inf, fun, name);
        for (final double x : NAN_VALUES) {
            assertEquals(nan, x, fun, name);
        }
    }

    @Test
    public void testCospiSpecialValues() {
        final DoubleUnaryOperator fun = StandardMath::cospi;
        final String name = "cospi";

        // Signed zero
        assertEquals(one, zero, fun, name);
        assertEquals(one, -zero, fun, name);
        // Signed 1/2
        assertEquals(zero, 0.5, fun, name);
        assertEquals(zero, -0.5, fun, name);

        for (final double n : POSITIVE_INTEGERS) {
            // Alternate (-1, +1) for odd / even integers
            final int sign = isOdd(n) ? -1 : 1;
            assertEquals(sign * one, n, fun, name);
            assertEquals(sign * one, -n, fun, name); // even function: f(x) = f(-x)
            // Positive integers + 1/2
            final double h = n + 0.5;
            if (h - Math.floor(h) == 0.5) {
                // n + 0.5 returns +0 for integers n
                assertEquals(zero, h, fun, name);
                assertEquals(zero, -h, fun, name);
            }
        }

        assertEquals(nan, inf, fun, name);
        assertEquals(nan, -inf, fun, name);
        for (final double x : NAN_VALUES) {
            assertEquals(nan, x, fun, name);
        }
    }

    @Test
    public void testTanpiSpecialValues() {
        final DoubleUnaryOperator fun = StandardMath::tanpi;
        final String name = "tanpi";

        // Signed zero
        assertEquals(zero, zero, fun, name);
        assertEquals(-zero, -zero, fun, name);
        // Signed 1/2
        assertEquals(inf, 0.5, fun, name);
        assertEquals(-inf, -0.5, fun, name);

        for (final double n : POSITIVE_INTEGERS) {
            // returns +0 for positive even integers; returns -0 for positive odd integers
            final int sign = isOdd(n) ? -1 : 1;
            assertEquals(sign * zero, n, fun, name);
            assertEquals(sign * -zero, -n, fun, name); // odd function: f(-x) = -f(x)
            final double h = n + 0.5;
            if (h - Math.floor(h) == 0.5) {
                // n + 0.5 returns +∞ for even integers n
                assertEquals(sign * inf, h, fun, name);
                assertEquals(sign * -inf, -h, fun, name);
            }
        }

        assertEquals(nan, inf, fun, name);
        assertEquals(nan, -inf, fun, name);
        for (final double x : NAN_VALUES) {
            assertEquals(nan, x, fun, name);
        }
    }

    @Test
    public void testCotpiSpecialValues() {
        final DoubleUnaryOperator fun = StandardMath::cotpi;
        final String name = "cotpi";

        // Signed zero
        assertEquals(inf, zero, fun, name);
        assertEquals(-inf, -zero, fun, name);
        // Signed 1/2
        assertEquals(zero, 0.5, fun, name);
        assertEquals(-zero, -0.5, fun, name);

        for (final double n : POSITIVE_INTEGERS) {
            // returns +inf for positive even integers; returns -inf for positive odd integers
            final int sign = isOdd(n) ? -1 : 1;
            assertEquals(sign * inf, n, fun, name);
            assertEquals(sign * -inf, -n, fun, name); // odd function: f(-x) = -f(x)
            final double h = n + 0.5;
            if (h - Math.floor(h) == 0.5) {
                // n + 0.5 returns +0 for even integers n
                assertEquals(sign * zero, h, fun, name);
                assertEquals(sign * -zero, -h, fun, name);
            }
        }

        assertEquals(nan, inf, fun, name);
        assertEquals(nan, -inf, fun, name);
        for (final double x : NAN_VALUES) {
            assertEquals(nan, x, fun, name);
        }
    }

    @Test
    void testCotpiIsReciprocalOfTanpiSpecialValues() {
        // The special cases are the reciprocal of the tanpi special cases
        final double[] values = {0.0, 0.5, 1, 1.5, 2, 2.5, 3, 0x1p51, 0x1p51 + 0.5, 0x1p51 + 1, 0x1p51 + 1.5,
            0x1p52, 0x1p52 + 1, 0x1p53, Double.MAX_VALUE};
        for (final double v : values) {
            for (final double x : new double[] {v, -v}) {
                Assertions.assertEquals(1 / StandardMath.tanpi(x), StandardMath.cotpi(x), () -> "cotpi(" + x + ")");
            }
        }
    }

    @Test
    void testSinCosPiQuarterValues() {
        // sin(pi/4) = cos(pi/4) = sqrt(1/2), correctly rounded, on the kernel path and the table path
        final double s = Math.sqrt(0.5);
        for (final double base : new double[] {0, 1, 2, 3, 1024, 0x1.0p40, 0x1.0p49, 0x1.0p50 - 2, 0x1.0p50,
            0x1.0p51 - 4}) {
            for (final double q : new double[] {0.25, 0.75, 1.25, 1.75}) {
                final double x = base + q;
                Assertions.assertEquals(q, x - base, "Not representable");
                // Octant k = 4x mod 8: signs of sin and cos
                final int k = (int) ((4 * x) % 8);
                final double sin = k == 1 || k == 3 ? s : -s;
                final double cos = k == 1 || k == 7 ? s : -s;
                Assertions.assertEquals(sin, StandardMath.sinpi(x), () -> "sinpi " + x);
                Assertions.assertEquals(-sin, StandardMath.sinpi(-x), () -> "sinpi " + -x);
                Assertions.assertEquals(cos, StandardMath.cospi(x), () -> "cospi " + x);
                Assertions.assertEquals(cos, StandardMath.cospi(-x), () -> "cospi " + -x);
                // tan(pi/4) = cot(pi/4) = 1 exactly
                final double tan = sin * cos > 0 ? 1 : -1;
                Assertions.assertEquals(tan, StandardMath.tanpi(x), () -> "tanpi " + x);
                Assertions.assertEquals(-tan, StandardMath.tanpi(-x), () -> "tanpi " + -x);
                Assertions.assertEquals(tan, StandardMath.cotpi(x), () -> "cotpi " + x);
                Assertions.assertEquals(-tan, StandardMath.cotpi(-x), () -> "cotpi " + -x);
            }
        }
    }

    /**
     * Test sinpi for tiny x: the result is pi * x correctly rounded (as Math.sin(x) = x is for tiny x),
     * including subnormal results and ties of the rounding to the subnormal grid.
     */
    @Test
    void testSinpiTiny() {
        final SplittableRandom rng = new SplittableRandom(20261220L);
        // Threshold for the tiny path: 2^-100
        final long tiny = Double.doubleToRawLongBits(0x1.0p-100);
        final double[] xs = new double[8000];
        for (int i = 0; i < xs.length; i++) {
            final long b;
            switch (i % 5) {
            // Smallest subnormal x
            case 0: b = i / 5 + 1; break;
            // x in [2^-1030, 2^-1022): results either side of MIN_NORMAL, including ties on the subnormal grid
            case 1: b = rng.nextLong(1L << 44, 1L << 52); break;
            // Subnormal x
            case 2: b = rng.nextLong(1L, 1L << 52); break;
            // Normal x in [2^-1022, 2^-102): tiny path
            case 3: b = rng.nextLong(Double.doubleToRawLongBits(Double.MIN_NORMAL), tiny - (2L << 52)); break;
            // Normal x in [2^-102, 2^-98): both sides of the tiny threshold
            default: b = rng.nextLong(tiny - (2L << 52), tiny + (2L << 52)); break;
            }
            xs[i] = Double.longBitsToDouble(b);
        }
        for (final double x : xs) {
            final double expected = PI.multiply(new BigDecimal(x)).doubleValue();
            Assertions.assertEquals(expected, StandardMath.sinpi(x), () -> "sinpi " + x);
            Assertions.assertEquals(-expected, StandardMath.sinpi(-x), () -> "sinpi " + -x);
            Assertions.assertEquals(expected, StandardMath.tanpi(x), () -> "tanpi " + x);
            Assertions.assertEquals(-expected, StandardMath.tanpi(-x), () -> "tanpi " + -x);
            Assertions.assertEquals(1.0, StandardMath.cospi(x), () -> "cospi " + x);
            Assertions.assertEquals(1.0, StandardMath.cospi(-x), () -> "cospi " + -x);
        }
        Assertions.assertEquals(3 * Double.MIN_VALUE, StandardMath.sinpi(Double.MIN_VALUE));
        Assertions.assertEquals(-3 * Double.MIN_VALUE, StandardMath.sinpi(-Double.MIN_VALUE));
    }

    /**
     * Test cotpi for tiny x: the result is 1 / (pi * x) correctly rounded, including the overflow
     * to infinity, and both sides of the threshold of the tiny path (2^-100).
     */
    @Test
    void testCotpiTiny() {
        final MathContext mc = new MathContext(50);
        // Largest x where 1 / (pi x) overflows: 0x0.145f306dc9c88p-1022
        final double x0 = 0x0.145f306dc9c88p-1022;
        final long b0 = Double.doubleToRawLongBits(x0);
        final long tiny = Double.doubleToRawLongBits(0x1.0p-100);
        final SplittableRandom rng = new SplittableRandom(20261221L);
        final double[] xs = new double[8000];
        for (int i = 0; i < xs.length; i++) {
            final long b;
            switch (i % 4) {
            // Both sides of the overflow
            case 0: b = b0 - 1000 + i / 4; break;
            // Overflow: all magnitudes of subnormal x
            case 3: b = Math.min(b0, 1 + (rng.nextLong() >>> (12 + rng.nextInt(52)))); break;
            // Finite results
            case 1: b = rng.nextLong(b0, tiny - (2L << 52)); break;
            // Normal x in [2^-102, 2^-98): both sides of the tiny threshold
            default: b = rng.nextLong(tiny - (2L << 52), tiny + (2L << 52)); break;
            }
            xs[i] = Double.longBitsToDouble(b);
        }
        final BigDecimal max = new BigDecimal(Double.MAX_VALUE).add(
            new BigDecimal(Math.ulp(Double.MAX_VALUE)).divide(BigDecimal.valueOf(2)));
        for (final double x : xs) {
            final BigDecimal exact = BigDecimal.ONE.divide(PI.multiply(new BigDecimal(x)), mc);
            final double expected = exact.compareTo(max) >= 0 ? Double.POSITIVE_INFINITY : exact.doubleValue();
            Assertions.assertEquals(expected, StandardMath.cotpi(x), () -> "cotpi " + x);
            Assertions.assertEquals(-expected, StandardMath.cotpi(-x), () -> "cotpi " + -x);
        }
        Assertions.assertEquals(Double.POSITIVE_INFINITY, StandardMath.cotpi(x0));
        // Subnormal x0 has 49 significant bits: the next result up is finite but not MAX_VALUE
        Assertions.assertTrue(StandardMath.cotpi(Math.nextUp(x0)) < Double.POSITIVE_INFINITY);
    }

    /**
     * Test tanpi is increasing and cotpi is decreasing where the reduction switches between the
     * kernels (x = n/2 +/- 1/4), across the tiny thresholds and across MIN_NORMAL.
     */
    @Test
    void testTanCotPiMonotonic() {
        for (final double x0 : new double[] {0.25, 0.75, 1.25, 1.75, 1024.25, 0x1.0p40 + 0.75, 0x1.0p-100,
            0x1.0p-1000, Double.MIN_NORMAL}) {
            final long b0 = Double.doubleToRawLongBits(x0);
            // Half-window: 20000 ulps, limited to 1/16 of the period (no pole or sign change in it)
            final long n = Math.min(20000, (long) (0.0625 / Math.ulp(x0)));
            double t = StandardMath.tanpi(Double.longBitsToDouble(b0 - n));
            double c = StandardMath.cotpi(Double.longBitsToDouble(b0 - n));
            for (long b = b0 - n + 1; b <= b0 + n; b++) {
                final double x = Double.longBitsToDouble(b);
                final double t1 = StandardMath.tanpi(x);
                final double c1 = StandardMath.cotpi(x);
                if (t1 < t || c1 > c) {
                    Assertions.fail(String.format("Not monotonic at %a: tanpi %a -> %a, cotpi %a -> %a",
                        x, t, t1, c, c1));
                }
                t = t1;
                c = c1;
            }
        }
    }

    /**
     * Test tanpi is increasing and cotpi is decreasing across the switch points of the table
     * kernel. The reduced argument {@code a = |2x - n|} uses the table index {@code j = rint(32 a)},
     * which switches at {@code a = (j + 0.5) / 32}, i.e. {@code x = n/2 +/- (j + 0.5) / 64}. The cot
     * kernel switches to the quotient near its pole at {@code j = 4} ({@code a = 3.5 / 32}).
     */
    @Test
    void testTanCotPiMonotonicTableIndex() {
        final int n = 2000;
        for (final double base : new double[] {0, 0.5, 1, 1.5, -0.5, 1024.5, 0x1.0p20}) {
            for (int j = 0; j < 16; j++) {
                for (final int sign : new int[] {-1, 1}) {
                    final double x0 = base + sign * (j + 0.5) / 64;
                    double x = nextDown(x0, n);
                    double t = StandardMath.tanpi(x);
                    double c = StandardMath.cotpi(x);
                    for (int i = 0; i < 2 * n; i++) {
                        x = Math.nextUp(x);
                        final double t1 = StandardMath.tanpi(x);
                        final double c1 = StandardMath.cotpi(x);
                        if (t1 < t || c1 > c) {
                            Assertions.fail(String.format("Not monotonic at %a: tanpi %a -> %a, cotpi %a -> %a",
                                x, t, t1, c, c1));
                        }
                        t = t1;
                        c = c1;
                    }
                }
            }
        }
    }

    /**
     * Test {@code cotpi(x) == -tanpi(x - 0.5)} where {@code x - 0.5} is exact ({@code 0.25 <= |x| < 2^52}),
     * excluding the zeros and poles (2x an integer) whose signs differ by the C23 rules. The two
     * use the same reduced argument with the tan and cot kernels exchanged.
     */
    @Test
    void testCotpiIsNegativeTanpiShift() {
        final SplittableRandom rng = new SplittableRandom(20261225L);
        for (int i = 0; i < 200000; i++) {
            final double v;
            if (i % 4 == 0) {
                // Near a table switch point
                v = rng.nextInt(-8, 8) * 0.5 + (rng.nextInt(-16, 16) + 0.5) / 64 + rng.nextInt(-100, 100) * 0x1.0p-50;
            } else if (i % 4 == 1) {
                v = Math.scalb(rng.nextDouble(1, 2), rng.nextInt(-2, 52));
            } else {
                v = rng.nextDouble(0.25, 4);
            }
            final double x = rng.nextBoolean() ? v : -v;
            final double ax = Math.abs(x);
            if (ax < 0.25 || ax >= 0x1.0p52 || Math.rint(2 * x) == 2 * x) {
                continue;
            }
            final double y = x - Math.copySign(0.5, x);
            Assertions.assertEquals(-StandardMath.tanpi(y), StandardMath.cotpi(x), () -> "cotpi " + x);
            Assertions.assertEquals(-StandardMath.cotpi(y), StandardMath.tanpi(x), () -> "tanpi " + x);
        }
    }

    /**
     * Test sinpi and cospi are monotonic where the reduction switches between the kernels
     * (x = n/2 +/- 1/4), across the tiny threshold and across MIN_NORMAL.
     */
    @Test
    void testSinCosPiMonotonic() {
        for (final double x0 : new double[] {0.25, 0.75, 1.25, 1.75, 1024.25, 0x1.0p40 + 0.75, 0x1.0p-100, 0x1.0p-1000,
            Double.MIN_NORMAL, 0x1.0p-1070}) {
            final long b0 = Double.doubleToRawLongBits(x0);
            // Half-window: 20000 ulps, limited to 1/16 of the period so the function is monotonic in it
            final long n = Math.min(20000, (long) (0.0625 / Math.ulp(x0)));
            // Direction of each function at x0
            final double ds = Math.signum(StandardMath.sinpi(Double.longBitsToDouble(b0 + n)) -
                StandardMath.sinpi(Double.longBitsToDouble(b0 - n)));
            final double dc = Math.signum(StandardMath.cospi(Double.longBitsToDouble(b0 + n)) -
                StandardMath.cospi(Double.longBitsToDouble(b0 - n)));
            double s = StandardMath.sinpi(Double.longBitsToDouble(b0 - n));
            double c = StandardMath.cospi(Double.longBitsToDouble(b0 - n));
            for (long b = b0 - n + 1; b <= b0 + n; b++) {
                final double x = Double.longBitsToDouble(b);
                final double s1 = StandardMath.sinpi(x);
                final double c1 = StandardMath.cospi(x);
                // A step against the direction (a constant function, direction 0, is not checked)
                if (ds != 0 && Math.signum(s1 - s) == -ds || dc != 0 && Math.signum(c1 - c) == -dc) {
                    Assertions.fail(String.format("Not monotonic at %a: sinpi %a -> %a, cospi %a -> %a",
                        x, s, s1, c, c1));
                }
                s = s1;
                c = c1;
            }
        }
    }

    @Test
    public void testAsinpiSpecialValues() {
        final DoubleUnaryOperator fun = StandardMath::asinpi;
        final String name = "asinpi";

        // Signed zero
        assertEquals(zero, zero, fun, name);
        assertEquals(-zero, -zero, fun, name);

        assertEquals(0.5, one, fun, name);
        assertEquals(-0.5, -one, fun, name);

        assertEquals(nan, Math.nextUp(one), fun, name);
        assertEquals(nan, Math.nextDown(-one), fun, name);

        assertEquals(nan, inf, fun, name);
        assertEquals(nan, -inf, fun, name);
        for (final double x : NAN_VALUES) {
            assertEquals(nan, x, fun, name);
        }
    }

    @Test
    public void testAcospiSpecialValues() {
        final DoubleUnaryOperator fun = StandardMath::acospi;
        final String name = "acospi";

        assertEquals(zero, one, fun, name);
        assertEquals(one, -one, fun, name);
        assertEquals(0.5, zero, fun, name);
        assertEquals(0.5, -zero, fun, name);

        assertEquals(nan, Math.nextUp(one), fun, name);
        assertEquals(nan, Math.nextDown(-one), fun, name);

        assertEquals(nan, inf, fun, name);
        assertEquals(nan, -inf, fun, name);
        for (final double x : NAN_VALUES) {
            assertEquals(nan, x, fun, name);
        }
    }

    @Test
    public void testAtanpiSpecialValues() {
        final DoubleUnaryOperator fun = StandardMath::atanpi;
        final String name = "atanpi";

        // Signed zero
        assertEquals(zero, zero, fun, name);
        assertEquals(-zero, -zero, fun, name);

        assertEquals(0.25, one, fun, name);
        assertEquals(-0.25, -one, fun, name);
        assertEquals(0.5, inf, fun, name);
        assertEquals(-0.5, -inf, fun, name);
        for (final double x : NAN_VALUES) {
            assertEquals(nan, x, fun, name);
        }
    }

    @Test
    public void testAcoshSpecialValues() {
        final DoubleUnaryOperator fun = StandardMath::acosh;
        final String name = "acosh";

        assertEquals(zero, one, fun, name);
        assertEquals(inf, inf, fun, name);

        assertEquals(nan, Math.nextDown(one), fun, name);
        assertEquals(nan, zero, fun, name);
        assertEquals(nan, -zero, fun, name);
        assertEquals(nan, -one, fun, name);
        assertEquals(nan, -Double.MAX_VALUE, fun, name);
        assertEquals(nan, -inf, fun, name);
        for (final double x : NAN_VALUES) {
            assertEquals(nan, x, fun, name);
        }

        // Correctly rounded at the limits of the domain
        assertEquals(2.1073424255447014E-8, Math.nextUp(one), fun, name);
        assertEquals(710.475860073944, Double.MAX_VALUE, fun, name);
    }

    @Test
    public void testAsinhSpecialValues() {
        final DoubleUnaryOperator fun = StandardMath::asinh;
        final String name = "asinh";

        // Signed zero
        assertEquals(zero, zero, fun, name);
        assertEquals(-zero, -zero, fun, name);

        assertEquals(inf, inf, fun, name);
        assertEquals(-inf, -inf, fun, name);
        for (final double x : NAN_VALUES) {
            assertEquals(nan, x, fun, name);
        }

        // Correctly rounded at the limits of the domain
        assertEquals(Double.MIN_VALUE, Double.MIN_VALUE, fun, name);
        assertEquals(-Double.MIN_NORMAL, -Double.MIN_NORMAL, fun, name);
        assertEquals(710.475860073944, Double.MAX_VALUE, fun, name);
        assertEquals(-710.475860073944, -Double.MAX_VALUE, fun, name);
    }

    @Test
    public void testAtanhSpecialValues() {
        final DoubleUnaryOperator fun = StandardMath::atanh;
        final String name = "atanh";

        // Signed zero
        assertEquals(zero, zero, fun, name);
        assertEquals(-zero, -zero, fun, name);

        assertEquals(inf, one, fun, name);
        assertEquals(-inf, -one, fun, name);

        assertEquals(nan, Math.nextUp(one), fun, name);
        assertEquals(nan, Math.nextDown(-one), fun, name);
        assertEquals(nan, inf, fun, name);
        assertEquals(nan, -inf, fun, name);
        for (final double x : NAN_VALUES) {
            assertEquals(nan, x, fun, name);
        }

        // Correctly rounded at the limits of the domain
        assertEquals(Double.MIN_VALUE, Double.MIN_VALUE, fun, name);
        assertEquals(-Double.MIN_NORMAL, -Double.MIN_NORMAL, fun, name);
        assertEquals(ATANH_MAX, Math.nextDown(one), fun, name);
        assertEquals(-ATANH_MAX, Math.nextUp(-one), fun, name);
    }

    /**
     * Test acosh, asinh and atanh are increasing across the switch points of the implementation and
     * each interval of the table used to compute the logarithm.
     */
    @Test
    void testInverseHyperbolicMonotonic() {
        for (final double x : new double[] {1.03125, 1.5, 2, 0x1.0p24, 0x1.0p25, 0x1.0p26, 0x1.0p1023}) {
            assertIncreasing(StandardMath::acosh, x, 20000, "acosh");
        }
        // Consecutive values from 1
        assertIncreasing(StandardMath::acosh, 1 + 50000 * 0x1.0p-52, 50000, "acosh");
        for (final double x : new double[] {0x1.0p-28, 0.125, 0.5, 1, 0x1.0p24, 0x1.0p25, 0x1.0p26, 0x1.0p1023}) {
            assertIncreasing(StandardMath::asinh, x, 20000, "asinh");
        }
        for (final double x : new double[] {0x1.0p-28, 0.125, 0.5, 0.75}) {
            assertIncreasing(StandardMath::atanh, x, 20000, "atanh");
        }
        // The logarithm argument w is reduced to 2^k z with 256 intervals of z. The interval edges
        // have the bits 0x3fe5f8... + i 2^44; two binades above w = 1.14 use every interval.
        for (int i = 0; i < 1024; i++) {
            final double w = Double.longBitsToDouble(0x3fe5f80000000000L + ((long) i << 44));
            if (w > 1) {
                assertIncreasing(StandardMath::acosh, 0.5 * (w + 1 / w), 200, "acosh");
            }
            if (w > 1.14) {
                assertIncreasing(StandardMath::asinh, 0.5 * (w - 1 / w), 200, "asinh");
                assertIncreasing(StandardMath::atanh, (w - 1) / (w + 1), 200, "atanh");
            }
        }
    }

    /**
     * Assert the function is increasing for consecutive values in [x - n ulp, x + n ulp], excluding
     * arguments where the function is NaN.
     *
     * @param fun Operator
     * @param x Argument (positive)
     * @param n Number of values either side of x
     * @param name Operator name
     */
    private static void assertIncreasing(DoubleUnaryOperator fun, double x, int n, String name) {
        final long b = Double.doubleToRawLongBits(x);
        double y = fun.applyAsDouble(Double.longBitsToDouble(b - n));
        for (long i = 1 - n; i <= n; i++) {
            final double z = Double.longBitsToDouble(b + i);
            final double y1 = fun.applyAsDouble(z);
            if (y1 < y) {
                Assertions.fail(String.format("%s not increasing at %a: %a -> %a", name, z, y, y1));
            }
            y = y1;
        }
    }

    /**
     * Test atanpi and atan2pi are correctly rounded at notable points: exact values, the switch to
     * the constant result 0.5 and extreme ratios.
     */
    @Test
    void testAtanpiNotableValues() {
        // atanpi(x) rounds to 0.5 for x >= 2^55/pi (0x1.45f306dc9c883p53)
        Assertions.assertEquals(Math.nextDown(0.5), StandardMath.atanpi(0x1.0p53));
        Assertions.assertEquals(Math.nextDown(0.5), StandardMath.atanpi(0x1.45f306dc9c882p53));
        Assertions.assertEquals(0.5, StandardMath.atanpi(0x1.45f306dc9c883p53));
        Assertions.assertEquals(-0.5, StandardMath.atanpi(-0x1.45f306dc9c883p53));
        Assertions.assertEquals(0.5, StandardMath.atanpi(0x1.0p54));
        // Either side of the first switch of the table index
        Assertions.assertEquals(0x1.45f15447510abp-9, StandardMath.atanpi(0x1.fffffffffffffp-8));
        Assertions.assertEquals(0x1.45f15447510acp-9, StandardMath.atanpi(0x1.0p-7));
        // Tiny: x / pi including sub-normal results
        Assertions.assertEquals(0.0, StandardMath.atanpi(Double.MIN_VALUE));
        Assertions.assertEquals(Double.MIN_VALUE, StandardMath.atanpi(3 * Double.MIN_VALUE));
        Assertions.assertEquals(-Double.MIN_VALUE, StandardMath.atanpi(-3 * Double.MIN_VALUE));
        // Exact
        Assertions.assertEquals(0.25, StandardMath.atan2pi(0x1.0p-1000, 0x1.0p-1000));
        Assertions.assertEquals(-0.75, StandardMath.atan2pi(-Double.MAX_VALUE, -Double.MAX_VALUE));
        Assertions.assertEquals(0.25, StandardMath.atan2pi(Double.MIN_VALUE, Double.MIN_VALUE));
        // Extreme ratios.
        // atan2pi(y, x) ~ y / (pi x): the next series term, -(y / x)^3 / (3 pi), is ~2^-2000 relative to it
        Assertions.assertEquals(
            BigDecimal.ONE.divide(PI.multiply(new BigDecimal(1.7e300)), new MathContext(50)).doubleValue(),
            StandardMath.atan2pi(1, 1.7e300));
        Assertions.assertEquals(1.0, StandardMath.atan2pi(1, -1.7e300));
        Assertions.assertEquals(-1.0, StandardMath.atan2pi(-1, -1.7e300));
        Assertions.assertEquals(0.5, StandardMath.atan2pi(1.7e300, -1));
        Assertions.assertEquals(0.0, StandardMath.atan2pi(Double.MIN_VALUE, 2));
        Assertions.assertEquals(-0.0, StandardMath.atan2pi(-Double.MIN_VALUE, Double.MAX_VALUE));
        Assertions.assertEquals(Double.MIN_VALUE, StandardMath.atan2pi(3 * Double.MIN_VALUE, 1));
    }

    /**
     * Test atan2pi with a sub-normal result y / (pi x) that is very close to a tie. The result is
     * n + 1/2 units of 2^-1074 to within the rounding of y.
     */
    @Test
    void testAtan2piSubnormalNearTies() {
        final MathContext mc = new MathContext(50);
        final BigDecimal unit = new BigDecimal(Double.MIN_VALUE);
        for (int n = 0; n < 32; n++) {
            final BigDecimal tie = new BigDecimal(n + 0.5).multiply(unit).multiply(PI);
            for (int i = 0; i < 64; i++) {
                final double x = (1 + i * 0x1.fcdp-7) * 0x1.0p1000;
                final BigDecimal bx = new BigDecimal(x);
                final double y0 = tie.multiply(bx).doubleValue();
                for (final double y : new double[] {Math.nextDown(y0), y0, Math.nextUp(y0)}) {
                    // The exact ratio is above or below the tie
                    final double expected = new BigDecimal(y).compareTo(tie.multiply(bx, mc)) > 0 ?
                        (n + 1) * Double.MIN_VALUE : n * Double.MIN_VALUE;
                    Assertions.assertEquals(expected, StandardMath.atan2pi(y, x),
                        () -> String.format("atan2pi(%a, %a)", y, x));
                    Assertions.assertEquals(-expected, StandardMath.atan2pi(-y, x),
                        () -> String.format("atan2pi(%a, %a)", -y, x));
                }
            }
        }
    }

    /**
     * Test asinpi is increasing and acospi is decreasing across the switch of the kernel argument
     * at |x| = 1/2, the tiny bound (2^-54), near |x| = 1 and for sub-normal x.
     */
    @Test
    void testAsinpiMonotonic() {
        for (final double x0 : new double[] {0.5, 0x1.0p-54, 1, Double.MIN_NORMAL, 0x1.0p-1070}) {
            for (final double sign : new double[] {1, -1}) {
                final long b0 = Double.doubleToRawLongBits(x0);
                // Scan [x0 - n ulp, x0 + n ulp] within [0, 1]
                final long lo = b0 - Math.min(20000, b0);
                final long hi = Math.min(b0 + 20000, Double.doubleToRawLongBits(1.0));
                // Increasing in x: scan up for x > 0, down for x < 0
                double x = sign * Double.longBitsToDouble(sign > 0 ? lo : hi);
                double a = StandardMath.asinpi(x);
                double c = StandardMath.acospi(x);
                for (long i = 1; i <= hi - lo; i++) {
                    x = sign * Double.longBitsToDouble(sign > 0 ? lo + i : hi - i);
                    final double a1 = StandardMath.asinpi(x);
                    final double c1 = StandardMath.acospi(x);
                    if (a1 < a || c1 > c) {
                        Assertions.fail(String.format(
                            "Not monotonic at %a: asinpi %a -> %a, acospi %a -> %a", x, a, a1, c, c1));
                    }
                    a = a1;
                    c = c1;
                }
            }
        }
    }

    /**
     * Test atanpi and atan2pi are monotonic across the table points of the reduction, the switch
     * at |x| = 1, and the bounds of the hot path (2^-900, 2^54; ratios of 2^54).
     */
    @Test
    void testAtanpiMonotonic() {
        // atanpi(x) rounds to 0.5 for x >= 2^55/pi (0x1.45f306dc9c883p53)
        for (final double x0 : new double[] {1.5 / 64, 0.5, 63.5 / 64, 1, 64.0 / 63.5, 2, 0x1.0p-900,
            0x1.0p-100, 0x1.0p54, 0x1.45f306dc9c883p53, Double.MIN_NORMAL, 0x1.0p-1070}) {
            final long b0 = Double.doubleToRawLongBits(x0);
            final long n = Math.min(20000, b0 - 1);
            double a = StandardMath.atanpi(Double.longBitsToDouble(b0 - n));
            // atan2pi(x, 1) is atanpi(x); atan2pi(1, x) is 0.5 - atanpi(x)
            double y = StandardMath.atan2pi(Double.longBitsToDouble(b0 - n), 1);
            double z = StandardMath.atan2pi(1, Double.longBitsToDouble(b0 - n));
            double w = StandardMath.atan2pi(Double.longBitsToDouble(b0 - n), -1);
            for (long b = b0 - n + 1; b <= b0 + n; b++) {
                final double x = Double.longBitsToDouble(b);
                final double a1 = StandardMath.atanpi(x);
                final double y1 = StandardMath.atan2pi(x, 1);
                final double z1 = StandardMath.atan2pi(1, x);
                final double w1 = StandardMath.atan2pi(x, -1);
                if (a1 < a || y1 < y || z1 > z || w1 > w) {
                    Assertions.fail(String.format(
                        "Not monotonic at %a: atanpi %a -> %a, atan2pi(x, 1) %a -> %a, atan2pi(1, x) %a -> %a, " +
                        "atan2pi(x, -1) %a -> %a", x, a, a1, y, y1, z, z1, w, w1));
                }
                a = a1;
                y = y1;
                z = z1;
                w = w1;
            }
        }
    }

    /**
     * Test atan2pi is monotonic in y across the bounds of the hot path for the larger argument
     * (2^990 and the cold path scale-up below 2^-400), for x of both signs.
     */
    @Test
    void testAtan2piMonotonicScaling() {
        for (final double y0 : new double[] {0x1.0p990, 0x1.0p-400, 0x1.0p-900}) {
            final long b0 = Double.doubleToRawLongBits(y0);
            final long n = 20000;
            // y is the larger magnitude, or within a factor of 2^60 of x
            for (final double x : new double[] {0.75 * y0, -0.75 * y0, 3 * y0, -3 * y0, 0x1.0p-60 * y0,
                -0x1.0p-60 * y0}) {
                // atan2pi(y, x) for y > 0 is increasing in y for x > 0 and decreasing for x < 0
                final double dir = Math.signum(x);
                double v = StandardMath.atan2pi(Double.longBitsToDouble(b0 - n), x);
                for (long b = b0 - n + 1; b <= b0 + n; b++) {
                    final double y = Double.longBitsToDouble(b);
                    final double v1 = StandardMath.atan2pi(y, x);
                    if (dir * (v1 - v) < 0) {
                        Assertions.fail(String.format("Not monotonic at atan2pi(%a, %a): %a -> %a", y, x, v, v1));
                    }
                    v = v1;
                }
            }
        }
    }

    /**
     * Test atan2pi(y, x) is atanpi(y / x) when the ratio is exact (x a positive power of two),
     * including the cold path (large or small x, extreme ratios and sub-normal arguments).
     */
    @Test
    void testAtan2piPowerOfTwo() {
        final SplittableRandom rng = new SplittableRandom(20261224L);
        for (int i = 0; i < 200000; i++) {
            final int k = rng.nextInt(-1074, 1024);
            final double x = Math.scalb(1.0, k);
            // Ratio up to 2^+/-60, or extreme
            final int e = i % 8 == 0 ? rng.nextInt(-1100, 1100) : rng.nextInt(-60, 61);
            final double q = Math.scalb(rng.nextDouble(-1, 1), e);
            final double y = q * x;
            if (y == 0 || Double.isInfinite(y) || y / x != q) {
                // Not an exact ratio
                continue;
            }
            Assertions.assertEquals(StandardMath.atanpi(q), StandardMath.atan2pi(y, x),
                () -> String.format("atan2pi(%a, %a)", y, x));
        }
    }

    /**
     * Test atanpi and atan2pi are monotonic across the switch points of the table index. The index
     * is the nearest integer to 64 t, with t in [0, 1] the ratio of the smaller to the larger magnitude.
     */
    @Test
    void testAtanpiMonotonicIndex() {
        final SplittableRandom rng = new SplittableRandom(20261225L);
        for (int m = 1; m <= 64; m++) {
            final double t = (m - 0.5) / 64;
            // Increasing for |x| <= 1 and |x| > 1
            assertMonotonic(StandardMath::atanpi, t, 200);
            assertMonotonic(StandardMath::atanpi, 1 / t, 200);
            for (int i = 0; i < 10; i++) {
                final double z = Math.scalb(1 + rng.nextDouble(), rng.nextInt(-20, 21));
                // Increasing in y for positive x, and in -y for negative x
                assertMonotonic(y -> StandardMath.atan2pi(y, z), z * t, 200);
                assertMonotonic(y -> StandardMath.atan2pi(y, z), z / t, 200);
                assertMonotonic(y -> StandardMath.atan2pi(-y, -z), z * t, 200);
                assertMonotonic(y -> StandardMath.atan2pi(-y, -z), z / t, 200);
                // Increasing in x for negative y
                assertMonotonic(x -> StandardMath.atan2pi(-z, x), z * t, 200);
                assertMonotonic(x -> StandardMath.atan2pi(-z, x), z / t, 200);
            }
        }
    }

    /**
     * Test atan2pi with one or both arguments sub-normal is the same as with both arguments scaled
     * (exactly) to normal numbers.
     */
    @Test
    void testAtan2piSubnormalScaling() {
        final SplittableRandom rng = new SplittableRandom(20261222L);
        for (int i = 0; i < 20000; i++) {
            // Sub-normal of any magnitude
            final double a = Double.longBitsToDouble(1 + (rng.nextLong() >>> (12 + rng.nextInt(52))));
            // Sub-normal, or normal with a ratio up to 2^50
            final double b = i % 2 == 0 ?
                Double.longBitsToDouble(1 + (rng.nextLong() >>> (12 + rng.nextInt(52)))) :
                Math.scalb(a, 600) * (1 + rng.nextDouble()) * Math.scalb(1.0, rng.nextInt(50) - 600);
            final double sa = Math.scalb(a, 600);
            final double sb = Math.scalb(b, 600);
            for (final double s : new double[] {1, -1}) {
                Assertions.assertEquals(StandardMath.atan2pi(sa, s * sb), StandardMath.atan2pi(a, s * b),
                    () -> String.format("atan2pi(%a, %a)", a, s * b));
                Assertions.assertEquals(StandardMath.atan2pi(-sb, s * sa), StandardMath.atan2pi(-b, s * a),
                    () -> String.format("atan2pi(%a, %a)", -b, s * a));
            }
        }
    }

    @Test
    public void testAtan2piSpecialValues() {
        final DoubleBinaryOperator fun = StandardMath::atan2pi;
        final String name = "atan2pi";

        // Signed zero
        assertEquals(one, zero, -zero, fun, name);
        assertEquals(-one, -zero, -zero, fun, name);

        for (final double x : new double[] {Double.MIN_VALUE, 1, Double.MAX_VALUE}) {
            assertEquals(one, zero, -x, fun, name);
            assertEquals(-one, -zero, -x, fun, name);
            assertEquals(zero, zero, x, fun, name);
            assertEquals(-zero, -zero, x, fun, name);
            assertEquals(0.5, inf, x, fun, name);
            assertEquals(-0.5, -inf, x, fun, name);
            assertEquals(0.5, inf, -x, fun, name);
            assertEquals(-0.5, -inf, -x, fun, name);
        }
        for (final double y : new double[] {Double.MIN_VALUE, 1, Double.MAX_VALUE}) {
            assertEquals(-0.5, -y, zero, fun, name);
            assertEquals(-0.5, -y, -zero, fun, name);
            assertEquals(0.5, y, zero, fun, name);
            assertEquals(0.5, y, -zero, fun, name);
            assertEquals(one, y, -inf, fun, name);
            assertEquals(-one, -y, -inf, fun, name);
            assertEquals(zero, y, inf, fun, name);
            assertEquals(-zero, -y, inf, fun, name);
        }

        assertEquals(0.75, inf, -inf, fun, name);
        assertEquals(-0.75, -inf, -inf, fun, name);
        assertEquals(0.25, inf, inf, fun, name);
        assertEquals(-0.25, -inf, inf, fun, name);

        for (final double x : NAN_VALUES) {
            for (final double y : new double[] {zero, -zero, 1, -1, inf, -inf, nan, x}) {
                assertEquals(nan, y, x, fun, name);
                assertEquals(nan, x, y, fun, name);
            }
        }
    }

    @Test
    public void testHypotSpecialValues() {
        final double[] values = {zero, Double.MIN_VALUE, one, Double.MAX_VALUE, inf, nan};
        for (final double x : values) {
            if (!Double.isNaN(x)) {
                assertHypot(x, x, zero);
            }
            if (Double.isInfinite(x)) {
                for (final double y : values) {
                    assertHypot(inf, x, y);
                }
                for (final double y : NAN_VALUES) {
                    assertHypot(inf, x, y);
                }
            } else {
                for (final double y : NAN_VALUES) {
                    assertHypot(nan, x, y);
                }
            }
        }
    }

    /**
     * Test Pythagorean triples: {@code (m^2 - n^2)^2 + (2mn)^2 = (m^2 + n^2)^2}. The result is exact.
     */
    @Test
    void testHypotExact() {
        final SplittableRandom rng = new SplittableRandom(98237492L);
        for (int i = 0; i < 100000; i++) {
            // The sum m^2 + n^2 < 2^53
            final long m = rng.nextLong(2, 1L << 26);
            final long n = rng.nextLong(1, m);
            // Include scaling of large and small arguments, and sub-normal arguments
            final double scale = Math.scalb(1.0, rng.nextInt(-1074, 971));
            assertHypot((m * m + n * n) * scale, (m * m - n * n) * scale, 2 * m * n * scale);
        }
    }

    /**
     * Test results just below a power of 2, where the spacing of doubles halves. The square root
     * of the rounded sum of squares is 1; the closest value to the exact result is {@code 1 - 2^-53}.
     */
    @Test
    void testHypotBelowPowerOfTwo() {
        final double expected = Math.nextDown(1.0);
        assertHypot(expected, 0.8714927845862355, 0.49040832620799707);
        assertHypot(expected, 0.8441637093824861, 0.5360854705749835);
        assertHypot(expected, 0.7451033356485185, 0.6669490379372708);
    }

    /**
     * Test the result is monotonic in each argument. The steps in the smaller argument are scaled
     * so the result changes.
     */
    @Test
    void testHypotMonotonic() {
        final SplittableRandom rng = new SplittableRandom(7823468L);
        for (int i = 0; i < 20000; i++) {
            final int gap = rng.nextInt(0, 27);
            final double x = 1 + rng.nextDouble();
            final double y = Math.scalb(1 + rng.nextDouble(), -gap);
            double a = x;
            double b = y;
            double pa = StandardMath.hypot(x, y);
            double pb = pa;
            final double step = Math.ulp(y) * Math.scalb(1.0, gap);
            for (int j = 0; j < 20; j++) {
                a = Math.nextUp(a);
                b += step;
                final double ra = StandardMath.hypot(a, y);
                final double rb = StandardMath.hypot(x, b);
                Assertions.assertTrue(ra >= pa, () -> "Not monotonic in x: " + x + ", " + y);
                Assertions.assertTrue(rb >= pb, () -> "Not monotonic in y: " + x + ", " + y);
                pa = ra;
                pb = rb;
            }
        }
    }

    private static void assertHypot(double expected, double x, double y) {
        final DoubleBinaryOperator fun = StandardMath::hypot;
        final String name = "hypot";
        // Evaluation is identical for any sign and order
        assertEquals(expected, x, y, fun, name);
        assertEquals(expected, x, -y, fun, name);
        assertEquals(expected, -x, y, fun, name);
        assertEquals(expected, -x, -y, fun, name);
        assertEquals(expected, y, x, fun, name);
        assertEquals(expected, y, -x, fun, name);
        assertEquals(expected, -y, x, fun, name);
        assertEquals(expected, -y, -x, fun, name);
    }

    @ParameterizedTest
    @EnumSource(value = TestCase.class, mode = Mode.MATCH_ANY, names = {"SINPI.*", "COSPI.*", "TANPI.*", "COTPI.*"})
    @Order(1)
    void testSinCosTanPi(TestCase tc) {
        assertFunction(tc);
    }

    @ParameterizedTest
    @EnumSource(value = TestCase.class, mode = Mode.MATCH_ANY, names = {"ASINPI.*", "ACOSPI.*", "ATANPI.*"})
    @Order(2)
    void testArcSinCosTanPi(TestCase tc) {
        assertFunction(tc);
    }

    @ParameterizedTest
    @EnumSource(value = TestCase.class, mode = Mode.MATCH_ANY, names = {"ACOSH.*", "ASINH.*", "ATANH.*"})
    @Order(3)
    void testInverseHyperbolic(TestCase tc) {
        assertFunction(tc);
    }

    @ParameterizedTest
    @EnumSource(value = TestCase.class, mode = Mode.MATCH_ANY, names = {"EXP.*"})
    @Order(4)
    void testExp(TestCase tc) {
        assertFunction(tc);
    }

    @ParameterizedTest
    @EnumSource(value = TestCase.class, mode = Mode.MATCH_ANY, names = {"LOG.*"})
    @Order(5)
    void testLog(TestCase tc) {
        assertFunction(tc);
    }

    @ParameterizedTest
    @EnumSource(value = BiTestCase.class, mode = Mode.MATCH_ANY, names = {"ATAN2PI.*"})
    @Order(101)
    void testAtan2Pi(BiTestCase tc) {
        assertFunction(tc);
    }

    @ParameterizedTest
    @EnumSource(value = BiTestCase.class, mode = Mode.MATCH_ANY, names = {"HYPOT.*"})
    @Order(102)
    void testHypot(BiTestCase tc) {
        assertFunction(tc);
    }

    @ParameterizedTest
    @EnumSource(value = BiTestCaseDL.class)
    @Order(103)
    void testPownCompoundn(BiTestCaseDL tc) {
        assertFunction(tc);
    }

    @ParameterizedTest
    @EnumSource(value = BiTestCase.class, mode = Mode.MATCH_ANY, names = {"POW.*"})
    @Order(104)
    void testPow(BiTestCase tc) {
        assertFunction(tc);
    }

    @Test
    public void testExpSpecialValues() {
        final DoubleUnaryOperator[] functions = {StandardMath::exp, StandardMath::exp10, StandardMath::exp2};
        final String[] names = {"exp", "exp10", "exp2"};
        for (int i = 0; i < names.length; i++) {
            final DoubleUnaryOperator fun = functions[i];
            final String name = names[i];
            for (final double x : new double[] {zero, Double.MIN_VALUE, Double.MIN_NORMAL, 0x1.0p-1000, 0x1.0p-56}) {
                assertEquals(one, x, fun, name);
                assertEquals(one, -x, fun, name);
            }
            for (final double x : new double[] {1100, 0x1.0p40, Double.MAX_VALUE, inf}) {
                assertEquals(inf, x, fun, name);
                assertEquals(zero, -x, fun, name);
            }
            for (final double x : NAN_VALUES) {
                assertEquals(nan, x, fun, name);
            }
        }
        assertEquals(Math.E, one, StandardMath::exp, "exp");
        // Limits of a finite result and of a non-zero result
        assertEquals(1.7976931348622732E308, 709.782712893384, StandardMath::exp, "exp");
        assertEquals(inf, Math.nextUp(709.782712893384), StandardMath::exp, "exp");
        assertEquals(Double.MIN_VALUE, -745.1332191019411, StandardMath::exp, "exp");
        assertEquals(zero, Math.nextDown(-745.1332191019411), StandardMath::exp, "exp");

        assertEquals(1.7976931348620926E308, 308.2547155599167, StandardMath::exp10, "exp10");
        assertEquals(inf, Math.nextUp(308.2547155599167), StandardMath::exp10, "exp10");
        assertEquals(Double.MIN_VALUE, -323.60724533877976, StandardMath::exp10, "exp10");
        assertEquals(zero, Math.nextDown(-323.60724533877976), StandardMath::exp10, "exp10");

        assertEquals(1.7976931348621742E308, 1023.9999999999999, StandardMath::exp2, "exp2");
        assertEquals(inf, Math.nextUp(1023.9999999999999), StandardMath::exp2, "exp2");
        assertEquals(Double.MIN_VALUE, -1074.9999999999998, StandardMath::exp2, "exp2");
        assertEquals(zero, Math.nextDown(-1074.9999999999998), StandardMath::exp2, "exp2");
    }

    /**
     * Test powers with an exact result, and all other integer powers of 10.
     */
    @Test
    void testExpExact() {
        for (int n = -1080; n <= 1030; n++) {
            assertEquals(Math.scalb(1.0, n), n, StandardMath::exp2, "exp2");
        }
        for (int n = -330; n <= 310; n++) {
            assertEquals(Double.parseDouble("1e" + n), n, StandardMath::exp10, "exp10");
        }
    }

    /**
     * Test the exponential functions are monotonic at the boundaries of the argument reduction.
     */
    @Test
    void testExpMonotonic() {
        final DoubleUnaryOperator[] functions = {StandardMath::exp, StandardMath::exp10, StandardMath::exp2};
        final double[] ln = {1, Math.log(10), Math.log(2)};
        for (int i = 0; i < ln.length; i++) {
            final DoubleUnaryOperator fun = functions[i];
            // Change of table index (odd k) and centre of the interval (even k)
            for (int k = -2 * 128 * 1076; k <= 2 * 128 * 1024; k += k > -2000 && k < 2000 ? 1 : 37) {
                final double c = k * (Math.log(2) / 256) / ln[i];
                double x = nextDown(c, 10);
                double y = fun.applyAsDouble(x);
                for (int j = 0; j < 20; j++) {
                    x = Math.nextUp(x);
                    final double y1 = fun.applyAsDouble(x);
                    if (!(y1 >= y)) {
                        Assertions.fail("Not monotonic at " + x + " function " + i);
                    }
                    y = y1;
                }
            }
        }
        // Changes of method: the bounds for the faster method, and integer powers of 10
        for (final int sign : new int[] {-1, 1}) {
            assertMonotonic(StandardMath::exp, sign * 708, 20);
            assertMonotonic(StandardMath::exp2, sign * 1022, 20);
            for (int n = 1; n <= 308; n++) {
                assertMonotonic(StandardMath::exp10, sign * n, 20);
            }
        }
    }

    @Test
    void testExpm1SpecialValues() {
        final DoubleUnaryOperator[] functions = {StandardMath::expm1, StandardMath::exp10m1, StandardMath::exp2m1};
        final String[] names = {"expm1", "exp10m1", "exp2m1"};
        for (int i = 0; i < names.length; i++) {
            final DoubleUnaryOperator fun = functions[i];
            final String name = names[i];
            assertEquals(zero, zero, fun, name);
            assertEquals(-zero, -zero, fun, name);
            for (final double x : new double[] {1099, 1100, 0x1.0p40, Double.MAX_VALUE, inf}) {
                assertEquals(inf, x, fun, name);
                assertEquals(-one, -x, fun, name);
            }
            for (final double x : NAN_VALUES) {
                assertEquals(nan, x, fun, name);
            }
        }

        // base^x - 1 = x * log(base) for small x, including sub-normal results
        for (final int sign : new int[] {-1, 1}) {
            for (final double x : new double[] {Double.MIN_VALUE, Double.MIN_NORMAL, 0x1.0p-1000, 0x1.0p-60}) {
                assertEquals(sign * x, sign * x, StandardMath::expm1, "expm1");
            }

            // The result is not x for the other bases
            assertEquals(sign * 2 * Double.MIN_VALUE, sign * Double.MIN_VALUE, StandardMath::exp10m1, "exp10m1");
            assertEquals(sign * 5.123421897409425E-308, sign * Double.MIN_NORMAL, StandardMath::exp10m1, "exp10m1");
            assertEquals(sign * 2.148918895799194E-301, sign * 0x1.0p-1000, StandardMath::exp10m1, "exp10m1");
            assertEquals(sign * Double.MIN_VALUE, sign * Double.MIN_VALUE, StandardMath::exp2m1, "exp2m1");
            assertEquals(sign * 1.5423036715619055E-308, sign * Double.MIN_NORMAL, StandardMath::exp2m1, "exp2m1");
            assertEquals(sign * 6.468890458846786E-302, sign * 0x1.0p-1000, StandardMath::exp2m1, "exp2m1");
        }

        // Limits of a finite result
        assertEquals(1.7976931348622732E308, 709.782712893384, StandardMath::expm1, "expm1");
        assertEquals(inf, Math.nextUp(709.782712893384), StandardMath::expm1, "expm1");
        assertEquals(1.7976931348620926E308, 308.2547155599167, StandardMath::exp10m1, "exp10m1");
        assertEquals(inf, Math.nextUp(308.2547155599167), StandardMath::exp10m1, "exp10m1");
        assertEquals(1.7976931348621742E308, 1023.9999999999999, StandardMath::exp2m1, "exp2m1");
        assertEquals(inf, Math.nextUp(1023.9999999999999), StandardMath::exp2m1, "exp2m1");
    }

    /**
     * Test integer powers minus 1. The expected value is exact or correctly rounded, except for ties.
     */
    @Test
    void testExpm1Exact() {
        for (int n = -1080; n <= 1023; n++) {
            if (Math.abs(n) != 54) {
                assertEquals(Math.scalb(1.0, n) - 1, n, StandardMath::exp2m1, "exp2m1");
            }
        }
        for (int n = -330; n <= 308; n++) {
            if (n != 16) {
                final double expected = new BigDecimal("1e" + n).subtract(BigDecimal.ONE).doubleValue();
                assertEquals(expected, n, StandardMath::exp10m1, "exp10m1");
            }
        }
        // Ties: the exact result is halfway between two doubles. The rounding is decided by
        // the error of the extended precision result and may not be ties-to-even.
        // 2^54 - 1: ties-to-even is 2^54
        assertEquals(0x1.0p54 - 2, 54, StandardMath::exp2m1, "exp2m1");
        // 2^-54 - 1
        assertEquals(-1, -54, StandardMath::exp2m1, "exp2m1");
        // 10^16 - 1
        assertEquals(1e16, 16, StandardMath::exp10m1, "exp10m1");
    }

    /**
     * Test the exponential functions minus 1 are monotonic at the boundaries of the argument reduction and the
     * changes of method.
     */
    @Test
    void testExpm1Monotonic() {
        final DoubleUnaryOperator[] functions = {StandardMath::expm1, StandardMath::exp10m1, StandardMath::exp2m1};
        final double[] ln = {1, Math.log(10), Math.log(2)};
        for (int i = 0; i < ln.length; i++) {
            final DoubleUnaryOperator fun = functions[i];
            // y = k ln(2) / 256 in [-41, 47]. Change of table index (odd k) and centre of the interval (even k)
            for (int k = -15200; k <= 17400; k++) {
                assertMonotonic(fun, k * (Math.log(2) / 256) / ln[i], 10);
            }
            // 2^-5 is EXPM1_SMALL: below this a table is not used; above 46 the result is exp(y);
            // below -40 the result is -1; 2^-54: below this the result is x for expm1
            for (final double y : new double[] {0x1.0p-5, -0x1.0p-5, 46, -40, 0x1.0p-54, -0x1.0p-54}) {
                assertMonotonic(fun, y / ln[i], 10000);
            }
            // 2^-100: below this the result is x * log(base)
            for (final double x : new double[] {0x1.0p-100, Double.MIN_NORMAL}) {
                assertMonotonic(fun, x, 10000);
                assertMonotonic(fun, -x, 10000);
            }
        }
    }

    @Test
    public void testLogSpecialValues() {
        final DoubleUnaryOperator fun = StandardMath::log;
        final String name = "log";
        assertLogSpecialValues(fun, name);

        // Limits
        assertEquals(-744.4400719213812, Double.MIN_VALUE, fun, name);
        assertEquals(-708.3964185322641, Double.MIN_NORMAL, fun, name);
        assertEquals(709.782712893384, Double.MAX_VALUE, fun, name);
        assertEquals(-0x1.0p-53, Math.nextDown(1.0), fun, name);
        assertEquals(2.2204460492503128E-16, Math.nextUp(1.0), fun, name);
    }

    @Test
    public void testLog1pSpecialValues() {
        final DoubleUnaryOperator fun = StandardMath::log1p;
        final String name = "log1p";
        assertLog1pSpecialValues(fun, name);

        // log1p(x) = x
        for (final double x : new double[] {Double.MIN_VALUE, Double.MIN_NORMAL, 0x1.0p-1000, 0x1.0p-54}) {
            assertEquals(x, x, fun, name);
            assertEquals(-x, -x, fun, name);
        }
        // Limits
        assertEquals(-36.7368005696771, -Math.nextDown(1.0), fun, name);
        assertEquals(709.782712893384, Double.MAX_VALUE, fun, name);
    }

    @Test
    public void testLog2SpecialValues() {
        final DoubleUnaryOperator fun = StandardMath::log2;
        final String name = "log2";
        assertLogSpecialValues(fun, name);

        // Limits
        assertEquals(-1074.0, Double.MIN_VALUE, fun, name);
        assertEquals(-1022.0, Double.MIN_NORMAL, fun, name);
        assertEquals(1024.0, Double.MAX_VALUE, fun, name);
        assertEquals(-1.6017132519074588E-16, Math.nextDown(1.0), fun, name);
        assertEquals(3.203426503814917E-16, Math.nextUp(1.0), fun, name);
    }

    @Test
    public void testLog2p1SpecialValues() {
        final DoubleUnaryOperator fun = StandardMath::log2p1;
        final String name = "log2p1";
        assertLog1pSpecialValues(fun, name);

        // log(1 + x) = x / log(base), including sub-normal results
        for (final int sign : new int[] {-1, 1}) {
            assertEquals(sign * Double.MIN_VALUE, sign * Double.MIN_VALUE, fun, name);
            assertEquals(sign * 3.2101030212800104E-308, sign * Double.MIN_NORMAL, fun, name);
            assertEquals(sign * 1.3464147942566833E-301, sign * 0x1.0p-1000, fun, name);
        }
        // Limits
        assertEquals(-53.0, -Math.nextDown(1.0), fun, name);
        assertEquals(1024.0, Double.MAX_VALUE, fun, name);
    }

    @Test
    public void testLog10SpecialValues() {
        final DoubleUnaryOperator fun = StandardMath::log10;
        final String name = "log10";
        assertLogSpecialValues(fun, name);

        // Limits
        assertEquals(-323.3062153431158, Double.MIN_VALUE, fun, name);
        assertEquals(-307.6526555685888, Double.MIN_NORMAL, fun, name);
        assertEquals(308.25471555991675, Double.MAX_VALUE, fun, name);
        assertEquals(-4.821637332766436E-17, Math.nextDown(1.0), fun, name);
        assertEquals(9.64327466553287E-17, Math.nextUp(1.0), fun, name);
    }

    @Test
    public void testLog10p1SpecialValues() {
        final DoubleUnaryOperator fun = StandardMath::log10p1;
        final String name = "log10p1";
        assertLog1pSpecialValues(fun, name);

        // log(1 + x) = x / log(base), including sub-normal results
        for (final int sign : new int[] {-1, 1}) {
            assertEquals(sign * 0.0, sign * Double.MIN_VALUE, fun, name);
            assertEquals(sign * 9.663372985768547E-309, sign * Double.MIN_NORMAL, fun, name);
            assertEquals(sign * 4.053112396770095E-302, sign * 0x1.0p-1000, fun, name);
        }
        // Limits
        assertEquals(-15.954589770191003, -Math.nextDown(1.0), fun, name);
        assertEquals(308.25471555991675, Double.MAX_VALUE, fun, name);
    }

    /**
     * Assert the special cases for a logarithm of {@code x}.
     *
     * @param fun Function
     * @param name Name of the function
     */
    private static void assertLogSpecialValues(DoubleUnaryOperator fun, String name) {
        assertEquals(-inf, zero, fun, name);
        assertEquals(-inf, -zero, fun, name);
        assertEquals(zero, one, fun, name);
        assertEquals(inf, inf, fun, name);
        for (final double x : new double[] {Double.MIN_VALUE, Double.MIN_NORMAL, 0.5, 1, 2, Double.MAX_VALUE, inf}) {
            assertEquals(nan, -x, fun, name);
        }
        for (final double x : NAN_VALUES) {
            assertEquals(nan, x, fun, name);
        }
    }

    /**
     * Assert the special cases for a logarithm of {@code 1 + x}.
     *
     * @param fun Function
     * @param name Name of the function
     */
    private static void assertLog1pSpecialValues(DoubleUnaryOperator fun, String name) {
        assertEquals(zero, zero, fun, name);
        assertEquals(-zero, -zero, fun, name);
        assertEquals(-inf, -one, fun, name);
        assertEquals(inf, inf, fun, name);
        for (final double x : new double[] {Math.nextUp(1.0), 2, 0x1.0p100, Double.MAX_VALUE, inf}) {
            assertEquals(nan, -x, fun, name);
        }
        for (final double x : NAN_VALUES) {
            assertEquals(nan, x, fun, name);
        }
    }

    /**
     * Test the logarithm of a power of the base is exact.
     */
    @Test
    void testLogExact() {
        for (int n = -1074; n <= 1023; n++) {
            final double x = Math.scalb(1.0, n);
            assertEquals(n, x, StandardMath::log2, "log2");
            Assertions.assertEquals(n, StandardMath.ilogb(x), () -> "log2 != ilogb(" + x + ")");
        }
        // Rounding of the logarithm just below a power of 2
        assertEquals(3, Math.nextDown(8.0), StandardMath::log2, "log2");
        Assertions.assertEquals(2, StandardMath.ilogb(Math.nextDown(8.0)));
        for (int n = -53; n <= 53; n++) {
            assertEquals(n, Math.scalb(1.0, n) - 1, StandardMath::log2p1, "log2p1");
        }
        // 10^n is exact up to n = 22; otherwise the double closest to 10^n has a logarithm that rounds to n
        for (int n = -307; n <= 308; n++) {
            assertEquals(n, Double.parseDouble("1e" + n), StandardMath::log10, "log10");
        }
        // 10^n - 1 is exact up to n = 15
        for (int n = 0; n <= 15; n++) {
            assertEquals(n, Double.parseDouble("1e" + n) - 1, StandardMath::log10p1, "log10p1");
        }
    }

    /**
     * Test log1p(x) matches log(1 + x) when the sum is exact.
     */
    @Test
    void testLog1pMatchesLog() {
        final DoubleUnaryOperator fun = StandardMath::log1p;
        final SplittableRandom rng = new SplittableRandom(268768123L);
        for (int i = 0; i < 20000; i++) {
            // 1 + x is a multiple of 2^-53 in (0, 1), or 2^-20 in [1, 2^32)
            final double y = (i & 1) == 0 ? rng.nextDouble() : 1 + (rng.nextLong() >>> 12 + rng.nextInt(20)) * 0x1.0p-20;
            if (y != 0) {
                assertEquals(StandardMath.log(y), y - 1, fun, "log1p");
            }
        }
        for (double x = 0x1.0p60; x < inf; x *= 1.9) {
            assertEquals(StandardMath.log(x), x, fun, "log1p");
        }
    }

    /**
     * Test the logarithm functions are monotonic at the boundaries of the argument reduction.
     */
    @Test
    void testLogMonotonic() {
        assertLogMonotonic(StandardMath::log, StandardMath::log1p);
        assertLogMonotonic(StandardMath::log2, StandardMath::log2p1);
        assertLogMonotonic(StandardMath::log10, StandardMath::log10p1);
    }

    /**
     * Assert the functions are monotonic at the boundaries of the argument reduction.
     *
     * @param log Logarithm of x
     * @param log1p Logarithm of 1 + x
     */
    private static void assertLogMonotonic(DoubleUnaryOperator log, DoubleUnaryOperator log1p) {
        // The argument is reduced to z in [first, 2 * first), which is divided into 256 table intervals.
        // The first boundary (0.6865234375) is the double with bits LOG_OFFSET. It is chosen so that
        // 1.0 is inside an interval, not on a boundary. Test at every boundary, scaled by 2^e.
        final double first = 0x1.5f8p-1;
        for (final int e : new int[] {-1074, -1050, -1022, -500, -20, -2, -1, 0, 1, 2, 20, 59, 60, 61, 500, 1022, 1023}) {
            for (long i = 0; i <= 256; i++) {
                final double z = Double.longBitsToDouble(Double.doubleToRawLongBits(first) + (i << 44));
                assertMonotonic(log, Math.scalb(z, e), 20);
                assertMonotonic(log1p, Math.scalb(z, e), 20);
                assertMonotonic(log1p, z - 1, 20);
                if (e < 0) {
                    assertMonotonic(log1p, -Math.scalb(z, e), 20);
                    assertMonotonic(log1p, Math.scalb(z, Math.max(-53, e)) - 1, 20);
                }
            }
        }
        // Changes of method in log1p(x):
        // 0x1.fcp-10 (0.0019378662109375) is COMPOUND_SMALL: below this x is used without a table;
        // 2^-54: below this the result is x for log1p; 2^-100: below this the result is x / log(base)
        for (final double x : new double[] {0x1.fcp-10, 0x1.0p-54, 0x1.0p-100, Double.MIN_NORMAL}) {
            assertMonotonic(log1p, x, 10000);
            assertMonotonic(log1p, -x, 10000);
        }
        // 2^60 is LOG1P_LARGE: from this value the result is log(x)
        assertMonotonic(log1p, 0x1.0p60, 10000);
        // Zero of log(x)
        assertMonotonic(log, 1, 10000);
        // Changes of method in log(x): sub-normal x; and x >= 2^1023 (LOG_HIGH) is scaled by 0.5
        assertMonotonic(log, Double.MIN_NORMAL, 10000);
        assertMonotonic(log, 0x1.0p1023, 10000);
    }

    /**
     * Return the value {@code n} steps below {@code x}. This is equivalent to {@code n} calls to
     * {@link Math#nextDown(double)}.
     *
     * @param x Argument (finite)
     * @param n Number of steps (strictly positive)
     * @return the value
     */
    private static double nextDown(double x, int n) {
        // Map the bits to an integer that is ordered as the double values, with +/- 0 as zero.
        // The mapping of a negative value is its own inverse.
        final long bits = Double.doubleToRawLongBits(x);
        final long i = (bits < 0 ? Long.MIN_VALUE - bits : bits) - n;
        return Double.longBitsToDouble(i < 0 ? Long.MIN_VALUE - i : i);
    }

    /**
     * Assert the function does not decrease for n values either side of x.
     *
     * @param fun Function
     * @param x Argument
     * @param n Number of values
     */
    private static void assertMonotonic(DoubleUnaryOperator fun, double x, int n) {
        double z = nextDown(x, n);
        double y = Double.NaN;
        for (int i = 0; i <= 2 * n; i++) {
            final double y1 = fun.applyAsDouble(z);
            if (y1 < y) {
                Assertions.fail("Not monotonic at " + z);
            }
            // Ignore an invalid argument
            y = y1;
            z = Math.nextUp(z);
        }
    }

    @Test
    void testDoubleIlogb() {
        Assertions.assertEquals(StandardMath.ILOGB0, StandardMath.ilogb(0.0));
        Assertions.assertEquals(StandardMath.ILOGB0, StandardMath.ilogb(-0.0));
        Assertions.assertEquals(Integer.MAX_VALUE, StandardMath.ilogb(Double.POSITIVE_INFINITY));
        Assertions.assertEquals(Integer.MAX_VALUE, StandardMath.ilogb(Double.NEGATIVE_INFINITY));
        for (final double x : NAN_VALUES) {
            Assertions.assertEquals(StandardMath.ILOGBNAN, StandardMath.ilogb(x));
        }
        // C23 specifies FP_ILOGB0 as INT_MIN or -INT_MAX
        // C23 specifies FP_ILOGBNAN as INT_MAX or INT_MIN
        // Test compliance.
        Assertions.assertEquals(-Integer.MAX_VALUE, StandardMath.ILOGB0);
        Assertions.assertEquals(Integer.MIN_VALUE, StandardMath.ILOGBNAN);
        // Check they are different from an infinite result
        Assertions.assertNotEquals(Integer.MAX_VALUE, StandardMath.ILOGB0);
        Assertions.assertNotEquals(Integer.MAX_VALUE, StandardMath.ILOGBNAN);

        final double[] values = {1.0, Math.nextUp(1.0), 1.23, Math.nextDown(2.0)};
        for (int i = Double.MIN_EXPONENT - 52; i <= Double.MAX_EXPONENT; i++) {
            final int e = i;
            for (final double x : values) {
                final double y = Math.scalb(x, i);
                Assertions.assertTrue(y > 0, () -> "created zero: 2^" + e);
                final int b = StandardMath.ilogb(y);
                Assertions.assertEquals(b, StandardMath.ilogb(-y), () -> "mismatch using: -" + y);
                final double xx = Math.scalb(y, -b);
                // The result is scaled back to [1, 2)
                Assertions.assertTrue(xx >= 1 && xx < 2, () -> "scaled not in [1, 2): " + xx + " * 2^" + e);
                // Round-trip scaling is not exact for sub-normals
                if (i >= Double.MIN_EXPONENT) {
                    Assertions.assertEquals(Math.getExponent(y), b, () -> "getExponent: " + x + " * 2^" + e);
                    Assertions.assertEquals(i, b, () -> x + " * 2^" + e);
                    Assertions.assertEquals(x, xx, () -> "round-trip: " + x + " * 2^" + e);
                }
                // Scaling back should be exact
                Assertions.assertEquals(y, Math.scalb(xx, b), () -> "scale back: " + x + " * 2^" + e);
            }
        }
    }

    @Test
    void testFloatIlogb() {
        Assertions.assertEquals(StandardMath.ILOGB0, StandardMath.ilogb(0.0f));
        Assertions.assertEquals(StandardMath.ILOGB0, StandardMath.ilogb(-0.0f));
        Assertions.assertEquals(Integer.MAX_VALUE, StandardMath.ilogb(Float.POSITIVE_INFINITY));
        Assertions.assertEquals(Integer.MAX_VALUE, StandardMath.ilogb(Float.NEGATIVE_INFINITY));
        for (final float x : FLOAT_NAN_VALUES) {
            Assertions.assertEquals(StandardMath.ILOGBNAN, StandardMath.ilogb(x));
        }
        // C23 specifies FP_ILOGB0 as INT_MIN or -INT_MAX
        // C23 specifies FP_ILOGBNAN as INT_MAX or INT_MIN
        // Test compliance.
        Assertions.assertEquals(-Integer.MAX_VALUE, StandardMath.ILOGB0);
        Assertions.assertEquals(Integer.MIN_VALUE, StandardMath.ILOGBNAN);
        // Check they are different from an infinite result
        Assertions.assertNotEquals(Integer.MAX_VALUE, StandardMath.ILOGB0);
        Assertions.assertNotEquals(Integer.MAX_VALUE, StandardMath.ILOGBNAN);

        final float[] values = {1.0f, Math.nextUp(1.0f), 1.23f, Math.nextDown(2.0f)};
        for (int i = Float.MIN_EXPONENT - 23; i <= Float.MAX_EXPONENT; i++) {
            final int e = i;
            for (final float x : values) {
                final float y = Math.scalb(x, i);
                Assertions.assertTrue(y > 0, () -> "created zero: 2^" + e);
                final int b = StandardMath.ilogb(y);
                Assertions.assertEquals(b, StandardMath.ilogb(-y), () -> "mismatch using: -" + y);
                final float xx = Math.scalb(y, -b);
                // The result is scaled back to [1, 2)
                Assertions.assertTrue(xx >= 1 && xx < 2, () -> "scaled not in [1, 2): " + xx + " * 2^" + e);
                // Round-trip scaling is not exact for sub-normals
                if (i >= Float.MIN_EXPONENT) {
                    Assertions.assertEquals(Math.getExponent(y), b, () -> "getExponent: " + x + " * 2^" + e);
                    Assertions.assertEquals(i, b, () -> x + " * 2^" + e);
                    Assertions.assertEquals(x, xx, () -> "round-trip: " + x + " * 2^" + e);
                }
                // Scaling back should be exact
                Assertions.assertEquals(y, Math.scalb(xx, b), () -> "scale back: " + x + " * 2^" + e);
            }
        }
    }

    @Test
    void testDoubleIsNormalIsSubnormal() {
        // Neither
        for (final double x : new double[] {0.0, Double.POSITIVE_INFINITY}) {
            assertClass(false, false, x);
        }
        for (final double x : NAN_VALUES) {
            assertClass(false, false, x);
        }
        // Limits of each range
        assertClass(false, true, Double.MIN_VALUE);
        assertClass(false, true, Math.nextDown(Double.MIN_NORMAL));
        assertClass(true, false, Double.MIN_NORMAL);
        assertClass(true, false, 1.0);
        assertClass(true, false, Double.MAX_VALUE);
        final SplittableRandom rng = new SplittableRandom(236482634L);
        for (int i = 0; i < 1000; i++) {
            // Random bits; and a random mantissa with the exponent of a sub-normal
            for (final double x : new double[] {Double.longBitsToDouble(rng.nextLong()), Double.longBitsToDouble(rng.nextLong() >>> 12)}) {
                final double a = Math.abs(x);
                assertClass(a >= Double.MIN_NORMAL && a <= Double.MAX_VALUE, a > 0 && a < Double.MIN_NORMAL, x);
            }
        }
    }

    /**
     * Assert the classification of {@code x} and {@code -x}.
     *
     * @param normal Expected result of isNormal.
     * @param subnormal Expected result of isSubnormal.
     * @param x Value.
     */
    private static void assertClass(boolean normal, boolean subnormal, double x) {
        for (final double v : new double[] {x, -x}) {
            Assertions.assertEquals(normal, StandardMath.isNormal(v), () -> "isNormal: " + v);
            Assertions.assertEquals(subnormal, StandardMath.isSubnormal(v), () -> "isSubnormal: " + v);
        }
    }

    @Test
    void testFloatIsNormalIsSubnormal() {
        // Neither
        for (final float x : new float[] {0.0f, Float.POSITIVE_INFINITY}) {
            assertClass(false, false, x);
        }
        for (final float x : FLOAT_NAN_VALUES) {
            assertClass(false, false, x);
        }
        // Limits of each range
        assertClass(false, true, Float.MIN_VALUE);
        assertClass(false, true, Math.nextDown(Float.MIN_NORMAL));
        assertClass(true, false, Float.MIN_NORMAL);
        assertClass(true, false, 1.0f);
        assertClass(true, false, Float.MAX_VALUE);
        final SplittableRandom rng = new SplittableRandom(236482634L);
        for (int i = 0; i < 1000; i++) {
            // Random bits; and a random mantissa with the exponent of a sub-normal
            for (final float x : new float[] {Float.intBitsToFloat(rng.nextInt()), Float.intBitsToFloat(rng.nextInt() >>> 9)}) {
                final float a = Math.abs(x);
                assertClass(a >= Float.MIN_NORMAL && a <= Float.MAX_VALUE, a > 0 && a < Float.MIN_NORMAL, x);
            }
        }
    }

    /**
     * Assert the classification of {@code x} and {@code -x}.
     *
     * @param normal Expected result of isNormal.
     * @param subnormal Expected result of isSubnormal.
     * @param x Value.
     */
    private static void assertClass(boolean normal, boolean subnormal, float x) {
        for (final float v : new float[] {x, -x}) {
            Assertions.assertEquals(normal, StandardMath.isNormal(v), () -> "isNormal: " + v);
            Assertions.assertEquals(subnormal, StandardMath.isSubnormal(v), () -> "isSubnormal: " + v);
        }
    }

    @Test
    public void testRootnSpecialValues() {
        final DoubleLongOperator fun = StandardMath::rootn;
        final String name = "rootn";

        // n=0 returns NaN
        for (final double x : NAN_VALUES) {
            assertEquals(nan, x, 0, fun, name);
        }
        for (final double x : new double[] {0.0, 1.0, 2.0, inf}) {
            assertEquals(nan, x, 0, fun, name);
            assertEquals(nan, -x, 0, fun, name);
        }

        for (final long[] ns : new long[][] {LONG_SPECIAL_INTEGERS, {-3, -2, -1, 1, 2, 3}}) {
            for (final long n : ns) {
                final boolean isOdd = (n & 1) == 1;

                // Signed zero / inf
                final double r0 = n < 0 ? inf : zero;
                final double r1 = n < 0 ? zero : inf;
                assertEquals(r0, zero, n, fun, name);
                assertEquals(isOdd ? -r0 : r0, -zero, n, fun, name);
                assertEquals(r1, inf, n, fun, name);
                assertEquals(isOdd ? -r1 : nan, -inf, n, fun, name);

                // NaN
                for (final double x : NAN_VALUES) {
                    assertEquals(nan, x, n, fun, name);
                }

                assertEquals(one, one, n, fun, name);
                assertEquals(isOdd ? -one : nan, -one, n, fun, name);

                // Negative x
                for (final double x : new double[] {Double.MIN_VALUE, Double.MIN_NORMAL, 0.5, 3, Double.MAX_VALUE}) {
                    assertEquals(isOdd ? -StandardMath.rootn(x, n) : nan, -x, n, fun, name);
                }
            }
        }
    }

    /**
     * Test rootn with results that are exact, or a single rounding of an exact value.
     */
    @Test
    void testRootnExact() {
        final DoubleLongOperator fun = StandardMath::rootn;
        final String name = "rootn";
        for (int n = 2; n <= 53; n++) {
            // x = (k 2^s)^n is exact
            for (int k = 1; k <= 20000; k += 2) {
                final BigInteger p = BigInteger.valueOf(k).pow(n);
                if (p.bitLength() > 53) {
                    break;
                }
                for (final int s : new int[] {-1021 / n, -300 / n, -1, 0, 1, 300 / n, 970 / n}) {
                    final double x = Math.scalb(p.doubleValue(), n * s);
                    final double y = Math.scalb((double) k, s);
                    assertEquals(y, x, n, fun, name);
                    if ((n & 1) == 1) {
                        assertEquals(-y, -x, n, fun, name);
                    }
                }
            }
        }
        // Powers of 2
        for (int n = 2; n <= 1074; n++) {
            for (int s = -1074 / n; s <= 1023 / n; s++) {
                final double x = Math.scalb(1.0, n * s);
                assertEquals(Math.scalb(1.0, s), x, n, fun, name);
                assertEquals(Math.scalb(1.0, -s), x, -n, fun, name);
            }
        }
        // Correctly rounded functions
        final SplittableRandom rng = new SplittableRandom(3826487234L);
        for (int i = 0; i < 1000; i++) {
            final double x = Double.longBitsToDouble(rng.nextLong() >>> 1);
            if (x < inf) {
                assertEquals(x, x, 1, fun, name);
                assertEquals(1 / x, x, -1, fun, name);
                assertEquals(Math.sqrt(x), x, 2, fun, name);
            }
        }
        // Limits of n: 1 + log(x) / n
        for (final long n : new long[] {Long.MAX_VALUE, Long.MIN_VALUE + 1}) {
            final double down = Math.nextDown(1.0);
            assertEquals(n < 0 ? down : one, Double.MAX_VALUE, n, fun, name);
            assertEquals(n < 0 ? one : down, Double.MIN_VALUE, n, fun, name);
            assertEquals(n < 0 ? -one : -down, -Double.MIN_VALUE, n, fun, name);
        }
        assertEquals(Math.nextDown(1.0), Double.MAX_VALUE, Long.MIN_VALUE, fun, name);
    }

    /**
     * Test the round trip {@code rootn(pown(x, n), n)} is exact. The rounding error of the power is up to
     * 0.5 ulp. The root divides the relative error by n; for {@code |n| >= 3} it is at most 1/3 ulp of x and
     * the result is rounded to x. For {@code n = 2} the square root of a rounded square is exact.
     *
     * <p>This requires that the power is a normal number.
     */
    @Test
    void testRootnPownRoundTrip() {
        final SplittableRandom rng = new SplittableRandom(7823468234L);
        // Limits for the exponent of n
        for (final int[] range : new int[][] {{1, 6}, {6, 31}, {31, 62}}) {
            int count = 0;
            for (int i = 0; i < 20000; i++) {
                // Uniform in [2^b, 2^(b+1)). All bits are random as the sign requires an odd n above 2^53.
                final int b = rng.nextInt(range[0], range[1]);
                final long m = (1L << b) | (rng.nextLong() >>> (64 - b));
                final long n = rng.nextBoolean() ? m : -m;
                // |x^n| is approximately uniform in the exponent; x = 1 is possible for large n
                final double z = Math.pow(2, rng.nextDouble(-1021, 1023) / n);
                final double x = rng.nextBoolean() ? z : -z;
                final double y = StandardMath.pown(x, n);
                if (Math.abs(y) >= Double.MIN_NORMAL && Math.abs(y) < inf) {
                    count++;
                    final double expected = (n & 1) == 0 ? z : x;
                    Assertions.assertEquals(expected, StandardMath.rootn(y, n), () -> "x=" + x + ", n=" + n);
                }
            }
            Assertions.assertTrue(count > 19000, () -> "Too few values: |n| from 2^" + range[0]);
        }
    }

    /**
     * Test rootn is monotonic in x across the intervals of the table for the logarithm.
     */
    @Test
    void testRootnMonotonic() {
        for (final long n : new long[] {2, 3, 4, 5, 64, 1001, 1L << 40}) {
            final DoubleUnaryOperator root = x -> StandardMath.rootn(x, n);
            final DoubleUnaryOperator inverse = x -> -StandardMath.rootn(x, -n);
            // Table intervals: the edges have the bits 0x3fe5f8... + i 2^44
            for (int i = 0; i < 256; i++) {
                final double w = Double.longBitsToDouble(0x3fe5f80000000000L + ((long) i << 44));
                for (final int e : new int[] {-1070, -700, -1, 0, 1, 700}) {
                    assertIncreasing(root, Math.scalb(w, e), 20, "rootn");
                    assertIncreasing(inverse, Math.scalb(w, e), 20, "1 / rootn");
                }
            }
            assertIncreasing(root, 1, 5000, "rootn");
            assertIncreasing(inverse, 1, 5000, "1 / rootn");
            assertIncreasing(root, Double.MIN_NORMAL, 5000, "rootn");
        }
    }

    @Test
    public void testPownSpecialValues() {
        final DoubleLongOperator fun = StandardMath::pown;
        final String name = "pown";

        // n=0 returns 1
        for (final double x : NAN_VALUES) {
            assertEquals(one, x, 0, fun, name);
        }
        for (final double x : new double[] {0.0, 1.0, inf, nan}) {
            assertEquals(one, x, 0, fun, name);
            assertEquals(one, -x, 0, fun, name);
            // Math.pow handles edge cases with the same behaviour
            Assertions.assertEquals(one, Math.pow(x, 0));
        }

        for (final long n : LONG_SPECIAL_INTEGERS) {
            final boolean isOdd = (n & 1) == 1;

            // Signed zero / inf
            if (n < 0) {
                assertEquals(inf, zero, n, fun, name);
                assertEquals(isOdd ? -inf : inf, -zero, n, fun, name);
                // pown(±∞,n) is equivalent to pown(±0,−n) for n not 0
                assertEquals(zero, inf, n, fun, name);
                assertEquals(isOdd ? -zero : zero, -inf, n, fun, name);
            } else {
                assertEquals(zero, zero, n, fun, name);
                assertEquals(isOdd ? -zero : zero, -zero, n, fun, name);
                // pown(±∞,n) is equivalent to pown(±0,−n) for n not 0
                assertEquals(inf, inf, n, fun, name);
                assertEquals(isOdd ? -inf : inf, -inf, n, fun, name);
            }

            // NaN
            for (final double x : NAN_VALUES) {
                assertEquals(nan, x, n, fun, name);
            }

            // 1^n
            assertEquals(one, one, n, fun, name);
            assertEquals(isOdd ? -one : one, -one, n, fun, name);

            // Math.pow handles edge cases with the same behaviour if n is exact as a double
            if (n <= (1L << 53) && n >= -(1L << 53)) {
                for (final double x : new double[] {zero, inf, nan}) {
                    assertEquals(Math.pow(x, n), x, n, fun, name);
                    assertEquals(Math.pow(-x, n), -x, n, fun, name);
                }
            }
        }
    }

    /**
     * Test pown with results that are exact, or a single rounding of an exact value.
     */
    @Test
    void testPownExact() {
        final DoubleLongOperator fun = StandardMath::pown;
        final String name = "pown";
        for (final double x : new double[] {Double.MIN_VALUE, 0x1.23p-1060, 1e-200, 0.1, 1.1, 3, 1e200,
            Double.MAX_VALUE}) {
            for (final double z : new double[] {x, -x}) {
                assertEquals(z, z, 1, fun, name);
                assertEquals(z * z, z, 2, fun, name);
                assertEquals(1 / z, z, -1, fun, name);
            }
        }
        // Squares with 54 bits are half-way between two doubles
        for (int i = 0; i < 100; i++) {
            final double x = 94906267 + 2 * i;
            assertEquals(x * x, x, 2, fun, name);
        }
        // Powers of 2 including sub-normal results
        for (int n = -1080; n <= 1030; n++) {
            final double e = Math.scalb(1.0, n);
            assertEquals(e, 2, n, fun, name);
            assertEquals(e, 0.5, -n, fun, name);
            assertEquals((n & 1) == 0 ? e : -e, -2, n, fun, name);
        }
        // Representable powers of i * 2^s: integers, fractions, and results at the limits of the exponent
        for (int i = 3; i < 100; i++) {
            long p = i;
            for (int n = 2; p * i < 1L << 53; n++) {
                p *= i;
                final int max = (Double.MAX_EXPONENT - 53) / n;
                final int min = -1074 / n;
                for (final int s : new int[] {0, 1, 10, max, -1, -4, -10, min}) {
                    final double x = Math.scalb((double) i, s);
                    final double e = Math.scalb((double) p, s * n);
                    assertEquals(e, x, n, fun, name);
                    assertEquals((n & 1) == 0 ? e : -e, -x, n, fun, name);
                }
            }
        }
    }

    /**
     * Test pown at the limits of the result, and with large n where the sign requires all bits of n.
     */
    @Test
    void testPownLimits() {
        final DoubleLongOperator fun = StandardMath::pown;
        final String name = "pown";
        for (final double x : new double[] {Double.MIN_VALUE, Double.MIN_NORMAL, 0x1.0p-600}) {
            assertEquals(zero, x, 3, fun, name);
            assertEquals(-zero, -x, 3, fun, name);
            assertEquals(inf, x, -4, fun, name);
            assertEquals(-inf, -x, -3, fun, name);
        }
        // The largest values use an extreme scale factor in the logarithm
        for (final double x : new double[] {0x1.0p600, 0x1.5p1023, 0x1.6p1023, Double.MAX_VALUE}) {
            assertEquals(inf, x, 3, fun, name);
            assertEquals(-inf, -x, 3, fun, name);
            assertEquals(zero, x, -4, fun, name);
            assertEquals(-zero, -x, -3, fun, name);
        }
        final double up = Math.nextUp(1.0);
        final double down = Math.nextDown(1.0);
        for (final long n : new long[] {Long.MAX_VALUE, Long.MAX_VALUE - 1}) {
            final double sign = (n & 1) == 0 ? 1 : -1;
            for (final double x : new double[] {up, 1.5, 0x1.0p100, Double.MAX_VALUE}) {
                assertEquals(inf, x, n, fun, name);
                assertEquals(sign * inf, -x, n, fun, name);
                assertEquals(zero, x, -n, fun, name);
                assertEquals(sign * zero, -x, -n, fun, name);
            }
            for (final double x : new double[] {down, 0.5, 0x1.0p-100, Double.MIN_VALUE}) {
                assertEquals(zero, x, n, fun, name);
                assertEquals(sign * zero, -x, n, fun, name);
                assertEquals(inf, x, -n, fun, name);
                assertEquals(sign * inf, -x, -n, fun, name);
            }
        }
        // Largest n with a non-zero result for the value below 1
        assertEquals(Double.MIN_VALUE, down, 6711563375777760776L, fun, name);
        assertEquals(zero, down, 6711563375777760777L, fun, name);
    }

    /**
     * Test pown and compoundn are monotonic in x across the switches between methods and the intervals
     * of the table for the logarithm.
     */
    @Test
    void testPownCompoundnMonotonic() {
        for (final long n : new long[] {3, 64, 1000, 1L << 31, 1L << 53, (1L << 53) + 1, 1L << 58}) {
            for (final long m : new long[] {n, -n}) {
                final double sign = m < 0 ? -1 : 1;
                final DoubleUnaryOperator pown = x -> sign * StandardMath.pown(x, m);
                final DoubleUnaryOperator compoundn = x -> sign * StandardMath.compoundn(x, m);
                // Negative x is reversed as the magnitude is increased
                final DoubleUnaryOperator compoundnNegative = x -> -sign * StandardMath.compoundn(-x, m);
                assertIncreasing(pown, 1, 5000, "pown");
                for (final double x : new double[] {0x1.0p-60, 0x1.0p-53, 0x1.0p-52, 0x1.fcp-10, 0.5}) {
                    assertIncreasing(compoundn, x, 5000, "compoundn");
                    assertIncreasing(compoundnNegative, x, 5000, "compoundn(-x)");
                }
            }
        }
        // Table intervals: the edges have the bits 0x3fe5f8... + i 2^44
        for (int i = 0; i < 256; i++) {
            final double w = Double.longBitsToDouble(0x3fe5f80000000000L + ((long) i << 44));
            for (final int n : new int[] {3, 700}) {
                assertIncreasing(x -> StandardMath.pown(x, n), w, 200, "pown");
                assertIncreasing(x -> -StandardMath.pown(x, -n), w, 200, "pown");
            }
        }
    }

    /**
     * Test compoundn with results that are exact, or a single rounding of an exact value.
     */
    @Test
    void testCompoundnExact() {
        final DoubleLongOperator fun = StandardMath::compoundn;
        final String name = "compoundn";
        for (final double x : new double[] {Double.MIN_VALUE, 0x1.0p-54, 0x1.0p-53, 0x1.8p-53, 1e-5, 0.1, 0.9, 1e10,
            Double.MAX_VALUE}) {
            assertEquals(1 + x, x, 1, fun, name);
            if (x < 1) {
                assertEquals(1 - x, -x, 1, fun, name);
            }
        }
        for (int n = -1080; n <= 1030; n++) {
            final double e = Math.scalb(1.0, n);
            assertEquals(e, 1, n, fun, name);
            assertEquals(e, -0.5, -n, fun, name);
        }
        // Representable powers of 1 + x = i * 2^s; x is exact as i < 2^7 and 1 + x is a multiple of 2^-40
        for (int i = 3; i < 100; i++) {
            long p = i;
            for (int n = 2; p * i < 1L << 53; n++) {
                p *= i;
                for (final int s : new int[] {0, 1, 10, 40, -1, -4, -10, -40}) {
                    final double x = Math.scalb((double) i, s) - 1;
                    assertEquals(Math.scalb((double) p, s * n), x, n, fun, name);
                }
            }
        }
        // Limits
        assertEquals(inf, 0x1.5p1023, 2, fun, name);
        assertEquals(inf, Double.MAX_VALUE, 2, fun, name);
        assertEquals(zero, Double.MAX_VALUE, -2, fun, name);
        for (final long n : new long[] {Long.MAX_VALUE, Long.MAX_VALUE - 1}) {
            assertEquals(one, 0x1.0p-120, n, fun, name);
            assertEquals(one, -Double.MIN_VALUE, n, fun, name);
            for (final double x : new double[] {0x1.0p-53, 0.5, Double.MAX_VALUE}) {
                assertEquals(inf, x, n, fun, name);
                assertEquals(zero, x, -n, fun, name);
            }
            for (final double x : new double[] {-0x1.0p-52, -0.5, -Math.nextDown(1.0)}) {
                assertEquals(zero, x, n, fun, name);
                assertEquals(inf, x, -n, fun, name);
            }
        }
    }

    @Test
    public void testCompoundnSpecialValues() {
        final DoubleLongOperator fun = StandardMath::compoundn;
        final String name = "compoundn";

        // n=0 returns 1
        for (final double x : NAN_VALUES) {
            assertEquals(one, x, 0, fun, name);
        }
        for (final double x : new double[] {0.0, 1.0, 2.0, inf, nan}) {
            assertEquals(one, x, 0, fun, name);
            if (x > 1) {
                // -x < -1
                assertEquals(nan, -x, 0, fun, name);
            } else {
                // -x >= -1, or is nan
                assertEquals(one, -x, 0, fun, name);
            }
        }

        for (final long n : LONG_SPECIAL_INTEGERS) {
            assertEquals(n < 0 ? inf : zero, -one, n, fun, name);
            assertEquals(n < 0 ? zero : inf, inf, n, fun, name);

            // NaN
            for (final double x : NAN_VALUES) {
                assertEquals(nan, x, n, fun, name);
            }

            // n != 0 has the same edge case behaviour using exp(n*log1p(x))
            for (final double x : new double[] {zero, inf, nan}) {
                assertEquals(Math.exp(n * Math.log1p(x)), x, n, fun, name);
                assertEquals(Math.exp(n * Math.log1p(-x)), -x, n, fun, name);
            }
        }
    }

    @Test
    void testPow1pSpecialValues() {
        final DoubleBinaryOperator fun = StandardMath::pow1p;
        final String name = "pow1p";
        final double[] positive = {Double.MIN_VALUE, 0x1.0p-60, 0.5, 1, 2, 3, 0x1.0p53, Double.MAX_VALUE, inf};
        for (final double y : positive) {
            // x < -1 matches pow (here the sum is exact, or the rounding has no effect)
            for (final double x : new double[] {-Math.nextUp(1.0), -1.5, -2, -3, -0x1.0p53, -Double.MAX_VALUE, -inf}) {
                assertEquals(StandardMath.pow(1 + x, y), x, y, fun, name);
                assertEquals(StandardMath.pow(1 + x, -y), x, -y, fun, name);
                assertEquals(one, x, zero, fun, name);
                assertEquals(one, x, -zero, fun, name);
                assertEquals(nan, x, nan, fun, name);
            }
            assertEquals(zero, -one, y, fun, name);
            assertEquals(inf, -one, -y, fun, name);
            assertEquals(inf, inf, y, fun, name);
            assertEquals(zero, inf, -y, fun, name);
            for (final double z : new double[] {zero, -zero}) {
                assertEquals(one, z, y, fun, name);
                assertEquals(one, z, -y, fun, name);
                assertEquals(one, y, z, fun, name);
            }
            // exponent is infinite
            assertEquals(inf, y, inf, fun, name);
            assertEquals(zero, y, -inf, fun, name);
            if (y < 1) {
                assertEquals(zero, -y, inf, fun, name);
                assertEquals(inf, -y, -inf, fun, name);
            }
        }
        // x < -1 requires integer exponent
        assertEquals(one, -2, inf, fun, name);
        assertEquals(one, -2, -inf, fun, name);
        assertEquals(-one, -2, 3, fun, name);
        assertEquals(one, -2, 4, fun, name);
        assertEquals(nan, -2, 0.5, fun, name);
        assertEquals(nan, -0x1.0p60, 2.5, fun, name);
        assertEquals(-inf, -0x1.0p60, 101, fun, name);
        assertEquals(-zero, -0x1.0p60, -101, fun, name);
        assertEquals(inf, -0x1.0p60, 100, fun, name);
        assertEquals(zero, -0x1.0p60, -100, fun, name);
        assertEquals(1 - 0x1.8p54, -0x1.8p54, 1, fun, name);
        // Integer exponents match compoundn
        for (final double x : new double[] {-1, -0.5, -zero, zero, 0.5, inf, nan}) {
            for (final long n : new long[] {0, 1, -1, 2, -2, 3, -3, 1L << 53, -(1L << 53), 1L << 62, Long.MIN_VALUE}) {
                assertEquals(StandardMath.compoundn(x, n), x, n, fun, name);
            }
        }
        for (final double na : NAN_VALUES) {
            for (final double z : new double[] {zero, -zero}) {
                assertEquals(one, na, z, fun, name);
                assertEquals(one, z, na, fun, name);
            }
            for (final double y : new double[] {-one, one, -0.5, 0.5, inf, -inf, nan}) {
                assertEquals(nan, na, y, fun, name);
                assertEquals(nan, y, na, fun, name);
            }
        }
    }

    /**
     * Test pow1p matches compoundn for an integer exponent, and pow when 1 + x is exact.
     */
    @Test
    void testPow1pMatchesCompoundnAndPow() {
        final SplittableRandom rng = new SplittableRandom(6723846287364L);
        for (int i = 0; i < 100000; i++) {
            final double u = rng.nextDouble();
            // |n log(1 + x)| < 750
            final double x = (rng.nextBoolean() ? 1 : -1) * Math.scalb(u, -rng.nextInt(50));
            // The exponent is limited to 2^53 to be exact as a double
            final double y = Math.min(0x1.0p53, 750 * rng.nextDouble() / Math.abs(Math.log1p(x)));
            final long n = (long) y * (rng.nextBoolean() ? 1 : -1);
            Assertions.assertEquals(StandardMath.compoundn(x, n), StandardMath.pow1p(x, n),
                () -> "x=" + x + ", n=" + n);
            // x < -1; the sum is exact
            final double x2 = -1 - Math.scalb(1 + u, rng.nextInt(-50, 52));
            final double y2 = rng.nextInt(-60, 60);
            Assertions.assertEquals(StandardMath.pow(1 + x2, y2), StandardMath.pow1p(x2, y2),
                () -> "x=" + x2 + ", y=" + y2);
        }
        // 1 + x is exact
        for (final double z : new double[] {0x1.0p-40, 0.125, 0.5, 0.75, 1.5, 2, 3, 10, 0x1.0p40}) {
            for (final double y : new double[] {-10.5, -1.5, -0.5, 0.25, 0.5, 2, 2.5, 7.25}) {
                Assertions.assertEquals(StandardMath.pow(z, y), StandardMath.pow1p(z - 1, y),
                    () -> "z=" + z + ", y=" + y);
            }
        }
    }

    /**
     * Test pow1p with results that are exact, or a single rounding of an exact value.
     */
    @Test
    void testPow1pExact() {
        final DoubleBinaryOperator fun = StandardMath::pow1p;
        final String name = "pow1p";
        for (final double x : new double[] {Double.MIN_VALUE, 0x1.0p-54, 0x1.8p-53, 1e-5, 0.1, 0.9, 1e10,
            Double.MAX_VALUE}) {
            assertEquals(1 + x, x, 1, fun, name);
            if (x < 1) {
                assertEquals(1 - x, -x, 1, fun, name);
            }
        }
        // 1 + x is a tie between two double values
        for (int i = 1; i < 100; i++) {
            final double x = 0x1.0p53 + i * (0x1.0p46 + 2);
            assertEquals(1 + x, x, 1, fun, name);
            assertEquals(1 - x, -x, 1, fun, name);
        }
        // (i^2 2^s)^(n/2) = i^n 2^(s n/2)
        for (int i = 3; i < 50; i++) {
            long p = i;
            for (int n = 2; p * i < 1L << 53; n++) {
                p *= i;
                for (final int s : new int[] {0, 2, 10, 40, -2, -4, -10, -40}) {
                    final double x = Math.scalb((double) (i * i), s) - 1;
                    assertEquals(Math.scalb((double) p, s / 2 * n), x, n * 0.5, fun, name);
                }
            }
        }
        // Limits. Include the largest |x| that is used as the reduced argument of the logarithm.
        final double small = Math.nextDown(0x1.fcp-10);
        for (final double y : new double[] {0x1.0p64, 0x1.0p1000, Double.MAX_VALUE}) {
            for (final double x : new double[] {0x1.0p-52, small, Math.nextUp(small), 0.5, Double.MAX_VALUE}) {
                assertEquals(inf, x, y, fun, name);
                assertEquals(zero, x, -y, fun, name);
            }
            for (final double x : new double[] {-0x1.0p-52, -small, -Math.nextUp(small), -0.5, -Math.nextDown(1.0)}) {
                assertEquals(zero, x, y, fun, name);
                assertEquals(inf, x, -y, fun, name);
            }
        }
        for (final double x : new double[] {Double.MIN_VALUE, -Double.MIN_VALUE, -0.5, 0.5, Double.MAX_VALUE}) {
            assertEquals(one, x, Double.MIN_VALUE, fun, name);
            assertEquals(one, x, -Double.MIN_VALUE, fun, name);
        }
    }

    /**
     * Test pow1p is monotonic in x and y across the switches between methods:
     * {@code x = -2^53}, {@code x = -1}, {@code |x| = 0x1.fcp-10} and {@code y = 1}.
     */
    @Test
    void testPow1pMonotonic() {
        for (final double a : new double[] {0.3, 2.5, 700.1, 0x1.0p31, 0x1.123456789p53, 0x1.0p60}) {
            for (final double x : new double[] {0x1.0p-60, 0x1.0p-53, 0x1.0p-52, 0x1.fcp-10, 0.5}) {
                assertIncreasing(z -> StandardMath.pow1p(z, a), x, 5000, name(a));
                assertIncreasing(z -> -StandardMath.pow1p(z, -a), x, 5000, name(-a));
                assertIncreasing(z -> -StandardMath.pow1p(-z, a), x, 5000, name(a));
                assertIncreasing(z -> StandardMath.pow1p(-z, -a), x, 5000, name(-a));
            }
        }
        for (final double x : new double[] {0x1.0p-60, 0x1.0p-30, 0x1.fbp-10, 0x1.fdp-10, 0.5, 3}) {
            for (final double s : new double[] {0.1, 1, 100, 600}) {
                final double y = s / Math.log1p(x);
                assertIncreasing(z -> StandardMath.pow1p(x, z), y, 5000, "pow1p in y");
                assertIncreasing(z -> -StandardMath.pow1p(x, -z), y, 5000, "pow1p in -y");
            }
        }
        // x < -1 requires an integer y. The magnitude of 1 + x decreases to zero at x = -1.
        for (final int n : new int[] {1, 2, 3, 4, 7, 18, 19}) {
            final DoubleUnaryOperator f = z -> Math.abs(StandardMath.pow1p(-z, n));
            final DoubleUnaryOperator g = z -> -Math.abs(StandardMath.pow1p(-z, -n));
            assertIncreasing(f, 0x1.0p53, 5000, name(n));
            assertIncreasing(g, 0x1.0p53, 5000, name(-n));
            assertIncreasing(f, 1 + 5000 * 0x1.0p-52, 5000, name(n));
            assertIncreasing(g, 1 + 5000 * 0x1.0p-52, 5000, name(-n));
        }
        for (final double a : new double[] {0.3, 1, 2, 2.5, 18.9}) {
            assertIncreasing(z -> -StandardMath.pow1p(-z, a), 1 - 5000 * 0x1.0p-53, 5000, name(a));
            assertIncreasing(z -> StandardMath.pow1p(-z, -a), 1 - 5000 * 0x1.0p-53, 5000, name(-a));
        }
        // y = 1 is the rounded sum
        for (final double x : new double[] {0x1.0p-60, 0x1.23p-53, 0x1.fbp-10, 0x1.fdp-10, 0.1, 0.9}) {
            assertIncreasing(z -> StandardMath.pow1p(x, z), 1, 5000, "pow1p in y");
            assertIncreasing(z -> -StandardMath.pow1p(-x, z), 1, 5000, "pow1p in y");
        }
        for (final double x : new double[] {3.3, 1e10, 0x1.0p53 + 2, 1e300}) {
            assertIncreasing(z -> StandardMath.pow1p(x, z), 1, 5000, "pow1p in y");
        }
    }

    /**
     * Create the name of a pow1p function with a fixed exponent.
     *
     * @param y Exponent
     * @return the name
     */
    private static String name(double y) {
        return "pow1p(x, " + y + ")";
    }

    @Test
    public void testPowSpecialValues() {
        final DoubleBinaryOperator fun = StandardMath::pow;
        final String name = "pow";
        final double[] odd = {1, 3, 5, 0x1.0p52 + 1, 0x1.0p53 - 1};
        final double[] notOdd = {2, 4, 0x1.0p53 - 2, 0x1.0p53, 0x1.0p53 + 2, 0x1.0p63, 0x1.0p64, Double.MAX_VALUE,
            Double.MIN_VALUE, 0.5, 1.5, 2.5, 3.5, 0x1.0p52 - 0.5};

        // pow(x, +/-0) and pow(1, y) are 1 for any argument, even a NaN
        for (final double z : new double[] {zero, Double.MIN_VALUE, 0.5, 1, 1.5, 2, 3, Double.MAX_VALUE, inf}) {
            for (final double y : new double[] {zero, -zero}) {
                assertEquals(one, z, y, fun, name);
                assertEquals(one, -z, y, fun, name);
            }
            assertEquals(one, one, z, fun, name);
            assertEquals(one, one, -z, fun, name);
        }
        for (final double z : NAN_VALUES) {
            assertEquals(one, z, zero, fun, name);
            assertEquals(one, z, -zero, fun, name);
            assertEquals(one, one, z, fun, name);
            for (final double y : new double[] {-one, 0.5, 2, 3, inf, -inf, nan}) {
                assertEquals(nan, z, y, fun, name);
                assertEquals(nan, y, z, fun, name);
            }
        }
        assertEquals(one, -one, inf, fun, name);
        assertEquals(one, -one, -inf, fun, name);

        for (final double y : odd) {
            assertEquals(zero, zero, y, fun, name);
            assertEquals(-zero, -zero, y, fun, name);
            assertEquals(inf, zero, -y, fun, name);
            assertEquals(-inf, -zero, -y, fun, name);
            assertEquals(inf, inf, y, fun, name);
            assertEquals(-inf, -inf, y, fun, name);
            assertEquals(zero, inf, -y, fun, name);
            assertEquals(-zero, -inf, -y, fun, name);
            assertEquals(-one, -one, y, fun, name);
            assertEquals(-one, -one, -y, fun, name);
        }
        for (final double y : notOdd) {
            for (final double sign : new double[] {1, -1}) {
                assertEquals(zero, sign * zero, y, fun, name);
                assertEquals(inf, sign * zero, -y, fun, name);
                assertEquals(inf, sign * inf, y, fun, name);
                assertEquals(zero, sign * inf, -y, fun, name);
            }
            // Finite x < 0
            final double e = Math.rint(y) == y ? 1 : nan;
            assertEquals(e, -one, y, fun, name);
            assertEquals(e, -one, -y, fun, name);
            if (e != 1) {
                for (final double x : new double[] {Double.MIN_VALUE, 0.5, 2, Double.MAX_VALUE}) {
                    assertEquals(nan, -x, y, fun, name);
                    assertEquals(nan, -x, -y, fun, name);
                }
            }
        }
        // Infinite y
        for (final double x : new double[] {zero, Double.MIN_VALUE, 0.5, Math.nextDown(1.0)}) {
            for (final double z : new double[] {x, -x}) {
                assertEquals(zero, z, inf, fun, name);
                assertEquals(inf, z, -inf, fun, name);
            }
        }
        for (final double x : new double[] {Math.nextUp(1.0), 2, Double.MAX_VALUE, inf}) {
            for (final double z : new double[] {x, -x}) {
                assertEquals(inf, z, inf, fun, name);
                assertEquals(zero, z, -inf, fun, name);
            }
        }
        // Math.pow has the same special cases except when |x| is 1
        final double[] values = {zero, Double.MIN_VALUE, 0.5, 2, Double.MAX_VALUE, inf, nan};
        for (final double x : values) {
            for (final double y : new double[] {zero, 1, 2, 3, 0.5, 1.5, 2000, 2001, 0x1.0p60, inf, nan}) {
                for (final double[] z : new double[][] {{x, y}, {-x, y}, {x, -y}, {-x, -y}}) {
                    final double e = Math.pow(z[0], z[1]);
                    if (e == 0 || !Double.isFinite(e)) {
                        assertEquals(e, z[0], z[1], fun, name);
                    }
                }
            }
        }
    }

    /**
     * Test pow matches powr for positive x, and pown for an integer exponent.
     */
    @Test
    void testPowMatchesPowrAndPown() {
        final DoubleBinaryOperator fun = StandardMath::pow;
        final String name = "pow";
        final SplittableRandom rng = new SplittableRandom(3674823468L);
        for (int i = 0; i < 20000; i++) {
            // Any finite x including sub-normal numbers
            final double x = Double.longBitsToDouble(1 + rng.nextLong(Double.doubleToRawLongBits(Double.MAX_VALUE)));
            final double y = 1000 * (rng.nextDouble() - 0.5) / Math.log(x);
            assertEquals(StandardMath.powr(x, y), x, y, fun, name);
            // x close to 1 with an integer y
            final long n = rng.nextLong() >> rng.nextInt(11, 62);
            final double z = 1 + 1000 * (rng.nextDouble() - 0.5) / Math.max(1000, Math.abs(n));
            assertEquals(StandardMath.pown(z, n), z, (double) n, fun, name);
            assertEquals(StandardMath.pown(-z, n), -z, (double) n, fun, name);
        }
        for (final double x : new double[] {Double.MIN_VALUE, 0x1.23p-1060, 0.1, 0.5, 3, 94906267, Double.MAX_VALUE}) {
            for (final double y : new double[] {-3, -2, -1, -0.5, 0.5, 1, 1.5, 2, 3}) {
                assertEquals(StandardMath.powr(x, y), x, y, fun, name);
            }
            for (int n = -4; n <= 4; n++) {
                assertEquals(StandardMath.pown(-x, n), -x, (double) n, fun, name);
            }
        }
    }

    @Test
    public void testPowrSpecialValues() {
        final DoubleBinaryOperator fun = StandardMath::powr;
        final String name = "powr";
        final double[] finite = {Double.MIN_VALUE, Double.MIN_NORMAL, 0.25, 0.5, 1, 2, 3, 0x1.0p53 - 1, 0x1.0p53, 0x1.0p62,
            Double.MAX_VALUE};

        for (final double z : finite) {
            // powr(x, +/-0) is 1 for finite x > 0
            assertEquals(one, z, zero, fun, name);
            assertEquals(one, z, -zero, fun, name);
            // powr(1, y) is 1 for finite y
            assertEquals(one, one, z, fun, name);
            assertEquals(one, one, -z, fun, name);
            // x < 0, including an integer exponent
            for (final double y : new double[] {zero, one, 2, 3, z, inf}) {
                assertEquals(nan, -z, y, fun, name);
                assertEquals(nan, -z, -y, fun, name);
                assertEquals(nan, -inf, y, fun, name);
                assertEquals(nan, -inf, -y, fun, name);
            }
        }
        // Zero and infinite x
        for (final double y : finite) {
            assertEquals(zero, zero, y, fun, name);
            assertEquals(zero, -zero, y, fun, name);
            assertEquals(inf, zero, -y, fun, name);
            assertEquals(inf, -zero, -y, fun, name);
            assertEquals(inf, inf, y, fun, name);
            assertEquals(zero, inf, -y, fun, name);
        }
        // Infinite y
        for (final double x : new double[] {zero, -zero, Double.MIN_VALUE, 0.5, Math.nextDown(1.0)}) {
            assertEquals(zero, x, inf, fun, name);
            assertEquals(inf, x, -inf, fun, name);
        }
        for (final double x : new double[] {Math.nextUp(1.0), 2, Double.MAX_VALUE, inf}) {
            assertEquals(inf, x, inf, fun, name);
            assertEquals(zero, x, -inf, fun, name);
        }
        // Indeterminate forms
        for (final double z : new double[] {zero, -zero}) {
            assertEquals(nan, zero, z, fun, name);
            assertEquals(nan, -zero, z, fun, name);
            assertEquals(nan, inf, z, fun, name);
        }
        assertEquals(nan, one, inf, fun, name);
        assertEquals(nan, one, -inf, fun, name);
        // NaN
        for (final double x : NAN_VALUES) {
            for (final double y : new double[] {zero, -zero, one, -one, 0.5, 2, 1.5, inf, -inf, nan}) {
                assertEquals(nan, x, y, fun, name);
                assertEquals(nan, y, x, fun, name);
            }
        }
    }

    /**
     * Test powr with results that are exact, or a single rounding of an exact value.
     */
    @Test
    void testPowrExact() {
        final DoubleBinaryOperator fun = StandardMath::powr;
        final String name = "powr";
        for (final double x : new double[] {Double.MIN_VALUE, 0x1.23p-1060, 1e-200, 0.1, 1.1, 3, 1e200,
            Double.MAX_VALUE}) {
            assertEquals(x, x, 1, fun, name);
            assertEquals(x * x, x, 2, fun, name);
            assertEquals(1 / x, x, -1, fun, name);
            assertEquals(Math.sqrt(x), x, 0.5, fun, name);
        }
        // Squares with 54 bits are half-way between two doubles
        for (int i = 0; i < 100; i++) {
            final double x = 94906267 + 2 * i;
            assertEquals(x * x, x, 2, fun, name);
        }
        // Powers of 2 including sub-normal results
        for (int n = -1080; n <= 1030; n++) {
            final double e = Math.scalb(1.0, n);
            assertEquals(e, 2, n, fun, name);
            assertEquals(e, 0.5, -n, fun, name);
            assertEquals(e, 16, 0.25 * n, fun, name);
        }
        // Representable powers of (i * 2^s)^4 with an exponent n / 4
        for (int i = 3; i < 100; i++) {
            long p = i;
            for (int n = 2; p * i < 1L << 53; n++) {
                p *= i;
                for (final int s : new int[] {0, 1, 10, -1, -4, -10}) {
                    final double x = Math.scalb((double) i * i * i * i, 4 * s);
                    assertEquals(Math.scalb((double) p, s * n), x, 0.25 * n, fun, name);
                }
            }
        }
        // Limits. An extreme y overflows the product with log(x).
        for (final double y : new double[] {0x1.0p63, 0x1.0p1000, Double.MAX_VALUE}) {
            for (final double x : new double[] {Math.nextUp(1.0), 1.5, Double.MAX_VALUE}) {
                assertEquals(inf, x, y, fun, name);
                assertEquals(zero, x, -y, fun, name);
            }
            for (final double x : new double[] {Math.nextDown(1.0), 0.5, Double.MIN_VALUE}) {
                assertEquals(zero, x, y, fun, name);
                assertEquals(inf, x, -y, fun, name);
            }
        }
        for (final double y : new double[] {0x1.0p-64, Double.MIN_NORMAL, Double.MIN_VALUE}) {
            for (final double x : new double[] {Double.MIN_VALUE, 0.5, 1.5, Double.MAX_VALUE}) {
                assertEquals(one, x, y, fun, name);
                assertEquals(one, x, -y, fun, name);
            }
        }
    }

    /**
     * Test powr is monotonic in x and matches pown for integer exponents.
     */
    @Test
    void testPowrMonotonic() {
        for (final double y : new double[] {0.1, 0.5, 1.5, 2, 2.5, 100.25, 0x1.0p53, 0x1.0p60}) {
            assertIncreasing(x -> StandardMath.powr(x, y), 1, 5000, "powr");
            assertIncreasing(x -> -StandardMath.powr(x, -y), 1, 5000, "powr");
            // The smallest normal number
            assertIncreasing(x -> StandardMath.powr(x, y), Double.MIN_NORMAL, 5000, "powr");
        }
        for (int i = 0; i < 256; i++) {
            final double w = Double.longBitsToDouble(0x3fe5f80000000000L + ((long) i << 44));
            for (final double y : new double[] {0.3, 700.5}) {
                assertIncreasing(x -> StandardMath.powr(x, y), w, 200, "powr");
            }
            for (final long n : new long[] {-64, -3, -1, 1, 2, 3, 64, 1000}) {
                final DoubleBinaryOperator fun = StandardMath::powr;
                assertEquals(StandardMath.pown(w, n), w, (double) n, fun, "powr");
            }
        }
    }

    @Test
    public void testRsqrtSpecialValues() {
        final DoubleUnaryOperator fun = StandardMath::rsqrt;
        assertEquals(inf, zero, fun, "rsqrt");
        assertEquals(-inf, -zero, fun, "rsqrt");
        assertEquals(zero, inf, fun, "rsqrt");
        for (final double x : new double[] {-Double.MIN_VALUE, -1, -Double.MAX_VALUE, -inf}) {
            assertEquals(nan, x, fun, "rsqrt");
        }
        for (final double x : NAN_VALUES) {
            assertEquals(nan, x, fun, "rsqrt");
        }
        // Even powers of 2 are exact
        for (int n = -537; n <= 511; n++) {
            assertEquals(Math.scalb(1.0, -n), Math.scalb(1.0, 2 * n), fun, "rsqrt");
        }
        // Examples where 1 / Math.sqrt(x) is not the closest value
        assertEquals(0.7071067811865476, 2, fun, "rsqrt");
        assertEquals(0.5773502691896257, 3, fun, "rsqrt");
        assertEquals(1, Math.nextDown(1.0), fun, "rsqrt");
    }

    /**
     * Test rsqrt is correctly rounded using random values of the significand and exponent.
     */
    @Test
    void testRsqrtRounding() {
        final SplittableRandom rng = new SplittableRandom(26378462834L);
        for (int i = 0; i < 20000; i++) {
            // Significand over two binades covers all cases of the square root
            assertRsqrt(rng.nextDouble(1, 4));
            // Positive finite, including sub-normal
            assertRsqrt(Double.longBitsToDouble(rng.nextLong(1, Double.doubleToRawLongBits(inf))));
            assertRsqrt(Double.longBitsToDouble(1 + (rng.nextLong(1L << 52) >>> rng.nextInt(52))));
        }
    }

    /**
     * Test rsqrt is correctly rounded for results very close to the midpoint of two values, and at limits.
     */
    @Test
    void testRsqrtHardCases() {
        // 1 / sqrt(1 - k 2^-53) = 1 + k 2^-54 + 3/8 k^2 2^-106 + ...
        // This is close to, and above, a midpoint for some k.
        for (int k = 1; k <= 500; k++) {
            for (final double x : new double[] {1 - k * 0x1.0p-53, 1 + k * 0x1.0p-52}) {
                assertRsqrt(x);
                assertRsqrt(x * 0x1.0p-1000);
                assertRsqrt(x * 0x1.0p1000);
            }
        }
        // Worst cases from the CORE-MATH project where the rounding is only correct using the integer
        // comparison: the result is on the opposite side of the midpoint to the cases above
        assertEquals(0.7782564489912313, 1.6510283997447917, StandardMath::rsqrt, "rsqrt");
        assertEquals(0.7051581572812067, 2.0110688150442444, StandardMath::rsqrt, "rsqrt");
        assertEquals(0.6727758258371291, 2.2093231536451094, StandardMath::rsqrt, "rsqrt");
        assertEquals(0.6484814059219098, 2.3779621850762522, StandardMath::rsqrt, "rsqrt");
        assertEquals(0.6131756163996066, 2.659685265571947, StandardMath::rsqrt, "rsqrt");
        // x = 1 / m^2 for a random midpoint m
        final SplittableRandom rng = new SplittableRandom(8723468234L);
        for (int i = 0; i < 20000; i++) {
            final BigDecimal m = new BigDecimal(rng.nextDouble(0.5, 1)).add(new BigDecimal(0x1.0p-54));
            assertRsqrt(BigDecimal.ONE.divide(m.multiply(m), MathContext.DECIMAL128).doubleValue());
        }
        // Limits: the smallest and largest values; smallest normal; and the change to use scaling
        for (int i = 0; i < 1000; i++) {
            assertRsqrt((i + 1) * Double.MIN_VALUE);
            assertRsqrt(Double.longBitsToDouble(Double.doubleToRawLongBits(Double.MAX_VALUE) - i));
            for (final double x : new double[] {Double.MIN_NORMAL, 0x1.0p-960}) {
                assertRsqrt(Double.longBitsToDouble(Double.doubleToRawLongBits(x) + i - 500));
            }
        }
    }

    /**
     * Assert rsqrt is correctly rounded: {@code 1 / sqrt(x)} is between the midpoints of the result
     * and the adjacent values.
     *
     * @param x Argument (positive and finite)
     */
    private static void assertRsqrt(double x) {
        final double y = StandardMath.rsqrt(x);
        // Create the 0.5 ulp bracket around y
        final BigDecimal yy = new BigDecimal(y);
        final BigDecimal lo = yy.subtract(new BigDecimal((y - Math.nextDown(y)) * 0.5));
        final BigDecimal hi = yy.add(new BigDecimal((Math.nextUp(y) - y) * 0.5));

        // lo < 1 / sqrt(x) < hi, as x * lo^2 < 1 < x * hi^2. Equality is not possible.
        final BigDecimal xx = new BigDecimal(x);
        Assertions.assertTrue(xx.multiply(lo).multiply(lo).compareTo(BigDecimal.ONE) < 0 &&
            xx.multiply(hi).multiply(hi).compareTo(BigDecimal.ONE) > 0, () -> "rsqrt(" + x + ") = " + y);
    }

    /**
     * Checks if the {@code double} value is odd.
     *
     * @param v Value (assumed to be positive finite and an integer)
     * @return true if odd
     */
    private static boolean isOdd(double v) {
        // Note:
        // Any value larger than 2^53 should be even.
        // If the input is positive then truncation of extreme doubles (>2^63)
        // to the primitive long creates an odd value: 2^63-1.
        // This is corrected by inverting the sign of v and the extreme is even: -2^63.
        // The isOdd function is correct for all positive finite v.
        return ((long) -v & 0x1) == 1;
    }

    /**
     * Assert the function matches the expected value.
     *
     * @param e Expected value
     * @param x Argument
     * @param n Argument
     * @param fun Operator
     * @param name Operator name
     */
    private static void assertEquals(double e, double x, long n, DoubleLongOperator fun, String name) {
        Assertions.assertEquals(e, fun.applyAsDouble(x, n), () -> name + "(" + x + "," + n + ")");
    }

    /**
     * Assert the function matches the expected value.
     *
     * @param e Expected value
     * @param x Argument
     * @param fun Operator
     * @param name Operator name
     */
    private static void assertEquals(double e, double x, DoubleUnaryOperator fun, String name) {
        Assertions.assertEquals(e, fun.applyAsDouble(x), () -> name + "(" + x + ")");
    }

    /**
     * Assert the function matches the expected value.
     *
     * @param e Expected value
     * @param x Argument
     * @param y Argument
     * @param fun Operator
     * @param name Operator name
     */
    private static void assertEquals(double e, double x, double y, DoubleBinaryOperator fun, String name) {
        Assertions.assertEquals(e, fun.applyAsDouble(x, y), () -> name + "(" + x + "," + y + ")");
    }

    /**
     * Assert the trigonomic functions (sinpi/cospi/tanpi) are close to the expected.
     * Expected results approaching 0 or infinity are ignored.
     */
    private static void assertSinCosTanPiClose(double e, double x, DoubleUnaryOperator fun, String name) {
        final double a = Math.abs(e);
        if (a > 0.001 && a < 1e10) {
            Assertions.assertEquals(e, fun.applyAsDouble(x), a * 1e-14, () -> name + "(" + x + ")");
        }
    }

    /**
     * Assert the function using extended precision.
     *
     * @param tc Test case
     */
    private static void assertFunction(TestCase tc) {
        final TestUtils.ErrorStatistics stats = new TestUtils.ErrorStatistics();
        final long start = System.nanoTime();
        try (DataReader in = new DataReader(tc.getFilename())) {
            while (in.next()) {
                try {
                    final double x = in.getDouble(0);
                    final BigDecimal expected = in.getBigDecimal(tc.getExpectedField());
                    final double actual = tc.getFunction().applyAsDouble(x);
                    TestUtils.assertEquals(expected, actual, tc.getTolerance(), stats::add,
                        () -> tc + " x=" + x);
                } catch (final NumberFormatException ex) {
                    Assertions.fail("Failed to load data: " + Arrays.toString(in.getFields()), ex);
                }
            }
        } catch (final IOException ex) {
            Assertions.fail("Failed to load data: " + tc.getFilename(), ex);
        }
        assertRms(tc, stats, System.nanoTime() - start);
    }

    /**
     * Assert the function using extended precision.
     *
     * @param tc Test case
     */
    private static void assertFunction(BiTestCase tc) {
        final TestUtils.ErrorStatistics stats = new TestUtils.ErrorStatistics();
        final long start = System.nanoTime();
        try (DataReader in = new DataReader(tc.getFilename())) {
            while (in.next()) {
                try {
                    final double a = in.getDouble(0);
                    final double b = in.getDouble(1);
                    final BigDecimal expected = in.getBigDecimal(tc.getExpectedField());
                    final double actual = tc.getFunction().applyAsDouble(a, b);
                    TestUtils.assertEquals(expected, actual, tc.getTolerance(), stats::add,
                        () -> tc + "(" + a + ", " + b + ")");
                } catch (final NumberFormatException ex) {
                    Assertions.fail("Failed to load data: " + Arrays.toString(in.getFields()), ex);
                }
            }
        } catch (final IOException ex) {
            Assertions.fail("Failed to load data: " + tc.getFilename(), ex);
        }
        assertRms(tc, stats, System.nanoTime() - start);
    }

    /**
     * Assert the function using extended precision.
     *
     * @param tc Test case
     */
    private static void assertFunction(BiTestCaseDL tc) {
        final TestUtils.ErrorStatistics stats = new TestUtils.ErrorStatistics();
        final long start = System.nanoTime();
        try (DataReader in = new DataReader(tc.getFilename())) {
            while (in.next()) {
                try {
                    final double x = in.getDouble(0);
                    final long y = in.getLong(1);
                    final BigDecimal expected = in.getBigDecimal(tc.getExpectedField());
                    final double actual = tc.getFunction().applyAsDouble(x, y);
                    TestUtils.assertEquals(expected, actual, tc.getTolerance(), stats::add,
                        () -> tc + " x=" + x + ", y=" + y);
                } catch (final NumberFormatException ex) {
                    Assertions.fail("Failed to load data: " + Arrays.toString(in.getFields()), ex);
                }
            }
        } catch (final IOException ex) {
            Assertions.fail("Failed to load data: " + tc.getFilename(), ex);
        }
        assertRms(tc, stats, System.nanoTime() - start);
    }

    /**
     * Assert the Root Mean Square (RMS) error of the function is below the allowed
     * maximum for the specified TestError.
     *
     * @param te Test error
     * @param stats Error statistics
     * @param nanos Duration in nanoseconds
     */
    private static void assertRms(TestError te, TestUtils.ErrorStatistics stats, long nanos) {
        final double rms = stats.getRMS();
        debugRms(te.toString(), stats.getMaxAbs(), rms, stats.getMean(), stats.size(), nanos);
        Assertions.assertTrue(rms <= te.getRmsTolerance(),
            () -> String.format("%s RMS %s < %s", te, rms, te.getRmsTolerance()));
    }

    /**
     * Output the maximum and RMS ulp for the named test. Used for reporting the
     * errors and setting appropriate test tolerances. This is relevant across
     * different JDK implementations where the java.util.Math functions used in
     * BoostGamma may compute to different accuracy.
     *
     * @param name Test name
     * @param maxAbsUlp Maximum |ulp|
     * @param rmsUlp RMS ulp
     * @param meanUlp Mean ulp
     * @param size Number of measurements
     * @param nanos Duration in nanoseconds
     */
    private static void debugRms(String name, double maxAbsUlp, double rmsUlp, double meanUlp,
        int size, long nanos) {
        if (doReporting()) {
            report("%-38s   max %14.6g   RMS %14.6g   mean %14.6g  n %5d  (%.3gms)%n",
                name, maxAbsUlp, rmsUlp, meanUlp, size, nanos * 1e-6);
        }
    }

    /**
     * Check if reporting to stdout. Prints the JDK version on first return of true.
     *
     * <p>Some test fixtures also use the reporting setting to configure random
     * skipping of tests to reduce build times.
     *
     * @return true if reporting
     * @see #reporting
     */
    private static boolean doReporting() {
        if (reporting < 0) {
            return false;
        }
        if (reporting == 0) {
            reporting = 1;
            report("JDK %s %s%n",
                System.getProperty("java.vm.vendor"),
                System.getProperty("java.vm.version")
            );
        }
        return true;
    }

    /**
     * Print the formatted message to stdout.
     *
     * <p><strong>WARNING: Use only in testing code</strong>.
     * No message will be printed when the reporting flag is not configured.
     *
     * @param format Format string.
     * @param args Arguments.
     * @see java.io.PrintStream#printf(String, Object...)
     */
    private static void report(String format, Object... args) {
        if (reporting >= 0) {
            // CHECKSTYLE: stop regexp
            System.out.printf(format, args);
            // CHECKSTYLE: stop regexp
        }
    }
}
