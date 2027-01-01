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
				new JoinAction(JoinAction.Type.CLICK_MENU_SLOT, "54", 1234.05, 0, SlotClick.SHIFT_RIGHT),
				new JoinAction(JoinAction.Type.PRESS_INPUT, "key.keyboard.left.shift+key.mouse.right", 0, -1, SlotClick.LEFT)));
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

	/** Exactly what urntt/serverlist's test writes and reads, so that both mods understand each other's servers.dat. */
	@Test
	void storedFormatOfEveryAction() throws NBTException {
		ServerAutomation automation = new ServerAutomation(ReconnectOverride.ON, JoinTrigger.AFTER_RECONNECT, Arrays.asList(
				new JoinAction(JoinAction.Type.SEND_TEXT, "/login secret", 3),
				new JoinAction(JoinAction.Type.USE_HOTBAR_ITEM, "9", 0),
				new JoinAction(JoinAction.Type.CLICK_MENU_SLOT, "54", 1234.05, 0, SlotClick.SHIFT_RIGHT),
				new JoinAction(JoinAction.Type.PRESS_INPUT, "key.keyboard.left.control+key.keyboard.q", 0, -1, SlotClick.LEFT)));
		String stored = "{serverlist:{reconnect:\"on\",trigger:\"after_reconnect\",actions:["
				+ "{delay:3.0d,type:\"send_text\",value:\"/login secret\"},"
				+ "{type:\"use_hotbar_item\",value:\"9\"},"
				+ "{click:\"shift_right\",delay:1234.05d,type:\"click_menu_slot\",value:\"54\"},"
				+ "{hold:-1.0d,type:\"press_input\",value:\"key.keyboard.left.control+key.keyboard.q\"}]}}";
		NBTTagCompound entry = new NBTTagCompound();
		automation.write(entry);
		assertEquals(JsonToNBT.getTagFromJson(stored), entry);
		assertEquals(automation, read(stored));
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
				"{serverlist:{reconnect:\"on\",actions:[{type:\"use_hotbar_item\",value:\"10\"}]}}",
				"{serverlist:{reconnect:\"on\",actions:[{type:\"click_menu_slot\",value:\"10\",click:\"middle\"}]}}",
				"{serverlist:{reconnect:\"on\",actions:[{type:\"press_input\",value:\"key.keyboard.w\",hold:\"long\"}]}}",
				"{serverlist:{reconnect:\"on\",actions:[{type:\"press_input\",value:\"key.keyboard.nonsense\"}]}}")) {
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
