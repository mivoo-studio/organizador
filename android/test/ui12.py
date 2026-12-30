# Tradução de PDF por cima das páginas e página muito alta (que ficava em branco)
import sys, json
from playwright.sync_api import sync_playwright
MOCK = """
const D=1766000000000;let ult={};window.__c=[];window.__est={ocupado:false,pecas:{texto:true,legenda:true,traducao:true},pacotes:[{id:'traducao-en-pt',tam:35e7}],zips:[]};window.__tela='';
window.App={temAcesso:()=>true,pedirAcesso:()=>{},espaco:()=>JSON.stringify({total:256e9,dados:235e9,livre:25e9}),vibrar:()=>{},miniaturas:j=>{},salvarDados:j=>{},
 iniciar:k=>{ult[k]={itens:[]};setTimeout(()=>chegou(k),30)},pegar:k=>JSON.stringify(ult[k]),
 listarPasta:rel=>{ult.pasta={rel,itens:[['manual.pdf',0,PDF_TAM,D,0],['manual.traducao.json',0,900,D,0]]};setTimeout(()=>chegou('pasta'),30)},
 pdfArq:i=>JSON.stringify({paginas:PDF_PAGS,tam:PDF_TAM}),pdfLer:(ini,n)=>btoa(PDF_BIN.slice(ini,ini+n)),pdfPagina:(id,n)=>{},pdfInfo:()=>JSON.stringify({tam:PDF_TAM,cofre:false,mod:D,local:'Documents'}),
 iaEstado:()=>JSON.stringify(window.__est),pdfTela:()=>window.__tela,traduzirPdf:(i,m)=>{window.__c.push(['traduzirPdf',i,m])},iaCancelar:()=>{}};
window.__ev=(k,r)=>{ult[k]=r;chegou(k)};
"""
OK=[0,0]
def ck(nome,cond,extra=''):
  OK[0 if cond else 1]+=1; print(('  ok  ' if cond else '  ERRO '),nome,extra)
with sync_playwright() as p:
  b=p.chromium.launch(); c=b.new_context(viewport={'width':412,'height':880},has_touch=True,is_mobile=True,device_scale_factor=3)
  g0=b.new_page(); g0.set_content('<style>div{page-break-after:always;font:20px sans-serif}</style><div><h1>First page</h1><p>Hello world.</p></div><div><h1>Second</h1></div>'); pdf=g0.pdf(width='200mm',height='6000mm' if len(sys.argv)>2 else '297mm'); g0.close()
  # 1ª página muito alta: 60 cm de largura por 6 m não; aqui 20 cm x 2,97 m (dez vezes a altura normal)
  g0=b.new_page(); g0.set_content('<style>div{font:20px sans-serif}</style><div style="height:10000px;background:linear-gradient(#fc0,#08f)"><h1>Print comprido</h1></div>'); alto=g0.pdf(width='200mm',height='2970mm',print_background=True); g0.close()
  def abre(dados,pags):
    cx=b.new_context(viewport={'width':412,'height':880},has_touch=True,is_mobile=True,device_scale_factor=3)
    cx.add_init_script(f"const PDF_TAM={len(dados)},PDF_PAGS={pags},PDF_BIN=\"{''.join('\\x%02x'%x for x in dados)}\";"+MOCK); g=cx.new_page(); er=[]; g.on('pageerror',lambda e:er.append(str(e)))
    g.goto(sys.argv[1]+'#arquivos'); g.wait_for_selector('[data-a=arqToque]'); return g,er
  g,er=abre(pdf,2); E=g.evaluate; W=lambda ms=400: g.wait_for_timeout(ms)
  t=g.inner_text('main'); ck('o arquivo de tradução do PDF fica escondido na pasta e o PDF ganha a marca','manual.traducao.json' not in t and 'com tradução' in t,t[:120].replace('\n','|'))
  g.tap('[data-a=arqToque]'); g.wait_for_selector('.pag canvas',timeout=20000); W(800)
  ck('sem tradução guardada: página sem faixa',g.locator('.pag .timg').count()==0)
  E("pdfConf()"); W(300); t=g.inner_text('#f'); ck('engrenagem do PDF oferece Traduzir este PDF','Traduzir este PDF' in t and 'Ocultar a tradução' not in t)
  g.tap('#f [data-a=pdfTrad]'); W(300); g.tap('#f [data-a=tpIdioma][data-v=en]'); W(200); g.tap('#f [data-a=tpIr]'); W(300)
  ck('manda traduzir o PDF aberto e mostra o progresso em segundo plano',E('window.__c')[-1]==['traduzirPdf','en',False] and not E("document.getElementById('iap').hidden"),str(E('window.__c')[-1]))
  E("window.__tela=JSON.stringify({v:2,tipo:'pdf',de:'en',paginas:[[{x:.1,y:.05,w:.5,h:.02,t:'Primeira <b>página</b>',g:0,bg:'#FFFFFF',fg:'#111111'},{x:.1,y:.09,w:.3,h:.012,t:'Olá mundo.',g:0,bg:'#FFFFFF',fg:'#111111'}],[]]})")
  E("window.__ev('traduziuPdf',{paginas:2,total:2,linhas:2,seg:14,amostra:'First page\\\\n→ Primeira página'})"); W(600)
  t=g.inner_text('#f'); ck('fim: avisa páginas, linhas e mostra amostra','PDF traduzido' in t and '2 páginas' in t and '2 linhas' in t and '→ Primeira página' in t and E("document.getElementById('iap').hidden"),t[:100].replace('\n','|')); g.tap('#f .fx'); W(400)
  r=E("""(()=>{const el=document.querySelector('.pag[data-p="0"]'),d=el.querySelector('.timg'),K=+d.dataset.k,b=d.children[0],pr=el.getBoundingClientRect(),br=b.getBoundingClientRect();return {q:d.children.length,txt:b.textContent,filhos:b.children.length,x:(br.left-pr.left)/pr.width,y:(br.top-pr.top)/pr.height,w:br.width/pr.width,h:br.height/pr.height,pag2:document.querySelectorAll('.pag[data-p="1"] .timg div').length,ordem:[...el.children].map(e=>e.className||e.tagName).join(',')}})()""")
  ck('a tradução aparece por cima da página, cada linha no lugar e do tamanho da original',r['q']==2 and r['txt']=='Primeira <b>página</b>' and r['filhos']==0 and abs(r['x']-.1)<.005 and abs(r['y']-.05)<.005 and abs(r['w']-.5)<.005 and abs(r['h']-.02)<.003 and r['pag2']==0,str(r))
  E("pdfConf()"); W(300); t=g.inner_text('#f'); ck('com tradução: oferece ocultar e traduzir de novo','Ocultar a tradução' in t and 'Traduzir de novo' in t and 'Continuar a tradução' not in t); g.tap('#f [data-a=pdfTradAlt]'); W(400)
  ck('ocultar tira as faixas',g.locator('.pag .timg').count()==0); E("acoes.pdfTradAlt()"); W(300); ck('mostrar traz de volta',g.locator('.pag[data-p="0"] .timg div').count()==2)
  E("acoes.pdfGirar()"); W(900); ck('página girada não leva a faixa (os lugares não bateriam)',g.locator('.pag[data-p="0"] .timg').count()==0)
  E("acoes.pdfGirar()"); W(600); E("acoes.pdfGirar()"); W(600); E("acoes.pdfGirar()"); W(900)
  # apagar página e a tradução acompanhando a nova ordem
  E("window.__tela=JSON.stringify({v:2,tipo:'pdf',de:'en',paginas:[[{x:.1,y:.05,w:.5,h:.02,t:'Da primeira',g:0,bg:'#FFFFFF',fg:'#111111'}],[{x:.1,y:.05,w:.3,h:.02,t:'Da segunda',g:0,bg:'#FFFFFF',fg:'#111111'}]]});pdfTradLer();orgPdf()"); W(600)
  ck('organizar páginas mostra o botão Apagar ao tocar numa página',g.locator('#og .pc').count()==2 and 'Apagar' in g.inner_text('#ob'))
  g.tap('#og .pc >> nth=1'); W(200); ck('tocar na última página mostra a barra',g.is_visible('#ob')); g.tap('#og .pc >> nth=1'); W(150)
  E("orgSel(document.querySelector('#og .pc'));orgAcao('orgApagar')"); W(400)
  ck('apagar tira a página da grade e marca que há o que salvar',g.locator('#og .pc').count()==1 and E("V.ordem.join(',')")=='1' and E("V.n")==1 and E("pdfMudou()")==True and 'sv' in E("document.getElementById('obp').className"),str([E("V.ordem.join(',')"),E("V.n")]))
  E("orgSel(document.querySelector('#og .pc'));orgAcao('orgApagar')"); W(300); ck('não deixa apagar a última página',g.locator('#og .pc').count()==1 and E("V.n")==1)
  E("orgAcao('orgPronto')"); W(500); ck('ao concluir oferece salvar; o leitor já mostra só a página que ficou','Salvar uma cópia' in g.inner_text('#f') and g.locator('.pag').count()==1,str(g.locator('.pag').count()))
  E("window.__salvo=null;App.pdfSalvarIni=()=>{window.__out=[];return true};App.pdfSalvarParte=b=>{window.__out.push(b);return true};App.pdfSalvarFim=(ok,s)=>JSON.stringify({nome:'manual (editado).pdf',tam:1,substituiu:false});App.pdfAbrirSalvo=()=>{const bin=atob(window.__out.join(''));window.__novo=bin;return JSON.stringify({paginas:1,tam:bin.length})};App.pdfTelaGravar=j=>{window.__salvo=j;window.__tela=j;return true};const antigo=App.pdfLer;App.pdfLer=(i,n)=>window.__novo?btoa(window.__novo.slice(i,i+n)):antigo(i,n);App.pdfArq=()=>JSON.stringify({paginas:1,tam:window.__novo.length});0")
  g.tap('#f [data-a=pdfSalvar]')
  for _ in range(60):
    W(500)
    if E("window.__salvo!==null"): break
  W(2500)
  sv=json.loads(E("window.__salvo")); ck('a tradução salva junto fica só com a página que sobrou, na posição nova',len(sv['paginas'])==1 and sv['paginas'][0][0]['t']=='Da segunda' and sv['de']=='en',str(sv)[:160])
  ck('o PDF salvo tem uma página e abre com a tradução certa por cima',E("V.n")==1 and g.locator('.pag[data-p=\"0\"] .timg div').count()==1 and g.inner_text('.pag[data-p=\"0\"] .timg div')=='Da segunda',str(E("V.n")))
  E("acoes.pdfDir('h')"); W(700); E("acoes.pdfTradAlt()"); W(300); pref=E("JSON.stringify(G.dados.pdfPref)"); ck('PDF: o sentido e a tradução oculta ficam guardados para este arquivo','manual (editado).pdf|' in pref and '"d":"h"' in pref and '"t":1' in pref,pref)
  chave=E("V.chave"); E("history.back()"); W(600); E("G.dados.pdfDir='v'"); E("abrirPdf('manual (editado).pdf',JSON.parse(App.pdfArq()))"); g.wait_for_selector('.pag canvas',timeout=20000); W(800)
  ck('abrir o mesmo PDF de novo volta com a configuração dele',E("V.chave")==chave and E("V.dir")=='h' and E("V.tradOff")==True and g.locator('.pag .timg').count()==0,str([E("V.dir"),E("V.tradOff")]))
  ck('sem erro de script',not er,str(er[:3])); g.context.close()
  # reabrir com a tradução já guardada
  g,er=abre(pdf,2); g.evaluate("window.__tela=JSON.stringify({v:2,tipo:'pdf',de:'en',paginas:[[{x:.1,y:.05,w:.5,h:.02,t:'Guardada',g:0,bg:'#FFFFFF',fg:'#111111'}],[]]})"); g.tap('[data-a=arqToque]'); g.wait_for_selector('.pag canvas',timeout=20000); g.wait_for_timeout(900)
  g.evaluate("window.__tela=JSON.stringify({v:2,tipo:'pdf',de:'en',paginas:[[{x:.1,y:.05,w:.5,h:.02,t:'Guardada',g:0,bg:'#FFFFFF',fg:'#111111'}]]});pdfTradLer();pdfConf()"); g.wait_for_timeout(300)
  ck('tradução parada no meio: oferece continuar com as páginas que faltam','Continuar a tradução (faltam 1 páginas)' in g.inner_text('#f'),g.inner_text('#f')[:160].replace('\n','|'))
  g.tap('#f [data-a=pdfTradMais]'); g.wait_for_timeout(300); ck('continuar usa o idioma guardado e não recomeça',g.evaluate('window.__c')[-1]==['traduzirPdf','en',True],str(g.evaluate('window.__c')[-1]))
  g.evaluate("window.__ev('traduziuPdf',{cancelado:true,paginas:1,total:2})"); g.wait_for_timeout(300)
  ck('abrir o PDF de novo já mostra a tradução guardada',g.locator('.pag[data-p="0"] .timg div').count()==1 and g.inner_text('.pag[data-p="0"] .timg div')=='Guardada')
  # arquivo grande: quem regrava é o app, direto no disco
  g.evaluate("window.__g=null;window.__salvo=null;App.pdfInfo=()=>JSON.stringify({tam:733.2e6,cofre:false,mod:1,local:'Documents'});App.pdfSalvarGrande=(o,gi,n,s)=>{window.__g=[o,gi,n,s];return true};App.pdfSalvarIni=()=>{window.__g='errado';return false};App.pdfAbrirSalvo=()=>JSON.stringify({paginas:1,tam:13452});App.pdfTelaGravar=j=>{window.__salvo=j;return true};V.ordem=[1];V.gira={1:90};V.n=1;void pdfSalvar(false)"); g.wait_for_timeout(500)
  ck('PDF de 733 MB: não recusa mais, pede ao app com a ordem, o giro e a contagem certos',g.evaluate('window.__g')==['[1]','{"1":90}',2,False] and 'Salvando' in g.inner_text('#f') and '733,2 MB' in g.inner_text('#f'),str(g.evaluate('window.__g'))+g.inner_text('#f')[:80])
  ck('enquanto grava não começa outra gravação',g.evaluate('V.salvando')==True)
  g.evaluate("window.__ev('salvouPdfG',{nome:'manual (editado).pdf',tam:700e6,substituiu:false})"); g.wait_for_timeout(1500)
  sv=json.loads(g.evaluate('window.__salvo') or '{}'); ck('ao terminar leva a tradução junto (página girada fica sem faixas) e abre a cópia',sv.get('paginas')==[[]] and g.evaluate('V.nome')=='manual (editado).pdf' and g.evaluate('!!V.salvando')==False,str(sv)[:120]+str(g.evaluate('V.nome')))
  g.evaluate("V.ordem=[0];V.gira={0:90};V.salvando=false;App.pdfInfo=()=>JSON.stringify({tam:733.2e6,cofre:false});void pdfSalvar(false)"); g.wait_for_timeout(300); g.evaluate("window.__ev('salvouPdfG',{erro:'espaco'})"); g.wait_for_timeout(300)
  ck('sem espaço: avisa o motivo e diz que o original continua igual','Falta espaço' in g.inner_text('#f') and 'original continua igual' in g.inner_text('#f') and g.evaluate('!!V.salvando')==False,g.inner_text('#f')[:160])
  # deixar mais leve
  g.evaluate("fechar();window.__lv=0;App.pdfAliviar=()=>{window.__lv++;return true};pdfConf()"); g.wait_for_timeout(300)
  ck('engrenagem do PDF oferece Deixar o PDF mais leve','Deixar o PDF mais leve' in g.inner_text('#f'))
  g.tap('#f [data-a=pdfLeve]'); g.wait_for_timeout(300); ck('começa em segundo plano e avisa que é cópia',g.evaluate('window.__lv')==1 and 'Deixando mais leve' in g.inner_text('#f') and 'original continua igual' in g.inner_text('#f') and 'Parar' in g.inner_text('#f'),g.inner_text('#f')[:120])
  g.evaluate("window.__ev('levePdf',{feita:3,total:9})"); g.wait_for_timeout(200); ck('mostra a página em que está',g.inner_text('#lvp')=='Página 3 de 9',g.inner_text('#lvp'))
  g.evaluate("window.__ev('levouPdf',{nome:'manual (leve).pdf',tam:240e6,antes:733.2e6,fotos:264,substituiu:false})"); g.wait_for_timeout(300); t=g.inner_text('#f')
  ck('fim: mostra antes e depois, o nome da cópia e oferece abrir','733,2 MB → 240,0 MB' in t and '264 fotos regravadas' in t and 'manual (leve).pdf' in t and 'Abrir a cópia' in t and 'original continua igual' in t,t.replace('\n','|'))
  g.tap('#f [data-a=pdfLeveAbrir]'); g.wait_for_timeout(1200); ck('abrir a cópia leva para ela',g.evaluate('V.nome')=='manual (leve).pdf',str(g.evaluate('V.nome')))
  g.evaluate("pdfLeve()"); g.wait_for_timeout(200); g.evaluate("window.__ev('levouPdf',{erro:'nada'})"); g.wait_for_timeout(300); ck('PDF só de texto: explica e não cria cópia','não tem fotos' in g.inner_text('#f') and 'original continua igual' in g.inner_text('#f'),g.inner_text('#f')[:140])
  g.evaluate("pdfLeve()"); g.wait_for_timeout(200); g.evaluate("window.__ev('levouPdf',{erro:'pouco'})"); g.wait_for_timeout(300); ck('quando quase não diminui, não cria a cópia','Não valeu a pena' in g.inner_text('#f'),g.inner_text('#f')[:140])
  # miniaturas ficam na memória enquanto o PDF está aberto
  g.evaluate("fechar();minisPdf()"); g.wait_for_timeout(2500); q1=g.evaluate("Object.keys(V.mm||{}).length"); g.evaluate("minisPdf()"); g.wait_for_timeout(200)
  g.evaluate("window.__gp=0;const og=pdfDoc.getPage.bind(pdfDoc);window.__pg=[];minisPdf()"); g.wait_for_timeout(900)
  g.evaluate("window.__mg=[];App.pdfMiniGuardar=(o,r,u)=>{window.__mg.push([o,r,u.slice(0,23)])};App.pdfMiniLer=(o,r)=>{window.__ml=(window.__ml||0)+1;return ''};V.mm={};minisPdf();0"); g.wait_for_timeout(300); g.evaluate("minisPdf();0"); g.wait_for_timeout(2500)
  mg=g.evaluate('window.__mg'); ck('miniatura nova é entregue ao app para guardar (página, giro, JPEG)',len(mg)>=1 and mg[0][1] in (0,90,180,270) and mg[0][2]=='data:image/jpeg;base64,' and g.evaluate('window.__ml')>=1,str(mg)[:120])
  g.evaluate("minisPdf();window.__um='data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAHgAAACWCAIAAACaSNt3AAABXUlEQVR4Xu3QQQ0AIBDAMMC/5yOIYK/WwJLtmVn8d/4neIyOGB0xOmJ0xOiI0RGjI0ZHjI4YHTE6YnTE6IjREaMjRkeMjhgdMTpidMToiNERoyNGR4yOGB0xOmJ0xOiI0RGjI0ZHjI4YHTE6YnTE6IjREaMjRkeMjhgdMTpidMToiNERoyNGR4yOGB0xOmJ0xOiI0RGjI0ZHjI4YHTE6YnTE6IjREaMjRkeMjhgdMTpidMToiNERoyNGR4yOGB0xOmJ0xOiI0RGjI0ZHjI4YHTE6YnTE6IjREaMjRkeMjhgdMTpidMToiNERoyNGR4yOGB0xOmJ0xOiI0RGjI0ZHjI4YHTE6YnTE6IjREaMjRkeMjhgdMTpidMToiNERoyNGR4yOGB0xOmJ0xOiI0RGjI0ZHjI4YHTE6YnTE6IjREaMjRkeMjhgdMTpidMToiNERoyNGR4yOGB0xOmJ05AIB2QQp4A10yQAAAABJRU5ErkJggg==';V.mm={};window.__rd=0;const rr=pdfDoc.getPage.bind(pdfDoc);App.pdfMiniLer=(o,r)=>window.__um;minisPdf();0"); g.wait_for_timeout(900)
  ck('miniatura guardada no aparelho é usada sem redesenhar a página',g.evaluate("[...document.querySelectorAll('#pm canvas')].every(c=>c.width===120&&c.height===150)"),str(g.evaluate("[...document.querySelectorAll('#pm canvas')].map(c=>c.width+'x'+c.height)")))
  g.evaluate("minisPdf();minisPdf();0"); g.wait_for_timeout(600)
  ck('a grade guarda as miniaturas e, ao voltar, elas aparecem prontas',q1>=1 and g.evaluate("[...document.querySelectorAll('#pm canvas')].every(c=>c.width>100)"),str(q1)+str(g.evaluate("[...document.querySelectorAll('#pm canvas')].map(c=>c.width)")))
  ck('sem erro de script (arquivo grande)',not er,str(er[:3])); g.context.close()
  # página muito alta
  g,er=abre(alto,1); g.tap('[data-a=arqToque]'); g.wait_for_selector('.pag canvas',timeout=20000); g.wait_for_timeout(2500)
  r=g.evaluate("""(()=>{const c=document.querySelector('.pag canvas'),x=c.getContext('2d'),d=x.getImageData(Math.floor(c.width/2),Math.floor(c.height*.25),1,1).data,e=x.getImageData(Math.floor(c.width/2),Math.floor(c.height*.75),1,1).data;return {w:c.width,h:c.height,area:c.width*c.height,cima:[...d],baixo:[...e]}})()""")
  ck('página muito alta: o desenho cabe no limite do celular',r['area']<=14.1e6 and r['h']<=8000 and r['w']<=8000,str([r['w'],r['h']]))
  ck('e a página aparece desenhada (não em branco)',r['cima'][3]==255 and r['baixo'][3]==255 and r['cima'][:3]!=r['baixo'][:3] and r['cima'][:3]!=[255,255,255],str([r['cima'],r['baixo']]))
  ck('sem erro de script (página alta)',not er,str(er[:3])); b.close()
print('TOTAL ok',OK[0],'erros',OK[1])
