package mod.pbj.feature;

import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import mod.pbj.script.Script;
import mod.pbj.util.Conditions;

import java.util.List;
import java.util.function.Predicate;

/**
 * Modifies AdvancedRecoilController parameters multiplicatively.
 * - Multiplies vertical and horizontal amplitudes independently
 * - Multiplies the per-frame apply factor used to apply remaining kick smoothly
 */
public class AdvancedRecoilModifierFeature extends ConditionalFeature {
    private final float verticalMultiplier;
    private final float horizontalMultiplier;
    private final float applyFactorMultiplier; // multiplier for per-frame apply factor

    public AdvancedRecoilModifierFeature(
            FeatureProvider owner,
            Predicate<ConditionContext> predicate,
            float verticalMultiplier,
            float horizontalMultiplier,
            float applyFactorMultiplier) {
        super(owner, predicate);
        this.verticalMultiplier = verticalMultiplier;
        this.horizontalMultiplier = horizontalMultiplier;
        this.applyFactorMultiplier = applyFactorMultiplier;
    }

    public float getVerticalMultiplier() { return verticalMultiplier; }
    public float getHorizontalMultiplier() { return horizontalMultiplier; }
    public float getApplyFactorMultiplier() { return applyFactorMultiplier; }

    @Override
    public @Nullable Script getScript() { return null; }

    @Override
    public Component getDescription() {
        // Show concise multipliers
        String vStr = String.format("x%.2f", verticalMultiplier);
        String hStr = String.format("x%.2f", horizontalMultiplier);
        String aStr = String.format("x%.2f", applyFactorMultiplier);
        return Component.translatable("description.pointblank.advrecoil.modifier")
                .append(" V:").append(vStr)
                .append(" H:").append(hStr)
                .append(" A:").append(aStr);
    }

    // Utilities used by controller
    public static float getEffectiveVerticalMultiplier(ItemStack stack) {
        List<Features.EnabledFeature> features = Features.getEnabledFeatures(stack, AdvancedRecoilModifierFeature.class);
        float mul = 1.0f;
        for (Features.EnabledFeature ef : features) {
            AdvancedRecoilModifierFeature f = (AdvancedRecoilModifierFeature) ef.feature();
            mul *= f.getVerticalMultiplier();
        }
        return Mth.clamp(mul, 0.0f, 10.0f);
    }

    public static float getEffectiveHorizontalMultiplier(ItemStack stack) {
        List<Features.EnabledFeature> features = Features.getEnabledFeatures(stack, AdvancedRecoilModifierFeature.class);
        float mul = 1.0f;
        for (Features.EnabledFeature ef : features) {
            AdvancedRecoilModifierFeature f = (AdvancedRecoilModifierFeature) ef.feature();
            mul *= f.getHorizontalMultiplier();
        }
        return Mth.clamp(mul, 0.0f, 10.0f);
    }

    public static float getEffectiveApplyFactorMultiplier(ItemStack stack) {
        List<Features.EnabledFeature> features = Features.getEnabledFeatures(stack, AdvancedRecoilModifierFeature.class);
        float mul = 1.0f;
        for (Features.EnabledFeature ef : features) {
            AdvancedRecoilModifierFeature f = (AdvancedRecoilModifierFeature) ef.feature();
            mul *= f.getApplyFactorMultiplier();
        }
        return Mth.clamp(mul, 0.0f, 10.0f);
    }

    public static class Builder implements FeatureBuilder<Builder, AdvancedRecoilModifierFeature> {
        private Predicate<ConditionContext> condition = (ctx) -> true;
        private float verticalMultiplier = 1.0f;
        private float horizontalMultiplier = 1.0f;
        private float applyFactorMultiplier = 1.0f;

        @Override
        public Builder withJsonObject(JsonObject obj) {
            if (obj.has("condition")) {
                condition = Conditions.fromJson(obj.getAsJsonObject("condition"));
            }
            if (obj.has("verticalMultiplier"))
                verticalMultiplier = obj.get("verticalMultiplier").getAsFloat();
            if (obj.has("horizontalMultiplier"))
                horizontalMultiplier = obj.get("horizontalMultiplier").getAsFloat();
            if (obj.has("applyFactorMultiplier"))
                applyFactorMultiplier = obj.get("applyFactorMultiplier").getAsFloat();
            return this;
        }

        @Override
        public AdvancedRecoilModifierFeature build(FeatureProvider owner) {
            return new AdvancedRecoilModifierFeature(owner, condition, verticalMultiplier, horizontalMultiplier, applyFactorMultiplier);
        }
    }
}
