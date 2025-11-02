package mod.pbj.tactical;

import java.util.Set;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * Items that can live inside a tactical equipment slot should implement this interface
 * to describe which logical slot ids/tags they support and which base {@link EquipmentSlot}
 * they render against.
 */
public interface TacticalSlotItem {
	/**
	 * Base {@link EquipmentSlot} the tactical item should render on (head/chest/etc).
	 */
	EquipmentSlot getBaseEquipmentSlot(ItemStack stack);

	/**
	 * Explicit slot ids this item may occupy. These are compared against
	 * {@link TacticalSlotDefinition#acceptedSlotIds()}.
	 */
	Set<String> getTacticalSlotIds(ItemStack stack);

	/**
	 * Arbitrary tags/keywords declared in the item's JSON that can be matched
	 * against {@link TacticalSlotDefinition#acceptedItemTags()}.
	 */
	Set<String> getTacticalSlotTags(ItemStack stack);
}
