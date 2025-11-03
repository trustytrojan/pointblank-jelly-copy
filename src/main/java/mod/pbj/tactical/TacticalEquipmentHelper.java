package mod.pbj.tactical;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import mod.pbj.network.ClientBoundTacticalEquipmentSyncPacket;
import mod.pbj.network.Network;
import mod.pbj.registry.CapabilityRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.network.PacketDistributor;

public final class TacticalEquipmentHelper {
	public static final ResourceLocation CAPABILITY_ID =
		ResourceLocation.fromNamespaceAndPath("pointblank", "tactical_equipment");

	private TacticalEquipmentHelper() {}

	public static EquipmentSlot toEquipmentSlot(int slotIndex) {
		TacticalSlotDefinition definition = TacticalSlots.get(slotIndex);
		return definition != null ? definition.baseSlot() : EquipmentSlot.CHEST;
	}

	public static boolean isValidForSlot(ItemStack stack, int slotIndex) {
		TacticalSlotDefinition definition = TacticalSlots.get(slotIndex);
		return definition != null && definition.accepts(stack);
	}

	public static void handleEquipmentChange(Player player, int slotIndex, ItemStack previous, ItemStack current) {
		if (player == null) {
			return;
		}

		if (ItemStack.isSameItemSameTags(previous, current)) {
			return;
		}

		TacticalSlotDefinition definition = TacticalSlots.get(slotIndex);
		if (definition == null) {
			return;
		}

		EquipmentSlot equipmentSlot = definition.baseSlot();
		if (!player.level().isClientSide) {
			if (!previous.isEmpty()) {
				player.getAttributes().removeAttributeModifiers(createTacticalModifiers(previous, equipmentSlot, slotIndex));
			}
			if (!current.isEmpty()) {
				player.getAttributes().addTransientAttributeModifiers(
					createTacticalModifiers(current, equipmentSlot, slotIndex));
			}
			MinecraftForge.EVENT_BUS.post(
				new LivingEquipmentChangeEvent(player, equipmentSlot, previous.copy(), current.copy()));
		}
	}

	@SuppressWarnings("removal")
	public static void tickArmor(Player player, TacticalEquipmentHandler handler) {
		if (player == null || handler == null) {
			return;
		}

		for (int i = 0; i < handler.getSlots(); ++i) {
			ItemStack stack = handler.getStackInSlot(i);
			if (!stack.isEmpty() && stack.getItem() instanceof ArmorItem armorItem) {
				armorItem.onArmorTick(stack, player.level(), player);
			}
		}
	}

	public static void sync(ServerPlayer player, TacticalEquipmentHandler handler) {
		if (player == null || handler == null) {
			return;
		}

		Network.networkChannel.send(
			PacketDistributor.PLAYER.with(() -> player),
			new ClientBoundTacticalEquipmentSyncPacket(handler.serializeNBT()));
	}

	public static TacticalEquipmentHandler getHandler(Player player) {
		if (player == null) {
			return null;
		}

		return player.getCapability(CapabilityRegistry.TACTICAL_EQUIPMENT).resolve().orElse(null);
	}

	private static Multimap<Attribute, AttributeModifier> createTacticalModifiers(
		ItemStack stack, EquipmentSlot equipmentSlot, int tacticalSlotIndex) {
		Multimap<Attribute, AttributeModifier> original = stack.getAttributeModifiers(equipmentSlot);
		ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
		for (var entry : original.entries()) {
			Attribute attribute = entry.getKey();
			AttributeModifier modifier = entry.getValue();
			UUID adjustedId = UUID.nameUUIDFromBytes(
				(modifier.getId().toString() + ":tactical:" + equipmentSlot.getName() + ":" + tacticalSlotIndex)
					.getBytes(StandardCharsets.UTF_8));
			builder.put(
				attribute,
				new AttributeModifier(adjustedId, modifier.getName() + "_tactical", modifier.getAmount(), modifier.getOperation()));
		}
		return builder.build();
	}
}
