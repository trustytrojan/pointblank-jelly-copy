package mod.pbj.tactical;

import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "pointblank", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TacticalSlotDataEvents {
	private TacticalSlotDataEvents() {}

	@SubscribeEvent
	public static void onAddReloadListeners(AddReloadListenerEvent event) {
		event.addListener(new TacticalSlotReloadListener());
	}
}
