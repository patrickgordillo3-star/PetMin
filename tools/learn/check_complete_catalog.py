"""Independent checks against the emitted teaching content, not a database mutation."""
import json
import re
import subprocess
import sys
from collections import Counter
from pathlib import Path

root=Path(__file__).resolve().parents[2]
source=root/'build/learn-completion/src/main/resources/catalog/complete-v1.json'
rows=json.loads(source.read_text(encoding='utf-8'))['questions']
agreements={'i':'am','you':'are','he':'is','she':'is','it':'is','we':'are','they':'are'}
irregular={'mouse':{'mice'},'sheep':{'sheep'},'deer':{'deer'},'fish':{'fish','fishes'},'wolf':{'wolves'}}
checked=Counter()
for q in rows:
    opts=q['options'];correct=q['answer'];skill=q['skill'];prompt=q['prompt']
    assert len(opts)==4 and len({v.strip().casefold() for v in opts})==4
    assert opts[q['correctAnswer']]==correct and opts.count(correct)==1
    expected=None
    if skill=='plural':
        word=re.findall('«([^»]+)»',prompt)[0];stem,_,last=word.rpartition(' ')
        suffix=last[:-1]+'ies' if last.endswith('y') and last[-2] not in 'aeiou' else last+'es' if last.endswith(('s','x','z','ch','sh')) else last+'s'
        allowed=irregular.get(word,{(stem+' ' if stem else '')+suffix})
        assert len(set(opts)&allowed)==1 and correct in allowed
        checked['plural']+=1
    elif skill in ('to-be','to-be-negative'):
        subject=re.search(r'«(\w+) ___',prompt).group(1).casefold();expected=agreements[subject]+(' not' if skill.endswith('negative') else '')
    elif skill=='to-be-question':
        subject=re.search(r'«___ (\w+)',prompt).group(1).casefold();expected=agreements[subject].capitalize()
    elif skill=='short-answer':
        subject=re.findall('«([^»]+)»',prompt)[-1];expected=f'Yes, {subject} {agreements[subject.casefold()]}.'
    elif skill=='contraction':
        phrase=re.findall('«([^»]+)»',prompt)[0];subject,verb,tail=phrase.split(' ',2)
        contraction={('i','am'):"I'm",('you','are'):"You're",('he','is'):"He's",('she','is'):"She's",('it','is'):"It's",('we','are'):"We're",('they','are'):"They're"}[(subject.casefold(),verb)]
        expected=contraction+' '+tail
    elif skill=='third-person':
        base=re.findall('«([^»]+)»',prompt)[-1]
        expected=base[:-1]+'ies' if base.endswith('y') and base[-2] not in 'aeiou' else base+'es' if base.endswith(('s','x','z','ch','sh','o')) else base+'s'
    elif skill=='family-relations':
        data=q['evidence'];a,b=data['person'],data['relative'];edges={tuple(e) for e in data['edges']};gender=data['genders']
        parent=lambda x,y:(x,y) in edges
        siblings=lambda x,y:x!=y and any(parent(p,x) and parent(p,y) for p in gender)
        grand=lambda x,y:any(parent(x,p) and parent(p,y) for p in gender)
        predicates={
         'mother':lambda:parent(a,b) and gender[a]=='F','father':lambda:parent(a,b) and gender[a]=='M',
         'daughter':lambda:parent(b,a) and gender[a]=='F','son':lambda:parent(b,a) and gender[a]=='M',
         'sister':lambda:siblings(a,b) and gender[a]=='F','brother':lambda:siblings(a,b) and gender[a]=='M',
         'grandmother':lambda:grand(a,b) and gender[a]=='F','grandfather':lambda:grand(a,b) and gender[a]=='M',
         'granddaughter':lambda:grand(b,a) and gender[a]=='F','grandson':lambda:grand(b,a) and gender[a]=='M',
         'aunt':lambda:any(parent(p,b) and siblings(p,a) for p in gender) and gender[a]=='F',
         'uncle':lambda:any(parent(p,b) and siblings(p,a) for p in gender) and gender[a]=='M',
         'niece':lambda:any(parent(p,a) and siblings(p,b) for p in gender) and gender[a]=='F',
         'nephew':lambda:any(parent(p,a) and siblings(p,b) for p in gender) and gender[a]=='M',
         'cousin':lambda:any(parent(p,a) and parent(r,b) and siblings(p,r) for p in gender for r in gender)}
        valid=[v for v in opts if v in predicates and predicates[v]()]
        assert valid==[correct] or (len(valid)==1 and valid[0]==correct),(prompt,valid)
        checked['family-relations']+=1
    if expected is not None:
        assert correct==expected and opts.count(expected)==1,(prompt,correct,expected)
        checked[skill]+=1
    checked['format']+=1

assert checked['format']==1650
payload=[{'name':topic,'topic':topic,'course':course,'questionCount':150} for course,topic in sorted({(q['course'],q['topic']) for q in rows})]
verifier=root/'deploy/learn/verify-complete-catalog.py'
valid=subprocess.run([sys.executable,str(verifier)],input=json.dumps(payload,ensure_ascii=False).encode(),capture_output=True)
assert valid.returncode==0,valid.stderr
payload[0]['questionCount']=149
invalid=subprocess.run([sys.executable,str(verifier)],input=json.dumps(payload,ensure_ascii=False).encode(),capture_output=True)
assert invalid.returncode!=0
print(json.dumps(dict(checked),ensure_ascii=False))
