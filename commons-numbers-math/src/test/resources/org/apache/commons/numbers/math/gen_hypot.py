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


"""Reference data for hypot.

Writes hypot.csv, hypot_extreme.csv and hypot_overflow.csv (columns x, y, hypot(x, y)); 36 significant digits. mpmath uses the exact binary
values of the arguments.

Usage: python -I gen_hypot.py <output directory>
"""
import math
import random
import sys
from mpmath import mp, mpf, hypot, nstr, sqrt

mp.dps = 60

# The licence header of this file is used for the data files
with open(__file__) as f:
    LICENSE = f.read().split('\n\n')[0] + '\n'


def write(path, title, description, columns, recipe, seed, rows):
    import mpmath
    with open(path, 'w') as f:
        f.write(LICENSE)
        f.write('\n# ' + title + '\n')
        for line in description:
            f.write('# ' + line + '\n')
        f.write('# Columns: ' + columns + '\n')
        f.write('# Created using mpmath (%s) with gen_hypot.py (random.seed(%d)):\n' % (mpmath.__version__, seed))
        f.write('# mp.dps = 60\n')
        for line in recipe:
            f.write('# ' + line + '\n')
        for row in rows:
            f.write(row + '\n')


out = sys.argv[1]

seed = 1
random.seed(seed)
xys = [(random.uniform(-1, 1), random.uniform(-1, 1)) for _ in range(500)]
write(out + '/hypot.csv', 'Reference values for hypot(x, y).',
      ['x, y: 500 random pairs, each uniform in [-1, 1].'],
      'x, y, hypot(x, y)',
      ["print(f'{x!r}, {y!r}, {nstr(hypot(mpf(x), mpf(y)), 36)}')"],
      seed, ['%r, %r, %s' % (x, y, nstr(hypot(mpf(x), mpf(y)), 36)) for x, y in xys])

seed = 2
random.seed(seed)


def sign(v):
    return v if random.random() < 0.5 else -v


def mag(e0, e1):
    # Random significand with an exponent uniform in [e0, e1); sub-normal below 2^-1022
    return math.ldexp(random.uniform(1, 2), random.randrange(e0, e1))


xys = []
# Both log-uniform over the full range (mostly large gaps)
xys += [(sign(mag(-1074, 1023)), sign(mag(-1074, 1023))) for _ in range(100)]
# Both sub-normal (uniform significand bits)
xys += [(sign(random.randrange(1, 1 << 52) * 2.0**-1074), sign(random.randrange(1, 1 << 52) * 2.0**-1074))
        for _ in range(100)]
# Near the scaling thresholds 2^-450, 2^-500 and 2^500: ratio up to 2^-30
for _ in range(100):
    x = mag(*random.choice([(-505, -440), (490, 510)]))
    xys.append((sign(x), sign(x * random.uniform(0.5, 1) * 2.0**-random.randrange(0, 31))))
# Large and near the normal / sub-normal boundary: ratio up to 2^-30
for _ in range(100):
    x = mag(*random.choice([(1000, 1023), (-1030, -1015)]))
    xys.append((sign(x), sign(x * random.uniform(0.5, 1) * 2.0**-random.randrange(0, 31))))
# Close to the exponent gap of the early return (ratio 2^-25 to 2^-29)
for _ in range(100):
    x = mag(-20, 20)
    xys.append((sign(x), sign(x * random.uniform(0.5, 1) * 2.0**-random.randrange(25, 29))))
random.shuffle(xys)
write(out + '/hypot_extreme.csv', 'Reference values for hypot(x, y) for extreme arguments.',
      ['x, y: 500 random pairs: 100 log-uniform over the full range; 100 both sub-normal;',
       '100 near the scaling thresholds 2^-450, 2^-500 and 2^500; 100 large or near the sub-normal',
       'boundary; 100 with a ratio near 2^-27. The ratio |y/x| is at most 1 or a power-of-2 range.'],
      'x, y, hypot(x, y)',
      ["print(f'{x!r}, {y!r}, {nstr(hypot(mpf(x), mpf(y)), 36)}')"],
      seed, ['%r, %r, %s' % (x, y, nstr(hypot(mpf(x), mpf(y)), 36)) for x, y in xys])

# Results on both sides of the overflow limit
seed = 3
random.seed(seed)
limit = mpf(2) ** 1024
ulp = mpf(2) ** 971
xys = []
while len(xys) < 500:
    x = 2.0**1023 * random.uniform(0.2, 1.4142)
    y = float(sqrt((limit + random.uniform(-4, 4) * ulp) ** 2 - mpf(x) ** 2))
    if abs(hypot(mpf(x), mpf(y)) - limit) <= 4 * ulp:
        xys.append((sign(x), sign(y)))
write(out + '/hypot_overflow.csv', 'Reference values for hypot(x, y) at the overflow limit.',
      ['x, y: 500 random pairs: |x| uniform in 2^1023 * [0.2, 1.4142], |y| ~ sqrt(2^2048 - x^2).',
       'Values with a result that is not within 4 ulp of 2^1024 are excluded.'],
      'x, y, hypot(x, y)',
      ["print(f'{x!r}, {y!r}, {nstr(hypot(mpf(x), mpf(y)), 36)}')"],
      seed, ['%r, %r, %s' % (x, y, nstr(hypot(mpf(x), mpf(y)), 36)) for x, y in xys])
