import { mkdirSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { buildProduct, copyAppFiles } from '../port/tools/package/app-files.ts';
import { vscodeSrc } from '../port/tools/lib/vscode-src.ts';

process.chdir(join(import.meta.dir, '..'));
const app = process.argv[2];
mkdirSync(app, { recursive: true });
writeFileSync(join(app, 'product.json'), JSON.stringify(await buildProduct(), null, '\t'));
await copyAppFiles(app, join(vscodeSrc, 'extensions'), 'linux', 'x64');
