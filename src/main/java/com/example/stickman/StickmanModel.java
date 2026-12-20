package com.example.stickman;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.example.stickman.StickmanType.Wpn;

/** Thin-limbed stick figure. Weapons are child cubes of the arms. */
public class StickmanModel extends EntityModel<StickmanEntity> {
    private final ModelPart head, hat, body, rArm, lArm, rLeg, lLeg, sword, bow, spear, staff, club, shield;
    private float r = 1, g = 1, b = 1;

    public StickmanModel(ModelPart root) {
        head = root.getChild("head"); hat = head.getChild("hat"); body = root.getChild("body");
        rArm = root.getChild("rArm"); lArm = root.getChild("lArm");
        rLeg = root.getChild("rLeg"); lLeg = root.getChild("lLeg");
        sword = rArm.getChild("sword"); spear = rArm.getChild("spear"); staff = rArm.getChild("staff");
        club = rArm.getChild("club"); bow = lArm.getChild("bow"); shield = lArm.getChild("shield");
    }

    public static LayerDefinition create() {
        MeshDefinition m = new MeshDefinition();
        PartDefinition root = m.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-2.5F, -5F, -2.5F, 5, 5, 5), PartPose.offset(0, 5, 0));
        head.addOrReplaceChild("hat", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-1.5F, -9F, -1.5F, 3, 4, 3).addBox(-4F, -6F, -4F, 8, 1, 8), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-0.5F, 0, -0.5F, 1, 10, 1), PartPose.offset(0, 5, 0));
        PartDefinition ra = root.addOrReplaceChild("rArm", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-0.5F, 0, -0.5F, 1, 9, 1), PartPose.offset(-1, 6, 0));
        PartDefinition la = root.addOrReplaceChild("lArm", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-0.5F, 0, -0.5F, 1, 9, 1), PartPose.offset(1, 6, 0));
        root.addOrReplaceChild("rLeg", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-0.5F, 0, -0.5F, 1, 9, 1), PartPose.offset(-0.5F, 15, 0));
        root.addOrReplaceChild("lLeg", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-0.5F, 0, -0.5F, 1, 9, 1), PartPose.offset(0.5F, 15, 0));
        ra.addOrReplaceChild("sword", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, 8, -0.5F, 1, 10, 1)
                .addBox(-2F, 8, -0.5F, 4, 1, 1), PartPose.ZERO);
        ra.addOrReplaceChild("spear", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -4, -0.5F, 1, 26, 1)
                .addBox(-1.5F, 22, -0.5F, 3, 3, 1), PartPose.ZERO);
        ra.addOrReplaceChild("staff", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, -6, -0.5F, 1, 22, 1)
                .addBox(-1.5F, 16, -1.5F, 3, 3, 3), PartPose.ZERO);
        ra.addOrReplaceChild("club", CubeListBuilder.create().texOffs(0, 0).addBox(-1F, 6, -1F, 2, 14, 2)
                .addBox(-2.5F, 14, -2.5F, 5, 6, 5), PartPose.ZERO);
        la.addOrReplaceChild("bow", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, 8, -7F, 1, 1, 14), PartPose.ZERO);
        la.addOrReplaceChild("shield", CubeListBuilder.create().texOffs(0, 0).addBox(-4F, 7, -5F, 8, 1, 10), PartPose.ZERO);
        return LayerDefinition.create(m, 64, 64);
    }

    @Override
    public void setupAnim(StickmanEntity e, float swing, float amount, float age, float yaw, float pitch) {
        StickmanType k = e.kind;
        int c = k.color;
        r = (c >> 16 & 255) / 255F; g = (c >> 8 & 255) / 255F; b = (c & 255) / 255F;
        hat.visible = k == StickmanType.MAGIKILL;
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
        rLeg.xRot = s; lLeg.xRot = -s; rLeg.zRot = lLeg.zRot = 0;
        body.xRot = run * 0.25F; body.zRot = Mth.cos(swing * freq) * 0.05F * run;
        body.yRot = 0;
        float bob = Math.abs(Mth.cos(swing * freq)) * run * -1F + breathe * 0.1F;
        head.y = body.y = rArm.y = lArm.y = (k == StickmanType.GIANT ? 5 : 5) + bob;
        rArm.y = lArm.y = body.y + 1;

        // arms: swing with gait, sway when idle
        rArm.xRot = -s * 0.9F; lArm.xRot = s * 0.9F;
        rArm.zRot = 0.1F + breathe * 0.04F; lArm.zRot = -rArm.zRot;
        rArm.yRot = lArm.yRot = 0;

        if (aggro) { // combat stance
            if (ranged) {
                rArm.xRot = lArm.xRot = -Mth.HALF_PI + head.xRot;
                rArm.yRot = k.weapon == Wpn.BOW ? 0.6F : 0; lArm.yRot = k.weapon == Wpn.BOW ? -0.2F : 0;
                rArm.zRot = lArm.zRot = 0;
            } else {
                rArm.xRot = -0.9F + Mth.sin(age * 0.3F) * 0.1F; // weapon ready
                if (shield.visible) lArm.xRot = -1.3F;
            }
            body.xRot += 0.15F;
        }

        // melee swing: wind-up overhead then slam
        float t = this.attackTime;
        if (t > 0) {
            float sw = Mth.sin(Mth.sqrt(t) * Mth.PI);
            rArm.xRot = -2.6F + (1F - Mth.sin(t * Mth.PI)) * 0.3F + sw * 1.8F;
            rArm.zRot = 0.2F; body.yRot = Mth.sin(Mth.sqrt(t) * Mth.TWO_PI) * 0.4F;
            body.xRot += sw * 0.4F;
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

        // arms follow body lean
        rArm.xRot += body.xRot * 0.5F; lArm.xRot += body.xRot * 0.5F;
        head.xRot -= body.xRot * 0.6F;
        if (e.isDeadOrDying()) { rArm.zRot = 1.2F; lArm.zRot = -1.2F; }
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float rr, float gg, float bb, float a) {
        for (ModelPart p : new ModelPart[]{head, body, rArm, lArm, rLeg, lLeg}) p.render(ps, vc, light, overlay, r, g, b, a);
    }
}
