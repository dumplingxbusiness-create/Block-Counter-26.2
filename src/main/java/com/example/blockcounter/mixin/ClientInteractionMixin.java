package com.example.blockcounter.mixin;

import com.example.blockcounter.Tracker;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerInteractionManager.class)
public class ClientInteractionMixin {
    @Unique private BlockPos blockcounter$pos;
    @Unique private BlockState blockcounter$before;
    @Unique private BlockItem blockcounter$item;

    @Inject(method = "interactBlock", at = @At("HEAD"))
    private void blockcounter$head(ClientPlayerEntity player, Hand hand, BlockHitResult hit,
                                   CallbackInfoReturnable<ActionResult> cir) {
        blockcounter$item = null;
        var world = MinecraftClient.getInstance().world;
        if (world == null) return;
        ItemStack stack = player.getStackInHand(hand);
        if (stack.getItem() instanceof BlockItem bi) {
            ItemPlacementContext ctx = new ItemPlacementContext(player, hand, stack, hit);
            blockcounter$pos = ctx.getBlockPos();
            blockcounter$before = world.getBlockState(blockcounter$pos);
            blockcounter$item = bi;
        }
    }

    @Inject(method = "interactBlock", at = @At("RETURN"))
    private void blockcounter$return(ClientPlayerEntity player, Hand hand, BlockHitResult hit,
                                     CallbackInfoReturnable<ActionResult> cir) {
        var world = MinecraftClient.getInstance().world;
        if (world == null || blockcounter$item == null || !cir.getReturnValue().isAccepted()) return;
        BlockState after = world.getBlockState(blockcounter$pos);
        if (after.isOf(blockcounter$item.getBlock()) && after != blockcounter$before) {
            Tracker.onPlaced(Registries.BLOCK.getId(blockcounter$item.getBlock()).toString());
        }
        blockcounter$item = null;
    }
}
