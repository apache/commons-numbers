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

package org.apache.commons.numbers.examples.jmh.complex;

import org.apache.commons.math3.util.FastMath;
import org.apache.commons.numbers.core.Precision;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.infra.Blackhole;
import java.util.Arrays;
import java.util.SplittableRandom;
import java.util.concurrent.TimeUnit;
import java.util.function.DoubleUnaryOperator;
import java.util.function.Supplier;

/**
 * Executes a benchmark to estimate the speed of sin/cos operations.
 * This compares the Math implementation to FastMath.
 *
 * <p>FastMath maps the argument to a quadrant and a remainder in [0, pi/2).
 * The JDK reference implementation (fdlibm) evaluates a kernel on {@code |x| <= pi/4}
 * and maps larger arguments to [-pi/4, pi/4]. The benchmark data is created
 * with the magnitude in a range to separate the cost of the evaluation on the reduced
 * domain from the cost of the argument reduction. The data order can be
 * changed to measure the effect of branch prediction on the sign and the reduced
 * quadrant of the argument.
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 1, timeUnit = TimeUnit.SECONDS)
@State(Scope.Benchmark)
@Fork(value = 1, jvmArgs = {"-server", "-Xms512M", "-Xmx512M"})
public class SinCosPerformance {
    /**
     * An array of edge numbers that will produce edge case results from sin/cos functions:
     * {@code +/-inf, +/-0, nan}.
     */
    private static final double[] EDGE_NUMBERS = {
        Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 0.0, -0.0, Double.NaN};

    /**
     * Contains an array of numbers.
     */
    @State(Scope.Benchmark)
    public static class Numbers {
        /**
         * The size of the data.
         */
        @Param({"1000"})
        private int size;

        /**
         * The range of the magnitude {@code |x|} as "lower:upper"; or {@code edge} for
         * the edge numbers {@code +/-inf, +/-0, nan}.
         * Bounds can use the named values {@code pi}, {@code pi/2} and {@code pi/4}.
         *
         * <p>Note: The double representations of pi, pi/2 and pi/4 are below the exact
         * values. The upper bound is exclusive. A range with an upper bound of pi/4 creates
         * values less than the exact pi/4.
         */
        @Param({"0:pi/4", "pi/4:pi/2", "0:pi", "0:100", "0:1e8"})
        private String range;

        /**
         * The data order.
         * <ul>
         * <li>{@code signed}: random sign and random order.
         * <li>{@code positive}: positive values in random order.
         * <li>{@code sorted}: positive values in ascending order.
         * </ul>
         */
        @Param({"signed", "positive", "sorted"})
        private String order;

        /** Seed for the random data. */
        @Param({"12345"})
        private long seed;

        /** The numbers. */
        private double[] numbers;

        /**
         * Gets the numbers.
         *
         * @return the numbers
         */
        public double[] getNumbers() {
            return numbers;
        }

        /**
         * Create the numbers.
         */
        @Setup
        public void setup() {
            final SplittableRandom rng = new SplittableRandom(seed);
            if ("edge".equals(range)) {
                numbers = rng.ints(size, 0, EDGE_NUMBERS.length).mapToDouble(i -> EDGE_NUMBERS[i]).toArray();
            } else {
                final String[] parts = range.split(":");
                if (parts.length != 2) {
                    throw new IllegalStateException("Unknown range: " + range);
                }
                numbers = rng.doubles(size, parseBound(parts[0]), parseBound(parts[1])).toArray();
            }
            if ("signed".equals(order)) {
                for (int i = 0; i < numbers.length; i++) {
                    if (rng.nextBoolean()) {
                        numbers[i] = -numbers[i];
                    }
                }
            } else if ("sorted".equals(order)) {
                Arrays.sort(numbers);
            } else if (!"positive".equals(order)) {
                throw new IllegalStateException("Unknown order: " + order);
            }
            // Verify functions
            for (final double x : numbers) {
                assertEquals(Math.sin(x), FastMath.sin(x), 1, () -> "sin " + x);
                assertEquals(Math.cos(x), FastMath.cos(x), 1, () -> "cos " + x);
            }
        }

        /**
         * Parse the bound of a range.
         *
         * @param s Bound.
         * @return the bound
         */
        private static double parseBound(String s) {
            if ("pi".equals(s)) {
                return Math.PI;
            } else if ("pi/2".equals(s)) {
                return Math.PI / 2;
            } else if ("pi/4".equals(s)) {
                return Math.PI / 4;
            }
            return Double.parseDouble(s);
        }
    }

    /**
     * Assert the values are equal to the given ulps, else throw an AssertionError.
     *
     * @param x the x
     * @param y the y
     * @param maxUlps the max ulps for equality
     * @param msg the message upon failure
     */
    static void assertEquals(double x, double y, int maxUlps, Supplier<String> msg) {
        if (!Precision.equalsIncludingNaN(x, y, maxUlps)) {
            throw new AssertionError(msg.get() + ": " + x + " != " + y);
        }
    }

    /**
     * Apply the function to all the numbers.
     *
     * @param numbers Numbers.
     * @param fun Function.
     * @param bh Data sink.
     */
    private static void apply(double[] numbers, DoubleUnaryOperator fun, Blackhole bh) {
        for (int i = 0; i < numbers.length; i++) {
            bh.consume(fun.applyAsDouble(numbers[i]));
        }
    }

    /**
     * Identity function. This can be used to measure overhead of copy array creation.
     *
     * @param z Complex number.
     * @return the number
     */
    private static double identity(double z) {
        return z;
    }

    // Benchmark methods.
    //
    // Benchmarks use function references to perform different operations on the numbers.
    // Tests show that explicit programming of the same benchmarks run in the same time.

    /**
     * Baseline the JMH overhead for all the benchmarks that create numbers. All other
     * methods are expected to be slower than this.
     *
     * @param numbers Numbers.
     * @param bh Data sink.
     */
    @Benchmark
    public void baselineIdentity(Numbers numbers, Blackhole bh) {
        apply(numbers.getNumbers(), SinCosPerformance::identity, bh);
    }

    /**
     * Benchmark {@link Math#sin(double)}.
     *
     * @param numbers Numbers.
     * @param bh Data sink.
     */
    @Benchmark
    public void mathSin(Numbers numbers, Blackhole bh) {
        apply(numbers.getNumbers(), Math::sin, bh);
    }

    /**
     * Benchmark {@link Math#cos(double)}.
     *
     * @param numbers Numbers.
     * @param bh Data sink.
     */
    @Benchmark
    public void mathCos(Numbers numbers, Blackhole bh) {
        apply(numbers.getNumbers(), Math::cos, bh);
    }

    /**
     * Benchmark {@link FastMath#sin(double)}.
     *
     * @param numbers Numbers.
     * @param bh Data sink.
     */
    @Benchmark
    public void fastMathSin(Numbers numbers, Blackhole bh) {
        apply(numbers.getNumbers(), FastMath::sin, bh);
    }

    /**
     * Benchmark {@link FastMath#cos(double)}.
     *
     * @param numbers Numbers.
     * @param bh Data sink.
     */
    @Benchmark
    public void fastMathCos(Numbers numbers, Blackhole bh) {
        apply(numbers.getNumbers(), FastMath::cos, bh);
    }
}
