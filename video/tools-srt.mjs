// Writes subtitles.pt-BR.srt from the SUBS table and caption logic in index.html (same cues as the burned-in captions).
import fs from 'node:fs';
const html = fs.readFileSync(new URL('./index.html', import.meta.url), 'utf8');
const a = html.indexOf('const SUBS = ['), b = html.indexOf('CUES.forEach((c) => {');
const CUES = new Function(html.slice(a, b) + '; return CUES;')();
const ts = (s) => { const ms = Math.round(s * 1000), h = Math.floor(ms / 3600000), m = Math.floor(ms / 60000) % 60, sec = Math.floor(ms / 1000) % 60;
  return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}:${String(sec).padStart(2, '0')},${String(ms % 1000).padStart(3, '0')}`; };
fs.writeFileSync(new URL('./subtitles.pt-BR.srt', import.meta.url), CUES.map((c, i) => `${i + 1}\n${ts(c.start)} --> ${ts(c.end)}\n${c.lines.join('\n')}\n`).join('\n'));
console.log(CUES.length + ' cues; longest line ' + Math.max(...CUES.flatMap((c) => c.lines.map((l) => l.length))));
