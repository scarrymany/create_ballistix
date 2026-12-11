"""Extracts Ponder scene titles and texts (in registration order) from CBPonderScenes.java."""
import os, re

SRC = os.path.join(os.path.dirname(__file__), "..", "src", "main", "java", "com", "scarrymany", "createballistix",
                   "compat", "ponder", "CBPonderScenes.java")


def _unescape(s):
    return s.encode().decode("unicode_escape")


def scenes():
    src = open(SRC, encoding="utf-8").read()
    methods = re.split(r"\n\tpublic static void ", src)[1:]
    out = []
    for m in methods:
        title = re.search(r'scene\.title\("([^"]+)",\s*"((?:[^"\\]|\\.)*)"\)', m)
        if not title:
            continue
        arrays = {}
        for name, body in re.findall(r'String\[\] (\w+) = \{(.*?)\};', m, re.S):
            arrays[name] = [_unescape(x) for x in re.findall(r'"((?:[^"\\]|\\.)*)"', body)]
        texts = []
        for lit, arr in re.findall(r'\.text\((?:"((?:[^"\\]|\\.)*)"|(\w+)\[\w+\])', m):
            if arr:
                texts.extend(arrays[arr])
            else:
                texts.append(_unescape(lit))
        out.append((title.group(1), _unescape(title.group(2)), texts))
    return out


if __name__ == "__main__":
    for sid, header, texts in scenes():
        print(f"== {sid}: {header}")
        for i, t in enumerate(texts, 1):
            print(f"  {i}: {t}")
