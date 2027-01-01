package com.urntt.serverlist.ui;

import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/**
 * Text in a {@link WidgetRowList}: a section header or a wrapped note.
 */
public final class ListText implements RowWidget {
	private static final int WHITE = 0xFFFFFF;
	private static final int GRAY = 0xAAAAAA;

	private final List<String> lines;
	private final int color;
	private final int centeredInWidth;
	private int x;
	private int y;

	private ListText(final List<String> lines, final int color, final int centeredInWidth) {
		this.lines = lines;
		this.color = color;
		this.centeredInWidth = centeredInWidth;
	}

	/** A bold white line in the middle of a row that is {@code width} wide. */
	public static ListText header(final int width, final String key) {
		return new ListText(Collections.singletonList(EnumChatFormatting.BOLD + I18n.format(key)), WHITE, width);
	}

	/** A grey text that wraps at {@code width}. */
	public static ListText note(final int width, final String key) {
		return new ListText(Minecraft.getMinecraft().fontRendererObj.listFormattedStringToWidth(I18n.format(key), width), GRAY, 0);
	}

	public int height() {
		return this.lines.size() * Minecraft.getMinecraft().fontRendererObj.FONT_HEIGHT;
	}

	@Override
	public void moveTo(final int x, final int y) {
		this.x = x;
		this.y = y;
	}

	@Override
	public void draw(final Minecraft minecraft, final int mouseX, final int mouseY) {
		FontRenderer font = minecraft.fontRendererObj;
		int lineY = this.y;
		for (String line : this.lines) {
			int offset = this.centeredInWidth > 0 ? (this.centeredInWidth - font.getStringWidth(line)) / 2 : 0;
			font.drawStringWithShadow(line, this.x + offset, lineY, this.color);
			lineY += font.FONT_HEIGHT;
		}
	}
}
