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
 vibrar:t=>{},pdfAbrirSalvo:()=>{window.__abriu=1;return JSON.stringify({paginas:PDF_PAGS,tam:PDF_TAM})},pdfSalvarFim:(ok,sub)=>{window.__fim.push(ok);window.__sub=sub;return ok?JSON.stringify({substituiu:!!sub,nome:sub?'relatorio.pdf':'relatorio (editado).pdf',tam:atob(window.__out.join('')).length}):'{"erro":true}'},
 miniaturas:j=>{},abrir:j=>{},info:i=>'{}',dados:()=>JSON.stringify(window.__dados||{}),salvarDados:j=>{window.__salvo=j;return true},subpastas:r=>'{"pastas":[]}',cofreEstado:()=>'{}',seguro:b=>{},cofreTrancar:()=>{}};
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
    # opções
    g.tap('[data-x=pconf]'); W(); ck('engrenagem abre as opções',g.is_visible('[data-a=pdfDet]') and g.is_visible('[data-a=pdfOrg]') and g.locator('[data-a=pdfSalvar]').count()==0)
    g.screenshot(path='/home/claude/work/s1.png')
    g.tap('[data-a=pdfDet]'); W(700); t=g.inner_text('#f'); ck('detalhes',all(x in t for x in ('PDF (.pdf)','12','21,0 × 29,7 cm (A4)','Documents/Contratos','Chromium' if 'Chromium' in t else 'Skia')),t.replace('\n',' | ')[:230]); g.screenshot(path='/home/claude/work/s2.png')
    g.tap('#f [data-a=x]'); W()
    # horizontal
    g.tap('[data-x=pconf]'); W(); g.tap('[data-a=pdfDir][data-v=h]'); W(600)
    ck('horizontal: salvo na preferência','"pdfDir":"h"' in (g.evaluate('window.__salvo') or ''))
    g.tap('#f [data-a=x]'); W(500)
    r=g.evaluate("(()=>{const a=document.querySelector('.pag[data-p=\"0\"]').getBoundingClientRect(),b=document.querySelector('.pag[data-p=\"1\"]').getBoundingClientRect();return [a.left,a.top,a.width,a.height,b.left,getComputedStyle(document.getElementById('v')).scrollSnapType]})()")
    ck('horizontal: página inteira cabe na tela e a próxima fica à direita',r[0]>=0 and r[1]>=66 and r[1]+r[3]<=880 and r[2]<=412 and r[4]>=412 and 'x' in r[5],str([round(x) if isinstance(x,(int,float)) else x for x in r]))
    g.screenshot(path='/home/claude/work/s3.png')
    cdp=c.new_cdp_session(g)
    def arrasta(x0,y0,x1,y1,passos=8,segura=0):
      cdp.send('Input.dispatchTouchEvent',{'type':'touchStart','touchPoints':[{'x':x0,'y':y0,'id':0}]})
      if segura: g.wait_for_timeout(segura)
      for i in range(1,passos+1): cdp.send('Input.dispatchTouchEvent',{'type':'touchMove','touchPoints':[{'x':x0+(x1-x0)*i/passos,'y':y0+(y1-y0)*i/passos,'id':0}]}); g.wait_for_timeout(25)
      cdp.send('Input.dispatchTouchEvent',{'type':'touchEnd','touchPoints':[]})
    arrasta(360,500,60,500); W(900); ck('horizontal: arrastar da direita para a esquerda vai para a página 2',g.inner_text('#pgn')=='2 / 12',g.inner_text('#pgn'))
    ck('horizontal: página 2 com texto','pagina 2 ' in g.locator('.pag[data-p="1"] .textLayer').inner_text())
    # girar todas
    g.tap('[data-x=pconf]'); W(); g.tap('[data-a=pdfGirar]'); W(900)
    ck('girar: aparece salvar cópia e desfazer',g.is_visible('.barra [data-x=psalvar]') and g.is_visible('[data-a=pdfDesfaz]'))
    g.tap('#f [data-a=x]'); W(700)
    r=g.evaluate("(()=>{const e=document.querySelector('.pag[data-p=\"1\"]'),a=e.getBoundingClientRect(),t=e.querySelector('.textLayer'),s=[...t.querySelectorAll('span')].find(x=>x.textContent.includes('Capitulo')).getBoundingClientRect();return [a.width,a.height,t.dataset.mainRotation,s.left-a.left,s.top-a.top,s.width,s.height,a.left,a.top]})()")
    ck('girar: página deitada, continua na 2, texto acompanha o giro',r[0]>r[1] and g.inner_text('#pgn')=='2 / 12' and r[2]=='90' and r[6]>r[5] and r[3]>r[0]*0.6,str([round(x) if isinstance(x,(int,float)) else x for x in r]))
    g.screenshot(path='/home/claude/work/s4.png')
    # volta para vertical e gira mais 3 (volta ao normal)
    g.tap('[data-x=pconf]'); W(); g.tap('[data-a=pdfDir][data-v=v]'); W(500)
    for _ in range(3): g.tap('[data-a=pdfGirar]'); W(500)
    ck('quatro giros voltam ao normal: sem mudanças',g.locator('[data-x=psalvar]').count()==0 and g.evaluate('pdfMudou()')==False)
    # organizar
    g.tap('[data-a=pdfOrg]'); W(900); ck('organizar: 12 páginas com miniatura',g.locator('#og .pc').count()==12 and g.evaluate("[...document.querySelectorAll('#og canvas')].filter(c=>c.width>10).length")==12)
    g.tap('#og .pc[data-o="0"]'); W(); ck('tocar escolhe e mostra os botões',g.is_visible('#ob') and g.locator('#og .pc.on').count()==1)
    g.tap('[data-x=orgDepois]'); W(200); g.tap('[data-x=orgDepois]'); W(200); ck('Depois duas vezes: 2,3,1',g.evaluate('V.ordem.slice(0,4)')==[1,2,0,3],str(g.evaluate('V.ordem.slice(0,4)')))
    g.tap('[data-x=orgGirar]'); W(600); print('   ',g.evaluate('JSON.stringify(V.gira)'),g.evaluate("(()=>{const c=document.querySelector('#og .pc[data-o=\"0\"] canvas');return [c.width,c.height]})()")); ck('girar só a escolhida',g.evaluate('Object.keys(V.gira).filter(o=>giroDe(o)).join()')=='0' and g.evaluate("(()=>{const c=document.querySelector('#og .pc[data-o=\"0\"] canvas');return c.width>c.height})()"))
    g.screenshot(path='/home/claude/work/s5.png')
    # arrastar: segura a página do arquivo nº 5 (posição 5) e leva para a primeira posição
    a=g.evaluate("(()=>{const r=document.querySelector('#og .pc[data-o=\"4\"]').getBoundingClientRect(),q=document.querySelector('#og .pc:first-child').getBoundingClientRect();return [r.left+r.width/2,r.top+r.height/2,q.left+q.width/2,q.top+q.height/2]})()")
    arrasta(a[0],a[1],a[2],a[3],passos=10,segura=520); W(400)
    ck('segurar e arrastar leva a página 5 para o começo',g.evaluate('V.ordem.slice(0,5)')==[4,1,2,0,3],str(g.evaluate('V.ordem.slice(0,6)')))
    ck('arrastar não rolou a tela do painel',g.evaluate("document.getElementById('po').scrollTop")==0)
    # rolar o painel sem segurar não arrasta nada
    antes=g.evaluate('V.ordem.join()'); arrasta(200,700,200,300); W(400); ck('rolar o painel não muda a ordem',g.evaluate('V.ordem.join()')==antes)
    ck('em cima fica só o ícone de salvar',g.get_attribute('#obp','aria-label')=='Salvar as mudanças' and g.inner_text('#obp').strip()=='')
    g.screenshot(path='/home/claude/work/s5.png')
    g.tap('[data-x=orgPronto]'); W(500); ck('ícone abre as duas escolhas',g.is_visible('[data-a=pdfSalvar]') and g.is_visible('[data-a=pdfSubst]')); g.screenshot(path='/home/claude/work/s5b.png'); g.tap('[data-a=pdfSalvar]')
    [g.wait_for_timeout(200) for _ in range(150) if not g.evaluate('window.__abriu')]; W(1200)
    t=g.inner_text('#t'); ck('salvar cópia grava e avisa',g.locator('#po').count()==0 and 'Cópia salva' in t and 'relatorio (editado).pdf' in t and not g.is_visible('#f'),t[:120]); g.screenshot(path='/home/claude/work/s6.png')
    ck('leitor passa para a cópia (nome no topo, sem mudanças pendentes)','relatorio (editado).pdf' in g.inner_text('.barra b') and g.evaluate('pdfMudou()')==False)
    saida=base64.b64decode(''.join(g.evaluate('window.__out')))
    rd=PdfReader(io.BytesIO(saida)); ordem=[]; 
    for pg in rd.pages:
      tx=pg.extract_text(); ordem.append(int(tx.split('Capitulo')[1].split()[0]))
    ck('arquivo gravado: ordem certa',ordem==[5,2,3,1,4,6,7,8,9,10,11,12],str(ordem))
    ck('arquivo gravado: só a página 1 girada 90°',[pg.rotation for pg in rd.pages]==[0,0,0,90,0,0,0,0,0,0,0,0],str([pg.rotation for pg in rd.pages]))
    ck('arquivo gravado: fim avisado como ok',g.evaluate('window.__fim')==[True])
    g.evaluate('window.__abriu=0'); g.tap('[data-x=pconf]'); W(); g.tap('[data-a=pdfGirar]'); W(600); g.tap('#f .fx'); W(400); g.screenshot(path='/home/claude/work/s7.png'); g.tap('.barra [data-x=psalvar]'); W(400); g.tap('[data-a=pdfSubst]')
    [g.wait_for_timeout(200) for _ in range(150) if not g.evaluate('window.__abriu')]; W(1000)
    ck('substituir o original: avisa e pede a troca',g.evaluate('window.__sub')==True and 'Original substituído' in g.inner_text('#t') and g.inner_text('.barra b')=='relatorio.pdf' and g.evaluate('pdfMudou()')==False,g.inner_text('#t'))
    g.tap('[data-x=pconf]'); W(); g.tap('[data-a=pdfGirar]'); W(600); g.screenshot(path='/home/claude/work/s7.png'); g.tap('[data-a=pdfDesfaz]'); W(900); ck('desfazer volta ao original',g.evaluate('pdfMudou()')==False and not g.is_visible('#f'))
    # voltar do celular com o painel aberto
    g.tap('[data-x=pconf]'); W(); g.tap('[data-a=pdfOrg]'); W(500); g.go_back(); W(600); ck('voltar fecha só o painel',g.locator('#po').count()==0 and g.is_visible('#v'))
    g.go_back(); W(); ck('voltar de novo fecha o leitor',not g.is_visible('#v'))
    ck('sem erros de script',er==[],str(er)[:300])
    b.close()
s=subprocess.Popen(['/usr/bin/python3','-I','-m','http.server','8794','-d','/home/claude/organizador/android/app/src/main/assets'],stderr=subprocess.DEVNULL,stdout=subprocess.DEVNULL); time.sleep(1)
try:
  roda('http://localhost:8794/index.html')
  roda('file:///home/claude/organizador/android/app/src/main/assets/index.html')
finally: s.terminate()
print('TOTAL ok',OK[0],'erros',OK[1])
