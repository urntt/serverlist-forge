package com.urntt.serverlist.gametest;

import static com.urntt.serverlist.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.serverlist.gametest.ClientGameTestContext.check;

import com.urntt.serverlist.compat.OneConfigBridge;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraftforge.fml.common.Loader;

/**
 * Runs the groups of checks. The test client runs without OneConfig by default and with it when Gradle is given
 * {@code -PoneConfigRuntime=true}. {@code -PgameTests=search,reconnect} runs only the named groups.
 */
final class ServerListClientGameTest {
	/** Names the groups to run, separated by commas; all groups run without it. */
	private static final String GROUPS_PROPERTY = "serverlist.gametests";
	private static final Map<String, Function<ClientGameTestContext, ClientGameTest>> GROUPS = new LinkedHashMap<>();

	static {
		// The configuration comes first, because it checks the defaults of a fresh installation.
		GROUPS.put("config", ConfigGameTest::new);
		GROUPS.put("serverList", ServerListGameTest::new);
		GROUPS.put("search", ServerSearchGameTest::new);
		GROUPS.put("serverInfo", ServerInfoScreenGameTest::new);
		GROUPS.put("multiplayer", MultiplayerGameTest::new);
		GROUPS.put("reconnect", ReconnectGameTest::new);
		GROUPS.put("joinActions", JoinActionsGameTest::new);
		GROUPS.put("joinInputs", JoinInputsGameTest::new);
		GROUPS.put("vanillaServer", VanillaServerGameTest::new);
	}

	private final ClientGameTestContext context;

	ServerListClientGameTest(final ClientGameTestContext context) {
		this.context = context;
	}

	void run() {
		// Xvfb windows may never get focus; keep the game from pausing itself.
		this.context.runOnClient(client -> client.gameSettings.pauseOnLostFocus = false);
		LOGGER.info("OneConfig installed: {}", Loader.isModLoaded(OneConfigBridge.MOD_ID));

		String selection = System.getProperty(GROUPS_PROPERTY, "");
		List<String> selected = selection.isEmpty() ? null : Arrays.asList(selection.split(","));
		check(selected == null || GROUPS.keySet().containsAll(selected), "unknown groups in " + selected + ", known: " + GROUPS.keySet());
		GROUPS.forEach((name, group) -> {
			if (selected == null || selected.contains(name)) {
				LOGGER.info("Running the checks of group {}", name);
				group.apply(this.context).run();
				LOGGER.info("Passed the checks of group {}", name);
			}
		});
	}
}
