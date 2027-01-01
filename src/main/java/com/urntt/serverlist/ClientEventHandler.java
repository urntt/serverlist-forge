package com.urntt.serverlist;

import com.urntt.serverlist.automation.JoinActionRunner;
import com.urntt.serverlist.automation.ServerSession;
import com.urntt.serverlist.automation.SimulatedInput;
import com.urntt.serverlist.config.ServerListConfigScreen;
import com.urntt.serverlist.multiplayer.WorldSwitch;
import com.urntt.serverlist.pause.PauseMenuButton;
import com.urntt.serverlist.reconnect.DisconnectedScreenExt;
import com.urntt.serverlist.reconnect.ReconnectControls;
import com.urntt.serverlist.serverinfo.AddServerScreenExt;
import com.urntt.serverlist.serverinfo.ScrollArea;
import com.urntt.serverlist.serverinfo.ServerInfoScreenController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiScreenAddServer;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/**
 * Connects the mod's features to Forge's events. What Forge has no event for goes through the mixins.
 */
public final class ClientEventHandler {
	private final Minecraft minecraft = Minecraft.getMinecraft();
	/** The button on the pause menu that was shown last, or {@code null} if that had none. */
	private PauseMenuButton pauseMenuButton;

	@SubscribeEvent
	public void onClientTick(final TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END) {
			return;
		}
		ServerSession.tick(this.minecraft);
		if (this.minecraft.currentScreen instanceof DisconnectedScreenExt) {
			((DisconnectedScreenExt) this.minecraft.currentScreen).serverlist$tick();
		}
		while (ServerListKeyBindings.open().isPressed()) {
			WorldSwitch.openServerList(this.minecraft);
		}
		while (ServerListKeyBindings.openConfig().isPressed()) {
			this.minecraft.displayGuiScreen(new ServerListConfigScreen(this.minecraft.currentScreen));
		}
	}

	/** Runs before other mods and vanilla look at the key bindings, which the join actions can press. */
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void onClientTickStart(final TickEvent.ClientTickEvent event) {
		if (event.phase == TickEvent.Phase.START) {
			SimulatedInput.startTick(this.minecraft);
			JoinActionRunner.tick(this.minecraft);
		}
	}

	/** Runs after other mods have looked at the key bindings. */
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void onClientTickEnd(final TickEvent.ClientTickEvent event) {
		if (event.phase == TickEvent.Phase.END) {
			SimulatedInput.endTick();
		}
	}

	@SubscribeEvent
	public void onKeyInput(final InputEvent.KeyInputEvent event) {
		if (Keyboard.getEventKeyState()) {
			SimulatedInput.onKeyPress(Keyboard.getEventKey());
		}
	}

	@SubscribeEvent
	public void onMouseInput(final InputEvent.MouseInputEvent event) {
		if (Mouse.getEventButtonState()) {
			SimulatedInput.onMousePress(Mouse.getEventButton());
		}
	}

	/** Forge posts this every time a screen is shown or resized. */
	@SubscribeEvent
	public void onScreenInit(final GuiScreenEvent.InitGuiEvent.Post event) {
		if (this.minecraft.theWorld == null && (event.gui instanceof GuiMainMenu || event.gui instanceof GuiMultiplayer)) {
			ServerSession.clear();
		}
	}

	/** Runs after other mods have added their buttons. */
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void onScreenInitFinished(final GuiScreenEvent.InitGuiEvent.Post event) {
		if (event.gui instanceof GuiScreenAddServer) {
			ServerInfoScreenController.arrange((GuiScreenAddServer) event.gui, event.buttonList);
		} else if (event.gui instanceof GuiIngameMenu) {
			this.pauseMenuButton =
					ServerListMod.settings().pauseMenuButton() ? PauseMenuButton.addTo(event.buttonList) : null;
		}
	}

	/** Runs before other mods look at the button. */
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void onButtonPress(final GuiScreenEvent.ActionPerformedEvent.Pre event) {
		if (event.button instanceof ScrollArea) {
			event.button = ((ScrollArea) event.button).pressedButton();
		}
	}

	@SubscribeEvent
	public void onButtonPressed(final GuiScreenEvent.ActionPerformedEvent.Post event) {
		if (event.gui instanceof GuiScreenAddServer) {
			((AddServerScreenExt) event.gui).serverlist$state().buttonPressed(event.button);
		} else if (event.gui instanceof GuiIngameMenu && event.button == this.pauseMenuButton) {
			this.minecraft.displayGuiScreen(new GuiMultiplayer(event.gui));
		}
	}

	@SubscribeEvent
	public void onMouseInput(final GuiScreenEvent.MouseInputEvent.Pre event) {
		if (event.gui instanceof GuiScreenAddServer) {
			((AddServerScreenExt) event.gui).serverlist$state().scroll(Mouse.getEventDWheel());
		}
	}

	@SubscribeEvent
	public void onKeyboardInput(final GuiScreenEvent.KeyboardInputEvent.Pre event) {
		if (Keyboard.getEventKeyState() && Keyboard.getEventKey() == Keyboard.KEY_ESCAPE) {
			ReconnectControls.escapePressed(event.gui);
		}
	}
}
