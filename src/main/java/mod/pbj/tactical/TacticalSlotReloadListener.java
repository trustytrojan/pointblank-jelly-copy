package mod.pbj.tactical;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import mod.pbj.PointBlankJelly;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.InventoryMenu;

public class TacticalSlotReloadListener extends SimpleJsonResourceReloadListener {
	private static final Gson GSON = new GsonBuilder().create();

	public TacticalSlotReloadListener() {
		super(GSON, "tactical_slots");
	}

	@Override
	protected void apply(
		Map<ResourceLocation, JsonElement> objectMap, ResourceManager resourceManager, ProfilerFiller profiler) {
		List<Pair<Integer, TacticalSlotDefinition>> loadedSlots = new ArrayList<>();
		Set<String> seenIds = new HashSet<>();

		for (Map.Entry<ResourceLocation, JsonElement> entry : objectMap.entrySet()) {
			ResourceLocation fileId = entry.getKey();
			try {
				JsonObject json = GsonHelper.convertToJsonObject(entry.getValue(), "tactical slot");
				String id = GsonHelper.getAsString(json, "id", fileId.getPath()).toLowerCase(Locale.ROOT);
				if (!seenIds.add(id)) {
					PointBlankJelly.LOGGER.warn("Duplicate tactical slot id '{}' defined in {}", id, fileId);
					continue;
				}

				EquipmentSlot baseSlot = resolveEquipmentSlot(GsonHelper.getAsString(json, "base_slot"));
				ResourceLocation background = resolveBackground(json, baseSlot);
				boolean allowUntagged = GsonHelper.getAsBoolean(json, "allow_untagged", false);
				int order = GsonHelper.getAsInt(json, "order", 0);

				TacticalSlotDefinition.Builder builder =
					TacticalSlotDefinition.builder(id).baseSlot(baseSlot).background(background).allowUntaggedItems(allowUntagged);

				for (String acceptId : readStrings(json, "accepts")) {
					builder.acceptsSlotId(acceptId);
				}

				for (String tag : readStrings(json, "accepted_tags")) {
					builder.acceptsTag(tag);
				}

				TacticalSlotDefinition definition = builder.build();
				loadedSlots.add(Pair.of(order, definition));
			} catch (Exception ex) {
				PointBlankJelly.LOGGER.error("Failed to load tactical slot '{}' : {}", fileId, ex.getMessage());
			}
		}

		List<TacticalSlotDefinition> definitions;
		if (loadedSlots.isEmpty()) {
			definitions = TacticalSlots.defaultDefinitions();
			PointBlankJelly.LOGGER.info("Loaded default tactical slot definitions ({} entries).", definitions.size());
		} else {
			definitions = loadedSlots.stream()
				.sorted(Comparator.<Pair<Integer, TacticalSlotDefinition>>comparingInt(Pair::getFirst)
					.thenComparing(pair -> pair.getSecond().id()))
				.map(Pair::getSecond)
				.collect(Collectors.toCollection(ArrayList::new));
			PointBlankJelly.LOGGER.info("Loaded {} tactical slot definitions from data packs.", definitions.size());
		}

		TacticalSlots.reloadDefinitions(definitions);
	}

	private static EquipmentSlot resolveEquipmentSlot(String raw) {
		String normalized = raw.toLowerCase(Locale.ROOT);
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			if (slot.getName().equals(normalized)) {
				return slot;
			}
		}
		throw new IllegalStateException("Unknown equipment slot: " + raw);
	}

	private static ResourceLocation resolveBackground(JsonObject json, EquipmentSlot slot) {
		if (json.has("background")) {
			String path = GsonHelper.getAsString(json, "background");
			ResourceLocation location = ResourceLocation.tryParse(path);
			if (location != null) {
				return location;
			}
			throw new IllegalStateException("Invalid background resource location: " + path);
		}

		return switch (slot) {
			case HEAD -> InventoryMenu.EMPTY_ARMOR_SLOT_HELMET;
			case CHEST -> InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE;
			case LEGS -> InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS;
			case FEET -> InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS;
			default -> InventoryMenu.EMPTY_ARMOR_SLOT_HELMET;
		};
	}

	private static List<String> readStrings(JsonObject json, String member) {
		if (!json.has(member)) {
			return List.of();
		}
		List<String> values = new ArrayList<>();
		for (JsonElement element : GsonHelper.getAsJsonArray(json, member)) {
			String value = GsonHelper.convertToString(element, member);
			if (!value.isBlank()) {
				values.add(value);
			}
		}
		return values;
	}
}
