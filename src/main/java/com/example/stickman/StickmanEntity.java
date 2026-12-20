package com.example.stickman;

import com.example.stickman.StickmanType.Atk;
import com.example.stickman.StickmanType.Perk;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.phys.Vec3;

public class StickmanEntity extends Monster implements RangedAttackMob {
    public final StickmanType kind;
    private boolean raged;

    public StickmanEntity(EntityType<? extends StickmanEntity> type, Level level, StickmanType kind) {
        super(type, level);
        this.kind = kind;
    }

    public static AttributeSupplier.Builder attributes(StickmanType k) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, k.health)
                .add(Attributes.MOVEMENT_SPEED, k.speed)
                .add(Attributes.ATTACK_DAMAGE, k.damage)
                .add(Attributes.ATTACK_KNOCKBACK, k.knockback)
                .add(Attributes.KNOCKBACK_RESISTANCE, k.knockbackResist)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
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
        double dx = target.getX() - getX(), dz = target.getZ() - getZ();
        if (kind.attack == Atk.ARROW) {
            Arrow arrow = new Arrow(level(), this);
            arrow.setBaseDamage(kind.damage * 0.6);
            double dy = target.getY(0.3333) - arrow.getY();
            arrow.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.2, dz, 1.6F, 14 - level().getDifficulty().getId() * 4);
            level().addFreshEntity(arrow);
            playSound(SoundEvents.SKELETON_SHOOT, 1F, 1F / (getRandom().nextFloat() * 0.4F + 0.8F));
        } else {
            SmallFireball fb = new SmallFireball(level(), this, dx, target.getY(0.5) - getY(0.5), dz);
            fb.setPos(getX(), getY(0.5) + 0.5, getZ());
            level().addFreshEntity(fb);
            playSound(SoundEvents.BLAZE_SHOOT, 1F, 1F);
        }
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && kind.has(Perk.FIRE)) target.setSecondsOnFire(5);
        return hit;
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (kind.has(Perk.SHIELD) && src.is(DamageTypeTags.IS_PROJECTILE)) amount *= 0.4F; // spearton shield
        boolean r = super.hurt(src, amount);
        if (r && kind.has(Perk.RAGE) && !raged && getHealth() < getMaxHealth() / 2) { // swordwrath rage
            raged = true;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 1));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1));
        }
        return r;
    }

    @Override
    public void aiStep() {
        super.aiStep();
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
        return new ResourceLocation(StickmanMod.ID, "entities/stickman");
    }

    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.PLAYER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.PLAYER_DEATH; }
}
