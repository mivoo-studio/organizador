# 0.50: zip, rar e 7z; metadados e limpeza; volume, girar, 0,03x e legenda dentro da imagem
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
 info:i=>JSON.stringify({w:1600,h:1200,meta:[['Câmera','S25+'],['ISO','64']]}),abrir:j=>{const o=JSON.parse(j);window.__vx=window.__vx||{};window.__vx['ver'+o.id]={idx:o.idx,url:window.__urls[o.idx]||''};setTimeout(()=>chegou('ver'+o.id),30)},capaVideo:j=>{const o=JSON.parse(j);window.__vx=window.__vx||{};window.__vx['vercapa'+o.id]={idx:o.idx,capa:window.__urls[0]};setTimeout(()=>chegou('vercapa'+o.id),20)},
 tiraVideo:i=>{},legendaDe:()=>'',legendaPtDe:()=>'',telaDe:()=>'',galCopiar:(a,b)=>L('galCopiar',a,b),galCompartilharVarios:a=>{L('varios',a);return true},moverMidia:a=>L('moverMidia',a),quadroFoto:(i,s)=>L('quadro',i,s),""").replace("k==='busca'?window.__b:","k==='busca'?window.__b:k==='org'?window.__org():k==='orgFez'?window.__of:k.startsWith('ver')?window.__vx[k]:")
MOCK="window.__urls={0:'%s',1:'%s',2:'%s',3:'%s'};"%(SVG(1600,1200,'#47a'),SVG(900,1600,'#a47'),SVG(1200,1200,'#7a4'),VD)+MOCK
ok=er=0
def ck(n,c,x=''):
  global ok,er
  if c: ok+=1
  else: er+=1; print('  ERRO ',n,x)
EXTRA="""
const R=(k,o)=>{const a=App.pegar;window.__r=window.__r||{};window.__r[k]=o;setTimeout(()=>chegou(k),60)};
const pg0=App.pegar;App.pegar=k=>window.__r&&window.__r[k]?JSON.stringify(window.__r[k]):pg0(k);window.__resp={};
App.cxVer=(i,s)=>{L('cxVer',i,s);R('cxProg',{id:'ver',p:.4});setTimeout(()=>R('cxVer',typeof __resp.ver==='function'?__resp.ver(s):__resp.ver),200)};
App.cxExtrair=(i,s,p)=>{L('cxExtrair',i,s,p);R('cxProg',{p:.5});setTimeout(()=>R('cxFim',__resp.fim),250)};
App.cxCriar=(...a)=>{L('cxCriar',...a);setTimeout(()=>R('cxFez',{nome:'x.zip',pasta:'Download',tam:5e6,antes:9e6}),250)};App.cxEnviar=()=>{L('cxEnviar');return true};App.cxCancelar=()=>L('cxCancelar');
App.girar=k=>L('girar',k);App.limparDados=(...a)=>{L('limpar',...a);R('limpou',{nome:'p0 (limpo).jpg',copia:a[2],i:a[0]})};
App.legendaDe=(g,i)=>i===3?'1\\n00:00:00,000 --> 00:10:00,000\\nLinha de legenda de teste\\n':'';
App.info=i=>JSON.stringify(i===3?{w:1080,h:1920,res:'Full HD',dur:'4 min 19 s',fps:30,limpa:true,gps:true,pr:[['Gravado em','Sex., 5 de setembro de 2025','13:59'],['Aparelho','Samsung Galaxy S25+',''],['@local','',''],['Pasta','DCIM','']],gr:[['Vídeo',[['Quadros por segundo','30',''],['Qualidade','12 Mbps','cerca de 92 MB por minuto']]],['Quando e onde',[['@local','','']]]]}:{w:1600,h:1200,res:'1,9 MP',limpa:true,pr:[['Aparelho','<b>x</b>','']],gr:[]});
PASTAS.Download=[['Sub',1,0,1e12,2],['fotos da obra.zip',0,4e8,1e12,0,1],['catalogo.rar',0,9e7,1e12,0],['projeto.7z',0,5e7,1e12,0,1],['nota.pdf',0,3e6,1e12,0]];
"""
with sync_playwright() as p:
  b=p.chromium.launch(args=['--autoplay-policy=no-user-gesture-required']); c=b.new_context(viewport={'width':412,'height':880},has_touch=True,is_mobile=True); c.add_init_script(MOCK+EXTRA); g=c.new_page(); pe=[]
  g.on('pageerror',lambda e:pe.append(str(e)[:200])); W=lambda ms=300: g.wait_for_timeout(ms); E=g.evaluate; LOG=lambda n: E(f'window.__log.filter(x=>x[0]==="{n}")')
  def S(n): g.screenshot(path=f'/home/claude/work/n50-{n}.png')
  ft=lambda: g.inner_text('#f'); fe=lambda: (E('fechar()'),W(300))
  g.goto(U+'#arquivos/Download'); W(600); S('lista'); ck('incompleto na lista',g.inner_text('main').count('incompleto')==2); ck('ícone com o nome do formato',E("[...document.querySelectorAll('.za9 text')].map(x=>x.textContent).join()")=='RAR,ZIP,7Z',E("[...document.querySelectorAll('.za9 text')].map(x=>x.textContent).join()"))
  # cortado
  E("__resp={ver:{i:1,tipo:'zip',cortado:true,qtd:19,inteiros:18,pedacos:1,total:3e8,itens:[['a/IMG_1.jpg',2e6,1],['a/IMG_0219.jpg',1e6,0]]},fim:{pasta:'Download/fotos da obra',inteiros:18,pedacos:1,ruins:0}}")
  g.tap('text=fotos da obra.zip'); W(120); ck('barra enquanto lê',g.locator('#cxb').count()==1); W(500); S('cortado'); ck('mostra o que dá para recuperar','18 arquivos inteiros' in ft() and 'IMG_0219.jpg' in ft() and 'Recuperar 18' in ft(),ft())
  g.tap('[data-a=cxPed]'); W(); ck('incluir o incompleto','Recuperar 19' in ft()); g.tap('[data-a=cxTira]'); W(700); ck('recupera',LOG('cxExtrair')==[['cxExtrair',1,'',True]] and '19 arquivos recuperados' in ft() and '1 incompleto' in ft(),ft()); S('fim'); g.tap('[data-a=cxPasta]'); W(500); ck('abre a pasta',E('decodeURIComponent(location.hash)')=='#arquivos/Download/fotos da obra',E('location.hash')); E("location.hash='arquivos/Download'"); W(500)
  # 7z cortado
  E("__resp.ver={i:3,tipo:'7z',cortado:true,qtd:3,inteiros:3,pedacos:0,total:3e8,itens:[['foto 1.jpg',2e6,1],['foto 2.jpg',1e6,1],['pdf 1.pdf',1e6,1]]}"); g.tap('text=projeto.7z'); W(600); ck('7z cortado','2 fotos' in ft() and '1 PDF' in ft() and 'Recuperar 3' in ft() and 'nomes ficam' in ft(),ft()); fe()
  # senha
  E("__resp.ver=s=>s==='boa'?{i:2,tipo:'rar',cortado:false,qtd:2,total:9e7,itens:[['capa.jpg',3e6,1],['<img src=x onerror=alert(1)>.txt',12e3,1]]}:{erro:'senha'}"); g.tap('text=catalogo.rar'); W(600); ck('pede senha','protegido' in ft(),ft()); S('senha'); g.fill('#cxs','ruim'); g.tap('[data-a=cxAbrir]'); W(600); ck('senha errada','Senha incorreta' in ft(),ft()); g.fill('#cxs','boa'); g.tap('[data-a=cxAbrir]'); W(600); S('inteiro'); ck('lista o conteúdo, com nome escapado','capa.jpg' in ft() and '<img src=x' in ft() and g.locator('#f img').count()==0,ft())
  E("__resp.fim={erro:'espaco'}"); g.tap('[data-a=cxTira]'); W(700); ck('falta de espaço','Falta espaço' in ft(),ft()); ck('senha vai junto',LOG('cxExtrair')[-1]==['cxExtrair',2,'boa',False]); fe()
  E("__resp.ver={erro:'cifrado'}"); g.tap('text=catalogo.rar'); W(600); ck('senha e cortado','Com os dois juntos' in ft(),ft()); fe()
  E("__resp.ver={erro:'quebrado'}"); g.tap('text=catalogo.rar'); W(100); E("document.querySelector('[data-a=cxPara]').click()"); W(600); ck('cancelar',len(LOG('cxCancelar'))==1 and g.locator('#f').is_hidden())
  # compactar
  E("A.sel={4:true,0:true};desenhar()"); W(); g.tap('.eng9'); W(350); S('menu'); mt=E("[...mn.querySelectorAll('button span')].map(x=>x.textContent).join()"); ck('menu com Compactar e sem Extrair','Compactar' in mt and 'Extrair' not in mt,mt); g.tap('#mn [data-a=arqSelZip]'); W(); ck('nome sugerido',g.input_value('#czn')=='Download'); g.fill('#czn','minhas coisas'); g.tap('[data-a=czFo][data-v="1"]'); g.tap('[data-a=czNv][data-v="2"]'); g.tap('[data-a=czSe]'); W(); ck('nome fica ao trocar opções',g.input_value('#czn')=='minhas coisas'); g.tap('[data-a=czVai]'); W(200); ck('senha vazia não cria',LOG('cxCriar')==[]); g.fill('#czp','abc'); S('compactar'); g.tap('[data-a=czVai]'); W(700); ck('compacta',LOG('cxCriar')==[['cxCriar',False,'[0,4]','minhas coisas','7z',2,'abc']],str(LOG('cxCriar'))); ck('pronto','x.zip' in ft()); g.tap('[data-a=cxManda]'); W(200); ck('compartilha',len(LOG('cxEnviar'))==1); fe()
  E("A.sel={2:true};desenhar()"); W(); g.tap('.eng9'); W(350); ck('um pacote: Extrair','Extrair' in g.inner_text('#mn')); E('mnFecha();A.sel=null;desenhar()')
  # galeria
  E("location.hash='galeria'"); W(500); E("G.sel={0:true,1:true};abrirAlbum&&0;desenhar();galRail([0,1])"); W(300); g.tap('#mn [data-a=rZip]'); W(); ck('galeria compacta para Download','Download' in ft() and g.input_value('#czn')=='Ver',ft()); g.tap('[data-a=czVai]'); W(600); ck('galeria: posições',LOG('cxCriar')[-1][:3]==['cxCriar',True,'[0,1]'],str(LOG('cxCriar')[-1])); fe()
  # vídeo
  E("G.sel=null;location.hash='conf'"); W(400); g.tap('[data-a=vMudo][data-v="1"]'); W(); S('ajustes'); ck('preferência',E('G.dados.vMudo')==True and g.locator('[data-a=vMudo].on').inner_text()=='Sem som')
  E("location.hash='galeria'"); W(700); E("G.vis=[];verAbrir(3)"); W(600); E("acaoV('tocar')"); W(900); S('mudo'); ck('abre sem som e avisa',E("pvVideo().muted")==True and 'Sem som' in g.inner_text('#v'),g.inner_text('#v'))
  DENTRO="(()=>{const a=v.querySelector('.leg span').getBoundingClientRect(),d=pvVideo(),W=v.clientWidth,H=v.clientHeight,k=Math.min(W/d.videoWidth,H/d.videoHeight),w=d.videoWidth*k,h=d.videoHeight*k;return a.top>=(H-h)/2&&a.bottom<=(H+h)/2+.5&&a.left>=(W-w)/2&&a.right<=(W+w)/2})()"
  ck('legenda dentro da imagem',E(DENTRO),E("v.querySelector('.leg').style.cssText"))
  g.tap('[data-x=pvOuvir]'); W(); ck('tocar para ouvir',E("pvVideo().muted")==False and g.locator('.ms9').count()==0)
  E("V.ctl=true;pvDesenha()"); W(); S('controles'); ck('controles: legenda ainda dentro',E(DENTRO)); ck('cabe tudo na largura',E("(()=>{const c=v.querySelector('.cm9');return c.scrollWidth<=c.clientWidth})()"))
  E("(()=>{const i=V.l[V.p];V.legPt[i]=V.leg[i];V.tela[i]=[{a:90,z:91,x:0,y:0,w:.1,h:.1,n:1,t:'a',e:'b'}];pvDesenha()})()"); W(); S('cheio'); ck('com todos os botões ainda cabe',E("(()=>{const c=v.querySelector('.cm9');return c.querySelectorAll('button').length===9&&[...c.querySelectorAll('button')].every(b=>{const r=b.getBoundingClientRect();return r.left>=8&&r.right<=404&&r.width>=32})&&(()=>{const l=[...c.querySelectorAll('button')].map(b=>b.getBoundingClientRect());return l.every((r,k)=>!k||r.left>=l[k-1].right-1)})()})()"),E("[...v.querySelectorAll('.cm9 button')].map(b=>{const r=b.getBoundingClientRect();return [r.left|0,r.right|0]}).join(' ')"))
  E("pvAcao('pvVolAb')"); W(); g.fill('#pvo','30'); W(100); S('volume'); ck('volume 30%',abs(E('pvVideo().volume')-.3)<.01 and g.inner_text('#pvb')=='30%'); E("pvAcao('pvMudo')"); W(100); ck('mudo',E('pvVideo().muted') and g.inner_text('#pvb')=='Mudo'); E("pvAcao('pvMudo')"); ck('volta com o volume de antes',not E('pvVideo().muted') and abs(E('pvVideo().volume')-.3)<.01)
  E("PV.alto='';pvAcao('pvGira')"); W(100); ck('pede para girar',LOG('girar')==[['girar',True]]); g.set_viewport_size({'width':880,'height':412}); W(500); S('girado'); ck('girado: legenda dentro',E(DENTRO),E("v.querySelector('.leg').style.cssText"))
  E("pvAcao('pvVelAb')"); W(100); S('vel'); ck('velocidades cabem e têm 0,03',E("(()=>{const c=v.querySelector('.ve9');return c.scrollWidth<=c.clientWidth&&c.firstElementChild.textContent==='0,03'})()"))
  g.set_viewport_size({'width':412,'height':880}); W(300); ck('velocidades cabem em pé',E("(()=>{const c=v.querySelector('.ve9');return c.scrollWidth<=c.clientWidth})()")); E("pvVideo().currentTime=1"); W(200); g.tap('[data-x="pvVel0.03"]'); W(300); t0=E('pvVideo().currentTime'); ck('0,03×: parado mas andando',E('pvVideo().paused&&!!PV.tq') and g.locator('[data-x=pvQp]').count()==1 and g.locator('.pl9').get_attribute('aria-label')=='Pausar'); W(2300); t1=E('pvVideo().currentTime'); ck('anda um quadro por segundo',.05<=t1-t0<=.11,t1-t0); S('lento')
  g.tap('[data-x=pvQp]'); W(200); t2=E('pvVideo().currentTime'); ck('próximo quadro para e anda um',not E('!!PV.tq') and abs(t2-t1-1/30)<.012,t2-t1); g.tap('[data-x=pvQm]'); W(200); ck('quadro anterior',abs(E('pvVideo().currentTime')-t1)<.012); g.tap('[data-x=pvPlay]'); W(100); ck('continuar volta a andar',E('!!PV.tq')); E("pvAcao('pvVel1')"); W(300); ck('1× volta a tocar normal',not E('!!PV.tq') and not E('pvVideo().paused'))
  E("pvPausa(pvVideo());V.ctl=false;infoVai(true)"); W(500); S('info'); d=g.inner_text('#v .dados'); ck('principais','Full HD' in d and '13:59' in d and 'Samsung Galaxy S25+' in d and 'Ver no mapa' in d and 'Quadros por segundo' not in d,d); g.tap('[data-x=itudo]'); W(); S('completo'); d=g.inner_text('#v .dados'); ck('completo','cerca de 92 MB' in d and 'Quadros por segundo' in d,d)
  g.tap('[data-x=mapa]'); W(); ck('mapa pede confirmação','Abrir no mapa' in ft()); fe(); g.tap('[data-x=limpar]'); W(); S('limpar'); ck('limpar: o que vem marcado',E('Lp.o')==3 and 'não muda' in ft(),ft()); g.tap('[data-a=lpM][data-v="4"]'); g.tap('[data-a=lpC][data-v="1"]'); W(100); ck('avisa que não desfaz','Não dá para desfazer' in ft()); g.tap('[data-a=lpC][data-v="0"]'); g.tap('[data-a=lpVai]'); W(500); ck('limpa numa cópia',LOG('limpar')==[['limpar',3,7,True]],str(LOG('limpar')))
  E('infoVai(false)'); W(500); g.go_back(); W(500); ck('sair do vídeo volta a ficar em pé',LOG('girar')[-1]==['girar',False],str(LOG('girar'))); ck('nada sobra andando',not E('!!PV.tq'))
  E("G.vis=[];verAbrir(0)"); W(500); E("V.tudo=false;infoVai(true)"); W(500); ck('nome estranho não vira código',g.locator('#v .dados .dd9 b').count()==0); ck('sem erro de código',pe==[],str(pe)); ck('tela não deslizou de lado',E("document.getElementById('app').scrollLeft")==0); ck('nada passa da largura',E('document.documentElement.scrollWidth')<=412)
  print('TOTAL ok',ok,'erros',er); b.close()
