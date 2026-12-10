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
package org.apache.commons.numbers.examples.jmh.fraction;

import java.math.BigInteger;
import java.util.concurrent.TimeUnit;
import java.util.function.BinaryOperator;
import java.util.function.UnaryOperator;
import org.apache.commons.numbers.fraction.BigFraction;
import org.apache.commons.numbers.fraction.Fraction;
import org.apache.commons.rng.UniformRandomProvider;
import org.apache.commons.rng.simple.RandomSource;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OperationsPerInvocation;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.infra.Blackhole;

/**
 * Executes a benchmark of the arithmetic operations of {@link Fraction} and {@link BigFraction}.
 *
 * <p>The benchmark uses only the public API so it can be run against different releases.
 * Each invocation applies the operation to an array of fractions; the score is the time
 * per operation.
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@State(Scope.Benchmark)
@Fork(value = 1, jvmArgs = {"-server", "-Xms512M", "-Xmx512M"})
@OperationsPerInvocation(RationalFractionPerformance.SIZE)
public class RationalFractionPerformance {
    /** The number of fractions. */
    static final int SIZE = 1000;

    /**
     * Contains the {@link Fraction} data.
     */
    @State(Scope.Benchmark)
    public static class FractionData {
        /**
         * The maximum number of bits in the magnitude of the numerator and denominator.
         * The limit of 14 ensures the products in the operations do not overflow.
         */
        @Param({"6", "14"})
        private int bits;

        /** The random seed. */
        @Param({"12345"})
        private long seed;

        /** The fractions. */
        private Fraction[] values;

        /**
         * Gets the fractions.
         *
         * @return the fractions
         */
        public Fraction[] getValues() {
            return values;
        }

        /**
         * Create the fractions.
         */
        @Setup
        public void setup() {
            final UniformRandomProvider rng = RandomSource.XO_RO_SHI_RO_128_PP.create(seed);
            values = new Fraction[SIZE];
            for (int i = 0; i < SIZE; i++) {
                values[i] = Fraction.of(nextNonZero(rng, bits), nextNonZero(rng, bits));
            }
        }

        /**
         * Create a non-zero value with a magnitude of at most the specified number of bits.
         *
         * @param rng Source of randomness.
         * @param bits Number of bits.
         * @return the value
         */
        private static int nextNonZero(UniformRandomProvider rng, int bits) {
            final int v = rng.nextInt(1, 1 << bits);
            return rng.nextBoolean() ? v : -v;
        }
    }

    /**
     * Contains the {@link BigFraction} data.
     */
    @State(Scope.Benchmark)
    public static class BigFractionData {
        /** The number of bits in the numerator and denominator. */
        @Param({"32", "128", "1024"})
        private int bits;

        /** The random seed. */
        @Param({"12345"})
        private long seed;

        /** The fractions. */
        private BigFraction[] values;

        /**
         * Gets the fractions.
         *
         * @return the fractions
         */
        public BigFraction[] getValues() {
            return values;
        }

        /**
         * Create the fractions.
         */
        @Setup
        public void setup() {
            final UniformRandomProvider rng = RandomSource.XO_RO_SHI_RO_128_PP.create(seed);
            values = new BigFraction[SIZE];
            for (int i = 0; i < SIZE; i++) {
                values[i] = BigFraction.of(nextNonZero(rng, bits), nextNonZero(rng, bits));
            }
        }

        /**
         * Create a non-zero value with the specified number of bits.
         *
         * @param rng Source of randomness.
         * @param bits Number of bits.
         * @return the value
         */
        private static BigInteger nextNonZero(UniformRandomProvider rng, int bits) {
            final byte[] bytes = new byte[(bits + 7) / 8];
            rng.nextBytes(bytes);
            // Set the top bit so the value has the specified number of bits
            final BigInteger v = new BigInteger(1, bytes).setBit(bits - 1);
            return rng.nextBoolean() ? v : v.negate();
        }
    }

    /**
     * Apply the operator to each consecutive pair of values.
     *
     * @param <T> the type of the values
     * @param values Values.
     * @param op Operator.
     * @param bh Data sink.
     */
    private static <T> void apply(T[] values, BinaryOperator<T> op, Blackhole bh) {
        T x = values[values.length - 1];
        for (final T y : values) {
            bh.consume(op.apply(x, y));
            x = y;
        }
    }

    /**
     * Apply the operator to each value.
     *
     * @param <T> the type of the values
     * @param values Values.
     * @param op Operator.
     * @param bh Data sink.
     */
    private static <T> void apply(T[] values, UnaryOperator<T> op, Blackhole bh) {
        for (final T x : values) {
            bh.consume(op.apply(x));
        }
    }

    /**
     * Benchmark {@link Fraction#add(Fraction)}.
     *
     * @param data Data.
     * @param bh Data sink.
     */
    @Benchmark
    public void fractionAdd(FractionData data, Blackhole bh) {
        apply(data.getValues(), Fraction::add, bh);
    }

    /**
     * Benchmark {@link Fraction#multiply(Fraction)}.
     *
     * @param data Data.
     * @param bh Data sink.
     */
    @Benchmark
    public void fractionMultiply(FractionData data, Blackhole bh) {
        apply(data.getValues(), Fraction::multiply, bh);
    }

    /**
     * Benchmark {@link Fraction#divide(Fraction)}.
     *
     * @param data Data.
     * @param bh Data sink.
     */
    @Benchmark
    public void fractionDivide(FractionData data, Blackhole bh) {
        apply(data.getValues(), Fraction::divide, bh);
    }

    /**
     * Benchmark {@link Fraction#pow(int)} with an exponent of 2.
     *
     * @param data Data.
     * @param bh Data sink.
     */
    @Benchmark
    public void fractionPow(FractionData data, Blackhole bh) {
        apply(data.getValues(), (UnaryOperator<Fraction>) x -> x.pow(2), bh);
    }

    /**
     * Benchmark {@link Fraction#reciprocal()}.
     *
     * @param data Data.
     * @param bh Data sink.
     */
    @Benchmark
    public void fractionReciprocal(FractionData data, Blackhole bh) {
        apply(data.getValues(), (UnaryOperator<Fraction>) Fraction::reciprocal, bh);
    }

    /**
     * Benchmark {@link BigFraction#add(BigFraction)}.
     *
     * @param data Data.
     * @param bh Data sink.
     */
    @Benchmark
    public void bigFractionAdd(BigFractionData data, Blackhole bh) {
        apply(data.getValues(), BigFraction::add, bh);
    }

    /**
     * Benchmark {@link BigFraction#multiply(BigFraction)}.
     *
     * @param data Data.
     * @param bh Data sink.
     */
    @Benchmark
    public void bigFractionMultiply(BigFractionData data, Blackhole bh) {
        apply(data.getValues(), BigFraction::multiply, bh);
    }

    /**
     * Benchmark {@link BigFraction#divide(BigFraction)}.
     *
     * @param data Data.
     * @param bh Data sink.
     */
    @Benchmark
    public void bigFractionDivide(BigFractionData data, Blackhole bh) {
        apply(data.getValues(), BigFraction::divide, bh);
    }

    /**
     * Benchmark {@link BigFraction#pow(int)} with an exponent of 3.
     *
     * @param data Data.
     * @param bh Data sink.
     */
    @Benchmark
    public void bigFractionPow(BigFractionData data, Blackhole bh) {
        apply(data.getValues(), (UnaryOperator<BigFraction>) x -> x.pow(3), bh);
    }

    /**
     * Benchmark {@link BigFraction#reciprocal()}.
     *
     * @param data Data.
     * @param bh Data sink.
     */
    @Benchmark
    public void bigFractionReciprocal(BigFractionData data, Blackhole bh) {
        apply(data.getValues(), (UnaryOperator<BigFraction>) BigFraction::reciprocal, bh);
    }
}
