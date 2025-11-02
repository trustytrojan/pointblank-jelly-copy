package mod.pbj.inventory;

import mod.pbj.tactical.TacticalEquipmentHelper;
import mod.pbj.tactical.TacticalSlotDefinition;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;

public class TacticalEquipmentSlot extends SlotItemHandler {
	private final TacticalSlotDefinition definition;

	public TacticalEquipmentSlot(IItemHandler handler, int index, int x, int y, TacticalSlotDefinition definition) {
		super(handler, index, x, y);
		this.definition = definition;
		this.setBackground(InventoryMenu.BLOCK_ATLAS, definition.backgroundIcon());
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	@Override
	public boolean mayPlace(ItemStack stack) {
		return super.mayPlace(stack) && TacticalEquipmentHelper.isValidForSlot(stack, this.getSlotIndex());
	}

	public EquipmentSlot getSlotType() {
		return this.definition.baseSlot();
	}

	public TacticalSlotDefinition getDefinition() {
		return this.definition;
	}
}
