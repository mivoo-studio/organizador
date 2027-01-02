import subprocess,time,json,base64,sys,io
from playwright.sync_api import sync_playwright
from pypdf import PdfReader
MOCK = """
window.__log=[];window.__out=null;window.__fim=[];const D=1766000000000;let ult={};
window.App={temAcesso:()=>true,pedirAcesso:()=>{},espaco:()=>JSON.stringify({total:256e9,dados:235e9,livre:25e9}),
 iniciar:k=>{ult[k]={itens:[]};setTimeout(()=>chegou(k),30)},pegar:k=>JSON.stringify(ult[k]),
 listarPasta:rel=>{ult.pasta={rel,itens:[['relatorio.pdf',0,PDF_TAM,D,0],['foto1.jpg',0,3e6,D,0],['foto2.jpg',0,2e6,D,0],['logo.png',0,1e6,D,0],['notas.txt',0,900,D,0],['video.mp4',0,9e7,D,0]]};setTimeout(()=>chegou('pasta'),30)},
 pdfArq:i=>JSON.stringify({paginas:PDF_PAGS,tam:PDF_TAM}),
 pdfLer:(ini,n)=>btoa(PDF_BIN.slice(ini,ini+n)),pdfPagina:(id,n)=>{},
 pdfInfo:()=>JSON.stringify({tam:PDF_TAM,cofre:false,mod:D,local:'Documents/Contratos'}),
 pdfSalvarIni:()=>{window.__out=[];return true},pdfSalvarParte:b=>{window.__out.push(b);return true},
 vibrar:t=>{window.__vib=(window.__vib||0)+1},pdfAbrirSalvo:()=>JSON.stringify({paginas:PDF_PAGS,tam:PDF_TAM}),pdfSalvarFim:ok=>{window.__fim.push(ok);return ok?JSON.stringify({nome:'relatorio (editado).pdf',tam:atob(window.__out.join('')).length}):'{"erro":true}'},
 miniaturas:j=>{},abrir:j=>{},info:i=>'{}',dados:()=>JSON.stringify(window.__dados||{}),salvarDados:j=>{window.__salvo=j;return true},subpastas:r=>JSON.stringify({pastas:r?[]:['Download','Fotos']}),arqCopiar:(ids,dest,nome)=>{window.__cop=[ids,dest,nome];ult.arqCopiou={n:JSON.parse(ids).length,falhou:0,destino:dest};setTimeout(()=>chegou('arqCopiou'),30)},arqResumo:i=>{},converter:(gal,ids,tipo,fmt,q,nome)=>{window.__conv=[gal,ids,tipo,fmt,q,nome];ult.converteu={n:JSON.parse(ids).length,falhou:0,saida:tipo==='imgpdf'?nome+'.pdf':'x.'+fmt,tipo,galeria:gal};setTimeout(()=>chegou('converteu'),30)},cofreEstado:()=>'{}',seguro:b=>{},cofreTrancar:()=>{}};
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
    g.goto(origem+'#conf'); W(700); g.tap('a[href="#converter"]'); W(600); t=g.inner_text('main'); ck('tela Converter lista os conversores, sem recado de obra',all(x in t for x in ('Conversores','JPG, PNG ou WEBP','PDF para imagens','Folhas A4','Juntar PDFs')) and 'etapa' not in t.lower()); g.screenshot(path='/home/claude/work/k1.png')
    g.tap('nav a >> nth=2'); g.wait_for_selector('[data-a=arqToque]'); W(500)
    def nomes(): return g.locator('main .card b').all_inner_texts()
    def segura(n):
      i=nomes().index(n); g.evaluate("(i)=>{const b=document.querySelectorAll('[data-a=arqToque]')[i];const r=b.getBoundingClientRect();b.dispatchEvent(new PointerEvent('pointerdown',{bubbles:true,clientX:r.left+30,clientY:r.top+20}))}",i); W(800); g.evaluate("document.body.click()"); W(100)
    segura('logo.png'); ck('imagem tem Converter no pop-up',g.is_visible('#f [data-a=arqConv]')); g.tap('#f [data-a=arqConv]'); W(400)
    t=g.inner_text('#f'); ck('folha da imagem: formatos e qualidade',all(x in t for x in ('JPG','PNG','WEBP','PDF','Qualidade','Alta'))); g.screenshot(path='/home/claude/work/k2.png')
    g.tap('#f [data-a=convFmt][data-v=png]'); W(300); ck('PNG esconde a qualidade','Qualidade' not in g.inner_text('#f'))
    g.tap('#f [data-a=convIr]'); W(500); ck('pede a conversão certa',g.evaluate('window.__conv')[1:5]==['[3]','img','png',92] and g.evaluate('window.__conv')[0]==False,str(g.evaluate('window.__conv')))
    ck('avisa o resultado','Convertido: x.png' in g.inner_text('#t') and 'Convertido' in g.inner_text('main'),g.inner_text('#t'))
    segura('video.mp4'); ck('vídeo ainda não tem Converter',g.locator('#f [data-a=arqConv]').count()==0 and g.is_visible('#f [data-a=arqCofreUm]')); g.tap('#f .fx'); W(400)
    segura('notas.txt'); g.tap('#f [data-a=arqConv]'); W(400); ck('texto vira PDF','folhas A4' in g.inner_text('#f')); g.tap('#f [data-a=convIr]'); W(500); ck('pede texto para PDF',g.evaluate('window.__conv')[2]=='txtpdf')
    segura('relatorio.pdf'); g.tap('#f [data-a=arqConv]'); W(400); g.tap('#f [data-a=convFmt][data-v=png]'); W(200); g.tap('#f [data-a=convIr]'); W(500); ck('pede PDF para imagens PNG',g.evaluate('window.__conv')[2:4]==['pdfimg','png'])
    segura('foto1.jpg'); g.tap('#f [data-a=arqSel]'); W(400); g.tap('[data-a=arqToque] >> nth=%d'%nomes().index('foto2.jpg')); W(300)
    g.tap('.eng9'); g.tap('#mn [data-a=arqSelConv]'); W(400); t=g.inner_text('#f'); ck('duas fotos JPG já sugerem PDF','2 imagens' in t and 'um PDF só' in t); g.screenshot(path='/home/claude/work/k3.png')
    g.tap('#f [data-a=convIr]'); W(400); ck('várias imagens: mostra a ordem das páginas antes',g.locator('#ordp .pgc').count()==2); g.tap('#f [data-a=pgOk]'); W(400); ck('pede o nome do PDF',g.input_value('#campo')=='Fotos'); g.fill('#campo','Obra dezembro'); g.tap('#f [data-a=ok]'); W(500)
    c2=g.evaluate('window.__conv'); ck('pede fotos para PDF com o nome',c2[2]=='imgpdf' and c2[5]=='Obra dezembro' and sorted(json.loads(c2[1]))==[1,2],str(c2))
    ck('sai do modo de seleção e avisa','PDF criado com 2 páginas: Obra dezembro.pdf' in g.inner_text('#t') and g.locator('[data-a=arqSelConv]').count()==0,g.inner_text('#t'))
    segura('relatorio.pdf'); g.tap('#f [data-a=arqSel]'); W(300); g.tap('[data-a=arqToque] >> nth=%d'%nomes().index('notas.txt')); g.tap('.eng9'); g.tap('#mn [data-a=arqSelConv]'); W(400); ck('mistura que não dá é explicada','Não dá para converter isso junto' in g.inner_text('#f')); g.tap('#f .fx'); W(300); g.tap('[data-a=arqSelCancela]'); W(300)
    g.tap('[data-a=arqToque] >> nth=%d'%nomes().index('relatorio.pdf')); g.wait_for_selector('.pag canvas',timeout=20000); W(1500); ck('o leitor do app abre o PDF feito de fotos (4 páginas)',g.inner_text('#pgn')=='1 / 4' and g.evaluate("(()=>{const c=document.querySelector('.pag canvas');const d=c.getContext('2d').getImageData(c.width>>1,c.height>>1,1,1).data;return d[0]>150&&d[1]<140})()")); g.screenshot(path='/home/claude/work/k4.png'); g.go_back(); W(400)
    ck('sem erros de script',er==[],str(er)[:300])
    b.close()
s=subprocess.Popen(['/usr/bin/python3','-I','-m','http.server','8794','-d','/home/claude/organizador/android/app/src/main/assets'],stderr=subprocess.DEVNULL,stdout=subprocess.DEVNULL); time.sleep(1)
try:
  roda('http://localhost:8794/index.html')
  roda('file:///home/claude/organizador/android/app/src/main/assets/index.html')
finally: s.terminate()
print('TOTAL ok',OK[0],'erros',OK[1])
