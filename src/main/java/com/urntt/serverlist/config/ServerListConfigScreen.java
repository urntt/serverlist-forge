package com.urntt.serverlist.config;

import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.compat.OneConfigBridge;
import com.urntt.serverlist.ui.ListButton;
import com.urntt.serverlist.ui.ListText;
import com.urntt.serverlist.ui.NumberInput;
import com.urntt.serverlist.ui.RowWidget;
import com.urntt.serverlist.ui.WidgetListScreen;
import com.urntt.serverlist.ui.WidgetRowList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiControls;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;

/**
 * The configuration screen, built from vanilla widgets. Opened from Forge's mod list or with its key binding. Every
 * change is saved immediately.
 *
 * <p>The mode button comes first. The settings below it can only be edited in custom mode; otherwise they are greyed
 * out and show the values that currently apply.
 */
public final class ServerListConfigScreen extends WidgetListScreen {
	private static final int DONE_BUTTON_ID = 200;
	private static final int DONE_WIDTH = 200;
	private static final int WIDTH = WidgetRowList.CONTENT_WIDTH;
	/** Moves a header down, so that it is closer to its settings than to the ones above. */
	private static final int HEADER_Y = 8;

	private final ServerListConfig config = ServerListMod.config();
	/** The buttons and sliders in the list by the translation key of their caption. */
	private final Map<String, ListButton> options = new LinkedHashMap<>();

	/**
	 * Creates the screen. Forge's mod list calls this constructor reflectively.
	 *
	 * @param parent the screen to return to, or {@code null} to return to the game
	 */
	public ServerListConfigScreen(final GuiScreen parent) {
		super(parent, SettingKeys.TITLE);
	}

	@Override
	protected List<WidgetRowList.Row> createRows() {
		this.options.clear();
		ConfigMode mode = this.config.effectiveMode();
		boolean editable = mode == ConfigMode.CUSTOM;
		ServerListSettings shown = this.config.effective();
		List<WidgetRowList.Row> rows = new ArrayList<>();

		rows.add(this.option(SettingKeys.MODE, this.modeButton(mode)));
		if (mode == ConfigMode.ONECONFIG) {
			rows.add(this.option(SettingKeys.OPEN_ONECONFIG,
					ListButton.action(WIDTH, SettingKeys.OPEN_ONECONFIG, null, OneConfigBridge::openOneConfig)));
		}

		rows.add(header(SettingKeys.SECTION_SERVER_LIST));
		rows.add(this.toggle(SettingKeys.DRAG_TO_REORDER, shown.dragToReorder(), editable, this.config::setDragToReorder));
		rows.add(this.toggle(SettingKeys.SEARCH_BOX, shown.searchBox(), editable, this.config::setSearchBox));
		rows.add(this.toggle(SettingKeys.SHOW_PING_MS, shown.showPingMs(), editable, this.config::setShowPingMs));
		rows.add(this.toggle(SettingKeys.PAUSE_MENU_BUTTON, shown.pauseMenuButton(), editable, this.config::setPauseMenuButton));
		rows.add(this.option(SettingKeys.CONTROLS, ListButton.action(WIDTH, SettingKeys.CONTROLS, null,
				() -> this.mc.displayGuiScreen(new GuiControls(this, this.mc.gameSettings)))));

		rows.add(header(SettingKeys.SECTION_PINGS));
		rows.add(this.toggle(SettingKeys.FASTER_SERVER_PINGS, shown.fasterServerPings(), editable,
				this.config::setFasterServerPings));
		rows.add(this.toggle(SettingKeys.SKIP_REVERSE_DNS, shown.skipReverseDnsForIpAddresses(), editable,
				this.config::setSkipReverseDnsForIpAddresses));

		rows.add(header(SettingKeys.SECTION_RECONNECT));
		rows.add(this.toggle(SettingKeys.RECONNECT_BUTTON, shown.reconnectButton(), editable, this.config::setReconnectButton));
		rows.add(this.toggle(SettingKeys.AUTO_RECONNECT, shown.autoReconnect(), editable, this.config::setAutoReconnect));
		rows.add(this.number(SettingKeys.RECONNECT_DELAY, ReconnectRules.DELAY_SECONDS, shown.reconnectDelaySeconds(), editable,
				Seconds::label, this.config::setReconnectDelaySeconds));
		rows.add(this.number(SettingKeys.RECONNECT_MAX_ATTEMPTS, ReconnectRules.MAX_ATTEMPTS, shown.reconnectMaxAttempts(), editable,
				attempts -> ReconnectRules.maxAttemptsLabel((int) attempts),
				attempts -> this.config.setReconnectMaxAttempts((int) attempts)));
		rows.add(this.option(SettingKeys.RECONNECT_KEYWORDS, ListButton.action(WIDTH, SettingKeys.RECONNECT_KEYWORDS,
				SettingKeys.RECONNECT_KEYWORDS + SettingKeys.TOOLTIP,
				() -> this.mc.displayGuiScreen(new ReconnectKeywordsScreen(this, this.config))).active(editable)));

		rows.add(header(SettingKeys.SECTION_JOIN_ACTIONS));
		rows.add(this.toggle(SettingKeys.JOIN_ACTIONS, shown.joinActions(), editable, this.config::setJoinActions));
		return rows;
	}

	/**
	 * Cycles through the modes that are offered: OneConfig only while it is installed. Choosing one lays the list out
	 * again, because the settings below change their values and whether they can be edited.
	 */
	private ListButton modeButton(final ConfigMode mode) {
		List<ConfigMode> offered = OneConfigBridge.isAvailable()
				? Arrays.asList(ConfigMode.values())
				: Arrays.asList(ConfigMode.DISABLED, ConfigMode.CUSTOM);
		boolean oneConfigMissing = this.config.storedMode() == ConfigMode.ONECONFIG && !OneConfigBridge.isAvailable();
		return ListButton.cycle(WIDTH, I18n.format(SettingKeys.MODE), offered, mode, value -> I18n.format(value.labelKey()),
				value -> oneConfigMissing ? SettingKeys.ONECONFIG_MISSING : value.tooltipKey(), value -> {
					this.config.setMode(value);
					this.rebuildRows();
				});
	}

	private static WidgetRowList.Row header(final String key) {
		return new WidgetRowList.Row(WidgetRowList.LINE_HEIGHT).add(ListText.header(WIDTH, key), 0, HEADER_Y);
	}

	/** An on/off button whose caption is {@code key} and whose tooltip is {@code key} with {@code .tooltip} appended. */
	private WidgetRowList.Row toggle(final String key, final boolean value, final boolean editable, final Consumer<Boolean> setter) {
		return this.option(key, ListButton.toggle(WIDTH, key, key + SettingKeys.TOOLTIP, value, setter).active(editable));
	}

	/** A slider with the caption and tooltip of {@link #toggle}, and a text field for numbers the slider does not offer. */
	private WidgetRowList.Row number(
			final String key, final NumberRules rules, final double value, final boolean editable, final DoubleFunction<String> label,
			final DoubleConsumer setter) {
		NumberInput input = new NumberInput(WIDTH, NumberInput.WIDE_FIELD, key, key + SettingKeys.TOOLTIP, rules, label,
				NumberRules.format(value), changed -> changed.number().ifPresent(setter)).active(editable);
		this.options.put(key, input.slider());
		return input.addTo(new WidgetRowList.Row(WidgetRowList.LINE_HEIGHT), 0, 0);
	}

	private WidgetRowList.Row option(final String key, final ListButton button) {
		this.options.put(key, button);
		return new WidgetRowList.Row(WidgetRowList.LINE_HEIGHT).add((RowWidget) button, 0, 0);
	}

	/** The buttons and sliders in the list by the translation key of their caption, so the game test can use them. */
	public Map<String, ListButton> options() {
		return Collections.unmodifiableMap(this.options);
	}

	@Override
	protected void addFooterButtons() {
		this.addFooterButton(DONE_BUTTON_ID, 0, 1, 0, DONE_WIDTH, 0, "gui.done");
	}

	@Override
	protected void actionPerformed(final GuiButton button) {
		if (button.id == DONE_BUTTON_ID) {
			this.close();
		}
	}
}
