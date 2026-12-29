# Licensed to the Apache Software Foundation (ASF) under one or more
# contributor license agreements.  See the NOTICE file distributed with
# this work for additional information regarding copyright ownership.
# The ASF licenses this file to You under the Apache License, Version 2.0
# (the "License"); you may not use this file except in compliance with
# the License.  You may obtain a copy of the License at
#
#     http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.


"""Reference data for sinpi, cospi, tanpi and cotpi.

Writes sincostanpi.csv, sincostanpi_tiny.csv, sincostanpi_subnormal.csv and sincostanpi_large.csv
(columns x, sin(pi x), cos(pi x), tan(pi x), cot(pi x); 36 significant digits).
mpmath sinpi / cospi use the exact binary value of x (no rounding of pi x).

Usage: python -I gen_sincostanpi.py <output directory>
"""
import random
import struct
import sys
from mpmath import mp, mpf, sinpi, cospi, nstr

mp.dps = 60

# The licence header of this file is used for the data files
with open(__file__) as f:
    LICENSE = f.read().split('\n\n')[0] + '\n'

RECIPE = """\
# Columns: x, sin(pi x), cos(pi x), tan(pi x), cot(pi x)
# Created using mpmath ({version}) with gen_sincostanpi.py (random.seed({seed})):
# mp.dps = 60
# s = sinpi(mpf(x)); c = cospi(mpf(x))
# print(f'{{x!r}}, {{nstr(s, 36)}}, {{nstr(c, 36)}}, {{nstr(s / c, 36)}}, {{nstr(c / s, 36)}}')
"""


def from_bits(b):
    return struct.unpack('<d', struct.pack('<q', b))[0]


def sign(x):
    return x if random.random() < 0.5 else -x


def write(path, description, seed, xs):
    import mpmath
    with open(path, 'w') as f:
        f.write(LICENSE)
        f.write('\n# Reference values for sinpi, cospi, tanpi and cotpi.\n')
        for line in description:
            f.write('# ' + line + '\n')
        f.write(RECIPE.format(version=mpmath.__version__, seed=seed))
        for x in xs:
            s = sinpi(mpf(x))
            c = cospi(mpf(x))
            f.write('%r, %s, %s, %s, %s\n' % (x, nstr(s, 36), nstr(c, 36), nstr(s / c, 36), nstr(c / s, 36)))


out = sys.argv[1]

# Tiny normal x: the tiny path (below 2^-100) and the kernels above
seed = 1
random.seed(seed)
xs = [sign(2.0 ** random.uniform(-1022, -90)) for _ in range(400)]
# Both sides of the threshold 2^-100
xs += [sign(2.0 ** random.uniform(-102, -98)) for _ in range(100)]
write(out + '/sincostanpi_tiny.csv',
      ['x: 500 random normal values: 400 with |x| log-uniform in [2^-1022, 2^-90); 100 with',
       '|x| log-uniform in [2^-102, 2^-98) (both sides of 2^-100). Random sign.'], seed, xs)

# Sub-normal x: sin and tan are sub-normal; cot overflows for |x| <= 0x0.145f306dc9c88p-1022
seed = 2
random.seed(seed)
xs = [sign(from_bits(random.randrange(1, 1 << 52))) for _ in range(250)]
xs += [sign(from_bits(int(2.0 ** random.uniform(0, 52)))) for _ in range(200)]
# Both sides of the cot overflow threshold
x0 = 0x145f306dc9c88
xs += [sign(from_bits(x0 + random.randrange(-1000, 1000))) for _ in range(50)]
write(out + '/sincostanpi_subnormal.csv',
      ['x: 500 random sub-normal values: uniform bits, log-uniform magnitude, and either',
       'side of the cot overflow threshold 0x0.145f306dc9c88p-1022. Random sign.'], seed, xs)

# Large x: the kernel path up to 2^50 and the octant table above; 2x is not an integer (no zeros or poles)
seed = 3
random.seed(seed)
xs = []
while len(xs) < 400:
    x = 2.0 ** random.uniform(20, 50)
    if (2 * x) % 1 != 0:
        xs.append(sign(x))
# Quarter values n + 1/4, n + 3/4 below 2^50 (kernel path, r = +/-1/4) and above (octant table)
for lo in (2 ** 49, 2 ** 50):
    for _ in range(50):
        xs.append(sign(random.randrange(lo, 2 * lo) + random.choice((0.25, 0.75))))
write(out + '/sincostanpi_large.csv',
      ['x: 500 random values: |x| log-uniform in [2^20, 2^50) with 2x not an integer, and',
       'quarter values n + 1/4, n + 3/4 in [2^49, 2^51). Random sign.'], seed, xs)

# General x
seed = 4
random.seed(seed)
write(out + '/sincostanpi.csv', ['x: 500 random values, uniform in [-2, 2].'], seed,
      [random.uniform(-2, 2) for _ in range(500)])
