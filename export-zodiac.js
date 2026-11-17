/**
 * 把 js/data.js 里的 12 星座元数据与性格文案导出成 Android 端可读的 JSON
 */
const fs = require('fs');
const path = require('path');

const src = fs.readFileSync(path.join(__dirname, 'js', 'data.js'), 'utf8');

const sandbox = {};
const fn = new Function(
  'exports',
  src + '\n; exports.signs = zodiacSigns; exports.detail = zodiacFortuneData;'
);
fn(sandbox);

const out = {
  signs: sandbox.signs.map((s) => ({
    name: s.name,
    icon: s.icon,
    date: s.date,
    element: s.element,
    traits: s.traits,
  })),
  detail: sandbox.detail,
};

const dest = path.join(__dirname, 'android-native', 'app', 'src', 'main', 'assets', 'zodiac.json');
fs.writeFileSync(dest, JSON.stringify(out), 'utf8');
console.log('signs:', out.signs.length, 'detail:', Object.keys(out.detail).length);
console.log('written:', dest);
