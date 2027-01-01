package com.urntt.serverlist.automation;

import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.config.Seconds;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.gui.GuiDownloadTerrain;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Runs a server's join actions, one after another, once per {@link ServerSession}.
 *
 * <p>A proxy that moves the player to another of its servers makes the client join again within the same session. That
 * does not start the actions again, but actions that are still running go on there, because a join action may be what
 * caused the move.
 *
 * <p>Once the world is shown, each action first waits until it can run: until the item is in the hotbar, or the menu is
 * open and has an item in the slot. It then waits for its own delay. If an action cannot run within {@link
 * #WAIT_LIMIT_TICKS}, it and the actions after it are skipped, because they usually build on each other.
 *
 * <p>An action that holds a key for some time finishes when the time is over. If it holds the key without a limit, the
 * next action follows at once, and the key stays pressed until the session ends.
 *
 * <p>What an action sends is never logged or shown, because it can be a password.
 */
public final class JoinActionRunner {
	private static final int WAIT_LIMIT_SECONDS = 10;
	/** How long an action may wait until it can run. */
	public static final int WAIT_LIMIT_TICKS = WAIT_LIMIT_SECONDS * Seconds.TICKS_PER_SECOND;
	private static final Logger LOGGER = LogManager.getLogger(ServerListMod.MOD_ID);

	/** The last session that was joined, whose actions therefore started already. */
	private static ServerSession joined;
	private static JoinActionRunner running;

	private final List<JoinAction> actions;
	private int index;
	/** Ticks for which the current action could not run yet. */
	private int waitedTicks;
	/** Ticks for which the current action could run without interruption. */
	private int readyTicks;
	/** The keys that the previous action still holds, which the current action waits for, or {@code null}. */
	private SimulatedInput holding;

	private JoinActionRunner(final List<JoinAction> actions) {
		this.actions = actions;
	}

	/** Called at the start of every client tick, because vanilla handles key presses in the middle of one. */
	public static void tick(final Minecraft minecraft) {
		ServerSession session = ServerSession.current();
		boolean inWorld = minecraft.theWorld != null && minecraft.thePlayer != null;
		if (inWorld && session != null && session != joined) {
			start(session);
		}
		if (joined == null || joined != session || !ServerListMod.settings().joinActions()
				|| minecraft.currentScreen instanceof GuiDisconnected) {
			running = null;
			SimulatedInput.releaseAll();
			return;
		}
		if (running == null) {
			return;
		}
		// No world is shown while it loads, also when a proxy moves the player to another server. That time does not count
		// as waiting, however long it takes, and the action's delay starts again afterwards.
		if (!inWorld || minecraft.currentScreen instanceof GuiDownloadTerrain) {
			running.readyTicks = 0;
		} else if (running.advance(minecraft, minecraft.thePlayer)) {
			running = null;
		}
	}

	private static void start(final ServerSession session) {
		joined = session;
		running = null;
		ServerAutomation automation = ServerAutomation.of(session.server());
		if (!ServerListMod.settings().joinActions() || automation.actions().isEmpty()
				|| automation.trigger() == JoinTrigger.AFTER_RECONNECT && !session.automatic()) {
			return;
		}
		LOGGER.info("Running {} join actions", automation.actions().size());
		running = new JoinActionRunner(automation.actions());
	}

	/** Runs one tick of the current action and returns whether all actions are finished. */
	private boolean advance(final Minecraft minecraft, final EntityPlayerSP player) {
		if (this.holding != null && this.holding.isPressed()) {
			return false;
		}
		this.holding = null;

		JoinAction action = this.actions.get(this.index);
		if (!canRun(minecraft, player, action)) {
			this.readyTicks = 0;
			if (++this.waitedTicks < WAIT_LIMIT_TICKS) {
				return false;
			}
			minecraft.ingameGUI.getChatGUI().printChatMessage(new ChatComponentTranslation(AutomationKeys.TIMED_OUT,
					this.index + 1, new ChatComponentTranslation(action.type().labelKey()), WAIT_LIMIT_SECONDS));
			return true;
		}
		if (this.readyTicks++ < Seconds.toTicks(action.delaySeconds())) {
			return false;
		}
		if (action.type() == JoinAction.Type.PRESS_INPUT && !SimulatedInput.closeAutomaticPause(minecraft)) {
			return false;
		}
		this.run(minecraft, player, action);
		this.readyTicks = 0;
		this.waitedTicks = 0;
		return ++this.index == this.actions.size();
	}

	/**
	 * Whether {@code action} can run now. For most actions, this looks at the open menu instead of the open screen, because
	 * the pause menu opens by itself while the game's window is in the background.
	 */
	private static boolean canRun(final Minecraft minecraft, final EntityPlayerSP player, final JoinAction action) {
		switch (action.type()) {
			case USE_HOTBAR_ITEM:
				return !hasServerMenu(player) && player.inventory.getStackInSlot(action.slotIndex()) != null;
			case CLICK_MENU_SLOT:
				return hasServerMenu(player) && hasMenuItem(player, action.slotIndex());
			case PRESS_INPUT:
				return SimulatedInput.canPress(minecraft, player, action.input());
			case SEND_TEXT:
			default:
				return true;
		}
	}

	/** Whether a menu from the server is open. The creative inventory is a menu of its own, but with the inventory's number. */
	static boolean hasServerMenu(final EntityPlayerSP player) {
		return player.openContainer.windowId != player.inventoryContainer.windowId;
	}

	/** Whether the open menu itself, not the player's inventory below it, has an item in the slot. */
	private static boolean hasMenuItem(final EntityPlayerSP player, final int slotIndex) {
		Container menu = player.openContainer;
		if (slotIndex >= menu.inventorySlots.size()) {
			return false;
		}
		Slot slot = menu.getSlot(slotIndex);
		return slot.inventory != player.inventory && slot.getHasStack();
	}

	private void run(final Minecraft minecraft, final EntityPlayerSP player, final JoinAction action) {
		switch (action.type()) {
			case USE_HOTBAR_ITEM:
				player.inventory.currentItem = action.slotIndex();
				useHeldItem(minecraft, player);
				break;
			case CLICK_MENU_SLOT:
				minecraft.playerController.windowClick(player.openContainer.windowId, action.slotIndex(), action.click().button(),
						action.click().mode(), player);
				break;
			case PRESS_INPUT:
				SimulatedInput input = SimulatedInput.press(minecraft, action.input(), action.holdSeconds());
				this.holding = action.holdSeconds() < 0 ? null : input;
				break;
			case SEND_TEXT:
			default:
				// Like the chat screen, which gives commands to other mods on the client first.
				if (!action.isCommand() || ClientCommandHandler.instance.executeCommand(player, action.value()) == 0) {
					player.sendChatMessage(action.value());
				}
				break;
		}
	}

	/** What vanilla does for a right-click into the air. */
	private static void useHeldItem(final Minecraft minecraft, final EntityPlayerSP player) {
		ItemStack stack = player.inventory.getCurrentItem();
		boolean allowed = !ForgeEventFactory.onPlayerInteract(
				player, PlayerInteractEvent.Action.RIGHT_CLICK_AIR, minecraft.theWorld, null, null, null).isCanceled();
		if (allowed && stack != null && minecraft.playerController.sendUseItem(player, minecraft.theWorld, stack)) {
			minecraft.entityRenderer.itemRenderer.resetEquippedProgress2();
		}
	}
}
