const fs = require('fs');
const path = require('path');
const source = fs.readFileSync(path.join(__dirname, '..', 'src', 'main.js'), 'utf8');
if (!/^[ \t]*import\s+["']element-ui\/lib\/theme-chalk\/index\.css["'];/m.test(source)) {
  console.error('Missing Element UI theme import in src/main.js');
  process.exit(1);
}
console.log('Element UI theme import is present.');
