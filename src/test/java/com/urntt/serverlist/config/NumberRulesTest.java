package com.urntt.serverlist.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.OptionalDouble;
import org.junit.jupiter.api.Test;

/**
 * Checks which typed numbers the settings accept, and how numbers are shown.
 */
class NumberRulesTest {
	private static void assertParsed(final NumberRules rules, final String text, final double number) {
		assertEquals(OptionalDouble.of(number), rules.parse(text), "'" + text + "'");
	}

	@Test
	void secondsTakeDecimalsAndZero() {
		NumberRules seconds = ReconnectRules.DELAY_SECONDS;
		assertParsed(seconds, "0", 0);
		assertParsed(seconds, "-0", 0);
		assertParsed(seconds, " .5 ", 0.5);
		assertParsed(seconds, "+12.", 12);
		assertParsed(seconds, "1000000", 1_000_000);
		for (String invalid : new String[] {"", ".", "-1", "1e3", "0x10", "NaN", "Infinity", "1,5", "ten", "1 2"}) {
			assertFalse(seconds.parse(invalid).isPresent(), "'" + invalid + "'");
		}
	}

	@Test
	void countsAreWholeAndCanBeUnlimited() {
		NumberRules attempts = ReconnectRules.MAX_ATTEMPTS;
		assertParsed(attempts, "0", 0);
		assertParsed(attempts, "-1", -1);
		assertParsed(attempts, "7.0", 7);
		assertParsed(attempts, "2147483647", Integer.MAX_VALUE);
		for (String invalid : new String[] {"1.5", "2147483648", "-2147483648"}) {
			assertFalse(attempts.parse(invalid).isPresent(), "'" + invalid + "'");
		}
	}

	@Test
	void numbersAreShownAsPlayersTypeThem() {
		assertEquals("0", NumberRules.format(0));
		assertEquals("10", NumberRules.format(10));
		assertEquals("0.05", NumberRules.format(0.05));
		assertEquals("100000000", NumberRules.format(1e8));
		assertEquals("-1", NumberRules.format(-1));
	}

	@Test
	void secondsBecomeTheNearestTicks() {
		assertEquals(0, Seconds.toTicks(0));
		assertEquals(1, Seconds.toTicks(0.05));
		assertEquals(5, Seconds.toTicks(0.25));
		assertEquals(200, Seconds.toTicks(10));
		assertEquals(-1, Seconds.toTicks(-0.001), "a duration without an end should stay one");
	}

	@Test
	void attemptsAreLimited() {
		assertFalse(ReconnectRules.allowsAttempt(0, 1));
		assertTrue(ReconnectRules.allowsAttempt(2, 2));
		assertFalse(ReconnectRules.allowsAttempt(2, 3));
		assertTrue(ReconnectRules.allowsAttempt(-1, Integer.MAX_VALUE));
	}
}
