package mod.pbj.client.controller;

import mod.pbj.client.GunClientState;
import mod.pbj.client.GunStateListener;
import mod.pbj.feature.RecoilFeature;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.Mth;

public class PlayerRecoilController implements GunStateListener {

        private static final double DEFAULT_RECOVERY_RATIO = 0.4;
        private static final double BASELINE_RESET_THRESHOLD = 5.0F;
        private static final double TARGET_FRAME_RATE = 60.0F;
        private static final double middleProgress = (double)1.0F - Math.sqrt(2.0F) / (double)2.0F;
        private int elapsedTime;
        private final double ticksPerTransition;
        private double progress;
        private double prevProgress;
        private boolean isForward;
	private double actualAmplitude;
	private final double amplitude;
	private double dPitch;
	private double dPitchResetRatio = 1.0F;
	private double startPitch;
	private final double maxPitch;
        private double initialPitch;
        private long startTime;
        private long nanoSecPerTransition;
        private final long resetDurationNano;
        private State currentState;

        private double recoveryRatio = DEFAULT_RECOVERY_RATIO;


        private double accumulatedRecoilPitch = 0.0;

        private float baselinePitch;

        private double peakPitchDuringBurst;

        private double remainingPitchToRecover = 0.0;

        private static final double RECOVERY_SMOOTHNESS = 0.25;

        private long lastResetUpdateTime = -1L;

	public PlayerRecoilController(double amplitude, double maxPitch, double duration) {
		this.currentState = PlayerRecoilController.State.IDLE;
		this.nanoSecPerTransition = (long)(duration * (double)1000000.0F);
		this.amplitude = amplitude;
		this.actualAmplitude = amplitude;
		this.ticksPerTransition = duration;
		this.maxPitch = -Math.abs(maxPitch);
		this.resetDurationNano = 200000000L;
	}

	public void onUpdateState(LivingEntity player, GunClientState state) {
		if ((double)this.elapsedTime < this.ticksPerTransition) {
			++this.elapsedTime;
		}
	}

	public void onRenderTick(
		LivingEntity player,
		GunClientState state,
		ItemStack itemStack,
		ItemDisplayContext itemDisplayContext,
		float partialTicks) {
                if (this.currentState != PlayerRecoilController.State.IDLE) {
                        this.reconcileManualCompensation(player);

                        if (this.currentState == PlayerRecoilController.State.RECOILING) {
                                this.updateBaseline(player);
                        }

                        this.prevProgress = this.progress;
                        this.progress = this.getProgress(state, partialTicks);


                        if (this.currentState == PlayerRecoilController.State.RECOILING && this.progress >= (double)1.0F) {

                                double recoveryDelta = this.computeRemainingRecovery(player);
                                if (Math.abs(recoveryDelta) < 1.0E-3) {
                                        this.currentState = PlayerRecoilController.State.IDLE;
                                        this.remainingPitchToRecover = 0.0;
                                        this.lastResetUpdateTime = -1L;
                                        this.peakPitchDuringBurst = this.baselinePitch;
                                } else {
                                        this.currentState = PlayerRecoilController.State.RESETTING;
                                        this.remainingPitchToRecover = recoveryDelta;
                                        this.lastResetUpdateTime = System.nanoTime();
                                }
                        }


                        if (this.currentState == PlayerRecoilController.State.RESETTING) {

                                long currentTime = System.nanoTime();
                                double deltaSeconds = 0.0;
                                if (this.lastResetUpdateTime != -1L) {
                                        deltaSeconds = (double)(currentTime - this.lastResetUpdateTime) / 1.0E9F;
                                }

                                this.lastResetUpdateTime = currentTime;

                                if (!(deltaSeconds <= 0.0)) {

                                        double smoothingFactor = this.computeRecoverySmoothing(deltaSeconds);

                                        double recoveryStep = this.remainingPitchToRecover * smoothingFactor;

                                        float prevPitch = player.getXRot();
                                        float newXRot = (float)(prevPitch - recoveryStep);

                                        player.setXRot(newXRot);

                                        this.accumulatedRecoilPitch -= recoveryStep;
                                        this.remainingPitchToRecover -= recoveryStep;

                                        if (Math.abs(this.remainingPitchToRecover) < 0.01) {
                                                this.currentState = PlayerRecoilController.State.IDLE;
                                                this.remainingPitchToRecover = 0.0;
                                                this.lastResetUpdateTime = -1L;
                                                this.peakPitchDuringBurst = this.baselinePitch;
                                        }
                                }
                        } else {

                                if (this.isForward && this.progress > middleProgress) {
                                        this.isForward = false;
				}

				double dProgress = this.progress - this.prevProgress;
				if (this.isForward) {
					this.dPitch = -this.actualAmplitude * dProgress / middleProgress;
				} else {
					this.dPitch =
						this.dPitchResetRatio * this.actualAmplitude * dProgress / ((double)1.0F - middleProgress);
                                }

                                float prevPitch = player.getXRot();
                                float newXRot = (float)((double)prevPitch + this.dPitch);


                                if (!this.isForward) {
                                        if ((double)newXRot < this.startPitch) {
                                                player.setXRot(newXRot);
                                                this.accumulatedRecoilPitch += this.dPitch;
                                        }
                                } else {
                                        player.setXRot(newXRot);
                                        this.accumulatedRecoilPitch += this.dPitch;
                                }

                                this.peakPitchDuringBurst = Math.min(this.peakPitchDuringBurst, player.getXRot());
                        }
                }
        }

        public void onStartFiring(LivingEntity player, GunClientState state, ItemStack itemStack) {
                this.isForward = true;
                this.currentState = PlayerRecoilController.State.RECOILING;
		this.elapsedTime = -1;
		this.startTime = System.nanoTime();
		this.startPitch = player.getXRot();
		this.progress = this.prevProgress = 0.0F;
                this.actualAmplitude = state.isAiming() ? this.amplitude * (double)0.5F : this.amplitude;
                this.actualAmplitude *= RecoilFeature.getRecoilModifier(itemStack);
                this.recoveryRatio = this.computeRecoveryRatio(this.actualAmplitude);


                if (state.getTotalUninterruptedShots() == 1) {
                        this.baselinePitch = player.getXRot();
                        this.accumulatedRecoilPitch = 0.0;
                        this.peakPitchDuringBurst = this.baselinePitch;
                }

                if (state.getTotalUninterruptedShots() <= 1 || this.startPitch > this.initialPitch) {
                        this.initialPitch = this.startPitch;
                }

		if (state.getTotalUninterruptedShots() > 1 &&
			!(Math.abs(this.startPitch - this.initialPitch) >= Math.abs(this.maxPitch))) {
			this.dPitchResetRatio = 0.1;
		} else {
                        this.dPitchResetRatio = 1.0F;
                }

                this.peakPitchDuringBurst = Math.min(this.peakPitchDuringBurst, this.startPitch);
                this.lastResetUpdateTime = -1L;
        }

	protected double getProgress(GunClientState gunClientState, float partialTicks) {
		double progress = (double)(System.nanoTime() - this.startTime) / (double)this.nanoSecPerTransition;
		if (progress > (double)1.0F) {
			progress = 1.0F;
		}

		return progress;
	}

        private enum State {
                IDLE,
                RECOILING,
                RESETTING;

                State() {}
        }

        private void reconcileManualCompensation(LivingEntity player) {
                float expectedPitch = this.baselinePitch + (float)this.accumulatedRecoilPitch;
                float manualDelta = player.getXRot() - expectedPitch;
                if (Math.abs(manualDelta) > 1.0E-4F) {
                        this.accumulatedRecoilPitch += manualDelta;
                        this.startPitch += manualDelta;
                        this.initialPitch += manualDelta;
                }
        }

        private void updateBaseline(LivingEntity player) {
                if (player.getXRot() > this.baselinePitch + BASELINE_RESET_THRESHOLD) {
                        this.baselinePitch = player.getXRot();
                        this.accumulatedRecoilPitch = 0.0;
                        this.peakPitchDuringBurst = this.baselinePitch;
                        this.startPitch = this.baselinePitch;
                        this.initialPitch = this.baselinePitch;
                }
        }

        private double computeRemainingRecovery(LivingEntity player) {
                if (player.getXRot() >= this.baselinePitch) {
                        return 0.0;
                }

                double clampedPeak = Math.min((double)this.peakPitchDuringBurst, (double)this.baselinePitch);
                double totalRecoil = clampedPeak - (double)this.baselinePitch;
                if (totalRecoil >= 0.0) {
                        return 0.0;
                }

                double targetPitch = (double)this.baselinePitch + totalRecoil * (1.0 - this.recoveryRatio);
                double currentPitch = player.getXRot();
                return currentPitch - targetPitch;
        }

        private double computeRecoverySmoothing(double deltaSeconds) {
                if (deltaSeconds <= 0.0) {
                        return 0.0;
                }

                double frames = deltaSeconds * TARGET_FRAME_RATE;
                double smoothingFactor = 1.0 - Math.pow(1.0 - RECOVERY_SMOOTHNESS, frames);
                return Mth.clamp(smoothingFactor, 0.0, 1.0);
        }

        private double computeRecoveryRatio(double shotAmplitude) {
                double absMaxPitch = Math.abs(this.maxPitch);
                if (!(absMaxPitch > 1.0E-4) || !(shotAmplitude > 1.0E-4)) {
                        return DEFAULT_RECOVERY_RATIO;
                }

                double ratio = shotAmplitude / (absMaxPitch + shotAmplitude);
                return Mth.clamp(ratio, 1.0E-3, 0.95);
        }
}
