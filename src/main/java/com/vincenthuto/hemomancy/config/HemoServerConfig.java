package com.vincenthuto.hemomancy.config;

import com.vincenthuto.hemomancy.common.event.HematicSalvageRules;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.Builder;

public class HemoServerConfig {

	public static ModConfigSpec.IntValue SUCCESSORS_PER_BLOODLINE;
    public static ModConfigSpec.IntValue SUCCESSORS_GLOBAL;

	// ===== Blood Volume =====
	public static ModConfigSpec.BooleanValue BLOOD_REGEN_ENABLED;
	public static ModConfigSpec.DoubleValue BLOOD_REGEN_RATE;
	public static ModConfigSpec.IntValue BLOOD_REGEN_INTERVAL;

	// Blood drain on damage
	public static ModConfigSpec.BooleanValue BLOOD_DRAIN_ON_DAMAGE_ENABLED;
	public static ModConfigSpec.DoubleValue BLOOD_DRAIN_PER_DAMAGE;

	// Blood gain on kill
	public static ModConfigSpec.BooleanValue BLOOD_GAIN_ON_KILL_ENABLED;
	public static ModConfigSpec.DoubleValue BLOOD_GAIN_PER_KILL;
	public static ModConfigSpec.DoubleValue BLOOD_GAIN_BOSS_MULTIPLIER;

	// ===== Blood Temperament =====
	public static ModConfigSpec.BooleanValue TEMPER_SHIFT_ON_KILL_ENABLED;
	public static ModConfigSpec.BooleanValue TEMPER_SHIFT_ON_CAST_ENABLED;
	public static ModConfigSpec.DoubleValue TEMPER_SHIFT_AMOUNT;
	public static ModConfigSpec.DoubleValue TEMPER_SHIFT_ON_MANIP_USE;
	public static ModConfigSpec.DoubleValue TEMPER_BOSS_MULTIPLIER;

	// ===== Hematic Salvage =====
	public static ModConfigSpec.BooleanValue HEMATIC_SALVAGE_ENABLED;
	public static ModConfigSpec.DoubleValue HEMATIC_SALVAGE_MIN_DAMAGE;
	public static ModConfigSpec.IntValue HEMATIC_SALVAGE_COOLDOWN_TICKS;
	public static ModConfigSpec.DoubleValue HEMATIC_SALVAGE_BASE_CHANCE;
	public static ModConfigSpec.DoubleValue HEMATIC_SALVAGE_CHANCE_PER_PIECE;
	public static ModConfigSpec.DoubleValue HEMATIC_SALVAGE_MAX_CHANCE;
	public static ModConfigSpec.IntValue HEMATIC_SALVAGE_MAX_DEGREE;

	// ===== Vascular System =====
	public static ModConfigSpec.BooleanValue VASCULAR_DEGRADATION_ON_DAMAGE_ENABLED;
	public static ModConfigSpec.DoubleValue VASCULAR_DAMAGE_PER_HIT;
	public static ModConfigSpec.BooleanValue VASCULAR_DEGRADATION_ON_MANIP_ENABLED;
	public static ModConfigSpec.DoubleValue VASCULAR_MANIP_STRAIN;
	public static ModConfigSpec.BooleanValue VASCULAR_PASSIVE_HEAL_ENABLED;
	public static ModConfigSpec.DoubleValue VASCULAR_HEAL_RATE;
	public static ModConfigSpec.IntValue VASCULAR_HEAL_INTERVAL;
	public static ModConfigSpec.BooleanValue VASCULAR_DEBUFFS_ENABLED;

	// ===== Bloodline =====
	public static ModConfigSpec.BooleanValue BLOODLINE_POOL_ENABLED;
	public static ModConfigSpec.DoubleValue BLOODLINE_POOL_CONTRIBUTION_RATE;
	public static ModConfigSpec.IntValue BLOODLINE_POOL_CONTRIBUTION_INTERVAL;
	public static ModConfigSpec.DoubleValue BLOODLINE_POOL_MIN_BLOOD_THRESHOLD;
	public static ModConfigSpec.DoubleValue BLOODLINE_AUTO_DRAW_MAX_RATE;
	public static ModConfigSpec.BooleanValue BLOODLINE_HEAL_ENABLED;
	public static ModConfigSpec.DoubleValue BLOODLINE_HEAL_AMOUNT;
	public static ModConfigSpec.IntValue BLOODLINE_HEAL_INTERVAL;
	public static ModConfigSpec.DoubleValue BLOODLINE_HEAL_HEALTH_THRESHOLD;
	public static ModConfigSpec.DoubleValue BLOODLINE_HEAL_RANGE;
	public static ModConfigSpec.IntValue FANE_MAX_STAKE_BUDGET;
	/** CL-8: whether a player may draw from a reservoir someone outside their bloodline placed. */
	public static ModConfigSpec.BooleanValue FOREIGN_RESERVOIR_DRAW;

	// ===== Morphling =====
	public static ModConfigSpec.BooleanValue MORPHLING_PASSIVE_DRAIN_ENABLED;
	public static ModConfigSpec.DoubleValue MORPHLING_DRAIN_RATE;
	public static ModConfigSpec.IntValue MORPHLING_DRAIN_INTERVAL;
	public static ModConfigSpec.BooleanValue MORPHLING_CRADLE_LEECH_TARGET_PLAYERS;
	public static ModConfigSpec.BooleanValue MORPHLING_HUNGER_ENABLED;
	public static ModConfigSpec.IntValue MORPHLING_FED_DURATION_TICKS;
	public static ModConfigSpec.DoubleValue MORPHLING_STARVING_DRAIN_RATE;
	public static ModConfigSpec.DoubleValue MORPHLING_FLEDGLING_BOND_BLOOD;
	public static ModConfigSpec.DoubleValue MORPHLING_DEVELOPING_BOND_BLOOD;
	public static ModConfigSpec.DoubleValue MORPHLING_MATURE_BOND_BLOOD;
	public static ModConfigSpec.IntValue MYCOPHANT_HUNT_TICKS;
	public static ModConfigSpec.IntValue MYCOPHANT_RETRY_COOLDOWN_TICKS;

	// ===== Ghastly Alembic Leak =====
	public static ModConfigSpec.IntValue ALEMBIC_LEAK_INTERVAL_TICKS;
	public static ModConfigSpec.DoubleValue ALEMBIC_LEAK_RATE_PER_TICK;

	// ===== Power Systems Guardrails (audit phase 1) =====
	public static ModConfigSpec.BooleanValue CIRCULATION_ENABLED;
	public static ModConfigSpec.DoubleValue CIRCULATION_BASE_BANDWIDTH;
	public static ModConfigSpec.DoubleValue CIRCULATION_BANDWIDTH_PER_DEGREE;
	public static ModConfigSpec.DoubleValue CIRCULATION_BANDWIDTH_PER_CAPACITY_POINT;
	public static ModConfigSpec.IntValue CIRCULATION_WINDOW_TICKS;
	public static ModConfigSpec.BooleanValue LAST_RITE_ENABLED;
	public static ModConfigSpec.IntValue LAST_RITE_SHARED_COOLDOWN_TICKS;
	public static ModConfigSpec.BooleanValue BORROWED_BLOOD_ENABLED;
	public static ModConfigSpec.DoubleValue BORROWED_BLOOD_CAP;

	// ===== Rogue Hemomancer Wills =====
	public static ModConfigSpec.BooleanValue WILL_ENABLED;
	public static ModConfigSpec.IntValue WILL_AMBUSH_CHECK_INTERVAL_TICKS;
	public static ModConfigSpec.DoubleValue WILL_BASE_CHANCE_PER_CHECK;
	public static ModConfigSpec.IntValue WILL_AMBUSH_COOLDOWN_TICKS;
	public static ModConfigSpec.IntValue WILL_MAX_ACTIVE_PER_PLAYER;
	public static ModConfigSpec.IntValue WILL_MAX_ACTIVE_PER_DIMENSION;
	public static ModConfigSpec.DoubleValue WILL_TERRAIN_MULTIPLIER;
	public static ModConfigSpec.DoubleValue WILL_BLOOD_MOON_MULTIPLIER;
	public static ModConfigSpec.DoubleValue WILL_BLOOD_DRUNKENNESS_MULTIPLIER_PER_AMPLIFIER;
	public static ModConfigSpec.DoubleValue WILL_HERALD_MULTIPLIER;
	public static ModConfigSpec.IntValue WILL_ANCHOR_LIFETIME_TICKS;
	public static ModConfigSpec.DoubleValue WILL_FALTER_BURST_FRACTION;
	public static ModConfigSpec.IntValue WILL_FALTER_BURST_WINDOW_TICKS;
	public static ModConfigSpec.IntValue WILL_FALTER_WINDOW_TICKS;
	public static ModConfigSpec.DoubleValue WILL_ABSORPTION_PROGRESS_REQUIRED;
	public static ModConfigSpec.IntValue WILL_ABSORPTION_GRACE_TICKS;
	public static ModConfigSpec.DoubleValue WILL_ABSORPTION_ESCAPE_HEALTH_FRACTION;
	public static ModConfigSpec.IntValue WILL_ABSORPTION_RAGE_TICKS;
	public static ModConfigSpec.BooleanValue WILL_BEND_ENABLED;
	public static ModConfigSpec.BooleanValue WILL_COMMANDEER_ENABLED;
	public static ModConfigSpec.IntValue WILL_CLAIMED_BONUS_CAP_SILENT_ARCHON;
	public static ModConfigSpec.DoubleValue WILL_PUPPETEER_SPAWN_CHANCE;
	public static ModConfigSpec.IntValue WILL_MIN_DEGREE;

	// ===== Drudge System =====
	public static ModConfigSpec.IntValue DRUDGE_LEASH_RADIUS;
	public static ModConfigSpec.IntValue DRUDGE_MAX_PER_SSC;
	public static ModConfigSpec.DoubleValue DRUDGE_BIRTH_COST;
	public static ModConfigSpec.IntValue DRUDGE_ROGUE_TIMEOUT_TICKS;
	public static ModConfigSpec.DoubleValue DRUDGE_ACTION_COST_MULTIPLIER;
	public static ModConfigSpec.IntValue DRUDGE_COOLDOWN_MULTIPLIER;
	public static ModConfigSpec.IntValue DRUDGE_REQUIRED_DEGREE;
	public static ModConfigSpec.IntValue DRUDGE_WORK_RADIUS;

	/** Whether a weapon-art strike pushes its wielder forward along the move (off by default: the owner's note of 2026-11-30). */
	public static ModConfigSpec.BooleanValue WEAPON_ART_LUNGE;

	/** How many blocks a Lidless Door crossing is. */
	public static ModConfigSpec.IntValue LIDLESS_PASSAGE_LENGTH;

	/** Core-loop Track 9: whether Living Land moves real blocks, or strikes with conjured copies and leaves the world. */
	public static ModConfigSpec.BooleanValue LIVING_LAND_LIFTS_BLOCKS;

	/** Core-loop Track 10: whether grass under old stains in a heavy region turns to stained sod (terrain change). */
	public static ModConfigSpec.BooleanValue WORLD_ANSWER_GROUND_REMEMBERS;
	/** Core-loop Track 10: whether wet stains draw vampire bats and strong chum draws drowned. */
	public static ModConfigSpec.BooleanValue WORLD_ANSWER_SCAVENGERS;
	/** Living blood (CQ-6, LP-3, LP-4): how a pour into a tank that holds clot revives it. */
	public static ModConfigSpec.DoubleValue CLOT_REVIVE_SHARE;
	public static ModConfigSpec.DoubleValue CLOT_REVIVE_YIELD;
	public static ModConfigSpec.DoubleValue SUTURED_CLOT_REVIVE_YIELD;

	public static void registerServerConfig(Builder builder) {
        builder.push("lidless_door");
        LIDLESS_PASSAGE_LENGTH = builder.comment("How many blocks a player walks through the void behind a Lidless Door before stepping out its far side.")
                .defineInRange("passage_length", 16, 4, 64);
        builder.pop();
        builder.push("weapon_arts");
        WEAPON_ART_LUNGE = builder.translation("hemomancy.configuration.weaponArtLunge")
                .comment("Whether weapon-art strikes (the People's Steeple, the Living Axe) push their wielder forward along the move. False leaves the wielder where they stand.")
                .define("lunge", false);
        builder.pop();
        builder.push("living_land");
        LIVING_LAND_LIFTS_BLOCKS = builder.comment("Whether Living Land lifts real blocks (put back when the strike or raise ends). When false its strikes are conjured copies of the ground, the world is never changed, and the patch cannot be raised.")
                .define("lifts_blocks", true);
        builder.pop();
        builder.push("world_answer");
        WORLD_ANSWER_GROUND_REMEMBERS = builder.comment("Whether grass under a stain that wears away, in a region where much blood has been spilled, turns to stained sod (it turns back as the region quiets). False leaves terrain alone.")
                .define("ground_remembers", true);
        WORLD_ANSWER_SCAVENGERS = builder.comment("Whether wet blood stains draw vampire bats at night or underground, and strong chum pools draw drowned.")
                .define("scavengers", true);
        builder.pop();
        builder.push("living_blood");
        CLOT_REVIVE_SHARE = builder.comment("Share of blood projected or sutured into a tank that holds clot which goes to waking the clot. The rest goes in as fresh blood; a pour that finds no room spends all of it on the clot.")
                .defineInRange("clotReviveShare", 0.5D, 0.0D, 1.0D);
        CLOT_REVIVE_YIELD = builder.comment("Clot woken back to fresh blood by each mL of Blood Projection spent on it. The spent mL is used up.")
                .defineInRange("clotReviveYield", 2.0D, 0.0D, 64.0D);
        SUTURED_CLOT_REVIVE_YIELD = builder.comment("Clot woken back to fresh blood by each mL a Hematic Suture draws from its owner to revive its buffer. The spent mL is used up.")
                .defineInRange("suturedClotReviveYield", 4.0D, 0.0D, 64.0D);
        builder.pop();
        builder.push("succession");
        SUCCESSORS_PER_BLOODLINE = builder.comment("Maximum living successors per bloodline; zero uses workplace capacity only.").defineInRange("per_bloodline_cap", 0, 0, 10000);
        SUCCESSORS_GLOBAL = builder.comment("Maximum living successors across the server; zero disables this safeguard.").defineInRange("global_cap", 0, 0, 100000);
        builder.pop();
		// ───── Blood Volume ─────
		builder.comment("Blood Volume Settings").push("blood_volume");

		BLOOD_REGEN_ENABLED = builder
				.comment("Whether passive blood regeneration is enabled when the blood system is active.")
				.define("bloodRegenEnabled", true);

		BLOOD_REGEN_RATE = builder
				.comment("Amount of blood restored per regen tick.")
				.defineInRange("bloodRegenRate", 2.0, 0.1, 100.0);

		BLOOD_REGEN_INTERVAL = builder
				.comment("How many ticks between each passive blood regen tick. 20 ticks = 1 second.")
				.defineInRange("bloodRegenInterval", 20, 1, 1200);

		BLOOD_DRAIN_ON_DAMAGE_ENABLED = builder
				.comment("Whether the player loses blood volume when taking damage.")
				.define("bloodDrainOnDamageEnabled", true);

		BLOOD_DRAIN_PER_DAMAGE = builder
				.comment("Blood drained per point of damage taken.")
				.defineInRange("bloodDrainPerDamage", 5.0, 0.1, 500.0);

		BLOOD_GAIN_ON_KILL_ENABLED = builder
				.comment("Whether the player gains blood from killing living entities.")
				.define("bloodGainOnKillEnabled", true);

		BLOOD_GAIN_PER_KILL = builder
				.comment("Base blood gained per entity kill.")
				.defineInRange("bloodGainPerKill", 25.0, 1.0, 1000.0);

		BLOOD_GAIN_BOSS_MULTIPLIER = builder
				.comment("Multiplier for blood gained from killing boss entities.")
				.defineInRange("bloodGainBossMultiplier", 5.0, 1.0, 50.0);

		builder.pop();

		// ───── Blood Temperament ─────
		builder.comment("Blood Temperament Settings").push("blood_temperament");

		TEMPER_SHIFT_ON_KILL_ENABLED = builder
				.comment("Whether killing entities shifts the player's blood temper.")
				.define("temperShiftOnKillEnabled", true);

		TEMPER_SHIFT_ON_CAST_ENABLED = builder
				.comment("Whether casting a manipulation shifts the player's blood temper toward its schools.")
				.define("temperShiftOnCastEnabled", true);

		TEMPER_SHIFT_AMOUNT = builder
				.comment("How much temper alignment is gained per relevant kill.")
				.defineInRange("temperShiftAmount", 1.0, 0.1, 100.0);

		TEMPER_SHIFT_ON_MANIP_USE = builder
				.comment("How much temper alignment is gained when using a manipulation of that temper.")
				.defineInRange("temperShiftOnManipUse", 0.5, 0.0, 50.0);

		TEMPER_BOSS_MULTIPLIER = builder
				.comment("Multiplier applied to temper shift when killing a boss entity (Ender Dragon, Wither, Elder Guardian, Warden). Default 10x the base shift amount.")
				.defineInRange("temperBossMultiplier", 10.0, 1.0, 100.0);

		builder.pop();

		// ───── Hematic Salvage ─────
		builder.comment("First-hour Hematic Salvage Settings").push("hematic_salvage");

		HEMATIC_SALVAGE_ENABLED = builder
				.comment("Whether serious wounds can shake Hematic Iron Scrap loose from damaged vanilla iron armor.")
				.define("enabled", true);

		HEMATIC_SALVAGE_MIN_DAMAGE = builder
				.comment("Minimum post-mitigation damage required to roll for Hematic Iron Scrap. 2 damage = 1 heart.")
				.defineInRange("minimumDamage", HematicSalvageRules.DEFAULT_MINIMUM_DAMAGE, 0.0, 100.0);

		HEMATIC_SALVAGE_COOLDOWN_TICKS = builder
				.comment("Ticks between successful Hematic Iron Scrap drops per player.")
				.defineInRange("cooldownTicks", 1200, 0, 72000);

		HEMATIC_SALVAGE_BASE_CHANCE = builder
				.comment("Base chance for Hematic Iron Scrap when the player has at least one damaged vanilla iron armor piece.")
				.defineInRange("baseChance", 0.12, 0.0, 1.0);

		HEMATIC_SALVAGE_CHANCE_PER_PIECE = builder
				.comment("Additional chance per damaged vanilla iron armor piece.")
				.defineInRange("chancePerDamagedPiece", 0.04, 0.0, 1.0);

		HEMATIC_SALVAGE_MAX_CHANCE = builder
				.comment("Maximum Hematic Iron Scrap drop chance after damaged armor bonuses.")
				.defineInRange("maxChance", 0.25, 0.0, 1.0);

		HEMATIC_SALVAGE_MAX_DEGREE = builder
				.comment("Highest Harbinger degree that can receive first-hour Hematic Iron Scrap from wounded iron.")
				.defineInRange("maximumDegree", 2, 0, 8);

		builder.pop();

		// ───── Vascular System ─────
		builder.comment("Vascular System Settings").push("vascular_system");

		VASCULAR_DEGRADATION_ON_DAMAGE_ENABLED = builder
				.comment("Whether taking damage degrades the vascular system of the hit section.")
				.define("vascularDegradationOnDamageEnabled", true);

		VASCULAR_DAMAGE_PER_HIT = builder
				.comment("Vascular health lost per point of damage to a random section.")
				.defineInRange("vascularDamagePerHit", 0.5, 0.01, 50.0);

		VASCULAR_DEGRADATION_ON_MANIP_ENABLED = builder
				.comment("Whether using blood manipulations strains the associated vein section.")
				.define("vascularDegradationOnManipEnabled", true);

		VASCULAR_MANIP_STRAIN = builder
				.comment("Vascular health lost per manipulation use on its associated section, multiplied by the manipulation's rank strain (Humilis/Mediocritas 1, Summa/Magister 2, Perfectus 3).")
				.defineInRange("vascularManipStrain", 1.0, 0.01, 50.0);

		VASCULAR_PASSIVE_HEAL_ENABLED = builder
				.comment("Whether vascular sections passively heal over time.")
				.define("vascularPassiveHealEnabled", true);

		VASCULAR_HEAL_RATE = builder
				.comment("Amount of vascular health restored per heal tick.")
				.defineInRange("vascularHealRate", 0.1, 0.01, 10.0);

		VASCULAR_HEAL_INTERVAL = builder
				.comment("How many ticks between each vascular heal tick. 20 ticks = 1 second.")
				.defineInRange("vascularHealInterval", 100, 1, 6000);

		VASCULAR_DEBUFFS_ENABLED = builder
				.comment("Whether damaged vascular sections apply debuffs (e.g. slowness for dead legs). for players who want an extra level of punishment")
				.define("vascularDebuffsEnabled", false);

		builder.pop();

		// ───── Bloodline ─────
		builder.comment("Bloodline Settings").push("bloodline");

		BLOODLINE_POOL_ENABLED = builder
				.comment("Whether bloodline members passively contribute blood to the shared pool.")
				.define("bloodlinePoolEnabled", true);

		FOREIGN_RESERVOIR_DRAW = builder
				.comment("Whether a player may absorb blood, scrape clot or collect Formations from a machine placed by someone outside their bloodline. Owners and their bloodline always may.")
				.define("foreignReservoirDraw", false);

		BLOODLINE_POOL_CONTRIBUTION_RATE = builder
				.comment("Amount of blood contributed to the shared pool per tick interval.")
				.defineInRange("bloodlinePoolContributionRate", 0.5, 0.01, 100.0);

		BLOODLINE_POOL_CONTRIBUTION_INTERVAL = builder
				.comment("How many ticks between each bloodline pool contribution. 20 ticks = 1 second.")
				.defineInRange("bloodlinePoolContributionInterval", 100, 1, 6000);

		BLOODLINE_POOL_MIN_BLOOD_THRESHOLD = builder
				.comment("Minimum blood percentage a player must have to contribute to the shared pool (0.0-1.0).")
				.defineInRange("bloodlinePoolMinBloodThreshold", 0.25, 0.0, 1.0);

		BLOODLINE_AUTO_DRAW_MAX_RATE = builder
				.comment("Maximum blood per tick that auto-draw can pull from the shared bloodline pool.")
				.defineInRange("bloodlineAutoDrawMaxRate", 2.0, 0.1, 100.0);

		BLOODLINE_HEAL_ENABLED = builder
				.comment("Whether bloodline members can heal each other when nearby.")
				.define("bloodlineHealEnabled", true);

		BLOODLINE_HEAL_AMOUNT = builder
				.comment("Amount of health restored per heal tick from the shared bloodline pool.")
				.defineInRange("bloodlineHealAmount", 1.0, 0.1, 20.0);

		BLOODLINE_HEAL_INTERVAL = builder
				.comment("How many ticks between each bloodline heal tick. 20 ticks = 1 second.")
				.defineInRange("bloodlineHealInterval", 40, 1, 6000);

		BLOODLINE_HEAL_HEALTH_THRESHOLD = builder
				.comment("Player health percentage below which bloodline healing activates (0.0-1.0).")
				.defineInRange("bloodlineHealHealthThreshold", 0.5, 0.05, 1.0);

		BLOODLINE_HEAL_RANGE = builder
				.comment("Maximum distance (in blocks) between bloodline members for healing to work.")
				.defineInRange("bloodlineHealRange", 32.0, 1.0, 256.0);

		FANE_MAX_STAKE_BUDGET = builder
				.comment("Maximum Hematic Stake anchors a single Founding Fane may use.")
				.defineInRange("faneMaxStakeBudget", 12, 3, 64);

		builder.pop();

		// ───── Morphling ─────
		builder.comment("Morphling Settings").push("morphling");

		MORPHLING_PASSIVE_DRAIN_ENABLED = builder
				.comment("Whether an equipped morphling with a positive blood cost passively drains blood.")
				.define("morphlingPassiveDrainEnabled", true);

		MORPHLING_DRAIN_RATE = builder
				.comment("Base blood drained per upkeep interval before scaling by a morphling's blood cost.")
				.defineInRange("morphlingDrainRate", 0.5, 0.01, 100.0);

		MORPHLING_DRAIN_INTERVAL = builder
				.comment("How many ticks between each morphling drain tick. 20 ticks = 1 second.")
				.defineInRange("morphlingDrainInterval", 60, 1, 6000);
		MORPHLING_CRADLE_LEECH_TARGET_PLAYERS = builder
				.comment("Whether Leech Morphling Cradles can target non-owner players.")
				.define("morphlingCradleLeechTargetPlayers", false);

		MORPHLING_HUNGER_ENABLED = builder
				.comment("Whether Mature+ non-wild-bound morphlings track Fed, Hungry, and Starving states. Hunger does not reduce passive strength.")
				.define("hungerEnabled", true);

		MORPHLING_FED_DURATION_TICKS = builder
				.comment("Ticks a fed Mature+ morphling stays Fed before becoming Hungry. 24000 = one Minecraft day.")
				.defineInRange("fedDurationTicks", 24000, 20, 240000);

		MORPHLING_STARVING_DRAIN_RATE = builder
				.comment("Extra blood drained per hunger tick by a Starving morphling when hunger is enabled.")
				.defineInRange("starvingDrainRate", 2.0, 0.0, 100.0);

		MORPHLING_FLEDGLING_BOND_BLOOD = builder
				.comment("Blood a Fledgling morphling must absorb through equipped upkeep before its next incubation.")
				.defineInRange("fledglingBondBlood", 50.0, 0.0, 100000.0);

		MORPHLING_DEVELOPING_BOND_BLOOD = builder
				.comment("Blood a Developing morphling must absorb through equipped upkeep before its next incubation.")
				.defineInRange("developingBondBlood", 100.0, 0.0, 100000.0);

		MORPHLING_MATURE_BOND_BLOOD = builder
				.comment("Blood a Mature morphling must absorb through equipped upkeep before its next incubation.")
				.defineInRange("matureBondBlood", 200.0, 0.0, 100000.0);

		builder.pop();

		builder.comment("Mycophant Encounter Settings").push("mycophant_encounter");
		MYCOPHANT_HUNT_TICKS = builder
				.comment("Eligible Fungal Gardens ticks before the first claim. 18000 = 15 minutes.")
				.defineInRange("huntTicks", 18000, 1200, 144000);
		MYCOPHANT_RETRY_COOLDOWN_TICKS = builder
				.comment("Eligible Fungal Gardens ticks before a failed first hunt claims again. 6000 = 5 minutes.")
				.defineInRange("retryCooldownTicks", 6000, 0, 72000);
		builder.pop();

		// ───── Ghastly Alembic Leak ─────
		builder.comment("Ghastly Alembic Leak Settings").push("alembic_leak");

		ALEMBIC_LEAK_INTERVAL_TICKS = builder
				.comment("How many ticks between each alembic leak tick. 20 ticks = 1 second. "
						+ "Each tick, blood is drained and the blood crystal below is advanced if enough ticks have accumulated.")
				.defineInRange("alembicLeakIntervalTicks", 200, 20, 6000);

		ALEMBIC_LEAK_RATE_PER_TICK = builder
				.comment("Blood drained from the alembic per leak interval when a dripstone is directly below.")
				.defineInRange("alembicLeakRatePerTick", 50.0, 1.0, 2000.0);

		builder.pop();

		// ───── Drudge System ─────
		builder.comment("Drudge System Settings").push("drudge");

		DRUDGE_LEASH_RADIUS = builder
				.comment("Maximum distance (in blocks) a Drudge may wander from its bound SSC before returning.")
				.defineInRange("drudgeLeashRadius", 24, 4, 128);

		DRUDGE_MAX_PER_SSC = builder
				.comment("Maximum number of Drudges that can be bound to a single SSC.")
				.defineInRange("drudgeMaxPerSSC", 3, 1, 10);

		DRUDGE_BIRTH_COST = builder
				.comment("Blood cost (mL) to birth a new Drudge from an SSC using the Drudge Electrode.")
				.defineInRange("drudgeBirthCost", 3000.0, 100.0, 20000.0);

		DRUDGE_ROGUE_TIMEOUT_TICKS = builder
				.comment("Ticks a Drudge will try to pathfind back to its SSC before going rogue (200 = 10 seconds).")
				.defineInRange("drudgeRogueTimeoutTicks", 200, 20, 6000);

		DRUDGE_ACTION_COST_MULTIPLIER = builder
				.comment("Blood cost multiplier applied when a Drudge executes a manipulation (1.5 = 50% more expensive).")
				.defineInRange("drudgeActionCostMultiplier", 1.5, 0.5, 5.0);

		DRUDGE_COOLDOWN_MULTIPLIER = builder
				.comment("Cooldown multiplier applied when a Drudge executes a manipulation (2 = twice as long).")
				.defineInRange("drudgeCooldownMultiplier", 2, 1, 10);

		DRUDGE_REQUIRED_DEGREE = builder
				.comment("Minimum Initiatory Degree required to birth a Drudge (3 = Initiate).")
				.defineInRange("drudgeRequiredDegree", 3, 0, 8);

		DRUDGE_WORK_RADIUS = builder
				.comment("Radius (blocks) within which the Drudge scans for targets to apply its memory.")
				.defineInRange("drudgeWorkRadius", 12, 2, 48);

		builder.pop();

		// ───── Power Systems Guardrails (audit phase 1) ─────
		builder.comment("Power Systems Guardrail Settings — shared governors for stacked passive income, "
				+ "death-saves, and the borrowed-blood reserve. Single sources are never affected; only stacks are disciplined.")
				.push("guardrails");

		CIRCULATION_ENABLED = builder
				.comment("Whether all passive blood income (armor regen, mask trickles, morphling siphons, cradle redistribution) "
						+ "shares one bandwidth window. Disabled = pure pass-through, pre-guardrail behavior.")
				.define("circulationEnabled", true);

		CIRCULATION_BASE_BANDWIDTH = builder
				.comment("Base passive blood income allowed per window, before degree and Capacity scaling.")
				.defineInRange("circulationBaseBandwidth", 6.0, 0.0, 1000.0);

		CIRCULATION_BANDWIDTH_PER_DEGREE = builder
				.comment("Additional bandwidth per Initiatory Degree.")
				.defineInRange("circulationBandwidthPerDegree", 1.5, 0.0, 100.0);

		CIRCULATION_BANDWIDTH_PER_CAPACITY_POINT = builder
				.comment("Additional bandwidth per point of Capacity-skill blood bonus (500 bonus = one skill level).")
				.defineInRange("circulationBandwidthPerCapacityPoint", 0.002, 0.0, 1.0);

		CIRCULATION_WINDOW_TICKS = builder
				.comment("Length of the circulation window in ticks. 20 ticks = 1 second.")
				.defineInRange("circulationWindowTicks", 20, 1, 1200);

		LAST_RITE_ENABLED = builder
				.comment("Whether all death-prevention effects (Ink Mantle, Last-Light Mantle, Silent Archon refusal) "
						+ "share one cooldown: the blood may refuse the return only once per window.")
				.define("lastRiteEnabled", true);

		LAST_RITE_SHARED_COOLDOWN_TICKS = builder
				.comment("Shared cooldown after any death-save fires, in ticks (12000 = 10 minutes).")
				.defineInRange("lastRiteSharedCooldownTicks", 12000, 0, 240000);

		BORROWED_BLOOD_ENABLED = builder
				.comment("Whether the borrowed-blood reserve accepts deposits (Blood Lust overkill lifesteal; "
						+ "Mermaid's Purse feed banking). Draining an existing reserve always works.")
				.define("borrowedBloodEnabled", true);

		BORROWED_BLOOD_CAP = builder
				.comment("Maximum blood the borrowed reserve can hold.")
				.defineInRange("borrowedBloodCap", 500.0, 0.0, 10000.0);

		builder.pop();

		// ───── Rogue Hemomancer Wills ─────
		builder.comment("Rogue Hemomancer Will Settings").push("wills");

		WILL_ENABLED = builder
				.comment("Whether Rogue Hemomancer Will ambushes, anchors, rewards, and bend interactions are enabled.")
				.define("willsEnabled", true);

		WILL_AMBUSH_CHECK_INTERVAL_TICKS = builder
				.comment("Ticks between ambient Will ambush checks per eligible player.")
				.defineInRange("ambushCheckIntervalTicks", 200, 20, 72000);

		WILL_BASE_CHANCE_PER_CHECK = builder
				.comment("Base chance per eligible ambush check before terrain, blood moon, drunkenness, and herald multipliers.")
				.defineInRange("baseChancePerCheck", 0.02, 0.0, 1.0);

		WILL_AMBUSH_COOLDOWN_TICKS = builder
				.comment("Ticks between successful Will ambushes for one player.")
				.defineInRange("ambushCooldownTicks", 24000, 0, 240000);

		WILL_MAX_ACTIVE_PER_PLAYER = builder
				.comment("Maximum ambient hostile Wills allowed near one player before the director skips new anchors.")
				.defineInRange("maxActivePerPlayer", 3, 1, 32);

		WILL_MAX_ACTIVE_PER_DIMENSION = builder
				.comment("Maximum ambient hostile Wills allowed in a dimension before the director skips new anchors.")
				.defineInRange("maxActivePerDimension", 8, 1, 128);

		WILL_TERRAIN_MULTIPLIER = builder
				.comment("Ambush chance multiplier in dark, cave-like, or fungus-adjacent terrain.")
				.defineInRange("terrainMultiplier", 3.0, 0.0, 25.0);

		WILL_BLOOD_MOON_MULTIPLIER = builder
				.comment("Ambush chance multiplier while a Blood Moon is active.")
				.defineInRange("bloodMoonMultiplier", 2.0, 0.0, 25.0);

		WILL_BLOOD_DRUNKENNESS_MULTIPLIER_PER_AMPLIFIER = builder
				.comment("Additional ambush chance multiplier per Blood Drunkenness amplifier level.")
				.defineInRange("bloodDrunkennessMultiplierPerAmplifier", 0.5, 0.0, 10.0);

		WILL_HERALD_MULTIPLIER = builder
				.comment("Ambush chance multiplier while a recent Fungal Whisper herald window is active.")
				.defineInRange("heraldMultiplier", 4.0, 0.0, 25.0);

		WILL_ANCHOR_LIFETIME_TICKS = builder
				.comment("Ticks a Will anchor telegraphs before the ambush materializes.")
				.defineInRange("anchorLifetimeTicks", 80, 1, 1200);

		WILL_FALTER_BURST_FRACTION = builder
				.comment("Fraction of max health one player must deal to a materialized Broken Will within the burst window to make it falter.")
				.defineInRange("falterBurstFraction", 0.25, 0.05, 1.0);

		WILL_FALTER_BURST_WINDOW_TICKS = builder
				.comment("Ticks a single-player damage burst is tracked before it expires for Broken Will faltering.")
				.defineInRange("falterBurstWindowTicks", 80, 20, 400);

		WILL_FALTER_WINDOW_TICKS = builder
				.comment("Ticks a burst-staggered Broken Will remains faltering and bindable.")
				.defineInRange("falterWindowTicks", 100, 1, 1200);

		WILL_ABSORPTION_PROGRESS_REQUIRED = builder
				.comment("Progress required to fully absorb a faltering Broken Will once Blood Absorption latches.")
				.defineInRange("willAbsorptionProgressRequired", 100.0, 1.0, 10000.0);

		WILL_ABSORPTION_GRACE_TICKS = builder
				.comment("Ticks an absorbing Broken Will waits without a Blood Absorption channel before escaping angry.")
				.defineInRange("willAbsorptionGraceTicks", 20, 1, 200);

		WILL_ABSORPTION_ESCAPE_HEALTH_FRACTION = builder
				.comment("Minimum fraction of max health restored when an absorbing Broken Will escapes angry.")
				.defineInRange("willAbsorptionEscapeHealthFraction", 0.4, 0.0, 1.0);

		WILL_ABSORPTION_RAGE_TICKS = builder
				.comment("Ticks an escaped Will resists immediate refalter after a broken absorption channel.")
				.defineInRange("willAbsorptionRageTicks", 160, 1, 2400);

		WILL_BEND_ENABLED = builder
				.comment("Whether faltering Broken Wills can be resolved through blood utilities or Commandeered.")
				.define("bendEnabled", true);

		WILL_COMMANDEER_ENABLED = builder
				.comment("Whether the Commandeer bend may bind faltering Broken Wills into the Puppeteer thread economy.")
				.define("commandeerEnabled", true);

		WILL_CLAIMED_BONUS_CAP_SILENT_ARCHON = builder
				.comment("Extra claimed-Will summon cap granted by the Silent Archon edge.")
				.defineInRange("claimedBonusCapSilentArchon", 1, 0, 8);

		WILL_PUPPETEER_SPAWN_CHANCE = builder
				.comment("Chance for the ambush director to replace one Broken Will slot with a Blood Drunk Puppeteer.")
				.defineInRange("puppeteerSpawnChance", 0.2, 0.0, 1.0);

		WILL_MIN_DEGREE = builder
				.comment("Minimum Harbinger degree for ambient Rogue Will ambushes.")
				.defineInRange("minDegree", 4, 0, 8);

		builder.pop();

		// ───── Cast Outpouring ─────
		builder.comment("Cast Outpouring Settings").push("cast_outpouring");
		builder.pop();

		// ───── Adipocere Crusts ─────
		builder.comment("Adipocere Crust Settings").push("adipocere_crust");
		builder.pop();
	}

}
