package com.urntt.serverlist.serverinfo;

import com.urntt.serverlist.api.ServerInfoScreenContext;
import com.urntt.serverlist.api.ServerInfoScreenExtension;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreenAddServer;
import net.minecraft.client.gui.GuiTextField;

/**
 * Arranges the option area of the Add Server and Edit Server screens ({@link GuiScreenAddServer}).
 *
 * <p>Runs after the screen is set up, with the lowest priority, so that vanilla, mods that inject into the screen's
 * {@code initGui()} (for example Essential's "Show to Friends" button), and mods that add buttons in Forge's event are
 * all done. It then:
 *
 * <ol>
 *   <li>runs the {@link ServerInfoScreenExtension}s, ordered by mod id, for new buttons;</li>
 *   <li>adopts buttons that other mods placed in the option area themselves: buttons that overlap the central column
 *       below the address field; buttons elsewhere are left alone;</li>
 *   <li>lays out the resource pack button, the extension rows, and the adopted buttons in the option area, and Done and
 *       Cancel side by side at the bottom of the screen, with {@link ServerInfoLayout}.</li>
 * </ol>
 *
 * <p>Done and Cancel always move to the bottom, also without extension rows or adopted buttons, so the screen looks the
 * same whichever mods are installed.
 */
public final class ServerInfoScreenController {
	/** Vanilla's ids of the two buttons. */
	private static final int DONE_ID = 0;
	private static final int CANCEL_ID = 1;
	/** Half the width of vanilla's buttons on the screen, which are centered. */
	private static final int COLUMN_HALF_WIDTH = ServerInfoScreenContext.FULL_WIDTH / 2;

	private ServerInfoScreenController() {
	}

	/** @param buttons the screen's list of buttons */
	public static void arrange(final GuiScreenAddServer screen, final List<GuiButton> buttons) {
		AddServerScreenExt ext = (AddServerScreenExt) screen;
		ServerInfoScreenState state = ext.serverlist$state();
		GuiButton resourcePacks = ext.serverlist$resourcePackButton();
		GuiButton done = byId(buttons, DONE_ID);
		GuiButton cancel = byId(buttons, CANCEL_ID);
		GuiTextField address = ext.serverlist$addressField();
		if (done == null || cancel == null || !buttons.contains(resourcePacks) || !state.startGeneration(address)) {
			return;
		}

		ServerInfoScreenContext context = new ServerInfoContextImpl(screen, ext.serverlist$serverData(), state);
		ServerInfoExtensions.initAll(context);

		int centerX = screen.width / 2;
		int addressBottom = address.yPosition + address.height;
		List<ServerInfoRow> rows = new ArrayList<>();
		rows.add(new ServerInfoRow(Collections.singletonList(resourcePacks)));
		rows.addAll(state.extensionRows());
		rows.addAll(foreignRows(buttons, Arrays.asList(resourcePacks, done, cancel), centerX, addressBottom));
		state.extensionRows().forEach(row -> buttons.addAll(row.buttons()));

		ServerInfoLayout.Placement placement = ServerInfoLayout.compute(
				screen.height, addressBottom, rows.stream().map(ServerInfoRow::height).collect(Collectors.toList()));
		for (int i = 0; i < rows.size(); i++) {
			rows.get(i).place(centerX, placement.rowYs().get(i));
		}
		placeFooter(done, cancel, centerX, placement.footerY());
		if (placement.scrolling()) {
			ScrollArea scrollArea = new ScrollArea(rows, centerX, placement.rowYs().get(0), placement.scrollHeight());
			// Vanilla finds Done by its place in the list, which comes before all of these.
			buttons.removeAll(scrollArea.buttons());
			buttons.add(scrollArea);
			state.setScrollArea(scrollArea);
		}
	}

	private static GuiButton byId(final List<GuiButton> buttons, final int id) {
		return buttons.stream().filter(button -> button.id == id).findFirst().orElse(null);
	}

	/** One row for each button that another mod put into the option area without the API. */
	private static List<ServerInfoRow> foreignRows(
			final List<GuiButton> buttons, final List<GuiButton> vanilla, final int centerX, final int addressBottom) {
		Set<GuiButton> known = Collections.newSetFromMap(new IdentityHashMap<>());
		known.addAll(vanilla);
		return buttons.stream()
				.filter(button -> !known.contains(button) && button.visible && button.yPosition >= addressBottom
						&& button.xPosition + button.width > centerX - COLUMN_HALF_WIDTH
						&& button.xPosition < centerX + COLUMN_HALF_WIDTH)
				.map(button -> new ServerInfoRow(Collections.singletonList(button)))
				.collect(Collectors.toList());
	}

	/** Puts Done and Cancel side by side, Done on the left, centered at the bottom of the screen. */
	private static void placeFooter(final GuiButton done, final GuiButton cancel, final int centerX, final int y) {
		int halfSpacing = ServerInfoLayout.FOOTER_BUTTON_SPACING / 2;
		done.width = ServerInfoLayout.FOOTER_BUTTON_WIDTH;
		cancel.width = ServerInfoLayout.FOOTER_BUTTON_WIDTH;
		done.xPosition = centerX - halfSpacing - ServerInfoLayout.FOOTER_BUTTON_WIDTH;
		cancel.xPosition = centerX + halfSpacing;
		done.yPosition = y;
		cancel.yPosition = y;
	}
}
