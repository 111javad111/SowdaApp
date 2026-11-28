package com.example.arioonefactor.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** All section treatments are native implementations of the uploaded Sculpted Ledger. */
@Composable
fun StitchSection(title: String, subtitle: String? = null, modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit) {
    SowdaCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f))
            content()
        }
    }
}

@Composable
fun StitchSectionTitle(title: String, subtitle: String? = null) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f))
    }
}

@Composable
fun StitchWell(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.sowdaRelief(RoundedCornerShape(12.dp), pressed = true)
        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
}

@Composable
fun StitchMetric(label: String, value: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    StitchWell(modifier) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f))
        Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun StitchIcon(icon: ImageVector, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    Box(modifier.size(48.dp).sowdaRelief(RoundedCornerShape(12.dp), pressed = true)
        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = color, modifier = Modifier.size(24.dp))
    }
}

@Composable
fun StitchPill(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    Box(modifier.heightIn(min = 48.dp).sowdaRelief(shape, pressed = selected)
        .clip(shape).background(MaterialTheme.colorScheme.surface)
        .selectable(selected, role = Role.RadioButton, onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center) {
        Text(if (selected) "● $label" else label, style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun SowdaSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier,
    enabled: Boolean = true, colors: SwitchColors = SwitchDefaults.colors()) {
    Box(modifier.sizeIn(minWidth = 56.dp, minHeight = 48.dp)
        .toggleable(checked, enabled = enabled && onCheckedChange != null, role = Role.Switch,
            onValueChange = { onCheckedChange?.invoke(it) }), contentAlignment = Alignment.Center) {
        Box(Modifier.size(52.dp, 30.dp).sowdaRelief(RoundedCornerShape(50), pressed = true)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(50)).padding(4.dp)) {
            Box(Modifier.align(if (checked) Alignment.CenterEnd else Alignment.CenterStart)
                .size(22.dp).sowdaRelief(CircleShape).background(
                    if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = .45f), CircleShape))
        }
    }
}

@Composable
fun SowdaCheckbox(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier,
    enabled: Boolean = true, colors: CheckboxColors = CheckboxDefaults.colors()) {
    Box(modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        .toggleable(checked, enabled = enabled && onCheckedChange != null, role = Role.Checkbox,
            onValueChange = { onCheckedChange?.invoke(it) }), contentAlignment = Alignment.Center) {
        Box(Modifier.size(26.dp).sowdaRelief(RoundedCornerShape(8.dp), pressed = checked)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
            if (checked) Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun SowdaRadioButton(selected: Boolean, onClick: (() -> Unit)?, modifier: Modifier = Modifier,
    enabled: Boolean = true, colors: RadioButtonColors = RadioButtonDefaults.colors()) {
    Box(modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        .then(if (onClick != null) Modifier.selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center) {
        Box(Modifier.size(25.dp).sowdaRelief(CircleShape, pressed = true)
            .background(MaterialTheme.colorScheme.surface, CircleShape), contentAlignment = Alignment.Center) {
            if (selected) Box(Modifier.size(13.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
        }
    }
}
