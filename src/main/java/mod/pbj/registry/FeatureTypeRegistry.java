package mod.pbj.registry;

import mod.pbj.PointBlankJelly;
import mod.pbj.feature.*;
import mod.pbj.util.InternalFiles;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public class FeatureTypeRegistry {

	private static int featureTypeId;

	private static final Map<Class<? extends Feature>, Integer> typeToId = new HashMap<>();
	private static final Map<Integer, Class<? extends Feature>> idToType = new HashMap<>();

	public static Supplier<FeatureBuilder<?, ?>> registerFeatureType(Class<? extends Feature> featureType, Supplier<FeatureBuilder<?, ?>> builderSupplier) {
		featureTypeId++;
		if(typeToId.put(featureType, featureTypeId) != null) {
			throw new IllegalArgumentException("Duplicate feature type: " + featureType);
		}
		idToType.put(featureTypeId, featureType);
		return builderSupplier;
	}

	/** Keep in mind, feature builders ARE being instantiated here, but no FEATURES are <p> All FeatureBuilder fields here are also utilized in `Features` with reflection. */
	public static final Supplier<FeatureBuilder<?, ?>> AIMING = registerFeatureType(AimingFeature.class, AimingFeature.Builder::new);
	public static final Supplier<FeatureBuilder<?, ?>> PIP = registerFeatureType(PipFeature.class, PipFeature.Builder::new);
	public static final Supplier<FeatureBuilder<?, ?>> RETICLE = registerFeatureType(ReticleFeature.class, ReticleFeature.Builder::new);
	public static final Supplier<FeatureBuilder<?, ?>> MUZZLEFLASH = registerFeatureType(MuzzleFlashFeature.class, MuzzleFlashFeature.Builder::new);
	//public static final Supplier<FeatureBuilder<?, ?>> GLOW = registerFeatureType(GlowFeature.class, new GlowFeature); //TODO: Add glow feature and glow feature builder
	public static final Supplier<FeatureBuilder<?, ?>> PARTVISIBILITY = registerFeatureType(PartVisibilityFeature.class, PartVisibilityFeature.Builder::new);
	public static final Supplier<FeatureBuilder<?, ?>> RECOIL = registerFeatureType(RecoilFeature.class, RecoilFeature.Builder::new);
	public static final Supplier<FeatureBuilder<?, ?>> ACCURACY = registerFeatureType(AccuracyFeature.class, AccuracyFeature.Builder::new);
	public static final Supplier<FeatureBuilder<?, ?>> ACTIVEMUZZLE = registerFeatureType(ActiveMuzzleFeature.class, ActiveMuzzleFeature.Builder::new);
	public static final Supplier<FeatureBuilder<?, ?>> RELOAD = registerFeatureType(ReloadFeature.class, ReloadFeature.Builder::new);
	public static final Supplier<FeatureBuilder<?, ?>> AMMOCAPACITY = registerFeatureType(AmmoCapacityFeature.class, AmmoCapacityFeature.Builder::new);
	public static final Supplier<FeatureBuilder<?, ?>> DAMAGE = registerFeatureType(DamageFeature.class, DamageFeature.Builder::new);
	public static final Supplier<FeatureBuilder<?, ?>> DAMAGEOVERRIDE = registerFeatureType(DamageOverrideFeature.class, DamageOverrideFeature.Builder::new);
	public static final Supplier<FeatureBuilder<?, ?>> SKIN = registerFeatureType(SkinFeature.class, SkinFeature.Builder::new);
	public static final Supplier<FeatureBuilder<?, ?>> SOUND = registerFeatureType(SoundFeature.class, SoundFeature.Builder::new);
	public static final Supplier<FeatureBuilder<?, ?>> FIREMODE = registerFeatureType(FireModeFeature.class, FireModeFeature.Builder::new);
	public static final Supplier<FeatureBuilder<?, ?>> PELLET = registerFeatureType(PelletFeature.class, PelletFeature.Builder::new);
	public static final Supplier<FeatureBuilder<?, ?>> DEFENSE = registerFeatureType(DefenseFeature.class, DefenseFeature.Builder::new);
	public static final Supplier<FeatureBuilder<?, ?>> ADSSPEED = registerFeatureType(AdsSpeedFeature.class, AdsSpeedFeature.Builder::new);
	public static final Supplier<FeatureBuilder<?, ?>> ATTRIBUTE = registerFeatureType(AttributeFeature.class, AttributeFeature.Builder::new);
	public static final Supplier<FeatureBuilder<?, ?>> DESCRIPTION = registerFeatureType(DescriptionFeature.class, DescriptionFeature.Builder::new);
	public static final Supplier<FeatureBuilder<?, ?>> AMMOOVERRIDE = registerFeatureType(AmmoOverrideFeature.class, AmmoOverrideFeature.Builder::new);
	public static final Supplier<FeatureBuilder<?, ?>> BULLETMODIFIER = registerFeatureType(BulletModifierFeature.class, BulletModifierFeature.Builder::new);
	public static final Supplier<FeatureBuilder<?, ?>> DURABILITY = registerFeatureType(DurabilityFeature.class, DurabilityFeature.Builder::new);
	//TODO: Finish adding features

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
		}
		return id;
	}

	public static String writeConfig(Path configPath) {
		try {
			Files.createDirectories(configPath.getParent());
			var f = Files.createFile(configPath);
			Files.writeString(f, "true");
		} catch (IOException ignored) {}
		return "false";
	}

	public static void init() {
		//Replace with System.getProperty("user.dir") if issues arise
		File rootDirectory = new File("");
		var configPath = rootDirectory.toPath()
				.resolve("pointblank")
				.resolve("overwrite.config");

		boolean allowBasePackOverwrite = false;
		try {
			allowBasePackOverwrite = Boolean.parseBoolean(
					Files.exists(configPath) ? Files.readString(configPath).trim() : writeConfig(configPath)
			);
		} catch (IOException ignored) {}

		if (allowBasePackOverwrite) {
			try {
				InternalFiles.copyFolder(
						PointBlankJelly.class.getResource("/base_pack").toURI(),
						rootDirectory.toPath().resolve("pointblank").resolve("base_pack"));
				PointBlankJelly.LOGGER.info("Writing base_pack...");
			} catch (IOException | URISyntaxException e) {
				throw new RuntimeException(e);
			}
		}
	}

}
