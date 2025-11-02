package mod.pbj.network;

import java.util.function.Supplier;
import mod.pbj.registry.CapabilityRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public class ClientBoundTacticalEquipmentSyncPacket {
    private final CompoundTag data;

    public ClientBoundTacticalEquipmentSyncPacket(CompoundTag data) {
        this.data = data;
    }

    public static void encode(ClientBoundTacticalEquipmentSyncPacket packet, FriendlyByteBuf buf) {
        buf.writeNbt(packet.data);
    }

    public static ClientBoundTacticalEquipmentSyncPacket decode(FriendlyByteBuf buf) {
        CompoundTag tag = buf.readNbt();
        if (tag == null) {
            tag = new CompoundTag();
        }
        return new ClientBoundTacticalEquipmentSyncPacket(tag);
    }

    public static void handle(ClientBoundTacticalEquipmentSyncPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null) {
                return;
            }

            minecraft.player
                .getCapability(CapabilityRegistry.TACTICAL_EQUIPMENT)
                .ifPresent(handler -> handler.deserializeNBT(packet.data));
        });
        ctx.get().setPacketHandled(true);
    }
}
