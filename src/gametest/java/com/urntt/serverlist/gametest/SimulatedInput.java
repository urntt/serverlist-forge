package com.urntt.serverlist.gametest;

import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/**
 * Simulated mouse and keyboard input. It puts events into LWJGL's own event buffers, so the game, Forge's events and
 * the mixins see them exactly like events of real devices, without depending on the focus of a window that no window
 * manager looks after under Xvfb.
 *
 * <p>LWJGL reads which keys and buttons are held from the devices before every frame. That overwrites what the tests
 * hold, so {@link #apply()} repeats it at the start of every tick, before screens handle their input.
 */
final class SimulatedInput {
	private static final int NO_BUTTON = -1;
	/** What LWJGL reports for one step of the mouse wheel. */
	private static final int WHEEL_STEP = 120;

	private final Set<Integer> heldKeys = new HashSet<>();
	private final Set<Integer> heldButtons = new HashSet<>();
	private int mouseX;
	private int mouseY;

	/** Moves the mouse, given in the scaled coordinates screens use, from the top left corner. */
	void moveMouse(final Minecraft client, final int scaledX, final int scaledY) {
		int factor = new ScaledResolution(client).getScaleFactor();
		this.mouseX = scaledX * factor;
		this.mouseY = client.displayHeight - 1 - scaledY * factor;
		// Screens ask for the current position when they are drawn, which this changes for the real mouse, too.
		Mouse.setCursorPosition(this.mouseX, this.mouseY);
		this.addMouseEvent(NO_BUTTON, false, 0);
	}

	void pressMouse(final int button) {
		this.heldButtons.add(button);
		this.addMouseEvent(button, true, 0);
	}

	void releaseMouse(final int button) {
		this.heldButtons.remove(button);
		this.addMouseEvent(button, false, 0);
		buffer(Mouse.class, "buttons").put(button, (byte) 0);
	}

	void scrollMouse(final boolean up) {
		this.addMouseEvent(NO_BUTTON, false, up ? WHEEL_STEP : -WHEEL_STEP);
	}

	void pressKey(final int keyCode, final char character) {
		this.heldKeys.add(keyCode);
		addKeyEvent(keyCode, true, false, character);
	}

	/** Reports the key again, like a keyboard does while the key is held. */
	void repeatKey(final int keyCode) {
		addKeyEvent(keyCode, true, true, '\0');
	}

	void releaseKey(final int keyCode) {
		this.heldKeys.remove(keyCode);
		addKeyEvent(keyCode, false, false, '\0');
		buffer(Keyboard.class, "keyDownBuffer").put(keyCode, (byte) 0);
	}

	/** Types a character without naming its key, as an input method does. */
	void type(final char character) {
		addKeyEvent(Keyboard.KEY_NONE, true, false, character);
	}

	/** Holds the keys and buttons that were pressed and not released yet for the current tick. */
	void apply() {
		for (int button : this.heldButtons) {
			buffer(Mouse.class, "buttons").put(button, (byte) 1);
		}
		for (int key : this.heldKeys) {
			buffer(Keyboard.class, "keyDownBuffer").put(key, (byte) 1);
		}
	}

	private void addMouseEvent(final int button, final boolean pressed, final int wheel) {
		ByteBuffer events = buffer(Mouse.class, "readBuffer");
		events.compact();
		events.put((byte) button).put((byte) (pressed ? 1 : 0)).putInt(this.mouseX).putInt(this.mouseY).putInt(wheel)
				.putLong(System.nanoTime());
		events.flip();
	}

	private static void addKeyEvent(final int keyCode, final boolean pressed, final boolean repeat, final char character) {
		ByteBuffer events = buffer(Keyboard.class, "readBuffer");
		events.compact();
		events.putInt(keyCode).put((byte) (pressed ? 1 : 0)).putInt(character).putLong(System.nanoTime())
				.put((byte) (repeat ? 1 : 0));
		events.flip();
	}

	private static ByteBuffer buffer(final Class<?> device, final String name) {
		try {
			Field field = device.getDeclaredField(name);
			field.setAccessible(true);
			return (ByteBuffer) field.get(null);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
