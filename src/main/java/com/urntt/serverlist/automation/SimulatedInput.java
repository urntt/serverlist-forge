package com.urntt.serverlist.automation;

import com.urntt.serverlist.config.Seconds;
import com.urntt.serverlist.mixin.GuiScreenAccessor;
import com.urntt.serverlist.mixin.KeyBindingAccessor;
import com.urntt.serverlist.mixin.MinecraftAccessor;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.common.FMLCommonHandler;

/**
 * Keys or a mouse button that the mod keeps pressed for the player.
 *
 * <p>In the world, they press the key bindings of vanilla and of other mods. In an open menu, they go to the menu's own
 * handling of keys. What vanilla does for a key without a key binding, such as the debug screen, is out of reach: it
 * reads that from LWJGL. Keys are pressed at the start of a tick and released at the end of one, so vanilla handles even
 * the shortest press, and the game's window need not be in the foreground.
 *
 * <p>Opening a screen releases the key bindings. Keys that are still held then are pressed again once the screen is
 * closed.
 */
public final class SimulatedInput {
	/** Vanilla ignores attacks for this many ticks after the player hit nothing. */
	private static final int MISS_TICKS = 10;
	private static final int UNTIL_RELEASED = -1;
	private static final char NO_CHARACTER = '\0';

	/** What is pressed now. */
	private static final List<SimulatedInput> PRESSED = new ArrayList<>();
	/** Whether the key event that mods see right now comes from this class and not from the player. */
	private static boolean sending;
	/** The pause menu that opened by itself because the window is in the background. */
	private static GuiScreen automaticPause;

	private final InputCombo combo;
	private long ticksLeft;
	/** The menu the keys were pressed in, or {@code null} for the world. */
	private GuiScreen screen;
	/** Whether the key bindings are pressed, which they are not while a screen is open. */
	private boolean bindingsPressed;

	private SimulatedInput(final InputCombo combo, final long ticks, final GuiScreen screen) {
		this.combo = combo;
		this.ticksLeft = ticks;
		this.screen = screen;
	}

	/**
	 * Whether {@code combo} can be pressed now. Keys also go to a menu the server opened, for example to close it with
	 * Escape. Mouse buttons would click wherever the cursor is, so they wait until the menu is closed. The player's own
	 * screens are left alone, but the pause menu that opened by itself is not one of them.
	 */
	static boolean canPress(final Minecraft minecraft, final EntityPlayerSP player, final InputCombo combo) {
		GuiScreen screen = minecraft.currentScreen;
		return screen == null || screen == automaticPause || !combo.isMouseButton() && isServerMenu(screen, player);
	}

	private static boolean isServerMenu(final GuiScreen screen, final EntityPlayerSP player) {
		return screen instanceof GuiContainer && ((GuiContainer) screen).inventorySlots == player.openContainer
				&& JoinActionRunner.hasServerMenu(player);
	}

	/**
	 * Closes the pause menu that opened by itself.
	 *
	 * @return whether the world is shown now, or a screen other than the pause menu was open before
	 */
	static boolean closeAutomaticPause(final Minecraft minecraft) {
		if (automaticPause == null || minecraft.currentScreen != automaticPause) {
			return true;
		}
		minecraft.displayGuiScreen(null);
		// Vanilla shows the death screen instead if the player has died meanwhile.
		return minecraft.currentScreen == null;
	}

	/**
	 * Presses {@code combo}.
	 *
	 * @param holdSeconds how long; 0 for the shortest possible press, a negative number until something releases it
	 */
	static SimulatedInput press(final Minecraft minecraft, final InputCombo combo, final double holdSeconds) {
		long ticks = holdSeconds < 0 ? UNTIL_RELEASED : Math.max(1, Seconds.toTicks(holdSeconds));
		SimulatedInput input = new SimulatedInput(combo, ticks, minecraft.currentScreen);
		PRESSED.add(input);
		if (input.screen == null) {
			input.pressInWorld(minecraft);
		} else {
			input.pressInMenu(minecraft);
		}
		return input;
	}

	private void pressInWorld(final Minecraft minecraft) {
		allowAttack(minecraft);
		this.holdBindings();
		for (int key : this.combo.keys()) {
			KeyBinding.onTick(key);
		}
		// Forge tells mods to look at their key bindings in this event. It is sent only once for all keys, because mods
		// that ask LWJGL for the key instead get to see the player's last one again.
		sending = true;
		try {
			if (this.combo.isMouseButton()) {
				FMLCommonHandler.instance().fireMouseInput();
			} else {
				FMLCommonHandler.instance().fireKeyInput();
			}
		} finally {
			sending = false;
		}
	}

	/** Like vanilla, this tells the menu about every key that goes down and about none that goes up. */
	private void pressInMenu(final Minecraft minecraft) {
		for (int key : this.combo.keys()) {
			if (minecraft.currentScreen != this.screen) {
				return;
			}
			try {
				((GuiScreenAccessor) this.screen).serverlist$keyTyped(NO_CHARACTER, key);
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
	}

	boolean isPressed() {
		return PRESSED.contains(this);
	}

	static void releaseAll() {
		for (SimulatedInput input : new ArrayList<>(PRESSED)) {
			input.release(input.combo.keys());
		}
	}

	private void release(final List<Integer> keys) {
		PRESSED.remove(this);
		if (this.bindingsPressed) {
			this.releaseBindings(keys);
		}
	}

	private void holdBindings() {
		this.bindingsPressed = true;
		for (int key : this.combo.keys()) {
			KeyBinding.setKeyBindState(key, true);
		}
	}

	private void releaseBindings(final List<Integer> keys) {
		this.bindingsPressed = false;
		List<Integer> lastFirst = new ArrayList<>(keys);
		Collections.reverse(lastFirst);
		for (int key : lastFirst) {
			KeyBinding.setKeyBindState(key, false);
		}
	}

	/** Called at the start of every client tick, before vanilla handles the key bindings. */
	public static void startTick(final Minecraft minecraft) {
		if (PRESSED.isEmpty()) {
			return;
		}
		boolean worldShown = minecraft.thePlayer != null && minecraft.currentScreen == null;
		for (SimulatedInput input : PRESSED) {
			if (worldShown) {
				input.screen = null;
				input.holdBindings();
			} else if (input.bindingsPressed) {
				// Vanilla only does this itself if the window was in the foreground when the screen opened.
				input.releaseBindings(input.combo.keys());
			}
		}
		if (worldShown) {
			allowAttack(minecraft);
		}
	}

	/**
	 * After a screen was closed and when a click grabs the cursor, vanilla ignores attacks until the button is released,
	 * because the player may not have meant to attack. That does not apply here.
	 */
	private static void allowAttack(final Minecraft minecraft) {
		MinecraftAccessor accessor = (MinecraftAccessor) minecraft;
		if (accessor.serverlist$missTicks() > MISS_TICKS) {
			accessor.serverlist$setMissTicks(0);
		}
	}

	/** Called at the end of every client tick, after all key bindings have been handled. */
	public static void endTick() {
		for (SimulatedInput input : new ArrayList<>(PRESSED)) {
			input.forgetUnhandledPresses();
			if (input.ticksLeft != UNTIL_RELEASED && --input.ticksLeft <= 0) {
				input.release(input.combo.keys());
			}
		}
	}

	/**
	 * Vanilla looks at a few key bindings, such as the one for the camera's perspective, only while the player presses a
	 * key. Without this, they would react to the player's next key.
	 */
	private void forgetUnhandledPresses() {
		for (int key : this.combo.keys()) {
			KeyBinding binding = KeyBindingAccessor.serverlist$byKey().lookup(key);
			if (this.bindingsPressed && binding != null) {
				((KeyBindingAccessor) binding).serverlist$setPresses(0);
			}
		}
	}

	/** Called after the player pressed a mouse button in the world. */
	public static void onMousePress(final int button) {
		onKeyPress(KeyNames.mouseButton(button));
	}

	/** Called after the player pressed a key in the world. Pressing a held key takes it over from the mod. */
	public static void onKeyPress(final int key) {
		if (sending) {
			return;
		}
		for (SimulatedInput input : new ArrayList<>(PRESSED)) {
			if (input.combo.key() == key) {
				input.release(input.combo.modifiers());
			}
		}
	}

	/** Whether one of these keys is pressed, as far as the open screen or the world is concerned. */
	public static boolean isAnyPressed(final int... keys) {
		GuiScreen current = Minecraft.getMinecraft().currentScreen;
		for (SimulatedInput input : PRESSED) {
			for (int key : keys) {
				if (input.screen == current && input.combo.keys().contains(key)) {
					return true;
				}
			}
		}
		return false;
	}

	/** Whether anything is pressed. The pause menu that opens by itself would release it, so it has to wait. */
	public static boolean isActive() {
		return !PRESSED.isEmpty();
	}

	/** Called when vanilla opened the pause menu because the window is in the background. */
	public static void pausedInBackground(final GuiScreen pauseMenu) {
		automaticPause = pauseMenu;
	}
}
