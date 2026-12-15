"""Build website/privacy.html from darkproof/store/privacy-policy.md (the single source).

Run after editing the policy:
    uv run --with markdown python scripts/darkproof-website.py
"""
import pathlib
import markdown

ROOT = pathlib.Path(__file__).resolve().parent.parent
md = (ROOT / "darkproof/store/privacy-policy.md").read_text(encoding="utf-8")
body = markdown.markdown(md, extensions=["tables", "toc", "sane_lists"])

page = f"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Privacy policy: DarkProof Intelligence</title>
<meta name="description" content="What DarkProof Intelligence does with your information: everything stays on your phone.">
<link rel="canonical" href="https://darkproof.ai/privacy">
<link rel="icon" href="/logo.svg" type="image/svg+xml">
<meta name="theme-color" content="#0b0f1a">
<link rel="stylesheet" href="/style.css">
</head>
<body>
<header class="top">
  <div class="wrap">
    <a class="brand" href="/"><img src="/logo.svg" alt="" width="30" height="37">DarkProof Intelligence</a>
    <nav class="links"><a href="/#features">Features</a><a href="/#download">Download</a>
      <a href="https://github.com/actudoran8-source/DarkProof-Intelligence">GitHub</a></nav>
  </div>
</header>
<main class="doc">
<!-- Generated from darkproof/store/privacy-policy.md by scripts/darkproof-website.py. Edit the .md, not this file. -->
{body}
</main>
<footer><div class="wrap"><div><span class="clean">This site doesn't track you:</span> no cookies, no analytics, no third-party scripts or fonts.</div>
<div><a href="/">darkproof.ai</a></div></div></footer>
</body>
</html>
"""
(ROOT / "website/privacy.html").write_text(page, encoding="utf-8")
print("wrote website/privacy.html,", len(page), "bytes")
