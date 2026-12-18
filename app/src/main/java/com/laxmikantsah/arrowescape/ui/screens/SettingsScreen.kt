package com.laxmikantsah.arrowescape.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.core.net.toUri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.laxmikantsah.arrowescape.data.AppSettings
import com.laxmikantsah.arrowescape.data.SocialLinks
import com.laxmikantsah.arrowescape.data.ThemeMode
import com.laxmikantsah.arrowescape.ui.components.AdBannerSlot
import com.laxmikantsah.arrowescape.ui.components.SimpleTopBar
import com.laxmikantsah.arrowescape.ui.theme.ArrowEscapeTheme

/**
 * Settings screen for theme selection, audio/haptics/accessibility toggles,
 * gameplay rule defaults, progress reset, and Connect with us social links.
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onThemeChange: (ThemeMode) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onReduceMotionChange: (Boolean) -> Unit,
    onColorblindSafeChange: (Boolean) -> Unit,
    onStrictDefaultChange: (Boolean) -> Unit,
    onTimedDefaultChange: (Boolean) -> Unit,
    onAllowUndoInMasterChange: (Boolean) -> Unit,
    onResetProgress: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ArrowEscapeTheme.colors
    val context = LocalContext.current
    val noAppToast = stringResource(R.string.social_no_app)
    var showResetDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    BackHandler { onBack() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SimpleTopBar(
                title = stringResource(R.string.settings_title),
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionHeader(stringResource(R.string.settings_section_appearance))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.tileBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.settings_theme),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        val themeOptions = listOf(
                            ThemeMode.SYSTEM to stringResource(R.string.theme_system),
                            ThemeMode.LIGHT to stringResource(R.string.theme_light),
                            ThemeMode.DARK to stringResource(R.string.theme_dark),
                            ThemeMode.AMOLED to stringResource(R.string.theme_amoled)
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            themeOptions.forEachIndexed { index, (mode, label) ->
                                SegmentedButton(
                                    selected = settings.themeMode == mode,
                                    onClick = { onThemeChange(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = themeOptions.size
                                    ),
                                    colors = SegmentedButtonDefaults.colors(
                                        activeContainerColor = colors.accent,
                                        activeContentColor = colors.accentOn,
                                        inactiveContainerColor = colors.tile,
                                        inactiveContentColor = colors.textPrimary,
                                        activeBorderColor = colors.accent,
                                        inactiveBorderColor = colors.tileBorder
                                    ),
                                    modifier = Modifier.testTag("theme_option_${mode.name.lowercase()}")
                                ) {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }

                SectionHeader(stringResource(R.string.settings_section_feedback))
                SettingsGroupCard {
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_sound),
                        subtitle = stringResource(R.string.settings_sound_desc),
                        checked = settings.soundEnabled,
                        onCheckedChange = onSoundChange,
                        testTag = "switch_sound"
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_haptics),
                        subtitle = stringResource(R.string.settings_haptics_desc),
                        checked = settings.hapticsEnabled,
                        onCheckedChange = onHapticsChange,
                        testTag = "switch_haptics"
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_reduce_motion),
                        subtitle = stringResource(R.string.settings_reduce_motion_desc),
                        checked = settings.reduceMotion,
                        onCheckedChange = onReduceMotionChange,
                        testTag = "switch_reduce_motion"
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_colorblind),
                        subtitle = stringResource(R.string.settings_colorblind_desc),
                        checked = settings.colorblindSafe,
                        onCheckedChange = onColorblindSafeChange,
                        testTag = "switch_colorblind"
                    )
                }

                SectionHeader(stringResource(R.string.settings_section_rules))
                SettingsGroupCard {
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_strict),
                        subtitle = stringResource(R.string.settings_strict_desc),
                        checked = settings.strictModeDefault,
                        onCheckedChange = onStrictDefaultChange,
                        testTag = "switch_strict"
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_timed),
                        subtitle = stringResource(R.string.settings_timed_desc),
                        checked = settings.timedModeDefault,
                        onCheckedChange = onTimedDefaultChange,
                        testTag = "switch_timed"
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_master_undo),
                        subtitle = stringResource(R.string.settings_master_undo_desc),
                        checked = settings.allowUndoInMaster,
                        onCheckedChange = onAllowUndoInMasterChange,
                        testTag = "switch_master_undo"
                    )
                }

                SectionHeader(stringResource(R.string.settings_section_data))
                SettingsGroupCard {
                    Surface(
                        onClick = { showResetDialog = true },
                        color = colors.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("settings_reset_button")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text(
                                text = stringResource(R.string.settings_reset_progress),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.danger
                            )
                            Text(
                                text = stringResource(R.string.settings_reset_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { showAboutDialog = true }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("settings_about_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_art),
                            contentDescription = stringResource(R.string.cd_app_logo),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_about_title),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = stringResource(R.string.settings_about_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = colors.textSecondary
                        )
                    }

                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(
                            text = stringResource(R.string.settings_privacy_title),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.settings_privacy_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }

                // Connect with us section
                SectionHeader(stringResource(R.string.settings_section_connect))
                SettingsGroupCard {
                    SocialLinkRow(
                        label = stringResource(R.string.social_whatsapp),
                        icon = { WhatsAppLogoIcon(modifier = Modifier.size(24.dp)) },
                        onClick = { openExternalUrl(context, SocialLinks.WHATSAPP_URL, noAppToast) },
                        testTag = "social_whatsapp"
                    )
                    SocialLinkRow(
                        label = stringResource(R.string.social_youtube),
                        icon = { YouTubeLogoIcon(modifier = Modifier.size(24.dp)) },
                        onClick = { openExternalUrl(context, SocialLinks.YOUTUBE_URL, noAppToast) },
                        testTag = "social_youtube"
                    )
                    SocialLinkRow(
                        label = stringResource(R.string.social_x),
                        icon = {
                            XLogoIcon(
                                foregroundColor = colors.textPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        },
                        onClick = { openExternalUrl(context, SocialLinks.X_URL, noAppToast) },
                        testTag = "social_x"
                    )
                    SocialLinkRow(
                        label = stringResource(R.string.social_instagram),
                        icon = { InstagramLogoIcon(modifier = Modifier.size(24.dp)) },
                        onClick = { openExternalUrl(context, SocialLinks.INSTAGRAM_URL, noAppToast) },
                        testTag = "social_instagram"
                    )
                    SocialLinkRow(
                        label = stringResource(R.string.social_arattai),
                        icon = { ArattaiLogoIcon(modifier = Modifier.size(24.dp)) },
                        onClick = { openExternalUrl(context, SocialLinks.ARATTAI_URL, noAppToast) },
                        testTag = "social_arattai"
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }

            AdBannerSlot()
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = colors.surface,
            title = {
                Text(
                    text = stringResource(R.string.reset_confirm_title),
                    color = colors.textPrimary
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.reset_confirm_message),
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetProgress()
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.danger)
                ) {
                    Text(stringResource(R.string.action_reset))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = colors.surface,
            icon = {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_art),
                    contentDescription = stringResource(R.string.cd_app_logo),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.settings_about_title),
                    color = colors.textPrimary
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.settings_about_dialog_body),
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text(stringResource(R.string.action_close), color = colors.accent)
                }
            }
        )
    }
}

private fun openExternalUrl(context: Context, url: String, fallbackToast: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri())
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, fallbackToast, Toast.LENGTH_SHORT).show()
    }
}

/**
 * WhatsApp logo drawn as a Compose vector (green speech bubble + white phone handset).
 */
@Composable
private fun WhatsAppLogoIcon(modifier: Modifier = Modifier) {
    val bubblePath = remember { Path() }
    val phonePath = remember { Path() }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val waGreen = Color(0xFF25D366)

        bubblePath.reset()
        bubblePath.moveTo(w * 0.20f, h * 0.78f)
        bubblePath.lineTo(w * 0.10f, h * 0.92f)
        bubblePath.lineTo(w * 0.30f, h * 0.86f)
        bubblePath.cubicTo(w * 0.56f, h * 0.96f, w * 0.90f, h * 0.80f, w * 0.90f, h * 0.49f)
        bubblePath.cubicTo(w * 0.90f, h * 0.22f, w * 0.68f, h * 0.08f, w * 0.50f, h * 0.08f)
        bubblePath.cubicTo(w * 0.22f, h * 0.08f, w * 0.10f, h * 0.28f, w * 0.10f, h * 0.49f)
        bubblePath.cubicTo(w * 0.10f, h * 0.61f, w * 0.14f, h * 0.70f, w * 0.20f, h * 0.78f)
        bubblePath.close()

        drawPath(path = bubblePath, color = waGreen)

        phonePath.reset()
        phonePath.moveTo(w * 0.36f, h * 0.34f)
        phonePath.cubicTo(w * 0.34f, h * 0.48f, w * 0.48f, h * 0.64f, w * 0.65f, h * 0.64f)
        val strokePx = 2.2.dp.toPx()
        drawPath(
            path = phonePath,
            color = Color.White,
            style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(color = Color.White, radius = strokePx * 0.72f, center = Offset(w * 0.37f, h * 0.34f))
        drawCircle(color = Color.White, radius = strokePx * 0.72f, center = Offset(w * 0.65f, h * 0.63f))
    }
}

/**
 * YouTube logo drawn as a Compose vector (red rounded rectangle + white play triangle).
 */
@Composable
private fun YouTubeLogoIcon(modifier: Modifier = Modifier) {
    val playPath = remember { Path() }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val rectTop = h * 0.16f
        val rectHeight = h * 0.68f
        drawRoundRect(
            color = Color(0xFFFF0000),
            topLeft = Offset(0f, rectTop),
            size = Size(w, rectHeight),
            cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
        )
        playPath.reset()
        playPath.moveTo(w * 0.40f, h * 0.34f)
        playPath.lineTo(w * 0.67f, h * 0.50f)
        playPath.lineTo(w * 0.40f, h * 0.66f)
        playPath.close()
        drawPath(path = playPath, color = Color.White)
    }
}

/**
 * Official X (Twitter) monogram drawn as a Compose vector (outlined top-left-to-bottom-right ribbon + crossing slash).
 */
@Composable
private fun XLogoIcon(foregroundColor: Color, modifier: Modifier = Modifier) {
    val ribbonPath = remember { Path() }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Top-right to bottom-left solid slash
        drawLine(
            color = foregroundColor,
            start = Offset(w * 0.84f, h * 0.14f),
            end = Offset(w * 0.16f, h * 0.86f),
            strokeWidth = 2.0.dp.toPx(),
            cap = StrokeCap.Square
        )
        // Top-left to bottom-right double-lined ribbon
        ribbonPath.reset()
        ribbonPath.moveTo(w * 0.14f, h * 0.14f)
        ribbonPath.lineTo(w * 0.32f, h * 0.14f)
        ribbonPath.lineTo(w * 0.86f, h * 0.86f)
        ribbonPath.lineTo(w * 0.68f, h * 0.86f)
        ribbonPath.close()

        drawPath(
            path = ribbonPath,
            color = foregroundColor,
            style = Stroke(width = 1.7.dp.toPx(), join = StrokeJoin.Miter)
        )
    }
}

/**
 * Official Instagram logo drawn as a Compose vector (sunset gradient rounded square + white camera lens & flash dot).
 */
@Composable
private fun InstagramLogoIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val gradient = Brush.linearGradient(
            colors = listOf(
                Color(0xFFF58529),
                Color(0xFFDD2A7B),
                Color(0xFF8134AF),
                Color(0xFF515BD4)
            ),
            start = Offset(0f, h),
            end = Offset(w, 0f)
        )
        drawRoundRect(
            brush = gradient,
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(w * 0.26f, w * 0.26f)
        )

        val strokePx = 1.7.dp.toPx()
        val inset = w * 0.18f
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(inset, inset),
            size = Size(w - inset * 2, h - inset * 2),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
            style = Stroke(width = strokePx)
        )
        drawCircle(
            color = Color.White,
            radius = w * 0.16f,
            center = Offset(w * 0.50f, h * 0.50f),
            style = Stroke(width = strokePx)
        )
        drawCircle(
            color = Color.White,
            radius = w * 0.045f,
            center = Offset(w * 0.68f, h * 0.32f)
        )
    }
}

/**
 * Displays the provided Arattai brand logo asset.
 */
@Composable
private fun ArattaiLogoIcon(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id = R.drawable.ic_arattai_logo),
        contentDescription = stringResource(R.string.social_arattai),
        contentScale = ContentScale.Crop,
        modifier = modifier.clip(RoundedCornerShape(6.dp))
    )
}

@Composable
private fun SocialLinkRow(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = ArrowEscapeTheme.colors
    Surface(
        onClick = onClick,
        color = colors.surface,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon()
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.bodySmall,
        color = ArrowEscapeTheme.colors.textSecondary,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
    )
}

@Composable
private fun SettingsGroupCard(content: @Composable () -> Unit) {
    val colors = ArrowEscapeTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.tileBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column { content() }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colors = ArrowEscapeTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.accentOn,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedTrackColor = colors.tile,
                uncheckedBorderColor = colors.tileBorder
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
