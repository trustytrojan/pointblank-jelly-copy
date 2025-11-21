package mod.pbj.util;

import com.eliotlash.mclib.math.IValue;
import com.eliotlash.mclib.math.functions.Function;
import software.bernie.geckolib.core.molang.LazyVariable;
import software.bernie.geckolib.core.molang.MolangParser;

public final class Molang {
    public static final String AMMO = "pbj.ammo";
    public static final String FIREMODE = "pbj.firemode";
    public static final String FIRETICKS = "pbj.fireticks";
    public static final String TOTALSHOTS = "pbj.totalshots";
    public static final String AIMING = "pbj.aiming";
    public static final String AIMPROG = "pbj.aimprog";
    public static final String HEADBOB = "pbj.headbob";
    public static final String HEADROTX = "pbj.headrotx";
    public static final String HEADROTY = "pbj.headroty";
    public static final String CRAWLING = "pbj.crawl";
    public static final String CROUCHING = "pbj.crouch";
    private static volatile boolean initialized = false;

    public static void init() {
        if (initialized) {
            return;
        }

        synchronized (Molang.class) {
            if (initialized) {
                return;
            }

            MolangParser parser = MolangParser.INSTANCE;
            parser.register(new LazyVariable(AMMO, 0));
            parser.register(new LazyVariable(FIREMODE, 0));
            parser.register(new LazyVariable(FIRETICKS, 0));
            parser.register(new LazyVariable(TOTALSHOTS, 0));
            parser.register(new LazyVariable(AIMING, 0));
            parser.register(new LazyVariable(HEADBOB, 0));
            parser.register(new LazyVariable(HEADROTX, 0));
            parser.register(new LazyVariable(HEADROTY, 0));
            parser.register(new LazyVariable(CROUCHING, 0));
            parser.register(new LazyVariable(CRAWLING, 0));
            parser.functions.put("pbj.e_inoutquart", MolangFunctions.InOutQuart.class);
            initialized = true;
        }
    }

    public static class MolangFunctions {
        public static class BounceEasing extends Function {

            public BounceEasing(IValue[] values, String name) throws Exception {
                super(values, name);
            }

            @Override
            public int getRequiredArguments() {
                return 1;
            }

            @Override
            public double get() {
                var x = Math.pow(this.getArg(0), 3);
                final double c4 = (2 * Math.PI) / 3;

                return x == 0 ? 0 :
                        x == 1 ? 1 :
                                Math.pow(2, -10 * x) * Math.sin((x * 10 - 0.75) * c4) + 1;
            }
        }

        public static class OutBackEasing extends Function {

            public OutBackEasing(IValue[] values, String name) throws Exception {
                super(values, name);
            }

            @Override
            public int getRequiredArguments() {
                return 1;
            }

            @Override
            public double get() {
                var x = this.getArg(0);
                var c1 = 1.70158;
                var c3 = c1 + 1;

                return 1 + c3 * Math.pow(x - 1, 3) + c1 * Math.pow(x - 1, 2);
            }
        }

        public static class InOutQuart extends Function {

            public InOutQuart(IValue[] values, String name) throws Exception {
                super(values, name);
            }

            @Override
            public int getRequiredArguments() {
                return 1;
            }

            @Override
            public double get() {
                var x = this.getArg(0);
                return x < 0.5 ? 8 * x * x * x * x : 1 - Math.pow(-2 * x + 2, 4) / 2;
            }
        }
    }
}
