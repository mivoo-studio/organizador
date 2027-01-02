import subprocess,time,json,base64,sys,io
from playwright.sync_api import sync_playwright
from pypdf import PdfReader
MOCK = """
window.__log=[];window.__out=null;window.__fim=[];const D=1766000000000;let ult={};
window.App={temAcesso:()=>true,pedirAcesso:()=>{},espaco:()=>JSON.stringify({total:256e9,dados:235e9,livre:25e9}),
 iniciar:k=>{ult[k]=k==='galeria'?{itens:[['DCIM/Camera/a.jpg',25e6,D,0],['DCIM/Camera/b.jpg',2e5,D-9e7,0],['DCIM/Camera/c.jpg',7e8,D-18e7,0]]}:{itens:[]};setTimeout(()=>chegou(k),30)},pegar:k=>JSON.stringify(ult[k]),
 listarPasta:rel=>{ult.pasta={rel,itens:[['relatorio.pdf',0,PDF_TAM,D,0],['foto1.jpg',0,3e6,D,0],['foto2.jpg',0,2e6,D,0],['logo.png',0,1e6,D,0],['notas.txt',0,900,D,0],['video.mp4',0,9e7,D,0]]};setTimeout(()=>chegou('pasta'),30)},
 pdfArq:i=>JSON.stringify({paginas:PDF_PAGS,tam:PDF_TAM}),
 pdfLer:(ini,n)=>btoa(PDF_BIN.slice(ini,ini+n)),pdfPagina:(id,n)=>{},
 pdfInfo:()=>JSON.stringify({tam:PDF_TAM,cofre:false,mod:D,local:'Documents/Contratos'}),
 pdfSalvarIni:()=>{window.__out=[];return true},pdfSalvarParte:b=>{window.__out.push(b);return true},
 vibrar:t=>{window.__vib=(window.__vib||0)+1},pdfAbrirSalvo:()=>JSON.stringify({paginas:PDF_PAGS,tam:PDF_TAM}),pdfSalvarFim:ok=>{window.__fim.push(ok);return ok?JSON.stringify({nome:'relatorio (editado).pdf',tam:atob(window.__out.join('')).length}):'{"erro":true}'},
 miniaturas:j=>{},abrir:j=>{const o=JSON.parse(j);window.__abr=(window.__abr||[]).concat(o.idx);ult['ver'+o.id]={idx:o.idx,url:'data:image/svg+xml,'+encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" width="400" height="185"><rect width="400" height="185" fill="'+['#C2581A','#1F6F78','#7A2E4A'][o.idx]+'"/></svg>')};setTimeout(()=>chegou('ver'+o.id),20)},lerTexto:(gal,i)=>{window.__ler=[gal,i];ult.texto=window.__semTexto?{texto:'',nome:'a.jpg',galeria:gal,p:i}:{texto:'Valor pendente\\nVocê não possui faturas em aberto.\\n\\n<b>Total</b> 12,50',nome:'a.jpg',galeria:gal,p:i};setTimeout(()=>chegou('texto'),40)},copiar:t=>{window.__copiado=t;return true},salvarTexto:(gal,i,t)=>{window.__salvoTxt=[gal,i,t.length];return 'a.txt'},info:i=>JSON.stringify({w:4000,h:1848,gps:true,pr:[['@local','',''],['Pasta','DCIM/Camera','']],gr:[['Câmera',[['Modelo','Samsung Galaxy S25+','']]]]}),dados:()=>JSON.stringify(window.__dados||{}),salvarDados:j=>{window.__salvo=j;return true},subpastas:r=>JSON.stringify({pastas:r?[]:['Download','Fotos']}),arqCopiar:(ids,dest,nome)=>{window.__cop=[ids,dest,nome];ult.arqCopiou={n:JSON.parse(ids).length,falhou:0,destino:dest};setTimeout(()=>chegou('arqCopiou'),30)},arqResumo:i=>{},converter:(gal,ids,tipo,fmt,q,nome)=>{window.__conv=[gal,ids,tipo,fmt,q,nome];ult.converteu=(window.__conflita&&!nome)?{conflito:true,base:'a',tipo}:{n:JSON.parse(ids).length,falhou:0,saida:tipo==='imgpdf'?nome+'.pdf':'x.'+fmt,tipo,galeria:gal};setTimeout(()=>chegou('converteu'),30)},cofreEstado:()=>'{}',seguro:b=>{},cofreTrancar:()=>{}};
"""
OK=[0,0]
def ck(nome,cond,extra=''):
  OK[0 if cond else 1]+=1; print(('  ok  ' if cond else '  ERRO '),nome,extra)
def roda(origem):
  with sync_playwright() as p:
    b=p.chromium.launch(); c=b.new_context(viewport={'width':412,'height':880},has_touch=True,is_mobile=True,device_scale_factor=3)
    g0=b.new_page(); g0.set_content('<style>div{page-break-after:always;font:20px sans-serif;height:900px}</style>'+''.join(f'<div><h1>Capitulo {i}</h1><p>Texto da pagina {i} para selecionar e copiar. Organizador.</p></div>' for i in range(1,13))); g0.close(); pdf=open('/home/claude/work/t7/saida.pdf','rb').read()
    bin_js=''.join('\\x%02x'%x for x in pdf)
    c.add_init_script(f"const PDF_TAM={len(pdf)},PDF_PAGS=4,PDF_BIN=\"{bin_js}\";"+MOCK); g=c.new_page(); er=[]
    g.on('pageerror',lambda e:er.append(str(e)))
    W=lambda ms=350: g.wait_for_timeout(ms)
    g.goto(origem); W(600); (g.tap('nav a >> nth=1'),g.evaluate("acoes.tipo('foto');G.pilha=[];G.itens&&desenhar();0")); W(900); g.evaluate("acoes.sub('todas');desenhar();0"); W(700); g.tap('.cel[data-h] >> nth=0'); g.wait_for_selector('#v .sl.at img'); W(500)
    cdp=c.new_cdp_session(g)
    def T(tipo,pts): cdp.send('Input.dispatchTouchEvent',{'type':tipo,'touchPoints':[{'x':p[0],'y':p[1],'id':k} for k,p in enumerate(pts)]})
    r=g.evaluate("(()=>{const i=document.querySelector('#v .sl.at img').getBoundingClientRect();return [i.left,i.top,i.width,i.height,getComputedStyle(document.getElementById('v')).backgroundColor]})()")
    ck('abre em tela cheia, encostada nas bordas, sem nada por cima',abs(r[0])<1 and abs(r[2]-412)<1 and abs(r[3]-880)<1 and r[4]=='rgb(0, 0, 0)' and g.locator('#v .vb').count()==0 and g.locator('#v .pill,#v .topo').count()==0,str(r))
    ck('já pede a foto atual e as vizinhas',sorted(set(g.evaluate('window.__abr')))==[0,1],str(g.evaluate('window.__abr')))
    g.mouse.click(206,500); W(500); ck('toque na foto abre o menu, sem barra em cima',g.is_visible('#mn .mn9') and g.locator('#v .vb').count()==0); g.screenshot(path='/home/claude/work/m1.png')
    t=g.inner_text('#mn'); ck('menu da foto (com Converter, sem Selecionar vários)',all(x in t for x in ('Favoritar','Renomear','Detalhes','Converter','Mandar para o cofre','Lixeira')) and 'Selecionar' not in t); g.screenshot(path='/home/claude/work/m2.png'); g.mouse.click(60,500); W(350); ck('tocar fora fecha o menu e a foto continua',not g.is_visible('#mn') and g.is_visible('#v'))
    v0=g.evaluate('window.__vib||0')
    T('touchStart',[(350,500)]); [ (T('touchMove',[(350-d,500)]), g.wait_for_timeout(20)) for d in (30,60,90,120)]
    meio=g.evaluate("document.getElementById('tr').style.transform"); ck('arrastar: a foto acompanha o dedo',meio=='translateX(-120px)',meio)
    [ (T('touchMove',[(350-d,500)]), g.wait_for_timeout(20)) for d in (160,200)]; T('touchEnd',[]); W(600)
    ck('soltar passa para a próxima foto',g.evaluate('V.p')==1 and 'rgb' in g.evaluate("getComputedStyle(document.body).color") and g.evaluate("document.querySelector('#v .sl.at img').src").find('1F6F78')>0,str(g.evaluate('V.p')))
    ck('vibra de leve ao passar',g.evaluate('window.__vib||0')==v0+1)
    T('touchStart',[(200,500)]); [ (T('touchMove',[(200+d,500)]), g.wait_for_timeout(20)) for d in (20,40,50)]; g.wait_for_timeout(350); T('touchEnd',[]); W(500); ck('arrastar pouco e devagar volta para a mesma',g.evaluate('V.p')==1 and g.evaluate("document.getElementById('tr').style.transform") in ('translateX(0px)',''))
    T('touchStart',[(180,440),(230,440)]); [ (T('touchMove',[(180-d,440),(230+d,440)]), g.wait_for_timeout(20)) for d in (20,40,60,75)]; T('touchEnd',[]); W(300)
    z=g.evaluate('Zm.s'); ck('pinça aumenta a foto',abs(z-4)<0.4 and 'scale' in g.evaluate("document.querySelector('#v .sl.at .zm').style.transform"),str(z))
    T('touchStart',[(300,500)]); [ (T('touchMove',[(300-d,500)]), g.wait_for_timeout(20)) for d in (40,90,140)]; T('touchEnd',[]); W(400); ck('com zoom, arrastar move a foto e não troca',g.evaluate('V.p')==1 and g.evaluate('Zm.x')<-100)
    g.mouse.click(206,500); g.wait_for_timeout(120); g.mouse.click(206,500); W(400); ck('dois toques voltam ao tamanho normal',g.evaluate('Zm.s')==1)
    T('touchStart',[(206,700)]); [ (T('touchMove',[(206,700-d)]), g.wait_for_timeout(20)) for d in (40,90,150)]; T('touchEnd',[]); W(500)
    t=g.inner_text('#v .dados'); ck('arrastar para cima abre as informações em cartão',all(x in t for x in ('Tamanho','Pasta','DCIM/Camera','Resolução','4000 × 1848','Ver no mapa','Completo'))); g.screenshot(path='/home/claude/work/m3.png')
    g.tap('#v [data-x=itudo]'); W(300); ck('mais detalhes abre o segundo cartão','Galaxy S25+' in g.inner_text('#v .dados')); g.screenshot(path='/home/claude/work/m4.png')
    g.mouse.click(206,150); W(400); ck('toque na foto fecha as informações',g.locator('#v .dados').count()==0)
    T('touchStart',[(206,300)]); [ (T('touchMove',[(206,300+d)]), g.wait_for_timeout(20)) for d in (40,90,150)]; T('touchEnd',[]); W(500); ck('arrastar para baixo fecha a tela cheia',not g.is_visible('#v'))
    def abre():
      g.evaluate("(()=>{const b=document.querySelector('.cel[data-h]');const r=b.getBoundingClientRect();b.dispatchEvent(new PointerEvent('pointerdown',{bubbles:true,clientX:r.left+30,clientY:r.top+20}))})()"); W(800); g.evaluate("document.body.click()"); W(100); g.evaluate("document.querySelector('.cel').dispatchEvent(new PointerEvent('pointerup',{bubbles:true}));0"); g.tap('.eng9'); W(150)
    abre(); ck('foto tem Ler o texto',g.is_visible('#mn [data-a=lerTxt]')); g.tap('#mn [data-a=lerTxt]'); W(500)
    t=g.inner_text('#f'); ck('mostra o texto lido, sem interpretar como página',all(x in t for x in ('Texto de a.jpg','Valor pendente','<b>Total</b> 12,50','palavras')) and g.locator('#f .txt b').count()==0 and g.evaluate('window.__ler')==[True,0],t[:120].replace('\n',' | ')); g.screenshot(path='/home/claude/work/q1.png')
    g.tap('#f [data-a=txtCopiar]'); W(400); ck('copia tudo',g.evaluate('window.__copiado').startswith('Valor pendente') and 'Texto copiado' in g.inner_text('#t'))
    abre(); g.tap('#mn [data-a=lerTxt]'); W(500); g.tap('#f [data-a=txtSalvar]'); W(400); ck('salva em .txt ao lado',g.evaluate('window.__salvoTxt')[:2]==[True,0] and 'a.txt' in g.inner_text('#t'))
    g.evaluate('window.__semTexto=true'); abre(); g.tap('#mn [data-a=lerTxt]'); W(500); ck('imagem sem texto é explicada','Não achei texto' in g.inner_text('#f')); g.tap('#f .fx'); W(350)
    # conversão: nome já existe -> pergunta o nome
    g.evaluate('window.__conflita=true'); g.evaluate("(()=>{const b=document.querySelector('.cel[data-h]');const r=b.getBoundingClientRect();b.dispatchEvent(new PointerEvent('pointerdown',{bubbles:true,clientX:r.left+30,clientY:r.top+20}))})()"); W(800); g.evaluate("document.body.click()"); W(100); g.evaluate("document.querySelector('.cel').dispatchEvent(new PointerEvent('pointerup',{bubbles:true}));0"); g.tap('.eng9'); W(150)
    g.tap('#mn [data-a=rConv]'); W(300); g.tap('#f [data-a=convFmt][data-v=png]'); W(200); g.tap('#f [data-a=convIr]'); W(500)
    ck('nome repetido: pergunta outro nome','Já existe um arquivo com esse nome' in g.inner_text('#f') and g.input_value('#campo')=='a (2)'); g.screenshot(path='/home/claude/work/m5.png')
    g.fill('#campo','a novo'); g.tap('#f [data-a=ok]'); W(500); c2=g.evaluate('window.__conv'); ck('converte com o nome escolhido',c2[0]==True and c2[2]=='img' and c2[5]=='a novo' and 'Convertido' in g.inner_text('#t'),str(c2))
    ck('sem erros de script',er==[],str(er)[:300])
    b.close()
s=subprocess.Popen(['/usr/bin/python3','-I','-m','http.server','8794','-d','/home/claude/organizador/android/app/src/main/assets'],stderr=subprocess.DEVNULL,stdout=subprocess.DEVNULL); time.sleep(1)
try:
  roda('http://localhost:8794/index.html')
  roda('file:///home/claude/organizador/android/app/src/main/assets/index.html')
finally: s.terminate()
print('TOTAL ok',OK[0],'erros',OK[1])
