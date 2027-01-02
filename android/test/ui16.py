# 0.49: menu lateral, visor, vídeo, ajustes e organizar. (base) lista por categoria (marcar todos, opções do arquivo), Compartilhar e Galeria sempre no início
import sys,json
from playwright.sync_api import sync_playwright
U=sys.argv[1]
MOCK = """
window.__log=[];const L=(...a)=>{window.__log.push(a)};
const MAPA={cats:[{id:'videos',total:74e9,qtd:2,arqs:[{c:'Movies/festa.mp4',t:2.1e9},{c:'Movies/outro.mp4',t:9e8}]},{id:'zip',total:4e9,qtd:3,arqs:[{c:'Download/a.zip',t:4e9},{c:'Download/b.zip',t:3e9},{c:'solto.zip',t:1e9}]},{id:'imagens',total:1,qtd:0,arqs:[]},{id:'docs',total:1,qtd:0,arqs:[]},{id:'audio',total:1,qtd:0,arqs:[]},{id:'apk',total:0,qtd:0,arqs:[]},{id:'outros',total:1,qtd:0,arqs:[]}],soma:80e9};
const PASTAS={'Docs':[['b.pdf',0,5e6,1e12,0],['a.pdf',0,7e6,1e12,0],['x.zip',0,1e6,1e12,0]],'Download':[['Sub',1,0,1e12,2],['a.zip',0,4e9,1e12,0],['b.zip',0,3e9,1e12,0]],'':[['Download',1,0,1e12,3],['solto.zip',0,1e9,1e12,0]]};
const GAL=[['DCIM/Camera/f1.jpg',1e6,1e12,0],['DCIM/Camera/f2.jpg',1e6,1e12,0],['Pictures/Zap/z1.jpg',1e6,1e12,0],['DCIM/Novo/livro b.pdf',3e8,1e12,3],['DCIM/Novo/livro a.pdf',7e8,1e12,3],['DCIM/Novo/nota.txt',1e3,1e12,3]];
window.GALX=GAL;
window.App=new Proxy({temAcesso:()=>true,espaco:()=>JSON.stringify({total:256e9,livre:74e9}),
 iniciar:k=>setTimeout(()=>chegou(k),30),pegar:k=>JSON.stringify(k==='mapa'?MAPA:k==='galeria'?{itens:GAL}:k==='pasta'?window.__pasta:k==='busca'?window.__b:{}),
 listarPasta:r=>{window.__pasta={rel:r,itens:PASTAS[r]||[]};setTimeout(()=>chegou('pasta'),30)},
 listarGaleria:()=>setTimeout(()=>chegou('galeria'),30),
 galPdfContar:j=>JSON.stringify(JSON.parse(j).map(i=>i===4?261:130)),galJuntarPdfs:j=>{L('galJuntarPdfs',j);return true},buscarExt:(r,e)=>{L('buscarExt',r,e);window.__b={ext:e,rel:r,itens:[['Docs/b.pdf',5e6,1e12],['Docs/a.pdf',7e6,1e12],['Download/Sub/z.pdf',1e6,1e12]],cortou:false};setTimeout(()=>chegou('busca'),40)},
 subpastas:r=>{const m={'':['DCIM','Download','Pictures'],DCIM:['Camera','Novo'],Pictures:['Zap']}[r]||[];return JSON.stringify({pastas:m,qtd:m.map((x,i)=>i+2)})},novaPastaEm:(r,n)=>{L('novaPastaEm',r,n);return JSON.stringify({rel:r+'/'+n})},
 galMover:(j,d,n)=>{L('galMover',j,d,n)},
 pdfContar:j=>JSON.stringify(JSON.parse(j).map(i=>i===1?261:130)),juntarPdfs:j=>{L('juntarPdfs',j);return true},
 compartilhar:i=>{L('compartilhar',i);return true},galCompartilhar:i=>{L('galCompartilhar',i);return true},
 dados:()=>'',guardar:()=>{},vibrar:()=>{},mini:()=>{},iaEstado:()=>'{}'},{get:(o,k)=>k in o?o[k]:(...a)=>{L(k,...a);return ''}});
"""

import base64
VD='file:///home/claude/work/t.webm'
SVG=lambda w,h,c:'data:image/svg+xml;base64,'+base64.b64encode(f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}"><rect width="{w}" height="{h}" fill="{c}"/><circle cx="{w/3}" cy="{h/3}" r="{w/6}" fill="#fff"/></svg>'.encode()).decode()
MOCK=MOCK.replace("vibrar:()=>{}","vibrar:t=>{L('vib',t)}").replace("const GAL=[","window.__u={};const GAL=[['DCIM/Ver/p0.jpg',2e6,1e12+9,0],['DCIM/Ver/p1.jpg',2e6,1e12+8,0],['DCIM/Ver/p2.jpg',2e6,1e12+7,0],['Movies/v.mp4',9e6,1e12,1],").replace("window.App=new Proxy({","""
const AG=Date.now();window.__org=()=>({capturas:{q:3,t:3e6,itens:[['DCIM/Ver/p0.jpg',2e6,AG],['DCIM/Ver/p1.jpg',2e6,AG],['DCIM/x.png',1e6,AG-9e8]]},downloads:{q:2,t:5e9,itens:[['Download/a.zip',4e9,1e12],['Download/b.zip',1e9,1e12]]},grandes:{q:1,t:4e9,itens:[['Download/a.zip',4e9,1e12]]},novos:{q:1,t:5,itens:[['Download/novo.pdf',5,AG]]},desfaz:!!window.__df});
window.App=new Proxy({orgLer:()=>{L('orgLer');setTimeout(()=>chegou('org'),30)},orgVer:(r,m)=>{L('orgVer',r,m);return JSON.stringify({n:7,grupos:m?[['2026-11',3,3e6],['2026-12',4,5e6]]:[['Fotos',4,4e6],['PDF',3,9e6]]})},
 orgAplicar:()=>{L('orgAplicar');window.__df=1;window.__of={n:7,falhou:0,separou:'Download'};setTimeout(()=>chegou('orgFez'),30)},orgDesfazer:()=>{L('orgDesfazer');window.__df=0;window.__of={n:7,falhou:0,desfez:true};setTimeout(()=>chegou('orgFez'),30)},
 orgMover:(a,b,c)=>{L('orgMover',a,b,c);window.__of={n:1,falhou:0,destino:c};setTimeout(()=>chegou('orgFez'),30)},orgLixo:(a,b)=>{L('orgLixo',a,b);window.__of={n:2,falhou:0,lixo:true};setTimeout(()=>chegou('orgFez'),30)},
 info:i=>JSON.stringify({w:1600,h:1200,pr:[['Pasta','DCIM/Ver','']],gr:[['Câmera',[['Modelo','S25+',''],['ISO','64','']]]]}),abrir:j=>{const o=JSON.parse(j);window.__vx=window.__vx||{};window.__vx['ver'+o.id]={idx:o.idx,url:window.__urls[o.idx]||''};setTimeout(()=>chegou('ver'+o.id),30)},capaVideo:j=>{const o=JSON.parse(j);window.__vx=window.__vx||{};window.__vx['vercapa'+o.id]={idx:o.idx,capa:window.__urls[0]};setTimeout(()=>chegou('vercapa'+o.id),20)},
 tiraVideo:i=>{},legendaDe:()=>'',legendaPtDe:()=>'',telaDe:()=>'',galCopiar:(a,b)=>L('galCopiar',a,b),galCompartilharVarios:a=>{L('varios',a);return true},moverMidia:a=>L('moverMidia',a),quadroFoto:(i,s)=>L('quadro',i,s),""").replace("k==='busca'?window.__b:","k==='busca'?window.__b:k==='org'?window.__org():k==='orgFez'?window.__of:k.startsWith('ver')?window.__vx[k]:")
MOCK="window.__urls={0:'%s',1:'%s',2:'%s',3:'%s'};"%(SVG(1600,1200,'#47a'),SVG(900,1600,'#a47'),SVG(1200,1200,'#7a4'),VD)+MOCK
ok=er=0
def ck(n,c,x=''):
  global ok,er
  if c: ok+=1
  else: er+=1; print('  ERRO ',n,x)
with sync_playwright() as p:
  b=p.chromium.launch(args=['--autoplay-policy=no-user-gesture-required']); c=b.new_context(viewport={'width':412,'height':880},has_touch=True,is_mobile=True); c.add_init_script(MOCK); g=c.new_page(); pe=[]; cd=c.new_cdp_session(g)
  g.on('pageerror',lambda e:pe.append(str(e)[:200])); W=lambda ms=300: g.wait_for_timeout(ms); E=g.evaluate; T=lambda: g.inner_text('main'); LOG=lambda n: E(f'window.__log.filter(x=>x[0]==="{n}")'); k=[0]
  def S(n): g.screenshot(path=f'/home/claude/work/n49-{n}.png')
  def t(ty,ps): cd.send('Input.dispatchTouchEvent',{'type':ty,'touchPoints':[{'x':x,'y':y,'id':i} for i,(x,y) in enumerate(ps)]})
  def toca(x,y,ms=20): t('touchStart',[(x,y)]); W(ms); t('touchEnd',[])
  def arr(x0,y0,x1,y1,n=10,solta=True):
    t('touchStart',[(x0,y0)])
    for q in range(1,n+1): t('touchMove',[(x0+(x1-x0)*q/n,y0+(y1-y0)*q/n)]); W(16)
    if solta: W(60); t('touchEnd',[])
  MAT=lambda s: E(f"(()=>{{const m=new DOMMatrix(getComputedStyle(v.querySelector('{s}')).transform);return [m.a,m.e,m.f]}})()")
  # início e barra
  g.goto(U+'#inicio'); W(500); tx=T(); S('inicio'); ck('início: sem Converter, Inteligência, versão nem texto de internet; com o card Organizar','Organizar arquivos' in tx and not any(x in tx for x in ['Converter','Inteligência','internet','Versão']),tx.replace('\n','|'))
  ck('barra tem os cinco, com Ajustes',E("[...n.querySelectorAll('a span')].map(x=>x.textContent).join()")=='Início,Galeria,Arquivos,Cofre,Ajustes')
  # álbum: segurar marca, engrenagem abre o menu
  (g.tap('nav a >> nth=1'),g.evaluate("acoes.tipo('foto');G.pilha=[];G.itens&&desenhar();0")); g.wait_for_selector('.alb'); g.tap('.alb:has-text("Ver")'); g.wait_for_selector('.cel[data-h]'); q=g.locator('.cel[data-h]').nth(1).bounding_box(); toca(q['x']+40,q['y']+40,600); W(300)
  ck('segurar a foto marca em vez de abrir opções',E("Object.keys(G.sel||{}).join()")=='1' and g.locator('#f').is_hidden() and g.locator('.eng9').count()==1,str(E('G.sel')))
  g.tap('.eng9'); W(350); S('menu'); mt=E("[...mn.querySelectorAll('button span')].map(x=>x.textContent).join()"); ck('menu de uma foto, em grupos',mt=='Mover,Copiar,Pôr em álbum,Favoritar,Compartilhar,Renomear,Converter,Compactar,Detalhes,Ler o texto,Traduzir,Mandar para o cofre,Lixeira' and g.locator('#mn hr').count()==3,mt)
  r=g.locator('.mn9').bounding_box(); ck('menu na lateral direita, dentro da tela e com rolagem',r['x']+r['width']<=412 and r['y']>100 and r['y']+r['height']<=880 and E("(()=>{const i=mn.querySelector('.it9');return i.scrollHeight>i.clientHeight})()"),str(r))
  toca(100,500); W(200); ck('tocar fora fecha o menu e mantém a seleção',E('mn.hidden') and E('!!G.sel'))
  g.tap('[data-a=selTudo]'); g.tap('.eng9'); W(300); h3=g.locator('.mn9').bounding_box(); ck('mesma altura e largura com várias; Renomear e Detalhes apagados',h3['height']==r['height'] and h3['width']==r['width'] and g.is_disabled('#mn [data-a=renomear]') and g.is_disabled('#mn [data-a=info]') and g.locator('#mn [data-a=lerTxt]').count()==0)
  g.tap('#mn [data-a=rEnviar]'); W(); ck('compartilhar várias',LOG('varios')==[['varios','[0,1,2]']],str(LOG('varios')))
  g.tap('.eng9'); g.tap('#mn [data-a=rCopiar]'); W(); ck('copiar abre as pastas','Copiar 3 itens' in g.inner_text('#f')); g.tap('#selp .pastas button >> nth=0'); W(); g.tap('#selp [data-a=movAqui]'); W(); ck('e manda copiar',LOG('galCopiar')==[['galCopiar','[0,1,2]','DCIM']] and E('G.sel')==None,str(LOG('galCopiar')))
  # foto em tela cheia
  E("delete 0;0" if False else "0"); g.tap('.cel[data-h="0"]'); g.wait_for_selector('#v .sl.at img'); W(500); ck('sem barra em cima da foto',g.locator('#v button').count()==0)
  toca(200,440); W(450); S('foto-menu'); ck('tocar na foto abre o mesmo menu',g.locator('#mn .mn9').count()==1 and 'Mover' in g.inner_text('#mn')); toca(60,300); W(350); ck('tocar fora fecha e a foto continua',E('mn.hidden&&!!V'))
  arr(200,600,200,480,solta=False); d1=E("v.querySelector('.dados').getBoundingClientRect().top"); m1=MAT('.sl.at .zm'); ck('no meio do gesto as informações acompanham o dedo (120 px)',abs((880-d1)-120)<3 and -200<m1[2]<0,str([d1,m1])); W(60); t('touchEnd',[]); W(450)
  arr(200,600,200,300) if not E('V.info') else None; W(450); S('info'); bb=E("(()=>{const i=v.querySelector('.sl.at img').getBoundingClientRect(),d=v.querySelector('.dados').getBoundingClientRect();return [i.top+i.height/2-(i.width*.75)/2,i.top+i.height/2+(i.width*.75)/2,d.top,d.bottom]})()"); ck('abertas: a foto inteira cabe acima das informações',E('V.info') and bb[0]>=0 and bb[1]<=bb[2] and abs(bb[3]-880)<2,str(bb))
  it=g.inner_text('#v .dados'); ck('informações novas',all(x in it for x in ['p0.jpg','2,0 MB','1600 × 1200','Principais','DCIM/Ver','Completo']),it); g.tap('#v [data-x=itudo]'); W(300); ck('mais detalhes mostra os metadados e sobe junto','S25+' in g.inner_text('#v .dados') and abs(E("v.querySelector('.dados').getBoundingClientRect().bottom")-880)<2)
  E('voltarApp()'); W(450); ck('voltar do celular recolhe as informações',not E('V.info') and g.locator('#v .dados').count()==0 and E('!!V')); arr(200,700,200,350); W(450); arr(200,150,200,420); W(450); ck('arrastar para baixo recolhe',not E('V.info') and E('!!V') and abs(MAT('.sl.at .zm')[2])<1)
  toca(140,400); W(70); toca(140,400); W(450); z=MAT('.sl.at .zm'); ck('dois toques dão zoom no ponto',abs(z[0]-2.5)<.01 and z[1]>50 and E('mn.hidden'),str(z)); arr(200,440,120,440); W(200); ck('com zoom, arrastar não troca de foto',E('V.p')==0 and MAT('.sl.at .zm')[1]<z[1]); toca(140,400); W(70); toca(140,400); W(450); ck('dois toques de novo voltam ao normal',MAT('.sl.at .zm')[0]==1)
  t('touchStart',[(190,440)]); t('touchStart',[(190,440),(210,440)])
  for q in range(1,12): t('touchMove',[(190-q*15,440),(210+q*15,440)]); W(16)
  t('touchEnd',[]); W(300); z=MAT('.sl.at .zm')[0]; ck('pinça chega a 10 vezes e para aí',9.5<z<=10.01,str(z)); toca(140,400); W(70); toca(140,400); W(450)
  arr(330,440,80,440,6); W(500); ck('para o lado passa de foto',E('V.p')==1); arr(200,300,210,560); W(450); ck('arrastar para baixo fecha a foto e fica no álbum',E('!V') and E('G.album!==null'))
  # vídeo
  E("document.querySelector('[data-a=sairAlbum]').click();document.querySelector('[data-a=tipo][data-v=video]').click();0"); W(); ck('vídeo fora de álbum aparece solto no filtro','Fora de álbum' not in T() and g.locator('.cel[data-h="3"]').count()==1); g.tap('.cel[data-h="3"]'); W(600); ck('vídeo parado mostra a capa inteira, não a miniatura cortada',E("v.querySelector('.sl.at img').src===window.__urls[0]")); g.tap('#v .toc'); W(900)
  ck('um toque no play já começa',E("!pvVideo().paused&&pvVideo().currentTime>0"),str(E("[pvVideo().paused,pvVideo().currentTime]"))); ck('começa sem nada na frente',g.locator('#v .pv button').count()==0)
  toca(200,440); W(400); S('video'); ck('tocar mostra a faixa',E("[...v.querySelectorAll('.pv [data-x]')].map(b=>b.dataset.x).join()")=='pvMenos,pvMais,pvFoto,pvGira,pvVolAb,pvPlay,pvVelAb'); g.tap('#v [data-x=pvVelAb]'); W(200); S('vel'); ck('velocidades de 0,03 a 3',E("[...v.querySelectorAll('.vs9 button')].map(b=>b.textContent).join(' ')")=='0,03 0,1 0,25 0,5 0,75 1 1,25 1,5 2 3'); g.tap('#v [data-x="pvVel0.5"]'); W(200); ck('velocidade muda e fica guardada neste vídeo',E("pvVideo().playbackRate")==.5 and E("G.dados.vid['Movies/v.mp4'].ve")==.5 and '0,5×' in g.inner_text('#v .vl9'))
  r=g.locator('#pvf').bounding_box(); t('touchStart',[(r['x']+5,r['y']+20)]); t('touchMove',[(r['x']+r['width']*.5,r['y']+20)]); W(150); t('touchEnd',[]); W(250); ct=E('pvVideo().currentTime'); ck('arrastar o tempo vai para o meio',5<ct<7.5,str(ct))
  a=ct; g.tap('#v [data-x=pvMais]'); W(150); ck('+10 s para no fim sem quebrar',E('pvVideo().currentTime')>a); g.tap('#v [data-x=pvMenos]'); W(100); E("pvVideo().currentTime=3;pvVideo().play();0"); W(300)
  toca(140,300); W(70); toca(140,300); W(450); ck('zoom no vídeo sem parar de tocar',abs(MAT('.sl.at .zm')[0]-2.5)<.01 and E('!pvVideo().paused')); toca(140,300); W(70); toca(140,300); W(450)
  toca(150,300,650); W(300); S('video-menu'); mt=E("[...mn.querySelectorAll('button span')].map(x=>x.textContent).join()"); ck('segurar o vídeo pausa e abre o menu, com o grupo de vídeo primeiro',E('pvVideo().paused') and mt.startswith('Traduzir,Criar legenda,Salvar quadro,Mover'),mt); g.tap('#mn [data-a=rQuadro]'); W(200); ck('salvar quadro pelo menu',len(LOG('quadro'))==1 and LOG('quadro')[0][1]==3)
  E("pvVideo().play();0"); W(200); arr(200,700,200,350); W(450); ck('informações do vídeo sem parar de tocar',E('V.info&&!pvVideo().paused')); E('voltarApp()'); W(450); g.go_back(); W(400)
  # álbuns: segurar
  E("gVolta();desenhar();0"); W(); q=g.locator('.alb').nth(0).bounding_box(); toca(q['x']+40,q['y']+40,600); W(300); ck('segurar um álbum abre o mesmo menu',g.locator('#mn [data-a=albRen]').count()==1 and g.locator('#f').is_hidden()); E('voltarApp()'); W(150); ck('voltar fecha o menu',E('mn.hidden'))
  # ajustes
  g.tap('nav a >> nth=4'); W(400); S('ajustes'); tx=T(); ck('ajustes em grupos, com a versão no fim',all(x in tx for x in ['Ferramentas','Converter','Inteligência','Menu lateral','Vibração','Cofre','Versão']) and 'internet' not in tx,tx.replace('\n','|'))
  E("window.__log=[];0"); g.tap('[data-a=vibra][data-v="0"]'); W(100); g.tap('a[href="#confmenu"]'); W(300); ck('vibração desligada não vibra',LOG('vib')==[] or len(LOG('vib'))<=1,str(LOG('vib')))
  a=g.locator('.fx9').nth(0).bounding_box(); z=g.locator('.fx9').nth(2).bounding_box(); t('touchStart',[(a['x']+60,a['y']+25)]); W(420)
  for q in range(1,9): t('touchMove',[(a['x']+60,a['y']+25+(z['y']+40-a['y']-25)*q/8)]); W(16)
  S('ordem'); t('touchEnd',[]); W(200); ck('segurar e arrastar muda a ordem só dentro do grupo e a prévia acompanha',E("G.dados.mO[0].join()")=='copiar,album,mover,fav' and E("[...document.querySelectorAll('#pr9 button span')].slice(0,4).map(x=>x.textContent).join()")=='Copiar,Pôr em álbum,Mover,Favoritar',str(E('G.dados.mO')))
  E("(()=>{const r=$('mt9');r.value=70;r.dispatchEvent(new Event('input',{bubbles:true}))})()"); ck('transparência muda na prévia',E("document.querySelector('#pr9 .mn9').style.getPropertyValue('--a')")=='0.3' and E('G.dados.mT')==70); E("galRail([0]);0"); W(200); ck('o menu de verdade usa a ordem e a transparência',E("mn.querySelector('button span').textContent")=='Copiar' and E("mn.querySelector('.mn9').style.getPropertyValue('--a')")=='0.3'); E('mnFecha();0')
  # ferramenta pelos ajustes
  E("window.__log=[];location.hash='#converter';0"); W(400); S('converter'); g.tap('[data-v=pdf][data-a=escolher]'); W(500); S('escolher'); ck('Imagens para PDF abre para escolher fotos','Escolha as imagens do PDF' in T() and g.locator('.cel[data-h]').count()>=3 and g.is_disabled('[data-a=escVai]')); g.tap('.cel[data-h="0"]'); g.tap('.cel[data-h="1"]'); W(); g.tap('[data-a=escVai]'); W(400); ck('Continuar já vem com PDF escolhido',E("Cv&&Cv.fmt")=='pdf' and E('Cv.ids.join()')=='0,1'); E("fechar();0"); W(250)
  if E('voltarApp()') is not True: g.go_back()
  W(400); ck('voltar cancela a escolha e volta para o Converter',E('location.hash')=='#converter' and E('G.esc')==None)
  # organizar
  g.tap('nav a >> nth=0'); W(300); g.tap('a.cz9'); W(600); S('organizar'); tx=T(); ck('ambiente Organizar com as três partes',all(x in tx for x in ['Para revisar','3 itens','Downloads antigos','Arquivos grandes','Arrumar uma pasta','Separar por tipo','Separar por mês','Chegaram agora','novo.pdf']) and 'Desfazer' not in tx,tx.replace('\n','|'))
  g.tap('[data-a=orgVer][data-v="1"]'); W(300); S('previa'); ck('mostra antes de mover e não mexe sozinho','2026-11' in g.inner_text('#f') and 'nov. de 2026' in g.inner_text('#f') and LOG('orgAplicar')==[],g.inner_text('#f')); g.tap('#f [data-a=orgFaz]'); W(700); ck('organiza e oferece desfazer','7 arquivos organizados' in g.inner_text('#f') and len(LOG('orgAplicar'))==1); g.tap('#f [data-a=orgDesfaz]'); W(700); ck('desfaz',len(LOG('orgDesfazer'))==1 and '7 arquivos voltaram' in g.inner_text('#t'))
  g.tap('[data-a=orgGuarda]'); W(300); ck('Guardar escolhe a pasta','Guardar novo.pdf' in g.inner_text('#f') and 'Guardar aqui' in g.inner_text('#f')); g.tap('#selp .pastas button >> nth=0'); W(150); g.tap('#selp [data-a=movAqui]'); W(600); ck('e move só ele',LOG('orgMover')==[['orgMover','novos','[0]','DCIM']],str(LOG('orgMover')))
  g.tap('a[href="#orglista/capturas"]'); W(600); S('capturas'); ck('lista para revisar','Capturas de tela' in T() and g.locator('[data-ho]').count()==3); q=g.locator('[data-ho]').nth(1).bounding_box(); toca(q['x']+60,q['y']+20,600); W(300); ck('segurar marca',E("Object.keys(O.sel||{}).join()")=='1'); g.tap('[data-a=orgModo]'); W(300); S('orggrade'); ck('grade mantém o que estava marcado',g.locator('.cel[data-ho]').count()==3 and g.locator('.cel.sel').count()==1 and g.locator('.cel .cxg').count()==3); g.tap('.cel[data-ho="2"]'); W(150); ck('tocar marca na grade',E("Object.keys(O.sel).join()")=='1,2'); g.tap('[data-a=orgCancela]'); W(200); S('orggrade2'); q=g.locator('.cel[data-ho]').nth(0).bounding_box(); toca(q['x']+40,q['y']+40,600); W(300); ck('segurar marca na grade',E("Object.keys(O.sel||{}).join()")=='0'); g.tap('[data-a=orgCancela]'); W(150); g.tap('.cel[data-ho="1"]'); W(600); ck('sem marcar, tocar abre a foto',not E('v.hidden')); g.go_back(); W(500); E("location.hash='orglista/grandes'"); W(400); ck('cada lista lembra a sua',g.locator('.cel[data-ho]').count()==0); g.tap('[data-a=orgModo]'); W(300); S('orggrandes'); E("location.hash='orglista/capturas'"); W(400); ck('grade fica guardada',g.locator('.cel[data-ho]').count()==3 and E('G.dados.orgGr')=='capturas,grandes'); n0=E("window.__gal=0;(()=>{const f=App.listarGaleria;App.listarGaleria=()=>{window.__gal++;return f()};const i=App.iniciar;App.iniciar=k=>{if(k==='galeria')window.__gal++;return i(k)}})();GALX.push(['DCIM/x.png',1e6,1e12+20,0]);__gal"); g.tap('.cel[data-ho="2"]'); W(700); ck('foto nova, fora da lista antiga: relê a galeria e abre',not E('v.hidden') and E("V&&nomeDe(G.itens[V.l[V.p]].c)")=='x.png' and E("location.hash")=='#orglista/capturas' and E('__gal')==1,str(E("[v.hidden,location.hash,__gal]"))); g.go_back(); W(500); E("GALX.pop();G.itens=GALX.map((a,i)=>({c:a[0],t:a[1],m:a[2],v:a[3]===1,k:a[3]|0,g:'',i}));window.__gal=0;verCaminho('DCIM/nao-existe.jpg')"); W(700); ck('se não existe mesmo, avisa e não fica relendo','Não consegui abrir' in g.inner_text('#f') and E('__gal')==1,str(E('__gal'))); E('fechar()'); W(300); g.tap('[data-a=orgMarcar]'); W(150); ck('Marcar na grade',g.locator('.cel .cxg').count()==3); g.tap('[data-a=orgTudo]'); W(150); g.tap('.eng9'); W(300); g.tap('#mn [data-a=orgLx]'); W(300); ck('lixeira pergunta antes',LOG('orgLixo')==[] and 'Mover 3 itens' in g.inner_text('#f')); g.tap('#f [data-a=orgLxJa]'); W(600); ck('e manda os marcados',LOG('orgLixo')==[['orgLixo','capturas','[0,1,2]']],str(LOG('orgLixo')))
  g.tap('[data-ho="1"] >> nth=0'); W(500); ck('tocar abre na tela cheia, passando só por esta lista',E('V&&V.l.join()')=='0,1' and E('V.p')==1,str(E('V&&V.l')))
  ck('sem erros de script',pe==[],str(pe)); print('TOTAL ok',ok,'erros',er); b.close()
