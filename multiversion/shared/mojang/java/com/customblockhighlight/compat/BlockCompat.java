package com.customblockhighlight.compat;

import java.util.Optional;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * 【移植边界】方块注册表 / 方块状态相关的版本敏感调用全部收口在这里。
 *
 * 移植到新 MC 版本时如果注册表查询或方块属性 API 改名（例如 ResourceLocation ↔ Identifier、
 * getValue / getOptional 变化、WATERLOGGED 属性位置变化），只需要改这一个文件。
 */
public final class BlockCompat {
	private BlockCompat() {
	}

	public static Optional<Block> blockOptional(Identifier id) {
		if (id == null) {
			return Optional.empty();
		}
		try {
			// 1.21.11: BuiltInRegistries.BLOCK.getOptional(Identifier) -> Optional<Block>
			return BuiltInRegistries.BLOCK.getOptional(id);
		} catch (Throwable ignored) {
			return Optional.empty();
		}
	}

	public static Block blockOr(Identifier id, Block fallback) {
		return blockOptional(id).orElse(fallback);
	}

	public static boolean isRealBlock(Identifier id) {
		Block b = blockOptional(id).orElse(null);
		return b != null && b != Blocks.AIR && b != Blocks.CAVE_AIR && b != Blocks.VOID_AIR;
	}

	public static Identifier keyOf(Block block) {
		if (block == null) {
			return Identifier.tryParse("minecraft:air");
		}
		try {
			Identifier id = BuiltInRegistries.BLOCK.getKey(block);
			if (id != null) {
				return id;
			}
		} catch (Throwable ignored) {
		}
		return Identifier.tryParse("minecraft:air");
	}

	/** 方块当前是否处于“已含水”状态（如水下被水填满的台阶/栅栏）。 */
	public static boolean isWaterlogged(BlockState state) {
		try {
			return state != null
					&& state.hasProperty(BlockStateProperties.WATERLOGGED)
					&& Boolean.TRUE.equals(state.getValue(BlockStateProperties.WATERLOGGED));
		} catch (Throwable ignored) {
			return false;
		}
	}

	/** 方块爆炸抗性（“添加防爆”按钮用）。 */
	public static float explosionResistance(Block block) {
		try {
			return block == null ? 0.0f : block.getExplosionResistance();
		} catch (Throwable ignored) {
			return 0.0f;
		}
	}

	/** 方块对应的物品形态；没有物品形态（如屏障、火）时返回 Items.AIR。 */
	public static Item itemOf(Block block) {
		try {
			Item item = block == null ? null : block.asItem();
			return item == null ? Items.AIR : item;
		} catch (Throwable ignored) {
			return Items.AIR;
		}
	}

	/** 方块显示名称（搜索框用）。 */
	public static String displayName(Block block) {
		try {
			return block == null ? "" : block.getName().getString();
		} catch (Throwable ignored) {
			return "";
		}
	}
}
