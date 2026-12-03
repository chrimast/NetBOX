// Copyright 2026, AsteriskBOX contributors
// SPDX-License-Identifier: GPL-3.0

package engine.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivateAddressRoutesTest {
    @Test
    fun removesPrivateAndCarrierGradeNatRoutes() {
        for (route in listOf("10.1.0.0/16", "100.64.0.0/10", "192.168.1.0/24")) {
            assertTrue(route, PrivateAddressRoutes.excludeFrom(cidr(route)).isEmpty())
        }
    }

    @Test
    fun subtractsPrivateSpaceWithoutExpandingTheOriginalRoute() {
        assertEquals(
            listOf(cidr("11.0.0.0/8")),
            PrivateAddressRoutes.excludeFrom(cidr("10.0.0.0/7")),
        )
        assertEquals(
            listOf(cidr("8.8.8.0/24")),
            PrivateAddressRoutes.excludeFrom(cidr("8.8.8.0/24")),
        )
    }

    @Test
    fun excludesIpv6LocalAndMappedSpaceButKeepsPublicIpv6() {
        for (route in listOf("::1/128", "::ffff:192.168.1.1/128", "fc00::/7", "fe80::/10")) {
            assertTrue(route, PrivateAddressRoutes.excludeFrom(cidr(route)).isEmpty())
        }
        assertEquals(
            listOf(cidr("2001:4860:0:0:0:0:0:0/32")),
            PrivateAddressRoutes.excludeFrom(cidr("2001:4860::/32")),
        )
    }

    private fun cidr(value: String) = checkNotNull(parseCidrAddressOrNull(value))
}
