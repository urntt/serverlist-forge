package com.urntt.serverlist.gametest;

import static com.urntt.serverlist.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.serverlist.gametest.ClientGameTestContext.check;
import static com.urntt.serverlist.gametest.ClientGameTestContext.checkEquals;
import static com.urntt.serverlist.gametest.TestSupport.clickButton;
import static com.urntt.serverlist.gametest.TestSupport.clickTranslated;
import static com.urntt.serverlist.gametest.TestSupport.waitForScreen;

import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.automation.JoinAction;
import com.urntt.serverlist.automation.JoinTrigger;
import com.urntt.serverlist.automation.ReconnectOverride;
import com.urntt.serverlist.automation.ServerAutomation;
import com.urntt.serverlist.automation.ServerAutomationScreen;
import com.urntt.serverlist.compat.OneConfigBridge;
import com.urntt.serverlist.config.ConfigMode;
import com.urntt.serverlist.config.NumberRules;
import com.urntt.serverlist.config.ReconnectKeywordsScreen;
import com.urntt.serverlist.config.ReconnectRules;
import com.urntt.serverlist.config.ServerListConfig;
import com.urntt.serverlist.config.ServerListConfigScreen;
import com.urntt.serverlist.config.ServerListGuiFactory;
import com.urntt.serverlist.config.ServerListSettings;
import com.urntt.serverlist.config.SettingKeys;
import com.urntt.serverlist.config.SettingValues;
import com.urntt.serverlist.ui.ListButton;
import com.urntt.serverlist.ui.ListSlider;
import com.urntt.serverlist.ui.WidgetListScreen;
import com.urntt.serverlist.ui.WidgetRowList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiControls;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.client.FMLClientHandler;
import net.minecraftforge.fml.client.GuiModList;
import net.minecraftforge.fml.common.Loader;

/**
 * The defaults of a fresh installation, the modes, the configuration screens and their tooltips, and OneConfig if it is
 * installed.
 */
final class ConfigGameTest implements ClientGameTest {
	/** Settings that every mode shows and only the custom mode lets the player change. */
	private static final List<String> SETTING_KEYS = Arrays.asList(SettingKeys.DRAG_TO_REORDER, SettingKeys.SEARCH_BOX,
			SettingKeys.SHOW_PING_MS, SettingKeys.PAUSE_MENU_BUTTON, SettingKeys.FASTER_SERVER_PINGS, SettingKeys.SKIP_REVERSE_DNS,
			SettingKeys.RECONNECT_BUTTON, SettingKeys.AUTO_RECONNECT, SettingKeys.RECONNECT_DELAY, SettingKeys.RECONNECT_MAX_ATTEMPTS,
			SettingKeys.RECONNECT_KEYWORDS, SettingKeys.JOIN_ACTIONS);
	/**
	 * How Forge draws a tooltip: this much per line, and this much more for the box around it and the distance it keeps
	 * from the edge of the screen.
	 */
	private static final int TOOLTIP_LINE_HEIGHT = 10;
	private static final int TOOLTIP_MARGINS = 12;
	/** The number settings of the configuration screen, from top to bottom. */
	private static final int DELAY = 0;
	private static final int ATTEMPTS = 1;

	private final ClientGameTestContext context;
	private final boolean oneConfigInstalled = Loader.isModLoaded(OneConfigBridge.MOD_ID);

	ConfigGameTest(final ClientGameTestContext context) {
		this.context = context;
	}

	@Override
	public void run() {
		this.context.setWindow(TestSupport.WINDOW_WIDTH, TestSupport.WINDOW_HEIGHT, TestSupport.ROOMY_GUI_SCALE);
		// The run directory starts empty, so this sees a fresh installation.
		this.checkDefaults();
		this.checkModes();
		if (this.oneConfigInstalled) {
			this.checkOneConfig();
		}
		TestSupport.resetConfig(this.context);
		this.checkSettings();
		this.checkNumberInputs();
		this.checkKeywordEditor();
		this.checkTooltips("en_US");
		this.context.switchLanguage("zh_CN");
		this.checkTooltips("zh_CN");
		this.context.switchLanguage("en_US");
		TestSupport.resetConfig(this.context);
		this.context.setWindow(TestSupport.WINDOW_WIDTH, TestSupport.WINDOW_HEIGHT, TestSupport.ROOMY_GUI_SCALE);
		this.context.setScreen(() -> null);
	}

	private static ServerListConfig config() {
		return ServerListMod.config();
	}

	private static ServerListConfig savedConfig() {
		return ServerListConfig.load(ServerListConfig.pathIn(Loader.instance().getConfigDir()));
	}

	/** Everything a settings object says, to compare two of them. */
	private static List<Object> values(final ServerListSettings settings) {
		return Arrays.asList(settings.enabled(), settings.dragToReorder(), settings.pauseMenuButton(), settings.searchBox(),
				settings.showPingMs(), settings.fasterServerPings(), settings.skipReverseDnsForIpAddresses(), settings.reconnectButton(),
				settings.autoReconnect(), settings.reconnectDelaySeconds(), settings.reconnectMaxAttempts(), settings.reconnectKeywords(),
				settings.joinActions());
	}

	private void checkDefaults() {
		checkEquals(ConfigMode.ONECONFIG, config().storedMode(), "default mode");
		checkEquals(this.oneConfigInstalled ? ConfigMode.ONECONFIG : ConfigMode.CUSTOM, config().effectiveMode(), "effective default mode");
		checkEquals(this.oneConfigInstalled, OneConfigBridge.isAvailable(), "whether OneConfig mode is available");
		checkEquals(values(SettingValues.DEFAULTS), values(config()), "default settings");
		checkEquals(values(SettingValues.DEFAULTS), values(savedConfig()), "default settings read back from the file");
		checkEquals(values(SettingValues.DEFAULTS), values(ServerListMod.settings()), "settings that apply by default");
		check(!config().autoReconnect(), "automatic reconnecting should be off by default");
	}

	private ServerListConfigScreen openConfigScreen() {
		this.context.setScreen(() -> new ServerListConfigScreen(new GuiMainMenu()));
		return (ServerListConfigScreen) TestSupport.screen(this.context);
	}

	private ListButton option(final String key) {
		return this.context.computeOnClient(client -> ((ServerListConfigScreen) client.currentScreen).options().get(key));
	}

	/** Opens the screen from Forge's mod list, then clicks the mode button through every offered mode and back. */
	private void checkModes() {
		check(FMLClientHandler.instance().getGuiFactoryFor(Loader.instance().getIndexedModList().get(ServerListMod.MOD_ID))
				instanceof ServerListGuiFactory, "Forge's mod list should offer the configuration screen");
		this.context.setScreen(() -> new GuiModList(new GuiMainMenu()));
		this.context.takeScreenshot("mod-list");

		this.openConfigScreen();
		List<ConfigMode> offered = this.oneConfigInstalled
				? Arrays.asList(ConfigMode.values()) : Arrays.asList(ConfigMode.DISABLED, ConfigMode.CUSTOM);
		ConfigMode mode = config().effectiveMode();
		this.context.takeScreenshot("config-default");
		// A custom setting that differs from the values the other modes show.
		this.context.runOnClient(client -> config().setShowPingMs(false));
		for (int i = 0; i < offered.size(); i++) {
			this.context.moveCursor(0, 0);
			clickButton(this.context, this.option(SettingKeys.MODE));
			mode = offered.get((offered.indexOf(mode) + 1) % offered.size());
			checkEquals(mode, config().storedMode(), "mode after clicking the mode button");
			checkEquals(mode, savedConfig().storedMode(), "saved mode");
			this.checkMode(mode);
		}
		this.context.runOnClient(client -> config().setShowPingMs(true));
	}

	private void checkMode(final ConfigMode mode) {
		for (String key : SETTING_KEYS) {
			checkEquals(mode == ConfigMode.CUSTOM, this.option(key).enabled, "whether " + key + " can be changed in mode " + mode);
		}
		check(this.option(SettingKeys.CONTROLS).enabled, "the controls should be offered in mode " + mode);
		checkEquals(mode == ConfigMode.ONECONFIG, this.option(SettingKeys.OPEN_ONECONFIG) != null, "whether OneConfig can be opened");
		boolean pingShown = mode == ConfigMode.ONECONFIG;
		checkEquals(pingShown, ServerListMod.settings().showPingMs(), "whether the latency is shown in mode " + mode);
		String label = this.context.computeOnClient(client -> I18n.format(SettingKeys.SHOW_PING_MS) + ": "
				+ I18n.format(pingShown ? "options.on" : "options.off"));
		this.context.waitForFrame();
		checkEquals(label, this.option(SettingKeys.SHOW_PING_MS).displayString, "label of the latency setting in mode " + mode);
		if (mode == ConfigMode.DISABLED) {
			checkEquals(values(SettingValues.DISABLED), values(ServerListMod.settings()), "settings in disabled mode");
		}
		this.context.takeScreenshot("config-" + mode.name().toLowerCase(Locale.ROOT));
	}

	/** In OneConfig mode, OneConfig's values apply, and the button leads to its page of the mod. */
	private void checkOneConfig() {
		this.context.runOnClient(client -> config().setMode(ConfigMode.ONECONFIG));
		checkEquals(values(SettingValues.DEFAULTS), values(ServerListMod.settings()), "OneConfig's defaults");
		this.setOneConfigField("showPingMs", false);
		this.setOneConfigField("reconnectKeywords", "one, two ,, one");
		check(!ServerListMod.settings().showPingMs(), "OneConfig's value should apply");
		checkEquals(Arrays.asList("one", "two"), ServerListMod.settings().reconnectKeywords(), "keywords from OneConfig's text");
		check(config().showPingMs(), "the custom value should stay as it was");
		this.setOneConfigField("showPingMs", true);
		this.setOneConfigField("reconnectKeywords", String.join(", ", ReconnectRules.DEFAULT_KEYWORDS));
		this.checkOneConfigNumbers();
		// The toggle on the mod's card is this field of OneConfig's own class. While it is off, the bridge returns other settings.
		ServerListSettings oneConfig = OneConfigBridge.settings().orElseThrow(AssertionError::new);
		this.setOneConfigField(oneConfig, "enabled", false);
		checkEquals(values(SettingValues.DISABLED), values(ServerListMod.settings()), "the settings with the mod turned off in OneConfig");
		this.setOneConfigField(oneConfig, "enabled", true);
		checkEquals(values(SettingValues.DEFAULTS), values(ServerListMod.settings()), "the settings with the mod turned on again");

		this.openConfigScreen();
		clickButton(this.context, this.option(SettingKeys.OPEN_ONECONFIG));
		this.context.waitFor("OneConfig's screen", client -> client.currentScreen != null
				&& client.currentScreen.getClass().getName().startsWith("cc.polyfrost.oneconfig."));
		this.context.moveCursor(0, 0);
		// OneConfig fades its screen in.
		this.context.waitTicks(TestSupport.NOTHING_HAPPENS_TICKS);
		this.context.takeScreenshot("oneconfig-page");
		this.context.setScreen(() -> null);
	}

	/** Numbers outside of the sliders' range also work when they come from OneConfig. */
	private void checkOneConfigNumbers() {
		this.setOneConfigField("reconnectDelaySeconds", 0.1F);
		this.setOneConfigField("reconnectMaxAttempts", -1);
		checkEquals(0.1, ServerListMod.settings().reconnectDelaySeconds(), "delay from OneConfig");
		checkEquals(-1, ServerListMod.settings().reconnectMaxAttempts(), "attempts from OneConfig");
		this.openConfigScreen();
		List<ListSlider> sliders = TestSupport.sliders(this.context);
		TestSupport.showButton(this.context, sliders.get(ATTEMPTS));
		checkEquals("Delay: 0.1 s", sliders.get(DELAY).displayString, "delay shown in OneConfig mode");
		checkEquals("Attempts: Unlimited", sliders.get(ATTEMPTS).displayString, "attempts shown in OneConfig mode");
		TestSupport.hoverButton(this.context, sliders.get(ATTEMPTS));
		TestSupport.clickField(this.context, TestSupport.numberField(this.context, sliders.get(DELAY)));
		this.context.typeText("5");
		checkEquals("0.1", this.fieldText(DELAY), "text after typing into a greyed out field");
		this.context.takeScreenshot("config-oneconfig-numbers");
		this.setOneConfigField("reconnectDelaySeconds", (float) SettingValues.DEFAULTS.reconnectDelaySeconds());
		this.setOneConfigField("reconnectMaxAttempts", SettingValues.DEFAULTS.reconnectMaxAttempts());
		checkEquals(values(SettingValues.DEFAULTS), values(ServerListMod.settings()), "OneConfig's defaults after the numbers");
	}

	/** OneConfig's classes are missing when the test runs without it, so this does not name them. */
	private void setOneConfigField(final String name, final Object value) {
		this.setOneConfigField(OneConfigBridge.settings().orElseThrow(AssertionError::new), name, value);
	}

	private void setOneConfigField(final ServerListSettings settings, final String name, final Object value) {
		this.context.runOnClient(client -> {
			try {
				settings.getClass().getField(name).set(settings, value);
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
		});
	}

	/** Every setting on the screen changes and saves exactly the value it names. */
	private void checkSettings() {
		this.openConfigScreen();
		List<Object> before = values(config());
		Set<Integer> changed = new LinkedHashSet<>();
		for (String key : SETTING_KEYS) {
			if (key.equals(SettingKeys.RECONNECT_KEYWORDS)) {
				continue;
			}
			// A click in the middle of a slider moves it away from its default, too.
			clickButton(this.context, this.option(key));
			List<Object> after = values(savedConfig());
			List<Integer> differences = new ArrayList<>();
			for (int i = 0; i < before.size(); i++) {
				if (!before.get(i).equals(after.get(i))) {
					differences.add(i);
				}
			}
			checkEquals(1, differences.size(), "number of values that " + key + " changed");
			check(changed.add(differences.get(0)), key + " changed the value of another setting");
			before = after;
		}
		checkEquals(before, values(config()), "settings after changing all of them");
		LOGGER.info("Settings after changing all of them: {}", before);
		check(config().autoReconnect() && !config().dragToReorder(), "the buttons should turn settings on and off");

		clickButton(this.context, this.option(SettingKeys.CONTROLS));
		waitForScreen(this.context, GuiControls.class);
		clickTranslated(this.context, "gui.done");
		waitForScreen(this.context, ServerListConfigScreen.class);
		clickTranslated(this.context, "gui.done");
		waitForScreen(this.context, GuiMainMenu.class);
		TestSupport.resetConfig(this.context);
	}

	/**
	 * Typed numbers are saved even outside of the slider's range. Invalid text leaves the number from before typing, not
	 * what was left in the field on the way there.
	 */
	private void checkNumberInputs() {
		this.openConfigScreen();
		this.checkTyped(DELAY, "0.25", "Delay: 0.25 s", 0.25);
		this.checkTyped(DELAY, "0", "Delay: 0 s", 0);
		this.checkTyped(DELAY, "1000000", "Delay: 1000000 s", 1_000_000);
		for (String invalid : Arrays.asList("-1", "", "ten", "1e3", "NaN", ".")) {
			this.checkTyped(DELAY, invalid, "Delay: 1000000 s", 1_000_000);
		}
		this.checkTyped(DELAY, "-1", "Delay: 1000000 s", 1_000_000);
		this.context.moveCursor(0, 0);
		this.context.takeScreenshot("config-number-invalid");
		this.checkTyped(DELAY, "12.5", "Delay: 12.5 s", 12.5);

		this.checkTyped(ATTEMPTS, "0", "Attempts: 0", 0);
		this.checkTyped(ATTEMPTS, "-1", "Attempts: Unlimited", -1);
		this.checkTyped(ATTEMPTS, "2147483647", "Attempts: 2147483647", Integer.MAX_VALUE);
		for (String invalid : Arrays.asList("2147483648", "1.5", "")) {
			this.checkTyped(ATTEMPTS, invalid, "Attempts: 2147483647", Integer.MAX_VALUE);
		}

		// The slider keeps to whole numbers in its range, from a click in the middle and a drag past its end.
		ListSlider delay = TestSupport.sliders(this.context).get(DELAY);
		clickButton(this.context, delay);
		double middle = config().reconnectDelaySeconds();
		check(middle == Math.rint(middle) && Math.abs(middle - 152) < 3, "the middle of the slider set a delay of " + middle);
		checkEquals(NumberRules.format(middle), this.fieldText(DELAY), "text after clicking the slider");
		int[] center = TestSupport.showButton(this.context, delay);
		TestSupport.drag(this.context, center, new int[] {center[0] + delay.width, center[1]});
		checkEquals((double) ReconnectRules.DELAY_SECONDS.sliderMax(), savedConfig().reconnectDelaySeconds(), "delay at the end of the slider");
		TestSupport.resetConfig(this.context);
	}

	private void checkTyped(final int input, final String text, final String label, final double saved) {
		checkEquals(label, TestSupport.typeNumber(this.context, input, text), "slider label for '" + text + "'");
		for (ServerListConfig read : Arrays.asList(config(), savedConfig())) {
			checkEquals(saved, input == DELAY ? read.reconnectDelaySeconds() : read.reconnectMaxAttempts(), "saved number for '" + text + "'");
		}
	}

	private String fieldText(final int input) {
		GuiTextField field = TestSupport.numberField(this.context, TestSupport.sliders(this.context).get(input));
		return this.context.computeOnClient(client -> field.getText());
	}

	private void openKeywords() {
		this.openConfigScreen();
		clickButton(this.context, this.option(SettingKeys.RECONNECT_KEYWORDS));
		waitForScreen(this.context, ReconnectKeywordsScreen.class);
	}

	private void checkKeywordEditor() {
		this.openKeywords();
		this.removeFirstKeyword();
		clickTranslated(this.context, "gui.cancel");
		waitForScreen(this.context, ServerListConfigScreen.class);
		checkEquals(ReconnectRules.DEFAULT_KEYWORDS, config().reconnectKeywords(), "keywords after Cancel");

		this.openKeywords();
		this.removeFirstKeyword();
		clickTranslated(this.context, SettingKeys.KEYWORDS_ADD);
		this.context.typeText("maintenance");
		clickTranslated(this.context, SettingKeys.KEYWORDS_ADD);
		this.context.takeScreenshot("keywords");
		clickTranslated(this.context, "gui.done");
		waitForScreen(this.context, ServerListConfigScreen.class);
		List<String> expected = new ArrayList<>(ReconnectRules.DEFAULT_KEYWORDS);
		expected.remove(0);
		expected.add("maintenance");
		checkEquals(expected, savedConfig().reconnectKeywords(), "saved keywords after Done, without the empty one");

		this.openKeywords();
		clickTranslated(this.context, SettingKeys.KEYWORDS_RESET);
		clickTranslated(this.context, "gui.done");
		waitForScreen(this.context, ServerListConfigScreen.class);
		checkEquals(ReconnectRules.DEFAULT_KEYWORDS, savedConfig().reconnectKeywords(), "keywords after Reset to Defaults");
	}

	private void removeFirstKeyword() {
		GuiButton remove = this.context.computeOnClient(client -> TestSupport.buttons(client.currentScreen).stream()
				.filter(button -> button.displayString.equals("✕")).findFirst().orElseThrow(AssertionError::new));
		clickButton(this.context, remove);
	}

	/**
	 * Moves the mouse over every button of the mod's screens in the smallest window and checks that the tooltip fits.
	 */
	private void checkTooltips(final String language) {
		// Together with the small screenshot below, which shows the end of the list, this shows every setting.
		this.openConfigScreen();
		this.context.moveCursor(0, 0);
		this.context.takeScreenshot("config-" + language);
		this.context.setWindow(TestSupport.SMALL_WINDOW_WIDTH, TestSupport.SMALL_WINDOW_HEIGHT, TestSupport.AUTO_GUI_SCALE);
		Map<String, Integer> tallest = new TreeMap<>();
		for (ConfigMode mode : Arrays.asList(ConfigMode.DISABLED, ConfigMode.ONECONFIG, ConfigMode.CUSTOM)) {
			this.context.runOnClient(client -> config().setMode(mode));
			this.context.setScreen(() -> new ServerListConfigScreen(null));
			// The other tooltips are the same in every mode.
			tallest.putAll(this.tooltips(mode == ConfigMode.CUSTOM ? Integer.MAX_VALUE : 1));
		}
		this.context.moveCursor(0, 0);
		this.context.takeScreenshot("config-small-" + language);

		ServerData server = new ServerData("Server", "server.example", false);
		List<JoinAction> actions = Arrays.stream(JoinAction.Type.values())
				.map(type -> new JoinAction(type, exampleValue(type), 1)).collect(Collectors.toList());
		for (JoinTrigger trigger : JoinTrigger.values()) {
			this.context.runOnClient(client -> new ServerAutomation(ReconnectOverride.FOLLOW, trigger, actions).applyTo(server));
			this.context.setScreen(() -> new ServerAutomationScreen(null, server));
			// The reconnect choice and the trigger come first; the other tooltips do not depend on the trigger.
			tallest.putAll(this.tooltips(trigger == JoinTrigger.EVERY_JOIN ? Integer.MAX_VALUE : 2));
		}
		this.context.setScreen(() -> new ServerAutomationScreen(null, server));
		this.context.moveCursor(0, 0);
		this.context.takeScreenshot("join-actions-small-" + language);
		WidgetRowList list = ((WidgetListScreen) TestSupport.screen(this.context)).list();
		this.context.runOnClient(client -> list.scrollBy(list.func_148135_f()));
		this.context.takeScreenshot("join-actions-small-end-" + language);
		this.openKeywords();
		this.context.takeScreenshot("keywords-small-" + language);
		LOGGER.info("Lines of the tooltips in {}: {}", language, tallest);
		check(tallest.containsKey(SettingKeys.SHOW_PING_MS + SettingKeys.TOOLTIP), "the settings should show tooltips");
		check(tallest.containsKey(JoinAction.Type.CLICK_MENU_SLOT.tooltipKey()), "the join actions should show tooltips");
		this.context.setWindow(TestSupport.WINDOW_WIDTH, TestSupport.WINDOW_HEIGHT, TestSupport.ROOMY_GUI_SCALE);
		this.context.setScreen(() -> null);
	}

	private static String exampleValue(final JoinAction.Type type) {
		if (type == JoinAction.Type.PRESS_INPUT) {
			return "key.keyboard.left.shift+key.keyboard.left.control+key.keyboard.left.alt+key.mouse.right";
		}
		return type.usesSlot() ? "1" : "/command";
	}

	/** The number of lines of the tooltips of the first {@code limit} buttons in the open screen's list, by their keys. */
	private Map<String, Integer> tooltips(final int limit) {
		WidgetListScreen screen = (WidgetListScreen) TestSupport.screen(this.context);
		Map<String, Integer> lines = new TreeMap<>();
		List<GuiButton> buttons = this.context.computeOnClient(client -> TestSupport.buttons(screen).stream()
				.filter(ListButton.class::isInstance).limit(limit).collect(Collectors.toList()));
		for (GuiButton button : buttons) {
			TestSupport.hoverButton(this.context, button);
			this.context.runOnClient(client -> {
				String key = screen.list().hoveredTooltipKey();
				if (key != null) {
					// Forge wraps a tooltip again if the space beside the cursor is narrower. It is narrowest in the middle.
					int narrowest = screen.width / 2 - 20;
					int count = screen.tooltipLines(key).stream()
							.mapToInt(line -> client.fontRendererObj.listFormattedStringToWidth(line, narrowest).size()).sum();
					int height = count * TOOLTIP_LINE_HEIGHT + TOOLTIP_MARGINS;
					check(height <= screen.height, "the tooltip " + key + " needs " + height + " of " + screen.height + " pixels");
					lines.put(key, count);
				}
			});
		}
		return lines;
	}
}
