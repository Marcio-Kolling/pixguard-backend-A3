package com.pixguard.android.ui

/** A live view of the input that never exposes even the last typed character. */
internal class MaskedCharacters(private val source: CharSequence) : CharSequence {
    override val length: Int get() = source.length
    override fun get(index: Int): Char {
        require(index in 0 until length)
        return '\u2022'
    }
    override fun subSequence(startIndex: Int, endIndex: Int): CharSequence {
        require(startIndex >= 0 && endIndex <= length && startIndex <= endIndex)
        return "\u2022".repeat(endIndex - startIndex)
    }
    override fun toString(): String = "\u2022".repeat(length)
}
