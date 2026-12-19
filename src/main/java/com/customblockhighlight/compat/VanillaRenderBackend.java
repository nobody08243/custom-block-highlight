package com.customblockhighlight.compat;

import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import com.customblockhighlight.Reference;
import com.customblockhighlight.render.RenderBox;

/**
 * 【移植边界】Minecraft 1.21.11（blaze3d 新管线）的穿墙渲染实现。
 *
 * 这是全模组最可能随 MC 版本变化的部分：
 *   - RenderPipelines.register / RenderPipeline.builder / DepthTestFunction
 *   - BufferBuilder.addVertex(pose, x, y, z).setColor(...)
 *   - MeshData / VertexFormat.uploadImmediateVertexBuffer / RenderSystem.getSequentialBuffer
 *   - RenderPass / RenderSystem.getDynamicUniforms
 *   - WorldRenderContext.matrices() / worldState().cameraRenderState.pos
 * 换版本时先看这里是否还是这一套“自建 pipeline + 上传顶点 + RenderPass”写法；
 * 1.21.11 的 RenderType.draw(MeshData) 就是标准参考实现。
 *
 * 设计要点（1.21.11 上踩过的坑，保留）：
 *   - 1.21.11 里 BufferBuilder.build() 产出的 QUADS MeshData 没有索引缓冲（indexBuffer() == null），
 *     直接传进 uploadImmediateIndexBuffer 会 NPE 崩游戏；必须用 RenderSystem.getSequentialBuffer(mode)。
 *     顶点缓冲同理走 VertexFormat.uploadImmediateVertexBuffer（内部复用每格式的缓存 buffer）。
 *   - 关闭剔除与深度写入（NO_DEPTH_TEST），贴脸时把盒子略微放大，避免被近裁剪面切掉。
 */
public final class VanillaRenderBackend implements RenderBackend {
	private static final float MIN_ALPHA = 0.35f;

	private static final RenderPipeline PIPELINE = RenderPipelines.register(
			RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
					.withLocation(Identifier.fromNamespaceAndPath(Reference.MOD_ID, "pipeline/xray_box"))
					.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
					.withCull(false)
					.withDepthWrite(false)
					.build()
	);

	private static final ByteBufferBuilder ALLOCATOR = new ByteBufferBuilder(512 * 1024);
	private static final Vector4f COLOR_MODULATOR = new Vector4f(1f, 1f, 1f, 1f);
	private static final Vector3f MODEL_OFFSET = new Vector3f();
	private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();

	private BufferBuilder buffer;

	@Override
	public void render(WorldRenderContext context, List<RenderBox> boxes) {
		if (boxes.isEmpty()) {
			return;
		}

		PoseStack matrices = context.matrices();
		Vec3 camera = context.worldState().cameraRenderState.pos;
		matrices.pushPose();
		matrices.translate(-camera.x, -camera.y, -camera.z);
		Matrix4fc pose = matrices.last().pose();

		if (buffer == null) {
			buffer = new BufferBuilder(ALLOCATOR, PIPELINE.getVertexFormatMode(), PIPELINE.getVertexFormat());
		}
		for (RenderBox box : boxes) {
			BlockPos pos = box.pos();
			int argb = box.argb();
			float a = ((argb >> 24) & 0xFF) / 255f;
			float r = ((argb >> 16) & 0xFF) / 255f;
			float g = ((argb >> 8) & 0xFF) / 255f;
			float b = (argb & 0xFF) / 255f;
			if (a < MIN_ALPHA) {
				a = 0.45f;
			}
			double cx = pos.getX() + 0.5 - camera.x;
			double cy = pos.getY() + 0.5 - camera.y;
			double cz = pos.getZ() + 0.5 - camera.z;
			double distSq = cx * cx + cy * cy + cz * cz;
			float e;
			if (distSq < 2.25) {
				e = 0.08f;
			} else if (distSq < 16.0) {
				e = 0.04f;
			} else {
				e = 0.01f;
			}
			box(pose,
					pos.getX() - e, pos.getY() - e, pos.getZ() - e,
					pos.getX() + 1f + e, pos.getY() + 1f + e, pos.getZ() + 1f + e,
					r, g, b, a);
		}
		matrices.popPose();
		draw(Minecraft.getInstance());
	}

	private void box(Matrix4fc pose, float minX, float minY, float minZ, float maxX, float maxY, float maxZ,
					 float r, float g, float b, float a) {
		// +Z
		buffer.addVertex(pose, minX, minY, maxZ).setColor(r, g, b, a);
		buffer.addVertex(pose, maxX, minY, maxZ).setColor(r, g, b, a);
		buffer.addVertex(pose, maxX, maxY, maxZ).setColor(r, g, b, a);
		buffer.addVertex(pose, minX, maxY, maxZ).setColor(r, g, b, a);
		// -Z
		buffer.addVertex(pose, maxX, minY, minZ).setColor(r, g, b, a);
		buffer.addVertex(pose, minX, minY, minZ).setColor(r, g, b, a);
		buffer.addVertex(pose, minX, maxY, minZ).setColor(r, g, b, a);
		buffer.addVertex(pose, maxX, maxY, minZ).setColor(r, g, b, a);
		// -X
		buffer.addVertex(pose, minX, minY, minZ).setColor(r, g, b, a);
		buffer.addVertex(pose, minX, minY, maxZ).setColor(r, g, b, a);
		buffer.addVertex(pose, minX, maxY, maxZ).setColor(r, g, b, a);
		buffer.addVertex(pose, minX, maxY, minZ).setColor(r, g, b, a);
		// +X
		buffer.addVertex(pose, maxX, minY, maxZ).setColor(r, g, b, a);
		buffer.addVertex(pose, maxX, minY, minZ).setColor(r, g, b, a);
		buffer.addVertex(pose, maxX, maxY, minZ).setColor(r, g, b, a);
		buffer.addVertex(pose, maxX, maxY, maxZ).setColor(r, g, b, a);
		// +Y
		buffer.addVertex(pose, minX, maxY, maxZ).setColor(r, g, b, a);
		buffer.addVertex(pose, maxX, maxY, maxZ).setColor(r, g, b, a);
		buffer.addVertex(pose, maxX, maxY, minZ).setColor(r, g, b, a);
		buffer.addVertex(pose, minX, maxY, minZ).setColor(r, g, b, a);
		// -Y
		buffer.addVertex(pose, minX, minY, minZ).setColor(r, g, b, a);
		buffer.addVertex(pose, maxX, minY, minZ).setColor(r, g, b, a);
		buffer.addVertex(pose, maxX, minY, maxZ).setColor(r, g, b, a);
		buffer.addVertex(pose, minX, minY, maxZ).setColor(r, g, b, a);
	}

	private void draw(Minecraft client) {
		MeshData mesh = buffer.build();
		buffer = null;
		if (mesh == null) {
			return;
		}
		try {
			MeshData.DrawState drawState = mesh.drawState();
			VertexFormat format = drawState.format();

			// 1.21.11 原版做法（见 RenderType.draw）：
			//   - 顶点缓冲用 VertexFormat.uploadImmediateVertexBuffer（内部复用每个顶点格式的缓存 GpuBuffer）
			//   - QUADS 的 MeshData 默认没有索引缓冲（indexBuffer() == null），
			//     必须用 RenderSystem.getSequentialBuffer(mode) 的公共顺序索引缓冲，
			//     别再对 null 调 uploadImmediateIndexBuffer —— 那会直接 NPE 崩游戏。
			GpuBuffer vertices = format.uploadImmediateVertexBuffer(mesh.vertexBuffer());
			GpuBuffer indices;
			VertexFormat.IndexType indexType;
			if (mesh.indexBuffer() == null) {
				RenderSystem.AutoStorageIndexBuffer sequential = RenderSystem.getSequentialBuffer(drawState.mode());
				indices = sequential.getBuffer(drawState.indexCount());
				indexType = sequential.type();
			} else {
				indices = format.uploadImmediateIndexBuffer(mesh.indexBuffer());
				indexType = drawState.indexType();
			}

			GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
					.writeTransform(RenderSystem.getModelViewMatrix(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
			var encoder = RenderSystem.getDevice().createCommandEncoder();
			try (RenderPass pass = encoder.createRenderPass(
					() -> "customblockhighlight",
					client.getMainRenderTarget().getColorTextureView(),
					OptionalInt.empty(),
					client.getMainRenderTarget().getDepthTextureView(),
					OptionalDouble.empty()
			)) {
				pass.setPipeline(PIPELINE);
				RenderSystem.bindDefaultUniforms(pass);
				pass.setUniform("DynamicTransforms", transforms);
				pass.setVertexBuffer(0, vertices);
				pass.setIndexBuffer(indices, indexType);
				pass.drawIndexed(0, 0, drawState.indexCount(), 1);
			}
		} finally {
			mesh.close();
		}
	}
}
