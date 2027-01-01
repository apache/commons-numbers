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
 * The class {@code StandardMath} contains methods for performing standard numeric operations
 * such as those specified by ISO C23 (7.12) and the IEEE 754-2019
 * recommended operations, including those that {@link java.lang.Math java.lang.Math} does not
 * provide.
 *
 * <p>Methods implementing a known standard use the standard names; and conform to the special
 * cases defined in the standard.
 *
 * <p>The quality of implementation specifications use the definitions of
 * {@link java.lang.Math java.lang.Math}. Accuracy is measured in terms of <i>ulps</i>,
 * units in the last place. A {@linkplain java.lang.Math#ulp(double) ulp} of a
 * specific real number value is the positive distance between the two floating-point values
 * bracketing that numerical value. Monotonicity of the method is specified when this can
 * be provided by the implementation.
 *
 * <p>An accuracy of 1 ulp is a design goal supported by testing; it is not a proven bound.
 * The result of each method is the same on all platforms.
 *
 * <p>Methods are provided that have a benefit over an implementation of the same operation
 * using standard arithmetic and the methods of {@link java.lang.Math java.lang.Math}.
 * The benefits include, but are not limited to:
 *
 * <ul>
 * <li>Increased accuracy
 * <li>Support for edge case results
 * <li>Provision of the correct result for specific primitive argument types
 * </ul>
 *
 * @see java.lang.Math
 * @see <a href="https://en.wikipedia.org/wiki/ISO/IEC_9899:2023">ISO C23 (7.12)</a>
 * @see <a href="https://ieeexplore.ieee.org/document/9140030">IEEE 754-2019</a>
 * @since 1.4
 */
public final class StandardMath {
    // Comments in the public methods cite the function and special case (Annex F) sections of
    // the C23 working draft N3220.

    /** Value returned by {@link #ilogb(double) ilogb} when the argument is zero.
     * The value is -(2<sup>31</sup>-1). */
    public static final int ILOGB0 = -Integer.MAX_VALUE;
    /** Value returned by {@link #ilogb(double) ilogb} when the argument is NaN.
     * The value is -2<sup>31</sup>. */
    public static final int ILOGBNAN = Integer.MIN_VALUE;

    /** Private constructor. */
    private StandardMath() {
        // Prevent instantiation
    }

    /**
     * Computes the sine of (pi * x).
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns ± 0.</li>
     * <li>If {@code x} is ± n, returns ± 0, for positive integers n.</li>
     * <li>If {@code x} is ± ∞, returns NaN.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The results are <strong>not</strong> the same as {@code Math.sin(Math.PI * x)}. The exact
     * value of (pi * x) is not representable as a {@code double} for any non-zero {@code x}.
     *
     * <table border="1">
     * <caption><strong>Example differences between sinpi and Math</strong></caption>
     * <tr><th>x</th><th>sinpi(x)</th><th>Math.sin(Math.PI * x)</th></tr>
     * <tr><td>1</td><td>+ 0</td><td>1.22E-16</td></tr>
     * <tr><td>2<sup>53</sup></td><td>+ 0</td><td>-0.893</td></tr>
     * <tr><td>{@link Double#MAX_VALUE}</td><td>+ 0</td><td>NaN</td></tr>
     * </table>
     *
     * <p>The computed result is within 1 ulp of the exact result. The argument reduction is exact,
     * so {@code sinpi(0.25) == cospi(0.25) == Math.sqrt(0.5)}.
     *
     * @param x the argument
     * @return the sine of (pi * x)
     */
    public static double sinpi(double x) {
        // C23 7.12.4.13, F.10.1.13
        return TrigPi.sinpi(x);
    }

    /**
     * Computes the cosine of (pi * x).
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns 1.</li>
     * <li>If {@code x} is n + 0.5, returns + 0, for integers n.</li>
     * <li>If {@code x} is ± ∞, returns NaN.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The results are <strong>not</strong> the same as {@code Math.cos(Math.PI * x)}. The exact
     * value of (pi * x) is not representable as a {@code double} for any non-zero {@code x}.
     *
     * <table border="1">
     * <caption><strong>Example differences between cospi and Math</strong></caption>
     * <tr><th>x</th><th>cospi(x)</th><th>Math.cos(Math.PI * x)</th></tr>
     * <tr><td>0.5</td><td>+ 0</td><td>6.12E-17</td></tr>
     * <tr><td>2<sup>53</sup></td><td>1</td><td>0.451</td></tr>
     * <tr><td>{@link Double#MAX_VALUE}</td><td>1</td><td>NaN</td></tr>
     * </table>
     *
     * <p>The computed result is within 1 ulp of the exact result. The argument reduction is exact,
     * so {@code cospi(0.25) == sinpi(0.25) == Math.sqrt(0.5)}.
     *
     * @param x the argument
     * @return the cosine of (pi * x)
     */
    public static double cospi(double x) {
        // C23 7.12.4.12, F.10.1.12
        return TrigPi.cospi(x);
    }

    /**
     * Computes the tangent of (pi * x).
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns ± 0.</li>
     * <li>If {@code x} is n, returns + 0, for positive even and negative odd integers n.</li>
     * <li>If {@code x} is n, returns - 0, for positive odd and negative even integers n.</li>
     * <li>If {@code x} is n + 0.5, returns + ∞, for even integers n.</li>
     * <li>If {@code x} is n + 0.5, returns - ∞, for odd integers n.</li>
     * <li>If {@code x} is ± ∞, returns NaN.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The results are <strong>not</strong> the same as {@code Math.tan(Math.PI * x)}. The exact
     * value of (pi * x) is not representable as a {@code double} for any non-zero {@code x}.
     *
     * <table border="1">
     * <caption><strong>Example differences between tanpi and Math</strong></caption>
     * <tr><th>x</th><th>tanpi(x)</th><th>Math.tan(Math.PI * x)</th></tr>
     * <tr><td>1</td><td>- 0</td><td>-1.22E-16</td></tr>
     * <tr><td>0.5</td><td>+ ∞</td><td>1.63E16</td></tr>
     * <tr><td>1.5</td><td>- ∞</td><td>5.44E15</td></tr>
     * <tr><td>2<sup>53</sup></td><td>+ 0</td><td>-1.98</td></tr>
     * <tr><td>{@link Double#MAX_VALUE}</td><td>+ 0</td><td>NaN</td></tr>
     * </table>
     *
     * <p>The computed result is within 1 ulp of the exact result. The argument reduction is exact,
     * so {@code tanpi(0.25) == 1}.
     *
     * @param x the argument
     * @return the tangent of (pi * x)
     */
    public static double tanpi(double x) {
        // C23 7.12.4.14, F.10.1.14
        return TrigPi.tanpi(x);
    }

    /**
     * Computes the cotangent of (pi * x).
     *
     * <p>This method is an extension. It is not specified by C23. The special cases
     * follow from {@code cospi(x) / sinpi(x)} and are the reciprocal of the
     * {@link #tanpi(double) tanpi} special cases.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns ± ∞.</li>
     * <li>If {@code x} is n, returns + ∞, for positive even and negative odd integers n.</li>
     * <li>If {@code x} is n, returns - ∞, for positive odd and negative even integers n.</li>
     * <li>If {@code x} is n + 0.5, returns + 0, for even integers n.</li>
     * <li>If {@code x} is n + 0.5, returns - 0, for odd integers n.</li>
     * <li>If {@code x} is ± ∞, returns NaN.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>In contrast to {@code 1 / tanpi(x)}, this avoids the rounding of the reciprocal.
     * In contrast to {@code tanpi(0.5 - x)}, this avoids the rounding of the argument
     * {@code 0.5 - x}, which loses the significant digits of a small {@code x}.
     *
     * <p>The results are <strong>not</strong> the same as {@code 1 / Math.tan(Math.PI * x)}. The
     * exact value of (pi * x) is not representable as a {@code double} for any non-zero {@code x}.
     *
     * <table border="1">
     * <caption><strong>Example differences between cotpi and Math</strong></caption>
     * <tr><th>x</th><th>cotpi(x)</th><th>1 / Math.tan(Math.PI * x)</th></tr>
     * <tr><td>0.5</td><td>+ 0</td><td>6.12E-17</td></tr>
     * <tr><td>1.5</td><td>- 0</td><td>1.84E-16</td></tr>
     * <tr><td>1</td><td>- ∞</td><td>-8.17E15</td></tr>
     * <tr><td>2<sup>53</sup></td><td>+ ∞</td><td>-0.505</td></tr>
     * <tr><td>{@link Double#MAX_VALUE}</td><td>+ ∞</td><td>NaN</td></tr>
     * </table>
     *
     * <p>The computed result is within 1 ulp of the exact result. The argument reduction is exact,
     * so {@code cotpi(0.25) == 1}. The result is infinite for {@code |x| <= 1.770657516629887E-309}.
     *
     * <p>The inverse function is not provided as a method. Use {@code atan2pi(1, x)} to compute the
     * arc cotangent of x divided by pi; the returned value is in {@code [0, 1]}. This is more
     * accurate than {@code atanpi(1 / x)}, where the argument is rounded, and is continuous at
     * zero. For negative x the results differ by 1: {@code atan2pi(1, x)} is in the range
     * {@code [0.5, 1]} and {@code atanpi(1 / x)} is in the range {@code [-0.5, 0]}.
     *
     * @param x the argument
     * @return the cotangent of (pi * x)
     * @see #atan2pi(double, double)
     */
    public static double cotpi(double x) {
        return TrigPi.cotpi(x);
    }

    /**
     * Computes the arc sine of x divided by pi: {@code asin(x) / pi}; the returned value is in
     * {@code [-0.5, 0.5]}.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns ± 0.</li>
     * <li>If {@code |x| >} 1, returns NaN.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The computed result is within 1 ulp of the exact result.
     *
     * @param x the argument
     * @return the arc sine of x, divided by pi
     */
    public static double asinpi(double x) {
        // C23 7.12.4.9, F.10.1.9
        return ArcTrigPi.asinpi(x);
    }

    /**
     * Computes the arc cosine of x divided by pi: {@code acos(x) / pi}; the returned value is in
     * {@code [0, 1]}.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is + 1, returns + 0.</li>
     * <li>If {@code |x| >} 1, returns NaN.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The computed result is within 1 ulp of the exact result.
     *
     * @param x the argument
     * @return the arc cosine of x, divided by pi
     */
    public static double acospi(double x) {
        // C23 7.12.4.8, F.10.1.8
        return ArcTrigPi.acospi(x);
    }

    /**
     * Computes the arc tangent of x divided by pi: {@code atan(x) / pi}; the returned value is in
     * {@code [-0.5, 0.5]}.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns ± 0.</li>
     * <li>If {@code x} is ± ∞, returns ± 0.5.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The computed result is within 1 ulp of the exact result.
     *
     * @param x the argument
     * @return the arc tangent of x, divided by pi
     */
    public static double atanpi(double x) {
        // C23 7.12.4.10, F.10.1.10
        return ArcTrigPi.atanpi(x);
    }

    /**
     * Returns the angle theta, divided by pi, from the conversion of rectangular coordinates (x, y)
     * to polar coordinates (r, theta). This method computes the phase theta by computing an
     * arc tangent of y/x; the returned value is in {@code [-1, 1]}.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code y} is ± 0, and {@code x} is - 0, returns ± 1.</li>
     * <li>If {@code y} is ± 0, and {@code x} is + 0, returns ± 0.</li>
     * <li>If {@code y} is ± 0, and {@code x < 0}, returns ± 1.</li>
     * <li>If {@code y} is ± 0, and {@code x > 0}, returns ± 0.</li>
     * <li>If {@code y < 0}, and {@code x} is ± 0, returns - 0.5.</li>
     * <li>If {@code y > 0}, and {@code x} is ± 0, returns + 0.5.</li>
     * <li>If {@code y} is finite and non-zero, and {@code x} is - ∞, returns ± 1.</li>
     * <li>If {@code y} is finite and non-zero, and {@code x} is + ∞, returns ± 0.</li>
     * <li>If {@code y} is ± ∞, and {@code x} is finite, returns ± 0.5.</li>
     * <li>If {@code y} is ± ∞, and {@code x} is - ∞, returns ± 0.75.</li>
     * <li>If {@code y} is ± ∞, and {@code x} is + ∞, returns ± 0.25.</li>
     * <li>If {@code y} is NaN, or {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The computed result is within 1 ulp of the exact result. The ratio {@code y/x} is not
     * rounded, so the result can be more accurate than {@code atanpi(y / x)}.
     *
     * @param y the ordinate coordinate
     * @param x the abscissa coordinate
     * @return the theta component, divided by pi, of the point (r, theta) in polar coordinates that
     * corresponds to the point (x, y) in Cartesian coordinates.
     */
    public static double atan2pi(double y, double x) {
        // C23 7.12.4.11, F.10.1.11
        return ArcTrigPi.atan2pi(y, x);
    }

    /**
     * Computes the arc hyperbolic sine of x.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns ± 0.</li>
     * <li>If {@code x} is ± ∞, returns ± ∞.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The results are <strong>not</strong> the same as
     * {@code Math.log(x + Math.sqrt(x * x + 1))}, which loses digits as {@code x} approaches zero,
     * until the result is 0; and is infinite for large {@code |x|}.
     *
     * <p>The computed result is within 1 ulp of the exact result.
     *
     * <p>This method does not call the {@code java.lang.Math} method available since JDK 27.
     * The result is the same on all platforms.
     *
     * @param x the argument
     * @return the arc hyperbolic sine of x
     */
    public static double asinh(double x) {
        // C23 7.12.5.2, F.10.2.2
        return LogExp.asinh(x);
    }

    /**
     * Computes the arc hyperbolic cosine of x; the returned value is non-negative.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is 1, returns + 0.</li>
     * <li>If {@code x} is + ∞, returns + ∞.</li>
     * <li>If {@code x < 1}, returns NaN.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The results are <strong>not</strong> the same as
     * {@code Math.log(x + Math.sqrt(x * x - 1))}, which loses digits as {@code x} approaches 1, and
     * is infinite for large {@code x}.
     *
     * <p>The computed result is within 1 ulp of the exact result.
     *
     * <p>This method does not call the {@code java.lang.Math} method available since JDK 27.
     * The result is the same on all platforms.
     *
     * @param x the argument
     * @return the arc hyperbolic cosine of x
     */
    public static double acosh(double x) {
        // C23 7.12.5.1, F.10.2.1
        return LogExp.acosh(x);
    }

    /**
     * Computes the arc hyperbolic tangent of x.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns ± 0.</li>
     * <li>If {@code x} is ± 1, returns ± ∞.</li>
     * <li>If {@code |x| >} 1, returns NaN.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The results are <strong>not</strong> the same as
     * {@code 0.5 * Math.log((1 + x) / (1 - x))}, which loses digits as {@code x} approaches zero,
     * until the result is 0.
     *
     * <p>The computed result is within 1 ulp of the exact result.
     *
     * <p>This method does not call the {@code java.lang.Math} method available since JDK 27.
     * The result is the same on all platforms.
     *
     * @param x the argument
     * @return the arc hyperbolic tangent of x
     */
    public static double atanh(double x) {
        // C23 7.12.5.3, F.10.2.3
        return LogExp.atanh(x);
    }

    /**
     * Computes the base-e exponential {@code e}<sup>{@code x}</sup>.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns 1.</li>
     * <li>If {@code x} is - ∞, returns + 0.</li>
     * <li>If {@code x} is + ∞, returns + ∞.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The computed result is within 1 ulp of the exact result.
     *
     * <p>This method does not call {@link Math#exp(double)}. The result is the same on all
     * platforms.
     *
     * @param x the exponent
     * @return {@code e}<sup>{@code x}</sup>
     * @see Math#exp(double)
     */
    public static double exp(double x) {
        // C23 7.12.6.1, F.10.3.1
        return LogExp.exp(x);
    }

    /**
     * Computes the base-2 exponential {@code 2}<sup>{@code x}</sup>.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns 1.</li>
     * <li>If {@code x} is - ∞, returns + 0.</li>
     * <li>If {@code x} is + ∞, returns + ∞.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The computed result is within 1 ulp of the exact result. If the mathematical result
     * {@code 2}<sup>{@code x}</sup> is exactly representable as a {@code double} then that value is
     * returned.
     *
     * @param x the exponent
     * @return {@code 2}<sup>{@code x}</sup>
     */
    public static double exp2(double x) {
        // C23 7.12.6.4, F.10.3.4
        return LogExp.exp2(x);
    }

    /**
     * Computes the base-10 exponential {@code 10}<sup>{@code x}</sup>.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns 1.</li>
     * <li>If {@code x} is - ∞, returns + 0.</li>
     * <li>If {@code x} is + ∞, returns + ∞.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The computed result is within 1 ulp of the exact result. If the mathematical result
     * {@code 10}<sup>{@code x}</sup> is exactly representable as a {@code double} then that value
     * is returned.
     *
     * @param x the exponent
     * @return {@code 10}<sup>{@code x}</sup>
     */
    public static double exp10(double x) {
        // C23 7.12.6.2, F.10.3.2
        return LogExp.exp10(x);
    }

    /**
     * Computes the base-e exponential minus one: {@code e}<sup>{@code x}</sup> {@code - 1}.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns ± 0.</li>
     * <li>If {@code x} is - ∞, returns -1.</li>
     * <li>If {@code x} is + ∞, returns + ∞.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The result is <strong>not</strong> the same as {@code Math.exp(x) - 1}. The exponential is
     * rounded before the subtraction, and the difference is 0 for small {@code x}.
     *
     * <p>The computed result is within 1 ulp of the exact result.
     *
     * <p>This method does not call {@link Math#expm1(double)}. The result is the same on all
     * platforms.
     *
     * @param x the exponent
     * @return {@code e}<sup>{@code x}</sup> {@code - 1}
     * @see Math#expm1(double)
     */
    public static double expm1(double x) {
        // C23 7.12.6.6, F.10.3.6
        return LogExp.expm1(x);
    }

    /**
     * Computes the base-2 exponential minus one: {@code 2}<sup>{@code x}</sup> {@code - 1}.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns ± 0.</li>
     * <li>If {@code x} is - ∞, returns -1.</li>
     * <li>If {@code x} is + ∞, returns + ∞.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The results are <strong>not</strong> the same as expressions using {@link Math}. The
     * result of {@link Math#pow(double, double)} is rounded before the subtraction, and the
     * difference is 0 for small {@code x}. The product {@code x * Math.log(2)} may be rounded;
     * {@link Math#expm1(double)} magnifies this error for large {@code x}, and the result is not
     * always exact when {@code x} is an integer.
     *
     * <table border="1">
     * <caption><strong>Example differences between exp2m1 and Math</strong></caption>
     * <tr><th>x</th><th>exp2m1(x)</th><th>Math.pow(2, x) - 1</th><th>Math.expm1(x * Math.log(2))</th></tr>
     * <tr><td>1E-20</td><td>6.93E-21</td><td>0</td><td>6.93E-21</td></tr>
     * <tr><td>3</td><td>7</td><td>7</td><td>6.999999999999998</td></tr>
     * </table>
     *
     * <p>The computed result is within 1 ulp of the exact result. If the mathematical result is
     * exactly representable as a {@code double} then that value is returned.
     *
     * @param x the exponent
     * @return {@code 2}<sup>{@code x}</sup> {@code - 1}
     */
    public static double exp2m1(double x) {
        // C23 7.12.6.5, F.10.3.5
        return LogExp.exp2m1(x);
    }

    /**
     * Computes the base-10 exponential minus one: {@code 10}<sup>{@code x}</sup> {@code - 1}.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns ± 0.</li>
     * <li>If {@code x} is - ∞, returns -1.</li>
     * <li>If {@code x} is + ∞, returns + ∞.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The results are <strong>not</strong> the same as expressions using {@link Math}. The
     * result of {@link Math#pow(double, double)} is rounded before the subtraction, and the
     * difference is 0 for small {@code x}. The product {@code x * Math.log(10)} may be rounded;
     * {@link Math#expm1(double)} magnifies this error for large {@code x}, and the result is not
     * always exact when {@code x} is an integer.
     *
     * <table border="1">
     * <caption><strong>Example differences between exp10m1 and Math</strong></caption>
     * <tr><th>x</th><th>exp10m1(x)</th><th>Math.pow(10, x) - 1</th><th>Math.expm1(x * Math.log(10))</th></tr>
     * <tr><td>1E-20</td><td>2.30E-20</td><td>0</td><td>2.30E-20</td></tr>
     * <tr><td>3</td><td>999</td><td>999</td><td>999.0000000000007</td></tr>
     * </table>
     *
     * <p>The computed result is within 1 ulp of the exact result. If the mathematical result is
     * exactly representable as a {@code double} then that value is returned.
     *
     * @param x the exponent
     * @return {@code 10}<sup>{@code x}</sup> {@code - 1}
     */
    public static double exp10m1(double x) {
        // C23 7.12.6.3, F.10.3.3
        return LogExp.exp10m1(x);
    }

    /**
     * Computes the base-e (natural) logarithm of {@code x}.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns - ∞.</li>
     * <li>If {@code x} is 1, returns + 0.</li>
     * <li>If {@code x < 0}, returns NaN.</li>
     * <li>If {@code x} is + ∞, returns + ∞.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The computed result is within 1 ulp of the exact result.
     *
     * <p>This method does not call {@link Math#log(double)}. The result is the same on all
     * platforms.
     *
     * @param x the argument
     * @return the logarithm of x
     * @see Math#log(double)
     */
    public static double log(double x) {
        // C23 7.12.6.11, F.10.3.11
        return LogExp.log(x);
    }

    /**
     * Computes the base-2 logarithm of {@code x}.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns - ∞.</li>
     * <li>If {@code x} is 1, returns + 0.</li>
     * <li>If {@code x < 0}, returns NaN.</li>
     * <li>If {@code x} is + ∞, returns + ∞.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The results are <strong>not</strong> the same as {@code Math.log(x) / Math.log(2)}, which
     * is not always exact when {@code x} is a power of 2.
     *
     * <table border="1">
     * <caption><strong>Example differences between log2 and Math</strong></caption>
     * <tr><th>x</th><th>log2(x)</th><th>Math.log(x) / Math.log(2)</th></tr>
     * <tr><td>2<sup>29</sup></td><td>29</td><td>29.000000000000004</td></tr>
     * <tr><td>2<sup>-29</sup></td><td>-29</td><td>-29.000000000000004</td></tr>
     * </table>
     *
     * <p>The computed result is within 1 ulp of the exact result. If {@code x} is
     * 2<sup>{@code n}</sup> for integer {@code n} then {@code n} is returned.
     *
     * <p>Note: An integer conversion of the result may not give the exponent of {@code x}. The
     * logarithm of a value just below a power of 2 may be rounded up to an integer; and negative
     * arguments are not supported. The exponent is provided by {@link #ilogb(double)}.
     *
     * @param x the argument
     * @return the base-2 logarithm of x
     * @see #ilogb(double)
     */
    public static double log2(double x) {
        // C23 7.12.6.15, F.10.3.15
        return LogExp.log2(x);
    }

    /**
     * Computes the base-10 logarithm of {@code x}.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns - ∞.</li>
     * <li>If {@code x} is 1, returns + 0.</li>
     * <li>If {@code x < 0}, returns NaN.</li>
     * <li>If {@code x} is + ∞, returns + ∞.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The computed result is within 1 ulp of the exact result. If {@code x} is
     * 10<sup>{@code n}</sup> for integer {@code n} then {@code n} is returned.
     *
     * <p>This method does not call {@link Math#log10(double)}. The result is the same on all
     * platforms.
     *
     * @param x the argument
     * @return the base-10 logarithm of x
     * @see Math#log10(double)
     */
    public static double log10(double x) {
        // C23 7.12.6.12, F.10.3.12
        return LogExp.log10(x);
    }

    /**
     * Computes the base-e (natural) logarithm of {@code 1 + x}.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns ± 0.</li>
     * <li>If {@code x} is -1, returns - ∞.</li>
     * <li>If {@code x < -1}, returns NaN.</li>
     * <li>If {@code x} is + ∞, returns + ∞.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The computed result is within 1 ulp of the exact result.
     *
     * <p>This method does not call {@link Math#log1p(double)}. The result is the same on all
     * platforms.
     *
     * @param x the argument
     * @return the logarithm of 1 + x
     * @see Math#log1p(double)
     */
    public static double log1p(double x) {
        // C23 7.12.6.14, F.10.3.14
        return LogExp.log1p(x);
    }

    /**
     * Computes the base-2 logarithm of {@code 1 + x}.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns ± 0.</li>
     * <li>If {@code x} is -1, returns - ∞.</li>
     * <li>If {@code x < -1}, returns NaN.</li>
     * <li>If {@code x} is + ∞, returns + ∞.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The results are <strong>not</strong> the same as expressions using {@link Math}. The sum
     * {@code 1 + x} may be rounded, and the result is 0 for small {@code x}. The scaled result of
     * {@link Math#log1p(double)} is not always exact when {@code 1 + x} is a power of 2.
     *
     * <table border="1">
     * <caption><strong>Example differences between log2p1 and Math</strong></caption>
     * <tr><th>x</th><th>log2p1(x)</th><th>Math.log(1 + x) / Math.log(2)</th><th>Math.log1p(x) / Math.log(2)</th></tr>
     * <tr><td>1E-20</td><td>1.44E-20</td><td>0</td><td>1.44E-20</td></tr>
     * <tr><td>2<sup>29</sup> - 1</td><td>29</td><td>29.000000000000004</td><td>29.000000000000004</td></tr>
     * </table>
     *
     * <p>The computed result is within 1 ulp of the exact result. If {@code x} is
     * 2<sup>{@code n}</sup> - 1 for integer {@code n} then {@code n} is returned.
     *
     * @param x the argument
     * @return the base-2 logarithm of 1 + x
     */
    public static double log2p1(double x) {
        // C23 7.12.6.16, F.10.3.16
        return LogExp.log2p1(x);
    }

    /**
     * Computes the base-10 logarithm of {@code 1 + x}.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns ± 0.</li>
     * <li>If {@code x} is -1, returns - ∞.</li>
     * <li>If {@code x < -1}, returns NaN.</li>
     * <li>If {@code x} is + ∞, returns + ∞.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The results are <strong>not</strong> the same as expressions using {@link Math}. The sum
     * {@code 1 + x} may be rounded, and the result is 0 for small {@code x}. The scaled result of
     * {@link Math#log1p(double)} is not always exact when {@code 1 + x} is a power of 10.
     *
     * <table border="1">
     * <caption><strong>Example differences between log10p1 and Math</strong></caption>
     * <tr><th>x</th><th>log10p1(x)</th><th>Math.log10(1 + x)</th><th>Math.log1p(x) / Math.log(10)</th></tr>
     * <tr><td>1E-20</td><td>4.34E-21</td><td>0</td><td>4.34E-21</td></tr>
     * <tr><td>999</td><td>3</td><td>3</td><td>2.9999999999999996</td></tr>
     * </table>
     *
     * <p>The computed result is within 1 ulp of the exact result. If {@code x} is
     * 10<sup>{@code n}</sup> - 1 for integer {@code n} then {@code n} is returned.
     *
     * @param x the argument
     * @return the base-10 logarithm of 1 + x
     */
    public static double log10p1(double x) {
        // C23 7.12.6.13, F.10.3.13
        return LogExp.log10p1(x);
    }

    /**
     * Computes {@code x} raised to the power {@code y}.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code y} is ± 0, returns 1 for any {@code x}, even a NaN.</li>
     * <li>If {@code x} is 1, returns 1 for any {@code y}, even a NaN.</li>
     * <li>If {@code x} is -1 and {@code y} is ± ∞, returns 1.</li>
     * <li>If {@code x} is ± 0, returns ± ∞ for {@code y} an odd integer {@code < 0}.</li>
     * <li>If {@code x} is ± 0, returns + ∞ for {@code y < 0} and not an odd integer.</li>
     * <li>If {@code x} is ± 0, returns ± 0 for {@code y} an odd integer {@code > 0}.</li>
     * <li>If {@code x} is ± 0, returns + 0 for {@code y > 0} and not an odd integer.</li>
     * <li>If {@code x} is ± ∞, returns ± 0 for {@code y} an odd integer {@code < 0}.</li>
     * <li>If {@code x} is ± ∞, returns + 0 for {@code y < 0} and not an odd integer.</li>
     * <li>If {@code x} is ± ∞, returns ± ∞ for {@code y} an odd integer {@code > 0}.</li>
     * <li>If {@code x} is ± ∞, returns + ∞ for {@code y > 0} and not an odd integer.</li>
     * <li>If {@code y} is - ∞, returns + ∞ for {@code |x| < 1} and + 0 for {@code |x| > 1}.</li>
     * <li>If {@code y} is + ∞, returns + 0 for {@code |x| < 1} and + ∞ for {@code |x| > 1}.</li>
     * <li>If {@code x < 0} and finite, returns NaN for finite non-integer {@code y}.</li>
     * <li>Otherwise if {@code x} or {@code y} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The special cases are <strong>not</strong> the same as
     * {@link Math#pow(double, double) Math.pow}.
     *
     * <table border="1">
     * <caption><strong>Differences between pow and Math.pow</strong></caption>
     * <tr><th>x</th><th>y</th><th>pow(x, y)</th><th>Math.pow(x, y)</th></tr>
     * <tr><td>1</td><td>NaN</td><td>1</td><td>NaN</td></tr>
     * <tr><td>± 1</td><td>± ∞</td><td>1</td><td>NaN</td></tr>
     * </table>
     *
     * <p>The computed result is within 1 ulp of the exact result. If the mathematical result
     * x<sup>y</sup> is exactly representable as a {@code double} then that value is returned.
     *
     * <p>This method does not call {@link Math#pow(double, double)}. The result is the same on all
     * platforms.
     *
     * @param x the base
     * @param y the exponent
     * @return x<sup>y</sup>
     * @see Math#pow(double, double)
     */
    public static double pow(double x, double y) {
        // C23 7.12.7.5, F.10.4.5
        return LogExp.pow(x, y);
    }

    /**
     * Computes {@code x} raised to the power {@code y} as {@code e}<sup>{@code y log(x)}</sup>.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code y} is ± 0, returns 1 for finite {@code x > 0}.</li>
     * <li>If {@code x} is ± 0, returns + ∞ for {@code y < 0}.</li>
     * <li>If {@code x} is ± 0, returns + 0 for {@code y > 0}.</li>
     * <li>If {@code x} is + ∞, returns + 0 for {@code y < 0}.</li>
     * <li>If {@code x} is + ∞, returns + ∞ for {@code y > 0}.</li>
     * <li>If {@code x} is 1, returns 1 for finite {@code y}.</li>
     * <li>If {@code y} is - ∞, returns + ∞ for {@code 0 <= x < 1} and + 0 for {@code x > 1}.</li>
     * <li>If {@code y} is + ∞, returns + 0 for {@code 0 <= x < 1} and + ∞ for {@code x > 1}.</li>
     * <li>If {@code x} is 1 and {@code y} is ± ∞, returns NaN.</li>
     * <li>If {@code x} is ± 0 and {@code y} is ± 0, returns NaN.</li>
     * <li>If {@code x} is + ∞ and {@code y} is ± 0, returns NaN.</li>
     * <li>If {@code x < 0}, returns NaN.</li>
     * <li>If {@code x} or {@code y} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The function is defined by the exponential, and the special cases are <strong>not</strong>
     * the same as {@link #pow(double, double) pow}. A negative {@code x} is not supported. Results
     * where {@code x} or {@code y} is zero or infinite are the limit of the function; the
     * indeterminate forms 0<sup>0</sup>, ∞<sup>0</sup> and 1<sup>∞</sup> have no unique limit and
     * are NaN. All other results are the same.
     *
     * <table border="1">
     * <caption><strong>Differences between powr and pow</strong></caption>
     * <tr><th>x</th><th>y</th><th>powr(x, y)</th><th>pow(x, y)</th></tr>
     * <tr><td>± 0</td><td>± 0</td><td>NaN</td><td>1</td></tr>
     * <tr><td>+ ∞</td><td>± 0</td><td>NaN</td><td>1</td></tr>
     * <tr><td>NaN</td><td>± 0</td><td>NaN</td><td>1</td></tr>
     * <tr><td>1</td><td>± ∞</td><td>NaN</td><td>1 (*)</td></tr>
     * <tr><td>1</td><td>NaN</td><td>NaN</td><td>1 (*)</td></tr>
     * <tr><td>- 0</td><td>odd integer {@code > 0}</td><td>+ 0</td><td>- 0</td></tr>
     * <tr><td>- 0</td><td>odd integer {@code < 0}</td><td>+ ∞</td><td>- ∞</td></tr>
     * <tr><td>{@code < 0}</td><td>integer</td><td>NaN</td><td>x<sup>y</sup></td></tr>
     * <tr><td>{@code < 0}</td><td>± ∞</td><td>NaN</td><td>+ 0, 1 (*) or + ∞</td></tr>
     * <tr><td>- ∞</td><td>not an integer</td><td>NaN</td><td>+ 0 or + ∞</td></tr>
     * </table>
     *
     * <p>(*) {@link Math#pow(double, double) Math.pow} returns NaN.
     *
     * <p>The computed result is within 1 ulp of the exact result. If the mathematical result
     * x<sup>y</sup> is exactly representable as a {@code double} then that value is returned.
     *
     * @param x the base
     * @param y the exponent
     * @return x<sup>y</sup>
     * @see #pow(double, double)
     */
    public static double powr(double x, double y) {
        // C23 7.12.7.7, F.10.4.7.
        // The synopsis in N3220 has the arguments as (y, x); Annex F uses (x, y).
        return LogExp.powr(x, y);
    }

    /**
     * Computes {@code 1+x} raised to the power {@code y}.
     *
     * <p>The special cases are those of {@link #pow(double, double) pow(z, y)} where {@code z} is the
     * exact value of {@code 1 + x}. For example:
     * <ul>
     * <li>If {@code y} is ± 0, returns 1 for any {@code x}, even NaN.</li>
     * <li>If {@code x} is ± 0, returns 1 for any {@code y}, even NaN.</li>
     * <li>If {@code x} is -1, returns + ∞ for {@code y < 0}.</li>
     * <li>If {@code x} is -1, returns + 0 for {@code y > 0}.</li>
     * <li>If {@code x < -1} and finite, returns NaN for finite non-integer {@code y}.</li>
     * </ul>
     *
     * <p>If {@code x >= -1} then the special cases for an integer {@code y} are the same as
     * {@link #compoundn(double, long) compoundn(x, n)}. The {@code compoundn} method should be used if
     * {@code n} is not exactly representable as a {@code double}. It returns NaN if {@code x < -1}.
     *
     * <p>The results are <strong>not</strong> the same as expressions using {@link Math}. The sum
     * {@code 1 + x} may be rounded. As {@code x} approaches zero the rounding loses an increasing
     * number of digits from {@code x}, until the sum is 1. The special cases are also different.
     *
     * <table border="1">
     * <caption><strong>Example differences between pow1p and Math</strong></caption>
     * <tr><th>x</th><th>y</th><th>pow1p(x, y)</th><th>Math.pow(1 + x, y)</th><th>Math.exp(y * Math.log1p(x))</th></tr>
     * <tr><td>1E-20</td><td>1E20</td><td>2.72</td><td>1</td><td>2.72</td></tr>
     * <tr><td>-2</td><td>3</td><td>-1</td><td>-1</td><td>NaN</td></tr>
     * <tr><td>-2</td><td>+ ∞</td><td>1</td><td>NaN</td><td>NaN</td></tr>
     * <tr><td>-1</td><td>0</td><td>1</td><td>1</td><td>NaN</td></tr>
     * <tr><td>0</td><td>+ ∞</td><td>1</td><td>NaN</td><td>NaN</td></tr>
     * <tr><td>+ ∞</td><td>0</td><td>1</td><td>1</td><td>NaN</td></tr>
     * <tr><td>NaN</td><td>0</td><td>1</td><td>1</td><td>NaN</td></tr>
     * </table>
     *
     * <p>The computed result is within 1 ulp of the exact result.
     *
     * <p>Note: The result is computed using the exact value of {@code x}. If {@code x} is the rounded
     * result of an expression then the relative error of (1+x)<sup>y</sup> due to the rounding is
     * magnified by {@code y}.
     *
     * @param x the base
     * @param y the exponent
     * @return (1+x)<sup>y</sup>
     * @see #compoundn(double, long)
     */
    public static double pow1p(double x, double y) {
        return LogExp.pow1p(x, y);
    }

    /**
     * Computes {@code x} raised to the n<sup>th</sup> power.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code n} is 0, returns 1</li>
     * <li>If {@code x} is ± 0, returns ± ∞ for odd {@code n < 0}.</li>
     * <li>If {@code x} is ± 0, returns + ∞ for even {@code n < 0}.</li>
     * <li>If {@code x} is ± 0, returns ± 0 for odd {@code n > 0}.</li>
     * <li>If {@code x} is ± 0, returns + 0 for even {@code n > 0}.</li>
     * <li>If {@code x} is ± ∞, returns ± 0 for odd {@code n < 0}.</li>
     * <li>If {@code x} is ± ∞, returns + 0 for even {@code n < 0}.</li>
     * <li>If {@code x} is ± ∞, returns ± ∞ for odd {@code n > 0}.</li>
     * <li>If {@code x} is ± ∞, returns + ∞ for even {@code n > 0}.</li>
     * <li>If {@code x} is NaN, returns NaN for {@code n != 0}.</li>
     * </ul>
     *
     * <p>The results are <strong>not</strong> the same as {@link Math#pow(double, double)
     * Math.pow(x, (double) n)} for large integer exponents that are rounded when converting to a
     * {@code double}. Any {@code double} above 2<sup>53</sup> is even. This method retains the sign
     * information from an odd exponent when the base {@code x} is negative.
     *
     * <table border="1">
     * <caption><strong>Example differences between pown and Math.pow</strong></caption>
     * <tr><th>x</th><th>n</th><th>pown(x, n)</th><th>Math.pow(x, n)</th></tr>
     * <tr><td>-1</td><td>2<sup>53</sup> + 1</td><td>-1</td><td>1</td></tr>
     * <tr><td>- 0</td><td>2<sup>53</sup> + 1</td><td>- 0</td><td>+ 0</td></tr>
     * <tr><td>- 0</td><td>-(2<sup>53</sup> + 1)</td><td>- ∞</td><td>+ ∞</td></tr>
     * <tr><td>- ∞</td><td>2<sup>53</sup> + 1</td><td>- ∞</td><td>+ ∞</td></tr>
     * <tr><td>- ∞</td><td>-(2<sup>53</sup> + 1)</td><td>- 0</td><td>+ 0</td></tr>
     * </table>
     *
     * <p>The computed result is within 1 ulp of the exact result. If the mathematical result
     * x<sup>n</sup> is exactly representable as a {@code double} then that value is returned.
     *
     * @param x the base
     * @param n the exponent
     * @return x<sup>n</sup>
     * @see Math#pow(double, double)
     */
    public static double pown(double x, long n) {
        // C23 7.12.7.6, F.10.4.6
        return LogExp.pown(x, n);
    }

    /**
     * Computes {@code 1+x} raised to the n<sup>th</sup> power.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code n} is 0, returns 1 for {@code x >= -1} or {@code x} is NaN.</li>
     * <li>If {@code x < -1}, returns NaN.</li>
     * <li>If {@code x} is -1, returns + ∞ for {@code n < 0}.</li>
     * <li>If {@code x} is -1, returns + 0 for {@code n > 0}.</li>
     * <li>If {@code x} is + ∞, returns + ∞ for {@code n > 0}.</li>
     * <li>If {@code x} is + ∞, returns + 0 for {@code n < 0}.</li>
     * <li>If {@code x} is NaN, returns NaN for {@code n != 0}.</li>
     * </ul>
     *
     * <p>This method handles large integer exponents that are rounded when converting to a
     * {@code double}.
     *
     * <p>The results are <strong>not</strong> the same as expressions using {@link Math}. The sum
     * {@code 1 + x} may be rounded. As {@code x} approaches zero the rounding loses an increasing
     * number of digits from {@code x}, until the sum is 1. The special cases are also different.
     *
     * <table border="1">
     * <caption><strong>Example differences between compoundn and Math</strong></caption>
     * <tr><th>x</th><th>n</th><th>compoundn(x, n)</th><th>Math.pow(1 + x, n)</th><th>Math.exp(n * Math.log1p(x))</th></tr>
     * <tr><td>1E-20</td><td>2<sup>63</sup> - 1</td><td>1.10</td><td>1</td><td>1.10</td></tr>
     * <tr><td>-2</td><td>0</td><td>NaN</td><td>1</td><td>NaN</td></tr>
     * <tr><td>-2</td><td>3</td><td>NaN</td><td>-1</td><td>NaN</td></tr>
     * <tr><td>-1</td><td>0</td><td>1</td><td>1</td><td>NaN</td></tr>
     * <tr><td>+ ∞</td><td>0</td><td>1</td><td>1</td><td>NaN</td></tr>
     * <tr><td>NaN</td><td>0</td><td>1</td><td>1</td><td>NaN</td></tr>
     * </table>
     *
     * <p>The computed result is within 1 ulp of the exact result. If the mathematical result
     * (1+x)<sup>n</sup> is exactly representable as a {@code double} then that value is returned.
     *
     * @param x the base
     * @param n the exponent
     * @return (1+x)<sup>n</sup>
     */
    public static double compoundn(double x, long n) {
        // C23 7.12.7.2, F.10.4.2
        return LogExp.compoundn(x, n);
    }

    /**
     * Computes the principal {@code n}th root of {@code x}: {@code x}<sup>{@code 1/n}</sup>.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code n} is 0, returns NaN for any {@code x}.</li>
     * <li>If {@code x} is ± 0, returns ± ∞ for odd {@code n < 0}.</li>
     * <li>If {@code x} is ± 0, returns + ∞ for even {@code n < 0}.</li>
     * <li>If {@code x} is ± 0, returns + 0 for even {@code n > 0}.</li>
     * <li>If {@code x} is ± 0, returns ± 0 for odd {@code n > 0}.</li>
     * <li>If {@code x} is + ∞, returns + ∞ for {@code n > 0}.</li>
     * <li>If {@code x} is + ∞, returns + 0 for {@code n < 0}.</li>
     * <li>If {@code x} is - ∞, returns - ∞ for odd {@code n > 0}.</li>
     * <li>If {@code x} is - ∞, returns - 0 for odd {@code n < 0}.</li>
     * <li>If {@code x < 0}, returns NaN for even {@code n}.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The results are <strong>not</strong> the same as {@code Math.pow(x, 1.0 / n)}, where the
     * exponent is rounded, and the root of a negative {@code x} is NaN for odd {@code n}.
     *
     * <table border="1">
     * <caption><strong>Example differences between rootn and Math.pow</strong></caption>
     * <tr><th>x</th><th>n</th><th>rootn(x, n)</th><th>Math.pow(x, 1.0 / n)</th></tr>
     * <tr><td>64</td><td>3</td><td>4</td><td>3.9999999999999996</td></tr>
     * <tr><td>1E15</td><td>5</td><td>1000</td><td>1000.0000000000003</td></tr>
     * <tr><td>-27</td><td>3</td><td>-3</td><td>NaN</td></tr>
     * </table>
     *
     * <p>The computed result is within 1 ulp of the exact result. If the mathematical result
     * {@code x}<sup>{@code 1/n}</sup> is exactly representable as a {@code double} then that value
     * is returned.
     *
     * @param x the argument
     * @param n the degree of the root
     * @return the nth root of x
     * @see Math#sqrt(double)
     * @see Math#cbrt(double)
     */
    public static double rootn(double x, long n) {
        // C23 7.12.7.8, F.10.4.8
        return LogExp.rootn(x, n);
    }

    /**
     * Computes the reciprocal of the square root of {@code x}: {@code 1 / sqrt(x)}.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns ± ∞.</li>
     * <li>If {@code x < 0}, returns NaN.</li>
     * <li>If {@code x} is + ∞, returns + 0.</li>
     * <li>If {@code x} is NaN, returns NaN.</li>
     * </ul>
     *
     * <p>The computed result is correctly rounded: it is the {@code double} value closest to the
     * exact result. Results are semi-monotonic.
     *
     * <p>The results are <strong>not</strong> the same as {@code 1 / Math.sqrt(x)}, where the
     * square root is rounded before the division. This may not return the closest value.
     *
     * <table border="1">
     * <caption><strong>Example differences between rsqrt and Math.sqrt</strong></caption>
     * <tr><th>x</th><th>rsqrt(x)</th><th>1 / Math.sqrt(x)</th></tr>
     * <tr><td>2</td><td>0.7071067811865476</td><td>0.7071067811865475</td></tr>
     * <tr><td>3</td><td>0.5773502691896257</td><td>0.5773502691896258</td></tr>
     * <tr><td>0.9999999999999999</td><td>1</td><td>1.0000000000000002</td></tr>
     * </table>
     *
     * <p>Note: The correct rounding has a performance cost. The expression {@code 1 / Math.sqrt(x)}
     * has the same special cases and may be preferred when the closest value is not required.
     *
     * @param x the argument
     * @return the reciprocal square root of x
     * @see Math#sqrt(double)
     */
    public static double rsqrt(double x) {
        // C23 7.12.7.9, F.10.4.9
        return Roots.rsqrt(x);
    }

    /**
     * Returns {@code sqrt(x^2 + y^2)} without intermediate overflow or underflow.
     *
     * <p>Special cases:
     * <ul>
     * <li>{@code hypot(x, y)}, {@code hypot(y, x)}, and {@code hypot(x, -y)} are equivalent.</li>
     * <li>If {@code y} is ± 0, returns |x|, if x is not NaN.</li>
     * <li>If {@code x} is ± ∞, returns + ∞, even if {@code y} is NaN.</li>
     * <li>If {@code y} is NaN, returns NaN, if {@code x} is not ± ∞.</li>
     * </ul>
     *
     * <p>The computed result is within 1 ulp of the exact result.
     *
     * <p>This method does not call {@link Math#hypot(double, double)}. The result is the same on
     * all platforms.
     *
     * @param x argument
     * @param y argument
     * @return sqrt(x^2 + y^2)
     * @see Math#hypot(double, double)
     */
    public static double hypot(double x, double y) {
        // C23 7.12.7.4, F.10.4.4
        return Roots.hypot(x, y);
    }

    /**
     * Get the integer exponent of a floating-point value. This is the integral part
     * of {@code log2(|x|)} as a signed {@code int} for non-zero {@code x}.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns {@link #ILOGB0}.</li>
     * <li>If {@code x} is ± ∞, returns {@link Integer#MAX_VALUE}.</li>
     * <li>If {@code x} is NaN, returns {@link #ILOGBNAN}.</li>
     * </ul>
     *
     * <p>Note: This implementation does not raise an exception when the argument
     * {@code x} does not have a meaningful representation. The returned value is
     * a special sentinel value that can be checked against the constants.
     * Each constant has a value outside the supported exponent range of a non-zero
     * finite {@code double} {@code [-1074, 1023]}.
     *
     * <p>In contrast to {@link Math#getExponent(double)} this handles
     * sub-normal numbers by computing the number of leading zeros in the mantissa
     * and shifting the unbiased exponent. The result is that for all finite, non-zero,
     * numbers {@code x}, the magnitude of {@code scalb(x, -ilogb(x))} is
     * always in the range {@code [1, 2)}.
     *
     * <p>A finite, non-zero {@code x} can be split into a fraction with magnitude in the
     * range {@code [0.5, 1)} and a power of 2. This is the result of the C function {@code frexp}:
     *
     * <pre>
     * int e = StandardMath.ilogb(x) + 1;
     * double f = Math.scalb(x, -e);
     * // x == f * 2^e == Math.scalb(f, e)
     * </pre>
     *
     * <p>Special cases must be handled by the caller: {@code frexp} returns an exponent of 0 for
     * zero, and the exponent is unspecified for infinity or NaN; the value of {@code e} in the
     * example is not a valid exponent for these arguments.
     *
     * @param x the value
     * @return The integer exponent of the value
     * @see Math#getExponent(double)
     * @see Math#scalb(double, int)
     */
    public static int ilogb(double x) {
        // C23 7.12.6.8, F.10.3.8
        // Only interested in the exponent and mantissa so remove the sign bit
        final long bits = Double.doubleToRawLongBits(x) & Long.MAX_VALUE;
        // Get the unbiased exponent
        final int exp = (int) (bits >>> 52) - 1023;

        if (exp > Double.MAX_EXPONENT) {
            // Distinguish NaN and infinity
            return Double.isNaN(x) ? ILOGBNAN : Integer.MAX_VALUE;
            //return (bits & 0x000f_ffff_ffff_ffffL) != 0 ? ILOGBNAN : Integer.MAX_VALUE;
        }

        // Handle sub-normal numbers
        if (exp < Double.MIN_EXPONENT) {
            // Special case for zero
            if (bits == 0) {
                // +/- 0.0
                return ILOGB0;
            }
            // A sub-normal number has an exponent below -1022. The amount below
            // is defined by the number of shifts of the most significant bit in
            // the mantissa that is required to get a 1 at position 53 (i.e. as
            // if it were a normal number with assumed leading bit).
            // The mantissa is the low 52 bits so shift and count.
            return exp - Long.numberOfLeadingZeros(bits << 12);
        }
        return exp;
    }

    /**
     * Get the integer exponent of a floating-point value. This is the integral part
     * of {@code log2(|x|)} as a signed {@code int} for non-zero {@code x}.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns {@link #ILOGB0}.</li>
     * <li>If {@code x} is ± ∞, returns {@link Integer#MAX_VALUE}.</li>
     * <li>If {@code x} is NaN, returns {@link #ILOGBNAN}.</li>
     * </ul>
     *
     * <p>Note: This implementation does not raise an exception when the argument
     * {@code x} does not have a meaningful representation. The returned value is
     * a special sentinel value that can be checked against the constants.
     * Each constant has a value outside the supported exponent range of a non-zero
     * finite {@code float} {@code [-149, 127]}.
     *
     * <p>In contrast to {@link Math#getExponent(float)} this handles
     * sub-normal numbers by computing the number of leading zeros in the mantissa
     * and shifting the unbiased exponent. The result is that for all finite, non-zero,
     * numbers {@code x}, the magnitude of {@code scalb(x, -ilogb(x))} is
     * always in the range {@code [1, 2)}.
     *
     * <p>A finite, non-zero {@code x} can be split into a fraction with magnitude in the
     * range {@code [0.5, 1)} and a power of 2. This is the result of the C function {@code frexp}:
     *
     * <pre>
     * int e = StandardMath.ilogb(x) + 1;
     * float f = Math.scalb(x, -e);
     * // x == f * 2^e == Math.scalb(f, e)
     * </pre>
     *
     * <p>Special cases must be handled by the caller: {@code frexp} returns an exponent of 0 for
     * zero, and the exponent is unspecified for infinity or NaN; the value of {@code e} in the
     * example is not a valid exponent for these arguments.
     *
     * @param x the value
     * @return The integer exponent of the value
     * @see Math#getExponent(float)
     * @see Math#scalb(float, int)
     */
    public static int ilogb(float x) {
        // C23 7.12.6.8, F.10.3.8
        // Only interested in the exponent and mantissa so remove the sign bit
        final int bits = Float.floatToRawIntBits(x) & Integer.MAX_VALUE;
        // Get the unbiased exponent
        final int exp = (bits >>> 23) - 127;

        if (exp > Float.MAX_EXPONENT) {
            // Distinguish NaN and infinity
            return Float.isNaN(x) ? ILOGBNAN : Integer.MAX_VALUE;
        }

        // Handle sub-normal numbers
        if (exp < Float.MIN_EXPONENT) {
            // Special case for zero
            if (bits == 0) {
                // +/- 0.0
                return ILOGB0;
            }
            // A sub-normal number has an exponent below -126. The amount below
            // is defined by the number of shifts of the most significant bit in
            // the mantissa that is required to get a 1 at position 24 (i.e. as
            // if it were a normal number with assumed leading bit).
            // The mantissa is the low 23 bits so shift and count.
            return exp - Integer.numberOfLeadingZeros(bits << 9);
        }
        return exp;
    }

    /**
     * Returns {@code true} if the argument is a normal floating-point number. This is a finite
     * value with a magnitude in the range [{@link Double#MIN_NORMAL}, {@link Double#MAX_VALUE}].
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns {@code false}.</li>
     * <li>If {@code x} is sub-normal, returns {@code false}.</li>
     * <li>If {@code x} is ± ∞, returns {@code false}.</li>
     * <li>If {@code x} is NaN, returns {@code false}.</li>
     * </ul>
     *
     * @param x the value
     * @return true if the value is normal
     * @see #isSubnormal(double)
     * @see Double#isFinite(double)
     */
    public static boolean isNormal(double x) {
        // C23 7.12.3.6
        // Remove the sign bit and subtract the smallest normal number. Zero and sub-normal numbers
        // are negative, i.e. large when unsigned. Use a single unsigned compare to the range size.
        final long bits = Double.doubleToRawLongBits(x) & Long.MAX_VALUE;
        return bits - 0x0010_0000_0000_0000L + Long.MIN_VALUE < 0x7fe0_0000_0000_0000L + Long.MIN_VALUE;
    }

    /**
     * Returns {@code true} if the argument is a normal floating-point number. This is a finite
     * value with a magnitude in the range [{@link Float#MIN_NORMAL}, {@link Float#MAX_VALUE}].
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns {@code false}.</li>
     * <li>If {@code x} is sub-normal, returns {@code false}.</li>
     * <li>If {@code x} is ± ∞, returns {@code false}.</li>
     * <li>If {@code x} is NaN, returns {@code false}.</li>
     * </ul>
     *
     * @param x the value
     * @return true if the value is normal
     * @see #isSubnormal(float)
     * @see Float#isFinite(float)
     */
    public static boolean isNormal(float x) {
        // C23 7.12.3.6
        // Remove the sign bit and subtract the smallest normal number. Zero and sub-normal numbers
        // are negative, i.e. large when unsigned. Use a single unsigned compare to the range size.
        final int bits = Float.floatToRawIntBits(x) & Integer.MAX_VALUE;
        return bits - 0x0080_0000 + Integer.MIN_VALUE < 0x7f00_0000 + Integer.MIN_VALUE;
    }

    /**
     * Returns {@code true} if the argument is a sub-normal floating-point number. This is a
     * non-zero value with a magnitude less than {@link Double#MIN_NORMAL}.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns {@code false}.</li>
     * <li>If {@code x} is ± ∞, returns {@code false}.</li>
     * <li>If {@code x} is NaN, returns {@code false}.</li>
     * </ul>
     *
     * @param x the value
     * @return true if the value is sub-normal
     * @see #isNormal(double)
     */
    public static boolean isSubnormal(double x) {
        // C23 7.12.3.9
        // Remove the sign bit and subtract 1. Zero is negative, i.e. large when unsigned.
        // Use a single unsigned compare to the number of sub-normal values.
        final long bits = Double.doubleToRawLongBits(x) & Long.MAX_VALUE;
        return bits - 1 + Long.MIN_VALUE < 0x000f_ffff_ffff_ffffL + Long.MIN_VALUE;
    }

    /**
     * Returns {@code true} if the argument is a sub-normal floating-point number. This is a
     * non-zero value with a magnitude less than {@link Float#MIN_NORMAL}.
     *
     * <p>Special cases:
     * <ul>
     * <li>If {@code x} is ± 0, returns {@code false}.</li>
     * <li>If {@code x} is ± ∞, returns {@code false}.</li>
     * <li>If {@code x} is NaN, returns {@code false}.</li>
     * </ul>
     *
     * @param x the value
     * @return true if the value is sub-normal
     * @see #isNormal(float)
     */
    public static boolean isSubnormal(float x) {
        // C23 7.12.3.9
        // Remove the sign bit and subtract 1. Zero is negative, i.e. large when unsigned.
        // Use a single unsigned compare to the number of sub-normal values.
        final int bits = Float.floatToRawIntBits(x) & Integer.MAX_VALUE;
        return bits - 1 + Integer.MIN_VALUE < 0x007f_ffff + Integer.MIN_VALUE;
    }
}
