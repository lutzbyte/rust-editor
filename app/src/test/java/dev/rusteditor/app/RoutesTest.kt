package dev.rusteditor.app

import dev.rusteditor.app.navigation.BottomItems
import dev.rusteditor.app.navigation.Route
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class RoutesTest {
    @Test
    fun bottomNavHasFourUniqueDestinations() {
        assertEquals(4, BottomItems.size)
        assertEquals(4, BottomItems.map { it.route.path }.toSet().size)
    }

    @Test
    fun splashIsNotInBottomNav() {
        assertFalse(BottomItems.any { it.route == Route.Splash })
    }
}