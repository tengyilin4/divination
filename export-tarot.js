/**
 * 把 js/tarot-data.js 里的 78 张牌转成 Android 端可直接读取的 JSON
 */
const fs = require('fs');
const path = require('path');

const src = fs.readFileSync(path.join(__dirname, 'js', 'tarot-data.js'), 'utf8');

// 用沙箱执行，取出 tarotDeck 与 TAROT_SPREADS
const sandbox = {};
const fn = new Function('exports', src + '\n; exports.deck = tarotDeck; exports.spreads = TAROT_SPREADS;');
fn(sandbox);

const out = {
  spreads: sandbox.spreads,
  cards: sandbox.deck.map((c) => ({
    id: c.id,
    name: c.name,
    en: c.en,
    arcana: c.arcana,
    suit: c.suit,
    icon: c.icon,
    keywords: c.keywords,
    meaning: c.meaning,
    upright: c.upright,
    reversed: c.reversed,
  })),
};

const dest = path.join(__dirname, 'android-native', 'app', 'src', 'main', 'assets', 'tarot.json');
fs.writeFileSync(dest, JSON.stringify(out, null, 0), 'utf8');
console.log('cards:', out.cards.length, 'spreads:', Object.keys(out.spreads).length);
console.log('written:', dest);
