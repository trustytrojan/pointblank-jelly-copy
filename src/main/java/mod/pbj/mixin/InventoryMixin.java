package mod.pbj.mixin;

// FIXME: This mixin is temporarily disabled because the "dropAll" method doesn't exist in Minecraft 1.20.1
// The tactical equipment drop functionality needs to be reimplemented using Forge events:
// - LivingDropsEvent for dropping items on death
// - PlayerEvent.Clone for keeping items on respawn (if needed)

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Inventory.class)
public abstract class InventoryMixin {
	@Shadow @Final public Player player;

	// FIXME: The method "dropAll" doesn't exist in Minecraft 1.20.1
	// This needs to be reimplemented using a different approach (e.g., PlayerEvent.Clone or LivingDropsEvent)
	// Temporarily commented out to prevent crashes
	
	/*
	@Inject(method = "dropAll", at = @At("TAIL"))
	private void pointblank$dropTacticalEquipment(CallbackInfo ci) {
		if (this.player == null || this.player.level().isClientSide) {
			return;
		}

		LazyOptional<TacticalEquipmentHandler> capability =
			this.player.getCapability(CapabilityRegistry.TACTICAL_EQUIPMENT);
		if (!capability.isPresent()) {
			return;
		}

		capability.ifPresent(handler -> {
			// Mirror vanilla death drops for items stored in the tactical capability.
			for (int slot = 0; slot < handler.getSlots(); ++slot) {
				ItemStack stack = handler.getStackInSlot(slot);
				if (!stack.isEmpty()) {
					Containers.dropItemStack(
						this.player.level(), this.player.getX(), this.player.getY(), this.player.getZ(), stack.copy());
					handler.setStackInSlot(slot, ItemStack.EMPTY);
				}
			}
		});
	}
	*/
}
