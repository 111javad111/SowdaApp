package com.example.arioonefactor.ui.screans

import com.example.arioonefactor.ui.components.SowdaOutlinedTextField
import com.example.arioonefactor.ui.components.StitchWell
import com.example.arioonefactor.ui.components.SowdaCard
import com.example.arioonefactor.ui.components.SowdaCenterAlignedTopAppBar
import com.example.arioonefactor.ui.components.SowdaIconButton
import com.example.arioonefactor.ui.components.SowdaTextButton

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.example.arioonefactor.utils.GuideDataStore
import com.example.arioonefactor.utils.guide.AppGuide
import com.example.arioonefactor.utils.guide.GuideStep
import com.example.arioonefactor.utils.guide.GuideTopic
import kotlinx.coroutines.launch


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideScreen(
    navController: NavHostController,
    onBack: () -> Unit = { navController.popBackStack() }
) {
    val context = LocalContext.current
    val guideStore = remember { GuideDataStore(context) }
    val scope = rememberCoroutineScope()

    var search by remember { mutableStateOf("") }
    val topics = remember(search) { AppGuide.topics.filter { topic ->
        search.isBlank() || topic.title.contains(search, true) || topic.subtitle.contains(search, true) || topic.steps.any { it.title.contains(search, true) || it.body.contains(search, true) }
    } }
    var expandedKey by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            SowdaCenterAlignedTopAppBar(
                title = {
                    Text(
                        "راهنمای برنامه",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    SowdaIconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            "بازگشت",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                start = 12.dp, end = 12.dp, top = 8.dp, bottom = 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    "روی هر بخش بزنید تا آموزشش باز شود",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f),
                    modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
                )
            }

            item { SowdaOutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), label = { Text("جستجو در مستندات و عملیات") }, placeholder = { Text("مثلاً مرجوعی، چاپ، بکاپ…") }, singleLine = true) }
            if (topics.isEmpty()) item { StitchWell(Modifier.fillMaxWidth()) { Text("راهنمایی با این عبارت پیدا نشد.") } }
            items(topics, key = { it.key }) { topic ->
                TopicCard(
                    topic = topic,
                    expanded = expandedKey == topic.key,
                    onToggle = {
                        expandedKey = if (expandedKey == topic.key) null else topic.key
                    }
                )
            }
            item {
                Spacer(Modifier.height(12.dp))
                SowdaTextButton(
                    onClick = {
                        scope.launch { guideStore.resetAllGuides() }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.Default.RestartAlt,
                        null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "نمایش دوبارهٔ راهنماها در صفحات",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}


@Composable
private fun TopicCard(
    topic: GuideTopic,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(250),
        label = "chevron"
    )

    SowdaCard(
        Modifier
            .fillMaxWidth()
            .animateContentSize(tween(250)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        // ─── سرِ کارت ───
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    topic.icon,
                    null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    topic.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    topic.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f)
                )
            }

            Text(
                "${topic.steps.size}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                        CircleShape
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )

            Spacer(Modifier.width(4.dp))

            Icon(
                Icons.Default.ExpandMore,
                null,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f),
                modifier = Modifier
                    .size(22.dp)
                    .rotate(rotation)
            )
        }

        // ─── محتوا ───
        if (expanded) {
            HorizontalDivider(
                Modifier.padding(horizontal = 14.dp),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
            )
            Column(Modifier.padding(14.dp)) {
                topic.steps.forEachIndexed { i, step ->
                    if (i > 0) Spacer(Modifier.height(18.dp))
                    StepBlock(step = step, number = i + 1, topic = topic)
                }
            }
        }
    }
}


@Composable
private fun StepBlock(step: GuideStep, number: Int, topic: GuideTopic) {
    Column(Modifier.fillMaxWidth()) {

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "$number",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
            Spacer(Modifier.width(9.dp))
            Text(
                step.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(Modifier.height(8.dp))

        // تصویر — فقط اگر واقعاً هست. اینجا آیکون جایگزین لازم نیست
        step.image?.let { img ->
            Image(
                painter = painterResource(img),
                contentDescription = step.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Fit
            )
            Spacer(Modifier.height(8.dp))
        }

        Text(
            step.body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
            lineHeight = MaterialTheme.typography.bodySmall.fontSize * 1.75,
            modifier = Modifier.padding(start = 31.dp)
        )

        step.tip?.let { tip ->
            Spacer(Modifier.height(9.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 31.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                    .padding(10.dp)
            ) {
                Icon(
                    Icons.Default.Lightbulb,
                    null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    tip,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                    lineHeight = MaterialTheme.typography.labelMedium.fontSize * 1.6
                )
            }
        }
    }
}
