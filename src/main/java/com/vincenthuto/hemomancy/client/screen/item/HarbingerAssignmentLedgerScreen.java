package com.vincenthuto.hemomancy.client.screen.item;

import com.vincenthuto.hemomancy.common.mission.shared.BloodBeneathProgress;
import com.mojang.blaze3d.systems.RenderSystem;
import com.vincenthuto.hemomancy.common.mission.alchemist.ClinicalBloodProgress;
import com.vincenthuto.hemomancy.common.mission.alchemist.FirstSeparationLedgerProgress;
import com.vincenthuto.hemomancy.common.mission.alchemist.MorphlingHandlingProgress;
import com.vincenthuto.hemomancy.common.mission.alchemist.PallidVesselProgress;
import com.vincenthuto.hemomancy.common.mission.alchemist.DeepDarkCommissionProgress;
import com.vincenthuto.hemomancy.common.mission.alchemist.PhlegethonticCommissionProgress;
import com.vincenthuto.hemomancy.common.mission.alchemist.OverworldFungalSurveyProgress;
import com.vincenthuto.hemomancy.common.mission.shared.VagrantMindInquiryProgress;
import com.vincenthuto.hemomancy.common.mission.vicar.FirstBloodcraftLedgerProgress;
import com.vincenthuto.hemomancy.common.mission.vicar.VoyagerIntroductionProgress;
import com.vincenthuto.hemomancy.common.mission.voyager.LongDiveProgress;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.degree.EnumArchonPath;
import com.vincenthuto.hemomancy.client.screen.skilltree.harbinger.VeinBackgroundRenderer;
import com.vincenthuto.hemomancy.client.screen.skilltree.shared.MilestoneDrawerState;
import com.vincenthuto.hemomancy.client.screen.skilltree.shared.MilestoneDrawerView;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.ProgressScreenContext;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.ScreenDrawUtils;
import com.vincenthuto.hemomancy.common.mission.artificer.ArtificerProgressionRules;
import com.vincenthuto.hemomancy.common.mission.artificer.ArtificerProgressionRules.Step;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import java.util.*;

public class HarbingerAssignmentLedgerScreen extends Screen {
	private static final int SCREEN_MARGIN = 16;
	private static final int CONTENT_PAD = 18;
	private static final int DRAWER_RESERVED_WIDTH = 176;
	private static final int COLLAPSED_DRAWER_RESERVED_WIDTH = 34;
	private static final int SECTION_GAP = 12;
	private static final int CARD_GAP = 5;
	private static final int PORTRAIT_GAP = 5;
	private static final int PORTRAIT_TEXTURE_SIZE = 48;
	private static final int ASSIGNMENT_CARD_HEIGHT = 30;
	private static final int COLLAPSED_ASSIGNMENT_HEIGHT = ASSIGNMENT_CARD_HEIGHT;
	private static final int GLOBAL_BUTTON_HEIGHT = 16;
	private static final int GLOBAL_BUTTON_GAP = 5;
	private static final int COLLAPSE_ALL_BUTTON_WIDTH = 80;
	private static final int EXPAND_ALL_BUTTON_WIDTH = 72;
	private static final int ASSIGNMENT_LIST_TOP_OFFSET = 57;
	private static final int FIRST_BLOODCRAFT_HEIGHT = 42 + ASSIGNMENT_CARD_HEIGHT + CARD_GAP;
	private static final int FIRST_PROJECTION_HEIGHT = 42 + 2 * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP);
	private static final int FIRST_FORMATION_CRAFT_HEIGHT = FIRST_PROJECTION_HEIGHT;
	private static final int HERMIT_ROAD_HEIGHT = 110;
	private static final int FIRST_DRAWS_HEIGHT = 42 + 3 * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP);
	private static final int FUNGAL_SURVEY_HEIGHT = 42 + 3 * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP);
	private static final int VOYAGER_INTRODUCTION_HEIGHT = 42 + 2 * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP);
	private static final int LONG_DIVE_HEIGHT = 42 + 4 * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP);
	private static final int CIRCUS_REFERRAL_HEIGHT = 42 + ASSIGNMENT_CARD_HEIGHT + CARD_GAP;
	private static final int FIRST_CULTURE_HEIGHT = 42 + ASSIGNMENT_CARD_HEIGHT + CARD_GAP;
	private static final int MORPHLING_HANDLING_HEIGHT = 42 + 2 * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP);
	private static final int PALLID_VESSEL_HEIGHT = 42 + PallidVesselProgress.STEPS * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP);
	private static final int DEEP_DARK_COMMISSION_HEIGHT = 42 + 2 * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP);
	private static final int PHLEGETHONTIC_COMMISSION_HEIGHT = 42 + 3 * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP);
	private static final int VAGRANT_MIND_INQUIRY_HEIGHT = 42 + 4 * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP);
	private static final int FIRST_SEPARATION_HEIGHT = 42 + 8 * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP);
	private static final int BODY_ANSWERS_HEIGHT = 143;
	private static final int RED_TAXONOMY_HEIGHT = 56;
	private static final int ENZYME_MASTERY_HEIGHT = 56;
	private static final int LIVING_BESTIARY_HEIGHT = 68;
	private static final int WOVEN_VESSEL_HEIGHT = 68;
	private static final int VEIN_MASON_HEIGHT = 68;
	private static final int ANCHORITE_D5_HEIGHT = 68;
	private static final int ANCHORITE_D6_HEIGHT = 68;
	private static final int THE_WORN_VOW_HEIGHT = 68;
	private static final int THE_THREE_ANSWERS_HEIGHT = 68;
	private static final int CRIMSON_VESTMENT_HEIGHT = 68;
	private static final int WEIGHT_OF_THE_FRAME_HEIGHT = 68;
	private static final int THE_ASSUMED_LIMB_HEIGHT = 68;
	private static final int COVENANT_WRITTEN_HEIGHT = 68;
	private static final int LIVING_COVENANT_HEIGHT = 68;
	private static final int BLOOD_BENEATH_BLOOD_HEIGHT = 68;
	private static final int SCROLLBAR_WIDTH = 6;
	private static final int SCROLL_STEP = 18;
	private static final int PANEL = 0xD0140505;
	private static final int PANEL_DARK = 0xE0160808;
	private static final int PANEL_ROW = 0xD6281815;
	private static final int PANEL_DONE = 0xD6262217;
	private static final int BORDER = 0xFF552020;
	private static final int BORDER_MUTED = 0xFF3B2420;
	private static final int TITLE = 0xFFE5B19D;
	private static final int TEXT = 0xFFD7C4B6;
	private static final int MUTED = 0xFF9A8A80;
	private static final int DONE = 0xFFB7C982;
	private static final int CURRENT = 0xFFE0A75B;
	private static final int HEADER = 0xFFCC3333;
	private static final int TOOLTIP_CURSOR_OFFSET = 12;
	private static final int TOOLTIP_SCREEN_PAD = 8;
	private static final int TOOLTIP_TEXT_MAX_WIDTH = 240;
	private static final int TOOLTIP_PAD = 4;
	private static final ResourceLocation VICAR_PORTRAIT =
			Hemomancy.rloc("textures/entity/npc/harbinger/harbinger_vicar/harbinger_vicar_portrait.png");
	private static final ResourceLocation ALCHEMIST_PORTRAIT =
			Hemomancy.rloc("textures/entity/npc/harbinger/harbinger_alchemist/harbinger_alchemist_portrait.png");
	private static final ResourceLocation MNEMONIST_PORTRAIT =
			Hemomancy.rloc("textures/entity/npc/harbinger/harbinger_mnemonist/harbinger_mnemonist_portrait.png");
	private static final ResourceLocation VEIN_MASON_PORTRAIT =
			Hemomancy.rloc("textures/entity/npc/harbinger/harbinger_cicatrix_anchorite/harbinger_cicatrix_anchorite_portrait.png");
	private static final ResourceLocation VOYAGER_PORTRAIT =
			Hemomancy.rloc("textures/entity/npc/harbinger/harbinger_voyager/harbinger_voyager_portrait.png");
	private static final ResourceLocation ARTIFICER_PORTRAIT =
			Hemomancy.rloc("textures/entity/npc/harbinger/harbinger_artificer/harbinger_artificer_portrait.png");

	private enum AssignmentCategory {
		MAIN("screen.hemomancy.harbinger_assignment_ledger.assignment_label.main"),
		SIDE("screen.hemomancy.harbinger_assignment_ledger.assignment_label.side"),
		VOCATION("screen.hemomancy.harbinger_assignment_ledger.assignment_label.vocation"),
		CATALOGUE("screen.hemomancy.harbinger_assignment_ledger.assignment_label.catalogue");

		private final String labelKey;
		AssignmentCategory(String labelKey) { this.labelKey = labelKey; }
	}

	private enum AssignmentSection {
		FIRST_BLOODCRAFT(1, AssignmentCategory.MAIN, FIRST_BLOODCRAFT_HEIGHT),
		FIRST_PROJECTION(1, AssignmentCategory.MAIN, FIRST_PROJECTION_HEIGHT),
		FIRST_FORMATION_CRAFT(1, AssignmentCategory.MAIN, FIRST_FORMATION_CRAFT_HEIGHT),
		FIRST_SEPARATION(2, AssignmentCategory.MAIN, FIRST_SEPARATION_HEIGHT),
		HERMIT_ROAD(1, AssignmentCategory.SIDE, HERMIT_ROAD_HEIGHT),
		FIRST_DRAWS(1, AssignmentCategory.SIDE, FIRST_DRAWS_HEIGHT),
		FUNGAL_SURVEY(2, AssignmentCategory.SIDE, FUNGAL_SURVEY_HEIGHT),
        CLINICAL_OBSERVATION(2, AssignmentCategory.SIDE, 42 + 5 * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP)),
        CLINICAL_FIELDWORK(2, AssignmentCategory.SIDE, 42 + 5 * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP)),
		BODY_ANSWERS(2, AssignmentCategory.SIDE, BODY_ANSWERS_HEIGHT),
		RED_TAXONOMY(2, AssignmentCategory.CATALOGUE, RED_TAXONOMY_HEIGHT),
		LIVING_BESTIARY(2, AssignmentCategory.CATALOGUE, LIVING_BESTIARY_HEIGHT),
		ENZYME_MASTERY(2, AssignmentCategory.CATALOGUE, ENZYME_MASTERY_HEIGHT),
		THE_WORN_VOW(2, AssignmentCategory.VOCATION, THE_WORN_VOW_HEIGHT),
		WOVEN_VESSEL(3, AssignmentCategory.MAIN, WOVEN_VESSEL_HEIGHT),
		VOYAGER_INTRODUCTION(3, AssignmentCategory.SIDE, VOYAGER_INTRODUCTION_HEIGHT),
		LONG_DIVE(3, AssignmentCategory.SIDE, LONG_DIVE_HEIGHT),
		CIRCUS_REFERRAL(4, AssignmentCategory.SIDE, CIRCUS_REFERRAL_HEIGHT),
        CIRCUS_SCHOOL(3, AssignmentCategory.SIDE, 42 + 11 * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP)),
		CLINICAL_ECHOES(3, AssignmentCategory.SIDE, 42 + 3 * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP)),
		THE_THREE_ANSWERS(3, AssignmentCategory.VOCATION, THE_THREE_ANSWERS_HEIGHT),
		PALLID_VESSEL(3, AssignmentCategory.VOCATION, PALLID_VESSEL_HEIGHT),
		VEIN_MASON(4, AssignmentCategory.MAIN, VEIN_MASON_HEIGHT),
		FIRST_CULTURE(4, AssignmentCategory.VOCATION, FIRST_CULTURE_HEIGHT),
		MORPHLING_HANDLING(4, AssignmentCategory.VOCATION, MORPHLING_HANDLING_HEIGHT),
		DEEP_DARK_COMMISSION(5, AssignmentCategory.SIDE, DEEP_DARK_COMMISSION_HEIGHT),
		PHLEGETHONTIC_COMMISSION(5, AssignmentCategory.SIDE, PHLEGETHONTIC_COMMISSION_HEIGHT),
		VAGRANT_MIND_INQUIRY(6, AssignmentCategory.SIDE, VAGRANT_MIND_INQUIRY_HEIGHT),
		ANCHORITE_D5(5, AssignmentCategory.SIDE, ANCHORITE_D5_HEIGHT),
		COVENANT_WRITTEN(5, AssignmentCategory.MAIN, COVENANT_WRITTEN_HEIGHT),
		CRIMSON_VESTMENT(5, AssignmentCategory.VOCATION, CRIMSON_VESTMENT_HEIGHT),
		THE_ASSUMED_LIMB(5, AssignmentCategory.VOCATION, THE_ASSUMED_LIMB_HEIGHT),
		LIVING_COVENANT(6, AssignmentCategory.MAIN, LIVING_COVENANT_HEIGHT),
		ANCHORITE_D6(6, AssignmentCategory.SIDE, ANCHORITE_D6_HEIGHT),
		BLOOD_BENEATH_BLOOD(7, AssignmentCategory.MAIN, BLOOD_BENEATH_BLOOD_HEIGHT),
		WEIGHT_OF_THE_FRAME(7, AssignmentCategory.VOCATION, WEIGHT_OF_THE_FRAME_HEIGHT);

		private final int assignmentDegree;
		private final AssignmentCategory category;
		private final int expandedHeight;

		AssignmentSection(int assignmentDegree, AssignmentCategory category, int expandedHeight) {
			this.assignmentDegree = assignmentDegree;
			this.category = category;
			this.expandedHeight = expandedHeight;
		}
	}

	private static final List<AssignmentSection> ORDERED_ASSIGNMENT_SECTIONS = Arrays.stream(AssignmentSection.values())
			.sorted(Comparator.comparingInt((AssignmentSection section) -> section.assignmentDegree)
					.thenComparingInt(section -> section.category.ordinal())
					.thenComparingInt(Enum::ordinal))
			.toList();

	private record AssignmentHitbox(AssignmentSection section, int x, int y, int w, int h) {
		boolean contains(double mx, double my) {
			return mx >= x && mx <= x + w && my >= y && my <= y + h;
		}
	}

	private final int degree;
	private final boolean firstAwakening;
	private final boolean degreeOne;
	private final FirstBloodcraftLedgerProgress firstBloodcraft;
	private final boolean firstRemnant;
	private final boolean firstDrawsBriefed;
	private final int firstDrawsSamples;
	private final int firstDrawsSpecies;
	private final OverworldFungalSurveyProgress fungalSurvey;
	private final VoyagerIntroductionProgress voyagerIntroduction;
	private final LongDiveProgress longDive;
	private final boolean circusDiscovered;
	private final boolean ledgerGranted;
	private final FirstSeparationLedgerProgress firstSeparation;
	private final boolean bodyAnswersBriefed;
	private final boolean bodyAnswersComplete;
	private final int thelemicMemoryCount;
	private final int redTaxonomyCount;
	private final boolean redTaxonomyComplete;
	private final int enzymeMasteryCount;
	private final boolean enzymeMasteryComplete;
	private final boolean firstCultureComplete;
	private final MorphlingHandlingProgress morphlingHandling;
	private final PallidVesselProgress pallidVessel;
	private final DeepDarkCommissionProgress deepDarkCommission;
	private final PhlegethonticCommissionProgress phlegethonticCommission;
	private final VagrantMindInquiryProgress vagrantMindInquiry;
	private final int livingBestiaryCount;
	private final int livingBestiaryTotal;
	private final int morphlingLayerCount;
	private final boolean hasBlankHematicMemory;
	private final boolean mnemonistWovenVesselComplete;
	private final boolean mnemonistFirstWeaveComplete;
	private final boolean vicarMasonsRespiteDirective;
	private final boolean veinMasonFirstLesson;
	private final boolean veinMasonFirstScarLearned;
	private final boolean veinMasonFirstEffigyPattern;
	private final boolean veinMasonFirstEffigyLoadout;
	private final int anchoriteD5Progress;
	private final int anchoriteD6Progress;
	private final boolean artificerArmaturePlaced;
	private final boolean artificerFirstHematicUpgrade;
	private final boolean artificerHematicIronFitting;
	private final boolean artificerFirstForkUpgrade;
	private final boolean artificerForkFitting;
	private final boolean artificerFrameConsecrated;
	private final boolean artificerFirstBloodLustUpgrade;
	private final boolean artificerBloodLustFitting;
	private final boolean artificerMonolithicFrame;
	private final boolean artificerFirstD7Upgrade;
	private final boolean artificerD7Fitting;
	private final boolean artificerFirstLivingGraft;
	private final int artificerLivingWeaponFormCount;
	private final boolean artificerLivingArsenalFitting;
	private final int artificerProgressSteps;
	private final boolean foundedBloodline;
	private final boolean foundingFaneEstablished;
	private final boolean chamberReturned;
	private final boolean covenantThroneBound;
	private final boolean covenantVigilCompleted;
	private final boolean livingCovenantComplete;
	private final int pomesConsumed;
	private final boolean qliphothCommunionComplete;
	private final EnumArchonPath archonPath;
	private final boolean severedPortalOpen;
	private final boolean vesperDefeated;

	private final EnumSet<AssignmentSection> collapsedAssignments = EnumSet.noneOf(AssignmentSection.class);
	private final List<AssignmentHitbox> assignmentHitboxes = new ArrayList<>();
	private final MilestoneDrawerState milestoneState = new MilestoneDrawerState();
	private final VeinBackgroundRenderer veinBg = new VeinBackgroundRenderer();
	private int left;
	private int top;
	private int panelWidth;
	private int panelHeight;
	private int assignmentScrollOffset;
	private int assignmentMaxScroll;
	private Component hoveredAssignmentDescription;
	private int assignmentMouseX;
	private int assignmentMouseY;

	private HarbingerAssignmentLedgerScreen(int degree, boolean firstAwakening, boolean degreeOne,
			FirstBloodcraftLedgerProgress firstBloodcraft,
			boolean firstRemnant, boolean ledgerGranted,
			boolean firstDrawsBriefed, int firstDrawsSamples, int firstDrawsSpecies,
			OverworldFungalSurveyProgress fungalSurvey,
			VoyagerIntroductionProgress voyagerIntroduction,
			LongDiveProgress longDive,
			boolean circusDiscovered,
			FirstSeparationLedgerProgress firstSeparation,
			boolean bodyAnswersBriefed, boolean bodyAnswersComplete, int thelemicMemoryCount,
			int redTaxonomyCount, boolean redTaxonomyComplete,
			int enzymeMasteryCount, boolean enzymeMasteryComplete, boolean firstCultureComplete,
			MorphlingHandlingProgress morphlingHandling,
			PallidVesselProgress pallidVessel,
			DeepDarkCommissionProgress deepDarkCommission,
			PhlegethonticCommissionProgress phlegethonticCommission,
			VagrantMindInquiryProgress vagrantMindInquiry,
			int livingBestiaryCount, int livingBestiaryTotal, int morphlingLayerCount,
			boolean hasBlankHematicMemory, boolean mnemonistWovenVesselComplete,
			boolean mnemonistFirstWeaveComplete,
			boolean vicarMasonsRespiteDirective, boolean veinMasonFirstLesson,
			boolean veinMasonFirstScarLearned,
			boolean veinMasonFirstEffigyPattern, boolean veinMasonFirstEffigyLoadout,
			int anchoriteD5Progress, int anchoriteD6Progress,
			boolean artificerArmaturePlaced, boolean artificerFirstHematicUpgrade,
			boolean artificerHematicIronFitting, boolean artificerFirstForkUpgrade, boolean artificerForkFitting,
			boolean artificerFrameConsecrated, boolean artificerFirstBloodLustUpgrade,
			boolean artificerBloodLustFitting, boolean artificerMonolithicFrame,
			boolean artificerFirstD7Upgrade, boolean artificerD7Fitting, boolean artificerFirstLivingGraft,
			int artificerLivingWeaponFormCount, boolean artificerLivingArsenalFitting,
			int artificerProgressSteps,
			boolean foundedBloodline, boolean foundingFaneEstablished, boolean chamberReturned,
			boolean covenantThroneBound, boolean covenantVigilCompleted, boolean livingCovenantComplete,
			int pomesConsumed, boolean qliphothCommunionComplete, EnumArchonPath archonPath, boolean severedPortalOpen,
			boolean vesperDefeated) {
		super(Component.translatable("screen.hemomancy.harbinger_assignment_ledger.title"));
		this.degree = degree;
		this.firstAwakening = firstAwakening;
		this.degreeOne = degreeOne;
		this.firstBloodcraft = firstBloodcraft;
		this.firstRemnant = firstRemnant;
		this.firstDrawsBriefed = firstDrawsBriefed;
		this.firstDrawsSamples = firstDrawsSamples;
		this.firstDrawsSpecies = firstDrawsSpecies;
		this.fungalSurvey = fungalSurvey;
		this.voyagerIntroduction = voyagerIntroduction;
		this.longDive = longDive;
		this.circusDiscovered = circusDiscovered;
		this.ledgerGranted = ledgerGranted;
		this.firstSeparation = firstSeparation;
		this.bodyAnswersBriefed = bodyAnswersBriefed;
		this.bodyAnswersComplete = bodyAnswersComplete;
		this.thelemicMemoryCount = thelemicMemoryCount;
		this.redTaxonomyCount = redTaxonomyCount;
		this.redTaxonomyComplete = redTaxonomyComplete;
		this.enzymeMasteryCount = enzymeMasteryCount;
		this.enzymeMasteryComplete = enzymeMasteryComplete;
		this.firstCultureComplete = firstCultureComplete;
		this.morphlingHandling = morphlingHandling;
		this.pallidVessel = pallidVessel;
		this.deepDarkCommission = deepDarkCommission;
		this.phlegethonticCommission = phlegethonticCommission;
		this.vagrantMindInquiry = vagrantMindInquiry;
		this.livingBestiaryCount = livingBestiaryCount;
		this.livingBestiaryTotal = livingBestiaryTotal;
		this.morphlingLayerCount = morphlingLayerCount;
		this.hasBlankHematicMemory = hasBlankHematicMemory;
		this.mnemonistWovenVesselComplete = mnemonistWovenVesselComplete;
		this.mnemonistFirstWeaveComplete = mnemonistFirstWeaveComplete;
		this.vicarMasonsRespiteDirective = vicarMasonsRespiteDirective;
		this.veinMasonFirstLesson = veinMasonFirstLesson;
		this.veinMasonFirstScarLearned = veinMasonFirstScarLearned;
		this.veinMasonFirstEffigyPattern = veinMasonFirstEffigyPattern;
		this.veinMasonFirstEffigyLoadout = veinMasonFirstEffigyLoadout;
		this.anchoriteD5Progress = anchoriteD5Progress;
		this.anchoriteD6Progress = anchoriteD6Progress;
		this.artificerArmaturePlaced = artificerArmaturePlaced;
		this.artificerFirstHematicUpgrade = artificerFirstHematicUpgrade;
		this.artificerHematicIronFitting = artificerHematicIronFitting;
		this.artificerFirstForkUpgrade = artificerFirstForkUpgrade;
		this.artificerForkFitting = artificerForkFitting;
		this.artificerFrameConsecrated = artificerFrameConsecrated;
		this.artificerFirstBloodLustUpgrade = artificerFirstBloodLustUpgrade;
		this.artificerBloodLustFitting = artificerBloodLustFitting;
		this.artificerMonolithicFrame = artificerMonolithicFrame;
		this.artificerFirstD7Upgrade = artificerFirstD7Upgrade;
		this.artificerD7Fitting = artificerD7Fitting;
		this.artificerFirstLivingGraft = artificerFirstLivingGraft;
		this.artificerLivingWeaponFormCount = artificerLivingWeaponFormCount;
		this.artificerLivingArsenalFitting = artificerLivingArsenalFitting;
		this.artificerProgressSteps = artificerProgressSteps;
		this.foundedBloodline = foundedBloodline;
		this.foundingFaneEstablished = foundingFaneEstablished;
		this.chamberReturned = chamberReturned;
		this.covenantThroneBound = covenantThroneBound;
		this.covenantVigilCompleted = covenantVigilCompleted;
		this.livingCovenantComplete = livingCovenantComplete;
		this.pomesConsumed = pomesConsumed;
		this.qliphothCommunionComplete = qliphothCommunionComplete;
		this.archonPath = archonPath;
		this.severedPortalOpen = severedPortalOpen;
		this.vesperDefeated = vesperDefeated;

	}

	public static void open(int degree, boolean firstAwakening, boolean degreeOne,
			FirstBloodcraftLedgerProgress firstBloodcraft,
			boolean firstRemnant, boolean ledgerGranted,
			boolean firstDrawsBriefed, int firstDrawsSamples, int firstDrawsSpecies,
			OverworldFungalSurveyProgress fungalSurvey,
			VoyagerIntroductionProgress voyagerIntroduction,
			LongDiveProgress longDive,
			boolean circusDiscovered,
			FirstSeparationLedgerProgress firstSeparation,
			boolean bodyAnswersBriefed, boolean bodyAnswersComplete, int thelemicMemoryCount,
			int redTaxonomyCount, boolean redTaxonomyComplete,
			int enzymeMasteryCount, boolean enzymeMasteryComplete, boolean firstCultureComplete,
			MorphlingHandlingProgress morphlingHandling,
			PallidVesselProgress pallidVessel,
			DeepDarkCommissionProgress deepDarkCommission,
			PhlegethonticCommissionProgress phlegethonticCommission,
			VagrantMindInquiryProgress vagrantMindInquiry,
			int livingBestiaryCount, int livingBestiaryTotal, int morphlingLayerCount,
			boolean hasBlankHematicMemory, boolean mnemonistWovenVesselComplete,
			boolean mnemonistFirstWeaveComplete,
			boolean vicarMasonsRespiteDirective, boolean veinMasonFirstLesson,
			boolean veinMasonFirstScarLearned,
			boolean veinMasonFirstEffigyPattern, boolean veinMasonFirstEffigyLoadout,
			int anchoriteD5Progress, int anchoriteD6Progress,
			boolean artificerArmaturePlaced, boolean artificerFirstHematicUpgrade,
			boolean artificerHematicIronFitting, boolean artificerFirstForkUpgrade, boolean artificerForkFitting,
			boolean artificerFrameConsecrated, boolean artificerFirstBloodLustUpgrade,
			boolean artificerBloodLustFitting, boolean artificerMonolithicFrame,
			boolean artificerFirstD7Upgrade, boolean artificerD7Fitting, boolean artificerFirstLivingGraft,
			int artificerLivingWeaponFormCount, boolean artificerLivingArsenalFitting,
			int artificerProgressSteps,
			boolean foundedBloodline, boolean foundingFaneEstablished, boolean chamberReturned,
			boolean covenantThroneBound, boolean covenantVigilCompleted, boolean livingCovenantComplete,
			int pomesConsumed, boolean qliphothCommunionComplete, EnumArchonPath archonPath, boolean severedPortalOpen,
			boolean vesperDefeated) {
		Minecraft.getInstance().setScreen(new HarbingerAssignmentLedgerScreen(
				degree, firstAwakening, degreeOne, firstBloodcraft,
				firstRemnant, ledgerGranted, firstDrawsBriefed, firstDrawsSamples, firstDrawsSpecies,
				fungalSurvey,
				voyagerIntroduction,
				longDive,
				circusDiscovered,
				firstSeparation,
				bodyAnswersBriefed, bodyAnswersComplete, thelemicMemoryCount,
				redTaxonomyCount, redTaxonomyComplete, enzymeMasteryCount, enzymeMasteryComplete,
				firstCultureComplete,
				morphlingHandling,
				pallidVessel,
				deepDarkCommission,
				phlegethonticCommission,
				vagrantMindInquiry,
				livingBestiaryCount, livingBestiaryTotal, morphlingLayerCount, hasBlankHematicMemory,
				mnemonistWovenVesselComplete, mnemonistFirstWeaveComplete, vicarMasonsRespiteDirective,
				veinMasonFirstLesson, veinMasonFirstScarLearned,
				veinMasonFirstEffigyPattern, veinMasonFirstEffigyLoadout,
				anchoriteD5Progress, anchoriteD6Progress,
				artificerArmaturePlaced, artificerFirstHematicUpgrade, artificerHematicIronFitting,
				artificerFirstForkUpgrade, artificerForkFitting, artificerFrameConsecrated,
				artificerFirstBloodLustUpgrade, artificerBloodLustFitting, artificerMonolithicFrame,
				artificerFirstD7Upgrade, artificerD7Fitting, artificerFirstLivingGraft,
				artificerLivingWeaponFormCount, artificerLivingArsenalFitting,
				artificerProgressSteps,
				foundedBloodline, foundingFaneEstablished, chamberReturned,
				covenantThroneBound, covenantVigilCompleted, livingCovenantComplete,
				pomesConsumed, qliphothCommunionComplete, archonPath, severedPortalOpen, vesperDefeated));
	}

	@Override
	protected void init() {
		this.left = SCREEN_MARGIN;
		this.top = SCREEN_MARGIN;
		this.panelWidth = this.width - SCREEN_MARGIN * 2;
		this.panelHeight = this.height - SCREEN_MARGIN * 2;
		this.milestoneState.open = true;
		this.milestoneState.scrollOffset = 0;
		this.assignmentScrollOffset = 0;
		this.assignmentMaxScroll = 0;
		for (AssignmentSection section : AssignmentSection.values()) {
			if (section.category != AssignmentCategory.MAIN) collapsedAssignments.add(section);
		}
		this.clearWidgets();
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
	}

	@Override
	public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableBlend();

		veinBg.render(gfx, left, top, panelWidth, panelHeight);
		ScreenDrawUtils.drawBorder(gfx, left, top, panelWidth, panelHeight, 0xFF330808, 0xFF220606);
		gfx.drawCenteredString(font, this.title, left + panelWidth / 2, top + 9, TITLE);
		hoveredAssignmentDescription = null;
		assignmentMouseX = mouseX;
		assignmentMouseY = mouseY;

		int contentLeft = contentLeft();
		int contentRight = contentRight();
		int contentTop = contentTop();
		int contentBottom = contentBottom();
		int contentW = Math.max(180, contentRight - contentLeft);
		int contentH = Math.max(120, contentBottom - contentTop);

		gfx.fill(contentLeft - 8, contentTop - 6, contentRight + 8, contentBottom + 6, PANEL);
		ScreenDrawUtils.drawBorder(gfx, contentLeft - 8, contentTop - 6,
				contentW + 16, contentH + 12, BORDER, BORDER_MUTED);
		renderAssignments(gfx, contentLeft, contentTop, contentW, mouseX, mouseY);

		ProgressScreenContext ctx = makeMilestoneContext();
		MilestoneDrawerView.draw(gfx, ctx, milestoneState, mouseX, mouseY);

		super.render(gfx, mouseX, mouseY, partialTick);

		if (MilestoneDrawerView.isOverToggle(ctx, milestoneState, mouseX, mouseY)) {
			String tipKey = milestoneState.open ? "screen.hemomancy.harbinger_assignment_ledger.hide_milestones"
					: "screen.hemomancy.harbinger_assignment_ledger.show_milestones";
			renderRightAnchoredTooltip(gfx, font.split(Component.translatable(tipKey), TOOLTIP_TEXT_MAX_WIDTH),
					mouseX, mouseY);
		}
		renderAssignmentDescriptionTooltip(gfx, mouseX, mouseY);
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (button == 0 && MilestoneDrawerView.isOverToggle(makeMilestoneContext(), milestoneState, mx, my)) {
			milestoneState.open = !milestoneState.open;
			milestoneState.scrollOffset = 0;
			return true;
		}
		if (button == 0 && isOverCollapseAllButton(mx, my)) {
			collapseAllAssignments();
			return true;
		}
		if (button == 0 && isOverExpandAllButton(mx, my)) {
			expandAllAssignments();
			return true;
		}
		if (button == 0 && toggleAssignmentAt(mx, my)) {
			return true;
		}
		return super.mouseClicked(mx, my, button);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
		ProgressScreenContext ctx = makeMilestoneContext();
		if (milestoneState.open && MilestoneDrawerView.isOverDrawer(ctx, milestoneState, mx, my)) {
			milestoneState.scrollOffset = Math.max(0, milestoneState.scrollOffset - (int) (scrollY * 12));
			return true;
		}
		if (isOverAssignmentPanel(mx, my)) {
			assignmentScrollOffset = clampAssignmentScroll(assignmentScrollOffset - (int) (scrollY * SCROLL_STEP));
			return true;
		}
		return super.mouseScrolled(mx, my, scrollX, scrollY);
	}

	private void renderAssignments(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		Component degreeText = Component.translatable("screen.hemomancy.harbinger_assignment_ledger.degree", degree);
		renderAssignmentHeader(gfx, x, y, w,
				Component.translatable("screen.hemomancy.harbinger_assignment_ledger.header"), degreeText);
		renderCollapseControls(gfx, mouseX, mouseY);
		drawProgressBar(gfx, x, y + 44, w, 8, completedAssignmentCount(), visibleAssignmentCount());

		int listY = assignmentListY();
		int listH = assignmentListHeight();
		int listW = w - SCROLLBAR_WIDTH - 4;
		int totalH = totalAssignmentContentHeight();
		assignmentMaxScroll = Math.max(0, totalH - listH);
		assignmentScrollOffset = clampAssignmentScroll(assignmentScrollOffset);

		gfx.enableScissor(x, listY, x + w - SCROLLBAR_WIDTH, listY + listH);
		assignmentHitboxes.clear();
		renderAssignmentList(gfx, x, listY - assignmentScrollOffset, listW, mouseX, mouseY);
		gfx.disableScissor();
		drawAssignmentScrollbar(gfx, x + w - SCROLLBAR_WIDTH, listY, SCROLLBAR_WIDTH, listH, totalH);
	}

	private void renderAssignmentHeader(GuiGraphics gfx, int x, int y, int w, Component title, Component meta) {
		List<FormattedCharSequence> wrapped = font.split(title, w);
		if (!wrapped.isEmpty()) {
			gfx.drawString(font, wrapped.get(0), x, y, HEADER, false);
		}
		gfx.drawString(font, meta, x, y + 12, MUTED, false);
	}

	private void renderCollapseControls(GuiGraphics gfx, int mouseX, int mouseY) {
		renderLedgerButton(gfx, collapseAllButtonX(), globalButtonY(), COLLAPSE_ALL_BUTTON_WIDTH, GLOBAL_BUTTON_HEIGHT,
				Component.translatable("screen.hemomancy.harbinger_assignment_ledger.collapse_all"),
				isOverCollapseAllButton(mouseX, mouseY));
		renderLedgerButton(gfx, expandAllButtonX(), globalButtonY(), EXPAND_ALL_BUTTON_WIDTH, GLOBAL_BUTTON_HEIGHT,
				Component.translatable("screen.hemomancy.harbinger_assignment_ledger.expand_all"),
				isOverExpandAllButton(mouseX, mouseY));
	}

	private void renderLedgerButton(GuiGraphics gfx, int x, int y, int w, int h, Component label, boolean hovered) {
		gfx.fill(x, y, x + w, y + h, hovered ? 0xE03B2420 : PANEL_ROW);
		ScreenDrawUtils.drawBorder(gfx, x, y, w, h, hovered ? BORDER : BORDER_MUTED, 0xAA1E0D0B);
		String text = truncateWithEllipsis(label.getString(), Math.max(20, w - 10));
		int textX = x + Math.max(4, (w - font.width(text)) / 2);
		gfx.drawString(font, text, textX, y + 4, hovered ? CURRENT : TEXT, false);
	}

	private void collapseAllAssignments() {
		collapsedAssignments.clear();
		collapsedAssignments.addAll(EnumSet.allOf(AssignmentSection.class));
		assignmentMaxScroll = Math.max(0, totalAssignmentContentHeight() - assignmentListHeight());
		assignmentScrollOffset = clampAssignmentScroll(assignmentScrollOffset);
	}

	private void expandAllAssignments() {
		collapsedAssignments.clear();
		assignmentMaxScroll = Math.max(0, totalAssignmentContentHeight() - assignmentListHeight());
		assignmentScrollOffset = clampAssignmentScroll(assignmentScrollOffset);
	}

	private boolean isOverCollapseAllButton(double mx, double my) {
		return mx >= collapseAllButtonX() && mx <= collapseAllButtonX() + COLLAPSE_ALL_BUTTON_WIDTH
				&& my >= globalButtonY() && my <= globalButtonY() + GLOBAL_BUTTON_HEIGHT;
	}

	private boolean isOverExpandAllButton(double mx, double my) {
		return mx >= expandAllButtonX() && mx <= expandAllButtonX() + EXPAND_ALL_BUTTON_WIDTH
				&& my >= globalButtonY() && my <= globalButtonY() + GLOBAL_BUTTON_HEIGHT;
	}

	private int collapseAllButtonX() {
		return contentRight() - EXPAND_ALL_BUTTON_WIDTH - GLOBAL_BUTTON_GAP - COLLAPSE_ALL_BUTTON_WIDTH;
	}

	private int expandAllButtonX() {
		return contentRight() - EXPAND_ALL_BUTTON_WIDTH;
	}

	private int globalButtonY() {
		return contentTop() + 23;
	}

	private boolean renderCollapsedAssignmentIfNeeded(GuiGraphics gfx, AssignmentSection section,
			int x, int y, int w, ResourceLocation portrait, String titleKey, String progressKey,
			int progress, int total, boolean done) {
		assignmentHitboxes.add(new AssignmentHitbox(section, x, y, w, assignmentHeight(section)));
		if (!isAssignmentCollapsed(section)) {
			return false;
		}
		renderCollapsedAssignment(gfx, section, x, y, w, portrait, titleKey, progressKey, progress, total, done);
		return true;
	}

	private void renderCollapsedAssignment(GuiGraphics gfx, AssignmentSection section, int x, int y, int w, ResourceLocation portrait,
			String titleKey, String progressKey, int progress, int total, boolean done) {
		int h = COLLAPSED_ASSIGNMENT_HEIGHT;
		renderAssignerPortrait(gfx, portrait, x, y, h);
		int cardX = compactCardX(x, h);
		int cardW = compactCardWidth(w, h);
		gfx.fill(cardX, y, cardX + cardW, y + h, done ? PANEL_DONE : PANEL_ROW);
		ScreenDrawUtils.drawBorder(gfx, cardX, y, cardW, h, done ? BORDER : BORDER_MUTED, 0xAA1E0D0B);

		Component progressText = ledgerProgressLabel(progressKey, progress, total, (cardW - 30) / 2);
		int progressW = font.width(progressText);
		int titleX = cardX + 22;
		int progressX = cardX + cardW - progressW - 8;
		int titleMaxW = Math.max(0, progressX - titleX - 8);

		gfx.drawString(font, Component.literal("+"), cardX + 8, y + 10, done ? DONE : CURRENT, false);
		renderAssignmentLabel(gfx, section, cardX + 22, y + 4, done ? DONE : MUTED);
		renderTruncatedDescription(gfx, Component.translatable(titleKey), titleX, y + 14,
				titleMaxW, done ? DONE : TITLE, assignmentMouseX, assignmentMouseY);
		if (progressX > titleX) {
			gfx.drawString(font, progressText, progressX, y + 14, done ? DONE : CURRENT, false);
			if (!progressText.equals(Component.translatable(progressKey, progress, total))
					&& isMouseOverLine(assignmentMouseX, assignmentMouseY, progressX, y + 14, progressW)) {
				hoveredAssignmentDescription = Component.translatable(progressKey, progress, total);
			}
		}
	}

	private boolean isAssignmentCollapsed(AssignmentSection section) {
		return collapsedAssignments.contains(section);
	}

	private int assignmentHeight(AssignmentSection section) {
		return isAssignmentCollapsed(section) ? COLLAPSED_ASSIGNMENT_HEIGHT : section.expandedHeight;
	}

	private boolean toggleAssignmentAt(double mx, double my) {
		if (!isOverAssignmentPanel(mx, my)) {
			return false;
		}
		for (AssignmentHitbox hitbox : assignmentHitboxes) {
			if (hitbox.contains(mx, my)) {
				if (collapsedAssignments.contains(hitbox.section())) {
					collapsedAssignments.remove(hitbox.section());
				} else {
					collapsedAssignments.add(hitbox.section());
				}
				assignmentScrollOffset = clampAssignmentScroll(assignmentScrollOffset);
				return true;
			}
		}
		return false;
	}

	private int renderAssignmentList(GuiGraphics gfx, int x, int cardY, int w, int mouseX, int mouseY) {
		for (AssignmentSection section : ORDERED_ASSIGNMENT_SECTIONS) {
			if (section.assignmentDegree > degree) continue;
			renderAssignmentSection(gfx, section, x, cardY, w, mouseX, mouseY);
			cardY += assignmentHeight(section) + SECTION_GAP;
		}
		return totalAssignmentContentHeight();
	}

	private void renderAssignmentSection(GuiGraphics gfx, AssignmentSection section,
			int x, int y, int w, int mouseX, int mouseY) {
		switch (section) {
			case FIRST_BLOODCRAFT -> renderFirstBloodcraft(gfx, x, y, w, mouseX, mouseY);
			case FIRST_PROJECTION -> renderFirstProjection(gfx, x, y, w, mouseX, mouseY);
			case FIRST_FORMATION_CRAFT -> renderFirstFormationCraft(gfx, x, y, w, mouseX, mouseY);
			case HERMIT_ROAD -> renderHermitRoad(gfx, x, y, w, mouseX, mouseY);
			case FIRST_DRAWS -> renderFirstDraws(gfx, x, y, w, mouseX, mouseY);
			case FUNGAL_SURVEY -> renderFungalSurvey(gfx, x, y, w, mouseX, mouseY);
			case VOYAGER_INTRODUCTION -> renderVoyagerIntroduction(gfx, x, y, w, mouseX, mouseY);
			case LONG_DIVE -> renderLongDive(gfx, x, y, w, mouseX, mouseY);
			case CIRCUS_REFERRAL -> renderCircusReferral(gfx, x, y, w, mouseX, mouseY);
            case CIRCUS_SCHOOL -> renderCircusSchool(gfx, x, y, w, mouseX, mouseY);
			case FIRST_CULTURE -> renderFirstCulture(gfx, x, y, w, mouseX, mouseY);
			case MORPHLING_HANDLING -> renderMorphlingHandling(gfx, x, y, w, mouseX, mouseY);
			case PALLID_VESSEL -> renderPallidVessel(gfx, x, y, w, mouseX, mouseY);
			case DEEP_DARK_COMMISSION -> renderDeepDarkCommission(gfx, x, y, w, mouseX, mouseY);
			case PHLEGETHONTIC_COMMISSION -> renderPhlegethonticCommission(gfx, x, y, w, mouseX, mouseY);
			case VAGRANT_MIND_INQUIRY -> renderVagrantMindInquiry(gfx, x, y, w, mouseX, mouseY);
			case FIRST_SEPARATION -> renderFirstSeparation(gfx, x, y, w, mouseX, mouseY);
            case CLINICAL_OBSERVATION, CLINICAL_FIELDWORK, CLINICAL_ECHOES ->
                    renderClinical(gfx, section, x, y, w, mouseX, mouseY);
			case BODY_ANSWERS -> renderBodyAnswers(gfx, x, y, w, mouseX, mouseY);
			case RED_TAXONOMY -> renderRedTaxonomy(gfx, x, y, w, mouseX, mouseY);
			case LIVING_BESTIARY -> renderLivingBestiary(gfx, x, y, w, mouseX, mouseY);
			case ENZYME_MASTERY -> renderEnzymeMastery(gfx, x, y, w, mouseX, mouseY);
			case THE_WORN_VOW -> renderTheWornVow(gfx, x, y, w, mouseX, mouseY);
			case WOVEN_VESSEL -> renderWovenVessel(gfx, x, y, w, mouseX, mouseY);
			case THE_THREE_ANSWERS -> renderTheThreeAnswers(gfx, x, y, w, mouseX, mouseY);
			case VEIN_MASON -> renderVeinMason(gfx, x, y, w, mouseX, mouseY);
			case ANCHORITE_D5 -> renderAnchoriteChapter(gfx, AssignmentSection.ANCHORITE_D5, x, y, w,
					anchoriteD5Progress, "d5", mouseX, mouseY);
			case ANCHORITE_D6 -> renderAnchoriteChapter(gfx, AssignmentSection.ANCHORITE_D6, x, y, w,
					anchoriteD6Progress, "d6", mouseX, mouseY);
			case COVENANT_WRITTEN -> renderCovenantWritten(gfx, x, y, w, mouseX, mouseY);
			case CRIMSON_VESTMENT -> renderCrimsonVestment(gfx, x, y, w, mouseX, mouseY);
			case THE_ASSUMED_LIMB -> renderTheAssumedLimb(gfx, x, y, w, mouseX, mouseY);
			case LIVING_COVENANT -> renderLivingCovenant(gfx, x, y, w, mouseX, mouseY);
			case BLOOD_BENEATH_BLOOD -> renderBloodBeneathBlood(gfx, x, y, w, mouseX, mouseY);
			case WEIGHT_OF_THE_FRAME -> renderWeightOfTheFrame(gfx, x, y, w, mouseX, mouseY);
		}
	}

	private void renderFirstBloodcraft(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		int goal = FirstBloodcraftLedgerProgress.ABSORPTION_PROOF_ML;
		int progress = Math.min(goal, (int) firstBloodcraft.absorbedMl());
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.FIRST_BLOODCRAFT, x, y, w, VICAR_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.first_bloodcraft.title",
				"screen.hemomancy.harbinger_assignment_ledger.first_bloodcraft.progress",
				progress, goal, progress == goal)) {
			return;
		}
		gfx.fill(x, y, x + w, y + FIRST_BLOODCRAFT_HEIGHT, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, x, y, w, FIRST_BLOODCRAFT_HEIGHT, BORDER, BORDER_MUTED);
		renderGroupHeader(gfx, AssignmentSection.FIRST_BLOODCRAFT, x + 8, y + 6, w - 16,
				"screen.hemomancy.harbinger_assignment_ledger.first_bloodcraft.title",
				"screen.hemomancy.harbinger_assignment_ledger.first_bloodcraft.progress",
				progress, goal, progress == goal);
		drawProgressBar(gfx, x + 8, y + 31, w - 16, 7, progress, goal);
		int rowY = y + 42;
		renderAssignmentCard(gfx, x + 8, rowY, w - 16, ASSIGNMENT_CARD_HEIGHT, firstBloodcraft.absorptionDone(), VICAR_PORTRAIT,
				Component.translatable("screen.hemomancy.harbinger_assignment_ledger.step.fill_vessel", goal),
				Component.translatable("screen.hemomancy.harbinger_assignment_ledger.step.fill_vessel.desc", goal),
				mouseX, mouseY);
	}

	private void renderFirstProjection(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		int progress = (firstBloodcraft.formationProjected() ? 1 : 0) + (firstBloodcraft.venousStoneProjected() ? 1 : 0);
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.FIRST_PROJECTION, x, y, w, VICAR_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.first_projection.title",
				"screen.hemomancy.harbinger_assignment_ledger.first_bloodcraft.progress", progress, 2, progress == 2)) return;
		gfx.fill(x, y, x + w, y + FIRST_PROJECTION_HEIGHT, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, x, y, w, FIRST_PROJECTION_HEIGHT, BORDER, BORDER_MUTED);
		renderGroupHeader(gfx, AssignmentSection.FIRST_PROJECTION, x + 8, y + 6, w - 16,
				"screen.hemomancy.harbinger_assignment_ledger.first_projection.title",
				"screen.hemomancy.harbinger_assignment_ledger.first_bloodcraft.progress", progress, 2, progress == 2);
		drawProgressBar(gfx, x + 8, y + 31, w - 16, 7, progress, 2);
		int rowY = y + 42;
		renderAssignmentCard(gfx, x + 8, rowY, w - 16, ASSIGNMENT_CARD_HEIGHT, firstBloodcraft.formationProjected(), VICAR_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.project_formation",
				"screen.hemomancy.harbinger_assignment_ledger.step.project_formation.desc", mouseX, mouseY);
		rowY += ASSIGNMENT_CARD_HEIGHT + CARD_GAP;
		renderAssignmentCard(gfx, x + 8, rowY, w - 16, ASSIGNMENT_CARD_HEIGHT, firstBloodcraft.venousStoneProjected(), VICAR_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.project_venous_stone",
				"screen.hemomancy.harbinger_assignment_ledger.step.project_venous_stone.desc", mouseX, mouseY);
	}

	private void renderFirstFormationCraft(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		int progress = (firstBloodcraft.structureCrafted() ? 1 : 0) + (firstBloodcraft.votaryReached() ? 1 : 0);
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.FIRST_FORMATION_CRAFT, x, y, w, VICAR_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.first_formation_craft.title",
				"screen.hemomancy.harbinger_assignment_ledger.first_bloodcraft.progress", progress, 2, progress == 2)) return;
		gfx.fill(x, y, x + w, y + FIRST_FORMATION_CRAFT_HEIGHT, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, x, y, w, FIRST_FORMATION_CRAFT_HEIGHT, BORDER, BORDER_MUTED);
		renderGroupHeader(gfx, AssignmentSection.FIRST_FORMATION_CRAFT, x + 8, y + 6, w - 16,
				"screen.hemomancy.harbinger_assignment_ledger.first_formation_craft.title",
				"screen.hemomancy.harbinger_assignment_ledger.first_bloodcraft.progress", progress, 2, progress == 2);
		drawProgressBar(gfx, x + 8, y + 31, w - 16, 7, progress, 2);
		int rowY = y + 42;
		renderAssignmentCard(gfx, x + 8, rowY, w - 16, ASSIGNMENT_CARD_HEIGHT, firstBloodcraft.structureCrafted(), VICAR_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.first_structure_craft",
				"screen.hemomancy.harbinger_assignment_ledger.step.first_structure_craft.desc", mouseX, mouseY);
		rowY += ASSIGNMENT_CARD_HEIGHT + CARD_GAP;
		renderAssignmentCard(gfx, x + 8, rowY, w - 16, ASSIGNMENT_CARD_HEIGHT, firstBloodcraft.votaryReached(), VICAR_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.return_to_vicar",
				"screen.hemomancy.harbinger_assignment_ledger.step.return_to_vicar.desc", mouseX, mouseY);
	}

	private void renderHermitRoad(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		int progress = hermitRoadProgress();
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.HERMIT_ROAD, x, y, w, VICAR_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.hermit_road.side_title",
				"screen.hemomancy.harbinger_assignment_ledger.hermit_road.progress",
				progress, 2, progress >= 2)) {
			return;
		}
		gfx.fill(x, y, x + w, y + HERMIT_ROAD_HEIGHT, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, x, y, w, HERMIT_ROAD_HEIGHT, BORDER, BORDER_MUTED);
		renderGroupHeader(gfx, AssignmentSection.HERMIT_ROAD, x + 8, y + 6, w - 16,
				"screen.hemomancy.harbinger_assignment_ledger.hermit_road.side_title",
				"screen.hemomancy.harbinger_assignment_ledger.hermit_road.progress",
				progress, 2, progress >= 2);
		drawProgressBar(gfx, x + 8, y + 31, w - 16, 7, progress, 2);
		int rowY = y + 42;
		renderAssignmentCard(gfx, x + 8, rowY, w - 16, ASSIGNMENT_CARD_HEIGHT, firstRemnant, VICAR_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.remnant",
				"screen.hemomancy.harbinger_assignment_ledger.step.remnant.desc", mouseX, mouseY);
		rowY += ASSIGNMENT_CARD_HEIGHT + CARD_GAP;
		renderAssignmentCard(gfx, x + 8, rowY, w - 16, ASSIGNMENT_CARD_HEIGHT, ledgerGranted, VICAR_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.ledger",
				"screen.hemomancy.harbinger_assignment_ledger.step.ledger.desc", mouseX, mouseY);
	}

    private void renderClinical(GuiGraphics gfx, AssignmentSection section, int x, int y, int w, int mx, int my) {
        if (minecraft.player == null) return;
        var p = com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess.clinicalBlood(minecraft.player);
        var microscope = ClinicalBloodProgress.Lesson.MICROSCOPE;
        var injection = ClinicalBloodProgress.Lesson.INJECTION;
        var cabinet = ClinicalBloodProgress.Lesson.CABINET;
        var referral = ClinicalBloodProgress.Lesson.FIELD_REFERRAL;
        var field = ClinicalBloodProgress.Lesson.FIELD_CASE;
        var echo = ClinicalBloodProgress.Lesson.ECHO_REFERRAL;
        var recording = ClinicalBloodProgress.Lesson.CLAIRAUDIOGRAPH;
        String group;
        String[] steps;
        boolean[] done;
        ResourceLocation portrait;
        if (section == AssignmentSection.CLINICAL_OBSERVATION) {
            group = "observation";
            steps = new String[]{"microscope", "examined", "injection", "sources", "cabinet"};
            done = new boolean[]{p.knows(microscope), p.sourceCount() > 0, p.knows(injection), p.sourceCount() >= 3, p.knows(cabinet)};
            portrait = ALCHEMIST_PORTRAIT;
        } else if (section == AssignmentSection.CLINICAL_FIELDWORK) {
            group = "fieldwork";
            steps = new String[]{"crafted", "storage", "iron", "referral", "field_case"};
            done = new boolean[]{p.cabinetCrafted, p.cabinetInserted && p.cabinetWithdrawn,
                    p.hematicIronObtained && p.artificerMet, p.knows(referral), p.knows(field)};
            portrait = ARTIFICER_PORTRAIT;
        } else {
            group = "echoes";
            steps = new String[]{"sources", "echo_referral", "clairaudiograph"};
            done = new boolean[]{p.sourceCount() >= 3, p.knows(echo), p.knows(recording)};
            portrait = MNEMONIST_PORTRAIT;
        }
        int count = 0;
        for (boolean step : done) if (step) count++;
        String title = "hemomancy.clinical.ledger." + group;
        String progress = "screen.hemomancy.harbinger_assignment_ledger.first_separation.progress";
        if (renderCollapsedAssignmentIfNeeded(gfx, section, x, y, w, portrait, title, progress,
                count, done.length, count == done.length)) return;
        gfx.fill(x, y, x + w, y + section.expandedHeight, PANEL_DARK);
        ScreenDrawUtils.drawBorder(gfx, x, y, w, section.expandedHeight, BORDER, BORDER_MUTED);
        renderGroupHeader(gfx, section, x + 8, y + 6, w - 16, title, progress, count, done.length, count == done.length);
        drawProgressBar(gfx, x + 8, y + 31, w - 16, 7, count, done.length);
        for (int i = 0; i < steps.length; i++) renderAssignmentCard(gfx, x + 8,
                y + 42 + i * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP), w - 16, ASSIGNMENT_CARD_HEIGHT,
                done[i], portrait, "hemomancy.clinical.ledger." + steps[i],
                "hemomancy.clinical.ledger." + steps[i] + ".desc", mx, my);
    }

	private void renderFirstDraws(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		int done = (firstDrawsBriefed ? 1 : 0) + (firstDrawsSamples >= 5 ? 1 : 0)
				+ (firstDrawsSpecies >= 3 ? 1 : 0);
		String title = "screen.hemomancy.harbinger_assignment_ledger.first_draws.title";
		String progress = "screen.hemomancy.harbinger_assignment_ledger.first_separation.progress";
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.FIRST_DRAWS, x, y, w,
				ALCHEMIST_PORTRAIT, title, progress, done, 3, done == 3)) return;
		gfx.fill(x, y, x + w, y + FIRST_DRAWS_HEIGHT, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, x, y, w, FIRST_DRAWS_HEIGHT, BORDER, BORDER_MUTED);
		renderGroupHeader(gfx, AssignmentSection.FIRST_DRAWS, x + 8, y + 6, w - 16,
				title, progress, done, 3, done == 3);
		drawProgressBar(gfx, x + 8, y + 31, w - 16, 7, done, 3);
		renderAssignmentCard(gfx, x + 8, y + 42, w - 16, ASSIGNMENT_CARD_HEIGHT,
				firstDrawsBriefed, ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.accept_first_draws",
				"screen.hemomancy.harbinger_assignment_ledger.step.accept_first_draws.desc", mouseX, mouseY);
		renderAssignmentCard(gfx, x + 8, y + 42 + ASSIGNMENT_CARD_HEIGHT + CARD_GAP,
				w - 16, ASSIGNMENT_CARD_HEIGHT, firstDrawsSamples >= 5, ALCHEMIST_PORTRAIT,
				Component.translatable("screen.hemomancy.harbinger_assignment_ledger.step.first_draws_samples",
						Math.min(firstDrawsSamples, 5), 5),
				Component.translatable("screen.hemomancy.harbinger_assignment_ledger.step.first_draws_samples.desc"),
				mouseX, mouseY);
		renderAssignmentCard(gfx, x + 8, y + 42 + 2 * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP),
				w - 16, ASSIGNMENT_CARD_HEIGHT, firstDrawsSpecies >= 3, ALCHEMIST_PORTRAIT,
				Component.translatable("screen.hemomancy.harbinger_assignment_ledger.step.first_draws_species",
						Math.min(firstDrawsSpecies, 3), 3),
				Component.translatable("screen.hemomancy.harbinger_assignment_ledger.step.first_draws_species.desc"),
				mouseX, mouseY);
	}

	private void renderFungalSurvey(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		int done = (fungalSurvey.visited() ? 1 : 0) + (fungalSurvey.specimens() >= 2 ? 1 : 0)
				+ (fungalSurvey.reported() ? 1 : 0);
		String title = "screen.hemomancy.harbinger_assignment_ledger.fungal_survey.title";
		String progress = "screen.hemomancy.harbinger_assignment_ledger.first_separation.progress";
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.FUNGAL_SURVEY, x, y, w,
				ALCHEMIST_PORTRAIT, title, progress, done, 3, fungalSurvey.reported())) return;
		gfx.fill(x, y, x + w, y + FUNGAL_SURVEY_HEIGHT, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, x, y, w, FUNGAL_SURVEY_HEIGHT, BORDER, BORDER_MUTED);
		renderGroupHeader(gfx, AssignmentSection.FUNGAL_SURVEY, x + 8, y + 6, w - 16,
				title, progress, done, 3, fungalSurvey.reported());
		drawProgressBar(gfx, x + 8, y + 31, w - 16, 7, done, 3);
		renderAssignmentCard(gfx, x + 8, y + 42, w - 16, ASSIGNMENT_CARD_HEIGHT,
				fungalSurvey.visited(), VICAR_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.fungal_survey_visit",
				"screen.hemomancy.harbinger_assignment_ledger.step.fungal_survey_visit.desc", mouseX, mouseY);
		renderAssignmentCard(gfx, x + 8, y + 42 + ASSIGNMENT_CARD_HEIGHT + CARD_GAP,
				w - 16, ASSIGNMENT_CARD_HEIGHT, fungalSurvey.specimens() >= 2, ALCHEMIST_PORTRAIT,
				Component.translatable("screen.hemomancy.harbinger_assignment_ledger.step.fungal_survey_specimens",
						Math.min(fungalSurvey.specimens(), 2), 2),
				Component.translatable("screen.hemomancy.harbinger_assignment_ledger.step.fungal_survey_specimens.desc"),
				mouseX, mouseY);
		renderAssignmentCard(gfx, x + 8, y + 42 + 2 * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP),
				w - 16, ASSIGNMENT_CARD_HEIGHT, fungalSurvey.reported(), ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.fungal_survey_report",
				"screen.hemomancy.harbinger_assignment_ledger.step.fungal_survey_report.desc", mouseX, mouseY);
	}

	private void renderVoyagerIntroduction(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		int done = (voyagerIntroduction.observed() ? 1 : 0) + (voyagerIntroduction.reported() ? 1 : 0);
		String title = "screen.hemomancy.harbinger_assignment_ledger.voyager_introduction.title";
		String progress = "screen.hemomancy.harbinger_assignment_ledger.first_separation.progress";
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.VOYAGER_INTRODUCTION, x, y, w,
				VICAR_PORTRAIT, title, progress, done, 2, voyagerIntroduction.reported())) return;
		gfx.fill(x, y, x + w, y + VOYAGER_INTRODUCTION_HEIGHT, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, x, y, w, VOYAGER_INTRODUCTION_HEIGHT, BORDER, BORDER_MUTED);
		renderGroupHeader(gfx, AssignmentSection.VOYAGER_INTRODUCTION, x + 8, y + 6, w - 16,
				title, progress, done, 2, voyagerIntroduction.reported());
		drawProgressBar(gfx, x + 8, y + 31, w - 16, 7, done, 2);
		renderAssignmentCard(gfx, x + 8, y + 42, w - 16, ASSIGNMENT_CARD_HEIGHT,
				voyagerIntroduction.observed(), VOYAGER_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.voyager_observation",
				"screen.hemomancy.harbinger_assignment_ledger.step.voyager_observation.desc", mouseX, mouseY);
		renderAssignmentCard(gfx, x + 8, y + 42 + ASSIGNMENT_CARD_HEIGHT + CARD_GAP,
				w - 16, ASSIGNMENT_CARD_HEIGHT, voyagerIntroduction.reported(), VICAR_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.voyager_report",
				"screen.hemomancy.harbinger_assignment_ledger.step.voyager_report.desc", mouseX, mouseY);
	}

	/** The Long Dive: take the cylinder, record the song, hear it aboard, return it. A finished dive fills every step. */
	private void renderLongDive(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		String title = "screen.hemomancy.harbinger_assignment_ledger.long_dive.title";
		String progress = "screen.hemomancy.harbinger_assignment_ledger.first_separation.progress";
		boolean done = longDive.complete();
		boolean[] complete = {longDive.accepted() || done, longDive.recorded() || longDive.heard() || done,
				longDive.heard() || done, done};
		String[] steps = {"cylinder", "record", "hear", "return"};
		int finished = 0;
		for (boolean step : complete) if (step) finished++;
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.LONG_DIVE, x, y, w,
				VOYAGER_PORTRAIT, title, progress, finished, steps.length, done)) return;
		gfx.fill(x, y, x + w, y + LONG_DIVE_HEIGHT, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, x, y, w, LONG_DIVE_HEIGHT, BORDER, BORDER_MUTED);
		renderGroupHeader(gfx, AssignmentSection.LONG_DIVE, x + 8, y + 6, w - 16,
				title, progress, finished, steps.length, done);
		drawProgressBar(gfx, x + 8, y + 31, w - 16, 7, finished, steps.length);
		for (int i = 0; i < steps.length; i++) {
			String key = "screen.hemomancy.harbinger_assignment_ledger.step.long_dive_" + steps[i];
			renderAssignmentCard(gfx, x + 8, y + 42 + i * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP), w - 16,
					ASSIGNMENT_CARD_HEIGHT, complete[i], VOYAGER_PORTRAIT, key, key + ".desc", mouseX, mouseY);
		}
	}

	private void renderCircusReferral(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		String title = "screen.hemomancy.harbinger_assignment_ledger.circus_referral.title";
		String progress = "screen.hemomancy.harbinger_assignment_ledger.first_separation.progress";
		int done = circusDiscovered ? 1 : 0;
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.CIRCUS_REFERRAL, x, y, w,
				MNEMONIST_PORTRAIT, title, progress, done, 1, circusDiscovered)) return;
		gfx.fill(x, y, x + w, y + CIRCUS_REFERRAL_HEIGHT, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, x, y, w, CIRCUS_REFERRAL_HEIGHT, BORDER, BORDER_MUTED);
		renderGroupHeader(gfx, AssignmentSection.CIRCUS_REFERRAL, x + 8, y + 6, w - 16,
				title, progress, done, 1, circusDiscovered);
		drawProgressBar(gfx, x + 8, y + 31, w - 16, 7, done, 1);
		renderAssignmentCard(gfx, x + 8, y + 42, w - 16, ASSIGNMENT_CARD_HEIGHT,
				circusDiscovered, MNEMONIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.circus_discovery",
				"screen.hemomancy.harbinger_assignment_ledger.step.circus_discovery.desc", mouseX, mouseY);
	}

    private void renderCircusSchool(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
        int done = CircusSchoolLedgerState.completedCount();
        String title = "hemomancy.circus.school.ledger.title";
        String progress = "screen.hemomancy.harbinger_assignment_ledger.first_separation.progress";
        if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.CIRCUS_SCHOOL, x, y, w,
                MNEMONIST_PORTRAIT, title, progress, done, 10, done == 10)) return;
        int height = 42 + 11 * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP);
        gfx.fill(x, y, x + w, y + height, PANEL_DARK);
        ScreenDrawUtils.drawBorder(gfx, x, y, w, height, BORDER, BORDER_MUTED);
        renderGroupHeader(gfx, AssignmentSection.CIRCUS_SCHOOL, x + 8, y + 6, w - 16, title, progress, done, 10, done == 10);
        drawProgressBar(gfx, x + 8, y + 31, w - 16, 7, done, 10);
        int row = 0;
        for (String quest : new String[]{"empty_ring", "wrong_audience", "missing_understudy"}) {
            renderAssignmentCard(gfx, x + 8, y + 42 + row++ * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP), w - 16, ASSIGNMENT_CARD_HEIGHT,
                    CircusSchoolLedgerState.complete("quest." + quest), MNEMONIST_PORTRAIT,
                    "hemomancy.circus.school.ledger." + quest,
                    "hemomancy.circus.school.ledger." + quest + "." + CircusSchoolLedgerState.storyNext(quest), mouseX, mouseY);
        }
        for (var lesson : com.vincenthuto.hemomancy.common.mission.circus.CircusCurriculum.lessons()) {
            String summon = lesson.summon();
            renderAssignmentCard(gfx, x + 8, y + 42 + row++ * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP), w - 16, ASSIGNMENT_CARD_HEIGHT,
                    CircusSchoolLedgerState.complete("practical." + summon), MNEMONIST_PORTRAIT,
                    "hemomancy.circus.school.ledger." + summon,
                    "hemomancy.circus.school.ledger." + summon + "." + CircusSchoolLedgerState.next(summon), mouseX, mouseY);
        }
        renderAssignmentCard(gfx, x + 8, y + 42 + row * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP), w - 16, ASSIGNMENT_CARD_HEIGHT,
                false, MNEMONIST_PORTRAIT, "hemomancy.circus.school.ledger.guest",
                "hemomancy.circus.school.ledger.guest." + (CircusSchoolLedgerState.rewardPending() ? "pending" : "available"), mouseX, mouseY);
    }

	private void renderFirstCulture(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		String title = "screen.hemomancy.harbinger_assignment_ledger.first_culture.title";
		String progress = "screen.hemomancy.harbinger_assignment_ledger.first_separation.progress";
		int done = firstCultureComplete ? 1 : 0;
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.FIRST_CULTURE, x, y, w,
				ALCHEMIST_PORTRAIT, title, progress, done, 1, firstCultureComplete)) return;
		gfx.fill(x, y, x + w, y + FIRST_CULTURE_HEIGHT, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, x, y, w, FIRST_CULTURE_HEIGHT, BORDER, BORDER_MUTED);
		renderGroupHeader(gfx, AssignmentSection.FIRST_CULTURE, x + 8, y + 6, w - 16,
				title, progress, done, 1, firstCultureComplete);
		drawProgressBar(gfx, x + 8, y + 31, w - 16, 7, done, 1);
		renderAssignmentCard(gfx, x + 8, y + 42, w - 16, ASSIGNMENT_CARD_HEIGHT,
				firstCultureComplete, ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.first_culture",
				"screen.hemomancy.harbinger_assignment_ledger.step.first_culture.desc", mouseX, mouseY);
	}

	private void renderMorphlingHandling(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		String title = "screen.hemomancy.harbinger_assignment_ledger.morphling_handling.title";
		String progress = "screen.hemomancy.harbinger_assignment_ledger.first_separation.progress";
		int done = (morphlingHandling.proof() ? 1 : 0) + (morphlingHandling.inspected() ? 1 : 0);
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.MORPHLING_HANDLING, x, y, w,
				ALCHEMIST_PORTRAIT, title, progress, done, 2, morphlingHandling.inspected())) return;
		gfx.fill(x, y, x + w, y + MORPHLING_HANDLING_HEIGHT, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, x, y, w, MORPHLING_HANDLING_HEIGHT, BORDER, BORDER_MUTED);
		renderGroupHeader(gfx, AssignmentSection.MORPHLING_HANDLING, x + 8, y + 6, w - 16,
				title, progress, done, 2, morphlingHandling.inspected());
		drawProgressBar(gfx, x + 8, y + 31, w - 16, 7, done, 2);
		renderAssignmentCard(gfx, x + 8, y + 42, w - 16, ASSIGNMENT_CARD_HEIGHT,
				morphlingHandling.proof(), ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.morphling_proof",
				"screen.hemomancy.harbinger_assignment_ledger.step.morphling_proof.desc", mouseX, mouseY);
		renderAssignmentCard(gfx, x + 8, y + 42 + ASSIGNMENT_CARD_HEIGHT + CARD_GAP,
				w - 16, ASSIGNMENT_CARD_HEIGHT, morphlingHandling.inspected(), ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.morphling_inspection",
				"screen.hemomancy.harbinger_assignment_ledger.step.morphling_inspection.desc", mouseX, mouseY);
	}

	private void renderPallidVessel(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		String title = "screen.hemomancy.harbinger_assignment_ledger.pallid_vessel.title";
		String progress = "screen.hemomancy.harbinger_assignment_ledger.first_separation.progress";
		int done = pallidVessel.completedSteps();
		int total = PallidVesselProgress.STEPS;
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.PALLID_VESSEL, x, y, w,
				ALCHEMIST_PORTRAIT, title, progress, done, total, pallidVessel.reported())) return;
		gfx.fill(x, y, x + w, y + PALLID_VESSEL_HEIGHT, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, x, y, w, PALLID_VESSEL_HEIGHT, BORDER, BORDER_MUTED);
		renderGroupHeader(gfx, AssignmentSection.PALLID_VESSEL, x + 8, y + 6, w - 16,
				title, progress, done, total, pallidVessel.reported());
		drawProgressBar(gfx, x + 8, y + 31, w - 16, 7, done, total);
		String[] steps = {"briefing", "rite", "fill", "report"};
		boolean[] complete = {pallidVessel.briefed(), pallidVessel.riteDone(), pallidVessel.filled(),
				pallidVessel.reported()};
		for (int i = 0; i < steps.length; i++) {
			String key = "screen.hemomancy.harbinger_assignment_ledger.step.pallid_vessel_" + steps[i];
			renderAssignmentCard(gfx, x + 8, y + 42 + i * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP), w - 16,
					ASSIGNMENT_CARD_HEIGHT, complete[i], ALCHEMIST_PORTRAIT, key, key + ".desc", mouseX, mouseY);
		}
	}

	private void renderDeepDarkCommission(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		String title = "screen.hemomancy.harbinger_assignment_ledger.deep_dark_commission.title";
		String progress = "screen.hemomancy.harbinger_assignment_ledger.first_separation.progress";
		int done = (deepDarkCommission.sampleProof() ? 1 : 0) + (deepDarkCommission.reported() ? 1 : 0);
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.DEEP_DARK_COMMISSION, x, y, w,
				ALCHEMIST_PORTRAIT, title, progress, done, 2, deepDarkCommission.reported())) return;
		gfx.fill(x, y, x + w, y + DEEP_DARK_COMMISSION_HEIGHT, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, x, y, w, DEEP_DARK_COMMISSION_HEIGHT, BORDER, BORDER_MUTED);
		renderGroupHeader(gfx, AssignmentSection.DEEP_DARK_COMMISSION, x + 8, y + 6, w - 16,
				title, progress, done, 2, deepDarkCommission.reported());
		drawProgressBar(gfx, x + 8, y + 31, w - 16, 7, done, 2);
		renderAssignmentCard(gfx, x + 8, y + 42, w - 16, ASSIGNMENT_CARD_HEIGHT,
				deepDarkCommission.sampleProof(), ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.deep_dark_analysis",
				"screen.hemomancy.harbinger_assignment_ledger.step.deep_dark_analysis.desc", mouseX, mouseY);
		renderAssignmentCard(gfx, x + 8, y + 42 + ASSIGNMENT_CARD_HEIGHT + CARD_GAP,
				w - 16, ASSIGNMENT_CARD_HEIGHT, deepDarkCommission.reported(), ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.deep_dark_report",
				"screen.hemomancy.harbinger_assignment_ledger.step.deep_dark_report.desc", mouseX, mouseY);
	}

	private void renderPhlegethonticCommission(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		String title = "screen.hemomancy.harbinger_assignment_ledger.phlegethontic_commission.title";
		String progress = "screen.hemomancy.harbinger_assignment_ledger.first_separation.progress";
		int done = (phlegethonticCommission.sampleProof() ? 1 : 0)
				+ (phlegethonticCommission.scyphusCount() >= 5 ? 1 : 0)
				+ (phlegethonticCommission.reported() ? 1 : 0);
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.PHLEGETHONTIC_COMMISSION, x, y, w,
				ALCHEMIST_PORTRAIT, title, progress, done, 3, phlegethonticCommission.reported())) return;
		gfx.fill(x, y, x + w, y + PHLEGETHONTIC_COMMISSION_HEIGHT, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, x, y, w, PHLEGETHONTIC_COMMISSION_HEIGHT, BORDER, BORDER_MUTED);
		renderGroupHeader(gfx, AssignmentSection.PHLEGETHONTIC_COMMISSION, x + 8, y + 6, w - 16,
				title, progress, done, 3, phlegethonticCommission.reported());
		drawProgressBar(gfx, x + 8, y + 31, w - 16, 7, done, 3);
		renderAssignmentCard(gfx, x + 8, y + 42, w - 16, ASSIGNMENT_CARD_HEIGHT,
				phlegethonticCommission.sampleProof(), ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.phlegethontic_sample",
				"screen.hemomancy.harbinger_assignment_ledger.step.phlegethontic_sample.desc", mouseX, mouseY);
		renderAssignmentCard(gfx, x + 8, y + 42 + ASSIGNMENT_CARD_HEIGHT + CARD_GAP,
				w - 16, ASSIGNMENT_CARD_HEIGHT, phlegethonticCommission.scyphusCount() >= 5,
				ALCHEMIST_PORTRAIT,
				Component.translatable("screen.hemomancy.harbinger_assignment_ledger.step.phlegethontic_scyphus",
						phlegethonticCommission.scyphusCount(), 5),
				Component.translatable("screen.hemomancy.harbinger_assignment_ledger.step.phlegethontic_scyphus.desc"),
				mouseX, mouseY);
		renderAssignmentCard(gfx, x + 8, y + 42 + 2 * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP),
				w - 16, ASSIGNMENT_CARD_HEIGHT, phlegethonticCommission.reported(), ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.phlegethontic_report",
				"screen.hemomancy.harbinger_assignment_ledger.step.phlegethontic_report.desc", mouseX, mouseY);
	}

	private void renderVagrantMindInquiry(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		String title = "screen.hemomancy.harbinger_assignment_ledger.vagrant_mind_inquiry.title";
		String progress = "screen.hemomancy.harbinger_assignment_ledger.first_separation.progress";
		int done = (vagrantMindInquiry.mindVisited() ? 1 : 0)
				+ (vagrantMindInquiry.biologyObserved() ? 1 : 0)
				+ (vagrantMindInquiry.memoryReported() ? 1 : 0)
				+ (vagrantMindInquiry.biologyReported() ? 1 : 0);
		boolean complete = vagrantMindInquiry.memoryReported() && vagrantMindInquiry.biologyReported();
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.VAGRANT_MIND_INQUIRY, x, y, w,
				MNEMONIST_PORTRAIT, title, progress, done, 4, complete)) return;
		gfx.fill(x, y, x + w, y + VAGRANT_MIND_INQUIRY_HEIGHT, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, x, y, w, VAGRANT_MIND_INQUIRY_HEIGHT, BORDER, BORDER_MUTED);
		renderGroupHeader(gfx, AssignmentSection.VAGRANT_MIND_INQUIRY, x + 8, y + 6, w - 16,
				title, progress, done, 4, complete);
		drawProgressBar(gfx, x + 8, y + 31, w - 16, 7, done, 4);
		renderAssignmentCard(gfx, x + 8, y + 42, w - 16, ASSIGNMENT_CARD_HEIGHT,
				vagrantMindInquiry.mindVisited(), MNEMONIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.vagrant_mind_visit",
				"screen.hemomancy.harbinger_assignment_ledger.step.vagrant_mind_visit.desc", mouseX, mouseY);
		renderAssignmentCard(gfx, x + 8, y + 42 + ASSIGNMENT_CARD_HEIGHT + CARD_GAP,
				w - 16, ASSIGNMENT_CARD_HEIGHT, vagrantMindInquiry.biologyObserved(), ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.vagrant_biology",
				"screen.hemomancy.harbinger_assignment_ledger.step.vagrant_biology.desc", mouseX, mouseY);
		renderAssignmentCard(gfx, x + 8, y + 42 + 2 * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP),
				w - 16, ASSIGNMENT_CARD_HEIGHT, vagrantMindInquiry.memoryReported(), MNEMONIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.vagrant_memory_report",
				"screen.hemomancy.harbinger_assignment_ledger.step.vagrant_memory_report.desc", mouseX, mouseY);
		renderAssignmentCard(gfx, x + 8, y + 42 + 3 * (ASSIGNMENT_CARD_HEIGHT + CARD_GAP),
				w - 16, ASSIGNMENT_CARD_HEIGHT, vagrantMindInquiry.biologyReported(), ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.vagrant_biology_report",
				"screen.hemomancy.harbinger_assignment_ledger.step.vagrant_biology_report.desc", mouseX, mouseY);
	}

	private void renderFirstSeparation(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		FirstSeparationLedgerProgress progress = firstSeparationProgress();
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.FIRST_SEPARATION, x, y, w, ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.first_separation.title",
				"screen.hemomancy.harbinger_assignment_ledger.first_separation.progress",
				progress.completedSteps(), progress.totalSteps(), progress.complete())) {
			return;
		}
		gfx.fill(x, y, x + w, y + FIRST_SEPARATION_HEIGHT, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, x, y, w, FIRST_SEPARATION_HEIGHT, BORDER, BORDER_MUTED);
		renderGroupHeader(gfx, AssignmentSection.FIRST_SEPARATION, x + 8, y + 6, w - 16,
				"screen.hemomancy.harbinger_assignment_ledger.first_separation.title",
				"screen.hemomancy.harbinger_assignment_ledger.first_separation.progress",
				progress.completedSteps(), progress.totalSteps(), progress.complete());
		drawProgressBar(gfx, x + 8, y + 31, w - 16, 7, progress.completedSteps(), progress.totalSteps());
		int rowY = y + 42;
		renderAssignmentCard(gfx, x + 8, rowY, w - 16, ASSIGNMENT_CARD_HEIGHT, progress.briefed(), ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.accept_first_separation",
				"screen.hemomancy.harbinger_assignment_ledger.step.accept_first_separation.desc", mouseX, mouseY);
		rowY += ASSIGNMENT_CARD_HEIGHT + CARD_GAP;
		renderAssignmentCard(gfx, x + 8, rowY, w - 16, ASSIGNMENT_CARD_HEIGHT, progress.centrifugeAcquired(), ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.obtain_centrifuge",
				"screen.hemomancy.harbinger_assignment_ledger.step.obtain_centrifuge.desc", mouseX, mouseY);
		rowY += ASSIGNMENT_CARD_HEIGHT + CARD_GAP;
		renderAssignmentCard(gfx, x + 8, rowY, w - 16, ASSIGNMENT_CARD_HEIGHT, progress.sampleAcquired(), ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.sample_blood_vial",
				"screen.hemomancy.harbinger_assignment_ledger.step.sample_blood_vial.desc", mouseX, mouseY);
		rowY += ASSIGNMENT_CARD_HEIGHT + CARD_GAP;
		renderAssignmentCard(gfx, x + 8, rowY, w - 16, ASSIGNMENT_CARD_HEIGHT, progress.separationStarted(), ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.start_separation",
				"screen.hemomancy.harbinger_assignment_ledger.step.start_separation.desc", mouseX, mouseY);
		rowY += ASSIGNMENT_CARD_HEIGHT + CARD_GAP;
		renderAssignmentCard(gfx, x + 8, rowY, w - 16, ASSIGNMENT_CARD_HEIGHT, progress.enzymeRecovered(), ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.obtain_enzyme",
				"screen.hemomancy.harbinger_assignment_ledger.step.obtain_enzyme.desc", mouseX, mouseY);
		rowY += ASSIGNMENT_CARD_HEIGHT + CARD_GAP;
		renderAssignmentCard(gfx, x + 8, rowY, w - 16, ASSIGNMENT_CARD_HEIGHT, progress.rewardClaimed(), ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.report_separation",
				"screen.hemomancy.harbinger_assignment_ledger.step.report_separation.desc", mouseX, mouseY);
		rowY += ASSIGNMENT_CARD_HEIGHT + CARD_GAP;
		renderAssignmentCard(gfx, x + 8, rowY, w - 16, ASSIGNMENT_CARD_HEIGHT, progress.distillationRecovered(), ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.first_distillation",
				"screen.hemomancy.harbinger_assignment_ledger.step.first_distillation.desc", mouseX, mouseY);
		rowY += ASSIGNMENT_CARD_HEIGHT + CARD_GAP;
		String settleDescription = progress.concentratedBloodPending()
				? "screen.hemomancy.harbinger_assignment_ledger.step.settle_concentrated_blood.desc.pending"
				: "screen.hemomancy.harbinger_assignment_ledger.step.settle_concentrated_blood.desc";
		renderAssignmentCard(gfx, x + 8, rowY, w - 16, ASSIGNMENT_CARD_HEIGHT, progress.initiateReached(), ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.settle_concentrated_blood",
				settleDescription, mouseX, mouseY);
	}

	private void renderBodyAnswers(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		int progress = bodyAnswersProgress();
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.BODY_ANSWERS, x, y, w, ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.body_answers.side_title",
				"screen.hemomancy.harbinger_assignment_ledger.body_answers.progress",
				progress, 3, progress >= 3)) {
			return;
		}
		gfx.fill(x, y, x + w, y + BODY_ANSWERS_HEIGHT, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, x, y, w, BODY_ANSWERS_HEIGHT, BORDER, BORDER_MUTED);
		renderGroupHeader(gfx, AssignmentSection.BODY_ANSWERS, x + 8, y + 6, w - 16,
				"screen.hemomancy.harbinger_assignment_ledger.body_answers.side_title",
				"screen.hemomancy.harbinger_assignment_ledger.body_answers.progress",
				progress, 3, progress >= 3);
		drawProgressBar(gfx, x + 8, y + 31, w - 16, 7, progress, 3);
		int rowY = y + 42;
		renderAssignmentCard(gfx, x + 8, rowY, w - 16, ASSIGNMENT_CARD_HEIGHT, bodyAnswersBriefed,
				ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.body_answers_briefed",
				"screen.hemomancy.harbinger_assignment_ledger.step.body_answers_briefed.desc", mouseX, mouseY);
		rowY += ASSIGNMENT_CARD_HEIGHT + CARD_GAP;
		renderAssignmentCard(gfx, x + 8, rowY, w - 16, ASSIGNMENT_CARD_HEIGHT, bodyAnswersComplete,
				ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.body_answers_complete",
				"screen.hemomancy.harbinger_assignment_ledger.step.body_answers_complete.desc", mouseX, mouseY);
		rowY += ASSIGNMENT_CARD_HEIGHT + CARD_GAP;
		renderAssignmentCard(gfx, x + 8, rowY, w - 16, ASSIGNMENT_CARD_HEIGHT, thelemicMemoryCount >= 8,
				ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.step.thelemic_memory_catalogue",
				"screen.hemomancy.harbinger_assignment_ledger.step.thelemic_memory_catalogue.desc", mouseX, mouseY);
	}

	private void renderAssignmentCard(GuiGraphics gfx, int x, int y, int w, int h, boolean done,
			ResourceLocation assignerPortrait, String titleKey, String descriptionKey, int mouseX, int mouseY) {
		renderAssignmentCard(gfx, x, y, w, h, done, assignerPortrait,
				Component.translatable(titleKey), Component.translatable(descriptionKey), mouseX, mouseY);
	}

	private void renderAssignmentCard(GuiGraphics gfx, int x, int y, int w, int h, boolean done,
			ResourceLocation assignerPortrait, Component title, Component description, int mouseX, int mouseY) {
		int portraitSize = h;
		renderAssignerPortrait(gfx, assignerPortrait, x, y, portraitSize);
		int cardX = x + portraitSize + PORTRAIT_GAP;
		int cardW = Math.max(40, w - portraitSize - PORTRAIT_GAP);
		gfx.fill(cardX, y, cardX + cardW, y + h, done ? PANEL_DONE : PANEL_ROW);
		ScreenDrawUtils.drawBorder(gfx, cardX, y, cardW, h, done ? BORDER : BORDER_MUTED, 0xAA1E0D0B);
		gfx.drawString(font, Component.literal(done ? "[x]" : "[ ]"), cardX + 8, y + 6, done ? DONE : CURRENT, false);
		renderTruncatedDescription(gfx, title, cardX + 31, y + 5,
				Math.max(20, cardW - 46), done ? DONE : TITLE, mouseX, mouseY);
		renderTruncatedDescription(gfx, description, cardX + 31, y + 17,
				Math.max(20, cardW - 46), done ? TEXT : MUTED, mouseX, mouseY);
	}

	private void renderAssignerPortrait(GuiGraphics gfx, ResourceLocation assignerPortrait, int x, int y, int size) {
		gfx.fill(x, y, x + size, y + size, PANEL_ROW);
		ScreenDrawUtils.drawBorder(gfx, x, y, size, size, BORDER, BORDER_MUTED);

		int innerSize = Math.max(1, size - 2);
		AbstractTexture portraitTexture = Minecraft.getInstance().getTextureManager().getTexture(assignerPortrait);
		portraitTexture.setBlurMipmap(false, false);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		gfx.blit(assignerPortrait, x + 1, y + 1, innerSize, innerSize,
				0.0F, 0.0F,
				PORTRAIT_TEXTURE_SIZE, PORTRAIT_TEXTURE_SIZE,
				PORTRAIT_TEXTURE_SIZE, PORTRAIT_TEXTURE_SIZE);
		portraitTexture.restoreLastBlurMipmap();
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
	}

	private int compactCardX(int x, int h) {
		return x + h + PORTRAIT_GAP;
	}

	private int compactCardWidth(int w, int h) {
		return Math.max(40, w - h - PORTRAIT_GAP);
	}

	private void renderRedTaxonomy(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		int progress = Math.min(redTaxonomyCount, 4);
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.RED_TAXONOMY, x, y, w, ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.red_taxonomy.side_title",
				"screen.hemomancy.harbinger_assignment_ledger.red_taxonomy.progress",
				progress, 4, redTaxonomyComplete)) {
			return;
		}
		int h = RED_TAXONOMY_HEIGHT;
		renderAssignerPortrait(gfx, ALCHEMIST_PORTRAIT, x, y, h);
		int cardX = compactCardX(x, h);
		int cardW = compactCardWidth(w, h);
		gfx.fill(cardX, y, cardX + cardW, y + h, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, cardX, y, cardW, h, BORDER, BORDER_MUTED);
		renderTaxonomyHeader(gfx, cardX + 8, y + 6, cardW - 16);
		drawProgressBar(gfx, cardX + 8, y + 31, cardW - 16, 7, progress, 4);
		renderTruncatedDescription(gfx, Component.translatable(redTaxonomyComplete
						? "screen.hemomancy.harbinger_assignment_ledger.red_taxonomy.complete"
						: "screen.hemomancy.harbinger_assignment_ledger.red_taxonomy.desc"),
				cardX + 8, y + 42, Math.max(20, cardW - 16), redTaxonomyComplete ? TEXT : MUTED, mouseX, mouseY);
	}

	private void renderTaxonomyHeader(GuiGraphics gfx, int x, int y, int w) {
		renderGroupHeader(gfx, AssignmentSection.RED_TAXONOMY, x, y, w,
				"screen.hemomancy.harbinger_assignment_ledger.red_taxonomy.side_title",
				"screen.hemomancy.harbinger_assignment_ledger.red_taxonomy.progress",
				redTaxonomyCount, 4, redTaxonomyComplete);
	}

	private void renderEnzymeMastery(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		int progress = Math.min(enzymeMasteryCount, 8);
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.ENZYME_MASTERY, x, y, w, ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.enzyme_mastery.side_title",
				"screen.hemomancy.harbinger_assignment_ledger.enzyme_mastery.progress",
				progress, 8, enzymeMasteryComplete)) {
			return;
		}
		int h = ENZYME_MASTERY_HEIGHT;
		renderAssignerPortrait(gfx, ALCHEMIST_PORTRAIT, x, y, h);
		int cardX = compactCardX(x, h);
		int cardW = compactCardWidth(w, h);
		gfx.fill(cardX, y, cardX + cardW, y + h, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, cardX, y, cardW, h, BORDER, BORDER_MUTED);
		renderEnzymeMasteryHeader(gfx, cardX + 8, y + 6, cardW - 16);
		drawProgressBar(gfx, cardX + 8, y + 31, cardW - 16, 7, progress, 8);
		renderTruncatedDescription(gfx, Component.translatable(enzymeMasteryComplete
						? "screen.hemomancy.harbinger_assignment_ledger.enzyme_mastery.complete"
						: "screen.hemomancy.harbinger_assignment_ledger.enzyme_mastery.desc"),
				cardX + 8, y + 42, Math.max(20, cardW - 16), enzymeMasteryComplete ? TEXT : MUTED, mouseX, mouseY);
	}

	private void renderLivingBestiary(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		int total = Math.max(1, livingBestiaryTotal);
		int progress = Math.min(livingBestiaryCount, total);
		boolean done = livingBestiaryCount >= total;
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.LIVING_BESTIARY, x, y, w, ALCHEMIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.living_bestiary.side_title",
				"screen.hemomancy.harbinger_assignment_ledger.living_bestiary.progress",
				progress, total, done)) {
			return;
		}
		int h = LIVING_BESTIARY_HEIGHT;
		renderAssignerPortrait(gfx, ALCHEMIST_PORTRAIT, x, y, h);
		int cardX = compactCardX(x, h);
		int cardW = compactCardWidth(w, h);
		gfx.fill(cardX, y, cardX + cardW, y + h, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, cardX, y, cardW, h, BORDER, BORDER_MUTED);
		renderLivingBestiaryHeader(gfx, cardX + 8, y + 6, cardW - 16, total);
		drawProgressBar(gfx, cardX + 8, y + 31, cardW - 16, 7, progress, total);
		renderTruncatedDescription(gfx,
				Component.translatable("screen.hemomancy.harbinger_assignment_ledger.living_bestiary.desc",
						morphlingLayerCount),
				cardX + 8, y + 42, Math.max(20, cardW - 16), MUTED, mouseX, mouseY);
	}

	private void renderLivingBestiaryHeader(GuiGraphics gfx, int x, int y, int w, int total) {
		renderGroupHeader(gfx, AssignmentSection.LIVING_BESTIARY, x, y, w,
				"screen.hemomancy.harbinger_assignment_ledger.living_bestiary.side_title",
				"screen.hemomancy.harbinger_assignment_ledger.living_bestiary.progress",
				livingBestiaryCount, total, livingBestiaryCount >= total);
	}

	private void renderEnzymeMasteryHeader(GuiGraphics gfx, int x, int y, int w) {
		renderGroupHeader(gfx, AssignmentSection.ENZYME_MASTERY, x, y, w,
				"screen.hemomancy.harbinger_assignment_ledger.enzyme_mastery.side_title",
				"screen.hemomancy.harbinger_assignment_ledger.enzyme_mastery.progress",
				enzymeMasteryCount, 8, enzymeMasteryComplete);
	}

	private static final int WOVEN_VESSEL_STEPS = 2;

	private void renderWovenVessel(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		int progress = wovenVesselProgress();
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.WOVEN_VESSEL, x, y, w, MNEMONIST_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.woven_vessel.title",
				"screen.hemomancy.harbinger_assignment_ledger.woven_vessel.progress",
				progress, WOVEN_VESSEL_STEPS, mnemonistFirstWeaveComplete)) {
			return;
		}
		int h = WOVEN_VESSEL_HEIGHT;
		renderAssignerPortrait(gfx, MNEMONIST_PORTRAIT, x, y, h);
		int cardX = compactCardX(x, h);
		int cardW = compactCardWidth(w, h);
		gfx.fill(cardX, y, cardX + cardW, y + h, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, cardX, y, cardW, h, BORDER, BORDER_MUTED);
		renderWovenVesselHeader(gfx, cardX + 8, y + 6, cardW - 16, progress);
		drawProgressBar(gfx, cardX + 8, y + 31, cardW - 16, 7, progress, WOVEN_VESSEL_STEPS);
		renderTruncatedDescription(gfx, Component.translatable(mnemonistFirstWeaveComplete
						? "screen.hemomancy.harbinger_assignment_ledger.woven_vessel.complete"
						: "screen.hemomancy.harbinger_assignment_ledger.woven_vessel.desc"),
				cardX + 8, y + 42, Math.max(20, cardW - 16), mnemonistFirstWeaveComplete ? TEXT : MUTED, mouseX, mouseY);
	}

	private void renderWovenVesselHeader(GuiGraphics gfx, int x, int y, int w, int progress) {
		renderGroupHeader(gfx, AssignmentSection.WOVEN_VESSEL, x, y, w,
				"screen.hemomancy.harbinger_assignment_ledger.woven_vessel.title",
				"screen.hemomancy.harbinger_assignment_ledger.woven_vessel.progress",
				progress, WOVEN_VESSEL_STEPS, mnemonistFirstWeaveComplete);
	}

	/** PT-6: the two required steps, the blank and the first weave. The Mnemonist's index is optional Side work. */
	private int wovenVesselProgress() {
		int completed = 0;
		if (hasBlankHematicMemory || mnemonistFirstWeaveComplete) completed++;
		if (mnemonistFirstWeaveComplete) completed++;
		return completed;
	}

	private void renderGroupHeader(GuiGraphics gfx, AssignmentSection section, int x, int y, int w, String titleKey, String progressKey,
			int progress, int total, boolean done) {
		Component progressText = ledgerProgressLabel(progressKey, progress, total, w / 2);
		int progressX = x + w - font.width(progressText);
		int titleMaxW = Math.max(0, progressX - x - 8);
		renderAssignmentLabel(gfx, section, x, y, done ? DONE : MUTED);
		renderTruncatedDescription(gfx, Component.translatable(titleKey), x, y + 8,
				titleMaxW, done ? DONE : HEADER, assignmentMouseX, assignmentMouseY);
		gfx.drawString(font, progressText, progressX, y + 8, done ? DONE : CURRENT, false);
		if (!progressText.equals(Component.translatable(progressKey, progress, total))
				&& isMouseOverLine(assignmentMouseX, assignmentMouseY, progressX, y + 8, font.width(progressText))) {
			hoveredAssignmentDescription = Component.translatable(progressKey, progress, total);
		}
	}

	private Component ledgerProgressLabel(String progressKey, int progress, int total, int maxWidth) {
		Component label = Component.translatable(progressKey, progress, total);
		return font.width(label) <= maxWidth ? label : Component.literal(progress + "/" + total);
	}

	private void renderAssignmentLabel(GuiGraphics gfx, AssignmentSection section, int x, int y, int color) {
		float scale = 0.75F;
		gfx.pose().pushPose();
		gfx.pose().scale(scale, scale, 1.0F);
		gfx.drawString(font, Component.translatable(section.category.labelKey, section.assignmentDegree),
				(int) (x / scale), (int) (y / scale), color, false);
		gfx.pose().popPose();
	}

	private void renderVeinMason(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		int progress = veinMasonProgress();
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.VEIN_MASON, x, y, w, VEIN_MASON_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.vein_mason.title",
				"screen.hemomancy.harbinger_assignment_ledger.vein_mason.progress",
				progress, 4, veinMasonFirstEffigyLoadout)) {
			return;
		}
		int h = VEIN_MASON_HEIGHT;
		renderAssignerPortrait(gfx, VEIN_MASON_PORTRAIT, x, y, h);
		int cardX = compactCardX(x, h);
		int cardW = compactCardWidth(w, h);
		gfx.fill(cardX, y, cardX + cardW, y + h, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, cardX, y, cardW, h, BORDER, BORDER_MUTED);
		renderVeinMasonHeader(gfx, cardX + 8, y + 6, cardW - 16, progress);
		drawProgressBar(gfx, cardX + 8, y + 31, cardW - 16, 7, progress, 4);
		renderTruncatedDescription(gfx, Component.translatable(veinMasonDescriptionKey()),
				cardX + 8, y + 42, Math.max(20, cardW - 16), veinMasonFirstEffigyLoadout ? TEXT : MUTED, mouseX, mouseY);
	}

	private void renderVeinMasonHeader(GuiGraphics gfx, int x, int y, int w, int progress) {
		renderGroupHeader(gfx, AssignmentSection.VEIN_MASON, x, y, w,
				"screen.hemomancy.harbinger_assignment_ledger.vein_mason.title",
				"screen.hemomancy.harbinger_assignment_ledger.vein_mason.progress",
				progress, 4, veinMasonFirstEffigyLoadout);
	}

	private String veinMasonDescriptionKey() {
		if (veinMasonFirstEffigyLoadout) {
			return "screen.hemomancy.harbinger_assignment_ledger.vein_mason.reward";
		}
		if (!vicarMasonsRespiteDirective) {
			return "screen.hemomancy.harbinger_assignment_ledger.vein_mason.desc";
		}
		if (!veinMasonFirstLesson) {
			return "screen.hemomancy.harbinger_assignment_ledger.vein_mason.find";
		}
		if (!veinMasonFirstScarLearned) {
			return "screen.hemomancy.harbinger_assignment_ledger.vein_mason.carve_scar";
		}
		if (!veinMasonFirstEffigyPattern) {
			return "screen.hemomancy.harbinger_assignment_ledger.vein_mason.prepare_pattern";
		}
		return "screen.hemomancy.harbinger_assignment_ledger.vein_mason.commit_loadout";
	}

	private int veinMasonProgress() {
		int completed = 0;
		if (veinMasonFirstLesson) completed++;
		if (veinMasonFirstScarLearned) completed++;
		if (veinMasonFirstEffigyPattern) completed++;
		if (veinMasonFirstEffigyLoadout) completed++;
		return completed;
	}

	private void renderAnchoriteChapter(GuiGraphics gfx, AssignmentSection section, int x, int y, int w,
			int progress, String chapter, int mouseX, int mouseY) {
		String base = "screen.hemomancy.harbinger_assignment_ledger.anchorite_" + chapter;
		renderCompactChapter(gfx, section, x, y, w, VEIN_MASON_PORTRAIT, base + ".title",
				base + ".progress", progress, 4, progress >= 4,
				base + (progress >= 4 ? ".reward" : ".desc"), mouseX, mouseY);
	}

	private void renderCovenantWritten(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		int progress = foundingFaneEstablished ? 2 : (foundedBloodline ? 1 : 0);
		renderCompactChapter(gfx, AssignmentSection.COVENANT_WRITTEN, x, y, w, VICAR_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.covenant_written.title",
				"screen.hemomancy.harbinger_assignment_ledger.covenant_written.progress",
				progress, 2, foundingFaneEstablished,
				foundingFaneEstablished
						? "screen.hemomancy.harbinger_assignment_ledger.covenant_written.complete"
						: "screen.hemomancy.harbinger_assignment_ledger.covenant_written.desc",
				mouseX, mouseY);
	}

	private void renderLivingCovenant(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		int progress = (chamberReturned ? 1 : 0) + (covenantThroneBound ? 1 : 0)
				+ (covenantVigilCompleted ? 1 : 0);
		renderCompactChapter(gfx, AssignmentSection.LIVING_COVENANT, x, y, w, VICAR_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.living_covenant.title",
				"screen.hemomancy.harbinger_assignment_ledger.living_covenant.progress",
				progress, 3, livingCovenantComplete,
				livingCovenantComplete
						? "screen.hemomancy.harbinger_assignment_ledger.living_covenant.complete"
						: "screen.hemomancy.harbinger_assignment_ledger.living_covenant.desc",
				mouseX, mouseY);
	}

	private void renderBloodBeneathBlood(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		boolean completed = archonPath == EnumArchonPath.SILENTIUM || archonPath == EnumArchonPath.APOTHEOS;
		int progress = BloodBeneathProgress.movements(pomesConsumed, qliphothCommunionComplete, archonPath,
				severedPortalOpen, vesperDefeated);
		String descriptionKey;
		if (archonPath == EnumArchonPath.APOTHEOS) {
			descriptionKey = "screen.hemomancy.harbinger_assignment_ledger.blood_beneath.apotheos_complete";
		} else if (archonPath == EnumArchonPath.APOTHEOS_PENDING) {
			descriptionKey = "screen.hemomancy.harbinger_assignment_ledger.blood_beneath.apotheos_pending";
		} else if (archonPath == EnumArchonPath.SILENTIUM) {
			descriptionKey = "screen.hemomancy.harbinger_assignment_ledger.blood_beneath.complete";
		} else if (severedPortalOpen) {
			descriptionKey = "screen.hemomancy.harbinger_assignment_ledger.blood_beneath.ordeal";
		} else if (archonPath == EnumArchonPath.SILENT_PENDING && vesperDefeated) {
			descriptionKey = "screen.hemomancy.harbinger_assignment_ledger.blood_beneath.absorb";
		} else if (archonPath == EnumArchonPath.SILENT_PENDING) {
			descriptionKey = "screen.hemomancy.harbinger_assignment_ledger.blood_beneath.prune";
		} else if (qliphothCommunionComplete) {
			descriptionKey = "screen.hemomancy.harbinger_assignment_ledger.blood_beneath.revelation";
		} else {
			descriptionKey = "screen.hemomancy.harbinger_assignment_ledger.blood_beneath.pomes";
		}
		renderCompactChapter(gfx, AssignmentSection.BLOOD_BENEATH_BLOOD, x, y, w, VICAR_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.blood_beneath.title",
				"screen.hemomancy.harbinger_assignment_ledger.blood_beneath.progress",
				progress, BloodBeneathProgress.TOTAL, completed, descriptionKey, mouseX, mouseY);
	}

	private void renderCompactChapter(GuiGraphics gfx, AssignmentSection section, int x, int y, int w,
			ResourceLocation portrait, String titleKey, String progressKey, int progress, int total,
			boolean done, String descriptionKey, int mouseX, int mouseY) {
		if (renderCollapsedAssignmentIfNeeded(gfx, section, x, y, w, portrait,
				titleKey, progressKey, progress, total, done)) return;
		int h = section.expandedHeight;
		renderAssignerPortrait(gfx, portrait, x, y, h);
		int cardX = compactCardX(x, h);
		int cardW = compactCardWidth(w, h);
		gfx.fill(cardX, y, cardX + cardW, y + h, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, cardX, y, cardW, h, BORDER, BORDER_MUTED);
		renderGroupHeader(gfx, section, cardX + 8, y + 6, cardW - 16,
				titleKey, progressKey, progress, total, done);
		drawProgressBar(gfx, cardX + 8, y + 31, cardW - 16, 7, progress, total);
		renderTruncatedDescription(gfx, Component.translatable(descriptionKey),
				cardX + 8, y + 42, Math.max(20, cardW - 16), done ? TEXT : MUTED, mouseX, mouseY);
	}

	private void renderTheWornVow(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		int progress = theWornVowProgress();
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.THE_WORN_VOW, x, y, w, ARTIFICER_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.the_worn_vow.title",
				"screen.hemomancy.harbinger_assignment_ledger.the_worn_vow.progress",
				progress, 5, artificerHematicIronFitting)) {
			return;
		}
		renderCompactArtificerAssignment(gfx, AssignmentSection.THE_WORN_VOW, x, y, w,
				ARTIFICER_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.the_worn_vow.title",
				"screen.hemomancy.harbinger_assignment_ledger.the_worn_vow.progress",
				progress, 5, artificerHematicIronFitting,
				theWornVowDescriptionKey(), mouseX, mouseY);
	}

	private void renderTheThreeAnswers(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		int progress = theThreeAnswersProgress();
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.THE_THREE_ANSWERS, x, y, w, ARTIFICER_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.the_three_answers.title",
				"screen.hemomancy.harbinger_assignment_ledger.the_three_answers.progress",
				progress, 7, artificerForkFitting)) {
			return;
		}
		renderCompactArtificerAssignment(gfx, AssignmentSection.THE_THREE_ANSWERS, x, y, w,
				ARTIFICER_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.the_three_answers.title",
				"screen.hemomancy.harbinger_assignment_ledger.the_three_answers.progress",
				progress, 7, artificerForkFitting,
				theThreeAnswersDescriptionKey(), mouseX, mouseY);
	}

	private void renderCrimsonVestment(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		int progress = crimsonVestmentProgress();
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.CRIMSON_VESTMENT, x, y, w, ARTIFICER_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.crimson_vestment.title",
				"screen.hemomancy.harbinger_assignment_ledger.crimson_vestment.progress",
				progress, 7, artificerBloodLustFitting)) {
			return;
		}
		renderCompactArtificerAssignment(gfx, AssignmentSection.CRIMSON_VESTMENT, x, y, w,
				ARTIFICER_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.crimson_vestment.title",
				"screen.hemomancy.harbinger_assignment_ledger.crimson_vestment.progress",
				progress, 7, artificerBloodLustFitting,
				crimsonVestmentDescriptionKey(), mouseX, mouseY);
	}

	private void renderWeightOfTheFrame(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		int progress = weightOfTheFrameProgress();
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.WEIGHT_OF_THE_FRAME, x, y, w, ARTIFICER_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.weight_of_the_frame.title",
				"screen.hemomancy.harbinger_assignment_ledger.weight_of_the_frame.progress",
				progress, 7, artificerD7Fitting)) {
			return;
		}
		renderCompactArtificerAssignment(gfx, AssignmentSection.WEIGHT_OF_THE_FRAME, x, y, w,
				ARTIFICER_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.weight_of_the_frame.title",
				"screen.hemomancy.harbinger_assignment_ledger.weight_of_the_frame.progress",
				progress, 7, artificerD7Fitting,
				weightOfTheFrameDescriptionKey(), mouseX, mouseY);
	}

	private void renderTheAssumedLimb(GuiGraphics gfx, int x, int y, int w, int mouseX, int mouseY) {
		int progress = theAssumedLimbProgress();
		if (renderCollapsedAssignmentIfNeeded(gfx, AssignmentSection.THE_ASSUMED_LIMB, x, y, w, ARTIFICER_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.the_assumed_limb.side_title",
				"screen.hemomancy.harbinger_assignment_ledger.the_assumed_limb.progress",
				progress, 6, artificerLivingArsenalFitting)) {
			return;
		}
		renderCompactArtificerAssignment(gfx, AssignmentSection.THE_ASSUMED_LIMB, x, y, w,
				ARTIFICER_PORTRAIT,
				"screen.hemomancy.harbinger_assignment_ledger.the_assumed_limb.side_title",
				"screen.hemomancy.harbinger_assignment_ledger.the_assumed_limb.progress",
				progress, 6, artificerLivingArsenalFitting,
				theAssumedLimbDescriptionKey(), mouseX, mouseY);
	}

	private void renderCompactArtificerAssignment(GuiGraphics gfx, AssignmentSection section, int x, int y, int w,
			ResourceLocation assignerPortrait, String titleKey,
			String progressKey, int progress, int total, boolean done, String descriptionKey, int mouseX, int mouseY) {
		int h = THE_WORN_VOW_HEIGHT;
		renderAssignerPortrait(gfx, assignerPortrait, x, y, h);
		int cardX = compactCardX(x, h);
		int cardW = compactCardWidth(w, h);
		gfx.fill(cardX, y, cardX + cardW, y + h, PANEL_DARK);
		ScreenDrawUtils.drawBorder(gfx, cardX, y, cardW, h, BORDER, BORDER_MUTED);
		renderGroupHeader(gfx, section, cardX + 8, y + 6, cardW - 16,
				titleKey, progressKey, progress, total, done);
		drawProgressBar(gfx, cardX + 8, y + 31, cardW - 16, 7, progress, total);
		renderTruncatedDescription(gfx, Component.translatable(descriptionKey,
						Math.min(artificerLivingWeaponFormCount, 7), 7),
				cardX + 8, y + 42, Math.max(20, cardW - 16), done ? TEXT : MUTED, mouseX, mouseY);
	}

	private int theWornVowProgress() {
		return switch (artificerStep(0)) {
			case LOCKED, BRIEFING -> 0; case PLACE_ARMATURE -> 1; case FIRST_UPGRADE -> 2;
			case INSPECTION -> 3; case FULL_SET -> 4; case FITTING -> 4; case COMPLETE -> 5; default -> 0;
		};
	}

	private int theThreeAnswersProgress() {
		return switch (artificerStep(1)) {
			case LOCKED, BRIEFING -> 0; case FIRST_UPGRADE -> 1; case INSPECTION -> 2;
			case CORRESPONDENCE -> 3; case FULL_SET -> 4; case DEMONSTRATION -> 5;
			case FITTING -> 6; case COMPLETE -> 7; default -> 0;
		};
	}

	private int crimsonVestmentProgress() {
		return switch (artificerStep(2)) {
			case LOCKED, BRIEFING -> 0; case CONSECRATE -> 1; case INSPECTION -> 2;
			case CORRESPONDENCE -> 3; case FIRST_UPGRADE -> 4; case FULL_SET, DEMONSTRATION -> 5;
			case FITTING -> 6; case COMPLETE -> 7; default -> 0;
		};
	}

	private int weightOfTheFrameProgress() {
		return switch (artificerStep(4)) {
			case LOCKED, BRIEFING -> 0; case CORNERSTONE -> 1; case FIRST_UPGRADE -> 2;
			case INSPECTION -> 3; case MATERIAL_REWARD -> 4; case FULL_SET, DEMONSTRATION -> 5;
			case FITTING -> 6; case COMPLETE -> 7; default -> 0;
		};
	}

	private int theAssumedLimbProgress() {
		return switch (artificerStep(3)) {
			case LOCKED, BRIEFING -> 0; case FIRST_UPGRADE -> 1; case INSPECTION -> 2;
			case DEMONSTRATION -> 3; case LEARN_FORMS -> 4; case FITTING -> 5;
			case COMPLETE -> 6; default -> 0;
		};
	}

	private Step artificerStep(int index) {
		return ArtificerProgressionRules.unpackStep(artificerProgressSteps, index);
	}

	private String theWornVowDescriptionKey() {
		return artificerDescription("the_worn_vow", 0);
	}

	private String theThreeAnswersDescriptionKey() {
		return artificerDescription("the_three_answers", 1);
	}

	private String crimsonVestmentDescriptionKey() {
		return artificerDescription("crimson_vestment", 2);
	}

	private String weightOfTheFrameDescriptionKey() {
		return artificerDescription("weight_of_the_frame", 4);
	}

	private String theAssumedLimbDescriptionKey() {
		return artificerDescription("the_assumed_limb", 3);
	}

	private String artificerDescription(String assignment, int index) {
		return "screen.hemomancy.harbinger_assignment_ledger." + assignment + "."
				+ artificerStep(index).name().toLowerCase(java.util.Locale.ROOT);
	}

	private void drawAssignmentScrollbar(GuiGraphics gfx, int x, int y, int w, int h, int totalH) {
		gfx.fill(x, y, x + w, y + h, 0xAA100504);
		ScreenDrawUtils.drawSimpleBorder(gfx, x, y, w, h, BORDER_MUTED);
		if (assignmentMaxScroll <= 0 || totalH <= 0) {
			gfx.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0x663B2420);
			return;
		}
		int thumbH = Math.max(14, h * h / totalH);
		int travel = Math.max(1, h - thumbH - 2);
		int thumbY = y + 1 + (int) (travel * (assignmentScrollOffset / (float) assignmentMaxScroll));
		gfx.fill(x + 1, thumbY, x + w - 1, thumbY + thumbH, 0xFF8D2323);
	}

	private void renderTruncatedDescription(GuiGraphics gfx, Component description, int x, int y, int maxW,
			int color, int mouseX, int mouseY) {
		String text = description.getString();
		String visible = truncateWithEllipsis(text, maxW);
		gfx.drawString(font, visible, x, y, color, false);
		if (!visible.equals(text) && isMouseOverLine(mouseX, mouseY, x, y, maxW)) {
			hoveredAssignmentDescription = description;
		}
	}

	private String truncateWithEllipsis(String text, int maxW) {
		if (font.width(text) <= maxW) {
			return text;
		}
		String ellipsis = "...";
		if (maxW < font.width(ellipsis)) return font.plainSubstrByWidth(ellipsis, Math.max(0, maxW));
		int textW = Math.max(0, maxW - font.width(ellipsis));
		return font.plainSubstrByWidth(text, textW) + ellipsis;
	}

	private boolean isMouseOverLine(int mouseX, int mouseY, int x, int y, int w) {
		return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + font.lineHeight;
	}

	private void renderAssignmentDescriptionTooltip(GuiGraphics gfx, int mouseX, int mouseY) {
		if (hoveredAssignmentDescription != null) {
			int tooltipX = mouseX + TOOLTIP_CURSOR_OFFSET;
			int availableWidth = Math.max(40,
					this.width - tooltipX - TOOLTIP_SCREEN_PAD - TOOLTIP_PAD * 2);
			int wrapWidth = Math.min(TOOLTIP_TEXT_MAX_WIDTH, availableWidth);
			renderRightAnchoredTooltip(gfx, font.split(hoveredAssignmentDescription, wrapWidth), mouseX, mouseY);
		}
	}

	private void renderRightAnchoredTooltip(GuiGraphics gfx, List<FormattedCharSequence> lines, int mouseX, int mouseY) {
		if (lines.isEmpty()) {
			return;
		}
		int tooltipX = mouseX + TOOLTIP_CURSOR_OFFSET;
		int maxWidth = Math.max(40, this.width - tooltipX - TOOLTIP_SCREEN_PAD - TOOLTIP_PAD * 2);
		int textW = 0;
		for (FormattedCharSequence line : lines) {
			textW = Math.max(textW, Math.min(font.width(line), maxWidth));
		}
		int tooltipW = textW + TOOLTIP_PAD * 2;
		int tooltipH = lines.size() * font.lineHeight + TOOLTIP_PAD * 2;
		int tooltipY = Math.max(TOOLTIP_SCREEN_PAD,
				Math.min(mouseY - 4, this.height - tooltipH - TOOLTIP_SCREEN_PAD));

		var pose = gfx.pose();
		pose.pushPose();
		pose.translate(0.0F, 0.0F, 900.0F);
		gfx.fill(tooltipX - 1, tooltipY - 1, tooltipX + tooltipW + 1, tooltipY + tooltipH + 1, 0xEE12021E);
		ScreenDrawUtils.drawBorder(gfx, tooltipX - 1, tooltipY - 1, tooltipW + 2, tooltipH + 2,
				0xFF3B005F, 0xFF19002E);
		for (int i = 0; i < lines.size(); i++) {
			gfx.drawString(font, lines.get(i), tooltipX + TOOLTIP_PAD,
					tooltipY + TOOLTIP_PAD + i * font.lineHeight, 0xFFFFFFFF, false);
		}
		pose.popPose();
	}

	private void drawProgressBar(GuiGraphics gfx, int x, int y, int w, int h, int completed, int total) {
		gfx.fill(x, y, x + w, y + h, 0xFF2A1715);
		ScreenDrawUtils.drawSimpleBorder(gfx, x, y, w, h, BORDER_MUTED);
		int fillW = total <= 0 ? 0 : (int) ((w - 2) * (completed / (float) total));
		gfx.fill(x + 1, y + 1, x + 1 + fillW, y + h - 1, 0xFF8D2323);
	}

	private int visibleAssignmentCount() {
		return (int) ORDERED_ASSIGNMENT_SECTIONS.stream()
				.filter(section -> section.assignmentDegree <= degree)
				.count();
	}

	private int completedAssignmentCount() {
		return (int) ORDERED_ASSIGNMENT_SECTIONS.stream()
				.filter(section -> section.assignmentDegree <= degree)
				.filter(this::isAssignmentComplete)
				.count();
	}

	private boolean isAssignmentComplete(AssignmentSection section) {
		return switch (section) {
			case FIRST_BLOODCRAFT -> firstBloodcraft.absorptionDone();
			case FIRST_PROJECTION -> firstBloodcraft.formationProjected() && firstBloodcraft.venousStoneProjected();
			case FIRST_FORMATION_CRAFT -> firstBloodcraft.votaryReached();
			case FIRST_SEPARATION -> firstSeparation.complete();
			case HERMIT_ROAD -> hermitRoadProgress() >= 2;
			case FIRST_DRAWS -> firstDrawsBriefed && firstDrawsSamples >= 5 && firstDrawsSpecies >= 3;
			case FUNGAL_SURVEY -> fungalSurvey.reported();
			case VOYAGER_INTRODUCTION -> voyagerIntroduction.reported();
			case LONG_DIVE -> longDive.complete();
			case CIRCUS_REFERRAL -> circusDiscovered;
            case CIRCUS_SCHOOL -> CircusSchoolLedgerState.completedCount() == 10;
			case FIRST_CULTURE -> firstCultureComplete;
			case MORPHLING_HANDLING -> morphlingHandling.inspected();
			case PALLID_VESSEL -> pallidVessel.reported();
			case DEEP_DARK_COMMISSION -> deepDarkCommission.reported();
			case PHLEGETHONTIC_COMMISSION -> phlegethonticCommission.reported();
			case VAGRANT_MIND_INQUIRY -> vagrantMindInquiry.memoryReported() && vagrantMindInquiry.biologyReported();
			case CLINICAL_OBSERVATION, CLINICAL_FIELDWORK, CLINICAL_ECHOES ->
					isClinicalAssignmentComplete(section);
			case BODY_ANSWERS -> bodyAnswersProgress() >= 3;
			case RED_TAXONOMY -> redTaxonomyComplete;
			case LIVING_BESTIARY -> livingBestiaryCount >= Math.max(1, livingBestiaryTotal);
			case ENZYME_MASTERY -> enzymeMasteryComplete;
			case THE_WORN_VOW -> artificerHematicIronFitting;
			case WOVEN_VESSEL -> mnemonistFirstWeaveComplete;
			case THE_THREE_ANSWERS -> artificerForkFitting;
			case VEIN_MASON -> veinMasonFirstEffigyLoadout;
			case ANCHORITE_D5 -> anchoriteD5Progress >= 4;
			case COVENANT_WRITTEN -> foundingFaneEstablished;
			case CRIMSON_VESTMENT -> artificerBloodLustFitting;
			case THE_ASSUMED_LIMB -> artificerLivingArsenalFitting;
			case LIVING_COVENANT -> livingCovenantComplete;
			case ANCHORITE_D6 -> anchoriteD6Progress >= 4;
			case BLOOD_BENEATH_BLOOD -> archonPath == EnumArchonPath.SILENTIUM || archonPath == EnumArchonPath.APOTHEOS;
			case WEIGHT_OF_THE_FRAME -> artificerD7Fitting;
		};
	}

	private boolean isClinicalAssignmentComplete(AssignmentSection section) {
		if (minecraft.player == null) return false;
		ClinicalBloodProgress progress = com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess
				.clinicalBlood(minecraft.player);
		return switch (section) {
			case CLINICAL_OBSERVATION -> progress.knows(ClinicalBloodProgress.Lesson.MICROSCOPE)
					&& progress.sourceCount() >= 3
					&& progress.knows(ClinicalBloodProgress.Lesson.INJECTION)
					&& progress.knows(ClinicalBloodProgress.Lesson.CABINET);
			case CLINICAL_FIELDWORK -> progress.cabinetCrafted
					&& progress.cabinetInserted && progress.cabinetWithdrawn
					&& progress.hematicIronObtained && progress.artificerMet
					&& progress.knows(ClinicalBloodProgress.Lesson.FIELD_REFERRAL)
					&& progress.knows(ClinicalBloodProgress.Lesson.FIELD_CASE);
			case CLINICAL_ECHOES -> progress.sourceCount() >= 3
					&& progress.knows(ClinicalBloodProgress.Lesson.ECHO_REFERRAL)
					&& progress.knows(ClinicalBloodProgress.Lesson.CLAIRAUDIOGRAPH);
			default -> false;
		};
	}

	private int totalAssignmentContentHeight() {
		int total = 0;
		for (AssignmentSection section : ORDERED_ASSIGNMENT_SECTIONS) {
			if (section.assignmentDegree > degree) continue;
			if (total > 0) {
				total += SECTION_GAP;
			}
			total += assignmentHeight(section);
		}
		return total;
	}

	private int hermitRoadProgress() {
		int completed = 0;
		if (firstRemnant) completed++;
		if (ledgerGranted) completed++;
		return completed;
	}

	private FirstSeparationLedgerProgress firstSeparationProgress() {
		return firstSeparation;
	}

	private int bodyAnswersProgress() {
		int completed = 0;
		if (bodyAnswersBriefed) completed++;
		if (bodyAnswersComplete) completed++;
		if (thelemicMemoryCount >= 8) completed++;
		return completed;
	}

	private int clampAssignmentScroll(int scroll) {
		return Math.max(0, Math.min(scroll, assignmentMaxScroll));
	}

	private boolean isOverAssignmentPanel(double mx, double my) {
		return mx >= contentLeft() && mx <= contentRight()
				&& my >= assignmentListY() && my <= contentBottom();
	}

	private int assignmentListY() {
		return contentTop() + ASSIGNMENT_LIST_TOP_OFFSET;
	}

	private int assignmentListHeight() {
		return Math.max(38, contentBottom() - assignmentListY());
	}

	private int contentLeft() {
		return milestoneState.open ? left + DRAWER_RESERVED_WIDTH : left + COLLAPSED_DRAWER_RESERVED_WIDTH + CONTENT_PAD;
	}

	private int contentRight() {
		return left + panelWidth - CONTENT_PAD;
	}

	private int contentTop() {
		return top + 30;
	}

	private int contentBottom() {
		return top + panelHeight - CONTENT_PAD;
	}

	private ProgressScreenContext makeMilestoneContext() {
		return new ProgressScreenContext(font, left, top, panelWidth, panelHeight, degree);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
