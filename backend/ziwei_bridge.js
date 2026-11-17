/**
 * 紫微斗数排盘桥接脚本
 * 复用前端同一个 iztro 库，在 Node 里跑完排盘，把结构化 JSON 交给 Flask。
 * 输入：stdin 读 JSON { year, month, day, timeIndex, gender }
 * 输出：stdout 输出 JSON { success, data | error }
 */
global.self = global; // iztro 的 UMD 包装引用了 self，Node 里需要补上

const path = require('path');
const iztro = require(path.join(__dirname, '..', 'js', 'iztro.min.js'));

let buffer = '';
process.stdin.setEncoding('utf8');
process.stdin.on('data', (chunk) => { buffer += chunk; });
process.stdin.on('end', () => {
  try {
    const p = JSON.parse(buffer || '{}');
    const solarStr = `${p.year}-${p.month}-${p.day}`;
    const gender = p.gender === 'female' ? '女' : '男';

    const a = iztro.astro.bySolar(solarStr, p.timeIndex, gender, true, 'zh-CN');

    const stars = (list) => (list || []).map((s) => ({
      name: s.name,
      brightness: s.brightness || '',
      mutagen: s.mutagen || '',
    }));

    const data = {
      solarDate: a.solarDate,
      lunarDate: a.lunarDate,
      chineseDate: a.chineseDate,
      time: a.time,
      timeRange: a.timeRange,
      sign: a.sign,
      zodiac: a.zodiac,
      soul: a.soul,
      body: a.body,
      fiveElementsClass: a.fiveElementsClass,
      palaces: a.palaces.map((pl) => ({
        index: pl.index,
        name: pl.name,
        heavenlyStem: pl.heavenlyStem,
        earthlyBranch: pl.earthlyBranch,
        isBodyPalace: !!pl.isBodyPalace,
        majorStars: stars(pl.majorStars),
        minorStars: stars(pl.minorStars),
        adjectiveStars: stars(pl.adjectiveStars),
        changsheng12: pl.changsheng12 || '',
        decadal: pl.decadal
          ? {
              range: pl.decadal.range,
              heavenlyStem: pl.decadal.heavenlyStem,
              earthlyBranch: pl.decadal.earthlyBranch,
            }
          : null,
      })),
    };

    process.stdout.write(JSON.stringify({ success: true, data }));
  } catch (e) {
    process.stdout.write(JSON.stringify({ success: false, error: String((e && e.message) || e) }));
  }
});
