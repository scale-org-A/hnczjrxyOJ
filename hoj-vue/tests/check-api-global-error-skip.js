const fs = require('fs');
const path = require('path');

const root = path.join(__dirname, '..');
const apiSource = fs.readFileSync(
  path.join(root, 'src', 'common', 'api.js'),
  'utf8'
);

const failures = [];

if (!/function shouldHandleGlobalError\(config\)\s*\{\s*return !\(config && config\.skipGlobalErrorHandler\);\s*\}/.test(apiSource)) {
  failures.push('Global error handling should support request-level skipGlobalErrorHandler.');
}

if (!/function showGlobalError\(message,\s*config\)\s*\{[\s\S]*shouldHandleGlobalError\(config\)[\s\S]*mMessage\.error\(message\)/.test(apiSource)) {
  failures.push('Global error display should respect skipGlobalErrorHandler before notifying.');
}

if (!/getLastWeekSubmissionStatistics\(forceRefresh\)\s*\{[\s\S]*skipGlobalErrorHandler:\s*true[\s\S]*\}/.test(apiSource)) {
  failures.push('Homepage submission statistics request should opt out of global error handling.');
}

if (!/(var|let|const)\s*\{\s*params\s*=\s*\{\},\s*data\s*=\s*\{\},\s*skipGlobalErrorHandler\s*=\s*false\s*\}\s*=\s*options/.test(apiSource)) {
  failures.push('ajax helper should accept skipGlobalErrorHandler from request options.');
}

if (!/axios\(\{[\s\S]*skipGlobalErrorHandler[\s\S]*\}\)/.test(apiSource)) {
  failures.push('ajax helper should forward skipGlobalErrorHandler into axios config.');
}

if (failures.length > 0) {
  console.error('API global error skip checks failed:');
  for (const failure of failures) {
    console.error(`- ${failure}`);
  }
  process.exit(1);
}

console.log('API global error skip behavior is configured correctly.');
