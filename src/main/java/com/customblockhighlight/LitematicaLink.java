package com.customblockhighlight;

import java.lang.reflect.Field;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import org.lwjgl.glfw.GLFW;

import fi.dy.masa.litematica.gui.GuiMaterialList;
import fi.dy.masa.malilib.gui.Message.MessageType;
import fi.dy.masa.litematica.materials.MaterialListEntry;
import fi.dy.masa.malilib.gui.widgets.WidgetListBase;
import fi.dy.masa.malilib.gui.widgets.WidgetListEntryBase;

/**
 * 与 Litematica「分析选区 / 材料列表」界面(GuiMaterialList)联动：
 * 左键点方块条目可多选 → 加入/移出 {@link LinkFocus} → 只读档查找这些方块并穿墙高亮、右下角显示坐标。
 *
 * 实现方式：客户端 tick 里轮询鼠标左键按下沿，再用反射读取 GuiListBase.widget 和
 * WidgetListBase.listWidgets（都是 MaLiLib/Litematica 自己的字段名，不会随 MC 映射变化），
 * 命中的条目就是被点击的那一行；不需要 Mixin。
 * 注意：本类引用了 Litematica 的类，只在检测到装了 litematica 时调用，并整体 catch Throwable。
 */
public final class LitematicaLink {
	private static boolean prevDown;
	private static boolean logged;

	private LitematicaLink() {
	}

	public static void poll(Minecraft client) {
		// 联动状态维护（每 tick）：目标列表删除同步 + 投影选区变化（重新选区）自动清理
		if (LinkFocus.active()) {
			LinkFocus.syncWithTargets();
			if (LinkFocus.bindSelection(SelectionSource.litematicaSelectionKey())) {
				if (client.player != null) {
					client.player.displayClientMessage(Component.literal(Lang.t("customblockhighlight.msg.link_selection_changed")), true);
				}
			}
		}
		Screen screen = client.screen;
		if (!(screen instanceof GuiMaterialList gui)) {
			prevDown = false;
			return;
		}
		long window = client.getWindow().handle();
		boolean down = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
		if (!down) {
			prevDown = false;
			return;
		}
		if (prevDown) {
			return;
		}
		prevDown = true;
		try {
			double mx = client.mouseHandler.getScaledXPos(client.getWindow());
			double my = client.mouseHandler.getScaledYPos(client.getWindow());
			Object listObj = getField(gui, "widget");
			if (!(listObj instanceof WidgetListBase<?, ?> list)) {
				return;
			}
			Object widgetsObj = getField(list, "listWidgets");
			if (!(widgetsObj instanceof List<?> widgets)) {
				return;
			}
			for (Object w : widgets) {
				if (!(w instanceof WidgetListEntryBase<?> we)) {
					continue;
				}
				int wx = we.getX();
				int wy = we.getY();
				if (mx < wx || mx >= wx + we.getWidth() || my < wy || my >= wy + we.getHeight()) {
					continue;
				}
				if (we.getEntry() instanceof MaterialListEntry mle) {
					ItemStack stack = mle.getStack();
					if (stack != null && !stack.isEmpty()) {
						Block block = Block.byItem(stack.getItem());
						if (block != Blocks.AIR && block != Blocks.CAVE_AIR && block != Blocks.VOID_AIR) {
							boolean on = LinkFocus.toggle(block);
							String name = LinkFocus.label();
							String msg;
							if (on) {
								msg = Lang.t("customblockhighlight.msg.link_added", LinkFocus.size(), name);
							} else if (LinkFocus.active()) {
								msg = Lang.t("customblockhighlight.msg.link_removed", LinkFocus.size(), name);
							} else {
								msg = Lang.t("customblockhighlight.msg.link_cleared");
							}
							// 画在投影界面最上层：用 MaLiLib 自己的 GUI 消息（GuiBase.render 最后一步绘制）
							gui.addMessage(MessageType.INFO, msg);
							if (client.player != null) {
								client.player.displayClientMessage(Component.literal(msg), true);
							}
						}
					}
				}
				break;
			}
		} catch (Throwable t) {
			if (!logged) {
				logged = true;
				System.out.println("[customblockhighlight] LitematicaLink error: " + t);
			}
		}
	}

	private static Object getField(Object target, String name) throws ReflectiveOperationException {
		for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass()) {
			try {
				Field f = c.getDeclaredField(name);
				f.setAccessible(true);
				return f.get(target);
			} catch (NoSuchFieldException ignored) {
			}
		}
		throw new NoSuchFieldException(name);
	}
}
