package com.org.debrebirhan.eventpulse.ui

import android.util.Patterns
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.*

data class PasswordStrength(
    val score: Int, // 0 to 5
    val label: String,
    val color: Color
)

fun calculatePasswordStrength(password: String): PasswordStrength {
    if (password.isEmpty()) return PasswordStrength(0, "", Color.LightGray)
    var score = 0
    if (password.length >= 8) score++
    if (password.any { it.isLowerCase() }) score++
    if (password.any { it.isUpperCase() }) score++
    if (password.any { it.isDigit() }) score++
    if (password.any { !it.isLetterOrDigit() }) score++

    return when {
        score <= 2 -> PasswordStrength(score, "Weak", Color(0xFFE74C3C))
        score <= 4 -> PasswordStrength(score, "Medium", Color(0xFFF39C12))
        else -> PasswordStrength(score, "Strong", Color(0xFF27AE60))
    }
}

fun isValidEmail(email: String): Boolean {
    return email.isNotBlank() && Patterns.EMAIL_ADDRESS.matcher(email).matches()
}

fun isValidEthiopianPhone(phone: String): Boolean {
    val cleaned = phone.trim()
    // International format: +2519XXXXXXXX or +2517XXXXXXXX
    val international = Regex("^\\+251[79]\\d{8}$")
    // Local format: 09XXXXXXXX or 07XXXXXXXX
    val local = Regex("^0[79]\\d{8}$")
    return international.matches(cleaned) || local.matches(cleaned)
}

fun isDateNotInPast(dateStr: String): Boolean {
    if (dateStr.isBlank()) return true
    val cleanDate = dateStr.trim()
    val dateFormats = listOf(
        "yyyy-MM-dd",
        "MMM dd, yyyy",
        "MM/dd/yyyy",
        "dd/MM/yyyy",
        "yyyy/MM/dd",
        "dd MMM yyyy"
    )

    for (df in dateFormats) {
        try {
            val sdf = SimpleDateFormat(df, Locale.ENGLISH)
            sdf.isLenient = true
            val parsedDate = sdf.parse(cleanDate)
            if (parsedDate != null) {
                val calEvent = Calendar.getInstance().apply {
                    time = parsedDate
                    set(Calendar.HOUR_OF_DAY, 23)
                    set(Calendar.MINUTE, 59)
                    set(Calendar.SECOND, 59)
                    set(Calendar.MILLISECOND, 999)
                }
                val calToday = Calendar.getInstance()
                return calEvent.timeInMillis >= calToday.timeInMillis
            }
        } catch (_: Exception) {}
    }
    return true
}

@Composable
fun PasswordStrengthIndicator(password: String) {
    if (password.isEmpty()) return
    val strength = calculatePasswordStrength(password)

    Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Password Strength: ${strength.label}",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = strength.color
            )
            Text(
                text = "${strength.score}/5",
                fontSize = 12.sp,
                color = Color.Gray
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { strength.score / 5f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = strength.color,
            trackColor = Color(0xFFE0E0E0),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Column(modifier = Modifier.padding(start = 4.dp)) {
            RequirementItem("At least 8 characters", password.length >= 8)
            RequirementItem("Uppercase & lowercase letters", password.any { it.isUpperCase() } && password.any { it.isLowerCase() })
            RequirementItem("At least one number", password.any { it.isDigit() })
            RequirementItem("At least one special character", password.any { !it.isLetterOrDigit() })
        }
    }
}

@Composable
fun RequirementItem(text: String, met: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 1.dp)
    ) {
        Text(
            text = if (met) "✓ " else "• ",
            color = if (met) Color(0xFF27AE60) else Color.Gray,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = text,
            color = if (met) Color(0xFF27AE60) else Color.Gray,
            fontSize = 11.sp
        )
    }
}
