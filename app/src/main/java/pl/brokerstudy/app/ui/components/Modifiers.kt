package pl.brokerstudy.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role

fun Modifier.clickableUrl(onClick: () -> Unit): Modifier = clickable(role = Role.Button, onClickLabel = "Otwórz w przeglądarce", onClick = onClick)
