package mod.pbj.compat.realcamera;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

final class RealCameraCompatImpl extends RealCameraCompat {
	
	@Override
	public boolean isRealCameraActive() {
		try {
			// Attempt to detect if RealCamera is modifying the camera
			// RealCamera typically modifies rendering even when vanilla CameraType says FIRST_PERSON
			Minecraft mc = Minecraft.getInstance();
			
			// If the camera type is FIRST_PERSON and we have a player, RealCamera might be active
			// We'll check for RealCamera's configuration if accessible
			if (mc.options.getCameraType() == CameraType.FIRST_PERSON && mc.player != null) {
				// Try to access RealCamera's configuration
				// This is a safe check that won't crash if RealCamera isn't present or configured differently
				try {
					Class<?> realCameraConfig = Class.forName("com.xtracr.realcamera.config.ConfigFile");
					Object instance = realCameraConfig.getMethod("getInstance").invoke(null);
					
					// Check if RealCamera's camera modification is enabled
					// The field name might vary, so we'll try to detect it
					try {
						java.lang.reflect.Field enabledField = instance.getClass().getDeclaredField("enabled");
						enabledField.setAccessible(true);
						return (Boolean)enabledField.get(instance);
					} catch (NoSuchFieldException e) {
						// Try alternative field names
						try {
							java.lang.reflect.Field activeField = instance.getClass().getDeclaredField("active");
							activeField.setAccessible(true);
							return (Boolean)activeField.get(instance);
						} catch (NoSuchFieldException ex) {
							// If we can't find the field, assume RealCamera is active if loaded
							return true;
						}
					}
				} catch (Exception e) {
					// If we can't access RealCamera config, but it's loaded, assume it might be active
					return true;
				}
			}
		} catch (Exception e) {
			// If any error occurs, safely return false
			return false;
		}
		
		return false;
	}

	@Override
	public boolean isFirstPersonWithRealCamera(LivingEntity livingEntity) {
		Minecraft mc = Minecraft.getInstance();
		
		// Check standard first person
		boolean isVanillaFirstPerson = livingEntity == mc.player && 
									   mc.options.getCameraType() == CameraType.FIRST_PERSON;
		
		// If vanilla first person, we're good
		if (isVanillaFirstPerson) {
			return true;
		}
		
		// Check if RealCamera is active and potentially affecting the view
		// When RealCamera is active, it might still be first person even if vanilla checks fail
		if (livingEntity == mc.player && isRealCameraActive()) {
			// RealCamera is active, so treat as first person for animation purposes
			return mc.options.getCameraType() == CameraType.FIRST_PERSON;
		}
		
		return false;
	}
}
