package mod.pbj;

import mod.pbj.client.ClientEventHandler;
import mod.pbj.client.GunClientState;
import mod.pbj.client.effect.EffectBuilder;
import mod.pbj.client.effect.EffectLauncher;
import mod.pbj.crafting.PointBlankRecipeProvider;
import mod.pbj.entity.ItemsAndEmeraldsToItems;
import mod.pbj.event.AttachmentRemovedEvent;
import mod.pbj.feature.Features;
import mod.pbj.feature.SlotFeature;
import mod.pbj.item.AmmoItem;
import mod.pbj.item.FireModeInstance;
import mod.pbj.item.GunItem;
import mod.pbj.item.ThrowableItem;
import mod.pbj.network.ClientBoundPlayerDataSyncPacket;
import mod.pbj.network.Network;
import mod.pbj.registry.*;
import mod.pbj.script.ScriptParser;
import mod.pbj.util.*;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.Containers;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.living.LivingSwapItemsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.network.PacketDistributor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import software.bernie.geckolib.GeckoLib;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Mod("pointblank")
public class PointBlankJelly {
	public static final Logger LOGGER = LogManager.getLogger("pointblank");
	public ExtensionRegistry extensionRegistry;
	private static final ServerTaskScheduler scheduler = new ServerTaskScheduler();
	private final Random random = new Random();
	public static PointBlankJelly instance;
	public static IEventBus modEventBus;
	public PointBlankJelly() {
		instance = this;
		modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
		LOGGER.info("Loading mod {}", "pointblank");
		ModLoadingContext.get().registerConfig(Type.COMMON, Config.SPEC);
		GeckoLib.initialize();

		FeatureTypeRegistry.init();
		JarManager.init();
		this.extensionRegistry = new ExtensionRegistry();
		Dist side = FMLLoader.getDist();
		this.extensionRegistry.discoverExtensions(side.isClient() ? PackType.CLIENT_RESOURCES : PackType.SERVER_DATA);
		ExtensionRegistry.registerItemsFromExtensions(this.extensionRegistry, modEventBus);
		ParticleRegistry.PARTICLES.register(modEventBus);
		SoundRegistry.SOUNDS.register(modEventBus);
                AttributeRegistry.ATTRIBUTES.register(modEventBus);
                ItemRegistry.ITEMS.register(modEventBus);
		ItemRegistry.TABS.register(modEventBus);
		BlockEntityRegistry.BLOCK_ENTITY_TYPES.register(modEventBus);
		BlockRegistry.BLOCKS.register(modEventBus);
		VillagerRegistry.POI_TYPES.register(modEventBus);
		VillagerRegistry.PROFESSIONS.register(modEventBus);
		EntityRegistry.ENTITIES.register(modEventBus);
		MenuRegistry.MENU_TYPES.register(modEventBus);
		RecipeTypeRegistry.RECIPE_TYPES.register(modEventBus);
		RecipeTypeRegistry.RECIPE_SERIALIZERS.register(modEventBus);
		ItemRegistry.ITEMS.complete();

		ScriptParser.runScripts(modEventBus);
		modEventBus.addListener(this::commonSetup);
		modEventBus.addListener(this::clientSetup);
		modEventBus.addListener(this::loadComplete);
		modEventBus.addListener(this::onAddPackFinder);
		modEventBus.addListener(this::onGatherData);
		MinecraftForge.EVENT_BUS.register(this);
		Network.setupNetworkChannel();
	}

	public static <E extends Event> void registerEvent(Consumer<E> event) {
		modEventBus.addListener(event);
	}

	public static ServerTaskScheduler getTaskScheduler() {
		return scheduler;
	}

	private void commonSetup(FMLCommonSetupEvent event) {}

	private void onGatherData(GatherDataEvent event) {
		DataGenerator generator = event.getGenerator();
		PackOutput output = generator.getPackOutput();
		generator.addProvider(event.includeServer(), new PointBlankRecipeProvider(output));
	}

	@SubscribeEvent
	public void onSwapHands(LivingSwapItemsEvent.Hands event) {
		ItemStack toOffhand = event.getItemSwappedToOffHand();
		if (toOffhand != null &&
			(toOffhand.getItem() instanceof GunItem || toOffhand.getItem() instanceof ThrowableItem)) {
			event.setCanceled(true);
		}
	}

	@SubscribeEvent
	public void onExplosionStart(ExplosionEvent.Start explosionStart) {}

	@SubscribeEvent
	public void onServerStarted(ServerStartedEvent event) {
		MinecraftServer server = event.getServer();
		server.addTickable(scheduler);
	}

	@SubscribeEvent
	public void onServerAboutToStartEvent(ServerAboutToStartEvent event) {
		VillagerRegistry.registerStructures(event.getServer());
	}

	private void clientSetup(FMLClientSetupEvent event) {
		MinecraftForge.EVENT_BUS.register(new ClientEventHandler());
	}

	private void onAddPackFinder(AddPackFindersEvent event) {
		event.addRepositorySource(this.extensionRegistry.getRepositorySource());
	}

	private void loadComplete(FMLLoadCompleteEvent event) {}

        @SubscribeEvent
        public void onVillagerTradesEvent(VillagerTradesEvent event) {
                if (event.getType() == VillagerRegistry.ARMS_DEALER_PROFESSION.get()) {
                        for (Map.Entry<String, Supplier<? extends Item>> e : ItemRegistry.ITEMS.getItemsByName().entrySet()) {
                                Item item = e.getValue().get();
                                if (item instanceof Tradeable tradeableItem) {
                                        float price = tradeableItem.getPrice();
                                        int tradeLevel = tradeableItem.getTradeLevel();
                                        if (!Float.isNaN(price) && tradeLevel >= 1 && tradeLevel <= 5) {
                                                List<VillagerTrades.ItemListing> levelTrades = event.getTrades().get(tradeLevel);
                                                if (levelTrades != null) {
                                                        int emeraldCount = (int)Math.round((double)price / Config.emeraldExchangeRate);
                                                        if (emeraldCount > 0) {
                                                                ItemsAndEmeraldsToItems trade = new ItemsAndEmeraldsToItems(
                                                                        Items.EMERALD,
                                                                        emeraldCount,
                                                                        item,
                                                                        tradeableItem.getBundleQuantity(),
                                                                        16,
                                                                        1);
                                                                levelTrades.add(trade);
                                                        }
                                                }
                                        }
                                }
                        }
                }
        }

        @SubscribeEvent
        public void onLivingDrops(LivingDropsEvent event) {
                float dropChance = (float)Config.itemDropChance;
                if (!MiscUtil.isNearlyZero(dropChance)) {
			float randomNumber = this.random.nextFloat();
			if (event.getEntity() instanceof Monster && randomNumber < dropChance) {
				ItemStack itemStackToDrop = new ItemStack(
					MiscItemRegistry.GUNMETAL_NUGGET.get(), this.random.nextInt(1, Config.maxItemDropCount));
				ItemEntity drop = new ItemEntity(
					event.getEntity().level(),
					event.getEntity().getX(),
					event.getEntity().getY(),
					event.getEntity().getZ(),
					itemStackToDrop);
				event.getDrops().add(drop);
			}
		}
	}
        private static ItemStack currentHeldItem = ItemStack.EMPTY;
        @SubscribeEvent
        public void onPlayerTick(TickEvent.PlayerTickEvent event) {
                if (event.phase != TickEvent.Phase.END) {
                        return;
                }

                Player player = event.player;
                this.updateWeightModifier(player);

                // Cancel sprint
                ItemStack itemStack = player.getMainHandItem();
                if (itemStack != null && itemStack.getItem() instanceof GunItem && GunItem.isAiming(itemStack)) {
                        player.setSprinting(false);
                }

                if (itemStack != null) {
                        if (itemStack != currentHeldItem) {
                                if (currentHeldItem.getItem() instanceof GunItem gun) {
                                        if (GunClientState.getState(GunItem.getItemStackId(currentHeldItem)).isReloading()) {
                                                gun.cancelReload(currentHeldItem);
                                        }
                                }
                        }
                }
        }

        private void updateWeightModifier(Player player) {
                AttributeInstance movement = player.getAttribute(Attributes.MOVEMENT_SPEED);
                if (movement == null) {
                        return;
                }

                AttributeModifier existing = movement.getModifier(AttributeRegistry.WEIGHT_MOVEMENT_MODIFIER_ID);
                ItemStack mainHand = player.getMainHandItem();
                if (!(mainHand.getItem() instanceof GunItem)) {
                        if (existing != null) {
                                movement.removeModifier(existing);
                        }
                        return;
                }

                double weightPercent =
                        GunAttributeHelper.getPercentModifier(
                                mainHand, AttributeRegistry.GUN_WEIGHT_MULTIPLIER.get());
                if (Math.abs(weightPercent) <= 1.0E-4) {
                        if (existing != null) {
                                movement.removeModifier(existing);
                        }
                        return;
                }

                AttributeModifier modifier =
                        new AttributeModifier(
                                AttributeRegistry.WEIGHT_MOVEMENT_MODIFIER_ID,
                                "PointBlank Gun Weight",
                                -weightPercent,
                                AttributeModifier.Operation.MULTIPLY_TOTAL);
                if (existing != null) {
                        if (existing.getAmount() == modifier.getAmount()) {
                                return;
                        }
                        movement.removeModifier(existing);
                }

                movement.addTransientModifier(modifier);
        }

	@SubscribeEvent
	public void onHarvestCheck(PlayerEvent.HarvestCheck check) {
		if (check.getTargetBlock().is(BlockRegistry.PRINTER.get())) {
			Player player = check.getEntity();
			ItemStack heldItem = player.getMainHandItem();
			if (heldItem != null && heldItem.getItem() instanceof PickaxeItem) {
				check.setCanHarvest(true);
			}
		}
	}

	@SubscribeEvent
	public void onEquipmentChangeEvent(LivingEquipmentChangeEvent event) {
		if (event.getTo() != null &&
			(event.getTo().getItem() instanceof GunItem || event.getTo().getItem() instanceof ThrowableItem)) {
			LivingEntity copyEntity = event.getEntity();
			if (copyEntity instanceof Player player) {
				if (event.getSlot() == EquipmentSlot.OFFHAND) {
					ItemStack copy = event.getTo().copy();
					player.getInventory().offhand.clear();
					Vec3 playerPos = event.getEntity().getPosition(0.0F);
					Containers.dropItemStack(
						MiscUtil.getLevel(event.getEntity()), playerPos.x, playerPos.y, playerPos.z, copy);
				}
			}
		}
	}

	@SubscribeEvent
	public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
		Player player = event.getEntity();
		Level level = MiscUtil.getLevel(player);
		if (!level.isClientSide) {
			Network.networkChannel.send(
				PacketDistributor.PLAYER.with(() -> (ServerPlayer)player),
				new ClientBoundPlayerDataSyncPacket(
					player.getPersistentData(),
					ItemRegistry.ITEMS.getItemsByName()
						.values()
						.stream()
						.filter(Objects::nonNull)
						.map((v) -> BuiltInRegistries.ITEM.getId(v.get()))
						.collect(Collectors.toList())));
		}
	}

	@SubscribeEvent
	public void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
		Player player = event.getEntity();
		Level level = MiscUtil.getLevel(player);
		if (!level.isClientSide) {
			Network.networkChannel.send(
				PacketDistributor.PLAYER.with(() -> (ServerPlayer)player),
				new ClientBoundPlayerDataSyncPacket(
					player.getPersistentData(),
					ItemRegistry.ITEMS.getItemsByName()
						.values()
						.stream()
						.filter(Objects::nonNull)
						.map((v) -> BuiltInRegistries.ITEM.getId(v.get()))
						.collect(Collectors.toList())));
		}
	}

	@SubscribeEvent
	public void onPlayerChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
		Player player = event.getEntity();
		Level level = MiscUtil.getLevel(player);
		if (!level.isClientSide) {
			Network.networkChannel.send(
				PacketDistributor.PLAYER.with(() -> (ServerPlayer)player),
				new ClientBoundPlayerDataSyncPacket(
					player.getPersistentData(),
					ItemRegistry.ITEMS.getItemsByName()
						.values()
						.stream()
						.filter(Objects::nonNull)
						.map((v) -> BuiltInRegistries.ITEM.getId(v.get()))
						.collect(Collectors.toList())));
		}
	}

	@SubscribeEvent
	public void onAttachmentRemoved(AttachmentRemovedEvent event) {
		ItemStack rootStack = event.getRootStack();
		Item playerItem = rootStack.getItem();
		Player player = event.getPlayer();

		if(!SlotFeature.getSlotContents(rootStack).isEmpty()) {
			CompoundTag tag = rootStack.getOrCreateTag().getCompound("slot_contents");
			tag = tag.copy();
			int maxWeight = 0;
			for (SlotFeature f : Features.getEnabledFeatures(rootStack, SlotFeature.class).stream().map(Features.EnabledFeature::feature).map(f -> (SlotFeature) f).toList()) {
				maxWeight += f.maxWeight;
			}
			if (maxWeight < 0) { maxWeight = 0; }

			List<ItemStack> contents = SlotFeature.getSlotContents(rootStack);
			int currentWeight = SlotFeature.getComputedWeight(rootStack);
			while (currentWeight > maxWeight && !contents.isEmpty()) {
				ItemStack toDrop = contents.remove(contents.size() - 1);
				currentWeight -= SlotFeature.getItemWeight(toDrop);
				Vec3 playerPos = player.getPosition(0f);
				Containers.dropItemStack(MiscUtil.getLevel(player),
						playerPos.x,
						playerPos.y,
						playerPos.z,
						toDrop
				);
				System.out.println("Dropping item due to weight limit: " + toDrop);
			}
			ListTag items = new ListTag();
			for (ItemStack itemStack : contents) {
				items.add(ItemStack.CODEC.encode(itemStack, NbtOps.INSTANCE, new CompoundTag()).getOrThrow(false , str -> {}));
			}
			tag.put("Items", items);
			rootStack.getOrCreateTag().put("slot_contents", tag);
		}

		if (playerItem instanceof GunItem gunItem) {
			if (player != null && !MiscUtil.isClientSide(player)) {
				for (FireModeInstance fireModeInstance : gunItem.getMainFireModes()) {
					int currentFireModeAmmo = GunItem.getAmmo(rootStack, fireModeInstance);
					int maxAmmoCapacity = gunItem.getMaxAmmoCapacity(rootStack, fireModeInstance);
					int delta = Math.min(currentFireModeAmmo - maxAmmoCapacity, 1728);
					if (delta > 0) {
						List<AmmoItem> actualAmmo = fireModeInstance.getActualAmmo();
						AmmoItem ammoToRemove = null;
						if (actualAmmo.size() == 1) {
							ammoToRemove = actualAmmo.get(0);
						} else if (actualAmmo.size() > 1) {
							AmmoItem creativeAmmo = AmmoRegistry.AMMOCREATIVE.get();
							if (actualAmmo.contains(creativeAmmo) && player.isCreative()) {
								ammoToRemove = creativeAmmo;
							} else {
								ammoToRemove =
									actualAmmo.stream().filter((a) -> a != creativeAmmo).findAny().orElse(null);
							}
						}

						if (ammoToRemove != null) {
							GunItem.setAmmo(rootStack, fireModeInstance, maxAmmoCapacity);

							int dropCount;
							for (int remainingCount = InventoryUtils.addItem(player, ammoToRemove, delta);
								 remainingCount > 0;
								 remainingCount -= dropCount) {
								dropCount = Math.min(ammoToRemove.getMaxStackSize(), remainingCount);
								Containers.dropItemStack(
									MiscUtil.getLevel(event.getPlayer()),
									player.getX() + (double)1.25F,
									player.getY() + (double)1.25F,
									player.getZ(),
									new ItemStack(ammoToRemove, dropCount));
							}
						}
					}
				}
			}
		}
	}

	@SubscribeEvent
	public void onLivingDeath(LivingDeathEvent event) {
		DamageSource damageSource = event.getSource();
		if (damageSource != null && damageSource.getEntity() instanceof Player player
				&& !MiscUtil.getLevel(player).isClientSide) {
			if(event.getSource().getEntity() instanceof LivingEntity lv && lv.getMainHandItem().getItem() instanceof GunItem) {
				LivingEntity targetEntity = event.getEntity();
				List<Supplier<EffectBuilder<? extends EffectBuilder<?, ?>, ?>>> effects = EffectRegistry.getEntityDeathEffects(targetEntity);
				for(Supplier<EffectBuilder<? extends EffectBuilder<?, ?>, ?>> effect: effects) {
					Vec3 targetPos = targetEntity.getBoundingBox().getCenter();
					EffectLauncher.broadcast(
							effect,
							player,
							GunItem.getItemStackId(lv.getMainHandItem()),
							targetEntity,
							new SimpleHitResult(targetPos, HitResult.Type.ENTITY, Direction.DOWN, targetEntity.getId())
					);
				}
			}
		}
	}
}
