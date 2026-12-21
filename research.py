"""Offline prep. Monthly rolling returns use completed calendar month ends."""
import math, statistics, json, datetime as dt, csv
from pathlib import Path

def index(d): return d.year*12+d.month-1
def pct(v): return f"{100*v:.2f}%"
def stats(prices):
    days=sorted(prices)
    if not days or any(not math.isfinite(v) or v<=0 for v in prices.values()): raise ValueError("prices")
    month={}
    for d in days:
        if index(d)<index(days[-1]): month[index(d)]=prices[d]
    keys=sorted(month)
    if len(keys)<3 or keys[-1]-keys[0]!=len(keys)-1:raise ValueError("Incomplete month sequence")
    vals=[month[i] for i in keys]
    last=keys[-1]
    report=[]
    for years in (3,5,10):
        r=[(month[i]/month[i-years*12])**(1/years)-1 for i in keys if i-years*12 in month]
        report.append("Insufficient history" if not r else
          f"{pct(statistics.median(r))} median · {len(r)} windows\n{pct(min(r))} low to {pct(max(r))} high · {pct(sum(v>=.13 for v in r)/len(r))} reached 13%")
    # All daily NAV observations within up to five years, excluding the last partial month.
    peak=month.get(last-60,0.)
    worst=0.
    for d in days:
        if last-60<index(d)<=last:
            peak=max(peak,prices[d]);worst=min(worst,prices[d]/peak-1)
    a=vals[-61:];returns=[y/x-1 for x,y in zip(a,a[1:])]
    vol=statistics.stdev(returns)*math.sqrt(12)
    negative=math.sqrt(sum(min(v,0)**2 for v in returns)/len(returns)*12)
    yearly=(a[-1]/a[0])**(12/len(returns))-1
    chart=[round(v/a[0]*100,3) for v in a]
    return [str(days[0]),str(days[-1]),*report,pct(worst),pct(vol),pct(negative),f"{yearly/vol:.2f}" if vol>1e-9 else "N/A",pct(yearly),','.join(map(str,chart))]
def write(catalog,histories,notes):
    out=Path("assets");out.mkdir(exist_ok=True)
    with (out/"discover.tsv").open("w",encoding="utf8",newline="\n") as fp:
        for code,fields in catalog.items():
            record=[code,*fields]
            if code in histories:record.extend(stats(histories[code])+[notes.get(code,"")])
            fp.write('\t'.join(x.replace('\t',' ').replace('\n','~').replace('\r','') for x in record)+'\n')
def demo():
    cat={};hist={}
    for n,name in enumerate(["Example broad index","Example diversified equity","Example growth index"]):
        k=str(900001+n)
        cat[k]=[name,"Fictional sample","Direct","Growth","100","01-Jan-2026"]
        hist[k]={dt.date(m//12,m%12+1,1):100*1.006**(m-2014*12)*(1+.04*math.sin(m/(3+n))) for m in range(2014*12,2026*12+1)}
    write(cat,hist,{})
if __name__=="__main__": demo()
