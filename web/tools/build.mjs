// SPDX-License-Identifier: GPL-3.0-or-later
// Builds dist/polipo.html: one file with everything inside (code, style, font, piano, voice), to open with a double
// click, send or put on a USB stick. Next to it, the two small files that make it installable on a phone when served
// (manifest and service worker). No dependencies: node tools/build.mjs
//
// The bundler is small on purpose: every module becomes a function that returns its exports, and imports are read
// from the modules already run. It understands the import/export forms this project uses, and fails loudly otherwise.
import { readFile, writeFile, mkdir, readdir, copyFile } from "node:fs/promises";
import { dirname, join, relative, resolve } from "node:path";
import { fileURLToPath } from "node:url";

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), "..");
const DIST = join(ROOT, "dist");

async function bundle(entry) {
  const order = [], seen = new Map();
  async function visit(file) {
    if (seen.has(file)) return;
    seen.set(file, null);
    let code = await readFile(file, "utf8");
    const deps = [];
    code = code.replace(/^import\s*\{([^}]*)\}\s*from\s*"([^"]+)";?/gm, (all, names, spec) => {
      const dep = resolve(dirname(file), spec);
      deps.push(dep);
      const parts = names.split(",").map(n => n.trim()).filter(Boolean).map(n => n.replace(/\s+as\s+/, ": "));
      return `const { ${parts.join(", ")} } = __mod[${JSON.stringify(relative(ROOT, dep))}];`;
    });
    if (/^\s*import\s/m.test(code)) throw new Error("unsupported import in " + file);
    const exported = [];
    code = code.replace(/^export\s+(const|let|function|class)\s+([A-Za-z_$][\w$]*)/gm, (all, kind, name) => { exported.push(name); return `${kind} ${name}`; });
    if (/^\s*export\s/m.test(code)) throw new Error("unsupported export in " + file);
    for (const d of deps) await visit(d);
    seen.set(file, true);
    order.push({ id: relative(ROOT, file), code, exported });
  }
  await visit(entry);
  return "(() => {\n\"use strict\";\nconst __mod = {};\n" + order.map(m =>
    `// ---- ${m.id}\n__mod[${JSON.stringify(m.id)}] = (() => {\n${m.code}\nreturn { ${m.exported.join(", ")} };\n})();\n`).join("\n") + "})();";
}

async function assets() {
  const map = {};
  for (const dir of ["piano", "voce", "canzone"]) {
    for (const name of (await readdir(join(ROOT, "assets", dir))).filter(n => n.endsWith(".mp3")).sort()) {
      map[`${dir}/${name}`] = "data:audio/mpeg;base64," + (await readFile(join(ROOT, "assets", dir, name))).toString("base64");
    }
  }
  return map;
}

async function main() {
  await mkdir(DIST, { recursive: true });
  const html = await readFile(join(ROOT, "index.html"), "utf8");
  const font = (await readFile(join(ROOT, "assets", "Baloo2.ttf"))).toString("base64");
  const css = (await readFile(join(ROOT, "src", "style.css"), "utf8"))
    .replace('url("../assets/Baloo2.ttf")', `url(data:font/ttf;base64,${font})`);
  const js = await bundle(join(ROOT, "src", "ui", "app.js"));
  const icon = await readFile(join(ROOT, "icon.svg"), "utf8");
  const sounds = await assets();
  const safe = s => s.replace(/<\/script/gi, "<\\/script");
  const out = html
    .replace('<link rel="stylesheet" href="src/style.css">', () => `<style>\n${css}\n</style>`)
    .replace('<link rel="icon" href="icon.svg" type="image/svg+xml">', () => `<link rel="icon" href="data:image/svg+xml;base64,${Buffer.from(icon).toString("base64")}">`)
    .replace('<script type="module" src="src/ui/app.js"></script>', () =>
      `<script>window.POLIPO_ASSETS = ${JSON.stringify(sounds)};</script>\n<script>\n${safe(js)}\n</script>`);
  if (out.includes('src="src/') || out.includes('href="src/')) throw new Error("something was not inlined");
  await writeFile(join(DIST, "polipo.html"), out);
  await writeFile(join(DIST, "index.html"), out);                 // GitHub Pages opens index.html
  await copyFile(join(ROOT, "manifest.webmanifest"), join(DIST, "manifest.webmanifest"));
  await copyFile(join(ROOT, "icon.svg"), join(DIST, "icon.svg"));
  await copyFile(join(ROOT, "privacy.html"), join(DIST, "privacy.html"));   // the privacy policy linked from the store listing
  const version = Date.now().toString(36);
  await writeFile(join(DIST, "sw.js"), `// SPDX-License-Identifier: GPL-3.0-or-later
// Keeps the page (which carries everything inside) for playing offline once installed.
const CACHE = "polipo-${version}", FILES = ["./", "index.html", "polipo.html", "manifest.webmanifest", "icon.svg"];
self.addEventListener("install", e => e.waitUntil(caches.open(CACHE).then(c => c.addAll(FILES)).then(() => self.skipWaiting())));
self.addEventListener("activate", e => e.waitUntil(caches.keys().then(keys => Promise.all(keys.filter(k => k !== CACHE).map(k => caches.delete(k)))).then(() => self.clients.claim())));
self.addEventListener("fetch", e => e.respondWith(caches.match(e.request).then(hit => hit || fetch(e.request))));
`);
  console.log(`dist/polipo.html ${(out.length / 1024 / 1024).toFixed(2)} MB`);
}

main().catch(e => { console.error(e.message); process.exit(1); });
