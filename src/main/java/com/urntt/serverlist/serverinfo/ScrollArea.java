package com.urntt.serverlist.serverinfo;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.MathHelper;
import org.lwjgl.opengl.GL11;

/**
 * Shows the rows of the Add/Edit Server screen's option area in a part of the screen that is too small for all of them.
 *
 * <p>1.8.9 has no widget for that. This one takes the place of its buttons in the screen's button list. When the player
 * presses one of them, {@link com.urntt.serverlist.ClientEventHandler} puts that button into Forge's event, so vanilla
 * and other mods see the press as if the button were on the screen itself.
 */
public final class ScrollArea extends GuiButton {
	/** An id that no other button of the screen should have. */
	private static final int BUTTON_ID = 0x5E0F;
	private static final int SCROLL_BAR_WIDTH = 6;
	/** Gap between the rows and the scroll bar. */
	private static final int SCROLL_BAR_SPACING = 4;
	private static final int MIN_SCROLL_BAR_HEIGHT = 8;
	/** Distance the area scrolls per step of the mouse wheel. */
	private static final int WHEEL_STEP = 12;
	/** Colors of vanilla's scroll bars. */
	private static final int TRACK_COLOR = 0xFF000000;
	private static final int BAR_SHADOW_COLOR = 0xFF808080;
	private static final int BAR_COLOR = 0xFFC0C0C0;
	/** A mouse position that is not over any button. */
	private static final int OUTSIDE = -10000;

	private final List<GuiButton> buttons = new ArrayList<>();
	private final int contentHeight;
	private int scrolled;
	/** What the player pressed last: one of the buttons, or this area for its scroll bar. */
	private GuiButton pressed = this;
	private boolean draggingBar;
	private int lastMouseY;

	/**
	 * @param rows the rows, already placed as if there were enough space for all of them
	 * @param top  top edge of the area and of its first row
	 */
	ScrollArea(final List<ServerInfoRow> rows, final int centerX, final int top, final int height) {
		super(BUTTON_ID, 0, top, 0, height, "");
		int bottom = top;
		for (ServerInfoRow row : rows) {
			this.buttons.addAll(row.buttons());
			bottom = Math.max(bottom, row.buttons().get(0).yPosition + row.height());
		}
		this.contentHeight = bottom - top;
		int halfWidth = this.buttons.stream()
				.mapToInt(button -> Math.max(centerX - button.xPosition, button.xPosition + button.width - centerX))
				.max().orElse(0);
		this.xPosition = centerX - halfWidth;
		this.width = 2 * halfWidth + SCROLL_BAR_SPACING + SCROLL_BAR_WIDTH;
	}

	/** The button that the last press reached; this area itself if the player pressed its scroll bar. */
	public GuiButton pressedButton() {
		return this.pressed;
	}

	/** The buttons in this area, from top to bottom, including those scrolled out of sight. */
	public List<GuiButton> buttons() {
		return this.buttons;
	}

	/** Moves the content up by {@code distance}, or down if it is negative, as far as there is content. */
	public void scrollBy(final int distance) {
		int target = MathHelper.clamp_int(this.scrolled + distance, 0, this.maxScroll());
		for (GuiButton button : this.buttons) {
			button.yPosition -= target - this.scrolled;
		}
		this.scrolled = target;
	}

	/** Handles a movement of the mouse wheel; {@code wheel} is positive when the player scrolls up. */
	void scrollByWheel(final int wheel) {
		if (this.hovered) {
			this.scrollBy(-Integer.signum(wheel) * WHEEL_STEP);
		}
	}

	@Override
	public void drawButton(final Minecraft minecraft, final int mouseX, final int mouseY) {
		if (this.draggingBar) {
			int track = this.height - this.barHeight();
			this.scrollBy((mouseY - this.lastMouseY) * this.maxScroll() / Math.max(1, track));
			this.lastMouseY = mouseY;
		}
		this.hovered = this.contains(mouseX, mouseY);

		// Scissors count in real pixels from the bottom left corner of the window.
		int scale = new ScaledResolution(minecraft).getScaleFactor();
		GL11.glEnable(GL11.GL_SCISSOR_TEST);
		GL11.glScissor(this.xPosition * scale, minecraft.displayHeight - (this.yPosition + this.height) * scale, this.width * scale,
				this.height * scale);
		for (GuiButton button : this.buttons) {
			button.drawButton(minecraft, this.hovered ? mouseX : OUTSIDE, this.hovered ? mouseY : OUTSIDE);
		}
		GL11.glDisable(GL11.GL_SCISSOR_TEST);

		int left = this.barX();
		int right = left + SCROLL_BAR_WIDTH;
		int barTop = this.yPosition + this.scrolled * (this.height - this.barHeight()) / Math.max(1, this.maxScroll());
		int barBottom = barTop + this.barHeight();
		drawRect(left, this.yPosition, right, this.yPosition + this.height, TRACK_COLOR);
		drawRect(left, barTop, right, barBottom, BAR_SHADOW_COLOR);
		drawRect(left, barTop, right - 1, barBottom - 1, BAR_COLOR);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
	}

	@Override
	public boolean mousePressed(final Minecraft minecraft, final int mouseX, final int mouseY) {
		if (!this.contains(mouseX, mouseY)) {
			return false;
		}
		if (mouseX >= this.barX()) {
			this.pressed = this;
			this.draggingBar = true;
			this.lastMouseY = mouseY;
			return true;
		}
		for (GuiButton button : this.buttons) {
			if (button.mousePressed(minecraft, mouseX, mouseY)) {
				this.pressed = button;
				return true;
			}
		}
		return false;
	}

	@Override
	public void mouseReleased(final int mouseX, final int mouseY) {
		this.draggingBar = false;
	}

	/** Vanilla's scroll bars make no sound. The buttons play their own. */
	@Override
	public void playPressSound(final SoundHandler soundHandler) {
	}

	private boolean contains(final int mouseX, final int mouseY) {
		return mouseX >= this.xPosition && mouseX < this.xPosition + this.width
				&& mouseY >= this.yPosition && mouseY < this.yPosition + this.height;
	}

	private int maxScroll() {
		return Math.max(0, this.contentHeight - this.height);
	}

	private int barX() {
		return this.xPosition + this.width - SCROLL_BAR_WIDTH;
	}

	private int barHeight() {
		return Math.max(MIN_SCROLL_BAR_HEIGHT, this.height * this.height / this.contentHeight);
	}
}
