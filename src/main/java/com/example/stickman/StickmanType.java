package com.example.stickman;

import java.util.EnumSet;
import java.util.Set;

/** All stickman variants. One entity class, behaviour driven by this table. */
public enum StickmanType {
    // Stick War "Order Empire" units
    SWORDWRATH("swordwrath", Team.ORDER, 0x333333, 20, 0.30, 4, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.SWORD, 30, 0, Perk.RAGE, Perk.DASH, Perk.WHIRL),
    ARCHIDON("archidon", Team.ORDER, 0x2E5E8C, 16, 0.25, 3, 0.0, 0.0, 1.0, Atk.ARROW, Wpn.BOW, 25, 30, Perk.TRIPLE, Perk.POISON),
    SPEARTON("spearton", Team.ORDER, 0xB8962E, 32, 0.22, 6, 0.3, 0.2, 1.1, Atk.MELEE, Wpn.SPEAR, 20, 0, Perk.SHIELD, Perk.DASH, Perk.SHOCKWAVE),
    MAGIKILL("magikill", Team.ORDER, 0x7A2EB8, 20, 0.25, 3, 0.0, 0.0, 1.0, Atk.FIREBALL, Wpn.STAFF, 12, 45, Perk.LIGHTNING, Perk.ICE, Perk.FIREBALLS, Perk.TELEPORT),
    GIANT("giant", Team.ORDER, 0x555555, 100, 0.18, 14, 1.5, 0.8, 2.5, Atk.MELEE, Wpn.CLUB, 2, 0, Perk.SHOCKWAVE, Perk.EXPLODE),
    // Animator vs. Animation colored stickmen
    RED("red", Team.ANIMATOR, 0xFF2020, 24, 0.36, 5, 0.2, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 12, 0, Perk.DASH, Perk.WHIRL),
    BLUE("blue", Team.ANIMATOR, 0x2060FF, 22, 0.28, 4, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 12, 0, Perk.GLIDE, Perk.ICE, Perk.TELEPORT),
    GREEN("green", Team.ANIMATOR, 0x20C020, 20, 0.30, 3, 0.0, 0.0, 1.0, Atk.ARROW, Wpn.BOW, 12, 20, Perk.TRIPLE, Perk.POISON),
    YELLOW("yellow", Team.ANIMATOR, 0xFFD700, 20, 0.34, 4, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 12, 0, Perk.LEAP, Perk.LIGHTNING, Perk.DASH),
    MERIC("meric", Team.ORDER, 0x40C8A0, 24, 0.26, 2, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.STAFF, 10, 0, Perk.MASS_HEAL, Perk.HEAL, Perk.ICE),
    SHADOWRATH("shadowrath", Team.ORDER, 0x202040, 18, 0.40, 5, 0.0, 0.0, 0.95, Atk.MELEE, Wpn.SWORD, 10, 0, Perk.VENOM, Perk.TELEPORT, Perk.DASH),
    JUGGERKNIGHT("juggerknight", Team.ORDER, 0x8899AA, 60, 0.20, 9, 0.8, 0.6, 1.4, Atk.MELEE, Wpn.CLUB, 5, 0, Perk.SHIELD, Perk.SHOCKWAVE, Perk.DASH),
    BOMBER("bomber", Team.CHAOS, 0xAA3300, 14, 0.38, 2, 0.0, 0.0, 0.9, Atk.MELEE, Wpn.NONE, 10, 0, Perk.BLAST, Perk.DASH),
    DEAD("dead", Team.CHAOS, 0x6B8E4E, 22, 0.24, 4, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 20, 0, Perk.VENOM, Perk.LEAP),
    SKELATOR("skelator", Team.CHAOS, 0xDDDDCC, 20, 0.26, 4, 0.0, 0.0, 1.0, Atk.ARROW, Wpn.BOW, 14, 25, Perk.TRIPLE, Perk.FIRE),
    MEDUSA("medusa", Team.CHAOS, 0x228855, 40, 0.24, 5, 0.0, 0.2, 1.1, Atk.FIREBALL, Wpn.STAFF, 4, 40, Perk.GAZE, Perk.POISON, Perk.TELEPORT),
    KYTCHU("kytchu", Team.CHAOS, 0x990033, 34, 0.40, 6, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.SWORD, 6, 0, Perk.VENOM, Perk.DASH, Perk.WHIRL),
    PURPLE("purple", Team.ANIMATOR, 0xA020F0, 22, 0.32, 4, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 10, 0, Perk.TELEPORT, Perk.LIGHTNING),
    CYAN("cyan", Team.ANIMATOR, 0x20E0E0, 22, 0.32, 4, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 10, 0, Perk.GLIDE, Perk.ICE, Perk.DASH),
    PINK("pink", Team.ANIMATOR, 0xFF70B0, 26, 0.30, 4, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 10, 0, Perk.MASS_HEAL, Perk.WHIRL),
    DARK_LORD("dark_lord", Team.CHAOS, 0x330033, 220, 0.26, 12, 1.2, 0.9, 1.7, Atk.MELEE, Wpn.STAFF, 1, 0, Perk.BOSS, Perk.FIRE, Perk.SHOCKWAVE, Perk.LIGHTNING, Perk.SUMMON, Perk.EXPLODE, Perk.FIREBALLS, Perk.HEAL),
    CHAOS_GIANT("chaos_giant", Team.CHAOS, 0x661111, 320, 0.20, 18, 2.0, 1.0, 3.0, Atk.MELEE, Wpn.CLUB, 1, 0, Perk.BOSS, Perk.SHOCKWAVE, Perk.DASH, Perk.LEAP, Perk.EXPLODE),
    MARROWKAI("marrowkai", Team.CHAOS, 0x55AA77, 240, 0.26, 8, 0.4, 0.8, 1.6, Atk.FIREBALL, Wpn.STAFF, 1, 35, Perk.BOSS, Perk.SUMMON, Perk.GAZE, Perk.LIGHTNING, Perk.TELEPORT, Perk.HEAL, Perk.FIREBALLS),
    GRIFFON("griffon", Team.CHAOS, 0xC09030, 200, 0.34, 10, 0.6, 0.6, 2.0, Atk.FIREBALL, Wpn.NONE, 1, 30, Perk.BOSS, Perk.GLIDE, Perk.LEAP, Perk.DASH, Perk.FIREBALLS, Perk.LIGHTNING),
    ECLIPSOR("eclipsor", Team.CHAOS, 0x111133, 220, 0.30, 9, 0.5, 0.7, 1.8, Atk.ARROW, Wpn.BOW, 1, 20, Perk.BOSS, Perk.TRIPLE, Perk.POISON, Perk.TELEPORT, Perk.ICE, Perk.SUMMON),
    STATUE_GUARDIAN("statue_guardian", Team.ORDER, 0xCCCCCC, 360, 0.16, 16, 1.5, 1.0, 2.6, Atk.MELEE, Wpn.SPEAR, 1, 0, Perk.BOSS, Perk.SHIELD, Perk.SHOCKWAVE, Perk.MASS_HEAL, Perk.WHIRL),
    SECOND_COMING("second_coming", Team.ANIMATOR, 0xFF6A00, 280, 0.38, 14, 1.0, 0.8, 1.9, Atk.MELEE, Wpn.STAFF, 1, 0, Perk.BOSS, Perk.FIRE, Perk.LEAP, Perk.DASH, Perk.WHIRL, Perk.SHOCKWAVE, Perk.LIGHTNING, Perk.EXPLODE),
    ALBOWTROSS("albowtross", Team.ORDER, 0x5588CC, 18, 0.32, 3, 0.0, 0.0, 1.0, Atk.ARROW, Wpn.BOW, 8, 22, Perk.GLIDE, Perk.TRIPLE, Perk.DASH),
    CAPTAIN("captain", Team.ORDER, 0xD4AF37, 45, 0.26, 7, 0.4, 0.3, 1.15, Atk.MELEE, Wpn.SWORD, 5, 0, Perk.SHIELD, Perk.DASH, Perk.WHIRL, Perk.MASS_HEAL),
    ROYAL_GUARD("royal_guard", Team.ORDER, 0x7788AA, 70, 0.18, 8, 0.6, 0.7, 1.3, Atk.MELEE, Wpn.SPEAR, 4, 0, Perk.SHIELD, Perk.SHOCKWAVE),
    CRAWLER("crawler", Team.CHAOS, 0x883322, 12, 0.44, 3, 0.0, 0.0, 0.6, Atk.MELEE, Wpn.NONE, 16, 0, Perk.LEAP, Perk.VENOM, Perk.DASH),
    TOXIC_DEAD("toxic_dead", Team.CHAOS, 0x88DD22, 26, 0.24, 4, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 10, 0, Perk.VENOM, Perk.POISON, Perk.BLAST),
    CHAOS_MAGE("chaos_mage", Team.CHAOS, 0xAA2266, 20, 0.25, 3, 0.0, 0.0, 1.0, Atk.FIREBALL, Wpn.STAFF, 8, 40, Perk.FIREBALLS, Perk.LIGHTNING, Perk.ICE),
    WRAITH("wraith", Team.CHAOS, 0x8888CC, 24, 0.34, 5, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 6, 0, Perk.TELEPORT, Perk.GAZE, Perk.GLIDE),
    WHITE("white", Team.ANIMATOR, 0xF0F0F0, 22, 0.30, 3, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 10, 0, Perk.HEAL, Perk.MASS_HEAL, Perk.ICE),
    BLACK("black", Team.ANIMATOR, 0x181818, 24, 0.38, 6, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 8, 0, Perk.VENOM, Perk.TELEPORT, Perk.DASH),
    BROWN("brown", Team.ANIMATOR, 0x8B5A2B, 50, 0.22, 7, 0.6, 0.5, 1.2, Atk.MELEE, Wpn.CLUB, 8, 0, Perk.SHOCKWAVE, Perk.WHIRL),
    LIME("lime", Team.ANIMATOR, 0xA0FF30, 20, 0.34, 3, 0.0, 0.0, 1.0, Atk.ARROW, Wpn.BOW, 10, 18, Perk.TRIPLE, Perk.POISON, Perk.DASH),
    GOLD("gold", Team.ANIMATOR, 0xFFC000, 40, 0.34, 7, 0.4, 0.3, 1.1, Atk.MELEE, Wpn.SWORD, 5, 0, Perk.FIRE, Perk.LIGHTNING, Perk.DASH, Perk.LEAP),
    SCOUT("scout", Team.ORDER, 0x99CC66, 16, 0.46, 3, 0.0, 0.0, 0.9, Atk.MELEE, Wpn.SWORD, 12, 0, Perk.DASH, Perk.LEAP),
    SNIPER("sniper", Team.ORDER, 0x445566, 14, 0.22, 9, 0.0, 0.0, 1.0, Atk.ARROW, Wpn.BOW, 6, 60, Perk.POISON, Perk.TELEPORT),
    ENGINEER("engineer", Team.ORDER, 0xCC8833, 24, 0.24, 3, 0.0, 0.0, 1.0, Atk.FIREBALL, Wpn.STAFF, 5, 40, Perk.SUMMON, Perk.EXPLODE, Perk.FIREBALLS),
    BONE_GIANT("bone_giant", Team.CHAOS, 0xE8E8D0, 110, 0.18, 13, 1.4, 0.8, 2.3, Atk.MELEE, Wpn.CLUB, 2, 0, Perk.SHOCKWAVE, Perk.SUMMON),
    SPITTER("spitter", Team.CHAOS, 0x66AA33, 18, 0.28, 3, 0.0, 0.0, 1.0, Atk.ARROW, Wpn.BOW, 12, 30, Perk.POISON, Perk.TRIPLE, Perk.GAZE),
    DEMON("demon", Team.CHAOS, 0xDD2200, 50, 0.32, 8, 0.6, 0.4, 1.3, Atk.MELEE, Wpn.SWORD, 4, 0, Perk.FIRE, Perk.DASH, Perk.EXPLODE, Perk.FIREBALLS),
    ASSASSIN("assassin", Team.CHAOS, 0x2A0A3A, 20, 0.42, 7, 0.0, 0.0, 0.95, Atk.MELEE, Wpn.SWORD, 8, 0, Perk.VENOM, Perk.TELEPORT, Perk.WHIRL),
    NAVY("navy", Team.ANIMATOR, 0x102060, 30, 0.30, 5, 0.2, 0.2, 1.05, Atk.MELEE, Wpn.NONE, 10, 0, Perk.ICE, Perk.SHOCKWAVE, Perk.GLIDE),
    MAGENTA("magenta", Team.ANIMATOR, 0xE020A0, 22, 0.32, 4, 0.0, 0.0, 1.0, Atk.FIREBALL, Wpn.STAFF, 10, 35, Perk.FIREBALLS, Perk.LIGHTNING, Perk.TELEPORT),
    SILVER("silver", Team.ANIMATOR, 0xC0C0D0, 34, 0.30, 6, 0.3, 0.3, 1.05, Atk.MELEE, Wpn.SWORD, 8, 0, Perk.SHIELD, Perk.DASH, Perk.WHIRL),
    TEAL("teal", Team.ANIMATOR, 0x008080, 22, 0.32, 3, 0.0, 0.0, 1.0, Atk.ARROW, Wpn.BOW, 10, 22, Perk.ICE, Perk.TRIPLE, Perk.GLIDE),
    CRIMSON("crimson", Team.ANIMATOR, 0xB00020, 36, 0.36, 8, 0.4, 0.2, 1.1, Atk.MELEE, Wpn.NONE, 6, 0, Perk.RAGE, Perk.FIRE, Perk.LEAP, Perk.DASH),
    PHALANX("phalanx", Team.ORDER, 0xA08040, 48, 0.19, 6, 0.5, 0.6, 1.2, Atk.MELEE, Wpn.SPEAR, 6, 0, Perk.SHIELD, Perk.SHOCKWAVE, Perk.DASH),
    BERSERKER("berserker", Team.ORDER, 0x992222, 30, 0.38, 8, 0.2, 0.0, 1.05, Atk.MELEE, Wpn.CLUB, 6, 0, Perk.RAGE, Perk.LEAP, Perk.WHIRL, Perk.DASH),
    PRIEST("priest", Team.ORDER, 0xFFF0C0, 22, 0.24, 2, 0.0, 0.0, 1.0, Atk.FIREBALL, Wpn.STAFF, 6, 45, Perk.MASS_HEAL, Perk.HEAL, Perk.LIGHTNING),
    RANGER("ranger", Team.ORDER, 0x2E7D32, 18, 0.30, 3, 0.0, 0.0, 1.0, Atk.ARROW, Wpn.BOW, 10, 16, Perk.TRIPLE, Perk.POISON, Perk.DASH),
    GHOUL("ghoul", Team.CHAOS, 0x556B2F, 38, 0.30, 6, 0.0, 0.2, 1.1, Atk.MELEE, Wpn.NONE, 10, 0, Perk.VENOM, Perk.LEAP, Perk.DASH),
    BANSHEE("banshee", Team.CHAOS, 0xBBBBFF, 20, 0.30, 3, 0.0, 0.0, 1.0, Atk.FIREBALL, Wpn.NONE, 6, 40, Perk.GAZE, Perk.GLIDE, Perk.TELEPORT, Perk.ICE),
    LICH("lich", Team.CHAOS, 0x33CCAA, 60, 0.22, 5, 0.0, 0.5, 1.2, Atk.FIREBALL, Wpn.STAFF, 3, 35, Perk.SUMMON, Perk.ICE, Perk.LIGHTNING, Perk.HEAL, Perk.TELEPORT),
    REAPER("reaper", Team.CHAOS, 0x1A1A1A, 44, 0.34, 9, 0.2, 0.3, 1.2, Atk.MELEE, Wpn.SWORD, 3, 0, Perk.VENOM, Perk.WHIRL, Perk.TELEPORT, Perk.GAZE),
    INDIGO("indigo", Team.ANIMATOR, 0x4B0082, 24, 0.32, 4, 0.0, 0.0, 1.0, Atk.FIREBALL, Wpn.STAFF, 10, 38, Perk.LIGHTNING, Perk.ICE, Perk.TELEPORT),
    OLIVE("olive", Team.ANIMATOR, 0x808000, 32, 0.28, 5, 0.2, 0.2, 1.05, Atk.MELEE, Wpn.NONE, 10, 0, Perk.VENOM, Perk.SHOCKWAVE, Perk.LEAP),
    PEACH("peach", Team.ANIMATOR, 0xFFB080, 24, 0.34, 4, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 10, 0, Perk.HEAL, Perk.DASH, Perk.WHIRL, Perk.GLIDE),
    VIOLET("violet", Team.ANIMATOR, 0x9400D3, 26, 0.33, 5, 0.0, 0.0, 1.0, Atk.ARROW, Wpn.BOW, 9, 20, Perk.TRIPLE, Perk.LIGHTNING, Perk.TELEPORT),
    KNIGHT("knight", Team.ORDER, 0x9AA5B5, 52, 0.22, 7, 0.5, 0.5, 1.2, Atk.MELEE, Wpn.SWORD, 6, 0, Perk.SHIELD, Perk.DASH, Perk.WHIRL),
    SAMURAI("samurai", Team.ORDER, 0xC03030, 30, 0.36, 8, 0.0, 0.1, 1.0, Atk.MELEE, Wpn.SWORD, 6, 0, Perk.DASH, Perk.WHIRL, Perk.TELEPORT),
    FROST_MAGE("frost_mage", Team.ORDER, 0x80D8FF, 20, 0.25, 3, 0.0, 0.0, 1.0, Atk.FIREBALL, Wpn.STAFF, 6, 40, Perk.ICE, Perk.SHOCKWAVE, Perk.TELEPORT),
    CATAPULT("catapult", Team.ORDER, 0x8B6B3A, 60, 0.12, 4, 0.5, 0.9, 1.5, Atk.FIREBALL, Wpn.NONE, 2, 70, Perk.EXPLODE, Perk.FIREBALLS),
    PLAGUE("plague", Team.CHAOS, 0x9ACD32, 28, 0.26, 3, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 8, 0, Perk.VENOM, Perk.POISON, Perk.GAZE),
    IMP("imp", Team.CHAOS, 0xFF5522, 12, 0.42, 3, 0.0, 0.0, 0.7, Atk.FIREBALL, Wpn.NONE, 14, 30, Perk.FIRE, Perk.FIREBALLS, Perk.GLIDE, Perk.DASH),
    GOLEM("golem", Team.CHAOS, 0x666655, 130, 0.16, 15, 1.6, 1.0, 2.2, Atk.MELEE, Wpn.CLUB, 2, 0, Perk.SHOCKWAVE, Perk.EXPLODE),
    VAMPIRE("vampire", Team.CHAOS, 0x880022, 40, 0.34, 6, 0.0, 0.2, 1.05, Atk.MELEE, Wpn.NONE, 4, 0, Perk.VENOM, Perk.TELEPORT, Perk.GLIDE, Perk.HEAL),
    ORANGE("orange", Team.ANIMATOR, 0xFF9020, 30, 0.34, 5, 0.2, 0.2, 1.05, Atk.MELEE, Wpn.NONE, 8, 0, Perk.FIRE, Perk.LEAP, Perk.DASH),
    MINT("mint", Team.ANIMATOR, 0x80FFC0, 22, 0.32, 3, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 10, 0, Perk.ICE, Perk.MASS_HEAL, Perk.GLIDE),
    MAROON("maroon", Team.ANIMATOR, 0x700020, 46, 0.24, 8, 0.7, 0.5, 1.25, Atk.MELEE, Wpn.CLUB, 6, 0, Perk.SHOCKWAVE, Perk.RAGE, Perk.LEAP),
    SKY("sky", Team.ANIMATOR, 0x87CEEB, 20, 0.36, 4, 0.0, 0.0, 1.0, Atk.ARROW, Wpn.BOW, 10, 18, Perk.GLIDE, Perk.TRIPLE, Perk.LIGHTNING, Perk.DASH),
    PALADIN("paladin", Team.ORDER, 0xFFE070, 56, 0.21, 8, 0.6, 0.6, 1.25, Atk.MELEE, Wpn.SWORD, 4, 0, Perk.SHIELD, Perk.HEAL, Perk.SHOCKWAVE, Perk.LIGHTNING),
    NINJA("ninja", Team.ORDER, 0x101010, 16, 0.46, 5, 0.0, 0.0, 0.95, Atk.MELEE, Wpn.SWORD, 8, 0, Perk.TELEPORT, Perk.DASH, Perk.WHIRL, Perk.VENOM),
    ARCHMAGE("archmage", Team.ORDER, 0x6A1B9A, 36, 0.24, 4, 0.0, 0.3, 1.1, Atk.FIREBALL, Wpn.STAFF, 2, 35, Perk.LIGHTNING, Perk.ICE, Perk.FIREBALLS, Perk.TELEPORT, Perk.EXPLODE),
    SLINGER("slinger", Team.ORDER, 0xBB9966, 16, 0.34, 2, 0.0, 0.0, 0.9, Atk.ARROW, Wpn.BOW, 12, 14, Perk.TRIPLE, Perk.DASH),
    WISP("wisp", Team.CHAOS, 0x66FFFF, 10, 0.40, 3, 0.0, 0.0, 0.6, Atk.FIREBALL, Wpn.NONE, 10, 28, Perk.GLIDE, Perk.TELEPORT, Perk.LIGHTNING, Perk.FIREBALLS),
    HOUND("hound", Team.CHAOS, 0x443322, 24, 0.50, 6, 0.0, 0.0, 0.8, Atk.MELEE, Wpn.NONE, 12, 0, Perk.LEAP, Perk.DASH, Perk.VENOM),
    BRUTE("brute", Team.CHAOS, 0x884433, 80, 0.20, 11, 1.2, 0.7, 1.7, Atk.MELEE, Wpn.CLUB, 4, 0, Perk.RAGE, Perk.SHOCKWAVE, Perk.DASH),
    WARLOCK("warlock", Team.CHAOS, 0x550088, 34, 0.24, 4, 0.0, 0.3, 1.1, Atk.FIREBALL, Wpn.STAFF, 5, 38, Perk.SUMMON, Perk.GAZE, Perk.FIREBALLS, Perk.HEAL, Perk.BLAST),
    ROSE("rose", Team.ANIMATOR, 0xFF3366, 24, 0.34, 5, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 10, 0, Perk.VENOM, Perk.DASH, Perk.WHIRL),
    TURQUOISE("turquoise", Team.ANIMATOR, 0x30D5C8, 24, 0.33, 4, 0.0, 0.0, 1.0, Atk.ARROW, Wpn.BOW, 10, 20, Perk.ICE, Perk.TRIPLE, Perk.TELEPORT),
    CHARCOAL("charcoal", Team.ANIMATOR, 0x383838, 40, 0.26, 7, 0.4, 0.4, 1.15, Atk.MELEE, Wpn.NONE, 8, 0, Perk.FIRE, Perk.SHOCKWAVE, Perk.EXPLODE),
    AMBER("amber", Team.ANIMATOR, 0xFFBF00, 28, 0.35, 5, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 10, 0, Perk.LIGHTNING, Perk.LEAP, Perk.DASH, Perk.GLIDE),
    GUNNER("gunner", Team.ORDER, 0x607D8B, 20, 0.26, 5, 0.0, 0.0, 1.0, Atk.ARROW, Wpn.BOW, 8, 12, Perk.TRIPLE, Perk.EXPLODE),
    MONK("monk", Team.ORDER, 0xFF8F00, 28, 0.38, 6, 0.3, 0.2, 1.0, Atk.MELEE, Wpn.NONE, 6, 0, Perk.DASH, Perk.WHIRL, Perk.SHOCKWAVE, Perk.HEAL),
    TITAN("titan", Team.ORDER, 0xB0BEC5, 200, 0.16, 16, 1.8, 1.0, 2.8, Atk.MELEE, Wpn.CLUB, 1, 0, Perk.SHOCKWAVE, Perk.DASH, Perk.MASS_HEAL),
    GLADIATOR("gladiator", Team.ORDER, 0xA1887F, 44, 0.28, 8, 0.4, 0.3, 1.15, Atk.MELEE, Wpn.SPEAR, 6, 0, Perk.SHIELD, Perk.DASH, Perk.LEAP),
    SPECTER("specter", Team.CHAOS, 0xCFD8DC, 18, 0.36, 4, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 8, 0, Perk.TELEPORT, Perk.GAZE, Perk.GLIDE, Perk.ICE),
    SCORPION("scorpion", Team.CHAOS, 0xAF7A2E, 30, 0.34, 6, 0.0, 0.2, 0.9, Atk.ARROW, Wpn.NONE, 8, 24, Perk.VENOM, Perk.POISON, Perk.LEAP),
    CULTIST("cultist", Team.CHAOS, 0x4A148C, 22, 0.26, 3, 0.0, 0.0, 1.0, Atk.FIREBALL, Wpn.STAFF, 10, 40, Perk.SUMMON, Perk.FIREBALLS, Perk.BLAST),
    OGRE("ogre", Team.CHAOS, 0x6D4C41, 95, 0.19, 12, 1.3, 0.7, 2.0, Atk.MELEE, Wpn.CLUB, 3, 0, Perk.RAGE, Perk.SHOCKWAVE, Perk.LEAP),
    LAVENDER("lavender", Team.ANIMATOR, 0xB39DDB, 24, 0.33, 4, 0.0, 0.0, 1.0, Atk.FIREBALL, Wpn.STAFF, 10, 36, Perk.ICE, Perk.LIGHTNING, Perk.HEAL),
    JADE("jade", Team.ANIMATOR, 0x00A86B, 34, 0.30, 6, 0.2, 0.3, 1.05, Atk.MELEE, Wpn.SWORD, 8, 0, Perk.SHIELD, Perk.DASH, Perk.WHIRL, Perk.VENOM),
    COBALT("cobalt", Team.ANIMATOR, 0x0047AB, 28, 0.35, 5, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 10, 0, Perk.LIGHTNING, Perk.GLIDE, Perk.DASH, Perk.ICE),
    SCARLET("scarlet", Team.ANIMATOR, 0xFF2400, 30, 0.37, 7, 0.3, 0.2, 1.05, Atk.MELEE, Wpn.NONE, 8, 0, Perk.FIRE, Perk.DASH, Perk.WHIRL, Perk.EXPLODE),
    WARDEN("warden", Team.ORDER, 0x37474F, 64, 0.20, 9, 0.7, 0.7, 1.35, Atk.MELEE, Wpn.SPEAR, 4, 0, Perk.SHIELD, Perk.SHOCKWAVE, Perk.GAZE),
    ALCHEMIST("alchemist", Team.ORDER, 0x7CB342, 22, 0.27, 3, 0.0, 0.0, 1.0, Atk.ARROW, Wpn.STAFF, 6, 28, Perk.POISON, Perk.EXPLODE, Perk.HEAL, Perk.MASS_HEAL),
    HUNTER("hunter", Team.ORDER, 0x795548, 24, 0.33, 4, 0.0, 0.0, 1.0, Atk.ARROW, Wpn.BOW, 10, 18, Perk.TRIPLE, Perk.DASH, Perk.LEAP),
    VALKYRIE("valkyrie", Team.ORDER, 0xEEEEFF, 36, 0.36, 7, 0.3, 0.2, 1.1, Atk.MELEE, Wpn.SPEAR, 4, 0, Perk.GLIDE, Perk.LEAP, Perk.DASH, Perk.LIGHTNING),
    NECROMANCER("necromancer", Team.CHAOS, 0x2E1A47, 32, 0.24, 3, 0.0, 0.2, 1.1, Atk.FIREBALL, Wpn.STAFF, 4, 40, Perk.SUMMON, Perk.HEAL, Perk.GAZE, Perk.TELEPORT),
    SLIME("slime", Team.CHAOS, 0x76FF03, 36, 0.20, 3, 0.0, 0.5, 0.9, Atk.MELEE, Wpn.NONE, 12, 0, Perk.LEAP, Perk.VENOM, Perk.SHOCKWAVE),
    DRAKE("drake", Team.CHAOS, 0xBF360C, 90, 0.30, 11, 0.8, 0.6, 1.8, Atk.FIREBALL, Wpn.NONE, 2, 35, Perk.FIRE, Perk.GLIDE, Perk.FIREBALLS, Perk.DASH, Perk.EXPLODE),
    SHADE("shade", Team.CHAOS, 0x0D0D1A, 26, 0.38, 6, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.SWORD, 6, 0, Perk.TELEPORT, Perk.VENOM, Perk.GAZE, Perk.DASH),
    IVORY("ivory", Team.ANIMATOR, 0xFFFFF0, 30, 0.32, 4, 0.0, 0.1, 1.0, Atk.FIREBALL, Wpn.STAFF, 8, 38, Perk.MASS_HEAL, Perk.LIGHTNING, Perk.GLIDE),
    EMERALD("emerald", Team.ANIMATOR, 0x50C878, 28, 0.34, 5, 0.0, 0.0, 1.0, Atk.ARROW, Wpn.BOW, 10, 18, Perk.POISON, Perk.TRIPLE, Perk.TELEPORT),
    RUBY("ruby", Team.ANIMATOR, 0xE0115F, 34, 0.36, 7, 0.3, 0.2, 1.05, Atk.MELEE, Wpn.NONE, 8, 0, Perk.FIRE, Perk.RAGE, Perk.DASH, Perk.SHOCKWAVE),
    SAPPHIRE("sapphire", Team.ANIMATOR, 0x0F52BA, 30, 0.33, 5, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 8, 0, Perk.ICE, Perk.LIGHTNING, Perk.TELEPORT, Perk.GLIDE),
    LANCER("lancer", Team.ORDER, 0x90A4AE, 34, 0.40, 7, 0.4, 0.2, 1.1, Atk.MELEE, Wpn.SPEAR, 6, 0, Perk.DASH, Perk.LEAP, Perk.SHOCKWAVE),
    BARD("bard", Team.ORDER, 0xFF80AB, 20, 0.28, 2, 0.0, 0.0, 1.0, Atk.FIREBALL, Wpn.STAFF, 6, 45, Perk.MASS_HEAL, Perk.ICE, Perk.GAZE),
    BOMB_SQUAD("bomb_squad", Team.ORDER, 0xFF6F00, 26, 0.30, 4, 0.0, 0.0, 1.0, Atk.ARROW, Wpn.BOW, 6, 30, Perk.EXPLODE, Perk.BLAST, Perk.DASH),
    COLOSSUS("colossus", Team.ORDER, 0x8D6E63, 260, 0.14, 20, 2.0, 1.0, 3.2, Atk.MELEE, Wpn.CLUB, 1, 0, Perk.SHOCKWAVE, Perk.EXPLODE, Perk.LEAP),
    BANDIT("bandit", Team.CHAOS, 0x5D4037, 22, 0.36, 5, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.SWORD, 14, 0, Perk.DASH, Perk.VENOM, Perk.LEAP),
    STORMCALLER("stormcaller", Team.CHAOS, 0x3949AB, 30, 0.25, 3, 0.0, 0.2, 1.1, Atk.FIREBALL, Wpn.STAFF, 4, 36, Perk.LIGHTNING, Perk.ICE, Perk.GLIDE, Perk.TELEPORT),
    CRYPT_KING("crypt_king", Team.CHAOS, 0xFFD54F, 90, 0.22, 9, 0.6, 0.6, 1.5, Atk.MELEE, Wpn.SWORD, 2, 0, Perk.SUMMON, Perk.SHOCKWAVE, Perk.GAZE, Perk.HEAL),
    MIMIC("mimic", Team.CHAOS, 0x8D6E63, 40, 0.30, 8, 0.0, 0.3, 0.9, Atk.MELEE, Wpn.NONE, 6, 0, Perk.LEAP, Perk.BLAST, Perk.VENOM),
    PEARL("pearl", Team.ANIMATOR, 0xF8F0E8, 26, 0.33, 4, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 8, 0, Perk.HEAL, Perk.ICE, Perk.GLIDE, Perk.WHIRL),
    TOPAZ("topaz", Team.ANIMATOR, 0xFFC87C, 30, 0.34, 6, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 8, 0, Perk.LIGHTNING, Perk.DASH, Perk.LEAP),
    ONYX("onyx", Team.ANIMATOR, 0x0B0B0B, 38, 0.30, 7, 0.4, 0.4, 1.1, Atk.MELEE, Wpn.NONE, 6, 0, Perk.VENOM, Perk.SHOCKWAVE, Perk.TELEPORT),
    AQUA("aqua", Team.ANIMATOR, 0x00E5FF, 24, 0.34, 4, 0.0, 0.0, 1.0, Atk.FIREBALL, Wpn.STAFF, 10, 36, Perk.ICE, Perk.GLIDE, Perk.MASS_HEAL),
    SENTINEL("sentinel", Team.ORDER, 0x546E7A, 42, 0.18, 6, 0.4, 0.6, 1.2, Atk.ARROW, Wpn.SPEAR, 6, 26, Perk.SHIELD, Perk.TRIPLE, Perk.SHOCKWAVE),
    DRUID("druid", Team.ORDER, 0x558B2F, 26, 0.27, 3, 0.0, 0.0, 1.0, Atk.FIREBALL, Wpn.STAFF, 6, 40, Perk.MASS_HEAL, Perk.POISON, Perk.SUMMON),
    DUELIST("duelist", Team.ORDER, 0xD81B60, 28, 0.40, 7, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.SWORD, 8, 0, Perk.DASH, Perk.WHIRL, Perk.LEAP),
    ARBALEST("arbalest", Team.ORDER, 0x6D4C41, 26, 0.20, 10, 0.0, 0.0, 1.1, Atk.ARROW, Wpn.BOW, 4, 55, Perk.POISON, Perk.TRIPLE, Perk.TELEPORT),
    GARGOYLE("gargoyle", Team.CHAOS, 0x78909C, 56, 0.28, 8, 0.6, 0.7, 1.2, Atk.MELEE, Wpn.NONE, 6, 0, Perk.GLIDE, Perk.LEAP, Perk.SHOCKWAVE, Perk.DASH),
    HARPY("harpy", Team.CHAOS, 0xCE93D8, 18, 0.38, 4, 0.0, 0.0, 0.9, Atk.ARROW, Wpn.NONE, 10, 22, Perk.GLIDE, Perk.POISON, Perk.DASH),
    LEECH("leech", Team.CHAOS, 0x4E342E, 30, 0.30, 5, 0.0, 0.0, 0.8, Atk.MELEE, Wpn.NONE, 10, 0, Perk.VENOM, Perk.HEAL, Perk.LEAP),
    WARCHIEF("warchief", Team.CHAOS, 0xB71C1C, 85, 0.24, 10, 0.8, 0.6, 1.5, Atk.MELEE, Wpn.CLUB, 3, 0, Perk.RAGE, Perk.SUMMON, Perk.SHOCKWAVE, Perk.DASH),
    CLOVER("clover", Team.ANIMATOR, 0x2E7D32, 28, 0.32, 4, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 10, 0, Perk.HEAL, Perk.MASS_HEAL, Perk.VENOM),
    LEMON("lemon", Team.ANIMATOR, 0xFFF176, 22, 0.38, 4, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 10, 0, Perk.LEAP, Perk.DASH, Perk.LIGHTNING, Perk.GLIDE),
    PLUM("plum", Team.ANIMATOR, 0x6A1B4D, 32, 0.30, 5, 0.0, 0.1, 1.0, Atk.FIREBALL, Wpn.STAFF, 8, 38, Perk.GAZE, Perk.FIREBALLS, Perk.TELEPORT),
    FROST("frost", Team.ANIMATOR, 0xBBDEFB, 30, 0.32, 5, 0.0, 0.0, 1.0, Atk.ARROW, Wpn.BOW, 8, 20, Perk.ICE, Perk.TRIPLE, Perk.SHOCKWAVE),
    ZEALOT("zealot", Team.ORDER, 0xFFAB40, 32, 0.34, 7, 0.2, 0.1, 1.05, Atk.MELEE, Wpn.SWORD, 6, 0, Perk.RAGE, Perk.FIRE, Perk.DASH, Perk.WHIRL),
    SEER("seer", Team.ORDER, 0x7E57C2, 20, 0.26, 2, 0.0, 0.0, 1.0, Atk.FIREBALL, Wpn.STAFF, 5, 42, Perk.GAZE, Perk.LIGHTNING, Perk.TELEPORT, Perk.HEAL),
    BULWARK("bulwark", Team.ORDER, 0x455A64, 90, 0.14, 7, 0.8, 0.9, 1.5, Atk.MELEE, Wpn.SPEAR, 2, 0, Perk.SHIELD, Perk.SHOCKWAVE, Perk.MASS_HEAL),
    MARKSMAN("marksman", Team.ORDER, 0x26A69A, 18, 0.28, 6, 0.0, 0.0, 1.0, Atk.ARROW, Wpn.BOW, 8, 30, Perk.TRIPLE, Perk.POISON, Perk.DASH),
    WEREWOLF("werewolf", Team.CHAOS, 0x5D4E37, 60, 0.40, 10, 0.4, 0.3, 1.3, Atk.MELEE, Wpn.NONE, 3, 0, Perk.RAGE, Perk.LEAP, Perk.DASH, Perk.VENOM),
    SIREN("siren", Team.CHAOS, 0x4DD0E1, 22, 0.28, 3, 0.0, 0.0, 1.0, Atk.FIREBALL, Wpn.NONE, 6, 40, Perk.GAZE, Perk.ICE, Perk.TELEPORT, Perk.HEAL),
    TOMB_GUARD("tomb_guard", Team.CHAOS, 0xC9B458, 54, 0.20, 8, 0.5, 0.6, 1.25, Atk.MELEE, Wpn.SPEAR, 5, 0, Perk.SHIELD, Perk.DASH, Perk.SHOCKWAVE),
    BLIGHT("blight", Team.CHAOS, 0x33691E, 34, 0.26, 4, 0.0, 0.2, 1.05, Atk.ARROW, Wpn.STAFF, 6, 30, Perk.POISON, Perk.GAZE, Perk.BLAST, Perk.SUMMON),
    CORAL("coral", Team.ANIMATOR, 0xFF7F50, 26, 0.34, 4, 0.0, 0.0, 1.0, Atk.MELEE, Wpn.NONE, 10, 0, Perk.WHIRL, Perk.DASH, Perk.HEAL, Perk.GLIDE),
    SLATE("slate", Team.ANIMATOR, 0x607080, 44, 0.24, 7, 0.5, 0.5, 1.15, Atk.MELEE, Wpn.CLUB, 6, 0, Perk.SHOCKWAVE, Perk.SHIELD, Perk.LEAP),
    MAUVE("mauve", Team.ANIMATOR, 0xB784A7, 24, 0.33, 4, 0.0, 0.0, 1.0, Atk.ARROW, Wpn.BOW, 8, 20, Perk.GAZE, Perk.TRIPLE, Perk.TELEPORT),
    SOLAR("solar", Team.ANIMATOR, 0xFFEB3B, 36, 0.35, 6, 0.0, 0.0, 1.1, Atk.FIREBALL, Wpn.STAFF, 5, 32, Perk.FIRE, Perk.FIREBALLS, Perk.LIGHTNING, Perk.EXPLODE),
    CHOSEN_ONE("chosen_one", Team.ANIMATOR, 0xFF8000, 80, 0.34, 9, 0.8, 0.5, 1.3, Atk.MELEE, Wpn.STAFF, 2, 0, Perk.FIRE, Perk.LEAP, Perk.SHOCKWAVE, Perk.FIREBALLS, Perk.SUMMON, Perk.HEAL, Perk.EXPLODE);

    public enum Team { ORDER, ANIMATOR, CHAOS }
    public enum Atk { MELEE, ARROW, FIREBALL }
    public enum Wpn { NONE, SWORD, BOW, SPEAR, STAFF, CLUB }
    public enum Perk { RAGE, SHIELD, LEAP, GLIDE, FIRE, VENOM, BOSS,
        // active skills (random, cooldown based)
        DASH, SHOCKWAVE, TRIPLE, POISON, LIGHTNING, ICE, TELEPORT, WHIRL, SUMMON, EXPLODE, FIREBALLS, HEAL, MASS_HEAL, BLAST, GAZE;
        public boolean skill() { return ordinal() >= DASH.ordinal(); } }

    public final String id;
    public final Team team;
    public final int color;
    public final double health, speed, damage, knockback, knockbackResist, scale;
    public final Atk attack;
    public final Wpn weapon;
    public final int spawnWeight;
    public final int shootInterval;
    public final Set<Perk> perks;

    StickmanType(String id, Team team, int color, double health, double speed, double damage, double knockback,
                 double knockbackResist, double scale, Atk attack, Wpn weapon, int spawnWeight, int shootInterval,
                 Perk... perks) {
        this.id = id; this.team = team; this.color = color; this.health = health; this.speed = speed;
        this.damage = damage; this.knockback = knockback; this.knockbackResist = knockbackResist;
        this.scale = scale; this.attack = attack; this.weapon = weapon; this.spawnWeight = spawnWeight;
        this.shootInterval = shootInterval;
        this.perks = perks.length == 0 ? EnumSet.noneOf(Perk.class) : EnumSet.copyOf(java.util.List.of(perks));
    }

    public boolean has(Perk p) { return perks.contains(p); }
}
