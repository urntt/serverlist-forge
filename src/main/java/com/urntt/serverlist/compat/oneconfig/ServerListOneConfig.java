package com.urntt.serverlist.compat.oneconfig;

import cc.polyfrost.oneconfig.config.Config;
import cc.polyfrost.oneconfig.config.annotations.Number;
import cc.polyfrost.oneconfig.config.annotations.Switch;
import cc.polyfrost.oneconfig.config.annotations.Text;
import cc.polyfrost.oneconfig.config.data.Mod;
import cc.polyfrost.oneconfig.config.data.ModType;
import cc.polyfrost.oneconfig.config.data.OptionSize;
import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.compat.OneConfigBridge;
import com.urntt.serverlist.config.ReconnectRules;
import com.urntt.serverlist.config.ServerListSettings;
import com.urntt.serverlist.config.SettingValues;
import java.util.Arrays;
import java.util.List;

/**
 * The settings OneConfig manages in OneConfig mode, with the same defaults as the mod's own settings. The toggle on the
 * mod's card in OneConfig's mod list turns every feature on or off together.
 */
public final class ServerListOneConfig extends Config implements ServerListSettings {
	// OneConfig's Gson only leaves out transient fields, so every field that is no setting is transient, the constants
	// included.

	/** The mod icon, as named in {@code mcmod.info}, as a resource path for OneConfig's mod card. */
	private static final transient String ICON_PATH = "/assets/" + ServerListMod.MOD_ID + "/icon.png";
	/** Separates the keywords in their text field. */
	private static final transient String KEYWORD_SEPARATOR = ",";

	@Switch(
			name = OneConfigLabels.DRAG_TO_REORDER,
			description = OneConfigLabels.DRAG_TO_REORDER_TOOLTIP,
			subcategory = OneConfigLabels.SECTION_SERVER_LIST)
	public boolean dragToReorder = SettingValues.DEFAULTS.dragToReorder();

	@Switch(
			name = OneConfigLabels.SEARCH_BOX,
			description = OneConfigLabels.SEARCH_BOX_TOOLTIP,
			subcategory = OneConfigLabels.SECTION_SERVER_LIST)
	public boolean searchBox = SettingValues.DEFAULTS.searchBox();

	@Switch(
			name = OneConfigLabels.SHOW_PING_MS,
			description = OneConfigLabels.SHOW_PING_MS_TOOLTIP,
			subcategory = OneConfigLabels.SECTION_SERVER_LIST)
	public boolean showPingMs = SettingValues.DEFAULTS.showPingMs();

	@Switch(
			name = OneConfigLabels.PAUSE_MENU_BUTTON,
			description = OneConfigLabels.PAUSE_MENU_BUTTON_TOOLTIP,
			subcategory = OneConfigLabels.SECTION_SERVER_LIST)
	public boolean pauseMenuButton = SettingValues.DEFAULTS.pauseMenuButton();

	@Switch(
			name = OneConfigLabels.FASTER_SERVER_PINGS,
			description = OneConfigLabels.FASTER_SERVER_PINGS_TOOLTIP,
			subcategory = OneConfigLabels.SECTION_PINGS)
	public boolean fasterServerPings = SettingValues.DEFAULTS.fasterServerPings();

	@Switch(
			name = OneConfigLabels.SKIP_REVERSE_DNS,
			description = OneConfigLabels.SKIP_REVERSE_DNS_TOOLTIP,
			subcategory = OneConfigLabels.SECTION_PINGS)
	public boolean skipReverseDnsForIpAddresses = SettingValues.DEFAULTS.skipReverseDnsForIpAddresses();

	@Switch(
			name = OneConfigLabels.RECONNECT_BUTTON,
			description = OneConfigLabels.RECONNECT_BUTTON_TOOLTIP,
			subcategory = OneConfigLabels.SECTION_RECONNECT)
	public boolean reconnectButton = SettingValues.DEFAULTS.reconnectButton();

	@Switch(
			name = OneConfigLabels.AUTO_RECONNECT,
			description = OneConfigLabels.AUTO_RECONNECT_TOOLTIP,
			subcategory = OneConfigLabels.SECTION_RECONNECT)
	public boolean autoReconnect = SettingValues.DEFAULTS.autoReconnect();

	// Numbers instead of sliders, because OneConfig shows numbers outside of a slider's range as errors.
	@Number(
			name = OneConfigLabels.RECONNECT_DELAY,
			description = OneConfigLabels.RECONNECT_DELAY_TOOLTIP,
			subcategory = OneConfigLabels.SECTION_RECONNECT,
			min = 0.0F,
			max = Float.MAX_VALUE)
	public float reconnectDelaySeconds = (float) SettingValues.DEFAULTS.reconnectDelaySeconds();

	@Number(
			name = OneConfigLabels.RECONNECT_MAX_ATTEMPTS,
			description = OneConfigLabels.RECONNECT_MAX_ATTEMPTS_TOOLTIP,
			subcategory = OneConfigLabels.SECTION_RECONNECT,
			min = -1.0F,
			max = Integer.MAX_VALUE)
	public int reconnectMaxAttempts = SettingValues.DEFAULTS.reconnectMaxAttempts();

	/** The keywords as one text, separated by commas; OneConfig 0.2.2 has no list option. */
	@Text(
			name = OneConfigLabels.RECONNECT_KEYWORDS,
			description = OneConfigLabels.RECONNECT_KEYWORDS_TOOLTIP,
			subcategory = OneConfigLabels.SECTION_RECONNECT,
			placeholder = OneConfigLabels.RECONNECT_KEYWORDS_PLACEHOLDER,
			size = OptionSize.DUAL)
	public String reconnectKeywords = String.join(KEYWORD_SEPARATOR + " ", SettingValues.DEFAULTS.reconnectKeywords());

	@Switch(
			name = OneConfigLabels.JOIN_ACTIONS,
			description = OneConfigLabels.JOIN_ACTIONS_TOOLTIP,
			subcategory = OneConfigLabels.SECTION_JOIN_ACTIONS)
	public boolean joinActions = SettingValues.DEFAULTS.joinActions();

	public ServerListOneConfig() {
		// The card's toggle is OneConfig's own "enabled" field.
		super(new Mod(ServerListMod.MOD_ID, ModType.UTIL_QOL, ICON_PATH), OneConfigBridge.CONFIG_FILE_NAME,
				SettingValues.DEFAULTS.enabled(), true);
		this.initialize();
	}

	/** The settings that apply in OneConfig mode, which are all off while the card's toggle is off. */
	ServerListSettings applied() {
		return this.enabled ? this : SettingValues.DISABLED;
	}

	@Override
	public boolean enabled() {
		return this.enabled;
	}

	@Override
	public boolean dragToReorder() {
		return this.dragToReorder;
	}

	@Override
	public boolean pauseMenuButton() {
		return this.pauseMenuButton;
	}

	@Override
	public boolean searchBox() {
		return this.searchBox;
	}

	@Override
	public boolean showPingMs() {
		return this.showPingMs;
	}

	@Override
	public boolean fasterServerPings() {
		return this.fasterServerPings;
	}

	@Override
	public boolean skipReverseDnsForIpAddresses() {
		return this.skipReverseDnsForIpAddresses;
	}

	@Override
	public boolean reconnectButton() {
		return this.reconnectButton;
	}

	@Override
	public boolean autoReconnect() {
		return this.autoReconnect;
	}

	@Override
	public double reconnectDelaySeconds() {
		// Through the text, because a direct conversion would show 0.1 as 0.10000000149011612.
		return ReconnectRules.validDelaySeconds(Double.parseDouble(Float.toString(this.reconnectDelaySeconds)));
	}

	@Override
	public int reconnectMaxAttempts() {
		return this.reconnectMaxAttempts;
	}

	@Override
	public List<String> reconnectKeywords() {
		String keywords = this.reconnectKeywords != null ? this.reconnectKeywords : "";
		return ReconnectRules.normalizeKeywords(Arrays.asList(keywords.split(KEYWORD_SEPARATOR)));
	}

	@Override
	public boolean joinActions() {
		return this.joinActions;
	}
}
