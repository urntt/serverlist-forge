package com.urntt.serverlist.automation;

import com.urntt.serverlist.ServerListMod;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * What a player set for one server: whether to reconnect to it automatically, and what to do after joining it.
 * Immutable.
 *
 * <p>It is attached to the {@link ServerData} and saved with it in vanilla's {@code servers.dat}, so it stays with
 * the server when the player renames it, changes its address or reorders the list.
 */
public final class ServerAutomation {
	public static final ServerAutomation DEFAULT = new ServerAutomation(
			ReconnectOverride.FOLLOW, JoinTrigger.EVERY_JOIN, Collections.<JoinAction>emptyList());
	private static final Logger LOGGER = LogManager.getLogger(ServerListMod.MOD_ID);

	/** The key of these settings in a server's entry in {@code servers.dat}. */
	private static final String TAG_KEY = ServerListMod.MOD_ID;
	private static final String RECONNECT_KEY = "reconnect";
	private static final String TRIGGER_KEY = "trigger";
	private static final String ACTIONS_KEY = "actions";
	private static final String TYPE_KEY = "type";
	private static final String VALUE_KEY = "value";
	private static final String DELAY_KEY = "delay";
	private static final String HOLD_KEY = "hold";
	private static final String CLICK_KEY = "click";
	private static final int STRING_TAG = 8;
	private static final int COMPOUND_TAG = 10;
	/** What {@link NBTTagCompound#hasKey(String, int)} takes for any number. */
	private static final int NUMBER_TAG = 99;

	private final ReconnectOverride reconnect;
	private final JoinTrigger trigger;
	private final List<JoinAction> actions;

	public ServerAutomation(final ReconnectOverride reconnect, final JoinTrigger trigger, final List<JoinAction> actions) {
		this.reconnect = reconnect;
		this.trigger = trigger;
		this.actions = Collections.unmodifiableList(new ArrayList<>(actions));
	}

	public ReconnectOverride reconnect() {
		return this.reconnect;
	}

	public JoinTrigger trigger() {
		return this.trigger;
	}

	public List<JoinAction> actions() {
		return this.actions;
	}

	public static ServerAutomation of(final ServerData server) {
		return ((ServerDataExt) server).serverlist$automation();
	}

	public void applyTo(final ServerData server) {
		((ServerDataExt) server).serverlist$setAutomation(this);
	}

	/** Adds these settings to a server's entry; what is at its default is left out, as vanilla would write the entry. */
	public void write(final NBTTagCompound serverTag) {
		if (this.equals(DEFAULT)) {
			return;
		}
		NBTTagCompound tag = new NBTTagCompound();
		if (this.reconnect != DEFAULT.reconnect) {
			tag.setString(RECONNECT_KEY, this.reconnect.serializedName());
		}
		if (this.trigger != DEFAULT.trigger) {
			tag.setString(TRIGGER_KEY, this.trigger.serializedName());
		}
		if (!this.actions.isEmpty()) {
			NBTTagList list = new NBTTagList();
			for (JoinAction action : this.actions) {
				list.appendTag(writeAction(action));
			}
			tag.setTag(ACTIONS_KEY, list);
		}
		serverTag.setTag(TAG_KEY, tag);
	}

	private static NBTTagCompound writeAction(final JoinAction action) {
		NBTTagCompound tag = new NBTTagCompound();
		tag.setString(TYPE_KEY, action.type().serializedName());
		tag.setString(VALUE_KEY, action.value());
		if (action.delaySeconds() != 0) {
			tag.setDouble(DELAY_KEY, action.delaySeconds());
		}
		if (action.holdSeconds() != 0) {
			tag.setDouble(HOLD_KEY, action.holdSeconds());
		}
		if (action.click() != SlotClick.LEFT) {
			tag.setString(CLICK_KEY, action.click().serializedName());
		}
		return tag;
	}

	/**
	 * Reads the settings from a server's entry. Damaged settings fall back to the defaults. The warning leaves out what
	 * was read, because join actions can hold a password.
	 */
	public static ServerAutomation read(final NBTTagCompound serverTag, final String serverName) {
		if (!serverTag.hasKey(TAG_KEY)) {
			return DEFAULT;
		}
		try {
			if (!serverTag.hasKey(TAG_KEY, COMPOUND_TAG)) {
				throw new DamagedException();
			}
			return parse(serverTag.getCompoundTag(TAG_KEY));
		} catch (DamagedException e) {
			LOGGER.warn("The automatic reconnecting and join action settings of server {} are damaged, using the defaults",
					serverName);
			return DEFAULT;
		}
	}

	private static ServerAutomation parse(final NBTTagCompound tag) throws DamagedException {
		ReconnectOverride reconnect = tag.hasKey(RECONNECT_KEY)
				? parseEnum(tag, RECONNECT_KEY, ReconnectOverride.values(), ReconnectOverride::serializedName)
				: DEFAULT.reconnect;
		JoinTrigger trigger = tag.hasKey(TRIGGER_KEY)
				? parseEnum(tag, TRIGGER_KEY, JoinTrigger.values(), JoinTrigger::serializedName)
				: DEFAULT.trigger;

		List<JoinAction> actions = new ArrayList<>();
		if (tag.hasKey(ACTIONS_KEY)) {
			NBTBase list = tag.getTag(ACTIONS_KEY);
			if (!(list instanceof NBTTagList)) {
				throw new DamagedException();
			}
			for (int i = 0; i < ((NBTTagList) list).tagCount(); i++) {
				NBTBase entry = ((NBTTagList) list).get(i);
				if (!(entry instanceof NBTTagCompound)) {
					throw new DamagedException();
				}
				actions.add(parseAction((NBTTagCompound) entry));
			}
		}
		return new ServerAutomation(reconnect, trigger, actions);
	}

	private static JoinAction parseAction(final NBTTagCompound tag) throws DamagedException {
		JoinAction.Type type = parseEnum(tag, TYPE_KEY, JoinAction.Type.values(), JoinAction.Type::serializedName);
		if (!tag.hasKey(VALUE_KEY, STRING_TAG)) {
			throw new DamagedException();
		}
		SlotClick click = tag.hasKey(CLICK_KEY)
				? parseEnum(tag, CLICK_KEY, SlotClick.values(), SlotClick::serializedName)
				: SlotClick.LEFT;
		JoinAction action = new JoinAction(
				type, tag.getString(VALUE_KEY), parseSeconds(tag, DELAY_KEY), parseSeconds(tag, HOLD_KEY), click);
		if (!action.isValid()) {
			throw new DamagedException();
		}
		return action;
	}

	/** Reads a time, which is left out if it is 0. */
	private static double parseSeconds(final NBTTagCompound tag, final String key) throws DamagedException {
		if (tag.hasKey(key) && !tag.hasKey(key, NUMBER_TAG)) {
			throw new DamagedException();
		}
		return tag.getDouble(key);
	}

	private static <T> T parseEnum(final NBTTagCompound tag, final String key, final T[] values, final Function<T, String> name)
			throws DamagedException {
		for (T value : values) {
			if (tag.hasKey(key, STRING_TAG) && name.apply(value).equals(tag.getString(key))) {
				return value;
			}
		}
		throw new DamagedException();
	}

	@Override
	public boolean equals(final Object other) {
		if (!(other instanceof ServerAutomation)) {
			return false;
		}
		ServerAutomation automation = (ServerAutomation) other;
		return this.reconnect == automation.reconnect && this.trigger == automation.trigger
				&& this.actions.equals(automation.actions);
	}

	@Override
	public int hashCode() {
		return Objects.hash(this.reconnect, this.trigger, this.actions);
	}

	@Override
	public String toString() {
		return "ServerAutomation[reconnect=" + this.reconnect.serializedName() + ", trigger=" + this.trigger.serializedName()
				+ ", actions=" + this.actions + "]";
	}

	/** The saved settings cannot be used. It carries no details, so that nothing of them ends up in the log. */
	private static final class DamagedException extends Exception {
		private static final long serialVersionUID = 1L;
	}
}
