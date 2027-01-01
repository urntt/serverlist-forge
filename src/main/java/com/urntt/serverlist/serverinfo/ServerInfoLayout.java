package com.urntt.serverlist.serverinfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Computes where the rows of the Add/Edit Server screen's option area and its Done and Cancel buttons go.
 *
 * <p>Done and Cancel sit side by side at the bottom of the screen. The option area between the address field and them
 * starts with vanilla's "Server Resource Packs" button, followed by the rows added by other mods. The rules for the
 * option area, in order:
 *
 * <ol>
 *   <li>Start at vanilla's position of the resource pack button, {@code height / 4 + 72}, with rows 4 pixels apart.</li>
 *   <li>If the rows would reach the footer, start right below the address field instead.</li>
 *   <li>If they still do not fit, make the option area scroll between the address field and the footer.</li>
 * </ol>
 */
public final class ServerInfoLayout {
	/** Vanilla's offset of the resource pack button from a quarter of the screen height. */
	private static final int VANILLA_OPTIONS_OFFSET = 72;
	/** Vertical gap between rows, and between the address field and the first row. */
	static final int ROW_SPACING = 4;
	/** Gap kept between the last row and the footer buttons. */
	private static final int GAP_BEFORE_FOOTER = 8;
	/** Distance between the top of the footer buttons and the bottom of the screen, as in vanilla's options screens. */
	private static final int FOOTER_OFFSET = 27;
	/** Width of each footer button, as in vanilla's screens with two buttons next to each other. */
	public static final int FOOTER_BUTTON_WIDTH = 150;
	/** Gap between the two footer buttons. */
	public static final int FOOTER_BUTTON_SPACING = 8;

	private ServerInfoLayout() {
	}

	/**
	 * @param screenHeight  height of the screen
	 * @param addressBottom bottom edge of the server address field
	 * @param rowHeights    heights of the option rows, starting with the resource pack button
	 */
	public static Placement compute(final int screenHeight, final int addressBottom, final List<Integer> rowHeights) {
		int footerY = screenHeight - FOOTER_OFFSET;
		int bottomLimit = footerY - GAP_BEFORE_FOOTER;
		int contentHeight = rowHeights.stream().mapToInt(Integer::intValue).sum() + ROW_SPACING * (rowHeights.size() - 1);
		int minTop = addressBottom + ROW_SPACING;

		int top = Math.max(screenHeight / 4 + VANILLA_OPTIONS_OFFSET, minTop);
		if (top + contentHeight > bottomLimit) {
			top = minTop;
		}
		int scrollHeight = top + contentHeight > bottomLimit ? Math.max(rowHeights.get(0), bottomLimit - minTop) : 0;

		List<Integer> rowYs = new ArrayList<>(rowHeights.size());
		int y = top;
		for (int rowHeight : rowHeights) {
			rowYs.add(y);
			y += rowHeight + ROW_SPACING;
		}
		return new Placement(Collections.unmodifiableList(rowYs), scrollHeight, footerY);
	}

	/** The computed positions. */
	public static final class Placement {
		private final List<Integer> rowYs;
		private final int scrollHeight;
		private final int footerY;

		private Placement(final List<Integer> rowYs, final int scrollHeight, final int footerY) {
			this.rowYs = rowYs;
			this.scrollHeight = scrollHeight;
			this.footerY = footerY;
		}

		/** Whether the option area scrolls. */
		public boolean scrolling() {
			return this.scrollHeight > 0;
		}

		/** Top edge of each row, before any scrolling. */
		public List<Integer> rowYs() {
			return this.rowYs;
		}

		/** Height of the scrolling option area, which starts at the first row; 0 when it does not scroll. */
		public int scrollHeight() {
			return this.scrollHeight;
		}

		/** Top edge of Done and Cancel. */
		public int footerY() {
			return this.footerY;
		}
	}
}
