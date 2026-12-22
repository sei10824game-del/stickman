"""One-off: generated originals sharing an identical stat tuple (>6 rows) get small hash-based hp/speed/(melee) damage offsets. Idempotent: jittered rows no longer share a tuple."""
import hashlib, collections
p = 'src/main/resources/stickman_types.txt'
ex = set(open('src/main/resources/existing_ids.txt').read().split())
L = open(p, encoding='utf-8').read().split('\n')
key = lambda f: tuple(f[3:12])
cnt = collections.Counter(key(l.split('|')) for l in L if l.count('|') >= 13 and l.split('|')[0] not in ex)
n = 0
for i, l in enumerate(L):
    f = l.split('|')
    if len(f) < 14 or f[0] in ex or cnt[key(f)] <= 6 or 'BOSS' in f[13]: continue
    h = int(hashlib.md5(f[0].encode()).hexdigest(), 16)
    hp = float(f[3]); f[3] = str(max(1, round(hp * (0.92 + (h % 17) / 100))))
    sp = float(f[4]); f[4] = '%.2f' % max(0.12, sp + ((h >> 5) % 5 - 2) * 0.01)
    if f[9] == 'MELEE': f[5] = str(max(1, int(float(f[5])) + (h >> 9) % 3 - 1))
    L[i] = '|'.join(f); n += 1
open(p, 'w', encoding='utf-8').write('\n'.join(L)); print(n)
