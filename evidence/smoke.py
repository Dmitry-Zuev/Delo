"""Optional local HTTP check. Use only on a disposable database.
Requires a running server at http://127.0.0.1:8080. Creates two test users.
Run with Python 3.10+ from the project root. No dependencies.
"""
import json, urllib.request as u, urllib.error as err, secrets, datetime
base="http://127.0.0.1:8080"
def req(method,path,data=None,token='',code=200):
 headers={'Content-Type':'application/json'}
 if token: headers['Authorization']='Bearer '+token
 try: r=u.urlopen(u.Request(base+'/api/'+path,json.dumps(data,ensure_ascii=False).encode() if data is not None else None,headers,method=method),timeout=25)
 except err.HTTPError as e:r=e
 buf=r.read().decode()
 assert r.code==code,(method,path,r.code,buf)
 print(method,path,r.code,flush=True)
 return json.loads(buf) if buf else None

if __name__=="__main__":
 def user():return dict(email=secrets.token_hex(6)+'@example.org',password=secrets.token_hex(10))
 a,b=user(),user()
 req('GET','deals',code=401)
 req('POST','register',a,code=201)
 req('POST','register',a,code=409)
 req('POST','login',dict(a,password='wrongpass'),code=401)
 x=req('POST','login',a)['token']
 y=req('POST','register',b,code=201)['token']
 date=datetime.date.today()
 def add(name,amount,day,stage,note=''):
  return req('POST','deals',dict(name=name,amount=amount,due=str(date+datetime.timedelta(days=day)),stage=stage,note=note),x,201)
 one=add('Вектор',125000,-1,'TALK','Договор')
 two=add('Маяк',80000,0,'NEW')
 three=add('Сфера',47000,-5,'WON')
 add('Берег',30000,-5,'LOST')
 add('Клён',65000,1,'NEW')
 req('POST','deals',dict(one,amount=-1),x,400)
 req('POST','deals',dict(one,name=None),x,400)
 assert req('GET','deals?q='+u.quote('дОгОвОр'),token=x)==[one]
 assert req('GET','deals',token=y)==[]
 path='deals/'+str(one['id'])
 req('PUT',path,one,y,404)
 req('DELETE',path,token=y,code=404)
 for q,expected in [('Сводка','270 000'),('Просрочено','Вектор'),('Сегодня','Маяк'),('Завтра','Клён'),('Найди клен','Клён'),('Выиграно','47 000')]:
  answer=req('POST','chat',{'text':q},x)['answer']
  print(answer)
  assert expected in answer
 assert len(req('GET','chat',token=x))==6
 assert not req('GET','chat',token=y)
 req('PUT',path,dict(one,stage='WON'),x)
 assert 'сделок нет' in req('POST','chat',{'text':'Просрочено'},x)['answer']
 req('DELETE',path,token=x,code=204)
 assert len(req('GET','deals',token=x))==4
 req('POST','logout',token=x,code=204)
 req('GET','deals',token=x,code=401)
 print('PASS')
