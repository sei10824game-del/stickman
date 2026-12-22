#!/usr/bin/env python3
"""Apply tools/canon.txt (hand-curated stats/weapon/abilities for iconic characters) onto stickman_types.txt. Safe to rerun."""
R = 'src/main/resources/stickman_types.txt'
rows = [l.rstrip('\n').split('|') for l in open(R, encoding='utf-8')]
by = {a[0]: a for a in rows}
n = 0
for l in open('tools/canon.txt', encoding='utf-8'):
    if l.startswith('#') or not l.strip(): continue
    f = l.strip().split('|'); a = by[f[0]]
    a[3:11] = f[1:9]; a[12] = f[9]; a[13] = f[10]; n += 1
# egg colour follows the hand-written outfit colour
for l in open('src/main/resources/appearance.txt', encoding='utf-8'):
    f = l.strip().split('|')
    if l[0] != '#' and len(f) >= 9 and f[0] in by and f[4] not in ('', '-'): by[f[0]][2] = '0x' + f[4]
open(R, 'w', encoding='utf-8').write('\n'.join('|'.join(a) for a in rows) + '\n')
print('canon rows applied', n)
