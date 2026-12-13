package com.wordforge.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class StoreReviewLauncherTest {
    @Test
    fun buildsPlayStoreMarketUrl() {
        assertEquals(
            "market://details?id=dev.lofrancolabs.wordforge",
            StoreReviewLauncher.playStoreMarketUrl("dev.lofrancolabs.wordforge"),
        )
    }

    @Test
    fun buildsPlayStoreWebUrl() {
        assertEquals(
            "https://play.google.com/store/apps/details?id=dev.lofrancolabs.wordforge",
            StoreReviewLauncher.playStoreWebUrl("dev.lofrancolabs.wordforge"),
        )
    }
}
