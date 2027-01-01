package com.urntt.serverlist.gametest;

/**
 * One group of checks. Each group leaves the game outside of a world and does not depend on the others, so any of them
 * can run alone.
 */
interface ClientGameTest {
	void run();
}
