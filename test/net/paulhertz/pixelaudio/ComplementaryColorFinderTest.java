package net.paulhertz.pixelaudio;

import java.awt.Color;
import java.util.Optional;

import net.paulhertz.pixelaudio.ComplementaryColorFinder.Result;
import net.paulhertz.pixelaudio.ComplementaryColorFinder.Result16;
import net.paulhertz.pixelaudio.ComplementaryColorFinder.Rgb;
import net.paulhertz.pixelaudio.ComplementaryColorFinder.Rgb16;
import net.paulhertz.pixelaudio.ComplementaryColorFinder.WorkingSpace;

public class ComplementaryColorFinderTest {
    private static final double EPSILON = 1.0e-12;

    public static void main(String[] args) {
        testPureRedHasNoEqualLightnessPartner();
        testGeneralColor();
        testGrayHasNoHue();
        testEightBitConvenienceMethod();
        testSixteenBitPartner();
        testSixteenBitNoSolution();
        testEveryWorkingSpace();
        testWorkingSpacesProduceDifferentPartners();
        System.out.println("ComplementaryColorFinderTest passed");
    }

    private static void testPureRedHasNoEqualLightnessPartner() {
        Optional<Result> result = ComplementaryColorFinder.findPartner(
                new Rgb(1.0, 0.0, 0.0));
        if (result.isPresent()) {
            throw new AssertionError("red/cyan do not have equal lightness");
        }
    }

    private static void testGeneralColor() {
        Rgb first = new Rgb(0.80, 0.55, 0.37);
        Result result = requireResult(first);
        verifyConstraints(first, result);
    }

    private static void testGrayHasNoHue() {
        Optional<Result> result = ComplementaryColorFinder.findPartner(
                new Rgb(0.4, 0.4, 0.4));
        if (result.isPresent()) {
            throw new AssertionError("gray should not have a complementary hue");
        }
    }

    private static void testEightBitConvenienceMethod() {
        Optional<Color> result = ComplementaryColorFinder.findPartner(
                new Color(204, 140, 94));
        if (!result.isPresent()) {
            throw new AssertionError("expected an 8-bit partner");
        }
    }

    private static void testSixteenBitPartner() {
        Rgb16 first = new Rgb16(52428, 36044, 24248);
        Result16 result = ComplementaryColorFinder.findPartner16(first)
                .orElseThrow(() -> new AssertionError("expected a 16-bit partner"));

        assertEquals(result.k, first.red + result.partner.red, "16-bit red sum");
        assertEquals(result.k, first.green + result.partner.green, "16-bit green sum");
        assertEquals(result.k, first.blue + result.partner.blue, "16-bit blue sum");
        if (result.luminanceError > 2.0e-5) {
            throw new AssertionError("unexpected 16-bit luminance error: "
                    + result.luminanceError);
        }
    }

    private static void testSixteenBitNoSolution() {
        if (ComplementaryColorFinder.findPartner16(65535, 0, 0).isPresent()) {
            throw new AssertionError("16-bit red should not have an equal-lightness partner");
        }
    }

    private static void testEveryWorkingSpace() {
        Rgb first = new Rgb(0.80, 0.55, 0.37);
        for (WorkingSpace workingSpace : WorkingSpace.values()) {
            Result result = ComplementaryColorFinder.findPartner(first, workingSpace)
                    .orElseThrow(() -> new AssertionError(
                            "expected a partner in " + workingSpace));
            verifyConstraints(first, result, workingSpace);

            Result16 result16 = ComplementaryColorFinder.findPartner16(
                    52428, 36044, 24248, workingSpace)
                    .orElseThrow(() -> new AssertionError(
                            "expected a 16-bit partner in " + workingSpace));
            if (result16.workingSpace != workingSpace) {
                throw new AssertionError("16-bit result did not retain its working space");
            }
        }
    }

    private static void testWorkingSpacesProduceDifferentPartners() {
        Rgb first = new Rgb(0.80, 0.55, 0.37);
        double srgbK = requireResult(first).k;
        double adobeD65K = ComplementaryColorFinder.findPartner(
                first, WorkingSpace.ADOBE_RGB_D65).get().k;
        double adobeD50K = ComplementaryColorFinder.findPartner(
                first, WorkingSpace.ADOBE_RGB_D50).get().k;

        if (Math.abs(srgbK - adobeD65K) < 1.0e-8
                || Math.abs(adobeD65K - adobeD50K) < 1.0e-8) {
            throw new AssertionError("working spaces should produce distinct solutions");
        }
    }

    private static Result requireResult(Rgb first) {
        return ComplementaryColorFinder.findPartner(first)
                .orElseThrow(() -> new AssertionError("expected a partner for " + first));
    }

    private static void verifyConstraints(Rgb first, Result result) {
        verifyConstraints(first, result, WorkingSpace.SRGB_D65);
    }

    private static void verifyConstraints(Rgb first, Result result,
            WorkingSpace workingSpace) {
        Rgb second = result.partner;
        assertNear(result.k, first.red + second.red, EPSILON, "red sum");
        assertNear(result.k, first.green + second.green, EPSILON, "green sum");
        assertNear(result.k, first.blue + second.blue, EPSILON, "blue sum");
        assertNear(ComplementaryColorFinder.lightnessY(first, workingSpace),
                ComplementaryColorFinder.lightnessY(second, workingSpace),
                EPSILON, "lightness Y");
        if (result.workingSpace != workingSpace) {
            throw new AssertionError("result did not retain its working space");
        }
    }

    private static void assertNear(double expected, double actual,
            double tolerance, String description) {
        if (Math.abs(expected - actual) > tolerance) {
            throw new AssertionError(description + ": expected " + expected
                    + ", got " + actual);
        }
    }

    private static void assertEquals(int expected, int actual, String description) {
        if (expected != actual) {
            throw new AssertionError(description + ": expected " + expected
                    + ", got " + actual);
        }
    }
}
