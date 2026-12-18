package com.song.framepick.domain

import kotlin.math.abs
import kotlin.random.Random

internal enum class Device(private val ratio: Double? = null) {
    ALL, IPHONE(9 / 19.5), ANDROID(10.0 / 16), MAC(16.0 / 9), UHD, LOCK(9 / 19.5), IPAD(4.0 / 3);

    fun matches(width: Int?, height: Int?): Boolean {
        if (this == ALL) return true
        if (width == null || height == null || width <= 0 || height <= 0) return false
        if (this == UHD) return width > height && width >= 3840 && height >= 2160
        val actual = width.toDouble() / height
        val target = checkNotNull(ratio)
        return (actual - 1) * (target - 1) >= 0 && abs(actual - target) <= .5
    }
}

internal data class Product(val id: String, val title: String, val name: String, val dollars: Int,
                            val author: String, val soldOut: Boolean = false)
internal enum class Department { HOME, ALL, OFFICIAL, COMMUNITY }

internal class ShopCatalog(random: Random) {
    private val official = listOf(
        Product("sweatshirt", "FramePick Sweatshirt", "The Urban Explorer Sweatshirt", 95, "FramePick"),
        Product("inspish", "FramePick Inspish", "The Urban Explorer Sweatshirt", 45, "FramePick")
    )
    private val community = listOf(Product("limited", "Limited Edition", "The Urban Explorer Sweatshirt",
        95, "FramePick × van Schneider", true))
    val products = official + community
    val banners = listOf(Department.HOME, Department.ALL).associateWith { products.random(random) }

    fun items(department: Department) = when (department) {
        Department.HOME, Department.ALL -> products
        Department.OFFICIAL -> official
        Department.COMMUNITY -> community
    }
}

internal fun quantity(input: String): Int? =
    input.takeIf { it.all { digit -> digit in '0'..'9' } }?.toIntOrNull()?.takeIf { it > 0 }
