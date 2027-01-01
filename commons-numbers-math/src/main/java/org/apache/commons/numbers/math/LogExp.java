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
 * Computes the logarithm, exponential, power and inverse hyperbolic functions for {@link StandardMath}.
 *
 * <p>The functions share the tables and extended precision kernels for the logarithm and exponential.
 */
final class LogExp {
    /** Mask for the high 27 significant bits of a double. */
    private static final long HIGH27 = 0xffff_ffff_fc00_0000L;
    /** Bound for the inverse hyperbolic functions: below this asinh(x) and atanh(x) are x correctly rounded. */
    private static final double HYPERBOLIC_TINY = 0x1.0p-28;
    /** Bound for the polynomials of asinh and atanh. */
    private static final double HYPERBOLIC_SMALL = 0.125;
    /** Bound for the series of acosh; x - 1 = 2 HYPERBOLIC_SMALL^2 so the polynomial of asinh can be used. */
    private static final double ACOSH_SMALL = 1.03125;
    /** Bound for the use of {@code log(2x) + 1/(4x^2)} (asinh) or {@code log(2x) - 1/(4x^2)} (acosh). */
    private static final double HYPERBOLIC_LARGE = 0x1.0p25;
    /** ln(2) to 42 bits: {@code k * LN2_HI} is exact for {@code |k| < 2^11} and a multiple of 2^-42. */
    private static final double LN2_HI = 0x1.62e42fefa38p-1;
    /** ln(2) - LN2_HI. */
    private static final double LN2_LO = 0x1.ef35793c7673p-45;
    /**
     * Offset of the bits of the argument of the logarithm {@code w = 2^k z}: the high bits of
     * {@code bits(w) - LOG_OFFSET} are {@code k} and the next 8 bits are the table index.
     * {@code z} is in about [0.69, 1.38) and 1.0 is at the centre of an interval.
     */
    private static final long LOG_OFFSET = 0x3fe5f80000000000L;
    /**
     * Table for the logarithm: {@code c = 2 / (z0 + z1)} rounded to 26 bits, where {@code z0} and {@code z1} are
     * the first and last {@code double} in the interval of {@code z}; {@code c = 1} for the interval that contains 1.
     * The reduced argument {@code r = z c - 1} is in [-2^-9.006, 2^-9].
     */
    private static final double[] LOG_C = {
        0x1.745d178000000p+0, 0x1.734f0c8000000p+0, 0x1.7242880000000p+0, 0x1.7137870000000p+0,
        0x1.702e060000000p+0, 0x1.6f26018000000p+0, 0x1.6e1f768000000p+0, 0x1.6d1a628000000p+0,
        0x1.6c16c18000000p+0, 0x1.6b14908000000p+0, 0x1.6a13cd0000000p+0, 0x1.6914738000000p+0,
        0x1.6816818000000p+0, 0x1.6719f38000000p+0, 0x1.661ec68000000p+0, 0x1.6524f88000000p+0,
        0x1.642c858000000p+0, 0x1.63356b8000000p+0, 0x1.623fa78000000p+0, 0x1.614b368000000p+0,
        0x1.6058160000000p+0, 0x1.5f66438000000p+0, 0x1.5e75bb8000000p+0, 0x1.5d867c0000000p+0,
        0x1.5c98828000000p+0, 0x1.5babcc8000000p+0, 0x1.5ac0568000000p+0, 0x1.59d61f0000000p+0,
        0x1.58ed230000000p+0, 0x1.5805600000000p+0, 0x1.571ed40000000p+0, 0x1.56397b8000000p+0,
        0x1.5555558000000p+0, 0x1.54725e8000000p+0, 0x1.5390948000000p+0, 0x1.52aff58000000p+0,
        0x1.51d07e8000000p+0, 0x1.50f22e0000000p+0, 0x1.5015018000000p+0, 0x1.4f38f60000000p+0,
        0x1.4e5e0a8000000p+0, 0x1.4d843c0000000p+0, 0x1.4cab888000000p+0, 0x1.4bd3ee0000000p+0,
        0x1.4afd6a0000000p+0, 0x1.4a27fb0000000p+0, 0x1.49539e0000000p+0, 0x1.4880520000000p+0,
        0x1.47ae148000000p+0, 0x1.46dce38000000p+0, 0x1.460cbc8000000p+0, 0x1.453d9e0000000p+0,
        0x1.446f868000000p+0, 0x1.43a2730000000p+0, 0x1.42d6628000000p+0, 0x1.420b528000000p+0,
        0x1.4141418000000p+0, 0x1.40782d0000000p+0, 0x1.3fb0140000000p+0, 0x1.3ee8f40000000p+0,
        0x1.3e22cc0000000p+0, 0x1.3d5d990000000p+0, 0x1.3c995a8000000p+0, 0x1.3bd60d8000000p+0,
        0x1.3b13b10000000p+0, 0x1.3a52438000000p+0, 0x1.3991c30000000p+0, 0x1.38d22d0000000p+0,
        0x1.3813810000000p+0, 0x1.3755bd0000000p+0, 0x1.3698df0000000p+0, 0x1.35dce60000000p+0,
        0x1.3521cf8000000p+0, 0x1.34679b0000000p+0, 0x1.33ae458000000p+0, 0x1.32f5cf0000000p+0,
        0x1.323e348000000p+0, 0x1.3187758000000p+0, 0x1.30d1900000000p+0, 0x1.301c828000000p+0,
        0x1.2f684c0000000p+0, 0x1.2eb4ea0000000p+0, 0x1.2e025c0000000p+0, 0x1.2d50a00000000p+0,
        0x1.2c9fb50000000p+0, 0x1.2bef990000000p+0, 0x1.2b404b0000000p+0, 0x1.2a91c90000000p+0,
        0x1.29e4128000000p+0, 0x1.2937258000000p+0, 0x1.288b010000000p+0, 0x1.27dfa38000000p+0,
        0x1.27350b8000000p+0, 0x1.268b380000000p+0, 0x1.25e2270000000p+0, 0x1.2539d80000000p+0,
        0x1.2492490000000p+0, 0x1.23eb798000000p+0, 0x1.2345678000000p+0, 0x1.22a0120000000p+0,
        0x1.21fb780000000p+0, 0x1.2157980000000p+0, 0x1.20b4710000000p+0, 0x1.2012010000000p+0,
        0x1.1f70480000000p+0, 0x1.1ecf440000000p+0, 0x1.1e2ef38000000p+0, 0x1.1d8f568000000p+0,
        0x1.1cf06b0000000p+0, 0x1.1c52300000000p+0, 0x1.1bb4a40000000p+0, 0x1.1b17c68000000p+0,
        0x1.1a7b960000000p+0, 0x1.19e0118000000p+0, 0x1.1945380000000p+0, 0x1.18ab080000000p+0,
        0x1.1811810000000p+0, 0x1.1778a18000000p+0, 0x1.16e0688000000p+0, 0x1.1648d50000000p+0,
        0x1.15b1e60000000p+0, 0x1.151b9a0000000p+0, 0x1.1485f10000000p+0, 0x1.13f0e90000000p+0,
        0x1.135c810000000p+0, 0x1.12c8b88000000p+0, 0x1.12358e8000000p+0, 0x1.11a3018000000p+0,
        0x1.1111110000000p+0, 0x1.107fbc0000000p+0, 0x1.0fef010000000p+0, 0x1.0f5edf8000000p+0,
        0x1.0ecf568000000p+0, 0x1.0e40658000000p+0, 0x1.0db20a8000000p+0, 0x1.0d24458000000p+0,
        0x1.0c97150000000p+0, 0x1.0c0a788000000p+0, 0x1.0b7e6f0000000p+0, 0x1.0af2f70000000p+0,
        0x1.0a68108000000p+0, 0x1.09ddba8000000p+0, 0x1.0953f38000000p+0, 0x1.08cabb0000000p+0,
        0x1.0842108000000p+0, 0x1.07b9f28000000p+0, 0x1.0732608000000p+0, 0x1.06ab5a0000000p+0,
        0x1.0624dd0000000p+0, 0x1.059eea0000000p+0, 0x1.05197f8000000p+0, 0x1.04949d0000000p+0,
        0x1.0410410000000p+0, 0x1.038c6b8000000p+0, 0x1.03091b8000000p+0, 0x1.0286500000000p+0,
        0x1.0204080000000p+0, 0x1.0182438000000p+0, 0x1.0101010000000p+0, 0x1.0080400000000p+0,
        0x1.0000000000000p+0, 0x1.fe01fe0000000p-1, 0x1.fc07f00000000p-1, 0x1.fa11ca8000000p-1,
        0x1.f81f820000000p-1, 0x1.f6310b0000000p-1, 0x1.f4465a0000000p-1, 0x1.f25f648000000p-1,
        0x1.f07c1f0000000p-1, 0x1.ee9c7f8000000p-1, 0x1.ecc07b0000000p-1, 0x1.eae8078000000p-1,
        0x1.e9131a8000000p-1, 0x1.e741aa8000000p-1, 0x1.e573ac8000000p-1, 0x1.e3a9178000000p-1,
        0x1.e1e1e20000000p-1, 0x1.e01e020000000p-1, 0x1.de5d6e0000000p-1, 0x1.dca01e0000000p-1,
        0x1.dae6078000000p-1, 0x1.d92f220000000p-1, 0x1.d77b658000000p-1, 0x1.d5cac80000000p-1,
        0x1.d41d420000000p-1, 0x1.d272ca0000000p-1, 0x1.d0cb590000000p-1, 0x1.cf26e60000000p-1,
        0x1.cd85688000000p-1, 0x1.cbe6d98000000p-1, 0x1.ca4b308000000p-1, 0x1.c8b2658000000p-1,
        0x1.c71c720000000p-1, 0x1.c5894d0000000p-1, 0x1.c3f8f00000000p-1, 0x1.c26b538000000p-1,
        0x1.c0e0700000000p-1, 0x1.bf583f0000000p-1, 0x1.bdd2b88000000p-1, 0x1.bc4fd68000000p-1,
        0x1.bacf918000000p-1, 0x1.b951e28000000p-1, 0x1.b7d6c40000000p-1, 0x1.b65e2e0000000p-1,
        0x1.b4e81b8000000p-1, 0x1.b374848000000p-1, 0x1.b203640000000p-1, 0x1.b094b30000000p-1,
        0x1.af286c0000000p-1, 0x1.adbe880000000p-1, 0x1.ac57018000000p-1, 0x1.aaf1d30000000p-1,
        0x1.a98ef60000000p-1, 0x1.a82e650000000p-1, 0x1.a6d01a8000000p-1, 0x1.a574108000000p-1,
        0x1.a41a418000000p-1, 0x1.a2c2a88000000p-1, 0x1.a16d3f8000000p-1, 0x1.a01a018000000p-1,
        0x1.9ec8e98000000p-1, 0x1.9d79f18000000p-1, 0x1.9c2d150000000p-1, 0x1.9ae24e8000000p-1,
        0x1.9999998000000p-1, 0x1.9852f10000000p-1, 0x1.970e4f8000000p-1, 0x1.95cbb08000000p-1,
        0x1.948b100000000p-1, 0x1.934c680000000p-1, 0x1.920fb48000000p-1, 0x1.90d4f10000000p-1,
        0x1.8f9c190000000p-1, 0x1.8e65278000000p-1, 0x1.8d30190000000p-1, 0x1.8bfce80000000p-1,
        0x1.8acb910000000p-1, 0x1.899c0f8000000p-1, 0x1.886e5f0000000p-1, 0x1.87427c0000000p-1,
        0x1.8618618000000p-1, 0x1.84f00c0000000p-1, 0x1.83c9778000000p-1, 0x1.82a4a00000000p-1,
        0x1.8181818000000p-1, 0x1.8060180000000p-1, 0x1.7f40600000000p-1, 0x1.7e22550000000p-1,
        0x1.7d05f40000000p-1, 0x1.7beb390000000p-1, 0x1.7ad2208000000p-1, 0x1.79baa68000000p-1,
        0x1.78a4c80000000p-1, 0x1.7790810000000p-1, 0x1.767dce8000000p-1, 0x1.756cac0000000p-1,
    };
    /** Table for the logarithm: high part of {@code -log(c)}, a multiple of 2^-42. */
    private static final double[] LOG_T_HI = {
        -0x1.7fafa45d81000p-2, -0x1.7cc7f85447000p-2, -0x1.79e266a7d0000p-2, -0x1.76feed2347000p-2,
        -0x1.741d881c68000p-2, -0x1.713e33d36a000p-2, -0x1.6e60edd8f2000p-2, -0x1.6b85b512fa000p-2,
        -0x1.68ac8421c7000p-2, -0x1.65d5585dce000p-2, -0x1.63003077ab000p-2, -0x1.602d083c09000p-2,
        -0x1.5d5bde3996000p-2, -0x1.5a8cae16ee000p-2, -0x1.57bf74d28d000p-2, -0x1.54f43236be000p-2,
        -0x1.522ae0438a000p-2, -0x1.4f637ea2aa000p-2, -0x1.4c9e0a0f73000p-2, -0x1.49da7f32cc000p-2,
        -0x1.4718dc171c000p-2, -0x1.44591eb83a000p-2, -0x1.419b42175f000p-2, -0x1.3edf458417000p-2,
        -0x1.3c2526cb33000p-2, -0x1.396ce3aabc000p-2, -0x1.36b676dde1000p-2, -0x1.3401e0f4ed000p-2,
        -0x1.314f1e0536000p-2, -0x1.2e9e2b8e12000p-2, -0x1.2bef087dc9000p-2, -0x1.2941af3a87000p-2,
        -0x1.269621934e000p-2, -0x1.23ec59ceec000p-2, -0x1.214456a2ec000p-2, -0x1.1e9e16b98a000p-2,
        -0x1.1bf995a9a7000p-2, -0x1.1956d385bc000p-2, -0x1.16b5cd4cd0000p-2, -0x1.14167e6767000p-2,
        -0x1.1178e84a7e000p-2, -0x1.0edd064378000p-2, -0x1.0c42d6a016000p-2, -0x1.09aa57a26c000p-2,
        -0x1.071385f4d6000p-2, -0x1.047e614be8000p-2, -0x1.01eae4aa6c000p-2, -0x1.feb22276a0000p-3,
        -0x1.f991c6eb3c000p-3, -0x1.f474b2a2e0000p-3, -0x1.ef5ade51d0000p-3, -0x1.ea4448d84a000p-3,
        -0x1.e530f10672000p-3, -0x1.e020cc1e36000p-3, -0x1.db13dbe948000p-3, -0x1.d60a189f04000p-3,
        -0x1.d10380b656000p-3, -0x1.cc000c31b4000p-3, -0x1.c6ffbc8f00000p-3, -0x1.c20289a180000p-3,
        -0x1.bd0874c3be000p-3, -0x1.b811725f82000p-3, -0x1.b31d86e1bc000p-3, -0x1.ae2ca68072000p-3,
        -0x1.a93ed248ae000p-3, -0x1.a45407fc6a000p-3, -0x1.9f6c42088a000p-3, -0x1.9a87777aba000p-3,
        -0x1.95a5ac5f70000p-3, -0x1.90c6dae3cc000p-3, -0x1.8beafd1b90000p-3, -0x1.8712139d0e000p-3,
        -0x1.823c15051a000p-3, -0x1.7d690516f6000p-3, -0x1.7898d6f044000p-3, -0x1.73cb9188fe000p-3,
        -0x1.6f0127cf56000p-3, -0x1.6a399d49be000p-3, -0x1.6574eb68c2000p-3, -0x1.60b30ee10a000p-3,
        -0x1.5bf407b544000p-3, -0x1.5737cbb818000p-3, -0x1.527e5e2a1c000p-3, -0x1.4dc7b817bc000p-3,
        -0x1.4913d9433c000p-3, -0x1.4462ba909c000p-3, -0x1.3fb45ba192000p-3, -0x1.3b08b53180000p-3,
        -0x1.365fca315a000p-3, -0x1.31b99339a4000p-3, -0x1.2d160fb068000p-3, -0x1.28753b7b1a000p-3,
        -0x1.23d7126c9c000p-3, -0x1.1f3b93bf26000p-3, -0x1.1aa2b7aa40000p-3, -0x1.160c80c4b2000p-3,
        -0x1.1178e7227e000p-3, -0x1.0ce7ed42cc000p-3, -0x1.08598b15e4000p-3, -0x1.03cdbf7d1e000p-3,
        -0x1.fe89129dbc000p-4, -0x1.f57bc79900000p-4, -0x1.ec739b60a0000p-4, -0x1.e3707d1b04000p-4,
        -0x1.da72783844000p-4, -0x1.d1797ba218000p-4, -0x1.c8857d33c4000p-4, -0x1.bf968825fc000p-4,
        -0x1.b6ac8afad4000p-4, -0x1.adc78265b0000p-4, -0x1.a4e763cb1c000p-4, -0x1.9c0c32e0d4000p-4,
        -0x1.9335e4d594000p-4, -0x1.8a6475f51c000p-4, -0x1.8197e27410000p-4, -0x1.78d01f23d8000p-4,
        -0x1.700d2f4eac000p-4, -0x1.674f078f64000p-4, -0x1.5e95a3b178000p-4, -0x1.55e0ff68e0000p-4,
        -0x1.4d31165208000p-4, -0x1.4485dc8dbc000p-4, -0x1.3bdf5c4d20000p-4, -0x1.333d821984000p-4,
        -0x1.2aa0492470000p-4, -0x1.2207b3fb84000p-4, -0x1.1973bdac64000p-4, -0x1.10e459b0b0000p-4,
        -0x1.08598a59e4000p-4, -0x1.ffa694dab8000p-5, -0x1.eea31a2068000p-5, -0x1.dda8a8ae80000p-5,
        -0x1.ccb7357dd8000p-5, -0x1.bbcec47e90000p-5, -0x1.aaef2bffb0000p-5, -0x1.9a187ebf40000p-5,
        -0x1.894aa1c9f8000p-5, -0x1.7885986b58000p-5, -0x1.67c9568d48000p-5, -0x1.5715c09040000p-5,
        -0x1.466ae8a2e0000p-5, -0x1.35c8c23210000p-5, -0x1.252f3108d0000p-5, -0x1.149e379008000p-5,
        -0x1.0415d81e78000p-5, -0x1.e72bebd140000p-6, -0x1.c63d25e150000p-6, -0x1.a55f624c60000p-6,
        -0x1.8492470c90000p-6, -0x1.63d615c690000p-6, -0x1.432a92f980000p-6, -0x1.228fc15ea0000p-6,
        -0x1.0205648930000p-6, -0x1.c3173c2c80000p-7, -0x1.8244a0f880000p-7, -0x1.4192bb9680000p-7,
        -0x1.01014f5880000p-7, -0x1.81213c0580000p-8, -0x1.0080549580000p-8, -0x1.003fd55d80000p-9,
        0x0.0p+0, 0x1.ff00ac2b00000p-9, 0x1.fe02b6b100000p-8, 0x1.7dc47e1820000p-7,
        0x1.fc0a890fc0000p-7, 0x1.3cea3d5470000p-6, 0x1.7b91acfd60000p-6, 0x1.b9fbfa8b00000p-6,
        0x1.f829b1e780000p-6, 0x1.1b0d98da40000p-5, 0x1.39e87ebfe8000p-5, 0x1.58a5bdd490000p-5,
        0x1.7745938330000p-5, 0x1.95c82e6490000p-5, 0x1.b42dd82198000p-5, 0x1.d276baa5b0000p-5,
        0x1.f0a30a0118000p-5, 0x1.0759824990000p-4, 0x1.1653710a38000p-4, 0x1.253f6120a0000p-4,
        0x1.341d78b1bc000p-4, 0x1.42edcd9a64000p-4, 0x1.51b0722860000p-4, 0x1.60658ad374000p-4,
        0x1.6f0d272e58000p-4, 0x1.7da76907b0000p-4, 0x1.8c345d1318000p-4, 0x1.9ab4225204000p-4,
        0x1.a926d434ac000p-4, 0x1.b78c819f10000p-4, 0x1.c5e5477dbc000p-4, 0x1.d4313f12cc000p-4,
        0x1.e27074e2b0000p-4, 0x1.f0a30c9918000p-4, 0x1.fec9141dc0000p-4, 0x1.06715182a6000p-3,
        0x1.0d77e8cd08000p-3, 0x1.147857da74000p-3, 0x1.1b72adc6f6000p-3, 0x1.2266f0daa6000p-3,
        0x1.29552e9200000p-3, 0x1.303d727448000p-3, 0x1.371fc161e8000p-3, 0x1.3dfc2c26cc000p-3,
        0x1.44d2b5e4b8000p-3, 0x1.4ba3700fa6000p-3, 0x1.526e5e5a1c000p-3, 0x1.59338e2582000p-3,
        0x1.5ff3060a7a000p-3, 0x1.66acd4072a000p-3, 0x1.6d60ff459e000p-3, 0x1.740f8f3004000p-3,
        0x1.7ab890410e000p-3, 0x1.815c0a7036000p-3, 0x1.87fa05f60c000p-3, 0x1.8e928dba86000p-3,
        0x1.9525aa7f46000p-3, 0x1.9bb362d5e0000p-3, 0x1.a23bc2722c000p-3, 0x1.a8bed06682000p-3,
        0x1.af3c94000c000p-3, 0x1.b5b519bafc000p-3, 0x1.bc2866ead8000p-3, 0x1.c2968612c2000p-3,
        0x1.c8ff7cf9aa000p-3, 0x1.cf63541c9c000p-3, 0x1.d5c216b8fc000p-3, 0x1.dc1bcb44be000p-3,
        0x1.e27075e2b0000p-3, 0x1.e8c0250aa6000p-3, 0x1.ef0add51c6000p-3, 0x1.f550a608b8000p-3,
        0x1.fb9186b5e4000p-3, 0x1.00e6c4d3d5000p-2, 0x1.040258d74d000p-2, 0x1.071b860cd6000p-2,
        0x1.0a324e0f39000p-2, 0x1.0d46b526ab000p-2, 0x1.1058bfb6e5000p-2, 0x1.13686fa13b000p-2,
        0x1.1675cacaba000p-2, 0x1.1980d34542000p-2, 0x1.1c898c889a000p-2, 0x1.1f8ffa248a000p-2,
        0x1.22941fc0f8000p-2, 0x1.2596011df7000p-2, 0x1.2895a0bde8000p-2, 0x1.2b9303e58a000p-2,
        0x1.2e8e2bee12000p-2, 0x1.31871cf344000p-2, 0x1.347dd9cf88000p-2, 0x1.377266ccfe000p-2,
        0x1.3a64c59694000p-2, 0x1.3d54faa21f000p-2, 0x1.404307c26a000p-2, 0x1.432ef2f84f000p-2,
    };
    /** Table for the logarithm: low part of {@code -log(c)}. */
    private static final double[] LOG_T_LO = {
        -0x1.46c979bf72820p-44, 0x1.7cb4dc00218d1p-44, 0x1.309e168817399p-44, -0x1.7463d49858d44p-46,
        0x1.13e435b1160bcp-44, -0x1.7b89e417e9ce5p-46, 0x1.a3a40c0f7b3efp-44, -0x1.fe55c7d373140p-45,
        0x1.7aff86c54869dp-44, -0x1.467b92db49950p-51, 0x1.db704e731b6cap-45, -0x1.eb81c56dec3a0p-46,
        0x1.a0fae08a432afp-47, 0x1.7d7c78af6f7aap-48, -0x1.fa8716e5ce002p-46, -0x1.a8174a091b004p-46,
        -0x1.ebde08164c2d9p-45, 0x1.fc16c5331250bp-44, 0x1.e210d5b0ad4aep-45, -0x1.07b30c5af4b96p-44,
        -0x1.06c10fb4c14b0p-44, 0x1.708a2d28e980bp-47, 0x1.ce3a6426de50ap-44, 0x1.f0a9e297faafcp-44,
        -0x1.82d8cb6053b7cp-46, 0x1.58a0496630fbep-47, -0x1.164f530f08ec4p-46, 0x1.17cce756e2c51p-44,
        0x1.8e29ed3213d48p-45, -0x1.42f0c128d1317p-45, -0x1.a956a4a50e2c9p-45, 0x1.2127d3f3104d4p-44,
        0x1.1b81f1051fb7ap-44, 0x1.6dc5890a2e084p-44, 0x1.caf4648b72a9ep-44, 0x1.82f32dbc8b0c8p-44,
        0x1.1aeedd75c58f8p-44, -0x1.7d24e3ad1a45cp-45, 0x1.23533242d356ep-44, -0x1.e09a3024d7322p-44,
        -0x1.1ef46ce2d093fp-44, -0x1.016a52d84528bp-47, -0x1.7181cd63cedecp-45, -0x1.b4efd61736304p-44,
        0x1.e763a4e912b2cp-44, -0x1.dba10cd39d0a2p-45, -0x1.a3fbafade06f0p-44, -0x1.f31a7de006adbp-45,
        0x1.90d0ccd7cc81fp-44, 0x1.bb26079defeaep-44, 0x1.a212565bb8e0cp-51, -0x1.5e6b1e372f262p-44,
        0x1.fddfc313f4d4dp-44, 0x1.52b48edb915bdp-45, -0x1.27ef0647542fap-44, 0x1.5d7b7b7c20197p-44,
        0x1.8718e75b1e0cep-47, 0x1.d6ec4dd57bcc9p-46, -0x1.ee130d3a69d58p-44, 0x1.93292e55ce120p-45,
        0x1.d520459536c0bp-45, -0x1.e8ccbbb9ca3a5p-46, -0x1.c7543362ade72p-44, -0x1.7a868e654f123p-44,
        0x1.87b4350574169p-45, -0x1.60a64401f711fp-44, 0x1.33cedcbcc928ap-44, -0x1.46d1c1efe50d2p-44,
        -0x1.7d118589d0985p-47, 0x1.93a45f7191b62p-46, 0x1.765f8aaee9299p-47, -0x1.328dec2f9af9fp-44,
        -0x1.e00139a619ca3p-46, 0x1.4c72557c247b6p-45, -0x1.8e29dc3db3c81p-44, 0x1.d68fc2cffd02fp-44,
        -0x1.575948d31cf4ep-44, 0x1.8f97fee6a180bp-44, 0x1.98c9d34f0f9b7p-44, 0x1.7170c91893b61p-44,
        0x1.27823eb67ed71p-46, -0x1.9b93b26b86e55p-44, 0x1.4e6138d4b4132p-44, -0x1.c75b60ae1d464p-47,
        0x1.540855580f196p-44, 0x1.84955c711a18dp-44, -0x1.193cb40cb3f17p-44, 0x1.ab11d1293777ap-44,
        0x1.fd4f2afb97ffep-44, -0x1.f046d9ba458c9p-44, -0x1.38a48cb7ff603p-47, -0x1.74927ed930207p-44,
        -0x1.00cc18fd3dd93p-46, 0x1.6066e9b067a88p-46, 0x1.1ac515de3b3d8p-44, -0x1.ec142a900b313p-45,
        -0x1.1eb78ce2cb29cp-45, -0x1.463e88bff5f12p-46, 0x1.7e625b00991c5p-45, -0x1.817f07169ba68p-44,
        -0x1.56514d82f752cp-44, -0x1.76a4c9ea8aff8p-46, -0x1.11ab7280d89c9p-44, -0x1.0f358a6762e74p-45,
        -0x1.a81401fa7c1dep-46, -0x1.35f51b5f061b0p-44, -0x1.63e5f8659a6fdp-45, -0x1.421027d8246bdp-45,
        -0x1.b199df50258f4p-44, 0x1.579d209c2345ap-44, 0x1.e42f6b9440873p-47, 0x1.ab7c0e6838668p-44,
        -0x1.3105c3abd3d2fp-45, -0x1.c274d679bbc86p-44, 0x1.c100460d200ecp-44, -0x1.6711794b0e70cp-47,
        -0x1.c004da99c3188p-49, -0x1.a7915449d2d6bp-44, -0x1.1cad1c1d16933p-44, -0x1.c1a2b0c53a76dp-47,
        0x1.53c2582f4d745p-48, -0x1.fa67a68d15f4bp-44, 0x1.19d752d1238d3p-44, 0x1.6fe5aa80fe639p-49,
        -0x1.7a3e9a8b1c3a9p-44, -0x1.49befb410a8cep-44, -0x1.566a434f931d0p-44, 0x1.7d09b704a4822p-44,
        0x1.7e7dd7009a581p-46, -0x1.2fd08983860dfp-45, -0x1.c3d67b606d42cp-44, 0x1.1b828f4da9467p-45,
        -0x1.95ef6ee08ea92p-44, 0x1.7caa8ac3063fap-46, -0x1.0fbd1f53bb295p-45, 0x1.0c3a196c4beb4p-44,
        -0x1.9a1928be97676p-44, 0x1.08eeb283b00edp-46, -0x1.da554027dd577p-44, 0x1.88abeffc4a71cp-44,
        0x1.c1bcc75be8111p-45, -0x1.834b056f9f605p-44, -0x1.83daaa021acc8p-45, 0x1.2bf21ba423060p-44,
        0x1.dddcff461c52bp-44, 0x1.8da1cd9777f20p-45, 0x1.546130030e0c8p-44, 0x1.dec419f2b5285p-45,
        0x1.aa8fe325b09afp-45, -0x1.7ab2f895961afp-47, -0x1.9812092863828p-47, -0x1.7051ce84befbep-45,
        -0x1.611ca7c8e8402p-44, 0x1.41f5204efb962p-44, -0x1.45138f2c5ff87p-44, -0x1.95f4755d3a613p-46,
        -0x1.bcda51998afb1p-44, -0x1.acf6c6297a2d9p-46, -0x1.166aecb31c67ap-45, 0x1.3bd10c7cc9b33p-44,
        0x0.0p+0, 0x1.0bc05a086b56ap-45, 0x1.9e43f0dda563ap-46, -0x1.eb0a0535d9c5fp-44,
        0x1.f207cf6d3a147p-50, -0x1.6a14a12d6bf1fp-44, -0x1.3b8f3b602b076p-44, -0x1.b980902e6bbd7p-44,
        0x1.980367c7e0a0fp-45, -0x1.3401c12e889b7p-44, 0x1.eb10d00ada46ep-44, -0x1.b296e05708e8fp-45,
        -0x1.17fbc6586803ep-44, -0x1.c12e887c61458p-45, -0x1.c81ea65d66d19p-46, 0x1.6a613e78a7909p-46,
        -0x1.d589e8336993cp-45, -0x1.b8e3f64b59fedp-44, -0x1.47356768ed653p-46, 0x1.4189d7b69873fp-44,
        0x1.1d0cf19837455p-44, 0x1.bc6a0ea7d0151p-46, 0x1.840ff478e4a46p-44, 0x1.0c3b9dee9c50dp-44,
        -0x1.4b3441b665813p-44, 0x1.2cee8c481006fp-44, 0x1.b21022cb42a3cp-44, -0x1.8a2072678cdf7p-45,
        0x1.5638d8bd22b8fp-44, -0x1.25e5a34398f2fp-44, 0x1.d10a7d85f7a6ep-46, -0x1.94277e913253bp-45,
        -0x1.a302c2af05591p-45, -0x1.d597163368d73p-44, -0x1.544d5d1ae60b1p-44, -0x1.a46e40cdc0701p-45,
        0x1.cb4cd2ee31f2cp-44, 0x1.564b19027ba7fp-46, 0x1.e81765811ab87p-45, -0x1.4d005284106a0p-45,
        -0x1.5b7a5f4474124p-44, -0x1.61963ce370eb6p-50, 0x1.ee93f9b2d8052p-44, 0x1.8abf362b930e7p-45,
        -0x1.7062f6135f743p-46, -0x1.433e5ebf200f8p-44, -0x1.790b237fc5223p-44, 0x1.0c3fab755ccf1p-48,
        -0x1.8566f183c169cp-44, 0x1.aa1c5bfc6c770p-44, -0x1.bc58637132f2bp-44, -0x1.0b66279018ac0p-44,
        -0x1.bdb8072534a2dp-45, -0x1.02a10d9201aedp-44, 0x1.2216260120101p-44, 0x1.a8165393d7295p-44,
        -0x1.296217d9f07b1p-44, -0x1.1f2a391ce1004p-45, -0x1.5396471dc9b13p-44, 0x1.e3248d721c3d7p-44,
        -0x1.8a9e33fed5211p-52, -0x1.4b71264011f70p-44, 0x1.9ac90739d1061p-44, -0x1.cfb574ee36985p-45,
        -0x1.7784f689f7989p-45, 0x1.7737bda07af0fp-45, -0x1.1ba917bca681bp-45, 0x1.8fdc3ee291b81p-44,
        -0x1.a322c2af02ae7p-44, -0x1.6804b80e8e72ap-45, -0x1.b25615c869ea7p-45, -0x1.3223f6091ec8fp-45,
        -0x1.d56eaab993d31p-47, 0x1.d38ef52e914bbp-50, 0x1.051009ef23164p-48, -0x1.bcb83a3e019fbp-44,
        0x1.c6c7e7ef400cep-47, 0x1.d2d593e40d644p-44, -0x1.4ab85017d525bp-44, -0x1.d3c4299d6a450p-44,
        0x1.83816731f55d9p-44, 0x1.b7dde7a364a5fp-45, -0x1.8127ac5c60cdbp-44, 0x1.7956c040cc921p-45,
        -0x1.a697675eb0962p-44, 0x1.8e7c4224ea3f8p-44, 0x1.a8f7ad24be946p-44, -0x1.6da4096bfa8b5p-45,
        -0x1.67a1e99b7212dp-45, 0x1.853fc14cf1371p-46, -0x1.558f394c57e56p-45, -0x1.e910ca4535b3bp-44,
        0x1.7a79cbcd73b26p-44, 0x1.c3eb5f9a39cdep-44, 0x1.f925150499ac3p-44, -0x1.fb037931707cfp-44,
    };
    /** Largest magnitude where every {@code long} is exactly represented as a double. */
    private static final long POW_EXACT = 1L << 53;
    /** Bits of 2^1023: bound for the argument of the logarithm kernel. */
    private static final long LOG_HIGH = Double.doubleToRawLongBits(0x1.0p1023);
    /** Bound for log1p to use log(x). The relative error of log(x) for log(1 + x) is below 2^-65. */
    private static final double LOG1P_LARGE = 0x1.0p60;
    /**
     * Bound for {@code |x|} in compoundn and log1p to use {@code x} as the reduced argument of the logarithm. This is
     * inside the range of the polynomial for the logarithm: [-2^-9.006, 2^-9].
     */
    private static final double COMPOUND_SMALL = 0x1.fcp-10;
    /** 1 / ln(2) to 26 bits. */
    private static final double INV_LN2_H = 0x1.7154768p+0;
    /** 1 / ln(2) - INV_LN2_H. */
    private static final double INV_LN2_L = -0x1.6a3e80f444178p-27;
    /** 1 / ln(10) to 26 bits. */
    private static final double INV_LN10_H = 0x1.bcb7b18p-2;
    /** 1 / ln(10) - INV_LN10_H. */
    private static final double INV_LN10_L = -0x1.6c8d78e6acaa4p-29;
    /** 1.5 * 2^52. The low bits of {@code x + EXP_SHIFT} are x rounded to an integer. */
    private static final double EXP_SHIFT = 0x1.8p52;
    /** Limit for the exponential: at this magnitude exp(x) is infinite or zero. */
    private static final double EXP_LIMIT = 746;
    /** 128 / ln(2). */
    private static final double EXP_INV = 0x1.71547652b82fep7;
    /** ln(2) / 128 to 35 bits: {@code k * EXP_L1} is exact for the exponential. */
    private static final double EXP_L1 = 0x1.62e42fefcp-8;
    /** ln(2) / 128 - EXP_L1. */
    private static final double EXP_L2 = -0x1.c610ca86c3899p-44;
    /** Bound for {@code |x|} to compute {@code exp(x)} with {@link #expReduced(double, int)}. */
    private static final double EXP_REDUCED = 708;
    /** Bound for {@code |x|} to compute {@code 10^x} with {@link #expReduced(double, int)}. */
    private static final double EXP10_REDUCED = 307;
    /** Bound for {@code |x|} to compute {@code 2^x} with {@link #expReduced(double, int)}. */
    private static final double EXP2_REDUCED = 1022;
    /** 128 / log10(2). */
    private static final double EXP10_INV = 0x1.a934f0979a371p+8;
    /** log10(2) / 128 to 34 bits: {@code k * EXP10_L1} is exact for the exponential. */
    private static final double EXP10_L1 = 0x1.3441350ap-9;
    /** log10(2) / 128 - EXP10_L1. */
    private static final double EXP10_L2 = -0x1.0c0219dc1da99p-46;
    /** Bound for {@code |y|} to compute {@code exp(y) - 1} with a polynomial, without a table. */
    private static final double EXPM1_SMALL = 0x1.0p-5;
    /** ln(2) to 26 bits. */
    private static final double LN2_H26 = 0x1.62e43p-1;
    /** ln(2) - LN2_H26. */
    private static final double LN2_L26 = -0x1.05c610ca86c39p-29;
    /** ln(10) to 26 bits. */
    private static final double LN10_H26 = 0x1.26bb1b8p+1;
    /** ln(10) - LN10_H26. */
    private static final double LN10_L26 = 0x1.daaa8ac16ea57p-26;
    /** High part of ln(2) as a double-double. */
    private static final double LN2_H = 0x1.62e42fefa39efp-1;
    /** Low part of ln(2) as a double-double. */
    private static final double LN2_L = 0x1.abc9e3b39803fp-56;
    /** High part of ln(10) as a double-double. */
    private static final double LN10_H = 0x1.26bb1bbb55516p+1;
    /** Low part of ln(10) as a double-double. */
    private static final double LN10_L = -0x1.f48ad494ea3e9p-53;
    /** Table for the exponential: 2^(j/128) rounded to 26 bits. */
    private static final double[] EXP_T_HI = {
        0x1.0000000000000p+0, 0x1.0163da8000000p+0, 0x1.02c9a40000000p+0, 0x1.04315e8000000p+0,
        0x1.059b0d0000000p+0, 0x1.0706b28000000p+0, 0x1.0874518000000p+0, 0x1.09e3ec8000000p+0,
        0x1.0b55870000000p+0, 0x1.0cc9228000000p+0, 0x1.0e3ec30000000p+0, 0x1.0fb66b0000000p+0,
        0x1.11301d0000000p+0, 0x1.12abdc0000000p+0, 0x1.1429ab0000000p+0, 0x1.15a98c8000000p+0,
        0x1.172b840000000p+0, 0x1.18af938000000p+0, 0x1.1a35be8000000p+0, 0x1.1bbe088000000p+0,
        0x1.1d48730000000p+0, 0x1.1ed5020000000p+0, 0x1.2063b88000000p+0, 0x1.21f4990000000p+0,
        0x1.2387a70000000p+0, 0x1.251ce50000000p+0, 0x1.26b4568000000p+0, 0x1.284dfe0000000p+0,
        0x1.29e9df8000000p+0, 0x1.2b87fd0000000p+0, 0x1.2d285a8000000p+0, 0x1.2ecafa8000000p+0,
        0x1.306fe08000000p+0, 0x1.3217100000000p+0, 0x1.33c08b0000000p+0, 0x1.356c560000000p+0,
        0x1.371a738000000p+0, 0x1.38cae70000000p+0, 0x1.3a7db38000000p+0, 0x1.3c32dc0000000p+0,
        0x1.3dea650000000p+0, 0x1.3fa4508000000p+0, 0x1.4160a20000000p+0, 0x1.431f5d8000000p+0,
        0x1.44e0860000000p+0, 0x1.46a41f0000000p+0, 0x1.486a2b8000000p+0, 0x1.4a32af0000000p+0,
        0x1.4bfdad8000000p+0, 0x1.4dcb298000000p+0, 0x1.4f9b278000000p+0, 0x1.516daa0000000p+0,
        0x1.5342b58000000p+0, 0x1.551a4c8000000p+0, 0x1.56f4738000000p+0, 0x1.58d12d8000000p+0,
        0x1.5ab07e0000000p+0, 0x1.5c92688000000p+0, 0x1.5e76f18000000p+0, 0x1.605e1b8000000p+0,
        0x1.6247eb0000000p+0, 0x1.6434638000000p+0, 0x1.6623880000000p+0, 0x1.68155d8000000p+0,
        0x1.6a09e68000000p+0, 0x1.6c01278000000p+0, 0x1.6dfb240000000p+0, 0x1.6ff7df8000000p+0,
        0x1.71f75e8000000p+0, 0x1.73f9a48000000p+0, 0x1.75feb58000000p+0, 0x1.7806950000000p+0,
        0x1.7a11470000000p+0, 0x1.7c1ed00000000p+0, 0x1.7e2f338000000p+0, 0x1.8042758000000p+0,
        0x1.8258998000000p+0, 0x1.8471a48000000p+0, 0x1.868d998000000p+0, 0x1.88ac7d8000000p+0,
        0x1.8ace540000000p+0, 0x1.8cf3218000000p+0, 0x1.8f1ae98000000p+0, 0x1.9145b08000000p+0,
        0x1.93737b0000000p+0, 0x1.95a44c8000000p+0, 0x1.97d82a0000000p+0, 0x1.9a0f170000000p+0,
        0x1.9c49180000000p+0, 0x1.9e86318000000p+0, 0x1.a0c6678000000p+0, 0x1.a309bf0000000p+0,
        0x1.a5503b0000000p+0, 0x1.a799e10000000p+0, 0x1.a9e6b58000000p+0, 0x1.ac36bc0000000p+0,
        0x1.ae89f98000000p+0, 0x1.b0e0728000000p+0, 0x1.b33a2b8000000p+0, 0x1.b597290000000p+0,
        0x1.b7f76f0000000p+0, 0x1.ba5b030000000p+0, 0x1.bcc1e90000000p+0, 0x1.bf2c258000000p+0,
        0x1.c199be0000000p+0, 0x1.c40ab60000000p+0, 0x1.c67f130000000p+0, 0x1.c8f6d98000000p+0,
        0x1.cb720e0000000p+0, 0x1.cdf0b58000000p+0, 0x1.d072d48000000p+0, 0x1.d2f8708000000p+0,
        0x1.d5818e0000000p+0, 0x1.d80e318000000p+0, 0x1.da9e600000000p+0, 0x1.dd321f0000000p+0,
        0x1.dfc9730000000p+0, 0x1.e264618000000p+0, 0x1.e502ee8000000p+0, 0x1.e7a51f8000000p+0,
        0x1.ea4afa0000000p+0, 0x1.ecf4830000000p+0, 0x1.efa1bf0000000p+0, 0x1.f252b38000000p+0,
        0x1.f507658000000p+0, 0x1.f7bfdb0000000p+0, 0x1.fa7c180000000p+0, 0x1.fd3c228000000p+0,
    };
    /** Table for the exponential: 2^(j/128) - EXP_T_HI. */
    private static final double[] EXP_T_LO = {
        0x0.0p+0, 0x1.fb33356d84a67p-28, -0x1.887f9f1190835p-28, 0x1.b9fe12f5ce3e7p-30,
        0x1.8ac2ba1d73e2ap-27, 0x1.ddf6ddc6dc404p-28, 0x1.d66f20230d7c9p-30, 0x1.6379c1a290f03p-27,
        -0x1.833b784eb3a37p-27, 0x1.b923fba03db83p-27, 0x1.69e8d10103a17p-27, -0x1.2ce50dcdf6e22p-36,
        0x1.25b50a4ebbf1bp-32, 0x1.b0c72fee4aeb5p-30, -0x1.56d2204cbefe7p-28, 0x1.4b1ca24901aaep-29,
        -0x1.c15742919041cp-27, 0x1.191bd3777ee17p-29, 0x1.b7e5ba9e5b4c8p-27, -0x1.fdd19632a70c7p-27,
        0x1.68b9aa7805b80p-28, 0x1.7e6c8e5c40d00p-27, 0x1.8a3358ee3bac1p-30, 0x1.7ddc962552fd3p-28,
        -0x1.8a9dc7993e052p-28, -0x1.35670329f5521p-30, -0x1.0ec1916d42cc6p-27, 0x1.f5638096cf15dp-28,
        -0x1.70108f69ed175p-27, 0x1.b5b31ffbbd48dp-29, -0x1.1bfcf4bff6e2bp-28, 0x1.3e2f5611ca0f4p-28,
        0x1.18db8a96f46adp-27, -0x1.d993e76563187p-27, 0x1.320b7fa64e431p-27, -0x1.b5803cdae772ep-30,
        -0x1.8aac6ab1d7560p-29, -0x1.7d13cd3d2b1a8p-27, -0x1.8d30048af21b7p-27, 0x1.89d47242000f9p-27,
        -0x1.f6e5eee525f6fp-27, -0x1.a9bff22fa047fp-27, 0x1.f72e29f84325cp-28, 0x1.50a896dc70444p-28,
        0x1.8624b40c4dbd0p-30, -0x1.717fd446d7686p-27, -0x1.1f6197f61f2e2p-27, 0x1.afa7bcce5b17ap-29,
        -0x1.64eaec715e343p-27, 0x1.fddd0d63b36efp-28, -0x1.62d35952cc275p-28, 0x1.67b320e0897a9p-27,
        -0x1.62b07e20f57c4p-28, 0x1.2ec9076297631p-27, -0x1.4ad8259913500p-28, -0x1.b41c016d6a1eap-27,
        -0x1.5bd5eb539b67fp-27, 0x1.2ca35b80e258ep-27, -0x1.296f5bc8b20dap-27, 0x1.76dc08b076f59p-28,
        0x1.d2ac258f87d03p-31, -0x1.999e701c483c7p-27, 0x1.2a91124893ecfp-27, -0x1.d9ab467bf1d47p-27,
        -0x1.80c4336f74d05p-28, -0x1.7a12a08944ab3p-27, -0x1.cd72e886ef8eap-27, 0x1.519483cf87e1bp-28,
        0x1.d8bee7ba46e1ep-29, 0x1.4b02e77ab934ap-29, -0x1.bd98374091656p-28, -0x1.0d1604f328fecp-31,
        0x1.f580c36bea881p-27, 0x1.30c1327c49334p-28, -0x1.30b19defa2fd4p-28, -0x1.e0f2f724f90ccp-27,
        0x1.4cce128acf88bp-28, -0x1.dc385331ad094p-28, 0x1.a2497640720edp-27, 0x1.8a669966530bdp-28,
        0x1.15506dadd3e2bp-27, -0x1.4abb7410d55e3p-28, 0x1.1577362b98274p-28, 0x1.c8ffe2c4530dap-27,
        0x1.9b8bc9e8a0388p-29, 0x1.e4290774da41bp-27, -0x1.0d8d83a30b6f8p-31, 0x1.940f737462137p-29,
        0x1.51f8480e3e236p-27, 0x1.e323231824ca8p-28, 0x1.aef2b2594d6d4p-27, -0x1.dae966539f470p-27,
        0x1.1f12ae45a1225p-27, 0x1.9859ac3796fd9p-27, -0x1.4301205e0a6dep-27, -0x1.606431f9234cbp-31,
        0x1.5ad3ad5e8734dp-28, 0x1.8db66590842adp-28, 0x1.3c57ebdaff43ap-30, -0x1.0d536338e3bf7p-27,
        0x1.7daf237553d84p-27, 0x1.420c930819679p-29, 0x1.2f074891ee83dp-30, 0x1.eb8f0442046b8p-27,
        -0x1.3d56b1eeef9a7p-27, -0x1.7c2c975903ef8p-39, -0x1.a82eb4b5dec80p-28, -0x1.fc8c257729a1ep-27,
        -0x1.8837cb757e1a1p-27, -0x1.511e031dd83b5p-27, 0x1.03c4bdc687918p-27, 0x1.b13e315bc2473p-33,
        -0x1.822dbc6d12fd3p-27, -0x1.367c68447b063p-28, 0x1.ed9942b84600dp-27, 0x1.80da3025b4aefp-27,
        0x1.bdcdaf5cb4656p-27, -0x1.852f6baf6c4f0p-27, -0x1.d30027630bb40p-30, 0x1.e3a641a5aa459p-27,
        0x1.52486cc2c7b9dp-27, -0x1.38cc07b927e77p-27, -0x1.9ea5d888e02dep-28, -0x1.288ad162f2d20p-29,
        0x1.b722a033a7c26p-27, -0x1.31a0f63b7625ap-27, 0x1.9e90d82e90a7ep-28, 0x1.c7b8f884badd2p-27,
    };

    /** No instances. */
    private LogExp() {}

    /**
     * Implementation of {@link StandardMath#acosh(double)}.
     *
     * @param x the argument
     * @return the arc hyperbolic cosine of x
     */
    static double acosh(double x) {
        if (x <= ACOSH_SMALL) {
            return x > 1 ? acoshSmall(x - 1) : x == 1 ? 0 : Double.NaN;
        }
        return x < HYPERBOLIC_LARGE ? acoshLog(x) : logLarge(x, -0.25);
    }

    /**
     * Computes acosh(1 + t) for {@code t} in (0, 1/32].
     *
     * <p>Uses {@code acosh(1 + t) = 2 asinh(sqrt(t/2)) = y + y z P(z)} with {@code y = sqrt(2t)},
     * {@code z = t/2} and the polynomial of asinh. The error of the rounded {@code y} is
     * {@code (2t - y^2) / (2y)}; the square of the high 26 bits of {@code y} is exact.
     *
     * @param t Argument
     * @return acosh(1 + t)
     */
    private static double acoshSmall(double t) {
        final double t2 = 2 * t;
        final double y = Math.sqrt(t2);
        final double yh = Double.longBitsToDouble(Double.doubleToRawLongBits(y) & MathSupport.HIGH26);
        final double res = (t2 - yh * yh) - (y - yh) * (y + yh);
        final double z = 0.5 * t;
        return y + (0.5 * res / y + y * (z * asinhPoly(z)));
    }

    /**
     * Computes {@code log(x + sqrt(x^2 - 1))} for {@code x} in [1.03125, 2^25).
     *
     * <p>{@code s = sqrt(x^2 - 1)} is computed from a rounded argument. The error of {@code s} is
     * {@code (x^2 - 1 - s^2) / (2s)}. With the high 26 bits {@code xh} and {@code sh} the residual is
     * {@code ((xh^2 - 1) - sh^2) + ((x - xh)(x + xh) - (s - sh)(s + sh))}. The first term is exact in
     * this order; {@code xh^2 - sh^2} is not exact as {@code sh^2} can have bits below ulp(1).
     *
     * @param x Argument
     * @return acosh(x)
     */
    private static double acoshLog(double x) {
        final double s = Math.sqrt(x * x - 1);
        final double w = x + s;
        final double xh = Double.longBitsToDouble(Double.doubleToRawLongBits(x) & MathSupport.HIGH26);
        final double sh = Double.longBitsToDouble(Double.doubleToRawLongBits(s) & MathSupport.HIGH26);
        final double res = ((xh * xh - 1) - sh * sh) + ((x - xh) * (x + xh) - (s - sh) * (s + sh));
        // Fast2Sum (x > s)
        return logKernel(w, ((x - w) + s) + 0.5 * res / s, 0);
    }

    /**
     * Implementation of {@link StandardMath#asinh(double)}.
     *
     * @param x the argument
     * @return the arc hyperbolic sine of x
     */
    static double asinh(double x) {
        final double a = Math.abs(x);
        if (a <= HYPERBOLIC_SMALL) {
            return a < HYPERBOLIC_TINY ? x : asinhSmall(x);
        }
        final double r = a < HYPERBOLIC_LARGE ? asinhLog(a) : logLarge(a, 0.25);
        return x < 0 ? -r : r;
    }

    /**
     * Computes asinh(x) for {@code |x|} in [2^-28, 1/8].
     *
     * <p>The odd function is evaluated using the signed argument.
     *
     * <p>Note: This is a separate method for performance. Writing it inside the calling method reduced
     * the throughput on JDK 21 and 25 for arguments on both sides of the 1/8 threshold.
     *
     * @param x Argument
     * @return asinh(x)
     */
    private static double asinhSmall(double x) {
        final double z = x * x;
        return x + x * (z * asinhPoly(z));
    }

    /**
     * Computes the polynomial of asinh: {@code asinh(x) = x + x z P(z)} with {@code z = x^2 <= 1/64}.
     *
     * <p>Minimax polynomial fitted with Sollya 8.0 (fpminimax, double coefficients, relative error on
     * [2^-30, 1/8 + 2^-30]). Relative error of the fit {@code < 2^-68.7}.
     *
     * @param z Square of the argument
     * @return P(z)
     */
    private static double asinhPoly(double z) {
        final double z2 = z * z;
        return ((-0x1.5555555555555p-3 + z * 0x1.3333333332f6bp-4) +
                z2 * (-0x1.6db6db6cc31dep-5 + z * 0x1.f1c71a94dc312p-6)) +
               z2 * z2 * ((-0x1.6e8aa5ba0b37bp-6 + z * 0x1.1c04203908729p-6) + z2 * -0x1.b28aa9edce977p-7);
    }

    /**
     * Computes {@code log(a + sqrt(a^2 + 1))} for {@code a} in [1/8, 2^25).
     *
     * <p>{@code s = sqrt(a^2 + 1)} is computed from a rounded argument. The error of {@code s} is
     * {@code (1 + a^2 - s^2) / (2s)}. With the high 26 bits {@code ah} and {@code sh} the residual is
     * {@code ((1 - sh^2) + ah^2) + ((a - ah)(a + ah) - (s - sh)(s + sh))}. The first term is exact:
     * {@code sh^2} is a multiple of 2^-50 and the sum with {@code ah^2} cancels.
     *
     * @param a Argument
     * @return asinh(a)
     */
    private static double asinhLog(double a) {
        final double s = Math.sqrt(a * a + 1);
        final double w = s + a;
        final double ah = Double.longBitsToDouble(Double.doubleToRawLongBits(a) & MathSupport.HIGH26);
        final double sh = Double.longBitsToDouble(Double.doubleToRawLongBits(s) & MathSupport.HIGH26);
        final double res = ((1 - sh * sh) + ah * ah) + ((a - ah) * (a + ah) - (s - sh) * (s + sh));
        // Fast2Sum (s > a)
        return logKernel(w, ((s - w) + a) + 0.5 * res / s, 0);
    }

    /**
     * Implementation of {@link StandardMath#atanh(double)}.
     *
     * @param x the argument
     * @return the arc hyperbolic tangent of x
     */
    static double atanh(double x) {
        final double a = Math.abs(x);
        if (a <= HYPERBOLIC_SMALL) {
            return a < HYPERBOLIC_TINY ? x : atanhSmall(x);
        }
        if (a < 1) {
            final double r = atanhLog(a);
            return x < 0 ? -r : r;
        }
        return a == 1 ? x * Double.POSITIVE_INFINITY : Double.NaN;
    }

    /**
     * Computes atanh(x) for {@code |x|} in [2^-28, 1/8].
     *
     * <p>The odd function is evaluated using the signed argument.
     *
     * <p>Note: This is a separate method for performance. Writing it inside the calling method reduced
     * the throughput on JDK 21 and 25 for arguments on both sides of the 1/8 threshold.
     *
     * @param x Argument
     * @return atanh(x)
     */
    private static double atanhSmall(double x) {
        final double z = x * x;
        return x + x * (z * atanhPoly(z));
    }

    /**
     * Computes the polynomial of atanh: {@code atanh(x) = x + x z P(z)} with {@code z = x^2 <= 1/64}.
     *
     * <p>Minimax polynomial fitted with Sollya 8.0 (fpminimax, double coefficients, relative error on
     * [2^-30, 1/8 + 2^-30]). Relative error of the fit {@code < 2^-66.8}.
     *
     * @param z Square of the argument
     * @return P(z)
     */
    private static double atanhPoly(double z) {
        final double z2 = z * z;
        return ((0x1.5555555555556p-2 + z * 0x1.9999999999104p-3) +
                z2 * (0x1.24924925bbdcp-3 + z * 0x1.c71c6f6575706p-4)) +
               z2 * z2 * ((0x1.745e6487328b3p-4 + z * 0x1.3aafde39974c7p-4) + z2 * 0x1.20789989b6f3dp-4);
    }

    /**
     * Computes {@code log((1 + a) / (1 - a)) / 2} for {@code a} in [1/8, 1).
     *
     * <p>The quotient uses one reciprocal and the residual from 26-bit parts (see
     * {@code TrigPi.divide}); the correction is the low part of the
     * argument of the logarithm.
     *
     * @param a Argument
     * @return atanh(a)
     */
    private static double atanhLog(double a) {
        // Exact sums (Fast2Sum)
        final double nh = 1 + a;
        final double nl = a - (nh - 1);
        final double dh = 1 - a;
        final double dl = (1 - dh) - a;
        final double ic = 1 / dh;
        final double q = nh * ic;
        final double p = q * dh;
        final double qh = Double.longBitsToDouble(Double.doubleToRawLongBits(q) & MathSupport.HIGH26);
        final double ql = q - qh;
        final double dhh = Double.longBitsToDouble(Double.doubleToRawLongBits(dh) & MathSupport.HIGH26);
        final double dhl = dh - dhh;
        final double e = ((qh * dhh - p) + qh * dhl + ql * dhh) + ql * dhl;
        return 0.5 * logKernel(q, (((nh - p) - e) + (nl - q * dl)) * ic, 0);
    }

    /**
     * Computes {@code log(2a) + d / a^2} for {@code a >= 2^25}, infinite or NaN. This is asinh(a) for
     * {@code d = 1/4} and acosh(a) for {@code d = -1/4}; the next term of the series is below 2^-102.
     *
     * @param a Argument
     * @param d Coefficient (+/- 1/4)
     * @return log(2a) + d / a^2
     */
    private static double logLarge(double a, double d) {
        // Infinite or NaN. The raw bits are not used as a NaN can have the sign bit set.
        if (!(a < Double.POSITIVE_INFINITY)) {
            return a;
        }
        final long bits = Double.doubleToRawLongBits(a);
        // a = 2^e m with m in [1, 2). The exponent is passed separately to avoid overflow.
        final int e = (int) (bits >>> 52) - 1023;
        final double m = Double.longBitsToDouble(bits - ((long) e << 52));
        final double ia = 1 / a;
        return logKernel(m, d * (ia * ia) * m, e + 1);
    }

    /**
     * Computes {@code log(2^n (h + l))} with a single rounding of a double-double result.
     *
     * <p>{@code h = 2^k z} with {@code z} in about [0.69, 1.38) and
     * {@code log(z) = -log(c) + log(1 + r)}, {@code r = z c - 1}, with {@code c} and {@code -log(c)} from
     * a table; {@code log(1 + r) = r - r^2/2 + r^3 P(r)}. The high part is the sum of the exact terms
     * {@code k ln(2)_hi - log(c)_hi} and {@code r}; all other terms are summed in the low part. The error is
     * largest when the argument is close to 1, where the relative error before the final rounding is about 2^-62.
     *
     * <p>If {@code h + l} is close to 1 then {@code l} must be accurate relative to {@code h + l - 1}.
     *
     * @param h High part (positive and normal; below 2^1023)
     * @param l Low part (magnitude up to a few ulp(h))
     * @param n Exponent added to the exponent of {@code h}; the magnitude of the sum is below 2^11
     * @return log(2^n (h + l))
     */
    private static double logKernel(double h, double l, int n) {
        final long bits = Double.doubleToRawLongBits(h);
        final long offset = bits - LOG_OFFSET;
        final int i = (int) (offset >>> 44) & 255;
        final long e = offset >> 52;
        final double k = e + n;
        final long bz = bits - (e << 52);
        final double c = LOG_C[i];
        // r = z c - 1 = rh + rl using the exact products of c (26 bits) and 27-bit parts of z.
        // Fast2Sum: |a| < |b| is possible for c != 1; the error is below 2^-78 and |log(z)| > 2^-10.
        // The low part l is scaled by 2^-e.
        final double zh = Double.longBitsToDouble(bz & HIGH27);
        final double a = zh * c - 1;
        final double b = (Double.longBitsToDouble(bz) - zh) * c;
        final double rh = a + b;
        final double rl = ((a - rh) + b) + l * Double.longBitsToDouble((1023 - e) << 52) * c;
        // t + rh (t is exact; Fast2Sum as t = 0 or |t| > |rh|)
        final double t = k * LN2_HI + LOG_T_HI[i];
        final double s = t + rh;
        final double r2 = rh * rh;
        final double p = rh * r2 * logPoly(rh, r2);
        return s + ((((t - s) + rh) + ((k * LN2_LO + LOG_T_LO[i]) + ((rl - rh * rl) - 0.5 * r2))) + p);
    }

    /**
     * Computes the polynomial of the logarithm: {@code log(1 + r) = r - r^2/2 + r^3 P(r)} for
     * {@code r} in [-2^-9.006, 2^-9].
     *
     * <p>Minimax polynomial fitted with Sollya 8.0 (fpminimax, double coefficients, relative error).
     * Relative error of the fit {@code < 2^-71.2}.
     *
     * @param r Argument
     * @param r2 Square of the argument
     * @return P(r)
     */
    private static double logPoly(double r, double r2) {
        return (0x1.5555555555555p-2 + r * -0x1.fffffffff7cb6p-3) +
               r2 * ((0x1.9999999a3c53bp-3 + r * -0x1.5555b46ccc142p-3) + r2 * 0x1.24905646ed333p-3);
    }

    /**
     * Implementation of {@link StandardMath#exp(double)}.
     *
     * @param x the exponent
     * @return {@code e}<sup>{@code x}</sup>
     */
    static double exp(double x) {
        if (Math.abs(x) < EXP_REDUCED) {
            // x = k ln(2)/128 + r
            final double kd = x * EXP_INV + EXP_SHIFT;
            final double k = kd - EXP_SHIFT;
            return expReduced((x - k * EXP_L1) - k * EXP_L2, (int) Double.doubleToRawLongBits(kd));
        }
        return x != x ? Double.NaN : expKernel(x, 0);
    }

    /**
     * Computes {@code 2^(k/128) exp(r)} for {@code |r| <= ln(2)/256}. The result must be a normal number.
     *
     * <p>This is a faster and less accurate computation than {@link #expKernel(double, double)}: only the sum
     * with the high part of the table value uses extended precision. The relative error before the final
     * rounding is about 2^-59.
     *
     * @param r Reduced argument
     * @param k Exponent multiplied by 128
     * @return 2^(k/128) exp(r)
     */
    private static double expReduced(double r, int k) {
        final int j = k & 127;
        final double t = EXP_T_HI[j];
        final double tl = EXP_T_LO[j];
        final double r2 = r * r;
        final double v = t + (tl + (t + tl) * (r + r2 * expPoly(r, r2)));
        // Add the integer part of k/128 to the exponent. The shift is negative if k < 0.
        return Double.longBitsToDouble(Double.doubleToRawLongBits(v) + ((long) (k >> 7) << 52));
    }

    /**
     * Implementation of {@link StandardMath#exp10(double)}.
     *
     * @param x the exponent
     * @return {@code 10}<sup>{@code x}</sup>
     */
    static double exp10(double x) {
        // Integers use the accurate method so that all powers of 10 are correctly rounded
        if (Math.abs(x) < EXP10_REDUCED && (int) x != x) {
            // x = k log10(2)/128 + r / ln(10)
            final double kd = x * EXP10_INV + EXP_SHIFT;
            final double k = kd - EXP_SHIFT;
            return expReduced(((x - k * EXP10_L1) - k * EXP10_L2) * LN10_H, (int) Double.doubleToRawLongBits(kd));
        }
        return x != x ? Double.NaN : expProduct(LN10_H, LN10_L, x);
    }

    /**
     * Implementation of {@link StandardMath#exp10m1(double)}.
     *
     * @param x the exponent
     * @return {@code 10}<sup>{@code x}</sup> {@code - 1}
     */
    static double exp10m1(double x) {
        return expm1Product(x, LN10_H26, LN10_L26);
    }

    /**
     * Implementation of {@link StandardMath#exp2(double)}.
     *
     * @param x the exponent
     * @return {@code 2}<sup>{@code x}</sup>
     */
    static double exp2(double x) {
        if (Math.abs(x) < EXP2_REDUCED) {
            // x = k/128 + r / ln(2). The subtraction is exact.
            final double kd = x * 128 + EXP_SHIFT;
            final double k = kd - EXP_SHIFT;
            return expReduced((x - k * 0x1.0p-7) * LN2_H, (int) Double.doubleToRawLongBits(kd));
        }
        return x != x ? Double.NaN : expProduct(LN2_H, LN2_L, x);
    }

    /**
     * Implementation of {@link StandardMath#exp2m1(double)}.
     *
     * @param x the exponent
     * @return {@code 2}<sup>{@code x}</sup> {@code - 1}
     */
    static double exp2m1(double x) {
        return expm1Product(x, LN2_H26, LN2_L26);
    }

    /**
     * Implementation of {@link StandardMath#expm1(double)}.
     *
     * @param x the exponent
     * @return {@code e}<sup>{@code x}</sup> {@code - 1}
     */
    static double expm1(double x) {
        if (x != x) {
            return Double.NaN;
        }
        if (Math.abs(x) < EXPM1_SMALL) {
            // x^2 / 2 is below half an ulp of x. Preserves the sign of zero.
            return Math.abs(x) < 0x1.0p-54 ? x : expm1Small(x, 0);
        }
        return expm1Kernel(x, 0);
    }

    /**
     * Implementation of {@link StandardMath#log(double)}.
     *
     * @param x the argument
     * @return the logarithm of x
     */
    static double log(double x) {
        final long bits = Double.doubleToRawLongBits(x);
        if (bits < MathSupport.MIN_NORMAL || bits >= LOG_HIGH) {
            // Handles infinite, NaN and negative x; and scales small or large x
            return logSpecial(x);
        }
        return logKernel(x, 0, 0);
    }

    /**
     * Computes {@code log(x)} for {@code x} not in [2^-1022, 2^1023).
     *
     * @param x Argument
     * @return log(x)
     */
    private static double logSpecial(double x) {
        if (!(x >= 0)) {
            return Double.NaN;
        }
        if (x == 0) {
            return Double.NEGATIVE_INFINITY;
        }
        if (x == Double.POSITIVE_INFINITY) {
            return x;
        }
        if (x < 1) {
            // Sub-normal: x = bits * 2^-1074
            return logKernel((double) Double.doubleToRawLongBits(x), 0, -1074);
        }
        // The exponent of the argument of the kernel is limited
        return logKernel(0.5 * x, 0, 1);
    }

    /**
     * Implementation of {@link StandardMath#log1p(double)}.
     *
     * @param x the argument
     * @return the logarithm of 1 + x
     */
    static double log1p(double x) {
        if (!(x > -1 && x < LOG1P_LARGE)) {
            // log(1 + x) = log(x) + 1 / x - ...; also infinite, NaN, or below -1
            return x == -1 ? Double.NEGATIVE_INFINITY : log(x);
        }
        if (Math.abs(x) < COMPOUND_SMALL) {
            return log1pSmall(x);
        }
        // 1 + x = s + l (two-sum)
        final double s = 1 + x;
        final double t = s - 1;
        return logKernel(s, (1 - (s - t)) + (x - t), 0);
    }

    /**
     * Computes {@code log(1 + x)} using {@code x} as the reduced argument of the logarithm.
     *
     * @param x Argument (magnitude below COMPOUND_SMALL)
     * @return log(1 + x)
     */
    private static double log1pSmall(double x) {
        if (Math.abs(x) < 0x1.0p-54) {
            // Preserves the sign of zero
            return x;
        }
        // x - x^2/2 + x^3 P(x)
        final double r2 = x * x;
        return x + r2 * (x * logPoly(x, r2) - 0.5);
    }

    // Logarithms to base 2 and base 10.
    // The natural logarithm before rounding is multiplied by 1 / ln(base) = bh + bl. The high part has
    // 26 bits so the product with the high 26 bits of the logarithm is exact. The result is rounded once.

    /**
     * Implementation of {@link StandardMath#log2(double)}.
     *
     * @param x the argument
     * @return the base-2 logarithm of x
     */
    static double log2(double x) {
        return logBase(x, INV_LN2_H, INV_LN2_L);
    }

    /**
     * Implementation of {@link StandardMath#log10(double)}.
     *
     * @param x the argument
     * @return the base-10 logarithm of x
     */
    static double log10(double x) {
        return logBase(x, INV_LN10_H, INV_LN10_L);
    }

    /**
     * Implementation of {@link StandardMath#log2p1(double)}.
     *
     * @param x the argument
     * @return the base-2 logarithm of 1 + x
     */
    static double log2p1(double x) {
        return logBase1p(x, INV_LN2_H, INV_LN2_L);
    }

    /**
     * Implementation of {@link StandardMath#log10p1(double)}.
     *
     * @param x the argument
     * @return the base-10 logarithm of 1 + x
     */
    static double log10p1(double x) {
        return logBase1p(x, INV_LN10_H, INV_LN10_L);
    }

    /**
     * Computes {@code log(x) * (bh + bl)}.
     *
     * @param x Argument
     * @param bh High part of 1 / ln(base) (26 bits)
     * @param bl Low part of 1 / ln(base)
     * @return the logarithm of x
     */
    private static double logBase(double x, double bh, double bl) {
        final long bits = Double.doubleToRawLongBits(x);
        if (bits < MathSupport.MIN_NORMAL || bits >= MathSupport.INF) {
            // Handles infinite, NaN and negative x; and scales sub-normal x
            if (!(x >= 0)) {
                return Double.NaN;
            }
            if (x == 0) {
                return Double.NEGATIVE_INFINITY;
            }
            if (x == Double.POSITIVE_INFINITY) {
                return x;
            }
            // Sub-normal: x = bits * 2^-1074
            return logBaseKernel((double) bits, 0, -1074, bh, bl);
        }
        return logBaseKernel(x, 0, 0, bh, bl);
    }

    /**
     * Computes {@code log(1 + x) * (bh + bl)}.
     *
     * @param x Argument
     * @param bh High part of 1 / ln(base) (26 bits)
     * @param bl Low part of 1 / ln(base)
     * @return the logarithm of 1 + x
     */
    private static double logBase1p(double x, double bh, double bl) {
        if (!(x > -1 && x < LOG1P_LARGE)) {
            // log(1 + x) = log(x) + 1 / x - ...; also infinite, NaN, or below -1
            return x == -1 ? Double.NEGATIVE_INFINITY : logBase(x, bh, bl);
        }
        if (Math.abs(x) < COMPOUND_SMALL) {
            return logBase1pSmall(x, bh, bl);
        }
        // 1 + x = s + l (two-sum)
        final double s = 1 + x;
        final double t = s - 1;
        return logBaseKernel(s, (1 - (s - t)) + (x - t), 0, bh, bl);
    }

    /**
     * Computes {@code log(1 + x) * (bh + bl)} using {@code x} as the reduced argument of the logarithm.
     *
     * @param x Argument (magnitude below COMPOUND_SMALL)
     * @param bh High part of 1 / ln(base) (26 bits)
     * @param bl Low part of 1 / ln(base)
     * @return the logarithm of 1 + x
     */
    private static double logBase1pSmall(double x, double bh, double bl) {
        if (Math.abs(x) < 0x1.0p-100) {
            // Preserves the sign of zero
            return x == 0 ? x : productTiny(x, bh, bl);
        }
        // As log1pSmall without the final sum
        final double r2 = x * x;
        return logBaseProduct(x, r2 * (x * logPoly(x, r2) - 0.5), bh, bl);
    }

    /**
     * Computes {@code x * (bh + bl)} rounded to a double for {@code 0 < |x| < 2^-100}. For small {@code x} this is
     * equal far beyond double precision to the logarithm of {@code 1 + x}, where the constant is 1 / ln(base); and to
     * the power {@code base^x - 1}, where the constant is ln(base). The result is correctly rounded, including
     * sub-normal results.
     *
     * @param x Argument
     * @param bh High part of the constant (26 bits)
     * @param bl Low part of the constant
     * @return x * (bh + bl)
     */
    private static double productTiny(double x, double bh, double bl) {
        long b = Double.doubleToRawLongBits(x) & Long.MAX_VALUE;
        int e = -1023;
        if (b < MathSupport.MIN_NORMAL) {
            // Sub-normal: |x| = bits * 2^-1074
            b = Double.doubleToRawLongBits((double) b);
            e -= 1074;
        }
        e += (int) (b >>> 52);
        // |x| = m * 2^e with m in [1, 2)
        final double m = Double.longBitsToDouble((b & MathSupport.MANTISSA) | MathSupport.ONE);
        final double mh = Double.longBitsToDouble(Double.doubleToRawLongBits(m) & MathSupport.HIGH26);
        final double p = mh * bh;
        final double q = (m - mh) * bh + m * bl;
        final double s = p + q;
        return Math.copySign(MathSupport.scaleTiny(s, (p - s) + q, e), x);
    }

    /**
     * Computes {@code log(2^n (h + l)) * (bh + bl)} with a single rounding of a double-double result.
     *
     * <p>The logarithm is computed as {@link #logKernel(double, double, int)}, with the scaling of the low part
     * of {@link #powKernel(double, double, int, double)}; the result is not rounded before the multiplication.
     *
     * @param h High part (positive and normal)
     * @param l Low part (magnitude up to a few ulp(h))
     * @param n Exponent added to the exponent of {@code h}
     * @param bh High part of 1 / ln(base) (26 bits)
     * @param bl Low part of 1 / ln(base)
     * @return the logarithm of 2^n (h + l)
     */
    private static double logBaseKernel(double h, double l, int n, double bh, double bl) {
        final long bits = Double.doubleToRawLongBits(h);
        final long offset = bits - LOG_OFFSET;
        final int i = (int) (offset >>> 44) & 255;
        final long e = offset >> 52;
        final double k = e + n;
        final long bz = bits - (e << 52);
        final double c = LOG_C[i];
        final double zh = Double.longBitsToDouble(bz & HIGH27);
        final double a = zh * c - 1;
        final double b = (Double.longBitsToDouble(bz) - zh) * c;
        final double rh = a + b;
        // Factor 2^(1 - e): see powKernel
        final double rl = ((a - rh) + b) + (0.5 * l) * Double.longBitsToDouble((1024 - e) << 52) * c;
        final double t = k * LN2_HI + LOG_T_HI[i];
        final double s = t + rh;
        final double r2 = rh * rh;
        final double p = rh * r2 * logPoly(rh, r2);
        return logBaseProduct(s,
            (((t - s) + rh) + ((k * LN2_LO + LOG_T_LO[i]) + ((rl - rh * rl) - 0.5 * r2))) + p, bh, bl);
    }

    /**
     * Computes {@code (h + l) * (bh + bl)} with a single rounding. The product of the high 26 bits of
     * {@code h} and {@code bh} is exact.
     *
     * @param h High part
     * @param l Low part (magnitude far below h)
     * @param bh High part of 1 / ln(base) (26 bits)
     * @param bl Low part of 1 / ln(base)
     * @return the product
     */
    private static double logBaseProduct(double h, double l, double bh, double bl) {
        final double hh = Double.longBitsToDouble(Double.doubleToRawLongBits(h) & MathSupport.HIGH26);
        return hh * bh + ((h - hh) * bh + (h * bl + l * (bh + bl)));
    }

    /**
     * Implementation of {@link StandardMath#pown(double, long)}.
     *
     * @param x the base
     * @param n the exponent
     * @return x<sup>n</sup>
     */
    static double pown(double x, long n) {
        if (n >= -1 && n <= 2) {
            // Correctly rounded
            if (n > 0) {
                return n == 1 ? x : x * x;
            }
            return n == 0 ? 1 : 1 / x;
        }
        long bits = Double.doubleToRawLongBits(x) & Long.MAX_VALUE;
        int e = 0;
        if (bits < MathSupport.MIN_NORMAL || bits >= MathSupport.INF) {
            if (bits == 0 || bits >= MathSupport.INF) {
                // Zero, infinite or NaN: the magnitude is that of x or 1/x; the sign is kept for odd n
                final double y = n < 0 ? 1 / x : x;
                return (n & 1) == 0 ? Math.abs(y) : y;
            }
            // Sub-normal: |x| = bits * 2^-1074
            bits = Double.doubleToRawLongBits((double) bits);
            e = -1074;
        }
        final double y = n > POW_EXACT || n < -POW_EXACT ?
            pownLarge(bits, e, n) :
            powKernel(Double.longBitsToDouble(bits), 0, e, n);
        return x < 0 && (n & 1) != 0 ? -y : y;
    }

    /**
     * Computes {@code |x|^n} for {@code |n| > 2^53}.
     *
     * <p>A finite non-zero result requires {@code |x|} within 2^-43.4 of 1: {@code |x| = 1 + r} with
     * {@code r = j u} and {@code u = 2^-52} for {@code j > 0}, or 2^-53 for {@code j < 0}. The product
     * {@code j n} is exact as a {@code long} and {@code log(1 + r) = r - r^2/2} has an error in
     * {@code n log(1 + r)} below 2^-79.
     *
     * @param bits Bits of |x| (or of the scaled value if sub-normal)
     * @param e Exponent scale of |x|: zero unless x is sub-normal
     * @param n Exponent
     * @return |x|^n
     */
    private static double pownLarge(long bits, int e, long n) {
        // A sub-normal x is far below 1
        final long j = e == 0 ? bits - MathSupport.ONE : -MathSupport.ONE;
        final double u = j > 0 ? 0x1.0p-52 : 0x1.0p-53;
        final double r = j * u;
        final double y = r * n;
        if (!(Math.abs(y) < EXP_LIMIT)) {
            return y > 0 ? Double.POSITIVE_INFINITY : 0;
        }
        final long p = j * n;
        final double ph = p;
        final double pl = p - (long) ph;
        final double yh = u * ph;
        return expKernel(yh, u * pl - yh * (0.5 * r));
    }

    /**
     * Computes {@code (2^e (h + l))^n = exp(n log(2^e (h + l)))}.
     *
     * <p>The logarithm is computed as {@link #logKernel(double, double, int)} without the final rounding, with
     * the addition of the square of the high 26 bits of {@code r} (which is exact) to the high part. The relative
     * error of the logarithm is about 2^-70. The extra accuracy is required as the exponential magnifies the error.
     *
     * <p>If {@code h + l} is close to 1 then {@code l} must be accurate relative to {@code h + l - 1}.
     *
     * @param h High part (positive and normal)
     * @param l Low part (magnitude up to ulp(h))
     * @param e Exponent added to the exponent of {@code h}
     * @param n Power (finite)
     * @return (2^e (h + l))^n
     */
    private static double powKernel(double h, double l, int e, double n) {
        final long bits = Double.doubleToRawLongBits(h);
        final long offset = bits - LOG_OFFSET;
        final int i = (int) (offset >>> 44) & 255;
        final long eh = offset >> 52;
        final double k = eh + e;
        final long bz = bits - (eh << 52);
        final double c = LOG_C[i];
        final double zh = Double.longBitsToDouble(bz & HIGH27);
        final double a = zh * c - 1;
        final double b = (Double.longBitsToDouble(bz) - zh) * c;
        final double rh = a + b;
        // l is scaled by 2^-eh as (l / 2) 2^(1 - eh). For the maximum eh = 1024 the factor is zero
        // (2^-eh is not representable by the exponent bits) and l is negligible.
        final double rl = ((a - rh) + b) + (0.5 * l) * Double.longBitsToDouble((1024 - eh) << 52) * c;
        final double r1 = Double.longBitsToDouble(Double.doubleToRawLongBits(rh) & MathSupport.HIGH26);
        final double u = -0.5 * (r1 * r1);
        final double ul = -0.5 * ((rh - r1) * (rh + r1));
        final double t = k * LN2_HI + LOG_T_HI[i];
        final double s1 = t + rh;
        final double e1 = (t - s1) + rh;
        final double s2 = s1 + u;
        final double e2 = (s1 - s2) + u;
        final double r2 = rh * rh;
        final double p = rh * r2 * logPoly(rh, r2);
        // rl / (1 + rh) = rl (1 - rh + rh^2). The last term is not in logKernel. It is required for compoundn
        // where l can be 2^-53 with a logarithm of 2^-9.
        return expProduct(s2, (e1 + e2) + ((k * LN2_LO + LOG_T_LO[i]) + ((rl + ul) - rl * (rh - r2)) + p), n);
    }

    /**
     * Computes {@code exp(n (h + l))}. The product of the high parts is exact.
     *
     * @param h High part
     * @param l Low part
     * @param n Multiplier (not NaN)
     * @return exp(n (h + l))
     */
    private static double expProduct(double h, double l, double n) {
        // Fast2Sum
        final double sh = h + l;
        final double sl = (h - sh) + l;
        final double yh = sh * n;
        final double hh = Double.longBitsToDouble(Double.doubleToRawLongBits(sh) & MathSupport.HIGH26);
        final double hl = sh - hh;
        final double nh = Double.longBitsToDouble(Double.doubleToRawLongBits(n) & MathSupport.HIGH26);
        final double nl = n - nh;
        return expKernel(yh, (((hh * nh - yh) + hh * nl + hl * nh) + hl * nl) + sl * n);
    }

    /**
     * Computes {@code exp(yh + yl)} with a single rounding of a double-double result.
     *
     * <p>{@code yh + yl = k ln(2)/128 + r} with {@code k = 128 m + j} and {@code |r| <= ln(2)/256}:
     * {@code exp(yh + yl) = 2^m 2^(j/128) (1 + r + r^2 Q(r))} with {@code 2^(j/128)} from a table. The
     * product of the high parts of the table value (26 bits) and {@code r} (27 bits) is exact.
     * The relative error before the final rounding is about 2^-65.
     *
     * @param yh High part (not NaN)
     * @param yl Low part (magnitude up to a few ulp(yh))
     * @return exp(yh + yl)
     */
    private static double expKernel(double yh, double yl) {
        if (!(Math.abs(yh) < EXP_LIMIT)) {
            return yh > 0 ? Double.POSITIVE_INFINITY : 0;
        }
        final double kd = yh * EXP_INV + EXP_SHIFT;
        final int k = (int) Double.doubleToRawLongBits(kd);
        final double kn = kd - EXP_SHIFT;
        // Both operations for rh are exact
        final double rh = yh - kn * EXP_L1;
        final double rl = yl - kn * EXP_L2;
        final double r = rh + rl;
        final int j = k & 127;
        final int m = k >> 7;
        final double r2 = r * r;
        final double q = r2 * expPoly(r, r2);
        final double r1 = Double.longBitsToDouble(Double.doubleToRawLongBits(rh) & HIGH27);
        final double t = EXP_T_HI[j];
        final double p = t * r1;
        // Fast2Sum
        final double s = t + p;
        final double tl = EXP_T_LO[j];
        final double l = ((t - s) + p) + (t * (((rh - r1) + rl) + q) + (tl + tl * (r + q)));
        if (m > 1022 || m < -1021) {
            return expScale(s, l, m);
        }
        // Add m to the exponent. The shift is negative if m < 0; the result is a normal number.
        return Double.longBitsToDouble(Double.doubleToRawLongBits(s + l) + ((long) m << 52));
    }

    /**
     * Computes the polynomial of the exponential: {@code exp(r) = 1 + r + r^2 Q(r)} for {@code |r| <= ln(2)/256}.
     *
     * <p>Minimax polynomial fitted with Sollya 8.0 (fpminimax, double coefficients, absolute error on
     * 1.01 * [-ln(2)/256, ln(2)/256]). Absolute error of the fit of
     * {@code exp(r)} {@code < 2^-65.2}.
     *
     * @param r Argument
     * @param r2 Square of the argument
     * @return Q(r)
     */
    private static double expPoly(double r, double r2) {
        return (0x1.ffffffffffda5p-2 + r * 0x1.5555555555432p-3) +
               r2 * (0x1.55555d1927a0cp-5 + r * 0x1.1111169328cfcp-7);
    }

    /**
     * Computes {@code 2^m (s + l)} with a single rounding when the result is close to or beyond the limits
     * of the exponent.
     *
     * @param s High part (approximately in [1, 2))
     * @param l Low part
     * @param m Exponent; above 1022 or below -1021, magnitude below 1100
     * @return 2^m (s + l)
     */
    private static double expScale(double s, double l, int m) {
        final double v = s + l;
        if (m > 0) {
            // 2^1023 2^(m - 1023)
            return v * 0x1.0p1023 * Double.longBitsToDouble((long) m << 52);
        }
        // 2^m = 2^(m + 200) 2^-200
        final double scale = Double.longBitsToDouble((long) (m + 1223) << 52);
        // Smallest value of s + l with a normal result: 2^(-1022 - m)
        final double a = Double.longBitsToDouble((long) (1 - m) << 52);
        if (v >= a) {
            return v * scale * 0x1.0p-200;
        }
        // Sub-normal: the sum a + s + l is rounded to a multiple of 2^(-1074 - m), which is scaled to 2^-1074.
        // Fast2Sum (a >= s)
        final double w = a + s;
        final double x = w + (((a - w) + s) + l);
        return (x - a) * scale * 0x1.0p-200;
    }

    /**
     * Computes {@code exp(x (bh + bl)) - 1}.
     *
     * @param x Argument
     * @param bh High part of ln(base) (26 bits)
     * @param bl Low part of ln(base)
     * @return the base raised to the power x, minus 1
     */
    private static double expm1Product(double x, double bh, double bl) {
        if (!(Math.abs(x) < 1100)) {
            // The limits for base 2 are 1024 (infinite) and -54 (-1); the magnitudes are smaller for base 10
            return x > 0 ? Double.POSITIVE_INFINITY : x < 0 ? -1 : Double.NaN;
        }
        if (Math.abs(x) < 0x1.0p-100) {
            // Preserves the sign of zero
            return x == 0 ? x : productTiny(x, bh, bl);
        }
        // The product of the high parts is exact
        final double xh = Double.longBitsToDouble(Double.doubleToRawLongBits(x) & MathSupport.HIGH26);
        final double p = xh * bh;
        final double q = (x - xh) * bh + x * bl;
        // Fast2Sum
        final double yh = p + q;
        final double yl = (p - yh) + q;
        return Math.abs(yh) < EXPM1_SMALL ? expm1Small(yh, yl) : expm1Kernel(yh, yl);
    }

    /**
     * Computes {@code exp(yh + yl) - 1} for {@code |yh| < 2^-5} with a single rounding of a double-double result.
     *
     * <p>Computed as {@code y + y^2/2 + y^3 Q(y)}. The high part of {@code y^2/2} (26 bits of yh) is exact.
     * The relative error before the final rounding is below 2^-63.
     *
     * <p>Minimax polynomial fitted with Sollya 8.0 (fpminimax, double coefficients, on
     * 1.02 * [-2^-5, 2^-5]). Error of the fit relative to
     * {@code exp(y) - 1} {@code < 2^-69.1}.
     *
     * @param yh High part (magnitude above 2^-101)
     * @param yl Low part (magnitude up to a few ulp(yh))
     * @return exp(yh + yl) - 1
     */
    private static double expm1Small(double yh, double yl) {
        final double y1 = Double.longBitsToDouble(Double.doubleToRawLongBits(yh) & MathSupport.HIGH26);
        final double u = 0.5 * (y1 * y1);
        final double ul = 0.5 * ((yh - y1) * (yh + y1)) + yh * yl;
        final double y2 = yh * yh;
        final double q = (0x1.5555555555555p-3 + yh * 0x1.555555555555ap-5) +
            y2 * ((0x1.111111111b51fp-7 + yh * 0x1.6c16c16afbc6ap-10) +
            y2 * ((0x1.a019ede974a4cp-13 + yh * 0x1.a01c1e3cc1489p-16) + y2 * 0x1.7cb332709f272p-19));
        // Fast2Sum
        final double s = yh + u;
        return s + (((yh - s) + u) + (yl + ul + yh * y2 * q));
    }

    /**
     * Computes {@code exp(yh + yl) - 1} for {@code |yh| >= 2^-5} with a single rounding of a double-double result.
     *
     * <p>The exponential is computed as {@link #expKernel(double, double)} using a longer polynomial, as the
     * subtraction magnifies the relative error. The result {@code 2^m (s + l)} is not rounded before
     * the subtraction. The relative error before the final rounding is below 2^-64.
     *
     * @param yh High part (not NaN)
     * @param yl Low part (magnitude up to a few ulp(yh))
     * @return exp(yh + yl) - 1
     */
    private static double expm1Kernel(double yh, double yl) {
        if (yh > 46) {
            // 1 is below 2^-66 of the result
            return expKernel(yh, yl);
        }
        if (yh < -40) {
            // exp(y) < 2^-57
            return -1;
        }
        final double kd = yh * EXP_INV + EXP_SHIFT;
        final int k = (int) Double.doubleToRawLongBits(kd);
        final double kn = kd - EXP_SHIFT;
        // Both operations for rh are exact
        final double rh = yh - kn * EXP_L1;
        final double rl = yl - kn * EXP_L2;
        final double r = rh + rl;
        final int j = k & 127;
        final double r2 = r * r;
        final double q = r2 * expm1Poly(r, r2);
        final double r1 = Double.longBitsToDouble(Double.doubleToRawLongBits(rh) & HIGH27);
        final double t = EXP_T_HI[j];
        final double p = t * r1;
        // Fast2Sum
        final double s = t + p;
        final double tl = EXP_T_LO[j];
        final double l = ((t - s) + p) + (t * (((rh - r1) + rl) + q) + (tl + tl * (r + q)));
        // 2^m for m in [-58, 66]
        final double scale = Double.longBitsToDouble((long) ((k >> 7) + 1023) << 52);
        // TwoSum of 2^m s and -1: either may be the larger magnitude
        final double a = s * scale;
        final double d = a - 1;
        final double v = d - a;
        final double e = (a - (d - v)) - (1 + v);
        return d + (e + l * scale);
    }

    /**
     * Computes the polynomial of the exponential: {@code exp(r) = 1 + r + r^2 Q(r)} for {@code |r| <= ln(2)/256}.
     * This has one more term than {@link #expPoly(double, double)}.
     *
     * <p>Minimax polynomial fitted with Sollya 8.0 (fpminimax, double coefficients, on
     * 1.01 * [-ln(2)/256, ln(2)/256]). Absolute error of the fit of
     * {@code exp(r)} {@code < 2^-75.8}.
     *
     * @param r Argument
     * @param r2 Square of the argument
     * @return Q(r)
     */
    private static double expm1Poly(double r, double r2) {
        return (0.5 + r * 0x1.55555555554d8p-3) +
               r2 * ((0x1.55555555554e5p-5 + r * 0x1.1111150db60d8p-7) + r2 * 0x1.6c16c65bf7f55p-10);
    }

    /**
     * Implementation of {@link StandardMath#compoundn(double, long)}.
     *
     * @param x the base
     * @param n the exponent
     * @return (1+x)<sup>n</sup>
     */
    static double compoundn(double x, long n) {
        if (!(x > -1 && x < Double.POSITIVE_INFINITY) || n == 0) {
            return compoundnSpecial(x, n);
        }
        if (n > POW_EXACT || n < -POW_EXACT) {
            return compoundnLarge(x, n);
        }
        // Rounded sum, used when n = 1
        final double s = 1 + x;
        if (n == 1) {
            return s;
        }
        if (Math.abs(x) < COMPOUND_SMALL) {
            return compoundnSmall(x, n);
        }
        // 1 + x = s + l (two-sum)
        final double t = s - 1;
        return powKernel(s, (1 - (s - t)) + (x - t), 0, n);
    }

    /**
     * Computes {@code (1 + x)^n} for {@code n = 0}, or {@code x} not in (-1, inf).
     *
     * @param x Argument
     * @param n Exponent
     * @return (1 + x)^n
     */
    private static double compoundnSpecial(double x, long n) {
        if (n == 0) {
            return x < -1 ? Double.NaN : 1;
        }
        if (x == -1) {
            return n < 0 ? Double.POSITIVE_INFINITY : 0;
        }
        if (x > 0) {
            // Infinity
            return n < 0 ? 0 : x;
        }
        // x < -1 or NaN
        return Double.NaN;
    }

    /**
     * Computes {@code (1 + x)^n} for {@code |n| > 2^53}.
     *
     * <p>A finite non-zero result requires {@code |x|} below 2^-43.4 and {@code log(1 + x) = x - x^2/2}
     * has an error in {@code n log(1 + x)} below 2^-79.
     *
     * @param x Argument in (-1, inf)
     * @param n Exponent
     * @return (1 + x)^n
     */
    private static double compoundnLarge(double x, long n) {
        final double y = x * n;
        if (!(Math.abs(y) < EXP_LIMIT)) {
            return y > 0 ? Double.POSITIVE_INFINITY : 0;
        }
        // n = m + d; both are exact as a double
        final double m = n & ~1023L;
        final double d = n & 1023L;
        final double yh = x * m;
        final double xh = Double.longBitsToDouble(Double.doubleToRawLongBits(x) & MathSupport.HIGH26);
        final double xl = x - xh;
        final double mh = Double.longBitsToDouble(Double.doubleToRawLongBits(m) & MathSupport.HIGH26);
        final double ml = m - mh;
        return expKernel(yh, (((xh * mh - yh) + xh * ml + xl * mh) + xl * ml) + (x * d - y * (0.5 * x)));
    }

    /**
     * Computes {@code (1 + x)^n} for {@code |x| < COMPOUND_SMALL}.
     *
     * <p>This is {@link #powKernel(double, double, int, double)} with the exact reduced argument
     * {@code r = x}. The table values for the interval that contains 1 are {@code c = 1} and {@code log(c) = 0}.
     *
     * @param x Argument
     * @param n Exponent (finite)
     * @return (1 + x)^n
     */
    private static double compoundnSmall(double x, double n) {
        final double r1 = Double.longBitsToDouble(Double.doubleToRawLongBits(x) & MathSupport.HIGH26);
        final double u = -0.5 * (r1 * r1);
        final double ul = -0.5 * ((x - r1) * (x + r1));
        final double s = x + u;
        final double e = (x - s) + u;
        final double r2 = x * x;
        return expProduct(s, e + (ul + x * r2 * logPoly(x, r2)), n);
    }

    /**
     * Implementation of {@link StandardMath#pow1p(double, double)}.
     *
     * @param x the base
     * @param y the exponent
     * @return (1+x)<sup>y</sup>
     */
    static double pow1p(double x, double y) {
        if (!(x > -1 && x < Double.POSITIVE_INFINITY && Math.abs(y) < Double.POSITIVE_INFINITY)) {
            return pow1pSpecial(x, y);
        }
        // Rounded sum, used when y = 1
        final double s = 1 + x;
        if (y == 1) {
            return s;
        }
        if (Math.abs(x) < COMPOUND_SMALL) {
            return compoundnSmall(x, y);
        }
        // 1 + x = s + l (two-sum)
        final double t = s - 1;
        return powKernel(s, (1 - (s - t)) + (x - t), 0, y);
    }

    /**
     * Computes {@code (1 + x)^y} for {@code x} not in (-1, inf), or {@code y} infinite or NaN.
     *
     * @param x Argument
     * @param y Exponent
     * @return (1 + x)^y
     */
    private static double pow1pSpecial(double x, double y) {
        if (x < -1) {
            return pow1pNegative(x, y);
        }
        if (x == 0 || y == 0) {
            return 1;
        }
        if (x != x || y != y) {
            return Double.NaN;
        }
        // 1 + x is 0 or infinite; or y is infinite.
        // The sum is not used as it is rounded to 1 when x is small.
        return x > 0 == y > 0 ? Double.POSITIVE_INFINITY : 0;
    }

    /**
     * Computes {@code (1 + x)^y} for {@code x < -1}.
     *
     * @param x Argument
     * @param y Exponent
     * @return (1 + x)^y
     */
    private static double pow1pNegative(double x, double y) {
        final double s = 1 + x;
        if (x >= -0x1.0p53 || x == Double.NEGATIVE_INFINITY || !(Math.abs(y) < Double.POSITIVE_INFINITY) || y == 1) {
            // 1 + x is exact, or the rounding of the sum has no effect
            return pow(s, y);
        }
        if (y != Math.floor(y)) {
            return Double.NaN;
        }
        // |1 + x| = -s + l (fast-two-sum)
        final double r = powKernel(-s, (s - x) - 1, 0, y);
        return isOddInteger(y) ? -r : r;
    }

    /**
     * Implementation of {@link StandardMath#rootn(double, long)}.
     *
     * @param x the argument
     * @param n the degree of the root
     * @return the nth root of x
     */
    static double rootn(double x, long n) {
        if (n >= -1 && n <= 2) {
            // Correctly rounded
            if (n > 0) {
                // The square root of -0 is +0
                return n == 1 ? x : Math.sqrt(x + 0.0);
            }
            return n == 0 ? Double.NaN : 1 / x;
        }
        final boolean odd = (n & 1) != 0;
        long bits = Double.doubleToRawLongBits(x) & Long.MAX_VALUE;
        int e = 0;
        if (bits < MathSupport.MIN_NORMAL || bits >= MathSupport.INF) {
            if (bits == 0 || bits >= MathSupport.INF) {
                // Zero, infinite or NaN: the magnitude is that of x or 1/x; the sign is kept for odd n
                final double y = n < 0 ? 1 / x : x;
                if (odd) {
                    return y;
                }
                return x == Double.NEGATIVE_INFINITY ? Double.NaN : Math.abs(y);
            }
            // Sub-normal: |x| = bits * 2^-1074
            bits = Double.doubleToRawLongBits((double) bits);
            e = -1074;
        }
        if (x < 0) {
            return odd ? -rootnKernel(bits, e, n) : Double.NaN;
        }
        return rootnKernel(bits, e, n);
    }

    /**
     * Computes {@code (2^e w)^(1/n)} for {@code |n| >= 2}. The result is a normal number.
     *
     * <p>The logarithm is computed as in {@link #powKernel(double, double, int, double)}, and is
     * divided by {@code n} as a double-double. The division reduces the absolute error of the logarithm.
     * The error when {@code n} is not exactly represented as a double is negligible: the magnitude of the
     * quotient is then below 2^-43.
     *
     * @param bits Bits of w (positive and normal)
     * @param e Exponent added to the exponent of w
     * @param n Degree of the root
     * @return the nth root
     */
    private static double rootnKernel(long bits, int e, double n) {
        // See powKernel (no low part of the argument)
        final long offset = bits - LOG_OFFSET;
        final int i = (int) (offset >>> 44) & 255;
        final long ew = offset >> 52;
        final double k = ew + e;
        final long bz = bits - (ew << 52);
        final double c = LOG_C[i];
        final double zh = Double.longBitsToDouble(bz & HIGH27);
        final double a = zh * c - 1;
        final double b = (Double.longBitsToDouble(bz) - zh) * c;
        final double rh = a + b;
        final double rl = (a - rh) + b;
        final double r1 = Double.longBitsToDouble(Double.doubleToRawLongBits(rh) & MathSupport.HIGH26);
        final double u = -0.5 * (r1 * r1);
        final double ul = -0.5 * ((rh - r1) * (rh + r1));
        final double t = k * LN2_HI + LOG_T_HI[i];
        final double s1 = t + rh;
        final double e1 = (t - s1) + rh;
        final double s2 = s1 + u;
        final double e2 = (s1 - s2) + u;
        final double r2 = rh * rh;
        final double p = rh * r2 * logPoly(rh, r2);
        final double l = (e1 + e2) + ((k * LN2_LO + LOG_T_LO[i]) + ((rl + ul) - rh * rl) + p);
        return expQuotient(s2, l, n);
    }

    /**
     * Computes {@code exp((h + l) / n)}. The quotient is computed as a double-double with one division.
     *
     * @param h High part
     * @param l Low part
     * @param n Divisor (not zero)
     * @return exp((h + l) / n)
     */
    private static double expQuotient(double h, double l, double n) {
        // Fast2Sum
        final double sh = h + l;
        final double sl = (h - sh) + l;
        // (sh + sl) / n = q + (sh - q n + sl) / n. The products of the parts of q and n are exact.
        final double in = 1 / n;
        final double q = sh * in;
        final double qh = Double.longBitsToDouble(Double.doubleToRawLongBits(q) & MathSupport.HIGH26);
        final double ql = q - qh;
        final double nh = Double.longBitsToDouble(Double.doubleToRawLongBits(n) & MathSupport.HIGH26);
        final double nl = n - nh;
        final double r = ((sh - qh * nh) - qh * nl - ql * nh) - ql * nl;
        return expKernel(q, (r + sl) * in);
    }

    /**
     * Implementation of {@link StandardMath#pow(double, double)}.
     *
     * @param x the base
     * @param y the exponent
     * @return x<sup>y</sup>
     */
    static double pow(double x, double y) {
        long bits = Double.doubleToRawLongBits(x) & Long.MAX_VALUE;
        int e = 0;
        if (bits < MathSupport.MIN_NORMAL || bits >= MathSupport.INF || !(Math.abs(y) < Double.POSITIVE_INFINITY)) {
            if (bits == 0 || bits >= MathSupport.INF || !(Math.abs(y) < Double.POSITIVE_INFINITY)) {
                return powSpecial(x, y);
            }
            // Sub-normal: |x| = bits * 2^-1074
            bits = Double.doubleToRawLongBits((double) bits);
            e = -1074;
        }
        if (Math.abs(y) <= 2) {
            // Correctly rounded
            if (y == 2) {
                return x * x;
            }
            if (y == 0.5) {
                // NaN if x < 0
                return Math.sqrt(x);
            }
            if (y == 1) {
                return x;
            }
            if (y == -1) {
                return 1 / x;
            }
        }
        boolean negate = false;
        if (x < 0) {
            final double ya = Math.abs(y);
            // Truncating cast of large negative magnitude is -(2^63) and even
            final long n = (long) -ya;
            if (ya < 0x1.0p52 && n != -ya) {
                return Double.NaN;
            }
            negate = (n & 1) == 1;
        }
        final double r = powKernel(Double.longBitsToDouble(bits), 0, e, y);
        return negate ? -r : r;
    }

    /**
     * Computes {@code x^y} for {@code x} zero, infinite or NaN, or {@code y} infinite or NaN.
     *
     * @param x Base
     * @param y Exponent
     * @return x^y
     */
    private static double powSpecial(double x, double y) {
        if (x == 1 || y == 0) {
            return 1;
        }
        if (x != x || y != y) {
            return Double.NaN;
        }
        final double a = Math.abs(x);
        if (a == 1) {
            // y is infinite
            return 1;
        }
        final double r = a > 1 == y > 0 ? Double.POSITIVE_INFINITY : 0;
        // An odd integer y is finite so x is zero or infinite
        return Double.doubleToRawLongBits(x) < 0 && isOddInteger(y) ? -r : r;
    }

    /**
     * Checks if the value is an odd integer.
     *
     * @param x Value
     * @return true if an odd integer
     */
    private static boolean isOddInteger(double x) {
        // Truncating cast of large negative magnitude is -(2^63) and even
        final double a = -Math.abs(x);
        final long n = (long) a;
        return n == a && (n & 1) != 0;
    }

    /**
     * Implementation of {@link StandardMath#powr(double, double)}.
     *
     * @param x the base
     * @param y the exponent
     * @return x<sup>y</sup>
     */
    static double powr(double x, double y) {
        long bits = Double.doubleToRawLongBits(x);
        int e = 0;
        // Negative x (including -0.0) has negative bits
        if (bits < MathSupport.MIN_NORMAL || bits >= MathSupport.INF || !(Math.abs(y) < Double.POSITIVE_INFINITY)) {
            if (bits <= 0 || bits >= MathSupport.INF || !(Math.abs(y) < Double.POSITIVE_INFINITY)) {
                return powrSpecial(x, y);
            }
            // Sub-normal: x = bits * 2^-1074
            bits = Double.doubleToRawLongBits((double) bits);
            e = -1074;
        }
        if (Math.abs(y) <= 2) {
            // Correctly rounded
            if (y == 2) {
                return x * x;
            }
            if (y == 0.5) {
                return Math.sqrt(x);
            }
            if (y == 1) {
                return x;
            }
            if (y == -1) {
                return 1 / x;
            }
        }
        return powKernel(Double.longBitsToDouble(bits), 0, e, y);
    }

    /**
     * Computes {@code x^y} for {@code x} not in (0, inf), or {@code y} infinite or NaN.
     *
     * @param x Base
     * @param y Exponent
     * @return x^y
     */
    private static double powrSpecial(double x, double y) {
        if (!(x >= 0) || y != y) {
            return Double.NaN;
        }
        // x is 0 or infinite; or y is infinite
        if (x == 1 || y == 0) {
            return Double.NaN;
        }
        return x > 1 == y > 0 ? Double.POSITIVE_INFINITY : 0;
    }
}
