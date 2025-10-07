package mod.pbj.registry;

import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.UUID;

public final class AttributeRegistry {
        public static final DeferredRegister<Attribute> ATTRIBUTES =
                DeferredRegister.create(ForgeRegistries.ATTRIBUTES, "pointblank");

        public static final RegistryObject<Attribute> GUN_DAMAGE_MULTIPLIER = ATTRIBUTES.register(
                        "gun_damage_multiplier",
                        () -> new RangedAttribute(
                                        "attribute.name.pointblank.gun_damage_multiplier",
                                        0.0D,
                                        -1.0D,
                                        10.0D)
                                        .setSyncable(true));

        public static final RegistryObject<Attribute> ADS_SPEED_MULTIPLIER = ATTRIBUTES.register(
                        "ads_speed_multiplier",
                        () -> new RangedAttribute(
                                        "attribute.name.pointblank.ads_speed_multiplier",
                                        0.0D,
                                        -1.0D,
                                        10.0D)
                                        .setSyncable(true));

        public static final RegistryObject<Attribute> BULLET_VELOCITY_MULTIPLIER = ATTRIBUTES.register(
                        "bullet_velocity_multiplier",
                        () -> new RangedAttribute(
                                        "attribute.name.pointblank.bullet_velocity_multiplier",
                                        0.0D,
                                        -1.0D,
                                        10.0D)
                                        .setSyncable(true));

        public static final RegistryObject<Attribute> BULLET_SPEED_OFFSET_MULTIPLIER = ATTRIBUTES.register(
                        "bullet_speed_offset_multiplier",
                        () -> new RangedAttribute(
                                        "attribute.name.pointblank.bullet_speed_offset_multiplier",
                                        0.0D,
                                        -1.0D,
                                        10.0D)
                                        .setSyncable(true));

        public static final RegistryObject<Attribute> BULLET_MAX_SPEED_OFFSET_MULTIPLIER = ATTRIBUTES.register(
                        "bullet_max_speed_offset_multiplier",
                        () -> new RangedAttribute(
                                        "attribute.name.pointblank.bullet_max_speed_offset_multiplier",
                                        0.0D,
                                        -1.0D,
                                        10.0D)
                                        .setSyncable(true));

        public static final RegistryObject<Attribute> BULLET_INACCURACY_MULTIPLIER = ATTRIBUTES.register(
                        "bullet_inaccuracy_multiplier",
                        () -> new RangedAttribute(
                                        "attribute.name.pointblank.bullet_inaccuracy_multiplier",
                                        0.0D,
                                        -1.0D,
                                        10.0D)
                                        .setSyncable(true));

        public static final RegistryObject<Attribute> BULLET_GRAVITY_MULTIPLIER = ATTRIBUTES.register(
                        "bullet_gravity_multiplier",
                        () -> new RangedAttribute(
                                        "attribute.name.pointblank.bullet_gravity_multiplier",
                                        0.0D,
                                        -1.0D,
                                        10.0D)
                                        .setSyncable(true));

        public static final RegistryObject<Attribute> GUN_WEIGHT_MULTIPLIER = ATTRIBUTES.register(
                        "gun_weight",
                        () -> new RangedAttribute(
                                        "attribute.name.pointblank.gun_weight",
                                        0.0D,
                                        -1.0D,
                                        10.0D)
                                        .setSyncable(true));

        public static final UUID WEIGHT_MOVEMENT_MODIFIER_ID =
                UUID.fromString("0f44fe4d-9f20-4f52-9285-9e2e730eabd5");

        private AttributeRegistry() {}

        public static void init() {}
}
