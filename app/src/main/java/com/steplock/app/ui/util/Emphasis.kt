package com.steplock.app.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.steplock.app.ui.theme.SlColor

/**
 * [template] 의 `%1$s` 자리에 [value] 를 넣고 그 부분만 주황으로 칠합니다.
 * 홈 · 잠금 · 기록의 큰 문장이 같은 방식으로 남은 양을 강조합니다.
 */
@Composable
fun emphasized(template: String, value: String): AnnotatedString {
    val marker = "%1\$s"
    val at = template.indexOf(marker)
    if (at < 0) return AnnotatedString(template)
    val color = SlColor.BrandInk
    return buildAnnotatedString {
        append(template.substring(0, at))
        withStyle(SpanStyle(color = color)) { append(value) }
        append(template.substring(at + marker.length))
    }
}
