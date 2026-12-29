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
package org.apache.commons.numbers.angle;

import org.apache.commons.numbers.core.Norm;
import org.apache.commons.numbers.core.Sum;

/**
 * Computes the cosine of the angle between two vectors.
 */
public final class CosAngle {

    /** Private constructor. */
    private CosAngle() {
        // intentionally empty.
    }

    /**
     * Computes the cosine of the angle between {@code v1} and {@code v2}.
     *
     * @param v1 Cartesian coordinates of the first vector.
     * @param v2 Cartesian coordinates of the second vector.
     * @return the cosine of the angle between the vectors.
     * @throws IllegalArgumentException if the sizes of the input arrays are different
     */
    public static double value(double[] v1,
                               double[] v2) {
        if (v1.length != v2.length) {
            throw new IllegalArgumentException("Dimension mismatch: " +
                                               v1.length + " != " + v2.length);
        }
        final double n1 = Norm.L2.of(v1);
        final double n2 = Norm.L2.of(v2);
        if (n1 == 0 || n2 == 0 || !Double.isFinite(n1) || !Double.isFinite(n2)) {
            return Sum.ofProducts(v1, v2).getAsDouble() / n1 / n2;
        }
        final int e1 = getScaleExponent(n1);
        final int e2 = getScaleExponent(n2);
        final Sum sum = Sum.create();
        for (int i = 0; i < v1.length; i++) {
            sum.addProduct(Math.scalb(v1[i], -e1), Math.scalb(v2[i], -e2));
        }
        final double sn1 = n1 < Double.MIN_NORMAL ? scaledNorm(v1, -e1) : Math.scalb(n1, -e1);
        final double sn2 = n2 < Double.MIN_NORMAL ? scaledNorm(v2, -e2) : Math.scalb(n2, -e2);
        return sum.getAsDouble() / sn1 / sn2;
    }

    /**
     * Computes the L2 norm of {@code v} scaled by {@code 2^scale}.
     *
     * @param v Input vector.
     * @param scale Binary scale factor.
     * @return the scaled L2 norm.
     */
    private static double scaledNorm(double[] v, int scale) {
        final double[] scaled = new double[v.length];
        for (int i = 0; i < v.length; i++) {
            scaled[i] = Math.scalb(v[i], scale);
        }
        return Norm.L2.of(scaled);
    }

    /**
     * Gets an exact binary scale exponent for a positive finite norm so that
     * {@code Math.scalb(norm, -e)} is in {@code [1, 2)}.
     *
     * @param norm Positive finite norm.
     * @return the binary exponent.
     */
    private static int getScaleExponent(double norm) {
        return norm < Double.MIN_NORMAL ?
            Math.getExponent(norm * 0x1.0p54) - 54 :
            Math.getExponent(norm);
    }
}
