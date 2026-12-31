"""Junta ferramentas/shaders/comum.glsl em cada .fsh e grava em resources.
O VulkanMod le o shader linha por linha e nao acha #moj_import de outros mods: por isso o arquivo final sai inteiro,
com um uniform por linha e nada depois do ponto e virgula. A conferencia abaixo repete as regras dele."""
import os, re
A = os.path.dirname(os.path.abspath(__file__)); C = A + '/../src/main/resources/assets/glyphmagic/shaders/core/'

def limpa(s):
    out = []
    for l in s.split('\n'):
        l = l.split('//')[0].rstrip()
        if l.strip(): out.append(l)
    return '\n'.join(out)

comum = open(A + '/shaders/comum.glsl').read()
for n in ('magia', 'esfera', 'poeira', 'lente'):
    s = open(f'{A}/shaders/{n}.fsh').read()
    assert '#moj_import <glyphmagic:magia_comum.glsl>' in s, n
    s = '#version 150\n' + limpa(s.replace('#version 150', '').replace('#moj_import <glyphmagic:magia_comum.glsl>', comum)) + '\n'
    for l in s.split('\n'):
        t = l.split()
        if t and t[0] in ('uniform', 'in', 'out'): assert len(t) == 3 and t[2].endswith(';'), (n, l)
    open(C + n + '.fsh', 'w').write(s)
print('ok shaders')
