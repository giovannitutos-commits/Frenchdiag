"""Build offline catalogs. Models are build-time tools and never ship in the APK.
Argos OPUS-MT 1.9 en-pb and pt-en, CC-BY-4.0; see I18N.md.
"""
import re,json,gzip,argparse,time,concurrent.futures
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'app/src/main/assets/i18n'
OUT.mkdir(exist_ok=True)

def strings(src):
    result=[]
    def scan(i,end=None):
        n=len(src) if end is None else end
        while i<n:
            if src.startswith('//',i):
                j=src.find('\n',i);i=n if j<0 else j+1;continue
            if src.startswith('/*',i):
                j=src.find('*/',i+2);i=n if j<0 else j+2;continue
            if src[i]=="'":
                i+=1
                while i<n:
                    if src[i]=='\\':i+=2
                    elif src[i]=="'":i+=1;break
                    else:i+=1
                continue
            if src[i]=='"':i=parse(i);continue
            i+=1
        return i
    def parse(i):
        raw=src.startswith('"""',i);i+=3 if raw else 1;parts=[];literal=[];count=0
        def flush():
            if literal:parts.append(''.join(literal));literal.clear()
        while i<len(src):
            if raw and src.startswith('"""',i):i+=3;break
            if not raw and src[i]=='"':i+=1;break
            if not raw and src[i]=='\\':
                ch=src[i+1:i+2];literal.append({'n':'\n','r':'\r','t':'\t','b':'\b','"':'"',"'":"'",'\\':'\\','$':'$'}.get(ch,ch));i+=2;continue
            if src.startswith('${',i):
                flush();parts.append('{'+str(count)+'}');count+=1;i+=2;depth=1
                while i<len(src) and depth:
                    if src[i]=='"':i=parse(i);continue
                    if src[i]=="'":
                        i+=1
                        while i<len(src) and src[i]!="'":i+=2 if src[i]=='\\' else 1
                        i+=1;continue
                    if src[i]=='{':depth+=1
                    elif src[i]=='}':depth-=1
                    i+=1
                continue
            if src[i]=='$' and i+1<len(src) and (src[i+1].isalpha() or src[i+1]=='_'):
                flush();parts.append('{'+str(count)+'}');count+=1;i+=2
                while i<len(src) and (src[i].isalnum() or src[i]=='_'):i+=1
                continue
            literal.append(src[i]);i+=1
        flush();s=''.join(parts)
        if not raw:result.append(s)
        return i
    scan(0);return result

def human(s):
    if not s or len(s)>3500 or any(x in s for x in ['<script','<?xml','xmlns=','http://','https://','application/','text/csv','json.JSONObject']):return False
    if s.startswith(('^','\\','%')) and not re.search('[À-ÿ]',s):return False
    # Literal fragments as well as labels; identifiers never change, only displayed text does.
    plain=re.sub(r'\{\d+\}','',s)
    if not re.search(r'[A-Za-zÀ-ÿ]{3}',plain):return False
    if re.fullmatch(r'[A-Z0-9_:#./+\- ]+',plain):return False
    if re.fullmatch(r'[a-zA-Z0-9_./:\-]+',plain) and ('_' in plain or '/' in plain or '.' in plain):return False
    return True

def inventory():
    ui=set()
    for f in (ROOT/'app/src/main/java').rglob('*.kt'):
        if f.name in ['AppText.kt','LocalizedText.kt']:continue
        ui.update(s for s in strings(f.read_text()) if human(s))
    ui.update(['Idioma','Português (Brasil)','English (US)','Usar idioma do aparelho','Sistema','Salvar idioma','Aplicar idioma','Idioma do aplicativo'])
    catalog=set();dtc=set()
    base=ROOT/'app/src/main/assets/psa'
    for f in base.glob('*.dtc.bin'):
        for row in gzip.decompress(f.read_bytes()).decode(errors='replace').splitlines():
            a=row.split(';')
            if len(a)>=4:dtc.update([a[2],a[3]])
    catalog.update(dtc)
    p=json.loads(gzip.decompress((base/'profiles.json.bin').read_bytes()))
    labels={}
    for profile in p:
        for a in profile['parameters']:
            catalog.add(a['description']);catalog.update((a.get('enum') or {}).values())
            labels.setdefault(a['label'],a['description'])
    for a in json.loads(gzip.decompress((base/'learning.json.bin').read_bytes())):catalog.add(a['description']);labels.setdefault(a['label'],a['description'])
    for row in json.loads(gzip.decompress((base/'actions.json.bin').read_bytes())):
        for a in row['actions']:
            catalog.update(a[k] for k in ['name','tip','running','stopped']);catalog.update(a['results'])
    help_path=base/'help.json.bin'
    if help_path.exists():
        for row in json.loads(gzip.decompress(help_path.read_bytes())):catalog.add(row['text'])
    catalog.discard('')
    return sorted(ui),sorted(catalog),sorted(dtc),labels

def english(s):
    s=re.sub(r'\bn[\ufffd]+', 'number ',s,flags=re.I).replace('\ufffd',' ')
    s=s.replace('Capteur pression suralimentation','Boost pressure sensor').replace('Capteur recopie position turbo','Turbocharger position feedback sensor')
    s=re.sub(r'\b(fault|network|configuration|signal|control)[A-Z]\b',r'\1',s)
    for a,b in [('Synchronisation','Synchronization'),('synchronisation','synchronization'),('synchronise','synchronize'),('immobiliser','immobilizer'),('Immobiliser','Immobilizer'),('characterised','characterized'),('characterisation','characterization'),('motorised','motorized'),('Motorised','Motorized'),('energised','energized'),('initialisation','initialization'),('initialised','initialized'),('authorised','authorized'),('colour','color'),('programme','program'),('ageing','aging'),('petrol','gasoline'),('Petrol','Gasoline'),('electrovalve','solenoid valve'),('earth','ground'),('Inlet','Intake'),('inlet','intake')]:s=s.replace(a,b)
    return re.sub(r' +',' ',s).strip()

# Protect numeric thresholds, technical identifiers and template slots.
TOKEN=re.compile(r'\{\d+\}|\b(?:[A-Z][A-Z0-9_]{1,}|[A-Z][0-9A-Z]*\d[0-9A-Z]*|\d+(?:[.,]\d+)*)(?:\b|(?=\W))')
def protect(s):
    values=[]
    def sub(m):values.append(m.group());return ' XQZ'+str(len(values)-1)+'XQZ '
    return TOKEN.sub(sub,s),values

def restore(s,values):
    for i,v in enumerate(values):
        pattern=r'X\s*Q\s*Z\s*'+str(i)+r'\s*X\s*Q\s*Z'
        if len(re.findall(pattern,s,re.I))!=1:return None
        s=re.sub(pattern,lambda _:v,s,flags=re.I)
    if re.search(r'XQZ',s,re.I):return None
    return re.sub(r' +',' ',s).strip()

class Engine:
    def __init__(self,path):
        import ctranslate2,sentencepiece
        self.sp=sentencepiece.SentencePieceProcessor(model_file=str(path/'sentencepiece.model'))
        self.model=ctranslate2.Translator(str(path/'model'),device='cpu',compute_type='int8',inter_threads=1,intra_threads=4)
    def batch(self,rows):
        inp=[self.sp.encode(s,out_type=str) for s in rows]
        out=self.model.translate_batch(inp,beam_size=3,max_decoding_length=768,max_input_length=1024,repetition_penalty=1.1)
        return [''.join(v.hypotheses[0]).replace('▁',' ').replace('<unk>','').strip() for v in out]

def run(kind,source,models,overrides):
    target=OUT/(kind+'.json');cache=json.loads(target.read_text()) if target.exists() else {}
    engine=Engine(models/('translate-en_pb-1_9' if kind=='catalog_pt-BR' else 'translate-pt_en-1_9'))
    pending=[s for s in source if s not in cache and s not in overrides]
    bad=[];start=time.time()
    for offset in range(0,len(pending),24):
        chunk=pending[offset:offset+24];prepared=[];variables=[]
        for raw in chunk:
            s=english(raw) if kind=='catalog_pt-BR' else raw
            text,values=protect(s);prepared.append(text);variables.append(values)
        translated=engine.batch(prepared)
        for raw,prep,values,tr in zip(chunk,prepared,variables,translated):
            result=restore(tr,values)
            if result is None:
                # Segment around protected items. This preserves identifiers even for rare MT token loss.
                parts=re.split(r'(XQZ\d+XQZ)',prep);segments=[p.strip() for p in parts if p.strip() and not re.fullmatch(r'XQZ\d+XQZ',p.strip())]
                outputs=iter(engine.batch(segments)) if segments else iter([])
                result=' '.join(p.strip() if re.fullmatch(r'XQZ\d+XQZ',p.strip()) else next(outputs) for p in parts if p.strip())
                result=restore(result,values)
            if not result:bad.append(raw);continue
            if kind=='catalog_pt-BR':
                if re.search(r'\b(earth|ground)\b',raw,re.I):result=re.sub(r'\b(Terra|terra|chão|solo)\b','massa',result)
                result=result.replace('curto circuito','curto-circuito').replace('Curto circuito','Curto-circuito')
                result=result.replace('bateria positiva','positivo da bateria').replace('bateria negativo','negativo da bateria')
                result=result.replace('electroválvula','eletroválvula').replace('oxigénio','oxigênio')
            cache[raw]=result
        if offset%240==0:
            target.write_text(json.dumps(cache,ensure_ascii=False,indent=2));print(kind,offset,'/',len(pending),round(time.time()-start),flush=True)
    cache.update(overrides)
    target.write_text(json.dumps(cache,ensure_ascii=False,indent=2))
    if bad:(OUT/(kind+'-missing.json')).write_text(json.dumps(bad,ensure_ascii=False,indent=2));raise RuntimeError(f'{kind}: {len(bad)} missing translations')
    print(kind,'DONE',len(cache),round(time.time()-start),flush=True)

def main():
    parser=argparse.ArgumentParser();parser.add_argument('--models',type=Path,required=True);args=parser.parse_args()
    ui,catalog,dtc,labels=inventory()
    (ROOT/'tools/i18n-inventory.json').write_text(json.dumps({'ui':ui,'catalog':catalog,'dtc':dtc,'labels':labels},ensure_ascii=False,indent=2))
    manual=json.loads((ROOT/'tools/i18n-overrides.json').read_text())
    (OUT/'catalog_en-US.json').write_text(json.dumps({s:english(s) for s in catalog},ensure_ascii=False,indent=2))
    print('Inventory:',len(ui),'UI,',len(catalog),'catalog,',len(dtc),'DTC texts',flush=True)
    with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
        futures=[pool.submit(run,'ui_en-US',ui,args.models,manual['ui_en-US']),pool.submit(run,'catalog_pt-BR',catalog,args.models,manual['catalog_pt-BR'])]
        for f in futures:f.result()
if __name__=='__main__':main()
