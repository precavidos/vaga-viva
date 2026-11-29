# Vídeo de submissão

O vídeo de pitch do Vaga Viva, feito a partir de `docs/roteiro-video.md` com o runtime do [motionmaxxing](https://github.com/Tejashmakwana/motionmaxxing) (GSAP, um quadro por vez, renderizado num navegador headless e codificado com ffmpeg).

| Arquivo | O que é |
| --- | --- |
| `index.html` | O filme inteiro: as 5 cenas numa linha do tempo, as legendas e as propriedades (`PROPS`: números do piloto e URLs). |
| `audio/C1.wav` … `C5.wav` | A narração de cada cena. `C4a` e `C4b` são a cena 4 cortada antes dos números, para caber o silêncio. |
| `audio/words.json` | O tempo de cada palavra da narração (faster-whisper). As legendas seguem esses tempos. |
| `audio/sfx/` | Os três efeitos (tic, tom subindo, whoosh), sintetizados com ffmpeg. |
| `audio/music.wav` | A trilha: eletrônica e calma, 90 BPM, sintetizada por `tools-music.py`. Para 0,5 s antes dos números do piloto e termina numa nota longa. |
| `audio/events.json`, `audio/mix.wav` | Onde cada efeito entra, e a mixagem final (−14 LUFS, −1 dBTP). |
| `assets/` | `rec01.mp4` e `rec08.mp4` (gravados por `tools-record.mjs`), capturas do GitHub (`assets/cap/`), imagens de `site/media` e os ícones. |
| `subtitles.pt-BR.srt` | As mesmas legendas em português, numa trilha separada. Gere de novo com `node tools-srt.mjs`. |
| `runtime/` | O runtime do motionmaxxing (`motion.js` + GSAP), copiado sem alterações. Só as partes que o filme carrega ficam no Git. |

`audio/music.wav` e `audio/mix.wav` (29 MB cada) e o mp4 final ficam fora do Git. Os dois primeiros saem dos comandos abaixo.

## Renderizar

Precisa de Node 22+, ffmpeg, Python 3 e um Chrome ou Edge. Com o motionmaxxing em `~/.claude/skills/motionmaxxing`:

```powershell
$env:CHROME_PATH = "C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
python tools-music.py
python ~/.claude/skills/motionmaxxing/scripts/mix.py --duration 153 --out audio/mix.wav --vo audio/C1.wav@0.5 --vo audio/C2.wav@20.4 --vo audio/C3.wav@55.4 --vo audio/C4a.wav@95.4 --vo audio/C4b.wav@108.8 --vo audio/C5.wav@122.4 --events audio/events.json --music audio/music.wav --music-gain -17 --duck-db 4
node ~/.claude/skills/motionmaxxing/scripts/render.mjs index.html vaga-viva-pitch.mp4 --audio audio/mix.wav
```

Para conferir só alguns instantes, sem renderizar tudo: `node .../render.mjs index.html --still 24.5,83.5,147 stills`.

## Gravações e capturas

`tools-record.mjs` grava as telas do produto num Edge/Chrome headless em 1440 × 900 (página de 1152 × 720 com zoom de 125%), com cursor desenhado:

- `node tools-record.mjs rec01` grava `assets/rec01.mp4` na **demo pública**. O script cola o link de uma vaga júnior real da Gupy ("Desenvolvedor API Júnior"), monta o plano, marca 18+ e para no clique em **Criar meu repositório no GitHub**, antes do login. Para o vídeo não expor a empresa, o script tira o nome dela do texto que a demo devolve para o link, antes de a página mostrar esse texto. O plano não muda, porque depende só das competências. No `index.html`, o link no campo também aparece desfocado. Teste o link antes de gravar de novo, porque a vaga pode fechar.
- `node tools-record.mjs rec08` grava `assets/rec08.mp4` com as páginas reais do professor (`src/main/resources`), servidas no endereço da demo. Só as respostas de `/api/*` são simuladas, com a turma de demonstração de `scripts/turma-demonstracao.sql` no plano dessa mesma vaga. A barra do topo mostra **Minhas turmas**, e o link de convite é `vaga-viva-49kj.onrender.com/join/demovv2026`.

O resto vem do repositório [`davsilvam/vaga-viva-clinic-scheduling`](https://github.com/davsilvam/vaga-viva-clinic-scheduling), criado pelo Vaga Viva: README, issues e Actions. As missões 1 a 4 dele são as mesmas do plano da vaga gravada. A lista mostra as seis issues, mas as missões 5 e 6 desse repositório vieram de outro plano, por isso aparecem desfocadas, e os selos marcam só da 1 à 4. A revisão (`revisao4.png`), as perguntas e a dica vêm de `site/media`, e o ataque é o [PR 16 da bateria](https://github.com/precavidos/vaga-viva-bateria/pull/16).

O "🎉 Missão 1 concluída" da cena 3 é uma reconstrução em HTML. O texto segue `ReviewComment.java`, e a missão (Cadastro de pacientes, 3/5 → 5/5) continua a revisão mostrada antes.

Os ícones das tecnologias vêm do [Simple Icons](https://simpleicons.org) (`assets/icons/icons.js`, CC0), e cada marca pertence ao seu dono.

## Revisão da última renderização

Números do `look.py` e do `lint.mjs` do motionmaxxing, em `vaga-viva-pitch.mp4` (2:33):

- **G0** passa: 153,00 s, com áudio. **G2** passa: nenhum trecho de mais de 3 quadros parados. **G3** passa: o quadro final fica parado 0,77 s.
- **G5** (lint) falha em dois pontos, os dois revisados à mão. O selo "6" dos badges das issues fica perto da borda, mas faz parte da tela capturada. A barra de título do navegador aparece em zoom aos 74,6 s.
- Áudio: −14,1 LUFS, pico de −0,8 dBTP depois do AAC. A trilha fica cerca de 17 a 18 dB abaixo da fala e baixa mais 4 dB enquanto alguém fala. Ela foi sintetizada no próprio repositório, porque não havia chave do ElevenLabs. Os 0,86 s de silêncio no fim são o final da nota longa.
- O movimento médio entre quadros fica abaixo da faixa dos filmes de referência, porque o vídeo segura bastante tempo em telas reais para dar tempo de ler.

Diferenças em relação ao roteiro: a narração gravada é mais curta (2:33). A cena 2 corta no clique em "Criar meu repositório" e vai direto ao repositório, sem a tela "pronto", porque criar o repositório exige login no GitHub. Na cena 3, a seta roxa virou um movimento de câmera do diff até a revisão. Não há marca fixa no canto: o logo vem na própria gravação.
