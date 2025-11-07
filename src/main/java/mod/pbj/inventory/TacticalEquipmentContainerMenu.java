package mod.pbj.inventory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import mod.pbj.registry.MenuRegistry;
import mod.pbj.tactical.TacticalEquipmentHandler;
import mod.pbj.tactical.TacticalEquipmentHelper;
import mod.pbj.tactical.TacticalSlotDefinition;
import mod.pbj.tactical.TacticalSlots;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public class TacticalEquipmentContainerMenu extends AbstractContainerMenu {
	public static final int SIDEBAR_WIDTH = 32;
	public static final int PLAYER_INVENTORY_X = SIDEBAR_WIDTH + 8;
	public static final int PLAYER_INVENTORY_Y = 84;
	public static final int PLAYER_HOTBAR_Y = PLAYER_INVENTORY_Y + 58;
	private static final int ARMOR_BASE_X = SIDEBAR_WIDTH + 8;
	private static final int ARMOR_BASE_Y = 8;
	private static final int ARMOR_SPACING = 18;
	private static final int OFFHAND_X = SIDEBAR_WIDTH + 77;
	private static final int OFFHAND_Y = 62;
	private static final int OFFSCREEN_COORDINATE = -10000;
	private static final EquipmentSlot[] ARMOR_ORDER = new EquipmentSlot[] {
		EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
	};

	private final TacticalEquipmentHandler equipmentHandler;
	private final List<TacticalSlotDefinition> slotDefinitions;
	private final List<TacticalEquipmentSlot> tacticalSlots;
	private final EnumMap<EquipmentSlot, Integer> armorSlotLookup;
	private final int tacticalSlotCount;
	private final int armorSlotStart;
	private final int armorSlotEnd;
	private final int offhandSlotIndex;
	private final int playerInventoryStart;
	private final int hotbarStart;
	private final CraftingContainer craftSlots;
	private final ResultContainer resultSlots;
	private final Player player;

	public TacticalEquipmentContainerMenu(int containerId, Inventory playerInventory) {
		this(containerId, playerInventory, TacticalEquipmentHelper.getHandler(playerInventory.player));
	}

	public TacticalEquipmentContainerMenu(
		int containerId, Inventory playerInventory, TacticalEquipmentHandler handler) {
		super(MenuRegistry.TACTICAL_EQUIPMENT.get(), containerId);
		this.player = playerInventory.player;
		this.slotDefinitions = TacticalSlots.definitions();
		this.equipmentHandler = handler != null ? handler : new TacticalEquipmentHandler(playerInventory.player);
		this.tacticalSlots = new ArrayList<>(this.slotDefinitions.size());
		this.armorSlotLookup = new EnumMap<>(EquipmentSlot.class);
		this.craftSlots = new TransientCraftingContainer(this, 2, 2);
		this.resultSlots = new ResultContainer();

		for (int i = 0; i < this.slotDefinitions.size(); ++i) {
			TacticalSlotDefinition definition = this.slotDefinitions.get(i);
			TacticalEquipmentSlot slot =
				new TacticalEquipmentSlot(this.equipmentHandler, i, OFFSCREEN_COORDINATE, OFFSCREEN_COORDINATE, definition);
			this.tacticalSlots.add(slot);
			this.addSlot(slot);
		}
		this.tacticalSlotCount = this.tacticalSlots.size();

		this.armorSlotStart = this.slots.size();
		for (int index = 0; index < ARMOR_ORDER.length; ++index) {
			EquipmentSlot slotType = ARMOR_ORDER[index];
			int playerIndex = 39 - index;
			ArmorSlot armorSlot =
				new ArmorSlot(playerInventory, playerIndex, ARMOR_BASE_X, ARMOR_BASE_Y + index * ARMOR_SPACING, slotType);
			this.armorSlotLookup.put(slotType, this.addSlot(armorSlot).index);
		}
		this.armorSlotEnd = this.slots.size();

		this.offhandSlotIndex = this.addSlot(new Slot(playerInventory, 40, OFFHAND_X, OFFHAND_Y)).index;

		// Crafting grid (2x2)
		int craftBaseX = SIDEBAR_WIDTH + 98;
		int craftBaseY = 18;
		this.addSlot(new ResultSlot(playerInventory.player, this.craftSlots, this.resultSlots, 0, craftBaseX + 56, craftBaseY + 10));
		for (int row = 0; row < 2; ++row) {
			for (int col = 0; col < 2; ++col) {
				this.addSlot(new Slot(this.craftSlots, col + row * 2, craftBaseX + col * 18, craftBaseY + row * 18));
			}
		}

		// Player inventory (3 rows of 9 slots)
		int inventoryStartX = PLAYER_INVENTORY_X;
		int inventoryStartY = PLAYER_INVENTORY_Y;
		this.playerInventoryStart = this.slots.size();
		for (int row = 0; row < 3; ++row) {
			for (int col = 0; col < 9; ++col) {
				this.addSlot(
					new Slot(playerInventory, col + row * 9 + 9, inventoryStartX + col * 18, inventoryStartY + row * 18));
			}
		}

		// Hotbar
		int hotbarY = PLAYER_HOTBAR_Y;
		this.hotbarStart = this.slots.size();
		for (int hotbarSlot = 0; hotbarSlot < 9; ++hotbarSlot) {
			this.addSlot(new Slot(playerInventory, hotbarSlot, inventoryStartX + hotbarSlot * 18, hotbarY));
		}
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}

	@Override
	public void slotsChanged(Container container) {
		if (container == this.craftSlots) {
			this.slotChangedCraftingGrid();
		}
	}

	private void slotChangedCraftingGrid() {
		if (!this.player.level().isClientSide) {
			ItemStack result = ItemStack.EMPTY;
			var optional = this.player.level().getServer().getRecipeManager()
				.getRecipeFor(RecipeType.CRAFTING, this.craftSlots, this.player.level());
			if (optional.isPresent()) {
				result = optional.get().assemble(this.craftSlots, this.player.level().registryAccess());
			}
			this.resultSlots.setItem(0, result);
		}
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		this.clearContainer(player, this.craftSlots);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slotIndex) {
		ItemStack originalStack = ItemStack.EMPTY;
		Slot slot = this.slots.get(slotIndex);
		if (slot != null && slot.hasItem()) {
			ItemStack stack = slot.getItem();
			originalStack = stack.copy();

			if (slotIndex < this.tacticalSlotCount) {
				if (!this.moveItemStackTo(stack, this.playerInventoryStart, this.slots.size(), true)) {
					return ItemStack.EMPTY;
				}
			} else if (slotIndex >= this.armorSlotStart && slotIndex < this.armorSlotEnd) {
				if (!this.moveItemStackTo(stack, this.playerInventoryStart, this.slots.size(), true)) {
					return ItemStack.EMPTY;
				}
			} else if (slotIndex == this.offhandSlotIndex) {
				if (!this.moveItemStackTo(stack, this.playerInventoryStart, this.slots.size(), true)) {
					return ItemStack.EMPTY;
				}
			} else if (slotIndex >= this.playerInventoryStart) {
				if (!this.tryMoveToEquipmentSlots(stack)) {
					if (!this.moveItemStackTo(stack, 0, this.tacticalSlotCount, false)) {
						if (slotIndex < this.hotbarStart) {
							if (!this.moveItemStackTo(stack, this.hotbarStart, this.slots.size(), false)) {
								return ItemStack.EMPTY;
							}
						} else if (!this.moveItemStackTo(stack, this.playerInventoryStart, this.hotbarStart, false)) {
							return ItemStack.EMPTY;
						}
					}
				}
			} else if (!this.moveItemStackTo(stack, this.playerInventoryStart, this.slots.size(), false)) {
				return ItemStack.EMPTY;
			}

			if (stack.isEmpty()) {
				slot.set(ItemStack.EMPTY);
			} else {
				slot.setChanged();
			}

			slot.onTake(player, stack);
		}
		return originalStack;
	}

	private boolean tryMoveToEquipmentSlots(ItemStack stack) {
		if (!stack.isEmpty()) {
			EquipmentSlot slotType = LivingEntity.getEquipmentSlotForItem(stack);
			Integer armorIndex = this.armorSlotLookup.get(slotType);
			if (armorIndex != null) {
				if (this.moveItemStackTo(stack, armorIndex, armorIndex + 1, false)) {
					return true;
				}
			}
			if (slotType == EquipmentSlot.OFFHAND || (slotType == EquipmentSlot.MAINHAND && stack.is(Items.SHIELD))) {
				if (this.moveItemStackTo(stack, this.offhandSlotIndex, this.offhandSlotIndex + 1, false)) {
					return true;
				}
			}
		}
		return false;
	}

	public TacticalEquipmentHandler getEquipmentHandler() {
		return this.equipmentHandler;
	}

	public List<TacticalSlotDefinition> getSlotDefinitions() {
		return Collections.unmodifiableList(this.slotDefinitions);
	}

	public List<TacticalEquipmentSlot> getTacticalSlots() {
		return Collections.unmodifiableList(this.tacticalSlots);
	}

	private static class ArmorSlot extends Slot {
		private final EquipmentSlot slotType;

		ArmorSlot(Inventory inventory, int index, int x, int y, EquipmentSlot slotType) {
			super(inventory, index, x, y);
			this.slotType = slotType;
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return !stack.isEmpty() && this.slotType == LivingEntity.getEquipmentSlotForItem(stack);
		}

		@Override
		public boolean mayPickup(Player player) {
			ItemStack stack = this.getItem();
			return stack.isEmpty() || player.isCreative() || !EnchantmentHelper.hasBindingCurse(stack);
		}
	}
}
