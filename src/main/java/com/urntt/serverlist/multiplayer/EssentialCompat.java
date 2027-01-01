package com.urntt.serverlist.multiplayer;

import com.urntt.serverlist.ServerListMod;
import java.lang.reflect.Method;
import java.util.Optional;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraftforge.fml.common.Loader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Detects Essential's own drag-and-drop on the server list. serverlist uses its own drag-and-drop exactly when
 * Essential's handler is missing, for example because the player turned Essential off.
 */
public final class EssentialCompat {
	private static final Logger LOGGER = LogManager.getLogger(ServerListMod.MOD_ID);
	private static final String ESSENTIAL_MOD_ID = "essential";
	/** Public method that Essential adds to the server list screen. */
	private static final String DRAG_HANDLER_GETTER = "essential$getDragHandlerOrNull";

	private static final ClassValue<Optional<Method>> GETTERS = new ClassValue<Optional<Method>>() {
		@Override
		protected Optional<Method> computeValue(final Class<?> type) {
			try {
				return Optional.of(type.getMethod(DRAG_HANDLER_GETTER));
			} catch (NoSuchMethodException e) {
				return Optional.empty();
			}
		}
	};

	private static boolean warned;

	private EssentialCompat() {
	}

	/** Whether Essential's drag-and-drop currently handles {@code screen}. */
	public static boolean handlesDrag(final GuiMultiplayer screen) {
		Optional<Method> getter = GETTERS.get(screen.getClass());
		if (!getter.isPresent()) {
			if (Loader.isModLoaded(ESSENTIAL_MOD_ID)) {
				warnOnce("Essential is installed but its drag handler could not be found; leaving drag-and-drop to Essential", null);
				return true;
			}
			return false;
		}

		try {
			return getter.get().invoke(screen) != null;
		} catch (ReflectiveOperationException | RuntimeException e) {
			warnOnce("Could not query Essential's drag handler; leaving drag-and-drop to Essential", e);
			return true;
		}
	}

	private static void warnOnce(final String message, final Throwable cause) {
		if (!warned) {
			warned = true;
			LOGGER.warn(message, cause);
		}
	}
}
