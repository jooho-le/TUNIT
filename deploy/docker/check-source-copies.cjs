// Source-archive equivalent of the Git-index prebuild guard. Never needs .git in an image.
const fs = require('node:fs');
const path = require('node:path');
const extensions = new Set(['.ts','.tsx','.js','.jsx','.mjs','.cjs','.json','.css','.html']);
function scan(directory) {
  for (const entry of fs.readdirSync(directory,{withFileTypes:true})) {
    const file=path.join(directory,entry.name);
    if(entry.isDirectory()) { scan(file); continue; }
    const match=/^(.*) ((?:[2-9]|[1-9]\d+))(\.[^.]+)?$/.exec(entry.name);
    if(!match) continue;
    const original=path.join(directory,match[1]+(match[3]||''));
    if(extensions.has(path.extname(original))&&fs.existsSync(original)) throw Error('Numbered source copy: '+file);
  }
}
scan('/app/frontend/src');
console.log('Source archive copy guard passed.');
