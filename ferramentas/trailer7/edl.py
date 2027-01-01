B=18
DI=dict(g=1.04,s=1.14,c=1.05); NO=dict(g=1.34,s=1.18,c=1.08); MA=dict(g=1.16,s=1.12,c=1.05); SA=dict(g=1.40,s=1.12,c=1.10); CL=dict(g=.92,s=1.14,c=1.06); ES=dict(g=1.30,s=1.1,c=1.06)
S=[]
def a(n,b,i=0.,gr=NO,**k):
    if isinstance(i,tuple): i=i[0]-i[1]*.6   # (momento no clipe, batida do corte em que ele cai)
    S.append(dict(n=n,b=b,i=max(0,i),gr=gr,**k))
def T(x,y='',f=.12,d=.18,o=.25): return ('s',(x,y),f,d,o)
def K(x,y='',f=.05,d=.1,o=.3): return ('k',(x,y),f,d,o)
# 0-15 abertura
a('preto',1)
a('7a_abre',9,(2.43,4),DI,fi=.5,sh=2.4,shf=18,tx=T('Desenhe a runa. Solte a magia.','',.35,.25,.3),cut=[(0,2.3)])
a('titulo',6)
# 16-47 magias
P='285 combinações para descobrir'
a('p_RTM',3,(.93,1.5),sh=1.0,shf=14,fl=1,tx=T(P))
a('p_FGM',5,(2.03,1),sh=.6,shf=18,tx=T(P,d=0,f=0))
a('p_TSA',4,(1.83,1),sh=.6,shf=20)
a('p_GVL',2,3.2)
a('p_FSA',2,1.9)
a('p_GTH',2,1.45,z=1.08)
a('p_RAM',2,2.0)
a('p_VSH',4,3.1)
a('p_TLS',2,(7.57,1),sh=.6,shf=24)
a('p_FAM',2,1.5)
a('p_LSA',4,(6.95,2),sh=1.25,shf=20)
# 48-63 reacao e armadilha
a('7a_reage',8,.35,sh=1.65,tx=T('Uma magia reage com a outra','vento + fogo = tornado'))
a('7a_armadilha',8,.5,sh=1.5,tx=T('Arme o chão antes da briga'))
# 64-75 a pagina
a('7a_pagina',12,.2,DI,fi=.25,tx=T('Páginas perdidas ensinam as combinações','',.3,.3,.3),cut=[(0,2.6)])
# 76-107 mundo
a('6b_forte',4,.5,MA,fl=1,tx=T('Masmorras em terra, no mar e no céu'))
a('6b_galeao',4,2.9,MA,z=1.18,cy=.62,tx=T('Masmorras em terra, no mar e no céu',f=0,d=0))
a('6b_nau_proa',4,2.1,MA,tx=T('Masmorras em terra, no mar e no céu',f=0,d=0))
a('6b_catedral_nave',4,2.9,MA)
a('6c_caldeira',2,3.3,MA,tx=T('Três dimensões'))
a('6c_fundo',2,3.3,MA,tx=T('Três dimensões',f=0,d=0))
a('6c_zenite',2,3.3,CL,tx=T('Três dimensões',f=0,d=0))
a('6c_mor_investida',2,1.6,MA)
a('6c_mor_rugido',2,1.05,MA,sh=.1,tx=K('MORVANE'))
a('6c_nac_rugido',2,.9,MA,tx=K('NÁCAR'))
a('6c_ser_rugido',2,1.1,CL,tx=K('SERAFEL'))
a('6c_ser_vitral',1,2.5,CL); a('6c_nac_jato',1,2.4,MA)
# 108-139 armas miticas
a('7e_malho',4,(.63,1),DI,sh=.6,fl=1,tx=T('Malho','arremesse e chame de volta'))
a('7e_vulcao',4,(1.03,1),sh=.6,shf=22,tx=T('Malho','oito golpes depois, um vulcão'))
a('7e_corda',4,.5,DI,tx=T('Fisga','balance onde ela prender'))
a('7e_mangual',4,(4.33,2.5),DI,sh=1.5,tx=T('Fisga','ou gire alguém na ponta dela'))
a('7e_leviata',4,(3.57,3),sh=1.8)
a('7e_chuva',4,1.5,tx=T('Arco','quebra o céu em cima do alvo'))
a('7e_ampulheta',8,(1.37,1),sh=.6,tx=T('Ampulheta','volte no tempo. O dano acontece de novo'))
# 140-163 o amuleto
a('6d_rito1',8,(5.57,8),NO,fi=.4)
a('6d_rito0',2,5.5,NO,fl=1,sh=.05,shf=34)
a('6d_anda',4,2.6,NO,tx=T('Selo de Verdete','o amuleto veste você'))
a('6d_v_FF',2,(.87,.5),NO,sh=.3)
a('6d_v_RR',2,(.9,.5),NO,sh=.3)
a('6d_v_FA',2,(1.87,0),NO)
a('6d_v_LLL',2,(2.2,1),NO,sh=.6)
a('6d_v_FFF',2,(4.8,1),NO,sh=.6,shf=34)
# 164-179 o rei
a('6f_encara',3,1.2,SA,fl=1,tx=K('REI AZINHAVRE','',.1))
a('6f_corte1',2,.55,SA)
a('6f_dragao',2,(.9,1),SA,sh=.6)
a('6f_crava',3,(1.4,1),SA,sh=.6,shf=26)
a('6f_gira',2,(3.77,1),SA,sh=.6)
a('6f_cai',4,(1.8,1),dict(g=1.25,s=1.1,c=1.08),sh=.6,shf=34)
# 180-191 fim
a('fim',12)
t=0
for x in S: x['q']=t; t+=x['b']
TOT=t
if __name__=='__main__':
    for x in S: print(x['q'],x['n'],x['b'],round(x['i'],2))
    print(TOT,TOT*.6)
