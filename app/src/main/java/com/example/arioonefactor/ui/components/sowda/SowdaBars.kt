package com.example.arioonefactor.ui.components.sowda

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.arioonefactor.navigation.Screens
import com.example.arioonefactor.ui.theme.sowda.LocalSowdaSurfaces
import com.example.arioonefactor.ui.theme.sowda.SowdaShapes
import com.example.arioonefactor.ui.theme.sowda.neuPressed
import com.example.arioonefactor.ui.theme.sowda.neuRaised

/** Canvas-coloured top bar with optional back affordance (RTL-aware arrow). */
@Composable
fun SowdaTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    val surfaces = LocalSowdaSurfaces.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(surfaces.canvas)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "بازگشت",
                    tint = surfaces.textPrimary
                )
            }
        } else {
            Spacer(Modifier.width(8.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = surfaces.textPrimary
            )
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = surfaces.textHelper)
            }
        }
        actions()
    }
}

/**
 * Tactile bottom dock (Stitch dashboard_1): continuous raised bar; the active
 * destination sinks into an inset well with a blue label.
 * RTL order right→left: محصولات · مشتریان · خانه · فاکتورها · تنظیمات.
 */
@Composable
fun SowdaBottomDock(
    navController: NavHostController,
    isProfileCompleted: Boolean = true,
    modifier: Modifier = Modifier
) {
    val surfaces = LocalSowdaSurfaces.current
    val context = LocalContext.current
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val items = listOf(
        Triple(Icons.Filled.Inventory, Screens.ProductList.rout, "محصولات"),
        Triple(Icons.Filled.Groups, Screens.CustomerList.rout, "مشتریان"),
        Triple(Icons.Filled.Home, Screens.AdminDashboard.rout, "خانه"),
        Triple(Icons.AutoMirrored.Filled.ReceiptLong, Screens.Receipts.rout, "فاکتورها"),
        Triple(Icons.Filled.Settings, Screens.Setting.rout, "تنظیمات")
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(surfaces.canvas)
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .neuRaised(surfaces, SowdaShapes.Structural, elevation = 10f)
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (icon, route, label) ->
                val selected = currentRoute == route
                val enabled = route == Screens.Setting.rout ||
                    route == Screens.AdminDashboard.rout || isProfileCompleted
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(SowdaShapes.Card)
                        .then(
                            if (selected) Modifier.neuPressed(surfaces, SowdaShapes.Card)
                            else Modifier
                        )
                        .clickable {
                            if (!enabled) {
                                Toast.makeText(
                                    context,
                                    "لطفاً ابتدا پروفایل خود را تکمیل کنید",
                                    Toast.LENGTH_SHORT
                                ).show()
                                navigateToTab(navController, Screens.Setting.rout)
                            } else if (!selected) {
                                navigateToTab(navController, route)
                            }
                        }
                        .padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        icon,
                        contentDescription = label,
                        tint = when {
                            !enabled -> surfaces.textHelper.copy(alpha = 0.4f)
                            selected -> MaterialTheme.colorScheme.primary
                            else -> surfaces.textHelper
                        },
                        modifier = Modifier.size(23.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.primary else surfaces.textHelper
                    )
                }
            }
        }
    }
}

/** Tab navigation identical to the legacy bar (no saveState — see utils.kt note). */
private fun navigateToTab(navController: NavHostController, route: String) {
    if (route == Screens.AdminDashboard.rout) {
        navController.popBackStack(Screens.AdminDashboard.rout, inclusive = false)
        if (navController.currentBackStackEntry?.destination?.route != Screens.AdminDashboard.rout) {
            navController.navigate(Screens.AdminDashboard.rout) {
                popUpTo(navController.graph.startDestinationId) { inclusive = true }
                launchSingleTop = true
            }
        }
    } else {
        navController.navigate(route) {
            popUpTo(Screens.AdminDashboard.rout) { inclusive = false }
            launchSingleTop = true
        }
    }
}

/** Section title row with optional icon and trailing action («مشاهده همه»). */
@Composable
fun SowdaSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    val surfaces = LocalSowdaSurfaces.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = surfaces.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (actionText != null && onAction != null) {
            Text(
                actionText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { onAction() }
            )
        }
    }
}

/** Wizard stepper (Stitch invoice steps): done=blue check, current=blue number. */
@Composable
fun SowdaStepIndicator(
    steps: List<String>,
    currentIndex: Int,
    modifier: Modifier = Modifier
) {
    val surfaces = LocalSowdaSurfaces.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { index, label ->
            val done = index < currentIndex
            val current = index == currentIndex
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(SowdaShapes.Pill)
                    .then(
                        if (done || current) Modifier.background(MaterialTheme.colorScheme.primary, SowdaShapes.Pill)
                        else Modifier.neuPressed(surfaces, SowdaShapes.Pill)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (done) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                } else {
                    Text(
                        (index + 1).toString().toFaDigits(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (current) Color.White else surfaces.textHelper
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (current) FontWeight.Bold else FontWeight.Medium,
                color = if (current) MaterialTheme.colorScheme.primary else surfaces.textHelper
            )
            if (index < steps.lastIndex) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(2.dp)
                        .padding(horizontal = 6.dp)
                        .clip(SowdaShapes.Pill)
                        .background(
                            if (done) MaterialTheme.colorScheme.primary
                            else surfaces.raisedBottomRight.copy(alpha = 0.6f)
                        )
                )
                Spacer(Modifier.width(6.dp))
            }
        }
    }
}

@Composable
fun SowdaEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    val surfaces = LocalSowdaSurfaces.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(SowdaShapes.Pill)
                .neuPressed(surfaces, SowdaShapes.Pill),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = surfaces.textHelper, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = surfaces.textPrimary)
        if (subtitle != null) {
            Spacer(Modifier.height(5.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = surfaces.textHelper)
        }
        if (actionText != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            SowdaPrimaryButton(text = actionText, onClick = onAction, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun SowdaConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissText: String = "انصراف",
    destructive: Boolean = false
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Text(
                confirmText,
                color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onConfirm() }
            )
        },
        dismissButton = {
            Text(
                dismissText,
                modifier = Modifier.clickable { onDismiss() }
            )
        }
    )
}
