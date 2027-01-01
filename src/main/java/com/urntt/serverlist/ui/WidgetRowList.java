package com.urntt.serverlist.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiListExtended;

/**
 * A scrolling list whose rows hold widgets at fixed offsets, for the mod's configuration screens. Unlike vanilla's
 * lists, each row has a height of its own.
 */
public final class WidgetRowList extends GuiListExtended {
	/** Width available to the widgets of a row, as in vanilla's option lists. */
	public static final int CONTENT_WIDTH = 310;
	/** Height of a row that holds one line of vanilla widgets, as in vanilla's option lists. */
	public static final int LINE_HEIGHT = 25;
	/** Distance from the top of the list to its first row while it is not scrolled. */
	private static final int TOP_PADDING = 4;
	private static final int SCROLL_BAR_GAP = 10;
	/** A mouse position that is over no widget. */
	private static final int NOWHERE = Integer.MIN_VALUE / 2;

	private List<Row> rows = Collections.emptyList();

	public WidgetRowList(final Minecraft minecraft, final int width, final int height, final int top, final int bottom) {
		super(minecraft, width, height, top, bottom, LINE_HEIGHT);
	}

	/** Replaces all rows and keeps the scroll position as far as the new rows allow. */
	public void setRows(final List<Row> rows) {
		this.rows = new ArrayList<>(rows);
		this.bindAmountScrolled();
		this.placeRows();
	}

	public List<Row> rows() {
		return Collections.unmodifiableList(this.rows);
	}

	/** Scrolls until {@code row} is fully visible. */
	public void showRow(final Row row) {
		int y = this.rowTop(this.rows.indexOf(row));
		if (y < this.top + TOP_PADDING) {
			this.scrollBy(y - this.top - TOP_PADDING);
		} else if (y + row.height > this.bottom) {
			this.scrollBy(y + row.height - this.bottom);
		}
		this.placeRows();
	}

	public void keyTyped(final char typedChar, final int keyCode) {
		for (Row row : this.rows) {
			row.widgets.forEach(widget -> widget.keyTyped(typedChar, keyCode));
		}
	}

	public void tick() {
		for (Row row : this.rows) {
			row.widgets.forEach(RowWidget::tick);
		}
	}

	/** Translation key of the tooltip of the widget under the mouse when the list was last drawn, or {@code null}. */
	public String hoveredTooltipKey() {
		for (Row row : this.visibleRows()) {
			for (RowWidget widget : row.widgets) {
				String key = widget.hoveredTooltipKey();
				if (key != null) {
					return key;
				}
			}
		}
		return null;
	}

	private int rowTop(final int index) {
		int y = this.top + TOP_PADDING - this.getAmountScrolled();
		for (int i = 0; i < index; i++) {
			y += this.rows.get(i).height;
		}
		return y;
	}

	/** The rows that are at least partly inside the list. */
	private List<Row> visibleRows() {
		List<Row> visible = new ArrayList<>();
		for (Row row : this.rows) {
			if (row.y < this.bottom && row.y + row.height > this.top) {
				visible.add(row);
			}
		}
		return visible;
	}

	private void placeRows() {
		int x = this.left + this.width / 2 - CONTENT_WIDTH / 2;
		int y = this.rowTop(0);
		for (Row row : this.rows) {
			row.placeAt(x, y);
			y += row.height;
		}
	}

	@Override
	protected int getSize() {
		return this.rows.size();
	}

	@Override
	public Row getListEntry(final int index) {
		return this.rows.get(index);
	}

	@Override
	public int getListWidth() {
		return CONTENT_WIDTH;
	}

	@Override
	protected int getScrollBarX() {
		return this.left + this.width / 2 + CONTENT_WIDTH / 2 + SCROLL_BAR_GAP;
	}

	@Override
	protected int getContentHeight() {
		int height = 0;
		for (Row row : this.rows) {
			height += row.height;
		}
		return height;
	}

	@Override
	public int getSlotIndexFromScreenCoords(final int x, final int y) {
		int offset = x - (this.left + this.width / 2 - CONTENT_WIDTH / 2);
		if (offset < 0 || offset > CONTENT_WIDTH) {
			return -1;
		}
		int rowTop = this.rowTop(0);
		for (int i = 0; i < this.rows.size(); i++) {
			int rowBottom = rowTop + this.rows.get(i).height;
			if (y >= rowTop && y < rowBottom) {
				return i;
			}
			rowTop = rowBottom;
		}
		return -1;
	}

	/** Called by vanilla to draw all rows. */
	@Override
	protected void drawSelectionBox(final int x, final int y, final int mouseX, final int mouseY) {
		this.placeRows();
		boolean mouseInside = this.isMouseYWithinSlotBounds(mouseY);
		for (Row row : this.visibleRows()) {
			row.draw(this.mc, mouseInside ? mouseX : NOWHERE, mouseInside ? mouseY : NOWHERE);
		}
	}

	@Override
	public boolean mouseClicked(final int mouseX, final int mouseY, final int mouseButton) {
		for (Row row : this.rows) {
			row.widgets.forEach(RowWidget::unfocus);
		}
		if (!this.isMouseYWithinSlotBounds(mouseY)) {
			return false;
		}
		int index = this.getSlotIndexFromScreenCoords(mouseX, mouseY);
		if (index < 0) {
			return false;
		}
		this.placeRows();
		// A press can replace the rows, so only the row that was pressed takes part.
		for (RowWidget widget : new ArrayList<>(this.rows.get(index).widgets)) {
			if (widget.mousePressed(this.mc, mouseX, mouseY, mouseButton)) {
				// Until the button is released, moving the mouse does not scroll the list.
				this.setEnabled(false);
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean mouseReleased(final int mouseX, final int mouseY, final int mouseButton) {
		for (Row row : this.rows) {
			row.widgets.forEach(widget -> widget.mouseReleased(mouseX, mouseY));
		}
		this.setEnabled(true);
		return false;
	}

	/**
	 * One row of a {@link WidgetRowList}.
	 */
	public static final class Row implements IGuiListEntry {
		private final int height;
		private final List<RowWidget> widgets = new ArrayList<>();
		private final List<int[]> offsets = new ArrayList<>();
		private int y;

		public Row(final int height) {
			this.height = height;
		}

		/** Adds {@code widget} at an offset from the row's top left corner. */
		public Row add(final RowWidget widget, final int x, final int y) {
			this.widgets.add(widget);
			this.offsets.add(new int[] {x, y});
			return this;
		}

		/** The row's widgets, in the order they were added. */
		public List<RowWidget> widgets() {
			return Collections.unmodifiableList(this.widgets);
		}

		private void placeAt(final int x, final int y) {
			this.y = y;
			for (int i = 0; i < this.widgets.size(); i++) {
				int[] offset = this.offsets.get(i);
				this.widgets.get(i).moveTo(x + offset[0], y + offset[1]);
			}
		}

		private void draw(final Minecraft minecraft, final int mouseX, final int mouseY) {
			for (RowWidget widget : this.widgets) {
				widget.draw(minecraft, mouseX, mouseY);
			}
		}

		@Override
		public void drawEntry(final int slotIndex, final int x, final int y, final int listWidth, final int slotHeight,
				final int mouseX, final int mouseY, final boolean isSelected) {
			// WidgetRowList draws its rows itself.
		}

		@Override
		public boolean mousePressed(final int slotIndex, final int mouseX, final int mouseY, final int mouseButton,
				final int relativeX, final int relativeY) {
			return false;
		}

		@Override
		public void mouseReleased(final int slotIndex, final int x, final int y, final int mouseButton,
				final int relativeX, final int relativeY) {
		}

		@Override
		public void setSelected(final int slotIndex, final int x, final int y) {
		}
	}
}
