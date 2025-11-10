package mod.pbj.compat.firstperson;

import java.lang.reflect.InvocationTargetException;
import net.minecraftforge.fml.loading.LoadingModList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public abstract class FirstPersonModelCompat {
	private static final Logger LOGGER = LogManager.getLogger("pointblank");
	private static FirstPersonModelCompat instance;

	public static FirstPersonModelCompat getInstance() {
		if (instance == null) {
			var compatModFileInfo = LoadingModList.get().getModFileById("firstpersonmod");
			if (compatModFileInfo != null) {
				try {
					Class<?> compatImpl = Class.forName("mod.pbj.compat.firstperson.FirstPersonModelCompatImpl");
					instance = (FirstPersonModelCompat)compatImpl.getDeclaredConstructor().newInstance();
					LOGGER.info(
						"Compatibility with FirstPersonModel version {} enabled", compatModFileInfo.versionString());
				} catch (
					ClassNotFoundException | InvocationTargetException | InstantiationException |
					IllegalAccessException | IllegalArgumentException | NoSuchMethodException | SecurityException |
					NoClassDefFoundError e) {
					LOGGER.error(
						"FirstPersonModel mod version {} detected, but compatibility could not be enabled. This is "
							+ "likely due to an outdated and/or incompatible version of the FirstPersonModel mod.",
						compatModFileInfo.versionString(),
						e);
				}
			}

			if (instance == null) {
				instance = new FirstPersonModelCompat() {};
			}
		}

		return instance;
	}

	public boolean isRenderingFirstPersonBody() {
		return false;
	}
}
