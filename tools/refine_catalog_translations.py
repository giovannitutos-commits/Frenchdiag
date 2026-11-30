"""Offline terminology-constrained catalog translation. Does not upload catalog content."""
import re,json,importlib.util,sys,time
from pathlib import Path
import ctranslate2,sentencepiece
ROOT=Path(__file__).resolve().parents[1];ASSETS=ROOT/'app/src/main/assets/i18n'
spec=importlib.util.spec_from_file_location('build',ROOT/'tools/build_translations.py');b=importlib.util.module_from_spec(spec);spec.loader.exec_module(b)
ui,catalog,dtc,labels=b.inventory()
manual=json.loads((ROOT/'tools/i18n-overrides.json').read_text())['catalog_pt-BR']
glossary=json.loads((ROOT/'tools/i18n-domain-glossary.json').read_text())
glossary.update({'estimated resistance':'resistência estimada','measured value':'valor medido','actual value':'valor real','absolute pressure':'pressão absoluta','relative pressure':'pressão relativa','after sales':'pós-venda','greater than':'maior que','less than':'menor que','above':'acima','below':'abaixo','high':'alto','low':'baixo','invalid':'inválido','incorrect':'incorreto','implausibility':'falta de plausibilidade','unavailable':'indisponível','insufficiently':'de forma insuficiente','number':'nº','no.':'nº','power steering':'direção assistida','camshaft timing':'sincronismo do comando de válvulas','transmission':'transmissão','voltage threshold':'limite de tensão','air conditioning pressure':'pressão do ar-condicionado','performance of the control':'desempenho do comando','combustion':'combustão','ignition':'ignição','starting':'partida','self-adaptation':'autoadaptação','clutch pedal':'pedal da embreagem','water pump':'bomba de água','intake air':'ar de admissão','inlet air':'ar de admissão','downstream':'a jusante','upstream':'a montante'})
glossary={k.lower():v for k,v in glossary.items()}
terms=sorted(glossary,key=len,reverse=True)
units=r'\b\d+(?:[.,]\d+)?\s*(?:mA|mV|kPa|MPa|mbar|bar|mm|cm|km|kHz|Hz|rpm|V|A|Ohm|ohm|ms|Nm|mg|ml|l/h|g/s|°C)\b'
pattern=re.compile(r'(?P<term>(?i:(?<!\w)(?:'+ '|'.join(re.escape(s) for s in terms)+r')(?!\w)))|(?P<protected>'+units+r'|\b[A-Z][A-Z0-9_]{1,}\b|\b\d+(?:[.,]\d+)*\b)')
cachePath=ROOT/'tools/i18n-gap-cache.json';cache=json.loads(cachePath.read_text()) if cachePath.exists() else {}
needed=set()
def parts(s):
 pos=0;result=[]
 for m in pattern.finditer(s):
  if m.start()>pos:result.append(('gap',s[pos:m.start()]))
  result.append(('text',glossary[m.group().lower()] if m.lastgroup=='term' else m.group()));pos=m.end()
 if pos<len(s):result.append(('gap',s[pos:]))
 return result
for source in catalog:
 if source in manual:continue
 for kind,p in parts(b.english(source)):
  p=p.strip()
  if kind=='gap' and re.search('[A-Za-z]',p) and p not in cache:needed.add(p)
needed=sorted(needed,key=len)
model=next(Path('/tmp/fd-opus-big').glob('*/model.bin')).parent
src=sentencepiece.SentencePieceProcessor(model_file=str(model/'source.spm'));tgt=sentencepiece.SentencePieceProcessor(model_file=str(model/'target.spm'))
translator=ctranslate2.Translator(str(model),compute_type='int8',intra_threads=6,inter_threads=1)
start=time.time();print('Terminology',len(glossary),'remaining fragments',len(needed),flush=True)
for offset in range(0,len(needed),32):
 chunk=needed[offset:offset+32]
 out=translator.translate_batch([[">>pob<<"]+src.encode(s,out_type=str)+['</s>'] for s in chunk],beam_size=4,max_decoding_length=512)
 for s,r in zip(chunk,out):cache[s]=tgt.decode(r.hypotheses[0]).strip() or s
 if offset%256==0:cachePath.write_text(json.dumps(cache,ensure_ascii=False,indent=2));print(offset,'/',len(needed),round(time.time()-start),flush=True)
cachePath.write_text(json.dumps(cache,ensure_ascii=False,indent=2))

def glue(s):
 s=re.sub(r'\s+([,.;:!?)])',r'\1',s);s=re.sub(r'([(])\s+',r'\1',s);s=re.sub(r'\s+',' ',s).strip()
 s=s.replace('de o ','do ').replace('de a ','da ').replace('de os ','dos ').replace('de as ','das ')
 s=s.replace('solenóide','solenoide').replace('solenóides','solenoides')
 s=re.sub(r'\b(do|de um) (válvula|bomba|pressão|temperatura|posição|regulação|carcaça|alimentação|tensão|velocidade|mistura|comunicação|injeção|sincronização|embreagem|caixa|ventoinha|memória|rede|correia|corrente|bobina|sonda|fase|resistência|ECU)\b',lambda m:('da' if m[1]=='do'else'de uma')+' '+m[2],s,flags=re.I)
 s=re.sub(r'\bda (sensor|motor|circuito|regulador|sistema|eixo|comando|controle|injetor|cilindro|filtro|sinal|corpo|relé|pedal|turbocompressor|ventilador|ar|combustível|líquido|óleo)\b',r'do \1',s,flags=re.I)
 s=s.replace('do sensores','dos sensores').replace('do válvulas','das válvulas').replace('da sensores','dos sensores').replace('de de ','de ')
 s=re.sub(r'\bterreno\b|\bTerra\b|\bterra\b','massa',s)
 s=re.sub(r'\bapreendid([oa]s?)\b',r'travad\1',s)
 s=s.replace('pressão ferroviária','pressão do rail').replace('sensor Camshaft','sensor do comando de válvulas')
 for a,v in [('OFF','DESLIGADO'),('ON','LIGADO'),('FAULT','FALHA'),('HIGH','ALTO'),('LOW','BAIXO')]:s=re.sub(r'\b'+a+r'\b',v,s)
 return s

def of(s):
 feminine=re.match(r'(?i)(válvula|bomba|pressão|temperatura|posição|regulação|carcaça|alimentação|tensão|velocidade|mistura|comunicação|injeção|sincronização|embreagem|caixa|ventoinha|memória|rede|correia|corrente|bobina|sonda|fase|resistência|ECU)\b',s)
 if s and not re.match(r'[A-Z]{2}',s):s=s[0].lower()+s[1:]
 return ('da 'if feminine else'do ')+s

def render(source,depth=0):
 if source in manual:return manual[source]
 s=b.english(source)
 if depth<3:
  for regex,prefix in [(r'(?i)^Control of (?:the )?(.+)$','Comando '),(r'(?i)^(.+) control fault$','Falha de comando '),(r'(?i)^(.+) control$','Comando '),(r'(?i)^(.+) signal$','Sinal ')]:
   match=re.match(regex,s)
   if match:
    body=render(match[1],depth+1)
    result=prefix+of(body)
    return glue(result).replace('Comando do comando do ','Comando do ')
 result=[]
 for kind,p in parts(s):
  if kind=='text':result.append(p)
  else:
   raw=p.strip()
   if not raw:continue
   result.append(cache.get(raw,raw) if re.search('[A-Za-z]',raw)else raw)
 text=glue(' '.join(result))
 # Original catalogs contain number labels corrupted by their legacy encoding.
 text=re.sub(r'(?i)\bNº\s*', 'nº ',text)
 if text and source[:1].isupper() and not re.match(r'[A-Z]{2}',text):text=text[0].upper()+text[1:]
 return text
result={s:render(s) for s in catalog};result.update(manual)
(ASSETS/'catalog_pt-BR.json').write_text(json.dumps(result,ensure_ascii=False,indent=2))
(ASSETS/'catalog_en-US.json').write_text(json.dumps({s:b.english(s) for s in catalog},ensure_ascii=False,indent=2))
print('DONE',len(result),round(time.time()-start),flush=True)
