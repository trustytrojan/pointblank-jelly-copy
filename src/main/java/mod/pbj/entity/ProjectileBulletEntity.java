package mod.pbj.entity;

import mod.pbj.Config;
import mod.pbj.network.HitScanFireResponsePacket;
import mod.pbj.network.Network;
import mod.pbj.registry.SoundRegistry;
import mod.pbj.util.HitboxHelper;
import mod.pbj.util.MiscUtil;
import mod.pbj.util.SimpleHitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.*;
import net.minecraftforge.network.PacketDistributor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import static mod.pbj.item.GunItem.getItemStackId;

public class ProjectileBulletEntity extends Projectile {
        public static final EntityType<ProjectileBulletEntity> TYPE;
        private static final Logger LOGGER = LogManager.getLogger("pointblank");
	private int correlationId;
	public float speed;
	public float damage;
	public int time = 0;
	public int shotCount;
	public Vec3 initPos = new Vec3(0, 0, 0);
	public float maxDistance = 1500f;
	public float headshotMultiplier = 1.0f;
	public ItemStack gunStack;
	public static TagKey<Block> PASSABLE = BlockTags.create(ResourceLocation.fromNamespaceAndPath("pointblank", "passable"));
        public static TagKey<Block> BREAKABLE = BlockTags.create(ResourceLocation.fromNamespaceAndPath("pointblank", "breakable"));
        private static final EntityDataAccessor<Float> DATA_GRAVITY = SynchedEntityData.defineId(ProjectileBulletEntity.class, EntityDataSerializers.FLOAT);
        private static final EntityDataAccessor<Float> DATA_DRAG = SynchedEntityData.defineId(ProjectileBulletEntity.class, EntityDataSerializers.FLOAT);
        private static final EntityDataAccessor<Float> DATA_MIN_SPEED = SynchedEntityData.defineId(ProjectileBulletEntity.class, EntityDataSerializers.FLOAT);

        public void setBulletGravity(float gravity) {
                this.entityData.set(DATA_GRAVITY, gravity);
        }

        public float getBulletGravity() {
                return this.entityData.get(DATA_GRAVITY);
        }

        public void setBulletDrag(float drag) {
                this.entityData.set(DATA_DRAG, drag);
        }

        public float getBulletDrag() {
                return this.entityData.get(DATA_DRAG);
        }

        public void setMinSpeed(float minSpeed) {
                this.entityData.set(DATA_MIN_SPEED, minSpeed);
        }

        public float getMinSpeed() {
                return this.entityData.get(DATA_MIN_SPEED);
        }
	public ProjectileBulletEntity(Level world) {
		super(TYPE, world);
	}
	public ProjectileBulletEntity(EntityType<ProjectileBulletEntity> entityType, Level world) {
		super(entityType, world);
	}

	public ProjectileBulletEntity(
		EntityType<ProjectileBulletEntity> entityType, double x, double y, double z, Level world) {
		super(entityType, world);
		this.moveTo(x, y, z, this.getYRot(), this.getXRot());
		this.reapplyPosition();
    }

	public boolean checkLeftOwner() {
		Entity entity = this.getOwner();
		if (entity != null) {
			for (Entity entity1 : this.level().getEntities(
					 this,
					 this.getBoundingBox().expandTowards(this.getDeltaMovement()).inflate(1.0D),
					 (p_37272_) -> !p_37272_.isSpectator() && p_37272_.isPickable())) {
				if (entity1.getRootVehicle() == entity.getRootVehicle()) {
					return false;
				}
			}
		}

		return true;
	}

	protected boolean canHitEntity(Entity pTarget) {
		return super.canHitEntity(pTarget) && !pTarget.noPhysics;
	}

	public boolean isPickable() {
		return true;
	}

	public float getPickRadius() {
		return 1.0F;
	}

	public boolean shouldRenderAtSqrDistance(double pDistance) {
		double d0 = this.getBoundingBox().getSize() * 4.0D;
		if (Double.isNaN(d0)) {
			d0 = 4.0D;
		}

		d0 *= 64.0D;
		return pDistance < d0 * d0;
	}

	@Override
        protected void defineSynchedData() {
                this.entityData.define(DATA_GRAVITY, 0.03f);
                this.entityData.define(DATA_DRAG, 0.95f);
                this.entityData.define(DATA_MIN_SPEED, 0f);
        }

	@Override
	public void tick() {
		Entity entity = this.getOwner();
		if (this.level().isClientSide || (entity == null || !entity.isRemoved()) && this.level().hasChunkAt(this.blockPosition())) {
			super.tick();

			HitResult hitresult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
			if (hitresult.getType() != HitResult.Type.MISS && !net.minecraftforge.event.ForgeEventFactory.onProjectileImpact(this, hitresult)) {
				this.onHit(hitresult);
			}

                        this.checkInsideBlocks();
                        Vec3 vec3 = this.getDeltaMovement();
                        double d0 = this.getX() + vec3.x;
                        double d1 = this.getY() + vec3.y;
                        double d2 = this.getZ() + vec3.z;

                        if (LOGGER.isDebugEnabled()) {
                                LOGGER.debug("[{}] ProjectileBulletEntity pos={} vel={} speed={} gravity={}",
                                                this.level().isClientSide ? "CLIENT" : "SERVER",
                                                String.format(java.util.Locale.ROOT, "(%.3f, %.3f, %.3f)", d0, d1, d2),
                                                String.format(java.util.Locale.ROOT, "(%.3f, %.3f, %.3f)", vec3.x, vec3.y, vec3.z),
                                                String.format(java.util.Locale.ROOT, "%.3f", vec3.length()),
                                                String.format(java.util.Locale.ROOT, "%.3f", this.getBulletGravity()));
                        }

                        ProjectileUtil.rotateTowardsMovement(this, 0.2F);
                        float f = this.getBulletDrag();
                        if (this.isInWater()) {
                                for(int i = 0; i < 4; ++i) {
                                        this.level().addParticle(ParticleTypes.BUBBLE, d0 - vec3.x * 0.25D, d1 - vec3.y * 0.25D, d2 - vec3.z * 0.25D, vec3.x, vec3.y, vec3.z);
                                }

                                f = 0.8F;
                        }

                        Vec3 newVec = vec3.scale(f);
                        if (newVec.length() < this.getMinSpeed()) {
                                float min = this.getMinSpeed();
                                newVec = newVec.length() == 0 ? newVec : newVec.normalize().scale(min);
                        }
                        this.setDeltaMovement(newVec.x, newVec.y - this.getBulletGravity(), newVec.z);
                        this.setPos(d0, d1, d2);
                } else {
                        this.discard();
                }
        }

	public ProjectileBulletEntity(
		LivingEntity shooter,
		Level world,
		float damage,
		float speed,
		int shotCount,
		float maxDistance,
		float headshotMultiplier,
		ItemStack gunStack,
		int correlationId) {
		this(TYPE, shooter.getX(), shooter.getEyeY() - (double)0.1F, shooter.getZ(), world);
		this.setOwner(shooter);
		this.setRot(shooter.getYRot(), shooter.getXRot());

		this.damage = damage;
		this.speed = speed;
		this.shotCount = shotCount;
		this.initPos = new Vec3(shooter.getX(), shooter.getEyeY() - (double)0.1F, shooter.getZ());
		this.maxDistance = maxDistance;
		this.headshotMultiplier = headshotMultiplier;
		this.gunStack = gunStack;
		this.correlationId = correlationId;
	}

	public void setDamage(float damage) {
		this.damage = damage;
	}

	public float getDamage() {
		return damage;
	}

	static {
		TYPE = EntityType.Builder
				   .of((EntityType.EntityFactory<ProjectileBulletEntity>)ProjectileBulletEntity::new, MobCategory.MISC)
				   .noSummon()
				   .noSave()
				   .fireImmune()
				   .sized(0.0225F, 0.0225F)
				   .clientTrackingRange(256)
				   .canSpawnFarFromPlayer()
				   .setTrackingRange(512)
				   .updateInterval(1)
				   .setShouldReceiveVelocityUpdates(true)
				   .build("bullet");
	}

	@Override
	protected void onHit(HitResult pResult) {
		HitResult.Type hitresult$type = pResult.getType();
		if (hitresult$type == HitResult.Type.ENTITY) {
			this.onHitEntity((EntityHitResult)pResult);
			this.level().gameEvent(GameEvent.PROJECTILE_LAND, pResult.getLocation(), GameEvent.Context.of(this, null));
		} else if (hitresult$type == HitResult.Type.BLOCK) {
			BlockHitResult blockhitresult = (BlockHitResult)pResult;
			this.onHitBlock(blockhitresult);
			BlockPos blockpos = blockhitresult.getBlockPos();
			BlockState blockState = level().getBlockState(blockpos);
			if(blockState.is(BREAKABLE)) {
				level().destroyBlock(blockpos, true, getOwner());
				return;
			}
			if(blockState.is(PASSABLE)) {
				return;
			}
			this.level().gameEvent(GameEvent.PROJECTILE_LAND, blockpos, GameEvent.Context.of(this, this.level().getBlockState(blockpos)));
		}
	}

	@Override
	protected void onHitBlock(BlockHitResult pResult) {
		if(pResult.getLocation().distanceTo(initPos) >= this.maxDistance) {
			this.discard();
			return;
		}
		var blockState = level().getBlockState(pResult.getBlockPos());
		if(blockState.is(BREAKABLE)) {
			level().destroyBlock(pResult.getBlockPos(), true, getOwner());
			return;
		}
		if(blockState.is(PASSABLE)) {
			return;
		}

		super.onHitBlock(pResult);
		if (getOwner() != null && level() instanceof ServerLevel)
			for (ServerPlayer serverPlayer : ((ServerLevel)MiscUtil.getLevel(getOwner())).getPlayers((p) -> true)) {
				if (serverPlayer == getOwner() ||
					serverPlayer.distanceToSqr(getOwner()) < (maxDistance * maxDistance)) {
					Network.networkChannel.send(
						PacketDistributor.PLAYER.with(() -> serverPlayer),
						new HitScanFireResponsePacket(
							getOwner().getId(),
							getItemStackId(this.gunStack),
							serverPlayer.getInventory().findSlotMatchingItem(this.gunStack),
							this.correlationId,
							SimpleHitResult.fromHitResult(pResult),
							damage));
				}
			}
		this.playSound(
			level().getBlockState(pResult.getBlockPos()).getSoundType().getHitSound(),
			1f / shotCount,
			1.2F / (this.random.nextFloat() * 0.2F + 0.9F));

		RandomSource source = RandomSource.create();
		double d0 = pResult.getLocation().x;
		double d1 = pResult.getLocation().y;
		double d2 = pResult.getLocation().z;
		double d3 = d0 - (double)pResult.getBlockPos().getX() - 0.5D;
		double d5 = d2 - (double)pResult.getBlockPos().getZ() - 0.5D;
		double d6 = Math.max(Math.abs(d3), Math.abs(d5));
		d0 = (double)pResult.getBlockPos().getX() + 0.5D + d3 / d6 * 0.5D;
		d2 = (double)pResult.getBlockPos().getZ() + 0.5D + d5 / d6 * 0.5D;
		float f = (float)Mth.ceil(this.damage);
		double d4 = Math.min(0.2F + f / 15.0F, 2.5D);
		int i = (int)(15.0D * d4);

		if(level() instanceof ServerLevel sv)
			for (int j = 0; j < i; j++) {
				sv.sendParticles(
						new BlockParticleOption(ParticleTypes.BLOCK, blockState).setPos(pResult.getBlockPos()),
						d0,
						d1,
						d2,
						1,
						source.nextBoolean() ? source.nextDouble() / 4 : -source.nextDouble() / 4,
						((double) j / i) / 2.0D,
						source.nextBoolean() ? source.nextDouble() / 4 : -source.nextDouble() / 4,
						0.15
				);
			}
	}

	@Override
	protected void onHitEntity(EntityHitResult pResult) {
		if(pResult.getLocation().distanceTo(initPos) >= this.maxDistance) {
			this.discard();
			return;
		}

		Entity entity = pResult.getEntity();
		AABB boundingBox = HitboxHelper.getFixedBoundingBox(entity, this.getOwner());
		Vec3 startVec = this.position();
		Vec3 endVec = startVec.add(this.getDeltaMovement());
		Vec3 hitPos = boundingBox.clip(startVec, endVec).orElse(null);
		double headshotmulti = 1.0;
		if (hitPos != null) {
			if (getOwner() != null && level() instanceof ServerLevel)
				for (ServerPlayer serverPlayer : ((ServerLevel)MiscUtil.getLevel(getOwner())).getPlayers((p) -> true)) {
					if (serverPlayer == getOwner() ||
						serverPlayer.distanceToSqr(getOwner()) < (maxDistance * maxDistance)) {
						Network.networkChannel.send(
							PacketDistributor.PLAYER.with(() -> serverPlayer),
							new HitScanFireResponsePacket(
								getOwner().getId(),
								getItemStackId(this.gunStack),
								serverPlayer.getInventory().findSlotMatchingItem(this.gunStack),
								this.correlationId,
								SimpleHitResult.fromHitResult(pResult),
								damage));
					}
				}

			Vec3 hitBoxPos = hitPos.subtract(entity.position());

			boolean headshot = false;
			float eyeHeight = entity.getEyeHeight();
			if (entity instanceof Player && Config.PLAYERHEADSHOTS.get()) {
				if ((double)eyeHeight - 0.25 < hitBoxPos.y && hitBoxPos.y < (double)eyeHeight + 0.25) {
					headshot = true;
					headshotmulti = headshotMultiplier;
				}
			}

			if (!(entity instanceof Player) && Config.MOBHEADSHOTS.get()) {
				if ((double)eyeHeight - 0.25 < hitBoxPos.y && hitBoxPos.y < (double)eyeHeight + 0.25) {
					headshot = true;
					headshotmulti = headshotMultiplier;
				}
			}

			DamageSource damageSource =
				pResult.getEntity().damageSources().mobProjectile(this, (LivingEntity)this.getOwner());
			if (headshot)
				level().playSound(
					null,
					entity.blockPosition(),
					SoundRegistry.HIT_HEADSHOT.get(),
					SoundSource.HOSTILE,
					0.8f / shotCount,
					1.0f);

			pResult.getEntity().hurt(damageSource, (float)(damage * headshotmulti));
			// Lower invulnerability for gun firing (Full auto more viable)
			pResult.getEntity().invulnerableTime = Config.iframes;
			this.discard();
		}
	}
}
