package pl.brokerstudy.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Diversity3
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector
import pl.brokerstudy.app.ui.theme.Accent

/** Icon and colour of an exam topic (regulation Dz.U. 2019 poz. 879). Decorative: code and name are always shown as text. */
data class TopicLook(val icon: ImageVector, val accent: Accent)

private val icons = mapOf(
    "I.1" to Icons.Rounded.HistoryEdu, "I.2" to Icons.Rounded.Insights, "I.3" to Icons.Rounded.Diversity3, "I.4" to Icons.Rounded.Umbrella,
    "I.5" to Icons.Rounded.Balance, "I.6" to Icons.Rounded.Gavel, "I.7" to Icons.Rounded.Work, "I.8" to Icons.Rounded.Badge,
    "I.9" to Icons.Rounded.Description, "I.10" to Icons.Rounded.Public, "I.11" to Icons.Rounded.Sync, "I.12" to Icons.Rounded.AccountBalance,
    "I.13" to Icons.Rounded.VerifiedUser, "I.14" to Icons.Rounded.Percent, "I.15" to Icons.Rounded.Calculate,
    "II.1" to Icons.AutoMirrored.Rounded.MenuBook, "II.2" to Icons.Rounded.Shield, "II.3" to Icons.Rounded.Handshake, "II.4" to Icons.Rounded.Storefront,
    "II.5" to Icons.Rounded.Extension, "II.6" to Icons.Rounded.Star, "II.7" to Icons.Rounded.Inventory2,
)
private val order = icons.keys.toList()

fun topicLook(code: String) = TopicLook(icons[code] ?: Icons.AutoMirrored.Rounded.MenuBook, Accent.entries[order.indexOf(code).coerceAtLeast(0) % Accent.entries.size])
