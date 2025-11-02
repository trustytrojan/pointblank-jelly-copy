package mod.pbj.inventory;

import java.util.Collections;
import java.util.List;
import mod.pbj.registry.MenuRegistry;
import mod.pbj.tactical.TacticalEquipmentHandler;
import mod.pbj.tactical.TacticalEquipmentHelper;
import mod.pbj.tactical.TacticalSlotDefinition;
import mod.pbj.tactical.TacticalSlots;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class TacticalEquipmentContainerMenu extends AbstractContainerMenu {
	private final TacticalEquipmentHandler equipmentHandler;
	private final List<TacticalSlotDefinition> slotDefinitions;

	public TacticalEquipmentContainerMenu(int containerId, Inventory playerInventory) {
		this(containerId, playerInventory, TacticalEquipmentHelper.getHandler(playerInventory.player));
	}

	public TacticalEquipmentContainerMenu(
		int containerId, Inventory playerInventory, TacticalEquipmentHandler handler) {
		super(MenuRegistry.TACTICAL_EQUIPMENT.get(), containerId);
		this.slotDefinitions = TacticalSlots.definitions();
		this.equipmentHandler = handler != null ? handler : new TacticalEquipmentHandler(playerInventory.player);

		for (int i = 0; i < this.slotDefinitions.size(); ++i) {
			TacticalSlotDefinition definition = this.slotDefinitions.get(i);
			this.addSlot(
				new TacticalEquipmentSlot(this.equipmentHandler, i, definition.uiX(), definition.uiY(), definition));
		}

		// Player inventory (3 rows of 9 slots)
		int inventoryStartX = 43;
		int inventoryStartY = 170;
		for (int row = 0; row < 3; ++row) {
			for (int col = 0; col < 9; ++col) {
				this.addSlot(
					new Slot(playerInventory, col + row * 9 + 9, inventoryStartX + col * 18, inventoryStartY + row * 18));
			}
		}

		// Hotbar
		int hotbarY = inventoryStartY + 58;
		for (int hotbarSlot = 0; hotbarSlot < 9; ++hotbarSlot) {
			this.addSlot(new Slot(playerInventory, hotbarSlot, inventoryStartX + hotbarSlot * 18, hotbarY));
		}
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		ItemStack originalStack = ItemStack.EMPTY;
		Slot slot = this.slots.get(slotIndex);
		if (slot != null && slot.hasItem()) {
			ItemStack stack = slot.getItem();
			originalStack = stack.copy();
			int customSlotCount = this.slotDefinitions.size();
			if (slotIndex < customSlotCount) {
				if (!this.moveItemStackTo(stack, customSlotCount, this.slots.size(), true)) {
					return ItemStack.EMPTY;
				}
			} else {
				if (!this.moveItemStackTo(stack, 0, customSlotCount, false)) {
					return ItemStack.EMPTY;
				}
			}

			if (stack.isEmpty()) {
				slot.set(ItemStack.EMPTY);
			} else {
				slot.setChanged();
			}
		}
		return originalStack;
	}

	public TacticalEquipmentHandler getEquipmentHandler() {
		return this.equipmentHandler;
	}

	public List<TacticalSlotDefinition> getSlotDefinitions() {
		return Collections.unmodifiableList(this.slotDefinitions);
	}
}
