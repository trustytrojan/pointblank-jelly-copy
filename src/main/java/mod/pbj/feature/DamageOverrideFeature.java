package mod.pbj.feature;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.function.Predicate;
import mod.pbj.util.Conditions;
import mod.pbj.util.JsonUtil;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import mod.pbj.script.Script;

public class DamageOverrideFeature extends ConditionalFeature {
        private final float value;
        private final boolean overrideOnly;

        public DamageOverrideFeature(
                        FeatureProvider owner,
                        Predicate<ConditionContext> predicate,
                        float value,
                        boolean overrideOnly) {
                super(owner, predicate);
                this.value = value;
                this.overrideOnly = overrideOnly;
        }

        public float getValue() {
                return value;
        }

        public boolean isOverrideOnly() {
                return overrideOnly;
        }

        public static float apply(ItemStack stack, float baseDamage) {
                List<Features.EnabledFeature> features =
                                Features.getEnabledFeatures(stack, DamageOverrideFeature.class);
                float damage = baseDamage;
                for (Features.EnabledFeature ef : features) {
                        DamageOverrideFeature feature = (DamageOverrideFeature)ef.feature();
                        if (feature.isOverrideOnly()) {
                                damage = feature.getValue();
                        } else {
                                damage += feature.getValue();
                        }
                }
                return damage;
        }

        @Override
        public @Nullable Script getScript() {
                return null;
        }

        public static class Builder implements FeatureBuilder<Builder, DamageOverrideFeature> {
                private Predicate<ConditionContext> condition = (ctx) -> true;
                private float value;
                private boolean overrideOnly = false;

                @Override
                public Builder withJsonObject(JsonObject obj) {
                        if (obj.has("condition")) {
                                condition = Conditions.fromJson(obj.getAsJsonObject("condition"));
                        }
                        value = JsonUtil.getJsonFloat(obj, "value");
                        overrideOnly = JsonUtil.getJsonBoolean(obj, "overrideOnly", false);
                        return this;
                }

                @Override
                public DamageOverrideFeature build(FeatureProvider owner) {
                        return new DamageOverrideFeature(owner, condition, value, overrideOnly);
                }
        }
}

