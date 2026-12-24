package com.ldlywt.note.ai

import com.ldlywt.note.utils.TopicUtils
import java.util.regex.Matcher

/** 标签生成依据，用于逐条说明「为什么根据这段内容生成这个标签」。 */
enum class TagChangeReason {
    /** DeepSeek 依据正文内容生成 */
    AI_CONTENT,
    /** 正文中出现已有标签，直接复用 */
    REUSED,
    /** 正文命中主题关键词 */
    KEYWORD,
    /** 从正文高频词或首句提取 */
    EXTRACTED,
    /** 正文信息不足，使用兜底标签 */
    FALLBACK,
    /** 小标签精简时复用已有标签 */
    MERGED,
}

/**
 * 一条笔记的标签变更记录：展示「原标签 → 依据正文重新生成的标签」。
 * [from] 为 null 表示该笔记原本没有标签；多个原标签用「、」连接。
 */
data class TagChange(
    val from: String?,
    val to: String,
    val reason: TagChangeReason,
    val sample: String = "",
)

/** 单条笔记按内容重生成标签的计算结果（尚未写库）。 */
data class NoteTagProposal(
    val oldTags: List<String>,
    val body: String,
    val newTag: String,
    val reason: TagChangeReason,
) {
    val changed: Boolean
        get() = oldTags.size != 1 || oldTags.firstOrNull() != newTag
}

/**
 * 内容驱动的标签生成引擎：逐条读取笔记正文（先剥离原有 #标签），
 * 按「复用已有 → 主题关键词 → 正文高频词/首句」的顺序为这条笔记重新生成 1 个短标签。
 *
 * 与旧版「对标签表做同义词映射」不同，本引擎只依据每条笔记的实际内容做判断，
 * 离线即时运行、无需 API Key；配置了 DeepSeek Key 时可由 ViewModel 改用 AI 按正文生成。
 */
object LocalTagOptimizer {

    private data class TopicRule(val tag: String, val words: List<String>)

    /** 主题词表：按正文命中的词频与词长打分，取最贴合内容的一个主题。 */
    private val TOPIC_RULES = listOf(
        TopicRule("工作", listOf("工作", "会议", "项目", "需求", "任务", "加班", "同事", "老板", "上线", "方案", "汇报", "客户", "公司", "职场", "排期", "邮件", "绩效", "面试", "入职", "离职", "述职", "周会", "评审")),
        TopicRule("学习", listOf("学习", "课程", "读书", "看书", "阅读", "书里", "练习", "复习", "考试", "论文", "听课", "笔记", "知识点", "教程", "单词", "刷题")),
        TopicRule("灵感", listOf("灵感", "想法", "点子", "脑洞", "创意", "忽然想到", "突然想到", "闪念", "设想", "构思", "假如")),
        TopicRule("旅行", listOf("旅行", "旅游", "出发", "高铁", "飞机", "酒店", "景点", "攻略", "自驾", "出游", "机票", "民宿", "打卡", "风景", "海边", "爬山")),
        TopicRule("美食", listOf("美食", "咖啡", "餐厅", "吃饭", "午饭", "晚饭", "早餐", "做饭", "外卖", "奶茶", "甜品", "火锅", "菜谱", "烘焙", "小吃", "面馆")),
        TopicRule("健康", listOf("运动", "健身", "跑步", "散步", "睡眠", "体检", "身体", "生病", "吃药", "瑜伽", "拉伸", "医院", "发烧", "感冒", "体重", "作息")),
        TopicRule("生活", listOf("生活", "日常", "家里", "打扫", "整理", "购物", "超市", "快递", "天气", "周末", "搬家", "收纳", "洗衣", "做饭", "居家", "带娃", "遛娃", "接娃", "幼儿园", "开学", "放学", "轮滑", "绘本", "家长", "报名")),
        TopicRule("心情", listOf("心情", "情绪", "开心", "难过", "焦虑", "平静", "放松", "治愈", "感谢", "委屈", "生气", "孤独", "幸福", "压力", "累")),
        TopicRule("待办", listOf("待办", "计划", "要做", "提醒", "清单", "安排", "截止", "明天要", "记得", "别忘了", "日程", "预约")),
        TopicRule("复盘", listOf("复盘", "总结", "反思", "回顾", "周报", "月报", "目标", "进度", "收获", "改进", "教训", "自查")),
        TopicRule("技术", listOf("代码", "程序", "bug", "开发", "接口", "数据库", "编译", "部署", "框架", "算法", "api", "服务器", "调试", "重构", "开源", "github")),
        TopicRule("AI", listOf("ai", "大模型", "deepseek", "提示词", "智能体", "模型", "神经网络", "chatgpt", "claude", "agent", "生成式", "训练")),
        TopicRule("财务", listOf("钱", "花销", "记账", "预算", "工资", "账单", "价格", "买了", "支付", "转账", "存款", "理财", "电费", "房租", "发票")),
        TopicRule("摄影", listOf("拍照", "照片", "相机", "构图", "光影", "胶片", "相册", "镜头", "修图", "取景", "自拍")),
        TopicRule("家人", listOf("妈妈", "爸爸", "家人", "父母", "孩子", "朋友", "聚会", "聊天", "老公", "老婆", "对象", "同学", "生日")),
        TopicRule("产品", listOf("产品", "交互", "体验", "界面", "设计", "原型", "功能", "用户", "页面", "改版", "需求文档", "可用性")),
        TopicRule("宠物", listOf("猫", "狗", "宠物", "铲屎", "遛狗", "猫粮", "狗粮", "喵", "汪")),
        TopicRule("影视", listOf("电影", "剧", "看了", "观影", "纪录片", "动画", "演员", "剧情", "影院", "追剧")),
        TopicRule("音乐", listOf("音乐", "歌", "听歌", "演唱会", "吉他", "钢琴", "播放列表", "专辑", "旋律")),
    )

    /** 从内容中提取时排除的泛词与虚词。 */
    private val STOP_WORDS = listOf(
        "今天", "今天", "明日", "明天", "昨天", "现在", "这个", "那个", "一个", "一些", "一下",
        "我们", "他们", "自己", "就是", "还是", "可以", "已经", "因为", "所以", "但是", "然后",
        "觉得", "感觉", "有点", "非常", "比较", "真的", "这样", "那样", "什么", "怎么", "为什么",
        "记录", "笔记", "随手", "备忘", "关于", "我的", "有关", "以及", "还有", "没有", "不是",
        "开始", "结束", "时候", "之后", "之前", "里面", "上面", "下面", "一点", "很多", "全部",
    ).distinct()

    private val PUNCTUATION = Regex("[\\p{Punct}\\s，。！？；：、（）【】《》“”‘’…—]+")

    /** 去掉正文中的所有 #标签 token，返回纯正文，便于只依据内容生成标签。 */
    fun stripTags(content: String): String {
        val stripped = TopicUtils.pattern.matcher(content).replaceAll("")
        return stripped.lines()
            .joinToString("\n") { line -> line.replace(Regex("[ \t]{2,}"), " ").trim() }
            .trim()
    }

    /** 提取正文中已有的标签（不含前导 #，去重并保留原顺序）。 */
    fun extractTags(content: String): List<String> {
        val matcher: Matcher = TopicUtils.pattern.matcher(content)
        val result = linkedSetOf<String>()
        while (matcher.find()) {
            val raw = matcher.group().removePrefix("#").trim().trim('/')
            if (raw.isNotBlank()) result += raw
        }
        return result.toList()
    }

    /** 用新标签替换原有全部标签并保留正文，返回可直接写库的新内容。 */
    fun rebuildContent(content: String, newTag: String): String {
        val body = stripTags(content)
        return if (body.isBlank()) "#$newTag" else "#$newTag $body"
    }

    /**
     * 为一篇笔记的**纯正文**生成 1 个最贴切的短标签，返回「标签 + 依据」。
     * [existingTags] 仅作为复用候选，最终仍由正文内容决定。
     */
    fun generateFromBody(body: String, existingTags: List<String>): Pair<String, TagChangeReason> {
        val clean = body.replace(Regex("\\s+"), " ").trim()
        val lower = clean.lowercase()
        if (clean.length < 2) return "随记" to TagChangeReason.FALLBACK

        // 1. 主题关键词打分（词频 × 词长加权），取最高分主题
        val bestTopic = topicScores(clean).maxByOrNull { it.value }

        // 2. 内容主题优先：正文命中主题词时按主题归类；
        //    仅当某个已有标签名在正文中出现强度明显更高（说明内容确实围绕它展开）才复用
        val bestReuse = existingTags
            .asSequence()
            .map { it.removePrefix("#").trim().trim('/') }
            .filter { it.length in 1..6 && it.isNotBlank() }
            .map { tag -> tag to countOccurrences(lower, tag.lowercase()) * tag.length }
            .filter { it.second > 0 }
            .maxByOrNull { it.second }

        if (bestReuse != null && (bestTopic == null || bestReuse.second > bestTopic.value * 1.5)) {
            return bestReuse.first to TagChangeReason.REUSED
        }
        if (bestTopic != null) return bestTopic.key to TagChangeReason.KEYWORD

        // 3. 正文高频二字词提取
        val frequent = extractFrequentWord(clean)
        if (frequent != null) return frequent to TagChangeReason.EXTRACTED

        // 4. 首句核心片段
        val firstClause = clean.split(PUNCTUATION)
            .map { it.trim() }
            .firstOrNull { it.length >= 2 }
        if (firstClause != null) {
            var fragment = firstClause.filter { it in '\u4e00'..'\u9fa5' || it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' }
            STOP_WORDS.forEach { fragment = fragment.replace(it, "") }
            fragment = fragment.trim('的', '了', '在', '是', '和', '与')
            if (fragment.length >= 2) return fragment.take(4) to TagChangeReason.EXTRACTED
        }
        return "随记" to TagChangeReason.FALLBACK
    }

    /** 按正文内容为主题词表打分，返回命中主题及得分（词频 × 词长加权）。 */
    fun topicScores(body: String): Map<String, Int> {
        val lower = body.replace(Regex("\\s+"), " ").trim().lowercase()
        if (lower.length < 2) return emptyMap()
        return TOPIC_RULES.associate { rule ->
            rule.tag to rule.words.sumOf { word ->
                countOccurrences(lower, word.lowercase()) * word.length.coerceAtMost(4)
            }
        }.filterValues { it > 0 }
    }

    /** 统计正文中某个已有标签名的出现强度（次数 × 标签长度），用于内容命中判断。 */
    fun mentionScore(body: String, tag: String): Int {
        if (tag.length < 2) return 0
        return countOccurrences(body.lowercase(), tag.lowercase()) * tag.length
    }

    /** 统计正文里的高频二字词，剔除停用词与纯数字。 */
    private fun extractFrequentWord(clean: String): String? {
        val clauses = clean.split(PUNCTUATION).filter { it.length >= 2 }
        val counts = mutableMapOf<String, Int>()
        clauses.forEach { clause ->
            for (i in 0..clause.length - 2) {
                val gram = clause.substring(i, i + 2)
                if (gram.any { it.isDigit() || it !in '\u4e00'..'\u9fa5' }) continue
                if (STOP_WORDS.any { it == gram || it in gram }) continue
                counts[gram] = (counts[gram] ?: 0) + 1
            }
        }
        return counts.filter { it.value >= 2 }.maxByOrNull { it.value }?.key
    }

    private fun countOccurrences(haystack: String, needle: String): Int {
        if (needle.isBlank()) return 0
        var count = 0
        var index = haystack.indexOf(needle)
        while (index >= 0) {
            count++
            index = haystack.indexOf(needle, index + needle.length)
        }
        return count
    }
}
