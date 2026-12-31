"""Monta um Minecraft com Forge de verdade (nao o do gradle) numa pasta e abre o mundo de teste: python3 jogar.py PASTA VERSAO_DO_FORGE [args da JVM].
Serve para testar o .jar pronto junto de outros mods, como o VulkanMod."""
import concurrent.futures as cf, json, os, platform, subprocess, sys, time, urllib.request
D, V = os.path.abspath(sys.argv[1]), sys.argv[2]; L = D + '/libraries'; MC = V.split('-')[0]
def get(u, p):
    if os.path.exists(p) and os.path.getsize(p): return p
    os.makedirs(os.path.dirname(p), exist_ok=True)
    for i in range(6):
        try:
            b = urllib.request.urlopen(urllib.request.Request(u, headers={'User-Agent': 'glyphmagic-ci'}), timeout=60).read(); open(p, 'wb').write(b); return p
        except Exception as e: err = e; time.sleep(2 + 3 * i)
    raise SystemExit(f'nao baixou {u}: {err}')
os.makedirs(D, exist_ok=True); open(D + '/launcher_profiles.json', 'w').write('{"profiles":{}}')
man = json.load(open(get('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json', D + '/manifest.json')))
base = json.load(open(get(next(v['url'] for v in man['versions'] if v['id'] == MC), f'{D}/versions/{MC}/{MC}.json')))
get(base['downloads']['client']['url'], f'{D}/versions/{MC}/{MC}.jar')
name = f'{MC}-forge-{V.split("-")[1]}'
if not os.path.exists(f'{D}/versions/{name}/{name}.json'):
    j = get(f'https://maven.minecraftforge.net/net/minecraftforge/forge/{V}/forge-{V}-installer.jar', D + '/installer.jar')
    for i in range(4):
        if subprocess.call(['java', '-jar', j, '--installClient', D], stdout=open(D + '/instala.log', 'w'), stderr=subprocess.STDOUT, cwd=D) == 0: break
        time.sleep(15)
    else: raise SystemExit(open(D + '/instala.log').read()[-3000:])
forge = json.load(open(f'{D}/versions/{name}/{name}.json'))
def ok(r):
    if not r: return True
    w = False
    for x in r:
        if 'features' in x: continue
        if 'os' not in x or x['os'].get('name') == 'linux': w = x['action'] == 'allow'
    return w
cp, jobs, seen = [], [], set()
for lib in forge['libraries'] + base['libraries']:
    a = lib.get('downloads', {}).get('artifact')
    if not a or not ok(lib.get('rules')) or a['path'] in seen: continue
    k = lib['name'].split(':'); k = ':'.join(k[:2] + k[3:])
    if k in seen: continue
    seen |= {a['path'], k}; cp.append(f"{L}/{a['path']}")
    if a.get('url'): jobs.append((a['url'], f"{L}/{a['path']}"))
idx = json.load(open(get(base['assetIndex']['url'], f"{D}/assets/indexes/{base['assetIndex']['id']}.json")))
jobs += [(f"https://resources.download.minecraft.net/{o['hash'][:2]}/{o['hash']}", f"{D}/assets/objects/{o['hash'][:2]}/{o['hash']}") for n, o in idx['objects'].items() if not (n.startswith('minecraft/sounds/') and o['size'] > 200000)]
with cf.ThreadPoolExecutor(24) as ex: list(ex.map(lambda j: get(*j), jobs))
import shutil; shutil.copy(f'{D}/versions/{MC}/{MC}.jar', f'{D}/versions/{name}/{name}.jar'); cp.append(f'{D}/versions/{name}/{name}.jar')
sub = {'library_directory': L, 'classpath_separator': ':', 'version_name': name, 'natives_directory': D + '/natives', 'launcher_name': 'ci', 'launcher_version': '1', 'classpath': ':'.join(cp), 'auth_player_name': 'Meln', 'game_directory': D, 'assets_root': D + '/assets', 'assets_index_name': base['assetIndex']['id'], 'auth_uuid': '0' * 32, 'auth_access_token': '0', 'clientid': '0', 'auth_xuid': '0', 'user_type': 'legacy', 'version_type': 'release'}
def f(s):
    for k, v in sub.items(): s = s.replace('${' + k + '}', v)
    return s
jvm = [f(a) for a in base['arguments']['jvm'] + forge['arguments'].get('jvm', []) if isinstance(a, str)]
game = [f(a) for a in base['arguments']['game'] + forge['arguments'].get('game', []) if isinstance(a, str)]
os.makedirs(D + '/natives', exist_ok=True)
raise SystemExit(subprocess.call(['java', '-Xmx5G', *sys.argv[3:], *jvm, forge['mainClass'], *game, '--quickPlaySingleplayer', 'autoteste', '--width', '960', '--height', '540'], cwd=D))
