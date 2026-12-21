package com.customblockhighlight.render;

import net.minecraft.util.math.BlockPos;

/**
 * 一个待绘制的方块盒子：方块坐标 + ARGB 颜色。纯数据，不含任何版本敏感 API。
 */
public record RenderBox(BlockPos pos, int argb) {
}
