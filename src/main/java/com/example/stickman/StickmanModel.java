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
        head.yRot = yaw * Mth.DEG_TO_RAD; head.xRot = pitch * Mth.DEG_TO_RAD;
        hat.visible = k == StickmanType.MAGIKILL;
        sword.visible = k.weapon == Wpn.SWORD; spear.visible = k.weapon == Wpn.SPEAR;
        staff.visible = k.weapon == Wpn.STAFF; club.visible = k.weapon == Wpn.CLUB;
        bow.visible = k.weapon == Wpn.BOW; shield.visible = k.has(StickmanType.Perk.SHIELD);

        float s = Mth.cos(swing * 0.6662F) * 1.4F * amount;
        rLeg.xRot = s; lLeg.xRot = -s;
        rArm.xRot = -s; lArm.xRot = s;
        rArm.zRot = lArm.zRot = 0;
        if (e.isAggressive() || shield.visible) {
            if (k.attack == StickmanType.Atk.MELEE) { // swing weapon arm
                rArm.xRot = -1.2F + Mth.sin(e.tickCount * 0.5F) * 0.6F * (e.isAggressive() ? 1 : 0);
                if (shield.visible) lArm.xRot = -1.4F;
            } else { // aim
                rArm.xRot = lArm.xRot = -Mth.HALF_PI + head.xRot;
            }
        } else {
            rArm.zRot = 0.1F + Mth.cos(age * 0.09F) * 0.05F;
            lArm.zRot = -rArm.zRot;
        }
        if (k.weapon == Wpn.BOW) lArm.xRot = rArm.xRot = -Mth.HALF_PI + head.xRot;
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float rr, float gg, float bb, float a) {
        for (ModelPart p : new ModelPart[]{head, body, rArm, lArm, rLeg, lLeg}) p.render(ps, vc, light, overlay, r, g, b, a);
    }
}
