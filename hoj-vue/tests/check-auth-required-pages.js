const fs = require('fs');
const path = require('path');

const root = path.join(__dirname, '..');

const routerSource = fs.readFileSync(
  path.join(root, 'src', 'router', 'ojRoutes.js'),
  'utf8'
);
const homeSource = fs.readFileSync(
  path.join(root, 'src', 'views', 'oj', 'Home.vue'),
  'utf8'
);
const contestListSource = fs.readFileSync(
  path.join(root, 'src', 'views', 'oj', 'contest', 'ContestList.vue'),
  'utf8'
);
const trainingListSource = fs.readFileSync(
  path.join(root, 'src', 'views', 'oj', 'training', 'TrainingList.vue'),
  'utf8'
);

const failures = [];

function getMetaBlock(source, routeName) {
  const namePatterns = [
    `name: '${routeName}'`,
    `name: "${routeName}"`,
  ];
  let routeIndex = -1;
  for (const pattern of namePatterns) {
    routeIndex = source.indexOf(pattern);
    if (routeIndex !== -1) {
      break;
    }
  }
  if (routeIndex === -1) {
    return '';
  }

  const metaIndex = source.indexOf('meta:', routeIndex);
  if (metaIndex === -1) {
    return '';
  }

  const blockStart = source.indexOf('{', metaIndex);
  if (blockStart === -1) {
    return '';
  }

  let depth = 0;
  for (let i = blockStart; i < source.length; i += 1) {
    const char = source[i];
    if (char === '{') {
      depth += 1;
    } else if (char === '}') {
      depth -= 1;
      if (depth === 0) {
        return source.slice(blockStart, i + 1);
      }
    }
  }

  return '';
}

const authRouteExpectations = [
  'ProblemList',
  'ProblemDetails',
  'TrainingFullProblemDetails',
  'ContestFullProblemDetails',
  'AIAssistant',
  'OnlineProgramming',
  'TrainingList',
  'TrainingDetails',
  'ContestList',
  'ACMScoreBoard',
  'OIScoreBoard',
  'ContestDetails',
];

for (const routeName of authRouteExpectations) {
  const metaBlock = getMetaBlock(routerSource, routeName);
  if (!metaBlock.includes('requireAuth: true')) {
    failures.push(`${routeName} route should require login.`);
  }
}

const guardedEntryChecks = [
  {
    source: homeSource,
    pattern: /goContest\(cid\)\s*\{[\s\S]*Please_login_first[\s\S]*changeModalStatus[\s\S]*ContestDetails[\s\S]*\}/,
    message: 'Home contest entry should guard unauthenticated users before navigation.',
  },
  {
    source: homeSource,
    pattern: /goProblem\(event\)\s*\{[\s\S]*Please_login_first[\s\S]*changeModalStatus[\s\S]*ProblemDetails[\s\S]*\}/,
    message: 'Home problem entry should guard unauthenticated users before navigation.',
  },
  {
    source: contestListSource,
    pattern: /toContest\(contest\)\s*\{[\s\S]*Please_login_first[\s\S]*changeModalStatus[\s\S]*ContestDetails[\s\S]*\}/,
    message: 'Contest list entry should guard unauthenticated users before navigation.',
  },
  {
    source: trainingListSource,
    pattern: /toTraining\(trainingID\)\s*\{[\s\S]*Please_login_first[\s\S]*changeModalStatus[\s\S]*TrainingDetails[\s\S]*\}/,
    message: 'Training list entry should guard unauthenticated users before navigation.',
  },
];

for (const check of guardedEntryChecks) {
  if (!check.pattern.test(check.source)) {
    failures.push(check.message);
  }
}

if (failures.length > 0) {
  console.error('Auth-required page checks failed:');
  for (const failure of failures) {
    console.error(`- ${failure}`);
  }
  process.exit(1);
}

console.log('Auth-required pages and guarded entry points are configured correctly.');
