package com.ldlywt.note.ui.page.settings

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.ai.AiChannel
import com.ldlywt.note.ai.AiUsageFeature
import com.ldlywt.note.ai.AiUsageRecord
import com.ldlywt.note.ai.AiUsageStore
import com.ldlywt.note.component.EmptyComponent
import com.ldlywt.note.component.RYScaffold
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.toast
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** token 数紧凑展示：中文万、英文 M/K，小数一位。 */
internal fun formatTokens(tokens: Long): String {
    val zh = Locale.getDefault().language == "zh"
    return when {
        tokens >= 1_000_000 -> if (zh) "%.1f万".format(tokens / 10_000.0)
        else "%.2fM".format(tokens / 1_000_000.0)
        tokens >= 10_000 -> if (zh) "%.1f万".format(tokens / 10_000.0)
        else "%.1fK".format(tokens / 1_000.0)
        else -> "%,d".format(tokens)
    }
}

/** 花费展示：¥ 两位小数，极小额不显示成 0.00。 */
internal fun formatCostYuan(cost: Double): String = when {
    cost <= 0.0 -> "0.00"
    cost < 0.005 -> "<0.01"
    else -> "%.2f".format(cost)
}

private fun startOfToday(): Long = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

private fun startOfMonth(): Long = Calendar.getInstance().apply {
    set(Calendar.DAY_OF_MONTH, 1)
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

/**
 * AI 设置里的「用量统计」入口行：行内显示本月 token + 估算花费；
 * 智谱 / DeepSeek 都没配置 Key 时置灰，点击只轻提示、不跳转。
 */
@Composable
internal fun AiUsageEntryRow(onOpenUsage: () -> Unit) {
    val palette = LocalAppPalette.current
    val zhipuKey by SharedPreferencesUtils.zhipuApiKey.collectAsState(null)
    val deepSeekKey by SharedPreferencesUtils.deepSeekApiKey.collectAsState(null)
    val version by AiUsageStore.version.collectAsState()
    val configured = !zhipuKey.isNullOrBlank() || !deepSeekKey.isNullOrBlank()
    val monthRecords = remember(version) {
        val start = startOfMonth()
        AiUsageStore.records().filter { it.time >= start }
    }
    val noKeyToast = stringResource(R.string.ai_usage_no_key_toast)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(aiPeach2())
            .alpha(if (configured) 1f else 0.55f)
            .clickable {
                if (configured) onOpenUsage() else toast(noKeyToast)
            }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AiIconBox(icon = Icons.Outlined.BarChart, accent = palette.primary)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.ai_usage_title),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.text,
                maxLines = 1,
            )
            Text(
                text = if (configured) {
                    stringResource(
                        R.string.ai_usage_entry_sub,
                        formatTokens(monthRecords.sumOf { it.totalTokens }),
                        formatCostYuan(monthRecords.sumOf { it.costYuan }),
                    )
                } else {
                    stringResource(R.string.ai_usage_entry_no_key)
                },
                fontSize = 12.sp,
                color = SaltTheme.colors.subText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (configured) {
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = SaltTheme.colors.subText,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * AI token 用量统计页：今日/本月概览、分通道、近 7/30 天趋势、
 * 按功能分布、输入/输出与缓存拆分、单价说明、清空。
 * 数据为本机逐笔记录（见 AiUsageStore），薪火门控与 AI 模块一致。
 */
@Composable
fun AiUsagePage(navController: NavHostController) {
    AiProGate(navController = navController) {
        AiUsageContent(navController = navController)
    }
}

@Composable
private fun AiUsageContent(navController: NavHostController) {
    val palette = LocalAppPalette.current
    val version by AiUsageStore.version.collectAsState()
    val records = remember(version) { AiUsageStore.records() }
    var monthScope by remember { mutableStateOf(true) }
    var trendDays by remember { mutableIntStateOf(7) }
    var selectedDay by remember { mutableStateOf<Long?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val scoped = remember(records, monthScope) {
        val start = if (monthScope) startOfMonth() else startOfToday()
        records.filter { it.time >= start }
    }

    RYScaffold(
        navController = null,
        customTopBar = {
            AiDesignTopBar(
                navController = navController,
                title = stringResource(R.string.ai_usage_title),
            )
        },
    ) {
        if (records.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                EmptyComponent(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    illustrationSize = 190.dp,
                )
                Text(
                    text = stringResource(R.string.ai_usage_empty_title),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.text,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.ai_usage_empty_body),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = SaltTheme.colors.subText,
                )
                Spacer(modifier = Modifier.height(48.dp))
            }
            return@RYScaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 36.dp),
        ) {
            // 概览：今日/本月切换 + 花费大字 + token/调用
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AiScopeChip(
                    label = stringResource(R.string.ai_usage_today),
                    selected = !monthScope,
                ) { monthScope = false }
                AiScopeChip(
                    label = stringResource(R.string.ai_usage_month),
                    selected = monthScope,
                ) { monthScope = true }
            }
            Spacer(modifier = Modifier.height(12.dp))
            AiDesignCard {
                Text(
                    text = stringResource(R.string.ai_usage_cost_est),
                    fontSize = 12.sp,
                    color = SaltTheme.colors.subText,
                )
                Text(
                    text = "¥" + formatCostYuan(scoped.sumOf { it.costYuan }),
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.text,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    UsageStat(
                        value = formatTokens(scoped.sumOf { it.totalTokens }),
                        label = stringResource(R.string.ai_usage_tokens),
                        modifier = Modifier.weight(1f),
                    )
                    UsageStat(
                        value = scoped.size.toString(),
                        label = stringResource(R.string.ai_usage_calls),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            // 分通道
            AiDesignCard {
                UsageSectionTitle(stringResource(R.string.ai_usage_channel_title))
                val deepSeek = scoped.filter { it.channel == AiChannel.DEEPSEEK.name }
                val zhipu = scoped.filter { it.channel == AiChannel.ZHIPU.name }
                UsageChannelRow(
                    name = "DeepSeek",
                    tokens = deepSeek.sumOf { it.totalTokens },
                    costText = "¥" + formatCostYuan(deepSeek.sumOf { it.costYuan }),
                    fraction = fractionOf(deepSeek, scoped),
                    barColor = palette.strong,
                )
                Spacer(modifier = Modifier.height(12.dp))
                UsageChannelRow(
                    name = stringResource(R.string.ai_usage_zhipu_free),
                    tokens = zhipu.sumOf { it.totalTokens },
                    costText = stringResource(R.string.ai_usage_free),
                    fraction = fractionOf(zhipu, scoped),
                    barColor = palette.primary.copy(alpha = 0.45f),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            // 趋势：近 7/30 天堆叠柱（DeepSeek 实色 + 智谱浅色），点柱看当天
            AiDesignCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f)) {
                        UsageSectionTitle(stringResource(R.string.ai_usage_trend))
                    }
                    AiScopeChip(
                        label = stringResource(R.string.ai_usage_7d),
                        selected = trendDays == 7,
                    ) { trendDays = 7; selectedDay = null }
                    Spacer(modifier = Modifier.width(8.dp))
                    AiScopeChip(
                        label = stringResource(R.string.ai_usage_30d),
                        selected = trendDays == 30,
                    ) { trendDays = 30; selectedDay = null }
                }
                Spacer(modifier = Modifier.height(14.dp))
                val days = remember(records, trendDays) { trendBuckets(records, trendDays) }
                val maxDay = days.maxOfOrNull { it.deepSeekTokens + it.zhipuTokens } ?: 0L
                Row(
                    modifier = Modifier.fillMaxWidth().height(110.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (trendDays == 7) 10.dp else 3.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    days.forEach { day ->
                        val total = day.deepSeekTokens + day.zhipuTokens
                        val heightFraction = if (maxDay > 0) total.toFloat() / maxDay else 0f
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedDay = day.dayStart },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                        ) {
                            if (total > 0) {
                                val barHeight = (90 * heightFraction).coerceAtLeast(4f)
                                val deepFraction = day.deepSeekTokens.toFloat() / total
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(barHeight.dp)
                                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)),
                                    verticalArrangement = Arrangement.Bottom,
                                ) {
                                    if (day.zhipuTokens > 0) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height((barHeight * (1 - deepFraction)).dp)
                                                .background(palette.primary.copy(alpha = 0.4f)),
                                        )
                                    }
                                    if (day.deepSeekTokens > 0) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height((barHeight * deepFraction).dp)
                                                .background(palette.strong),
                                        )
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(SaltTheme.colors.stroke),
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                val detailDay = days.firstOrNull { it.dayStart == selectedDay }
                    ?: days.lastOrNull()
                if (detailDay != null) {
                    Text(
                        text = stringResource(
                            R.string.ai_usage_day_detail,
                            SimpleDateFormat("M/d", Locale.getDefault()).format(detailDay.dayStart),
                            formatTokens(detailDay.deepSeekTokens + detailDay.zhipuTokens),
                            formatCostYuan(detailDay.costYuan),
                        ),
                        fontSize = 12.sp,
                        color = SaltTheme.colors.subText,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            // 按功能分布
            AiDesignCard {
                UsageSectionTitle(stringResource(R.string.ai_usage_feature_title))
                val byFeature = remember(scoped) {
                    scoped.groupBy { it.feature }
                        .map { (feature, list) -> feature to list }
                        .sortedByDescending { (_, list) -> list.sumOf { it.totalTokens } }
                }
                val maxFeature = byFeature.maxOfOrNull { (_, list) ->
                    list.sumOf { it.totalTokens }
                } ?: 0L
                byFeature.forEachIndexed { index, (feature, list) ->
                    if (index > 0) Spacer(modifier = Modifier.height(12.dp))
                    val tokens = list.sumOf { it.totalTokens }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = featureLabel(feature),
                            fontSize = 13.sp,
                            color = SaltTheme.colors.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(96.dp),
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(SaltTheme.colors.background),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(
                                        if (maxFeature > 0) tokens.toFloat() / maxFeature else 0f,
                                    )
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(palette.strong),
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = formatTokens(tokens),
                            fontSize = 12.sp,
                            color = SaltTheme.colors.subText,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            // 输入 / 输出 / 缓存命中拆分
            AiDesignCard {
                UsageSectionTitle(stringResource(R.string.ai_usage_split_title))
                val input = scoped.sumOf { it.promptTokens }
                val output = scoped.sumOf { it.completionTokens }
                val cacheHit = scoped.sumOf { it.cacheHitTokens }
                UsageSplitRow(stringResource(R.string.ai_usage_input), input, input + output)
                Spacer(modifier = Modifier.height(10.dp))
                UsageSplitRow(stringResource(R.string.ai_usage_output), output, input + output)
                Spacer(modifier = Modifier.height(10.dp))
                UsageSplitRow(stringResource(R.string.ai_usage_cache_hit), cacheHit, input)
            }

            Spacer(modifier = Modifier.height(14.dp))
            AiDesignCard {
                UsageSectionTitle(stringResource(R.string.ai_usage_pricing_title))
                Text(
                    text = stringResource(R.string.ai_usage_pricing_body),
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp,
                    color = SaltTheme.colors.subText,
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            AiDesignGhostButton(text = stringResource(R.string.ai_usage_clear)) {
                showClearConfirm = true
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(text = stringResource(R.string.ai_usage_clear_title)) },
            text = { Text(text = stringResource(R.string.ai_usage_clear_body)) },
            confirmButton = {
                TextButton(onClick = {
                    AiUsageStore.clear()
                    showClearConfirm = false
                }) {
                    Text(text = stringResource(R.string.ai_usage_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(text = stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun UsageStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = SaltTheme.colors.text,
            maxLines = 1,
        )
        Text(text = label, fontSize = 12.sp, color = SaltTheme.colors.subText, maxLines = 1)
    }
}

@Composable
private fun UsageSectionTitle(title: String) {
    Text(
        text = title,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = SaltTheme.colors.text,
    )
    Spacer(modifier = Modifier.height(12.dp))
}

private fun fractionOf(part: List<AiUsageRecord>, all: List<AiUsageRecord>): Float {
    val total = all.sumOf { it.totalTokens }
    if (total <= 0) return 0f
    return part.sumOf { it.totalTokens }.toFloat() / total
}

@Composable
private fun UsageChannelRow(
    name: String,
    tokens: Long,
    costText: String,
    fraction: Float,
    barColor: androidx.compose.ui.graphics.Color,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = name,
            fontSize = 13.5.sp,
            color = SaltTheme.colors.text,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = formatTokens(tokens) + " token",
            fontSize = 12.5.sp,
            color = SaltTheme.colors.subText,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = costText,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = SaltTheme.colors.text,
            maxLines = 1,
        )
    }
    Spacer(modifier = Modifier.height(6.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(SaltTheme.colors.background),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(barColor),
        )
    }
}

@Composable
private fun UsageSplitRow(label: String, tokens: Long, base: Long) {
    val palette = LocalAppPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = SaltTheme.colors.text,
            maxLines = 1,
            modifier = Modifier.width(96.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(SaltTheme.colors.background),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (base > 0) (tokens.toFloat() / base).coerceIn(0f, 1f) else 0f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(palette.strong),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = formatTokens(tokens),
            fontSize = 12.sp,
            color = SaltTheme.colors.subText,
            maxLines = 1,
        )
    }
}

private data class TrendDay(
    val dayStart: Long,
    val deepSeekTokens: Long,
    val zhipuTokens: Long,
    val costYuan: Double,
)

/** 近 [days] 天（含今天）按本地自然日分桶。 */
private fun trendBuckets(records: List<AiUsageRecord>, days: Int): List<TrendDay> {
    val today = startOfToday()
    return (days - 1 downTo 0).map { offset ->
        val dayStart = Calendar.getInstance().apply {
            timeInMillis = today
            add(Calendar.DAY_OF_YEAR, -offset)
        }.timeInMillis
        val dayEnd = Calendar.getInstance().apply {
            timeInMillis = dayStart
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        val inDay = records.filter { it.time in dayStart until dayEnd }
        TrendDay(
            dayStart = dayStart,
            deepSeekTokens = inDay.filter { it.channel == AiChannel.DEEPSEEK.name }
                .sumOf { it.totalTokens },
            zhipuTokens = inDay.filter { it.channel == AiChannel.ZHIPU.name }
                .sumOf { it.totalTokens },
            costYuan = inDay.sumOf { it.costYuan },
        )
    }
}

/** 功能 key -> 展示名；Skill 复用已有标题，未知归其他。 */
@Composable
private fun featureLabel(feature: String): String = stringResource(
    when (feature) {
        AiUsageFeature.CHAT -> R.string.ai_usage_feature_chat
        AiUsageFeature.SUMMARY -> R.string.ai_usage_feature_summary
        AiUsageFeature.INSIGHT -> R.string.ai_usage_feature_insight
        AiUsageFeature.DEEP_INSIGHT -> R.string.ai_usage_feature_deep_insight
        AiUsageFeature.YEAR_LETTER -> R.string.ai_usage_feature_year_letter
        AiUsageFeature.TAG -> R.string.ai_usage_feature_tag
        AiUsageFeature.OLD_NOTE -> R.string.ai_feature_old_note_title
        AiUsageFeature.MONTHLY_REVIEW -> R.string.ai_feature_monthly_title
        AiUsageFeature.TODO_DIGEST -> R.string.ai_feature_todo_title
        AiUsageFeature.IMAGE_CARD -> R.string.ai_skill_image_title
        AiUsageFeature.SEMANTIC -> R.string.ai_skill_semantic_title
        AiUsageFeature.TEST -> R.string.ai_usage_feature_test
        "skill:capture-triage" -> R.string.ai_skill_triage_title
        "skill:image-to-card" -> R.string.ai_skill_image_title
        "skill:semantic-recall" -> R.string.ai_skill_semantic_title
        "skill:related-notes" -> R.string.ai_skill_related_title
        "skill:daily-echo" -> R.string.ai_skill_echo_title
        "skill:skill-studio" -> R.string.ai_skill_studio_title
        "skill:theme-threads" -> R.string.ai_skill_thread_title
        "skill:memory-profile" -> R.string.ai_skill_memory_title
        "skill:timeline-review" -> R.string.ai_timeline_title
        else -> R.string.ai_usage_feature_other
    },
)
