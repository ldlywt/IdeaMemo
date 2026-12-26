#!/usr/bin/env python3
"""把 Android 资源同步为 Compose Multiplatform Resources（阶段 3）。

背景
----
阶段 3 起，Composable 里的文案走 shared 的 CMP Resources
（`Res.string.*` / `Res.drawable.*`），桌面与 Android 共用同一份。
但 Android 侧仍有非 Composable 的取文案点（`R.string.x.str`、
`context.getString(R.string.x)`，共约 180 处，分布在 Toast/回调/DI 等
非组合上下文），CMP 的 `getString` 是 suspend 且按进程 Locale 取值，
无法在不改变 Android 行为（AppCompat 应用内语言）的前提下直接替换；
这批引用点留待阶段 5 页面进 commonMain 时一并消除。

因此现阶段 `app/src/main/res/values*/strings.xml` 仍是文案的编辑源，
本脚本把它生成到 `shared/src/commonMain/composeResources/`。
改文案时：先改 app 的 strings.xml，再跑本脚本，不要手改生成文件。
阶段 5 删除 app 文案后，本脚本随之退役（composeResources 转为编辑源）。

转换规则
--------
- 目录：values -> values（英文默认）、values-zh-rCN -> values-zh-rCN
  且复制一份 values-zh（无地区限定的 zh 回退简体，避免 CMP 在
  zh / zh-SG 等 Locale 下因简繁两份并存无法选择而回退英文）、
  values-zh-rTW -> values-zh-rTW 且复制一份 values-zh-rHK
  （locales_config 声明了 zh-HK，繁体用户不应回退英文/简体）。
- app_name 在 app 侧是 translatable=false、只在默认 values 里；
  生成时给每个语言目录都补一份同值，保证各 Locale 都能解析。
- CMP 只替换 %N$s / %N$d 占位符：%2$.1f 改为 %2$s，
  调用点预先用 String.format("%.1f") 格式化（StatisticsPage）。
- CMP 只反转义 \\n \\t \\uXXXX \\\\：Android 的 \\' \\" 会原样显示，
  生成时去掉反斜杠（XML 文本里 ' 与 " 本就合法，渲染文案不变）。
- drawable：app 的 vector XML 复制到 composeResources/drawable，
  去掉 CMP 不支持的 Android 资源引用（@android:color/black、
  ?attr/colorControlNormal）；ic_launcher / pic_thinking 的 PNG
  一并复制（桌面/关于页后续使用）。app 侧只保留 Android 专有引用
  的 ic_quick_memo（悬浮球/通知小图标）与 mipmap 启动图标。
"""
import pathlib
import re
import shutil
import sys
import xml.etree.ElementTree as ET
from xml.sax.saxutils import escape

ROOT = pathlib.Path(__file__).resolve().parent.parent
APP_RES = ROOT / "app/src/main/res"
OUT = ROOT / "shared/src/commonMain/composeResources"

# (app 目录, [生成目录...])
LOCALES = [
    ("values", ["values"]),
    ("values-zh-rCN", ["values-zh-rCN", "values-zh"]),
    ("values-zh-rTW", ["values-zh-rTW", "values-zh-rHK"]),
]

HEADER = (
    "<!-- 由 tools/sync-compose-resources.py 从 app/src/main/res 生成，勿手改。 -->\n"
)


def convert_value(text: str) -> str:
    text = text.replace("%2$.1f", "%2$s")
    text = text.replace("\\'", "'").replace('\\"', '"')
    return text


def sync_strings() -> None:
    parsed = {}
    for app_dir, _ in LOCALES:
        root = ET.parse(APP_RES / app_dir / "strings.xml").getroot()
        parsed[app_dir] = [(e.get("name"), e.text or "") for e in root]

    default_keys = {k for k, _ in parsed["values"]}
    for app_dir, _ in LOCALES[1:]:
        keys = {k for k, _ in parsed[app_dir]}
        missing = default_keys - keys - {"app_name"}
        extra = keys - default_keys
        if missing or extra:
            sys.exit(f"{app_dir} key 不一致 missing={sorted(missing)} extra={sorted(extra)}")

    for app_dir, out_dirs in LOCALES:
        entries = list(parsed[app_dir])
        if "app_name" not in {k for k, _ in entries}:
            entries.insert(0, ("app_name", "IdeaMemo"))
        lines = [HEADER, "<resources>\n"]
        for name, value in entries:
            lines.append(
                f'    <string name="{name}">{escape(convert_value(value))}</string>\n'
            )
        lines.append("</resources>\n")
        content = "".join(lines)
        for out_dir in out_dirs:
            dest = OUT / out_dir / "strings.xml"
            dest.parent.mkdir(parents=True, exist_ok=True)
            dest.write_text(content, encoding="utf-8")
            print(f"strings: {app_dir} -> {out_dir} ({len(entries)} 条)")


def sync_drawables() -> None:
    dest_dir = OUT / "drawable"
    dest_dir.mkdir(parents=True, exist_ok=True)
    # app 侧已删除的 vector 以 shared 为唯一副本：只从 app 复制仍存在的，
    # 不删除 shared 里已有的，避免重跑脚本时把已迁移文件弄丢。
    for src in sorted((APP_RES / "drawable").glob("*.xml")):
        text = src.read_text(encoding="utf-8")
        text = text.replace("@android:color/black", "#FF000000")
        text = re.sub(r'\s*android:tint="\?attr/[^"]*"', "", text)
        if "@android:" in text or "?attr" in text:
            sys.exit(f"{src.name} 仍含 CMP 不支持的 Android 资源引用")
        (dest_dir / src.name).write_text(text, encoding="utf-8")
        print(f"drawable: {src.name}")
    for name in ("ic_launcher.png", "pic_thinking.png"):
        src = APP_RES / "mipmap-xxhdpi" / name
        if src.exists():
            shutil.copyfile(src, dest_dir / name)
            print(f"drawable: {name}")


if __name__ == "__main__":
    sync_strings()
    sync_drawables()
