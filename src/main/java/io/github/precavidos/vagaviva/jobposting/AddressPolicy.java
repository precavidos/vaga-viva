package io.github.precavidos.vagaviva.jobposting;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;

/**
 * Decides which network addresses the server may connect to when it downloads
 * a career page. Pages come from URLs that users type, so without this check
 * a URL could make the server reach its own network (SSRF).
 */
@FunctionalInterface
interface AddressPolicy {

	/**
	 * Only public internet addresses: no loopback, private, link-local (which
	 * includes cloud metadata at 169.254.169.254), carrier-grade NAT,
	 * "this network", benchmarking, reserved, multicast or IPv6 unique-local
	 * addresses. IPv4-mapped IPv6 addresses arrive here as IPv4 addresses; the
	 * other IPv6 forms that carry an IPv4 address (IPv4-compatible, NAT64 and
	 * 6to4) are judged by the IPv4 address they carry.
	 */
	AddressPolicy PUBLIC_ONLY = AddressPolicy::isPublic;

	boolean allows(InetAddress address);

	private static boolean isPublic(InetAddress address) {
		if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
				|| address.isSiteLocalAddress() || address.isMulticastAddress() || isSpecialIpv4(address)
				|| isUniqueLocalIpv6(address)) {
			return false;
		}
		InetAddress embedded = embeddedIpv4(address);
		return embedded == null || isPublic(embedded);
	}

	/**
	 * The IPv4 address inside an IPv4-compatible ({@code ::a.b.c.d}), NAT64
	 * ({@code 64:ff9b::a.b.c.d}) or 6to4 ({@code 2002:aabb:ccdd::}) address,
	 * or null.
	 */
	private static InetAddress embeddedIpv4(InetAddress address) {
		if (!(address instanceof Inet6Address)) {
			return null;
		}
		byte[] b = address.getAddress();
		byte[] v4;
		if ((b[0] & 0xFF) == 0x20 && (b[1] & 0xFF) == 0x02) {
			v4 = Arrays.copyOfRange(b, 2, 6);
		}
		else if (allZero(b, 0, 12) || isNat64Prefix(b)) {
			v4 = Arrays.copyOfRange(b, 12, 16);
		}
		else {
			return null;
		}
		try {
			return InetAddress.getByAddress(v4);
		}
		catch (UnknownHostException ex) {
			throw new IllegalStateException(ex);
		}
	}

	private static boolean isNat64Prefix(byte[] b) {
		return (b[0] & 0xFF) == 0x00 && (b[1] & 0xFF) == 0x64 && (b[2] & 0xFF) == 0xFF && (b[3] & 0xFF) == 0x9B
				&& allZero(b, 4, 12);
	}

	private static boolean allZero(byte[] b, int from, int to) {
		for (int i = from; i < to; i++) {
			if (b[i] != 0) {
				return false;
			}
		}
		return true;
	}

	private static boolean isSpecialIpv4(InetAddress address) {
		if (!(address instanceof Inet4Address)) {
			return false;
		}
		byte[] b = address.getAddress();
		int first = b[0] & 0xFF;
		boolean thisNetwork = first == 0;
		boolean carrierGradeNat = first == 100 && (b[1] & 0xC0) == 64;
		boolean benchmarking = first == 198 && (b[1] & 0xFE) == 18;
		boolean reserved = first >= 240;
		return thisNetwork || carrierGradeNat || benchmarking || reserved;
	}

	private static boolean isUniqueLocalIpv6(InetAddress address) {
		return address instanceof Inet6Address && (address.getAddress()[0] & 0xFE) == 0xFC;
	}

}
