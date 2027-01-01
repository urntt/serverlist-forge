package com.urntt.serverlist.serverinfo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Checks where the rows of the Edit Server Info screen go on screens of different heights.
 */
class ServerInfoLayoutTest {
	/** The bottom of vanilla's address field, which does not depend on the screen. */
	private static final int ADDRESS_BOTTOM = 126;
	private static final int ROW = 20;
	/** Vanilla's distance of the resource pack button from a quarter of the screen's height. */
	private static final int VANILLA_OFFSET = 72;
	/** The smallest height of a scaled screen. */
	private static final int SMALL_SCREEN = 240;
	private static final int TALL_SCREEN = 400;

	private static ServerInfoLayout.Placement compute(final int screenHeight, final int rows) {
		return ServerInfoLayout.compute(screenHeight, ADDRESS_BOTTOM, Collections.nCopies(rows, ROW));
	}

	@Test
	void tallScreensKeepVanillasPosition() {
		ServerInfoLayout.Placement placement = compute(TALL_SCREEN, 2);
		int vanilla = TALL_SCREEN / 4 + VANILLA_OFFSET;
		assertEquals(Arrays.asList(vanilla, vanilla + ROW + ServerInfoLayout.ROW_SPACING), placement.rowYs());
		assertFalse(placement.scrolling());
	}

	@Test
	void rowsMoveUpBeforeTheyScroll() {
		int lastRow = 26;
		ServerInfoLayout.Placement placement = ServerInfoLayout.compute(SMALL_SCREEN, ADDRESS_BOTTOM, Arrays.asList(ROW, ROW, lastRow));
		int highest = ADDRESS_BOTTOM + ServerInfoLayout.ROW_SPACING;
		assertTrue(highest < SMALL_SCREEN / 4 + VANILLA_OFFSET);
		assertEquals(highest, placement.rowYs().get(0).intValue());
		assertFalse(placement.scrolling());
		assertTrue(placement.rowYs().get(2) + lastRow < placement.footerY());
	}

	@Test
	void tooManyRowsScrollAboveTheFooter() {
		ServerInfoLayout.Placement placement = compute(SMALL_SCREEN, 8);
		assertTrue(placement.scrolling());
		List<Integer> rows = placement.rowYs();
		assertTrue(rows.get(0) > ADDRESS_BOTTOM);
		assertTrue(rows.get(0) + placement.scrollHeight() < placement.footerY());
	}
}
