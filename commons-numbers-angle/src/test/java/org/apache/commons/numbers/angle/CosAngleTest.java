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

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Test cases for the {@link CosAngle} class.
 */
class CosAngleTest {

    @Test
    void testCosAngle2D() {
        double expected;

        final double[] v1 = {1, 0};
        expected = 1;
        Assertions.assertEquals(expected, CosAngle.value(v1, v1));

        final double[] v2 = {0, 1};
        expected = 0;
        Assertions.assertEquals(expected, CosAngle.value(v1, v2));

        final double[] v3 = {7, 7};
        expected = Math.sqrt(2) / 2;
        Assertions.assertEquals(expected, CosAngle.value(v1, v3), 1e-15);
        Assertions.assertEquals(expected, CosAngle.value(v3, v2), 1e-15);

        final double[] v4 = {-5, 0};
        expected = -1;
        Assertions.assertEquals(expected, CosAngle.value(v1, v4));

        final double[] v5 = {-100, 100};
        expected = 0;
        Assertions.assertEquals(expected, CosAngle.value(v3, v5));
    }

    @Test
    void testCosAngle3D() {
        double expected;

        final double[] v1 = {1, 1, 0};
        expected = 1;
        Assertions.assertEquals(expected, CosAngle.value(v1, v1), 1e-15);

        final double[] v2 = {1, 1, 1};
        expected = Math.sqrt(2) / Math.sqrt(3);
        Assertions.assertEquals(expected, CosAngle.value(v1, v2), 1e-15);
    }

    @Test
    void testCosAngleExtreme() {
        double expected;

        final double tiny = 1e-200;
        final double[] v1 = {tiny, tiny};
        final double big = 1e200;
        final double[] v2 = {-big, -big};
        expected = -1;
        Assertions.assertEquals(expected, CosAngle.value(v1, v2), 1e-15);

        final double[] v3 = {big, -big};
        expected = 0;
        Assertions.assertEquals(expected, CosAngle.value(v1, v3), 1e-15);

        // Both vectors very large or very small (dot product would overflow/underflow without scaling)
        Assertions.assertEquals(1.0, CosAngle.value(v2, v2), 1e-15);
        Assertions.assertEquals(0.0, CosAngle.value(v2, v3), 1e-15);
        Assertions.assertEquals(1.0, CosAngle.value(v1, v1), 1e-15);
        final double sub = Double.MIN_VALUE * 4;
        Assertions.assertEquals(1.0, CosAngle.value(new double[] {sub, sub}, new double[] {sub, sub}), 1e-15);

        // Zero and non-finite norms
        final double[] zero = {0, 0};
        final double[] unit = {1, 0};
        final double[] inf = {Double.POSITIVE_INFINITY, 0};
        final double[] nan = {Double.NaN, 0};
        Assertions.assertTrue(Double.isNaN(CosAngle.value(zero, unit)));
        Assertions.assertTrue(Double.isNaN(CosAngle.value(unit, zero)));
        Assertions.assertTrue(Double.isNaN(CosAngle.value(inf, unit)));
        Assertions.assertTrue(Double.isNaN(CosAngle.value(unit, inf)));
        Assertions.assertTrue(Double.isNaN(CosAngle.value(nan, unit)));
        Assertions.assertTrue(Double.isNaN(CosAngle.value(unit, nan)));
    }

    @Test
    void testCosAngle_dimensionMismatch() {
        final double[] a = {1.0};
        final double[] b = {1.0, 2.0};

        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            CosAngle.value(a, b);
        });
    }
}
