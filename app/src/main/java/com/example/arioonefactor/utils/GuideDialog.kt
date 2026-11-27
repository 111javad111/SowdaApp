package com.example.arioonefactor.utils.guide

import com.example.arioonefactor.ui.components.SowdaButton
import com.example.arioonefactor.ui.components.SowdaIconButton
import com.example.arioonefactor.ui.components.SowdaSurface
import com.example.arioonefactor.ui.components.SowdaTextButton

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * ═══════════════════════════════════════════════════════════════
 *  دیالوگ راهنمای گام‌به‌گام
 *
 *  چیدمان از بالا به پایین:
 *      ۱. تصویر آموزشی (یا آیکون بخش اگر تصویر نبود)
 *      ۲. عنوان + توضیح + نکته
 *      ۳. نقطه‌های نشانگر گام
 *      ۴. دکمه‌های قبلی / بعدی
 *
 *  ⚠️ نکات UX که رعایت شده:
 *   · «رد کردن» همیشه در دسترس است — کاربر حبس نمی‌شود
 *   · نسبت تصویر ثابت (۱۶:۱۰) تا با عوض شدن گام صفحه نپرد
 *   · انیمیشن جهت‌دار: بعدی از چپ، قبلی از راست (RTL)
 *   · متن اسکرول‌پذیر تا روی گوشی کوچک بریده نشود
 *   · دکمهٔ آخر «متوجه شدم» می‌شود نه «بعدی»
 * ═══════════════════════════════════════════════════════════════
 */
@Composable
fun GuideDialog(
    topic: GuideTopic,
    onDismiss: () -> Unit,
    onFinish: () -> Unit = onDismiss
) {
    var index by remember { mutableIntStateOf(0) }
    val step = topic.steps[index]
    val isFirst = index == 0
    val isLast = index == topic.steps.lastIndex

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        SowdaSurface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 620.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(Modifier.fillMaxWidth()) {

                /* ─── نوار بالا: عنوان بخش + بستن ─── */
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        topic.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        topic.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    // ⭐ شمارهٔ گام — کاربر می‌داند چقدر مانده
                    Text(
                        "${index + 1} از ${topic.steps.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                    SowdaIconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "بستن",
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                /* ─── محتوای گام — با انیمیشن ─── */
                AnimatedContent(
                    targetState = index,
                    transitionSpec = {
                        // RTL: گام بعدی از سمت چپ می‌آید
                        val forward = targetState > initialState
                        val dir = if (forward) -1 else 1
                        (slideInHorizontally(tween(280)) { it * dir } + fadeIn(tween(200)))
                            .togetherWith(
                                slideOutHorizontally(tween(280)) { -it * dir } +
                                        fadeOut(tween(150))
                            )
                            .using(SizeTransform(clip = false))
                    },
                    label = "guideStep"
                ) { i ->
                    val s = topic.steps[i]

                    Column(
                        Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp)
                    ) {
                        /* ── تصویر آموزشی ──
                         * ⭐ aspectRatio ثابت: با عوض شدن گام ارتفاع
                         *    دیالوگ نمی‌پرد، حتی اگر یکی تصویر نداشته باشد
                         */
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 10f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.07f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (s.image != null) {
                                Image(
                                    painter = painterResource(s.image),
                                    contentDescription = s.title,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit
                                )
                            } else {
                                // جایگزین تا وقتی اسکرین‌شات نگذاشته‌ای
                                Icon(
                                    topic.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                        .copy(alpha = 0.35f),
                                    modifier = Modifier.size(64.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        Text(
                            s.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            s.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                            lineHeight = MaterialTheme.typography.bodyMedium.fontSize * 1.7
                        )

                        /* ── نکته ── */
                        s.tip?.let { tip ->
                            Spacer(Modifier.height(14.dp))
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.09f)
                                    )
                                    .padding(12.dp)
                            ) {
                                Icon(
                                    Icons.Default.Lightbulb,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(9.dp))
                                Text(
                                    tip,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                        .copy(alpha = 0.8f),
                                    lineHeight =
                                        MaterialTheme.typography.bodySmall.fontSize * 1.6
                                )
                            }
                        }

                        Spacer(Modifier.height(18.dp))
                    }
                }

                /* ─── نقطه‌های نشانگر ─── */
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    topic.steps.indices.forEach { i ->
                        val active = i == index
                        Box(
                            Modifier
                                .padding(horizontal = 3.dp)
                                .height(7.dp)
                                .width(if (active) 22.dp else 7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
                                )
                        )
                    }
                }

                /* ─── دکمه‌ها ─── */
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // ⭐ در گام اول به‌جای «قبلی»، «رد کردن» — فضا هدر نمی‌رود
                    if (isFirst) {
                        SowdaTextButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                "بعداً",
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    } else {
                        SowdaTextButton(
                            onClick = { index-- },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("قبلی", color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    SowdaButton(
                        onClick = { if (isLast) onFinish() else index++ },
                        modifier = Modifier
                            .weight(1.6f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            if (isLast) "متوجه شدم" else "بعدی",
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            if (isLast) Icons.Default.Done
                            else Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
