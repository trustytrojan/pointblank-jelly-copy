package mod.pbj.registry;

import com.electronwill.nightconfig.core.file.FileNotFoundAction;
import com.electronwill.nightconfig.toml.TomlParser;
import mod.pbj.PointBlankJelly;
import mod.pbj.feature.*;
import mod.pbj.util.InternalFiles;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.net.URISyntaxException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class FeatureTypeRegistry {
	private static int featureTypeId;
	private static final Map<Class<? extends Feature>, Integer> typeToId = new HashMap<>();
	private static final Map<Integer, Class<? extends Feature>> idToType = new HashMap<>();
	public static final int AIMING = registerFeatureType(AimingFeature.class);
	public static final int PIP = registerFeatureType(PipFeature.class);
	public static final int RETICLE = registerFeatureType(ReticleFeature.class);
	public static final int MUZZLEFLASH = registerFeatureType(MuzzleFlashFeature.class);
	public static final int GLOW = registerFeatureType(GlowFeature.class);
	public static final int PARTVISIBILITY = registerFeatureType(PartVisibilityFeature.class);
	public static final int RECOIL = registerFeatureType(RecoilFeature.class);
	public static final int ACCURACY = registerFeatureType(AccuracyFeature.class);
	public static final int ACTIVEMUZZLE = registerFeatureType(ActiveMuzzleFeature.class);
	public static final int AMMOCAPACITY = registerFeatureType(AmmoCapacityFeature.class);
	public static final int DAMAGE = registerFeatureType(DamageFeature.class);
	public static final int SKIN = registerFeatureType(SkinFeature.class);
	public static final int SOUND = registerFeatureType(SoundFeature.class);
	public static final int FIREMODE = registerFeatureType(FireModeFeature.class);
	public static final int ADSSPEED = registerFeatureType(AdsSpeedFeature.class);
	public static final int DEFENSE = registerFeatureType(DefenseFeature.class);
	public static final int SLOT = registerFeatureType(SlotFeature.class);
	public static final int ATTRIBUTE = registerFeatureType(AttributeFeature.class);

	private static int registerFeatureType(Class<? extends Feature> featureType) {
		++featureTypeId;
		if (typeToId.put(featureType, featureTypeId) != null) {
			throw new IllegalArgumentException("Duplicate feature type: " + featureType);
		} else {
			idToType.put(featureTypeId, featureType);
			return featureTypeId;
		}
	}

	public static Map<Integer, Class<? extends Feature>> getFeatureTypes() {
		return Collections.unmodifiableMap(idToType);
	}

	public static Class<? extends Feature> getFeatureType(int featureTypeId) {
		return idToType.get(featureTypeId);
	}

	public static int getFeatureTypeId(Class<? extends Feature> featureType) {
		Integer id = typeToId.get(featureType);
		if (id == null) {
			throw new IllegalArgumentException("Feature type not registered: " + featureType);
		} else {
			return id;
		}
	}

	public static void init() {
		var cfg = new TomlParser().parse(
			FMLPaths.CONFIGDIR.get().resolve("pointblank-common.toml").toFile(), FileNotFoundAction.READ_NOTHING);
		boolean allowBasePackOverwrite =
			cfg.get("allowBasePackOverwrite") != null && (boolean)cfg.get("allowBasePackOverwrite");
		if (!allowBasePackOverwrite) {
			try {
				InternalFiles.copyFolder(
					PointBlankJelly.class.getResource("/base_pack").toURI(),
					FMLPaths.GAMEDIR.get().resolve("pointblank").resolve("base_pack"));
				PointBlankJelly.LOGGER.info("Writing base_pack...");
			} catch (IOException | URISyntaxException e) {
				throw new RuntimeException(e);
			}
		}
	}
}
