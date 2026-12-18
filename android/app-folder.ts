import { copyFileSync, mkdirSync, readdirSync, readlinkSync, unlinkSync, writeFileSync } from 'node:fs';
import { join, relative } from 'node:path';
import { buildProduct, copyAppFiles } from '../port/tools/package/app-files.ts';
import { vscodeSrc } from '../port/tools/lib/vscode-src.ts';

process.chdir(join(import.meta.dir, '..'));
const app = process.argv[2];
mkdirSync(app, { recursive: true });
writeFileSync(join(app, 'product.json'), JSON.stringify(await buildProduct(), null, '\t'));
await copyAppFiles(app, join(vscodeSrc, 'extensions'), 'linux', 'x64');
copyFileSync(join(import.meta.dir, 'native-stub.cjs'), join(app, 'native-stub.cjs'));
const links: string[] = [];
const walk = (dir: string) => {
	for (const entry of readdirSync(dir, { withFileTypes: true })) {
		const path = join(dir, entry.name);
		if (entry.isSymbolicLink()) {
			links.push(`${relative(app, path)}\t${readlinkSync(path)}`);
			unlinkSync(path);
		} else if (entry.isDirectory()) {
			walk(path);
		}
	}
};
walk(app);
writeFileSync(join(app, 'links.tsv'), links.join('\n'));
