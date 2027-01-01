# lista de cortes: nome, batidas (18 quadros), entrada no clipe (s), opcoes
B=18
GR=dict(g=1.10,s=1.10,c=1.04)             # tom geral
NI=dict(g=1.28,s=1.12,c=1.06)             # patio ao anoitecer
SA=dict(g=1.42,s=1.12,c=1.10)             # salao do trono
ES=dict(g=1.30,s=1.08,c=1.06)             # porao
CL=dict(g=.92,s=1.14,c=1.06)              # zenite claro
S=[]
def a(n,b,i=0.,gr=GR,**k): S.append(dict(n=n,b=b,i=i,gr=gr,**k))
def N(t,f=0.25,d=.6,o=.5): return ('n',t,f,d,o)          # narracao no centro baixo
def L(t,u='',f=.15,d=.3,o=.35): return ('l',(t,u),f,d,o) # legenda no canto
def K(t,u='',f=.1,d=.12,o=.3): return ('k',(t,u),f,d,o)  # nome de chefe, grande
def P(t,f=.3,d=.5,o=.4): return ('p',t,f,d,o)            # cartao preto
# ---- 1. o rei ----
a('preto',4,tx=P('O mundo era uma folha em branco.',.35,.7,.5))
a('6a_runa',8,.6,fi=.9,fo=.5)
a('6a_runas',8,.1,fi=.5,fo=.5,tx=[N('Dez pessoas aprenderam a escrever nela.',.2,.5,.35,),N('Uma vendia queijo.',2.75,.3,.5)],cut=[(0,2.5),(2.75,4.8)])
a('6a_castelo',8,1.6,fi=.5,fo=.5,tx=N('Um rei quis corrigir cada linha.',.5))
a('6a_nave',8,3.15,SA,fi=.4)
a('6a_rei',8,.8,SA,sh=2.4,shf=72,tx=N('“Seja como eu digo.”',.35,.25,.3),cut=[(0,2.3)])
a('6a_porta0',4,.9,ES,tx=N('Então rasgaram a história dele em três.',.15,.4,0))
a('6a_porta1',4,.9,ES,tx=N('Então rasgaram a história dele em três.',0,0,0))
a('6a_porta2',4,.9,tx=N('Então rasgaram a história dele em três.',0,0,.5),fo=.35)
a('preto',4,tx=P('E esconderam muito mal.',.35,.3,.35))
a('6a_chave',4,2.05,ES)
a('6a_passagem',8,1.18,dict(g=1.2,s=1.12,c=1.05),fo=.10)
a('titulo',8)
# ---- 2. magias e masmorras ----
a('a3_dragao',2,1.85,fl=1,tx=L('10 runas · 285 magias','',.05,.15,0))
a('b_RR',2,.80,dict(g=1.3,s=1.1,c=1.05),tx=L('10 runas · 285 magias','',0,0,0))
a('b_GA',2,.55,tx=L('10 runas · 285 magias','',0,0,.3))
a('b_TT',2,.80)
a('b_FL',2,1.25,ES)
a('b_LA',2,2.6,dict(g=1.25,s=1.1,c=1.05))
a('b_FR',2,1.5,dict(g=1.2,s=1.1,c=1.05))
a('b_AAA',2,4.95,dict(g=1.15,s=1.1,c=1.05))
a('6b_forte',4,.5,tx=L('Fortaleza','quatro andares e uma câmara embaixo'))
a('6b_forte_portao',2,2.6,ES)
a('6b_forte_luta',2,.85,ES)
a('6b_galeao',4,2.9,z=1.18,cy=.62,tx=L('Galeão','encalhado em mar fundo'))
a('6b_galeao_luta',4,.3,ES)
a('6b_nau',4,3.4,tx=L('Nau voadora','logo acima das nuvens'))
a('6b_nau_proa',4,2.1,dict(g=1.22,s=1.12,c=1.05))
a('6b_catedral',4,3.3,tx=L('Catedral suspensa','o melhor baú mora no altar'))
a('6b_catedral_nave',4,2.9)
a('6b_castelo_patio',4,2.4,dict(g=1.45,s=1.12,c=1.05),tx=L('Castelo do Rei','o trono espera no fundo'))
a('6e_cronicas',4,2.35,dict(g=1.15,s=1.1,c=1.04),fo=.2)
# ---- 3. os selos ----
a('6c_caldeira',4,3.3,dict(g=1.22,s=1.1,c=1.04),fl=1,tx=L('A Caldeira','primeiro selo'))
a('6c_mor_rugido',4,1.05,dict(g=1.2,s=1.12,c=1.05),sh=.45,tx=K('MORVANE','a Fornalha que Anda'))
a('6c_mor_investida',2,1.15,dict(g=1.2,s=1.1,c=1.05),sh=.9)
a('6c_mor_sopro',2,1.25,dict(g=1.2,s=1.1,c=1.05))
a('6c_mor_chuva',2,2.95,dict(g=1.1,s=1.1,c=1.05),sh=.2)
a('6c_mor_gelo',2,.95,dict(g=1.15,s=1.1,c=1.05),sh=.35)
a('6c_fundo',4,3.3,dict(g=1.15,s=1.12,c=1.05),fl=1,tx=L('O Fundo','segundo selo'))
a('6c_nac_rugido',4,.45,dict(g=1.12,s=1.12,c=1.05),sh=.9,tx=K('NÁCAR','a Maré sem Mar'))
a('6c_nac_jato',2,.75,dict(g=1.1,s=1.1,c=1.05))
a('6c_nac_espiral',2,1.9,dict(g=1.1,s=1.1,c=1.05))
a('6c_nac_mergulho',2,2.75,dict(g=1.1,s=1.1,c=1.05),sh=.2)
a('6c_nac_espiral',2,4.3,dict(g=1.1,s=1.1,c=1.05),sh=.2)
a('6c_zenite',4,3.3,CL,fl=1,tx=L('O Zênite','terceiro selo'))
a('6c_ser_rugido',4,1.0,CL,sh=.45,tx=K('SERAFEL','o Vitral Partido'))
a('6c_ser_lancas',2,1.1,CL)
a('6c_ser_raios',2,1.7,CL)
a('6c_ser_mergulho',2,1.35,CL,sh=.6)
a('6c_ser_vitral',2,2.6,CL,sh=.5)
for n,i,g in (('6c_mor_investida',1.85,GR),('6c_nac_jato',2.45,GR),('6c_ser_raios',.3,CL),('6c_mor_rugido',3.5,GR),('6c_nac_mergulho',3.35,GR),('6c_ser_lancas',2.7,CL),('6c_mor_chuva',3.75,GR),('6c_nac_rugido',2.9,GR)): a(n,1,i,g)
# ---- 4. o amuleto ----
a('preto',4,tx=P('Sobrou a armadura dele.',.45,.4,.35))
a('6d_rito1',2,.95,NI,fi=.3)
a('6d_rito2',2,2.15,NI,z=1.25,cy=.62)
a('6d_rito1',2,3.35,NI)
a('6d_rito0',2,4.55,NI)
a('6d_rito2',2,5.75,NI,fl=1,sh=.0,shf=40,z=1.15,cy=.6)
a('6d_rito1',2,6.3,NI)
a('6d_anda',8,.60,NI,tx=L('Selo de Verdete','magias verdes · +40% de poder · +35% de mana',.3))
a('6d_v_FF',2,.40,NI)
a('6d_v_GG',2,.75,NI)
a('6d_v_FV',2,.45,NI)
a('6d_v_RR',2,.80,NI,sh=.2)
a('6d_v_VVV',2,.50,NI)
a('6d_v_LLL',2,1.75,NI,sh=.6)
a('6d_v_HHH',2,1.10,NI)
a('6d_v_AAA',2,4.95,NI,sh=.4)
a('6d_v_FFF',4,4.10,NI,sh=.8)
a('6d_elmo',4,1.15,NI,tx=L('Runa Coroa','desenhe no ar para tirar o elmo'))
a('6e_fisga',4,.75,NI,tx=L('Fisga do Mar que Falta','puxa o inimigo'))
a('6e_malho',4,.90,NI,sh=.55,tx=L('Malho do Primeiro Ferreiro','salta e afunda o chão'))
a('6e_arco',4,.65,NI,z=1.2,cx=.35,tx=L('Arco de Serafel','os cacos procuram outros alvos'))
a('6e_ampulheta',4,1.35,NI,sh=.5,tx=L('Ampulheta da Última Hora','para o tempo em volta'),fo=.25)
# ---- 5. o duelo ----
a('preto',4,tx=P('E o dono quer de volta.',.45,.4,.35))
a('6f_encara',4,.9,SA,fi=.25,tx=None)
a('6f_rosto',2,1.6,SA,z=1.35,cx=.5,cy=.45)
a('6f_olhos',2,2.0,dict(g=1.6,s=1.15,c=1.12))
a('6f_cortes',2,.75,SA,fl=1,tx=K('REI AZINHAVRE','',.05,.1,0))
a('6f_costas',2,.95,SA,tx=K('REI AZINHAVRE','',0,0,.3))
a('6f_choque',2,2.1,SA)
a('6f_dragao',2,.45,SA)
a('6f_espada_luz',4,1.60,SA,sh=.75)
a('6f_espadas',4,1.30,SA,sh=.3)
a('6f_final',4,.10,dict(g=1.2,s=1.12,c=1.08))
a('6f_final',2,3.7,SA,sh=.3)
a('6f_choque',2,3.5,SA)
a('6f_queda',8,.62,dict(g=1.25,s=1.1,c=1.08),sh=.35,shf=30,fo=.8)
# ---- 6. fim ----
a('fim',16)
a('preto',2)
a('6z_joga',6,.20,dict(g=1.0,s=1.1,c=1.04),fi=.3)
a('6z_volta',8,.10,dict(g=1.0,s=1.1,c=1.04))
a('preto',8,tx=P('Ele volta.',1.5,.25,.6))
t=0
for x in S: x['q']=t; t+=x['b']
TOT=t
def at(nome,k=0): return [x['q'] for x in S if x['n']==nome][k]*.6
if __name__=='__main__':
    for x in S: print(f"{x['q']/4:6.2f} {x['q']*.6:7.2f}s {x['n']} {x['b']}")
    print(TOT,TOT/4,TOT*.6)
