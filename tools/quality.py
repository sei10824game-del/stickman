#!/usr/bin/env python3
"""Quality pass: derive look / stats / abilities / spawn weights from each character's JA+EN name.
Run from the repo root:  python3 tools/quality.py
Idempotent: stats/perks are only touched for rows still on a generic template and not listed in tools/tuned_ids.txt.
Hand-made early rows (HAND_ROWS) and ids with an explicit row in appearance.txt keep their own colours/stats."""
import json, re, random, collections, os, sys

R = 'src/main/resources/'
HAND_ROWS = 212
rows = [l.rstrip('\n').split('|') for l in open(R + 'stickman_types.txt', encoding='utf-8')]
lang = lambda f, pre: {k[len(pre):]: v for k, v in json.load(open(R + 'assets/stickman/lang/' + f, encoding='utf-8')).items() if k.startswith(pre)}
JA, EN = lang('ja_jp.json', 'entity.stickman.'), lang('en_us.json', 'entity.stickman.')
explicit = {l.split('|')[0] for l in open(R + 'appearance.txt', encoding='utf-8') if l.strip() and not l.startswith('#')}
tuned_path = 'tools/tuned_ids.txt'
tuned = set(open(tuned_path).read().split()) if os.path.exists(tuned_path) else set()
perk_src = open('src/main/java/com/example/stickman/StickmanType.java', encoding='utf-8').read()
PERKS = set(re.findall(r'\b[A-Z][A-Z_]+\b', re.sub(r'//[^\n]*', '', re.search(r'public enum Perk \{(.*?)\n        public boolean skill', perk_src, re.S).group(1))))

def has(s, *ks):
    """JA keys: substring. ASCII keys: word-start match (whole word if <=4 letters) so 'ant' != 'student'."""
    low = s.lower()
    for k in ks:
        if k.isascii():
            k = k.lower().strip()
            if re.search(r'(?<![a-z])' + re.escape(k) + (r'(?![a-z])' if len(k) <= 4 else ''), low): return True
        elif re.fullmatch(r'[ぁ-んァ-ヶー]{1,3}', k):   # short kana keys must stand alone ('サル' != 'サルタリー')
            if re.search(r'(?<![ぁ-んァ-ヶー])' + re.escape(k) + r'(?![ぁ-んァ-ヶー])', s): return True
        elif k in s: return True
    return False

# ---------------------------------------------------------------- feature detection
ELEM = [  # name, JA keys, EN keys, top, accent, hair
    ('fire', ('火', '炎', '焔', '溶岩', '灼', 'マグマ', 'ファイア', '焦'), ('fire', 'flame', 'ember', 'lava', 'magma', 'pyro', 'blaze', 'inferno'), 'C0392B', 'FF9A2E', 'D2461E'),
    ('ice', ('氷', '雪', '霜', '凍', '冷', '吹雪'), ('ice', 'frost', 'snow', 'frozen', 'blizzard', 'glacier'), '8EC9E8', 'E8F7FF', 'DFF3FF'),
    ('thunder', ('雷', '電', '稲妻', 'サンダー'), ('thunder', 'lightning', 'electric', 'spark'), 'E8C21A', '3A3A8F', 'F6E27A'),
    ('wind', ('風', '嵐', '疾風'), ('wind', 'storm', 'gale', 'tempest', 'tornado'), '7FD3B4', 'E8FFF5', 'CFF5E6'),
    ('water', ('水', '海', '波', '潮', '湖', '滝', '雨', '川'), ('water', 'sea', 'ocean', 'tide', 'wave', 'lake', 'rain', 'river'), '2F7FC1', '8FD0F0', '3E6FB8'),
    ('earth', ('岩', '石', '土', '山', '砂', '鉱', '大地', '地震'), ('earth', 'stone', 'rock', 'mountain', 'sand', 'mineral', 'ground'), '8B6B3E', 'C9A66B', '6B4F2B'),
    ('light', ('光', '聖', '陽', '天空', '輝'), ('light', 'holy', 'sun', 'radiant', 'divine', 'celestial'), 'F1E9C6', 'F2C230', 'F2E6A0'),
    ('dark', ('闇', '影', '暗', '夜', '亡', '呪', '死'), ('dark', 'shadow', 'night', 'curse', 'death', 'dead'), '2E2440', '8A4FD0', '4A3A6A'),
    ('poison', ('毒', '疫', '腐'), ('poison', 'venom', 'toxic', 'plague', 'rot'), '6C8E2B', 'A56BD0', '7B4FB0'),
    ('blood', ('血', '吸血'), ('blood', 'vampire'), '8E1B1B', 'D63A3A', '5A0F0F'),
    ('nature', ('森', '木', '草', '花', '樹', '葉', '根'), ('forest', 'tree', 'flower', 'leaf', 'nature', 'root', 'wood'), '3F8A3F', '8FD06A', '4F8A3B'),
    ('metal', ('鉄', '鋼', '銀', '金属', '機械', '歯車'), ('steel', 'iron', 'metal', 'silver', 'clockwork', 'gear'), '9AA3AF', 'E0E6EE', '9AA3AF'),
]
COLORS = [  # explicit colour words
    (('赤', '紅'), ('red', 'crimson', 'scarlet'), 'B83228'), (('青', '蒼'), ('blue',), '2A5CAA'), (('緑',), ('green',), '3E8E41'),
    (('黄',), ('yellow',), 'E0C030'), (('白',), ('white',), 'ECECEC'), (('黒',), ('black',), '222222'), (('紫',), ('purple', 'violet'), '7A3FA8'),
    (('桃', 'ピンク'), ('pink',), 'E88FB4'), (('黄金', '金色', '金の'), ('golden', 'gold'), 'D9A82B'), (('橙',), ('orange',), 'E8791F'),
]
# species: ja keys, en keys, skin, hair/fur, head, extra flags
SPECIES = [
    ('undead', ('骸骨', 'スケルトン', 'リッチ'), ('skeleton', 'lich', 'bone'), 'E6E1CC', None, 'NONE', ''),
    ('fairy', ('妖精', '精霊', 'フェアリー', 'ピクシー', 'シルフ'), ('fairy', 'pixie', 'sprite', 'sylph', 'nymph'), 'FAD7B8', None, 'NONE', 'wings'),
    ('ghost', ('亡霊', '幽霊', 'ゴースト', '怨霊', '死霊', '霊魂'), ('ghost', 'spirit', 'wraith', 'phantom', 'specter', 'poltergeist'), 'CFE3F0', 'B9D2E6', 'NONE', ''),
    ('zombie', ('ゾンビ', 'グール', '屍'), ('zombie', 'ghoul', 'corpse'), '7FA06A', '3E4A33', 'NONE', ''),
    ('robot', ('ロボ', '機械', 'アンドロイド', 'サイボーグ', 'AI', 'ドローン', 'プログラム', 'ボット'), ('robot', 'android', 'cyborg', 'drone', 'program', 'machine', ' ai', 'bot'), 'B0B8C4', None, 'VISOR', ''),
    ('golem', ('ゴーレム', '巨像', '石像'), ('golem', 'statue', 'colossus'), '8A8A85', None, 'NONE', ''),
    ('demon', ('悪魔', 'デーモン', 'インプ', '魔王', '魔人'), ('demon', 'devil', 'imp', 'fiend'), 'B3392B', '2A1A1A', 'HORNS', 'wings,tail'),
    ('oni', ('鬼', 'オーガ', '羅刹'), ('oni', 'ogre', 'troll'), 'C0463A', '1A1A1A', 'HORNS', ''),
    ('dragon', ('竜', '龍', 'ドラゴン', 'ワイバーン'), ('dragon', 'wyvern', 'drake'), '4F9A5A', None, 'HORNS', 'wings,tail'),
    ('lizard', ('トカゲ', 'リザード', '蛇', 'ヘビ', 'コブラ', 'ワニ', 'イグアナ', 'カメレオン'), ('lizard', 'snake', 'cobra', 'serpent', 'crocodile', 'iguana', 'chameleon', 'viper'), '6FA85A', None, 'NONE', 'tail'),
    ('wolf', ('狼', '犬', '猟犬', 'ウルフ', 'ジャッカル'), ('wolf', 'hound', 'dog', 'jackal'), 'B8B8C0', '8C8C94', 'CAT', 'tail'),
    ('fox', ('狐', 'キツネ', 'タヌキ', '狸'), ('fox', 'tanuki', 'kitsune'), 'F2D3B0', 'D9742B', 'CAT', 'tail'),
    ('cat', ('猫', 'ネコ', 'チーター', '豹', 'ヒョウ'), ('cat', 'cheetah', 'panther', 'leopard'), 'F2D3B0', 'C99B5A', 'CAT', 'tail'),
    ('tiger', ('虎', 'トラ', '獅子', 'ライオン'), ('tiger', 'lion'), 'F2D3B0', 'E0952B', 'CAT', 'tail'),
    ('rabbit', ('兎', 'うさぎ', 'ウサギ', '野兎'), ('rabbit', 'hare', 'bunny'), 'F6E8E0', 'F0EDE8', 'RABBIT', ''),
    ('bear', ('熊', 'クマ', 'パンダ', 'コアラ', 'ネズミ', 'リス', 'ハリネズミ', 'モグラ', 'カワウソ', 'ビーバー', 'アルマジロ', 'ナマケモノ'), ('bear', 'panda', 'koala', 'mouse', 'squirrel', 'hedgehog', 'mole', 'otter', 'beaver', 'armadillo', 'sloth'), 'D2B48C', '6B4A2F', 'BEAR', ''),
    ('ape', ('猿', 'ゴリラ', 'オランウータン', 'サル'), ('monkey', 'ape', 'gorilla', 'orangutan'), 'C99A6B', '5A3B22', 'BEAR', ''),
    ('pig', ('豚', '猪', 'カバ', '象', 'サイ', '牛', 'バッファロー'), ('pig', 'boar', 'hippo', 'elephant', 'rhino', 'bull', 'buffalo'), 'E3B7A0', '7A5A48', 'SNOUT', ''),
    ('horse', ('馬', 'ロバ', 'ラクダ', 'キリン', 'シマウマ', '鹿', 'ヘラジカ', '羊', '山羊'), ('horse', 'donkey', 'camel', 'giraffe', 'zebra', 'deer', 'elk', 'ram', 'goat'), 'DDBB88', '8B6B45', 'SNOUT', 'tail'),
    ('bird', ('鳥', '鷹', '鷲', '梟', 'フクロウ', 'カラス', '鴉', 'ハヤブサ', '鳳凰', 'ペンギン', 'ハーピー'), ('bird', 'hawk', 'eagle', 'owl', 'crow', 'raven', 'falcon', 'phoenix', 'penguin', 'harpy'), 'F2D3B0', '6B5B4B', 'SNOUT', 'wings'),
    ('winged_bug', ('蝶', '蛾', '蜂', 'トンボ', '蝉', '蛍', '蠅', '蚊', '蟲'), ('butterfly', 'moth', 'bee', 'wasp', 'hornet', 'dragonfly', 'cicada', 'firefly', 'fly', 'mosquito'), 'D8C07A', None, 'ANTENNA', 'wings'),
    ('bug', ('蟻', '虫', '蜘蛛', 'サソリ', '百足', 'ムカデ', 'ヤスデ', 'カブト', 'クワガタ', 'カマキリ', 'バッタ', 'コオロギ', '蝗', 'ゴキブリ', '芋虫', 'いもむし', 'ノミ', '蠍', 'ダンゴムシ', 'ミミズ'), ('ant', 'insect', 'spider', 'scorpion', 'centipede', 'beetle', 'mantis', 'grasshopper', 'cricket', 'locust', 'cockroach', 'caterpillar', 'flea', 'worm'), '8A6B3F', None, 'ANTENNA', ''),
    ('slime', ('スライム', 'ゼリー', '粘'), ('slime', 'ooze', 'jelly', 'blob'), '7ED36E', '5BB84E', 'NONE', ''),
    ('angel', ('天使', '熾天使', '大天使', 'ヴァルキリー'), ('angel', 'seraph', 'valkyrie'), 'FAD7B8', 'F2E6A0', 'HALO', 'wings'),
    ('elf', ('エルフ',), ('elf',), 'FAD7B8', 'E8D8A0', 'ELF', ''),
    ('plant', ('ドライアド', 'トレント', '樹人', 'キノコ', '茸'), ('dryad', 'treant', 'mushroom'), '6FAE5B', '4F8A3B', 'NONE', ''),
    ('fish', ('魚', '人魚', 'サメ', 'タコ', 'イカ', 'カニ', '貝', 'クラゲ', 'サハギン', '海老'), ('fish', 'mermaid', 'shark', 'octopus', 'squid', 'crab', 'shell', 'jellyfish', 'merfolk', 'shrimp'), '7FB8D0', '2F6F9F', 'NONE', 'tail'),
    ('beast', ('獣', '魔獣', 'ケモノ'), ('beast',), 'D2B48C', '7A5A3A', 'CAT', 'tail'),
]
ROLE = [  # name, ja, en, head, flags(+/-), hair override
    ('king', ('皇帝', '王', '女王', '総督', '暴君', '君主', '帝', '大公', '公爵', '覇者', '魔王'), ('king', 'queen', 'emperor', 'tyrant', 'lord', 'monarch', 'duke', 'overlord'), 'CROWN', 'cape', None),
    ('mage', ('魔導', '魔術', '魔法', '魔女', '妖術', 'ルーン', '賢者', '占', '錬金', '呪術', '呪詛', '召喚', '仙', 'ウィザード', 'メイジ'), ('mage', 'wizard', 'witch', 'sorcer', 'warlock', 'summoner', 'conjur', 'alchem', 'rune', 'seer', 'hexer', 'curse', 'shaman'), 'WITCH', 'skirt', None),
    ('priest', ('聖職', '司祭', '助祭', '神官', '巫女', 'シスター', '修道', '癒し', '施療', '医', '聖女'), ('priest', 'cleric', 'nun', 'shrine', 'healer', 'medic', 'saint', 'deacon', 'chaplain', 'doctor'), 'HALO', 'skirt', None),
    ('monk', ('僧', '坊主', '拳法', '格闘'), ('monk', 'brawler', 'boxer', 'fighter'), 'NONE', 'sleeves-', 'BALD'),
    ('knight', ('騎士', '重戦士', '衛兵', '番人', '歩哨', '守衛', '番兵', '見張り', '守護', '盾', '槍兵', '近衛', '重装'), ('knight', 'guard', 'sentry', 'sentinel', 'warden', 'paladin', 'shield', 'lancer', 'armored', 'heavy'), 'HELM', 'sleeves', None),
    ('ninja', ('忍', '暗殺', '刺客', '盗賊', '斥候', '影', '怪盗', '隠密'), ('ninja', 'assassin', 'thief', 'scout', 'shade', 'burglar', 'rogue', 'cutthroat'), 'HOOD', 'sleeves', None),
    ('ranger', ('射手', '弓兵', '狩人', '野伏', '猟師', 'アーチャー', '弓'), ('archer', 'ranger', 'hunter', 'bowman'), 'HOOD', 'sleeves', None),
    ('gunner', ('砲手', '銃', '爆', '砲', '兵器', '爆弾'), ('gunner', 'cannon', 'bomber', 'bomb', 'grenad', 'artillery', 'demolition'), 'BAND', 'sleeves', None),
    ('brute', ('暴れ者', '襲撃者', '略奪', '破壊', '荒', '蛮', '重戦', '砕き', '剣闘'), ('raider', 'brute', 'berserk', 'marauder', 'gladiator', 'smasher'), 'BAND', 'sleeves-', 'SPIKY'),
    ('runner', ('走者', '決闘', '剣豪', '侍', '剣士', '競技'), ('runner', 'duelist', 'samurai', 'swordsman'), 'BAND', 'sleeves', None),
    ('maid', ('メイド', '給仕', '姫', '令嬢'), ('maid', 'princess', 'lady'), 'BAND', 'skirt', 'LONG'),
    ('farmer', ('農', '漁', '船頭', '筏', '麦わら'), ('farmer', 'fisher', 'raft', 'straw', 'boatman'), 'STRAW', 'sleeves', None),
    ('engineer', ('技師', '整備', '工兵', '工', '鍛冶', '機関士'), ('engineer', 'mechanic', 'smith', 'driver', 'miner'), 'GOGGLES', 'sleeves', None),
    ('courier', ('配達', '車掌', '運転', '御者', '船長', '水兵', '警官', '探検', '飛行'), ('postman', 'conductor', 'coachman', 'captain', 'sailor', 'officer', 'pilot', 'explorer'), 'CAP', 'sleeves', None),
    ('merchant', ('商人', '店員', '店主', '屋', '売り', '行商'), ('merchant', 'shopkeeper', 'vendor', 'clerk', 'trader', 'peddler'), 'CAP', 'sleeves', None),
    ('scholar', ('学者', '博士', '教授', '教師', '研究', '司書', '賢人'), ('professor', 'scholar', 'scientist', 'teacher', 'researcher', 'librarian'), 'GOGGLES', 'sleeves', None),
    ('bard', ('笛吹き', '吟遊', '楽', '歌'), ('piper', 'bard', 'musician', 'singer'), 'BAND', 'sleeves', None),
]

def detect(i, ja, en):
    t = ja + ' ' + en.lower()
    f = {'elem': None, 'color': None, 'sp': None, 'roles': []}
    # species first (animal/undead/etc), longer-key hits win by scanning order
    ja_s = re.sub('虎杖|猿飛|有馬|竜馬|馬場|鳥居|鬼火|鬼灯|馬鹿|象牙|羊皮紙|ドラゴンクエスト|ドラクエ', '', ja)   # surnames / words that only look like a species
    for sp in SPECIES:
        if has(ja_s, *sp[1]) or has(re.sub('dragon quest|ivory|parchment', '', en.lower()), *sp[2]): f['sp'] = sp; break
    for c in COLORS:
        if has(ja, *c[0]) or any(re.search(r'(?<![a-z])' + w + r'(?![a-z])', en.lower()) for w in c[1]): f['color'] = c[2]; break
    ja_e = ja.replace('水晶', '').replace('路地', '').replace('火薬', '').replace('土産', '')
    for e in ELEM:
        if has(ja_e, *e[1]) or has(en.lower(), *e[2]): f['elem'] = e; break
    core_ja, core_en = ja.split('の')[-1], ' '.join(en.split()[-2:])
    for src in ((core_ja, core_en), (ja, en)):
        f['roles'] = [r for r in ROLE if has(src[0], *r[1]) or has(src[1], *r[2])]
        if f['roles']: break
    return f

def shade(c, k):
    r, g, b = [min(255, int(x * k)) for x in (c >> 16 & 255, c >> 8 & 255, c & 255)]
    return '%02X%02X%02X' % (r, g, b)

ANIMAL = {'wolf', 'fox', 'cat', 'tiger', 'rabbit', 'bear', 'ape', 'pig', 'horse', 'bird', 'beast', 'lizard', 'fish', 'winged_bug', 'bug'}
QUAD = {'wolf', 'fox', 'cat', 'tiger', 'bear', 'pig', 'horse', 'lizard', 'beast', 'bug'}
PALETTE = ['5B7FA6', '7A9E6B', 'A6785B', '8E6FA6', 'B0905A', '5F8F8A', 'A65B5B', '6F6F8F', '8A9A5B', 'C2A25F', '4F6D8F', '9A5B7A', '6B8E7B', 'B07A4F', '5A5A6A', 'A38FBF']
HAIRS = ['2B2118', '5A3825', 'D8B45A', 'B5452D', '3E5FB8', 'E88FB4', 'EDEDED', '4FA35B', '7B4FB0', '111111']
SKINS = ['F2C9A0', 'E8B88A', 'D9A073', 'FAD7B8', 'C68A5E', '8D5A3B', 'F6D6C4']

def look(i, row, f):
    rnd = random.Random(row[0])
    skin = rnd.choice(SKINS); hair = rnd.choice(HAIRS)
    hs = rnd.choice(['SHORT', 'LONG', 'SPIKY', 'TWIN', 'PONY', 'SHORT', 'SPIKY', 'BALD'])
    top = bottom = accent = None
    head = 'NONE'; fl = {'cape': False, 'skirt': False, 'wings': False, 'tail': False, 'sleeves': rnd.random() < .6, 'float': False, 'quad': False}
    e, sp, rs, col = f['elem'], f['sp'], f['roles'], f['color']
    if e: top, accent = e[3], e[4];
    if e and rnd.random() < .7: hair = e[5]
    if col: top = col; accent = accent or shade(int(col, 16), 1.4)
    for r in rs:  # first role decides gear, later ones add flags
        if head == 'NONE': head = r[3]
        if r[4].endswith('-'): fl[r[4][:-1]] = False
        else: fl[r[4]] = True
        if r[5] and not (sp and sp[4]): hs = r[5]
    if rs and rs[0][0] == 'king': fl['cape'] = True
    if rs and rs[0][0] == 'knight' and not top: top = '8E96A3'
    if rs and rs[0][0] == 'ninja' and not col: top = top or '23232B'
    if rs and rs[0][0] in ('ranger',) and not (e or col): top = '4E6B3A'
    if rs and rs[0][0] == 'priest' and not (e or col): top = 'F2F0E6'; accent = 'E0B84A'
    if rs and rs[0][0] == 'mage' and not (e or col): top = rnd.choice(['5B3E8F', '2F4F8F', '7A2E4E', '2E6F6F'])
    if sp:
        skin = sp[3]
        if sp[4]: hair = sp[4]
        if sp[5] != 'NONE': head = sp[5]      # species features beat job gear
        for x in filter(None, sp[6].split(',')): fl[x] = True
        fl['float'] = sp[0] in ('ghost', 'fairy', 'winged_bug', 'angel'); fl['quad'] = sp[0] in QUAD
        if sp[0] in ('undead', 'robot', 'golem', 'slime', 'ghost'): hs = 'BALD'
        if sp[0] in ('wolf', 'fox', 'cat', 'tiger', 'rabbit', 'bear', 'ape', 'pig', 'horse', 'bird', 'beast', 'dragon', 'lizard', 'fish', 'winged_bug', 'bug'):
            hs = 'BALD'; fl['sleeves'] = False
        if sp[0] in ANIMAL and not (e or col or rs): top = shade(int(sp[4] or sp[3], 16), .95)
        if sp[0] in ('slime', 'ghost', 'golem', 'robot', 'zombie', 'undead') and not top: top = {'slime': '5BB84E', 'ghost': 'DDEBF5', 'golem': '77776F', 'robot': '6F7B8C', 'zombie': '55664A', 'undead': '8E8A78'}[sp[0]]
        if sp[0] == 'dragon' and not top: top = '3E7A48'
        if sp[0] == 'bird' and not accent: accent = 'F2B632'
    if not top: top = rnd.choice(PALETTE)
    bottom = bottom or shade(int(top, 16), .55)
    accent = accent or shade(int(top, 16), 1.35)
    return top, [skin, hair, hs, top, bottom, accent, head, ','.join(k for k, v in fl.items() if v) or '-']

# ---------------------------------------------------------------- stats
def tune_stats(row, f, ja, en):
    rnd = random.Random('s' + row[0])
    hp, sp_, dm, kb, kr, sc = float(row[3]), float(row[4]), float(row[5]), float(row[6]), float(row[7]), float(row[8])
    boss = 'BOSS' in row[13].split(',')
    t = ja + ' ' + en.lower()
    h = s = d = z = 1.0; r = 0.0
    def m(cond, hh=1, ss=1, dd=1, zz=1, rr=0):
        nonlocal h, s, d, z, r
        if cond: h *= hh; s *= ss; d *= dd; z *= zz; r += rr
    m(has(t, '見習い', '新入生', '新兵', '二等兵', '少年', '子供', '雛', 'apprentice', 'novice', 'recruit', 'private', 'newbie', 'first-year', 'kid', 'child', 'boy soldier'), .7, 1.05, .75)
    m(has(t, '上級', '熟練', '老兵', '古参', 'adept', 'veteran', 'elite', 'senior', 'seasoned'), 1.3, 1, 1.2, 1.05)
    m(has(t, '大魔導', '将軍', '元帥', '隊長', '団長', '総督', '大公', '覇者', 'archmage', 'general', 'marshal', 'captain', 'commander', 'governor'), 1.7, 1, 1.4, 1.12, .1)
    m(has(t, '皇帝', '女帝', '暴君', '魔王', '王', '女王', 'emperor', 'empress', 'tyrant', 'king', 'queen', 'overlord'), 1.5, .95, 1.3, 1.1, .1)
    m(has(t, '巨人', '巨神', '巨像', 'ゴーレム', '象', '竜', '龍', 'サイ', '熊', 'タイタン', 'ドラゴン', 'titan', 'giant', 'golem', 'dragon', 'elephant', 'rhino', 'colossus', 'behemoth', 'ogre', 'オーガ'), 1.5, .82, 1.25, 1.25, .25)
    m(has(t, '小人', '妖精', 'ネズミ', 'リス', '蟻', '蜂', '蝶', '虫', 'ノミ', '蚊', 'ハムスター', 'ピクシー', 'fairy', 'pixie', 'mouse', 'squirrel', 'ant ', 'bee', 'flea', 'tiny', 'small', 'insect'), .65, 1.2, .8, .82)
    m(has(t, '忍', '斥候', '暗殺', 'チーター', '走者', '疾風', '狼', '騎兵', 'ウサギ', '兎', '怪盗', 'ninja', 'scout', 'assassin', 'cheetah', 'runner', 'wolf', 'cavalry', 'rabbit', 'thief', 'rogue'), .85, 1.28, 1.0)
    m(has(t, '重装', '重戦士', '盾', '守', '戦車', '鎧', '衛兵', '番人', '歩哨', '亀', 'アルマジロ', '壁', '要塞', 'armor', 'heavy', 'shield', 'guard', 'tank', 'turtle', 'tortoise', 'armadillo', 'fortress', 'bulwark', 'sentry'), 1.45, .8, .85, 1.0, .3)
    m(has(t, '癒', '医', '僧', '聖職', '巫女', '施療', '治療', 'シスター', 'healer', 'medic', 'nurse', 'priest', 'cleric', 'monk', 'nun', 'doctor'), .9, 1, .6)
    m(has(t, '爆', '砲', '狙撃', '魔導', '魔女', '呪', '妖術', '錬金', 'bomb', 'cannon', 'sniper', 'mage', 'witch', 'curse', 'hexer', 'alchemist', 'gunner'), .78, 1, 1.3)
    m(has(t, '亡霊', '霊', '幽霊', 'ghost', 'spirit', 'wraith', 'phantom'), .7, 1.0, 1.05)
    m(has(t, 'スライム', 'slime'), 1.2, .7, .7)
    m(has(t, '暴れ者', '襲撃者', '剣闘', 'ベルセルク', 'berserk', 'raider', 'brute', 'gladiator'), 1.15, 1, 1.25)
    h *= rnd.uniform(.92, 1.08); d *= rnd.uniform(.92, 1.08); s *= rnd.uniform(.95, 1.05)
    if boss:  # bosses: keep them chunky, differentiate by body type
        lo, hi = 150, 520
        nhp = min(max(hp * (h ** .8) * rnd.uniform(.95, 1.25), lo), hi)
        nsc = min(max(sc * (z ** 1.2), 1.4), 2.8)
        ndm = min(max(dm * (d ** .6), 8), 24)
    else:
        nhp = min(max(hp * h, 10), 160)
        nsc = min(max(sc * z, .62), 2.0)
        ndm = min(max(dm * d, 1), 18)
    nsp = min(max(sp_ * s, .14), .50)
    nkr = min(max(kr + r, 0), .9)
    nkb = min(max(kb * (1 + (z - 1)), 0), 3.0)
    return ['%d' % round(nhp), '%.2f' % nsp, '%d' % round(ndm), '%.1f' % nkb, '%.1f' % nkr, '%.2f' % nsc]

# ---------------------------------------------------------------- abilities
def theme_perks(row, f, ja, en):
    t = ja + ' ' + en.lower()
    wpn, atk = row[10], row[9]
    staff = wpn == 'STAFF' or atk == 'FIREBALL'; bow = wpn == 'BOW' or atk == 'ARROW'
    add = []
    e = f['elem'][0] if f['elem'] else None
    if e == 'fire': add += ['FIRE', 'FLAMEARROW' if bow else 'FIREBALLS' if staff else 'FIREPROOF']
    if e == 'ice': add += ['CHILL', 'ICE' if staff else 'CHILLSTRIKE']
    if e == 'thunder': add += ['SHOCK', 'LIGHTNING' if staff else 'DISCHARGE']
    if e == 'wind': add += ['GUST' if staff else 'TAILWIND', 'SPRINTER']
    if e == 'water': add += ['AMPHIBIOUS', 'WAVE' if staff else 'SWIMMER']
    if e == 'earth': add += ['STONESKIN', 'TREMOR']
    if e == 'light': add += ['BLESS', 'SMITE' if not bow else 'CLEANSE']
    if e == 'dark': add += ['AURA_DRAIN' if not staff else 'CURSE', 'GLOOM']
    if e == 'poison': add += ['VENOM', 'TOXIC_ARROWS' if bow else 'POISON']
    if e == 'blood': add += ['LIFESTEAL', 'BLEED']
    if e == 'nature': add += ['REGEN', 'ENTANGLE']
    if e == 'metal': add += ['HARDEN', 'SHIELDBREAK']
    for r in f['roles'][:2]:
        add += {'ninja': ['STEALTH', 'BACKSTAB'], 'knight': ['AEGIS', 'BULWARK'], 'king': ['AURA_RALLY', 'VALORCALL'], 'priest': ['HEAL', 'CLEANSE'],
                'ranger': ['SNIPE', 'BARRAGE'], 'gunner': ['BOMB', 'SHRAPNEL'], 'bard': ['ANTHEM', 'LULLABY'], 'brute': ['RECKLESS', 'RAGE'],
                'runner': ['RIPOSTE', 'COMBOER'], 'mage': ['SUMMON'] if has(t, '召喚', 'summon') else [], 'monk': ['COMBOER']}.get(r[0], [])
    sp = f['sp'][0] if f['sp'] else None
    add += {'wolf': ['PACK', 'HOWL'], 'fox': ['EVASION', 'LEAP'], 'cat': ['LEAP', 'STEALTH'], 'tiger': ['LEAP', 'CRIT'], 'bear': ['HARDEN'], 'ape': ['LEAP', 'CLIMBER'],
            'pig': ['TRAMPLE', 'CHARGE'], 'horse': ['CHARGE', 'SPRINTER'], 'bird': ['GLIDE', 'AERIAL'], 'winged_bug': ['GLIDE', 'AERIAL'], 'bug': ['CLIMBER', 'VENOM'],
            'lizard': ['VENOM', 'CLIMBER'], 'dragon': ['BREATH', 'GLIDE'], 'demon': ['FIRE', 'AURA_CURSE'], 'oni': ['RAGE', 'CLEAVE'], 'ghost': ['PHASE', 'AURA_DRAIN'],
            'zombie': ['REGEN', 'AURA_POISON'], 'undead': ['REVIVE', 'BRITTLE'], 'golem': ['STONESKIN', 'SLEDGE'], 'robot': ['REFLECT', 'OVERDRIVE'], 'slime': ['SPLIT', 'BOUNCY'],
            'fairy': ['GLIDE', 'HEAL'], 'angel': ['GLIDE', 'BLESS'], 'fish': ['AMPHIBIOUS', 'SWIMMER'], 'plant': ['REGEN', 'ENTANGLE'], 'elf': ['SNIPE', 'EVASION']}.get(sp, [])
    if has(t, '召喚', 'summon') : add.append('SUMMON')
    if has(t, '人形', 'puppet', 'decoy'): add.append('DECOY')
    return [p for p in dict.fromkeys(add) if p in PERKS]

# ---------------------------------------------------------------- main
generic = collections.Counter(tuple(a[3:11]) for a in rows)
templates = {k for k, v in generic.items() if v >= 20} | {tuple(x.split('/')) for x in (  # the generator's archetype stat blocks (new batches still use them)
    '38/0.34/6/0.1/0.2/1.0/MELEE/NONE 30/0.28/4/0.0/0.0/1.0/FIREBALL/STAFF 40/0.32/6/0.1/0.1/1.0/MELEE/SWORD 90/0.24/9/0.8/0.5/1.45/MELEE/CLUB '
    '220/0.3/12/1.2/0.8/1.8/MELEE/SWORD 26/0.34/6/0.0/0.0/0.95/ARROW/BOW 80/0.22/7/0.6/0.6/1.3/MELEE/CLUB 30/0.26/2/0.0/0.0/0.95/MELEE/NONE '
    '24/0.42/6/0.0/0.0/0.92/MELEE/SWORD 30/0.3/5/0.0/0.0/1.0/ARROW/BOW 32/0.28/3/0.0/0.0/1.0/MELEE/NONE 44/0.3/6/0.2/0.2/1.05/MELEE/SPEAR '
    '26/0.44/6/0.0/0.0/0.92/MELEE/SWORD 22/0.36/3/0.0/0.0/0.9/MELEE/NONE').split()}
appear = []
newtuned = set()
for i, a in enumerate(rows):
    ja, en = JA.get(a[0], ''), EN.get(a[0], '')
    f = detect(i, ja, en)
    hand = i < HAND_ROWS
    if not hand and a[0] not in explicit:
        top, ap = look(i, a, f)
        a[2] = '0x' + top
        appear.append(a[0] + '|' + '|'.join(ap))
    if not hand and a[0] not in tuned and tuple(a[3:11]) in templates:
        a[3:9] = tune_stats(a, f, ja, en)
        boss = 'BOSS' in a[13].split(',')
        # spawn weight: x5 resolution, bosses and elites rare
        w = int(a[11]) * 5
        a[11] = str(2 if boss else 8 if float(a[3]) >= 100 else w)
        ps = list(dict.fromkeys(a[13].split(','))) if a[13] else []
        for p in theme_perks(a, f, ja, en):
            if p not in ps and len(ps) < 7: ps.append(p)
        a[13] = ','.join(ps)
        newtuned.add(a[0])
    elif hand and a[0] not in tuned:
        a[11] = str(int(a[11]) * 5) if int(a[11]) < 20 else a[11]; newtuned.add(a[0])
with open(R + 'stickman_types.txt', 'w', encoding='utf-8') as o: o.write('\n'.join('|'.join(a) for a in rows) + '\n')
# many generated rows share one identical look: vary hair/accent by id hash so crowds are not clones
import zlib
_cnt = collections.Counter(x.split('|', 1)[1] for x in appear)
_out = []
for x in appear:
    r = x.split('|')
    if _cnt['|'.join(r[1:])] > 6 and len(r) >= 8:
        h = zlib.crc32(r[0].encode())
        if r[3] != 'BALD': r[2] = HAIRS[h % len(HAIRS)]
        r[6] = PALETTE[(h >> 4) % len(PALETTE)]
    _out.append('|'.join(r))
appear = _out
# generated originals: spread hair style, generic headgear and cape over the id hash (roles keep their signature headgear)
_ex = set(open(R + 'existing_ids.txt').read().split())
_STY = ['SPIKY', 'SHORT', 'PONY', 'TWIN', 'LONG']
_HD = ['NONE', 'BAND', 'CAP', 'GOGGLES', 'NONE']
_out = []
for x in appear:
    r = x.split('|')
    if r[0] not in _ex and len(r) >= 9:
        h = zlib.crc32(r[0].encode()) >> 8
        if r[3] != 'BALD': r[3] = _STY[h % 5]
        if r[7] in ('NONE', 'BAND'): r[7] = _HD[(h >> 3) % 5]
        if r[8] == 'sleeves' and (h >> 6) % 5 == 0: r[8] = 'cape,sleeves'
    _out.append('|'.join(r))
appear = _out
# generated originals that still share an identical look (>3): vary top/bottom by id hash
_c2 = collections.Counter(x.split('|', 1)[1] for x in appear)
_out = []
for x in appear:
    r = x.split('|')
    if r[0] not in _ex and len(r) >= 9 and _c2['|'.join(r[1:])] > 3:
        h = zlib.crc32(r[0].encode()) >> 5
        r[4] = PALETTE[h % len(PALETTE)]; r[5] = PALETTE[(h >> 5) % len(PALETTE)]
    _out.append('|'.join(r))
appear = _out
with open(R + 'appearance_auto.txt', 'w', encoding='utf-8') as o:
    o.write('# generated by tools/quality.py: id|skin|hair|hairStyle|top|bottom|accent|head|flags (appearance.txt rows override)\n' + '\n'.join(appear) + '\n')
open(tuned_path, 'w').write('\n'.join(sorted(tuned | newtuned)) + '\n')
# spawns: themed characters only spawn in matching biomes, the rest everywhere in the overworld
GROUPS = {'snowy': '#forge:is_snowy', 'hot': '#forge:is_hot/overworld', 'ocean': '#minecraft:is_ocean', 'forest': '#minecraft:is_forest', 'rocky': '#minecraft:is_mountain'}  # one tag per file (lists are not accepted)
def group(a):
    ja, en = JA.get(a[0], ''), EN.get(a[0], '')
    f = detect(0, ja, en); e = f['elem'][0] if f['elem'] else None; sp = f['sp'][0] if f['sp'] else None
    if e == 'ice' or has(ja, 'ペンギン', 'ホッキョク', 'マンモス'): return 'snowy'
    if e == 'fire' or has(ja, '砂漠', 'ラクダ', 'サソリ', '砂', 'サボテン') or sp == 'lizard': return 'hot'
    if e == 'water' or sp == 'fish': return 'ocean'
    if e == 'nature' or sp in ('plant', 'ape') or has(ja, '森', '密林', '木こり'): return 'forest'
    if e == 'earth' or sp == 'golem' or has(ja, '山', '鉱', '洞窟', '坑'): return 'rocky'
    return None
sp_dir = R + 'data/stickman/forge/biome_modifier/'
old = json.load(open(sp_dir + 'spawns.json', encoding='utf-8'))
mm = {s_['type'].split(':')[1]: (s_.get('minCount', 1), s_.get('maxCount', 1)) for s_ in old['spawners']}
# the spawn lists are subsampled below, so pack sizes live in a side file (merged, never shrinks)
import zlib as _z
_cp = 'tools/spawn_counts.json'
try: _saved = {k: tuple(v) for k, v in json.load(open(_cp)).items()}
except FileNotFoundError: _saved = {}
_saved.update({k: v for k, v in mm.items() if k not in _saved}); mm = _saved
json.dump(mm, open(_cp, 'w'), sort_keys=True)
# vanilla monsters weigh ~500 in total: every list entry costs a scan step and 17k entries drowned vanilla spawns, so only a hash-picked
# subset spawns naturally (weight 1, hand-made canon characters picked more often); every character stays available by spawn egg
_canon = {l.split('|')[0] for l in open('tools/canon.txt', encoding='utf-8') if l.strip() and l[0] != '#'}
def _pick(i, themed):
    return _z.crc32(i.encode()) % (8 if themed else 24 if i in _canon else 48) == 0
by = collections.defaultdict(list)
for idx, a in enumerate(rows):
    g = group(a) if idx >= HAND_ROWS else None
    if _pick(a[0], g is not None): by[g].append({'type': 'stickman:' + a[0], 'weight': 1, 'minCount': mm.get(a[0], (1, 1))[0], 'maxCount': mm.get(a[0], (1, 1))[1]})
for g in [None] + list(GROUPS):
    name = 'spawns.json' if g is None else 'spawns_%s.json' % g
    json.dump({'type': 'forge:add_spawns', 'biomes': '#minecraft:is_overworld' if g is None else GROUPS[g], 'spawners': by[g]}, open(sp_dir + name, 'w', encoding='utf-8'), indent=1)
print('rows', len(rows), 'appearance', len(appear), 'newly tuned', len(newtuned), {str(k): len(v) for k, v in by.items()})
