"""Validate offline UI coverage and interpolation placeholders."""
import json,re
from pathlib import Path
from build_translations import inventory
root=Path(__file__).resolve().parents[1]/'app/src/main/assets/i18n'
keys=set(inventory()[0]);summary={}
for tag in ['en-US','es-ES','fr-FR','de-DE','it-IT']:
 data=json.loads((root/f'ui_{tag}.json').read_text())
 missing=keys-data.keys()
 bad=[k for k,v in data.items() if sorted(re.findall(r'\{\d+\}',k))!=sorted(re.findall(r'\{\d+\}',v)) or '▁' in v]
 assert not missing,(tag,'missing',sorted(missing))
 assert not bad,(tag,'placeholders/token artifacts',bad)
 catalog=json.loads((root/f'catalog_{tag}.json').read_text())
 assert catalog and all(isinstance(v,str) and v for v in catalog.values())
 summary[tag]={'ui':len(data),'catalog':len(catalog),'missing':0,'invalid_placeholders':0}
print(json.dumps(summary,indent=2))
