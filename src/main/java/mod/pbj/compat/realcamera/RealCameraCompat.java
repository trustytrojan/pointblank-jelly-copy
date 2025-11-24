package mod.pbj.compat.realcamera;

import java.lang.reflect.InvocationTargetException;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.fml.loading.LoadingModList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public abstract sealed class RealCameraCompat permits RealCameraCompatImpl {
	private static final Logger LOGGER = LogManager.getLogger("pointblank");
	private static RealCameraCompat instance;

	/**
	 * @return `null` if RealCamera is not present or failed to load, otherwise
	 * a `RealCameraCompat` instance.
	 */
	public static RealCameraCompat getInstance() {
		if (instance == null) {
			final var compatModFileInfo = LoadingModList.get().getModFileById("realcamera");

			if (compatModFileInfo == null)
				return null;

			try {
				final var compatImpl = Class.forName("mod.pbj.compat.realcamera.RealCameraCompatImpl");
				instance = (RealCameraCompat)compatImpl.getDeclaredConstructor().newInstance();
				LOGGER.info("Compatibility with RealCamera version {} enabled", compatModFileInfo.versionString());
			} catch (
				ClassNotFoundException | InvocationTargetException | InstantiationException | IllegalAccessException |
				IllegalArgumentException | NoSuchMethodException | SecurityException | NoClassDefFoundError e) {
				LOGGER.error(
					"RealCamera mod version {} detected, but compatibility could not be enabled. This is "
						+ "likely due to an outdated and/or incompatible version of the RealCamera mod. ",
					compatModFileInfo.versionString(),
					e);
			}
		}

		return instance;
	}

	/**
	 * Checks if RealCamera is active and affecting the camera view.
	 * When RealCamera is active, it modifies the first-person camera in a way that
	 * standard CameraType checks may not detect properly.
	 * 
	 * @return true if RealCamera is active and modifying the camera
	 */
	public abstract boolean isRealCameraActive();

	/**
	 * Checks if RealCamera is currently rendering the camera entity.
	 * RealCamera renders the camera entity in an extra pass every frame; when this is
	 * happening we should still consider the view as first-person to avoid resetting
	 * animations mid-frame.
	 *
	 * @return true if RealCamera is rendering the camera entity in the current frame
	 */
	public abstract boolean isRealCameraRendering();

	/**
	 * Checks if the entity is in first person from RealCamera's perspective.
	 * This combines the standard Minecraft first-person check with RealCamera-specific logic.
	 * 
	 * @param livingEntity the entity to check
	 * @return true if the entity is in first person (either vanilla or RealCamera mode)
	 */
	public abstract boolean isFirstPersonWithRealCamera(LivingEntity livingEntity);
}
