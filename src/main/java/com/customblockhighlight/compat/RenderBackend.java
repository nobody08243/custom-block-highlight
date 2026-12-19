package com.customblockhighlight.compat;

import java.util.List;

import com.customblockhighlight.render.RenderBox;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;

/**
 * 【移植边界】穿墙渲染后端接口。
 *
 * 主逻辑（render/ThroughWallRenderer）只负责收集要画的方块盒子；
 * 真正的 GPU 管线、缓冲区、绘制调用都在实现类 {@link VanillaRenderBackend} 里。
 * 以后 MC 改渲染管线时，只需要换一个实现，界面/扫描/配置全都不用动。
 */
public interface RenderBackend {
	/**
	 * @param context Fabric 的世界渲染上下文（矩阵、相机、顶点消费者等）
	 * @param boxes   要画的方块（世界方块坐标 + ARGB 颜色）
	 */
	void render(WorldRenderContext context, List<RenderBox> boxes);
}
