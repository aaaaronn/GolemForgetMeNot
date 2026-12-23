package com.aarocket.golemforgetmenot.mixin;

import com.aarocket.golemforgetmenot.GolemForgetMeNotConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Iterator;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.Container;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers.TransportItemTarget;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

@Mixin(TransportItemsBetweenContainers.class)
public abstract class TransportItemsBetweenContainersMixin {
	@Shadow
	protected abstract boolean canSeeAnyTargetSide(final TransportItemTarget target, final Level level, final PathfinderMob body, final Vec3 eyePosition);

	@Shadow
	protected abstract AABB getTargetSearchArea(PathfinderMob body);

	@Shadow
	protected abstract int getHorizontalSearchDistance(PathfinderMob body);

	@Shadow
	protected abstract TransportItemTarget isTargetValidToPick(PathfinderMob body, Level level, BlockEntity blockEntity,
			Set<GlobalPos> visitedPositions, Set<GlobalPos> unreachablePositions, AABB searchArea);

	@Inject(method = "getTransportTarget", at = @At("HEAD"), cancellable = true)
	private void preferMatchingChests(ServerLevel level, PathfinderMob body, CallbackInfoReturnable<Optional<TransportItemTarget>> cir) {
		ItemStack held = body.getMainHandItem();
		if (!GolemForgetMeNotConfig.getPrioritizeMatchingChests() || held.isEmpty()) return;

		AABB searchArea = this.getTargetSearchArea(body);
		// Uses no class variables for now so doesn't need shadow
		// getVisitedPositions(body)
		Set<GlobalPos> visited = body.getBrain().getMemory(MemoryModuleType.VISITED_BLOCK_POSITIONS).orElse(Set.of());
		// getUnreachablePositions(body)
		Set<GlobalPos> unreachable = body.getBrain().getMemory(MemoryModuleType.UNREACHABLE_TRANSPORT_BLOCK_POSITIONS).orElse(Set.of());
		TransportItemTarget closestMatching = null;
		TransportItemTarget closestEmpty = null;
		double matchingDistance = Double.POSITIVE_INFINITY;
		double emptyDistance = Double.POSITIVE_INFINITY;

		for (ChunkPos chunkPos : ChunkPos.rangeClosed(ChunkPos.containing(body.blockPosition()), Math.floorDiv(this.getHorizontalSearchDistance(body), 16) + 1).toList()) {
			LevelChunk chunk = level.getChunkSource().getChunkNow(chunkPos.x(), chunkPos.z());
			if (chunk == null) continue;

			for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
				if (!(blockEntity instanceof ChestBlockEntity)) continue;
				double distance = blockEntity.getBlockPos().distToCenterSqr(body.position());
				if (distance >= matchingDistance) continue;

				TransportItemTarget candidate = this.isTargetValidToPick(body, level, blockEntity, visited, unreachable, searchArea);
				if (candidate == null) continue;

				Container inventory = candidate.getBlockEntityContainer(level);
				if (inventory.isEmpty()) {
					if (distance < emptyDistance) {
						closestEmpty = candidate;
						emptyDistance = distance;
					}
					continue;
				}

				boolean hasMatchingItem = false;
				boolean hasSpace = false;
				for (ItemStack stack : inventory) {
					hasMatchingItem |= ItemStack.isSameItem(stack, held);
					hasSpace |= stack.isEmpty() || (ItemStack.isSameItemSameComponents(stack, held)
							&& stack.getCount() < stack.getMaxStackSize());
					if (hasMatchingItem && hasSpace) {
						closestMatching = candidate;
						matchingDistance = distance;
						break;
					}
				}
			}
		}

		cir.setReturnValue(Optional.ofNullable(closestMatching != null ? closestMatching : closestEmpty));
	}

	// Change the limit, basically modify all instances of the constant 10 in the markVisited function to instead check with the modifyVisits function
	@ModifyConstant(
			method = "setVisitedBlockPos(Lnet/minecraft/world/entity/PathfinderMob;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V",
			constant = @Constant(intValue = 10)
	)
	private int modifyVisits(int original) {
		return GolemForgetMeNotConfig.getVisitsUntilCooldown();
	}

	// If configuration asks for it, ignore empty slots during first pass of insertion, focussing on completing existing stacks first
    @ModifyExpressionValue(
        method = "addItemsToContainer(Lnet/minecraft/world/entity/PathfinderMob;Lnet/minecraft/world/Container;)Lnet/minecraft/world/item/ItemStack;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isEmpty()Z", ordinal = 0)
    )
    private static boolean modifyEmptyCheck(boolean original) {
        // Only treat it as empty if we're NOT in complete-stacks mode
        return original && !GolemForgetMeNotConfig.getCompleteStacks();
    }
	
	// If configuration asks for it, only insert in empty slots after trying to complete existing stacks
    @Inject(
        method = "addItemsToContainer(Lnet/minecraft/world/entity/PathfinderMob;Lnet/minecraft/world/Container;)Lnet/minecraft/world/item/ItemStack;",
        at = @At("RETURN"),
        cancellable = true
    )
    private static void addSecondPass(PathfinderMob entity, Container inventory, CallbackInfoReturnable<ItemStack> cir) {
        if (!GolemForgetMeNotConfig.getCompleteStacks()) return;
        ItemStack itemStack = cir.getReturnValue();
        if (itemStack.isEmpty()) return;
        int i = 0;
        for (Iterator<ItemStack> it = inventory.iterator(); it.hasNext(); ++i) {
            ItemStack itemStack2 = it.next();
            if (itemStack2.isEmpty()) {
                inventory.setItem(i, itemStack);
                cir.setReturnValue(ItemStack.EMPTY);
                return;
            }
        }
        // If we reach here, itemStack still not inserted, return it as-is
        cir.setReturnValue(itemStack);
    }


	// Extra height when chest searching
	// Default search is 0.5 vertically, increase for every block you want
	@ModifyConstant(
			method = "isWithinTargetDistance",
			constant = @Constant(doubleValue = 0.5)
	)
	private double modifyWithinTargetDistance(double original) {
		return 0.5  + (GolemForgetMeNotConfig.getHeightReach() - 2);
	}

	// Sometimes higher chests werent being detected, add one more raycast with shifted golem position so in can see higher chests
	@Inject(
			method = "targetIsReachableFromPosition",
			at = @At("RETURN"),
			cancellable = true
	)
	private void targetIsReachableFromPositionOrHigher(Level level, boolean canReachTarget, Vec3 pos, TransportItemTarget target, PathfinderMob body, CallbackInfoReturnable<Boolean> cir) {
		// Vanilla does : return canReachTarget && this.canSeeAnyTargetSide(target, level, body, pos);
		boolean reachable = cir.getReturnValue();
		if (reachable || !canReachTarget || GolemForgetMeNotConfig.getHeightReach() == 2) return;
		// Not found and has extended reach : raycast again from higher position to check if we can see the target from there
		cir.setReturnValue(this.canSeeAnyTargetSide(target, level, body, pos.add(0, 1.5, 0)));
   	}
}
