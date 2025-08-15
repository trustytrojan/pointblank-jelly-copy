package mod.pbj.feature;

import com.google.gson.JsonObject;
import mod.pbj.script.Script;
import mod.pbj.util.Conditions;
import mod.pbj.util.JsonUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

public class AttributeFeature extends ConditionalFeature {
	private final Script script;
	public final Attribute baseAttribute;
	public final AttributeModifier modifier;

	public AttributeFeature (
            FeatureProvider owner,
            Predicate<ConditionContext> predicate,
            @Nullable Script script,
			Attribute baseAttribute,
			AttributeModifier modifier
	) {
		super(owner, predicate);
		this.script = script;
        this.baseAttribute = baseAttribute;
        this.modifier = modifier;
    }

	@Override
	public List<Component> getDescriptions() {
		List<Component> components = new ArrayList<>();
		components.add(MutableComponent.create(
				Component.translatable(baseAttribute.getDescriptionId()).getContents()
		).append(": %s".formatted(getFormattedModifier(modifier))));
		return components;
	}

	private String getFormattedModifier(AttributeModifier modifier) {
		var string = switch (modifier.getOperation()) {
            case ADDITION -> "+ ";
            case MULTIPLY_BASE -> "base x ";
            case MULTIPLY_TOTAL -> "x ";
        };
		string += modifier.getAmount();
		return string;
	}

	@Override
	public @Nullable Script getScript() {
		return script;
	}

	public static class Builder implements FeatureBuilder<Builder, AttributeFeature> {
		private Predicate<ConditionContext> condition = (ctx) -> true;
		private Attribute baseAttribute;
		private AttributeModifier modifier;
		private Script script;

		public Builder() {}

		public Builder withCondition(Predicate<ConditionContext> condition) {
			this.condition = condition;
			return this;
		}

		public Builder withAttribute(Attribute attribute) {
			this.baseAttribute = attribute;
			return this;
		}

		public Builder withAttributeModifier(AttributeModifier attributeModifier) {
			this.modifier = attributeModifier;
			return this;
		}

		public Builder withScript(Script script) {
			this.script = script;
			return this;
		}

		public Builder withJsonObject(JsonObject obj) {
			if (obj.has("condition")) {
				this.withCondition(Conditions.fromJson(obj.getAsJsonObject("condition")));
			}

			Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(ResourceLocation.parse(JsonUtil.getJsonString(obj, "attribute")));
			if(attribute == null) throw new IllegalArgumentException("Attribute %s does not exist!".formatted(JsonUtil.getJsonString(obj, "attribute")));
			this.withAttribute(attribute);

			JsonObject modObj = obj.getAsJsonObject("modifier");

			var modifier = new AttributeModifier(
					UUID.randomUUID(),
					attribute.getDescriptionId(),
					modObj.get("amount").getAsDouble(),
					AttributeModifier.Operation.valueOf(modObj.get("operation").getAsString().toUpperCase())
			);
			this.withAttributeModifier(modifier);

			this.withScript(JsonUtil.getJsonScript(obj));
			return this;
		}

		public AttributeFeature build(FeatureProvider featureProvider) {
			return new AttributeFeature(
					featureProvider,
					condition,
					script,
					baseAttribute,
					modifier
			);
		}
	}
}
