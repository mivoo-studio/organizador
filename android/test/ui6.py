import subprocess,time,json,base64,sys
from playwright.sync_api import sync_playwright
MOCK = """
window.__log=[];const D=1766000000000;let ult={};
window.App={temAcesso:()=>true,pedirAcesso:()=>{},espaco:()=>JSON.stringify({total:256e9,dados:235e9,livre:25e9}),
 iniciar:k=>{ult[k]={itens:[]};setTimeout(()=>chegou(k),30)},pegar:k=>JSON.stringify(ult[k]),
 listarPasta:rel=>{ult.pasta={rel,itens:[['relatorio.pdf',0,PDF_TAM,D,0]]};setTimeout(()=>chegou('pasta'),30)},
 pdfArq:i=>JSON.stringify({paginas:PDF_PAGS,tam:PDF_TAM}),
 pdfLer:(ini,n)=>{window.__log.push([ini,n]);return PDF_B64.slice(0,0)||btoa(PDF_BIN.slice(ini,ini+n))},
 pdfPagina:(id,n)=>{window.__log.push('imagem');},
 miniaturas:j=>{},abrir:j=>{},info:i=>'{}',dados:()=>'{}',salvarDados:j=>true,subpastas:r=>'{"pastas":[]}',cofreEstado:()=>'{}',seguro:b=>{},cofreTrancar:()=>{}};
"""
def roda(origem):
  with sync_playwright() as p:
    b=p.chromium.launch(); c=b.new_context(viewport={'width':412,'height':880},has_touch=True,is_mobile=True,device_scale_factor=3)
    # PDF de exemplo com texto, feito aqui mesmo
    g0=b.new_page(); g0.set_content('<style>div{page-break-after:always;font:20px sans-serif;height:900px}</style>'+''.join(f'<div><h1>Capitulo {i}</h1><p>Texto da pagina {i} para selecionar e copiar. Organizador.</p></div>' for i in range(1,41))); pdf=g0.pdf(format='A4'); g0.close()
    bin_js=''.join('\\x%02x'%x for x in pdf)
    c.add_init_script(f"const PDF_TAM={len(pdf)},PDF_PAGS=40,PDF_B64='',PDF_BIN=\"{bin_js}\";"+MOCK); g=c.new_page(); er=[]; cons=[]
    g.on('pageerror',lambda e:er.append(str(e))); g.on('console',lambda m:cons.append(m.type+': '+m.text[:160]))
    W=lambda ms=300: g.wait_for_timeout(ms)
    g.goto(origem+'#arquivos'); g.wait_for_selector('[data-a=arqToque]'); t0=time.time(); g.tap('[data-a=arqToque]')
    g.wait_for_selector('.pag canvas',timeout=20000); g.wait_for_selector('.textLayer span',timeout=20000); dt=time.time()-t0
    print(origem[:4],'abriu em %.1fs'%dt,'| paginas no rolo:',g.locator('.pag').count(),'| desenhadas agora:',g.locator('.pag canvas').count(),'| pdf com',len(pdf)//1024,'KB, lidos',g.evaluate('window.__log.filter(x=>Array.isArray(x)).reduce((t,x)=>t+x[1],0)')//1024,'KB | modo imagem usado:',g.evaluate('window.__log.includes("imagem")'))
    print('  texto na camada:',g.locator('.textLayer').first.inner_text()[:60].replace('\n',' | '))
    sel=g.evaluate("(()=>{const s=[...document.querySelectorAll('.textLayer span')].find(x=>x.textContent.includes('selecionar'));const r=document.createRange();r.selectNodeContents(s);const g2=getSelection();g2.removeAllRanges();g2.addRange(r);return g2.toString()})()"); print('  selecionou:',repr(sel[:50]), '| user-select:',g.evaluate("getComputedStyle(document.querySelector('.textLayer span')).userSelect"))
    print('  nitidez: canvas',g.evaluate("document.querySelector('.pag canvas').width"),'px para',g.evaluate("document.querySelector('.pag').clientWidth"),'px de tela'); g.screenshot(path='/home/claude/work/r1.png')
    g.evaluate("document.getElementById('v').scrollTop=document.querySelector('.pag[data-p=\"25\"]').offsetTop"); W(1200); print('  rolou p/ pag 26:',g.inner_text('#pgn'),'| desenhadas:',g.locator('.pag canvas').count(),'| pag 1 liberada:',g.locator('.pag[data-p="0"] canvas').count()==0,'| pag 26 com texto:', 'pagina 26' in g.locator('.pag[data-p="25"] .textLayer').inner_text())
    w1=g.evaluate("document.querySelector('.pag').clientWidth"); g.tap('[data-x=zmais]'); W(900); print('  zoom:',w1,'->',g.evaluate("document.querySelector('.pag').clientWidth"),'| continua na pag',g.inner_text('#pgn'))
    g.tap('[data-x=zmenos]'); W(500)
    cdp=c.new_cdp_session(g); w0=g.evaluate("document.querySelector('.pag').clientWidth"); pg0=g.inner_text('#pgn')
    def dedos(a,b2): return [{'x':206-a,'y':450,'id':0},{'x':206+b2,'y':450,'id':1}]
    cdp.send('Input.dispatchTouchEvent',{'type':'touchStart','touchPoints':dedos(40,40)})
    for d in (60,80,100,120): cdp.send('Input.dispatchTouchEvent',{'type':'touchMove','touchPoints':dedos(d,d)}); g.wait_for_timeout(30)
    meio=g.evaluate("document.getElementById('pgs').style.transform"); cdp.send('Input.dispatchTouchEvent',{'type':'touchEnd','touchPoints':[]}); W(900)
    print('  pinca abrindo: durante',meio,'| largura',w0,'->',g.evaluate("document.querySelector('.pag').clientWidth"),'| zoom',g.evaluate('V.zoom'),'| pagina',pg0,'->',g.inner_text('#pgn'),'| nitida:',g.evaluate("(()=>{const c=document.querySelector('.pag canvas');return c?c.width:0})()"),'px')
    cdp.send('Input.dispatchTouchEvent',{'type':'touchStart','touchPoints':dedos(150,150)})
    for d in (110,70,40,20): cdp.send('Input.dispatchTouchEvent',{'type':'touchMove','touchPoints':dedos(d,d)}); g.wait_for_timeout(30)
    cdp.send('Input.dispatchTouchEvent',{'type':'touchEnd','touchPoints':[]}); W(900); print('  pinca fechando: zoom',g.evaluate('V.zoom'),'| largura',g.evaluate("document.querySelector('.pag').clientWidth"))
    g.tap('[data-x=pminis]'); W(900); print('  miniaturas:',g.locator('#pm button').count(),'| desenhadas:',g.evaluate("[...document.querySelectorAll('#pm canvas')].filter(c=>c.width>10).length")); g.screenshot(path='/home/claude/work/r2.png')
    g.tap('#pm button[data-p="2"]'); W(900); print('  pulou para:',g.inner_text('#pgn'),'| painel fechou:',g.locator('#pm').count()==0)
    g.go_back(); W(); print('  fechou:',not g.is_visible('#v'),'| erros:',er,'|',[x for x in cons if 'fake' in x.lower() or 'error' in x.lower()][:3])
    b.close()
s=subprocess.Popen(['/usr/bin/python3','-I','-m','http.server','8793','-d','/home/claude/organizador/android/app/src/main/assets'],stderr=subprocess.DEVNULL,stdout=subprocess.DEVNULL); time.sleep(1)
try:
  roda('http://localhost:8793/index.html')
  roda('file:///home/claude/organizador/android/app/src/main/assets/index.html')
finally: s.terminate()
