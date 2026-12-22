"""One-off: generated originals sharing a perk set with >12 others get one extra hash-picked perk matching weapon/attack (set size <= 8)."""
import hashlib, collections
p = 'src/main/resources/stickman_types.txt'
ex = set(open('src/main/resources/existing_ids.txt').read().split())
POOL = {
 'CLUB': 'ENDURE,GRITTY,TREMOR,PUSHBACK,REGEN,HARDEN,CHARGE,COUNTER,SPIKES,LAST_STAND',
 'SWORD': 'EVASION,CRIT,COUNTER,RIPOSTE,CLEAVE,SPRINTER,LEAP,WHIRL,TRIPLE,SKIRMISH',
 'SPEAR': 'SPEARTHROW,LEAP,CHARGE,COUNTER,EVASION,CRIT,SKIRMISH,GUARD',
 'STAFF': 'BEAM,SNARE,TELEPORT,LEVITATE,BACKLINE,STASIS,SHIELD,FIREBALLS,LIGHTNING,CURSE',
 'BOW': 'TRIPLE,EVASION,BOMB,SNARE,BACKLINE,CRIT,SNIPE,SKIRMISH',
 'NONE': 'EVASION,BLESS,AURA_RALLY,BACKLINE,SHIELD,REGEN,SMOKE,PUNCHSHOT',
}
L = open(p, encoding='utf-8').read().split('\n')
cnt = collections.Counter(l.split('|')[13] for l in L if l.count('|') >= 13 and l.split('|')[0] not in ex)
n = 0
for i, l in enumerate(L):
    f = l.split('|')
    if len(f) < 14 or f[0] in ex or cnt[f[13]] <= 12 or f[10] not in POOL: continue
    ps = f[13].split(',')
    if len(ps) >= 8: continue
    pool = [x for x in POOL[f[10]].split(',') if x not in ps]
    h = int(hashlib.md5(f[0].encode()).hexdigest(), 16)
    f[13] = ','.join(ps + [pool[h % len(pool)]]); L[i] = '|'.join(f); n += 1
open(p, 'w', encoding='utf-8').write('\n'.join(L)); print(n)
