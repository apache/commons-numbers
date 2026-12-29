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

/**
 * Constants and methods shared by the implementations of the functions in {@link StandardMath}.
 */
final class MathSupport {
    /** Bits of +infinity. */
    static final long INF = Double.doubleToRawLongBits(Double.POSITIVE_INFINITY);
    /** Bits of 1.0. */
    static final long ONE = Double.doubleToRawLongBits(1.0);
    /** Threshold for the tiny path of the functions of one argument: 2^-100. Below this the result is the
     * first term of the series: the next term is {@code < 2^-190} relative to it. Above it the terms of
     * the kernels do not underflow (arithmetic on subnormal values is very slow on some platforms). */
    static final long TINY = Double.doubleToRawLongBits(0x1.0p-100);
    /** Mask for the high 26 significant bits of a double. */
    static final long HIGH26 = 0xffff_ffff_f800_0000L;
    /** Mask for the high 12 significant bits of a double. */
    static final long HIGH12 = 0xffff_fe00_0000_0000L;
    /** Dekker split multiplier 2^27 + 1. */
    static final double SPLIT = 0x1.0p27 + 1;
    /** Bits of MIN_NORMAL. */
    static final long MIN_NORMAL = Double.doubleToRawLongBits(Double.MIN_NORMAL);
    /** Mask for the 52-bit mantissa of a double. */
    static final long MANTISSA = MIN_NORMAL - 1;

    /** No instances. */
    private MathSupport() {}

    /**
     * Computes the low part of the exact product {@code x * y = xy + low} using Dekker's split.
     * The products of the split parts must not overflow or underflow.
     *
     * @param x First factor.
     * @param y Second factor.
     * @param xy Product {@code x * y}.
     * @return the low part
     */
    static double productLow(double x, double y, double xy) {
        double c = SPLIT * x;
        final double xh = c - (c - x);
        final double xl = x - xh;
        c = SPLIT * y;
        final double yh = c - (c - y);
        final double yl = y - yh;
        return ((xh * yh - xy) + xh * yl + xl * yh) + xl * yl;
    }

    /**
     * Computes {@code (wh + wl) * 2^e} correctly rounded, including subnormal results, without
     * arithmetic on subnormal values. The result must not overflow.
     *
     * @param wh High part (positive, normal; {@code < 1} if {@code e < -1074}).
     * @param wl Low part ({@code |wl| <= ulp(wh) / 2}).
     * @param e Exponent.
     * @return (wh + wl) * 2^e
     */
    static double scaleTiny(double wh, double wl, int e) {
        if ((int) (Double.doubleToRawLongBits(wh) >>> 52) + e > 0) {
            // Normal: scaling by 2^e is exact (wh is the rounded result as |wl| <= ulp(wh) / 2)
            return Double.longBitsToDouble(Double.doubleToRawLongBits(wh) + ((long) e << 52));
        }
        // Subnormal: the result is w * 2^k units of 2^-1074
        final int k = e + 1074;
        if (k < 0) {
            // w < 1: below half a unit
            return 0;
        }
        // Round wh to a multiple of 2^-k by adding c = 2^(52-k) (c > wh; the ulp of c is 2^-k).
        // The bits above c are the number of units, i.e. the bits of the result.
        final long bc = (long) (1023 + 52 - k) << 52;
        final double c = Double.longBitsToDouble(bc);
        final double s = c + wh;
        long r = Double.doubleToRawLongBits(s) - bc;
        // Correct using the exact remainder and the tail. rem -/+ half is exact and a multiple of
        // ulp(wh): the tail decides the rounding only when wh is a tie.
        final double rem = wh - (s - c);
        final double half = Double.longBitsToDouble((long) (1023 - 1 - k) << 52);
        if (rem - half > -wl) {
            r++;
        } else if (rem + half < -wl) {
            r--;
        }
        return Double.longBitsToDouble(r);
    }
}
