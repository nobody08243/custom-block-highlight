package com.customblockhighlight;

import com.customblockhighlight.compat.BlockCompat;

import fi.dy.masa.malilib.config.ConfigManager;
import fi.dy.masa.malilib.event.InputEventHandler;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.interfaces.IInitializationHandler;
import fi.dy.masa.malilib.registry.Registry;
import fi.dy.masa.malilib.util.data.ModInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public class InitHandler implements IInitializationHandler {
	@Override
	public void registerModHandlers() {
		ConfigManager.getInstance().registerConfigHandler(Reference.MOD_ID, new Configs());
		Registry.CONFIG_SCREEN.registerConfigScreenFactory(
				new ModInfo(Reference.MOD_ID, Reference.MOD_NAME, GuiConfigs::new)
		);
		InputEventHandler.getKeybindManager().registerKeybindProvider(InputHandler.getInstance());

		Configs.Generic.OPEN_GUI.getKeybind().setCallback((action, key) -> {
			GuiBase.openGui(new GuiConfigs());
			return true;
		});

		Configs.Generic.ADD_LOOKING_BLOCK.getKeybind().setCallback((action, key) -> {
			Minecraft client = Minecraft.getInstance();
			if (!(client.hitResult instanceof BlockHitResult hit)
					|| hit.getType() != HitResult.Type.BLOCK
					|| client.level == null) {
				return true;
			}
			Block block = client.level.getBlockState(hit.getBlockPos()).getBlock();
			Identifier id = BlockCompat.keyOf(block);
			if (Targets.contains(id)) {
				// 已在列表：移除目标方块；扫描器下一 tick 会清掉该方块的命中与已记录，不整片重扫
				Targets.remove(id);
				Configs.saveToFile();
				if (client.player != null) {
					client.player.displayClientMessage(Component.literal(Lang.t("customblockhighlight.msg.removed", id)), true);
				}
			} else {
				Targets.add(id);
				Configs.saveToFile();
				BlockScanner.resetProgress();
				if (client.player != null) {
					client.player.displayClientMessage(Component.literal(Lang.t("customblockhighlight.msg.added", id)), true);
				}
			}
			return true;
		});

		Configs.Generic.RESET_SCAN.getKeybind().setCallback((action, key) -> {
			BlockScanner.resetProgress();
			return true;
		});

		Configs.Generic.RANGE_MODE_NEXT.getKeybind().setCallback((action, key) -> {
			Object v = Configs.Generic.RANGE_MODE.getOptionListValue();
			if (v instanceof RangeMode mode) {
				Configs.Generic.RANGE_MODE.setOptionListValue(mode.cycle(true));
				RangeFilter.changed();
			}
			return true;
		});
		Configs.Generic.RANGE_LAYER_UP.getKeybind().setCallback((action, key) -> {
			RangeFilter.adjustLayer(1);
			return true;
		});
		Configs.Generic.RANGE_LAYER_DOWN.getKeybind().setCallback((action, key) -> {
			RangeFilter.adjustLayer(-1);
			return true;
		});
		Configs.Generic.RANGE_SET_HERE.getKeybind().setCallback((action, key) -> {
			RangeFilter.setHere();
			return true;
		});
	}
}
