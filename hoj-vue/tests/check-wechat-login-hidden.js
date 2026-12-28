const fs = require('fs');
const path = require('path');

const root = path.join(__dirname, '..');

const checks = [
  {
    file: path.join(root, 'src', 'components', 'oj', 'common', 'Login.vue'),
    mustHave: ['v-if="websiteConfig.wechatEnabled"', 'Login_Wechat_Btn', 'handleWechatLogin'],
    message: 'Login dialog WeChat button must be gated by websiteConfig.wechatEnabled',
  },
  {
    file: path.join(root, 'src', 'components', 'oj', 'common', 'NavBar.vue'),
    mustHave: ['websiteConfig.wechatEnabled', 'NavBar_Wechat_Login', 'goWechatLogin'],
    message: 'NavBar WeChat button must be gated by websiteConfig.wechatEnabled',
  },
  {
    file: path.join(root, 'src', 'router', 'ojRoutes.js'),
    mustHave: ['WechatCallback', '/oauth/wechat/callback'],
    message: 'Router must register WeChat callback route',
  },
];

const failures = [];

for (const check of checks) {
  const source = fs.readFileSync(check.file, 'utf8');
  const missing = check.mustHave.filter((item) => !source.includes(item));
  if (missing.length > 0) {
    failures.push(`${path.relative(root, check.file)}: ${check.message} (missing: ${missing.join(', ')})`);
  }
}

if (failures.length > 0) {
  console.error('WeChat login feature checks failed:');
  for (const failure of failures) {
    console.error(`- ${failure}`);
  }
  process.exit(1);
}

console.log('WeChat login feature is properly gated by websiteConfig.wechatEnabled.');
