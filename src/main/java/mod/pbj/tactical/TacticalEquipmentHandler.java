package mod.pbj.tactical;

import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;

public class TacticalEquipmentHandler extends ItemStackHandler {
    private static final Set<TacticalEquipmentHandler> ACTIVE_HANDLERS =
        Collections.newSetFromMap(new WeakHashMap<>());

    private final Player owner;
    private ItemStack[] cachedStacks;
    private boolean suppressUpdates;

    public TacticalEquipmentHandler(Player owner) {
        super(TacticalSlots.getSlotCount());
        this.owner = owner;
        this.cachedStacks = new ItemStack[this.getSlots()];
        Arrays.fill(this.cachedStacks, ItemStack.EMPTY);
        synchronized (ACTIVE_HANDLERS) {
            ACTIVE_HANDLERS.add(this);
        }
    }

    public static void refreshAllHandlers() {
        synchronized (ACTIVE_HANDLERS) {
            for (TacticalEquipmentHandler handler : ACTIVE_HANDLERS) {
                if (handler != null) {
                    handler.ensureCapacity();
                }
            }
        }
    }

    private void ensureCapacity() {
        int desired = TacticalSlots.getSlotCount();
        if (desired == this.stacks.size()) {
            return;
        }

        NonNullList<ItemStack> newStacks = NonNullList.withSize(desired, ItemStack.EMPTY);
        ItemStack[] newCache = new ItemStack[desired];
        Arrays.fill(newCache, ItemStack.EMPTY);

        int copyCount = Math.min(this.stacks.size(), desired);
        for (int i = 0; i < copyCount; ++i) {
            ItemStack existing = this.stacks.get(i);
            newStacks.set(i, existing);
            if (i < this.cachedStacks.length) {
                newCache[i] = this.cachedStacks[i];
            }
        }

        this.stacks = newStacks;
        this.cachedStacks = newCache;
    }

    private void ensureSlot(int slot) {
        this.ensureCapacity();
        if (slot < 0 || slot >= this.stacks.size()) {
            throw new IndexOutOfBoundsException("Slot " + slot + " not in valid range - [0," + this.stacks.size() + ")");
        }
    }

    public Player getOwner() {
        return this.owner;
    }

    public EquipmentSlot getEquipmentSlot(int index) {
        return TacticalEquipmentHelper.toEquipmentSlot(index);
    }

    @Override
    public int getSlots() {
        this.ensureCapacity();
        return super.getSlots();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        this.ensureSlot(slot);
        return super.getStackInSlot(slot);
    }

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        this.ensureSlot(slot);
        super.setStackInSlot(slot, stack);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        this.ensureSlot(slot);
        return super.insertItem(slot, stack, simulate);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        this.ensureSlot(slot);
        return super.extractItem(slot, amount, simulate);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        this.ensureSlot(slot);
        return TacticalEquipmentHelper.isValidForSlot(stack, slot);
    }

    @Override
    public int getSlotLimit(int slot) {
        this.ensureSlot(slot);
        return 1;
    }

    @Override
    protected void onContentsChanged(int slot) {
        if (this.suppressUpdates) {
            return;
        }

        this.ensureSlot(slot);
        ItemStack previous = this.cachedStacks[slot];
        ItemStack current = this.getStackInSlot(slot);
        if (!ItemStack.isSameItemSameTags(previous, current)) {
            TacticalEquipmentHelper.handleEquipmentChange(this.owner, slot, previous.copy(), current.copy());
            this.cachedStacks[slot] = current.copy();
        }

        if (this.owner instanceof ServerPlayer serverPlayer && !this.owner.level().isClientSide) {
            TacticalEquipmentHelper.sync(serverPlayer, this);
        }
    }

    @Override
    public CompoundTag serializeNBT() {
        this.ensureCapacity();
        return super.serializeNBT();
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        this.ensureCapacity();
        ItemStack[] previousStacks = new ItemStack[this.getSlots()];
        for (int i = 0; i < this.getSlots(); ++i) {
            previousStacks[i] = this.getStackInSlot(i).copy();
        }

        this.suppressUpdates = true;
        super.deserializeNBT(nbt);
        this.suppressUpdates = false;

        this.ensureCapacity();
        for (int i = 0; i < this.getSlots(); ++i) {
            ItemStack current = this.getStackInSlot(i).copy();
            TacticalEquipmentHelper.handleEquipmentChange(this.owner, i, previousStacks[i], current);
            this.cachedStacks[i] = current.copy();
        }
    }
}
