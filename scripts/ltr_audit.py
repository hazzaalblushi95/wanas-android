import io, os, re, sys

root = 'app/src/main/java/app/wanas'
esc = re.compile(r'\\u[0-9A-Fa-f]{4}|\\n|\\t|\\"|\\\\')
latin = re.compile(r'[A-Za-z]')
arabic = re.compile(r'[\u0600-\u06FF]')

pure_latin = []
mixed = []
concat = []

for dirpath, _, files in os.walk(root):
    for f in files:
        if not f.endswith('.kt'):
            continue
        p = os.path.join(dirpath, f)
        src = io.open(p, encoding='utf8').read()
        for m in re.finditer(r'(?<!Ltr)Text\(\s*"((?:[^"\\]|\\.){1,80})"', src):
            lit = esc.sub('', m.group(1)).strip()
            if not lit or not latin.search(lit):
                continue
            line = src[:m.start()].count('\n') + 1
            rel = p.replace(root + '/', '')
            if arabic.search(lit):
                mixed.append((rel, line, lit))
            else:
                pure_latin.append((rel, line, lit))
        for m in re.finditer(r'(?<!Ltr)Text\(\s*"@?"\s*\+\s*[A-Za-z_][\w.]*', src):
            line = src[:m.start()].count('\n') + 1
            rel = p.replace(root + '/', '')
            concat.append((rel, line, ' '.join(m.group(0).split())))

print('LTR_AUDIT pure_latin=%d mixed=%d concat=%d' % (len(pure_latin), len(mixed), len(concat)))
for group, name in ((pure_latin, 'PURE'), (concat, 'CONCAT'), (mixed, 'MIXED')):
    for rel, line, lit in group:
        print('%s %s:%d  %s' % (name, rel, line, lit))
