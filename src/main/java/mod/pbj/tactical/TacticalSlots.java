package mod.pbj.tactical;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.InventoryMenu;

/**
 * Central registry for tactical slot definitions. Initially seeded with four vanilla-like
 * slots (head/chest/legs/feet), but additional slots can be registered at runtime.
 */
public final class TacticalSlots {
	private static final List<TacticalSlotDefinition> DEFINITIONS = new ArrayList<>();

	static {
		register(
			TacticalSlotDefinition.builder("head")
				.baseSlot(EquipmentSlot.HEAD)
				.background(InventoryMenu.EMPTY_ARMOR_SLOT_HELMET)
				.allowUntaggedItems(true)
				.build());
		register(
			TacticalSlotDefinition.builder("chest")
				.baseSlot(EquipmentSlot.CHEST)
				.background(InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE)
				.allowUntaggedItems(true)
				.build());
		register(
			TacticalSlotDefinition.builder("legs")
				.baseSlot(EquipmentSlot.LEGS)
				.background(InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS)
				.allowUntaggedItems(true)
				.build());
		register(
			TacticalSlotDefinition.builder("feet")
				.baseSlot(EquipmentSlot.FEET)
				.background(InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS)
				.allowUntaggedItems(true)
				.build());
	}

	private TacticalSlots() {}

	public static TacticalSlotDefinition register(TacticalSlotDefinition definition) {
		DEFINITIONS.add(definition);
		return definition;
	}

	public static List<TacticalSlotDefinition> definitions() {
		return Collections.unmodifiableList(DEFINITIONS);
	}

	public static TacticalSlotDefinition get(int index) {
		if (index < 0 || index >= DEFINITIONS.size()) {
			return null;
		}
		return DEFINITIONS.get(index);
	}

	public static Optional<TacticalSlotDefinition> getById(String id) {
		return DEFINITIONS.stream().filter(def -> def.id().equals(id)).findFirst();
	}

	public static int getSlotCount() {
		return DEFINITIONS.size();
	}
}
