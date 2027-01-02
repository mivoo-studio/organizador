# Legendas e pacotes de IA (com o celular simulado)
from playwright.sync_api import sync_playwright
import sys
MOCK = """
const D=1766000000000;let ult={};window.__c=[];window.__est={ocupado:false,pecas:{texto:true,legenda:true},pacotes:[],zips:[]};
window.App={temAcesso:()=>true,pedirAcesso:()=>{},espaco:()=>JSON.stringify({total:256e9,dados:235e9,livre:25e9}),vibrar:()=>{},miniaturas:j=>{},
 iniciar:k=>{ult[k]={itens:[]};setTimeout(()=>chegou(k),30)},pegar:k=>JSON.stringify(ult[k]),
 listarPasta:rel=>{ult.pasta={rel,itens:[['rap.mp3',0,5e6,D,0],['clipe.mp4',0,9e7,D,0],['foto1.jpg',0,3e6,D,0],['clipe.srt',0,900,D,0],['clipe (2).srt',0,900,D,0],['solta.srt',0,500,D,0],['clipe.traducao.json',0,700,D,0],['dados.json',0,300,D,0]]};setTimeout(()=>chegou('pasta'),30)},
 salvarDados:j=>{window.__sd=j},telaDe:(gl,i)=>window.__tela&&!gl&&i===1?window.__tela:'',traduzirVideo:(g,p,i,sl)=>{window.__c.push(['traduzir',g,p,i,sl]);ult.iaProg={tipo:'traduz',parte:.8,texto:'Olá'};setTimeout(()=>chegou('iaProg'),40)},iaEstado:()=>JSON.stringify(window.__est),copiar:t=>{window.__c.push(['copiar',t]);return true},
 iaInstalar:n=>{window.__c.push(['instalar',n]);ult.iaProg={tipo:'instala',parte:.5};setTimeout(()=>chegou('iaProg'),40);setTimeout(()=>{window.__est.pacotes=[{id:'legendas-rapido',tam:36e7}];ult.iaInstalou={id:'legendas-rapido',nome:n};chegou('iaInstalou')},400)},
 iaRemover:id=>{window.__c.push(['remover',id]);window.__est.pacotes=[];return true},iaCancelar:()=>{window.__c.push(['cancelar'])},
 legendar:(g,p,i,pk)=>{window.__c.push(['legendar',g,p,i,pk]);ult.iaProg={tipo:'legenda',parte:.42,falas:7,ultima:'<b>fala</b> de teste'};setTimeout(()=>chegou('iaProg'),40)}};
window.__fim=r=>{ult.legendou=r;chegou('legendou')};window.__fimT=r=>{ult.traduziu=r;chegou('traduziu')};window.__ev=(k,r)=>{ult[k]=r;chegou(k)};
"""
OK=[0,0]
def ck(nome,cond,extra=''):
  OK[0 if cond else 1]+=1; print(('  ok  ' if cond else '  ERRO '),nome,extra)
with sync_playwright() as p:
  b=p.chromium.launch(); c=b.new_context(viewport={'width':412,'height':880},has_touch=True,is_mobile=True,device_scale_factor=2)
  c.add_init_script(MOCK); g=c.new_page(); er=[]; g.on('pageerror',lambda e:er.append(str(e)))
  W=lambda ms=350: g.wait_for_timeout(ms); E=g.evaluate
  g.goto(sys.argv[1]+'#arquivos'); W(900)
  t=g.inner_text('main'); ck('lista a pasta','rap.mp3' in t)
  ck('legenda com o nome do vídeo fica escondida; a solta aparece','clipe.srt' not in t and 'clipe (2).srt' not in t and 'solta.srt' in t and '5 arquivos' in t and 'clipe.traducao.json' not in t and 'dados.json' in t and 'com tradução' in t,t[:200].replace('\n','|'))
  ck('o vídeo ganha a marca "com legenda" e o áudio sem legenda não',E("[...document.querySelectorAll('main [data-a=arqToque]')].filter(b=>b.textContent.includes('com legenda')).map(b=>b.querySelector('b').textContent)")==['clipe.mp4'])
  E("void(App.legendaDe=(gl,i)=>!gl&&A.itens[i].n==='clipe.mp4'?'1\\n00:00:01,000 --> 00:00:02,000\\n<u>Oi</u>':'')")
  E("arqOpc(A.itens.findIndex(x=>x.n==='clipe.mp4'))"); W(300); t=g.inner_text('#f'); ck('opções do vídeo com legenda: ver e ocultar','Ver a legenda' in t and 'Ocultar legenda e tradução' in t)
  g.tap('#f [data-a=legVerA]'); W(300); ck('Ver a legenda abre o texto','00:00:01,000' in g.inner_text('#f') and g.locator('#f u').count()==0)
  E("arqOpc(A.itens.findIndex(x=>x.n==='clipe.mp4'))"); W(300); g.tap('#f [data-a=legAltA]'); W(500); ck('ocultar guarda a escolha para aquele vídeo',E("G.dados.vid['clipe.mp4'].lo")==True and E("G.dados.vid['clipe.mp4'].to")==True and '"vid"' in E('window.__sd'),str(E('G.dados.vid')))
  E("arqOpc(A.itens.findIndex(x=>x.n==='clipe.mp4'))"); W(300); ck('depois oferece mostrar de novo','Mostrar legenda e tradução' in g.inner_text('#f')); g.tap('#f [data-a=legAltA]'); W(500)
  E("arqOpc(A.itens.findIndex(x=>x.n==='rap.mp3'))"); W(300); ck('áudio sem legenda não mostra essas opções','Ver a legenda' not in g.inner_text('#f')); g.tap('#f .fx'); W(400)
  E("A.filtro='srt';desenhar()"); W(300); t=g.inner_text('main'); ck('filtro Só .srt mostra as legendas escondidas','clipe.srt' in t and 'clipe (2).srt' in t and 'solta.srt' in t); E("A.filtro='';desenhar()"); W(300)
  def segura(nome):
    E("n=>arqOpc(A.itens.findIndex(x=>x.n===n))",nome); W(400)
  segura('rap.mp3'); t=g.inner_text('#f'); ck('segurar um áudio mostra Criar legenda','Criar legenda' in t,t[:80].replace('\n','|'))
  g.tap('#f [data-a=arqLegenda]'); W(500); t=g.inner_text('#f'); ck('sem pacote: explica e oferece copiar o link','Falta o pacote' in t and 'Copiar o link' in t)
  g.tap('#f [data-a=iaLink]'); W(200); ck('copia o link dos pacotes',E('window.__c').count(['copiar','https://github.com/mivoo-studio/organizador/releases/tag/pacotes-ia'])==1)
  W(400)
  E("window.__est.zips=[{nome:'organizador-pacote-legendas-rapido.zip',id:'legendas-rapido',tam:36e7}]")
  segura('rap.mp3'); g.tap('#f [data-a=arqLegenda]'); W(500); t=g.inner_text('#f'); ck('com o zip na Download: oferece instalar','Instalar Legendas · rápido' in t,t[:120].replace('\n','|'))
  g.tap('#f [data-a=iaInstalar]'); W(150); ck('mostra a barra de instalação',g.locator('#iab').count()==1); W(900)
  t=g.inner_text('#f'); ck('instalou e voltou direto para criar a legenda','Idioma falado' in t and 'Francês' in t and ['instalar','organizador-pacote-legendas-rapido.zip'] in E('window.__c'),t[:80].replace('\n','|'))
  ck('com um pacote só não pergunta o modelo','Modelo' not in t)
  g.tap('#f [data-a=legIdioma][data-v=fr]'); W(250); g.tap('#f [data-a=legIr]'); W(300)
  ck('manda legendar com idioma e pacote',E('window.__c')[-1]==['legendar',False,0,'fr','legendas-rapido'],str(E('window.__c')[-1]))
  ck('progresso: porcentagem, falas e última fala como texto','42%' in g.inner_text('#iat') and '7 falas' in g.inner_text('#iat') and g.inner_text('#iau')=='<b>fala</b> de teste' and g.locator('#iau b').count()==0)
  g.tap('#iap [data-a=iaCancelar]'); W(150); ck('cancelar avisa o app',['cancelar'] in E('window.__c') and 'Parando' in g.inner_text('#iat'))
  E("window.__fim({saida:'rap.srt',falas:31,seg:140,dur:200,galeria:false,texto:'1\\n00:00:01,000 --> 00:00:02,500\\nPrimeira <b>fala</b>\\n'})"); W(500); t=g.inner_text('#f'); ck('fim: mostra o nome, as falas e o tempo','Legenda pronta' in t and 'rap.srt' in t and '31 falas' in t and '2 min' in t,t.replace('\n','|')[:160])
  g.tap('#f [data-a=legVer]'); W(300); ck('Ver a legenda mostra o texto do .srt','00:00:01,000 --> 00:00:02,500' in g.inner_text('#f') and g.locator('#f .txt b').count()==0)
  c2=E("srtLer('1\\n00:00:01,000 --> 00:00:02,500\\nOi\\nmundo\\n\\n2\\r\\n00:01:00,250 --> 00:01:03,000\\r\\nSegunda\\n\\nlixo sem tempo\\n')")
  ck('lê o .srt (tempos, duas linhas, ignora bloco sem tempo)',c2==[[1,2.5,'Oi\nmundo'],[60.25,63,'Segunda']],str(c2))
  ck('acha a fala do instante',E("[srtEm(srtLer('1\\n00:00:01,000 --> 00:00:02,500\\nOi'),1.7),srtEm(srtLer('1\\n00:00:01,000 --> 00:00:02,500\\nOi'),5)]")==['Oi',''])
  r=E("""(()=>{const sv=V;V={l:[7],p:0,cofre:false};App.legendaDe=(gl,i)=>gl&&i===7?'1\\n00:00:01,000 --> 00:00:02,500\\n<i>Yo</i>':'';const h=document.getElementById('v');const eraH=h.hidden;const sl=document.createElement('div');sl.className='sl';const v=document.createElement('video');sl.appendChild(v);h.appendChild(sl);
   const em=t=>{Object.defineProperty(v,'currentTime',{value:t,configurable:true});v.dispatchEvent(new Event('timeupdate'));const d=sl.querySelector('.leg');return d?[d.textContent,d.hidden,d.querySelectorAll('span *').length]:null};
   const o=[em(1.5),em(4)];G.itens=G.itens||[];G.itens[7]={c:'DCIM/sete.mp4',t:1,m:1,v:true,k:1,g:'',i:7};vpPoeV({lo:true});sl.querySelector('.leg').remove();o.push(em(1.5));vpPoeV({lo:false});sl.remove();V=sv;return o})()""")
  ck('vídeo tocando: a fala aparece por cima na hora certa e some depois, como texto; desligada não aparece',r==[['<i>Yo</i>',False,0],['',True,0],None],str(r))
  for r,frase in (({'vazio':True},'Não encontrei fala'),({'semSom':True},'Não achei som'),({'erro':True,'motivo':'<i>x</i>'},'Não consegui criar')):
    E("r=>window.__fim(r)",r); W(350); ck('aviso: '+frase,frase in g.inner_text('#f') and g.locator('#f i:not(.pux)').count()==0)
  E("window.__est.ocupado=true"); E("legAbrir(false,0)"); W(300); ck('não começa duas tarefas de IA ao mesmo tempo','Já tem uma tarefa' in g.inner_text('#f')); E("window.__est.ocupado=false")
  E("window.__est.pecas.legenda=false"); E("legAbrir(false,0)"); W(300); ck('sem a peça de áudio: avisa em vez de quebrar','indisponíveis' in g.inner_text('#f')); E("window.__est.pecas.legenda=true")
  E("window.__est.pacotes.push({id:'legendas-preciso',tam:55e7})"); E("legAbrir(false,1)"); W(300); t=g.inner_text('#f'); ck('com dois pacotes deixa escolher o modelo','Preciso' in t and 'Rápido' in t)
  g.tap('#f [data-a=legPacote][data-v=legendas-preciso]'); W(250); g.tap('#f [data-a=legIr]'); W(250); ck('usa o modelo escolhido',E('window.__c')[-1]==['legendar',False,1,'fr','legendas-preciso'],str(E('window.__c')[-1]))
  E("window.__fim({cancelado:true})"); W(500)
  # ----- traduzir o texto do vídeo -----
  E("location.hash='#arquivos'"); W(700); E("window.__est.pacotes=[];window.__est.zips=[];window.__est.pecas.traducao=true")
  E("arqOpc(A.itens.findIndex(x=>x.n==='clipe.mp4'))"); W(300); t=g.inner_text('#f'); ck('vídeo oferece Traduzir texto do vídeo e Ver a tradução','Traduzir texto do vídeo' in t and 'Ver a tradução' in t)
  E("arqOpc(A.itens.findIndex(x=>x.n==='rap.mp3'))"); W(300); ck('áudio não oferece traduzir texto','Traduzir texto' not in g.inner_text('#f'))
  E("arqOpc(A.itens.findIndex(x=>x.n==='clipe.mp4'))"); W(300); g.tap('#f [data-a=arqTv]'); W(400); t=g.inner_text('#f'); ck('pergunta o idioma do texto da tela','Inglês' in t and 'Francês' in t and 'O vídeo não é alterado' in t)
  ck('vem marcado Legenda e balões, com a opção Todo texto da tela','Legenda e balões' in t and 'Todo texto da tela' in t and 'Tenta ignorar o que é do cenário' in t)
  g.tap('#f [data-a=tvTudo][data-v="1"]'); W(250); ck('trocar explica o outro modo','inclusive placa' in g.inner_text('#f')); g.tap('#f [data-a=tvTudo][data-v="0"]'); W(250)
  g.tap('#f [data-a=tvIdioma][data-v=fr]'); W(250); g.tap('#f [data-a=tvIr]'); W(400); t=g.inner_text('#f'); ck('francês sem pacotes: pede os dois','Faltam os pacotes de tradução' in t and 'Tradução · francês' in t and 'Tradução · inglês' in t and 'usa os dois' in t,t[:200].replace('\n','|'))
  g.tap('#f .fx'); W(400); E("window.__est.pacotes=[{id:'traducao-en-pt',tam:35e7}];window.__est.zips=[{nome:'organizador-pacote-traducao-fr-en.zip',id:'traducao-fr-en',tam:14e7},{nome:'organizador-pacote-traducao-en-pt.zip',id:'traducao-en-pt',tam:35e7}]")
  E("tvAbrir(false,1)"); W(300); g.tap('#f [data-a=tvIr]'); W(400); t=g.inner_text('#f'); ck('com o inglês instalado: oferece instalar só o francês','Instalar Tradução · francês' in t and 'Instalar Tradução · inglês' not in t,t[:160].replace('\n','|'))
  g.tap('#f .fx'); W(400); E("window.__est.pacotes.push({id:'traducao-fr-en',tam:14e7})"); E("tvAbrir(false,1)"); W(300); g.tap('#f [data-a=tvIr]'); W(300)
  ck('manda traduzir com o idioma escolhido',E('window.__c')[-1]==['traduzir',False,1,'fr',True],str(E('window.__c')[-1]))
  ck('progresso da tradução mostra a última frase','Traduzindo… 80%' in g.inner_text('#iat') and g.inner_text('#iau')=='Olá')
  E("window.__fimT({falas:12,seg:95,dur:60,amostra:'Hello <b>\\n→ Olá',galeria:false})"); W(500); t=g.inner_text('#f'); ck('fim: quantos textos, tempo e amostra','Tradução pronta' in t and '12 textos traduzidos' in t and '→ Olá' in t and g.locator('#f .txt b').count()==0,t[:160].replace('\n','|'))
  E("window.__fimT({vazio:true,soCenario:true})"); W(350); ck('só texto de cenário: avisa e aponta a outra opção','Não achei legenda neste vídeo' in g.inner_text('#f'))
  E("window.__fimT({vazio:true})"); W(350); ck('vídeo sem texto na tela: explica','Não achei texto na imagem' in g.inner_text('#f')); g.tap('#f .fx'); W(400)
  E("window.__tela=JSON.stringify({v:1,de:'en',falas:[{a:1,z:3,x:.2,y:.8,w:.6,h:.1,o:'HELLO\\nTHERE',t:'Olá <i>aí</i>'},{a:2,z:4,x:.1,y:.05,w:.3,h:.05,o:'Top',t:'Topo'},{a:9,z:9,x:0,y:0,w:1,h:1,o:'x',t:''}]})")
  E("arqOpc(1)"); W(300); g.tap('#f [data-a=tvVerA]'); W(300); t=g.inner_text('#f'); ck('Ver a tradução lista original e tradução com o tempo','0:01  HELLO THERE' in t and '→ Olá <i>aí</i>' in t and g.locator('#f .txt i').count()==0,t[:160].replace('\n','|')); g.tap('#f .fx'); W(400)
  r=E("""(()=>{const sv=V;V={l:[1],p:0,cofre:false};const antL=App.legendaDe,antT=App.telaDe;App.legendaDe=()=>'';App.telaDe=(gl,i)=>gl&&i===1?window.__tela:'';const h=document.getElementById('v');const sl=document.createElement('div');sl.className='sl';sl.style.cssText='position:absolute;left:0;top:0;width:400px;height:800px';const v=document.createElement('video');v.style.cssText='position:absolute;left:0;top:200px;width:400px;height:400px';Object.defineProperty(v,'videoWidth',{value:800});Object.defineProperty(v,'videoHeight',{value:400});sl.appendChild(v);h.hidden=false;h.appendChild(sl);
   const em=t=>{Object.defineProperty(v,'currentTime',{value:t,configurable:true});v.dispatchEvent(new Event('timeupdate'));const d=sl.querySelector('.tela');return d?[...d.children].map(b=>[b.textContent,Math.round(parseFloat(b.style.left)),Math.round(parseFloat(b.style.top)),Math.round(parseFloat(b.style.width)),b.children.length]):null};
   const o=[em(0.5),em(1.5),em(2.5),em(5)];G.itens=G.itens||[];G.itens[1]=G.itens[1]||{c:'DCIM/um.mp4',t:1,m:1,v:true,k:1,g:'',i:1};vpPoeV({to:true});sl.querySelectorAll('.tela').forEach(x=>x.remove());o.push(em(1.5));vpPoeV({to:false});sl.remove();h.hidden=true;V=sv;App.legendaDe=antL;App.telaDe=antT;return o})()""")
  ck('vídeo tocando: a tradução cobre o lugar do texto original, na hora certa, como texto',r==[None,[['Olá <i>aí</i>',75,457,250,0]],[['Olá <i>aí</i>',75,457,250,0],['Topo',35,307,130,0]],None,None],str(r))
  E("location.hash='#ia'"); W(600); t=g.inner_text('main'); ck('tela Inteligência lista o que funciona e os pacotes',all(x in t for x in ['Ferramentas','Pacotes','Legendas rápidas','Ler texto de imagem','Traduzir um vídeo','Tradução do francês','Instalado']) and 'funciona' not in t and 'internet' not in t)
  g.tap('main [data-a=iaTira][data-v=traducao-en-pt]'); W(300); ck('remover pacote pergunta antes',['remover','traducao-en-pt'] not in E('window.__c') and 'Remover' in g.inner_text('#f')); g.tap('#f [data-a=iaRemover]'); W(400); ck('remove um pacote',['remover','traducao-en-pt'] in E('window.__c'))
  g.screenshot(path='/home/claude/work/ia.png')
  E("location.hash='#conf'"); W(500); ck('ajustes levam para Inteligência',g.locator('main a[href="#ia"]').count()==1)
  # ----- legenda curta e tradução da legenda -----
  r=E("""(()=>{const longa='Hello everyone and welcome back to the channel, today we are going to talk about something really important. I hope you enjoy it and stay until the end of the video.';const c=srtCurta([[10,20,longa],[20,21,'Ok.']]);return [c.length,c.every(x=>x[2].length<=84),c[0][0],Math.round(c[c.length-2][1]),c.slice(0,-1).map(x=>x[2]).join(' ')===longa,c[c.length-1][2],c.slice(0,-1).every((x,i,a)=>i===0||Math.abs(x[0]-a[i-1][1])<1e-9)]})()""")
  ck('legenda comprida vira pedaços de até duas linhas, sem perder palavra nem tempo',r[0]>=4 and r[1] and r[2]==10 and r[3]==20 and r[4] and r[5]=='Ok.' and r[6],str(r))
  E("location.hash='#arquivos'"); W(700); E("window.__est.pacotes=[{id:'traducao-en-pt',tam:35e7}];window.__est.pecas.traducao=true;void(App.traduzirLegenda=(g,p,i)=>{window.__c.push(['traduzirLeg',g,p,i])})")
  E("arqOpc(A.itens.findIndex(x=>x.n==='clipe.mp4'))"); W(300); ck('vídeo com legenda oferece Traduzir a legenda','Traduzir a legenda' in g.inner_text('#f'))
  E("arqOpc(A.itens.findIndex(x=>x.n==='rap.mp3'))"); W(300); ck('sem legenda não oferece','Traduzir a legenda' not in g.inner_text('#f'))
  E("arqOpc(A.itens.findIndex(x=>x.n==='clipe.mp4'))"); W(300); g.tap('#f [data-a=arqTl]'); W(300); g.tap('#f [data-a=tlIdioma][data-v=en]'); W(200); g.tap('#f [data-a=tlIr]'); W(300)
  ck('manda traduzir a legenda',E('window.__c')[-1][0]=='traduzirLeg' and E('window.__c')[-1][3]=='en',str(E('window.__c')[-1]))
  E("window.__ev('traduziuLeg',{falas:12,seg:20,saida:'clipe.pt.srt',amostra:'Hi\\n→ Oi',galeria:false})"); W(400); t=g.inner_text('#f'); ck('fim: avisa e mostra amostra, e o vídeo passa a abrir em português','Legenda traduzida' in t and '12 falas' in t and '→ Oi' in t and E("G.dados.vid['clipe.mp4'].li")=='pt',t[:100].replace('\n','|')); g.tap('#f .fx'); W(300)
  E("window.__ev('traduziuLeg',{semLegenda:true})"); W(300); ck('sem legenda: manda criar primeiro','ainda não tem legenda' in g.inner_text('#f')); g.tap('#f .fx'); W(300)
  # ----- traduzir o texto de uma imagem -----
  E("location.hash='#arquivos'"); W(700); E("window.__est.pacotes=[{id:'traducao-en-pt',tam:35e7}];window.__est.pecas.traducao=true;void(App.traduzirImagem=(g,p,i)=>{window.__c.push(['traduzirImg',g,p,i])})")
  E("arqOpc(A.itens.findIndex(x=>x.n==='foto1.jpg'))"); W(300); ck('foto oferece Traduzir o texto','Traduzir o texto' in g.inner_text('#f') and 'Ler o texto' in g.inner_text('#f'))
  g.tap('#f [data-a=arqTi]'); W(300); g.tap('#f [data-a=tiIdioma][data-v=en]'); W(200); g.tap('#f [data-a=tiIr]'); W(300)
  ck('manda traduzir a imagem com o idioma',E('window.__c')[-1][0]=='traduzirImg' and E('window.__c')[-1][3]=='en',str(E('window.__c')[-1]))
  E("window.__ev('traduziuImg',{blocos:[{x:.1,y:.2,w:.5,h:.1,t:'Promoção <b>hoje</b>',bg:'#FFFFFF',fg:'#111111',g:0}],pares:[{o:'SALE\\nTODAY',t:'Promoção <b>hoje</b>'}],texto:'Promoção hoje',nome:'foto1.jpg',galeria:false,p:2})"); W(400); t=g.inner_text('#f')
  ck('mostra original e tradução, com copiar e salvar','SALE TODAY' in t and '→ Promoção <b>hoje</b>' in t and 'Copiar a tradução' in t and 'Salvar em .txt' in t and g.locator('#f .txt b').count()==0 and E('document.getElementById("iap").hidden'),t[:120].replace('\n','|'))
  g.tap('#f [data-a=txtCopiar]'); W(300); ck('copia a tradução',['copiar','Promoção hoje'] in E('window.__c'))
  r=E("""(()=>{const sv=V;TiB={5:[{x:.1,y:.2,w:.5,h:.05,t:'Promoção',bg:'#FAFAFA',fg:'#111111',g:false},{x:.1,y:.3,w:.1,h:.05,t:'Uma frase bem comprida que não cabe na largura',bg:'#202020',fg:'#FFFFFF',g:false},{x:.5,y:.5,w:.2,h:.05,t:'Torto',bg:'#FFFFFF',fg:'#111111',g:true}]};V={l:[5],p:0,cofre:false,url:{5:'data:image/gif;base64,R0lGODlhAQABAAAAACw='},meta:{}};G.itens=[];G.itens[5]={c:'a.jpg',t:1,m:1,v:false,g:'',i:5};const h=document.getElementById('v');h.hidden=false;h.innerHTML='<div class="sl at" style="position:absolute;left:0;top:0;width:400px;height:800px"><div class="zm" style="width:400px;height:800px;position:relative"><img class="fit" src="mini.jpg"></div></div>';
   const im=h.querySelector('img');Object.defineProperty(im,'naturalWidth',{value:800});Object.defineProperty(im,'naturalHeight',{value:800});imgTrad();const o={mini:!h.querySelector('.timg')};im.setAttribute('src',V.url[5]);imgTrad();
   const K=+h.querySelector('.timg').dataset.k;o.K=K;o.esc=h.querySelector('.timg').style.transform;const bs=[...h.querySelectorAll('.timg div')],n=x=>Math.round(parseFloat(x)/K);o.q=bs.length;o.a=[bs[0].textContent,n(bs[0].style.left),n(bs[0].style.top),n(bs[0].style.width),n(bs[0].style.height),bs[0].style.background,bs[0].style.color];
   o.f1=parseFloat(bs[0].style.fontSize)/K;o.f2=parseFloat(bs[1].style.fontSize)/K;o.real=parseFloat(bs[1].style.fontSize);o.dentro=bs.every(b=>b.scrollHeight<=b.clientHeight+1&&getComputedStyle(b).overflow==='hidden'&&getComputedStyle(b).whiteSpace==='nowrap');o.cor2=bs[1].style.color;
   V.tiOff=true;imgTrad();o.off=!h.querySelector('.timg');h.innerHTML='';h.hidden=true;V=sv;return o})()""")
  ck('não desenha em cima da miniatura (recortada), só da foto inteira',r['mini']==True)
  ck('cada linha fica exatamente no lugar e do tamanho do texto original, com a cor do papel',r['q']==2 and r['a'][:5]==['Promoção',40,280,200,20] and '250, 250, 250' in r['a'][5] and '17, 17, 17' in r['a'][6],str(r['a']))
  ck('texto comprido encolhe a letra em vez de passar do lugar; fundo escuro ganha letra clara',15<=r['f1']<=17 and 8<=r['f2']<16 and r['dentro'] and '255, 255, 255' in r['cor2'],str([r['f1'],r['f2'],r['dentro'],r['cor2']]))
  ck('linha torta não ganha faixa; dá para ocultar tudo',r['off']==True)
  ck('letra miúda: o quadro é montado ampliado e reduzido, então nenhuma letra fica abaixo do mínimo do navegador',r['K']>=2 and r['real']>=14 and ('scale(%s)'%(1/r['K']))[:9] in r['esc'],str([r['K'],r['real'],r['esc']]))
  r2=E("""(()=>{const sv=V;TiB={5:[...Array(40)].map((_,i)=>({x:.05,y:.01+i*.02,w:.3,h:.012,t:'Linha de texto pequeno número '+i,bg:'#FFFFFF',fg:'#111111',g:false}))};V={l:[5],p:0,cofre:false,url:{5:'data:image/gif;base64,R0lGODlhAQABAAAAACw='},meta:{}};G.itens=[];G.itens[5]={c:'a.jpg',t:1,m:1,v:false,g:'',i:5};const h=document.getElementById('v');h.hidden=false;h.innerHTML='<div class="sl at" style="position:absolute;left:0;top:0;width:400px;height:800px"><div class="zm" style="width:400px;height:800px;position:relative"><img class="fit" src="'+V.url[5]+'"></div></div>';
   const im=h.querySelector('img');Object.defineProperty(im,'naturalWidth',{value:1600});Object.defineProperty(im,'naturalHeight',{value:1200});imgTrad();const d=h.querySelector('.timg'),K=+d.dataset.k,bs=[...d.children];
   const o={K,q:bs.length,altura:parseFloat(bs[0].style.height)/K,fonte:parseFloat(bs[0].style.fontSize)/K,real:parseFloat(bs[0].style.fontSize),cabe:bs.every(b=>b.scrollWidth<=b.clientWidth+1&&b.scrollHeight<=b.clientHeight+1),vis:bs[0].getBoundingClientRect().height};h.innerHTML='';h.hidden=true;V=sv;return o})()""")
  ck('texto pequeno (linha de 3,6 pontos): a letra acompanha, cabe inteira na faixa e na tela ocupa a altura da linha',r2['q']==40 and abs(r2['altura']-3.6)<0.1 and r2['fonte']<3.6 and r2['real']>=14 and r2['cabe'] and abs(r2['vis']-3.6)<0.2,str(r2))
  # ----- tocador de vídeo e progresso em segundo plano -----
  r=E("""(()=>{const sv=V,o={};G.dados.vid={};
   G.itens=[{c:'DCIM/a.mp4',t:1,m:1,v:true,g:'LTfr',i:0}];V={l:[0],p:0,cofre:false,toca:true,ctl:false,url:{},meta:{},tira:{0:['data:image/gif;base64,R0lGODlhAQABAAAAACw=','']}};
   App.legendaDe=()=>'1\\n00:00:01,000 --> 00:00:09,000\\nFala';App.legendaPtDe=()=>'1\\n00:00:01,000 --> 00:00:09,000\\nFala PT';App.telaDe=()=>JSON.stringify({falas:[{a:0,z:9,x:.2,y:.8,w:.6,h:.1,o:'Bonjour',t:'Olá',e:'Hello',f:true}]});App.quadroFoto=(i,s)=>{window.__q=[i,s]};
   const h=document.getElementById('v');h.hidden=false;h.innerHTML='<div class="trilho" id="tr"><div class="sl at" style="position:absolute;inset:0"><video></video></div></div>';const vd=h.querySelector('video');
   let ct=12;Object.defineProperty(vd,'duration',{value:80});Object.defineProperty(vd,'currentTime',{get:()=>ct,set:x=>{ct=x}});let pausado=false;Object.defineProperty(vd,'paused',{get:()=>pausado});vd.play=()=>{pausado=false};vd.pause=()=>{pausado=true};
   pvDesenha();o.limpo=h.querySelectorAll('.pv button').length;
   V.ctl=true;pvDesenha();o.botoes=[...h.querySelectorAll('.pv [data-x]')].map(b=>b.dataset.x).join(',');o.tempo=document.getElementById('pva').textContent+'/'+document.getElementById('pvd').textContent;o.pos=document.querySelector('.fio9 u').style.left;o.tira=V.tira[V.l[V.p]].filter(x=>x).length;
   pvAcao('pvMais');o.mais=ct;pvAcao('pvMenos');pvAcao('pvMenos');o.menos=ct;pvAcao('pvPlay');o.pausou=pausado;o.icone=h.querySelector('[data-x=pvPlay]').getAttribute('aria-label');pvAcao('pvPlay');
   ct=2;vd.dispatchEvent(new Event('timeupdate'));o.leg=(h.querySelector('.leg')||{}).textContent;pvAcao('pvLegIdi');ct=2;vd.dispatchEvent(new Event('timeupdate'));o.orig=(h.querySelector('.leg')||{}).textContent;o.trad=(h.querySelector('.tela div')||{}).textContent;
   pvAcao('pvIdi');o.en=(h.querySelector('.tela div')||{}).textContent;o.idi=h.querySelector('[data-x=pvIdi]').textContent;pvAcao('pvIdi');
   pvAcao('pvTrad');o.semTrad=!h.querySelector('.tela');o.legFica=(h.querySelector('.leg')||{}).textContent;pvAcao('pvLeg');o.semLeg=!h.querySelector('.leg');o.guardou=JSON.stringify(G.dados.vid['DCIM/a.mp4']);pvAcao('pvTrad');pvAcao('pvLeg');o.outro=JSON.stringify(vpDe('DCIM/outro.mp4'));
   const st=document.getElementById('pvf'),rc=st.getBoundingClientRect();st.onpointerdown({stopPropagation(){},pointerId:1,clientX:rc.left+rc.width/2});st.onpointerup();o.meio=Math.round(ct);
   pvAcao('pvFoto');o.foto=window.__q;
   h.innerHTML='';h.hidden=true;V=sv;return o})()""")
  ck('vídeo tocando: tela limpa, sem botão nenhum',r['limpo']==0,str(r['limpo']))
  ck('toque: -10, +10, legenda, tradução, idioma, print, -10, pausar, +10',r['botoes']=='pvMenos,pvMais,pvLeg,pvLegIdi,pvTrad,pvIdi,pvFoto,pvGira,pvVolAb,pvPlay,pvVelAb',r['botoes'])
  ck('mostra o tempo, a posição e a tira de miniaturas',r['tempo']=='0:12/1:20' and r['pos']=='15%' and r['tira']==1,str([r['tempo'],r['pos'],r['tira']]))
  ck('avança e volta 10 segundos',r['mais']==22 and r['menos']==2,str([r['mais'],r['menos']]))
  ck('pausa e oferece continuar',r['pausou']==True and r['icone']=='Continuar')
  ck('legenda em português por padrão; o botão troca para a original; tradução da tela junto',r['leg']=='Fala PT' and r['orig']=='Fala' and r['trad']=='Olá',str([r['leg'],r['orig'],r['trad']]))
  ck('troca o idioma da tradução para inglês',r['en']=='Hello' and r['idi']=='EN',str([r['en'],r['idi']]))
  ck('ocultar a tradução deixa a legenda; ocultar a legenda tira a legenda',r['semTrad'] and r['legFica']=='Fala' and r['semLeg'])
  ck('o que eu ligo ou desligo fica guardado para aquele vídeo, sem mexer nos outros','"lo":true' in r['guardou'] and '"to":true' in r['guardou'] and '"li":"orig"' in r['guardou'] and r['outro']=='{}',str([r['guardou'],r['outro']]))
  ck('tocar no meio da tira leva ao meio do vídeo',r['meio']==40,str(r['meio']))
  ck('print manda salvar o quadro daquele segundo',r['foto']==[0,40] or r['foto'][0]==0,str(r['foto']))
  E("location.hash='#galeria'"); W(500)
  r=E("""(()=>{G.itens=[{c:'DCIM/a.mp4',t:1,m:1,v:true,g:'LTfr',i:0},{c:'DCIM/b.mp4',t:1,m:1,v:true,g:'',i:1}];const s=selos(G.itens[0]);const d=document.createElement('div');d.innerHTML=s;const o={selos:d.querySelectorAll('.selo').length,idi:(d.querySelector('.idi')||{}).textContent};
   iaBarra('Criando a tradução…',{gal:true,i:1,de:'en'});o.pil=!document.getElementById('iap').hidden&&document.getElementById('iat').textContent;o.folha=document.getElementById('f').hidden;
   window.__ev('iaProg',{tipo:'le',parte:.3});o.prog=document.getElementById('iat').textContent+'|'+document.getElementById('iab').style.width;
   window.__ev('traduziu',{falas:3,seg:9,dur:20,amostra:'a',galeria:true});o.fim=document.getElementById('iap').hidden;o.marca=G.itens[1].g;return o})()""")
  ck('miniatura: selo de legenda, selo de tradução e idioma',r['selos']==2 and r['idi']=='FR→PT',str(r))
  ck('tarefa de IA vira pílula de progresso, sem folha na frente',r['pil']=='Criando a tradução…' and r['folha']==True,str([r['pil'],r['folha']]))
  ck('a pílula acompanha o progresso e some no fim',r['prog']=='Lendo o texto da tela… 30%|30%' and r['fim']==True,str([r['prog'],r['fim']]))
  ck('ao terminar, o vídeo ganha o selo na hora',r['marca']=='Ten',r['marca'])
  g.tap('#f .fx'); W(300)
  # ----- ordem guardada por álbum e ordem das páginas do PDF -----
  r=E("""(()=>{const o={};G.itens=[['DCIM/X/b.jpg',5,9,0,''],['DCIM/X/a.jpg',7,8,0,''],['Pictures/Y/z.jpg',5,7,0,''],['DCIM/X/c10.jpg',5,6,0,''],['DCIM/X/c2.jpg',5,5,0,'']].map((a,i)=>({c:a[0],t:a[1],m:a[2],v:false,k:0,g:'',i}));G.dados.ord={};G.dados.albuns=[];acoes.tipo('foto');desenhar();
   const k=G.albs.findIndex(a=>a.pasta==='DCIM/X'),k2=G.albs.findIndex(a=>a.pasta==='Pictures/Y');abrirAlbum(k,false);o.padrao=G.ordem+G.desc;acoes.ordem('nome');o.nome=G.ordem+G.desc;desenhar();o.vis=G.vis.map(x=>nomeDe(x.c)).join(',');
   acoes.filtro('jpg');acoes.modo();acoes.sairAlbum();abrirAlbum(k2,false);o.outro=G.ordem+G.desc;o.outroF=G.filtro+'|'+G.modo;acoes.modo();acoes.sairAlbum();abrirAlbum(k,false);o.volta=G.ordem+G.desc;o.voltaF=G.filtro+'|'+G.modo;acoes.filtro('');acoes.modo();o.salvo=window.__sd.includes('"ord"');acoes.sairAlbum();
   App.converter=(g,ids,tipo,fmt,q,nome)=>{window.__cv=[ids,tipo,nome]};convAbrir(true,[0,1,3,4]);Cv.fmt='pdf';convIr();o.tela=document.getElementById('f').textContent.includes('Ordem das páginas');const N=()=>[...document.querySelectorAll('#ordp .pgc')].map(e=>e.querySelector('i').textContent+':'+e.querySelector('em').textContent).join(',');o.ini=N();
   acoes.pgNome();o.porNome=N();acoes.pgInv();o.inv=N();
   const cs=[...document.querySelectorAll('#ordp .pgc')],r0=cs[0].getBoundingClientRect(),r2=cs[2].getBoundingClientRect();cs[0].dispatchEvent(new PointerEvent('pointerdown',{bubbles:true,clientX:r0.left+5,clientY:r0.top+5}));document.dispatchEvent(new PointerEvent('pointermove',{bubbles:true,clientX:r2.left+r2.width/2,clientY:r2.top+r2.height/2}));document.dispatchEvent(new PointerEvent('pointerup',{bubbles:true}));o.arr=N();o.ids=Cv.ids.join(',');
   acoes.pgOk();o.pedeNome=!!document.getElementById('campo');acoes.ok();o.conv=JSON.stringify(window.__cv);G.msg='';return o})()""")
  ck('a ordem escolhida num álbum fica guardada só para ele e volta quando abre de novo',r['padrao']=='datatrue' and r['nome']=='nomefalse' and r['outro']=='datatrue' and r['volta']=='nomefalse' and r['outroF']=='|lista' and r['voltaF']=='jpg|lista' and r['salvo'] and r['vis']=='a.jpg,b.jpg,c2.jpg,c10.jpg',str(r))
  ck('juntar em PDF abre a grade com a ordem das páginas',r['tela'] and r['ini']=='1:b.jpg,2:a.jpg,3:c10.jpg,4:c2.jpg',r['ini'])
  ck('ordena por nome (com número certo) e inverte',r['porNome']=='1:a.jpg,2:b.jpg,3:c2.jpg,4:c10.jpg' and r['inv']=='1:c10.jpg,2:c2.jpg,3:b.jpg,4:a.jpg',str([r['porNome'],r['inv']]))
  ck('arrastar troca de lugar e renumera',r['arr']=='1:c2.jpg,2:b.jpg,3:c10.jpg,4:a.jpg' and r['ids']=='4,0,3,1',str([r['arr'],r['ids']]))
  ck('depois pede o nome e converte na ordem escolhida',r['pedeNome'] and r['conv']=='["[4,0,3,1]","imgpdf","Fotos"]',r['conv'])
  # ----- galeria com áudio e documento -----
  r=E("""(()=>{const o={};window.__ab=[];App.pdfGal=i=>{window.__ab.push(['pdf',i]);return '{"erro":true}'};App.galTexto=i=>JSON.stringify({texto:'linha <b>1</b>',cortado:false});App.galFora=i=>{window.__ab.push(['fora',i]);return true};App.abrir=()=>{};
   G.itens=[['DCIM/Cam/a.jpg',5,9,0,''],['DCIM/Cam/v.mp4',5,8,1,'L'],['Music/rap.mp3',5,7,2,''],['Music/b.m4a',5,6,2,''],['Documents/c.pdf',5,5,3,''],['Documents/n.txt',5,4,3,''],['Download/p.docx',5,3,3,'']].map((a,i)=>({c:a[0],t:a[1],m:a[2],v:a[3]===1,k:a[3],g:a[4],i}));
   G.album=null;G.sub='albuns';G.sel=null;G.dados.albuns=[];const T=t=>{acoes.tipo(t);desenhar();return [...document.querySelectorAll('main .alb b')].map(b=>b.textContent).join(',')};
   o.botoes=[...document.querySelectorAll('main .tps9 button')].map(b=>b.dataset.v).join(',');o.foto=T('foto');o.video=T('video');o.audio=T('audio');o.doc=T('doc');o.capa=!!document.querySelector('main .alb .tipoA');o.etq=document.querySelector('main .alb .etq').textContent;
   acoes.sub('todas');desenhar();o.lista=[...document.querySelectorAll('main [data-a=abrir]')].map(b=>b.querySelector('b').textContent).join(',');o.grade=!!document.querySelector('main .gr .cel[data-a=abrir]');
   abrirItem(4);o.pdf=JSON.stringify(window.__ab);fechar();abrirItem(5);o.txt=document.getElementById('f').textContent.includes('linha <b>1</b>')&&!document.querySelector('#f .txt b');fechar();abrirItem(6);o.fora=JSON.stringify(window.__ab[window.__ab.length-1]);
   galRail([6]);o.opDoc=document.getElementById('mn').textContent;mnFecha();galRail([2]);o.opAud=document.getElementById('mn').textContent;mnFecha();
   acoes.tipo('audio');acoes.sub('todas');desenhar();abrirItem(2);o.antes=!!document.querySelector('#v .aud');V.url[2]='data:audio/mp3;base64,AAAA';ver();o.som=!!document.querySelector('#v .aud')&&!!document.querySelector('#v video.som')&&document.querySelectorAll('#v .pv [data-x]').length>0;o.lista2=V&&V.l.join(',');V=null;ver();return o})()""")
  ck('galeria tem quatro tipos: foto, vídeo, áudio e documento',r['botoes']=='tudo,foto,video,audio,doc',r['botoes'])
  ck('cada tipo mostra só as pastas que têm aquele tipo',r['foto']=='Cam' and r['video']=='Cam' and r['audio']=='Music' and set(r['doc'].split(','))=={'Documents','Download'},str([r['foto'],r['video'],r['audio'],r['doc']]))
  ck('álbum de documento tem capa com ícone e a contagem',r['capa'] and r['etq'].startswith(('1','2')),r['etq'])
  ck('documentos aparecem em lista com o nome',r['lista']=='c.pdf,n.txt,p.docx' and not r['grade'],r['lista'])
  ck('PDF abre no leitor do app, texto abre na folha, o resto vai para outro app',r['pdf']=='[["pdf",4]]' and r['txt'] and r['fora']=='["fora",6]',str([r['pdf'],r['txt'],r['fora']]))
  r3=E("""(()=>{G.minis={};const d=document.createElement('div');d.innerHTML=imgMini(4)+imgMini(5)+imgMini(2);document.body.appendChild(d);const o={pede:d.querySelectorAll('img[data-m]:not([src]):not([data-f])').length,idx:(d.querySelector('img[data-m]')||{dataset:{}}).dataset.m,some:getComputedStyle(d.querySelector('img')).display};G.minis[4]='data:image/gif;base64,R0lGODlhAQABAAAAACw=';d.innerHTML=imgMini(4);o.mostra=getComputedStyle(d.querySelector('img')).display!=='none'&&getComputedStyle(d.querySelector('em')).display==='block';d.remove();G.minis={};return o})()""")
  ck('PDF pede a miniatura da primeira página; texto e áudio ficam com o ícone',r3['pede']==1 and r3['idx']=='4' and r3['some']=='none' and r3['mostra'],str(r3))
  ck('opções de documento e de áudio','Abrir com outro app' in r['opDoc'] and 'Converter' not in r['opDoc'] and 'Criar legenda' in r['opAud'] and 'Traduzir texto do vídeo' not in r['opAud'],r['opAud'][:80])
  ck('áudio abre o tocador com os controles, só entre os áudios',r['som'] and r['lista2']=='2,3',str([r['som'],r['lista2']]))
  ck('sem erro de script',not er,str(er[:3])); b.close()
print('TOTAL ok',OK[0],'erros',OK[1])
