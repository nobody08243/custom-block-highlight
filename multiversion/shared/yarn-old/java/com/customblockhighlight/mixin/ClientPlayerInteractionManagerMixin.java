package com.customblockhighlight.mixin;

import com.customblockhighlight.BlockScanner;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class ClientPlayerInteractionManagerMixin {
	@Inject(method = "breakBlock", at = @At("HEAD"))
	private void cbh$onBreakBlock(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		BlockScanner.onPlayerEdit(pos);
	}

	@Inject(method = "interactBlock", at = @At("HEAD"))
	private void cbh$onInteractBlock(ClientPlayerEntity player, Hand hand, BlockHitResult hit,
			CallbackInfoReturnable<ActionResult> cir) {
		if (hit != null) {
			BlockScanner.onPlayerEdit(hit.getBlockPos());
			BlockScanner.onPlayerEdit(hit.getBlockPos().offset(hit.getSide()));
		}
	}

	@Inject(method = "interactItem", at = @At("HEAD"))
	private void cbh$onInteractItem(PlayerEntity player, Hand hand, CallbackInfoReturnable<ActionResult> cir) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc != null && mc.crosshairTarget instanceof BlockHitResult hit) {
			BlockScanner.onPlayerEdit(hit.getBlockPos());
			BlockScanner.onPlayerEdit(hit.getBlockPos().offset(hit.getSide()));
		}
	}
}
