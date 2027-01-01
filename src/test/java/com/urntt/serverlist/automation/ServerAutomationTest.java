package com.urntt.serverlist.automation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import org.junit.jupiter.api.Test;

/**
 * Checks how the per-server settings are stored in a server's entry, and what happens to damaged ones.
 */
class ServerAutomationTest {
	private static final String SERVER = "Server";

	private static ServerAutomation read(final String entry) throws NBTException {
		return ServerAutomation.read(JsonToNBT.getTagFromJson(entry), SERVER);
	}

	@Test
	void everythingIsReadBack() {
		ServerAutomation automation = new ServerAutomation(ReconnectOverride.OFF, JoinTrigger.AFTER_RECONNECT, Arrays.asList(
				new JoinAction(JoinAction.Type.SEND_TEXT, "/server lobby", 0),
				new JoinAction(JoinAction.Type.USE_HOTBAR_ITEM, "9", 3),
				new JoinAction(JoinAction.Type.CLICK_MENU_SLOT, "54", JoinAction.MAX_DELAY_SECONDS)));
		NBTTagCompound entry = new NBTTagCompound();
		automation.write(entry);
		assertEquals(automation, ServerAutomation.read(entry, SERVER));
	}

	@Test
	void defaultsAreNotWritten() {
		NBTTagCompound entry = new NBTTagCompound();
		ServerAutomation.DEFAULT.write(entry);
		assertTrue(entry.hasNoTags(), "an entry without settings should look like vanilla's");
		assertEquals(ServerAutomation.DEFAULT, ServerAutomation.read(entry, SERVER));

		new ServerAutomation(ReconnectOverride.ON, JoinTrigger.EVERY_JOIN, Collections.<JoinAction>emptyList()).write(entry);
		assertEquals("{serverlist:{reconnect:\"on\"}}", entry.toString());
	}

	/** The format of the Fabric version, so that both read the same entry. */
	@Test
	void storedFormat() throws NBTException {
		assertEquals(new ServerAutomation(ReconnectOverride.ON, JoinTrigger.AFTER_RECONNECT,
						Collections.singletonList(new JoinAction(JoinAction.Type.CLICK_MENU_SLOT, "5", 2))),
				read("{serverlist:{reconnect:\"on\",trigger:\"after_reconnect\",actions:[{type:\"click_menu_slot\",value:\"5\",delay:2}]}}"));
	}

	@Test
	void damagedSettingsFallBackToTheDefaults() throws NBTException {
		for (String damaged : Arrays.asList(
				"{serverlist:\"on\"}",
				"{serverlist:{reconnect:\"maybe\"}}",
				"{serverlist:{reconnect:1}}",
				"{serverlist:{reconnect:\"on\",actions:\"none\"}}",
				"{serverlist:{reconnect:\"on\",actions:[\"/spawn\"]}}",
				"{serverlist:{reconnect:\"on\",actions:[{value:\"/spawn\"}]}}",
				"{serverlist:{reconnect:\"on\",actions:[{type:\"send_text\"}]}}",
				"{serverlist:{reconnect:\"on\",actions:[{type:\"send_text\",value:\"/spawn\",delay:\"soon\"}]}}",
				"{serverlist:{reconnect:\"on\",actions:[{type:\"send_text\",value:\"/spawn\",delay:-1}]}}",
				"{serverlist:{reconnect:\"on\",actions:[{type:\"use_hotbar_item\",value:\"10\"}]}}")) {
			assertEquals(ServerAutomation.DEFAULT, read(damaged), damaged);
		}
	}

	@Test
	void textNeverShowsTheActions() {
		ServerAutomation automation = new ServerAutomation(ReconnectOverride.FOLLOW, JoinTrigger.EVERY_JOIN,
				Collections.singletonList(new JoinAction(JoinAction.Type.SEND_TEXT, "/login secret", 0)));
		assertFalse(automation.toString().contains("secret"), automation.toString());
	}
}
