package mod.pbj.feature;

import com.google.gson.JsonObject;
import mod.pbj.script.Script;
import mod.pbj.util.Conditions;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

public class DescriptionFeature extends ConditionalFeature {
    public MutableComponent text;

    public DescriptionFeature(FeatureProvider owner, Predicate<ConditionContext> predicate, MutableComponent text) {
        super(owner, predicate);
        this.text = text;
    }

    public Component getMutableDescription() {
        return text.withStyle(ChatFormatting.DARK_GRAY).withStyle(ChatFormatting.ITALIC);
    }

    @Override
    public @Nullable Script getScript() {
        return null;
    }

    public static class Builder implements FeatureBuilder<Builder, DescriptionFeature> {
        public Predicate<ConditionContext> predicate = ctx -> true;
        public MutableComponent text;

        @Override
        public Builder withJsonObject(JsonObject obj) {
            var txt = obj.get("text").getAsString();
            text = MutableComponent.create(Component.translatable(txt).getContents());

            if(obj.has("condition"))
                predicate = Conditions.fromJson(obj.get("condition"));

            return this;
        }

        @Override
        public DescriptionFeature build(FeatureProvider featureProvider) {
            return new DescriptionFeature(featureProvider, predicate, text);
        }
    }
}
