package mod.pbj.mixin;

import mod.pbj.registry.CapabilityRegistry;
import mod.pbj.tactical.TacticalEquipmentHandler;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.LazyOptional;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Inventory.class)
public abstract class InventoryMixin {
	@Shadow @Final public Player player;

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
}
