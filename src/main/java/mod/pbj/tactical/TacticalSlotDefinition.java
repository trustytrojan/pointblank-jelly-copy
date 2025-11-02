package mod.pbj.tactical;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Describes a tactical slot in the custom equipment UI.
 * Slots are data driven: they know which vanilla EquipmentSlot they render against,
 * which empty background icon to use in the UI, and which logical ids/tags are accepted.
 */
public final class TacticalSlotDefinition {
	private final String id;
	private final EquipmentSlot baseSlot;
	private final ResourceLocation backgroundIcon;
	private final Set<String> acceptedSlotIds;
	private final Set<String> acceptedItemTags;
	private final boolean allowUntaggedItems;
	private final int uiX;
	private final int uiY;

	private TacticalSlotDefinition(
		String id,
		EquipmentSlot baseSlot,
		ResourceLocation backgroundIcon,
		Set<String> acceptedSlotIds,
		Set<String> acceptedItemTags,
		boolean allowUntaggedItems,
		int uiX,
		int uiY) {
		this.id = id;
		this.baseSlot = baseSlot;
		this.backgroundIcon = backgroundIcon;
		this.acceptedSlotIds = Collections.unmodifiableSet(acceptedSlotIds);
		this.acceptedItemTags = Collections.unmodifiableSet(acceptedItemTags);
		this.allowUntaggedItems = allowUntaggedItems;
		this.uiX = uiX;
		this.uiY = uiY;
	}

	public String id() {
		return this.id;
	}

	public EquipmentSlot baseSlot() {
		return this.baseSlot;
	}

	public ResourceLocation backgroundIcon() {
		return this.backgroundIcon;
	}

	public Set<String> acceptedSlotIds() {
		return this.acceptedSlotIds;
	}

	public Set<String> acceptedItemTags() {
		return this.acceptedItemTags;
	}

	public boolean allowUntaggedItems() {
		return this.allowUntaggedItems;
	}

	public int uiX() {
		return this.uiX;
	}

	public int uiY() {
		return this.uiY;
	}

	/**
	 * Returns {@code true} if the supplied stack is valid for this slot.
	 */
	public boolean accepts(ItemStack stack) {
		if (stack.isEmpty()) {
			return true;
		}

		if (!(stack.getItem() instanceof TacticalSlotItem tacticalItem)) {
			return false;
		}

		if (tacticalItem.getBaseEquipmentSlot(stack) != this.baseSlot) {
			return false;
		}

		Set<String> slotIds = tacticalItem.getTacticalSlotIds(stack);
		if (!Collections.disjoint(this.acceptedSlotIds, slotIds)) {
			return true;
		}

		Set<String> itemTags = tacticalItem.getTacticalSlotTags(stack);
		if (!Collections.disjoint(this.acceptedItemTags, itemTags)) {
			return true;
		}

		// Allow using actual item tags via '#namespace:path' entries
		for (String tag : this.acceptedItemTags) {
			if (!tag.startsWith("#")) {
				continue;
			}
			ResourceLocation tagId = ResourceLocation.tryParse(tag.substring(1));
			if (tagId == null) {
				continue;
			}
			TagKey<Item> tagKey = TagKey.create(Registries.ITEM, tagId);
			if (stack.is(tagKey)) {
				return true;
			}
		}

		return this.allowUntaggedItems && slotIds.isEmpty() && itemTags.isEmpty();
	}

	public static Builder builder(String id) {
		return new Builder(id);
	}

	public static final class Builder {
		private final String id;
		private EquipmentSlot baseSlot;
		private ResourceLocation backgroundIcon;
		private final Set<String> acceptedSlotIds = new LinkedHashSet<>();
		private final Set<String> acceptedItemTags = new LinkedHashSet<>();
		private boolean allowUntaggedItems;
		private int uiX;
		private int uiY;
		private boolean hasPosition;

		private Builder(String id) {
			this.id = Objects.requireNonNull(id, "id");
			this.acceptedSlotIds.add(id);
		}

		public Builder baseSlot(EquipmentSlot slot) {
			this.baseSlot = Objects.requireNonNull(slot, "slot");
			return this;
		}

		public Builder background(ResourceLocation backgroundIcon) {
			this.backgroundIcon = Objects.requireNonNull(backgroundIcon, "backgroundIcon");
			return this;
		}

		public Builder acceptsSlotId(String slotId) {
			this.acceptedSlotIds.add(Objects.requireNonNull(slotId, "slotId"));
			return this;
		}

		public Builder acceptsTag(String tag) {
			this.acceptedItemTags.add(Objects.requireNonNull(tag, "tag"));
			return this;
		}

		public Builder allowUntaggedItems(boolean allow) {
			this.allowUntaggedItems = allow;
			return this;
		}

		public Builder uiPosition(int x, int y) {
			this.uiX = x;
			this.uiY = y;
			this.hasPosition = true;
			return this;
		}

		public TacticalSlotDefinition build() {
			if (this.baseSlot == null) {
				throw new IllegalStateException("Tactical slot '" + this.id + "' is missing a base equipment slot.");
			}
			if (this.backgroundIcon == null) {
				throw new IllegalStateException("Tactical slot '" + this.id + "' is missing a background icon.");
			}
			if (!this.hasPosition) {
				throw new IllegalStateException("Tactical slot '" + this.id + "' is missing UI coordinates.");
			}
			return new TacticalSlotDefinition(
				this.id,
				this.baseSlot,
				this.backgroundIcon,
				new LinkedHashSet<>(this.acceptedSlotIds),
				new LinkedHashSet<>(this.acceptedItemTags),
				this.allowUntaggedItems,
				this.uiX,
				this.uiY);
		}
	}
}
