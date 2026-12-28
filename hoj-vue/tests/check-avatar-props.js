const fs = require('fs');
const path = require('path');

const files = [
  path.join(__dirname, '..', 'src', 'views', 'oj', 'Home.vue'),
  path.join(
    __dirname,
    '..',
    'src',
    'views',
    'oj',
    'contest',
    'children',
    'ACMContestRank.vue'
  ),
];

const offenders = [];

for (const file of files) {
  const source = fs.readFileSync(file, 'utf8');
  if (/<avatar[\s\S]*?:nickname=/.test(source)) {
    offenders.push(path.relative(path.join(__dirname, '..'), file));
  }
}

if (offenders.length > 0) {
  console.error('Avatar components must use the username prop instead of nickname:');
  for (const offender of offenders) {
    console.error(`- ${offender}`);
  }
  process.exit(1);
}

console.log('Avatar components use the username prop.');
