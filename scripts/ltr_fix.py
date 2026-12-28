import io, os, re

ROOT = 'app/src/main/java/app/wanas'

# 1) LtrText gains an optional fontSize so it can replace every "@username" Text call
p = ROOT + '/ui/LtrText.kt'
s = io.open(p, encoding='utf8').read()
old = u'''fun LtrText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    Text(
        text = ltr(text),
        style = style,
        color = color,
        modifier = modifier,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Left,
    )
}'''
new = u'''fun LtrText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    fontSize: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
) {
    Text(
        text = ltr(text),
        style = if (fontSize == androidx.compose.ui.unit.TextUnit.Unspecified) style else style.copy(fontSize = fontSize),
        color = color,
        modifier = modifier,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Left,
    )
}'''
assert old in s, 'LtrText shape changed'
io.open(p, 'w', encoding='utf8').write(s.replace(old, new, 1))

# 2) every Text("@" + ...) becomes LtrText("@" + ...)
pattern = re.compile(r'Text\((\s*)"@?"\s*\+\s*')
changed = []
for dirpath, _, files in os.walk(ROOT):
    for f in files:
        if not f.endswith('.kt'):
            continue
        path = os.path.join(dirpath, f)
        src = io.open(path, encoding='utf8').read()
        new_src, n = pattern.subn(r'LtrText(\1"@" + ', src)
        if n == 0:
            continue
        # imports
        pkg = re.search(r'^package\s+([\w.]+)', new_src, re.M).group(1)
        if pkg != 'app.wanas.ui' and 'import app.wanas.ui.LtrText' not in new_src:
            idx = new_src.index('\n', new_src.index('package '))
            new_src = new_src[:idx + 1] + '\nimport app.wanas.ui.LtrText\n' + new_src[idx + 1:]
        io.open(path, 'w', encoding='utf8').write(new_src)
        changed.append((path.replace(ROOT + '/', ''), n))

print('LTR_FIX files=%d sites=%d' % (len(changed), sum(n for _, n in changed)))
for rel, n in changed:
    print('  %s x%d' % (rel, n))
