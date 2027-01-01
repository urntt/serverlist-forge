package com.urntt.serverlist.multiplayer;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/**
 * Draws a saved server's latency in milliseconds to the left of its player count, colored like vanilla's signal bars.
 */
public final class PingDisplay {
	public static final String LATENCY_KEY = "serverlist.latency";
	/** The protocol version of Minecraft 1.8.9. For other versions, vanilla shows the server's version instead. */
	private static final int PROTOCOL_VERSION = 47;
	/** Distance between the right edge of an entry and the player count: the signal bars and a gap. */
	private static final int PLAYER_COUNT_OFFSET = 15 + 2;
	/** Horizontal gap between the latency and the player count. */
	private static final int SPACING = 5;
	/** Vertical offset of the first text line inside an entry, as vanilla draws the name and player count. */
	private static final int TEXT_Y_OFFSET = 1;
	/** Vanilla's color for the secondary text of an entry. */
	private static final int TEXT_COLOR = 0x808080;

	private PingDisplay() {
	}

	/**
	 * @param x     left edge of the entry
	 * @param y     top edge of the entry
	 * @param width width of the entry
	 */
	public static void draw(final FontRenderer font, final ServerData server, final int x, final int y, final int width) {
		if (server.version != PROTOCOL_VERSION || !server.field_78841_f || server.pingToServer < 0) {
			return;
		}
		int playerCountWidth = font.getStringWidth(server.populationInfo);
		int right = x + width - PLAYER_COUNT_OFFSET - (playerCountWidth > 0 ? playerCountWidth + SPACING : 0);
		String latency = color(server.pingToServer) + I18n.format(LATENCY_KEY, server.pingToServer);
		font.drawString(latency, right - font.getStringWidth(latency), y + TEXT_Y_OFFSET, TEXT_COLOR);
	}

	/** The color for a latency, from five signal bars down to one, with the limits vanilla's bars have. */
	public static EnumChatFormatting color(final long latency) {
		if (latency < 150) {
			return EnumChatFormatting.GREEN;
		} else if (latency < 300) {
			return EnumChatFormatting.YELLOW;
		} else if (latency < 600) {
			return EnumChatFormatting.GOLD;
		} else if (latency < 1000) {
			return EnumChatFormatting.RED;
		}
		return EnumChatFormatting.DARK_RED;
	}
}
