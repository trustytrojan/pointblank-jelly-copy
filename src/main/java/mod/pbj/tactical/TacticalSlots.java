package mod.pbj.tactical;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.InventoryMenu;

/** Registry for tactical slot definitions. */
public final class TacticalSlots {
	private static final List<TacticalSlotDefinition> DEFINITIONS = new ArrayList<>();
	private static final List<TacticalSlotDefinition> DEFAULT_DEFINITIONS = List.of(
		TacticalSlotDefinition.builder("helmet")
			.baseSlot(EquipmentSlot.HEAD)
			.background(InventoryMenu.EMPTY_ARMOR_SLOT_HELMET)
			.allowUntaggedItems(false)
			.build(),
		TacticalSlotDefinition.builder("vest")
			.baseSlot(EquipmentSlot.CHEST)
			.background(InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE)
			.allowUntaggedItems(false)
			.build(),
		TacticalSlotDefinition.builder("rig")
			.baseSlot(EquipmentSlot.CHEST)
			.background(InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE)
			.allowUntaggedItems(false)
			.build(),
		TacticalSlotDefinition.builder("gloves")
			.baseSlot(EquipmentSlot.CHEST)
			.background(InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS)
			.allowUntaggedItems(false)
			.build(),
		TacticalSlotDefinition.builder("boots")
			.baseSlot(EquipmentSlot.FEET)
			.background(InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS)
			.allowUntaggedItems(false)
			.build());

	static {
		reloadDefinitions(defaultDefinitions());
	}

	private TacticalSlots() {}

	public static synchronized void reloadDefinitions(List<TacticalSlotDefinition> definitions) {
		DEFINITIONS.clear();
		DEFINITIONS.addAll(definitions);
		TacticalEquipmentHandler.refreshAllHandlers();
	}

	public static synchronized List<TacticalSlotDefinition> definitions() {
		return List.copyOf(DEFINITIONS);
	}

	public static synchronized TacticalSlotDefinition get(int index) {
		if (index < 0 || index >= DEFINITIONS.size()) {
			return null;
		}
		return DEFINITIONS.get(index);
	}

	public static synchronized Optional<TacticalSlotDefinition> getById(String id) {
		return DEFINITIONS.stream().filter(def -> def.id().equals(id)).findFirst();
	}

	public static synchronized int getSlotCount() {
		return DEFINITIONS.size();
	}

	public static List<TacticalSlotDefinition> defaultDefinitions() {
		return new ArrayList<>(DEFAULT_DEFINITIONS);
	}
}
