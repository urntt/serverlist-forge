package com.urntt.serverlist.multiplayer;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.client.multiplayer.ServerData;
import org.junit.jupiter.api.Test;

/**
 * Checks which servers a search finds.
 */
class ServerFilterTest {
	private final ServerData server = new ServerData("Survival 生存", "play.example.com:25566", false);

	private boolean matches(final String query) {
		return ServerFilter.matches(this.server, query, true);
	}

	@Test
	void findsPartsOfNameAndAddressIgnoringCase() {
		assertTrue(this.matches("surv"));
		assertTrue(this.matches("生存"));
		assertTrue(this.matches("EXAMPLE"));
		assertTrue(this.matches("25566"));
		assertTrue(this.matches("  val  "));
		assertFalse(this.matches("creative"));
	}

	@Test
	void addressIsOnlySearchedWhenAllowed() {
		assertFalse(ServerFilter.matches(this.server, "example", false));
		assertTrue(ServerFilter.matches(this.server, "survival", false));
	}

	@Test
	void blankQueriesFilterNothing() {
		assertTrue(this.matches(" \u3000"));
		assertFalse(ServerFilter.isActive(" \u3000"));
		assertTrue(ServerFilter.isActive("a"));
	}

	@Test
	void serversWithoutNameOrAddressAreSkipped() {
		assertFalse(ServerFilter.matches(new ServerData(null, null, false), "a", true));
	}
}
