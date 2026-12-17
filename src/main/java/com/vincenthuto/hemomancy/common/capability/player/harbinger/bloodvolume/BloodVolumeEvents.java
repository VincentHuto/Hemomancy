package com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowContribution.Category;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.equipment.IHarbingerEquipmentItemHandler;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationDiagnosticsSync;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.capability.player.unstained.UnstainedAccessRules;
import com.vincenthuto.hemomancy.common.effect.MindBrokenRules;
import com.vincenthuto.hemomancy.common.effect.MnemonicCandleRules;
import com.vincenthuto.hemomancy.common.effect.MorphicTonicRules;
import com.vincenthuto.hemomancy.common.entity.HemoEntityPredicates;
import com.vincenthuto.hemomancy.common.event.HarbingerAdvancementGranter;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.SkillPointInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.BloodGourdItem;
import com.vincenthuto.hemomancy.common.mission.artificer.ArtificerAssignments;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.BloodVolumeServerPacket;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.PacketSyncBloodFlowDiagnostics;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.PacketSyncBloodlinePool;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.PacketSyncMaxBloodDiagnostics;
import com.vincenthuto.hemomancy.common.entity.npc.harbinger.ProfessionalHarbingerEntity;
import com.vincenthuto.hemomancy.common.util.ProgressionGates;
import com.vincenthuto.hemomancy.config.HemoServerConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public class BloodVolumeEvents {
	private static final BloodAccounting.Source WOUND = BloodAccounting.Source.of("wound", Category.BODY, true);
	private static final BloodAccounting.Source BLOODLINE_TRICKLE = BloodAccounting.Source.of("bloodline_trickle", Category.BLOODLINE, true);
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void ordinaryRecruitDied(LivingDeathEvent event) {
		if (!(event.getEntity() instanceof ProfessionalHarbingerEntity npc)
				|| npc.isSuccessor() || !(npc.level() instanceof ServerLevel level)) return;
		ServerLevel overworld = level.getServer().overworld();
		BloodlineSavedData data = BloodlineSavedData.get(overworld);
		for (Bloodline line : data.getAllBloodlines().values()) {
			if (!line.hasNpcMember(npc.getUUID())) continue;
			data.removeNpcMember(line.getBloodlineUUID(), npc.getUUID());
			line.clampPoolToCapacity();
			for (var memberId : line.getPlayerUUIDS()) {
				ServerPlayer member = level.getServer().getPlayerList().getPlayer(memberId);
				if (member == null) continue;
				var volume = HemoCapabilityAccess.getBloodVolume(member);
				volume.setBloodLine(line);
				syncVolume(member, volume);
			}
			syncBloodlinePool(overworld, line);
		}
	}

	@SubscribeEvent
	public static void playerTick(PlayerTickEvent.Post event) {
		Player player = event.getEntity();
		if (player.level().isClientSide) return;

		var volume = HemoCapabilityAccess.getBloodVolume(player);
		boolean cleanBaseline = UnstainedAccessRules.blocksKnownBloodPowerUse(HemoCapabilityAccess.getUnstainedProgress(player));
		if (cleanBaseline) {
			boolean changed = volume.isActive() || volume.getBloodVolume() != 0
					|| (volume.getBloodLine() != null && volume.getBloodLine().isValid());
			if (changed) {
				// Clean blood leaves the saved line too, so a login cannot put it back.
				if (player instanceof ServerPlayer serverPlayer && volume.getBloodLine().isValid()) {
					BloodlineMembership.releaseCleansed(serverPlayer);
				}
				volume.setActive(false);
				volume.setBloodVolume(0);
				volume.setBloodLine(Bloodline.NOBLOODLINE);
				if (player instanceof ServerPlayer serverPlayer) syncVolume(serverPlayer, volume);
			}
			return;
		}
		if (!volume.isActive()) return;
		if (player instanceof ServerPlayer serverPlayer
				&& ProgressionGates.hasDegree(player, 1)
				&& volume.getBloodVolume() >= 5000.0) {
			HarbingerAdvancementGranter.grantIfNotDone(serverPlayer,
					HarbingerAdvancementGranter.ADV_VESSEL_FILLED);
		}
		if (player instanceof ServerPlayer serverPlayer
				&& ProgressionGates.hasDegree(player, 2)) {
			recordEnzymeMastery(serverPlayer);
		}
		if (player instanceof ServerPlayer serverPlayer && player.tickCount % 20 == 0) {
			syncReturnReadyAdvancements(serverPlayer);
		}

		// Resolve all max-blood sources before tick-based blood flow runs.
		if (player instanceof ServerPlayer serverPlayer) {
			MaxBloodLedger.apply(serverPlayer, volume);
		}

		//  Passive blood regen (Mind Broken slows it by 15%)
		double passiveRegenMultiplier = MindBrokenRules.passiveRegenMultiplier(player.hasEffect(EffectInit.mind_broken));
		// Assimilating a transfusion (TI-4): the body makes no blood of its own while it takes the donor's in.
		if (HemoServerConfig.BLOOD_REGEN_ENABLED.get() && !player.hasEffect(EffectInit.assimilating)) {
			int interval = HemoServerConfig.BLOOD_REGEN_INTERVAL.get();
			if (player.tickCount % interval == 0) {
				// The body sets the base rate (core-loop Track 10): the food bar and a night's sleep.
				double body = BloodRegenRules.multiplier(player.getFoodData().getFoodLevel(),
						player.getFoodData().getSaturationLevel(), player.hasEffect(EffectInit.well_rested));
				double regenRate = HemoServerConfig.BLOOD_REGEN_RATE.get() * passiveRegenMultiplier * body;
				BloodFlowLedger.applyDirectIncome((ServerPlayer) player, volume, "base_regen",
						"message.hemomancy.blood_volume_events.base_regen", Category.BODY, regenRate, interval);
			}
		}

		//  Skill: Sanguine Surge passive blood regen per tick 
		double surgeRegen = SkillPointHelper.getSanguineSurgeRegen(player) * passiveRegenMultiplier;
		if (surgeRegen > 0) {
			BloodFlowLedger.applyDirectIncome((ServerPlayer) player, volume, "sanguine_surge",
					"message.hemomancy.blood_volume_events.sanguine_surge", Category.SKILL, surgeRegen, 1);
		}

		//  Skill: Last Wind emergency regen when blood is critically low 
		double candleRegen = MnemonicCandleRules.bonusBloodRegenPerTick(
				player.hasEffect(EffectInit.mnemonic_candle_aura));
		if (candleRegen > 0) {
			BloodFlowLedger.applyDirectIncome((ServerPlayer) player, volume, "mnemonic_candle_aura",
					"message.hemomancy.blood_volume_events.mnemonic_candle_aura", Category.EFFECT, candleRegen, 1);
		}

		double tonicRegen = MorphicTonicRules.bloodPerTick(player.hasEffect(EffectInit.morphic_mending));
		if (tonicRegen > 0) {
			BloodFlowLedger.applyDirectIncome((ServerPlayer) player, volume, "morphic_mending",
					"message.hemomancy.blood_volume_events.morphic_mending", Category.EFFECT, tonicRegen, 1);
		}

		double lastWindRegen = SkillPointHelper.getLastWindRegenPerTick(player);
		if (lastWindRegen > 0) {
			double threshold = volume.getMaxBloodVolume() * SkillPointHelper.getLastWindThreshold();
			if (volume.getBloodVolume() < threshold && volume.getBloodVolume() > 0) {
				BloodFlowLedger.applyDirectIncome((ServerPlayer) player, volume, "last_wind",
						"message.hemomancy.blood_volume_events.last_wind", Category.SKILL, lastWindRegen, 1);
			}
		}

		//  Bloodline: Shared Blood Pool Contribution 
		Bloodline bloodline = volume.getBloodLine();
		if (bloodline.isValid() && HemoServerConfig.BLOODLINE_POOL_ENABLED.get()) {
			int poolInterval = HemoServerConfig.BLOODLINE_POOL_CONTRIBUTION_INTERVAL.get();
			double minThreshold = HemoServerConfig.BLOODLINE_POOL_MIN_BLOOD_THRESHOLD.get();

			if (player.tickCount % poolInterval == 0) {
				ServerLevel overworld = ((ServerLevel) player.level()).getServer().overworld();
				BloodlineSavedData savedData = BloodlineSavedData.get(overworld);
				Bloodline globalLine = savedData.getBloodline(bloodline.getBloodlineUUID());

				if (globalLine != null) {
					//  Per-player trickle donation 
					if (volume.isTrickleEnabled()) {
						contributeToBloodlinePool((ServerPlayer) player, volume, globalLine, savedData,
								overworld, volume.getTrickleRate(), minThreshold, poolInterval);
					} else {
						//  Default server-config-driven passive contribution 
						double contributionRate = HemoServerConfig.BLOODLINE_POOL_CONTRIBUTION_RATE.get();
						contributeToBloodlinePool((ServerPlayer) player, volume, globalLine, savedData,
								overworld, contributionRate, minThreshold, poolInterval);
					}

					//  Per-player auto-draw from pool 
					// When the player's blood drops below their configured threshold,
					// automatically draw from the shared pool to top them up
					if (volume.isAutoDrawEnabled()) {
						double threshold = volume.getAutoDrawThreshold();
						double targetBlood = volume.getMaxBloodVolume() * threshold;
						if (volume.getBloodVolume() < targetBlood) {
							double deficit = targetBlood - volume.getBloodVolume();
							double maxDraw = HemoServerConfig.BLOODLINE_AUTO_DRAW_MAX_RATE.get();
							double drawAmount = Math.min(deficit, maxDraw);
							float drawn = globalLine.drawBlood((float) drawAmount);
							if (drawn > 0) {
								double before = volume.getBloodVolume();
								volume.fill(drawn);
								double accepted = Math.max(0.0D, volume.getBloodVolume() - before);
								BloodFlowLedger.recordApplied((ServerPlayer) player, "bloodline_auto_draw",
										"message.hemomancy.blood_volume_events.bloodline_auto_draw", Category.BLOODLINE, drawAmount, accepted,
										poolInterval, false, accepted + 0.000001D < drawAmount ? "message.hemomancy.blood_flow.pool_limited" : "");
								savedData.setDirty();
								syncVolume((ServerPlayer) player, volume);
								syncBloodlinePool(overworld, globalLine);
							}
						}
					}
				}
			}
		}

		//  Bloodline: Nearby Member Healing 
		if (bloodline.isValid() && HemoServerConfig.BLOODLINE_HEAL_ENABLED.get()) {
			int healInterval = HemoServerConfig.BLOODLINE_HEAL_INTERVAL.get();
			if (player.tickCount % healInterval == 0) {
				float healthThreshold = (float) (player.getMaxHealth()
						* HemoServerConfig.BLOODLINE_HEAL_HEALTH_THRESHOLD.get());
				if (player.getHealth() < healthThreshold && player.getHealth() > 0) {
					double healRange = HemoServerConfig.BLOODLINE_HEAL_RANGE.get();
					boolean hasNearbyMember = false;
					for (Player other : player.level().players()) {
						if (!other.getUUID().equals(player.getUUID())
								&& bloodline.hasMember(other.getUUID())
								&& other.distanceTo(player) <= healRange) {
							hasNearbyMember = true;
							break;
						}
					}
					if (hasNearbyMember) {
						ServerLevel overworld = ((ServerLevel) player.level()).getServer().overworld();
						BloodlineSavedData savedData = BloodlineSavedData.get(overworld);
						float healAmount = HemoServerConfig.BLOODLINE_HEAL_AMOUNT.get().floatValue();
						float drawn = savedData.drawBlood(bloodline.getBloodlineUUID(), healAmount);
						if (drawn > 0) {
							player.heal(drawn);
							syncBloodlinePool(overworld, savedData.getBloodline(bloodline.getBloodlineUUID()));
						}
					}
				}
			}
		}
	}

	private static void recordEnzymeMastery(ServerPlayer serverPlayer) {
		for (ItemStack stack : serverPlayer.getInventory().items) {
			if (stack.is(ItemInit.vivacious_enzyme.get())) {
				HarbingerAdvancementGranter.grantIfNotDone(serverPlayer,
						HarbingerAdvancementGranter.ADV_ENZYME_MASTERY_VIVACIOUS);
			} else if (stack.is(ItemInit.fervent_enzyme.get())) {
				HarbingerAdvancementGranter.grantIfNotDone(serverPlayer,
						HarbingerAdvancementGranter.ADV_ENZYME_MASTERY_FERVENT);
			} else if (stack.is(ItemInit.neurotic_enzyme.get())) {
				HarbingerAdvancementGranter.grantIfNotDone(serverPlayer,
						HarbingerAdvancementGranter.ADV_ENZYME_MASTERY_NEUROTIC);
			} else if (stack.is(ItemInit.incandescent_enzyme.get())) {
				HarbingerAdvancementGranter.grantIfNotDone(serverPlayer,
						HarbingerAdvancementGranter.ADV_ENZYME_MASTERY_INCANDESCENT);
			} else if (stack.is(ItemInit.ruinous_enzyme.get())) {
				HarbingerAdvancementGranter.grantIfNotDone(serverPlayer,
						HarbingerAdvancementGranter.ADV_ENZYME_MASTERY_RUINOUS);
			} else if (stack.is(ItemInit.frigid_enzyme.get())) {
				HarbingerAdvancementGranter.grantIfNotDone(serverPlayer,
						HarbingerAdvancementGranter.ADV_ENZYME_MASTERY_FRIGID);
			} else if (stack.is(ItemInit.ferric_enzyme.get())) {
				HarbingerAdvancementGranter.grantIfNotDone(serverPlayer,
						HarbingerAdvancementGranter.ADV_ENZYME_MASTERY_FERRIC);
			} else if (stack.is(ItemInit.umbral_enzyme.get())) {
				HarbingerAdvancementGranter.grantIfNotDone(serverPlayer,
						HarbingerAdvancementGranter.ADV_ENZYME_MASTERY_UMBRAL);
			}
		}
		if (HarbingerAdvancementGranter.getEnzymeMasteryCount(serverPlayer) >= 8) {
			HarbingerAdvancementGranter.grantIfNotDone(serverPlayer,
					HarbingerAdvancementGranter.ADV_ENZYME_MASTERY_COMPLETE);
		}
	}

	private static void syncReturnReadyAdvancements(ServerPlayer serverPlayer) {
		ArtificerAssignments.syncReadyToClaimAdvancements(serverPlayer);
		if (HarbingerAdvancementGranter.isVeinMasonFirstEffigyLoadout(serverPlayer)
				&& !HarbingerAdvancementGranter.isVeinMasonRewardClaimed(serverPlayer)) {
			HarbingerAdvancementGranter.grantIfNotDone(serverPlayer,
					HarbingerAdvancementGranter.ADV_VEIN_MASON_CONTINUATION_READY);
		}
	}

	/**
	 * Iron Will: a defender reduction while blood is critically low. Defender stage of
	 * {@link com.vincenthuto.hemomancy.common.damage.DamageStages}.
	 */
	public static void applyIronWill(LivingDamageEvent.Pre event) {
		if (!(event.getEntity() instanceof Player player) || player.level().isClientSide
				|| !HemoServerConfig.BLOOD_DRAIN_ON_DAMAGE_ENABLED.get()) return;
		var volume = HemoCapabilityAccess.getBloodVolume(player);
		if (!volume.isActive()) return;
		double ironWillThreshold = volume.getMaxBloodVolume() * SkillPointHelper.getIronWillThreshold();
		if (volume.getBloodVolume() < ironWillThreshold && volume.getBloodVolume() > 0) {
			event.setNewDamage(event.getNewDamage() * (float) SkillPointHelper.getIronWillMultiplier(player));
		}
	}

	/**
	 * When the player takes damage, drain blood proportional to the damage that lands.
	 * Wounds cause blood loss this is the core cost of being reckless in combat.
	 * Consumer stage of {@link com.vincenthuto.hemomancy.common.damage.DamageStages}.
	 */
	public static void onPlayerDamaged(LivingDamageEvent.Pre event) {
		if (!(event.getEntity() instanceof Player player)) return;
		if (player.level().isClientSide) return;
		if (!HemoServerConfig.BLOOD_DRAIN_ON_DAMAGE_ENABLED.get()) return;

		var volume = HemoCapabilityAccess.getBloodVolume(player);
		if (volume.isActive()) {
			float damage = com.vincenthuto.hemomancy.common.damage.DamageStages.landing(player, event);
			double drainAmount = damage * HemoServerConfig.BLOOD_DRAIN_PER_DAMAGE.get()
					* SkillPointHelper.getHemostasisMultiplier(player);
			if (SkillPointHelper.isTechniqueEnabled(player, SkillPointInit.skill_automatic_coagulation)) {
				drainAmount *= 0.65D;
			}
			if (damage >= 6.0F && SkillPointHelper.isTechniqueEnabled(player,
					SkillPointInit.skill_reflexive_coagulation)) {
				drainAmount *= 0.5D;
			}
			BloodAccounting.pay(player, drainAmount, WOUND);

			// Warn the player when blood is critically low
			if (volume.getBloodVolume() < volume.getMaxBloodVolume() * 0.1 && volume.getBloodVolume() > 0) {
				player.displayClientMessage(
						Component.translatable("message.hemomancy.blood_volume_events.your_blood_runs_thin").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC), true);
			}

			// ── Sanguine formation drop while mastery is still rough (degree 1–3) ──
			// Blood still crystallizes unpredictably during early Harbinger ascent.
			// 8% chance per qualifying hit (≥3 hearts / 6 HP) until the player reaches degree 4.
			// 6.0f = 3 hearts (Minecraft damage: 1 heart = 2 HP).
			int degree = HemoCapabilityAccess.getPlayerDegreeNumber(player);
			if (degree >= 1 && degree <= 3 && damage >= 6.0f
					&& player.level().getRandom().nextFloat() < 0.08f) {
				ItemStack formation = new ItemStack(ItemInit.sanguine_formation.get());
				ItemEntity drop = new ItemEntity(player.level(),
						player.getX(), player.getY(), player.getZ(), formation);
				drop.setDefaultPickUpDelay();
				player.level().addFreshEntity(drop);
				player.displayClientMessage(
						Component.translatable("message.hemomancy.blood_volume_events.something_crystalline_falls_from_the_wound").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC),
						false);
			}
		}
	}

	/**
	 * When the player kills a living entity, gain blood from the slain creature.
	 * Bloodless entities (skeletons, golems, etc.) yield nothing.
	 * Bosses yield significantly more.
	 */
	@SubscribeEvent
	public static void onEntityKilledByPlayer(LivingDeathEvent event) {
		DamageSource source = event.getSource();
		if (source == null || !(source.getEntity() instanceof Player player)) return;
		if (player.level().isClientSide) return;
		if (!HemoServerConfig.BLOOD_GAIN_ON_KILL_ENABLED.get()) return;
		// A kill by draw already paid its blood: no kill blood as well (CL-24).
		if (!com.vincenthuto.hemomancy.common.damage.HemoDamageTypes.paysKillBounty(source)) return;

		LivingEntity victim = event.getEntity();

		// Bloodless entities yield no blood
		if (HemoEntityPredicates.NOBLOOD.test(victim)) return;

		var volume = HemoCapabilityAccess.getBloodVolume(player);
		if (volume.isActive()) {
			double baseGain = HemoServerConfig.BLOOD_GAIN_PER_KILL.get();

			// Scale with victim max health bigger creatures have more blood
			double healthScale = Math.max(1.0, victim.getMaxHealth() / 20.0);
			double gain = baseGain * healthScale;

			// Boss multiplier
			if (victim instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon
					|| victim instanceof net.minecraft.world.entity.boss.wither.WitherBoss) {
				gain *= HemoServerConfig.BLOOD_GAIN_BOSS_MULTIPLIER.get();
			}

			// Skill: Feeding Frenzy bonus blood from kills
			gain *= SkillPointHelper.getFeedingFrenzyMultiplier(player);

			fillPlayerThenEquippedGourd(player, volume, gain);
			syncVolume((ServerPlayer) player, volume);
		}
	}

	//  Utility 

	private static void fillPlayerThenEquippedGourd(Player player, IBloodVolume playerVolume, double gain) {
		double before = playerVolume.getBloodVolume();
		playerVolume.fill(gain);
		double accepted = Math.max(0, playerVolume.getBloodVolume() - before);
		double overflow = Math.max(0, gain - accepted);
		if (overflow > 0) {
			fillFirstEquippedGourd(player, overflow);
		}
	}

	private static void fillFirstEquippedGourd(Player player, double amount) {
		fillFirstEquippedGourd(HemoCapabilityAccess.getEquipment(player), amount);
	}

	private static void fillFirstEquippedGourd(IHarbingerEquipmentItemHandler scars, double amount) {
		for (int slot = 0; slot < scars.getSlots(); slot++) {
			ItemStack stack = scars.getStackInSlot(slot);
			if (stack.getItem() instanceof BloodGourdItem gourd) {
				double siphoned = amount * gourd.getKillSiphonMultiplier();
				HemoCapabilityAccess.getBloodVolume(stack).ifPresent(gourdVolume -> gourdVolume.fill(siphoned));
				return;
			}
		}
	}

	private static void contributeToBloodlinePool(ServerPlayer player, IBloodVolume volume, Bloodline globalLine,
			BloodlineSavedData savedData, ServerLevel overworld, double requestedAmount, double minThreshold,
			int intervalTicks) {
		double protectedBlood = volume.getMaxBloodVolume() * minThreshold;
		double availableToDonate = Math.max(0.0, volume.getBloodVolume() - protectedBlood);
		double poolRoom = Math.max(0.0, globalLine.getMaxBloodVolume() - globalLine.getBloodVolume());
		double actualDonation = Math.min(requestedAmount, Math.min(availableToDonate, poolRoom));

		if (actualDonation <= 0) {
			return;
		}

		BloodAccounting.Payment result = BloodAccounting.payUpkeep(player, actualDonation, BLOODLINE_TRICKLE,
				intervalTicks, false);
		if (result.paid() <= 0.0D) {
			return;
		}

		globalLine.contributeBlood((float) result.paid());
		savedData.setDirty();
		syncBloodlinePool(overworld, globalLine);
	}

	public static void syncBloodlinePool(ServerLevel overworld, Bloodline globalLine) {
		if (globalLine == null) {
			return;
		}

		PacketSyncBloodlinePool payload = new PacketSyncBloodlinePool(globalLine.getBloodVolume(),
				globalLine.getMaxBloodVolume(), globalLine.getPlayerUUIDS().size());
		for (var memberId : globalLine.getPlayerUUIDS()) {
			ServerPlayer member = overworld.getServer().getPlayerList().getPlayer(memberId);
			if (member != null) {
				PacketHandler.sendToPlayer(member, payload);
			}
		}
	}

	/** Diagnostics are rebuilt and resent at most this often per player outside lifecycle sends. */
	public static final int DIAGNOSTICS_INTERVAL_TICKS = 20;

	/**
	 * Marks the volume for the end-of-tick flush ({@code PlayerStateSync.BLOOD_VOLUME}). Every payment, income and
	 * command ends here; a per-tick source (Sanguine Surge, Blood Loss) no longer costs five packets a tick (RT-1).
	 */
	public static void syncVolume(ServerPlayer player, IBloodVolume volume) {
		volume.markSyncDirty();
	}

	/** Sends the volume now, with its four diagnostics payloads; lifecycle resends and opened diagnostics use this. */
	public static void sendVolume(ServerPlayer player, IBloodVolume volume) {
		sendVolume(player, volume, true);
	}

	/** The flush: the volume every time it is dirty, the diagnostics at most every {@link #DIAGNOSTICS_INTERVAL_TICKS}. */
	public static void flushVolume(ServerPlayer player) {
		IBloodVolume volume = HemoCapabilityAccess.getBloodVolume(player);
		long now = player.serverLevel().getGameTime();
		long last = volume.lastDiagnosticsSync();
		sendVolume(player, volume, last < 0 || now - last >= DIAGNOSTICS_INTERVAL_TICKS);
	}

	private static void sendVolume(ServerPlayer player, IBloodVolume volume, boolean withDiagnostics) {
		PacketHandler.sendToPlayer(player, new BloodVolumeServerPacket(volume));
		if (withDiagnostics) {
			PacketHandler.sendToPlayer(player, new PacketSyncBloodFlowDiagnostics(BloodFlowLedger.collect(player, volume)));
			PacketHandler.sendToPlayer(player, new PacketSyncMaxBloodDiagnostics(MaxBloodLedger.collect(player, volume)));
			ManipulationDiagnosticsSync.sync(player);
			volume.setLastDiagnosticsSync(player.serverLevel().getGameTime());
		}
		volume.clearSyncDirty();
	}

	@SubscribeEvent
	public static void onDimensionChange(PlayerChangedDimensionEvent event) {
		ServerPlayer player = (ServerPlayer) event.getEntity();
		IBloodVolume volume = HemoCapabilityAccess.getBloodVolume(player);
		player.displayClientMessage(
				Component.translatable("message.hemomancy.blood_volume_events.welcome_current_blood_volume_ml",
						Component.translatable("message.hemomancy.blood_volume_events.blood_volume_ml",
								BloodGourdItem.formatBloodAmount(volume.getBloodVolume())).withStyle(ChatFormatting.GOLD)),
				false);
	}

	@SubscribeEvent
	public static void playerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
		ServerPlayer player = (ServerPlayer) event.getEntity();
		IBloodVolume volume = HemoCapabilityAccess.getBloodVolume(player);

		// Re-associate player with their global bloodline from saved data
		ServerLevel overworld = player.server.overworld();
		BloodlineSavedData savedData = BloodlineSavedData.get(overworld);
		if (savedData.getBloodlineForPlayer(player.getUUID()) != null
				&& UnstainedAccessRules.blocksKnownBloodPowerUse(HemoCapabilityAccess.getUnstainedProgress(player))) {
			BloodlineMembership.releaseCleansed(player);
		}
		Bloodline globalLine = savedData.getBloodlineForPlayer(player.getUUID());
		if (globalLine != null) {
			volume.setBloodLine(globalLine);

			// Sync shared pool data to client
			PacketHandler.sendToPlayer(player, new PacketSyncBloodlinePool(
							globalLine.getBloodVolume(),
							globalLine.getMaxBloodVolume(),
							globalLine.getPlayerUUIDS().size()));
		} else {
			volume.setBloodLine(Bloodline.NOBLOODLINE);
		}
		BloodlineMembership.settle(player);
	}

	/** A player who logged in dead is settled once they stand again. */
	@SubscribeEvent
	public static void playerRespawned(PlayerEvent.PlayerRespawnEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) BloodlineMembership.settle(player);
	}

}
