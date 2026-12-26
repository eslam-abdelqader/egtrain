import json,subprocess,sys,time,os
L=os.environ.get('ENR_LEASE') or open('/tmp/leaseU.txt').read().strip(); T=os.environ.get('SW_TAB') or open('/tmp/tab1.txt').read().strip()
DATE=sys.argv[1]
STATIONS=os.environ.get('STATIONS_MAP') or os.path.join(os.path.dirname(os.path.abspath(__file__)),'stations_map.json')
sm={n:i for n,i in json.load(open(STATIONS))}
# display name -> the site's own station name, so a renamed station still finds its id
ALIASES=os.environ.get('STATION_ALIASES') or os.path.join(os.path.dirname(os.path.abspath(__file__)),'station-display-aliases.tsv')
alias={}
if os.path.exists(ALIASES):
    for line in open(ALIASES,encoding='utf-8'):
        parts=line.rstrip('\n').split('\t')
        if len(parts)==2 and parts[0].strip(): alias[parts[0].strip()]=parts[1].strip()
def js(script,tmo=None):
    cmd=['tools','cloud_browser','execute-js','--lease-id',L,'--tab-id',T,'--script',script,'--json']
    if tmo: cmd+=['--timeout',str(tmo)]
    r=subprocess.run(cmd,capture_output=True,text=True)
    try: return json.loads(r.stdout).get('content','')
    except Exception: return 'CLIERR:'+(r.stdout[:100]+r.stderr[:100])
SUBMIT=('const d=document.getElementById("MainContent_ddl_DepStation"),a=document.getElementById("MainContent_ddl_ArrStation"),t=document.getElementById("MainContent_txt_TripDate");'
 'if(!d||!a||!t) return "NOFORM";'
 'const tr=document.getElementById("MainContent_txt_train"); if(tr) tr.value="";'
 'd.value="%s";a.value="%s";t.value="%s";'
 'const b=document.getElementById("MainContent_btn_Search"); if(!b) return "NOBTN"; b.click(); return "SUB";')
READ='''const p=document.getElementById("MainContent_pnl_Trips");
const g=document.getElementById("MainContent_gv_Schedule");
if(p && (p.innerText||"").indexOf("لا توجد رحلات")>=0) return "NOTRIPS";
if(!p||!g) return "NOPANEL";
const out=[];const trs=g.querySelectorAll("tr");
for(let i=1;i<trs.length;i++){const c=trs[i].querySelectorAll("td");if(c.length<5)continue;
 if(!c[2].innerText.trim()||!c[4].innerText.trim())continue;
 out.push([c[0].innerText.trim(),c[2].innerText.trim(),c[4].innerText.trim()]);}
const pages=Array.from(document.querySelectorAll("a")).filter(a=>/Page\\$\\d+/.test((a.getAttribute("href")||"")+(a.getAttribute("onclick")||""))).map(a=>(a.innerText||"").trim());
const ds=document.getElementById("MainContent_ddl_DepStation"), as2=document.getElementById("MainContent_ddl_ArrStation");
const sel=[ds&&ds.selectedIndex>=0?ds.options[ds.selectedIndex].text.trim():"", as2&&as2.selectedIndex>=0?as2.options[as2.selectedIndex].text.trim():""];
return "ROWS:"+JSON.stringify({rows:out,pages:pages,sel:sel});'''
CLICK='''const t="%s";const as=Array.from(document.querySelectorAll("a")).filter(a=>/Page\\$\\d+/.test((a.getAttribute("href")||"")+(a.getAttribute("onclick")||"")));
let a=as.find(x=>(x.innerText||"").trim()===t); if(!a){const n=parseInt(t,10); a=as.find(x=>{const h=(x.getAttribute("href")||"")+(x.getAttribute("onclick")||""); const m=h.match(/Page\\$(\\d+)/); return m&&parseInt(m[1],10)===n;});} if(!a) return "NOLINK"; a.click(); return "PBOK";'''
def readpair(dep,arr):
    # the display alias wins: our «المطريه» is the site's «المطريه دقهليه», and the
    # site also has a different station that is called «المطريه» itself
    da=sm.get(alias.get(dep,dep)) or sm.get(dep); db=sm.get(alias.get(arr,arr)) or sm.get(arr)
    if not da or not db: return {"pair":dep+">"+arr,"error":"station_id_missing"}
    subprocess.run(['tools','cloud_browser','navigate','--lease-id',L,'--tab-id',T,'--url','https://www.enr.gov.eg/Ar/TrainSchedule.aspx','--wait-until','domcontentloaded','--json'],capture_output=True,text=True)
    time.sleep(11)
    sub=''
    for k in range(3):
        sub=js(SUBMIT%(da,db,DATE))
        if str(sub).startswith('SUB'): break
        subprocess.run(['tools','cloud_browser','navigate','--lease-id',L,'--tab-id',T,'--url','https://www.enr.gov.eg/Ar/TrainSchedule.aspx','--wait-until','domcontentloaded','--json'],capture_output=True,text=True)
        time.sleep(10)
    if not str(sub).startswith('SUB'): return {"pair":dep+">"+arr,"error":"submit:"+str(sub)[:80]}
    r=''; last=-1; same=0; t0=time.time()
    while time.time()-t0<55:
        time.sleep(4)
        rr=js(READ,tmo=30)
        if not str(rr).startswith('ROWS:'):
            if time.time()-t0>60 and last<0: break
            continue
        r=rr
        jj=json.loads(rr[5:]); c=len(jj['rows'])
        if c==last: same+=1
        else: same=0; last=c
        if same>=2 and c>0: break
    # extra wait: the pager can render after the rows
    try:
        _j=json.loads(r[5:])
        if len(_j['rows'])%20==0 and _j.get('pages',1)<=1:
            for _w in range(4):
                time.sleep(7)
                _r2=js(READ,tmo=30)
                if not str(_r2).startswith('ROWS:'): continue
                _j2=json.loads(_r2[5:])
                if _j2.get('pages',1)>1: r=_r2; break
    except Exception: pass
    if str(r).startswith('NOTRIPS'):
        return {"pair":dep+">"+arr,"date":DATE,"n":0,"rows":[],"pages":1,"status":"notrips","verified":True,"ts":time.strftime('%Y-%m-%dT%H:%M:%S'),"reader":"verify1"}
    if not str(r).startswith('ROWS:'):
        return {"pair":dep+">"+arr,"date":DATE,"n":0,"rows":[],"pages":1,"status":"empty_panel","verified":False,"ts":time.strftime('%Y-%m-%dT%H:%M:%S'),"reader":"verify1"}
    d=json.loads(r[5:]); rows=d['rows']; pages=d['pages']; sel=d.get('sel')
    pno=1
    while pno<7:
        want=str(pno+1)
        c=js(CLICK%want,tmo=30)
        if not str(c).startswith('PBOK'): break
        d2=None; new=[]
        for _pw in range(6):
            time.sleep(3)
            r2=js(READ,tmo=30)
            if not str(r2).startswith('ROWS:'): continue
            d2=json.loads(r2[5:]); seen={(x[0],x[1]) for x in rows}
            new=[x for x in d2['rows'] if (x[0],x[1]) not in seen]
            if new: break
        if d2 is None: break
        pages=d2['pages']
        if not new: break
        rows=rows+new; pno+=1
    if len(rows) and len(rows)%20==0 and pno==1:
        for _rt in range(1):
            subprocess.run(['tools','cloud_browser','navigate','--lease-id',L,'--tab-id',T,'--url','https://www.enr.gov.eg/Ar/TrainSchedule.aspx','--wait-until','domcontentloaded','--json'],capture_output=True,text=True)
            time.sleep(11)
            js(SUBMIT%(da,db,DATE))
            time.sleep(12)
            rr=js(READ,tmo=30)
            if not str(rr).startswith('ROWS:'): continue
            dd=json.loads(rr[5:]); nrr=dd['rows']; pgg=dd['pages']
            if len(nrr)>len(rows) or pgg:
                rows=nrr; pages=pgg
                pno=1
                while pno<7:
                    want=str(pno+1)
                    c=js(CLICK%want,tmo=30)
                    if not str(c).startswith('PBOK'): break
                    time.sleep(6)
                    r4=js(READ,tmo=30)
                    if not str(r4).startswith('ROWS:'): break
                    d4=json.loads(r4[5:]); seen={(x[0],x[1]) for x in rows}
                    new4=[x for x in d4['rows'] if (x[0],x[1]) not in seen]
                    pages=d4['pages']
                    if not new4: break
                    rows=rows+new4; pno+=1
            if len(rows)%20!=0: break
    rec={"pair":dep+">"+arr,"date":DATE,"n":len(rows),"rows":rows,"pages":pno,"sel":sel,"ts":time.strftime('%Y-%m-%dT%H:%M:%S'),"reader":"verify1"}
    if sel and (sel[0]!=dep or sel[1]!=arr): rec["sel_mismatch"]=True
    return rec
BUD=float(os.environ.get('SW_BUDGET','80')); START=time.time(); OUTP=os.environ.get('ENR_OUT','/tmp/verify.jsonl')
for spec in sys.argv[2:]:
    if time.time()-START>BUD: break
    dep,arr=spec.split('>')
    res=readpair(dep,arr)
    print(json.dumps(res,ensure_ascii=False))
    with open(OUTP,'a') as f: f.write(json.dumps(res,ensure_ascii=False)+"\n")
    if res.get('reader')=='fixed2' and not res.get('sel_mismatch'):
        with open('/tmp/reread2_done.txt','a') as g: g.write(res['pair']+"\n")
    time.sleep(1)
