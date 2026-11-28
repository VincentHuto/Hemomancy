package com.vincenthuto.hemomancy.client.render.world;

import org.junit.jupiter.api.Test;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class ChamberOfWillEffectsSourceTest {
    private static final Path SILENT_ARCHON_FOG_SHADER = Path.of(
            "src/main/resources/assets/hemomancy/shaders/core/world/silent_archon_fog.json");
    private static final Path SILENT_ARCHON_FOG_FRAGMENT = Path.of(
            "src/main/resources/assets/hemomancy/shaders/core/world/silent_archon_fog.fsh");
    private static final Path SILENT_ARCHON_STORM_CLOUD_FRAGMENT = Path.of(
            "src/main/resources/assets/hemomancy/shaders/core/world/silent_archon_storm_cloud.fsh");
	private static final Path SILENT_ARCHON_SKY_TEXTURE = Path.of(
			"src/main/resources/assets/hemomancy/textures/environment/silent_archon_sky.png");
	private static final Path SILENT_ARCHON_CLOUD_TEXTURE = Path.of(
			"src/main/resources/assets/hemomancy/textures/environment/silent_archon_clouds.png");
	private static final Path QLIPHOTH_SKY_TEXTURE = Path.of(
			"src/main/resources/assets/hemomancy/textures/environment/qliphoth_communion_sky.png");
	private static final Path QLIPHOTH_CLOUD_TEXTURE = Path.of(
			"src/main/resources/assets/hemomancy/textures/environment/qliphoth_communion_clouds.png");
	private static final Path QLIPHOTH_BLACK_HOLE_SHADER = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/qliphoth_black_hole.json");
	private static final Path QLIPHOTH_BLACK_HOLE_FRAGMENT = Path.of(
			"src/main/resources/assets/hemomancy/shaders/core/world/qliphoth_black_hole.fsh");

    private ChamberOfWillEffectsSourceTest() {
    }

    @Test
    void allChecksPass() throws IOException {
        String fogShader = Files.exists(SILENT_ARCHON_FOG_SHADER)
                ? Files.readString(SILENT_ARCHON_FOG_SHADER).replace("\r\n", "\n") : "";
        String fogFragment = Files.exists(SILENT_ARCHON_FOG_FRAGMENT)
                ? Files.readString(SILENT_ARCHON_FOG_FRAGMENT).replace("\r\n", "\n") : "";
		String stormCloudFragment = Files.exists(SILENT_ARCHON_STORM_CLOUD_FRAGMENT)
				? Files.readString(SILENT_ARCHON_STORM_CLOUD_FRAGMENT).replace("\r\n", "\n") : "";
		String qliphothBlackHoleShader = Files.exists(QLIPHOTH_BLACK_HOLE_SHADER)
				? Files.readString(QLIPHOTH_BLACK_HOLE_SHADER).replace("\r\n", "\n") : "";
		String qliphothBlackHoleFragment = Files.exists(QLIPHOTH_BLACK_HOLE_FRAGMENT)
				? Files.readString(QLIPHOTH_BLACK_HOLE_FRAGMENT).replace("\r\n", "\n") : "";

		assertContains("qliphoth black hole shader json should sample the theme sky texture", qliphothBlackHoleShader,
				"\"Sampler0\"");
		assertContains("qliphoth black hole shader should warp sampled sky uvs", qliphothBlackHoleFragment,
				"vec2 lensedUv");
		assertContains("qliphoth black hole shader should use a strong radial lens offset, not only swirl motion",
				qliphothBlackHoleFragment,
				"vec2 lensOffset = lensDirection * lensAmount * mix(0.54, 0.82, FinalHole);");
		assertContains("qliphoth black hole shader should chromatically split lensed sky samples",
				qliphothBlackHoleFragment,
				"texture(Sampler0, fract(lensedUv + lensDirection * chromaticOffset)).r");
		assertContains("qliphoth black hole shader should keep the lensed background visible outside the event horizon",
				qliphothBlackHoleFragment,
				"float lensWindow = (1.0 - smoothstep(coreRadius + 0.30, 0.92, radius)) * smoothstep(coreRadius + 0.020, coreRadius + 0.120, radius);");
		assertContains("qliphoth black hole shader should draw a black event horizon", qliphothBlackHoleFragment,
				"eventHorizon");
        assertContains("Silent Archon fog shader should sample the cloud texture", fogFragment,
                "uniform sampler2D Sampler0;");
        assertContains("Silent Archon fog shader should apply animated fog noise", fogFragment,
                "float volumeNoise = fbm");
        assertNotContains("foreground storm clouds must not sample the reused cloud texture", stormCloudFragment,
                "sampler2D Sampler0");
        assertContains("storm cloud shader should build billows procedurally", stormCloudFragment,
                "float billow = fbm");
        assertContains("storm cloud shader should aggressively fade rectangular card edges", stormCloudFragment,
                "float cardEdge = smoothstep(0.035, 0.24, edgeDistance);");
        assertContains("storm cloud shader should avoid square cards by using a stricter rounded storm mask", stormCloudFragment,
                "float stormMask = smoothstep(0.10, 0.56, domeMask);");
        assertContains("storm cloud shader should discard fully transparent edges", stormCloudFragment,
                "if (alpha < 0.012) {");
        assertAverageBlueGreenSky("silent archon sky texture should be brighter than the near-black pass",
                SILENT_ARCHON_SKY_TEXTURE);
        assertMottledBlueGreenSky("silent archon sky texture should have lighter mottled depth",
                SILENT_ARCHON_SKY_TEXTURE);
        assertRareRedPurpleClouds("silent archon sky texture should include rare red-purple cloud bruising",
                SILENT_ARCHON_SKY_TEXTURE);
        assertRareRedBruises("silent archon sky texture should include rare red cloud bruises",
                SILENT_ARCHON_SKY_TEXTURE);
        assertSkyTextureEdgesBlend("silent archon sky texture should hide skybox face seams",
                SILENT_ARCHON_SKY_TEXTURE);
		assertCloudTextureAvoidsRepeatedBlobIslands("silent archon cloud texture should avoid repeated figure-eight blobs",
				SILENT_ARCHON_CLOUD_TEXTURE);
		assertQliphothSkyPalette("qliphoth sky texture should read as dark red-purple-blue mist",
				QLIPHOTH_SKY_TEXTURE);
		assertSkyTextureEdgesBlend("qliphoth sky texture should hide skybox face seams",
				QLIPHOTH_SKY_TEXTURE);
		assertQliphothCloudMist("qliphoth cloud texture should provide translucent mist",
				QLIPHOTH_CLOUD_TEXTURE);
    }

    private static void assertAverageBlueGreenSky(String label, Path path) throws IOException {
        BufferedImage image = ImageIO.read(path.toFile());
        if (image == null) {
            throw new AssertionError(label + ": could not read " + path);
        }
        long red = 0;
        long green = 0;
        long blue = 0;
        long pixels = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int argb = image.getRGB(x, y);
                int alpha = (argb >>> 24) & 255;
                if (alpha == 0) {
                    continue;
                }
                red += (argb >>> 16) & 255;
                green += (argb >>> 8) & 255;
                blue += argb & 255;
                pixels++;
            }
        }
        int avgRed = Math.round(red / (float) pixels);
        int avgGreen = Math.round(green / (float) pixels);
        int avgBlue = Math.round(blue / (float) pixels);
        int luminance = Math.round(avgRed * 0.2126F + avgGreen * 0.7152F + avgBlue * 0.0722F);
        if (luminance < 86 || luminance > 126 || avgGreen < avgRed + 8 || avgBlue < avgRed + 6) {
            throw new AssertionError(label + ": average rgb " + avgRed + "," + avgGreen + "," + avgBlue
                    + " luminance " + luminance);
        }
    }

    private static void assertMottledBlueGreenSky(String label, Path path) throws IOException {
        BufferedImage image = ImageIO.read(path.toFile());
        if (image == null) {
            throw new AssertionError(label + ": could not read " + path);
        }
        int[] luminance = new int[image.getWidth() * image.getHeight()];
        int pixels = 0;
        long total = 0;
        long totalSquares = 0;
        int brightCloudPixels = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int argb = image.getRGB(x, y);
                int alpha = (argb >>> 24) & 255;
                if (alpha == 0) {
                    continue;
                }
                int red = (argb >>> 16) & 255;
                int green = (argb >>> 8) & 255;
                int blue = argb & 255;
                int value = Math.round(red * 0.2126F + green * 0.7152F + blue * 0.0722F);
                luminance[pixels++] = value;
                total += value;
                totalSquares += (long) value * value;
                if (value >= 136) {
                    brightCloudPixels++;
                }
            }
        }
        java.util.Arrays.sort(luminance, 0, pixels);
        float average = total / (float) pixels;
        float variance = totalSquares / (float) pixels - average * average;
        float standardDeviation = (float) Math.sqrt(Math.max(0.0F, variance));
        int p05 = luminance[Math.max(0, Math.round(pixels * 0.05F) - 1)];
        int p95 = luminance[Math.min(pixels - 1, Math.round(pixels * 0.95F) - 1)];
        int p98 = luminance[Math.min(pixels - 1, Math.round(pixels * 0.98F) - 1)];
        float brightCloudCoverage = brightCloudPixels / (float) pixels;
        if (standardDeviation < 10.0F || p95 - p05 < 34 || p95 < 120 || p98 < 142
                || brightCloudCoverage < 0.018F) {
            throw new AssertionError(label + ": luminance sd " + standardDeviation + " p05 " + p05
                    + " p95 " + p95 + " p98 " + p98 + " bright coverage " + brightCloudCoverage);
        }
    }

    private static void assertSkyTextureEdgesBlend(String label, Path path) throws IOException {
        BufferedImage image = ImageIO.read(path.toFile());
        if (image == null) {
            throw new AssertionError(label + ": could not read " + path);
        }
        int width = image.getWidth();
        int height = image.getHeight();
        float horizontalEdgeDifference = 0.0F;
        float verticalEdgeDifference = 0.0F;
        for (int y = 0; y < height; y++) {
            horizontalEdgeDifference += Math.abs(luminance(image.getRGB(0, y))
                    - luminance(image.getRGB(width - 1, y)));
        }
        for (int x = 0; x < width; x++) {
            verticalEdgeDifference += Math.abs(luminance(image.getRGB(x, 0))
                    - luminance(image.getRGB(x, height - 1)));
        }
        horizontalEdgeDifference /= height;
        verticalEdgeDifference /= width;
        float cornerDifference = Math.abs(luminance(image.getRGB(0, 0)) - luminance(image.getRGB(width - 1, 0)))
                + Math.abs(luminance(image.getRGB(0, height - 1)) - luminance(image.getRGB(width - 1, height - 1)))
                + Math.abs(luminance(image.getRGB(0, 0)) - luminance(image.getRGB(0, height - 1)))
                + Math.abs(luminance(image.getRGB(width - 1, 0)) - luminance(image.getRGB(width - 1, height - 1)));
        if (horizontalEdgeDifference > 3.5F || verticalEdgeDifference > 3.5F || cornerDifference > 16.0F) {
            throw new AssertionError(label + ": edge diffs horizontal " + horizontalEdgeDifference
                    + " vertical " + verticalEdgeDifference + " corners " + cornerDifference);
        }
    }

    private static void assertRareRedPurpleClouds(String label, Path path) throws IOException {
        BufferedImage image = ImageIO.read(path.toFile());
        if (image == null) {
            throw new AssertionError(label + ": could not read " + path);
        }
        int bruisedPixels = 0;
        int pixels = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int argb = image.getRGB(x, y);
                int alpha = (argb >>> 24) & 255;
                if (alpha == 0) {
                    continue;
                }
                int red = (argb >>> 16) & 255;
                int green = (argb >>> 8) & 255;
                int blue = argb & 255;
                pixels++;
                if (red >= 92 && blue >= 104 && red > green - 10 && blue > green - 4) {
                    bruisedPixels++;
                }
            }
        }
        float coverage = bruisedPixels / (float) pixels;
        if (coverage < 0.006F || coverage > 0.260F) {
            throw new AssertionError(label + ": red-purple coverage " + coverage);
        }
    }

	private static void assertRareRedBruises(String label, Path path) throws IOException {
		BufferedImage image = ImageIO.read(path.toFile());
		if (image == null) {
			throw new AssertionError(label + ": could not read " + path);
		}
        int redBruisePixels = 0;
        int pixels = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int argb = image.getRGB(x, y);
                int alpha = (argb >>> 24) & 255;
                if (alpha == 0) {
                    continue;
                }
                int red = (argb >>> 16) & 255;
                int green = (argb >>> 8) & 255;
                int blue = argb & 255;
                pixels++;
                if (red >= 108 && red > green + 8 && red > blue + 4) {
                    redBruisePixels++;
                }
            }
        }
        float coverage = redBruisePixels / (float) pixels;
        if (coverage < 0.0001F || coverage > 0.045F) {
            throw new AssertionError(label + ": red bruise coverage " + coverage);
		}
	}

	private static void assertQliphothSkyPalette(String label, Path path) throws IOException {
		BufferedImage image = ImageIO.read(path.toFile());
		if (image == null) {
			throw new AssertionError(label + ": could not read " + path);
		}
		long red = 0;
		long green = 0;
		long blue = 0;
		long luminanceTotal = 0;
		int purpleBluePixels = 0;
		int bloodMistPixels = 0;
		int brightMistPixels = 0;
		int pixels = 0;
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				int argb = image.getRGB(x, y);
				int alpha = (argb >>> 24) & 255;
				if (alpha == 0) {
					continue;
				}
				int r = (argb >>> 16) & 255;
				int g = (argb >>> 8) & 255;
				int b = argb & 255;
				int lum = Math.round(r * 0.2126F + g * 0.7152F + b * 0.0722F);
				red += r;
				green += g;
				blue += b;
				luminanceTotal += lum;
				pixels++;
				if (b >= 46 && r >= 34 && b > g + 8 && r > g + 4) {
					purpleBluePixels++;
				}
				if (r >= 66 && r > g + 12 && r >= b - 6) {
					bloodMistPixels++;
				}
				if (lum >= 74 && b > g && r > g - 8) {
					brightMistPixels++;
				}
			}
		}
		int avgRed = Math.round(red / (float) pixels);
		int avgGreen = Math.round(green / (float) pixels);
		int avgBlue = Math.round(blue / (float) pixels);
		int avgLuminance = Math.round(luminanceTotal / (float) pixels);
		float purpleBlueCoverage = purpleBluePixels / (float) pixels;
		float bloodMistCoverage = bloodMistPixels / (float) pixels;
		float brightMistCoverage = brightMistPixels / (float) pixels;
		if (avgLuminance < 28 || avgLuminance > 76 || avgGreen > avgRed - 2 || avgBlue < avgGreen + 8
				|| purpleBlueCoverage < 0.18F || bloodMistCoverage < 0.035F || brightMistCoverage < 0.035F) {
			throw new AssertionError(label + ": average rgb " + avgRed + "," + avgGreen + "," + avgBlue
					+ " luminance " + avgLuminance + " purple-blue coverage " + purpleBlueCoverage
					+ " blood coverage " + bloodMistCoverage + " bright mist coverage " + brightMistCoverage);
		}
	}

	private static void assertQliphothCloudMist(String label, Path path) throws IOException {
		BufferedImage image = ImageIO.read(path.toFile());
		if (image == null) {
			throw new AssertionError(label + ": could not read " + path);
		}
		int visible = 0;
		int translucent = 0;
		int darkPurple = 0;
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				int argb = image.getRGB(x, y);
				int alpha = (argb >>> 24) & 255;
				if (alpha <= 6) {
					continue;
				}
				int red = (argb >>> 16) & 255;
				int green = (argb >>> 8) & 255;
				int blue = argb & 255;
				visible++;
				if (alpha < 210) {
					translucent++;
				}
				if (red >= 28 && blue >= 34 && green <= Math.max(red, blue) - 2) {
					darkPurple++;
				}
			}
		}
		if (visible == 0) {
			throw new AssertionError(label + ": no visible mist pixels");
		}
		float translucentShare = translucent / (float) visible;
		float darkPurpleShare = darkPurple / (float) visible;
		if (translucentShare < 0.65F || darkPurpleShare < 0.34F) {
			throw new AssertionError(label + ": translucent share " + translucentShare
					+ " dark purple share " + darkPurpleShare);
		}
	}

	private static float luminance(int argb) {
		int red = (argb >>> 16) & 255;
		int green = (argb >>> 8) & 255;
		int blue = argb & 255;
		return red * 0.2126F + green * 0.7152F + blue * 0.0722F;
    }

    private static void assertCloudTextureAvoidsRepeatedBlobIslands(String label, Path path) throws IOException {
        BufferedImage image = ImageIO.read(path.toFile());
        if (image == null) {
            throw new AssertionError(label + ": could not read " + path);
        }
        int width = image.getWidth();
        int height = image.getHeight();
        boolean[] visited = new boolean[width * height];
        int largest = 0;
        int secondLargest = 0;
        int visiblePixels = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int index = y * width + x;
                if (visited[index]) {
                    continue;
                }
                int alpha = (image.getRGB(x, y) >>> 24) & 255;
                if (alpha < 24) {
                    visited[index] = true;
                    continue;
                }
                int componentSize = floodVisibleCloudComponent(image, visited, x, y);
                visiblePixels += componentSize;
                if (componentSize > largest) {
                    secondLargest = largest;
                    largest = componentSize;
                } else if (componentSize > secondLargest) {
                    secondLargest = componentSize;
                }
            }
        }
        if (visiblePixels == 0) {
            throw new AssertionError(label + ": no visible cloud pixels");
        }
        float largestShare = largest / (float) visiblePixels;
        float secondLargestShare = secondLargest / (float) visiblePixels;
        if (largestShare < 0.74F || secondLargestShare > 0.18F) {
            throw new AssertionError(label + ": largest share " + largestShare + " second share "
                    + secondLargestShare);
        }
    }

    private static int floodVisibleCloudComponent(BufferedImage image, boolean[] visited, int startX, int startY) {
        int width = image.getWidth();
        int height = image.getHeight();
        int[] queueX = new int[width * height];
        int[] queueY = new int[width * height];
        int read = 0;
        int write = 0;
        int size = 0;
        queueX[write] = startX;
        queueY[write++] = startY;
        visited[startY * width + startX] = true;
        while (read < write) {
            int x = queueX[read];
            int y = queueY[read++];
            size++;
            for (int direction = 0; direction < 4; direction++) {
                int nextX = x + (direction == 0 ? 1 : direction == 1 ? -1 : 0);
                int nextY = y + (direction == 2 ? 1 : direction == 3 ? -1 : 0);
                if (nextX < 0 || nextY < 0 || nextX >= width || nextY >= height) {
                    continue;
                }
                int index = nextY * width + nextX;
                if (visited[index]) {
                    continue;
                }
                int alpha = (image.getRGB(nextX, nextY) >>> 24) & 255;
                visited[index] = true;
                if (alpha >= 24) {
                    queueX[write] = nextX;
                    queueY[write++] = nextY;
                }
            }
        }
        return size;
    }
}
