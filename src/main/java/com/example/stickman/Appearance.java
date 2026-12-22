package com.example.stickman;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Per-character look. Explicit rows in appearance.txt win; anything missing is derived from id keywords, archetype and a stable hash. */
public final class Appearance {
    public enum Hair { BALD, SHORT, LONG, SPIKY, TWIN, PONY }
    public enum Head { NONE, WITCH, HELM, CROWN, HORNS, CAT, RABBIT, HALO, HOOD, BAND }

    public int skin, hair, top, bottom, accent;
    public Hair hairStyle;
    public Head head;
    public boolean cape, skirt, wings, tail, sleeves;

    private static final Map<String, String[]> EXPLICIT = load();
    private static final Map<String, Appearance> CACHE = new HashMap<>();
    private static final int[] SKIN = {0xF2C9A0, 0xE8B88A, 0xD9A073, 0xFAD7B8, 0xC68A5E, 0x8D5A3B, 0xF6D6C4};
    private static final int[] HAIR = {0x2B2118, 0x5A3825, 0xD8B45A, 0xB5452D, 0x3E5FB8, 0xE88FB4, 0xEDEDED, 0x4FA35B, 0x7B4FB0, 0x111111};

    private static Map<String, String[]> load() {
        Map<String, String[]> m = new HashMap<>();
        var in = Appearance.class.getResourceAsStream("/appearance.txt");
        if (in == null) return m;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String l;
            while ((l = r.readLine()) != null) {
                if (l.isBlank() || l.startsWith("#")) continue;
                String[] f = l.split("\\|", -1);
                if (f.length >= 9) m.put(f[0], f);
            }
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        return m;
    }

    public static synchronized Appearance of(StickmanType k) {
        return CACHE.computeIfAbsent(k.id, id -> build(k));
    }

    private static int col(String s, int def) { return s.isEmpty() || s.equals("-") ? def : Integer.parseInt(s, 16); }
    private static int shade(int c, float f) {
        int r = Math.min(255, (int) ((c >> 16 & 255) * f)), g = Math.min(255, (int) ((c >> 8 & 255) * f)), b = Math.min(255, (int) ((c & 255) * f));
        return r << 16 | g << 8 | b;
    }
    private static boolean has(String id, String... ks) { for (String s : ks) if (id.contains(s)) return true; return false; }

    private static Appearance build(StickmanType k) {
        String id = k.id;
        int h = id.hashCode() * 0x9E3779B1; h ^= h >>> 15;
        int hh = h & 0x7fffffff;
        Appearance a = new Appearance();
        a.skin = SKIN[hh % SKIN.length];
        a.hair = HAIR[(hh >> 5) % HAIR.length];
        a.top = k.color;
        a.bottom = shade(k.color, 0.55F);
        a.accent = shade(k.color, 1.35F);
        StickmanType.Wpn w = k.weapon;
        boolean boss = k.has(StickmanType.Perk.BOSS);
        // hair
        int hs = (hh >> 9) % 8;
        a.hairStyle = switch (hs) { case 0 -> Hair.SHORT; case 1 -> Hair.LONG; case 2 -> Hair.SPIKY; case 3 -> Hair.TWIN; case 4 -> Hair.PONY; case 5 -> Hair.SHORT; case 6 -> Hair.SPIKY; default -> Hair.BALD; };
        // headgear / extras from id keywords
        a.head = Head.NONE;
        if (has(id, "witch", "mage", "wizard", "mystic", "sorcer", "conjurer", "hexer", "hag", "seer", "oracle", "alchemist", "occult", "cultist")) a.head = Head.WITCH;
        else if (has(id, "knight", "guard", "sentinel", "warden", "bulwark", "paladin", "warder", "constable", "veteran", "crusader", "soldier", "shield")) a.head = Head.HELM;
        else if (has(id, "king", "queen", "emperor", "empress", "lord", "sovereign", "tyrant", "overlord", "monarch", "regent", "prince")) a.head = Head.CROWN;
        else if (has(id, "demon", "oni", "devil", "ogre", "dragon", "imp", "satan", "diablo", "titan", "colossus")) a.head = Head.HORNS;
        else if (has(id, "cat", "neko", "fox", "wolf", "tiger", "lion")) a.head = Head.CAT;
        else if (has(id, "rabbit", "bunny", "usagi")) a.head = Head.RABBIT;
        else if (has(id, "angel", "priest", "saint", "cleric", "chaplain", "monk", "healer", "medic", "sage")) a.head = Head.HALO;
        else if (has(id, "ninja", "assassin", "shade", "thief", "skulker", "cutthroat", "stalker", "prowler", "phantom", "smuggler", "shinobi")) a.head = Head.HOOD;
        else if (w == StickmanType.Wpn.SWORD && (hh >> 13) % 4 == 0) a.head = Head.BAND;
        else if (k.attack != StickmanType.Atk.MELEE && (hh >> 13) % 5 == 0) a.head = Head.WITCH;
        a.cape = boss || has(id, "king", "queen", "lord", "emperor", "knight", "mage", "wizard", "witch", "hero", "caped") || (hh >> 17) % 6 == 0;
        a.skirt = has(id, "witch", "queen", "princess", "maid", "priestess", "miko", "girl", "lady", "empress") || ((hh >> 19) % 5 == 0 && w != StickmanType.Wpn.CLUB);
        a.wings = k.has(StickmanType.Perk.GLIDE) || has(id, "angel", "dragon", "wing", "bird", "harpy", "fairy");
        a.tail = has(id, "fox", "cat", "wolf", "dragon", "tiger", "demon", "lizard", "devil", "serpent", "beast");
        a.sleeves = w != StickmanType.Wpn.NONE || (hh >> 21) % 2 == 0;
        // explicit overrides: id|skin|hair|hairStyle|top|bottom|accent|head|flags
        String[] f = EXPLICIT.get(id);
        if (f != null) {
            a.skin = col(f[1], a.skin); a.hair = col(f[2], a.hair);
            if (!f[3].equals("-")) a.hairStyle = Hair.valueOf(f[3]);
            a.top = col(f[4], a.top); a.bottom = col(f[5], a.bottom); a.accent = col(f[6], a.accent);
            if (!f[7].equals("-")) a.head = Head.valueOf(f[7]);
            if (!f[8].equals("-")) {
                String fl = "," + f[8] + ",";
                a.cape = fl.contains(",cape,"); a.skirt = fl.contains(",skirt,"); a.wings = fl.contains(",wings,");
                a.tail = fl.contains(",tail,"); a.sleeves = fl.contains(",sleeves,");
            }
        }
        return a;
    }
}
