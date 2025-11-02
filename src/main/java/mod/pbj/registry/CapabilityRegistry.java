package mod.pbj.registry;

import mod.pbj.tactical.TacticalEquipmentHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@Mod.EventBusSubscriber(modid = "pointblank", bus = Bus.MOD)
public final class CapabilityRegistry {
    private CapabilityRegistry() {}

    public static final Capability<TacticalEquipmentHandler> TACTICAL_EQUIPMENT =
        CapabilityManager.get(new CapabilityToken<>() {});

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.register(TacticalEquipmentHandler.class);
    }

    public static TacticalEquipmentHandler require(Player player) {
        return player.getCapability(TACTICAL_EQUIPMENT)
            .resolve()
            .orElseThrow(() -> new IllegalStateException("Missing tactical equipment capability for " + player.getStringUUID()));
    }
}
