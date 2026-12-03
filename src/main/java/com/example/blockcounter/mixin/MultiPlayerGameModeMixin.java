package com.example.blockcounter.mixin;

import com.example.blockcounter.Tracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeMixin {
    @Unique private BlockPos blockcounter$pos;
    @Unique private BlockState blockcounter$before;
    @Unique private BlockItem blockcounter$item;

    @Inject(method = "useItemOn", at = @At("HEAD"))
    private void blockcounter$head(LocalPlayer player, InteractionHand hand, BlockHitResult hit,
                                   CallbackInfoReturnable<InteractionResult> cir) {
        blockcounter$item = null;
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getItem() instanceof BlockItem bi) {
            BlockPlaceContext ctx = new BlockPlaceContext(player, hand, stack, hit);
            blockcounter$pos = ctx.getClickedPos();
            blockcounter$before = level.getBlockState(blockcounter$pos);
            blockcounter$item = bi;
        }
    }

    @Inject(method = "useItemOn", at = @At("RETURN"))
    private void blockcounter$return(LocalPlayer player, InteractionHand hand, BlockHitResult hit,
                                     CallbackInfoReturnable<InteractionResult> cir) {
        var level = Minecraft.getInstance().level;
        if (level == null || blockcounter$item == null || !cir.getReturnValue().consumesAction()) return;
        BlockState after = level.getBlockState(blockcounter$pos);
        if (after.is(blockcounter$item.getBlock()) && after != blockcounter$before) {
            Tracker.onPlaced(BuiltInRegistries.BLOCK.getKey(blockcounter$item.getBlock()).toString());
        }
        blockcounter$item = null;
    }
}
