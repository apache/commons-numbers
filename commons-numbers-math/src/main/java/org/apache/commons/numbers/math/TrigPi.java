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
 * Computes the trigonometric functions of {@code pi * x} for {@link StandardMath}.
 */
final class TrigPi {
    /**
     * 1.5 * 2^52: adding and subtracting rounds {@code |y| < 2^51} to an integer (ties to even).
     *
     * <p>Used for the exact argument reduction of the pi functions: {@code 2x = n + t} with
     * {@code n = rint(2x)} and {@code |t| <= 1/2}, for {@code |x| < 2^50}. The sum
     * {@code s = 2x + TOINT} holds n in the low bits of its significand, so the quadrant
     * {@code n mod 4} is the low 2 bits of {@code s}; {@code n = s - TOINT} and {@code t = 2x - n}
     * are exact. The kernels take {@code t = 2r}, where {@code x = n/2 + r}: this avoids
     * the multiplication {@code r = x - n/2} on the critical path.
     */
    private static final double TOINT = 0x1.8p52;
    /** Bits of 2^50: above this 4|x| is an integer and the result is from the octant table. */
    private static final long LARGE = Double.doubleToRawLongBits(0x1.0p50);
    /** Offset for an unsigned compare: {@code abits + CMP_ONE < CMP_T} for {@code 0 < abits < bits(t)},
     * where {@code CMP_T = Long.MIN_VALUE + bits(t) - 1}. */
    private static final long CMP_ONE = Long.MIN_VALUE - 1;
    /** Tiny threshold converted to bits suitable for an unsigned compare excluding zero. */
    private static final long CMP_TINY = Long.MIN_VALUE + MathSupport.TINY - 1;
    /** sqrt(1/2) = sin(pi/4) = cos(pi/4), correctly rounded. */
    private static final double SQRT_HALF = 0x1.6a09e667f3bcdp-1;
    /** sin(pi x) for |x| = n/2 by quadrant n mod 4. */
    private static final double[] SIN_QUADRANT = {0, 1, 0, -1};
    /** cos(pi x) for |x| = n/2 by quadrant n mod 4. */
    private static final double[] COS_QUADRANT = {1, 0, -1, 0};
    /** sin(pi x) for |x| = k/4 by octant k mod 8 (positive x). */
    private static final double[] SIN_OCTANT = {0, SQRT_HALF, 1, SQRT_HALF, 0, -SQRT_HALF, -1, -SQRT_HALF};
    /** cos(pi x) for |x| = k/4 by octant k mod 8. */
    private static final double[] COS_OCTANT = {1, SQRT_HALF, 0, -SQRT_HALF, -1, -SQRT_HALF, 0, SQRT_HALF};
    /** tan(pi x) by octant {@code 4|x| mod 8} for {@code |x| >= 2^50} (positive x). */
    private static final double[] TAN_OCTANT = {0.0, 1, Double.POSITIVE_INFINITY, -1,
        -0.0, 1, Double.NEGATIVE_INFINITY, -1};
    /** cot(pi x) by octant {@code 4|x| mod 8} for {@code |x| >= 2^50} (positive x). */
    private static final double[] COT_OCTANT = {Double.POSITIVE_INFINITY, 1, 0.0, -1,
        Double.NEGATIVE_INFINITY, 1, -0.0, -1};
    /** Bits of tan(pi x) for an integer or half-integer x by quadrant; the sign of a zero is added. */
    private static final long[] TAN_ZERO_POLE = {0L, MathSupport.INF, 0L, MathSupport.INF | Long.MIN_VALUE};
    /** Bits of cot(pi x) for an integer or half-integer x by quadrant; the sign of an infinity is added. */
    private static final long[] COT_ZERO_POLE = {MathSupport.INF, 0L, MathSupport.INF, Long.MIN_VALUE};
    /** 1.5 * 2^47: {@code a + TAN_SHIFT} rounds {@code a} to a multiple of 1/32; the multiple is the low bits. */
    private static final double TAN_SHIFT = 0x1.8p47;
    /** pi/2. */
    private static final double PI_2 = 0x1.921fb54442d18p0;
    /**
     * Smallest table index of the additive cot; below this the cot is not dominated by the
     * table value and uses {@link #cotNearPole(double)}.
     */
    private static final int COT_MIN = 4;
    /**
     * Additive table for {@code tan(pi a/2)} and {@code cot(pi a/2)} with {@code a = j/32 + r}, 8 per
     * {@code (j, cot)} for {@code j} in [0, 16]: {@code B_h, B_l, G_hh, G_x, S, V, 0, 0}.
     * {@code B} is the value at {@code j/32} (double-double); {@code S = 1 + T^2} and {@code V = T}
     * for tan ({@code T = tan(pi j/64)}), {@code S = -(1 + C^2)} and {@code V = -C} for cot
     * ({@code C = cot(pi j/64)}); {@code G = S pi/2} as a 26-bit high part {@code G_hh} and
     * remainder {@code G_x}. The cot rows with {@code j < COT_MIN} are not used (zero).
     * Computed using multi-precision arithmetic.
     */
    private static final double[] TAN_TABLE = {
        0x0.0p+0, 0x0.0p+0, 0x1.921fb50000000p+0,
        0x1.110b4611a6263p-26, 0x1.0000000000000p+0, 0x0.0p+0,
        0x0.0p+0, 0x0.0p+0, 0x0.0p+0,
        0x0.0p+0, 0x0.0p+0, 0x0.0p+0,
        0x0.0p+0, 0x0.0p+0, 0x0.0p+0,
        0x0.0p+0, 0x1.927278a3b1162p-5, 0x1.ada13ceebab9dp-64,
        0x1.9318280000000p+0, 0x1.11b85097417f7p-26, 0x1.009e2aed8470bp+0,
        0x1.927278a3b1162p-5, 0x0.0p+0, 0x0.0p+0,
        0x0.0p+0, 0x0.0p+0, 0x0.0p+0,
        0x0.0p+0, 0x0.0p+0, 0x0.0p+0,
        0x0.0p+0, 0x0.0p+0, 0x1.936bb8c5b2da2p-4,
        0x1.87d054f689d7ap-58, 0x1.9606518000000p+0, 0x1.fe6dc036422c5p-27,
        0x1.027bbc55126bcp+0, 0x1.936bb8c5b2da2p-4, 0x0.0p+0,
        0x0.0p+0, 0x0.0p+0, 0x0.0p+0,
        0x0.0p+0, 0x0.0p+0, 0x0.0p+0,
        0x0.0p+0, 0x0.0p+0, 0x0.0p+0,
        0x1.2fcac73a60640p-3, 0x1.2cfb5a746f62cp-58, 0x1.9af8d60000000p+0,
        0x1.7d8afa7034487p-27, 0x1.05a20690eccd6p+0, 0x1.2fcac73a60640p-3,
        0x0.0p+0, 0x0.0p+0, 0x0.0p+0,
        0x0.0p+0, 0x0.0p+0, 0x0.0p+0,
        0x0.0p+0, 0x0.0p+0, 0x0.0p+0,
        0x0.0p+0, 0x1.975f5e0553158p-3, 0x1.ef5d367441946p-61,
        0x1.a208ca8000000p+0, 0x1.3613c1f8a339bp-26, 0x1.0a210181ef62ap+0,
        0x1.975f5e0553158p-3, 0x0.0p+0, 0x0.0p+0,
        0x1.41bfee2424771p+2, 0x1.10706fed37f0ep-55, -0x1.4a2bad0000000p+5,
        -0x1.1502c2fc92eb9p-22, -0x1.a462e31bdae84p+4, -0x1.41bfee2424771p+2,
        0x0.0p+0, 0x0.0p+0, 0x1.007fa758626aep-2,
        0x1.5a6d6c3c8b6a7p-57, 0x1.ab5ac70000000p+0, 0x1.ad8b9e93c9c8dp-26,
        0x1.100ff8e583becp+0, 0x1.007fa758626aep-2, 0x0.0p+0,
        0x0.0p+0, 0x1.ff01305ecd8dcp+1, -0x1.89fcd637fbf3bp-55,
        -0x1.a9b1d28000000p+4, -0x1.742a7c7f0e590p-24, -0x1.0f016fc6f89f5p+4,
        -0x1.ff01305ecd8dcp+1, 0x0.0p+0, 0x0.0p+0,
        0x1.36a08355c63dcp-2, -0x1.d704d1bfdb6e8p-57, 0x1.b720818000000p+0,
        0x1.f2f528cc199fap-27, 0x1.178e922b82ab6p+0, 0x1.36a08355c63dcp-2,
        0x0.0p+0, 0x0.0p+0, 0x1.a5f59e90600ddp+1,
        -0x1.b7a14d0d691bep-54, -0x1.2a41f70000000p+4, -0x1.495e71263558dp-22,
        -0x1.7bc0e397df3dep+3, -0x1.a5f59e90600ddp+1, 0x0.0p+0,
        0x0.0p+0, 0x1.6e649f7d78649p-2, 0x1.78e945dc3913cp-57,
        0x1.c59b118000000p+0, 0x1.31bfc1b83496dp-26, 0x1.20c63df97c1a3p+0,
        0x1.6e649f7d78649p-2, 0x0.0p+0, 0x0.0p+0,
        0x1.65bc6cc825147p+1, 0x1.aca947bfb1dccp-56, -0x1.bae3590000000p+3,
        -0x1.557b0458cba98p-23, -0x1.19f3890b15cd8p+3, -0x1.65bc6cc825147p+1,
        0x0.0p+0, 0x0.0p+0, 0x1.a827999fcef32p-2,
        0x1.08b2fb1366ea9p-56, 0x1.d71e0e0000000p+0, 0x1.66ca341cbcb4ep-26,
        0x1.2bec333018867p+0, 0x1.a827999fcef32p-2, 0x0.0p+0,
        0x0.0p+0, 0x1.3504f333f9de6p+1, 0x1.21165f626cdd5p-53,
        -0x1.573bf30000000p+3, -0x1.e431ff8e0e8f9p-23, -0x1.b504f333f9de6p+2,
        -0x1.3504f333f9de6p+1, 0x0.0p+0, 0x0.0p+0,
        0x1.e450e0d273e7ap-2, 0x1.41522f15e53c5p-56, 0x1.ec13c50000000p+0,
        0x1.458731dab168ap-26, 0x1.39441eba90f3dp+0, 0x1.e450e0d273e7ap-2,
        0x0.0p+0, 0x0.0p+0, 0x1.0ea21d716fbf7p+1,
        0x1.7ce6cb463c972p-54, -0x1.12f8610000000p+3, -0x1.87c3a1261e09ep-23,
        -0x1.5e1a5cc48eac3p+2, -0x1.0ea21d716fbf7p+1, 0x0.0p+0,
        0x0.0p+0, 0x1.11ab7190834ecp-1, -0x1.e564bcd1e635dp-55,
        0x1.0281790000000p+1, 0x1.fdb436de68260p-26, 0x1.4923c6c1c85f9p+0,
        0x1.11ab7190834ecp-1, 0x0.0p+0, 0x0.0p+0,
        0x1.def13b73c1406p+0, 0x1.0fb3e75c7098ep-55, -0x1.c4677f0000000p+2,
        -0x1.bf1ac84801967p-27, -0x1.20026f5550db3p+2, -0x1.def13b73c1406p+0,
        0x0.0p+0, 0x0.0p+0, 0x1.32e1889047ffdp-1,
        -0x1.10b4421e6a4f8p-55, 0x1.114b418000000p+1, 0x1.2f847d0ae651dp-25,
        0x1.5bf7fc4a90a5fp+0, 0x1.32e1889047ffdp-1, 0x0.0p+0,
        0x0.0p+0, 0x1.ab1c35d8a74eap+0, -0x1.b6fb77846d763p-56,
        -0x1.7c5d518000000p+2, -0x1.97c7e163d3f46p-26, -0x1.e44b8f5e486c2p+1,
        -0x1.ab1c35d8a74eap+0, 0x0.0p+0, 0x0.0p+0,
        0x1.561b82ab7f990p-1, 0x1.7a8c52172b675p-55, 0x1.22d41d8000000p+1,
        0x1.5ba833604d1e2p-25, 0x1.724b6105c2f32p+0, 0x1.561b82ab7f990p-1,
        0x0.0p+0, 0x0.0p+0, 0x1.7f218e25a7461p+0,
        0x1.419fa6954928fp-54, -0x1.45b3ff0000000p+2, -0x1.b8f61a6c9625dp-24,
        -0x1.9eb2b5dd4f935p+1, -0x1.7f218e25a7461p+0, 0x0.0p+0,
        0x0.0p+0, 0x1.7bb99ed2990cfp-1, -0x1.aa7538e44e996p-55,
        0x1.37a7b78000000p+1, 0x1.43344b3b9e315p-26, 0x1.8ccfc8b6a0058p+0,
        0x1.7bb99ed2990cfp-1, 0x0.0p+0, 0x0.0p+0,
        0x1.592d11142fa55p+0, 0x1.6a085e3bc3af6p-55, -0x1.1b4ca58000000p+2,
        -0x1.a8ad819725438p-24, -0x1.68b53ffbb5540p+1, -0x1.592d11142fa55p+0,
        0x0.0p+0, 0x0.0p+0, 0x1.a43002ae42850p-1,
        -0x1.a6db80fe796fep-56, 0x1.507ada0000000p+1, 0x1.83a43b0ba1b7dp-28,
        0x1.ac6b647332e92p+0, 0x1.a43002ae42850p-1, 0x0.0p+0,
        0x0.0p+0, 0x1.37efd8d87607ep+0, -0x1.87e5ad9735569p-56,
        -0x1.f396bb8000000p+1, -0x1.dd97e47e91e31p-28, -0x1.3e0c50ca4550cp+1,
        -0x1.37efd8d87607ep+0, 0x0.0p+0, 0x0.0p+0,
        0x1.d00cbc7384d2ep-1, 0x1.8dcad85e60fbep-56, 0x1.6e3a308000000p+1,
        0x1.00ca6994ccf46p-25, 0x1.d24b8af13dc2bp+0, 0x1.d00cbc7384d2ep-1,
        0x0.0p+0, 0x0.0p+0, 0x1.1a73d55278c4bp+0,
        0x1.946cc0b66979fp-54, -0x1.bdd2728000000p+1, -0x1.fb46ad42ea6fdp-26,
        -0x1.1bd1b33185f62p+1, -0x1.1a73d55278c4bp+0, 0x0.0p+0,
        0x0.0p+0, 0x1.0000000000000p+0, 0x0.0p+0,
        0x1.921fb50000000p+1, 0x1.110b4611a6263p-25, 0x1.0000000000000p+1,
        0x1.0000000000000p+0, 0x0.0p+0, 0x0.0p+0,
        0x1.0000000000000p+0, 0x0.0p+0, -0x1.921fb50000000p+1,
        -0x1.110b4611a6263p-25, -0x1.0000000000000p+1, -0x1.0000000000000p+0,
        0x0.0p+0, 0x0.0p+0,
    };
    /**
     * Table for {@link #cotNearPole(double)}, 4 per {@code j < COT_MIN}: {@code T_h, T_l, G_hh, G_x} with
     * {@code T = tan(pi j/64)} (double-double) and {@code G = T pi/2} as a 26-bit high part and remainder.
     */
    private static final double[] COT_POLE_TABLE = {
        0x0.0p+0, 0x0.0p+0, 0x0.0p+0,
        0x0.0p+0, 0x1.927278a3b1162p-5, 0x1.ada13ceebab9dp-64,
        0x1.3c14cd0000000p-4, 0x1.0f9a976aa62afp-31, 0x1.936bb8c5b2da2p-4,
        0x1.87d054f689d7ap-58, 0x1.3cd88f8000000p-3, 0x1.b11cb00afc3c0p-29,
        0x1.2fcac73a60640p-3, 0x1.2cfb5a746f62cp-58, 0x1.dd320d8000000p-3,
        0x1.95b96940af150p-34,
    };
    /** High part of pi/2 (26 significant bits): PI_H * t is exact for t with 26 significant bits. */
    private static final double PI_H = 0x1.921fb58p0;
    /** Low part of pi/2: pi/2 - PI_H. */
    private static final double PI_L = -0x1.dde973dcb3b3ap-27;
    /**
     * High part of -pi^2/8, rounded to 17 bits (at most 17 significant bits):
     * {@code C2_H * th^2} is exact for {@code th} with 18 significant bits.
     */
    private static final double C2_H = -0x1.3bd4p0;
    /** Low part of -pi^2/8. */
    private static final double C2_L = 0x1.9b20dd10d2da9p-19;
    /**
     * High part of the sin kernel coefficient c3 (as fitted, about -(pi/2)^3/6), rounded to 17 bits
     * (at most 17 significant bits): {@code C3_H * tq^3} is exact for {@code tq} with 12 significant bits.
     */
    private static final double C3_H = -0x1.4abcp-1;
    /** Low part of c3: c3 - C3_H (exact). */
    private static final double C3_L = 0x1.8ced20d68p-20;
    /**
     * High part of the cos kernel coefficient c4 (as fitted, about (pi/2)^4/24), rounded to 17 bits
     * (at most 17 significant bits): {@code C4_H * q^4} is exact for {@code q} with 9 significant bits.
     */
    private static final double C4_H = 0x1.03c2p-2;
    /** Low part of c4: c4 - C4_H (exact). */
    private static final double C4_L = -0x1.efc94a88p-23;
    /** Mask for the high 9 significant bits of a double. */
    private static final long HIGH9 = 0xffff_f000_0000_0000L;
    /** Mask for the high 18 significant bits of a double. */
    private static final long HIGH18 = 0xffff_fff8_0000_0000L;
    /** pi as a double: pi = PI_0 + PI_1 to about 2^-107 relative. */
    private static final double PI_0 = Math.PI;
    /** pi - PI_0. */
    private static final double PI_1 = 1.2246467991473532e-16;

    /** No instances. */
    private TrigPi() {}

    /**
     * Implementation of {@link StandardMath#sinpi(double)}.
     *
     * @param x the argument
     * @return the sine of (pi * x)
     */
    static double sinpi(double x) {
        final long bits = Double.doubleToRawLongBits(x);
        final long abits = bits & Long.MAX_VALUE;
        if (abits >= LARGE) {
            // |x| >= 2^50 (4|x| is an integer), infinite or NaN
            return Double.longBitsToDouble((bits & Long.MIN_VALUE) | MathSupport.ONE) * octantLarge(abits, SIN_OCTANT);
        }
        if (abits + CMP_ONE < CMP_TINY) {
            // 0 < |x| < 2^-100: sin(pi x) = pi x
            return piTiny(x);
        }
        // Exact reduction: x = n/2 + r, |r| <= 1/4, as t = 2r = 2x - n
        final double y = 2 * x;
        final double s = y + TOINT;
        final double n = s - TOINT;
        final double t = y - n;
        final int quadrant = (int) Double.doubleToRawLongBits(s) & 3;
        if (t == 0) {
            // Integer: zero with the sign of x; half-integer: +/-1
            return (quadrant & 1) == 0 ? 0.0 * x : SIN_QUADRANT[quadrant];
        }
        // Quadrants: sin(pi r), cos(pi r), -sin(pi r), -cos(pi r)
        final double v = (quadrant & 1) == 0 ? sinQ(t) : cosQ(t);
        return Double.longBitsToDouble(((long) (quadrant & 2) << 62) | MathSupport.ONE) * v;
    }

    /**
     * Implementation of {@link StandardMath#cospi(double)}.
     *
     * @param x the argument
     * @return the cosine of (pi * x)
     */
    static double cospi(double x) {
        final long abits = Double.doubleToRawLongBits(x) & Long.MAX_VALUE;
        if (abits >= LARGE) {
            // |x| >= 2^50 (4|x| is an integer), infinite or NaN
            return octantLarge(abits, COS_OCTANT);
        }
        if (abits < MathSupport.TINY) {
            // |x| < 2^-100 (including zero): cos(pi x) rounds to 1
            return 1;
        }
        // Exact reduction: x = n/2 + r, |r| <= 1/4, as t = 2r = 2x - n
        final double y = 2 * x;
        final double s = y + TOINT;
        final double n = s - TOINT;
        final double t = y - n;
        final int quadrant = (int) Double.doubleToRawLongBits(s) & 3;
        if (t == 0) {
            // Integer: +/-1; half-integer: +0
            return COS_QUADRANT[quadrant];
        }
        // Quadrants: cos(pi r), -sin(pi r), -cos(pi r), sin(pi r)
        final double v = (quadrant & 1) == 0 ? cosQ(t) : sinQ(t);
        return Double.longBitsToDouble(((long) ((quadrant + 1) & 2) << 62) | MathSupport.ONE) * v;
    }

    /**
     * Implementation of {@link StandardMath#tanpi(double)}.
     *
     * @param x the argument
     * @return the tangent of (pi * x)
     */
    static double tanpi(double x) {
        final long bits = Double.doubleToRawLongBits(x);
        final long abits = bits & Long.MAX_VALUE;
        if (abits >= LARGE) {
            // |x| >= 2^50 (4|x| is an integer), infinite or NaN
            return Double.longBitsToDouble((bits & Long.MIN_VALUE) | MathSupport.ONE) * octantLarge(abits, TAN_OCTANT);
        }
        if (abits + CMP_ONE < CMP_TINY) {
            // 0 < |x| < 2^-100: tan(pi x) = pi x
            return piTiny(x);
        }
        // Exact reduction: x = n/2 + r, |r| <= 1/4, as t = 2r = 2x - n
        final double y = 2 * x;
        final double s = y + TOINT;
        final double n = s - TOINT;
        final double t = y - n;
        final int quadrant = (int) Double.doubleToRawLongBits(s) & 3;
        if (t == 0) {
            // Integer: zero; half-integer: pole
            return zeroOrPole(bits, quadrant, TAN_ZERO_POLE);
        }
        // Quadrants: tan(pi r), -cot(pi r), tan(pi r), -cot(pi r).
        // The kernel is odd: apply the sign of t to the result for |t|.
        final int odd = quadrant & 1;
        final double v = tanKernel(Math.abs(t), odd);
        final long sign = (Double.doubleToRawLongBits(t) & Long.MIN_VALUE) ^ ((long) odd << 63);
        return Double.longBitsToDouble(Double.doubleToRawLongBits(v) ^ sign);
    }

    /**
     * Implementation of {@link StandardMath#cotpi(double)}.
     *
     * @param x the argument
     * @return the cotangent of (pi * x)
     */
    static double cotpi(double x) {
        final long bits = Double.doubleToRawLongBits(x);
        final long abits = bits & Long.MAX_VALUE;
        if (abits >= LARGE) {
            // |x| >= 2^50 (4|x| is an integer), infinite or NaN
            return Double.longBitsToDouble((bits & Long.MIN_VALUE) | MathSupport.ONE) * octantLarge(abits, COT_OCTANT);
        }
        if (abits + CMP_ONE < CMP_TINY) {
            // 0 < |x| < 2^-100: cot(pi x) = 1 / (pi x)
            return cotTiny(x);
        }
        // Exact reduction: x = n/2 + r, |r| <= 1/4, as t = 2r = 2x - n
        final double y = 2 * x;
        final double s = y + TOINT;
        final double n = s - TOINT;
        final double t = y - n;
        final int quadrant = (int) Double.doubleToRawLongBits(s) & 3;
        if (t == 0) {
            // Integer: pole; half-integer: zero
            return zeroOrPole(bits, quadrant, COT_ZERO_POLE);
        }
        // Quadrants: cot(pi r), -tan(pi r), cot(pi r), -tan(pi r).
        // The kernel is odd: apply the sign of t to the result for |t|.
        final int odd = quadrant & 1;
        final double v = tanKernel(Math.abs(t), odd ^ 1);
        final long sign = (Double.doubleToRawLongBits(t) & Long.MIN_VALUE) ^ ((long) odd << 63);
        return Double.longBitsToDouble(Double.doubleToRawLongBits(v) ^ sign);
    }

    /**
     * Computes the zero or pole of tan(pi x) or cot(pi x) for an integer or half-integer {@code x}
     * (reduced argument r = 0). The zeros and poles in even quadrants take the sign of x, flipped
     * for quadrant 2; the values in odd quadrants have a fixed sign.
     *
     * @param bits Bits of x.
     * @param quadrant Quadrant {@code 2x mod 4}.
     * @param table Bits of the result by quadrant (without the sign of even quadrants).
     * @return the result
     */
    private static double zeroOrPole(long bits, int quadrant, long[] table) {
        // Branchless: the sign is (sign(x) ^ (quadrant & 2)) for even quadrants, otherwise 0
        final long sign = (bits ^ ((long) (quadrant & 2) << 62)) & Long.MIN_VALUE & ((quadrant & 1) - 1L);
        return Double.longBitsToDouble(table[quadrant] | sign);
    }

    /**
     * Computes the periodic result of (pi * x) for large {@code |x| >= 2^50}, where
     * {@code 4|x|} is an integer.
     *
     * @param abits Bits of |x|.
     * @param table Result by octant {@code 4|x| mod 8}.
     * @return the result; or NaN for infinite and NaN arguments
     */
    private static double octantLarge(long abits, double[] table) {
        if (abits >= MathSupport.INF) {
            return Double.NaN;
        }
        // |x| = m * 2^(e-52): 4|x| mod 8 is the low 3 bits of m << (e - 50).
        // For e > 52, 4|x| is a multiple of 8.
        final int shift = (int) (abits >>> 52) - (Double.MAX_EXPONENT + 50);
        return table[shift > 2 ? 0 : (int) (abits << shift) & 7];
    }

    /**
     * Computes {@code pi * x} rounded to a double for {@code 0 < |x| < 2^-100}, where sin(pi x) and
     * tan(pi x) equal {@code pi x} far beyond double precision. The result is correctly rounded
     * (as {@code Math.sin(x)} is for tiny {@code x}), including subnormal results.
     *
     * @param x Argument.
     * @return pi * x
     */
    private static double piTiny(double x) {
        final long bits = Double.doubleToRawLongBits(x);
        long b = bits & Long.MAX_VALUE;
        int e = -1023;
        if (b < MathSupport.MIN_NORMAL) {
            // The bits of a subnormal as an integer are x * 2^1074: the conversion is exact and normal
            b = Double.doubleToRawLongBits((double) b);
            e -= 1074;
        }
        e += (int) (b >>> 52);
        // |x| = xs * 2^e with xs in [1, 2): form pi * xs as a double-double
        final double xs = Double.longBitsToDouble((b & MathSupport.MANTISSA) | MathSupport.ONE);
        final double ph = PI_0 * xs;
        final double pl = MathSupport.productLow(PI_0, xs, ph) + PI_1 * xs;
        final double s = ph + pl;
        final double t = (ph - s) + pl;
        return Math.copySign(MathSupport.scaleTiny(s, t, e), x);
    }

    /**
     * Computes {@code 1 / (pi * x)} rounded to a double for {@code 0 < |x| < 2^-100}, where cot(pi x)
     * equals {@code 1 / (pi x)} far beyond double precision. The result overflows to infinity when
     * the rounded result exceeds {@link Double#MAX_VALUE}.
     *
     * @param x Argument.
     * @return 1 / (pi * x)
     */
    private static double cotTiny(double x) {
        final long bits = Double.doubleToRawLongBits(x);
        long b = bits & Long.MAX_VALUE;
        int e = -1023;
        if (b < MathSupport.MIN_NORMAL) {
            // The bits of a subnormal as an integer are x * 2^1074: the conversion is exact and normal
            b = Double.doubleToRawLongBits((double) b);
            e -= 1074;
        }
        e += (int) (b >>> 52);
        // |x| = xs * 2^e with xs in [1, 2): form pi * xs as a double-double
        final double xs = Double.longBitsToDouble((b & MathSupport.MANTISSA) | MathSupport.ONE);
        final double ph = PI_0 * xs;
        final double pl = MathSupport.productLow(PI_0, xs, ph) + PI_1 * xs;
        final double s = ph + pl;
        final double t = (ph - s) + pl;
        // Reciprocal with one correction step
        final double q0 = 1 / s;
        final double p = q0 * s;
        final double r = (1 - p) - MathSupport.productLow(q0, s, p);
        final long q = Double.doubleToRawLongBits(q0 + (r - q0 * t) / s);
        // Scale by 2^-e: exact unless the result overflows (there is no underflow as e < 0).
        // Test the exponent first as the scaled bits can overflow to the sign bit.
        final long y = (int) (q >>> 52) - e > 2 * Double.MAX_EXPONENT ? MathSupport.INF : q - ((long) e << 52);
        return Double.longBitsToDouble((bits & Long.MIN_VALUE) | y);
    }

    /**
     * Compute sin(pi*t/2).
     *
     * <p>sin(pi t/2) = (pi/2) t + c3 t^3 + t^5 P(t^2). The two leading terms are exact
     * products: {@code PI_H * th} with {@code th} the high 26 bits of {@code t}, and
     * {@code C3_H * tq^3} with {@code tq} the high 12 bits of {@code t}; they are summed with
     * Fast2Sum. The remaining terms are added in double precision: the remainders
     * {@code PI_H * tl + PI_L * t} and {@code C3_H (t^3 - tq^3) + C3_L t^3}, and the polynomial.
     * The fit is adjusted so that sin(pi/4) is the correctly rounded sqrt(1/2).
     *
     * @param t Argument in [-0.5, 0.5]
     * @return sin(pi*t/2)
     */
    private static double sinQ(double t) {
        final double th = Double.longBitsToDouble(Double.doubleToRawLongBits(t) & MathSupport.HIGH26);
        final double tl = t - th;
        final double u = t * t;
        final double u2 = u * u;
        final double u4 = u2 * u2;
        // a + k = (pi/2) th + C3_H tq^3, both exact; Fast2Sum (|k| < |a|)
        final double tq = Double.longBitsToDouble(Double.doubleToRawLongBits(t) & MathSupport.HIGH12);
        final double a = PI_H * th;
        final double k = C3_H * (tq * tq * tq);
        final double s = a + k;
        final double e = (a - s) + k;
        // t^3 - tq^3 = (t - tq)(t^2 + t tq + tq^2)
        final double d3 = (t - tq) * (u + tq * (t + tq));
        return s + (e + ((PI_H * tl + PI_L * t) + (C3_H * d3 + C3_L * (t * u)) + t * u2 * sinPoly(u, u2, u4)));
    }

    /**
     * Compute cos(pi*t/2).
     *
     * <p>cos(pi t/2) = 1 + c2 t^2 + c4 t^4 + t^6 Q(t^2) with c2 = -pi^2/8. The leading terms
     * {@code 1 + C2_H * th^2} ({@code th} the high 18 bits of {@code t}) and {@code C4_H * q^4}
     * ({@code q} the high 9 bits of {@code t}) are exact products summed with Fast2Sum. The
     * remaining terms are added in double precision: the remainders
     * {@code C2_H (t^2 - th^2) + C2_L t^2} and {@code C4_H (t^4 - q^4) + C4_L t^4}, and the polynomial.
     *
     * @param t Argument in [-0.5, 0.5]
     * @return cos(pi*t/2)
     */
    private static double cosQ(double t) {
        final double th = Double.longBitsToDouble(Double.doubleToRawLongBits(t) & HIGH18);
        final double tl = t - th;
        final double u = t * t;
        final double k = C2_H * (th * th);
        final double s = 1 + k;
        final double e = (1 - s) + k;
        // s2 + e2 = s + C4_H q^4, both exact; Fast2Sum (|C4_H q^4| < |s|)
        final double q = Double.longBitsToDouble(Double.doubleToRawLongBits(t) & HIGH9);
        final double q2 = q * q;
        final double k4 = C4_H * (q2 * q2);
        final double s2 = s + k4;
        final double e2 = (s - s2) + k4;
        final double u2 = u * u;
        final double u4 = u2 * u2;
        // t^4 - q^4 = (t - q)(t + q)(t^2 + q^2)
        final double d4 = ((t - q) * (t + q)) * (u + q2);
        return s2 + ((e + e2) + ((C2_H * (tl * (t + th)) + C2_L * u) + (C4_H * d4 + C4_L * u2) +
            u2 * u * cosPoly(u, u2, u4)));
    }

    /**
     * Compute tan(pi*a/2) or cot(pi*a/2) for {@code a} in (0, 0.5].
     *
     * <p>The argument is reduced with a table: {@code a = j/32 + r} with {@code |r| <= 1/64}
     * (exact). With {@code tau = tan(pi r/2)} and the table value {@code B} at {@code j/32}:
     * <pre>
     * tan(pi a/2) = T + (1 + T^2) tau / (1 - T tau),   T = tan(pi j/64)
     * cot(pi a/2) = C - (1 + C^2) tau / (1 + C tau),   C = cot(pi j/64)
     * </pre>
     * <p>Both are {@code B + S tau + S V tau^2 / (1 - V tau)} with the table values {@code S} and
     * {@code V}. The leading product {@code G_hh r_h} of {@code S tau} ({@code G = S pi/2}) is exact
     * using 26-bit parts and is added to {@code B} with Fast2Sum; the remaining terms are small
     * and use double precision, including one divide. This avoids a double-double divide.
     *
     * <p>The cot for {@code j < COT_MIN} is not dominated by the table value: it uses
     * {@link #cotNearPole(double)}.
     *
     * @param a Argument in (0, 0.5]
     * @param cot 1 to compute the cotangent; otherwise 0
     * @return tan(pi*a/2), or cot(pi*a/2)
     */
    private static double tanKernel(double a, int cot) {
        final double s = a + TAN_SHIFT;
        final int j = (int) Double.doubleToRawLongBits(s) & 31;
        if (cot != 0 && j < COT_MIN) {
            return cotNearPole(a);
        }
        final int k = ((j << 1) + cot) << 3;
        final double r = a - (s - TAN_SHIFT);
        final double rh = Double.longBitsToDouble(Double.doubleToRawLongBits(r) & MathSupport.HIGH26);
        final double u = r * r;
        // tau = pi/2 r + r^3 P(r^2)
        final double ru3p = r * u * tanPoly(u);
        final double tau = PI_2 * r + ru3p;
        final double w = TAN_TABLE[k + 5] * tau;
        final double low = (TAN_TABLE[k + 2] * (r - rh) + TAN_TABLE[k + 3] * r) +
            TAN_TABLE[k + 4] * (ru3p + tau * w / (1 - w));
        // Fast2Sum (|B_h| > |l| or B_h = 0)
        final double bh = TAN_TABLE[k];
        final double l = TAN_TABLE[k + 2] * rh;
        final double h = bh + l;
        return h + (((bh - h) + l) + (TAN_TABLE[k + 1] + low));
    }

    /**
     * Compute cot(pi*a/2) for {@code a} in (0, (COT_MIN - 0.5) / 32) as the quotient
     * {@code (1 - T tau) / (T + tau)} with {@code a = j/32 + r}, {@code T = tan(pi j/64)}
     * and {@code tau = tan(pi r/2)}.
     *
     * <p>The numerator and divisor are double-double values: {@code tau = ka + kb} with
     * {@code ka = PI_H r_h} exact; {@code T tau = G_hh r_h} (exact) {@code + G_hh r_l + G_x r +
     * T_h r^3 P(r^2)} with {@code G = T pi/2}.
     *
     * @param a Argument
     * @return cot(pi*a/2)
     */
    private static double cotNearPole(double a) {
        final double s = a + TAN_SHIFT;
        final int k = (int) Double.doubleToRawLongBits(s) << 2;
        final double r = a - (s - TAN_SHIFT);
        final double rh = Double.longBitsToDouble(Double.doubleToRawLongBits(r) & MathSupport.HIGH26);
        final double rl = r - rh;
        final double u = r * r;
        final double ru3p = r * u * tanPoly(u);
        final double ka = PI_H * rh;
        final double kb = (PI_H * rl + PI_L * r) + ru3p;
        final double bh = COT_POLE_TABLE[k];
        final double ghh = COT_POLE_TABLE[k + 2];
        // tau = th + tl (normalised: kb holds the r^3 term, about 2^-12 of ka)
        final double th = ka + kb;
        final double tl = (ka - th) + kb;
        // T + tau (|T_h| > |th| or T_h = 0)
        final double nh = bh + th;
        final double nl = ((bh - nh) + th) + (COT_POLE_TABLE[k + 1] + tl);
        // 1 - T tau
        final double p = ghh * rh;
        final double d0 = 1 - p;
        final double d1 = ((1 - d0) - p) - ((ghh * rl + COT_POLE_TABLE[k + 3] * r) + bh * ru3p);
        // Normalise: d1 holds T r^3 P (about 2^-23 of d0)
        final double dh = d0 + d1;
        final double dl = (d0 - dh) + d1;
        return divide(dh, dl, nh, nl);
    }

    /**
     * Compute {@code (nh + nl) / (dh + dl)} using one reciprocal and one correction step of the
     * quotient. The product of the quotient and the divisor uses 26-bit parts: the low-low
     * product of the 27-bit remainders is not exact but is about 2^-106 of the product.
     *
     * @param nh High part of the numerator.
     * @param nl Low part of the numerator.
     * @param dh High part of the divisor.
     * @param dl Low part of the divisor ({@code |dl| <= ulp(dh)}).
     * @return the quotient
     */
    private static double divide(double nh, double nl, double dh, double dl) {
        final double ic = 1 / dh;
        final double q0 = nh * ic;
        final double p = q0 * dh;
        final double qh = Double.longBitsToDouble(Double.doubleToRawLongBits(q0) & MathSupport.HIGH26);
        final double ql = q0 - qh;
        final double dhh = Double.longBitsToDouble(Double.doubleToRawLongBits(dh) & MathSupport.HIGH26);
        final double dhl = dh - dhh;
        final double e = ((qh * dhh - p) + qh * dhl + ql * dhh) + ql * dhl;
        return q0 + (((nh - p) - e) + (nl - q0 * dl)) * ic;
    }

    /**
     * Compute the polynomial of the tan(pi*r/2) kernel: {@code c3 + c5 u + c7 u^2 + c9 u^3}.
     *
     * @param u r^2
     * @return the polynomial
     */
    private static double tanPoly(double u) {
        // Minimax polynomial fitted with Sollya 8.0 fpminimax.
        // tan(pi r/2) = (pi/2) r + r^3 P(r^2), degree 9:
        // relative error of the fit < 2^-68.5 on r in [2^-40, 1/64].
        return 0x1.4abbce625be51p0 + u * (0x1.466bc6776a269p0 + u * (0x1.45fff6efd2c03p0 + u * 0x1.46275b87a7e7dp0));
    }

    /**
     * Compute the polynomial of the sin(pi*t/2) kernel: {@code c5 + c7 u + ... + c15 u^5}.
     *
     * @param u t^2
     * @param u2 u^2
     * @param u4 u^4
     * @return the polynomial
     */
    private static double sinPoly(double u, double u2, double u4) {
        // Minimax polynomial fitted with Sollya 8.0 fpminimax.
        // Leading terms are prescribed as split constants and evaluated exactly.
        // sin(pi r) = (pi_h + pi_l) r + r^3 P(r^2), degree 15:
        // relative error of the fit < 7.6e-20 (2^-63.5) on r in [2^-40, 1/4].
        // The coefficients c_k of r^k are scaled by 2^-k for t = 2r (exact).
        // c3 = -0x1.4abbce625be53p-1 is evaluated exactly in the kernel as C3_H + C3_L.
        // Evaluated using an Estrin split polynomial (terms 5-15)
        return (0x1.466bc6775ab7cp-4 + u * -0x1.32d2cce63afbep-8) +
            u2 * (0x1.5078349dab66ep-13 + u * -0x1.e3076ee9eb50fp-19) +
            u4 * (0x1.e908f9dcbd5afp-25 + u * -0x1.73e1c1608308cp-31);
    }

    /**
     * Compute the polynomial of the cos(pi*t/2) kernel: {@code c6 + c8 u + ... + c14 u^4}.
     *
     * @param u t^2
     * @param u2 u^2
     * @param u4 u^4
     * @return the polynomial
     */
    private static double cosPoly(double u, double u2, double u4) {
        // Minimax polynomial fitted with Sollya 8.0 fpminimax.
        // Leading terms are prescribed as split constants and evaluated exactly.
        // cos(pi r) = 1 + (c2_h + c2_l) r^2 + r^4 Q(r^2), degree 14:
        // relative error of the fit < 5.8e-20 (2^-63.9) on r in [2^-40, 1/4].
        // The coefficients c_k of r^k are scaled by 2^-k for t = 2r (exact).
        // c4 = 0x1.03c1f081b5abcp-2 is evaluated exactly in the kernel as C4_H + C4_L.
        // Evaluated using an Estrin split polynomial (terms 6-14)
        return (-0x1.55d3c7e3ca60ep-6 + u * 0x1.e1f506850b5fep-11) +
            u2 * (-0x1.a6d1eda133b5ep-16 + u * 0x1.f9cd0a8fece7ep-22) +
            u4 * -0x1.b29b21139a0bdp-28;
    }
}
