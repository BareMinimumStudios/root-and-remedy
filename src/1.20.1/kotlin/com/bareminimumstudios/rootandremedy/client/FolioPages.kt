package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.legacy.*
import com.bareminimumstudios.rootandremedy.remedyId
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.renderer.LightTexture
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.FormattedCharSequence
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack

/** Local book coordinates in model pixels, with the origin at each page's top left. */
internal class FolioPages(private val pose: PoseStack, private val buffers: MultiBufferSource) {
    private val game = Minecraft.getInstance()
    private val font = game.font

    fun rect(x: Int, y: Int, w: Int, h: Int, color: Int, depth: Float = 0.2f) {
        val out = buffers.getBuffer(surface)
        fun point(a: Int, b: Int) {
            out.addVertex(pose.last(), a.toFloat(), b.toFloat(), depth)
                .setColor(color or 0xff000000.toInt()).setUv(a / 200f, b / 140f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose.last(), 0f, 0f, 1f)
        }
        point(x,y)
        point(x,y+h)
        point(x+w,y+h)
        point(x+w,y)
    }

    fun paper(left: Boolean) {
        val out = buffers.getBuffer(paperType)
        fun vertex(x: Float, y: Float) {
            val u = if (left) 90f - x else x
            out.addVertex(pose.last(), x, y, 0f).setColor(-1)
                .setUv(u / 160f, y / 160f).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0f, 0f, 1f)
        }
        vertex(0f,0f)
        vertex(0f,120f)
        vertex(90f,120f)
        vertex(90f,0f)
        rect(if (left) 87 else 0,0,3,120,0xe6d5b0)
    }

    fun text(str: String, x: Int, y: Int, color: Int = 0x482916, centered: Boolean = true) {
        pose.pushPose()
        pose.translate(0f,0f,1f)
        font.drawInBatch(str, x.toFloat() - if (centered) font.width(str)/2f else 0f,
            y.toFloat(), color or 0xff000000.toInt(), false, pose.last().pose(), buffers,
            Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT)
        pose.popPose()
    }

    fun line(value: FormattedCharSequence, x: Int, y: Int) {
        pose.pushPose()
        pose.translate(0f,0f,1f)
        font.drawInBatch(value, x - font.width(value)/2f, y.toFloat(), 0xff452913.toInt(),
            false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT)
        pose.popPose()
    }

    fun icon(item: ItemStack, x: Int, y: Int, size: Float = 16f) {
        if (item.isEmpty) return
        pose.pushPose()
        pose.translate(x.toFloat(), y.toFloat(), 2f)
        pose.scale(size, -size, 1.5f)
        game.itemRenderer.renderStatic(item, ItemDisplayContext.GUI, LightTexture.FULL_BRIGHT,
            OverlayTexture.NO_OVERLAY, pose, buffers, game.level, 0)
        pose.popPose()
    }

    companion object {
        private val paperType = RenderType.entityCutoutNoCull(remedyId("textures/entity/recipe_book_paper.png"))
        private val surface = RenderType.entityCutoutNoCull(ResourceLocation("textures/block/white_concrete.png"))
    }
}
