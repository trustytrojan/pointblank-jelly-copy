package mod.pbj.util;

import mod.pbj.compat.realcamera.RealCameraCompat;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class ClientUtil {
	public ClientUtil() {}

	private static boolean isFirstPersonRealCamera(LivingEntity livingEntity, Minecraft mc) {
		RealCameraCompat realCameraCompat = RealCameraCompat.getInstance();
		if (realCameraCompat != null && livingEntity == mc.player) {
			return realCameraCompat.isFirstPersonWithRealCamera(livingEntity) || realCameraCompat.isRealCameraRendering();
		}

		return false;
	}

	public static Player getClientPlayer() {
		Minecraft mc = Minecraft.getInstance();
		return mc.player;
	}

	public static boolean isFirstPerson(LivingEntity livingEntity) {
		Minecraft mc = Minecraft.getInstance();
		boolean vanillaFirstPerson = livingEntity == mc.player && mc.options.getCameraType() == CameraType.FIRST_PERSON;
		
		// If vanilla first person check passes, we're good
		if (vanillaFirstPerson) {
			return true;
		}

		// Check RealCamera compatibility (covers its extra render pass)
		return isFirstPersonRealCamera(livingEntity, mc);
	}

	public static boolean isFirstPerson() {
		Minecraft mc = Minecraft.getInstance();
		boolean vanillaFirstPerson = mc.options.getCameraType() == CameraType.FIRST_PERSON;
		
		// If vanilla first person check passes, we're good
		if (vanillaFirstPerson) {
			return true;
		}
		
		// Check RealCamera compatibility
		return mc.player != null && isFirstPersonRealCamera(mc.player, mc);
	}
}
