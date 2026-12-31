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


"""Reference data for asinpi, acospi, atanpi and atan2pi.

Writes arc_sincostanpi.csv (columns x, asin(x)/pi, acos(x)/pi, atan(x)/pi), asinpi_tiny.csv and
asinpi_one.csv (columns x, asin(x)/pi, acos(x)/pi), atanpi_tiny.csv,
atanpi_large.csv (columns x, atan(x)/pi), atan2pi.csv and atan2pi_extreme.csv (columns y, x, atan2(y, x)/pi);
36 significant digits. mpmath uses the exact binary values of the arguments.

Usage: python -I gen_arcpi.py <output directory>
"""
import random
import sys
from mpmath import mp, mpf, asin, acos, atan, atan2, pi, nstr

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
        f.write('# Created using mpmath (%s) with gen_arcpi.py (random.seed(%d)):\n' % (mpmath.__version__, seed))
        f.write('# mp.dps = 60\n')
        for line in recipe:
            f.write('# ' + line + '\n')
        for row in rows:
            f.write(row + '\n')


def s(v):
    return nstr(v, 36)


def sign(x):
    return x if random.random() < 0.5 else -x


out = sys.argv[1]

seed = 1
random.seed(seed)
xs = [random.uniform(-1, 1) for _ in range(500)]
write(out + '/arc_sincostanpi.csv', 'Reference values for asinpi, acospi and atanpi.',
      ['x: 500 random values, uniform in [-1, 1].'],
      'x, asin(x) / pi, acos(x) / pi, atan(x) / pi',
      ["x = mpf(x); print(f'{x!r}, {nstr(asin(x) / pi, 36)}, {nstr(acos(x) / pi, 36)}, "
       "{nstr(atan(x) / pi, 36)}')"],
      seed, ['%r, %s, %s, %s' % (x, s(asin(mpf(x)) / pi), s(acos(mpf(x)) / pi), s(atan(mpf(x)) / pi)) for x in xs])

seed = 2
random.seed(seed)
xs = [sign(2.0 ** random.uniform(0, 60)) for _ in range(500)]
write(out + '/atanpi_large.csv', 'Reference values for atanpi.',
      ['x: 500 random values: |x| log-uniform in [1, 2^60). Random sign.'],
      'x, atan(x) / pi',
      ["print(f'{x!r}, {nstr(atan(mpf(x)) / pi, 36)}')"],
      seed, ['%r, %s' % (x, s(atan(mpf(x)) / pi)) for x in xs])

seed = 3
random.seed(seed)
ys = [(random.uniform(-1, 1), random.uniform(-1, 1)) for _ in range(500)]
write(out + '/atan2pi.csv', 'Reference values for atan2pi(y, x).',
      ['y, x: 500 random pairs, each uniform in [-1, 1].'],
      'y, x, atan2(y, x) / pi',
      ["print(f'{y!r}, {x!r}, {nstr(atan2(mpf(y), mpf(x)) / pi, 36)}')"],
      seed, ['%r, %r, %s' % (y, x, s(atan2(mpf(y), mpf(x)) / pi)) for y, x in ys])

seed = 4
random.seed(seed)
xs = [sign(2.0 ** random.uniform(-1074, -90)) for _ in range(400)]
xs += [sign(2.0 ** random.uniform(-102, -98)) for _ in range(100)]
write(out + '/atanpi_tiny.csv', 'Reference values for atanpi.',
      ['x: 500 random values: 400 with |x| log-uniform in [2^-1074, 2^-90) (sub-normal and',
       'tiny x; the tiny path is below 2^-100); 100 with |x| log-uniform in [2^-102, 2^-98)',
       '(both sides of 2^-100). Random sign.'],
      'x, atan(x) / pi',
      ["print(f'{x!r}, {nstr(atan(mpf(x)) / pi, 36)}')"],
      seed, ['%r, %s' % (x, s(atan(mpf(x)) / pi)) for x in xs])

seed = 5
random.seed(seed)
ys = []
for _ in range(150):
    # |y| << |x|: ratio 2^-1100 .. 2^-50 (tiny or sub-normal results for x > 0)
    x = sign(random.uniform(0.5, 1) * 2.0 ** random.randrange(-1000, 1000))
    y = sign(abs(x) * 2.0 ** random.uniform(-1100, -50))
    if y == 0:
        y = sign(5e-324)
    ys.append((y, x))
for _ in range(150):
    # ratios near the constant results (2^52 .. 2^56), both directions
    y = sign(random.uniform(0.5, 1) * 2.0 ** random.randrange(-200, 200))
    x = sign(abs(y) * 2.0 ** (random.choice((-1, 1)) * random.uniform(52, 56)))
    ys.append((y, x))
for _ in range(100):
    # sub-normal and small normal arguments
    ys.append((sign(2.0 ** random.uniform(-1074, -990)), sign(2.0 ** random.uniform(-1074, -990))))
for _ in range(100):
    # huge arguments
    ys.append((sign(2.0 ** random.uniform(990, 1023.99)), sign(2.0 ** random.uniform(990, 1023.99))))
write(out + '/atan2pi_extreme.csv', 'Reference values for atan2pi(y, x).',
      ['y, x: 500 random pairs, random signs: 150 with |y/x| log-uniform in [2^-1100, 2^-50)',
       '(tiny and sub-normal results for x > 0); 150 with |y/x| or |x/y| log-uniform in [2^52, 2^56)',
       '(results near 0.5 and 1); 100 with |y| and |x| log-uniform in [2^-1074, 2^-990);',
       '100 with |y| and |x| log-uniform in [2^990, 2^1024).'],
      'y, x, atan2(y, x) / pi',
      ["print(f'{y!r}, {x!r}, {nstr(atan2(mpf(y), mpf(x)) / pi, 36)}')"],
      seed, ['%r, %r, %s' % (y, x, s(atan2(mpf(y), mpf(x)) / pi)) for y, x in ys])

seed = 6
random.seed(seed)
xs = [sign(2.0 ** random.uniform(-1074, -50)) for _ in range(400)]
xs += [sign(2.0 ** random.uniform(-56, -52)) for _ in range(100)]
write(out + '/asinpi_tiny.csv', 'Reference values for asinpi and acospi.',
      ['x: 500 random values: 400 with |x| log-uniform in [2^-1074, 2^-50) (sub-normal and',
       'tiny x; the tiny path is below 2^-54); 100 with |x| log-uniform in [2^-56, 2^-52)',
       '(both sides of 2^-54). Random sign.'],
      'x, asin(x) / pi, acos(x) / pi',
      ["x = mpf(x); print(f'{x!r}, {nstr(asin(x) / pi, 36)}, {nstr(acos(x) / pi, 36)}')"],
      seed, ['%r, %s, %s' % (x, s(asin(mpf(x)) / pi), s(acos(mpf(x)) / pi)) for x in xs])

seed = 7
random.seed(seed)
xs = [sign(1 - 2.0 ** random.uniform(-53, -1)) for _ in range(500)]
write(out + '/asinpi_one.csv', 'Reference values for asinpi and acospi.',
      ['x: 500 random values: 1 - |x| log-uniform in (2^-53, 2^-1] (the sqrt path near +/-1).',
       'Random sign.'],
      'x, asin(x) / pi, acos(x) / pi',
      ["x = mpf(x); print(f'{x!r}, {nstr(asin(x) / pi, 36)}, {nstr(acos(x) / pi, 36)}')"],
      seed, ['%r, %s, %s' % (x, s(asin(mpf(x)) / pi), s(acos(mpf(x)) / pi)) for x in xs])
