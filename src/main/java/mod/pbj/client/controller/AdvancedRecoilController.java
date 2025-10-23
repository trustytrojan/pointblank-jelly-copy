package mod.pbj.client.controller;

import mod.pbj.client.GunClientState;
import mod.pbj.client.GunStateListener;
import mod.pbj.feature.RecoilFeature;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemDisplayContext;
import java.util.Random;

public class AdvancedRecoilController implements GunStateListener {
    private final Random random = new Random();

    private static final double BASELINE_RESET_THRESHOLD = 5.0;

    private final double verticalAmplitude;
    private final double verticalRecovery;
    private final double verticalSmoothness;
    private final double horizontalAmplitude;
    private final double horizontalRecovery;
    private final double horizontalSmoothness;
    private final double horizontalRandomness;
    private final String pattern;
    private final double baseApplyFactor;
    private double currentApplyFactor;

    private double accumulatedRecoilPitch = 0;
    private double accumulatedRecoilYaw = 0;


    private double remainingKickPitch = 0;
    private double remainingKickYaw = 0;

    private double remainingPitchToRecover = 0;
    private double remainingYawToRecover = 0;


    private float burstStartPitch;
    private float burstStartYaw;

    private long lastUpdateTime = -1L;
    
    // NOVA STATE MACHINE ROBUSTA
    private RecoilState currentState = RecoilState.IDLE;
    private boolean pendingRecoveryStart = false; // Flag para recovery pendente
    private int ticksSinceLastShot = 0; // Contador de ticks desde último disparo
    private static final int RECOVERY_DELAY_TICKS = 2; // Delay mínimo antes do recovery

    public AdvancedRecoilController(double verticalAmplitude, double verticalRecovery, double verticalSmoothness,
                                  double horizontalAmplitude, double horizontalRecovery, double horizontalSmoothness,
                                  double horizontalRandomness, String pattern, double baseApplyFactor) {
        this.verticalAmplitude = verticalAmplitude;
        this.verticalRecovery = verticalRecovery;
        this.verticalSmoothness = Mth.clamp(verticalSmoothness, 0.01, 1.0);
        this.horizontalAmplitude = horizontalAmplitude;
        this.horizontalRecovery = horizontalRecovery;
        this.horizontalSmoothness = Mth.clamp(horizontalSmoothness, 0.01, 1.0);
        this.horizontalRandomness = horizontalRandomness;
        this.pattern = pattern;
        this.baseApplyFactor = baseApplyFactor;
        this.currentApplyFactor = baseApplyFactor;
    }

    @Override
    public void onStartFiring(LivingEntity player, GunClientState state, ItemStack itemStack) {

        ticksSinceLastShot = 0;
        
        if (pendingRecoveryStart) {
            pendingRecoveryStart = false;
        }
        

        if (currentState == RecoilState.IDLE || currentState == RecoilState.RECOVERING) {
            transitionToFiring(player);
        } else if (currentState == RecoilState.FIRING) {

            checkBaselineReset(player);
        }


        // Split the recoil reduction 50/50 between vertical and horizontal axes
        float recoilModifier = RecoilFeature.getRecoilModifier(itemStack); // e.g., 0.8 reduces 20%
        double axisFactor = 0.5 * (1.0 + (double)recoilModifier); // 0.8 -> 0.9; 1.2 -> 1.1
        axisFactor = Mth.clamp(axisFactor, 0.0, 10.0);

        float vMul = 1.0f;
        float hMul = 1.0f;
        try {
            vMul = mod.pbj.feature.AdvancedRecoilModifierFeature.getEffectiveVerticalMultiplier(itemStack);
            hMul = mod.pbj.feature.AdvancedRecoilModifierFeature.getEffectiveHorizontalMultiplier(itemStack);
        } catch (Throwable ignored) {}

        double verticalKick = -verticalAmplitude * axisFactor * vMul;
        double horizontalKick = calculateHorizontalRecoil() * axisFactor * hMul;

        this.remainingKickPitch += verticalKick;
        this.remainingKickYaw += horizontalKick;

        accumulatedRecoilPitch += verticalKick;
        accumulatedRecoilYaw += horizontalKick;
    }

    @Override
    public void onUpdateState(LivingEntity player, GunClientState state) {

        if (currentState == RecoilState.FIRING) {
            ticksSinceLastShot++;
        }
        

        if (!state.isFiring() && currentState == RecoilState.FIRING) {
            
            pendingRecoveryStart = true;
        }
        

        if (pendingRecoveryStart && ticksSinceLastShot >= RECOVERY_DELAY_TICKS) {
            startRecovery(player);
            pendingRecoveryStart = false;
        }
    }

    @Override
    public void onRenderTick(LivingEntity player, GunClientState state, ItemStack itemStack,
                           ItemDisplayContext itemDisplayContext, float partialTicks) {

        long currentTime = System.nanoTime();
        double deltaSeconds = 0.0;
        if (lastUpdateTime != -1L) {
            deltaSeconds = (currentTime - lastUpdateTime) / 1_000_000_000.0;
        }
        lastUpdateTime = currentTime;

        if (deltaSeconds <= 0.0) {
            return;
        }

        // Update current apply factor based on features and base setting
        double applyFactor = this.baseApplyFactor;
        try {
            float mul = mod.pbj.feature.AdvancedRecoilModifierFeature.getEffectiveApplyFactorMultiplier(itemStack);
            applyFactor *= mul;
        } catch (Throwable ignored) {}
        this.currentApplyFactor = Mth.clamp(applyFactor, 0.0, 1.0);

        applySmoothRecoil(player, deltaSeconds);


        if (currentState == RecoilState.RECOVERING) {
            applyRecovery(player, deltaSeconds);
        }
    }

    private void transitionToFiring(LivingEntity player) {
        currentState = RecoilState.FIRING;
        burstStartPitch = player.getXRot();
        burstStartYaw = player.getYRot();
        ticksSinceLastShot = 0;
        

        remainingPitchToRecover = 0;
        remainingYawToRecover = 0;
    }
    
    private void checkBaselineReset(LivingEntity player) {

        if (player.getXRot() > burstStartPitch + BASELINE_RESET_THRESHOLD) {
            burstStartPitch = player.getXRot();
            accumulatedRecoilPitch = 0;
            
            if (Math.abs(player.getYRot() - burstStartYaw) > BASELINE_RESET_THRESHOLD) {
                burstStartYaw = player.getYRot();
                accumulatedRecoilYaw = 0;
            }
        }
    }

    private void startRecovery(LivingEntity player) {

        double maxTheoreticalPitchRecovery = -accumulatedRecoilPitch * verticalRecovery;
        double maxTheoreticalYawRecovery = -accumulatedRecoilYaw * horizontalRecovery;

        double currentPitchDisplacement = player.getXRot() - burstStartPitch;
        double currentYawDisplacement = player.getYRot() - burstStartYaw;
        

        double actualPitchToApply = calculateActualRecovery(maxTheoreticalPitchRecovery, currentPitchDisplacement);
        double actualYawToApply = calculateActualRecovery(maxTheoreticalYawRecovery, currentYawDisplacement);
        

        if (Math.signum(actualPitchToApply) != Math.signum(maxTheoreticalPitchRecovery) && maxTheoreticalPitchRecovery != 0) {
            actualPitchToApply = 0;
        }
        if (Math.signum(actualYawToApply) != Math.signum(maxTheoreticalYawRecovery) && maxTheoreticalYawRecovery != 0) {
            actualYawToApply = 0;
        }


        this.remainingPitchToRecover = actualPitchToApply;
        this.remainingYawToRecover = actualYawToApply;
        

        this.accumulatedRecoilPitch = 0;
        this.accumulatedRecoilYaw = 0;


        if (remainingPitchToRecover != 0 || remainingYawToRecover != 0) {
            currentState = RecoilState.RECOVERING;
        } else {
            currentState = RecoilState.IDLE;
        }
    }
    
    private double calculateActualRecovery(double maxTheoretical, double currentDisplacement) {
        if (maxTheoretical > 0) {
            return Math.min(maxTheoretical, -currentDisplacement);
        } else {
            return Math.max(maxTheoretical, -currentDisplacement);
        }
    }

    private void applySmoothRecoil(LivingEntity player, double deltaSeconds) {
        if (remainingKickPitch != 0 || remainingKickYaw != 0) {

            double factor = computeDeltaFactor(this.currentApplyFactor, deltaSeconds);

            double pitchToApply = remainingKickPitch * factor;
            double yawToApply = remainingKickYaw * factor;

            player.setXRot(player.getXRot() + (float)pitchToApply);
            player.setYRot(player.getYRot() + (float)yawToApply);

            remainingKickPitch -= pitchToApply;
            remainingKickYaw -= yawToApply;


            if (Math.abs(remainingKickPitch) < 0.001) remainingKickPitch = 0;
            if (Math.abs(remainingKickYaw) < 0.001) remainingKickYaw = 0;
        }
    }

    private void applyRecovery(LivingEntity player, double deltaSeconds) {
        double pitchRecoveryThisFrame = remainingPitchToRecover * computeDeltaFactor(verticalSmoothness, deltaSeconds);
        double yawRecoveryThisFrame = remainingYawToRecover * computeDeltaFactor(horizontalSmoothness, deltaSeconds);

        player.setXRot(player.getXRot() + (float)pitchRecoveryThisFrame);
        player.setYRot(player.getYRot() + (float)yawRecoveryThisFrame);

        remainingPitchToRecover -= pitchRecoveryThisFrame;
        remainingYawToRecover -= yawRecoveryThisFrame;


        if (Math.abs(remainingPitchToRecover) < 0.01 && Math.abs(remainingYawToRecover) < 0.01) {
            finishRecovery();
        }
    }

    private void finishRecovery() {
        currentState = RecoilState.IDLE;
        remainingPitchToRecover = 0;
        remainingYawToRecover = 0;
    }

    private double computeDeltaFactor(double basePerFrame, double deltaSeconds) {
        if (deltaSeconds <= 0.0) {
            return 0.0;
        }

        double clampedBase = Mth.clamp(basePerFrame, 0.0, 1.0);
        if (clampedBase == 0.0) {
            return 0.0;
        }

        double framesAt60Fps = deltaSeconds * 60.0;
        double remainingRatio = 1.0 - clampedBase;
        double factor = 1.0 - Math.pow(remainingRatio, framesAt60Fps);

        return Mth.clamp(factor, 0.0, 1.0);
    }

    private double calculateHorizontalRecoil() {
        double base = horizontalAmplitude;
        double randomFactor = (random.nextDouble() - 0.5) * 2 * horizontalRandomness;
        switch (pattern.toLowerCase()) {
            case "pull_right": return base + randomFactor;
            case "pull_left": return -base + randomFactor;
            default: return (random.nextBoolean() ? 1 : -1) * base + randomFactor;
        }
    }
    
    private enum RecoilState {
        IDLE,
        FIRING,
        RECOVERING
    }
}
