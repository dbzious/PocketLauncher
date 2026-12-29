package com.pocketlauncher.ui.home

import com.pocketlauncher.data.DeviceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImmersiveFolderLayoutTest {
    @Test fun landscapeConsoleUsesFourByThreeAiryGrid() {
        val spec = computeImmersiveFolderGridSpec(
            availableWidthDp = 832f,
            availableHeightDp = 468f,
            deviceType = DeviceType.DUAL_SCREEN_CONSOLE,
            showLabels = false,
            baseIconSizeDp = 58
        )
        assertEquals(4, spec.columns)
        assertEquals(3, spec.rows)
        assertEquals(12, spec.pageCapacity)
        assertTrue(spec.iconSizeDp >= 56)
        assertTrue(spec.horizontalSpacingDp >= 34)
    }

    @Test fun compactSecondaryDisplayUsesFourByThreeGrid() {
        val spec = computeImmersiveFolderGridSpec(
            availableWidthDp = 640f,
            availableHeightDp = 480f,
            deviceType = DeviceType.DUAL_SCREEN_CONSOLE,
            showLabels = false,
            baseIconSizeDp = 58
        )
        assertEquals(4, spec.columns)
        assertEquals(3, spec.rows)
        assertEquals(12, spec.pageCapacity)
    }

    @Test fun shortLandscapeDisplayReducesRowsToAvoidOverflow() {
        val spec = computeImmersiveFolderGridSpec(
            availableWidthDp = 640f,
            availableHeightDp = 300f,
            deviceType = DeviceType.CONSOLE,
            showLabels = true
        )
        assertEquals(4, spec.columns)
        assertEquals(2, spec.rows)
        assertEquals(8, spec.pageCapacity)
    }

    @Test fun portraitPhoneUsesThreeColumnsAndAdaptsRowsByHeight() {
        val tallPhone = computeImmersiveFolderGridSpec(
            availableWidthDp = 390f,
            availableHeightDp = 780f,
            deviceType = DeviceType.PHONE,
            showLabels = false
        )
        assertEquals(3, tallPhone.columns)
        assertEquals(4, tallPhone.rows)
        assertEquals(12, tallPhone.pageCapacity)
        assertTrue(tallPhone.horizontalSpacingDp >= 22)

        val compactPhone = computeImmersiveFolderGridSpec(
            availableWidthDp = 360f,
            availableHeightDp = 520f,
            deviceType = DeviceType.PHONE,
            showLabels = true
        )
        assertEquals(3, compactPhone.columns)
        assertEquals(3, compactPhone.rows)
        assertEquals(9, compactPhone.pageCapacity)
    }
}
