package com.example.annavo.core.utils

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.pow
import kotlin.math.roundToInt

fun Modifier.standardPadding() = padding(16.dp)
fun Modifier.smallPadding() = padding(8.dp)
fun Modifier.largePadding() = padding(24.dp)
fun Modifier.extraLargePadding() = padding(32.dp)

fun Modifier.centerHorizontally() = wrapContentWidth(Alignment.CenterHorizontally)
fun Modifier.centerVertically() = wrapContentHeight(Alignment.CenterVertically)

inline fun <reified T> Any?.asOrNull(): T? = this as? T

fun String.toIntOrNull(): Int? = try { toInt() } catch (_: NumberFormatException) { null }
fun String.toDoubleOrNull(): Double? = try { toDouble() } catch (_: NumberFormatException) { null }

fun Double.roundToDecimals(decimals: Int): Double {
    val factor = 10.0.pow(decimals)
    return (this * factor).roundToInt() / factor
}

fun Int.toSp() = this.sp
fun Int.toDp() = this.dp

fun <T> List<T>.randomOrNull(): T? = if (isEmpty()) null else random()
