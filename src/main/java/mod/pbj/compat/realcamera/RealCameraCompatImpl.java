package mod.pbj.compat.realcamera;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

final class RealCameraCompatImpl extends RealCameraCompat {
	private Boolean invokeBoolean(String className, String methodName) {
		try {
			Class<?> clazz = Class.forName(className);
			var method = clazz.getDeclaredMethod(methodName);
			method.setAccessible(true);
			Object result = method.invoke(null);
			return result instanceof Boolean ? (Boolean)result : null;
		} catch (Exception e) {
			return null;
		}
	}
	
	@Override
	public boolean isRealCameraActive() {
		// Prefer the official API if available
		Boolean active = this.invokeBoolean("com.xtracr.realcamera.RealCameraCore", "isActive");
		if (active != null) {
			return active;
		}

		// Fallback to config flag; keep this lightweight and safe
		try {
			Class<?> configFile = Class.forName("com.xtracr.realcamera.config.ConfigFile");
			Object config = configFile.getMethod("config").invoke(null);
			Boolean enabled = (Boolean)config.getClass().getMethod("enabled").invoke(config);
			return enabled != null && enabled && Minecraft.getInstance().options.getCameraType() == CameraType.FIRST_PERSON;
		} catch (Exception e) {
			return false;
		}
	}

	@Override
	public boolean isRealCameraRendering() {
		Boolean rendering = this.invokeBoolean("com.xtracr.realcamera.RealCameraCore", "isRendering");
		return rendering != null && rendering;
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
		
		// Check if RealCamera is active/rendering; this covers its extra render pass
		if (livingEntity == mc.player && (isRealCameraRendering() || isRealCameraActive())) {
			// RealCamera keeps the camera anchored to the player even when perspective flags differ
			return true;
		}
		
		return false;
	}
}
