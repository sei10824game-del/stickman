package com.example.stickman;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.example.stickman.StickmanType.Wpn;

/** Blocky humanoid with per-character colours, hair, headgear, cape, wings and tail (see {@link Appearance}). Weapons are child cubes of the arms. */
public class StickmanModel extends EntityModel<StickmanEntity> {
    private final ModelPart head, body, rArm, lArm, rLeg, lLeg, sword, bow, spear, staff, club, shield;
    private final ModelPart eyes, hairShort, hairLong, hairSpiky, hairTwin, hairPony;
    private final ModelPart hWitch, hHelm, hCrown, hHorns, hCat, hRabbit, hHalo, hHood, hBand, hElf, hBear, hAntenna, hVisor, hSnout, hStraw, hCap, hGoggles;
    private final ModelPart cape, skirt, wingR, wingL, tail;
    private Appearance ap;
    /** true when a custom skin texture is bound: tint white and hide the procedural decor. */
    public boolean skinned;
    private java.util.Map<ModelPart, Integer> childColor = new java.util.HashMap<>();
    private java.util.Set<ModelPart> on = new java.util.HashSet<>();
    /** per-type decor selection is built once; each frame only swaps references (no allocation, no locking) */
    private record Look(Appearance ap, java.util.Set<ModelPart> on, java.util.Map<ModelPart, Integer> col) { }
    private final java.util.Map<StickmanType, Look> lookProc = new java.util.IdentityHashMap<>(), lookSkin = new java.util.IdentityHashMap<>();
    private final java.util.Map<ModelPart, ModelPart[]> kids = new java.util.HashMap<>();

    public StickmanModel(ModelPart root) {
        head = root.getChild("head"); body = root.getChild("body");
        rArm = root.getChild("rArm"); lArm = root.getChild("lArm");
        rLeg = root.getChild("rLeg"); lLeg = root.getChild("lLeg");
        sword = rArm.getChild("sword"); spear = rArm.getChild("spear"); staff = rArm.getChild("staff");
        club = rArm.getChild("club"); bow = lArm.getChild("bow"); shield = lArm.getChild("shield");
        eyes = head.getChild("eyes"); hairShort = head.getChild("hairShort"); hairLong = head.getChild("hairLong");
        hairSpiky = head.getChild("hairSpiky"); hairTwin = head.getChild("hairTwin"); hairPony = head.getChild("hairPony");
        hWitch = head.getChild("hWitch"); hHelm = head.getChild("hHelm"); hCrown = head.getChild("hCrown"); hHorns = head.getChild("hHorns");
        hCat = head.getChild("hCat"); hRabbit = head.getChild("hRabbit"); hHalo = head.getChild("hHalo"); hHood = head.getChild("hHood"); hBand = head.getChild("hBand");
        hElf = head.getChild("hElf"); hBear = head.getChild("hBear"); hAntenna = head.getChild("hAntenna"); hVisor = head.getChild("hVisor"); hSnout = head.getChild("hSnout"); hStraw = head.getChild("hStraw"); hCap = head.getChild("hCap"); hGoggles = head.getChild("hGoggles");
        cape = body.getChild("cape"); skirt = body.getChild("skirt"); wingR = body.getChild("wingR"); wingL = body.getChild("wingL"); tail = body.getChild("tail");
        kids.put(head, new ModelPart[]{eyes, hairShort, hairLong, hairSpiky, hairTwin, hairPony, hWitch, hHelm, hCrown, hHorns, hCat, hRabbit, hHalo, hHood, hBand, hElf, hBear, hAntenna, hVisor, hSnout, hStraw, hCap, hGoggles});
        kids.put(body, new ModelPart[]{cape, skirt, wingR, wingL, tail});
        kids.put(rArm, new ModelPart[]{sword, spear, staff, club});
        kids.put(lArm, new ModelPart[]{bow, shield});
        kids.put(rLeg, new ModelPart[0]); kids.put(lLeg, new ModelPart[0]);
        for (ModelPart[] ks : kids.values()) for (ModelPart c : ks) c.visible = false;
    }

    private static CubeListBuilder cb() { return CubeListBuilder.create().texOffs(0, 0); }

    public static LayerDefinition create() {
        MeshDefinition m = new MeshDefinition();
        PartDefinition root = m.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4F, -8F, -4F, 8, 8, 8), PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).addBox(-4F, 0, -2F, 8, 12, 4), PartPose.ZERO);
        PartDefinition ra = root.addOrReplaceChild("rArm", CubeListBuilder.create().texOffs(40, 16).addBox(-2F, -2F, -2F, 3, 12, 4), PartPose.offset(-5, 2.5F, 0));
        PartDefinition la = root.addOrReplaceChild("lArm", CubeListBuilder.create().texOffs(32, 48).addBox(-1F, -2F, -2F, 3, 12, 4), PartPose.offset(5, 2.5F, 0));
        root.addOrReplaceChild("rLeg", CubeListBuilder.create().texOffs(0, 16).addBox(-2F, 0, -2F, 4, 12, 4), PartPose.offset(-1.9F, 12, 0));
        root.addOrReplaceChild("lLeg", CubeListBuilder.create().texOffs(16, 48).addBox(-2F, 0, -2F, 4, 12, 4), PartPose.offset(1.9F, 12, 0));
        // face
        head.addOrReplaceChild("eyes", cb().addBox(-3F, -4F, -4.2F, 2, 2, 0.3F).addBox(1F, -4F, -4.2F, 2, 2, 0.3F), PartPose.ZERO);
        // hair
        CubeListBuilder cap = cb().addBox(-4.5F, -8.5F, -4.5F, 9, 3, 9);
        head.addOrReplaceChild("hairShort", cb().addBox(-4.5F, -8.5F, -4.5F, 9, 3, 9).addBox(-4.5F, -8.5F, 2.5F, 9, 7, 2), PartPose.ZERO);
        head.addOrReplaceChild("hairLong", cb().addBox(-4.5F, -8.5F, -4.5F, 9, 3, 9).addBox(-4.5F, -8.5F, 2.5F, 9, 20, 2).addBox(-5F, -6F, -3F, 1, 10, 6).addBox(4F, -6F, -3F, 1, 10, 6), PartPose.ZERO);
        head.addOrReplaceChild("hairSpiky", cb().addBox(-4.5F, -8.5F, -4.5F, 9, 3, 9).addBox(-3F, -11F, -1F, 2, 3, 2).addBox(1F, -11F, -1F, 2, 3, 2)
                .addBox(-1F, -12.5F, -3.5F, 2, 4, 2).addBox(-1F, -12.5F, 1.5F, 2, 4, 2).addBox(-1F, -11F, -1F, 2, 3, 2), PartPose.ZERO);
        head.addOrReplaceChild("hairTwin", cb().addBox(-4.5F, -8.5F, -4.5F, 9, 3, 9).addBox(-4.5F, -8.5F, 2.5F, 9, 6, 2).addBox(-7.5F, -6F, 0F, 2, 16, 2).addBox(5.5F, -6F, 0F, 2, 16, 2), PartPose.ZERO);
        head.addOrReplaceChild("hairPony", cb().addBox(-4.5F, -8.5F, -4.5F, 9, 3, 9).addBox(-4.5F, -8.5F, 2.5F, 9, 6, 2).addBox(-1F, -7F, 4.5F, 2, 15, 2), PartPose.ZERO);
        // headgear
        head.addOrReplaceChild("hWitch", cb().addBox(-7F, -9F, -7F, 14, 1, 14).addBox(-3.5F, -13F, -3.5F, 7, 4, 7).addBox(-1.5F, -17F, -1.5F, 3, 4, 3), PartPose.ZERO);
        head.addOrReplaceChild("hHelm", cb().addBox(-4.7F, -9F, -4.7F, 9.4F, 5, 9.4F).addBox(-0.5F, -8F, -5.2F, 1, 6, 1).addBox(-0.5F, -12F, -1F, 1, 3, 6), PartPose.ZERO);
        head.addOrReplaceChild("hCrown", cb().addBox(-4.5F, -9.5F, -4.5F, 9, 2, 9).addBox(-4.5F, -12F, -4.5F, 2, 3, 2).addBox(2.5F, -12F, -4.5F, 2, 3, 2)
                .addBox(-4.5F, -12F, 2.5F, 2, 3, 2).addBox(2.5F, -12F, 2.5F, 2, 3, 2).addBox(-1F, -12.5F, -4.5F, 2, 3, 2), PartPose.ZERO);
        head.addOrReplaceChild("hHorns", cb().addBox(-5F, -11F, -1F, 2, 5, 2).addBox(3F, -11F, -1F, 2, 5, 2).addBox(-6F, -13F, -1F, 2, 3, 2).addBox(4F, -13F, -1F, 2, 3, 2), PartPose.ZERO);
        head.addOrReplaceChild("hCat", cb().addBox(-4.5F, -11F, -2F, 3, 3, 2).addBox(1.5F, -11F, -2F, 3, 3, 2).addBox(-4F, -12.5F, -1.5F, 2, 2, 1).addBox(2F, -12.5F, -1.5F, 2, 2, 1), PartPose.ZERO);
        head.addOrReplaceChild("hRabbit", cb().addBox(-3.5F, -17F, -1F, 2, 9, 2).addBox(1.5F, -17F, -1F, 2, 9, 2), PartPose.ZERO);
        head.addOrReplaceChild("hHalo", cb().addBox(-4F, -13F, -4F, 8, 1, 8), PartPose.ZERO);
        head.addOrReplaceChild("hHood", cb().addBox(-5F, -9F, -5F, 10, 3, 10).addBox(-5F, -9F, 3.5F, 10, 11, 2).addBox(-5F, -9F, -5F, 1, 11, 10).addBox(4F, -9F, -5F, 1, 11, 10), PartPose.ZERO);
        head.addOrReplaceChild("hBand", cb().addBox(-4.4F, -7F, -4.4F, 8.8F, 1.5F, 8.8F).addBox(4.2F, -6.5F, 2F, 2, 1, 6), PartPose.ZERO);
        head.addOrReplaceChild("hElf", cb().addBox(-7.5F, -5.5F, -0.5F, 3.5F, 1.5F, 1).addBox(4F, -5.5F, -0.5F, 3.5F, 1.5F, 1).addBox(-8.5F, -6.5F, -0.5F, 1.5F, 1.5F, 1).addBox(7F, -6.5F, -0.5F, 1.5F, 1.5F, 1), PartPose.ZERO);
        head.addOrReplaceChild("hBear", cb().addBox(-5F, -10.5F, -1.5F, 3, 3, 2).addBox(2F, -10.5F, -1.5F, 3, 3, 2), PartPose.ZERO);
        head.addOrReplaceChild("hAntenna", cb().addBox(-3F, -13F, -3F, 1, 5, 1).addBox(2F, -13F, -3F, 1, 5, 1).addBox(-3.5F, -14F, -3.5F, 2, 2, 2).addBox(1.5F, -14F, -3.5F, 2, 2, 2), PartPose.ZERO);
        head.addOrReplaceChild("hVisor", cb().addBox(-4.6F, -5.5F, -4.8F, 9.2F, 2.5F, 1).addBox(4F, -12F, 0F, 1, 4, 1).addBox(3.5F, -13.5F, -0.5F, 2, 2, 2), PartPose.ZERO);
        head.addOrReplaceChild("hSnout", cb().addBox(-2F, -3F, -6.5F, 4, 3, 2.5F).addBox(-1F, -3.8F, -7F, 2, 1.2F, 1), PartPose.ZERO);
        head.addOrReplaceChild("hStraw", cb().addBox(-8F, -9F, -8F, 16, 1, 16).addBox(-4.5F, -12F, -4.5F, 9, 3, 9), PartPose.ZERO);
        head.addOrReplaceChild("hCap", cb().addBox(-4.6F, -10F, -4.6F, 9.2F, 3, 9.2F).addBox(-4F, -8.2F, -8.5F, 8, 1, 4), PartPose.ZERO);
        head.addOrReplaceChild("hGoggles", cb().addBox(-4.6F, -9F, -4.6F, 9.2F, 1, 9.2F).addBox(-4F, -8.5F, -5.4F, 3, 3, 1.5F).addBox(1F, -8.5F, -5.4F, 3, 3, 1.5F), PartPose.ZERO);
        // body extras
        body.addOrReplaceChild("cape", cb().addBox(-4F, 0.5F, 0F, 8, 17, 1), PartPose.offset(0, 0, 2.2F));
        body.addOrReplaceChild("skirt", cb().addBox(-5F, 9F, -3F, 10, 6, 6), PartPose.ZERO);
        body.addOrReplaceChild("wingR", cb().addBox(0F, -3F, 0F, 12, 1, 7).addBox(0F, -3F, 7F, 9, 1, 4), PartPose.offset(-2F, 3, 2.5F));
        body.addOrReplaceChild("wingL", cb().addBox(-12F, -3F, 0F, 12, 1, 7).addBox(-9F, -3F, 7F, 9, 1, 4), PartPose.offset(2F, 3, 2.5F));
        body.addOrReplaceChild("tail", cb().addBox(-1F, 0F, 0F, 2, 2, 12), PartPose.offset(0, 10, 2F));
        // weapons (hand is ~y=10)
        PartPose hr = PartPose.offset(-0.5F, 2, 0), hl = PartPose.offset(0.5F, 2, 0);
        ra.addOrReplaceChild("sword", cb().addBox(-0.5F, 8, -0.5F, 1, 10, 1).addBox(-2F, 8, -0.5F, 4, 1, 1), hr);
        ra.addOrReplaceChild("spear", cb().addBox(-0.5F, -4, -0.5F, 1, 26, 1).addBox(-1.5F, 22, -0.5F, 3, 3, 1), hr);
        ra.addOrReplaceChild("staff", cb().addBox(-0.5F, -6, -0.5F, 1, 22, 1).addBox(-1.5F, 16, -1.5F, 3, 3, 3), hr);
        ra.addOrReplaceChild("club", cb().addBox(-1F, 6, -1F, 2, 14, 2).addBox(-2.5F, 14, -2.5F, 5, 6, 5), hr);
        la.addOrReplaceChild("bow", cb().addBox(-0.5F, 8, -7F, 1, 1, 14), hl);
        la.addOrReplaceChild("shield", cb().addBox(-4F, 7, -5F, 8, 1, 10), hl);
        return LayerDefinition.create(m, 64, 64);
    }

    /** Applies the character's look: which decor parts show and which colour each pass uses. */
    private void look(StickmanEntity e) {
        var cache = skinned ? lookSkin : lookProc;
        Look l = cache.get(e.kind);
        if (l == null) { buildLook(e.kind); cache.put(e.kind, l = new Look(ap, on, childColor)); }
        ap = l.ap; on = l.on; childColor = l.col;
    }

    private void buildLook(StickmanType k) {
        ap = Appearance.of(k);
        on = new java.util.HashSet<>(); childColor = new java.util.HashMap<>();
        int metal = 0xC4CAD4, wood = 0x8B5A2B;
        sword.visible = k.weapon == Wpn.SWORD; spear.visible = k.weapon == Wpn.SPEAR;
        staff.visible = k.weapon == Wpn.STAFF; club.visible = k.weapon == Wpn.CLUB;
        bow.visible = k.weapon == Wpn.BOW; shield.visible = k.has(StickmanType.Perk.SHIELD);
        if (sword.visible) { on.add(sword); childColor.put(sword, metal); }
        if (spear.visible) { on.add(spear); childColor.put(spear, 0x9A7B4F); }
        if (staff.visible) { on.add(staff); childColor.put(staff, 0x6B4A2B); }
        if (club.visible) { on.add(club); childColor.put(club, 0x7A5230); }
        if (bow.visible) { on.add(bow); childColor.put(bow, wood); }
        if (shield.visible) { on.add(shield); childColor.put(shield, ap.accent); }
        sword.visible = spear.visible = staff.visible = club.visible = bow.visible = shield.visible = false; // drawn by the multi-pass renderer
        if (skinned) return;
        add(eyes, 0x181818);
        switch (ap.hairStyle) {
            case SHORT -> add(hairShort, ap.hair); case LONG -> add(hairLong, ap.hair); case SPIKY -> add(hairSpiky, ap.hair);
            case TWIN -> add(hairTwin, ap.hair); case PONY -> add(hairPony, ap.hair); default -> { }
        }
        switch (ap.head) {
            case WITCH -> add(hWitch, ap.accent); case HELM -> add(hHelm, 0xB8BEC8); case CROWN -> add(hCrown, 0xF2C230);
            case HORNS -> add(hHorns, 0xE8E0D0); case CAT -> add(hCat, ap.hair); case RABBIT -> add(hRabbit, ap.hair);
            case STRAW -> add(hStraw, ap.accent); case CAP -> add(hCap, ap.accent); case GOGGLES -> add(hGoggles, ap.accent);
            case ELF -> add(hElf, ap.skin); case BEAR -> add(hBear, ap.hair); case ANTENNA -> add(hAntenna, ap.accent);
            case VISOR -> add(hVisor, 0x3FD0E0); case SNOUT -> add(hSnout, Appearance.shade(ap.skin, 0.85F));
            case HALO -> add(hHalo, 0xFFE680); case HOOD -> add(hHood, ap.bottom); case BAND -> add(hBand, ap.accent); default -> { }
        }
        if (ap.cape) add(cape, ap.accent);
        if (ap.skirt) add(skirt, ap.top);
        if (ap.wings) { add(wingR, ap.accent); add(wingL, ap.accent); }
        if (ap.tail) add(tail, ap.hair);
    }

    private void add(ModelPart p, int c) { on.add(p); childColor.put(p, c); }

    @Override
    public void setupAnim(StickmanEntity e, float swing, float amount, float age, float yaw, float pitch) {
        StickmanType k = e.kind;
        look(e);
        age += (e.getId() & 63) * 3.7F; // de-sync idle breathing/tail/wing motion between neighbours
        sword.visible = k.weapon == Wpn.SWORD; spear.visible = k.weapon == Wpn.SPEAR;
        staff.visible = k.weapon == Wpn.STAFF; club.visible = k.weapon == Wpn.CLUB;
        bow.visible = k.weapon == Wpn.BOW; shield.visible = k.has(StickmanType.Perk.SHIELD);

        head.yRot = yaw * Mth.DEG_TO_RAD; head.xRot = pitch * Mth.DEG_TO_RAD;
        float run = Mth.clamp(amount, 0, 1);
        float freq = 0.6662F * (1F + run * 0.5F);
        float s = Mth.cos(swing * freq) * (0.8F + 0.9F * run) * amount;
        float breathe = Mth.sin(age * 0.1F);
        boolean air = !e.onGround() && !e.isInWater();
        boolean aggro = e.isAggressive();
        boolean ranged = k.attack != StickmanType.Atk.MELEE || k.weapon == Wpn.BOW;

        // legs + torso lean + bob
        rLeg.xRot = s; lLeg.xRot = -s; rLeg.zRot = lLeg.zRot = 0; rLeg.z = lLeg.z = 0;
        body.xRot = run * 0.25F; body.zRot = Mth.cos(swing * freq) * 0.05F * run;
        body.yRot = 0;
        float bob = Math.abs(Mth.cos(swing * freq)) * run * -1F + breathe * 0.1F;
        head.y = body.y = bob;
        rArm.y = lArm.y = bob + 2.5F;

        // arms: swing with gait, sway when idle
        rArm.xRot = -s * 0.9F; lArm.xRot = s * 0.9F;
        rArm.zRot = 0.1F + breathe * 0.04F; lArm.zRot = -rArm.zRot;
        rArm.yRot = lArm.yRot = 0;

        if (aggro) { // combat stance
            if (ranged && k.weapon == Wpn.STAFF) {
                rArm.xRot = -2.3F + Mth.sin(age * 0.2F) * 0.08F; rArm.zRot = 0.2F; lArm.xRot = -1.2F; lArm.zRot = -0.1F; lArm.yRot = -0.3F;
            } else if (ranged) {
                rArm.xRot = lArm.xRot = -Mth.HALF_PI + head.xRot;
                rArm.yRot = k.weapon == Wpn.BOW ? 0.6F : 0; lArm.yRot = k.weapon == Wpn.BOW ? -0.2F : 0;
                rArm.zRot = lArm.zRot = 0;
            } else {
                rArm.xRot = -0.9F + Mth.sin(age * 0.3F) * 0.1F; // weapon ready
                if (on.contains(shield)) lArm.xRot = -1.3F;
            }
            body.xRot += 0.15F;
        }

        // melee swing, shaped by weapon: sword = overhead cut, spear = thrust, staff = sweep, club = heavy slam, unarmed = one-two punch
        float t = this.attackTime;
        if (t > 0) {
            float sw = Mth.sin(Mth.sqrt(t) * Mth.PI);
            if (ranged) { // swing() fires with every shot: bow = release recoil, staff = forward flick
                if (k.weapon == Wpn.BOW) { rArm.xRot = lArm.xRot = -1.45F + head.xRot; rArm.yRot = 0.2F + 0.7F * (1F - t); lArm.yRot = -0.2F; body.xRot -= sw * 0.25F; }
                else { rArm.xRot = -2.3F + sw * 1.0F; rArm.zRot = 0.2F; lArm.xRot = -1.2F; body.xRot += sw * 0.25F; }
            } else switch (k.weapon) {
                case SPEAR -> { rArm.xRot = -1.45F - sw * 0.35F; lArm.xRot = -1.0F; rArm.zRot = 0; body.xRot += sw * 0.3F; body.yRot = -0.3F * sw; }
                case STAFF -> { rArm.xRot = -1.3F; rArm.yRot = 1.1F - sw * 2.3F; rArm.zRot = 0.1F; body.yRot = -0.5F + sw * 1.0F; }
                case NONE -> { rArm.xRot = -1.6F * sw; lArm.xRot = -1.6F * Mth.sin(t * Mth.TWO_PI) * 0.8F; rArm.zRot = 0.1F; lArm.zRot = -0.1F; body.yRot = Mth.sin(t * Mth.TWO_PI) * 0.3F; }
                case CLUB -> { rArm.xRot = -3.0F + (1F - Mth.sin(t * Mth.PI)) * 0.4F + sw * 2.4F; lArm.xRot = rArm.xRot * 0.8F; rArm.zRot = 0.1F; body.xRot += sw * 0.65F - 0.15F; }
                default -> { rArm.xRot = -2.6F + (1F - Mth.sin(t * Mth.PI)) * 0.3F + sw * 1.8F; rArm.zRot = 0.2F; body.yRot = Mth.sin(Mth.sqrt(t) * Mth.TWO_PI) * 0.4F; body.xRot += sw * 0.4F; }
            }
        }

        // skill cast: both arms thrown up, trembling
        if (e.castTicks > 0) {
            float p = e.castTicks / 20F, sh = Mth.sin(age * 1.6F) * 0.08F;
            rArm.xRot = lArm.xRot = -2.8F + (1F - p) * 1.2F + sh;
            rArm.zRot = 0.4F; lArm.zRot = -0.4F;
            body.xRot = -0.2F * p;
        }

        // airborne / glide poses
        if (air) {
            rLeg.xRot = -0.5F; lLeg.xRot = 0.5F; rLeg.zRot = 0.2F; lLeg.zRot = -0.2F;
            if (k.has(StickmanType.Perk.GLIDE)) { rArm.zRot = 1.5F; lArm.zRot = -1.5F; rArm.xRot = lArm.xRot = 0; body.xRot = 0.3F; }
            else if (e.castTicks <= 0 && t <= 0) { rArm.xRot = lArm.xRot = -2.4F; }
        }

        // body plans: ghosts/fairies/insects hover; animals go on all fours
        if (ap.floaty) {
            float hv = Mth.sin(age * 0.12F) * 1.2F - 2.5F;
            head.y += hv; body.y += hv; rArm.y += hv; lArm.y += hv;
            rLeg.xRot = 0.35F; lLeg.xRot = 0.35F; rLeg.zRot = 0.08F; lLeg.zRot = -0.08F; body.xRot += 0.15F * run;
            if (!ap.wings) { rArm.zRot = 0.35F; lArm.zRot = -0.35F; }
        } else if (ap.quad && t <= 0 && e.castTicks <= 0) {
            body.xRot += 0.95F; head.xRot -= 0.3F;   // torso near-horizontal; hips move back to the torso's rear end
            rArm.xRot = -0.65F + s * 0.9F; lArm.xRot = -0.65F - s * 0.9F; rArm.zRot = 0.05F; lArm.zRot = -0.05F;
            body.y += 6.6F; head.y += 6.6F; rArm.y += 6.6F; lArm.y += 6.6F; rLeg.z = lLeg.z = 9F;
        }

        // hit reaction: recoil backwards, fades over hurtTime
        if (e.hurtTime > 0 && !e.isDeadOrDying()) { float h = e.hurtTime / 10F; body.xRot -= 0.4F * h; head.xRot -= 0.25F * h; rArm.zRot += 0.4F * h; lArm.zRot -= 0.4F * h; }

        // arms follow body lean
        rArm.xRot += body.xRot * 0.5F; lArm.xRot += body.xRot * 0.5F;
        head.xRot -= body.xRot * 0.6F;
        if (e.isDeadOrDying()) { rArm.zRot = 1.2F; lArm.zRot = -1.2F; }
    
        // secondary motion
        float flap = air || run > 0.5F ? Mth.sin(age * 0.9F) * 0.5F : Mth.sin(age * 0.1F) * 0.08F;
        wingR.yRot = 0.5F + flap; wingL.yRot = -0.5F - flap;
        tail.xRot = 0.5F + run * 0.4F; tail.yRot = Mth.sin(age * 0.15F + swing * 0.3F) * 0.25F;
        cape.xRot = 0.08F + run * 0.55F + (air ? 0.3F : 0F);
    }

    private void paint(ModelPart p, int c, PoseStack ps, VertexConsumer vc, int light, int overlay, float a) {
        float r = (c >> 16 & 255) / 255F, g = (c >> 8 & 255) / 255F, b = (c & 255) / 255F;
        ModelPart[] ks = kids.get(p);
        for (ModelPart q : ks) q.visible = false;
        p.render(ps, vc, light, overlay, r, g, b, a);
        p.skipDraw = true;
        for (ModelPart q : ks) {
            if (!on.contains(q)) continue;
            q.visible = true;
            int cc = childColor.get(q);
            p.render(ps, vc, light, overlay, (cc >> 16 & 255) / 255F, (cc >> 8 & 255) / 255F, (cc & 255) / 255F, a);
            q.visible = false;
        }
        p.skipDraw = false;
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float rr, float gg, float bb, float a) {
        if (ap == null) return;
        if (skinned) {
            for (ModelPart p : new ModelPart[]{head, body, rArm, lArm, rLeg, lLeg}) paint(p, 0xFFFFFF, ps, vc, light, overlay, a);
            return;
        }
        boolean slv = ap.sleeves;
        paint(head, ap.skin, ps, vc, light, overlay, a);
        paint(body, ap.top, ps, vc, light, overlay, a);
        paint(rArm, slv ? ap.top : ap.skin, ps, vc, light, overlay, a);
        paint(lArm, slv ? ap.top : ap.skin, ps, vc, light, overlay, a);
        paint(rLeg, ap.bottom, ps, vc, light, overlay, a);
        paint(lLeg, ap.bottom, ps, vc, light, overlay, a);
    }
}
