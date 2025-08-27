package mod.pbj.feature;

import com.google.gson.JsonObject;
import java.util.function.Predicate;
import mod.pbj.script.Script;
import mod.pbj.util.Conditions;
import mod.pbj.util.JsonUtil;
import org.jetbrains.annotations.Nullable;

public class BulletModifierFeature extends ConditionalFeature {
	private final float velocity;
        private final float gravity;
        private final float inaccuracy;
        private final float minSpeed;
        private final float drag;
        private final Script script;

	public BulletModifierFeature(
		FeatureProvider owner,
		Predicate<ConditionContext> predicate,
		float velocity,
                float gravity,
                float inaccuracy,
                float minSpeed,
                float drag,
                Script script) {
                super(owner, predicate);
                this.velocity = velocity;
                this.gravity = gravity;
                this.inaccuracy = inaccuracy;
                this.minSpeed = minSpeed;
                this.drag = drag;
                this.script = script;
        }

	public float getVelocityModifier() {
		return velocity;
	}

	public float getGravityModifier() {
		return gravity;
	}

	public float getInaccuracyModifier() {
		return inaccuracy;
	}

        public float getMinSpeedModifier() {
                return minSpeed;
        }

        public float getDragModifier() {
                return drag;
        }

	@Override
	public @Nullable Script getScript() {
		return script;
	}

	public static class Builder implements FeatureBuilder<Builder, BulletModifierFeature> {
		private Predicate<ConditionContext> predicate = (ctx) -> true;
		private float velocity = 0f;
		private float gravity = 0f;
                private float inaccuracy = 0f;
                private float minSpeed = 0f;
                private float drag = 0f;
                private Script script = null;

		public Builder withJsonObject(JsonObject obj) {
			if (obj.has("condition"))
				this.predicate = Conditions.fromJson(obj.getAsJsonObject("condition"));

			this.velocity = JsonUtil.getJsonFloat(obj, "velocity", 0f);
			this.gravity = JsonUtil.getJsonFloat(obj, "gravity", 0f);
                        this.inaccuracy = JsonUtil.getJsonFloat(obj, "inaccuracy", 0f);
                        this.minSpeed = JsonUtil.getJsonFloat(obj, "minSpeed", 0f);
                        this.drag = JsonUtil.getJsonFloat(obj, "drag", 0f);
                        this.script = JsonUtil.getJsonScript(obj);

			return this;
		}

		@Override
		public BulletModifierFeature build(FeatureProvider owner) {
                        return new BulletModifierFeature(
                                owner, predicate, velocity, gravity, inaccuracy, minSpeed, drag, script);
                }
        }
}
