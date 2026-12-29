import subprocess,time,json,base64,sys,io
from playwright.sync_api import sync_playwright
from pypdf import PdfReader
MOCK = """
window.__log=[];window.__out=null;window.__fim=[];const D=1766000000000;let ult={};
window.App={temAcesso:()=>true,pedirAcesso:()=>{},espaco:()=>JSON.stringify({total:256e9,dados:235e9,livre:25e9}),
 iniciar:k=>{ult[k]={itens:[]};setTimeout(()=>chegou(k),30)},pegar:k=>JSON.stringify(ult[k]),
 listarPasta:rel=>{ult.pasta={rel,itens:[['relatorio.pdf',0,PDF_TAM,D,0]]};setTimeout(()=>chegou('pasta'),30)},
 pdfArq:i=>JSON.stringify({paginas:PDF_PAGS,tam:PDF_TAM}),
 pdfLer:(ini,n)=>btoa(PDF_BIN.slice(ini,ini+n)),pdfPagina:(id,n)=>{},
 pdfInfo:()=>JSON.stringify({tam:PDF_TAM,cofre:false,mod:D,local:'Documents/Contratos'}),
 pdfSalvarIni:()=>{window.__out=[];return true},pdfSalvarParte:b=>{window.__out.push(b);return true},
 vibrar:t=>{window.__vib=(window.__vib||0)+1},pdfAbrirSalvo:()=>JSON.stringify({paginas:PDF_PAGS,tam:PDF_TAM}),pdfSalvarFim:ok=>{window.__fim.push(ok);return ok?JSON.stringify({nome:'relatorio (editado).pdf',tam:atob(window.__out.join('')).length}):'{"erro":true}'},
 miniaturas:j=>{},abrir:j=>{},info:i=>'{}',dados:()=>JSON.stringify(window.__dados||{}),salvarDados:j=>{window.__salvo=j;return true},subpastas:r=>JSON.stringify({pastas:r?[]:['Download','Fotos']}),arqCopiar:(ids,dest,nome)=>{window.__cop=[ids,dest,nome];ult.arqCopiou={n:JSON.parse(ids).length,falhou:0,destino:dest};setTimeout(()=>chegou('arqCopiou'),30)},arqResumo:i=>{},cofreEstado:()=>'{}',seguro:b=>{},cofreTrancar:()=>{}};
"""
OK=[0,0]
def ck(nome,cond,extra=''):
  OK[0 if cond else 1]+=1; print(('  ok  ' if cond else '  ERRO '),nome,extra)
def roda(origem):
  with sync_playwright() as p:
    b=p.chromium.launch(); c=b.new_context(viewport={'width':412,'height':880},has_touch=True,is_mobile=True,device_scale_factor=3)
    g0=b.new_page(); g0.set_content('<style>div{page-break-after:always;font:20px sans-serif;height:900px}</style>'+''.join(f'<div><h1>Capitulo {i}</h1><p>Texto da pagina {i} para selecionar e copiar. Organizador.</p></div>' for i in range(1,13))); pdf=g0.pdf(format='A4'); g0.close()
    bin_js=''.join('\\x%02x'%x for x in pdf)
    c.add_init_script(f"const PDF_TAM={len(pdf)},PDF_PAGS=12,PDF_BIN=\"{bin_js}\";"+MOCK); g=c.new_page(); er=[]
    g.on('pageerror',lambda e:er.append(str(e)))
    W=lambda ms=350: g.wait_for_timeout(ms)
    g.goto(origem+'#arquivos'); g.wait_for_selector('[data-a=arqToque]'); g.tap('[data-a=arqToque]'); g.wait_for_selector('.textLayer span',timeout=20000)
    print(origem[:4])
    # detalhes com cabeçalho e X
    g.tap('[data-x=pconf]'); W(); g.tap('[data-a=pdfDet]'); W(700)
    ck('detalhes: X no canto, cartão com linhas, sem botão Fechar',g.is_visible('#f .fx') and g.locator('#f .cartao .kv').count()>=7 and g.locator('#f .btn').count()==0); g.screenshot(path='/home/claude/work/n1.png')
    g.tap('#f .fx'); W(); ck('X fecha',not g.is_visible('#f'))
    # uma folha por vez (vertical)
    g.tap('[data-x=pconf]'); W(); g.tap('[data-a=pdfFolha][data-v="1"]'); W(700); g.screenshot(path='/home/claude/work/n2.png')
    ck('uma por vez: salvo','"pdfFolha":true' in (g.evaluate('window.__salvo') or ''))
    g.tap('#f [data-a=x]'); W(500)
    r=g.evaluate("(()=>{const a=document.querySelector('.pag[data-p=\"0\"]').getBoundingClientRect(),b=document.querySelector('.pag[data-p=\"1\"]').getBoundingClientRect();return [a.left,a.top,a.width,a.height,b.top,getComputedStyle(document.getElementById('v')).scrollSnapType]})()")
    meio=(r[1]+r[3]/2)-(76+(880-76)/2)
    ck('uma por vez: folha inteira e centralizada, a próxima fora da tela',r[2]<=412 and r[1]>=76 and r[1]+r[3]<=880 and abs(meio)<3 and abs(r[0]-(412-r[2])/2)<3 and r[4]>=880 and 'y' in r[5],str([round(x) if isinstance(x,(int,float)) else x for x in r]))
    g.screenshot(path='/home/claude/work/n3.png')
    cdp=c.new_cdp_session(g)
    def arrasta(x0,y0,x1,y1,passos=8):
      cdp.send('Input.dispatchTouchEvent',{'type':'touchStart','touchPoints':[{'x':x0,'y':y0,'id':0}]})
      for i in range(1,passos+1): cdp.send('Input.dispatchTouchEvent',{'type':'touchMove','touchPoints':[{'x':x0+(x1-x0)*i/passos,'y':y0+(y1-y0)*i/passos,'id':0}]}); g.wait_for_timeout(25)
      cdp.send('Input.dispatchTouchEvent',{'type':'touchEnd','touchPoints':[]})
    arrasta(200,780,200,180); W(1000)
    r2=g.evaluate("(()=>{const a=document.querySelector('.pag[data-p=\"1\"]').getBoundingClientRect();return (a.top+a.height/2)-(76+(880-76)/2)})()")
    ck('passar para cima para na folha 2, centralizada',g.inner_text('#pgn')=='2 / 12' and abs(r2)<3,g.inner_text('#pgn')+' desvio '+str(round(r2)))
    g.tap('[data-x=pminis]'); W(600); g.tap('#pm button[data-p="6"]'); W(900); ck('miniatura leva à folha 7 centralizada',g.inner_text('#pgn')=='7 / 12' and abs(g.evaluate("(()=>{const a=document.querySelector('.pag[data-p=\"6\"]').getBoundingClientRect();return (a.top+a.height/2)-(76+(880-76)/2)})()"))<3)
    g.tap('[data-x=pconf]'); W(); g.tap('[data-a=pdfFolha][data-v=""]'); W(600); ck('voltar para seguidas mantém a folha',g.evaluate('V.folha')==False); g.tap('#f [data-a=x]'); W(); ck('seguidas: continua na 7',g.inner_text('#pgn')=='7 / 12',g.inner_text('#pgn'))
    g.go_back(); W(500)
    # copiar
    g.evaluate("(()=>{const b=document.querySelector('[data-a=arqToque]');const r=b.getBoundingClientRect();b.dispatchEvent(new PointerEvent('pointerdown',{bubbles:true,clientX:r.left+30,clientY:r.top+20}))})()"); W(700)
    g.evaluate("document.body.click()"); W(100)
    ck('segurar mostra Copiar para…',g.is_visible('[data-a=arqCopUm]')); g.screenshot(path='/home/claude/work/n4.png')
    g.tap('[data-a=arqCopUm]'); W(); ck('escolher pasta: botão Copiar para cá ligado',g.is_enabled('[data-a=movAqui]') and 'Copiar 1 item' in g.inner_text('#f'))
    g.tap('[data-a=movEntrar]'); W(); g.tap('[data-a=movAqui]'); W()
    ck('pede o nome da cópia já preenchido',g.input_value('#campo')=='relatorio'); g.screenshot(path='/home/claude/work/n5.png')
    g.fill('#campo','relatorio final'); g.tap('#f [data-a=ok]'); W(500)
    ck('manda copiar com o nome novo',g.evaluate('window.__cop')==['[0]','Download','relatorio final'],str(g.evaluate('window.__cop')))
    ck('toques vibram',(g.evaluate('window.__vib')or 0)>5,str(g.evaluate('window.__vib')))
    ck('nenhum botão Fechar/Cancelar grande nas folhas',g.evaluate("(()=>{folha('<b>x</b>');const t=document.getElementById('f').innerText;fechar();return !/Fechar|Cancelar/.test(t)})()"))
    ck('avisa que copiou','1 cópia feita em "Download"' in g.inner_text('#m'),g.inner_text('#m')[:120].replace('\n',' | '))
    ck('sem erros de script',er==[],str(er)[:300])
    b.close()
s=subprocess.Popen(['/usr/bin/python3','-I','-m','http.server','8794','-d','/home/claude/organizador/android/app/src/main/assets'],stderr=subprocess.DEVNULL,stdout=subprocess.DEVNULL); time.sleep(1)
try:
  roda('http://localhost:8794/index.html')
  roda('file:///home/claude/organizador/android/app/src/main/assets/index.html')
finally: s.terminate()
print('TOTAL ok',OK[0],'erros',OK[1])
