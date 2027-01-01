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
package org.apache.commons.numbers.gamma;

/**
 * Computes the difference between {@link Erf error function values}.
 */
public final class ErfDifference {
    /**
     * This number solves {@code erf(x) = 0.5} within 1 ulp.
     * More precisely, the current implementations of
     * {@link Erf#value(double)} and {@link Erfc#value(double)} satisfy:
     * <ul>
     *  <li>{@code Erf.value(X_CRIT) == 0.5},</li>
     *  <li>{@code Erf.value(Math.nextUp(X_CRIT)) > 0.5},</li>
     *  <li>{@code Erfc.value(X_CRIT) == 0.5}, and</li>
     *  <li>{@code Erfc.value(Math.nextUp(X_CRIT)) < 0.5}</li>
     * </ul>
     */
    private static final double X_CRIT = 0.47693627620446993;
    /** Limit on the width multiplied by the largest magnitude (or at least 1) to use numerical
     * integration. The integral and the difference have a similar error at this limit.
     * This was measured using a sliding window [x1, x2] of different widths. */
    private static final double NARROW_WIDTH = 0.1875;
    /** 1 / sqrt(pi). */
    private static final double ONE_OVER_ROOT_PI = 0.5641895835477563;
    /** Nodes of the 5-point Gauss-Legendre rule on [-1, 1]. The other nodes are 0 and the negatives. */
    private static final double[] GL_X = {0.5384693101056831, 0.906179845938664};
    /** Weights of the 5-point Gauss-Legendre rule for the nodes {@link #GL_X}. */
    private static final double[] GL_W = {0.47862867049936647, 0.23692688505618908};
    /** Weight of the 5-point Gauss-Legendre rule for the node at 0. */
    private static final double GL_W0 = 0.5688888888888889;

    /** Private constructor. */
    private ErfDifference() {
        // intentionally empty.
    }

    /**
     * The implementation uses either {@link Erf} or {@link Erfc},
     * depending on which provides the most precise result.
     *
     * @param x1 First value.
     * @param x2 Second value.
     * @return {@link Erf#value(double) Erf.value(x2) - Erf.value(x1)}.
     * @throws ArithmeticException if the algorithm fails to converge.
     */
    public static double value(double x1,
                               double x2) {
        if (x1 > x2) {
            return -value(x2, x1);
        }
        if (x1 == x2) {
            return 0;
        }
        // The difference of two similar values has cancellation
        if ((x2 - x1) * Math.max(1, Math.max(Math.abs(x1), Math.abs(x2))) < NARROW_WIDTH) {
            // Integrate from the value closest to zero
            return Math.abs(x1) <= Math.abs(x2) ?
                integrate(x1, x2 - x1) :
                integrate(-x2, x2 - x1);
        }
        if (x1 < -X_CRIT) {
            if (x2 < 0) {
                return Erfc.value(-x2) - Erfc.value(-x1);
            }
            return Erf.value(x2) - Erf.value(x1);
        }
        if (x2 > X_CRIT &&
            x1 > 0) {
            return Erfc.value(x1) - Erfc.value(x2);
        }
        return Erf.value(x2) - Erf.value(x1);
    }

    /**
     * Compute {@code erf(x + w) - erf(x)} using numerical integration of
     * {@code 2 / sqrt(pi) * exp(-t^2)}.
     *
     * @param x Value.
     * @param w Width.
     * @return the difference
     */
    private static double integrate(double x, double w) {
        // exp(-(x + s)^2) = exp(-x^2) * exp(-s * (2x + s))
        final double h = 0.5 * w;
        double sum = GL_W0 * Math.exp(-h * (2 * x + h));
        for (int i = 0; i < GL_X.length; i++) {
            final double s1 = h * (1 - GL_X[i]);
            final double s2 = h * (1 + GL_X[i]);
            sum += GL_W[i] * (Math.exp(-s1 * (2 * x + s1)) + Math.exp(-s2 * (2 * x + s2)));
        }
        return w * ONE_OVER_ROOT_PI * sum * BoostErf.expmxx(x);
    }
}
