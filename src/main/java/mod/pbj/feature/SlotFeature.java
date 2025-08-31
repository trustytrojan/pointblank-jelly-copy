package mod.pbj.feature;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import mod.pbj.item.AmmoItem;
import mod.pbj.registry.SoundRegistry;
import mod.pbj.script.Script;
import mod.pbj.util.Conditions;
import mod.pbj.util.JsonUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public class SlotFeature extends ConditionalFeature {
	public int maxWeight = 64;
	public final Predicate<ItemStack> filter;

	public SlotFeature(FeatureProvider owner, Predicate<ConditionContext> predicate, int maxWeight, Predicate<ItemStack> filter) {
		super(owner, predicate);
		this.maxWeight = maxWeight;
		this.filter = filter;
	}

	@Override
	public Component getDescription() {
		return Component.literal("Max Weight: " + maxWeight);
	}

	public static boolean itemStackedOn(ItemStack stack, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
		if(other.isEmpty() && action == ClickAction.SECONDARY) {
			if(!getSlotContents(stack).isEmpty())
				player.playSound(SoundRegistry.ATTACHMENT_REMOVED.get());
			access.set(removeSlotItem(stack));
			return true;
		} else if(!other.isEmpty() && action == ClickAction.SECONDARY) {
			int maxWeight = 0;
			Predicate<ItemStack> combinedFilter = s -> false;
			for (SlotFeature feature : Features.getEnabledFeatures(stack, SlotFeature.class).stream().map(Features.EnabledFeature::feature).map(feature -> (SlotFeature) feature).toList()) {
				maxWeight += feature.maxWeight;
				combinedFilter = combinedFilter.or(feature.filter);
			}
			if(!combinedFilter.test(other)) {
				player.playSound(SoundRegistry.ERROR.get());
				return false;
			}

			if(getComputedWeight(stack) + getItemWeight(other.copyWithCount(1)) >= maxWeight) {
				player.playSound(SoundRegistry.ERROR.get());
			}

			if (maxWeight <= 0) {
				player.playSound(SoundRegistry.ERROR.get());
				return false;
			}

			CompoundTag tag = addSlotContents(stack, other, maxWeight, player);
			stack.getOrCreateTag().put("slot_contents", tag);
			return true;
		}
		return false;
	}

	public static void removeItemAt(ItemStack stack, int i) {
		List<ItemStack> contents = getSlotContents(stack);
		if(i < 0 || i >= contents.size()) {
			return;
		}
		contents.remove(i);
		CompoundTag tag = stack.getOrCreateTag().getCompound("slot_contents");
		tag = tag.copy();
		ListTag items = new ListTag();
		for (ItemStack itemStack : contents) {
			items.add(ItemStack.CODEC.encode(itemStack, NbtOps.INSTANCE, new CompoundTag()).getOrThrow(false, str -> {}));
		}
		tag.put("Items", items);
		stack.getOrCreateTag().put("slot_contents", tag);
	}

	public static void shrinkItemAt(ItemStack stack, int i, int by) {
		List<ItemStack> contents = getSlotContents(stack);
		if(i < 0 || i >= contents.size()) {
			return;
		}
		contents.get(i).shrink(by);
		CompoundTag tag = stack.getOrCreateTag().getCompound("slot_contents");
		tag = tag.copy();
		ListTag items = new ListTag();
		for (ItemStack itemStack : contents) {
			items.add(ItemStack.CODEC.encode(itemStack, NbtOps.INSTANCE, new CompoundTag()).getOrThrow(false, str -> {}));
		}
		tag.put("Items", items);
		stack.getOrCreateTag().put("slot_contents", tag);
	}

	public static int getItemWeight(ItemStack stack) {
		return (int)(((double) stack.getCount() / (double) stack.getMaxStackSize()) * 64D);
	}

	private static ItemStack removeSlotItem(ItemStack stack) {
		List<ItemStack> contents = getSlotContents(stack);
		if(contents.isEmpty()) {
			return ItemStack.EMPTY;
		}
		ItemStack toReturn = contents.remove(contents.size() -1);
		CompoundTag tag = stack.getOrCreateTag().getCompound("slot_contents");
		tag = tag.copy();
		ListTag items = new ListTag();
		for (ItemStack itemStack : contents) {
			items.add(ItemStack.CODEC.encode(itemStack, NbtOps.INSTANCE, new CompoundTag()).getOrThrow(false, str -> {}));
		}
		tag.put("Items", items);
		stack.getOrCreateTag().put("slot_contents", tag);
		return toReturn;
	}

	public static List<ItemStack> getSlotContents(ItemStack stack) {
		CompoundTag tag = stack.getOrCreateTag().getCompound("slot_contents");
		ListTag items = tag.getList("Items", 10);
		List<ItemStack> result = new ArrayList<>();
		for (Tag itemTag : items) {
			if (itemTag instanceof CompoundTag itemCompound) {
				ItemStack itemStack = ItemStack.CODEC.parse(NbtOps.INSTANCE, itemCompound).getOrThrow(false, str -> {});
				if (!itemStack.isEmpty()) {
					result.add(itemStack);
				}
			}
		}
		return result;
	}

	private static CompoundTag addSlotContents(ItemStack stack, ItemStack toAdd, int maxWeight, Player player) {
		CompoundTag tag = stack.getOrCreateTag().getCompound("slot_contents");
		tag = tag.copy();
		ListTag items = tag.getList("Items", 10);
		int currentWeight = getComputedWeight(stack);
		int itemWeight = 0;
		int itemCount = 0;
		while(currentWeight + itemWeight < maxWeight && itemCount < toAdd.getCount()) {
			itemWeight += getItemWeight(toAdd.copyWithCount(1));
			itemCount++;
		}
		ItemStack finalItem = toAdd.copyWithCount(itemCount);
		if(!finalItem.isEmpty()) {
			items.add(ItemStack.CODEC.encode(finalItem, NbtOps.INSTANCE, new CompoundTag()).getOrThrow(false, str -> {}));
			player.playSound(SoundRegistry.ATTACHMENT_ADDED.get());
		}
		toAdd.shrink(itemCount);
		tag.put("Items", items);
		return tag;
	}

	public static int getComputedWeight(ItemStack stack) {
		return getSlotContents(stack).stream().mapToInt(SlotFeature::getItemWeight).sum();
	}

	public static CompoundTag defaultTag() {
		CompoundTag tag = new CompoundTag();
		tag.put("Items", new ListTag());
		return tag;
	}

	@Override
	public @Nullable Script getScript() {
		return null;
	}

	public static class Builder implements FeatureBuilder<Builder, SlotFeature> {
		private int maxWeight;
		private Predicate<ConditionContext> predicate = ctx -> true;
		private Predicate<ItemStack> filter = stack -> true;

		@Override
		public Builder withJsonObject(JsonObject obj) {
			this.maxWeight = JsonUtil.getJsonInt(obj, "maxWeight", 64);
			if(obj.has("condition")) {
				this.predicate = Conditions.fromJson(obj.get("condition").getAsJsonObject());
			}
			if(obj.has("filter")) {
				List<String> filters = obj.getAsJsonArray("filter").asList().stream().map(JsonElement::getAsString).toList();
				this.filter = stack -> false;
				for (String s : filters) {
					if(s.startsWith("#")) {
						String tag = s.substring(1);
						this.filter = this.filter.or(stack -> stack.is(TagKey.create(Registries.ITEM, ResourceLocation.parse(tag))));
					} else if (s.equalsIgnoreCase("AmmoItem")) {
						this.filter = this.filter.or(stack -> stack.getItem() instanceof AmmoItem);
					} else {
						this.filter = this.filter.or(stack -> stack.getItem().builtInRegistryHolder().key().location().toString().equals(s));
					}
				}
			}
			return this;
		}

		@Override
		public SlotFeature build(FeatureProvider featureProvider) {
			return new SlotFeature(featureProvider, this.predicate, this.maxWeight, this.filter);
		}
	}
}
