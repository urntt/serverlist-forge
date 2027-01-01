package com.urntt.serverlist.serverinfo;

import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.api.ServerInfoScreenContext;
import com.urntt.serverlist.api.ServerInfoScreenExtension;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraftforge.fml.common.event.FMLInterModComms;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The extensions of the server info screen, in the order of their mod ids.
 */
public final class ServerInfoExtensions {
	private static final Logger LOGGER = LogManager.getLogger(ServerListMod.MOD_ID);
	private static final List<Registration> REGISTRATIONS = new ArrayList<>();

	private static final class Registration {
		private final String modId;
		private final ServerInfoScreenExtension extension;

		private Registration(final String modId, final ServerInfoScreenExtension extension) {
			this.modId = modId;
			this.extension = extension;
		}

		private String modId() {
			return this.modId;
		}
	}

	private ServerInfoExtensions() {
	}

	/** Adds the extension of one mod. */
	public static void register(final String modId, final ServerInfoScreenExtension extension) {
		REGISTRATIONS.add(new Registration(modId, extension));
		REGISTRATIONS.sort(Comparator.comparing(Registration::modId));
	}

	/** Adds the extensions that other mods announced. */
	public static void receive(final List<FMLInterModComms.IMCMessage> messages) {
		for (FMLInterModComms.IMCMessage message : messages) {
			if (!message.key.equals(ServerInfoScreenExtension.MESSAGE_KEY) || !message.isStringMessage()) {
				LOGGER.warn("Mod {} sent an unknown message: {}", message.getSender(), message.key);
				continue;
			}
			try {
				Class<?> type = Class.forName(message.getStringValue());
				register(message.getSender(), type.asSubclass(ServerInfoScreenExtension.class).newInstance());
			} catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
				LOGGER.error("Could not load the server info screen extension of mod {}", message.getSender(), e);
			}
		}
	}

	/** Runs all extensions. One that fails does not keep the others from running. */
	static void initAll(final ServerInfoScreenContext context) {
		for (Registration registration : REGISTRATIONS) {
			try {
				registration.extension.init(context);
			} catch (RuntimeException e) {
				LOGGER.error("Server info screen extension of mod {} failed", registration.modId, e);
			}
		}
	}
}
