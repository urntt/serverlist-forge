package com.urntt.serverlist.pause;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.GuiButton;
import org.junit.jupiter.api.Test;

/**
 * Checks that the pause menu stays as it is if another mod changed the row that the button would share. The client game
 * tests check the button itself.
 */
class PauseMenuButtonTest {
	@Test
	void needsTheOpenToLanButton() {
		List<GuiButton> buttons = new ArrayList<>(Arrays.asList(new GuiButton(1, 100, 104, "Disconnect")));
		assertNull(PauseMenuButton.addTo(buttons));
		assertEquals(1, buttons.size());
	}

	@Test
	void leavesARowAloneThatAnotherModSplit() {
		GuiButton lan = new GuiButton(PauseMenuButton.LAN_BUTTON_ID, 100, 56, PauseMenuButton.FULL_WIDTH / 2, 20, "Open to LAN");
		List<GuiButton> buttons = new ArrayList<>(Arrays.asList(lan));
		assertNull(PauseMenuButton.addTo(buttons));
		assertEquals(1, buttons.size());
		assertEquals(PauseMenuButton.FULL_WIDTH / 2, lan.width);
	}
}
