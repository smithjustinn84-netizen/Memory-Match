package io.github.smithjustinn.utils

private const val DIGIT_GROUP_SIZE = 3

/**
 * Groups the digits of a non-negative number in threes: 7389 becomes "7,389".
 */
fun formatGrouped(value: Long): String =
    value
        .toString()
        .reversed()
        .chunked(DIGIT_GROUP_SIZE)
        .joinToString(",")
        .reversed()
