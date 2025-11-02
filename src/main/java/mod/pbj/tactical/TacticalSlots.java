package mod.pbj.tactical;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.InventoryMenu;

/** Registry for tactical slot definitions. */
public final class TacticalSlots {
	private static final List<TacticalSlotDefinition> DEFINITIONS = new ArrayList<>();

	static {
		register(
			TacticalSlotDefinition.builder("helmet")
				.baseSlot(EquipmentSlot.HEAD)
				.background(InventoryMenu.EMPTY_ARMOR_SLOT_HELMET)
				.allowUntaggedItems(false)
				.uiPosition(128, 12)
				.build());
		register(
			TacticalSlotDefinition.builder("vest")
				.baseSlot(EquipmentSlot.CHEST)
				.background(InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE)
				.allowUntaggedItems(false)
				.uiPosition(82, 72)
				.build());
		register(
			TacticalSlotDefinition.builder("rig")
				.baseSlot(EquipmentSlot.CHEST)
				.background(InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE)
				.allowUntaggedItems(false)
				.uiPosition(190, 72)
				.build());
		register(
			TacticalSlotDefinition.builder("gloves")
				.baseSlot(EquipmentSlot.CHEST)
				.background(InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS)
				.allowUntaggedItems(false)
				.uiPosition(104, 140)
				.build());
		register(
			TacticalSlotDefinition.builder("boots")
				.baseSlot(EquipmentSlot.FEET)
				.background(InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS)
				.allowUntaggedItems(false)
				.uiPosition(168, 140)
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
