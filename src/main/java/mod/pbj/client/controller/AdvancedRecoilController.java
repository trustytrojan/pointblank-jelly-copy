package mod.pbj.client.controller;

import mod.pbj.client.GunClientState;
import mod.pbj.client.GunStateListener;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemDisplayContext;
import java.util.Random;

public class AdvancedRecoilController implements GunStateListener {
    private final Random random = new Random();

    // --- NOVO: Limiar para o reset do ponto base ---
    // Se o jogador mover a mira para baixo mais do que este valor (em graus) em relação ao ponto base,
    // o ponto base será redefinido para a nova posição.
    private static final double BASELINE_RESET_THRESHOLD = 5.0;
    // ------

    // Parâmetros de configuração
    private final double verticalAmplitude;
    private final double verticalRecovery;
    private final double verticalSmoothness;
    private final double horizontalAmplitude;
    private final double horizontalRecovery;
    private final double horizontalSmoothness;
    private final double horizontalRandomness;
    private final String pattern;

    // Sistema de "Dívida de Recuo"
    private double accumulatedRecoilPitch = 0;
    private double accumulatedRecoilYaw = 0;

    // Lógica de Recuperação Dinâmica
    private double remainingPitchToRecover = 0;
    private double remainingYawToRecover = 0;
    private float burstStartPitch;
    private float burstStartYaw;
    private boolean isInBurst = false;

    // NOVAS VARIÁVEIS PARA SUAVIZAÇÃO
    private double remainingKickPitch = 0;
    private double remainingKickYaw = 0;
    
    // Estado
    private State currentState = State.IDLE;

    public AdvancedRecoilController(double verticalAmplitude, double verticalRecovery, double verticalSmoothness,
                                  double horizontalAmplitude, double horizontalRecovery, double horizontalSmoothness,
                                  double horizontalRandomness, String pattern) {
        this.verticalAmplitude = verticalAmplitude;
        this.verticalRecovery = verticalRecovery;
        this.verticalSmoothness = Mth.clamp(verticalSmoothness, 0.01, 1.0);
        this.horizontalAmplitude = horizontalAmplitude;
        this.horizontalRecovery = horizontalRecovery;
        this.horizontalSmoothness = Mth.clamp(horizontalSmoothness, 0.01, 1.0);
        this.horizontalRandomness = horizontalRandomness;
        this.pattern = pattern;
    }

    @Override
    public void onStartFiring(LivingEntity player, GunClientState state, ItemStack itemStack) {
        if (!isInBurst) {
            burstStartPitch = player.getXRot();
            burstStartYaw = player.getYRot();
            isInBurst = true;
        } else {
            // --- NOVA LÓGICA DE RESET DE PONTO BASE DINÂMICO ---
            // Verifica se o jogador moveu a mira significativamente para baixo.
            // No Minecraft, um valor de XRot MAIOR significa que a mira está MAIS BAIXO.
            if (player.getXRot() > burstStartPitch + BASELINE_RESET_THRESHOLD) {
                // O jogador redefiniu sua mira. Atualizamos o ponto base.
                burstStartPitch = player.getXRot();
                // E "perdoamos" a dívida de recuo acumulada até agora.
                accumulatedRecoilPitch = 0;
                
                //These comments are just to help me remember key points
                //but if they get in the way, I’ll keep them in a private text file instead.
                // Fazemos o mesmo para o eixo horizontal para consistência
                if(Math.abs(player.getYRot() - burstStartYaw) > BASELINE_RESET_THRESHOLD) {
                    burstStartYaw = player.getYRot();
                    accumulatedRecoilYaw = 0;
                }
            }
            // --- FIM ---
        }

        double verticalKick = -verticalAmplitude;
        double horizontalKick = calculateHorizontalRecoil();

        // Em vez de aplicar o recuo aqui, armazene-o para suavização.
        this.remainingKickPitch += verticalKick;
        this.remainingKickYaw += horizontalKick;

        accumulatedRecoilPitch += verticalKick;
        accumulatedRecoilYaw += horizontalKick;
    }

    @Override
    public void onUpdateState(LivingEntity player, GunClientState state) {
        if (!state.isFiring() && isInBurst) {
            startReset(player);
            isInBurst = false;
        }
    }

    @Override
    public void onRenderTick(LivingEntity player, GunClientState state, ItemStack itemStack,
                           ItemDisplayContext itemDisplayContext, float partialTicks) {
        // LÓGICA DE SUAVIZAÇÃO DE RECOIL
        if (remainingKickPitch != 0 || remainingKickYaw != 0) {
            // Aplica 50% do recuo remanescente a cada tique. Ajuste o valor 0.5 para a sensação desejada.
            double pitchToApply = remainingKickPitch * 0.15;
            double yawToApply = remainingKickYaw * 0.15;

            player.setXRot(player.getXRot() + (float)pitchToApply);
            player.setYRot(player.getYRot() + (float)yawToApply);

            remainingKickPitch -= pitchToApply;
            remainingKickYaw -= yawToApply;

            // Se o restante for muito pequeno, zere-o para evitar pequenos movimentos fantasmas.
            if (Math.abs(remainingKickPitch) < 0.001) remainingKickPitch = 0;
            if (Math.abs(remainingKickYaw) < 0.001) remainingKickYaw = 0;
        }

        if (currentState != State.RESETTING) return;

        double pitchRecoveryThisFrame = remainingPitchToRecover * verticalSmoothness;
        double yawRecoveryThisFrame = remainingYawToRecover * horizontalSmoothness;

        player.setXRot(player.getXRot() + (float)pitchRecoveryThisFrame);
        player.setYRot(player.getYRot() + (float)yawRecoveryThisFrame);

        remainingPitchToRecover -= pitchRecoveryThisFrame;
        remainingYawToRecover -= yawRecoveryThisFrame;

        if (Math.abs(remainingPitchToRecover) < 0.01 && Math.abs(remainingYawToRecover) < 0.01) {
            reset();
        }
    }

    private void startReset(LivingEntity player) {
        double maxTheoreticalPitchRecovery = -accumulatedRecoilPitch * verticalRecovery;
        double maxTheoreticalYawRecovery = -accumulatedRecoilYaw * horizontalRecovery;

        double currentPitchDisplacement = player.getXRot() - burstStartPitch;
        double currentYawDisplacement = player.getYRot() - burstStartYaw;
        
        double actualPitchToApply;
        if (maxTheoreticalPitchRecovery > 0) {
            actualPitchToApply = Math.min(maxTheoreticalPitchRecovery, -currentPitchDisplacement);
        } else {
            actualPitchToApply = Math.max(maxTheoreticalPitchRecovery, -currentPitchDisplacement);
        }
        
        double actualYawToApply;
        if (maxTheoreticalYawRecovery > 0) {
            actualYawToApply = Math.min(maxTheoreticalYawRecovery, -currentYawDisplacement);
        } else {
            actualYawToApply = Math.max(maxTheoreticalYawRecovery, -currentYawDisplacement);
        }
        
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
            currentState = State.RESETTING;
        }
    }

    private void reset() {
        currentState = State.IDLE;
        remainingPitchToRecover = 0;
        remainingYawToRecover = 0;
        isInBurst = false;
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
    
    private enum State {
        IDLE,
        RESETTING
    }
}