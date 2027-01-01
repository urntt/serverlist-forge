package com.urntt.serverlist.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.entity.player.PlayerCapabilities;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.EnumConnectionState;
import net.minecraft.network.EnumPacketDirection;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.ServerStatusResponse;
import net.minecraft.network.handshake.client.C00Handshake;
import net.minecraft.network.login.client.C00PacketLoginStart;
import net.minecraft.network.login.server.S00PacketDisconnect;
import net.minecraft.network.login.server.S02PacketLoginSuccess;
import net.minecraft.network.play.client.C01PacketChatMessage;
import net.minecraft.network.play.client.C08PacketPlayerBlockPlacement;
import net.minecraft.network.play.client.C09PacketHeldItemChange;
import net.minecraft.network.play.client.C0EPacketClickWindow;
import net.minecraft.network.play.server.S00PacketKeepAlive;
import net.minecraft.network.play.server.S01PacketJoinGame;
import net.minecraft.network.play.server.S07PacketRespawn;
import net.minecraft.network.play.server.S08PacketPlayerPosLook;
import net.minecraft.network.play.server.S2DPacketOpenWindow;
import net.minecraft.network.play.server.S2EPacketCloseWindow;
import net.minecraft.network.play.server.S2FPacketSetSlot;
import net.minecraft.network.play.server.S39PacketPlayerAbilities;
import net.minecraft.network.play.server.S40PacketDisconnect;
import net.minecraft.network.status.client.C00PacketServerQuery;
import net.minecraft.network.status.client.C01PacketPing;
import net.minecraft.network.status.server.S00PacketServerInfo;
import net.minecraft.network.status.server.S01PacketPong;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MessageDeserializer;
import net.minecraft.util.MessageDeserializer2;
import net.minecraft.util.MessageSerializer;
import net.minecraft.util.MessageSerializer2;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;

/**
 * A small 1.8.9 server in offline mode on a local port, which answers pings, lets one player at a time fly in an empty
 * world, and does what a test asks for. It speaks the protocol through the game's own packet classes. It can do things
 * that {@link VanillaServer} cannot, for example open a menu or move the player like a proxy.
 */
final class TestServer implements AutoCloseable {
	static final int PROTOCOL_VERSION = 47;
	/** The dimension of the world the player is in after {@link #moveToAnotherServer()}. */
	static final int OTHER_DIMENSION = -1;
	private static final int MENU_ID = 1;
	private static final int MENU_SLOTS = 27;
	/** The first hotbar slot in the packets about the player's inventory. */
	private static final int FIRST_HOTBAR_SLOT = 36;
	private static final int KEEP_ALIVE_SECONDS = 5;

	private final NioEventLoopGroup threads = new NioEventLoopGroup(1);
	private final InetAddress address = InetAddress.getLoopbackAddress();
	/** What the player sent since {@link #clearReceived()}. */
	private final List<String> received = new CopyOnWriteArrayList<>();
	private final AtomicInteger logins = new AtomicInteger();
	private int port;
	private Channel listener;
	/** The player's connection, or the last one's. */
	private volatile Channel player;
	private volatile String loginRefusal;

	TestServer() {
		this.start();
	}

	/** Starts to accept connections, on the same port as before. */
	void start() {
		this.listener = new ServerBootstrap().group(this.threads).channel(NioServerSocketChannel.class)
				.childHandler(new ChannelInitializer<Channel>() {
					@Override
					protected void initChannel(final Channel channel) {
						channel.pipeline()
								.addLast("splitter", new MessageDeserializer2())
								.addLast("decoder", new MessageDeserializer(EnumPacketDirection.SERVERBOUND))
								.addLast("prepender", new MessageSerializer2())
								.addLast("encoder", new MessageSerializer(EnumPacketDirection.CLIENTBOUND))
								.addLast("handler", new ConnectionHandler());
					}
				})
				.bind(this.address, this.port).syncUninterruptibly().channel();
		this.port = ((InetSocketAddress) this.listener.localAddress()).getPort();
	}

	/** Refuses new connections from now on, as if the server were not running. */
	void stopListening() {
		this.listener.close().syncUninterruptibly();
	}

	@Override
	public void close() {
		this.stopListening();
		this.threads.shutdownGracefully(0, 1, TimeUnit.SECONDS);
	}

	String serverIp() {
		return this.address.getHostAddress() + ":" + this.port;
	}

	ServerData serverData(final String name) {
		return new ServerData(name, this.serverIp(), false);
	}

	/** How many players logged in so far. */
	int logins() {
		return this.logins.get();
	}

	/** Whether the player who logged in last is still connected. */
	boolean isPlayerConnected() {
		Channel channel = this.player;
		return channel != null && channel.isOpen();
	}

	/** What the player sent, in order: {@code chat <text>}, {@code hold <slot>}, {@code use <item>} and {@code click <slot>}. */
	List<String> received() {
		return new ArrayList<>(this.received);
	}

	void clearReceived() {
		this.received.clear();
	}

	/** Answers every further login with {@code reason}, or accepts them again if it is {@code null}. */
	void refuseLogins(final String reason) {
		this.loginRefusal = reason;
	}

	/**
	 * Disconnects the player and says why. The client closes the connection when it has read the reason. If the server
	 * closed it first, it would reset the connection whenever the client has just sent something, and the reason could
	 * get lost.
	 */
	void kick(final String reason) {
		this.player.writeAndFlush(new S40PacketDisconnect(new ChatComponentText(reason)));
	}

	/** Puts an item into the player's hotbar, whose slots are counted from 1. */
	void giveHotbarItem(final int slot, final Item item) {
		this.player.writeAndFlush(new S2FPacketSetSlot(0, FIRST_HOTBAR_SLOT + slot - 1, new ItemStack(item)));
	}

	void openEmptyMenu() {
		this.player.writeAndFlush(new S2DPacketOpenWindow(MENU_ID, "minecraft:container", new ChatComponentText("Servers"), MENU_SLOTS));
	}

	/** Puts an item into the open menu, whose slots are counted from 1. */
	void fillMenuSlot(final int slot) {
		this.player.writeAndFlush(new S2FPacketSetSlot(MENU_ID, slot - 1, new ItemStack(Items.nether_star)));
	}

	void closeMenu() {
		this.player.writeAndFlush(new S2EPacketCloseWindow(MENU_ID));
	}

	/** What a proxy does to move the player to another of its servers: the client gets a new world, in the Nether. */
	void moveToAnotherServer() {
		this.player.write(new S07PacketRespawn(OTHER_DIMENSION, EnumDifficulty.PEACEFUL, WorldType.FLAT, WorldSettings.GameType.SURVIVAL));
		sendPlayer(this.player);
	}

	private static void sendPlayer(final Channel channel) {
		PlayerCapabilities flying = new PlayerCapabilities();
		flying.allowFlying = true;
		flying.isFlying = true;
		channel.write(new S39PacketPlayerAbilities(flying));
		channel.writeAndFlush(new S08PacketPlayerPosLook(0.5, 80, 0.5, 0, 0, EnumSet.noneOf(S08PacketPlayerPosLook.EnumFlags.class)));
	}

	/** One connection: a ping or a player. */
	private final class ConnectionHandler extends SimpleChannelInboundHandler<Packet<?>> {
		private ConnectionHandler() {
			// The type of the packets is generic, so it has to be given.
			super(erased());
		}

		@Override
		public void channelActive(final ChannelHandlerContext context) {
			setState(context, EnumConnectionState.HANDSHAKING);
		}

		@Override
		protected void channelRead0(final ChannelHandlerContext context, final Packet<?> packet) {
			if (packet instanceof C00Handshake) {
				setState(context, ((C00Handshake) packet).getRequestedState());
			} else if (packet instanceof C00PacketServerQuery) {
				context.writeAndFlush(new S00PacketServerInfo(status()));
			} else if (packet instanceof C01PacketPing) {
				context.writeAndFlush(new S01PacketPong(((C01PacketPing) packet).getClientTime()));
			} else if (packet instanceof C00PacketLoginStart) {
				this.logIn(context, ((C00PacketLoginStart) packet).getProfile().getName());
			} else if (packet instanceof C01PacketChatMessage) {
				TestServer.this.received.add("chat " + ((C01PacketChatMessage) packet).getMessage());
			} else if (packet instanceof C09PacketHeldItemChange) {
				TestServer.this.received.add("hold " + (((C09PacketHeldItemChange) packet).getSlotId() + 1));
			} else if (packet instanceof C08PacketPlayerBlockPlacement) {
				ItemStack stack = ((C08PacketPlayerBlockPlacement) packet).getStack();
				TestServer.this.received.add("use " + (stack == null ? "nothing" : stack.getItem().getRegistryName()));
			} else if (packet instanceof C0EPacketClickWindow) {
				C0EPacketClickWindow click = (C0EPacketClickWindow) packet;
				TestServer.this.received.add("click " + (click.getSlotId() + 1) + " in menu " + click.getWindowId() + ", button "
						+ click.getUsedButton() + ", mode " + click.getMode());
			}
		}

		private void logIn(final ChannelHandlerContext context, final String name) {
			String refusal = TestServer.this.loginRefusal;
			if (refusal != null) {
				context.writeAndFlush(new S00PacketDisconnect(new ChatComponentText(refusal)));
				return;
			}
			UUID id = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
			context.writeAndFlush(new S02PacketLoginSuccess(new GameProfile(id, name)));
			setState(context, EnumConnectionState.PLAY);
			Channel channel = context.channel();
			TestServer.this.player = channel;
			TestServer.this.logins.incrementAndGet();
			channel.write(new S01PacketJoinGame(1, WorldSettings.GameType.SURVIVAL, false, 0, EnumDifficulty.PEACEFUL, 20,
					WorldType.FLAT, false));
			sendPlayer(channel);
			context.executor().scheduleAtFixedRate(() -> channel.writeAndFlush(new S00PacketKeepAlive(1)), KEEP_ALIVE_SECONDS,
					KEEP_ALIVE_SECONDS, TimeUnit.SECONDS);
		}

		@Override
		public void exceptionCaught(final ChannelHandlerContext context, final Throwable cause) {
			ClientGameTestContext.LOGGER.info("The test server closes a connection: {}", cause.toString());
			context.close();
		}
	}

	private static void setState(final ChannelHandlerContext context, final EnumConnectionState state) {
		context.channel().attr(NetworkManager.attrKeyConnectionState).set(state);
	}

	private static ServerStatusResponse status() {
		ServerStatusResponse status = new ServerStatusResponse();
		status.setServerDescription(new ChatComponentText("A test server"));
		ServerStatusResponse.PlayerCountData players = new ServerStatusResponse.PlayerCountData(20, 3);
		players.setPlayers(Collections.<GameProfile>emptyList().toArray(new GameProfile[0]));
		status.setPlayerCountData(players);
		status.setProtocolVersionInfo(new ServerStatusResponse.MinecraftProtocolVersionIdentifier("1.8.9", PROTOCOL_VERSION));
		return status;
	}

	@SuppressWarnings("unchecked")
	private static Class<Packet<?>> erased() {
		return (Class<Packet<?>>) (Class<?>) Packet.class;
	}
}
