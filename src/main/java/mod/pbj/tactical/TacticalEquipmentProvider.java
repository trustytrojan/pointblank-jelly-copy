package mod.pbj.tactical;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import mod.pbj.registry.CapabilityRegistry;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;

public class TacticalEquipmentProvider implements ICapabilitySerializable<CompoundTag> {
    private final TacticalEquipmentHandler handler;
    private final LazyOptional<TacticalEquipmentHandler> optional;

    public TacticalEquipmentProvider(Player owner) {
        this.handler = new TacticalEquipmentHandler(owner);
        this.optional = LazyOptional.of(() -> this.handler);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        return cap == CapabilityRegistry.TACTICAL_EQUIPMENT ? this.optional.cast() : LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        return this.handler.serializeNBT();
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        this.handler.deserializeNBT(nbt);
    }

    public void invalidate() {
        this.optional.invalidate();
    }

    public TacticalEquipmentHandler getHandler() {
        return this.handler;
    }
}
