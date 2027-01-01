package com.urntt.serverlist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.urntt.serverlist.automation.AutomationKeys;
import com.urntt.serverlist.automation.JoinAction;
import com.urntt.serverlist.automation.JoinTrigger;
import com.urntt.serverlist.automation.SlotClick;
import com.urntt.serverlist.compat.oneconfig.OneConfigLabels;
import com.urntt.serverlist.config.ConfigMode;
import com.urntt.serverlist.config.SettingKeys;
import com.urntt.serverlist.multiplayer.PingDisplay;
import com.urntt.serverlist.multiplayer.ServerSearchBox;
import com.urntt.serverlist.reconnect.ReconnectControls;
import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * Checks that both translations hold exactly the keys the mod uses, that 1.8.9 can draw them, and that OneConfig's
 * English labels repeat the English translation.
 */
class TranslationsTest {
	private static final String LANG_DIRECTORY = "/assets/" + ServerListMod.MOD_ID + "/lang/";
	private static final List<String> LANGUAGES = Arrays.asList("en_US", "zh_CN");
	/** Vanilla's file with the first and the last column of each character's glyph, in the two halves of one byte. */
	private static final String GLYPH_SIZES = "/assets/minecraft/font/glyph_sizes.bin";
	private static final int CHARACTERS = 65536;
	private static final Pattern ARGUMENT = Pattern.compile("%(\\d+\\$)?s");

	@Test
	void bothLanguagesHoldExactlyTheUsedKeys() throws IOException {
		for (String language : LANGUAGES) {
			assertEquals(usedKeys(), new TreeSet<>(load(language).keySet()), language + ".lang should hold exactly the keys in use");
		}
	}

	@Test
	void bothLanguagesUseTheSameArguments() throws IOException {
		Map<String, String> chinese = load("zh_CN");
		for (Map.Entry<String, String> english : load("en_US").entrySet()) {
			assertEquals(arguments(english.getValue()), arguments(chinese.get(english.getKey())), "arguments of " + english.getKey());
		}
	}

	private static TreeSet<String> arguments(final String text) {
		TreeSet<String> arguments = new TreeSet<>();
		Matcher matcher = ARGUMENT.matcher(text);
		while (matcher.find()) {
			arguments.add(matcher.group());
		}
		return arguments;
	}

	/**
	 * Vanilla reads the byte of a glyph that starts in the right half of its cell, such as a fullwidth opening
	 * parenthesis, as a negative number. The text after such a character is drawn far outside of the screen.
	 */
	@Test
	void vanillaCanDrawEveryCharacter() throws IOException {
		byte[] glyphSizes = new byte[CHARACTERS];
		try (InputStream stream = TranslationsTest.class.getResourceAsStream(GLYPH_SIZES)) {
			assertNotNull(stream, "vanilla's font should be available");
			new DataInputStream(stream).readFully(glyphSizes);
		}
		assertTrue(glyphSizes['（'] < 0, "the fullwidth parenthesis should be one of the characters that vanilla cannot draw");
		for (String language : LANGUAGES) {
			for (Map.Entry<String, String> entry : load(language).entrySet()) {
				String broken = entry.getValue().chars().filter(character -> glyphSizes[character] < 0)
						.mapToObj(character -> String.valueOf((char) character)).collect(Collectors.joining());
				assertEquals("", broken, "characters of " + entry.getKey() + " in " + language + ".lang that vanilla cannot draw");
			}
		}
	}

	@Test
	void oneConfigLabelsRepeatTheEnglishTranslation() throws IOException {
		Map<String, String> english = load("en_US");
		for (Map.Entry<String, String> label : OneConfigLabels.TRANSLATED.entrySet()) {
			assertEquals(english.get(label.getKey()), label.getValue(), "OneConfig's label for " + label.getKey());
		}
	}

	/** The keys the code refers to, directly or through the enums' names and the settings' tooltips. */
	private static TreeSet<String> usedKeys() {
		TreeSet<String> keys = new TreeSet<>(Arrays.asList(ServerListKeyBindings.CATEGORY, ServerListKeyBindings.EDIT_NAME,
				ServerListKeyBindings.DELETE_NAME, ServerListKeyBindings.OPEN_NAME, ServerListKeyBindings.OPEN_CONFIG_NAME,
				ServerSearchBox.HINT_KEY, PingDisplay.LATENCY_KEY, ReconnectControls.RECONNECT_KEY, ReconnectControls.COUNTDOWN_KEY,
				ReconnectControls.STOP_KEY, ReconnectControls.STOP_TOOLTIP_KEY, ReconnectControls.STOPPED_KEY,
				ReconnectControls.GAVE_UP_KEY));
		addConstants(keys, SettingKeys.class);
		addConstants(keys, AutomationKeys.class);
		// The suffix, a name that vanilla translates, and a prefix.
		keys.removeAll(Arrays.asList(SettingKeys.TOOLTIP, AutomationKeys.TOOLTIP, SettingKeys.CONTROLS, AutomationKeys.CLICK));

		for (String key : Arrays.asList(SettingKeys.DRAG_TO_REORDER, SettingKeys.SEARCH_BOX, SettingKeys.SHOW_PING_MS,
				SettingKeys.PAUSE_MENU_BUTTON, SettingKeys.FASTER_SERVER_PINGS, SettingKeys.SKIP_REVERSE_DNS,
				SettingKeys.RECONNECT_BUTTON, SettingKeys.AUTO_RECONNECT, SettingKeys.RECONNECT_DELAY,
				SettingKeys.RECONNECT_MAX_ATTEMPTS, SettingKeys.RECONNECT_KEYWORDS, SettingKeys.JOIN_ACTIONS)) {
			keys.add(key + SettingKeys.TOOLTIP);
		}
		for (String key : Arrays.asList(AutomationKeys.RECONNECT, AutomationKeys.KEY_HINT, AutomationKeys.CLICK,
				AutomationKeys.HOLD, AutomationKeys.DELAY)) {
			keys.add(key + AutomationKeys.TOOLTIP);
		}
		for (ConfigMode mode : ConfigMode.values()) {
			keys.addAll(Arrays.asList(mode.labelKey(), mode.tooltipKey()));
		}
		for (JoinTrigger trigger : JoinTrigger.values()) {
			keys.addAll(Arrays.asList(trigger.labelKey(), trigger.tooltipKey()));
		}
		for (JoinAction.Type type : JoinAction.Type.values()) {
			keys.addAll(Arrays.asList(type.labelKey(), type.tooltipKey()));
		}
		for (SlotClick click : SlotClick.values()) {
			keys.add(click.labelKey());
		}
		return keys;
	}

	private static void addConstants(final TreeSet<String> keys, final Class<?> holder) {
		for (Field field : holder.getFields()) {
			if (Modifier.isStatic(field.getModifiers())) {
				try {
					keys.add((String) field.get(null));
				} catch (IllegalAccessException e) {
					throw new AssertionError(e);
				}
			}
		}
	}

	/** Reads a 1.8.9 {@code .lang} file: one {@code key=value} per line. */
	private static Map<String, String> load(final String language) throws IOException {
		Map<String, String> entries = new LinkedHashMap<>();
		try (InputStream stream = TranslationsTest.class.getResourceAsStream(LANG_DIRECTORY + language + ".lang")) {
			assertNotNull(stream, language + ".lang should exist");
			BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
			String line;
			while ((line = reader.readLine()) != null) {
				if (!line.isEmpty() && !line.startsWith("#")) {
					String[] parts = line.split("=", 2);
					assertEquals(2, parts.length, "every line should be key=value: " + line);
					assertNull(entries.put(parts[0], parts[1]), "duplicate key " + parts[0]);
				}
			}
		}
		return entries;
	}
}
