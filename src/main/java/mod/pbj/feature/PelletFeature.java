package mod.pbj.feature;

import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Pair;
import java.util.List;
import java.util.function.Predicate;
import mod.pbj.util.Conditions;
import mod.pbj.util.JsonUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import mod.pbj.script.Script;

public class PelletFeature extends ConditionalFeature {
        private final int pelletCount;
        private final double pelletSpread;

        public PelletFeature(
                        FeatureProvider owner,
                        Predicate<ConditionContext> predicate,
                        int pelletCount,
                        double pelletSpread) {
                super(owner, predicate);
                this.pelletCount = pelletCount;
                this.pelletSpread = pelletSpread;
        }

        public int getPelletCount() {
                return pelletCount;
        }

        public double getPelletSpread() {
                return pelletSpread;
        }

        @Override
        public java.util.List<Component> getDescriptions() {
                return java.util.List.of(
                        Component.translatable("description.pointblank.pellets").append(" " + this.pelletCount),
                        Component.translatable("description.pointblank.spread").append(" " + String.format("%.2f", this.pelletSpread))
                );
        }

        public static Pair<Integer, Double> apply(ItemStack stack, Pair<Integer, Double> base) {
                List<Features.EnabledFeature> features =
                                Features.getEnabledFeatures(stack, PelletFeature.class);
                int count = base.getFirst();
                double spread = base.getSecond();
                for (Features.EnabledFeature ef : features) {
                        PelletFeature feature = (PelletFeature)ef.feature();
                        count = feature.getPelletCount();
                        spread = feature.getPelletSpread();
                }
                return Pair.of(count, spread);
        }

        @Override
        public @Nullable Script getScript() {
                return null;
        }

        public static class Builder implements FeatureBuilder<Builder, PelletFeature> {
                private Predicate<ConditionContext> condition = (ctx) -> true;
                private int pelletCount;
                private double pelletSpread;

                @Override
                public Builder withJsonObject(JsonObject obj) {
                        if (obj.has("condition")) {
                                condition = Conditions.fromJson(obj.getAsJsonObject("condition"));
                        }
                        pelletCount = JsonUtil.getJsonInt(obj, "pelletCount");
                        pelletSpread = JsonUtil.getJsonDouble(obj, "pelletSpread", 1.0D);
                        return this;
                }

                @Override
                public PelletFeature build(FeatureProvider owner) {
                        return new PelletFeature(owner, condition, pelletCount, pelletSpread);
                }
        }
}

