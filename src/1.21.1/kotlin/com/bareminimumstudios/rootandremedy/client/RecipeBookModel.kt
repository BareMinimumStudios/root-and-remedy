package com.bareminimumstudios.rootandremedy.client

// Adapted from Hands-On Farmer's Delight by Pocky (MIT). See META-INF/HandsOnDelight-LICENSE.txt.
import com.bareminimumstudios.rootandremedy.remedyId
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import kotlin.math.sin
import net.minecraft.client.model.geom.PartPose
import net.minecraft.client.model.geom.builders.CubeDeformation
import net.minecraft.client.model.geom.builders.CubeListBuilder
import net.minecraft.client.model.geom.builders.LayerDefinition
import net.minecraft.client.model.geom.builders.MeshDefinition
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.texture.OverlayTexture

internal class RecipeBookModel {
    private val texture = RenderType.entityCutout(remedyId("textures/entity/recipe_book.png"))
    private val model = run {
        val mesh = MeshDefinition()
        val root = mesh.root
        root.addOrReplaceChild("spine", CubeListBuilder.create()
                .texOffs(28, 0).addBox(0.0f, -5.0f, -1.0f, 0.25f, 10.0f, 2.0f, CubeDeformation(0.0f))
                .texOffs(0, 12).addBox(0.25f, -3.25f, -1.25f, 0.25f, 0.5f, 2.5f, CubeDeformation(0.0f))
                .texOffs(7, 12).addBox(0.25f, -0.25f, -1.25f, 0.25f, 0.5f, 2.5f, CubeDeformation(0.0f))
                .texOffs(14, 12).addBox(0.25f, 2.75f, -1.25f, 0.25f, 0.5f, 2.5f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 0.0f, 0.0f))
        root.addOrReplaceChild("front_cover", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0f, -5.0f, 0.0f, 6.25f, 10.0f, 0.25f, CubeDeformation(0.01f))
                .texOffs(21, 12).addBox(-6.0f, -5.0f, 0.0f, 1.0f, 1.0f, 0.25f, CubeDeformation(0.05f))
                .texOffs(24, 12).addBox(-6.0f, 4.0f, 0.0f, 1.0f, 1.0f, 0.25f, CubeDeformation(0.05f)),
                PartPose.offset(0.0f, 0.0f, 1.0f))
        root.addOrReplaceChild("back_cover", CubeListBuilder.create()
                .texOffs(14, 0).addBox(-6.0f, -5.0f, -0.25f, 6.25f, 10.0f, 0.25f, CubeDeformation(0.01f))
                .texOffs(21, 14).addBox(-6.0f, -5.0f, -0.25f, 1.0f, 1.0f, 0.25f, CubeDeformation(0.05f))
                .texOffs(24, 14).addBox(-6.0f, 4.0f, -0.25f, 1.0f, 1.0f, 0.25f, CubeDeformation(0.05f)),
                PartPose.offset(0.0f, 0.0f, -1.0f))
        root.addOrReplaceChild("front_pages", CubeListBuilder.create()
                .texOffs(34, 0).addBox(-6.0f, -4.0f, 0.0f, 6.0f, 8.0f, 1.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 0.0f, 0.0f))
        root.addOrReplaceChild("back_pages", CubeListBuilder.create()
                .texOffs(49, 0).addBox(-6.0f, -4.0f, -1.0f, 6.0f, 8.0f, 1.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 0.0f, 0.0f))
        root.addOrReplaceChild("front_flip", CubeListBuilder.create()
                .texOffs(34, 10).addBox(-6.0f, -4.0f, 0.0f, 6.0f, 8.0f, 0.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 0.0f, 0.0f))
        root.addOrReplaceChild("back_flip", CubeListBuilder.create()
                .texOffs(49, 10).addBox(-6.0f, -4.0f, 0.0f, 6.0f, 8.0f, 0.0f, CubeDeformation(0.0f)),
                PartPose.offset(0.0f, 0.0f, 0.0f))


        LayerDefinition.create(mesh, 64, 32).bakeRoot()
    }
    private val covers = listOf(model.getChild("front_cover"), model.getChild("back_cover"))
    private val leaves = listOf(model.getChild("front_pages"), model.getChild("back_pages"),
        model.getChild("front_flip"), model.getChild("back_flip"))

    fun render(pose: PoseStack, buffers: MultiBufferSource, light: Int, angle: Float) {
        covers[0].yRot = angle
        covers[1].yRot = -angle
        for ((i, part) in leaves.withIndex()) {
            part.x = -sin(angle)
            part.yRot = if (i % 2 == 0) angle else -angle
        }
        pose.pushPose()
        pose.mulPose(Axis.YP.rotationDegrees(-90f))
        pose.mulPose(Axis.ZP.rotationDegrees(180f))
        pose.scale(240f, 240f, 240f)
        model.render(pose, buffers.getBuffer(texture), light, OverlayTexture.NO_OVERLAY)
        pose.popPose()
    }
}
