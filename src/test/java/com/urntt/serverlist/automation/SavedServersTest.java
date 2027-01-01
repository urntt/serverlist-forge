package com.urntt.serverlist.automation;

import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Arrays;
import java.util.Collections;
import net.minecraft.client.multiplayer.ServerData;
import org.junit.jupiter.api.Test;

/**
 * Checks which saved server a connection belongs to.
 */
class SavedServersTest {
	private final ServerData first = new ServerData("First", "play.example.com", false);
	private final ServerData second = new ServerData("Second", "play.example.com", false);
	private final ServerData other = new ServerData("Other", "[::1]:25566", false);

	private ServerData resolve(final ServerData server) {
		return SavedServers.resolve(server, Arrays.asList(this.first, this.second, this.other));
	}

	@Test
	void findsTheSavedServerWithTheSameAddress() {
		assertSame(this.first, this.resolve(new ServerData("Minecraft Server", " Play.Example.com ", false)));
		assertSame(this.first, this.resolve(new ServerData("Command Line", "play.example.com:25565", false)));
		assertSame(this.other, this.resolve(new ServerData("Minecraft Server", "[::1]:25566", false)));
	}

	@Test
	void keepsAServerFromTheList() {
		ServerData joined = new ServerData("Second", "play.example.com", false);
		assertSame(joined, this.resolve(joined));
	}

	@Test
	void keepsAnUnknownServer() {
		ServerData otherPort = new ServerData("Minecraft Server", "play.example.com:25566", false);
		assertSame(otherPort, this.resolve(otherPort));
		assertSame(this.first, SavedServers.resolve(this.first, Collections.<ServerData>emptyList()));
	}
}
