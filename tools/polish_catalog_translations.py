"""Offline full-sentence refinement with protected technical semantics and audited fallback."""
import json,re,importlib.util,time
from pathlib import Path
import ctranslate2,sentencepiece
ROOT=Path(__file__).resolve().parents[1];ASSETS=ROOT/'app/src/main/assets/i18n'
spec=importlib.util.spec_from_file_location('b',ROOT/'tools/build_translations.py');b=importlib.util.module_from_spec(spec);spec.loader.exec_module(b)
ui,catalog,dtc,labels=b.inventory();manual=json.loads((ROOT/'tools/i18n-overrides.json').read_text())['catalog_pt-BR']
g={k.lower():v for k,v in json.loads((ROOT/'tools/i18n-domain-glossary.json').read_text()).items()}
g.update({'intake pressure':'pressão de admissão','inlet pressure':'pressão de admissão','intake manifold pressure sensor':'sensor de pressão do coletor de admissão','inlet manifold pressure sensor':'sensor de pressão do coletor de admissão','instrument panel':'painel de instrumentos','throttle position':'posição da borboleta','variable timing':'variação de fase','inlet solenoid valve':'válvula solenoide de admissão','intake solenoid valve':'válvula solenoide de admissão'})
fallback=json.loads((ASSETS/'catalog_pt-BR.json').read_text())
cachePath=ROOT/'tools/i18n-sentence-cache.json';cache=json.loads(cachePath.read_text()) if cachePath.exists() else {}
needed=set()
wrappers=[(r'(?i)^Control of (?:the )?(.+)$','Comando '),(r'(?i)^(.+) control fault$','Falha de comando '),(r'(?i)^(.+) control$','Comando '),(r'(?i)^(.+) signal$','Sinal ')]
def plan(raw,depth=0):
 if raw in manual:return ('text',manual[raw])
 s=b.english(raw);bare=s.rstrip('.').lower()
 if bare in g:return ('text',g[bare])
 if re.search(r'\b(open circuit|short.circuit)\b',s,re.I) and raw in fallback:return ('text',fallback[raw])
 if depth<3:
  for rule,prefix in wrappers:
   m=re.match(rule,s)
   if m:return ('wrapper',prefix,plan(m[1],depth+1))
 needed.add(s);return ('sentence',s,raw)
plans={s:plan(s) for s in catalog}
model=next(Path('/tmp/fd-opus-big').glob('*/model.bin')).parent
src=sentencepiece.SentencePieceProcessor(model_file=str(model/'source.spm'));tgt=sentencepiece.SentencePieceProcessor(model_file=str(model/'target.spm'))
translator=ctranslate2.Translator(str(model),compute_type='int8',intra_threads=6,inter_threads=1)
pending=sorted((s for s in needed if s not in cache),key=len);start=time.time();print('Full sentence refinement',len(pending),flush=True)
for off in range(0,len(pending),24):
 chunk=pending[off:off+24];out=translator.translate_batch([[">>pob<<"]+src.encode(s,out_type=str)+['</s>'] for s in chunk],beam_size=4,max_decoding_length=768)
 for s,r in zip(chunk,out):cache[s]=tgt.decode(r.hypotheses[0]).strip()
 if off%240==0:cachePath.write_text(json.dumps(cache,ensure_ascii=False,indent=2));print(off,'/',len(pending),round(time.time()-start),flush=True)
cachePath.write_text(json.dumps(cache,ensure_ascii=False,indent=2))
negSource=re.compile(r'\bnot\b|\bno\b(?![.]?\s*\d)|\babsent\b|\bmissing\b|\babsence\b|\black\b',re.I)
negTarget=re.compile(r'\bnão\b|\bsem\b|ausên|ausen|falt|perd|incoer|imposs|incorret|indispon|inexisten|inválid|interromp|incomplet',re.I)
def numbers(s):return [x.replace(',','.') for x in re.findall(r'\d+(?:[.,]\d+)*',s)]
def of(s):
 fem=re.match(r'(?i)(válvula|eletroválvula|bomba|pressão|temperatura|posição|regulação|carcaça|alimentação|tensão|velocidade|mistura|comunicação|injeção|sincronização|embreagem|caixa|ventoinha|memória|rede|correia|corrente|bobina|sonda|fase|resistência|ECU)\b',s)
 if s and not re.match('[A-Z]{2}',s):s=s[0].lower()+s[1:]
 return ('da ' if fem else 'do ')+s
fallbacks=[]
def render(p):
 if p[0]=='text':return p[1]
 if p[0]=='wrapper':return (p[1]+of(render(p[2]))).replace('Comando do comando do ','Comando do ')
 s,raw=p[1:];t=cache[s]
 if 'throttle' in s.lower():t=re.sub(r'\bacelerador\b','borboleta',t,flags=re.I).replace('caixa da borboleta','corpo de borboleta').replace('carcaça da borboleta','corpo de borboleta')
 if 'intake' in s.lower():t=re.sub(r'\bingestão\b','admissão',t,flags=re.I)
 if 'rail' in s.lower():t=re.sub(r'\btrilho\b|\bferroviária\b','rail',t,flags=re.I)
 if 'camshaft' in s.lower():t=t.replace('Camshaft','comando de válvulas').replace('camshaft','comando de válvulas')
 if re.search(r'earth|ground',s,re.I):t=re.sub(r'\bterra\b|\bchão\b','massa',t,flags=re.I)
 t=re.sub(r'\bapreendid([oa]s?)\b',r'travad\1',t)
 t=t.replace('solenóide','solenoide').replace('solenóides','solenoides').replace('pára-choque','para-choque')
 acronyms=[x for x in re.findall(r'\b[A-Z][A-Z0-9_]{1,}\b',s) if x not in ['ON','OFF','HIGH','LOW','FAULT','NOT','NO','THE','AND','OR']]
 wrong=numbers(s)!=numbers(t) or (negSource.search(s) and not negTarget.search(t)) or any(x not in t for x in acronyms) or not t or '\ufffd' in t
 if wrong and raw in fallback:fallbacks.append(raw);t=fallback[raw]
 return t
result={s:render(p) for s,p in plans.items()};result.update(manual)
for s,t in result.items():
 if t and s[:1].isupper() and not re.match('[A-Z]{2}',t):result[s]=t[0].upper()+t[1:]
(ASSETS/'catalog_pt-BR.json').write_text(json.dumps(result,ensure_ascii=False,indent=2))
(ROOT/'tools/i18n-fallback-audit.json').write_text(json.dumps(fallbacks,ensure_ascii=False,indent=2))
print('DONE',len(result),'terminology fallback',len(fallbacks),'seconds',round(time.time()-start),flush=True)
