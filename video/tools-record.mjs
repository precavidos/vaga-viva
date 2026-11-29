// Records the product screens the film needs (roteiro "Gravações necessárias"), in a headless Chrome/Edge
// at 1440 x 900 (a 1152 x 720 page at 125 % zoom), with a drawn cursor, through the DevTools screencast.
//
//   node tools-record.mjs rec01   the live demo: paste a real Gupy posting link, build the plan, press "Criar meu repositório"
//   node tools-record.mjs rec08   the teacher's pages served from this repo (src/main/resources) on the demo's address,
//                                 with /api/* answered by the demonstration class of scripts/turma-demonstracao.sql
//
// Needs CHROME_PATH (or Chrome installed) and the motionmaxxing skill in ~/.claude/skills/motionmaxxing.
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { execFileSync } from 'node:child_process';
import { pathToFileURL } from 'node:url';

const SKILL = path.join(os.homedir(), '.claude', 'skills', 'motionmaxxing');
const { launchChrome } = await import(pathToFileURL(path.join(SKILL, 'scripts', '_cdp.mjs')).href);

const HERE = path.dirname(new URL(import.meta.url).pathname.replace(/^\/([A-Za-z]:)/, '$1'));
const RES = path.join(HERE, '..', 'src', 'main', 'resources');
const DEMO = 'https://vaga-viva-49kj.onrender.com';
const POSTING_LINK = 'https://gruposysmap.gupy.io/jobs/11004566';
const which = process.argv[2];
if (!['rec01', 'rec08'].includes(which)) { console.error('usage: node tools-record.mjs rec01|rec08'); process.exit(2); }

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const CURSOR = `addEventListener('DOMContentLoaded', () => {
  const c = document.createElement('div');
  c.style.cssText = 'position:fixed;left:0;top:0;z-index:2147483647;pointer-events:none;transform:translate(-200px,-200px)';
  c.innerHTML = '<svg width="24" height="30" viewBox="0 0 22 28" style="transform-origin:2px 2px;transition:transform .08s"><path d="M2 2 L2 22 L7.5 17 L11 25 L14.5 23.5 L11 15.8 L18 15.8 Z" fill="#111" stroke="#fff" stroke-width="1.6" stroke-linejoin="round"/></svg>';
  document.documentElement.appendChild(c);
  addEventListener('mousemove', (e) => { c.style.transform = 'translate(' + (e.clientX - 2) + 'px,' + (e.clientY - 2) + 'px)'; }, true);
  addEventListener('mousedown', () => { c.firstChild.style.transform = 'scale(.82)'; }, true);
  addEventListener('mouseup', () => { c.firstChild.style.transform = ''; }, true);
});`;

const browser = await launchChrome({ width: 1440, height: 900 });
const page = await browser.newPage({ width: 1152, height: 720 });
const send = page.send;
await page.setViewport(1152, 720, 1.25);
await send('Emulation.setFocusEmulationEnabled', { enabled: true });
await send('Emulation.setEmulatedMedia', { features: [{ name: 'prefers-color-scheme', value: 'light' }, { name: 'prefers-reduced-motion', value: 'no-preference' }] });
await send('Page.enable');
await send('Page.addScriptToEvaluateOnNewDocument', { source: CURSOR });

// ---- mocked origin for rec08 ----
if (which === 'rec08') {
  const api = demoClass();
  await send('Fetch.enable', { patterns: [{ urlPattern: DEMO + '/*' }] });
  page.on('Fetch.requestPaused', async ({ requestId, request }) => {
    const u = new URL(request.url);
    let body, type = 'text/html; charset=utf-8', status = 200;
    const json = (v) => { body = JSON.stringify(v); type = 'application/json'; };
    if (u.pathname === '/api/me') json({ login: 'davsilvam', teaches: true, companyWatch: false });
    else if (u.pathname === '/api/classrooms') json([{ id: api.id, name: api.dashboard.name, joinCode: 'demovv2026', students: 7 }]);
    else if (u.pathname === `/api/classrooms/${api.id}/dashboard`) json(api.dashboard);
    else if (u.pathname.startsWith(`/api/classrooms/${api.id}/students/`)) json(api.student(decodeURIComponent(u.pathname.split('/').pop())));
    else if (u.pathname.startsWith('/api/')) { status = 404; json({ status: 404 }); }
    else if (u.pathname === '/') body = fs.readFileSync(path.join(RES, 'static', 'index.html'));
    else if (u.pathname === '/classrooms') body = fs.readFileSync(path.join(RES, 'pages', 'classrooms.html'));
    else if (u.pathname.startsWith('/classrooms/')) body = fs.readFileSync(path.join(RES, 'pages', 'classroom.html'));
    else {
      const f = path.join(RES, 'static', u.pathname);
      if (fs.existsSync(f)) { body = fs.readFileSync(f); type = f.endsWith('.css') ? 'text/css' : f.endsWith('.js') ? 'text/javascript' : 'application/octet-stream'; }
      else { status = 404; body = ''; }
    }
    await send('Fetch.fulfillRequest', { requestId, responseCode: status, responseHeaders: [{ name: 'Content-Type', value: type }], body: Buffer.from(body).toString('base64') }).catch(() => {});
  });
}

// ---- rec01: the posting is real, but the film does not name the company: its name is taken out of the text the
// demo returns for the link, before the page shows it (the plan only depends on the skills, which stay untouched)
if (which === 'rec01') {
  await send('Fetch.enable', { patterns: [{ urlPattern: DEMO + '/api/job-postings/text-from-url', requestStage: 'Response' }] });
  page.on('Fetch.requestPaused', async ({ requestId }) => {
    const r = await send('Fetch.getResponseBody', { requestId });
    const raw = r.base64Encoded ? Buffer.from(r.body, 'base64').toString('utf8') : r.body;
    const data = JSON.parse(raw);
    if (typeof data.text === 'string') {
      data.text = data.text
        .replace(/No Grupo SysMap\s*[–-][^–-]*[–-]\s*acreditamos/, 'Aqui, acreditamos')
        .replace(/Grupo SysMap|SysMap Solutions|SysMap|TriggoLabs|triggo\.ai|Triggo/gi, 'a empresa');
    }
    await send('Fetch.fulfillRequest', { requestId, responseCode: 200, responseHeaders: [{ name: 'Content-Type', value: 'application/json' }], body: Buffer.from(JSON.stringify(data)).toString('base64') });
  });
}

// ---- screencast ----
const out = path.join(HERE, 'rec', which);
fs.rmSync(out, { recursive: true, force: true }); fs.mkdirSync(out, { recursive: true });
const frames = [];
page.on('Page.screencastFrame', async ({ data, metadata, sessionId }) => {
  const f = path.join(out, String(frames.length).padStart(5, '0') + '.jpg');
  fs.writeFileSync(f, Buffer.from(data, 'base64'));
  frames.push({ f, t: metadata.timestamp });
  send('Page.screencastFrameAck', { sessionId }).catch(() => {});
});

// ---- input helpers ----
let mouse = { x: 900, y: 640 };
async function moveTo(x, y, ms = 700) {
  const n = Math.max(2, Math.round(ms / 16)), a = { ...mouse };
  for (let i = 1; i <= n; i++) {
    const k = i / n, e = 1 - Math.pow(1 - k, 3);
    mouse = { x: a.x + (x - a.x) * e, y: a.y + (y - a.y) * e };
    await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: mouse.x, y: mouse.y });
    await sleep(16);
  }
}
async function press(release = true) {
  await send('Input.dispatchMouseEvent', { type: 'mousePressed', x: mouse.x, y: mouse.y, button: 'left', clickCount: 1 });
  await sleep(110);
  if (release) await send('Input.dispatchMouseEvent', { type: 'mouseReleased', x: mouse.x, y: mouse.y, button: 'left', clickCount: 1 });
}
async function wheel(dy, ms = 900) {
  const n = Math.round(ms / 16);
  for (let i = 0; i < n; i++) { await send('Input.dispatchMouseEvent', { type: 'mouseWheel', x: mouse.x, y: mouse.y, deltaX: 0, deltaY: dy / n }); await sleep(16); }
}
// centre of the smallest visible element matching `sel` whose text contains `text`, scrolled into view if asked
async function find(sel, text = '', { scroll = false } = {}) {
  for (let tries = 0; tries < 120; tries++) {
    const r = await page.eval(`(() => {
      const els = [...document.querySelectorAll(${JSON.stringify(sel)})].filter((e) => (e.textContent || e.value || e.getAttribute('aria-label') || '').includes(${JSON.stringify(text)}) && e.getClientRects().length);
      els.sort((a, b) => a.textContent.length - b.textContent.length);
      const e = els[0]; if (!e) return null;
      ${scroll ? "e.scrollIntoView({ block: 'center', behavior: 'smooth' });" : ''}
      const b = e.getBoundingClientRect(); return { x: b.left + b.width / 2, y: b.top + b.height / 2, w: b.width, h: b.height };
    })()`);
    if (r) { if (scroll) { await sleep(900); return find(sel, text); } return r; }
    await sleep(250);
  }
  throw new Error(`not found: ${sel} "${text}"`);
}
async function click(sel, text, opts = {}) { const r = await find(sel, text, opts); await moveTo(r.x, r.y, opts.ms ?? 650); await sleep(opts.park ?? 220); await press(opts.release ?? true); return r; }

async function go(url) {
  await send('Page.navigate', { url });
  await page.eval('new Promise((r) => document.readyState === "complete" ? r() : addEventListener("load", r))').catch(() => {});
  await page.eval('document.fonts.ready.then(() => true)').catch(() => {});
}

try {
  if (which === 'rec01') {
    await go(DEMO + '/');
    await sleep(1500);
    await send('Page.startScreencast', { format: 'jpeg', quality: 92, maxWidth: 1440, maxHeight: 900, everyNthFrame: 1 });
    await moveTo(720, 520, 400); await sleep(600);
    await click('textarea', '');
    await sleep(350);
    await send('Input.insertText', { text: POSTING_LINK });         // pasted, not typed
    await sleep(1100);
    await click('button', 'Montar meu plano', { park: 300 });
    await page.eval(`new Promise((r) => { const t = setInterval(() => { if (document.body.innerText.includes('Seu plano tem')) { clearInterval(t); r(); } }, 200); setTimeout(r, 60000); })`);
    await sleep(2600);
    await moveTo(880, 420, 600);
    await wheel(520, 1400); await sleep(1800);
    await wheel(520, 1400); await sleep(1600);
    await click('label', '18 anos', { scroll: true });
    await sleep(700);
    await click('button', 'Criar meu repositório', { release: false, park: 450 });   // cut on the press, before the GitHub sign-in
    await sleep(350);
  } else {
    await go(DEMO + '/');
    await sleep(1800);
    await send('Page.startScreencast', { format: 'jpeg', quality: 92, maxWidth: 1440, maxHeight: 900, everyNthFrame: 1 });
    await moveTo(640, 360, 300); await sleep(700);
    await click('a', 'Minhas turmas', { ms: 800, park: 350 });
    await sleep(2200);
    await click('a', 'Turma de demonstração', { ms: 700, park: 300 });
    await sleep(2600);
    await moveTo(700, 560, 900); await sleep(900);
    await click('button', 'Travados', { ms: 700, park: 350 });
    await sleep(1600);
    await moveTo(760, 520, 500);
    await wheel(330, 1100); await sleep(1500);
    await click('button', 'Carla', { ms: 800, park: 350 });
    await sleep(5200);
  }
} finally {
  await send('Page.stopScreencast').catch(() => {});
  await sleep(300);
  await browser.close();
}

// ---- frames (variable rate) -> 30 fps mp4 ----
const list = frames.map((fr, i) => `file '${fr.f.replace(/\\/g, '/')}'\nduration ${((frames[i + 1]?.t ?? fr.t + 0.8) - fr.t).toFixed(4)}`).join('\n') + `\nfile '${frames.at(-1).f.replace(/\\/g, '/')}'\n`;
fs.writeFileSync(path.join(out, 'list.txt'), list);
const mp4 = path.join(HERE, 'assets', which + '.mp4');
execFileSync('ffmpeg', ['-v', 'error', '-y', '-f', 'concat', '-safe', '0', '-i', path.join(out, 'list.txt'), '-vf', 'fps=30,scale=1440:900:flags=lanczos,format=yuv420p', '-c:v', 'libx264', '-crf', '16', '-preset', 'slow', mp4]);
console.log(`${which}: ${frames.length} frames -> ${mp4}`);

// The demonstration class of scripts/turma-demonstracao.sql, on the plan the demo builds for the SysMap posting.
function demoClass() {
  const id = '3f1c2a8e-5b7d-4c9a-9e21-6d0b7a4f8c11';
  const M = [['patients-api', 'Cadastro de pacientes', 5], ['persistence', 'Pacientes no banco de dados', 4], ['input-validation', 'Validação e mensagens de erro', 6],
    ['pagination', 'Listagem paginada de consultas', 5], ['ci-pipeline', 'Pipeline de integração contínua', 3], ['scheduling-rules', 'Regras de agendamento', 6]];
  const S = [  // login, name, mission index (-1 = completed), status, days on mission, reason, passed on current, failing, question, hints, prs
    ['demo-ana', 'Ana', -1, 'COMPLETED', 0, 'todas as missões passando', null, [], null, 0, 2],
    ['demo-bruno', 'Bruno', 5, 'ADVANCING', 1, 'há 1 dia na missão', 4, [['rejectsOverlappingAppointments', 'esperava 409 para uma consulta sobreposta, veio 201']], 'O que define que duas consultas do mesmo profissional se sobrepõem?', 0, 1],
    ['demo-carla', 'Carla', 3, 'STUCK', 4, '4 dias na missão 4, 3 PRs nesse período', 2, [['listsNewestFirst', 'esperava a consulta mais recente primeiro, veio a mais antiga'], ['countsTotalPages', 'esperava 3 páginas no total, veio 1']], 'Quando duas consultas caem no mesmo dia, o que decide qual vem primeiro?', 2, 3],
    ['demo-diego', 'Diego', 1, 'IDLE', 6, 'sem atividade há 6 dias', 1, [['apiReadsFromDatabase', 'esperava o nome que está no banco']], 'De onde a API lê os pacientes hoje, e de onde o contrato diz que deveria ler?', 0, 1],
    ['demo-elisa', 'Elisa', 4, 'ADVANCING', 0, 'hoje', 1, [['runsOnPullRequest', 'esperava o workflow ci.yml disparando em pull_request']], 'Em quais eventos do GitHub o seu workflow precisa rodar?', 0, 1],
    ['demo-felipe', 'Felipe', 1, 'STUCK', 3, '3 dias na missão 2, 4 PRs nesse período', 2, [['apiWritesToDatabase', 'esperava encontrar na tabela patients a linha com id 17'], ['updateAndDeleteReachDatabase', 'esperava 0 linhas depois de remover, veio 1']], 'Quando a API remove um paciente, o que precisa acontecer com a linha na tabela?', 3, 4],
    ['demo-gabriela', 'Gabriela', 0, 'ADVANCING', 1, 'há 1 dia na missão', 3, [['updatesAPatient', 'esperava status 200 ao alterar o paciente, veio 405']], 'O que acontece quando um endpoint existe para um verbo HTTP e não para outro?', 1, 1],
  ];
  const tests = (mi, cur) => M.map(([mid, , total], i) => ({ order: i + 1, missionId: mid, passed: mi < 0 || i < mi ? total : i === mi ? cur : 0, total }));
  const card = (s) => ({ login: s[0], displayName: s[1], status: s[3], daysOnMission: s[4], missionOrder: s[2] < 0 ? 6 : s[2] + 1,
    missionTitle: s[2] < 0 ? 'Projeto concluído' : M[s[2]][1], reason: s[5], tests: tests(s[2], s[6]) });
  const counts = { stuck: 0, idle: 0, advancing: 0, completed: 0 };
  S.forEach((s) => { counts[{ STUCK: 'stuck', IDLE: 'idle', ADVANCING: 'advancing', COMPLETED: 'completed' }[s[3]]]++; });
  const columns = M.map(([mid, title], i) => ({ order: i + 1, missionId: mid, title, students: S.filter((s) => s[2] === i).map(card) }));
  columns.push({ order: null, missionId: null, title: 'Concluído', students: S.filter((s) => s[2] < 0).map(card) });
  return {
    id,
    dashboard: { id, name: 'Turma de demonstração', archetypeName: 'Java e Spring Boot', inviteUrl: '/join/demovv2026', counts, columns },
    student(login) {
      const s = S.find((x) => x[0] === login);
      return { ...card(s), repositoryUrl: 'https://github.com/demo-vaga-viva/' + login, failingTests: s[7].map(([name, message]) => ({ name, message })),
        lastReviewerQuestion: s[8], hintsOnMission: s[9], lastPullRequestUrl: 'https://github.com/demo-vaga-viva/' + login + '/pull/1' };
    },
  };
}
