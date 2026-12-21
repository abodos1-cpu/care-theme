package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.LocalCockpitAccent
import com.example.ui.theme.LocalCockpitTextColors
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusOptimal

@Composable
fun OnboardingWelcomePromptDialog(
    onStartInteractiveTour: (enableHelpModeAfter: Boolean) -> Unit,
    onSkipTour: (enableHelpMode: Boolean) -> Unit
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    var enableContextualHelp by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = { onSkipTour(enableContextualHelp) },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            color = CockpitCard,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.5.dp, accent.primary.copy(alpha = 0.65f)),
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 580.dp)
                .testTag("onboarding_welcome_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    color = accent.primarySoft,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.2.dp, accent.primary.copy(alpha = 0.65f)),
                    modifier = Modifier.size(66.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = "دليل الاستخدام التفاعلي",
                            tint = accent.primary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Text(
                    text = "أهلاً بك في شاشة سيارتك الذكية",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = textColors.heading,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "هل ترغب بجولة تفاعلية سريعة (دقيقة واحدة) تستعرض لك جميع التبويبات وأسرار التحكم باللمس خطوة بخطوة؟",
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColors.secondary,
                    textAlign = TextAlign.Center
                )

                // Quick highlight strip
                Surface(
                    color = CockpitCardElevated.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CockpitOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = null,
                            tint = accent.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تفعيل وضع الاستعلام الفوري أثناء التصفح",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = textColors.heading
                            )
                            Text(
                                text = "يعرض شرحاً مبسّطاً أعلى كل تبويب تدخل عليه ويمكنك إيقافه بأي لحظة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = textColors.secondary
                            )
                        }
                        Switch(
                            checked = enableContextualHelp,
                            onCheckedChange = { enableContextualHelp = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianBlack,
                                checkedTrackColor = accent.primary
                            ),
                            modifier = Modifier.testTag("onboarding_enable_help_mode_switch")
                        )
                    }
                }

                Button(
                    onClick = { onStartInteractiveTour(enableContextualHelp) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.primary,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("onboarding_start_tour_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ابدأ الجولة التفاعلية (دقيقة واحدة)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }

                OutlinedButton(
                    onClick = { onSkipTour(enableContextualHelp) },
                    border = BorderStroke(1.dp, CockpitOutline),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("onboarding_skip_tour_button")
                ) {
                    Text(
                        text = "تخطي — أستكشف بنفسي",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = textColors.primary
                    )
                }

                Text(
                    text = "يمكنك العودة للشرح التفاعلي في أي وقت من أيقونة الاستعلام (؟) داخل الإعدادات.",
                    style = MaterialTheme.typography.labelSmall,
                    color = textColors.secondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun InteractiveGuidedTourOverlay(
    stepIndex: Int,
    steps: List<InteractiveTourStep>,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onFinish: (enableHelpMode: Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (steps.isEmpty()) return
    val safeIndex = stepIndex.coerceIn(0, steps.lastIndex)
    val step = steps[safeIndex]
    val isFirst = safeIndex == 0
    val isLast = safeIndex == steps.lastIndex
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    val progress by animateFloatAsState(
        targetValue = (safeIndex + 1).toFloat() / steps.size.toFloat(),
        animationSpec = tween(durationMillis = 240),
        label = "tour_progress"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.22f),
                        Color.Black.copy(alpha = 0.56f),
                        Color.Black.copy(alpha = 0.80f)
                    )
                )
            )
            .clickable(enabled = true, onClick = {}) // Intercept stray taps behind tour card
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("interactive_tour_overlay")
    ) {
        // Floating bottom-anchored card so the live active tab above remains clearly visible
        Surface(
            color = CockpitCard.copy(alpha = 0.97f),
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.5.dp, accent.primary.copy(alpha = 0.78f)),
            shadowElevation = 18.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 700.dp)
                .padding(bottom = 6.dp)
                .testTag("interactive_tour_card")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                // Header row: icon + badge + step counter + close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = accent.primarySoft,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.6f)),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = step.icon,
                                contentDescription = step.badgeAr,
                                tint = accent.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = accent.primary.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(0.8.dp, accent.primary.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = step.badgeAr,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = accent.primary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = "${safeIndex + 1} من ${steps.size}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = textColors.secondary
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = step.titleAr,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = textColors.heading
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("interactive_tour_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "إغلاق الجولة",
                            tint = textColors.secondary
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { progress },
                    color = accent.primary,
                    trackColor = CockpitOutline.copy(alpha = 0.5f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                )

                Text(
                    text = step.summaryAr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColors.primary
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    step.bulletsAr.forEach { bullet ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 7.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(accent.primary)
                            )
                            Text(
                                text = bullet,
                                style = MaterialTheme.typography.bodySmall,
                                color = textColors.secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Pro tip strip
                Surface(
                    color = accent.primarySoft.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.42f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = "نصيحة سريعة",
                            tint = accent.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = step.proTipAr,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = textColors.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Navigation controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!isFirst) {
                        OutlinedButton(
                            onClick = onPrevious,
                            border = BorderStroke(1.dp, CockpitOutline),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("interactive_tour_prev_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                tint = textColors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "السابق",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = textColors.primary
                            )
                        }
                    } else {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("interactive_tour_skip_button")
                        ) {
                            Text(
                                text = "تخطي الجولة",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = textColors.secondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (isLast) {
                        OutlinedButton(
                            onClick = { onFinish(true) },
                            border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("interactive_tour_finish_keep_help_button")
                        ) {
                            Text(
                                text = "إنهاء + إبقاء الاستعلام",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = accent.primary
                            )
                        }
                        Button(
                            onClick = { onFinish(false) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent.primary,
                                contentColor = ObsidianBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("interactive_tour_finish_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "إنهاء وابدأ القيادة",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                            )
                        }
                    } else {
                        Button(
                            onClick = onNext,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent.primary,
                                contentColor = ObsidianBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("interactive_tour_next_button")
                        ) {
                            Text(
                                text = "التالي",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContextualTabHelpBanner(
    helpInfo: ContextualTabHelpInfo,
    onDisableHelpMode: () -> Unit,
    onStartFullTour: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current
    var expanded by remember(helpInfo.id) { mutableStateOf(true) }

    Surface(
        color = CockpitCard.copy(alpha = 0.94f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.2.dp, accent.primary.copy(alpha = 0.68f)),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("contextual_help_banner_${helpInfo.id}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = accent.primarySoft,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.55f)),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = helpInfo.icon,
                            contentDescription = helpInfo.badgeAr,
                            tint = accent.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = helpInfo.badgeAr,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = accent.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelSmall,
                            color = textColors.secondary
                        )
                        Text(
                            text = helpInfo.titleAr,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = textColors.heading,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!expanded) {
                        Text(
                            text = helpInfo.summaryAr,
                            style = MaterialTheme.typography.bodySmall,
                            color = textColors.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.testTag("contextual_help_toggle_expand")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "تصغير الشرح" else "توسيع الشرح",
                        tint = accent.primary
                    )
                }

                Surface(
                    color = CockpitCardElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CockpitOutline),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onDisableHelpMode)
                        .testTag("contextual_help_stop_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "إيقاف وضع الاستعلام",
                            tint = textColors.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "إيقاف الشرح",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = textColors.primary
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                ) {
                    Text(
                        text = helpInfo.summaryAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = textColors.primary
                    )
                    helpInfo.highlightsAr.forEach { tip ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(accent.primary)
                            )
                            Text(
                                text = tip,
                                style = MaterialTheme.typography.labelMedium,
                                color = textColors.secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = accent.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = helpInfo.proTipAr,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = accent.primary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = onStartFullTour,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("contextual_help_restart_tour_button")
                        ) {
                            Text(
                                text = "الجولة الكاملة",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = accent.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InteractiveHelpControlDialog(
    isHelpModeEnabled: Boolean,
    onToggleHelpMode: (Boolean) -> Unit,
    onStartFullTour: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalCockpitAccent.current
    val textColors = LocalCockpitTextColors.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = CockpitCard,
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.5.dp, accent.primary.copy(alpha = 0.65f)),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 600.dp)
                .testTag("interactive_help_control_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = accent.primarySoft,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accent.primary.copy(alpha = 0.6f)),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                contentDescription = "الاستعلام والشرح التفاعلي",
                                tint = accent.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "الاستعلام والشرح التفاعلي",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = textColors.heading
                        )
                        Text(
                            text = "دليل مبسّط يشرح جميع تبويبات التطبيق وطريقة عملها",
                            style = MaterialTheme.typography.bodySmall,
                            color = textColors.secondary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("help_control_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "إغلاق",
                            tint = textColors.secondary
                        )
                    }
                }

                // 1. Live Contextual Help Mode Switch Card
                Surface(
                    color = if (isHelpModeEnabled) accent.primarySoft.copy(alpha = 0.45f) else CockpitCardElevated,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(
                        width = if (isHelpModeEnabled) 1.5.dp else 1.dp,
                        color = if (isHelpModeEnabled) accent.primary else CockpitOutline
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "وضع الاستعلام الفوري لكل التبويبات",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = textColors.heading
                                )
                                if (isHelpModeEnabled) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(StatusOptimal)
                                    )
                                }
                            }
                            Text(
                                text = "عند التفعيل، يظهر شريط شرح مبسّط أعلى كل تبويب تدخل عليه (التبويبات الرئيسية وأقسام الإعدادات) مع أيقونة (؟) سريعة في الشريط العلوي.",
                                style = MaterialTheme.typography.bodySmall,
                                color = textColors.secondary
                            )
                        }
                        Switch(
                            checked = isHelpModeEnabled,
                            onCheckedChange = onToggleHelpMode,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianBlack,
                                checkedTrackColor = accent.primary
                            ),
                            modifier = Modifier.testTag("help_control_mode_switch")
                        )
                    }
                }

                // 2. Restart Full Guided Interactive Tour
                Button(
                    onClick = {
                        onDismiss()
                        onStartFullTour()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.primary,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("help_control_start_full_tour_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "تشغيل الجولة التفاعلية الكاملة (${InteractiveAppGuideCatalog.tourSteps.size} خطوات)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }

                HorizontalDivider(color = CockpitOutline.copy(alpha = 0.7f))

                // 3. Quick Hidden Gestures Reference
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = accent.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "أسرار وإيماءات التحكم السريع",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = textColors.heading
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InteractiveAppGuideCatalog.quickGestureTips.forEach { tip ->
                        Surface(
                            color = CockpitCardElevated.copy(alpha = 0.75f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.8.dp, CockpitOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = tip.icon,
                                    contentDescription = tip.titleAr,
                                    tint = accent.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tip.titleAr,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = textColors.heading
                                    )
                                    Text(
                                        text = tip.descriptionAr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = textColors.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
