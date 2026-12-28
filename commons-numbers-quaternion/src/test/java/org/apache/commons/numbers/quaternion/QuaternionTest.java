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
package org.apache.commons.numbers.quaternion;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Arrays;
import java.util.Random;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class QuaternionTest {
    /** Epsilon for double comparison. */
    private static final double EPS = Math.ulp(1d);
    /** Epsilon for double comparison. */
    private static final double COMPARISON_EPS = 1e-14;

    @Test
    void testZeroQuaternion() {
        Assertions.assertEquals(0, Quaternion.ZERO.norm());
    }

    @Test
    void testUnitQuaternions() {
        Assertions.assertEquals(1, Quaternion.ONE.norm());
        Assertions.assertSame(Quaternion.ONE, Quaternion.ONE.normalize());

        Assertions.assertEquals(1, Quaternion.I.norm());
        Assertions.assertSame(Quaternion.I, Quaternion.I.normalize());

        Assertions.assertEquals(1, Quaternion.J.norm());
        Assertions.assertSame(Quaternion.J, Quaternion.J.normalize());

        Assertions.assertEquals(1, Quaternion.K.norm());
        Assertions.assertSame(Quaternion.K, Quaternion.K.normalize());
    }

    @Test
    final void testAccessors1() {
        final double q0 = 2;
        final double q1 = 5.4;
        final double q2 = 17;
        final double q3 = 0.0005;
        final Quaternion q = Quaternion.of(q0, q1, q2, q3);

        Assertions.assertEquals(q0, q.getW());
        Assertions.assertEquals(q1, q.getX());
        Assertions.assertEquals(q2, q.getY());
        Assertions.assertEquals(q3, q.getZ());
    }

    @Test
    final void testAccessors2() {
        final double q0 = 2;
        final double q1 = 5.4;
        final double q2 = 17;
        final double q3 = 0.0005;
        final Quaternion q = Quaternion.of(q0, q1, q2, q3);

        final double sP = q.getScalarPart();
        final double[] vP = q.getVectorPart();

        Assertions.assertEquals(q0, sP);
        Assertions.assertEquals(q1, vP[0]);
        Assertions.assertEquals(q2, vP[1]);
        Assertions.assertEquals(q3, vP[2]);
    }

    @Test
    final void testAccessors3() {
        final double q0 = 2;
        final double q1 = 5.4;
        final double q2 = 17;
        final double q3 = 0.0005;
        final Quaternion q = Quaternion.of(q0, new double[] {q1, q2, q3});

        final double sP = q.getScalarPart();
        final double[] vP = q.getVectorPart();

        Assertions.assertEquals(q0, sP);
        Assertions.assertEquals(q1, vP[0]);
        Assertions.assertEquals(q2, vP[1]);
        Assertions.assertEquals(q3, vP[2]);
    }

    @Test
    void testWrongDimension() {
        Assertions.assertThrows(IllegalArgumentException.class,
            () -> Quaternion.of(new double[] {1, 2})
        );
    }

    @Test
    final void testConjugate() {
        final double q0 = 2;
        final double q1 = 5.4;
        final double q2 = 17;
        final double q3 = 0.0005;
        final Quaternion q = Quaternion.of(q0, q1, q2, q3);

        final Quaternion qConjugate = q.conjugate();

        Assertions.assertEquals(q0, qConjugate.getW());
        Assertions.assertEquals(-q1, qConjugate.getX());
        Assertions.assertEquals(-q2, qConjugate.getY());
        Assertions.assertEquals(-q3, qConjugate.getZ());
    }

    @Test
    final void testMultiplyQuaternionQuaternion() {

        // Case : analytic test case

        final Quaternion qA = Quaternion.of(1, 0.5, -3, 4);
        final Quaternion qB = Quaternion.of(6, 2, 1, -9);
        final Quaternion qResult = Quaternion.multiply(qA, qB);

        Assertions.assertEquals(44, qResult.getW(), EPS);
        Assertions.assertEquals(28, qResult.getX(), EPS);
        Assertions.assertEquals(-4.5, qResult.getY(), EPS);
        Assertions.assertEquals(21.5, qResult.getZ(), EPS);

        // Conjugate of the product of two quaternions and product of their conjugates :
        // Conj(qA * qB) = Conj(qB) * Conj(qA)

        final Quaternion productOfConjugate = qB.conjugate().multiply(qA.conjugate());
        final Quaternion conjugateOfProduct = qA.multiply(qB).conjugate();

        Assertions.assertEquals(productOfConjugate.getW(), conjugateOfProduct.getW(), EPS);
        Assertions.assertEquals(productOfConjugate.getX(), conjugateOfProduct.getX(), EPS);
        Assertions.assertEquals(productOfConjugate.getY(), conjugateOfProduct.getY(), EPS);
        Assertions.assertEquals(productOfConjugate.getZ(), conjugateOfProduct.getZ(), EPS);
    }

    @Test
    final void testMultiplyQuaternionVector() {

        // Case : Product between a vector and a quaternion : QxV

        final Quaternion quaternion = Quaternion.of(4, 7, -1, 2);
        final double[] vector = {2.0, 1.0, 3.0};
        final Quaternion qResultQxV = Quaternion.multiply(quaternion, Quaternion.of(vector));

        Assertions.assertEquals(-19, qResultQxV.getW(), EPS);
        Assertions.assertEquals(3, qResultQxV.getX(), EPS);
        Assertions.assertEquals(-13, qResultQxV.getY(), EPS);
        Assertions.assertEquals(21, qResultQxV.getZ(), EPS);

        // Case : Product between a vector and a quaternion : VxQ

        final Quaternion qResultVxQ = Quaternion.multiply(Quaternion.of(vector), quaternion);

        Assertions.assertEquals(-19, qResultVxQ.getW(), EPS);
        Assertions.assertEquals(13, qResultVxQ.getX(), EPS);
        Assertions.assertEquals(21, qResultVxQ.getY(), EPS);
        Assertions.assertEquals(3, qResultVxQ.getZ(), EPS);
    }

    @Test
    final void testDotProductQuaternionQuaternion() {
        // expected output
        final double expected = -6.;
        // inputs
        final Quaternion q1 = Quaternion.of(1, 2, 2, 1);
        final Quaternion q2 = Quaternion.of(3, -2, -1, -3);

        final double actual1 = Quaternion.dot(q1, q2);
        final double actual2 = q1.dot(q2);

        Assertions.assertEquals(expected, actual1, EPS);
        Assertions.assertEquals(expected, actual2, EPS);
    }

    @Test
    final void testScalarMultiplyDouble() {
        // expected outputs
        final double w = 1.6;
        final double x = -4.8;
        final double y = 11.20;
        final double z = 2.56;
        // inputs
        final Quaternion q1 = Quaternion.of(0.5, -1.5, 3.5, 0.8);
        final double a = 3.2;

        final Quaternion q = q1.multiply(a);

        Assertions.assertEquals(w, q.getW(), COMPARISON_EPS);
        Assertions.assertEquals(x, q.getX(), COMPARISON_EPS);
        Assertions.assertEquals(y, q.getY(), COMPARISON_EPS);
        Assertions.assertEquals(z, q.getZ(), COMPARISON_EPS);
    }

    @Test
    final void testAddQuaternionQuaternion() {
        // expected outputs
        final double w = 4;
        final double x = -1;
        final double y = 2;
        final double z = -4;
        // inputs
        final Quaternion q1 = Quaternion.of(1., 2., -2., -1.);
        final Quaternion q2 = Quaternion.of(3., -3., 4., -3.);

        final Quaternion qa = Quaternion.add(q1, q2);
        final Quaternion qb = q1.add(q2);

        Assertions.assertEquals(w, qa.getW(), EPS);
        Assertions.assertEquals(x, qa.getX(), EPS);
        Assertions.assertEquals(y, qa.getY(), EPS);
        Assertions.assertEquals(z, qa.getZ(), EPS);

        Assertions.assertEquals(w, qb.getW(), EPS);
        Assertions.assertEquals(x, qb.getX(), EPS);
        Assertions.assertEquals(y, qb.getY(), EPS);
        Assertions.assertEquals(z, qb.getZ(), EPS);
    }

    @Test
    final void testSubtractQuaternionQuaternion() {
        // expected outputs
        final double w = -2.;
        final double x = 5.;
        final double y = -6.;
        final double z = 2.;
        // inputs
        final Quaternion q1 = Quaternion.of(1., 2., -2., -1.);
        final Quaternion q2 = Quaternion.of(3., -3., 4., -3.);

        final Quaternion qa = Quaternion.subtract(q1, q2);
        final Quaternion qb = q1.subtract(q2);

        Assertions.assertEquals(w, qa.getW(), EPS);
        Assertions.assertEquals(x, qa.getX(), EPS);
        Assertions.assertEquals(y, qa.getY(), EPS);
        Assertions.assertEquals(z, qa.getZ(), EPS);

        Assertions.assertEquals(w, qb.getW(), EPS);
        Assertions.assertEquals(x, qb.getX(), EPS);
        Assertions.assertEquals(y, qb.getY(), EPS);
        Assertions.assertEquals(z, qb.getZ(), EPS);
    }

    @Test
    final void testNorm() {

        final double q0 = 2;
        final double q1 = 1;
        final double q2 = -4;
        final double q3 = 3;
        final Quaternion q = Quaternion.of(q0, q1, q2, q3);

        final double norm = q.norm();

        Assertions.assertEquals(Math.sqrt(30), norm);

        final double normSquareRef = Quaternion.multiply(q, q.conjugate()).getScalarPart();
        Assertions.assertEquals(Math.sqrt(normSquareRef), norm);
    }

    /**
     * The square of the norm overflows, underflows or is sub-normal for these scales.
     */
    @ParameterizedTest
    @ValueSource(ints = {1020, 600, 511, -511, -512, -536, -540, -600, -1022})
    void testNormExtremeScale(int exp) {
        final double scale = Math.scalb(1.0, exp);
        final Quaternion q = Quaternion.of(2 * scale, scale, -4 * scale, 3 * scale);
        Assertions.assertEquals(Math.sqrt(30) * scale, q.norm());

        // Norm before scaling: 5 = sqrt(2^2 + 1^2 + (-4)^2 + (-2)^2)
        for (final int sign : new int[] {-1, 1}) {
            final double s = sign * scale;
            final Quaternion versor = Quaternion.of(2 * s, s, -4 * s, -2 * s).normalize();
            Assertions.assertEquals(Quaternion.of(sign * 2.0 / 5.0,
                                                  sign * 1.0 / 5.0,
                                                  sign * -4.0 / 5.0,
                                                  sign * -2.0 / 5.0), versor);
        }
    }

    @ParameterizedTest
    @CsvSource({
        // Mixed magnitudes
        "0x1.8p601, 0x1.0p602, 1, 1e-200, 0x1.4p602",
        "1e-320, 0x1.8p-601, 0, -0x1.0p-600, 0x1.4p-600",
        "0, 1e-200, 1e200, 0, 1e200",
        "1e-300, 0, 2, 0, 2",
        // Square of the norm is sub-normal
        "1e-160, 1e-160, 0, 0, 1.4142135623730951e-160",
        // Sub-normal
        "4.9e-324, 0, 0, 0, 4.9e-324",
        "4.9e-324, -4.9e-324, 4.9e-324, 4.9e-324, 9.9e-324",
        // Limit of the finite range
        "0, 1.7976931348623157e308, 0, 0, 1.7976931348623157e308",
        "1.7976931348623157e308, 1.7976931348623157e308, 0, 0, Infinity",
        // Non-finite
        "0, -Infinity, 0, 1, Infinity",
        "1e200, 0, Infinity, -Infinity, Infinity",
        "NaN, 0, 0, 1, NaN",
        "1e200, NaN, 0, 1e200, NaN",
        "Infinity, 0, NaN, 0, NaN",
    })
    void testNormSpecialCases(double w, double x, double y, double z, double expected) {
        Assertions.assertEquals(expected, Quaternion.of(w, x, y, z).norm());
    }

    /**
     * The squares of the components are sub-normal but their sum is a normal number.
     * The expected norm was computed with extended precision.
     */
    @ParameterizedTest
    @CsvSource({
        "0x1.07a3d477d6619p-512, 0x1.03154b6be6404p-512, 0x1.0eaf1c19a5804p-512, 0x1.03f7d4d180c4dp-512, 0x1.076229f47fff1p-511",
        "0x1.069a4162e4d4p-512, 0x1.0b3de1e24d30cp-512, 0x1.16eb2fd8adf65p-512, 0x1.16fd595d0830ap-512, 0x1.100899b698198p-511",
        "0x1.0b1c13132f812p-512, 0x1.0221d5e085899p-512, 0x1.0fff1dcdd8791p-512, 0x1.0e1bb2c7c7cep-512, 0x1.0ae3c068cf7edp-511",
        "0x1.185771ce443aap-512, 0x1.1560e864ad249p-512, 0x1.052bf97dad607p-512, 0x1.16132d463ebb8p-512, 0x1.125901f2a5d28p-511",
    })
    void testNormSubNormalSquares(double w, double x, double y, double z, double expected) {
        Assertions.assertTrue(Quaternion.of(w, x, y, z).normSq() >= Double.MIN_NORMAL);
        Assertions.assertEquals(expected, Quaternion.of(w, x, y, z).norm());
    }

    /**
     * Computes the exact sum of the squares.
     */
    private static BigDecimal exactNormSq(double... v) {
        return Arrays.stream(v)
                     .mapToObj(BigDecimal::new)
                     .map(a -> a.multiply(a))
                     .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Test
    final void testNormalize() {

        final Quaternion q = Quaternion.of(2, 1, -4, -2);

        final Quaternion versor = q.normalize();

        Assertions.assertEquals(2.0 / 5.0, versor.getW());
        Assertions.assertEquals(1.0 / 5.0, versor.getX());
        Assertions.assertEquals(-4.0 / 5.0, versor.getY());
        Assertions.assertEquals(-2.0 / 5.0, versor.getZ());

        Assertions.assertEquals(1, versor.norm());

        Assertions.assertSame(versor.normalize(), versor);
    }

    /**
     * The norm of the quaternion scaled by 2^exp is sub-normal, or it overflows although
     * the components are finite.
     */
    @ParameterizedTest
    @CsvSource({
        // Norm is sub-normal
        "1, 0, 0, 0, -1074",
        "0, 0, -1, 0, -1074",
        "1, 1, 0, 0, -1074",
        "-1, 1, -1, 1, -1074",
        "3, 0, 0, -4, -1074",
        "1, 0, 1, 0, -1024",
        // Components are sub-normal, norm is normal
        "3, 0, 4, 0, -1024",
        // Norm overflows
        "0x1.fffffffffffffp0, 0, 0x1.fffffffffffffp0, 0, 1023",
        "-1, 1, 1, -1, 1023",
        "-0x1.8p0, 0x1.4p0, 1, 0x1.cp0, 1023",
    })
    void testNormalizeExtremeNorm(double w, double x, double y, double z, int exp) {
        final double norm = Math.sqrt(w * w + x * x + y * y + z * z);
        final Quaternion expected = Quaternion.of(w / norm, x / norm, y / norm, z / norm);

        final Quaternion q = Quaternion.of(Math.scalb(w, exp), Math.scalb(x, exp),
                                           Math.scalb(y, exp), Math.scalb(z, exp));
        final Quaternion versor = q.normalize();
        Assertions.assertEquals(expected, versor);
        Assertions.assertSame(versor, versor.normalize());
        Assertions.assertTrue(q.positivePolarForm().equals(w < 0 ? expected.negate() : expected, 0));
    }

    @Test
    final void testNormalizeFail_zero() {
        final Quaternion q = Quaternion.of(0, 0, 0, 0);
        Assertions.assertThrows(IllegalStateException.class,
                q::normalize
        );
    }

    @Test
    final void testNormalizeFail_nan() {
        final Quaternion q = Quaternion.of(0, 0, 0, Double.NaN);
        Assertions.assertThrows(IllegalStateException.class,
                q::normalize
        );
    }

    @Test
    final void testNormalizeFail_positiveInfinity() {
        final Quaternion q = Quaternion.of(0, 0, Double.POSITIVE_INFINITY, 0);
        Assertions.assertThrows(IllegalStateException.class,
                q::normalize
        );
    }

    @Test
    final void testNormalizeFail_negativeInfinity() {
        final Quaternion q = Quaternion.of(0, Double.NEGATIVE_INFINITY, 0, 0);
        Assertions.assertThrows(IllegalStateException.class,
                q::normalize
        );
    }

    @Test
    final void testObjectEquals() {
        final double one = 1;
        final Quaternion q1 = Quaternion.of(one, one, one, one);
        Assertions.assertEquals(q1, q1);

        final Quaternion q2 = Quaternion.of(one, one, one, one);
        Assertions.assertEquals(q2, q1);

        final Quaternion q3 = Quaternion.of(one, Math.nextUp(one), one, one);
        Assertions.assertNotEquals(q3, q1);

        Assertions.assertNotEquals(q3, "bar");
    }

    @Test
    void testHashCode() {
        Quaternion x = Quaternion.of(0.0, 0.0, 0.0, 0.0);
        Quaternion y = Quaternion.of(0.0, 0.0 + Double.MIN_VALUE, 0.0, 0.0);
        Assertions.assertNotEquals(x.hashCode(), y.hashCode());
        y = Quaternion.of(0.0 + Double.MIN_VALUE, 0.0, 0.0, 0.0);
        Assertions.assertNotEquals(x.hashCode(), y.hashCode());

        // "equals" and "hashCode" must be compatible: if two objects have
        // different hash codes, "equals" must return false.
        final String msg = "'equals' not compatible with 'hashCode'";

        x = Quaternion.of(0.0, 0.0, 0.0, 0.0);
        y = Quaternion.of(-0.0, 0.0, 0.0, 0.0);
        Assertions.assertNotEquals(x.hashCode(), y.hashCode());
        Assertions.assertNotEquals(x, y, msg);

        x = Quaternion.of(0.0, 0.0, 0.0, 0.0);
        y = Quaternion.of(0.0, -0.0, 0.0, 0.0);
        Assertions.assertNotEquals(x.hashCode(), y.hashCode());
        Assertions.assertNotEquals(x, y, msg);

        x = Quaternion.of(0.0, 0.0, 0.0, 0.0);
        y = Quaternion.of(0.0, 0.0, -0.0, 0.0);
        Assertions.assertNotEquals(x.hashCode(), y.hashCode());
        Assertions.assertNotEquals(x, y, msg);

        x = Quaternion.of(0.0, 0.0, 0.0, 0.0);
        y = Quaternion.of(0.0, 0.0, 0.0, -0.0);
        Assertions.assertNotEquals(x.hashCode(), y.hashCode());
        Assertions.assertNotEquals(x, y, msg);
    }

    @Test
    final void testQuaternionEquals() {
        final double inc = 1e-5;
        final Quaternion q1 = Quaternion.of(2, 1, -4, -2);
        final Quaternion q2 = Quaternion.of(q1.getW() + inc, q1.getX(), q1.getY(), q1.getZ());
        final Quaternion q3 = Quaternion.of(q1.getW(), q1.getX() + inc, q1.getY(), q1.getZ());
        final Quaternion q4 = Quaternion.of(q1.getW(), q1.getX(), q1.getY() + inc, q1.getZ());
        final Quaternion q5 = Quaternion.of(q1.getW(), q1.getX(), q1.getY(), q1.getZ() + inc);

        Assertions.assertFalse(q1.equals(q2, 0.9 * inc));
        Assertions.assertFalse(q1.equals(q3, 0.9 * inc));
        Assertions.assertFalse(q1.equals(q4, 0.9 * inc));
        Assertions.assertFalse(q1.equals(q5, 0.9 * inc));

        Assertions.assertTrue(q1.equals(q2, 1.1 * inc));
        Assertions.assertTrue(q1.equals(q3, 1.1 * inc));
        Assertions.assertTrue(q1.equals(q4, 1.1 * inc));
        Assertions.assertTrue(q1.equals(q5, 1.1 * inc));
    }

    @Test
    final void testQuaternionEquals2() {
        final Quaternion q1 = Quaternion.of(1, 4, 2, 3);
        final double gap = 1e-5;
        final Quaternion q2 = Quaternion.of(1 + gap, 4 + gap, 2 + gap, 3 + gap);

        Assertions.assertTrue(q1.equals(q2, 10 * gap));
        Assertions.assertFalse(q1.equals(q2, gap));
        Assertions.assertFalse(q1.equals(q2, gap / 10));
    }

    @Test
    final void testIsUnit() {
        final Random r = new Random(48);
        final int numberOfTrials = 1000;
        for (int i = 0; i < numberOfTrials; i++) {
            final Quaternion q1 = Quaternion.of(r.nextDouble(), r.nextDouble(), r.nextDouble(), r.nextDouble());
            final Quaternion q2 = q1.normalize();
            Assertions.assertTrue(q2.isUnit(COMPARISON_EPS));
        }

        final Quaternion q = Quaternion.of(1, 1, 1, 1);
        Assertions.assertFalse(q.isUnit(COMPARISON_EPS));
    }

    @Test
    final void testIsPure() {
        final Quaternion q1 = Quaternion.of(0, 5, 4, 8);
        Assertions.assertTrue(q1.isPure(EPS));

        final Quaternion q2 = Quaternion.of(0 - EPS, 5, 4, 8);
        Assertions.assertTrue(q2.isPure(EPS));

        final Quaternion q3 = Quaternion.of(0 - 1.1 * EPS, 5, 4, 8);
        Assertions.assertFalse(q3.isPure(EPS));

        final Random r = new Random(48);
        final double[] v = {r.nextDouble(), r.nextDouble(), r.nextDouble()};
        final Quaternion q4 = Quaternion.of(v);
        Assertions.assertTrue(q4.isPure(0));

        final Quaternion q5 = Quaternion.of(0, v);
        Assertions.assertTrue(q5.isPure(0));
    }

    @Test
    final void testPositivePolarFormWhenScalarPositive() {
        Quaternion q = Quaternion.of(3, -3, -3, 3).positivePolarForm();
        Quaternion expected = Quaternion.of(0.5, -0.5, -0.5, 0.5);
        assertEquals(q, expected, EPS);

        Assertions.assertSame(q.positivePolarForm(), q);
    }

    @Test
    final void testPositivePolarFormWhenScalarNegative() {
        Quaternion q = Quaternion.of(-3, 3, -3, 3).positivePolarForm();
        Quaternion expected = Quaternion.of(0.5, -0.5, 0.5, -0.5);
        assertEquals(q, expected, EPS);

        Assertions.assertSame(q.positivePolarForm(), q);
    }

    @Test
    final void testPositivePolarFormWhenScalarPositiveAndNormalized() {
        Quaternion q = Quaternion.of(123, 45, 67, 89).normalize().positivePolarForm();

        Assertions.assertTrue(q.getW() >= 0);
        Assertions.assertSame(q.positivePolarForm(), q);
    }

    @Test
    final void testPositivePolarFormWhenScalarNegativeAndNormalized() {
        Quaternion q = Quaternion.of(123, 45, 67, 89).normalize().negate().positivePolarForm();

        Assertions.assertTrue(q.getW() >= 0);
        Assertions.assertSame(q.positivePolarForm(), q);
    }

    @Test
    void testNegate() {
        final double a = -1;
        final double b = 2;
        final double c = -3;
        final double d = 4;
        final Quaternion q = Quaternion.of(a, b, c, d);
        final Quaternion qNeg = q.negate();
        Assertions.assertEquals(-a, qNeg.getW());
        Assertions.assertEquals(-b, qNeg.getX());
        Assertions.assertEquals(-c, qNeg.getY());
        Assertions.assertEquals(-d, qNeg.getZ());

        Assertions.assertTrue(q.equals(qNeg.negate(), 0d));
    }

    @Test
    void testNegateNormalized() {
        final double a = -1;
        final double b = 2;
        final double c = -3;
        final double d = 4;
        final Quaternion q = Quaternion.of(a, b, c, d).normalize();
        final Quaternion qNeg = q.negate();
        Assertions.assertTrue(q.equals(qNeg.negate(), 0d));
    }

    @Test
    void testNegatePositivePolarForm() {
        final double a = -1;
        final double b = 2;
        final double c = -3;
        final double d = 4;
        final Quaternion q = Quaternion.of(a, b, c, d).positivePolarForm();
        final Quaternion qNeg = q.negate();
        Assertions.assertTrue(q.equals(qNeg.negate(), 0d));
    }

    @Test
    final void testPolarForm() {
        final SplittableRandom r = new SplittableRandom(48);
        final int numberOfTrials = 1000;
        for (int i = 0; i < numberOfTrials; i++) {
            final Quaternion q = Quaternion.of(2 * (r.nextDouble() - 0.5), 2 * (r.nextDouble() - 0.5),
                                               2 * (r.nextDouble() - 0.5), 2 * (r.nextDouble() - 0.5));
            final Quaternion qP = q.positivePolarForm();

            Assertions.assertTrue(qP.isUnit(COMPARISON_EPS), "polar form is not unit length");
            Assertions.assertTrue(qP.getW() >= 0, "scalar part is not positive");
        }
    }

    @Test
    final void testInverse() {
        final Quaternion q = Quaternion.of(1.5, 4, 2, -2.5);

        final Quaternion inverseQ = q.inverse();
        Assertions.assertEquals(1.5 / 28.5, inverseQ.getW());
        Assertions.assertEquals(-4.0 / 28.5, inverseQ.getX());
        Assertions.assertEquals(-2.0 / 28.5, inverseQ.getY());
        Assertions.assertEquals(2.5 / 28.5, inverseQ.getZ());

        final Quaternion product = Quaternion.multiply(inverseQ, q);
        Assertions.assertEquals(1, product.getW(), EPS);
        Assertions.assertEquals(0, product.getX(), EPS);
        Assertions.assertEquals(0, product.getY(), EPS);
        Assertions.assertEquals(0, product.getZ(), EPS);

        final Quaternion qNul = Quaternion.of(0, 0, 0, 0);
        try {
            final Quaternion inverseQNul = qNul.inverse();
            Assertions.fail("expecting ZeroException but got : " + inverseQNul);
        } catch (IllegalStateException ex) {
            // expected
        }
    }

    @Test
    void testInverse_zeroNorm() {
        Quaternion q = Quaternion.of(0, 0, 0, 0);
        Assertions.assertThrows(IllegalStateException.class,
                q::inverse
        );
    }

    @Test
    void testInverse_nanNorm() {
        Quaternion q = Quaternion.of(Double.NaN, 0, 0, 0);
        Assertions.assertThrows(IllegalStateException.class,
                q::inverse
        );
    }

    @Test
    void testInverse_positiveInfinityNorm() {
        Quaternion q = Quaternion.of(0, Double.POSITIVE_INFINITY, 0, 0);
        Assertions.assertThrows(IllegalStateException.class,
                q::inverse
        );
    }

    @Test
    void testInverse_negativeInfinityNorm() {
        Quaternion q = Quaternion.of(0, 0, Double.NEGATIVE_INFINITY, 0);
        Assertions.assertThrows(IllegalStateException.class,
                q::inverse
        );
    }

    /**
     * The square of the norm overflows or underflows, or is close to a limit for scaling.
     * The reference is computed with extended precision.
     */
    @ParameterizedTest
    @ValueSource(ints = {-1072, -1050, -1024, -1022, -1000, -600, -540, -537, -513, -512, -511, -510,
        -453, -452, -451, -450, -449, 509, 510, 511, 512, 600, 1000, 1020, 1021, 1022, 1023})
    void testInverseExtremeScale(int exp) {
        final double[][] values = {
            {1, 0, 0, 0},
            {0, 0, -1, 0},
            {1, -1, 1, 1},
            {1.5, 0.75, -1.25, 1},
            {-0x1.123456789abcdp0, 0x1.23456789abcdep-1, 0x1.fffffffffffffp0, 0x1.456789abcdef1p-3},
            {0x1.fffffffffffffp0, 0x1.fffffffffffffp0, -0x1.fffffffffffffp0, 0x1.fffffffffffffp0},
            {1, 0x1.23456789abcdep-60, -0x1.3456789abcdefp-300, 0x1.456789abcdef1p-560},
        };
        for (final double[] v : values) {
            final double[] a = Arrays.stream(v).map(c -> Math.scalb(c, exp)).toArray();
            assertInverse(a[0], a[1], a[2], a[3]);
        }
    }

    @ParameterizedTest
    @CsvSource({
        // Inverse overflows
        "4.9e-324, 0, 0, 0",
        "4.9e-324, -4.9e-324, 4.9e-324, 4.9e-324",
        "0, 0x1.0p-1024, 0, 0",
        "0, 0x1.0p-1024, 4.9e-324, 0",
        // Smallest value where the inverse is finite
        "0, 0x1.0000000000004p-1024, 0, 0",
        // Not all components of the inverse overflow
        "0x1.0p-1030, 0, -4.9e-324, 0",
        // Components are sub-normal, inverse is finite
        "0x1.0p-1024, 0x1.0p-1024, 0, 0",
        // Inverse is sub-normal
        "0, 0, 1.7976931348623157e308, 0",
        "1.7976931348623157e308, 1.7976931348623157e308, -1.7976931348623157e308, 1.7976931348623157e308",
        // Mixed magnitudes
        "1e200, 1e-200, 1, 1e100",
        "1e-200, 1e-320, 0, 1e-250",
        "1e160, 1e-300, 1e-5, 4.9e-324",
    })
    void testInverseSpecialCases(double w, double x, double y, double z) {
        assertInverse(w, x, y, z);
    }

    /**
     * Asserts the inverse using an extended precision reference. If the inverse can be
     * represented then the product with the original must be one.
     */
    private static void assertInverse(double w, double x, double y, double z) {
        final BigDecimal normSq = exactNormSq(w, x, y, z);
        // Rotate arguments to ensure code coverage in over/underflow detection
        assertInverse(w, x, y, z, normSq);
        assertInverse(x, y, z, w, normSq);
        assertInverse(y, z, w, x, normSq);
        assertInverse(z, w, x, y, normSq);
    }

    private static void assertInverse(double w, double x, double y, double z, BigDecimal normSq) {
        final double[] expected = Arrays.stream(new double[] {w, -x, -y, -z})
            .map(a -> new BigDecimal(a).divide(normSq, MathContext.DECIMAL128).doubleValue())
            .toArray();
        final Quaternion q = Quaternion.of(w, x, y, z);
        if (Arrays.stream(expected).anyMatch(Double::isInfinite)) {
            Assertions.assertThrows(IllegalStateException.class, q::inverse, q::toString);
            return;
        }
        final Quaternion inverse = q.inverse();
        final double[] actual = {inverse.getW(), inverse.getX(), inverse.getY(), inverse.getZ()};
        for (int i = 0; i < expected.length; i++) {
            Assertions.assertEquals(expected[i], actual[i], 3 * Math.ulp(expected[i]), q::toString);
        }
        Assertions.assertTrue(q.multiply(inverse).equals(Quaternion.ONE, 0x1.0p-50), q::toString);
        Assertions.assertTrue(inverse.multiply(q).equals(Quaternion.ONE, 0x1.0p-50), q::toString);
    }

    @ParameterizedTest
    @CsvSource({
        "1e200, NaN, 1e200, 0",
        "1e-200, 0, 0, NaN",
        "1e200, 0, 1e200, Infinity",
        "-Infinity, 1e-200, 0, 0",
        "Infinity, 0, NaN, 0",
        "-0.0, 0, -0.0, 0",
    })
    void testInverseNormalizeFail(double w, double x, double y, double z) {
        final Quaternion q = Quaternion.of(w, x, y, z);
        Assertions.assertThrows(IllegalStateException.class, q::inverse);
        Assertions.assertThrows(IllegalStateException.class, q::normalize);
    }

    @Test
    void testInverseNormalized() {
        final Quaternion invQ = Quaternion.of(-1.2, 3.4, -5.6, -7.8).normalize().inverse();
        final Quaternion q = invQ.inverse();
        final Quaternion result = q.multiply(invQ);
        Assertions.assertTrue(Quaternion.ONE.equals(result, EPS), result.toString());
    }

    @Test
    void testInversePositivePolarForm() {
        final Quaternion invQ = Quaternion.of(1.2, -3.4, 5.6, -7.8).positivePolarForm().inverse();
        final Quaternion q = invQ.inverse();
        final Quaternion result = q.multiply(invQ);
        Assertions.assertTrue(Quaternion.ONE.equals(result, EPS), result.toString());
    }

    @Test
    final void testMultiply() {
        final Quaternion q1 = Quaternion.of(1, 2, 3, 4);
        final Quaternion q2 = Quaternion.of(4, 3, 2, 1);
        final Quaternion actual = q1.multiply(q2);
        final double w = 1 * 4 - 2 * 3 - 3 * 2 - 4 * 1;
        final double x = 1 * 3 + 2 * 4 + 3 * 1 - 4 * 2;
        final double y = 1 * 2 - 2 * 1 + 3 * 4 + 4 * 3;
        final double z = 1 * 1 + 2 * 2 - 3 * 3 + 4 * 4;
        final Quaternion expected = Quaternion.of(w, x, y, z);
        assertEquals(actual, expected, EPS);
    }

    @Test
    final void testParseFromToString() {
        final Quaternion q = Quaternion.of(1.1, 2.2, 3.3, 4.4);
        Quaternion parsed = Quaternion.parse(q.toString());
        assertEquals(parsed, q, EPS);
    }

    @Test
    final void testParseSpecials() {
        Quaternion parsed = Quaternion.parse("[1e-5 Infinity NaN -0xa.cp0]");
        Assertions.assertEquals(1e-5, parsed.getW(), EPS);
        Assertions.assertTrue(Double.isInfinite(parsed.getX()));
        Assertions.assertTrue(Double.isNaN(parsed.getY()));
        Assertions.assertEquals(-0xa.cp0, parsed.getZ(), EPS);
    }

    @Test
    final void testParseMissingStart() {
        Assertions.assertThrows(IllegalArgumentException.class,
            () -> Quaternion.parse("1.0 2.0 3.0 4.0]")
        );
    }

    @Test
    final void testParseMissingEnd() {
        Assertions.assertThrows(IllegalArgumentException.class,
            () -> Quaternion.parse("[1.0 2.0 3.0 4.0")
        );
    }

    @Test
    final void testParseMissingPart() {
        Assertions.assertThrows(IllegalArgumentException.class,
            () -> Quaternion.parse("[1.0 2.0 3.0 ]")
        );
    }

    @Test
    final void testParseInvalidScalar() {
        Assertions.assertThrows(IllegalArgumentException.class,
            () -> Quaternion.parse("[1.x 2.0 3.0 4.0]")
        );
    }

    @Test
    final void testParseInvalidI() {
        Assertions.assertThrows(IllegalArgumentException.class,
            () -> Quaternion.parse("[1.0 2.0x 3.0 4.0]")
        );
    }

    @Test
    final void testParseInvalidJ() {
        Assertions.assertThrows(IllegalArgumentException.class,
            () -> Quaternion.parse("[1.0 2.0 3.0x 4.0]")
        );
    }

    @Test
    final void testParseInvalidK() {
        Assertions.assertThrows(IllegalArgumentException.class,
            () -> Quaternion.parse("[1.0 2.0 3.0 4.0x]")
        );
    }

    @Test
    final void testToString() {
        final Quaternion q = Quaternion.of(1, 2, 3, 4);
        Assertions.assertEquals("[1.0 2.0 3.0 4.0]", q.toString());
    }

    /**
     * Assert that two quaternions are equal within tolerance
     * @param actual
     * @param expected
     * @param tolerance
     */
    private void assertEquals(Quaternion actual, Quaternion expected, double tolerance) {
        Assertions.assertTrue(actual.equals(expected, tolerance), "expecting " + expected + " but got " + actual);
    }

}
