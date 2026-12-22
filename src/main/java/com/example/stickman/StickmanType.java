package com.example.stickman;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** All stickman variants. One entity class, behaviour driven by the table in stickman_types.txt
 *  (a data file avoids the JVM 64KB static-initializer limit that thousands of enum constants hit). */
public final class StickmanType {
    private static final List<StickmanType> LIST = new ArrayList<>();
    private static final Map<String, StickmanType> BY_ID = new HashMap<>();
    private static final StickmanType[] ALL;
    static {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                StickmanType.class.getResourceAsStream("/stickman_types.txt"), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isBlank()) continue;
                StickmanType k = new StickmanType(line, LIST.size());
                LIST.add(k); BY_ID.put(k.id, k);
            }
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        ALL = LIST.toArray(new StickmanType[0]);
    }
    public static StickmanType[] values() { return ALL.clone(); }
    public static StickmanType byId(String id) { return BY_ID.get(id); }

    public static final StickmanType SWORDWRATH = byId("swordwrath"), ARCHIDON = byId("archidon"), GIANT = byId("giant"),
            MAGIKILL = byId("magikill"), MAGGOT = byId("maggot"), RED = byId("red"), GREEN = byId("green"),
            DEAD = byId("dead"), SKELATOR = byId("skelator");

    public enum Team { ORDER, ANIMATOR, CHAOS }
    public enum Atk { MELEE, ARROW, FIREBALL }
    public enum Wpn { NONE, SWORD, BOW, SPEAR, STAFF, CLUB }
    public enum Perk { RAGE, SHIELD, LEAP, GLIDE, FIRE, VENOM, BOSS, LIFESTEAL, THORNS, STEALTH, SPLIT, REGEN, DEATHBLAST, REFLECT, AURA_FIRE, AURA_FROST, CRIT, FRENZY, AURA_RALLY, REVIVE, AURA_POISON, EVASION, BLINK_HIT, LAST_WORDS, COUNTER, BLEED, CHILL, BRITTLE, NIGHTSTALKER, PACK, LONER, LAUNCHER, DAZZLE, MOMENTUM, SPORE_BURST, EMBERS, HARDEN, AURA_DRAIN, AURA_CURSE, ABSORB, TOXIC_ARROWS, FLAME_ARROWS, ROOT_HIT, CLEAVE, LAST_STAND, FIREPROOF, AMPHIBIOUS, TRAMPLE, STARVE, ESCALATE, DISTANT_GUARD, FORTUNE, AURA_SHOCK, BLOODRUSH, AURA_GUARD, AURA_MEND, MARKER, SKIRMISH, SHIELDBREAK, PIERCE, SHOCK, WARDED, HEAVY_ARROWS, RAINBORN, SOLARIZED, CLIMBER, SHIELDREGEN, LOOTY, ADRENALINE, REPRISAL, SURE_FOOTED, IRONGUT, RECOVERY, BOUNCY, STONESKIN, SWIFTSTART, FEATHERFALL, SWIMMER, SELFCURE, HUNTERSENSE, UNDERDOG, HEARTY, SPRINTER, FIRESTARTER, LEADFOOT, MOONLIT, SKITTISH, SAP, BLOODHOUND, FEASTER, PAINSENSE, VIGOR, OVERFLOW, HOTBLOOD, CHILLBLOOD, SECONDWIND, BEACON, LONGSTRIDE, GRITTY, PATIENT, AEGIS, OPENER, SCRAMBLE, NIGHTOWL, DAYWALKER, HIGHGROUND, DEEPROOTS, SURVIVOR, FIERYHIDE, FROSTHIDE, VENOMHIDE, HEXHIDE, DAZEHIDE, WITHERHIDE, GLOWHIDE, HUNGERHIDE, BLINDHIDE, LEVIHIDE, KINSHIP, LOWLIGHT, ALTITUDE, SANDSTRIDER, SNOWSTRIDER, ROOTSTRIDER, STORMBORN, MOONSTRUCK, DEEPDELVER, FINISHER, SOLOIST, BRIGHTSIDE, DAWNBORN, DUSKBORN, GIANTSLAYER, WETFOOT, SPRYFULL, ALLYWATCH, SEASONED, EAGER, DEFIANT, PLAYERBANE, RIVALRY, WATCHFUL, CANOPY, ICEWALKER, STONEFOOT, PLANKRUSH, GRASSRUNNER, NETHERFOOT, DESERTBORN, TAIGABORN, JUNGLEBORN, SWAMPBORN, FORESTBORN, PLAINSBORN, OCEANBORN, MOUNTAINBORN, SAVANNABORN, ICEBORN, MEADOWBORN, CAVEBORN, MIDDAY, MIDNIGHT, NEWMOON, BACKLINE, MIDRANGE, FRONTLINER, PULSE, AERIAL, INDOORS, PERFORMER, SHYSTEP, BOUNCEBACK, ARMORPIERCER, SOFTHUNTER, TOPDOG, UNDEADBANE, BEASTBANE, SPIDERBANE, ILLAGERBANE, CREEPERBANE, AQUATICBANE, ENDERBANE, SKELEBANE, ZOMBIEBANE, WITCHBANE, SLIMEBANE, GOLEMBANE, BLAZEBANE, PHANTOMBANE, PIGLINBANE, RAVAGERBANE, GUARDIANBANE, WITHERBANE, BOSSBANE, MONSTERBANE, SKYBANE, PLUNGE, WALLCLINGER, UNDERWATERFIST, HALFHEART, FULLTANK, STEADYHEART, DUELIST, SOLIDARITY, FREEAGENT, FRESHSTRIKE, SCENTTRACK, PRIMETIME, BURNBANE, FROSTBANE, COMBOER, POISONBANE, DECAYBANE, MIREBANE,
        // active skills (random, cooldown based)
        DASH, SHOCKWAVE, TRIPLE, POISON, LIGHTNING, ICE, TELEPORT, WHIRL, SUMMON, EXPLODE, FIREBALLS, HEAL, MASS_HEAL, BLAST, GAZE, PULL, GUST, METEOR, CURSE, CHAIN, RING, GUARD, HASTE, SNARE, DRAIN, BARRAGE, QUAKE, STUN, DECOY, SMOKE, SPIKES, BLIZZARD, CLOUD, CHARGE, SWAP, BEAM, LEVITATE, TORNADO, TAUNT, BASH, IMMOLATE, SANDSTORM, STASIS, WARD, RAINFALL, NOVA, SHRIEK, VORTEX, FLASH, SNIPE, FISSURE, TURRET, REWIND, DEFLECT, HOWL, CLEANSE, SKYDIVE, STORM, BLOODPACT, PUNCHSHOT, FLAMEARROW, SPRAY, BANISH, RECALL, EXECUTE, WITHERZONE, SWEEP, MINE, BACKSTAB, SHATTER, WAVE, BOMB, CHARM, PURGE, SPEARTHROW, SEED, BREATH, BLOODSTORM, BLITZ, DISENGAGE, ANTHEM, LIFESWAP, STEALSPEED, TRANQ, FAN, DISCHARGE, TOTEM, FLING, WEAKEN, HOIST, SLOWFIELD, PUSHBACK, GLOOM, HOPBACK, SPARKS, WILT, DIZZY, NUMB, BLESS, SPITE, LOB, SHIVER, SCORCH, BRAND, SURGE, SMITE, SPURS, WARMTH, BOLSTER, HAMSTRING, FOCUS, PATCHUP, JOLT, DOUSE, CONFOUND, VANISH, TOLL, SHRAPNEL, KNOCKDOWN, WARDALLY, LUNGE, BULWARK, TREMOR, LEECHBOLT, RECKLESS, ENDURE, TAILWIND, SOOTHE, ENTANGLE, EMPOWER, MALAISE, OFFERING, SPOTLIGHT, CLAMP, GALVANIZE, FEVER, BREATHER, CATAPULT, RAMPART, LEECHWAVE, STAGGER, PINGSCAN, OVERDRIVE, IMPACT, REGROUP, MAGNETIZE, LASTRITES, EXPLOIT, CAUTERIZE, RUSHDOWN, WEBSNARE, PUNISH, WARDBREAK, RIPOSTE, CHILLSTRIKE, FRIGHTEN, FADEOUT, SHAKEOFF, DEFUSE, DISPEL, LULLABY, VENGEANCE, CRUSHWAVE, STEALWARD, SHARELIFE, PHASE, CROWDBLAST, SLEDGE, SKYBREAK, ENFEEBLEFIELD, VALORCALL, SONICSLAP, WARCHANT, PACKSTRIKE, UNITYWARD, BALANCE, RALLYDRAIN, FLAMEBURST, DEEPFREEZE, CONTAGION, RENDING;
        public boolean skill() { return ordinal() >= DASH.ordinal(); } }

    /** ids of types based on existing (non-original) characters; they go in the "Existing" creative tab. */
    private static final java.util.Set<String> EXISTING = loadExisting();
    private static java.util.Set<String> loadExisting() {
        java.util.Set<String> s = new java.util.HashSet<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                StickmanType.class.getResourceAsStream("/existing_ids.txt"), StandardCharsets.UTF_8))) {
            String l;
            while ((l = r.readLine()) != null) if (!l.isBlank()) s.add(l.trim());
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        return s;
    }
    /** hand-built characters (tools/canon.txt, hand-written looks) are listed first in the creative tabs */
    private static final java.util.Set<String> FEATURED = loadList("/featured_ids.txt");
    private static java.util.Set<String> loadList(String res) {
        java.util.Set<String> s = new java.util.HashSet<>();
        var in = StickmanType.class.getResourceAsStream(res);
        if (in == null) return s;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String l; while ((l = r.readLine()) != null) if (!l.isBlank()) s.add(l.trim());
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        return s;
    }
    public boolean featured() { return FEATURED.contains(id); }
    public boolean existing() { return EXISTING.contains(id); }
    public static final String[] ROLES = {"boss", "magic", "ranged", "heavy", "melee", "fighter"};
    /** creative-tab category */
    public String role() {
        if (has(Perk.BOSS)) return "boss";
        if (attack == Atk.FIREBALL) return "magic";
        if (attack == Atk.ARROW) return "ranged";
        if (weapon == Wpn.CLUB || scale >= 1.3) return "heavy";
        if (weapon == Wpn.SWORD || weapon == Wpn.SPEAR) return "melee";
        return "fighter";
    }
    private final int ord;
    public int ordinal() { return ord; }
    public String name() { return id.toUpperCase(); }
    public final String id;
    public final Team team;
    public final int color;
    public final double health, speed, damage, knockback, knockbackResist, scale;
    public final Atk attack;
    public final Wpn weapon;
    public final int spawnWeight;
    public final int shootInterval;
    public final Set<Perk> perks;

    /** spec = id|TEAM|color|health|speed|damage|knockback|knockbackResist|scale|ATK|WPN|spawnWeight|shootInterval|PERK,PERK
     *  (one string per constant keeps the enum static initializer under the 64KB JVM method limit). */
    private StickmanType(String spec, int ordinal) {
        this.ord = ordinal;
        String[] a = spec.split("\\|", -1);
        this.id = a[0]; this.team = Team.valueOf(a[1]); this.color = Integer.decode(a[2]);
        this.health = Double.parseDouble(a[3]); this.speed = Double.parseDouble(a[4]); this.damage = Double.parseDouble(a[5]);
        this.knockback = Double.parseDouble(a[6]); this.knockbackResist = Double.parseDouble(a[7]); this.scale = Double.parseDouble(a[8]);
        this.attack = Atk.valueOf(a[9]); this.weapon = Wpn.valueOf(a[10]);
        this.spawnWeight = Integer.parseInt(a[11]); this.shootInterval = Integer.parseInt(a[12]);
        EnumSet<Perk> ps = EnumSet.noneOf(Perk.class);
        if (!a[13].isEmpty()) for (String x : a[13].split(",")) ps.add(Perk.valueOf(x));
        this.perks = ps;
    }

    public boolean has(Perk p) { return perks.contains(p); }
}
