package com.urntt.serverlist.gametest;

/**
 * Stands in for the drag-and-drop handler that Essential adds to the server list screen (see the test's {@code
 * GuiMultiplayerMixin}).
 */
public final class FakeEssential {
	/** What Essential's getter returns: a handler, or {@code null} while Essential is turned off. */
	public static volatile Object dragHandler;

	private FakeEssential() {
	}
}
