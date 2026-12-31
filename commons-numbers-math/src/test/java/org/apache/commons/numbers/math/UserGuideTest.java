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

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tests for examples contained in the user guide.
 */
class UserGuideTest {

    @Test
    void testMath1() {
        double a = StandardMath.sinpi(1);
        double b = Math.sin(Math.PI);
        Assertions.assertEquals(0.0, a);
        // Results from Math can vary by 1 ulp between platforms
        Assertions.assertEquals(1.2246467991473532E-16, b, Math.ulp(b));

        double c = StandardMath.log2(0x1.0p29);
        double d = Math.log(0x1.0p29) / Math.log(2);
        Assertions.assertEquals(29, c);
        Assertions.assertEquals(29.000000000000004, d, 3 * Math.ulp(d));

        double e = StandardMath.rootn(-27, 3);
        double f = Math.pow(-27, 1.0 / 3);
        Assertions.assertEquals(-3, e);
        Assertions.assertEquals(Double.NaN, f);
    }
}
