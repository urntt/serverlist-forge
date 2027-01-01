package com.urntt.serverlist.ui;

import java.io.IOException;
import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import org.lwjgl.input.Keyboard;

/**
 * A screen with a title, a {@link WidgetRowList} and buttons below it, laid out like vanilla's video settings. Escape
 * closes it like its Cancel button, or its Done button if it saves every change right away.
 */
public abstract class WidgetListScreen extends GuiScreen {
	/** Width the tooltips wrap at. */
	public static final int TOOLTIP_WIDTH = 220;
	protected static final int BUTTON_HEIGHT = 20;
	private static final int LIST_TOP = 32;
	private static final int TITLE_Y = 15;
	/** Space below the last button, and between it and the list. */
	private static final int FOOTER_BOTTOM_MARGIN = 7;
	private static final int FOOTER_TOP_MARGIN = 5;
	private static final int FOOTER_ROW_SPACING = 4;
	private static final int WHITE = 0xFFFFFF;

	private final GuiScreen parent;
	private final String titleKey;
	private WidgetRowList list;

	/**
	 * @param parent   the screen to return to, or {@code null} to return to the game
	 * @param titleKey translation key of the title
	 */
	protected WidgetListScreen(final GuiScreen parent, final String titleKey) {
		this.parent = parent;
		this.titleKey = titleKey;
	}

	/** Builds the rows of the list from the screen's current state. */
	protected abstract List<WidgetRowList.Row> createRows();

	/** Adds the buttons below the list, at the heights {@link #footerRowY} returns. */
	protected abstract void addFooterButtons();

	/** How many rows of buttons are below the list. */
	protected int footerRows() {
		return 1;
	}

	/** Returns the top edge of a row of buttons below the list, counted from 0 at the bottom. */
	protected final int footerRowY(final int rowFromBottom) {
		return this.height - FOOTER_BOTTOM_MARGIN - BUTTON_HEIGHT - rowFromBottom * (BUTTON_HEIGHT + FOOTER_ROW_SPACING);
	}

	@Override
	public void initGui() {
		Keyboard.enableRepeatEvents(true);
		this.buttonList.clear();
		this.addFooterButtons();
		int scrolled = this.list != null ? this.list.getAmountScrolled() : 0;
		this.list = new WidgetRowList(
				this.mc, this.width, this.height, LIST_TOP, this.footerRowY(this.footerRows() - 1) - FOOTER_TOP_MARGIN);
		this.list.setRows(this.createRows());
		this.list.scrollBy(scrolled);
	}

	@Override
	public void onGuiClosed() {
		Keyboard.enableRepeatEvents(false);
	}

	/** Shows new rows after a change to what the list holds. */
	protected final void rebuildRows() {
		this.list.setRows(this.createRows());
	}

	/** The list of the screen that was last laid out. */
	public final WidgetRowList list() {
		return this.list;
	}

	/** Returns to the previous screen. */
	protected final void close() {
		this.mc.displayGuiScreen(this.parent);
	}

	@Override
	public void updateScreen() {
		this.list.tick();
	}

	@Override
	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		this.list.handleMouseInput();
	}

	@Override
	protected void mouseClicked(final int mouseX, final int mouseY, final int mouseButton) throws IOException {
		// The list comes first, because it takes the focus away from its text fields, and a button below it may focus one.
		if (!this.list.mouseClicked(mouseX, mouseY, mouseButton)) {
			super.mouseClicked(mouseX, mouseY, mouseButton);
		}
	}

	@Override
	protected void mouseReleased(final int mouseX, final int mouseY, final int state) {
		super.mouseReleased(mouseX, mouseY, state);
		this.list.mouseReleased(mouseX, mouseY, state);
	}

	@Override
	protected void keyTyped(final char typedChar, final int keyCode) {
		if (keyCode == Keyboard.KEY_ESCAPE) {
			this.close();
			return;
		}
		this.list.keyTyped(typedChar, keyCode);
	}

	@Override
	public void drawScreen(final int mouseX, final int mouseY, final float partialTicks) {
		this.drawDefaultBackground();
		this.list.drawScreen(mouseX, mouseY, partialTicks);
		this.drawCenteredString(this.fontRendererObj, I18n.format(this.titleKey), this.width / 2, TITLE_Y, WHITE);
		super.drawScreen(mouseX, mouseY, partialTicks);

		String tooltipKey = this.list.hoveredTooltipKey();
		if (tooltipKey != null) {
			this.drawHoveringText(this.tooltipLines(tooltipKey), mouseX, mouseY);
		}
	}

	/** The wrapped lines of a tooltip. */
	public final List<String> tooltipLines(final String tooltipKey) {
		return this.fontRendererObj.listFormattedStringToWidth(I18n.format(tooltipKey), TOOLTIP_WIDTH);
	}

	/** Adds a button to a row below the list; {@code column} counts from 0 and {@code columns} is their number. */
	protected final GuiButton addFooterButton(
			final int id, final int column, final int columns, final int rowFromBottom, final int buttonWidth, final int spacing,
			final String key) {
		int left = this.width / 2 - (columns * buttonWidth + (columns - 1) * spacing) / 2;
		GuiButton button = new GuiButton(id, left + column * (buttonWidth + spacing), this.footerRowY(rowFromBottom), buttonWidth,
				BUTTON_HEIGHT, I18n.format(key));
		this.buttonList.add(button);
		return button;
	}
}
