package com.urntt.serverlist.automation;

import com.urntt.serverlist.Texts;
import com.urntt.serverlist.config.NumberRules;
import java.util.Objects;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.ChatAllowedCharacters;

/**
 * One step of what the mod does for the player after joining a server. Immutable.
 */
public final class JoinAction {
	/** Which delays are possible; 0 runs the action as soon as it can run. */
	public static final NumberRules DELAY_SECONDS = new NumberRules(0, 60, false, false);
	/** Vanilla's limit for a chat message or a command typed in the chat. */
	public static final int MAX_TEXT_LENGTH = 100;
	/** The slots of the largest menu a server can open, a double chest. */
	public static final int MAX_MENU_SLOTS = 54;
	/** Text that starts with this is sent as a command. */
	private static final String COMMAND_PREFIX = "/";

	private final Type type;
	private final String value;
	private final double delaySeconds;

	/**
	 * Strips the value, because a space before the slash would send a command, and a password in it, to the chat.
	 *
	 * @param value        the text to send, or the number of the slot, counted from 1
	 * @param delaySeconds how long to wait once the step can run
	 */
	public JoinAction(final Type type, final String value, final double delaySeconds) {
		this.type = type;
		this.value = Texts.strip(value);
		this.delaySeconds = delaySeconds;
	}

	public Type type() {
		return this.type;
	}

	/** The text to send, or the number of the slot, counted from 1. */
	public String value() {
		return this.value;
	}

	/** How long to wait once the step can run. */
	public double delaySeconds() {
		return this.delaySeconds;
	}

	/** Whether the value is complete and valid for the type, and the delay is possible. */
	public boolean isValid() {
		return this.type.accepts(this.value) && DELAY_SECONDS.accepts(this.delaySeconds);
	}

	/** Whether the text is a command rather than a chat message. */
	boolean isCommand() {
		return this.value.startsWith(COMMAND_PREFIX);
	}

	/** The slot's index in the hotbar or the menu, counted from 0. */
	int slotIndex() {
		return Integer.parseInt(this.value) - 1;
	}

	@Override
	public boolean equals(final Object other) {
		if (!(other instanceof JoinAction)) {
			return false;
		}
		JoinAction action = (JoinAction) other;
		return this.type == action.type && this.value.equals(action.value)
				&& Double.compare(this.delaySeconds, action.delaySeconds) == 0;
	}

	@Override
	public int hashCode() {
		return Objects.hash(this.type, this.value, this.delaySeconds);
	}

	/** Leaves the value out, because it can hold a password, for example in {@code /login}. */
	@Override
	public String toString() {
		return "JoinAction[type=" + this.type.serializedName + ", delaySeconds=" + this.delaySeconds + "]";
	}

	/**
	 * What a step does.
	 */
	public enum Type {
		/** Sends a chat message, or a command if the text starts with a slash. */
		SEND_TEXT("send_text", "sendText", 0),
		/** Selects a hotbar slot and uses its item once, like a right-click into the air. */
		USE_HOTBAR_ITEM("use_hotbar_item", "useHotbarItem", InventoryPlayer.getHotbarSize()),
		/** Left-clicks a slot of the menu the server opened. */
		CLICK_MENU_SLOT("click_menu_slot", "clickMenuSlot", MAX_MENU_SLOTS);

		private final String serializedName;
		private final String key;
		private final int slots;

		Type(final String serializedName, final String key, final int slots) {
			this.serializedName = serializedName;
			this.key = key;
			this.slots = slots;
		}

		/** The name under which the type is saved. */
		public String serializedName() {
			return this.serializedName;
		}

		/** Whether the value is a slot number rather than text. */
		public boolean usesSlot() {
			return this.slots > 0;
		}

		/** The highest slot number, or 0 if the value is text. */
		public int slots() {
			return this.slots;
		}

		/** Translation key of the type's name. */
		public String labelKey() {
			return AutomationKeys.ACTION + "." + this.key;
		}

		/** Translation key of the text that explains the type. */
		public String tooltipKey() {
			return this.labelKey() + AutomationKeys.TOOLTIP;
		}

		/** Whether {@code value}, without spaces around it, is complete and valid for this type. */
		boolean accepts(final String value) {
			return this.usesSlot() ? this.isSlot(value) : isText(value);
		}

		private static boolean isText(final String value) {
			return !value.isEmpty() && !value.equals(COMMAND_PREFIX) && value.length() <= MAX_TEXT_LENGTH
					&& value.chars().allMatch(character -> ChatAllowedCharacters.isAllowedCharacter((char) character));
		}

		private boolean isSlot(final String value) {
			try {
				int slot = Integer.parseInt(value);
				return slot >= 1 && slot <= this.slots;
			} catch (NumberFormatException e) {
				return false;
			}
		}
	}
}
