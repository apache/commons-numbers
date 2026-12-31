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


"""Generate the logarithm test resources (500 values each).

Usage: python -I gen_log.py <output directory>
"""
import random
import sys
from mpmath import mp, mpf, log, nstr, __version__

OUT = sys.argv[1] + '/'
# The licence header of this file is used for the data files
with open(__file__) as f:
    LICENCE = f.read().split('\n\n')[0]
N = 500
# Exact 1 + x for the smallest and largest x
mp.prec = 2300


def sign(r):
    return r.choice((-1, 1))


def xlog(r, i):
    if i % 3 == 0:
        return 2 ** r.uniform(-1074, 1023.9)
    if i % 3 == 1:
        return r.uniform(0.5, 2)
    return 1 + sign(r) * 2 ** r.uniform(-52, -5)


def xlog1p(r, i):
    if i % 3 == 0:
        return sign(r) * 2 ** r.uniform(-60, -8)
    if i % 3 == 1:
        return r.uniform(-1, 3)
    return 2 ** r.uniform(0, 1023.9) if i & 1 else 2 ** r.uniform(-53, -1) - 1


def xlogbp1(r, i):
    if i % 3 == 0:
        return sign(r) * 2 ** r.uniform(-1074, -8)
    return xlog1p(r, i)


LOGX = ['x = 2^u with u uniform in [-1074, 1023.9] (1/3);',
        'uniform in [0.5, 2] (1/3); |x - 1| = 2^u with u uniform in [-52, -5] (1/3).']
LOGBP1 = ['|x| = 2^u with u uniform in [-1074, -8] (1/3); x uniform in [-1, 3] (1/3);',
          'x = 2^u with u uniform in [0, 1023.9] (1/6); 1 + x = 2^u with u uniform in [-53, -1] (1/6).']

for name, seed, value, function, desc in (
        ('log', 31, xlog, 'log(x)', [
            'x = 2^u with u uniform in [-1074, 1023.9] (1/3);',
            'uniform in [0.5, 2] (1/3); |x - 1| = 2^u with u uniform in [-52, -5] (1/3).']),
        ('log1p', 32, xlog1p, 'log(1 + x)', [
            '|x| = 2^u with u uniform in [-60, -8] (1/3); x uniform in [-1, 3] (1/3);',
            'x = 2^u with u uniform in [0, 1023.9] (1/6); 1 + x = 2^u with u uniform in [-53, -1] (1/6).']),
        ('log2', 33, xlog, 'log(x) / log(2)', LOGX),
        ('log10', 34, xlog, 'log(x) / log(10)', LOGX),
        ('log2p1', 35, xlogbp1, 'log(1 + x) / log(2)', LOGBP1),
        ('log10p1', 36, xlogbp1, 'log(1 + x) / log(10)', LOGBP1)):
    rng = random.Random(seed)
    with open(OUT + name + '.csv', 'w') as f:
        f.write(LICENCE + '\n\n')
        f.write('# Reference values for %s.\n' % name)
        for i, d in enumerate(desc):
            f.write('# %s%s\n' % ('' if i else '%d random values: ' % N, d))
        f.write('# Columns: x, %s(x)\n' % name)
        f.write('# Created using mpmath (%s) with gen_log.py (seed %d):\n' % (__version__, seed))
        f.write('# mp.prec = 2300\n')
        f.write("# x = mpf(x); print(f'{x!r}, {nstr(%s, 36)}')\n" % function)
        for i in range(N):
            x = value(rng, i)
            f.write('%r, %s\n' % (x, nstr(eval(function, {'log': log, 'x': mpf(x)}), 36)))
