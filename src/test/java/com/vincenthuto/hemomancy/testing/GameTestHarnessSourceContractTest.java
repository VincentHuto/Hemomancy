package com.vincenthuto.hemomancy.testing;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

class GameTestHarnessSourceContractTest {

	@Test
	void devOnlyHarnessProvidesCommandsAndEarlyHarbingerScenarios() throws IOException {
		String build = read("build.gradle");
		String guide = read("docs/TESTING.md");

		assertTrue(build.contains("gameTest"), "build must declare the isolated gameTest source set");
		assertTrue(build.contains("tasks.register('alphaCheck')"));

		// Core-loop round two P11: the core loop's fixtures left the catalog for /hemo branches of their own.
		assertTrue(guide.contains("./gradlew.bat alphaCheck"));
		assertTrue(guide.contains("/hemo test setup"));
	}

	@Test
	void isolatedJourneyClientRunAndOperatorGuideRemainAvailable() throws IOException {
		String build = read("build.gradle");
		String guide = read("docs/TESTING.md");

		var runProfile = Pattern.compile("alphaJourneyClient\\s*\\{(?<profile>.*?)^        \\}", Pattern.DOTALL | Pattern.MULTILINE)
				.matcher(build);
		assertTrue(runProfile.find(), "build must declare the alphaJourneyClient run");
		String profile = runProfile.group("profile");
		assertTrue(profile.contains("client()"));
		assertTrue(profile.contains("gameDirectory = project.file('run-alpha-journey')"));
		assertTrue(profile.contains("additionalRuntimeClasspathConfiguration.extendsFrom(clientLocalRuntime)"));
		assertTrue(profile.contains("jvmArguments.addAll(\"-Xms8G\", \"-Xmx24G\")"));
		assertTrue(profile.contains("systemProperty 'neoforge.enabledGameTestNamespaces', project.mod_id"));

		var modBinding = Pattern.compile("\"\\$\\{mod_id\\}\"\\s*\\{(?<binding>.*?)^        \\}",
				Pattern.DOTALL | Pattern.MULTILINE).matcher(build);
		assertTrue(modBinding.find(), "build must bind Hemomancy development sources");
		assertTrue(modBinding.group("binding").contains("sourceSet(sourceSets.main)"));
		assertTrue(modBinding.group("binding").contains("sourceSet(sourceSets.gameTest)"));

		var publication = Pattern.compile("register\\('mavenJava', MavenPublication\\)\\s*\\{(?<publication>.*?)^        \\}",
				Pattern.DOTALL | Pattern.MULTILINE).matcher(build);
		assertTrue(publication.find(), "build must retain the public Java publication boundary");
		assertTrue(!publication.group("publication").contains("gameTest"),
				"release publication must not include the development-only gameTest source set");

		assertTrue(guide.contains("./gradlew.bat runAlphaJourneyClient"));
		assertTrue(guide.contains("create or open a world"));
		assertTrue(guide.contains("/hemo test journey harbinger start"));
		assertTrue(guide.contains("/hemo test journey harbinger next"));
		assertTrue(guide.contains("/hemo test journey unstained start"));
		assertTrue(guide.contains("/hemo test journey unstained next"));
		assertTrue(guide.contains("/hemo test clear"));
		assertTrue(guide.contains("restores the snapshot"));
		assertTrue(guide.contains("`alphaCheck` remains the automated"));
	}

	@Test
	void liberAdvancementUsesTheCraftedItemsPlayerFacingName() throws IOException {
		String language = read("src/main/resources/assets/hemomancy/lang/en_us.json");

		assertTrue(language.contains("\"advancements.hemomancy.liber_sanguinium.title\": \"Liber Sanguinium\""));
	}

}
