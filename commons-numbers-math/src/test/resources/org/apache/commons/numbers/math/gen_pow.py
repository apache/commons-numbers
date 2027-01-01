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


"""Generate the pown, compoundn, rootn, powr, pow and pow1p test resources (500 values each).

Usage: python -I gen_pow.py <output directory>
"""
import math
import random
import sys
from mpmath import mp, mpf, exp, expm1, log, log1p, nstr, __version__

OUT = sys.argv[1] + '/'
# The licence header of this file is used for the data files
with open(__file__) as f:
    LICENCE = f.read().split('\n\n')[0]
N = 500
mp.prec = 500
# The overflow limit and the spacing of finite values below it
LIMIT = mpf(2) ** 1024
ULP = mpf(2) ** 971
# Limits for a finite non-zero result
TOP = (1 - mpf(2) ** -54) * mpf(2) ** 1024
BOTTOM = mpf(2) ** -1074


def pown(x, n):
    return mpf(x) ** n


def compoundn(x, n):
    return exp(n * log1p(mpf(x)))


def rootn(x, n):
    y = exp(log(abs(mpf(x))) / n)
    return -y if x < 0 else y


def powr(x, y):
    return mpf(x) ** mpf(y)


def pow(x, y):
    return mpf(x) ** (int(y) if x < 0 else mpf(y))


def pow1p(x, y):
    if x < -1:
        return (1 + mpf(x)) ** int(y)
    return exp(mpf(y) * log1p(mpf(x)))


def write(name, seed, function, desc, value, overflow=False):
    rng = random.Random(seed)
    with open(OUT + name, 'w') as f:
        f.write(LICENCE + '\n\n')
        f.write('# Reference values for %s.\n' % function.__name__)
        for i, d in enumerate(desc):
            f.write('# %s%s\n' % ('' if i else '%d random values: ' % N, d))
        f.write('# Values with a result that is %s are excluded.\n' % (
            'not within 4 ulp of 2^1024' if overflow else 'not finite and non-zero'))
        v = 'y' if function in (powr, pow, pow1p) else 'n'
        f.write('# Columns: x, %s, %s(x, %s)\n' % (v, function.__name__, v))
        f.write('# Created using mpmath (%s) with gen_pow.py (seed %d):\n' % (__version__, seed))
        f.write('# mp.prec = 500\n')
        f.write('# x = mpf(x); print(f\'{x!r}, {%s}, {nstr(%s, 36)}\')\n' % (
            (v + '!r', 'x ** mpf(y)') if function in (powr, pow) else
            (v + '!r', '(1 + x) ** int(y)' if name == 'pow1p_large.csv' else 'exp(y * log1p(x))')
            if function is pow1p else
            (v, {pown: 'x ** n', compoundn: 'exp(n * log1p(x))', rootn: 'sign(x) * exp(log(abs(x)) / n)'}[function])))
        i = 0
        while i < N:
            x, n = value(rng, i)
            if (function is compoundn and x <= -1) or (function is pow1p and x == -1):
                continue
            y = function(x, n)
            if abs(abs(y) - LIMIT) <= 4 * ULP if overflow else BOTTOM <= abs(y) < TOP:
                f.write('%r, %r, %s\n' % (x, n, nstr(y, 36)))
                i += 1


def sign(r):
    return r.choice((-1, 1))


def power(r, lo, hi):
    return sign(r) * int(2 ** r.uniform(lo, hi))


def general(r, i):
    if i & 1:
        return sign(r) * r.uniform(0.1, 10), sign(r) * r.randint(3, 64)
    n = power(r, 1.6, 53)
    return sign(r) * math.exp(r.uniform(-20, 20) / n), n


def extreme(r, i):
    # Results over the full range (half), and sub-normal
    n = power(r, 1.6, 53)
    return sign(r) * math.exp((r.uniform(-708, 709.7) if i & 1 else r.uniform(-745, -708)) / n), n


def one(r, i):
    if i & 1:
        # JDK-8326547
        return 1 + sign(r) * 2 ** r.uniform(math.log2(1.65e-7), -20), power(r, 31, 36)
    # x86 intrinsic
    return 1 + sign(r) * 2 ** r.uniform(-29, -21), power(r, 24, 39)


def large(r, i):
    n = power(r, 53, 62.5)
    k = r.randint(1, max(1, int(745 * 2 ** 53 / abs(n))))
    return sign(r) * (1 + k * 2.0 ** -52 if r.random() < 0.5 else 1 - k * 2.0 ** -53), n


def small(r, i):
    x = sign(r) * 2 ** r.uniform(-60, -9)
    return x, sign(r) * max(1, int(min(2.0 ** 53, 700 / abs(x)) * 2 ** r.uniform(-8, 0)))


def switch(r, i):
    # Above the bound for the use of x as the reduced argument of the logarithm
    x = sign(r) * 2 ** r.uniform(-9.01, -8)
    return x, sign(r) * int(700 / abs(x) * r.uniform(0.5, 1))


def cextreme(r, i):
    n = power(r, 0, 53)
    y = (r.uniform(-708, 709.7) if i & 1 else r.uniform(-745, -708)) / n
    return (math.expm1(y) if y < 709 else 1e300), n


def clarge(r, i):
    n = power(r, 53, 63)
    return r.uniform(-745, 709.7) / n, n


write('pown.csv', 1, pown, [
    'sign * x with x uniform in [0.1, 10], |n| uniform in [3, 64] (half);',
    '|n| = 2^u with u uniform in [1.6, 53], x = sign * exp(y / n) with y uniform in [-20, 20].'], general)
write('pown_extreme.csv', 2, pown, [
    '|n| = 2^u with u uniform in [1.6, 53], x = sign * exp(y / n)',
    'with y uniform in [-708, 709.7] (half) or [-745, -708] (sub-normal results).'], extreme)
write('pown_one.csv', 3, pown, [
    '|x - 1| in [1.65e-7, 2^-20], |n| in [2^31, 2^36] (half; region of JDK-8326547);',
    '|x - 1| in [2^-29, 2^-21], |n| in [2^24, 2^39]. Uniform in the logarithm.',
    'Math.pow can have errors of hundreds of ulp for these arguments.'], one)
write('pown_large.csv', 4, pown, [
    '|n| = 2^u with u uniform in [53, 62.5], x = sign * (1 + k 2^-52) or sign * (1 - k 2^-53).'], large)
write('compoundn.csv', 5, compoundn, [
    'x uniform in [-1, 0], n uniform in [2, 1000] (binomial probability of zero successes).'],
      lambda r, i: (-r.random(), r.randint(2, 1000)))
write('compoundn_small.csv', 6, compoundn, [
    '|x| = 2^u with u uniform in [-60, -9], |n| = min(2^53, 700 / |x|) * 2^v with v uniform in [-8, 0].'], small)
write('compoundn_extreme.csv', 7, compoundn, [
    '|n| = 2^u with u uniform in [0, 53], x = expm1(y / n)',
    'with y uniform in [-708, 709.7] (half) or [-745, -708] (sub-normal results).'], cextreme)
write('compoundn_large.csv', 8, compoundn, [
    '|n| = 2^u with u uniform in [53, 63], x = y / n with y uniform in [-745, 709.7].'], clarge)
write('compoundn_switch.csv', 9, compoundn, [
    '|x| = 2^u with u uniform in [-9.01, -8], |n| = 700 / |x| * v with v uniform in [0.5, 1].',
    'The rounding error of 1 + x has the largest effect for these arguments.'], switch)


def rgeneral(r, i):
    if i & 1:
        return r.uniform(0.01, 100), r.uniform(-10, 10)
    y = sign(r) * 2 ** r.uniform(-4, 53)
    return math.exp(r.uniform(-20, 20) / y) if abs(y) > 0.05 else 1.5, y


def rextreme(r, i):
    x = 2 ** r.uniform(-1074, 1023.9)
    return x, (r.uniform(-708, 709.7) if i & 1 else r.uniform(-745, -708)) / math.log(x)


def rone(r, i):
    y = sign(r) * 2 ** (r.uniform(24, 53) if i & 1 else r.uniform(53, 62.5))
    x = 1 + r.uniform(-745, 709.7) / y
    return x, y


write('powr.csv', 10, powr, [
    'x uniform in [0.01, 100], y uniform in [-10, 10] (half);',
    '|y| = 2^u with u uniform in [-4, 53], x = exp(z / y) with z uniform in [-20, 20].'], rgeneral)
write('powr_extreme.csv', 11, powr, [
    'x = 2^u with u uniform in [-1074, 1023.9], y = z / log(x)',
    'with z uniform in [-708, 709.7] (half) or [-745, -708] (sub-normal results).'], rextreme)
write('powr_one.csv', 12, powr, [
    '|y| = 2^u with u uniform in [24, 53] (half) or [53, 62.5],',
    'x = 1 + z / y with z uniform in [-745, 709.7].',
    'Math.pow can have errors of hundreds of ulp for these arguments.'], rone)


def pgeneral(r, i):
    if i % 3 == 0:
        return -r.uniform(0.1, 10), float(sign(r) * r.randint(3, 64))
    if i % 3 == 1:
        # Integer y; the parity requires all bits
        y = float(power(r, 24, 53))
        return -math.exp(r.uniform(-700, 700) / y), y
    return rextreme(r, i)


write('pow.csv', 13, pow, [
    'x uniform in [-10, -0.1], |y| an integer in [3, 64] (1/3);',
    '|y| = 2^u rounded to an integer with u uniform in [24, 53], x = -exp(z / y) with z uniform in [-700, 700] (1/3);',
    'x = 2^u with u uniform in [-1074, 1023.9], y = z / log(x) with z as powr_extreme.csv (1/3).'], pgeneral)


def root(r, i):
    if i % 3 == 2:
        n = sign(r) * int(2 ** r.uniform(6, 63))
    else:
        n = sign(r) * r.randint(2, 64)
    if i % 3 == 1:
        x = r.uniform(0.1, 10)
    else:
        x = 2 ** r.uniform(-1074, 1023.9)
    return (sign(r) if n & 1 else 1) * x, n


write('rootn.csv', 14, rootn, [
    '|x| = 2^u with u uniform in [-1074, 1023.9], |n| uniform in [2, 64] (1/3);',
    '|x| uniform in [0.1, 10], |n| uniform in [2, 64] (1/3);',
    '|x| = 2^u with u uniform in [-1074, 1023.9], |n| = 2^u with u uniform in [6, 63] (1/3).'], root)


# Results on both sides of the overflow limit
def z(r):
    return log(LIMIT) + r.uniform(-4, 4) * mpf(2) ** -53


def poverflow(r, i):
    n = sign(r) * r.randint(2, 60)
    return sign(r) * float(exp(z(r) / n)), n


def coverflow(r, i):
    n = sign(r) * r.randint(2, 60)
    return float(expm1(z(r) / n)), n


def roverflow(r, i):
    y = sign(r) * r.uniform(1.05, 40)
    return float(exp(z(r) / y)), y


write('pown_overflow.csv', 15, pown, [
    '|n| uniform in [2, 60], x = sign * exp(z / n) with z ~ log(2^1024).'], poverflow, True)
write('compoundn_overflow.csv', 16, compoundn, [
    '|n| uniform in [2, 60], x = expm1(z / n) with z ~ log(2^1024).'], coverflow, True)
write('powr_overflow.csv', 17, powr, [
    '|y| uniform in [1.05, 40], x = exp(z / y) with z ~ log(2^1024).'], roverflow, True)


def p1general(r, i):
    if i & 1:
        return r.uniform(-1, 10), r.uniform(-20, 20)
    return -r.random(), r.uniform(2, 1000)


def p1small(r, i):
    # x to the minimum value
    x = sign(r) * 2 ** (r.uniform(-60, -9) if i & 1 else r.uniform(-1022, -60))
    return x, sign(r) * min(2.0 ** 1023, 700 / abs(x)) * 2 ** r.uniform(-8, 0)


def p1switch(r, i):
    x = sign(r) * 2 ** r.uniform(-9.01, -8)
    return x, sign(r) * 700 / abs(x) * r.uniform(0.5, 1)


def p1extreme(r, i):
    # 1 + x close to zero, or large x
    x = 2 ** r.uniform(-53, 0) - 1 if r.random() < 0.5 else 2 ** r.uniform(0, 1023.9)
    return x, (r.uniform(-708, 709.7) if i & 1 else r.uniform(-745, -708)) / math.log1p(x) if x else 1.5


def p1overflow(r, i):
    y = sign(r) * 2 ** (r.uniform(0.1, 9) if i & 1 else r.uniform(18.5, 60))
    return float(expm1(z(r) / y)), y


write('pow1p.csv', 19, pow1p, [
    'x uniform in [-1, 10], y uniform in [-20, 20] (half);',
    'x uniform in [-1, 0], y uniform in [2, 1000].'], p1general)
write('pow1p_small.csv', 20, pow1p, [
    '|x| = 2^u with u uniform in [-60, -9] (half) or [-1022, -60],',
    '|y| = min(2^1023, 700 / |x|) * 2^v with v uniform in [-8, 0].'], p1small)
write('pow1p_switch.csv', 21, pow1p, [
    '|x| = 2^u with u uniform in [-9.01, -8], |y| = 700 / |x| * v with v uniform in [0.5, 1].',
    'The rounding error of 1 + x has the largest effect for these arguments.'], p1switch)
write('pow1p_extreme.csv', 22, pow1p, [
    '1 + x = 2^u with u uniform in [-53, 0], or x = 2^u with u uniform in [0, 1023.9]; y = z / log1p(x)',
    'with z uniform in [-708, 709.7] (half) or [-745, -708] (sub-normal results).'], p1extreme)
write('pow1p_overflow.csv', 23, pow1p, [
    '|y| = 2^u with u uniform in [0.1, 9] (half) or [18.5, 60], x = expm1(z / y) with z ~ log(2^1024).'], p1overflow, True)


def p1large(r, i):
    # The sum 1 + x is rounded
    return sign(r) * 2 ** r.uniform(53, 58), float(sign(r) * r.randint(2, 19))


write('pow1p_large.csv', 24, pow1p, [
    '|x| = 2^u with u uniform in [53, 58], |y| an integer in [2, 19].',
    'The rounding error of 1 + x can create an error of 19 ulp for these arguments.'], p1large)
