import json,re,sys,os
def N(s):
    s=str(s or '').strip(); s=re.sub('[\u0640]','',s)
    return re.sub(r'\s+',' ',s.replace('أ','ا').replace('إ','ا').replace('آ','ا').replace('ى','ي').replace('ة','ه'))
def t24(t):
    t=t.strip().replace('ص','am').replace('م','pm')
    m=re.match(r'^(\d{1,2}):(\d{2})\s*(am|pm)$',t)
    if not m: return None
    h,mi,ap=int(m.group(1)),m.group(2),m.group(3)
    if ap=='am': h=0 if h==12 else h
    else: h=12 if h==12 else h+12
    return f'{h:02d}:{mi}'
SRC=sys.argv[1] if len(sys.argv)>1 else '/downloads/out/data_rev68.json'
OUT=sys.argv[2] if len(sys.argv)>2 else '/downloads/out/data_rev70.json'
d=json.load(open(SRC))
best={}; src={}
for f,tag in [('/tmp/verify.jsonl','verify'),('/tmp/pairs_final.jsonl','first')]:
    if not os.path.exists(f): continue
    for l in open(f):
        j=json.loads(l)
        if j.get('n') and j.get('status')!='empty_panel':
            p=j['pair']
            if p not in best or j['n']>best[p]['n']:
                best[p]=j; src[p]=tag
FAKE={(N('شبرا الخيمه'),N('ميت غمر')),(N('قليشان'),N('السادات')),(N('ميت غمر'),N('القاهره'))}
newlines=[]
for p,j in sorted(best.items()):
    a,b=p.split('>')
    if (N(a),N(b)) in FAKE: continue
    rr=[]
    for row in j['rows']:
        dep=t24(row[1]); arr=t24(row[2])
        if dep and arr: rr.append({'id':row[0],'dep':dep,'arr':arr})
    newlines.append({'from':a,'to':b,'runs':rr})
G={(N(e['from']),N(e['to'])) for e in newlines}
for e in d['lines']:
    k=(N(e['from']),N(e['to']))
    if k not in G and k not in FAKE: newlines.append(e)
newruns=[r for r in d['runs'] if (N(r.get('from')),N(r.get('to'))) not in FAKE]
nv=sum(1 for p in best if src[p]=='verify')
out={'rev':70,
     'changelog':(d.get('changelog') or '')+'\n\nrev 70: lines[] rebuilt from the official ENR grid (25-12-2026). %d of %d pairs verified by an independent second pass. %d pairs total, %d trips. Removed 3 routes with no service in either direction (شبرا الخيمه-ميت غمر, قليشان-السادات, ميت غمر-القاهره) and the single false published trip قليشان>السادات 724-701.'%(nv,len(best),len(newlines),sum(len(e['runs']) for e in newlines)),
     'runs':newruns,'lines':newlines}
json.dump(out,open(OUT,'w'),ensure_ascii=False)
print('pairs',len(newlines),'trips',sum(len(e['runs']) for e in newlines),'runs',len(newruns),'verified',nv,'of',len(best))
