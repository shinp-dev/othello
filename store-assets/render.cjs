// Offline publisher artwork. Animal originals are preserved under source/ outside the Android package.
const sharp = require('sharp');
const { readFileSync } = require('node:fs');
process.chdir(__dirname);
const web = '../landing-page/public/images';
const photo = animal => 'data:image/webp;base64,' + readFileSync(
  'source/animal_' + animal + '.webp'
).toString('base64');

const discStyles = `
  i { position:absolute; display:block; border-radius:50%; aspect-ratio:1;
      background:radial-gradient(ellipse at 27% 15%,#646b69,#1d2424 50%,#080b0a 87%);
      box-shadow:0 0 0.6px 1px #0008,inset 1px 2px 3px #ffffff59,0 var(--rim) #060908,0 calc(var(--rim)*1.8) calc(var(--rim)*1.6) #05291999; }
  i.w { background:radial-gradient(ellipse at 30% 20%,white,#fefef8 50%,#e2e3d9 80%,#bbc4b6);
        box-shadow:0 0 0.6px 1px #fff7,inset 1px 2px 3px white,0 var(--rim) #a2aa9e,0 calc(var(--rim)*1.8) calc(var(--rim)*1.6) #05291988; }
`;
const res = '../app/src/main/res';

// Use the same artwork and background on Android, the store and the web.
async function renderIcons() {
  const colors = readFileSync(res + '/values/colors.xml', 'utf8');
  const background = colors.match(/name="ic_launcher_background">(#[\da-f]{6})</i)[1];
  const artwork = await sharp('source/sprout.png').trim().png().toBuffer();
  const mark = height => sharp(artwork).resize({ height }).png().toBuffer();
  const tile = (size, color) => sharp({ create: { width:size, height:size, channels:4, background:color } });
  const square = await tile(512, background).composite([{ input:await mark(424) }]).png().toBuffer();
  for (const output of [web+'/app-icon.png', 'upload-ready/app-icon-512x512.png']) {
    await sharp(square).toFile(output);
  }
  await sharp(square).resize(128).toFile(web+'/brand.png');

  // The adaptive canvas is 108 dp. Keep the leaves inside the central 66 dp circle.
  await tile(432, '#00000000').composite([{ input:await mark(204) }])
    .toFile(res+'/drawable-nodpi/ic_launcher_foreground.png');
  const mask = Buffer.from('<svg width="512" height="512"><circle cx="256" cy="256" r="256" fill="white"/></svg>');
  const round = await tile(512, background).composite([
    { input:await mark(374) }, { input:mask, blend:'dest-in' }
  ]).png().toBuffer();
  for (const [density, size] of Object.entries({mdpi:48,hdpi:72,xhdpi:96,xxhdpi:144,xxxhdpi:192})) {
    const dir = res+'/mipmap-'+density;
    await sharp(square).resize(size).toFile(dir+'/ic_launcher.png');
    await sharp(round).resize(size).toFile(dir+'/ic_launcher_round.png');
  }
}

// Legal position after d3 c5 c6 e3 f5 e6 c4 d2 f3 f4 c3 b4 b5 e2.
const squares = ['........','...ww...','..wbwb..','.wbwww..','.bbbwb..','..b.w...','........','........'];
function board() {
  return `<div class="frame"><div class="board">
    ${squares.flatMap((row,y) => [...row].map((value,x) => value === '.' ? '' :
      `<i class="${value}" style="left:${x*50+4}px;top:${y*50+2}px"></i>`)).join('')}
    </div></div>`;
}

const scene = `
<style>
  .scene { position:absolute; width:680px; height:540px; transform-origin:0 0; }
  .scene::before { content:""; position:absolute; inset:5% 6% 12%;
    background:radial-gradient(ellipse at 56% 35%,#faffde,#e3f5bc 58%,#cee9bf); border-radius:53% 47% 42% 58% / 65% 67% 33% 35%; }
  .scene img { position:absolute; filter:drop-shadow(5px 12px 12px #59390823); }
  .rabbit { height:320px; top:5px; right:109px; transform:rotate(4deg); }
  .chick { height:220px; top:102px; left:99px; transform:scaleX(-1) rotate(7deg); }
  .frame { position:absolute; left:116px; top:109px; padding:21px; border-radius:19px;
    background:linear-gradient(122deg,#edbd7b,#fff1c1,#e7ab63 75%,#ffd99c);
    box-shadow:inset 0 0 1px 3px #f4d39e,0 4px 0 #c18743,0 15px 0 #ac692a,0 17px 1px #865427,0 28px 14px #5b361d3d,0 54px 43px #4a531931;
    transform:perspective(1100px) rotateX(58deg) rotateZ(-14deg); }
  .board { width:400px; height:400px; position:relative; --rim:6px; border-radius:3px;
    box-shadow:0 0 0 2px #173b28,0 0 1px 4px #fff3b5; background-color:#0a9357;
    background-image:linear-gradient(#023f2ed9 2px,transparent 2px),linear-gradient(90deg,#023f2ed9 2px,transparent 2px),linear-gradient(145deg,#4bc383,#078753 66%,#14754a);
    background-size:50px 50px,50px 50px,100% 100%; background-position:-1px -1px; }
  .board i { width:42px; }
</style>
<div class="scene"><img class="rabbit" src="${photo('companion_rabbit')}">
<img class="chick" src="${photo('companion_chick')}">${board()}</div>`;

function banner(width,height) {
  const ratio=width/1024;
  return `<style>
    body { background:linear-gradient(125deg,#f9fff1 25%,#effae4 73%,#ccedd2);color:#124a37; }
    main { transform-origin:left top; transform:translateY(${(height-500*ratio)/2}px) scale(${ratio});width:1024px;height:500px;position:relative; }
    .scene { top:28px;left:410px;transform:scale(.86); }
    article { position:absolute;top:132px;left:75px; }
    strong {font-size:76px;letter-spacing:-.065em;-webkit-text-stroke:2px;display:block;line-height:1.5; }
    small { font:700 17px Arial; letter-spacing:.25em; color:#16734d; display:flex;align-items:center;gap:8px; }
    small:before,small:after{content:"";display:block;width:16px;height:16px;background:#182f24;border-radius:50%;}
    small:after{order:-1;background:white;box-shadow:inset 0 0 0 1.5px #aac6aa;}
    p { margin:12px 0; font-size:25px;font-weight:700;letter-spacing:.015em; }
    article:after {content:""; display:block;margin-top:22px;height:7px;width:60px;border-radius:10px;background:#f9bd4e;}
  </style>
  <main>${scene}<article><small>CHANRIVA</small><strong>ちゃんりば</strong><p>どうぶつと、リバーシの一局。</p></article></main>`;
}

async function publish() {
  await renderIcons();
  if (process.argv.includes('--icons-only')) return;
  const { chromium } = require('playwright');
  const browser = await chromium.launch({ executablePath:process.env.CHROME_PATH });
  try {
    const render = async (width,height,html,...targets) => {
      const page = await browser.newPage({viewport:{width,height},deviceScaleFactor:2});
      await page.setContent(`<!doctype html><html lang="ja"><style>body { height:100vh; margin:0; overflow:hidden; font-family:"Noto Sans CJK JP",sans-serif; } ${discStyles}</style><body>${html}</body></html>`);
      await page.evaluate(() => document.fonts.ready);
      const png = await page.screenshot({omitBackground:targets[0].endsWith('.webp')});
      await page.close();
      const output = sharp(png).resize(width,height);
      for (const target of targets) {
        const image = output.clone();
        await image.toFile(target);
      }
    };
    await render(680,540,scene,web+'/forest-game.webp');
    await render(1024,500,banner(1024,500),'upload-ready/feature-graphic-1024x500.png');
    await render(1200,630,banner(1200,630),web+'/ogp.png');
    await render(1280,720,banner(1280,720),'social-thumbnail-1280x720.png');
  } finally {
    await browser.close();
  }
}
publish();
