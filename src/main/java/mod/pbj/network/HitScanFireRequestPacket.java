package mod.pbj.network;

import java.util.UUID;
import java.util.function.Supplier;
import mod.pbj.item.FireModeInstance;
import mod.pbj.item.GunItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

/**
 * NOTE: The name is just a leftover from VPB.
 * All bullets in PBJ are now projectiles: the same as vanilla arrows.
 */
public class HitScanFireRequestPacket extends GunStateRequestPacket {
	private FireModeInstance fireModeInstance;
	private boolean isAiming;
	private long seed;
	private final Vec3 startPos, dir;

	public HitScanFireRequestPacket(
		FireModeInstance fireModeInstance, UUID stateId, int slotIndex, boolean isAiming, long seed, Vec3 startPos, Vec3 dir) {
		super(stateId, slotIndex);
		this.fireModeInstance = fireModeInstance;
		this.isAiming = isAiming;
		this.seed = seed;
		this.startPos = startPos;
		this.dir = dir;
	}

	public static HitScanFireRequestPacket decode(FriendlyByteBuf buffer) {
		GunStateRequestPacket header = GunStateRequestPacket.decodeHeader(buffer);
		FireModeInstance fireModeInstance = FireModeInstance.readFromBuf(buffer);
		boolean isAiming = buffer.readBoolean();
		long seed = buffer.readLong();
		return new HitScanFireRequestPacket(fireModeInstance, header.stateId, header.slotIndex, isAiming, seed,
			new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()),
			new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()));
	}

	protected void doEncode(FriendlyByteBuf buffer) {
		this.fireModeInstance.writeToBuf(buffer);
		buffer.writeBoolean(this.isAiming);
		buffer.writeLong(this.seed);
		buffer.writeDouble(startPos.x);
		buffer.writeDouble(startPos.y);
		buffer.writeDouble(startPos.z);
		buffer.writeDouble(dir.x);
		buffer.writeDouble(dir.y);
		buffer.writeDouble(dir.z);
	}

	protected <T extends GunStateRequestPacket> void handleEnqueued(Supplier<NetworkEvent.Context> ctx) {
		ServerPlayer player = ctx.get().getSender();
		if (player != null) {
			ItemStack itemStack = player.getInventory().getItem(this.slotIndex);
			if (itemStack != null && itemStack.getItem() instanceof GunItem) {
				((GunItem)itemStack.getItem())
					.handleClientHitScanFireRequest(
						player,
						this.fireModeInstance,
						this.stateId,
						this.slotIndex,
						this.correlationId,
						this.isAiming,
						this.seed,
						startPos,
						dir);
			} else {
				System.err.println("Mismatching item in slot " + this.slotIndex);
			}
		}
	}
}
