package mod.pbj.feature;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.function.Predicate;
import mod.pbj.util.Conditions;
import mod.pbj.util.JsonUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import mod.pbj.script.Script;

public class DamageOverrideFeature extends ConditionalFeature {
        public enum Mode { ADD, MULTIPLY }

        private final float value;
        private final boolean overrideOnly; // kept for compatibility, not used in core logic
        private final Mode mode;

        public DamageOverrideFeature(
                        FeatureProvider owner,
                        Predicate<ConditionContext> predicate,
                        float value,
                        boolean overrideOnly,
                        Mode mode) {
                super(owner, predicate);
                this.value = value;
                this.overrideOnly = overrideOnly;
                this.mode = mode;
        }

        public float getValue() {
                return value;
        }

        public boolean isOverrideOnly() {
                return overrideOnly;
        }

        public Mode getMode() {
                return mode;
        }

        @Override
        public Component getDescription() {
                if (mode == Mode.ADD) {
                        if (value > 0f) {
                                return Component.translatable("description.pointblank.increasesDamage")
                                                .append(Component.literal(String.format(" %.2f", value)));
                        } else if (value < 0f) {
                                return Component.translatable("description.pointblank.reducesDamage")
                                                .append(Component.literal(String.format(" %.2f", Math.abs(value))));
                        } else {
                                return Component.empty();
                        }
                } else { // MULTIPLY
                        float v = this.value;
                        float factor;
                        if (v >= 0.0f) {
                                factor = v;
                        } else {
                                float reduction = Math.min(1.0f, Math.abs(v));
                                factor = 1.0f - reduction;
                        }
                        if (Math.abs(factor - 1.0f) < 1.0e-6) {
                                return Component.empty();
                        }
                        float pct = (factor - 1.0f) * 100.0f;
                        if (pct > 0f) {
                                return Component.translatable("description.pointblank.increasesDamage")
                                                .append(Component.literal(String.format(" %.1f%%", pct)));
                        } else {
                                return Component.translatable("description.pointblank.reducesDamage")
                                                .append(Component.literal(String.format(" %.1f%%", Math.abs(pct))));
                        }
                }
        }

        public static float apply(ItemStack stack, float baseDamage) {
                List<Features.EnabledFeature> features =
                                Features.getEnabledFeatures(stack, DamageOverrideFeature.class);

                // Compute contributions relative to baseDamage only (not compounded)
                double deltaSum = 0.0;
                for (Features.EnabledFeature ef : features) {
                        DamageOverrideFeature feature = (DamageOverrideFeature)ef.feature();
                        if (feature.getMode() == Mode.ADD) {
                                deltaSum += feature.getValue();
                        } else { // MULTIPLY
                                float v = feature.getValue();
                                float factor;
                                if (v >= 0.0f) {
                                        factor = v;
                                } else {
                                        // Negative multiplier => treat as reduction percentage, never invert
                                        // e.g., -0.8 => keep 20% => factor = 1 - 0.8 = 0.2
                                        float reduction = Math.min(1.0f, Math.abs(v));
                                        factor = 1.0f - reduction;
                                }

                                double contribution = baseDamage * (factor - 1.0f);
                                deltaSum += contribution;
                        }
                }

                double finalDamage = baseDamage + deltaSum;
                if (finalDamage < 0.0) finalDamage = 0.0;
                return (float)finalDamage;
        }

        @Override
        public @Nullable Script getScript() {
                return null;
        }

        public static class Builder implements FeatureBuilder<Builder, DamageOverrideFeature> {
                private Predicate<ConditionContext> condition = (ctx) -> true;
                private float value;
                private boolean overrideOnly = false;
                private Mode mode = Mode.ADD;

                @Override
                public Builder withJsonObject(JsonObject obj) {
                        if (obj.has("condition")) {
                                condition = Conditions.fromJson(obj.getAsJsonObject("condition"));
                        }
                        value = JsonUtil.getJsonFloat(obj, "value");
                        overrideOnly = JsonUtil.getJsonBoolean(obj, "overrideOnly", false);
                        String modeStr = JsonUtil.getJsonString(obj, "mode", "add");
                        if (modeStr != null) {
                                String s = modeStr.trim().toLowerCase();
                                mode = switch (s) {
                                        case "multiply", "mul", "percent", "percentage", "pct" -> Mode.MULTIPLY;
                                        default -> Mode.ADD;
                                };
                        }
                        return this;
                }

                @Override
                public DamageOverrideFeature build(FeatureProvider owner) {
                        return new DamageOverrideFeature(owner, condition, value, overrideOnly, mode);
                }
        }
}

