package mod.pbj.tactical;

import java.util.Arrays;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;

public class TacticalEquipmentHandler extends ItemStackHandler {
	private final Player owner;
	private final ItemStack[] cachedStacks;
	private boolean suppressUpdates;

	public TacticalEquipmentHandler(Player owner) {
		super(TacticalSlots.getSlotCount());
		this.owner = owner;
		this.cachedStacks = new ItemStack[this.getSlots()];
		Arrays.fill(this.cachedStacks, ItemStack.EMPTY);
	}

	public Player getOwner() {
		return this.owner;
	}

	public EquipmentSlot getEquipmentSlot(int index) {
		return TacticalEquipmentHelper.toEquipmentSlot(index);
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack) {
		return TacticalEquipmentHelper.isValidForSlot(stack, slot);
	}

	@Override
	public int getSlotLimit(int slot) {
		return 1;
	}

	@Override
	protected void onContentsChanged(int slot) {
		if (this.suppressUpdates) {
			return;
		}

		ItemStack previous = this.cachedStacks[slot];
		ItemStack current = this.getStackInSlot(slot);
		if (!ItemStack.isSameItemSameTags(previous, current)) {
			TacticalEquipmentHelper.handleEquipmentChange(this.owner, slot, previous.copy(), current.copy());
			this.cachedStacks[slot] = current.copy();
		}

		if (this.owner instanceof ServerPlayer serverPlayer && !this.owner.level().isClientSide) {
			TacticalEquipmentHelper.sync(serverPlayer, this);
		}
	}

	@Override
	public CompoundTag serializeNBT() {
		return super.serializeNBT();
	}

	@Override
	public void deserializeNBT(CompoundTag nbt) {
		ItemStack[] previousStacks = new ItemStack[this.getSlots()];
		for (int i = 0; i < this.getSlots(); ++i) {
			previousStacks[i] = this.getStackInSlot(i).copy();
		}

		this.suppressUpdates = true;
		super.deserializeNBT(nbt);
		this.suppressUpdates = false;

		for (int i = 0; i < this.getSlots(); ++i) {
			ItemStack current = this.getStackInSlot(i).copy();
			TacticalEquipmentHelper.handleEquipmentChange(this.owner, i, previousStacks[i], current);
			this.cachedStacks[i] = current.copy();
		}
	}
}
