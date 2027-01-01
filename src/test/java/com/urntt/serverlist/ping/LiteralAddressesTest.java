package com.urntt.serverlist.ping;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import org.junit.jupiter.api.Test;

/**
 * Checks which addresses get a host name without a lookup. The text of an address starts with its host name, if it has one.
 */
class LiteralAddressesTest {
	/** Addresses reserved for documentation, which have no name to look up. */
	private static final String IPV4 = "192.0.2.1";
	private static final String IPV6 = "2001:db8:0:0:0:0:0:1";

	@Test
	void literalsBecomeTheHostName() throws UnknownHostException {
		for (String literal : new String[] {IPV4, IPV6}) {
			assertEquals("/" + literal, InetAddress.getByName(literal).toString());
			InetAddress named = LiteralAddresses.withLiteralHostName(InetAddress.getByName(literal));
			assertEquals(literal + "/" + literal, named.toString());
			assertEquals(literal, named.getHostName());
		}
	}

	@Test
	void otherAddressesStayTheSame() throws UnknownHostException {
		InetAddress named = InetAddress.getByAddress("play.example.com", InetAddress.getByName(IPV4).getAddress());
		assertSame(named, LiteralAddresses.withLiteralHostName(named));
		InetAddress scoped = Inet6Address.getByAddress(null, InetAddress.getByName(IPV6).getAddress(), 1);
		assertSame(scoped, LiteralAddresses.withLiteralHostName(scoped));
	}

	@Test
	void resolvesLikeASocketAddress() {
		InetSocketAddress address = LiteralAddresses.resolve(IPV4, 25565);
		assertEquals(new InetSocketAddress(IPV4, 25565), address);
		assertEquals(IPV4 + "/" + IPV4 + ":25565", address.toString());
		assertTrue(LiteralAddresses.resolve("does-not-exist.invalid", 25565).isUnresolved());
	}
}
