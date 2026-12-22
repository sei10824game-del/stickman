"""One-off: give rows that still carry a bare generator perk set two extra role perks (hash of id). Idempotent: extended rows no longer match."""
import hashlib
p = 'src/main/resources/stickman_types.txt'
POOL = {
 'COMBOER,DASH,DEFLECT': 'EVASION,CRIT,GUARD,SKIRMISH,COUNTER,PUNCHSHOT,LEAP,GRITTY,ENDURE,SPRINTER,BLEED,TRIPLE',
 'HEAL,MASS_HEAL,CLEANSE': 'BLESS,WARD,REGEN,REVIVE,AURA_RALLY,BACKLINE,PURGE,EVASION',
 'BLAST,WARD,STUN': 'BEAM,SNARE,TELEPORT,FIREBALLS,CURSE,LEVITATE,BACKLINE,STASIS,LIGHTNING',
 'BLAST,WARD,HEAL': 'BEAM,SNARE,TELEPORT,FIREBALLS,BLESS,LEVITATE,BACKLINE,STASIS,CLEANSE',
 'BLAST,WARD,DRAIN': 'BEAM,SNARE,TELEPORT,FIREBALLS,CURSE,LEVITATE,BACKLINE,STASIS,LIGHTNING',
 'BLAST,WARD': 'BEAM,SNARE,TELEPORT,FIREBALLS,CURSE,LEVITATE,BACKLINE,STASIS,LIGHTNING',
 'DASH,GUARD,STUN': 'CLEAVE,SHIELD,COUNTER,RIPOSTE,CRIT,AURA_RALLY,LEAP,WHIRL,LAST_STAND',
 'DASH,GUARD': 'CLEAVE,SHIELD,COUNTER,RIPOSTE,CRIT,AURA_RALLY,LEAP,WHIRL,LAST_STAND',
 'STEALTH,DASH,BLEED': 'BACKSTAB,SMOKE,EVASION,CRIT,TRIPLE,POISON',
 'SNIPE,BARRAGE,DASH': 'TRIPLE,EVASION,BOMB,SNARE,BACKLINE,CRIT,FLAMEARROW',
 'SNIPE,BARRAGE': 'TRIPLE,EVASION,BOMB,SNARE,BACKLINE,CRIT,FLAMEARROW',
}
L = open(p, encoding='utf-8').read().split('\n'); n = 0
for i, l in enumerate(L):
    f = l.split('|')
    if len(f) < 14 or f[13] not in POOL: continue
    pool = POOL[f[13]].split(','); h = int(hashlib.md5(f[0].encode()).hexdigest(), 16)
    a = pool[h % len(pool)]; b = pool[(h // 7) % len(pool)]
    f[13] = ','.join(dict.fromkeys(f[13].split(',') + [a, b])); L[i] = '|'.join(f); n += 1
open(p, 'w', encoding='utf-8').write('\n'.join(L)); print(n)
