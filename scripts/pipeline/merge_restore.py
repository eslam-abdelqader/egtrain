import json,re,sys
def N(s):
    s=str(s or '').strip(); s=re.sub('[\u0640]','',s)
    return re.sub(r'\s+',' ',s.replace('أ','ا').replace('إ','ا').replace('آ','ا').replace('ى','ي').replace('ة','ه'))
def base(i): return str(i).split('-')[0]
FAKE={(N('شبرا الخيمه'),N('ميت غمر')),(N('قليشان'),N('السادات')),(N('ميت غمر'),N('القاهره'))}
old=json.load(open('/downloads/out/data_rev68.json'))
new=json.load(open(sys.argv[1]))
A={(N(e['from']),N(e['to'])):e for e in old['lines']}
idx={(N(e['from']),N(e['to'])):e for e in new['lines']}
restored=0; retimed=0; pairs_touched=set()
for k,e in A.items():
    if k in FAKE: continue
    tgt=idx.get(k)
    if tgt is None: continue
    have={base(r['id']) for r in tgt['runs']}
    for r in e['runs']:
        b=base(r['id'])
        if b not in have:
            tgt['runs'].append({'id':b,'dep':r['dep'],'arr':r['arr']})
            have.add(b); restored+=1; pairs_touched.add(k)
    # retimed: same train, different times
    oldmap={base(r['id']):(r['dep'],r['arr']) for r in e['runs']}
    for r in tgt['runs']:
        b=base(r['id'])
        if b in oldmap and (r['dep'],r['arr'])!=oldmap[b]: retimed+=1
    tgt['runs'].sort(key=lambda r:r['dep'])
new['rev']=71
new['changelog']=(new.get('changelog') or '')+'\n\nrev 71: restored %d trains that existed in rev 68 and were missing from the rev-70 build (the rev-70 sweep was read on a Friday and dropped trains that do not run on Fridays). Fake routes remain removed. %d trains kept the newer grid times.'%(restored,retimed)
json.dump(new,open(sys.argv[2],'w'),ensure_ascii=False)
print('restored',restored,'retimed',retimed,'pairs_touched',len(pairs_touched))
print('lines',len(new['lines']),'trips',sum(len(e['runs']) for e in new['lines']))
