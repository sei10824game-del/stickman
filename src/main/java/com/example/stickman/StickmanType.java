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
    CHOSEN_ONE("chosen_one", Team.ANIMATOR, 0xFF8000, 80, 0.34, 9, 0.8, 0.5, 1.3, Atk.MELEE, Wpn.STAFF, 2, 0, Perk.FIRE, Perk.LEAP, Perk.SHOCKWAVE, Perk.FIREBALLS, Perk.SUMMON, Perk.HEAL, Perk.EXPLODE);

    public enum Team { ORDER, ANIMATOR }
    public enum Atk { MELEE, ARROW, FIREBALL }
    public enum Wpn { NONE, SWORD, BOW, SPEAR, STAFF, CLUB }
    public enum Perk { RAGE, SHIELD, LEAP, GLIDE, FIRE,
        // active skills (random, cooldown based)
        DASH, SHOCKWAVE, TRIPLE, POISON, LIGHTNING, ICE, TELEPORT, WHIRL, SUMMON, EXPLODE, FIREBALLS, HEAL;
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
