package org.stanuseless.useless.java.lib

/**
 * @author [Stanley Wintergreen](https://github.com/kepocnhh)
 * @since 0.2.1
 */
object Useless {
    private const val One = 1

    /**
     * This function should always return exactly 1.
     *
     * Usage:
     * ```
     * val expected = 1
     * val actual = Useless.getOne()
     * assertEquals(expected, actual)
     * ```
     *
     * @author [Stanley Wintergreen](https://github.com/kepocnhh)
     * @return 1
     * @since 0.2.1
     */
    fun getOne(): Int {
        return One
    }
}
