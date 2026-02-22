package mod.pbj;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class PbjCommand {
    private static final Map<String, Double> namedValues = new ConcurrentHashMap<>();

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pbj")
            .requires(source -> source.hasPermission(2)) // Require OP permission
            .then(Commands.argument("name", StringArgumentType.word())
                .executes(ctx -> getValue(ctx))
                .then(Commands.argument("value", DoubleArgumentType.doubleArg())
                    .executes(ctx -> setValue(ctx))
                )
            )
        );
    }

    private static int getValue(CommandContext<CommandSourceStack> ctx) {
        String name = StringArgumentType.getString(ctx, "name");
        Double value = namedValues.get(name);
        
        if (value == null) {
            ctx.getSource().sendFailure(Component.literal("§c[PBJ] No value set for: " + name));
        } else {
            ctx.getSource().sendSuccess(() -> Component.literal("§a[PBJ] " + name + " = " + value), false);
        }
        
        return 1;
    }

    private static int setValue(CommandContext<CommandSourceStack> ctx) {
        String name = StringArgumentType.getString(ctx, "name");
        double value = DoubleArgumentType.getDouble(ctx, "value");
        
        namedValues.put(name, value);
        ctx.getSource().sendSuccess(() -> Component.literal("§a[PBJ] Set " + name + " = " + value), true);
        
        return 1;
    }

    public static double get(String name, double defaultValue) {
        return namedValues.getOrDefault(name, defaultValue);
    }

    public static boolean getBoolean(String name, boolean defaultValue) {
        Double value = namedValues.get(name);
        if (value == null) return defaultValue;
        return value != 0.0;
    }
}