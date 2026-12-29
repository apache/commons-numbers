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
 * Computes the inverse trigonometric functions divided by {@code pi} for {@link StandardMath}.
 */
final class ArcTrigPi {
    // Arc tangent: atanpi(t) = atanpi(c) + atanpi'(c) h + h^2 P(h) for 0 <= t <= 1, with c = k/64 the
    // nearest table point and h = t - c, |h| <= 1/128. For |x| <= 1 the argument is t = |x| and there is
    // no divide. Otherwise t is the ratio of the smaller to the larger magnitude, using one divide.

    /** 1/pi to 26 bits: {@code INV_PI_H * v} is exact for a 26-bit {@code v}. */
    private static final double INV_PI_H = 0x1.45f307p-2;
    /** 1/pi - INV_PI_H. */
    private static final double INV_PI_L = -0x1.1b1bbead603d9p-29;
    /** 1/pi. */
    private static final double INV_PI = 1 / Math.PI;
    /**
     * Added to t in [0, 1] to round it to a multiple of 1/64: 1.5 * 2^46. The low 32 bits of the sum are
     * the integer multiple.
     */
    private static final double ATAN_ROUND = 0x1.8p46;
    /** Number of values for each point in the arc tangent table. */
    private static final int ATAN_ROW = 10;
    /**
     * Arc tangent table for c = k/64, k in [0, 64]. The values for each point are:
     * <pre>
     * 0, 1    atanpi(c) as a double-double
     * 2, 3    The derivative 1 / (pi (1 + c^2)): the high 26 bits, and the remainder
     * 4 - 9   Coefficients of h^2 to h^7
     * </pre>
     * <p>The coefficients are minimax polynomials fitted with Sollya 8.0 (fpminimax, double coefficients,
     * absolute error for {@code |h| <= 1/128}). The first point is c = 0 where the series is odd
     * (fitted using the relative error). Relative error of the fit to atanpi(c + h) {@code < 2^-61.7}.
     */
    private static final double[] ATAN_TABLE = {
        0, 0, 0x1.45f307p-2, -0x1.1b1bbead603d9p-29,
            0, -0x1.b2995e7b7b599p-4, 0, 0x1.04c26bd999532p-4,
            0, -0x1.747ac2bd74cc1p-5,
        0x1.45ec3cb8504c5p-8, 0x1.84d6bf58b4b46p-63, 0x1.45dea9p-2, -0x1.be53158428b3ap-31,
            -0x1.45ca4c4d48844p-8, -0x1.b1f67e6c114cbp-4, 0x1.458d3ca50544cp-8, 0x1.03ce3ccede821p-4,
            -0x1.452b648d96e15p-8, -0x1.71ee58fe41798p-5,
        0x1.45d7e15904628p-7, -0x1.ea58dac85f494p-61, 0x1.45a19e8p-2, -0x1.6016f4f842e57p-31,
            -0x1.45504a6266a02p-7, -0x1.b00f0f1fb3dc8p-4, 0x1.445cb399f1abp-7, 0x1.00f5043d0975p-4,
            -0x1.42f4311348fb3p-7, -0x1.6a5cce2fa5125p-5,
        0x1.e890fcd5255c2p-7, -0x1.814e01509c3d5p-61, 0x1.453c15p-2, 0x1.0c31a6b778514p-30,
            -0x1.e6c84eecbf666p-7, -0x1.ace69f1459cf1p-4, 0x1.e395dc84e5705p-7, 0x1.f88159e31b08cp-5,
            -0x1.def0b74c11442p-7, -0x1.5dee9bae4644p-5,
        0x1.4586a1872c4d7p-6, 0x1.981980024536dp-60, 0x1.44ae588p-2, 0x1.061beea657bbfp-32,
            -0x1.436aed9681dfcp-6, -0x1.a8830e044eda3p-4, 0x1.3fa6f5026c1c6p-6, 0x1.eb83017516523p-5,
            -0x1.3a3c70d6907d4p-6, -0x1.4ce8b4f93c4b5p-5,
        0x1.969c59c539c08p-6, 0x1.8316d972adc3cp-61, 0x1.43f8d2p-2, 0x1.45cb74bed5579p-30,
            -0x1.92821b4ec8ba6p-6, -0x1.a2ec78935d6cdp-4, 0x1.8b36611ac15d7p-6, 0x1.db1b9c2ee2844p-5,
            -0x1.80cef6e09f543p-6, -0x1.37a890c06cf6dp-5,
        0x1.e77fc4d61a048p-6, 0x1.6db98b30d2384p-61, 0x1.431c08p-2, -0x1.a7631fa62a5e3p-29,
            -0x1.e0710d52a366bp-6, -0x1.9c2d1c7973bbap-4, 0x1.d3f4ff512e1b4p-6, 0x1.c782dbb3900f7p-5,
            -0x1.c24f68faf2011p-6, -0x1.1ea12e948f294p-5,
        0x1.1c1392b680d56p-5, 0x1.3e7f5983da7b8p-62, 0x1.42189b8p-2, 0x1.8d5fb437f5d9dp-36,
            -0x1.16809e2bf051fp-5, -0x1.945135c354b33p-4, 0x1.0cb40d40bdc9dp-5, 0x1.b0fa5907870e5p-5,
            -0x1.fdf872a3c0059p-6, -0x1.0257ac0a875f8p-5,
        0x1.4444750777668p-5, 0x1.b7f9255cb1f1ep-59, 0x1.40ef498p-2, 0x1.ae2b930685abcp-29,
            -0x1.3bff4c83b68c4p-5, -0x1.8b66d5e52377ep-4, 0x1.2d8ff68b78083p-5, 0x1.97cc38066b984p-5,
            -0x1.1991bfe94da61p-5, -0x1.c6be4a5e5fadcp-6,
        0x1.6c4dd9c9da3cep-5, 0x1.f9bd1758a4b76p-59, 0x1.3fa0e88p-2, -0x1.d9fc31f08e6c8p-29,
            -0x1.609befdeff8e9p-5, -0x1.817db578136fdp-4, 0x1.4c5c6c858c3e9p-5, 0x1.7c49a60c1be5bp-5,
            -0x1.30a5a4d637626p-5, -0x1.84a8e6f656248p-6,
        0x1.942b2da6d3f8fp-5, -0x1.2658501bb1cf6p-59, 0x1.3e2e65p-2, -0x1.a00f1ed9ee69p-30,
            -0x1.843f71997f682p-5, -0x1.76a701937cfc6p-4, 0x1.68ee30c51a73bp-5, 0x1.5ec93f11fdec9p-5,
            -0x1.4406c2fcb1aadp-5, -0x1.3fb38fa9c81a4p-6,
        0x1.bbd7fc674e67p-5, -0x1.04fdde61976a5p-59, 0x1.3c98c38p-2, 0x1.581e1edbe0b1bp-30,
            -0x1.a6d466a55059ap-5, -0x1.6af525c189aa8p-4, 0x1.8320f19338ddfp-5, 0x1.3fa564db43234p-5,
            -0x1.5395cbaa94632p-5, -0x1.f248c3d93e4f2p-7,
        0x1.e34ff3a10b9ccp-5, -0x1.3a82dc04d9feap-59, 0x1.3ae11dp-2, -0x1.382287e647b81p-29,
            -0x1.c8472ac490658p-5, -0x1.5e7b939862144p-4, 0x1.9ad784a9a5952p-5, 0x1.1f3a93b5c1573p-5,
            -0x1.5f4519b889484p-5, -0x1.6475eef1e6175p-7,
        0x1.0547729579b13p-4, 0x1.262b7e53366a7p-58, 0x1.39089cp-2, -0x1.26153d062f28fp-30,
            -0x1.e885f6677cb55p-5, -0x1.514e8902522a6p-4, 0x1.affc00d44d2acp-5, 0x1.fbcb7fa11a893p-6,
            -0x1.67182efd4c2c4p-5, -0x1.b0a20f09d2ebep-8,
        0x1.18c864aaecac3p-4, 0x1.09d0c65946887p-58, 0x1.37107dp-2, -0x1.d3d49165a3695p-30,
            -0x1.03c0778de05d3p-4, -0x1.4382d63a06112p-4, 0x1.c27fb7883a473p-5, 0x1.b8058a9cebffbp-6,
            -0x1.6b22adde64dd1p-5, -0x1.4048ab450d4b6p-9,
        0x1.2c28e073d6f12p-4, 0x1.1671a059d0fe7p-59, 0x1.34fa0a8p-2, 0x1.3694b6123f2a3p-29,
            -0x1.12951948d5313p-4, -0x1.352da4745c836p-4, 0x1.d25b104355edep-5, 0x1.73d5e8141a0a4p-6,
            -0x1.6b87058399b2p-5, 0x1.92246f04db8f9p-10,
        0x1.3f670b6bdc73dp-4, 0x1.bbe87e7941244p-60, 0x1.32c69dp-2, 0x1.7bd3c8be95aeep-31,
            -0x1.20baee2949f8fp-4, -0x1.26643e200f3c3p-4, 0x1.df8d482d0201fp-5, 0x1.2fe77d3363b5p-6,
            -0x1.6874e4bd5cd1ep-5, 0x1.59dfb0161e32bp-8,
        0x1.528120e5938ebp-4, -0x1.178b6247bddcdp-58, 0x1.307797p-2, -0x1.b7979c37b23a5p-29,
            -0x1.2e2d032c4d9ep-4, -0x1.173bd98d7f761p-4, 0x1.ea1c18f6148fp-5, 0x1.d9b64a2dc291p-7,
            -0x1.62275f752a5cfp-5, 0x1.1e721bb85e948p-7,
        0x1.657572a8eb16dp-4, 0x1.3e82f916a223ap-60, 0x1.2e0e638p-2, -0x1.0c7ee17faa9ap-33,
            -0x1.3ae7626523c91p-4, -0x1.07c966b7473c4p-4, 0x1.f2134a5f22af9p-5, 0x1.568b78abdbb17p-7,
            -0x1.58e2efb794e49p-5, 0x1.85976c9125769p-7,
        0x1.78426971f3b72p-4, 0x1.e1c388ce98ff1p-62, 0x1.2b8c758p-2, 0x1.e1b02a921ee91p-29,
            -0x1.46e70e965f5aap-4, -0x1.f042c18fa14eap-5, 0x1.f7843211a88fep-5, 0x1.aeba33b2904adp-8,
            -0x1.4cf37db19e92p-5, 0x1.e176f0576223dp-7,
        0x1.8ae6855098eecp-4, 0x1.8d9c709ee9d4dp-59, 0x1.28f345p-2, 0x1.ccc8e458989d9p-30,
            -0x1.5229fcb6348c7p-4, -0x1.d0af47b4590f3p-5, 0x1.fa85259b54c2p-5, 0x1.7470e4904fc9ap-9,
            -0x1.3eaa483cca48fp-5, 0x1.18b91f063948ep-6,
        0x1.9d605dea189b2p-4, 0x1.c341ffc3be7edp-60, 0x1.26444c8p-2, -0x1.cd131e65009a7p-30,
            -0x1.5caf0b9325acfp-4, -0x1.b0fe8eab67936p-5, 0x1.fb30e2624b98ep-5, -0x1.76546e54deacp-11,
            -0x1.2e5be0f389ed8p-5, 0x1.3a994dbdb983bp-6,
        0x1.afaea29d43dfbp-4, 0x1.d0fc645418c6dp-58, 0x1.2381078p-2, 0x1.9d1492f527ce5p-29,
            -0x1.6675f9d1f0d1fp-4, -0x1.9154fa4b322ap-5, 0x1.f9a5ef51a9017p-5, -0x1.0aeb22422622ep-8,
            -0x1.1c5e54a1dc5edp-5, 0x1.565239d56754p-6,
        0x1.c1d01a8ac90fep-4, -0x1.cd172c7d80475p-58, 0x1.20aaf3p-2, -0x1.0a39abe98737p-29,
            -0x1.6f7f5a8001718p-4, -0x1.71d4ebe0902cdp-5, 0x1.f605fbcc322d8p-5, -0x1.d90624c8973c5p-8,
            -0x1.09075531b175ap-5, 0x1.6bf8ba162d6c1p-6,
        0x1.d3c3a482f3ab5p-4, -0x1.16f02508c9309p-60, 0x1.1dc388p-2, -0x1.d8a499244659p-29,
            -0x1.77cc8876b055ep-4, -0x1.529e94adf7686p-5, 0x1.f0753f3181b73p-5, -0x1.4c1c0d7710d3cp-7,
            -0x1.e9555d18d2071p-6, 0x1.7bbccee0c6d9bp-6,
        0x1.e58836da75656p-4, -0x1.91fca880c74b3p-61, 0x1.1acc3dp-2, -0x1.5c70c90192c7fp-29,
            -0x1.7f5f98cb685b8p-4, -0x1.33cfd259cef4ep-5, 0x1.e919dbeb16c6bp-5, -0x1.a3eda0be226c5p-7,
            -0x1.bf31da4d7c44ep-6, 0x1.85e5b37350bf5p-6,
        0x1.f71cdf27e994dp-4, 0x1.e691c89c7689cp-60, 0x1.17c6838p-2, 0x1.17b9d5ca07f2bp-29,
            -0x1.863b4c877672cp-4, -0x1.158414fe343cp-5, 0x1.e01b4896bc99bp-5, -0x1.f3c251b3360c6p-7,
            -0x1.943c4eb800e5cp-6, 0x1.8acdf102366d6p-6,
        0x1.044060f5edbe2p-3, -0x1.f87d4f6efe4e6p-57, 0x1.14b3c78p-2, 0x1.234c08f9af77bp-29,
            -0x1.8c6301e0036dep-4, -0x1.efa89ccca8f0bp-6, 0x1.d5a1c17d9011p-5, -0x1.1dc019a45b88p-6,
            -0x1.69021d8c7ba37p-6, 0x1.8adf36891913fp-6,
        0x1.0cd98d1293ee4p-3, 0x1.092920d9b2e4bp-57, 0x1.11956dp-2, -0x1.4df3b1add85bbp-36,
            -0x1.91daa5239cdf5p-4, -0x1.b5add3cbd1ac3p-6, 0x1.c9d5c41b556d6p-5, -0x1.3d935e4cfcb87p-6,
            -0x1.3e04821ba9405p-6, 0x1.868e5d8424a2ap-6,
        0x1.15599c69cdce9p-3, 0x1.9881459792101p-57, 0x1.0e6ccf8p-2, 0x1.91fe5fc937ca4p-34,
            -0x1.96a6a18eef8e7p-4, -0x1.7d3f983cef8a2p-6, 0x1.bcdf960f6810ep-5, -0x1.59663267e783cp-6,
            -0x1.13b77493b5d8fp-6, 0x1.7e57b8b22e16dp-6,
        0x1.1dc042355a3c1p-3, -0x1.1427be420ae2p-58, 0x1.0b3b418p-2, 0x1.70d8a6b202ac2p-29,
            -0x1.9acbd2361173p-4, -0x1.4680b3e72e4f6p-6, 0x1.aee6d86c0950fp-5, -0x1.714e0c0a21887p-6,
            -0x1.d5023dc753af3p-7, 0x1.72bb6cea875bap-6,
        0x1.260d3c1b330a9p-3, 0x1.c0ff2656c4eadp-62, 0x1.08020cp-2, -0x1.04fc17fa88c48p-30,
            -0x1.9e4f732b18f0ep-4, -0x1.118f0bc66d8b2p-6, 0x1.a01227f72edfep-5, -0x1.85694bfdf693fp-6,
            -0x1.85731d87a7a67p-7, 0x1.643a5dc5a5d3p-6,
        0x1.2e4051d9df308p-3, 0x1.995a23db6b8d4p-57, 0x1.04c26cp-2, -0x1.c4f9311566c8ep-30,
            -0x1.a1371305e7165p-4, -0x1.bd078bc207a3cp-7, 0x1.9086ca99fc3b8p-5, -0x1.95ddebf4febcap-6,
            -0x1.395595af9c1cp-7, 0x1.535369ca6b17ap-6,
        0x1.365954ef9bea9p-3, 0x1.fb9fa73e9e254p-57, 0x1.017d94p-2, -0x1.e4567f6c92883p-29,
            -0x1.a38884ec1b9ddp-4, -0x1.5ae6f13a5fce2p-7, 0x1.806869ee02ef9p-5, -0x1.a2d831f45165fp-6,
            -0x1.e2451ef6f4935p-8, 0x1.408116deae99p-6,
        0x1.3e58203d3c359p-3, -0x1.6018902d7d361p-57, 0x1.fc6954p-3, -0x1.74f544b64d31dp-30,
            -0x1.a549d333407c4p-4, -0x1.f9b987dc8ad4cp-8, 0x1.6fd8da932105p-5, -0x1.ac896f1df6d5dp-6,
            -0x1.5a71142d23a75p-8, 0x1.2c379d6e8df99p-6,
        0x1.463c97a5945f3p-3, 0x1.527fc97fb21a1p-57, 0x1.f5d191p-3, -0x1.4251e09d9d2a3p-30,
            -0x1.a68132b270eb7p-4, -0x1.4602941a90f4cp-8, 0x1.5ef7efc4b5bc2p-5, -0x1.b326cedf6dd4cp-6,
            -0x1.b776abbe9f0a6p-9, 0x1.16e375211c20dp-6,
        0x1.4e06a7aa3c7dep-3, -0x1.1d27868a9336p-59, 0x1.ef35f98p-3, 0x1.b3def69d6f4d7p-30,
            -0x1.a734f6d42a0ebp-4, -0x1.359462bdb197fp-9, 0x1.4de35a72e7e2bp-5, -0x1.b6e83a7450735p-6,
            -0x1.9a09b98f6b39ap-10, 0x1.00e83298605f8p-6,
        0x1.55b6450668a08p-3, 0x1.2290efa269116p-57, 0x1.e8989p-3, 0x1.227ad6daf1a5dp-31,
            -0x1.a76b8674a25e9p-4, 0x1.f7304d1ada7eap-14, 0x1.3cb6930762cc4p-5, -0x1.b80753a52f8f8p-6,
            0x1.4120e06e44ad7p-14, 0x1.d53f97dd4fd1bp-7,
        0x1.5d4b6c4888c77p-3, 0x1.2af8f81425f93p-58, 0x1.e1fb3cp-3, -0x1.0ec32e4961c3dp-30,
            -0x1.a72b519505c23p-4, 0x1.43d91f88abb3ap-9, 0x1.2b8acce18721dp-5, -0x1.b6be88b52262ap-6,
            0x1.9b272945f4d4ap-10, 0x1.a8b4606d6fde3p-7,
        0x1.64c6216b556b2p-3, 0x1.23a8ebf07e6d5p-57, 0x1.db5fcb8p-3, -0x1.a400e76b6c809p-30,
            -0x1.a67ac7e84fc1ap-4, 0x1.336b8ded6a1ep-8, 0x1.1a76f2892884dp-5, -0x1.b3484294bd0fep-6,
            0x1.7dbc5557b9a68p-9, 0x1.7cba4d5dfdb78p-7,
        0x1.6c266f6edfc1ep-3, 0x1.f0066ff5b8be7p-58, 0x1.d4c7f3p-3, -0x1.241c65a5ef166p-30,
            -0x1.a560503b3938bp-4, 0x1.bc6af303354fep-8, 0x1.098fa98db3fa6p-5, -0x1.adde2db07bf18p-6,
            0x1.0d6eb29d64795p-8, 0x1.51c8dc796cb83p-7,
        0x1.736c67f22f473p-3, -0x1.cb3e6bf7f3c86p-58, 0x1.ce354d8p-3, 0x1.30ecd3abcd27cp-31,
            -0x1.a3e240b5ce15cp-4, 0x1.1e82dcf9c52a6p-7, 0x1.f1ceba1256c5p-6, -0x1.a6b89d0c52376p-6,
            0x1.52c0c5ec7fe51p-8, 0x1.28441c4075c93p-7,
        0x1.7a9822cde870cp-3, 0x1.0db4f7bf3aed2p-59, 0x1.c7a95d8p-3, -0x1.a43c74471f441p-30,
            -0x1.a206d7f2c207bp-4, 0x1.5aafc3ef150c2p-7, 0x1.d11c9b897094p-6, -0x1.9e0e06d6b056cp-6,
            0x1.8f2d292ab3e4ep-8, 0x1.007da61d99413p-7,
        0x1.81a9bdb06b243p-3, -0x1.0091817d45a8p-58, 0x1.c1258bp-3, 0x1.cf62ed1fd1dd6p-31,
            -0x1.9fd436e67e639p-4, 0x1.92d1cdf93fb09p-7, 0x1.b1254e07dcf7dp-6, -0x1.9412993125328p-6,
            0x1.c31d0e2fc0bcfp-8, 0x1.b56ba53e503c5p-8,
        0x1.88a15bbbca864p-3, -0x1.c70e96caf7489p-59, 0x1.baab28p-3, -0x1.fc3858c1deb36p-31,
            -0x1.9d505b8e241a4p-4, 0x1.c701e55615e36p-7, 0x1.92012e1dcf004p-6, -0x1.88f7e59ae46d5p-6,
            0x1.ef05b8e7c1e06p-8, 0x1.6e3a2d52a8b43p-8,
        0x1.8f7f2525f3408p-3, 0x1.6f4ba528a5b4ep-57, 0x1.b43b6dp-3, -0x1.e24883babdf2cp-30,
            -0x1.9a811c5d54f37p-4, 0x1.f75bc30b08eadp-7, 0x1.73c4d53fd1386p-6, -0x1.7ceca12f5ec41p-6,
            0x1.09b29d1ca7fa4p-7, 0x1.2bab0ca676a05p-8,
        0x1.964346db496e2p-3, 0x1.97a941ea6e21ap-61, 0x1.add77cp-3, -0x1.cb7e13ba1ca1cp-32,
            -0x1.976c246081224p-4, 0x1.11febd14dd067p-6, 0x1.568154dc4905dp-6, -0x1.701c77c5843dcp-6,
            0x1.186003006ff36p-7, 0x1.dbd16c1c7e7f1p-9,
        0x1.9cedf223fc199p-3, -0x1.5f74663bc1cacp-59, 0x1.a780618p-3, -0x1.dd775319b3e5ep-30,
            -0x1.9416f008aa98bp-4, 0x1.2683855419271p-6, 0x1.3a4474482a87ap-6, -0x1.62afefe9ffa37p-6,
            0x1.23cee946e04bp-7, 0x1.6a0e2f228e847p-9,
        0x1.a37f5c4c419efp-3, 0x1.9a97709251caep-58, 0x1.a13713p-3, 0x1.79c52c43d4941p-33,
            -0x1.9086ca9506cd5p-4, 0x1.394cfe099ef1dp-6, 0x1.1f18f043d2c69p-6, -0x1.54cc5daa97b8fp-6,
            0x1.2c43a758dbacfp-7, 0x1.020d1fd69dbc7p-9,
        0x1.a9f7be4fa6687p-3, 0x1.2adacca63cc6ep-57, 0x1.9afc728p-3, 0x1.cb4ccd7589914p-30,
            -0x1.8cc0cc0e9a5a6p-4, 0x1.4a6c801e2ca6ap-6, 0x1.0506bb044be04p-6, -0x1.4693e23316226p-6,
            0x1.320228fbbad62p-7, 0x1.475b57bb7df98p-10,
        0x1.b05754878e5b1p-3, -0x1.cff34593e3d1cp-57, 0x1.94d14ep-3, -0x1.54914c0b7d91ep-31,
            -0x1.88c9d7c9d0618p-4, 0x1.59f3cef247343p-6, 0x1.d82677a889a62p-7, -0x1.3825764f7b278p-6,
            0x1.354d2bc26495p-7, 0x1.3acfa1da30f71p-11,
        0x1.b69e5e5d00ea2p-3, -0x1.6b4959f0ac6d4p-57, 0x1.8eb65fp-3, 0x1.c4ec084df67a8p-34,
            -0x1.84a69b6222994p-4, 0x1.67f4f1a52ee53p-6, 0x1.a8831b0caacbbp-7, -0x1.299cfe010d5c9p-6,
            0x1.36654122ad5aap-7, 0x1.6698ac9daa072p-16,
        0x1.bccd1dfdd0272p-3, 0x1.f66e6fcf5dec1p-58, 0x1.88ac4ep-3, 0x1.1d627dada089ep-30,
            -0x1.805b8e241f543p-4, 0x1.748210350c6bcp-6, 0x1.7b257621b400cp-7, -0x1.1b13637730c5dp-6,
            0x1.3588aab2dcd5bp-7, -0x1.01ab1c87d379cp-11,
        0x1.c2e3d815243cp-3, 0x1.263e64307ecbcp-57, 0x1.82b3b2p-3, -0x1.51f662be598e2p-33,
            -0x1.7becf0da721e1p-4, 0x1.7fad5456c8db4p-6, 0x1.500bf3a714502p-7, -0x1.0c9eb7dee187cp-6,
            0x1.32f2ab91d0991p-7, -0x1.ed9716f34d2e2p-11,
        0x1.c8e2d3876e8e1p-3, 0x1.65424747075ccp-57, 0x1.7ccd108p-3, 0x1.0f7fc977bf76bp-30,
            -0x1.775ecdf303a07p-4, 0x1.8988cddcb2682p-6, 0x1.2731c23a78d09p-7, -0x1.fca4b146f3838p-7,
            0x1.2edb496f8fe43p-7, -0x1.5d3ec1bbd7643p-10,
        0x1.ceca5931c245ep-3, 0x1.b7e6622dfaa4ep-58, 0x1.76f8e08p-3, -0x1.6365adc567e32p-32,
            -0x1.72b4f9f1c8e07p-4, 0x1.92265a7d7dfd9p-6, 0x1.008f3d4e75921p-7, -0x1.e07e2fc552743p-7,
            0x1.2976f60d2dd91p-7, -0x1.b532f8327c9dfp-10,
        0x1.d49ab3ac8b1bbp-3, 0x1.41af9789432fbp-57, 0x1.713789p-3, -0x1.83a4cd6d98551p-31,
            -0x1.6df314276b991p-4, 0x1.999790c931fffp-6, 0x1.b8349f3f87b58p-8, -0x1.c4e6cdf6f4668p-7,
            0x1.22f69ab572e54p-7, -0x1.ffb32a5abe157p-10,
        0x1.da542f11970abp-3, -0x1.afade0e06fac2p-57, 0x1.6b89638p-3, -0x1.2d1deefae0a7ep-30,
            -0x1.691c87a2911c1p-4, 0x1.9fedae16e07e1p-6, 0x1.738d9dd5f9628p-8, -0x1.a9f7048de988bp-7,
            0x1.1b878c01b012ap-7, -0x1.1ee6194eaa49p-9,
        0x1.dff718c563e17p-3, 0x1.0566f85b76876p-57, 0x1.65eebcp-3, -0x1.9226b28f4ea1dp-31,
            -0x1.64348c5326e93p-4, 0x1.a53987349fb54p-6, 0x1.330da18a44331p-8, -0x1.8fc33a56e419ap-7,
            0x1.13535a3fc2bp-7, -0x1.38447bdfb45fp-9,
        0x1.e583bf439e869p-3, -0x1.d62d184bfc962p-58, 0x1.6067d2p-3, 0x1.5eb8aeafe42bap-30,
            -0x1.5f3e2857c0c97p-4, 0x1.a98b7ba2ba9c8p-6, 0x1.ed2be2507be83p-9, -0x1.765c1bbbf634dp-7,
            0x1.0a7fe8d9fbfecp-7, -0x1.4c77928d64c42p-9,
        0x1.eafa71eebf23ap-3, 0x1.ecdb42861a8dfp-57, 0x1.5af4dap-3, 0x1.09e1ac987af6ep-31,
            -0x1.5a3c316db8eb8p-4, 0x1.acf36b2376833p-6, 0x1.7c0afaff639c6p-9, -0x1.5dcef086eed52p-7,
            0x1.012fbe1484ed5p-7, -0x1.5bfe0d489e3b9p-9,
        0x1.f05b80e2ab3f7p-3, -0x1.89ffaacc6a09cp-57, 0x1.5595fc8p-3, 0x1.e258932666245p-34,
            -0x1.55314e7d64efdp-4, 0x1.af80ad69e05fap-6, 0x1.1272c531c9dd8p-9, -0x1.4625eefd4f003p-7,
            0x1.ef03a64c631ap-8, -0x1.67519c4f58b51p-9,
        0x1.f5a73cca450a1p-3, -0x1.ca0cae1136b2cp-57, 0x1.504b58p-3, 0x1.997cf97f6b2e8p-30,
            -0x1.501ff93c51213p-4, 0x1.b1420bb3b96d2p-6, 0x1.6035709971b8dp-10, -0x1.2f688ba430c81p-7,
            0x1.db24098917a79p-8, -0x1.6ee5d4c92da3cp-9,
        0x1.faddf6b7cdc08p-3, -0x1.28cce35652338p-57, 0x1.4b1502p-3, 0x1.ec04f4fef3994p-30,
            -0x1.4b0a7fe00bcbp-4, 0x1.b245bc1caffdap-6, 0x1.52e16e925be9dp-11, -0x1.199bc5230c2f2p-7,
            0x1.c6f209ce28373p-8, -0x1.732803d41ddd2p-9,
        0x1p-2, 0, 0x1.45f307p-3, -0x1.1b1bbead603d9p-30,
            -0x1.45f306dc9c883p-4, 0x1.b2995e7b7b619p-6, 0x1.010cd8ed38324p-42, -0x1.04c26be703171p-7,
            0x1.b29953d5500efp-8, -0x1.747e87a2e6b7ap-9,
    };
    /**
     * atan2pi reconstruction constant indexed by {@code (swap << 2) | (signbit(x) << 1) | signbit(y)};
     * includes the sign of the result.
     */
    private static final double[] ATAN2_C0 = {0, 0, 1, -1, 0.5, -0.5, 0.5, -0.5};
    /**
     * atan2pi reconstruction sign indexed by {@code (swap << 2) | (signbit(x) << 1) | signbit(y)};
     * includes the sign of the result.
     */
    private static final double[] ATAN2_SIGN = {1, -1, -1, 1, -1, 1, 1, -1};
    /**
     * atan2pi(|y|, x) for zero and infinite arguments, indexed by
     * {@code class(|y|) * 6 + class(|x|) * 2 + signbit(x)} with class 0 zero, 1 finite, 2 infinite.
     */
    private static final double[] ATAN2_SPECIAL = {
        0, 1, 0, 1, 0, 1,
        0.5, 0.5, Double.NaN, Double.NaN, 0, 1,
        0.5, 0.5, 0.5, 0.5, 0.25, 0.75,
    };
    /** atan2pi hot path: lower bound on the smaller magnitude (2^-900). */
    private static final long ATAN_LOW = Double.doubleToRawLongBits(0x1.0p-900);
    /**
     * Arc tangent hot path: upper bound on the larger magnitude (2^990). The reciprocal is
     * then normal.
     */
    private static final long ATAN_HIGH = Double.doubleToRawLongBits(0x1.0p990);
    /** Arc tangent cold path: both magnitudes below 2^-400 are scaled up. */
    private static final long ATAN_SMALL = Double.doubleToRawLongBits(0x1.0p-400);
    /**
     * Difference of the magnitude bits for an extreme ratio. The bits difference divided by 2^52
     * is log2 of the ratio to within 0.0861: a difference of at least 54 * 2^52 is a ratio above 2^53.91.
     */
    private static final long ATAN_RATIO = 54L << 52;
    /** atanpi(x) is +/-0.5 for |x| >= 2^54 (the correctly rounded switch is at 2^55/pi = 2^53.35). */
    private static final long ATAN_LARGE = Double.doubleToRawLongBits(0x1.0p54);

    // Arc sine: asinpi(x) = g(x) for |x| <= 1/2, and with s = sqrt((1 - |x|) / 2),
    // asinpi(|x|) = 1/2 - 2 g(s) for |x| > 1/2, where g(x) = asin(x) / pi is an odd polynomial.

    /** asinpi(x) = x / pi for {@code |x| < 2^-54} (the next term is below 2^-110 relative). */
    private static final long ASIN_TINY = Double.doubleToRawLongBits(0x1.0p-54);
    /** 1/pi to 26 bits: {@code ASIN_IP_H * v} is exact for a 26-bit {@code v}. */
    private static final double ASIN_IP_H = 0x1.45f3068p-2;
    /** 1/pi - ASIN_IP_H (the sum is 1/pi to about 2^-80 relative). */
    private static final double ASIN_IP_X = 0x1.727220a94fe14p-28;
    /** Coefficient c3 of the arc sine kernel. */
    private static final double ASIN_C3 = 0x1.b2995e7b7b6p-5;
    /** High 17 bits of ASIN_C3: {@code ASIN_C3_H * t^3} is exact for a 12-bit {@code t}. */
    private static final double ASIN_C3_H = 0x1.b299p-5;
    /** ASIN_C3 - ASIN_C3_H (exact). */
    private static final double ASIN_C3_L = 0x1.79eded8p-23;
    /**
     * asinpi reconstruction multiplier for {@code |x| <= 1/2} indexed by {@code signbit(x)}:
     * asinpi(x) = m g(|x|).
     */
    private static final double[] ASIN_M_SMALL = {1, -1};
    /**
     * asinpi reconstruction constant for {@code |x| > 1/2} indexed by {@code signbit(x)}:
     * asinpi(x) = c0 + m g(s).
     */
    private static final double[] ASIN_C0_LARGE = {0.5, -0.5};
    /** asinpi reconstruction multiplier for {@code |x| > 1/2} indexed by {@code signbit(x)}. */
    private static final double[] ASIN_M_LARGE = {-2, 2};
    /**
     * acospi reconstruction multiplier for {@code |x| <= 1/2} indexed by {@code signbit(x)}:
     * acospi(x) = 1/2 + m g(|x|).
     */
    private static final double[] ACOS_M_SMALL = {-1, 1};
    /**
     * acospi reconstruction constant for {@code |x| > 1/2} indexed by {@code signbit(x)}:
     * acospi(x) = c0 + m g(s).
     */
    private static final double[] ACOS_C0_LARGE = {0, 1};
    /** acospi reconstruction multiplier for {@code |x| > 1/2} indexed by {@code signbit(x)}. */
    private static final double[] ACOS_M_LARGE = {2, -2};

    /** No instances. */
    private ArcTrigPi() {}

    /**
     * Computes {@code c0 + m * g(ah + alo)} where {@code g(x) = asin(x) / pi} for
     * {@code |a| <= 1/2}. The argument is an exact 26-bit head {@code ah} and a remainder
     * {@code alo}; {@code a} is the argument rounded to a double and {@code z = a^2} (rounded).
     *
     * <p>The kernel is {@code g(x) = x / pi + c3 x^3 + x^5 P(x^2)}. The two leading terms are exact
     * products: {@code ah * ASIN_IP_H} (26 x 26 bits) and {@code ASIN_C3_H * t^3} with {@code t}
     * the high 12 bits of {@code a} (17 x 36 bits), summed with Fast2Sum
     * ({@code c3 a^2 <= 0.0144 < 1/pi}). The remaining terms are below 2^-7 of the result
     * and are added in double precision: the remainders of the argument and of 1/pi, the
     * remainder {@code c3 (a^3 - t^3)} and the polynomial.
     *
     * <p>The constant {@code c0} is 0, +/-0.5 or 1, and the multiplier {@code m} is +/-1 or +/-2;
     * when {@code c0} is non-zero {@code |c0| >= |m g|}. The reconstruction is exact before the
     * final sum.
     *
     * @param a Argument rounded to a double.
     * @param ah High 26 bits of the argument.
     * @param alo Argument minus {@code ah}.
     * @param z a^2 (rounded).
     * @param c0 Reconstruction constant.
     * @param m Reconstruction multiplier.
     * @return c0 + m * g(ah + alo)
     */
    private static double asinKernel(double a, double ah, double alo, double z, double c0, double m) {
        final double t = Double.longBitsToDouble(Double.doubleToRawLongBits(ah) & MathSupport.HIGH12);
        // Leading terms a / pi + c3 a^3: exact products and Fast2Sum (|k| < |h|)
        final double h = ah * ASIN_IP_H;
        final double k = ASIN_C3_H * (t * t * t);
        final double hk = h + k;
        final double e = (h - hk) + k;
        // a^3 - t^3 = (a - t)(a^2 + a t + t^2)
        final double d3 = (a - t) * (z + t * (a + t));
        // Argument beyond a (non-zero only for the square root argument)
        final double al = alo - (a - ah);
        final double gl = e + (alo * ASIN_IP_H + a * ASIN_IP_X + al * (3 * ASIN_C3 * z) +
            (ASIN_C3_H * d3 + ASIN_C3_L * (a * z)) + a * z * z * asinPoly(z));
        // c0 + m (hk + gl): m is a power of 2 (exact); Fast2Sum as c0 = 0 or |c0| >= |m hk|
        final double sh = m * hk;
        final double r = c0 + sh;
        return r + ((sh - (r - c0)) + m * gl);
    }

    /**
     * Computes the low part of {@code sqrt(z) = sh + low} for {@code s = Math.sqrt(z)} and
     * {@code sh} the high 26 bits of {@code s}.
     *
     * <p>Uses the difference of two squares: {@code z - sh^2 = (sqrt(z) - sh) (sqrt(z) + sh)}.
     * The numerator is exact: {@code sh^2} is exact, and so is {@code z - sh^2} (Sterbenz). Using
     * {@code s} for {@code sqrt(z)} in the divisor has a negligible effect on the low part.
     *
     * @param z Argument (positive, normal).
     * @param s sqrt(z) rounded to a double.
     * @param sh High 26 bits of {@code s}.
     * @return sqrt(z) - sh
     */
    private static double sqrtRemainder(double z, double s, double sh) {
        return (z - sh * sh) / (s + sh);
    }

    /**
     * Compute the polynomial of the arc sine kernel: {@code c5 + c7 z + ... + c29 z^12}.
     *
     * @param z x^2
     * @return the polynomial
     */
    private static double asinPoly(double z) {
        // Minimax polynomial fitted with Sollya 8.0 fpminimax.
        // asin(x) / pi = x / pi + c3 x^3 + x^5 P(x^2), degree 29:
        // relative error of the fit < 2^-63.6 on x in [2^-40, 1/2].
        // Evaluated using an Estrin split polynomial
        final double z2 = z * z;
        final double z4 = z2 * z2;
        final double z8 = z4 * z4;
        return (((0x1.8723a1d5893c5p-6 + 0x1.d1a452f1711dfp-7 * z) +
                 (0x1.3ce52a5df8b19p-7 + 0x1.d2b333c2bef49p-8 * z) * z2) +
                ((0x1.69fee0feb6a7bp-8 + 0x1.234130933a3d1p-8 * z) +
                 (0x1.e364f3560a583p-9 + 0x1.8b8b6fa403f01p-9 * z) * z2) * z4) +
               (((0x1.a243bf99a1fbcp-9 + 0x1.a6a9bb025132ep-13 * z) +
                 (0x1.0404cf69a7a33p-7 + -0x1.1212f557350cfp-7 * z) * z2) +
                0x1.5fa70b705d089p-7 * z4) * z8;
    }

    /**
     * Implementation of {@link StandardMath#asinpi(double)}.
     *
     * @param x the argument
     * @return the arc sine of x
     */
    static double asinpi(double x) {
        final long bx = Double.doubleToRawLongBits(x);
        final long ax = bx & Long.MAX_VALUE;
        // Unsigned compare: |x| < 2^-54 or |x| >= 1 (including infinite and NaN)
        if (((ax - ASIN_TINY) | (MathSupport.ONE - 1 - ax)) < 0) {
            if (ax >= MathSupport.ONE) {
                return ax == MathSupport.ONE ? Math.copySign(0.5, x) : Double.NaN;
            }
            return ax == 0 ? x : Math.copySign(tinyRatio(Math.abs(x), 1), x);
        }
        // The tables include the sign of the result
        final int i = (int) (bx >>> 63);
        final double a = Math.abs(x);
        if (a <= 0.5) {
            final double ah = Double.longBitsToDouble(Double.doubleToRawLongBits(a) & MathSupport.HIGH26);
            return asinKernel(a, ah, a - ah, a * a, 0, ASIN_M_SMALL[i]);
        }
        final double z = (1 - a) * 0.5;
        final double s = Math.sqrt(z);
        final double sh = Double.longBitsToDouble(Double.doubleToRawLongBits(s) & MathSupport.HIGH26);
        return asinKernel(s, sh, sqrtRemainder(z, s, sh), z, ASIN_C0_LARGE[i], ASIN_M_LARGE[i]);
    }

    /**
     * Implementation of {@link StandardMath#acospi(double)}.
     *
     * @param x the argument
     * @return the arc cosine of x
     */
    static double acospi(double x) {
        final long bx = Double.doubleToRawLongBits(x);
        final long ax = bx & Long.MAX_VALUE;
        // Unsigned compare: |x| < 2^-54 or |x| >= 1 (including infinite and NaN)
        if (((ax - ASIN_TINY) | (MathSupport.ONE - 1 - ax)) < 0) {
            if (ax >= MathSupport.ONE) {
                return ax == MathSupport.ONE ? (bx < 0 ? 1 : 0) : Double.NaN;
            }
            return 0.5;
        }
        final int i = (int) (bx >>> 63);
        final double a = Math.abs(x);
        if (a <= 0.5) {
            final double ah = Double.longBitsToDouble(Double.doubleToRawLongBits(a) & MathSupport.HIGH26);
            return asinKernel(a, ah, a - ah, a * a, 0.5, ACOS_M_SMALL[i]);
        }
        final double z = (1 - a) * 0.5;
        final double s = Math.sqrt(z);
        final double sh = Double.longBitsToDouble(Double.doubleToRawLongBits(s) & MathSupport.HIGH26);
        return asinKernel(s, sh, sqrtRemainder(z, s, sh), z, ACOS_C0_LARGE[i], ACOS_M_LARGE[i]);
    }

    /**
     * Implementation of {@link StandardMath#atanpi(double)}.
     *
     * @param x the argument
     * @return the arc tangent of x
     */
    static double atanpi(double x) {
        final long bx = Double.doubleToRawLongBits(x);
        final long ax = bx & Long.MAX_VALUE;
        // Unsigned compare: |x| < 2^-100 or |x| >= 2^54 (including infinite and NaN)
        if (((ax - MathSupport.TINY) | (ATAN_LARGE - 1 - ax)) < 0) {
            if (ax >= ATAN_LARGE) {
                return ax > MathSupport.INF ? Double.NaN : Math.copySign(0.5, x);
            }
            return ax == 0 ? x : Math.copySign(tinyRatio(Math.abs(x), 1), x);
        }
        final double a = Math.abs(x);
        final int sign = (int) (bx >>> 63);
        if (ax <= MathSupport.ONE) {
            final double ah = Double.longBitsToDouble(ax & MathSupport.HIGH26);
            return atanKernel(a, ah, a - ah, 0, ATAN2_SIGN[sign]);
        }
        // |x| > 1: atanpi(|x|) = 0.5 - atanpi(1/|x|). The tables include the sign of the result
        // (non-zero on this path).
        return atanRatio(1, a, ax, ATAN2_C0[4 | sign], ATAN2_SIGN[4 | sign]);
    }

    /**
     * Implementation of {@link StandardMath#atan2pi(double, double)}.
     *
     * @param y the ordinate coordinate
     * @param x the abscissa coordinate
     * @return the theta component of the point (r, theta) in polar coordinates that
     */
    static double atan2pi(double y, double x) {
        final long by = Double.doubleToRawLongBits(y);
        final long ay = by & Long.MAX_VALUE;
        final long bx = Double.doubleToRawLongBits(x);
        final long ax = bx & Long.MAX_VALUE;
        final boolean swap = ay > ax;
        final long hi = swap ? ay : ax;
        final long lo = swap ? ax : ay;
        // Single test for: smaller magnitude < 2^-900 (including zero), larger magnitude >= 2^990
        // (including infinite and NaN), or an extreme ratio
        if (((lo - ATAN_LOW) | (ATAN_HIGH - 1 - hi) | (ATAN_RATIO - 1 - (hi - lo))) < 0) {
            return atan2piCold(y, x);
        }
        // Octant: atanpi(a/b) for |y| <= |x|; 0.5 - atanpi(b/a) for |y| > |x|; 1 - ... for x < 0.
        // The tables include the sign of y (the result is non-zero on this path).
        final int i = (swap ? 4 : 0) | (int) ((bx >>> 63) << 1) | (int) (by >>> 63);
        return atanRatio(Double.longBitsToDouble(lo), Double.longBitsToDouble(hi), hi, ATAN2_C0[i], ATAN2_SIGN[i]);
    }

    /**
     * Computes atan2pi for the cold path: NaN, zero or infinite arguments, an extreme ratio of the
     * arguments, or arguments that require scaling.
     *
     * @param y the ordinate coordinate
     * @param x the abscissa coordinate
     * @return the theta component of the point (r, theta)
     */
    private static double atan2piCold(double y, double x) {
        if (x != x || y != y) {
            return Double.NaN;
        }
        final long by = Double.doubleToRawLongBits(y);
        final long bx = Double.doubleToRawLongBits(x);
        long ay = by & Long.MAX_VALUE;
        long ax = bx & Long.MAX_VALUE;
        final int sx = (int) (bx >>> 63);
        final int cy = magnitudeClass(ay);
        final int cx = magnitudeClass(ax);
        if (cy != 1 || cx != 1) {
            return Math.copySign(ATAN2_SPECIAL[cy * 6 + cx * 2 + sx], y);
        }
        // The swap, the signs and the ratio are unchanged by scaling both arguments by 2^k
        final boolean swap = ay > ax;
        double a = Math.abs(y);
        double b = Math.abs(x);
        final boolean extreme;
        if (ay < ATAN_SMALL && ax < ATAN_SMALL) {
            // Both small: scale up (exact). The larger is now in [2^-74, 2^600) and the smaller is normal.
            a = scaleUp(a);
            b = scaleUp(b);
            ay = Double.doubleToRawLongBits(a);
            ax = Double.doubleToRawLongBits(b);
            extreme = false;
        } else {
            // The larger is at least 2^-400: a subnormal smaller magnitude is a ratio above 2^622
            extreme = Math.min(ay, ax) < MathSupport.MIN_NORMAL;
        }
        final long hi = swap ? ay : ax;
        final long lo = swap ? ax : ay;
        if (extreme || hi - lo >= ATAN_RATIO) {
            // Extreme ratio: the smaller argument acts as zero, except for the result y / (pi x)
            if (swap) {
                return Math.copySign(0.5, y);
            }
            if (sx != 0) {
                return Math.copySign(1.0, y);
            }
            return Math.copySign(tinyRatio(a, b), y);
        }
        // Not extreme: either scaled up (now in the hot path range), or hi >= 2^990 (the hot path upper
        // bound) with a ratio below 2^54.1, so lo > 2^935. Scaling both by 2^-600 is then exact (the
        // results stay normal) and returns them to the hot path range.
        if (hi >= ATAN_HIGH) {
            a *= 0x1.0p-600;
            b *= 0x1.0p-600;
        }
        final int i = (swap ? 4 : 0) | (sx << 1) | (int) (by >>> 63);
        final double num = swap ? b : a;
        final double den = swap ? a : b;
        return atanRatio(num, den, Double.doubleToRawLongBits(den), ATAN2_C0[i], ATAN2_SIGN[i]);
    }

    /**
     * Computes {@code a * 2^1000} (exact) without arithmetic on a subnormal value.
     *
     * @param a Value in {@code (0, 2^-400)}.
     * @return a * 2^1000
     */
    private static double scaleUp(double a) {
        final long bits = Double.doubleToRawLongBits(a);
        // The bits of a subnormal as an integer are a * 2^1074
        return bits < MathSupport.MIN_NORMAL ? bits * 0x1.0p-74 : a * 0x1.0p1000;
    }

    /**
     * Gets the class of a magnitude (the bits of a non-NaN absolute value).
     *
     * @param a Magnitude bits.
     * @return 0 for zero, 1 for finite non-zero, 2 for infinite
     */
    private static int magnitudeClass(long a) {
        // a >= 0: (-a) >>> 63 is 1 for a != 0 (zero negates to zero); (INF - 1 - a) >>> 63 is 1 for a >= INF
        return (int) ((-a) >>> 63) + (int) ((MathSupport.INF - 1 - a) >>> 63);
    }

    /**
     * Computes {@code c0 + sign * atanpi(a / b)} for {@code 0 < a <= b}.
     *
     * <p>The ratio is {@code th + tl} with {@code th} the high 26 bits of the rounded ratio. The
     * remainder {@code a - th b} is computed without a two-product: with {@code bh} the high 26 bits of
     * {@code b}, the products {@code th bh} and {@code th (b - bh)} are exact, and so is {@code a - th bh}
     * (Sterbenz).
     *
     * <p>Requires {@code a} and {@code b} in {@code [2^-900, 2^990)} with {@code a / b >= 2^-54}, or
     * {@code a = 1} with {@code b} in {@code (1, 2^54)}.
     *
     * @param a Smaller magnitude.
     * @param b Larger magnitude.
     * @param bb Bits of {@code b}.
     * @param c0 Reconstruction constant.
     * @param sign Reconstruction sign (+/-1).
     * @return c0 + sign * atanpi(a / b)
     */
    private static double atanRatio(double a, double b, long bb, double c0, double sign) {
        final double r = 1 / b;
        final double t = a * r;
        final double th = Double.longBitsToDouble(Double.doubleToRawLongBits(t) & MathSupport.HIGH26);
        final double bh = Double.longBitsToDouble(bb & MathSupport.HIGH26);
        final double tl = ((a - th * bh) - th * (b - bh)) * r;
        return atanKernel(t, th, tl, c0, sign);
    }

    /**
     * Computes {@code c0 + sign * atanpi(th + tl)} for an argument in {@code [2^-100, 1]}.
     *
     * <p>Uses the nearest table point {@code c = k/64} and {@code h = t - c}. The leading term is the
     * product of the high part of the derivative (26 bits) and {@code th - c}. Both the difference and the
     * product are exact: {@code c/2 <= th <= 2c}, or {@code c = 0}. The other terms are smaller by a factor
     * of about {@code 2^-7} and use {@code t} rounded to a double. The constant and the leading term are
     * added with their rounding errors.
     *
     * @param t Argument rounded to a double.
     * @param th High 26 bits of the argument.
     * @param tl Remainder of the argument.
     * @param c0 Reconstruction constant: 0, +/-0.5 or +/-1.
     * @param sign Reconstruction sign (+/-1); the opposite sign to a non-zero {@code c0}.
     * @return c0 + sign * atanpi(th + tl)
     */
    private static double atanKernel(double t, double th, double tl, double c0, double sign) {
        // Nearest multiple of 1/64 without a conversion to an integer
        final double m = t + ATAN_ROUND;
        final double c = m - ATAN_ROUND;
        final int i = (int) Double.doubleToRawLongBits(m) * ATAN_ROW;
        final double h = t - c;
        final double h2 = h * h;
        final double p = (ATAN_TABLE[i + 4] + h * ATAN_TABLE[i + 5]) +
            h2 * ((ATAN_TABLE[i + 6] + h * ATAN_TABLE[i + 7]) +
            h2 * (ATAN_TABLE[i + 8] + h * ATAN_TABLE[i + 9]));
        final double lead = ATAN_TABLE[i + 2] * (th - c);
        final double rest = ATAN_TABLE[i + 2] * tl + h * (ATAN_TABLE[i + 3] + h * p);
        // c0 + sign * atanpi(c) (Fast2Sum: |c0| > atanpi(c) or c0 = 0)
        final double g = sign * ATAN_TABLE[i];
        final double s0 = c0 + g;
        // Add the leading term (Fast2Sum: |s0| > |lead| or s0 = 0)
        final double v = sign * lead;
        final double s = s0 + v;
        return s + ((v - (s - s0)) + ((g - (s0 - c0)) + sign * (ATAN_TABLE[i + 1] + rest)));
    }

    /**
     * Computes {@code a / (pi * b)} correctly rounded for a ratio {@code a / b < 2^-53}, where
     * atanpi(a / b) (and asinpi for {@code b = 1}) equals {@code a / (pi b)} beyond double precision.
     * Includes subnormal results.
     *
     * <p>Scaling uses the exponent bits. There is no floating-point arithmetic on subnormal
     * values as this is very slow on some platforms (e.g. x86).
     *
     * @param a Numerator (positive, finite, may be subnormal).
     * @param b Denominator (positive, normal).
     * @return a / (pi * b)
     */
    private static double tinyRatio(double a, double b) {
        long ba = Double.doubleToRawLongBits(a);
        final long bb = Double.doubleToRawLongBits(b);
        // Exponent e of the ratio of the significands: a / b = (a2 / b2) * 2^e
        int e = 0;
        // The bits of a subnormal x as an integer are x * 2^1074: the conversion is exact and normal
        if (ba < MathSupport.MIN_NORMAL) {
            ba = Double.doubleToRawLongBits((double) ba);
            e -= 1074;
        }
        e += (int) (ba >>> 52) - (int) (bb >>> 52);
        // Scale the significands to [1, 2) (exact)
        final double a2 = Double.longBitsToDouble((ba & MathSupport.MANTISSA) | MathSupport.ONE);
        final double b2 = Double.longBitsToDouble((bb & MathSupport.MANTISSA) | MathSupport.ONE);
        // q = a2 / b2 as a double-double
        final double q = a2 / b2;
        final double pq = q * b2;
        final double ql = ((a2 - pq) - MathSupport.productLow(q, b2, pq)) / b2;
        // w = q / pi as a double-double
        final double qh = Double.longBitsToDouble(Double.doubleToRawLongBits(q) & MathSupport.HIGH26);
        final double lead = INV_PI_H * qh;
        final double rest = INV_PI_H * (q - qh) + INV_PI_L * q + INV_PI * ql;
        final double wh = lead + rest;
        final double wl = (lead - wh) + rest;
        return MathSupport.scaleTiny(wh, wl, e);
    }
}
