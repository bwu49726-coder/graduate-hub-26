import fs from 'node:fs'
import path from 'node:path'
import ts from 'typescript'
import assert from 'node:assert/strict'

const root=path.resolve(import.meta.dirname,'../src')
const files=[]
function walk(dir){for(const entry of fs.readdirSync(dir,{withFileTypes:true})){const file=path.join(dir,entry.name);if(entry.isDirectory())walk(file);else if(/\.(ts|vue)$/.test(file))files.push(file)}}
walk(root)
const graph=new Map()
const violations=[]
const relative=file=>path.relative(root,file).split(path.sep).join('/')
const layer=file=>relative(file).split('/')[0]
const allowed={
 types:new Set(['types']),
 config:new Set(['types','config']),
 api:new Set(['api','types']),
 stores:new Set(['stores','types','config']),
 router:new Set(['router','stores','config','types']),
 utils:new Set(['utils','stores','types','config']),
 services:new Set(['services','api','stores','types','config','utils']),
}
for(const file of files){
 const text=fs.readFileSync(file,'utf8')
 const script=file.endsWith('.vue')?text.match(/<script[^>]*>([\s\S]*?)<\/script>/)?.[1]||'':text
 const source=ts.createSourceFile(file,script,ts.ScriptTarget.Latest,true)
 const edges=[]
 for(const node of source.statements){
  if(!ts.isImportDeclaration(node)||!ts.isStringLiteral(node.moduleSpecifier))continue
  const ref=node.moduleSpecifier.text
  if(!ref.startsWith('.'))continue
  const target=path.resolve(path.dirname(file),ref)
  const resolved=[target,target+'.ts',target+'.vue',path.join(target,'index.ts')].find(p=>fs.existsSync(p)&&fs.statSync(p).isFile())
  if(!resolved){violations.push(`${relative(file)} imports missing ${ref}`);continue}
  edges.push(resolved)
  if(allowed[layer(file)]&&!allowed[layer(file)].has(layer(resolved)))violations.push(`${relative(file)} must not import ${relative(resolved)}`)
 }
 graph.set(file,edges)
 if(layer(file)!=='api'&&/\bfetch\s*\(/.test(script))violations.push(`${relative(file)} performs transport outside api/http.ts`)
 if(['views','features','components'].includes(layer(file))&&/\bapi\s*\(/.test(script))violations.push(`${relative(file)} calls the HTTP client directly; move requests into services`)
}
const active=new Set(),done=new Set()
function checkCycles(file,stack=[]){
 if(active.has(file)){violations.push('Import cycle: '+[...stack,file].map(relative).join(' -> '));return}
 if(done.has(file))return
 active.add(file)
 for(const next of graph.get(file)||[])checkCycles(next,[...stack,file])
 active.delete(file);done.add(file)
}
for(const file of files)checkCycles(file)
assert.deepEqual(violations,[],violations.join('\n'))
console.log(`Frontend architecture verified across ${files.length} source files. Layer directions and import graph passed.`)
