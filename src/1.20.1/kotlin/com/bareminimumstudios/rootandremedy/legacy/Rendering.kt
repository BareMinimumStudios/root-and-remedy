package com.bareminimumstudios.rootandremedy.legacy

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.renderer.block.model.BakedQuad
import net.minecraft.client.renderer.texture.TextureAtlasSprite

internal fun VertexConsumer.addVertex(p:PoseStack.Pose,x:Float,y:Float,z:Float)=vertex(p.pose(),x,y,z)
internal fun VertexConsumer.setColor(r:Int,g:Int,b:Int,a:Int)=color(r,g,b,a)
internal fun VertexConsumer.setColor(c:Int)=color(c)
internal fun VertexConsumer.setUv(u:Float,v:Float)=uv(u,v)
internal fun VertexConsumer.setLight(light:Int)=uv2(light)
internal fun VertexConsumer.setOverlay(overlay:Int)=overlayCoords(overlay)
internal fun VertexConsumer.setUv1(u:Int,v:Int)=overlayCoords(u,v)
internal fun VertexConsumer.setNormal(p:PoseStack.Pose,x:Float,y:Float,z:Float) {
    normal(p.normal(),x,y,z)
    endVertex()
}

internal fun TextureAtlasSprite.getU(value: Float) = getU(value * 16.0)
internal fun TextureAtlasSprite.getV(value: Float) = getV(value * 16.0)

internal fun VertexConsumer.fadingQuad(pose: PoseStack.Pose, quad: BakedQuad, alpha: Float, light: Int, overlay: Int) {
    val data = quad.vertices
    val normal = quad.direction.normal
    for (index in 0 until 4) {
        val i = index * (data.size / 4)
        vertex(pose.pose(), Float.fromBits(data[i]), Float.fromBits(data[i+1]), Float.fromBits(data[i+2]))
            .color(1f, 1f, 1f, alpha).uv(Float.fromBits(data[i+4]), Float.fromBits(data[i+5]))
            .overlayCoords(overlay).uv2(light)
            .normal(pose.normal(), normal.x.toFloat(), normal.y.toFloat(), normal.z.toFloat()).endVertex()
    }
}
