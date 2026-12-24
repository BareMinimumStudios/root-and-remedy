package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.station.DryingRack
import com.bareminimumstudios.rootandremedy.station.BrewingCauldron
import com.bareminimumstudios.rootandremedy.station.Alembic
import com.bareminimumstudios.rootandremedy.station.WoodenHive
import com.bareminimumstudios.rootandremedy.station.Mortar
import com.bareminimumstudios.rootandremedy.station.Serving
import com.bareminimumstudios.rootandremedy.station.TeaKettle
import com.bareminimumstudios.rootandremedy.station.RemedyDisplay
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.resources.Identifier
import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.Items
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart
import net.minecraft.util.RandomSource
import net.minecraft.client.renderer.Sheets
import net.minecraft.world.level.block.state.BlockState
import org.joml.Matrix4f
import net.minecraft.util.LightCoordsUtil
import net.minecraft.util.FormattedCharSequence
import net.minecraft.client.gui.Font
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import net.minecraft.client.renderer.item.ItemStackRenderState
import net.minecraft.client.Minecraft
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.phys.Vec3

interface StationBuffers {
    fun defer(pose: PoseStack, draw: (PoseStack, SubmitNodeCollector) -> Unit)

    fun part(id: Identifier, pose: PoseStack, light: Int, overlay: Int, centered: Boolean = false) {
        val stack = ItemStack(Items.STICK)
        stack.set(DataComponents.ITEM_MODEL, id)
        pose.pushPose()
        if (!centered) pose.translate(0.5, 0.5, 0.5)
        item(stack, ItemDisplayContext.NONE, light, overlay, pose)
        pose.popPose()
    }

    fun block(state: BlockState, pose: PoseStack, light: Int, overlay: Int) {
        val parts = mutableListOf<BlockStateModelPart>()
        Minecraft.getInstance().modelManager.blockStateModelSet.get(state).collectParts(RandomSource.create(42L), parts)
        defer(pose) { transform, collector ->
            collector.submitBlockModel(transform, Sheets.cutoutBlockItemSheet(), parts, intArrayOf(), light, overlay, 0)
        }
    }

    fun item(stack: ItemStack, context: ItemDisplayContext, light: Int, overlay: Int, pose: PoseStack) {
        val game = Minecraft.getInstance()
        val item = ItemStackRenderState()
        game.itemModelResolver.updateForTopItem(item, stack, context, game.level, null, 0)
        defer(pose) { transform, collector -> item.submit(transform, collector, light, overlay, 0) }
    }

    fun text(pose: PoseStack, x: Float, y: Float, text: FormattedCharSequence, color: Int) {
        defer(pose) { transform, collector ->
            collector.submitText(transform, x, y, text, false, Font.DisplayMode.NORMAL,
                LightCoordsUtil.FULL_BRIGHT, color, 0, 0)
        }
    }

    fun getBuffer(type: RenderType): VertexConsumer
}

class StationState : BlockEntityRenderState(), StationBuffers {
    internal val draws = mutableListOf<(PoseStack, SubmitNodeCollector) -> Unit>()
    override fun defer(pose: PoseStack, draw: (PoseStack, SubmitNodeCollector) -> Unit) {
        val local = Matrix4f(pose.last().pose())
        draws.add { transform, collector ->
            transform.pushPose()
            transform.mulPose(local)
            draw(transform, collector)
            transform.popPose()
        }
    }

    internal val batches = linkedMapOf<RenderType, StationVertices>()
    override fun getBuffer(type: RenderType): VertexConsumer = batches.getOrPut(type, ::StationVertices)
}

abstract class StationRenderer<T : BlockEntity> : BlockEntityRenderer<T, StationState> {
    override fun createRenderState() = StationState()

    override fun extractRenderState(
        entity: T, state: StationState, partial: Float, camera: Vec3,
        breaking: ModelFeatureRenderer.CrumblingOverlay?
    ) {
        super.extractRenderState(entity, state, partial, camera, breaking)
        state.batches.clear()
        state.draws.clear()
        render(entity, partial, PoseStack(), state, state.lightCoords, OverlayTexture.NO_OVERLAY)
    }

    protected abstract fun render(
        entity: T, partial: Float, pose: PoseStack, buffers: StationBuffers, light: Int, overlay: Int
    )

    override fun submit(state: StationState, pose: PoseStack, collector: SubmitNodeCollector, camera: CameraRenderState) {
        state.draws.forEach { it(pose, collector) }
        for ((type, vertices) in state.batches) collector.submitCustomGeometry(pose, type, vertices)
    }
}

// Capture block-local geometry during extraction. Submission never reads live world state.
internal class StationVertices : VertexConsumer, SubmitNodeCollector.CustomGeometryRenderer {
    private var data = IntArray(64 * STRIDE)
    private var index = -STRIDE

    override fun addVertex(x: Float, y: Float, z: Float) = apply {
        index += STRIDE
        if (index == data.size) data = data.copyOf(data.size * 2)
        data[index] = x.toRawBits()
        data[index + 1] = y.toRawBits()
        data[index + 2] = z.toRawBits()
        data[index + 3] = -1
        data[index + 6] = OverlayTexture.NO_OVERLAY
    }

    override fun setColor(color: Int) = apply { data[index + 3] = color }
    override fun setColor(r: Int, g: Int, b: Int, a: Int) =
        setColor((a shl 24) or (r shl 16) or (g shl 8) or b)

    override fun setUv(u: Float, v: Float) = apply {
        data[index + 4] = u.toRawBits()
        data[index + 5] = v.toRawBits()
    }

    override fun setUv1(u: Int, v: Int) = apply { data[index + 6] = (u and 65535) or (v shl 16) }
    override fun setUv2(u: Int, v: Int) = apply { data[index + 7] = (u and 65535) or (v shl 16) }
    override fun setNormal(x: Float, y: Float, z: Float) = apply {
        data[index + 8] = x.toRawBits()
        data[index + 9] = y.toRawBits()
        data[index + 10] = z.toRawBits()
    }

    override fun setUv3(u: Float, v: Float) = apply {
        data[index + 11] = u.toRawBits()
        data[index + 12] = v.toRawBits()
    }
    override fun setLineWidth(width: Float) = apply { data[index + 13] = width.toRawBits() }

    override fun render(pose: PoseStack.Pose, output: VertexConsumer) {
        fun f(i: Int) = Float.fromBits(data[i])
        for (i in 0..index step STRIDE) {
            output.addVertex(pose, f(i), f(i + 1), f(i + 2)).setColor(data[i + 3])
                .setUv(f(i + 4), f(i + 5)).setOverlay(data[i + 6]).setLight(data[i + 7])
                .setNormal(pose, f(i + 8), f(i + 9), f(i + 10))
            if (data[i + 11] != 0 || data[i + 12] != 0) output.setUv3(f(i + 11), f(i + 12))
            if (data[i + 13] != 0) output.setLineWidth(f(i + 13))
        }
    }

    private companion object { const val STRIDE = 14 }
}

internal val stationRenderers: Map<String, BlockEntityRendererProvider<*, *>> = mapOf(
    "remedy_display" to BlockEntityRendererProvider<RemedyDisplay, StationState> { RemedyDisplayRenderer() },
    "tea_kettle" to BlockEntityRendererProvider<TeaKettle, StationState> { KettleRenderer() },
    "serving" to BlockEntityRendererProvider<Serving, StationState> { ServingRenderer() },
    "mortar_and_pestle" to BlockEntityRendererProvider<Mortar, StationState> { MortarRenderer() },
    "wooden_hive" to BlockEntityRendererProvider<WoodenHive, StationState> { HiveRenderer() },
    "alembic" to BlockEntityRendererProvider<Alembic, StationState> { AlembicRenderer() },
    "brewing_cauldron" to BlockEntityRendererProvider<BrewingCauldron, StationState> { CauldronRenderer() },
    "drying_rack" to BlockEntityRendererProvider<DryingRack, StationState> { RackRenderer() },
)
