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

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Tests for {@link ErfDifference}.
 */
class ErfDifferenceTest {
    /**
     * Test the implementation of ErfDifference.value(double, double) for consistency
     * with results obtained from Erf.value(double) and Erfc.value(double).
     */
    @Test
    void testTwoArgumentErf() {
        final double[] xi = new double[] {-2, -1, -0.9, -0.1, 0, 0.1, 0.9, 1, 2};
        for (double x1 : xi) {
            for (double x2 : xi) {
                double a = ErfDifference.value(x1, x2);
                double b = Erf.value(x2) - Erf.value(x1);
                double c = Erfc.value(x1) - Erfc.value(x2);
                Assertions.assertEquals(a, b, 1e-15);
                Assertions.assertEquals(a, c, 1e-15);
            }
        }
    }

    /**
     * Assert the critical value for the ErfDifference.
     * This test will fail if the Erf implementation is changed
     * and the ErfDifference assumptions are invalidated.
     */
    @Test
    void assertCriticalValue() {
        // Value copied from the ErfDifference class.
        // This was identified by a binary search.
        final double x = 0.47693627620446993;
        Assertions.assertEquals(0.5, Erf.value(x));
        Assertions.assertTrue(Erf.value(Math.nextUp(x)) > 0.5);
        Assertions.assertEquals(0.5, Erfc.value(x));
        Assertions.assertTrue(Erfc.value(Math.nextUp(x)) < 0.5);
    }

    /**
     * Test values that are close together, including both sides of the switch to numerical
     * integration. The expected values are computed using mpmath.
     */
    @ParameterizedTest
    @CsvSource({
        "0.0, 1e-10, 1.128379167095512615e-10",
        "-1e-10, 2e-10, 3.385137501286537845e-10",
        "0.1, 0.10000000000100001, 1.1171579006595429038e-12",
        "0.5, 0.500001, 8.7878213956927881454e-7",
        "0.5, 0.5000000000000001, 9.7564465277360484276e-17",
        "0.9, 1.0, 0.045792580526882729677",
        "0.45, 0.55, 0.087841646538185307471",
        "1.0, 1.000000001, 4.1510753135163547845e-10",
        "-1.0, -0.999999999, 4.1510748609566038542e-10",
        "3.0, 3.0000001, 1.3925300994294169487e-11",
        "3.0, 3.06, 7.0089175986913389816e-6",
        "3.0, 3.07, 7.9479041152647078722e-6",
        "10.0, 10.0000000001, 4.1976565744723938758e-54",
        "25.0, 25.00001, 4.1523628861151797971e-277",
        "1e-20, 1.0000000001e-20, 1.1283791706736896298e-30",
    })
    void testNarrowDifference(double x1, double x2, double expected) {
        Assertions.assertEquals(expected, ErfDifference.value(x1, x2), expected * 2e-15);
        // Exact symmetry
        Assertions.assertEquals(ErfDifference.value(x1, x2), ErfDifference.value(-x2, -x1));
        Assertions.assertEquals(-ErfDifference.value(x1, x2), ErfDifference.value(x2, x1));
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, 0.1, 1, 30, 1e300, Double.POSITIVE_INFINITY})
    void testEqualValues(double x) {
        Assertions.assertEquals(0, ErfDifference.value(x, x));
        Assertions.assertEquals(0, ErfDifference.value(-x, -x));
    }
}
