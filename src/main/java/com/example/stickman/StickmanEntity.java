package com.example.stickman;

import com.example.stickman.StickmanType.Atk;
import com.example.stickman.StickmanType.Perk;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import java.util.Iterator;
import net.minecraft.world.phys.Vec3;

public class StickmanEntity extends Monster implements RangedAttackMob {
    public final StickmanType kind;
    private boolean raged;

    public StickmanEntity(EntityType<? extends StickmanEntity> type, Level level, StickmanType kind) {
        super(type, level);
        this.kind = kind;
        this.xpReward = kind.has(Perk.BOSS) ? 50 + (int) (kind.health / 3) : Math.max(5, (int) (kind.health / 15)); // tougher = more XP
        if (kind.has(Perk.BOSS)) {
            bar = new ServerBossEvent(getDisplayName(), barColor(kind.color), BossEvent.BossBarOverlay.PROGRESS);
        }
        initGoals();
    }

    // ---- boss ----
    /** bosses placed by a player (egg/command/spawner...) persist; naturally spawned ones may despawn so they do not pile up */
    @Override
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor l, net.minecraft.world.DifficultyInstance d,
                                                                   net.minecraft.world.entity.MobSpawnType r, net.minecraft.world.entity.SpawnGroupData g, net.minecraft.nbt.CompoundTag t) {
        if (bar != null && r != net.minecraft.world.entity.MobSpawnType.NATURAL && r != net.minecraft.world.entity.MobSpawnType.CHUNK_GENERATION) setPersistenceRequired();
        return super.finalizeSpawn(l, d, r, g, t);
    }

    /** boss bar colour follows the character colour (hue buckets; grey/dark/white stay white/purple) */
    private static BossEvent.BossBarColor barColor(int rgb) {
        float[] h = java.awt.Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
        if (h[1] < 0.2f) return h[2] > 0.6f ? BossEvent.BossBarColor.WHITE : BossEvent.BossBarColor.PURPLE;
        float d = h[0] * 360;
        return d < 20 || d >= 340 ? BossEvent.BossBarColor.RED : d < 70 ? BossEvent.BossBarColor.YELLOW : d < 170 ? BossEvent.BossBarColor.GREEN
                : d < 260 ? BossEvent.BossBarColor.BLUE : d < 300 ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.PINK;
    }
    private ServerBossEvent bar;
    private boolean phase2;

    private boolean announced;
    @Override public void startSeenByPlayer(ServerPlayer p) {
        super.startSeenByPlayer(p);
        if (bar == null) return;
        bar.addPlayer(p);
        if (!announced) { announced = true; playSound(SoundEvents.ENDER_DRAGON_GROWL, 1.2F, 0.9F); burst(ParticleTypes.POOF, 20, 1.5); } // boss entrance cue, once
    }
    @Override public void stopSeenByPlayer(ServerPlayer p) { super.stopSeenByPlayer(p); if (bar != null) bar.removePlayer(p); }

    private void tickBoss() {
        bar.setProgress(getHealth() / getMaxHealth());
        if (!phase2 && getHealth() < getMaxHealth() / 2) { // phase 2: enrage
            phase2 = true;
            bar.setColor(barColor(kind.color) == BossEvent.BossBarColor.RED ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.RED); // enrage colour differs from the base colour
            bar.setOverlay(BossEvent.BossBarOverlay.NOTCHED_6);
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, Integer.MAX_VALUE, 1));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, Integer.MAX_VALUE, 0));
            playSound(SoundEvents.ENDER_DRAGON_GROWL, 2F, 0.8F);
            burst(ParticleTypes.EXPLOSION, 10, 3);
        }
    }

    public static AttributeSupplier.Builder attributes(StickmanType k) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, k.health)
                .add(Attributes.MOVEMENT_SPEED, k.speed)
                .add(Attributes.ATTACK_DAMAGE, k.damage)
                .add(Attributes.ATTACK_KNOCKBACK, k.knockback)
                .add(Attributes.KNOCKBACK_RESISTANCE, k.knockbackResist)
                .add(Attributes.FOLLOW_RANGE, 40);
    }

    @Override
    protected void registerGoals() { } // called from Mob.<init> before 'kind' is set; see initGoals()

    private void initGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        ((GroundPathNavigation) getNavigation()).setCanOpenDoors(true);
        goalSelector.addGoal(1, new OpenDoorGoal(this, false));
        goalSelector.addGoal(2, new EvadeGoal(this)); // kite / retreat
        if (kind.has(Perk.LEAP)) goalSelector.addGoal(3, new LeapAtTargetGoal(this, 0.5F));
        if (kind.attack == Atk.MELEE) goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.1, false));
        else goalSelector.addGoal(4, new RangedAttackGoal(this, 1.0, kind.shootInterval, 16F));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        // Order and Animator teams fight each other
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, StickmanEntity.class, 10, true, false,
                e -> e instanceof StickmanEntity s && s.kind.team != kind.team));
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (kind.attack == Atk.ARROW) {
            fireArrow(target, null, 14 - level().getDifficulty().getId() * 4);
        } else {
            fireball(target, 0);
        }
    }

    private void fireArrow(LivingEntity target, MobEffectInstance fx, float inaccuracy) {
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        double dx = target.getX() - getX(), dz = target.getZ() - getZ();
        Arrow arrow = new Arrow(level(), this);
        arrow.setBaseDamage(kind.damage * 0.6);
        if (fx != null) arrow.addEffect(fx);
        if (kind.has(Perk.HEAVY_ARROWS)) { arrow.setBaseDamage(kind.damage * 0.9); arrow.setKnockback(2); }
        if (kind.has(Perk.TOXIC_ARROWS)) arrow.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
        if (kind.has(Perk.FLAME_ARROWS)) arrow.setSecondsOnFire(100);
        double dy = target.getY(0.3333) - arrow.getY();
        arrow.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.2, dz, 1.6F, inaccuracy);
        level().addFreshEntity(arrow);
        playSound(SoundEvents.SKELETON_SHOOT, 1F, 1F / (getRandom().nextFloat() * 0.4F + 0.8F));
    }

    private Arrow aimedArrow(LivingEntity t, double dmgMul, float speed, float inaccuracy) {
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        Arrow ar = new Arrow(level(), this); ar.setBaseDamage(kind.damage * dmgMul);
        double dx = t.getX() - getX(), dz = t.getZ() - getZ(), dy = t.getY(0.3333) - ar.getY();
        ar.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.1, dz, speed, inaccuracy);
        level().addFreshEntity(ar); playSound(SoundEvents.CROSSBOW_SHOOT, 1F, 0.9F);
        return ar;
    }

    private void fireball(LivingEntity target, double spread) {
        double dx = target.getX() - getX() + spread, dz = target.getZ() - getZ() - spread;
        SmallFireball fb = new SmallFireball(level(), this, dx, target.getY(0.5) - getY(0.5), dz);
        fb.setPos(getX(), getY(0.5) + 0.5, getZ());
        level().addFreshEntity(fb);
        playSound(SoundEvents.BLAZE_SHOOT, 1F, 1F);
    }

    // ---- active skills ----
    private int skillCd = 60;
    public int castTicks; // client-side pose timer

    /** Extra damage on the same target; reset i-frames so it is not swallowed by the melee hit just dealt. */
    private void extraHit(net.minecraft.world.entity.Entity e, net.minecraft.world.damagesource.DamageSource src, float dmg) {
        if (e instanceof LivingEntity l) { l.invulnerableTime = 0; l.hurt(src, dmg); }
    }

    private boolean foe(LivingEntity o) {
        return o != this && !(o instanceof StickmanEntity s && s.kind.team == kind.team);
    }

    private void burst(ParticleOptions p, int n, double r) {
        ((ServerLevel) level()).sendParticles(p, getX(), getY() + 0.3, getZ(), n, r, 0.2, r, 0.05);
    }

    private void hitAround(double r, float dmg, double up, double out) {
        for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r), this::foe)) {
            o.hurt(damageSources().mobAttack(this), dmg);
            Vec3 d = o.position().subtract(position()).multiply(1, 0, 1).normalize().scale(out);
            o.push(d.x, up, d.z);
            o.hurtMarked = true;
        }
    }

    private boolean usable(Perk p, double d) {
        return switch (p) {
            case DASH -> d > 3 && d < 12;
            case SHOCKWAVE, WHIRL -> d < 5;
            case TRIPLE, POISON, FIREBALLS, ICE -> d > 3 && d < 16;
            case LIGHTNING -> d < 20;
            case TELEPORT -> d > 4;
            case EXPLODE -> d > 3 && d < 14;
            case SUMMON -> level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(16),
                    s -> s.kind.team == kind.team).size() < 6;
            case HEAL -> getHealth() < getMaxHealth() * 0.6F;
            case BLAST -> d < 3.5;
            case PULL -> d > 5 && d < 16;
            case SNARE -> d > 3 && d < 14;
            case SPIKES -> d < 16;
            case TORNADO -> d < 8;
            case FISSURE -> d > 3 && d < 14;
            case SKYDIVE -> d > 5 && d < 16;
            case BANISH -> d < 10;
            case SWEEP -> d < 24;
            case WAVE -> d < 10;
            case PURGE -> d < 10;
            case BREATH -> d < 7;
            case DISENGAGE -> d < 4;
            case STEALSPEED -> d < 12;
            case FAN -> d > 3 && d < 20;
            case TOTEM -> d < 20 && totems.size() < 2;
            case FLING -> d < 4;
            case WEAKEN -> d < 16;
            case SLOWFIELD -> d < 7;
            case GLOOM -> d < 8;
            case SPARKS -> d < 5;
            case DIZZY -> d < 14;
            case NUMB -> d < 14;
            case SPITE -> d < 12;
            case SHIVER -> d < 6;
            case BRAND -> d < 15;
            case HAMSTRING -> d < 5;
            case JOLT -> d < 8;
            case CONFOUND -> d < 10;
            case SHRAPNEL -> d < 5;
            case KNOCKDOWN -> d < 8;
            case LEECHBOLT -> d < 10;
            case CLAMP -> d < 4;
            case FEVER -> d < 12;
            case PINGSCAN -> d > 8;
            case SLEDGE -> d < 4;
            case ENFEEBLEFIELD -> d < 8;
            case SONICSLAP -> d < 4;
            case CONTAGION -> d < 12 && getTarget() != null && getTarget().getActiveEffects().stream().anyMatch(ef -> ef.getEffect().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL);
            case RENDING -> d < 4;
            case FLAMEBURST -> d < 10 && getTarget() != null && getTarget().isOnFire();
            case DEEPFREEZE -> d < 12;
            case BALANCE -> d < 8 && getTarget() != null && getHealth() / getMaxHealth() < getTarget().getHealth() / getTarget().getMaxHealth() - 0.3F;
            case RALLYDRAIN -> d < 10 && level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(6), a -> a != this && a.kind.team == kind.team && a.getHealth() < a.getMaxHealth()).size() >= 1;
            case PACKSTRIKE -> d < 5 && level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(8), a -> a != this && a.kind.team == kind.team).size() >= 1;
            case UNITYWARD -> level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(8), a -> a != this && a.kind.team == kind.team).size() >= 1 && !hasEffect(MobEffects.ABSORPTION);
            case WARCHANT -> level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(12), a -> a.kind.team == kind.team).size() >= 2;
            case VALORCALL -> level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(10), a -> a.kind.team == kind.team).size() >= 2 && getTarget() != null;
            case SKYBREAK -> d < 5;
            case PHASE -> d < 5 && getHealth() < getMaxHealth() * 0.5F;
            case CROWDBLAST -> d < 8 && level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8), x -> x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team)).size() >= 2;
            case STEALWARD -> d < 12 && getTarget() != null && getTarget().getAbsorptionAmount() > 0;
            case SHARELIFE -> level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(10), a -> a != this && a.kind.team == kind.team && a.getHealth() < getHealth() - 8F).size() >= 1;
            case VENGEANCE -> d < 6 && getHealth() < getMaxHealth() * 0.6F;
            case CRUSHWAVE -> d < 5;
            case DISPEL -> d < 14 && getTarget() != null && (getTarget().hasEffect(MobEffects.DAMAGE_BOOST) || getTarget().hasEffect(MobEffects.MOVEMENT_SPEED) || getTarget().hasEffect(MobEffects.DAMAGE_RESISTANCE) || getTarget().hasEffect(MobEffects.REGENERATION) || getTarget().hasEffect(MobEffects.ABSORPTION));
            case LULLABY -> d < 8;
            case SHAKEOFF -> hasEffect(MobEffects.MOVEMENT_SLOWDOWN) || hasEffect(MobEffects.WEAKNESS) || hasEffect(MobEffects.BLINDNESS) || hasEffect(MobEffects.CONFUSION);
            case DEFUSE -> d < 8 && getTarget() instanceof net.minecraft.world.entity.monster.Creeper;
            case FRIGHTEN -> d < 10 && getTarget() instanceof net.minecraft.world.entity.Mob && !(getTarget() instanceof StickmanEntity);
            case FADEOUT -> getHealth() < getMaxHealth() * 0.8F && level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(12), a -> a.kind.team == kind.team).size() >= 2;
            case RIPOSTE -> d < 4 && hurtTime > 0;
            case CHILLSTRIKE -> d < 5;
            case PUNISH -> d < 6 && getTarget() != null && getTarget().getDeltaMovement().horizontalDistanceSqr() < 0.002;
            case WARDBREAK -> d < 12 && getTarget() != null && (getTarget().getAbsorptionAmount() > 0 || getTarget().hasEffect(MobEffects.DAMAGE_RESISTANCE));
            case RUSHDOWN -> d > 3 && d < 9;
            case WEBSNARE -> d < 14;
            case EXPLOIT -> d < 5 && getTarget() != null && !getTarget().getActiveEffects().isEmpty();
            case CAUTERIZE -> isOnFire() || hasEffect(MobEffects.POISON) || hasEffect(MobEffects.WITHER);
            case MAGNETIZE -> d > 4 && d < 14;
            case LASTRITES -> getHealth() < getMaxHealth() * 0.15F && level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(8), a -> a != this && a.kind.team == kind.team).size() >= 1;
            case IMPACT -> d > 3 && d < 12;
            case REGROUP -> level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(40), a -> a != this && a.kind.team == kind.team && a.distanceTo(this) > 14).size() >= 1;
            case OVERDRIVE -> d < 14 && getHealth() < getMaxHealth() * 0.5F && !hasEffect(MobEffects.DIG_SPEED);
            case LEECHWAVE -> d < 6 && getHealth() < getMaxHealth() * 0.9F;
            case STAGGER -> d < 6;
            case CATAPULT -> d > 6 && d < 20 && level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(6), a -> a != this && a.kind.team == kind.team).size() >= 1;
            case RAMPART -> level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(7), a -> a.kind.team == kind.team).size() >= 2 && getTarget() != null;
            case BREATHER -> getHealth() < getMaxHealth() * 0.7F && !hasEffect(MobEffects.REGENERATION);
            case GALVANIZE -> level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(8), a -> a.kind.team == kind.team).size() >= 2 && getTarget() != null;
            case OFFERING -> getHealth() > getMaxHealth() * 0.5F && level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(8), a -> a != this && a.kind.team == kind.team && a.getHealth() < a.getMaxHealth() * 0.8F).size() >= 1;
            case SPOTLIGHT -> d < 16;
            case EMPOWER -> level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(10), a -> a != this && a.kind.team == kind.team && !a.hasEffect(MobEffects.DAMAGE_BOOST)).size() >= 1;
            case MALAISE -> d < 12;
            case SOOTHE -> level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(7), a -> a.kind.team == kind.team && a.getHealth() < a.getMaxHealth()).size() >= 1;
            case ENTANGLE -> d < 14;
            case ENDURE -> getHealth() < getMaxHealth() * 0.3F && !hasEffect(MobEffects.DAMAGE_RESISTANCE);
            case TAILWIND -> level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(10), a -> a != this && a.kind.team == kind.team).size() >= 1;
            case RECKLESS -> d < 10 && !hasEffect(MobEffects.DAMAGE_BOOST);
            case BULWARK -> d < 8 && !hasEffect(MobEffects.DAMAGE_RESISTANCE);
            case TREMOR -> d < 7;
            case LUNGE -> d > 4 && d < 10;
            case WARDALLY -> level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(12), a -> a != this && a.kind.team == kind.team).size() >= 1;
            case VANISH -> getHealth() < getMaxHealth() * 0.8F && !hasEffect(MobEffects.INVISIBILITY);
            case TOLL -> d < 10;
            case DOUSE -> isOnFire() || level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(8), a -> a.kind.team == kind.team && a.isOnFire()).size() >= 1;
            case PATCHUP -> level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(12), a -> a != this && a.kind.team == kind.team && a.getHealth() < a.getMaxHealth() * 0.6F).size() >= 1;
            case FOCUS -> getTarget() != null && level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(16), a -> a != this && a.kind.team == kind.team && a.getTarget() != getTarget()).size() >= 1;
            case WARMTH -> level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(8), a -> a.kind.team == kind.team && a.getHealth() < a.getMaxHealth()).size() >= 1;
            case BOLSTER -> getHealth() < getMaxHealth() * 0.7F;
            case SMITE -> d < 12 && getTarget() != null && getTarget().getHealth() > getTarget().getMaxHealth() * 0.6F;
            case SPURS -> level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(10), a -> a != this && a.kind.team == kind.team).size() >= 1;
            case SURGE -> d > 3 && d < 15;
            case SCORCH -> d < 12;
            case LOB -> d < 12;
            case BLESS -> level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(8), a -> a.kind.team == kind.team).size() > 1;
            case WILT -> d < 14;
            case HOPBACK -> d < 4;
            case PUSHBACK -> d < 5;
            case HOIST -> d < 4;
            case DISCHARGE -> d < 6;
            case TRANQ -> d > 3 && d < 20;
            case ANTHEM -> d < 24 && level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(12), s -> s != this && s.kind.team == kind.team).size() > 0;
            case LIFESWAP -> getTarget() != null && getHealth() / getMaxHealth() < 0.3F
                    && getTarget().getHealth() / getTarget().getMaxHealth() > 0.6F;
            case BLOODSTORM -> d < 5;
            case BLITZ -> d > 3 && d < 14;
            case SPEARTHROW -> d > 4 && d < 20;
            case SEED -> d < 14 && seedTicks <= 0;
            case BOMB -> d > 4 && d < 20 && bombs.size() < 3;
            case CHARM -> d < 14 && getTarget() instanceof Mob;
            case MINE -> d > 5 && mines.size() < 3;
            case BACKSTAB -> d > 3 && d < 14;
            case SHATTER -> d < 6 && getTarget() != null
                    && (getTarget().hasEffect(MobEffects.MOVEMENT_SLOWDOWN) || getTarget().isFullyFrozen());
            case RECALL -> !level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(24),
                    s -> s != this && s.kind.team == kind.team && s.distanceTo(this) > 8).isEmpty();
            case EXECUTE -> d < 6 && getTarget() != null && getTarget().getHealth() < getTarget().getMaxHealth() * 0.3F;
            case WITHERZONE -> d > 3 && d < 16;
            case STORM -> d < 24;
            case BLOODPACT -> getHealth() > 10 && !level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(10),
                    s -> s != this && s.kind.team == kind.team && s.getHealth() < s.getMaxHealth() * 0.8F).isEmpty();
            case PUNCHSHOT, FLAMEARROW -> d > 3 && d < 20;
            case SPRAY -> d < 6;
            case TURRET -> d < 18 && level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(16), s -> s.kind.team == kind.team).size() < 6;
            case REWIND -> hpOld > 0 && getHealth() < hpOld - 6;
            case DEFLECT -> !incoming(8).isEmpty();
            case HOWL -> d < 20 && level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(16), s -> s != this && s.kind.team == kind.team).size() > 0;
            case CLEANSE -> hasDebuff();
            case RAINFALL -> d < 24;
            case NOVA -> d < 14;
            case SHRIEK -> d < 10;
            case VORTEX -> d > 3 && d < 12;
            case FLASH -> d < 6;
            case SNIPE -> d > 8 && d < 32;
            case TAUNT -> d < 12;
            case BASH -> d < 4;
            case IMMOLATE -> d < 16;
            case SANDSTORM -> d < 10;
            case STASIS -> d < 14;
            case WARD -> level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(10),
                    s -> s != this && s.kind.team == kind.team && !s.hasEffect(MobEffects.ABSORPTION)).size() > 0;
            case BLIZZARD -> d < 8;
            case CLOUD -> d > 3 && d < 18;
            case CHARGE -> d > 5 && d < 14;
            case SWAP -> d > 4 && d < 14;
            case BEAM -> d > 5 && d < 24;
            case LEVITATE -> d < 14;
            case DRAIN -> d < 10;
            case BARRAGE -> d > 4 && d < 20;
            case QUAKE -> d < 6;
            case STUN -> d < 5;
            case DECOY -> d < 14 && level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(16), s -> s.kind == kind).size() < 4;
            case SMOKE -> d < 8 && getHealth() < getMaxHealth() * 0.6F;
            case GUST -> d < 6;
            case METEOR -> d < 24;
            case CURSE -> d < 14;
            case CHAIN -> d < 18;
            case RING -> d < 14;
            case GUARD -> d < 10 && !hasEffect(MobEffects.DAMAGE_RESISTANCE);
            case HASTE -> d > 4 && !hasEffect(MobEffects.MOVEMENT_SPEED);
            case GAZE -> d > 3 && d < 14;
            case MASS_HEAL -> !level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(8),
                    s -> s.kind.team == kind.team && s.getHealth() < s.getMaxHealth() * 0.7F).isEmpty();
            default -> false;
        };
    }

    private void castSkill(Perk p, LivingEntity t) {
        level().broadcastEntityEvent(this, (byte) 100);
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        switch (p) { // movement/knock skills had no feedback of their own: dust + whoosh
            case ANTHEM -> { burst(ParticleTypes.NOTE, 12, 1.5); playSound(SoundEvents.NOTE_BLOCK_BELL.get(), 1F, 1F); }
            case DASH, CHARGE, HOPBACK, KNOCKDOWN, HOIST, LOB, STUN, PUNCHSHOT, SKYDIVE, LEVITATE -> { burst(ParticleTypes.CLOUD, 8, 0.5); playSound(SoundEvents.PLAYER_ATTACK_STRONG, 0.8F, 1F); }
            default -> { }
        }
        switch (p) {
            case DASH -> { Vec3 d = t.position().subtract(position()).multiply(1, 0, 1).normalize().scale(1.3);
                setDeltaMovement(d.x, 0.3, d.z); }
            case SHOCKWAVE -> { hitAround(5, (float) kind.damage, 0.7, 0.8);
                burst(ParticleTypes.EXPLOSION, 6, 2); playSound(SoundEvents.GENERIC_EXPLODE, 0.8F, 1.3F); }
            case WHIRL -> { hitAround(3.2, (float) kind.damage * 0.7F, 0.3, 1.0);
                burst(ParticleTypes.SWEEP_ATTACK, 8, 1.5); playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1F, 1F); }
            case TRIPLE -> { for (int i = 0; i < 3; i++) fireArrow(t, null, 8); }
            case POISON -> fireArrow(t, new MobEffectInstance(MobEffects.POISON, 120), 2);
            case FIREBALLS -> { fireball(t, -2); fireball(t, 0); fireball(t, 2); }
            case ICE -> { t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
                t.setTicksFrozen(t.getTicksRequiredToFreeze() + 100);
                ((ServerLevel) level()).sendParticles(ParticleTypes.SNOWFLAKE, t.getX(), t.getY() + 1, t.getZ(), 25, 0.4, 0.6, 0.4, 0.02);
                playSound(SoundEvents.GLASS_BREAK, 1F, 1.5F); }
            case LIGHTNING -> { LightningBolt b = EntityType.LIGHTNING_BOLT.create(level());
                if (b != null) { b.moveTo(t.getX(), t.getY(), t.getZ()); level().addFreshEntity(b); } }
            case TELEPORT -> { Vec3 back = t.position().subtract(t.getLookAngle().multiply(1, 0, 1).normalize().scale(2));
                var box = getBoundingBox().move(back.subtract(position()));
                if (level().noCollision(this, box)) { teleportTo(back.x, t.getY(), back.z);
                    burst(ParticleTypes.PORTAL, 30, 0.5); } }
            case EXPLODE -> level().explode(this, t.getX(), t.getY(), t.getZ(), 2F, Level.ExplosionInteraction.NONE);
            case SUMMON -> { var type = StickmanMod.TYPES.get(switch (kind.team) {
                        case ORDER -> StickmanType.SWORDWRATH; case ANIMATOR -> StickmanType.RED; default -> StickmanType.DEAD; }).get();
                for (int i = 0; i < 2; i++) { StickmanEntity m = type.create(level());
                    if (m == null) continue;
                    m.moveTo(getX() + getRandom().nextInt(3) - 1, getY(), getZ() + getRandom().nextInt(3) - 1);
                    m.setTarget(t); level().addFreshEntity(m); }
                burst(ParticleTypes.POOF, 15, 1); }
            case TOTEM -> { totems.add(new Totem(position())); burst(ParticleTypes.TOTEM_OF_UNDYING, 20, 0.5); }
            case SHRAPNEL -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5), x -> x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team))) { extraHit(o, damageSources().mobAttack(this), 3F); o.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0)); } burst(ParticleTypes.CRIT, 30, 2.5); }
            case CONTAGION -> { java.util.List<MobEffectInstance> hm = t.getActiveEffects().stream().filter(ef -> ef.getEffect().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL).toList(); for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(5), x -> x != this && x != t && !(x instanceof StickmanEntity s && s.kind.team == kind.team))) for (MobEffectInstance ef : hm) o.addEffect(new MobEffectInstance(ef)); burst(ParticleTypes.SNEEZE, 20, 1); }
            case RENDING -> { extraHit(t, damageSources().mobAttack(this), 3F); t.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1)); burst(ParticleTypes.DAMAGE_INDICATOR, 12, 0.5); }
            case FLAMEBURST -> { extraHit(t, damageSources().onFire(), 8F); for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(3), x -> x != this && x != t && !(x instanceof StickmanEntity s && s.kind.team == kind.team))) o.setSecondsOnFire(5); ((ServerLevel) level()).sendParticles(ParticleTypes.EXPLOSION, t.getX(), t.getY() + 0.5, t.getZ(), 1, 0, 0, 0, 0); }
            case DEEPFREEZE -> { t.setTicksFrozen(t.getTicksRequiredToFreeze() + 120); t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 4)); burst(ParticleTypes.SNOWFLAKE, 25, 0.6); }
            case BALANCE -> { float mine = getHealth() / getMaxHealth(), his = t.getHealth() / t.getMaxHealth(), mid = (mine + his) / 2F; setHealth(Math.max(1F, mid * getMaxHealth())); t.setHealth(Math.max(1F, mid * t.getMaxHealth())); burst(ParticleTypes.ENCHANT, 25, 0.8); }
            case RALLYDRAIN -> { extraHit(t, damageSources().magic(), 6F); for (StickmanEntity a : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(6), x -> x != this && x.kind.team == kind.team)) a.heal(3F); burst(ParticleTypes.HEART, 10, 1.5); }
            case PACKSTRIKE -> { int pc = level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(8), x -> x != this && x.kind.team == kind.team).size(); extraHit(t, damageSources().mobAttack(this), 3F + 2F * Math.min(pc, 6)); burst(ParticleTypes.CRIT, 20, 0.6); }
            case UNITYWARD -> { int uc = level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(8), x -> x != this && x.kind.team == kind.team).size(); addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300, Math.min(uc, 4))); burst(ParticleTypes.HAPPY_VILLAGER, 15, 0.8); }
            case SONICSLAP -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4), x -> x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team))) { Vec3 sv = o.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.9); o.setDeltaMovement(sv.x, 0.5, sv.z); o.hurtMarked = true; o.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0)); extraHit(o, damageSources().sonicBoom(this), 3F); } burst(ParticleTypes.SONIC_BOOM, 1, 0.1); }
            case WARCHANT -> { for (StickmanEntity a : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(12), x -> x.kind.team == kind.team)) { a.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1)); a.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 0)); } burst(ParticleTypes.NOTE, 15, 2); }
            case ENFEEBLEFIELD -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8), x -> x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team))) { o.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 0)); o.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 160, 0)); o.addEffect(new MobEffectInstance(MobEffects.HUNGER, 160, 1)); } burst(ParticleTypes.SMOKE, 30, 3); }
            case VALORCALL -> { for (StickmanEntity a : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(10), x -> x.kind.team == kind.team)) { a.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 0)); a.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 0)); } burst(ParticleTypes.CRIT, 25, 2); }
            case SLEDGE -> { extraHit(t, damageSources().mobAttack(this), 9F); playSound(SoundEvents.ANVIL_LAND, 1F, 0.8F); burst(ParticleTypes.CRIT, 20, 0.6); }
            case SKYBREAK -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5), x -> x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team))) { o.setDeltaMovement(o.getDeltaMovement().add(0, 1.4, 0)); o.hurtMarked = true; extraHit(o, damageSources().mobAttack(this), 4F); } burst(ParticleTypes.CLOUD, 25, 2); }
            case PHASE -> { burst(ParticleTypes.PORTAL, 25, 0.8); double px = getX() + (getRandom().nextDouble() - 0.5) * 12, pz = getZ() + (getRandom().nextDouble() - 0.5) * 12; teleportTo(px, getY(), pz); burst(ParticleTypes.PORTAL, 25, 0.8); }
            case CROWDBLAST -> { java.util.List<LivingEntity> cb = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8), x -> x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team)); for (LivingEntity o : cb) extraHit(o, damageSources().magic(), 2F * cb.size()); burst(ParticleTypes.EXPLOSION, 3, 2); }
            case STEALWARD -> { float sw = t.getAbsorptionAmount(); t.setAbsorptionAmount(0F); setAbsorptionAmount(getAbsorptionAmount() + sw); burst(ParticleTypes.ENCHANT, 20, 0.6); }
            case SHARELIFE -> { StickmanEntity w6 = null; for (StickmanEntity a : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(10), x -> x != this && x.kind.team == kind.team)) if (w6 == null || a.getHealth() < w6.getHealth()) w6 = a;
                if (w6 != null) { float avg = (getHealth() + w6.getHealth()) / 2F; setHealth(Math.min(avg, getMaxHealth())); w6.setHealth(Math.min(avg, w6.getMaxHealth())); ((ServerLevel) level()).sendParticles(ParticleTypes.HEART, w6.getX(), w6.getY() + 1, w6.getZ(), 6, 0.4, 0.4, 0.4, 0); } }
            case VENGEANCE -> { extraHit(t, damageSources().magic(), 4F + 14F * (1F - getHealth() / getMaxHealth())); burst(ParticleTypes.ANGRY_VILLAGER, 12, 0.6); }
            case CRUSHWAVE -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5), x -> x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team))) { o.setDeltaMovement(o.getDeltaMovement().x, -1.2, o.getDeltaMovement().z); o.hurtMarked = true; extraHit(o, damageSources().mobAttack(this), 3F); o.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2)); } burst(ParticleTypes.POOF, 30, 2.5); }
            case DISPEL -> { t.removeEffect(MobEffects.DAMAGE_BOOST); t.removeEffect(MobEffects.MOVEMENT_SPEED); t.removeEffect(MobEffects.DAMAGE_RESISTANCE); t.removeEffect(MobEffects.REGENERATION); t.removeEffect(MobEffects.ABSORPTION); burst(ParticleTypes.ENCHANTED_HIT, 20, 0.6); }
            case LULLABY -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8), x -> x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team))) { o.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1)); o.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0)); if (o instanceof net.minecraft.world.entity.Mob mm && !(o instanceof StickmanEntity)) mm.setTarget(null); } burst(ParticleTypes.NOTE, 15, 2); }
            case SHAKEOFF -> { removeEffect(MobEffects.MOVEMENT_SLOWDOWN); removeEffect(MobEffects.WEAKNESS); removeEffect(MobEffects.BLINDNESS); removeEffect(MobEffects.CONFUSION); addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 1)); burst(ParticleTypes.SPLASH, 20, 0.8); }
            case DEFUSE -> { extraHit(t, damageSources().mobAttack(this), 20F); burst(ParticleTypes.CRIT, 25, 0.6); }
            case FRIGHTEN -> { if (t instanceof net.minecraft.world.entity.Mob m) { m.setTarget(null); Vec3 fv = m.position().subtract(position()).multiply(1, 0, 1).normalize().scale(1.2); m.setDeltaMovement(fv.x, 0.4, fv.z); m.hurtMarked = true; m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1)); } burst(ParticleTypes.SMOKE, 15, 0.8); }
            case FADEOUT -> { for (StickmanEntity a : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(12), x -> x.kind.team == kind.team)) a.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 80, 0)); burst(ParticleTypes.POOF, 25, 2); }
            case RIPOSTE -> { addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 3)); for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3.5), x -> x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team))) { Vec3 rv = o.position().subtract(position()).multiply(1, 0, 1).normalize().scale(1.2); o.setDeltaMovement(rv.x, 0.4, rv.z); o.hurtMarked = true; extraHit(o, damageSources().mobAttack(this), 3F); } burst(ParticleTypes.SWEEP_ATTACK, 3, 1.5); }
            case CHILLSTRIKE -> { extraHit(t, damageSources().freeze(), 5F); t.setTicksFrozen(220); t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2)); burst(ParticleTypes.SNOWFLAKE, 20, 0.6); }
            case PUNISH -> { extraHit(t, damageSources().mobAttack(this), 8F); burst(ParticleTypes.CRIT, 20, 0.6); }
            case WARDBREAK -> { t.setAbsorptionAmount(0F); t.removeEffect(MobEffects.DAMAGE_RESISTANCE); t.removeEffect(MobEffects.ABSORPTION); burst(ParticleTypes.ENCHANTED_HIT, 20, 0.6); }
            case RUSHDOWN -> { Vec3 rd = t.position().subtract(position()).multiply(1, 0, 1).normalize().scale(1.8); setDeltaMovement(rd.x, 0.2, rd.z); hurtMarked = true; extraHit(t, damageSources().mobAttack(this), 4F); burst(ParticleTypes.CLOUD, 12, 0.6); }
            case WEBSNARE -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(3), x -> x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team))) o.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3)); ((ServerLevel) level()).sendParticles(ParticleTypes.SPIT, t.getX(), t.getY() + 0.5, t.getZ(), 15, 1, 0.3, 1, 0); }
            case EXPLOIT -> { extraHit(t, damageSources().mobAttack(this), 7F); burst(ParticleTypes.CRIT, 20, 0.6); }
            case CAUTERIZE -> { clearFire(); removeEffect(MobEffects.POISON); removeEffect(MobEffects.WITHER); heal(6F); burst(ParticleTypes.FLAME, 12, 0.6); }
            case MAGNETIZE -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(10), x -> x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team))) { Vec3 mv = position().subtract(o.position()).multiply(1, 0, 1).normalize().scale(0.9); o.setDeltaMovement(mv.x, 0.2, mv.z); o.hurtMarked = true; } burst(ParticleTypes.PORTAL, 25, 2); }
            case LASTRITES -> { for (StickmanEntity a : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(8), x -> x != this && x.kind.team == kind.team)) { a.heal(10F); a.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 1)); } burst(ParticleTypes.SOUL, 20, 1.5); }
            case IMPACT -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(3), x -> x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team))) { extraHit(o, damageSources().mobAttack(this), 4F); o.setDeltaMovement(o.getDeltaMovement().add(0, 0.5, 0)); o.hurtMarked = true; } ((ServerLevel) level()).sendParticles(ParticleTypes.EXPLOSION, t.getX(), t.getY() + 0.2, t.getZ(), 1, 0, 0, 0, 0); }
            case REGROUP -> { StickmanEntity w5 = null; for (StickmanEntity a : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(40), x -> x != this && x.kind.team == kind.team && x.distanceTo(this) > 14)) if (w5 == null || a.distanceTo(this) < w5.distanceTo(this)) w5 = a;
                if (w5 != null) { burst(ParticleTypes.PORTAL, 25, 0.8); teleportTo(w5.getX() + 1, w5.getY(), w5.getZ()); burst(ParticleTypes.PORTAL, 25, 0.8); } }
            case PINGSCAN -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(24), x -> x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team))) o.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0)); burst(ParticleTypes.SONIC_BOOM, 1, 0.1); }
            case OVERDRIVE -> { addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 2)); addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 160, 2)); addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 160, 1)); burst(ParticleTypes.FLAME, 25, 0.8); }
            case LEECHWAVE -> { float got = 0; for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6), x -> x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team))) { extraHit(o, damageSources().magic(), 2F); got += 2F; } heal(got); burst(ParticleTypes.DAMAGE_INDICATOR, 20, 2.5); }
            case STAGGER -> { extraHit(t, damageSources().mobAttack(this), 2F); t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2)); t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0)); burst(ParticleTypes.CRIT, 12, 0.5); }
            case CATAPULT -> { StickmanEntity w4 = null; for (StickmanEntity a : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(6), x -> x != this && x.kind.team == kind.team)) if (w4 == null || a.distanceTo(this) < w4.distanceTo(this)) w4 = a;
                if (w4 != null) { Vec3 cd = t.position().subtract(w4.position()).multiply(1, 0, 1).normalize().scale(1.6); w4.setDeltaMovement(cd.x, 0.8, cd.z); w4.hurtMarked = true; burst(ParticleTypes.CLOUD, 10, 0.6); } }
            case RAMPART -> { for (StickmanEntity a : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(7), x -> x.kind.team == kind.team)) a.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1)); burst(ParticleTypes.CRIT, 20, 2); }
            case FEVER -> { t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0)); t.addEffect(new MobEffectInstance(MobEffects.HUNGER, 120, 1)); t.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0)); burst(ParticleTypes.SNEEZE, 15, 0.5); }
            case BREATHER -> { addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 2)); addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1)); burst(ParticleTypes.HAPPY_VILLAGER, 12, 0.6); }
            case CLAMP -> { extraHit(t, damageSources().mobAttack(this), 2F); t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2)); t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0)); burst(ParticleTypes.CRIT, 12, 0.5); }
            case GALVANIZE -> { for (StickmanEntity a : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(8), x -> x.kind.team == kind.team)) { a.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 0)); a.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 0)); } burst(ParticleTypes.HAPPY_VILLAGER, 20, 2); }
            case OFFERING -> { hurt(damageSources().magic(), 4F); for (StickmanEntity a : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(8), x -> x != this && x.kind.team == kind.team)) { a.heal(6F); a.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 160, 0)); } burst(ParticleTypes.DAMAGE_INDICATOR, 15, 1.5); }
            case SPOTLIGHT -> { t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0)); for (StickmanEntity a : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(16), x -> x != this && x.kind.team == kind.team)) a.setTarget(t); burst(ParticleTypes.END_ROD, 15, 0.8); }
            case EMPOWER -> { StickmanEntity w3 = null; for (StickmanEntity a : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(10), x -> x != this && x.kind.team == kind.team)) if (w3 == null || a.distanceTo(this) < w3.distanceTo(this)) w3 = a;
                if (w3 != null) { w3.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 240, 1)); ((ServerLevel) level()).sendParticles(ParticleTypes.ANGRY_VILLAGER, w3.getX(), w3.getY() + 1, w3.getZ(), 8, 0.4, 0.4, 0.4, 0); } }
            case MALAISE -> { t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 240, 1)); t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 240, 0)); t.addEffect(new MobEffectInstance(MobEffects.HUNGER, 240, 1)); burst(ParticleTypes.SMOKE, 15, 0.5); }
            case SOOTHE -> { for (StickmanEntity a : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(7), x -> x.kind.team == kind.team)) a.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1)); burst(ParticleTypes.HEART, 15, 1.5); }
            case ENTANGLE -> { t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 4)); t.addEffect(new MobEffectInstance(MobEffects.JUMP, 80, 128)); burst(ParticleTypes.SPIT, 15, 0.5); }
            case ENDURE -> { addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 3)); burst(ParticleTypes.TOTEM_OF_UNDYING, 20, 0.8); }
            case TAILWIND -> { for (StickmanEntity a : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(10), x -> x.kind.team == kind.team)) { a.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1)); a.addEffect(new MobEffectInstance(MobEffects.JUMP, 200, 1)); a.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0)); } burst(ParticleTypes.CLOUD, 25, 2); }
            case LEECHBOLT -> { extraHit(t, damageSources().magic(), 4F); heal(4F); burst(ParticleTypes.DAMAGE_INDICATOR, 10, 0.5); }
            case RECKLESS -> { addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 120, 2)); addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 0)); burst(ParticleTypes.ANGRY_VILLAGER, 10, 0.8); }
            case BULWARK -> { addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 2)); addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 0)); burst(ParticleTypes.CRIT, 15, 0.8); }
            case TREMOR -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(7), x -> x != this && x.onGround() && !(x instanceof StickmanEntity s && s.kind.team == kind.team))) { o.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2)); o.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 80, 2)); } burst(ParticleTypes.POOF, 30, 3); }
            case LUNGE -> { Vec3 ld = t.position().subtract(position()).multiply(1, 0, 1).normalize().scale(1.5); setDeltaMovement(ld.x, 0.3, ld.z); hurtMarked = true; burst(ParticleTypes.CLOUD, 10, 0.5); }
            case WARDALLY -> { StickmanEntity w2 = null; for (StickmanEntity a : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(12), x -> x != this && x.kind.team == kind.team)) if (w2 == null || a.getHealth() < w2.getHealth()) w2 = a;
                if (w2 != null) { w2.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300, 3)); ((ServerLevel) level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, w2.getX(), w2.getY() + 1, w2.getZ(), 8, 0.4, 0.4, 0.4, 0); } }
            case KNOCKDOWN -> { t.setDeltaMovement(t.getDeltaMovement().x, -1.5, t.getDeltaMovement().z); t.hurtMarked = true; extraHit(t, damageSources().mobAttack(this), 3F); t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2)); }
            case VANISH -> { addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 120, 0)); addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 1)); burst(ParticleTypes.POOF, 25, 0.8); }
            case TOLL -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(10), x -> x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team))) { o.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0)); o.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 0)); } playSound(SoundEvents.BELL_BLOCK, 2F, 1F); burst(ParticleTypes.NOTE, 15, 1.5); }
            case CONFOUND -> { t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0)); t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0)); burst(ParticleTypes.ENCHANT, 20, 0.6); }
            case DOUSE -> { for (StickmanEntity a : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(8), x -> x.kind.team == kind.team)) { a.clearFire(); a.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0)); } burst(ParticleTypes.SPLASH, 30, 2); }
            case JOLT -> { extraHit(t, damageSources().magic(), 3F); t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 5)); burst(ParticleTypes.ELECTRIC_SPARK, 20, 0.6); }
            case PATCHUP -> { StickmanEntity w = null; for (StickmanEntity a : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(12), x -> x != this && x.kind.team == kind.team)) if (w == null || a.getHealth() / a.getMaxHealth() < w.getHealth() / w.getMaxHealth()) w = a;
                if (w != null) { w.heal(8F); ((ServerLevel) level()).sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 1.2, w.getZ(), 6, 0.4, 0.4, 0.4, 0); } }
            case HAMSTRING -> { t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 160, 2)); t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 0)); burst(ParticleTypes.CRIT, 15, 0.5); }
            case FOCUS -> { for (StickmanEntity a : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(16), x -> x != this && x.kind.team == kind.team)) a.setTarget(t); burst(ParticleTypes.ANGRY_VILLAGER, 10, 0.8); }
            case WARMTH -> { for (StickmanEntity a : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(8), x -> x.kind.team == kind.team)) { a.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0)); a.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0)); } burst(ParticleTypes.FLAME, 20, 2); }
            case BOLSTER -> { addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 3)); burst(ParticleTypes.HAPPY_VILLAGER, 15, 0.8); }
            case SMITE -> { extraHit(t, damageSources().magic(), 6F); burst(ParticleTypes.END_ROD, 20, 0.6); }
            case SPURS -> { for (StickmanEntity a : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(10), x -> x.kind.team == kind.team)) a.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1)); burst(ParticleTypes.CLOUD, 20, 2); }
            case BRAND -> { t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0)); t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0)); burst(ParticleTypes.ENCHANT, 20, 0.6); }
            case SURGE -> { addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 2)); addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 100, 1)); burst(ParticleTypes.CRIT, 20, 0.6); }
            case SHIVER -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5), x -> x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team))) { o.setTicksFrozen(220); o.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1)); } burst(ParticleTypes.SNOWFLAKE, 30, 2.5); }
            case SCORCH -> { t.setSecondsOnFire(6); extraHit(t, damageSources().onFire(), 3F); burst(ParticleTypes.FLAME, 15, 0.5); }
            case SPITE -> { extraHit(t, damageSources().magic(), 5F); burst(ParticleTypes.WITCH, 15, 0.5); }
            case LOB -> { t.setDeltaMovement(t.getDeltaMovement().add(0, 0.9, 0)); t.hurtMarked = true; extraHit(t, damageSources().mobAttack(this), 3F); }
            case NUMB -> { t.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 2)); t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1)); burst(ParticleTypes.SNOWFLAKE, 15, 0.5); }
            case BLESS -> { for (StickmanEntity a : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(8), x -> x.kind.team == kind.team)) a.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 0)); burst(ParticleTypes.HAPPY_VILLAGER, 25, 2); }
            case DIZZY -> { t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0)); t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1)); burst(ParticleTypes.CRIT, 15, 0.5); }
            case SPARKS -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4), x -> x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team))) o.setSecondsOnFire(4); burst(ParticleTypes.FLAME, 30, 2); }
            case WILT -> { t.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 0)); burst(ParticleTypes.SMOKE, 15, 0.5); }
            case GLOOM -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6), x -> x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team))) o.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0)); burst(ParticleTypes.SMOKE, 30, 2); }
            case HOPBACK -> { Vec3 v = position().subtract(t.position()).multiply(1, 0, 1).normalize().scale(1.2); setDeltaMovement(v.x, 0.5, v.z); hurtMarked = true; }
            case SLOWFIELD -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6), x -> x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team))) o.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 2)); burst(ParticleTypes.SNOWFLAKE, 30, 3); }
            case PUSHBACK -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4), x -> x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team))) { Vec3 v = o.position().subtract(position()).multiply(1, 0, 1).normalize().scale(1.6); o.setDeltaMovement(v.x, 0.4, v.z); o.hurtMarked = true; } burst(ParticleTypes.CLOUD, 25, 2); }
            case WEAKEN -> { t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1)); t.addEffect(new MobEffectInstance(MobEffects.HUNGER, 200, 1)); burst(ParticleTypes.WITCH, 20, 0.5); }
            case HOIST -> { t.setDeltaMovement(t.getDeltaMovement().add(0, 1.3, 0)); t.hurtMarked = true; extraHit(t, damageSources().mobAttack(this), 3F); }
            case FLING -> { Vec3 dir = t.position().subtract(position()).multiply(1, 0, 1).normalize().scale(2.2);
                t.setDeltaMovement(dir.x, 0.9, dir.z); t.hurtMarked = true; playSound(SoundEvents.PLAYER_ATTACK_STRONG, 1F, 0.7F); }
            case FAN -> { swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                double dx = t.getX() - getX(), dz = t.getZ() - getZ(), dy = t.getY(0.3333) - getY(1.2);
                for (int i = -2; i <= 2; i++) { double a = i * 0.18, c = Math.cos(a), s = Math.sin(a);
                    Arrow ar = new Arrow(level(), this); ar.setBaseDamage(kind.damage * 0.5);
                    ar.shoot(dx * c - dz * s, dy + Math.sqrt(dx * dx + dz * dz) * 0.08, dx * s + dz * c, 1.8F, 0F);
                    level().addFreshEntity(ar); }
                playSound(SoundEvents.SKELETON_SHOOT, 1F, 1.3F); }
            case DISCHARGE -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6), this::foe)) {
                    o.hurt(damageSources().magic(), 4F);
                    ((ServerLevel) level()).sendParticles(ParticleTypes.ELECTRIC_SPARK, o.getX(), o.getY() + 1, o.getZ(), 12, 0.3, 0.5, 0.3, 0.2); }
                burst(ParticleTypes.ELECTRIC_SPARK, 40, 3); playSound(SoundEvents.LIGHTNING_BOLT_IMPACT, 0.6F, 1.6F); }
            case STEALSPEED -> { t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
                addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 2));
                ((ServerLevel) level()).sendParticles(ParticleTypes.CLOUD, t.getX(), t.getY() + 0.5, t.getZ(), 15, 0.3, 0.3, 0.3, 0.1); }
            case TRANQ -> { var dart = switch (getRandom().nextInt(3)) {
                    case 0 -> new MobEffectInstance(MobEffects.BLINDNESS, 80, 0);
                    case 1 -> new MobEffectInstance(MobEffects.WEAKNESS, 200, 1);
                    default -> new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3); };
                fireArrow(t, dart, 2F); }
            case DISENGAGE -> { Vec3 away = position().subtract(t.position()).multiply(1, 0, 1).normalize().scale(1.1);
                setDeltaMovement(away.x, 0.45, away.z); burst(ParticleTypes.CLOUD, 10, 0.4); }
            case ANTHEM -> { var fx = switch (getRandom().nextInt(4)) { case 0 -> MobEffects.MOVEMENT_SPEED; case 1 -> MobEffects.DAMAGE_BOOST;
                        case 2 -> MobEffects.REGENERATION; default -> MobEffects.DAMAGE_RESISTANCE; };
                for (StickmanEntity s : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(12), a -> a.kind.team == kind.team))
                    s.addEffect(new MobEffectInstance(fx, 200, 0));
                burst(ParticleTypes.NOTE, 15, 2); playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1F, 1.5F); }
            case LIFESWAP -> { float mine = getHealth() / getMaxHealth(), theirs = t.getHealth() / t.getMaxHealth();
                setHealth(getMaxHealth() * theirs); t.setHealth(t.getMaxHealth() * mine);
                ((ServerLevel) level()).sendParticles(ParticleTypes.WITCH, t.getX(), t.getY() + 1, t.getZ(), 30, 0.4, 0.6, 0.4, 0.1); }
            case BREATH -> { Vec3 look = getLookAngle().multiply(1, 0, 1).normalize();
                for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(7), this::foe))
                    if (o.position().subtract(position()).multiply(1, 0, 1).normalize().dot(look) > 0.4) { o.setSecondsOnFire(5); o.hurt(damageSources().mobAttack(this), 3F); }
                burst(ParticleTypes.FLAME, 60, 2.5); playSound(SoundEvents.BLAZE_SHOOT, 1.2F, 0.6F); }
            case BLOODSTORM -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5), this::foe)) {
                    o.hurt(damageSources().magic(), 3F); heal(1F); }
                burst(ParticleTypes.DAMAGE_INDICATOR, 30, 2); }
            case BLITZ -> { int n = 0;
                for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(12), this::foe)) {
                    if (n++ >= 3) break;
                    teleportTo(o.getX(), o.getY(), o.getZ()); extraHit(o, damageSources().mobAttack(this), (float) kind.damage * 0.8F);
                    burst(ParticleTypes.SWEEP_ATTACK, 3, 0.3); } }
            case PURGE -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8), this::foe)) {
                    o.removeAllEffects(); o.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0)); }
                burst(ParticleTypes.ENCHANT, 50, 3); playSound(SoundEvents.BEACON_DEACTIVATE, 1F, 1.2F); }
            case SPEARTHROW -> { swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                ThrownTrident tr = new ThrownTrident(level(), this, new ItemStack(Items.TRIDENT));
                double dx = t.getX() - getX(), dz = t.getZ() - getZ(), dy = t.getY(0.3333) - tr.getY();
                tr.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.1, dz, 2.2F, 1F);
                tr.pickup = AbstractArrow.Pickup.DISALLOWED; level().addFreshEntity(tr);
                playSound(SoundEvents.TRIDENT_THROW, 1F, 1F); }
            case SEED -> { seedTarget = t; seedTicks = 100;
                ((ServerLevel) level()).sendParticles(ParticleTypes.COMPOSTER, t.getX(), t.getY() + 1, t.getZ(), 20, 0.4, 0.5, 0.4, 0.05); }
            case WAVE -> { Vec3 look = getLookAngle().multiply(1, 0, 1).normalize();
                for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8), this::foe))
                    if (o.position().subtract(position()).multiply(1, 0, 1).normalize().dot(look) > 0.3) {
                        o.hurt(damageSources().mobAttack(this), (float) kind.damage * 0.5F);
                        o.setDeltaMovement(o.getDeltaMovement().add(look.x * 2, 0.4, look.z * 2)); o.hurtMarked = true; }
                burst(ParticleTypes.SPLASH, 60, 3); playSound(SoundEvents.PLAYER_SPLASH, 1.2F, 0.8F); }
            case BOMB -> bombs.add(new Bomb(t.position()));
            case CHARM -> { if (t instanceof Mob m) {
                    LivingEntity v = level().getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(10),
                            x -> x != t && x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team)).stream().findFirst().orElse(null);
                    if (v != null) m.setTarget(v);
                    ((ServerLevel) level()).sendParticles(ParticleTypes.HEART, t.getX(), t.getY() + 1.5, t.getZ(), 8, 0.3, 0.3, 0.3, 0); } }
            case SWEEP -> { int n = 0;
                for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(14), this::foe)) {
                    if (n++ >= 5) break;
                    o.hurt(damageSources().magic(), 4F);
                    Vec3 from = position().add(0, 1.4, 0), to = o.position().add(0, 1, 0);
                    for (int i = 0; i <= 12; i++) { Vec3 pt = from.lerp(to, i / 12.0);
                        ((ServerLevel) level()).sendParticles(ParticleTypes.END_ROD, pt.x, pt.y, pt.z, 1, 0, 0, 0, 0); } } }
            case MINE -> { mines.add(position()); burst(ParticleTypes.SMOKE, 10, 0.3); }
            case BACKSTAB -> { Vec3 back = t.position().subtract(t.getLookAngle().multiply(1, 0, 1).normalize().scale(1.5));
                if (level().noCollision(this, getBoundingBox().move(back.subtract(position())))) {
                    teleportTo(back.x, t.getY(), back.z); extraHit(t, damageSources().mobAttack(this), (float) kind.damage * 1.5F);
                    burst(ParticleTypes.SMOKE, 15, 0.4); } }
            case SHATTER -> { extraHit(t, damageSources().mobAttack(this), (float) kind.damage * 3F);
                ((ServerLevel) level()).sendParticles(ParticleTypes.SNOWFLAKE, t.getX(), t.getY() + 1, t.getZ(), 40, 0.4, 0.6, 0.4, 0.2);
                playSound(SoundEvents.GLASS_BREAK, 1.2F, 0.7F); }
            case BANISH -> { burst(ParticleTypes.PORTAL, 20, 0.5);
                t.randomTeleport(t.getX() + getRandom().nextInt(25) - 12, t.getY(), t.getZ() + getRandom().nextInt(25) - 12, true); }
            case RECALL -> { for (StickmanEntity s : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(24), a -> a != this && a.kind.team == kind.team)) {
                    s.getNavigation().moveTo(this, 1.3); if (s.getTarget() == null) s.setTarget(t); }
                playSound(SoundEvents.RAVAGER_ROAR, 1F, 1.4F); }
            case EXECUTE -> { extraHit(t, damageSources().mobAttack(this), (float) kind.damage * 4F);
                ((ServerLevel) level()).sendParticles(ParticleTypes.CRIT, t.getX(), t.getY() + 1, t.getZ(), 30, 0.4, 0.6, 0.4, 0.4); }
            case WITHERZONE -> { AreaEffectCloud c = new AreaEffectCloud(level(), t.getX(), t.getY(), t.getZ());
                c.setOwner(this); c.setRadius(3F); c.setDuration(100);
                c.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 0)); level().addFreshEntity(c); }
            case SKYDIVE -> { Vec3 d = t.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.9);
                setDeltaMovement(d.x, 1.0, d.z); chargeTicks = 30; }
            case STORM -> { for (int i = 0; i < 3; i++) { LightningBolt b = EntityType.LIGHTNING_BOLT.create(level());
                    if (b != null) { b.moveTo(t.getX() + getRandom().nextInt(9) - 4, t.getY(), t.getZ() + getRandom().nextInt(9) - 4); level().addFreshEntity(b); } } }
            case BLOODPACT -> { setHealth(getHealth() - 4F);
                for (StickmanEntity s : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(10), a -> a != this && a.kind.team == kind.team)) {
                    s.heal(8); s.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 100, 0)); }
                burst(ParticleTypes.DAMAGE_INDICATOR, 20, 1.5); }
            case PUNCHSHOT -> aimedArrow(t, 0.8, 2.2F, 1F).setKnockback(3);
            case FLAMEARROW -> aimedArrow(t, 0.7, 1.8F, 2F).setSecondsOnFire(100);
            case SPRAY -> { Vec3 look = getLookAngle().multiply(1, 0, 1).normalize();
                for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6), this::foe))
                    if (o.position().subtract(position()).multiply(1, 0, 1).normalize().dot(look) > 0.4) {
                        o.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
                        o.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0)); }
                burst(ParticleTypes.SNEEZE, 30, 1.5); }
            case FISSURE -> { Vec3 dir = t.position().subtract(position()).multiply(1, 0, 1).normalize();
                for (int i = 1; i <= 10; i++) { Vec3 pt = position().add(dir.scale(i));
                    for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, new AABB(pt.x - 1.2, pt.y - 1, pt.z - 1.2, pt.x + 1.2, pt.y + 2, pt.z + 1.2), this::foe)) {
                        o.hurt(damageSources().mobAttack(this), (float) kind.damage); o.setDeltaMovement(o.getDeltaMovement().add(0, 0.6, 0)); o.hurtMarked = true; }
                    ((ServerLevel) level()).sendParticles(ParticleTypes.POOF, pt.x, pt.y + 0.2, pt.z, 6, 0.3, 0.1, 0.3, 0.05); }
                playSound(SoundEvents.GENERIC_EXPLODE, 0.6F, 0.7F); }
            case TURRET -> { var tt = StickmanMod.TYPES.get(switch (kind.team) {
                        case ORDER -> StickmanType.ARCHIDON; case ANIMATOR -> StickmanType.GREEN; default -> StickmanType.SKELATOR; }).get();
                StickmanEntity m = tt.create(level());
                if (m != null) { m.moveTo(getX() + getRandom().nextInt(5) - 2, getY(), getZ() + getRandom().nextInt(5) - 2);
                    m.setHealth(6F); m.setTarget(t); level().addFreshEntity(m); burst(ParticleTypes.POOF, 10, 0.5); } }
            case REWIND -> { setHealth(hpOld); burst(ParticleTypes.REVERSE_PORTAL, 40, 0.6); }
            case DEFLECT -> { for (Projectile pr : incoming(8)) { pr.setDeltaMovement(pr.getDeltaMovement().scale(-1)); pr.setOwner(this); }
                burst(ParticleTypes.CRIT, 20, 1); playSound(SoundEvents.SHIELD_BLOCK, 1F, 1.2F); }
            case HOWL -> { for (StickmanEntity s : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(16), a -> a != this && a.kind.team == kind.team)) {
                    s.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 1));
                    s.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1));
                    if (s.getTarget() == null) s.setTarget(t); }
                playSound(SoundEvents.WOLF_HOWL, 1.5F, 0.8F); }
            case CLEANSE -> { removeAllEffects();
                for (StickmanEntity s : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(6), a -> a.kind.team == kind.team)) s.removeAllEffects();
                burst(ParticleTypes.HAPPY_VILLAGER, 25, 2); }
            case RAINFALL -> { for (int i = 0; i < 8; i++) {
                    Arrow ar = new Arrow(level(), this); ar.setBaseDamage(kind.damage * 0.5);
                    ar.setPos(t.getX() + getRandom().nextInt(7) - 3, t.getY() + 12, t.getZ() + getRandom().nextInt(7) - 3);
                    ar.shoot(0, -1, 0, 1.5F, 2F); level().addFreshEntity(ar); } }
            case NOVA -> { for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4;
                    SmallFireball fb = new SmallFireball(level(), this, Math.cos(a), 0, Math.sin(a));
                    fb.setPos(getX(), getY(0.5), getZ()); level().addFreshEntity(fb); } }
            case SHRIEK -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(10), this::foe)) {
                    o.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
                    o.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0)); }
                playSound(SoundEvents.RAVAGER_ROAR, 1.5F, 1.6F); burst(ParticleTypes.SONIC_BOOM, 1, 0.1); }
            case VORTEX -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(10), this::foe)) {
                    Vec3 d = position().subtract(o.position()).normalize().scale(0.9);
                    o.setDeltaMovement(o.getDeltaMovement().add(d.x, 0.25, d.z)); o.hurtMarked = true; }
                burst(ParticleTypes.PORTAL, 60, 4); }
            case FLASH -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6), this::foe))
                    o.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                burst(ParticleTypes.FLASH, 1, 0.1);
                randomTeleport(getX() + getRandom().nextInt(17) - 8, getY(), getZ() + getRandom().nextInt(17) - 8, true); }
            case SNIPE -> { swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                Arrow ar = new Arrow(level(), this); ar.setBaseDamage(kind.damage * 2.5);
                double dx = t.getX() - getX(), dz = t.getZ() - getZ(), dy = t.getY(0.3333) - ar.getY();
                ar.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.05, dz, 3.2F, 0F);
                level().addFreshEntity(ar); playSound(SoundEvents.CROSSBOW_SHOOT, 1.2F, 0.7F); }
            case TORNADO -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5), this::foe)) {
                    o.hurt(damageSources().mobAttack(this), 2F);
                    o.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 30, 2)); }
                burst(ParticleTypes.CLOUD, 40, 2.5); }
            case TAUNT -> { for (Mob o : level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(12), x -> x != this && foe(x))) o.setTarget(this);
                playSound(SoundEvents.RAVAGER_ROAR, 1F, 1F); burst(ParticleTypes.ANGRY_VILLAGER, 8, 0.6); }
            case BASH -> { hitAround(3, (float) kind.damage * 1.2F, 0.5, 1.6); playSound(SoundEvents.SHIELD_BLOCK, 1F, 0.7F); }
            case IMMOLATE -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(4), this::foe)) o.setSecondsOnFire(6);
                ((ServerLevel) level()).sendParticles(ParticleTypes.FLAME, t.getX(), t.getY() + 0.3, t.getZ(), 40, 1.5, 0.3, 1.5, 0.05); }
            case SANDSTORM -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(7), this::foe)) {
                    o.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
                    o.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1)); }
                burst(ParticleTypes.ASH, 80, 3.5); }
            case STASIS -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(10), this::foe)) {
                    o.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 4));
                    o.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 100, 2)); }
                burst(ParticleTypes.REVERSE_PORTAL, 60, 4); }
            case WARD -> { for (StickmanEntity s : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(10), a -> a.kind.team == kind.team)) {
                    s.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1));
                    s.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 0)); }
                burst(ParticleTypes.ENCHANT, 40, 3); }
            case SPIKES -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(3), this::foe)) {
                    o.hurt(damageSources().magic(), 7F);
                    ((ServerLevel) level()).sendParticles(ParticleTypes.CRIT, o.getX(), o.getY() + 0.5, o.getZ(), 20, 0.3, 0.4, 0.3, 0.3); } }
            case BLIZZARD -> { for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8), this::foe)) {
                    o.hurt(damageSources().freeze(), 3F);
                    o.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
                    o.setTicksFrozen(o.getTicksRequiredToFreeze() + 100); }
                burst(ParticleTypes.SNOWFLAKE, 60, 4); }
            case CLOUD -> { AreaEffectCloud c = new AreaEffectCloud(level(), t.getX(), t.getY(), t.getZ());
                c.setOwner(this); c.setRadius(3F); c.setDuration(100);
                c.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0)); level().addFreshEntity(c); }
            case CHARGE -> { Vec3 d = t.position().subtract(position()).multiply(1, 0, 1).normalize().scale(1.8);
                setDeltaMovement(d.x, 0.15, d.z); chargeTicks = 10; }
            case SWAP -> { Vec3 a = position(), b = t.position(); teleportTo(b.x, b.y, b.z); t.teleportTo(a.x, a.y, a.z);
                burst(ParticleTypes.PORTAL, 30, 0.6); }
            case BEAM -> { t.hurt(damageSources().magic(), (float) kind.damage * 1.5F + 2F);
                Vec3 from = position().add(0, 1.4, 0), to = t.position().add(0, 1, 0);
                for (int i = 0; i <= 20; i++) { Vec3 pt = from.lerp(to, i / 20.0);
                    ((ServerLevel) level()).sendParticles(ParticleTypes.END_ROD, pt.x, pt.y, pt.z, 1, 0, 0, 0, 0); } }
            case LEVITATE -> t.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 40, 1));
            case SNARE -> { t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 7));
                ((ServerLevel) level()).sendParticles(ParticleTypes.COMPOSTER, t.getX(), t.getY() + 0.3, t.getZ(), 25, 0.4, 0.3, 0.4, 0.05); }
            case DRAIN -> { t.hurt(damageSources().magic(), 5F); heal(5);
                ((ServerLevel) level()).sendParticles(ParticleTypes.SOUL, t.getX(), t.getY() + 1, t.getZ(), 15, 0.3, 0.5, 0.3, 0.05); }
            case BARRAGE -> { for (int i = 0; i < 6; i++) fireArrow(t, null, 10); }
            case QUAKE -> { hitAround(6, (float) kind.damage * 0.5F, 1.1, 0.2);
                burst(ParticleTypes.EXPLOSION, 4, 2.5); playSound(SoundEvents.GENERIC_EXPLODE, 0.7F, 0.6F); }
            case STUN -> { t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 4));
                t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
                t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0)); }
            case DECOY -> { StickmanEntity m = StickmanMod.TYPES.get(kind).get().create(level());
                if (m != null) { m.moveTo(getX() + getRandom().nextInt(5) - 2, getY(), getZ() + getRandom().nextInt(5) - 2);
                    m.setHealth(4F); m.setTarget(t); level().addFreshEntity(m); burst(ParticleTypes.POOF, 12, 0.6); } }
            case SMOKE -> { addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0));
                addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1));
                for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5), this::foe))
                    o.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                burst(ParticleTypes.LARGE_SMOKE, 40, 1.5); }
            case PULL -> { Vec3 d = position().subtract(t.position()).multiply(1, 0, 1).normalize().scale(1.4);
                t.setDeltaMovement(d.x, 0.35, d.z); t.hurtMarked = true;
                ((ServerLevel) level()).sendParticles(ParticleTypes.CRIT, t.getX(), t.getY() + 1, t.getZ(), 15, 0.3, 0.5, 0.3, 0.1); }
            case GUST -> { hitAround(6, (float) kind.damage * 0.3F, 0.6, 2.2);
                burst(ParticleTypes.CLOUD, 25, 2.5); playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1F, 0.8F); }
            case METEOR -> { for (int i = 0; i < 4; i++) {
                    SmallFireball m = new SmallFireball(level(), this, 0, -1, 0);
                    m.setPos(t.getX() + getRandom().nextInt(5) - 2, t.getY() + 10 + i, t.getZ() + getRandom().nextInt(5) - 2);
                    level().addFreshEntity(m); } }
            case CURSE -> { t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
                t.addEffect(new MobEffectInstance(MobEffects.HUNGER, 200, 1));
                t.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 1));
                ((ServerLevel) level()).sendParticles(ParticleTypes.WITCH, t.getX(), t.getY() + 1, t.getZ(), 25, 0.4, 0.6, 0.4, 0.05); }
            case CHAIN -> { t.hurt(damageSources().magic(), 6F);
                for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(8), x -> x != t && foe(x))) {
                    o.hurt(damageSources().magic(), 4F);
                    ((ServerLevel) level()).sendParticles(ParticleTypes.ELECTRIC_SPARK, o.getX(), o.getY() + 1, o.getZ(), 12, 0.3, 0.5, 0.3, 0.2); } }
            case RING -> { for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4;
                    Arrow ar = new Arrow(level(), this); ar.setBaseDamage(kind.damage * 0.5);
                    ar.shoot(Math.cos(a), 0.1, Math.sin(a), 1.2F, 0F); level().addFreshEntity(ar); } }
            case GUARD -> { addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 1));
                addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1)); burst(ParticleTypes.ENCHANT, 20, 0.6); }
            case HASTE -> { addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 150, 1));
                addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 150, 0)); burst(ParticleTypes.FLAME, 15, 0.5); }
            case BLAST -> { level().explode(this, getX(), getY(), getZ(), 2.5F, Level.ExplosionInteraction.NONE); discard(); }
            case GAZE -> { t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 4));
                t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                ((ServerLevel) level()).sendParticles(ParticleTypes.ENCHANT, t.getX(), t.getY() + 1, t.getZ(), 30, 0.5, 0.8, 0.5, 0.1); }
            case MASS_HEAL -> { for (StickmanEntity s : level().getEntitiesOfClass(StickmanEntity.class,
                    getBoundingBox().inflate(8), a -> a.kind.team == kind.team)) {
                    s.heal(6); ((ServerLevel) level()).sendParticles(ParticleTypes.HEART, s.getX(), s.getY() + 1.5, s.getZ(), 4, 0.3, 0.3, 0.3, 0); } }
            case HEAL -> { heal(8); burst(ParticleTypes.HEART, 6, 0.5); }
            default -> { }
        }
    }

    // ---- smarter AI ----
    private int dodgeCd, chargeTicks;
    private int momentum;
    private final List<Vec3> mines = new ArrayList<>();
    private static class Bomb { final Vec3 pos; int t = 30; Bomb(Vec3 p) { pos = p; } }
    private final List<Bomb> bombs = new ArrayList<>();
    private static class Totem { final Vec3 pos; int t = 160; Totem(Vec3 p) { pos = p; } }
    private final List<Totem> totems = new ArrayList<>();
    private boolean secondWindUsed;
    private int fightTicks, seedTicks, wardCd;
    private LivingEntity seedTarget;
    private float hpOld, hpNew; // health samples for REWIND
    private boolean revived;
    private boolean fleeing;

    /** Low-HP units retreat; ranged units keep their distance. */
    private boolean wantsToEvade(LivingEntity t) {
        double d = distanceToSqr(t);
        boolean low = kind != StickmanType.GIANT && getHealth() < getMaxHealth() * 0.25F;
        if (low) return d < (fleeing ? 196 : 64);
        return kind.attack != Atk.MELEE && d < 36 && kind.weapon != StickmanType.Wpn.STAFF
                || kind == StickmanType.MAGIKILL && d < 25;
    }

    private static class EvadeGoal extends Goal {
        final StickmanEntity m;
        EvadeGoal(StickmanEntity m) { this.m = m; setFlags(java.util.EnumSet.of(Flag.MOVE)); }
        @Override public boolean canUse() {
            LivingEntity t = m.getTarget();
            if (t == null || !m.wantsToEvade(t)) return false;
            var pos = DefaultRandomPos.getPosAway(m, 12, 6, t.position());
            return pos != null && m.getNavigation().moveTo(pos.x, pos.y, pos.z, 1.25);
        }
        @Override public void start() { m.fleeing = m.getHealth() < m.getMaxHealth() * 0.25F; }
        @Override public boolean canContinueToUse() {
            LivingEntity t = m.getTarget();
            return t != null && !m.getNavigation().isDone() && m.wantsToEvade(t);
        }
        @Override public void stop() { m.fleeing = false; }
    }

    /** Sidestep incoming projectiles. */
    private void dodge() {
        if (dodgeCd > 0) { dodgeCd--; return; }
        if (!onGround() || getTarget() == null || tickCount % 2 != 0) return; // idle mobs skip the per-tick projectile scan
        for (Projectile pr : level().getEntitiesOfClass(Projectile.class, getBoundingBox().inflate(6))) {
            if (pr.getOwner() == this || pr.getOwner() instanceof StickmanEntity s && s.kind.team == kind.team) continue;
            Vec3 v = pr.getDeltaMovement(), to = position().subtract(pr.position());
            if (v.lengthSqr() < 0.1 || v.dot(to) <= 0 || getRandom().nextFloat() > 0.5F) continue;
            Vec3 side = new Vec3(-v.z, 0, v.x).normalize().scale(getRandom().nextBoolean() ? 0.7 : -0.7);
            setDeltaMovement(side.x, 0.35, side.z);
            dodgeCd = 40;
            return;
        }
    }

    /** Call nearby allies to fight whoever hurt us. */
    private void alertAllies(LivingEntity attacker) {
        for (StickmanEntity s : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(16),
                a -> a != this && a.kind.team == kind.team && a.getTarget() == null)) s.setTarget(attacker);
    }

    private List<Projectile> incoming(double r) {
        return level().getEntitiesOfClass(Projectile.class, getBoundingBox().inflate(r),
                pr -> pr.getOwner() != this && !(pr.getOwner() instanceof StickmanEntity s && s.kind.team == kind.team));
    }

    private boolean hasDebuff() {
        return hasEffect(MobEffects.MOVEMENT_SLOWDOWN) || hasEffect(MobEffects.POISON) || hasEffect(MobEffects.WEAKNESS)
                || hasEffect(MobEffects.WITHER) || hasEffect(MobEffects.BLINDNESS);
    }

    private void tickSkills() {
        dodge();
        if (kind.has(Perk.REGEN) && tickCount % 40 == 0) heal(2);
        if (kind.has(Perk.FRENZY) && getHealth() < getMaxHealth() / 2 && tickCount % 20 == 0) {
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 1));
        }
        if (kind.has(Perk.AURA_RALLY) && tickCount % 40 == 0)
            for (StickmanEntity s : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(10), a -> a.kind.team == kind.team)) {
                s.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0));
                s.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 0));
            }
        if (tickCount % 60 == 0) { hpOld = hpNew; hpNew = getHealth(); }
        if (tickCount % 20 == 0) {
            int allies = !kind.has(Perk.PACK) && !kind.has(Perk.LONER) ? 0 : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(10),
                    a -> a != this && a.kind.team == kind.team).size(); // only PACK/LONER read this
            if (kind.has(Perk.PACK) && allies >= 2)
                addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, Math.min(allies / 2, 3) - 1));
            if (kind.has(Perk.LONER) && allies == 0) {
                addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 1));
                addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 0));
            }
            if (kind.has(Perk.MOMENTUM)) {
                if (getTarget() != null) { momentum = Math.min(momentum + 1, 3); addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, momentum - 1)); }
                else momentum = 0;
            }
            fightTicks = getTarget() != null ? fightTicks + 20 : 0;
            if (kind.has(Perk.SURE_FOOTED)) { removeEffect(MobEffects.MOVEMENT_SLOWDOWN); removeEffect(MobEffects.WEAKNESS); removeEffect(MobEffects.BLINDNESS); }
            if (kind.has(Perk.IRONGUT)) { removeEffect(MobEffects.POISON); removeEffect(MobEffects.WITHER); removeEffect(MobEffects.HUNGER); }
            if (kind.has(Perk.RECOVERY) && getTarget() == null && getHealth() < getMaxHealth()) heal(1F);
            if (kind.has(Perk.BOUNCY) && !hasEffect(MobEffects.JUMP)) addEffect(new MobEffectInstance(MobEffects.JUMP, 60, 2));
            if (kind.has(Perk.STONESKIN) && !hasEffect(MobEffects.DAMAGE_RESISTANCE)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0));
            if (kind.has(Perk.SWIFTSTART) && getTarget() == null && !hasEffect(MobEffects.MOVEMENT_SPEED)) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1));
            if (kind.has(Perk.FEATHERFALL)) { addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0)); fallDistance = 0; }
            if (kind.has(Perk.SWIMMER) && isInWater()) addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 60, 0));
            if (kind.has(Perk.SELFCURE) && getHealth() < getMaxHealth() * 0.3F && !hasEffect(MobEffects.REGENERATION)) addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
            if (kind.has(Perk.HUNTERSENSE) && getTarget() != null) getTarget().addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0));
            if (kind.has(Perk.UNDERDOG) && getHealth() < getMaxHealth() * 0.5F && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1));
            if (kind.has(Perk.HEARTY) && !hasEffect(MobEffects.HEALTH_BOOST)) addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 400, 1));
            if (kind.has(Perk.SPRINTER) && getTarget() != null && distanceTo(getTarget()) > 6 && !hasEffect(MobEffects.MOVEMENT_SPEED)) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1));
            if (kind.has(Perk.FIRESTARTER) && getTarget() != null && distanceTo(getTarget()) < 3) getTarget().setSecondsOnFire(3);
            if (kind.has(Perk.LEADFOOT) && getTarget() != null && distanceTo(getTarget()) < 3) getTarget().addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
            if (kind.has(Perk.MOONLIT) && level().isNight() && getHealth() < getMaxHealth()) heal(1F);
            if (kind.has(Perk.SKITTISH) && getTarget() != null && getHealth() < getMaxHealth() * 0.5F && !hasEffect(MobEffects.MOVEMENT_SPEED)) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1));
            if (kind.has(Perk.SAP) && getTarget() != null && distanceTo(getTarget()) < 4) getTarget().addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));
            if (kind.has(Perk.BLOODHOUND) && getTarget() != null && distanceTo(getTarget()) > 10 && !hasEffect(MobEffects.MOVEMENT_SPEED)) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1));
            if (kind.has(Perk.FEASTER) && getTarget() != null && distanceTo(getTarget()) < 3 && getHealth() < getMaxHealth()) heal(1F);
            if (kind.has(Perk.PAINSENSE) && hurtTime > 0 && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 80, 0));
            if (kind.has(Perk.VIGOR) && getHealth() >= getMaxHealth() * 0.9F && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0));
            if (kind.has(Perk.OVERFLOW) && !hasEffect(MobEffects.ABSORPTION)) addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1));
            if (kind.has(Perk.HOTBLOOD) && isOnFire() && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1));
            if (kind.has(Perk.CHILLBLOOD) && isInWaterRainOrBubble() && !hasEffect(MobEffects.DAMAGE_RESISTANCE)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 1));
            if (kind.has(Perk.SECONDWIND) && !secondWindUsed && getHealth() < getMaxHealth() * 0.25F) { secondWindUsed = true; setHealth(getMaxHealth() * 0.5F); burst(ParticleTypes.HEART, 20, 1); }
            if (kind.has(Perk.BEACON)) { if (!hasEffect(MobEffects.GLOWING)) addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0)); if (!hasEffect(MobEffects.DAMAGE_RESISTANCE)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0)); }
            if (kind.has(Perk.LONGSTRIDE) && !hasEffect(MobEffects.MOVEMENT_SPEED)) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 0));
            if (kind.has(Perk.GRITTY) && !hasEffect(MobEffects.DAMAGE_BOOST) && level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8), x -> x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team)).size() >= 3) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1));
            if (kind.has(Perk.PATIENT) && tickCount - getLastHurtByMobTimestamp() > 200 && !hasEffect(MobEffects.DAMAGE_RESISTANCE)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 1));
            if (kind.has(Perk.AEGIS) && !hasEffect(MobEffects.ABSORPTION) && level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(5), a -> a != this && a.kind.team == kind.team).size() >= 1) addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 2));
            if (kind.has(Perk.OPENER) && getTarget() != null && getTarget().getHealth() >= getTarget().getMaxHealth() && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 2));
            if (kind.has(Perk.SCRAMBLE) && hurtTime > 0 && !hasEffect(MobEffects.MOVEMENT_SPEED)) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1));
            if (kind.has(Perk.NIGHTOWL) && level().isNight() && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0));
            if (kind.has(Perk.DAYWALKER) && level().isDay() && level().canSeeSky(blockPosition()) && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0));
            if (kind.has(Perk.HIGHGROUND) && getTarget() != null && getY() > getTarget().getY() + 1.5 && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 1));
            if (kind.has(Perk.DEEPROOTS) && onGround() && getDeltaMovement().horizontalDistanceSqr() < 0.0004 && !hasEffect(MobEffects.DAMAGE_RESISTANCE)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 1));
            if (kind.has(Perk.SURVIVOR) && getHealth() < getMaxHealth() * 0.2F && !hasEffect(MobEffects.REGENERATION)) { addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1)); addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1)); }
            if (hurtTime > 0 && getLastHurtByMob() != null && distanceTo(getLastHurtByMob()) < 4) { LivingEntity at = getLastHurtByMob();
                if (kind.has(Perk.FIERYHIDE)) at.setSecondsOnFire(3);
                if (kind.has(Perk.FROSTHIDE)) at.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                if (kind.has(Perk.VENOMHIDE)) at.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
                if (kind.has(Perk.HEXHIDE)) at.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
                if (kind.has(Perk.DAZEHIDE)) at.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0));
                if (kind.has(Perk.WITHERHIDE)) at.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0));
                if (kind.has(Perk.GLOWHIDE)) at.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
                if (kind.has(Perk.HUNGERHIDE)) at.addEffect(new MobEffectInstance(MobEffects.HUNGER, 200, 1));
                if (kind.has(Perk.BLINDHIDE)) at.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                if (kind.has(Perk.LEVIHIDE)) at.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 20, 0)); }
            if (kind.has(Perk.KINSHIP) && !hasEffect(MobEffects.REGENERATION) && level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(6), a -> a != this && a.kind.team == kind.team).size() >= 2) addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0));
            if (kind.has(Perk.LOWLIGHT) && level().getMaxLocalRawBrightness(blockPosition()) < 7 && !hasEffect(MobEffects.DAMAGE_BOOST)) { addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0)); addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 0)); }
            if (kind.has(Perk.ALTITUDE) && getY() > 90 && !hasEffect(MobEffects.DAMAGE_RESISTANCE)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0));
            if (kind.has(Perk.SANDSTRIDER) && getBlockStateOn().is(net.minecraft.tags.BlockTags.SAND) && !hasEffect(MobEffects.MOVEMENT_SPEED)) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1));
            if (kind.has(Perk.SNOWSTRIDER) && (getBlockStateOn().is(net.minecraft.tags.BlockTags.SNOW) || getBlockStateOn().is(net.minecraft.world.level.block.Blocks.SNOW_BLOCK)) && !hasEffect(MobEffects.MOVEMENT_SPEED)) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1));
            if (kind.has(Perk.ROOTSTRIDER) && getBlockStateOn().is(net.minecraft.tags.BlockTags.DIRT) && !hasEffect(MobEffects.DAMAGE_RESISTANCE)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 0));
            if (kind.has(Perk.STORMBORN) && level().isThundering() && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1));
            if (kind.has(Perk.MOONSTRUCK) && level().getMoonBrightness() > 0.9F && level().isNight() && !hasEffect(MobEffects.DAMAGE_BOOST)) { addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1)); addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1)); }
            if (kind.has(Perk.DEEPDELVER) && getY() < 40 && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0));
            if (kind.has(Perk.FINISHER) && getTarget() != null && getTarget().getHealth() < getTarget().getMaxHealth() * 0.4F && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 1));
            if (kind.has(Perk.SOLOIST) && !hasEffect(MobEffects.DAMAGE_RESISTANCE) && level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(10), a -> a != this && a.kind.team == kind.team).isEmpty()) addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0));
            if (kind.has(Perk.BRIGHTSIDE) && level().getMaxLocalRawBrightness(blockPosition()) >= 14 && !hasEffect(MobEffects.REGENERATION)) addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0));
            if (kind.has(Perk.DAWNBORN) && level().getDayTime() % 24000 < 3000 && !hasEffect(MobEffects.MOVEMENT_SPEED)) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1));
            if (kind.has(Perk.DUSKBORN) && level().getDayTime() % 24000 > 11000 && level().getDayTime() % 24000 < 14500 && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1));
            if (kind.has(Perk.GIANTSLAYER) && getTarget() != null && getTarget().getMaxHealth() > getMaxHealth() * 1.5F && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1));
            if (kind.has(Perk.WETFOOT) && isInWaterRainOrBubble() && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1));
            if (kind.has(Perk.SPRYFULL) && getHealth() >= getMaxHealth() * 0.9F && !hasEffect(MobEffects.MOVEMENT_SPEED)) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1));
            if (kind.has(Perk.ALLYWATCH) && !hasEffect(MobEffects.DAMAGE_BOOST) && !level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(6), a -> a != this && a.kind.team == kind.team && a.hurtTime > 0).isEmpty()) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 80, 1));
            if (kind.has(Perk.SEASONED) && tickCount > 6000 && !hasEffect(MobEffects.DAMAGE_BOOST)) { addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0)); addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0)); }
            if (kind.has(Perk.EAGER) && tickCount < 400 && !hasEffect(MobEffects.MOVEMENT_SPEED)) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 2));
            if (kind.has(Perk.DEFIANT) && !hasEffect(MobEffects.DAMAGE_RESISTANCE) && level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6), x -> x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team)).size() >= 3) addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 1));
            if (kind.has(Perk.PLAYERBANE) && getTarget() instanceof net.minecraft.world.entity.player.Player && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1));
            if (kind.has(Perk.RIVALRY) && getTarget() instanceof StickmanEntity && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1));
            if (kind.has(Perk.WATCHFUL) && getTarget() == null && !hasEffect(MobEffects.DAMAGE_RESISTANCE)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 1));
            if (kind.has(Perk.CANOPY) && getBlockStateOn().is(net.minecraft.tags.BlockTags.LEAVES) && !hasEffect(MobEffects.MOVEMENT_SPEED)) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 2));
            if (kind.has(Perk.ICEWALKER) && getBlockStateOn().is(net.minecraft.tags.BlockTags.ICE) && !hasEffect(MobEffects.MOVEMENT_SPEED)) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 2));
            if (kind.has(Perk.STONEFOOT) && getBlockStateOn().is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD) && !hasEffect(MobEffects.DAMAGE_RESISTANCE)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 1));
            if (kind.has(Perk.PLANKRUSH) && getBlockStateOn().is(net.minecraft.tags.BlockTags.PLANKS) && !hasEffect(MobEffects.MOVEMENT_SPEED)) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 2));
            if (kind.has(Perk.GRASSRUNNER) && getBlockStateOn().is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK) && !hasEffect(MobEffects.MOVEMENT_SPEED)) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1));
            if (kind.has(Perk.NETHERFOOT) && getBlockStateOn().is(net.minecraft.tags.BlockTags.BASE_STONE_NETHER) && !hasEffect(MobEffects.DAMAGE_RESISTANCE)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 1));
            if (kind.has(Perk.DESERTBORN) && (level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.DESERT) || level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.BADLANDS)) && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1));
            if (kind.has(Perk.TAIGABORN) && (level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.TAIGA) || level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.SNOWY_TAIGA)) && !hasEffect(MobEffects.DAMAGE_RESISTANCE)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 1));
            if (kind.has(Perk.JUNGLEBORN) && level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.JUNGLE) && !hasEffect(MobEffects.MOVEMENT_SPEED)) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1));
            if (kind.has(Perk.SWAMPBORN) && (level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.SWAMP) || level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.MANGROVE_SWAMP)) && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1));
            if (kind.has(Perk.FORESTBORN) && (level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.FOREST) || level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.DARK_FOREST)) && !hasEffect(MobEffects.MOVEMENT_SPEED)) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1));
            if (kind.has(Perk.PLAINSBORN) && level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.PLAINS) && !hasEffect(MobEffects.REGENERATION)) addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0));
            if (kind.has(Perk.OCEANBORN) && (level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.OCEAN) || level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.DEEP_OCEAN)) && !hasEffect(MobEffects.DAMAGE_BOOST)) { addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1)); addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 60, 0)); }
            if (kind.has(Perk.MOUNTAINBORN) && (level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.JAGGED_PEAKS) || level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.STONY_PEAKS) || level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.WINDSWEPT_HILLS)) && !hasEffect(MobEffects.DAMAGE_RESISTANCE)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 1));
            if (kind.has(Perk.SAVANNABORN) && level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.SAVANNA) && !hasEffect(MobEffects.MOVEMENT_SPEED)) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1));
            if (kind.has(Perk.ICEBORN) && (level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.SNOWY_PLAINS) || level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.ICE_SPIKES) || level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.FROZEN_PEAKS)) && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1));
            if (kind.has(Perk.MEADOWBORN) && (level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.MEADOW) || level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.CHERRY_GROVE)) && !hasEffect(MobEffects.REGENERATION)) addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 1));
            if (kind.has(Perk.CAVEBORN) && (level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.DRIPSTONE_CAVES) || level().getBiome(blockPosition()).is(net.minecraft.world.level.biome.Biomes.LUSH_CAVES)) && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1));
            if (kind.has(Perk.MIDDAY) && level().getDayTime() % 24000 > 5000 && level().getDayTime() % 24000 < 8000 && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1));
            if (kind.has(Perk.MIDNIGHT) && level().getDayTime() % 24000 > 17000 && level().getDayTime() % 24000 < 20000 && !hasEffect(MobEffects.MOVEMENT_SPEED)) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1));
            if (kind.has(Perk.NEWMOON) && level().isNight() && level().getMoonBrightness() < 0.3F && !hasEffect(MobEffects.DAMAGE_RESISTANCE)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 1));
            if (kind.has(Perk.BACKLINE) && getTarget() != null && distanceTo(getTarget()) > 10 && !hasEffect(MobEffects.DAMAGE_RESISTANCE)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 1));
            if (kind.has(Perk.MIDRANGE) && getTarget() != null && distanceTo(getTarget()) > 4 && distanceTo(getTarget()) < 8 && !hasEffect(MobEffects.MOVEMENT_SPEED)) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1));
            if (kind.has(Perk.FRONTLINER) && getTarget() != null && distanceTo(getTarget()) < 3 && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 1));
            if (kind.has(Perk.PULSE) && tickCount % 200 < 40 && !hasEffect(MobEffects.MOVEMENT_SPEED)) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 2));
            if (kind.has(Perk.AERIAL) && !onGround() && !isInWater() && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 1));
            if (kind.has(Perk.INDOORS) && !level().canSeeSky(blockPosition()) && !hasEffect(MobEffects.DAMAGE_RESISTANCE)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0));
            if (kind.has(Perk.PERFORMER) && !hasEffect(MobEffects.DAMAGE_BOOST) && level().getNearestPlayer(this, 16) != null) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1));
            if (kind.has(Perk.SHYSTEP) && !hasEffect(MobEffects.MOVEMENT_SPEED) && level().getNearestPlayer(this, 16) == null) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1));
            if (kind.has(Perk.BOUNCEBACK) && tickCount - getLastHurtByMobTimestamp() < 100 && !hasEffect(MobEffects.REGENERATION)) addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 1));
            if (kind.has(Perk.ARMORPIERCER) && getTarget() != null && getTarget().getArmorValue() >= 10 && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1));
            if (kind.has(Perk.SOFTHUNTER) && getTarget() != null && getTarget().getArmorValue() == 0 && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0));
            if (kind.has(Perk.TOPDOG) && getTarget() != null && getHealth() > getTarget().getHealth() && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0));
            if (kind.has(Perk.UNDEADBANE) && getTarget() != null && getTarget().getMobType() == net.minecraft.world.entity.MobType.UNDEAD && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 2));
            if (kind.has(Perk.BEASTBANE) && getTarget() instanceof net.minecraft.world.entity.animal.Animal && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 2));
            if (kind.has(Perk.SPIDERBANE) && getTarget() != null && getTarget().getMobType() == net.minecraft.world.entity.MobType.ARTHROPOD && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 2));
            if (kind.has(Perk.ILLAGERBANE) && getTarget() != null && getTarget().getMobType() == net.minecraft.world.entity.MobType.ILLAGER && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 2));
            if (kind.has(Perk.CREEPERBANE) && getTarget() instanceof net.minecraft.world.entity.monster.Creeper && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 2));
            if (kind.has(Perk.AQUATICBANE) && getTarget() != null && getTarget().getMobType() == net.minecraft.world.entity.MobType.WATER && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 2));
            if (kind.has(Perk.ENDERBANE) && getTarget() instanceof net.minecraft.world.entity.monster.EnderMan && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 2));
            if (kind.has(Perk.SKELEBANE) && getTarget() instanceof net.minecraft.world.entity.monster.AbstractSkeleton && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 2));
            if (kind.has(Perk.ZOMBIEBANE) && getTarget() instanceof net.minecraft.world.entity.monster.Zombie && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 2));
            if (kind.has(Perk.WITCHBANE) && getTarget() instanceof net.minecraft.world.entity.monster.Witch && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 2));
            if (kind.has(Perk.SLIMEBANE) && getTarget() instanceof net.minecraft.world.entity.monster.Slime && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 2));
            if (kind.has(Perk.GOLEMBANE) && getTarget() instanceof net.minecraft.world.entity.animal.IronGolem && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 2));
            if (kind.has(Perk.BLAZEBANE) && getTarget() instanceof net.minecraft.world.entity.monster.Blaze && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 2));
            if (kind.has(Perk.PHANTOMBANE) && getTarget() instanceof net.minecraft.world.entity.monster.Phantom && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 2));
            if (kind.has(Perk.PIGLINBANE) && getTarget() instanceof net.minecraft.world.entity.monster.piglin.AbstractPiglin && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 2));
            if (kind.has(Perk.RAVAGERBANE) && getTarget() instanceof net.minecraft.world.entity.monster.Ravager && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 2));
            if (kind.has(Perk.GUARDIANBANE) && getTarget() instanceof net.minecraft.world.entity.monster.Guardian && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 2));
            if (kind.has(Perk.WITHERBANE) && getTarget() instanceof net.minecraft.world.entity.boss.wither.WitherBoss && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 2));
            if (kind.has(Perk.BOSSBANE) && getTarget() != null && getTarget().getMaxHealth() >= 100 && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 2));
            if (kind.has(Perk.MONSTERBANE) && getTarget() instanceof net.minecraft.world.entity.monster.Monster && !(getTarget() instanceof StickmanEntity) && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1));
            if (kind.has(Perk.SKYBANE) && getTarget() != null && !getTarget().onGround() && !getTarget().isInWater() && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 2));
            if (kind.has(Perk.PLUNGE) && fallDistance > 2F && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 2));
            if (kind.has(Perk.WALLCLINGER) && onClimbable() && !hasEffect(MobEffects.DAMAGE_RESISTANCE)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 1));
            if (kind.has(Perk.UNDERWATERFIST) && isUnderWater() && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1));
            if (kind.has(Perk.HALFHEART) && getHealth() >= getMaxHealth() * 0.4F && getHealth() <= getMaxHealth() * 0.6F && !hasEffect(MobEffects.DAMAGE_BOOST)) { addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1)); addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1)); }
            if (kind.has(Perk.FULLTANK) && getHealth() >= getMaxHealth() && !hasEffect(MobEffects.DAMAGE_RESISTANCE)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 1));
            if (kind.has(Perk.STEADYHEART) && getHealth() >= getMaxHealth() * 0.3F && getHealth() <= getMaxHealth() * 0.7F && !hasEffect(MobEffects.REGENERATION)) addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0));
            if (kind.has(Perk.DUELIST) && !hasEffect(MobEffects.DAMAGE_BOOST) && level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8), x -> x != this && !(x instanceof StickmanEntity s && s.kind.team == kind.team)).size() == 1) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1));
            if (kind.has(Perk.SOLIDARITY) && !hasEffect(MobEffects.DAMAGE_RESISTANCE) && !level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(8), a -> a != this && a.kind.team == kind.team && a.getHealth() < a.getMaxHealth() * 0.5F).isEmpty()) addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0));
            if (kind.has(Perk.FREEAGENT) && !hasEffect(MobEffects.DAMAGE_BOOST) && level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(10), a -> a != this && a.kind.team == kind.team).isEmpty()) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1));
            if (kind.has(Perk.FRESHSTRIKE) && tickCount - getLastHurtMobTimestamp() > 100 && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 2));
            if (kind.has(Perk.SCENTTRACK) && !hasEffect(MobEffects.MOVEMENT_SPEED)) { net.minecraft.world.entity.player.Player np = level().getNearestPlayer(this, 32); if (np != null && distanceTo(np) > 10) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1)); }
            if (kind.has(Perk.PRIMETIME) && tickCount % 600 < 100 && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1));
            if (kind.has(Perk.BURNBANE) && getTarget() != null && getTarget().isOnFire() && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 2));
            if (kind.has(Perk.FROSTBANE) && getTarget() != null && getTarget().getTicksFrozen() > 0 && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 2));
            if (kind.has(Perk.COMBOER) && getTarget() != null && getTarget().hurtTime > 0 && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 1));
            if (kind.has(Perk.POISONBANE) && getTarget() != null && getTarget().hasEffect(MobEffects.POISON) && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 2));
            if (kind.has(Perk.DECAYBANE) && getTarget() != null && getTarget().hasEffect(MobEffects.WITHER) && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 2));
            if (kind.has(Perk.MIREBANE) && getTarget() != null && getTarget().hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && !hasEffect(MobEffects.DAMAGE_BOOST)) addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 1));
            if (kind.has(Perk.SHIELDREGEN) && !hasEffect(MobEffects.ABSORPTION)) addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 0));
            if (kind.has(Perk.RAINBORN) && isInWaterOrRain() && getHealth() < getMaxHealth()) heal(2F);
            if (kind.has(Perk.SOLARIZED) && level().isDay() && level().canSeeSky(blockPosition()) && getHealth() < getMaxHealth()) heal(2F);
            if (kind.has(Perk.BLOODRUSH) && getHealth() < getMaxHealth() * 0.66F)
                addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, (int) ((1 - getHealth() / getMaxHealth()) * 3) - 1));
            if (kind.has(Perk.MARKER) && getTarget() != null) getTarget().addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
            if (kind.has(Perk.AURA_GUARD) || kind.has(Perk.AURA_MEND))
                for (StickmanEntity s : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(6), a -> a.kind.team == kind.team)) {
                    if (kind.has(Perk.AURA_GUARD)) s.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 0));
                    if (kind.has(Perk.AURA_MEND)) s.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, 0));
                }
            if (kind.has(Perk.ESCALATE) && fightTicks >= 100)
                addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, Math.min(fightTicks / 100, 4) - 1));
            if (kind.has(Perk.LAST_STAND) && getHealth() < getMaxHealth() * 0.25F) {
                addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 2));
                addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 1));
            }
            if (kind.has(Perk.FIREPROOF)) addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100, 0));
            if (kind.has(Perk.AMPHIBIOUS)) {
                addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 100, 0));
                addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 100, 0));
            }
            if (kind.has(Perk.NIGHTSTALKER) && level().getMaxLocalRawBrightness(blockPosition()) < 7) {
                addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1));
                addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 0));
            }
        }
        if (kind.has(Perk.TRAMPLE) && tickCount % 10 == 0 && getDeltaMovement().horizontalDistanceSqr() > 0.02)
            hitAround(1.6, (float) kind.damage * 0.3F, 0.2, 0.4);
        if (seedTicks > 0) { // leech seed
            seedTicks--;
            if (seedTarget == null || !seedTarget.isAlive()) seedTicks = 0;
            else if (seedTicks % 20 == 0) {
                seedTarget.hurt(damageSources().magic(), 2F); heal(2F);
                ((ServerLevel) level()).sendParticles(ParticleTypes.COMPOSTER, seedTarget.getX(), seedTarget.getY() + 1, seedTarget.getZ(), 8, 0.3, 0.4, 0.3, 0.05);
            }
        }
        for (Iterator<Totem> ti = totems.iterator(); ti.hasNext(); ) { // healing totems
            Totem tm = ti.next();
            if (--tm.t <= 0) { ti.remove(); continue; }
            if (tm.t % 20 == 0) {
                for (StickmanEntity s : level().getEntitiesOfClass(StickmanEntity.class, new AABB(tm.pos, tm.pos).inflate(5), a -> a.kind.team == kind.team)) s.heal(2F);
                ((ServerLevel) level()).sendParticles(ParticleTypes.HEART, tm.pos.x, tm.pos.y + 1.2, tm.pos.z, 4, 0.5, 0.4, 0.5, 0);
            }
        }
        for (Iterator<Bomb> bi = bombs.iterator(); bi.hasNext(); ) { // delayed bombs
            Bomb b = bi.next();
            if (--b.t <= 0) { level().explode(this, b.pos.x, b.pos.y, b.pos.z, 2.5F, Level.ExplosionInteraction.NONE); bi.remove(); }
            else if (b.t % 5 == 0) ((ServerLevel) level()).sendParticles(ParticleTypes.FLAME, b.pos.x, b.pos.y + 0.2, b.pos.z, 4, 0.3, 0.1, 0.3, 0.02);
        }
        for (Iterator<Vec3> it = mines.iterator(); it.hasNext(); ) { // armed mines
            Vec3 m = it.next();
            if (!level().getEntitiesOfClass(LivingEntity.class, new AABB(m, m).inflate(2), this::foe).isEmpty()) {
                level().explode(this, m.x, m.y, m.z, 2F, Level.ExplosionInteraction.NONE);
                it.remove();
            } else if (tickCount % 10 == 0)
                ((ServerLevel) level()).sendParticles(ParticleTypes.SMOKE, m.x, m.y + 0.1, m.z, 2, 0.1, 0.0, 0.1, 0.0);
        }
        if (chargeTicks > 0) { chargeTicks--; hitAround(2, (float) kind.damage * 0.5F, 0.3, 0.8); }
        if ((kind.has(Perk.AURA_FIRE) || kind.has(Perk.AURA_FROST) || kind.has(Perk.AURA_POISON) || kind.has(Perk.AURA_DRAIN) || kind.has(Perk.AURA_CURSE) || kind.has(Perk.AURA_SHOCK)) && tickCount % 20 == 0)
            for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4), this::foe)) {
                if (kind.has(Perk.AURA_FIRE)) o.setSecondsOnFire(3);
                if (kind.has(Perk.AURA_SHOCK) && tickCount % 40 == 0) {
                    o.hurt(damageSources().magic(), 2F);
                    ((ServerLevel) level()).sendParticles(ParticleTypes.ELECTRIC_SPARK, o.getX(), o.getY() + 1, o.getZ(), 10, 0.3, 0.5, 0.3, 0.2);
                }
                if (kind.has(Perk.AURA_DRAIN)) { o.hurt(damageSources().magic(), 1F); heal(1F); }
                if (kind.has(Perk.AURA_CURSE)) o.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));
                if (kind.has(Perk.AURA_POISON)) o.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
                if (kind.has(Perk.AURA_FROST)) o.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
            }
        if (wardCd > 0) wardCd--;
        if (kind.has(Perk.STEALTH)) setInvisible(getTarget() == null || distanceTo(getTarget()) > 5);
        if (skillCd > 0) { skillCd--; return; }
        LivingEntity t = getTarget();
        if (t == null || !t.isAlive() || !hasLineOfSight(t)) return;
        double d = distanceTo(t);
        List<Perk> ok = new ArrayList<>();
        for (Perk p : kind.perks) if (p.skill() && usable(p, d)) ok.add(p);
        if (ok.isEmpty()) return;
        castSkill(ok.get(getRandom().nextInt(ok.size())), t);
        skillCd = (phase2 ? 25 : kind.has(Perk.BOSS) ? 40 : 50) + getRandom().nextInt(phase2 ? 40 : 70);
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && kind.has(Perk.FIRE)) target.setSecondsOnFire(5);
        if (hit && kind.has(Perk.STARVE) && target instanceof LivingEntity l) l.addEffect(new MobEffectInstance(MobEffects.HUNGER, 200, 2));
        if (hit && kind.has(Perk.CLEAVE))
            for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(2), x -> x != target && foe(x)))
                o.hurt(damageSources().mobAttack(this), (float) kind.damage * 0.6F);
        if (hit && kind.has(Perk.ROOT_HIT) && target instanceof LivingEntity l) l.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 6));
        if (hit && kind.has(Perk.LAUNCHER)) { target.setDeltaMovement(target.getDeltaMovement().add(0, 0.9, 0)); target.hurtMarked = true; }
        if (hit && kind.has(Perk.DAZZLE) && target instanceof LivingEntity l) l.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
        if (hit && kind.has(Perk.BRITTLE)) extraHit(target, damageSources().mobAttack(this), (float) kind.damage * 0.4F);
        if (hit && kind.has(Perk.SHOCK))
            level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(4), x -> x != target && foe(x)).stream().findFirst().ifPresent(o -> {
                o.hurt(damageSources().magic(), 3F);
                ((ServerLevel) level()).sendParticles(ParticleTypes.ELECTRIC_SPARK, o.getX(), o.getY() + 1, o.getZ(), 10, 0.3, 0.5, 0.3, 0.2); });
        if (hit && kind.has(Perk.PIERCE)) extraHit(target, damageSources().magic(), (float) kind.damage * 0.4F);
        if (hit && kind.has(Perk.SKIRMISH)) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1));
        if (hit && kind.has(Perk.SHIELDBREAK) && target instanceof Player pl && pl.isBlocking()) { pl.getCooldowns().addCooldown(Items.SHIELD, 100); pl.stopUsingItem(); }
        if (hit && kind.has(Perk.BLEED) && target instanceof LivingEntity l) l.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0));
        if (hit && kind.has(Perk.CHILL) && target instanceof LivingEntity l) l.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
        if (hit && kind.has(Perk.CRIT) && getRandom().nextFloat() < 0.25F) {
            extraHit(target, damageSources().mobAttack(this), (float) kind.damage);
            ((ServerLevel) level()).sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1, target.getZ(), 15, 0.3, 0.5, 0.3, 0.2);
        }
        if (hit && kind.has(Perk.LIFESTEAL)) heal((float) kind.damage * 0.5F);
        if (hit && kind.has(Perk.VENOM) && target instanceof LivingEntity l) l.addEffect(new MobEffectInstance(MobEffects.POISON, 100));
        return hit;
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (kind.has(Perk.WARDED) && wardCd <= 0) { // arcane ward blocks one hit every 10 s
            wardCd = 200;
            if (!level().isClientSide) burst(ParticleTypes.ENCHANT, 25, 0.8);
            return false;
        }
        if (kind.has(Perk.FORTUNE) && getRandom().nextFloat() < 0.15F) { // lucky: ignore the hit
            if (!level().isClientSide) burst(ParticleTypes.HAPPY_VILLAGER, 8, 0.4);
            return false;
        }
        if (kind.has(Perk.DISTANT_GUARD) && src.getDirectEntity() instanceof Projectile && src.getEntity() != null && distanceTo(src.getEntity()) > 12)
            amount *= 0.2F;
        if (kind.has(Perk.EVASION) && src.getDirectEntity() instanceof LivingEntity && getRandom().nextFloat() < 0.25F) {
            if (!level().isClientSide) burst(ParticleTypes.POOF, 8, 0.4); // dodged a melee hit
            return false;
        }
        if (kind.has(Perk.REVIVE) && !revived && amount >= getHealth() && !src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            revived = true; setHealth(getMaxHealth() * 0.4F); // survive one lethal hit
            addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1));
            if (!level().isClientSide) burst(ParticleTypes.TOTEM_OF_UNDYING, 40, 1);
            return false;
        }
        if (kind.has(Perk.REFLECT) && src.getDirectEntity() instanceof Projectile pr) { // bounce projectiles back
            pr.setDeltaMovement(pr.getDeltaMovement().scale(-1)); pr.setOwner(this); return false;
        }
        if (kind.has(Perk.SHIELD) && src.is(DamageTypeTags.IS_PROJECTILE)) amount *= 0.4F; // spearton shield
        if (kind.has(Perk.BRITTLE)) amount *= 1.4F;
        boolean r = super.hurt(src, amount);
        if (r && kind.has(Perk.ABSORB)) heal(amount * 0.2F);
        if (r && kind.has(Perk.ADRENALINE)) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1));
        if (r && kind.has(Perk.REPRISAL) && src.getEntity() instanceof LivingEntity at && foe(at)) {
            at.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            at.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));
        }
        if (r && kind.has(Perk.HARDEN)) { // stacking resistance while being hit
            int st = hasEffect(MobEffects.DAMAGE_RESISTANCE) ? getEffect(MobEffects.DAMAGE_RESISTANCE).getAmplifier() + 1 : 0;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, Math.min(st, 3)));
        }
        if (r && kind.has(Perk.COUNTER) && !level().isClientSide && src.getEntity() instanceof LivingEntity ca && foe(ca)
                && distanceToSqr(ca) < 9 && getRandom().nextFloat() < 0.3F)
            ca.hurt(damageSources().mobAttack(this), (float) kind.damage * 0.7F);
        if (r && kind.has(Perk.BLINK_HIT) && !level().isClientSide && getRandom().nextFloat() < 0.3F && isAlive())
            randomTeleport(getX() + getRandom().nextInt(9) - 4, getY(), getZ() + getRandom().nextInt(9) - 4, true);
        if (r && kind.has(Perk.THORNS) && src.getEntity() instanceof LivingEntity th && foe(th) && distanceToSqr(th) < 16)
            th.hurt(damageSources().thorns(this), 3F);
        if (r && !level().isClientSide && src.getEntity() instanceof LivingEntity a && foe(a)) alertAllies(a);
        if (r && kind.has(Perk.RAGE) && !raged && getHealth() < getMaxHealth() / 2) { // swordwrath rage
            raged = true;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 1));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1));
        }
        return r;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 100) castTicks = 20; else super.handleEntityEvent(id);
    }

    @Override
    public boolean onClimbable() { // spider-style wall climbing
        return super.onClimbable() || (kind != null && kind.has(Perk.CLIMBER) && horizontalCollision);
    }

    @Override
    public void die(DamageSource src) {
        super.die(src);
        if (level().isClientSide) return;
        if (bar != null) { burst(ParticleTypes.TOTEM_OF_UNDYING, 40, 1.2); burst(ParticleTypes.EXPLOSION, 6, 2); bar.removeAllPlayers(); } // boss defeat flourish
        if (kind.has(Perk.LAST_WORDS))
            for (StickmanEntity s : level().getEntitiesOfClass(StickmanEntity.class, getBoundingBox().inflate(12), a -> a != this && a.kind.team == kind.team)) {
                s.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 1));
                s.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1));
            }
        if (kind.has(Perk.LOOTY)) spawnAtLocation(new ItemStack(Items.EMERALD, 1 + getRandom().nextInt(3)));
        if (kind.has(Perk.SPORE_BURST)) {
            AreaEffectCloud c = new AreaEffectCloud(level(), getX(), getY(), getZ());
            c.setOwner(this); c.setRadius(3F); c.setDuration(120);
            c.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0)); level().addFreshEntity(c);
        }
        if (kind.has(Perk.EMBERS)) {
            for (LivingEntity o : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5), this::foe)) o.setSecondsOnFire(8);
            burst(ParticleTypes.FLAME, 40, 2);
        }
        if (kind.has(Perk.DEATHBLAST)) level().explode(this, getX(), getY(), getZ(), 2.5F, Level.ExplosionInteraction.NONE);
        if (kind.has(Perk.SPLIT)) for (int i = 0; i < 2; i++) {
            StickmanEntity m = StickmanMod.TYPES.get(StickmanType.MAGGOT).get().create(level());
            if (m == null) continue;
            m.moveTo(getX() + i - 0.5, getY(), getZ());
            m.setTarget(getTarget());
            level().addFreshEntity(m);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (castTicks > 0) castTicks--;
        if (!level().isClientSide) { tickSkills(); if (bar != null) tickBoss(); }
        if (kind.has(Perk.GLIDE)) { // blue: glide
            fallDistance = 0;
            Vec3 v = getDeltaMovement();
            if (!onGround() && v.y < -0.1) setDeltaMovement(v.x * 1.02, -0.1, v.z * 1.02);
        }
    }

    @Override
    protected float getJumpPower() {
        return super.getJumpPower() * (kind.has(Perk.GLIDE) ? 1.6F : 1F);
    }

    @Override
    protected ResourceLocation getDefaultLootTable() {
        return new ResourceLocation(StickmanMod.ID, kind.has(Perk.BOSS) ? "entities/boss" : "entities/stickman");
    }

    // big/boss characters sound heavy instead of like a player; pitch follows size
    @Override protected SoundEvent getHurtSound(DamageSource s) { return kind.scale >= 1.5 ? SoundEvents.IRON_GOLEM_HURT : SoundEvents.PLAYER_HURT; }
    @Override protected SoundEvent getDeathSound() { return kind.has(Perk.BOSS) ? SoundEvents.WITHER_DEATH : kind.scale >= 1.5 ? SoundEvents.IRON_GOLEM_DEATH : SoundEvents.PLAYER_DEATH; }
    @Override public float getVoicePitch() { return super.getVoicePitch() * (float) Math.max(0.6, Math.min(1.5, 1.2 - 0.2 * kind.scale)); }
}
