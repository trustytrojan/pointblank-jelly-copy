package mod.pbj.util;

import com.google.common.collect.Multimap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;

public final class GunAttributeHelper {
        private GunAttributeHelper() {}

        public static double getPercentModifier(ItemStack stack, Attribute attribute) {
                if (stack.isEmpty() || attribute == null) {
                        return 0.0D;
                }

                Multimap<Attribute, AttributeModifier> modifiers =
                                stack.getAttributeModifiers(EquipmentSlot.MAINHAND);
                return getPercentModifier(modifiers, attribute);
        }

        public static double getPercentModifier(
                        Multimap<Attribute, AttributeModifier> modifiers, Attribute attribute) {
                if (modifiers == null || attribute == null || !modifiers.containsKey(attribute)) {
                        return 0.0D;
                }

                return computePercent(modifiers.get(attribute));
        }

        private static double computePercent(Collection<AttributeModifier> modifiers) {
                double base = 1.0D;
                double addition = 0.0D;
                double multiplyBase = 0.0D;
                double multiplyTotal = 1.0D;

                for (AttributeModifier modifier : modifiers) {
                        if (modifier == null) {
                                continue;
                        }
                        switch (modifier.getOperation()) {
                                case ADDITION -> addition += modifier.getAmount();
                                case MULTIPLY_BASE -> multiplyBase += modifier.getAmount();
                                case MULTIPLY_TOTAL -> multiplyTotal += modifier.getAmount();
                        }
                }

                double result = (base + addition) * (1.0D + multiplyBase) * (1.0D + multiplyTotal);
                return result - 1.0D;
        }
}
