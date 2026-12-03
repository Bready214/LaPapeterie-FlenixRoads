// Generates the blockstates / models / mineable tags of the "mc_*" surfaces from VanillaSurfaces.java.
// Usage (from the repository root): node tools/gen_vanilla.js
const fs = require('fs');
const path = require('path');

const root = path.join(__dirname, '..');
const res = path.join(root, 'src/main/resources');
const assets = path.join(res, 'assets/flenixroads');
const java = fs.readFileSync(path.join(root, 'src/main/java/co/uk/silvania/roads/blocks/VanillaSurfaces.java'), 'utf8');

const section = (name) => java.split(name + ' = {')[1].split('};')[0];
const strings = (txt) => [...txt.matchAll(/"([^"]+)"/g)].map((m) => m[1]);
const colors = strings(section('COLORS'));
const entries = [];
for (const e of strings(section('ENTRIES'))) {
  if (e.includes('#COLOR#')) colors.forEach((c) => entries.push(e.replace('#COLOR#', c)));
  else entries.push(e);
}

const tools = { p: 'pickaxe', s: 'shovel', a: 'axe', h: 'hoe' };
const tagged = { pickaxe: [], shovel: [], axe: [], hoe: [] };
const write = (file, obj) => fs.writeFileSync(file, JSON.stringify(obj, null, 2) + '\n');

for (const e of entries) {
  const [id, tool, top] = e.trim().split(/\s+/);
  const name = 'mc_' + id;
  write(path.join(assets, 'blockstates', name + '.json'), { variants: { '': { model: 'flenixroads:block/' + name } } });
  write(path.join(assets, 'models/block', name + '.json'), { textures: { particle: 'minecraft:block/' + (top || id) } });
  write(path.join(assets, 'models/item', name + '.json'), { parent: 'flenixroads:block/' + name });
  if (tools[tool]) tagged[tools[tool]].push('flenixroads:' + name);
}

for (const [tool, list] of Object.entries(tagged)) {
  const file = path.join(res, 'data/minecraft/tags/blocks/mineable', tool + '.json');
  const tag = fs.existsSync(file) ? JSON.parse(fs.readFileSync(file, 'utf8')) : { replace: false, values: [] };
  tag.values = tag.values.filter((v) => !v.startsWith('flenixroads:mc_')).concat(list);
  if (tag.values.length) write(file, tag);
}
console.log(entries.length + ' surfaces generated');
