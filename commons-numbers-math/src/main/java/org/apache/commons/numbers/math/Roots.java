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
 * Computes the functions using a square root for {@link StandardMath}.
 */
final class Roots {
    /**
     * hypot: difference of the magnitude bits for the early return of the larger magnitude. A
     * difference of at least 27 * 2^52 is a ratio above 2^26.91 (see ATAN_RATIO in {@link ArcTrigPi}): the larger
     * magnitude is the correctly rounded result as {@code (lo / hi)^2 / 2 < 2^-54}.
     */
    private static final long HYPOT_GAP = 27L << 52;
    /**
     * hypot hot path: lower bound on the smaller magnitude (2^-450). All terms of the residual are zero or
     * a normal number: they are multiples of the square of the least significant bit, which is at least
     * 2^-1004. This holds for a bound down to 2^-459.
     */
    private static final long HYPOT_LOW = Double.doubleToRawLongBits(0x1.0p-450);
    /** hypot hot path: upper bound on the larger magnitude (2^500); the sum of squares cannot overflow. */
    private static final long HYPOT_HIGH = Double.doubleToRawLongBits(0x1.0p500);
    /** Bits of 2^-960: the residual of the square root in rsqrt is exact above this. */
    private static final long RSQRT_LOW = Double.doubleToRawLongBits(0x1.0p-960);
    /** 1 - 2^-47: lower bound of the correction in rsqrt. */
    private static final double RSQRT_DOWN = 1 - 0x1.0p-47;
    /** 1 + 2^-47: upper bound of the correction in rsqrt. */
    private static final double RSQRT_UP = 1 + 0x1.0p-47;

    /** No instances. */
    private Roots() {}

    /**
     * Computes the low part of the exact square {@code x * x = xx + low} using Dekker's split.
     * The products of the split parts must not overflow or underflow.
     *
     * @param x Factor.
     * @param xx Square {@code x * x}.
     * @return the low part
     */
    private static double squareLow(double x, double xx) {
        final double c = MathSupport.SPLIT * x;
        final double xh = c - (c - x);
        final double xl = x - xh;
        return ((xh * xh - xx) + 2 * xh * xl) + xl * xl;
    }

    /**
     * Implementation of {@link StandardMath#hypot(double, double)}.
     *
     * @param x argument
     * @param y argument
     * @return sqrt(x^2 + y^2)
     */
    static double hypot(double x, double y) {
        final long ax = Double.doubleToRawLongBits(x) & Long.MAX_VALUE;
        final long ay = Double.doubleToRawLongBits(y) & Long.MAX_VALUE;
        final long hi = Math.max(ax, ay);
        final long lo = Math.min(ax, ay);
        // The larger magnitude is the result for a large exponent gap. This includes a finite
        // value with infinite or NaN (the result is the non-finite value) but not NaN with infinity.
        if (hi - lo >= HYPOT_GAP) {
            return Double.longBitsToDouble(hi);
        }
        // Single test for: smaller magnitude < 2^-450 (including zero), larger magnitude >= 2^500
        // (including infinite and NaN)
        if (((lo - HYPOT_LOW) | (HYPOT_HIGH - 1 - hi)) < 0) {
            return hypotCold(hi, lo);
        }
        return hypotKernel(x, y, hi, lo);
    }

    /**
     * Computes hypot for the cold path: NaN, zero or infinite arguments, or arguments that require
     * scaling. The difference of the magnitude bits must be below {@link #HYPOT_GAP}.
     *
     * @param hi Magnitude bits of the larger argument.
     * @param lo Magnitude bits of the smaller argument.
     * @return sqrt(x^2 + y^2)
     */
    private static double hypotCold(long hi, long lo) {
        if (hi >= MathSupport.INF) {
            // NaN or infinite: infinity takes precedence over NaN
            return hi == MathSupport.INF || lo == MathSupport.INF ? Double.POSITIVE_INFINITY : Double.NaN;
        }
        if (lo == 0) {
            return Double.longBitsToDouble(hi);
        }
        if (hi >= HYPOT_HIGH) {
            // lo > hi 2^-27 >= 2^473: the values scaled by 2^-600 are normal
            return hypotKernel(Double.longBitsToDouble(hi) * 0x1.0p-600,
                               Double.longBitsToDouble(lo) * 0x1.0p-600) * 0x1.0p600;
        }
        // lo < 2^-450 and hi < 2^-423: scale up by 2^600 (exact).
        // A sub-normal is scaled from its significand bits so no operation has a sub-normal operand.
        // All scaled values are multiples of 2^-474 so the low parts of the squares are exact.
        final double a = scaleUp(hi);
        final double b = scaleUp(lo);
        if (hi >= MathSupport.MIN_NORMAL) {
            // The result >= hi is normal: the rescale is exact
            return hypotKernel(a, b) * 0x1.0p-600;
        }
        // Possible sub-normal result: round the root once to a multiple of 2^-474 (the scaled
        // MIN_VALUE). The root is s + e with e = res / (2s). The root is below sqrt(2) 2^-1022:
        // the grid of 2^-1074 is also the spacing of the first normal binade, so the rounded
        // multiple m of 2^-1074 is the bits of the result, sub-normal or normal.
        final double aa = a * a;
        final double bb = b * b;
        final double r = aa + bb;
        final double s = Math.sqrt(r);
        final double c = r - aa;
        final double low = ((aa - (r - c)) + (bb - c)) + (squareLow(a, aa) + squareLow(b, bb));
        final double ss = s * s;
        final double res = ((r - ss) - squareLow(s, ss)) + low;
        // In units of 2^-474: q = s 2^474 < 2^53 (exact). s is within 1.25 ulp of the root,
        // and 1 ulp of s is at most 1 unit: the rounding offset from floor(q) is in [-1, 2].
        // There are no exact ties: (2m + 1)^2 2^-950 is not a sum of squares of multiples of 2^-474.
        final double q = s * 0x1.0p474;
        final double fq = Math.floor(q);
        final double frac = (q - fq) + res / (2 * s) * 0x1.0p474;
        return Double.longBitsToDouble((long) fq + (long) Math.floor(frac + 0.5));
    }

    /**
     * Scales the magnitude bits of a finite value below 2^-423 up by 2^600. A sub-normal value is
     * scaled from its significand bits.
     *
     * @param bits Magnitude bits.
     * @return the scaled value
     */
    private static double scaleUp(long bits) {
        return bits < MathSupport.MIN_NORMAL ? bits * 0x1.0p-474 : Double.longBitsToDouble(bits) * 0x1.0p600;
    }

    /**
     * Computes {@code sqrt(x^2 + y^2)} for non-negative {@code x >= y}.
     *
     * @param x Larger value.
     * @param y Smaller value.
     * @return sqrt(x^2 + y^2)
     * @see #hypotKernel(double, double, long, long)
     */
    private static double hypotKernel(double x, double y) {
        return hypotKernel(x, y, Double.doubleToRawLongBits(x), Double.doubleToRawLongBits(y));
    }

    /**
     * Computes {@code sqrt(x^2 + y^2)}. The magnitudes must be at least 2^-459 (or multiples of 2^-511)
     * so the terms of the residual do not underflow, and the sum of squares must not overflow.
     *
     * <p>The values {@code x} and {@code y} have any sign and order. The bits are those of their
     * magnitudes with the larger first. The caller has both; the first estimate of the root uses the
     * values and does not wait for the bits.
     *
     * <p>The result {@code s} from the rounded sum is within 1.25 ulp of the root. It is corrected by
     * one ulp using the residual {@code res = x^2 + y^2 - s^2}: the root is above the midpoint
     * {@code s + u/2} when {@code res > s u}, approximately (u = ulp(s)). Below a power of 2 the
     * spacing of doubles is {@code u/2} and the correction downwards uses half the step.
     *
     * <p>Each square is split using the high 26 bits of the value: {@code v^2 = vh^2 + (v - vh)(v + vh)}.
     * The squares of the high parts are exact, and so is the difference {@code hi^2 - sh^2} as the root is
     * at most {@code sqrt(2)} times the larger value. The high parts cancel to about {@code 2^-23 s^2} and
     * the other terms are of this size. So the rounding errors in the residual are below {@code 2^-20 s u},
     * and the result is the closest double unless the root is that close to a midpoint.
     *
     * @param x Value.
     * @param y Value.
     * @param hi Magnitude bits of the larger argument.
     * @param lo Magnitude bits of the smaller argument.
     * @return sqrt(x^2 + y^2)
     */
    private static double hypotKernel(double x, double y, long hi, long lo) {
        final double s = Math.sqrt(x * x + y * y);
        final double a = Double.longBitsToDouble(hi);
        final double b = Double.longBitsToDouble(lo);
        final double ah = Double.longBitsToDouble(hi & MathSupport.HIGH26);
        final double bh = Double.longBitsToDouble(lo & MathSupport.HIGH26);
        final double sh = Double.longBitsToDouble(Double.doubleToRawLongBits(s) & MathSupport.HIGH26);
        final double res = ((ah * ah - sh * sh) + bh * bh) +
            (((a - ah) * (a + ah) + (b - bh) * (b + bh)) - (s - sh) * (s + sh));
        final long sb = Double.doubleToRawLongBits(s);
        final double u = Double.longBitsToDouble(sb & MathSupport.INF) * 0x1.0p-52;
        final double t = s * u;
        // s is a power of 2 when the mantissa is zero
        final boolean p2 = (sb & MathSupport.MANTISSA) == 0;
        final double ud = p2 ? u * 0.5 : u;
        final double td = p2 ? t * 0.5 : t;
        return s + ((res > t ? u : 0) - (res < -td ? ud : 0));
    }

    /**
     * Implementation of {@link StandardMath#rsqrt(double)}.
     *
     * @param x the argument
     * @return the reciprocal square root of x
     */
    static double rsqrt(double x) {
        final long bits = Double.doubleToRawLongBits(x);
        // Negative x (including -0.0) has negative bits
        if (bits < RSQRT_LOW || bits >= MathSupport.INF) {
            if (bits <= 0 || bits >= MathSupport.INF) {
                return 1 / Math.sqrt(x);
            }
            // Scale by an even power of 2 (exact)
            return rsqrtKernel(x * 0x1.0p200) * 0x1.0p100;
        }
        return rsqrtKernel(x);
    }

    /**
     * Computes {@code 1 / sqrt(x)}, correctly rounded.
     *
     * <p>Uses {@code y = 1 / s} with {@code s = sqrt(x)}, both rounded, and the residuals {@code r = x - s^2} and
     * {@code t = 1 - s y}. Then {@code 1 / sqrt(x) = y (1 + t - r y^2 / 2 + ...) = y + d}. The error is below
     * {@code 2^-102.4 y}: the omitted terms of the series, and the rounding of the residuals and of {@code d}.
     *
     * <p>The error is below {@code 2^-47 |d|} unless {@code |d| < 0.2 ulp(y)}, where the result is {@code y}.
     * So if {@code y + d (1 - 2^-47)} and {@code y + d (1 + 2^-47)} round to the same value then it is the result.
     * Otherwise the exact result is close to the midpoint of the two values and is rounded using integers.
     *
     * @param x the argument in [2^-960, 2^1024)
     * @return the reciprocal square root of x
     */
    private static double rsqrtKernel(double x) {
        final double s = Math.sqrt(x);
        final double y = 1 / s;
        // Split to 26 and 27 bits. All terms of the residuals are exact except the last product.
        final double sh = Double.longBitsToDouble(Double.doubleToRawLongBits(s) & MathSupport.HIGH26);
        final double sl = s - sh;
        final double yh = Double.longBitsToDouble(Double.doubleToRawLongBits(y) & MathSupport.HIGH26);
        final double yl = y - yh;
        final double r = ((x - sh * sh) - 2 * sh * sl) - sl * sl;
        final double t = ((1 - sh * yh) - sh * yl - sl * yh) - sl * yl;
        final double d = y * (t - 0.5 * (r * y * y));
        final double a = y + d * RSQRT_DOWN;
        final double b = y + d * RSQRT_UP;
        return a == b ? a : rsqrtRound(x, Math.min(a, b));
    }

    /**
     * Rounds {@code 1 / sqrt(x)} to {@code a} or the next value up, when it is close to the midpoint {@code m} of
     * these. The result is above {@code m} if {@code x m^2 < 1}.
     *
     * <p>With the integer significands X of x (53 bits) and M of m (54 bits) this compares {@code X M^2} to a power
     * of 2: 2^159 or 2^160. The relative difference is below 2^-98 so the difference is below 2^63 in magnitude: it is
     * the low 64 bits of {@code X M^2} as a signed integer. It is not zero as M is odd and above 1.
     *
     * @param x the argument (normal)
     * @param a the lower value of the result
     * @return the rounded result
     */
    private static double rsqrtRound(double x, double a) {
        final long xi = (Double.doubleToRawLongBits(x) & MathSupport.MANTISSA) | MathSupport.MIN_NORMAL;
        final long m = (((Double.doubleToRawLongBits(a) & MathSupport.MANTISSA) | MathSupport.MIN_NORMAL) << 1) + 1;
        return xi * m * m < 0 ? Math.nextUp(a) : a;
    }
}
