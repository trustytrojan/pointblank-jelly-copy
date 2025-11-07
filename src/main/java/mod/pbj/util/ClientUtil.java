package mod.pbj.util;

import mod.pbj.compat.realcamera.RealCameraCompat;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class ClientUtil {
	public ClientUtil() {}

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
		
		// Check RealCamera compatibility
		RealCameraCompat realCameraCompat = RealCameraCompat.getInstance();
		if (realCameraCompat != null) {
			return realCameraCompat.isFirstPersonWithRealCamera(livingEntity);
		}
		
		return vanillaFirstPerson;
	}

	public static boolean isFirstPerson() {
		Minecraft mc = Minecraft.getInstance();
		boolean vanillaFirstPerson = mc.options.getCameraType() == CameraType.FIRST_PERSON;
		
		// If vanilla first person check passes, we're good
		if (vanillaFirstPerson) {
			return true;
		}
		
		// Check RealCamera compatibility
		RealCameraCompat realCameraCompat = RealCameraCompat.getInstance();
		if (realCameraCompat != null && mc.player != null) {
			return realCameraCompat.isFirstPersonWithRealCamera(mc.player);
		}
		
		return vanillaFirstPerson;
	}
}
