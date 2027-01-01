package com.urntt.serverlist.ping;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;

/**
 * Keeps literal IP addresses from triggering reverse DNS lookups.
 *
 * <p>Vanilla resolves "1.2.3.4" with {@link InetAddress#getByName(String)}, which leaves the host name unset. The game's
 * network library then asks for the host name when it checks the address against the server block list, which performs
 * a blocking reverse DNS lookup. Giving the address the literal as its host name skips that lookup. Ping and connection
 * go to the same IP address as before.
 */
public final class LiteralAddresses {
	private LiteralAddresses() {
	}

	/**
	 * Returns {@code address} with its literal as host name if it was resolved from a literal, or {@code address} itself
	 * otherwise. Scoped IPv6 addresses are left unchanged, because rebuilding them would lose the scope.
	 */
	public static InetAddress withLiteralHostName(final InetAddress address) {
		// The text of an address starts with the host name, if it is known, and does not look it up.
		if (!address.toString().startsWith("/") || address instanceof Inet6Address && ((Inet6Address) address).getScopeId() != 0) {
			return address;
		}

		try {
			return InetAddress.getByAddress(address.getHostAddress(), address.getAddress());
		} catch (UnknownHostException e) {
			// Only thrown for an address of illegal length, which a resolved address cannot have.
			return address;
		}
	}

	/** Resolves {@code host} like {@link InetSocketAddress#InetSocketAddress(String, int)}. */
	public static InetSocketAddress resolve(final String host, final int port) {
		InetSocketAddress resolved = new InetSocketAddress(host, port);
		return resolved.isUnresolved() ? resolved : new InetSocketAddress(withLiteralHostName(resolved.getAddress()), port);
	}
}
