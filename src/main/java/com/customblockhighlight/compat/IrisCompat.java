package com.customblockhighlight.compat;

import java.lang.reflect.Method;

import net.fabricmc.loader.api.FabricLoader;

/**
 * 光影（Iris / Oculus）检测。
 *
 * Iris 开启 shaderpack 时会把世界渲染重定向到它自己的帧缓冲/管线，本模组直接用自定义 RenderPipeline
 * 提交的 RenderPass 可能被后处理覆盖、或与 Iris 状态冲突。检测到光影启用时改走 HUD 2D 投影绘制
 * （见 hud/ProjectedBoxes），未启用（含未安装 Iris、只装 Sodium）时仍用原 3D 管线。
 *
 * 通过 Iris 官方稳定 API（net.irisshaders.iris.api.v0.IrisApi）反射调用，不产生编译期依赖，
 * 未安装 Iris 时完全不加载相关类。
 */
public final class IrisCompat {
	private static boolean available = FabricLoader.getInstance().isModLoaded("iris")
			|| FabricLoader.getInstance().isModLoaded("oculus");
	private static boolean initTried;
	private static Object apiInstance;
	private static Method isShaderPackInUse;
	private static Method isRenderingShadowPass;

	private IrisCompat() {
	}

	private static void init() {
		if (initTried) {
			return;
		}
		initTried = true;
		try {
			Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
			apiInstance = api.getMethod("getInstance").invoke(null);
			isShaderPackInUse = api.getMethod("isShaderPackInUse");
			isRenderingShadowPass = api.getMethod("isRenderingShadowPass");
			available = apiInstance != null;
		} catch (Throwable t) {
			available = false;
			apiInstance = null;
		}
	}

	/** 当前是否正由 shaderpack 渲染世界。 */
	public static boolean shadersActive() {
		if (!available) {
			return false;
		}
		init();
		if (apiInstance == null) {
			return false;
		}
		try {
			return Boolean.TRUE.equals(isShaderPackInUse.invoke(apiInstance));
		} catch (Throwable t) {
			available = false;
			return false;
		}
	}

	/** 是否正处于光影的阴影贴图渲染阶段（此时不画任何东西）。 */
	public static boolean renderingShadowPass() {
		if (!available) {
			return false;
		}
		init();
		if (apiInstance == null) {
			return false;
		}
		try {
			return Boolean.TRUE.equals(isRenderingShadowPass.invoke(apiInstance));
		} catch (Throwable t) {
			return false;
		}
	}
}
