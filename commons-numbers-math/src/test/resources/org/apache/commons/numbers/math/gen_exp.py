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


"""Generate the exp, exp10, exp2, expm1, exp10m1 and exp2m1 test resources (500 values each).

Usage: python -I gen_exp.py <output directory>
"""
import random
import sys
from mpmath import mp, mpf, exp, expm1, log, nstr, __version__

OUT = sys.argv[1] + '/'
# The licence header of this file is used for the data files
with open(__file__) as f:
    LICENCE = f.read().split('\n\n')[0]
N = 500
mp.prec = 500

for name, seed, base in (('exp', 21, None), ('exp10', 22, 10), ('exp2', 23, 2)):
    rng = random.Random(seed)
    ln = log(base) if base else mpf(1)
    function = 'exp(x)' if base is None else 'mpf(%d) ** x' % base
    with open(OUT + name + '.csv', 'w') as f:
        f.write(LICENCE + '\n\n')
        f.write('# Reference values for %s.\n' % name)
        f.write('# %d random values with z = x * log(base): |z| = 2^u with u uniform in [-54, 3] (1/3);\n' % N)
        f.write('# z uniform in [-708, 709.7] (1/3); z uniform in [-745, -708] (1/3; sub-normal results).\n')
        f.write('# Columns: x, %s(x)\n' % name)
        f.write('# Created using mpmath (%s) with gen_exp.py (seed %d):\n' % (__version__, seed))
        f.write('# mp.prec = 500\n')
        f.write("# x = mpf(x); print(f'{x!r}, {nstr(%s, 36)}')\n" % function)
        for i in range(N):
            if i % 3 == 0:
                z = rng.choice((-1, 1)) * 2 ** rng.uniform(-54, 3)
            elif i % 3 == 1:
                z = rng.uniform(-708, 709.7)
            else:
                z = rng.uniform(-745, -708)
            x = float(z / ln)
            f.write('%r, %s\n' % (x, nstr(exp(mpf(x)) if base is None else mpf(base) ** mpf(x), 36)))

for name, seed, base in (('expm1', 24, None), ('exp10m1', 25, 10), ('exp2m1', 26, 2)):
    rng = random.Random(seed)
    ln = log(base) if base else mpf(1)
    function = 'expm1(x)' if base is None else 'expm1(x * log(%d))' % base
    low = -60 if base is None else -1074
    with open(OUT + name + '.csv', 'w') as f:
        f.write(LICENCE + '\n\n')
        f.write('# Reference values for %s.\n' % name)
        f.write('# %d random values with z = x * log(base): |z| = 2^u with u uniform in [%d, -5] (1/3);\n' % (N, low))
        f.write('# |z| = 2^u with u uniform in [-7, 3] (1/3); z uniform in [-42, 48] (1/6); z uniform in [46, 709.7] (1/6).\n')
        f.write('# Columns: x, %s(x)\n' % name)
        f.write('# Created using mpmath (%s) with gen_exp.py (seed %d):\n' % (__version__, seed))
        f.write('# mp.prec = 500\n')
        f.write("# x = mpf(x); print(f'{x!r}, {nstr(%s, 36)}')\n" % function)
        for i in range(N):
            if i % 3 == 0:
                z = rng.choice((-1, 1)) * mpf(2) ** rng.uniform(low, -5)
            elif i % 3 == 1:
                z = rng.choice((-1, 1)) * 2 ** rng.uniform(-7, 3)
            else:
                z = rng.uniform(-42, 48) if i & 1 else rng.uniform(46, 709.7)
            x = float(z / ln)
            f.write('%r, %s\n' % (x, nstr(expm1(mpf(x) * ln), 36)))
