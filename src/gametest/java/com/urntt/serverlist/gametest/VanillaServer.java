package com.urntt.serverlist.gametest;

import static com.urntt.serverlist.gametest.ClientGameTestContext.LOGGER;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.multiplayer.ServerData;

/**
 * Mojang's own dedicated server for Minecraft 1.8.9 in a process of its own, without Forge. The build passes the path of
 * the jar that Loom downloads. Running it accepts Mojang's EULA (https://aka.ms/MinecraftEULA).
 */
final class VanillaServer implements AutoCloseable {
	static final String MESSAGE_OF_THE_DAY = "A vanilla server";
	private static final String JAR_PROPERTY = "serverlist.vanillaServerJar";
	private static final long STOP_SECONDS = 30;

	private final Path directory = Paths.get("vanilla-server").toAbsolutePath();
	private final int port = freePort();
	private final List<String> log = new CopyOnWriteArrayList<>();
	private Process process;

	private static int freePort() {
		try (ServerSocket socket = new ServerSocket(0)) {
			return socket.getLocalPort();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Starts the server, also again after {@link #stop()}. It accepts players once {@link #isReady()}. */
	void start() {
		this.log.clear();
		try {
			Files.createDirectories(this.directory);
			write(this.directory.resolve("eula.txt"), "eula=true");
			// Offline mode, because the development client has no account; a small flat world starts quickly.
			write(this.directory.resolve("server.properties"), "server-ip=127.0.0.1", "server-port=" + this.port, "online-mode=false",
					"level-type=FLAT", "generate-structures=false", "spawn-monsters=false", "view-distance=3",
					"motd=" + MESSAGE_OF_THE_DAY);
			String java = Paths.get(System.getProperty("java.home"), "bin", "java").toString();
			this.process = new ProcessBuilder(java, "-Xmx512M", "-jar", new File(System.getProperty(JAR_PROPERTY)).getAbsolutePath(), "nogui")
					.directory(this.directory.toFile()).redirectErrorStream(true).start();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		Process started = this.process;
		Thread reader = new Thread(() -> this.readLog(started), "Vanilla server log");
		reader.setDaemon(true);
		reader.start();
	}

	private static void write(final Path file, final String... lines) throws IOException {
		Files.write(file, Arrays.asList(lines), StandardCharsets.UTF_8);
	}

	private void readLog(final Process started) {
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(started.getInputStream(), StandardCharsets.UTF_8))) {
			String line;
			while ((line = reader.readLine()) != null) {
				this.log.add(line);
				LOGGER.info("Vanilla server: {}", line);
			}
		} catch (IOException e) {
			LOGGER.warn("Stopped reading the vanilla server's log", e);
		}
	}

	boolean isReady() {
		return this.hasLogged("Done (");
	}

	/** Whether the server has logged a line with this text since it started. */
	boolean hasLogged(final String text) {
		return this.log.stream().anyMatch(line -> line.contains(text));
	}

	/** How many lines with this text the server has logged since it started. */
	long countLogged(final String text) {
		return this.log.stream().filter(line -> line.contains(text)).count();
	}

	ServerData serverData(final String name) {
		return new ServerData(name, "127.0.0.1:" + this.port, false);
	}

	/** Enters a command into the server's console. */
	void command(final String command) {
		try {
			this.process.getOutputStream().write((command + "\n").getBytes(StandardCharsets.UTF_8));
			this.process.getOutputStream().flush();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Stops the server like its operator would, which disconnects the players, and waits until it has ended. */
	void stop() {
		this.command("stop");
		try {
			if (!this.process.waitFor(STOP_SECONDS, TimeUnit.SECONDS)) {
				throw new AssertionError("the vanilla server did not stop");
			}
		} catch (InterruptedException e) {
			throw new IllegalStateException(e);
		}
	}

	@Override
	public void close() {
		this.process.destroyForcibly();
	}
}
