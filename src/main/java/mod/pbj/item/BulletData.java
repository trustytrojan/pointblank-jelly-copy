package mod.pbj.item;

import com.google.gson.JsonObject;

/**
 * Data container for bullet behaviour.
 *
 * @param velocity  initial velocity of the bullet
 * @param inaccuracy inaccuracy multiplier
 * @param gravity    gravity modifier applied each tick
 * @param minSpeed   minimum speed the bullet can reach due to drag
 * @param drag       drag factor applied each tick (air resistance)
 */
public record BulletData(float velocity, float inaccuracy, float gravity, float minSpeed, float drag) {
        public static BulletData fromJson(JsonObject obj) {
                if (obj.has("bulletData"))
                        obj = obj.getAsJsonObject("bulletData");

                float velocity = obj.has("velocity") ? obj.get("velocity").getAsFloat() : 3f;
                float inaccuracy = obj.has("inaccuracy") ? obj.get("inaccuracy").getAsFloat() : 120.0f;
                float gravity = obj.has("gravity") ? obj.get("gravity").getAsFloat() : 0.02f;
                float minSpeed = obj.has("minSpeed") ? obj.get("minSpeed").getAsFloat() : 0f;
                float drag = obj.has("drag") ? obj.get("drag").getAsFloat() : 0.95f;
                return new BulletData(velocity, inaccuracy, gravity, minSpeed, drag);
        }
}
