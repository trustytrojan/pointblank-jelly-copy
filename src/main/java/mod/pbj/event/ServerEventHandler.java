package mod.pbj.event;

import mod.pbj.registry.CapabilityRegistry;
import mod.pbj.tactical.TacticalEquipmentHandler;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Server-side event handler for tactical equipment functionality.
 * This replaces the old InventoryMixin approach which was incompatible with Minecraft 1.20.1.
 */
@Mod.EventBusSubscriber(modid = "pointblank", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ServerEventHandler {

	/**
	 * Handles dropping tactical equipment items when a player dies.
	 * This replicates the vanilla behavior of dropping inventory items on death.
	 */
	@SubscribeEvent
	public static void onLivingDrops(LivingDropsEvent event) {
		if (!(event.getEntity() instanceof Player player)) {
			return;
		}

		if (player.level().isClientSide) {
			return;
		}

		player.getCapability(CapabilityRegistry.TACTICAL_EQUIPMENT).ifPresent(handler -> {
			// Drop all items from tactical equipment slots
			for (int slot = 0; slot < handler.getSlots(); ++slot) {
				ItemStack stack = handler.getStackInSlot(slot);
				if (!stack.isEmpty()) {
					Containers.dropItemStack(
						player.level(), 
						player.getX(), 
						player.getY(), 
						player.getZ(), 
						stack.copy()
					);
					handler.setStackInSlot(slot, ItemStack.EMPTY);
				}
			}
		});
	}
}
