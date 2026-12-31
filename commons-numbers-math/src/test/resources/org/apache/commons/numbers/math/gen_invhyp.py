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


"""Generate the asinh, acosh and atanh test resources (500 values each).

Usage: python -I gen_invhyp.py <output directory>
"""
import random
import sys
from mpmath import mp, mpf, asinh, acosh, atanh, nstr, __version__

OUT = sys.argv[1] + '/'
# The licence header of this file is used for the data files
with open(__file__) as f:
    LICENCE = f.read().split('\n\n')[0]
N = 500


def write(name, seed, functions, desc, value):
    rng = random.Random(seed)
    names = [f.__name__ for f in functions]
    text = ', '.join(names[:-1]) + (' and ' if len(names) > 1 else '') + names[-1]
    # The argument is added to or subtracted from 1: the smallest and largest need the precision
    mp.prec = 2300
    with open(OUT + name, 'w') as f:
        f.write(LICENCE + '\n\n')
        f.write('# Reference values for %s.\n' % text)
        f.write('# x: %d random values, %s.\n' % (N, desc))
        f.write('# Columns: x, %s\n' % ', '.join(n + '(x)' for n in names))
        f.write('# Created using mpmath (%s) with gen_invhyp.py (seed %d):\n' % (__version__, seed))
        f.write('# mp.prec = 2300\n')
        f.write('# x = mpf(x); print(f\'{x!r}, %s\')\n' % ', '.join('{nstr(%s(x), 36)}' % n for n in names))
        for _ in range(N):
            x = value(rng)
            f.write(', '.join([repr(x)] + [nstr(g(mpf(x)), 36) for g in functions]) + '\n')


def sign(rng):
    return rng.choice((-1, 1))


write('asinh_atanh_small.csv', 1, [asinh, atanh], 'sign * 2^u with u uniform in [-60, -3]',
      lambda r: sign(r) * 2.0 ** r.uniform(-60, -3))
write('asinh.csv', 2, [asinh], 'uniform in [-4, 4]', lambda r: r.uniform(-4, 4))
write('asinh_acosh_large.csv', 3, [asinh, acosh], '2^u with u uniform in [2, 60] (half) or [60, 1024]',
      lambda r: 2.0 ** (r.uniform(2, 60) if r.random() < 0.5 else r.uniform(60, 1024)))
write('acosh.csv', 4, [acosh], 'uniform in [1, 4]', lambda r: r.uniform(1, 4))
write('acosh_one.csv', 5, [acosh], '1 + 2^u with u uniform in [-52, -8] (half) or [-8, 0]',
      lambda r: 1 + 2.0 ** (r.uniform(-52, -8) if r.random() < 0.5 else r.uniform(-8, 0)))
write('atanh.csv', 6, [atanh], 'uniform in [-1, 1]', lambda r: r.uniform(-1, 1))
write('atanh_one.csv', 7, [atanh], 'sign * (1 - 2^u) with u uniform in [-53, -1]',
      lambda r: sign(r) * (1 - 2.0 ** r.uniform(-53, -1)))
