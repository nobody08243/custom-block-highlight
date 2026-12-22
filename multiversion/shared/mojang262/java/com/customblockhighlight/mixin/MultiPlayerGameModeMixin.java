package com.customblockhighlight.mixin;

import com.customblockhighlight.BlockScanner;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 只观察玩家自己的操作：
 *   - destroyBlock：玩家挖掉方块（成功与否由后续 validateHits 确认方块真的变了才扣记录数）
 *   - useItemOn / useItem：玩家放置/使用物品（把被点方块与相邻新方块位置记为候选）
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
	@Inject(method = "destroyBlock", at = @At("HEAD"))
	private void cbh$onDestroyBlock(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		BlockScanner.onPlayerEdit(pos);
	}

	@Inject(method = "useItemOn", at = @At("HEAD"))
	private void cbh$onUseItemOn(LocalPlayer player, InteractionHand hand, BlockHitResult hit,
			CallbackInfoReturnable<InteractionResult> cir) {
		if (hit != null) {
			BlockScanner.onPlayerEdit(hit.getBlockPos());
			BlockScanner.onPlayerEdit(hit.getBlockPos().relative(hit.getDirection()));
		}
	}

	@Inject(method = "useItem", at = @At("HEAD"))
	private void cbh$onUseItem(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
		Minecraft mc = Minecraft.getInstance();
		if (mc != null && mc.hitResult instanceof BlockHitResult hit) {
			BlockScanner.onPlayerEdit(hit.getBlockPos());
			BlockScanner.onPlayerEdit(hit.getBlockPos().relative(hit.getDirection()));
		}
	}
}
