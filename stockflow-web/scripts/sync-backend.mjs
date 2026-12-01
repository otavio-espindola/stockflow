import { cpSync, existsSync, mkdirSync, rmSync } from 'node:fs'
import { dirname, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const dist = resolve(root, 'dist')
const target = resolve(root, '..', 'stockflow', 'src', 'main', 'resources', 'static')

if (!existsSync(resolve(dist, 'index.html'))) {
  throw new Error('Build do frontend não encontrado. Execute npm run build primeiro.')
}

rmSync(target, { recursive: true, force: true })
mkdirSync(target, { recursive: true })
cpSync(dist, target, { recursive: true })

console.log(`Frontend copiado para ${target}`)
