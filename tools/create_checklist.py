#!/usr/bin/env python3
"""Auditoria de checklist dos blocos CreateBlocks (exceto stellar_cartographer).
Verifica: loot table, item model, blockstate, lang, ponder, JEI, receita, goggle.
Uso: python create_checklist.py
"""
import sys, os, json, re, glob
sys.stdout.reconfigure(encoding='utf-8')

base = os.path.join(os.path.dirname(__file__), '..', '..', 'oc-gestos', 'src', 'main', 'resources')
java_base = os.path.join(os.path.dirname(__file__), '..', '..', 'oc-gestos', 'src', 'main', 'java')
# Fallback para paths absolutos se relativo não funcionar
if not os.path.exists(base):
    base = r'D:\InfinityTensura\oc-gestos\src\main\resources'
    java_base = r'D:\InfinityTensura\oc-gestos\src\main\java'

BLOCKS = [
    "aether_distiller", "aether_pipe", "aether_pipe_window", "aether_tank", "aether_valve",
    "biome_painter", "chroma_mixer", "cosmic_reactor", "fold_belt_gate", "fold_bulwark",
    "fold_casing", "fold_controller", "fold_elevator", "fold_port", "fold_veil",
    "form_lathe", "genesis_grove", "gravity_well", "illusion_projector",
    "incomplete_reality_mechanism", "incomplete_unweaving_core", "law_pylon",
    "matter_printer", "phase_chute", "reality_fan", "rewrite_press",
    "space_tank", "space_tank_horizontal", "space_vault", "space_vault_vertical",
    "spatial_compressor", "stellar_crucible", "stone_socket", "transmuter",
    "uncrafter", "void_condenser"
]

NO_BLOCK_ITEM = {"fold_veil", "incomplete_reality_mechanism", "incomplete_unweaving_core"}

en_path = os.path.join(base, 'assets', 'infinity', 'lang', 'en_us.json')
pt_path = os.path.join(base, 'assets', 'infinity', 'lang', 'pt_br.json')
with open(en_path, encoding='utf-8') as f:
    en_us = json.load(f)
with open(pt_path, encoding='utf-8') as f:
    pt_br = json.load(f)

def check_conditions(obj):
    if isinstance(obj, dict):
        if obj.get('condition') == 'neoforge:mod_loaded' and obj.get('mod_id') == 'create':
            return True
        for v in obj.values():
            if check_conditions(v):
                return True
    elif isinstance(obj, list):
        for item in obj:
            if check_conditions(item):
                return True
    return False

def find_models(obj):
    models = set()
    if isinstance(obj, dict):
        if 'model' in obj and isinstance(obj['model'], str):
            models.add(obj['model'])
        for v in obj.values():
            models |= find_models(v)
    elif isinstance(obj, list):
        for item in obj:
            models |= find_models(item)
    return models

results = {}
for bid in BLOCKS:
    r = {"id": bid}
    
    # a) Loot table
    loot_path = os.path.join(base, 'data', 'infinity', 'loot_table', 'blocks', f'{bid}.json')
    if os.path.exists(loot_path):
        with open(loot_path, encoding='utf-8') as f:
            loot_data = json.load(f)
        r["a"] = "OK" if check_conditions(loot_data) else "NO_COND"
    else:
        r["a"] = "MISSING"
    
    # b) Item model
    item_model_path = os.path.join(base, 'assets', 'infinity', 'models', 'item', f'{bid}.json')
    if bid in NO_BLOCK_ITEM:
        r["b"] = "N/A"
    elif os.path.exists(item_model_path):
        with open(item_model_path, encoding='utf-8') as f:
            im = json.load(f)
        parent = im.get('parent', '')
        r["b"] = "CREATE_PARENT" if 'create:' in parent else "OK"
    else:
        r["b"] = "MISSING"
    
    # c) Blockstate
    bs_path = os.path.join(base, 'assets', 'infinity', 'blockstates', f'{bid}.json')
    if os.path.exists(bs_path):
        with open(bs_path, encoding='utf-8') as f:
            bs = json.load(f)
        model_refs = find_models(bs)
        all_exist = True
        for mref in model_refs:
            parts = mref.split(':')
            if len(parts) == 2:
                ns, path = parts
                model_file = os.path.join(base, 'assets', ns, 'models', f'{path}.json')
                if not os.path.exists(model_file):
                    all_exist = False
                    break
        r["c"] = "OK" if all_exist else "MODEL_MISSING"
    else:
        r["c"] = "MISSING"
    
    # d) Lang
    block_key = f'block.infinity.{bid}'
    has_en = block_key in en_us
    has_pt = block_key in pt_br
    if has_en and has_pt:
        r["d"] = "OK" if en_us[block_key] != pt_br[block_key] else "SAME"
    elif has_en and not has_pt:
        r["d"] = "NO_PT"
    elif not has_en and has_pt:
        r["d"] = "NO_EN"
    else:
        r["d"] = "MISSING"
    
    # e) Ponder
    has_ponder = False
    for pf in ['SpacePonder.java', 'RealityPonder.java']:
        pf_path = os.path.join(java_base, 'com', 'infinitystones', 'tensura', 'compat', 'create', 'ponder', pf)
        if os.path.exists(pf_path):
            with open(pf_path, encoding='utf-8') as f:
                content = f.read()
            if f'"{bid}"' in content and 'addStoryBoard' in content:
                has_ponder = True
                break
    if not has_ponder:
        ponder_en_keys = [k for k in en_us if k.startswith(f'infinity.ponder.{bid}')]
        if ponder_en_keys:
            has_ponder = True
    
    if has_ponder:
        ponder_en_keys = [k for k in en_us if k.startswith(f'infinity.ponder.{bid}')]
        ponder_text_ok = all(k in pt_br for k in ponder_en_keys)
        r["e"] = "OK" if ponder_text_ok else "PT_MISSING"
    else:
        r["e"] = "NO_PONDER"
    
    # f) JEI info or recipe
    jei_key = f'infinity.jei.info.{bid}'
    has_jei = jei_key in en_us
    recipe_files = glob.glob(os.path.join(base, 'data', 'infinity', 'recipe', '**', '*.json'), recursive=True)
    has_recipe = False
    for rf in recipe_files:
        with open(rf, encoding='utf-8') as f:
            try:
                rdata = json.load(f)
                result = rdata.get('result', {})
                if isinstance(result, dict) and result.get('id') == f'infinity:{bid}':
                    has_recipe = True; break
                elif isinstance(result, str) and result == f'infinity:{bid}':
                    has_recipe = True; break
            except: pass
    r["f"] = "OK" if (has_jei or has_recipe) else "MISSING"
    
    # g) Recipe type
    recipe_types = []
    for rf in recipe_files:
        with open(rf, encoding='utf-8') as f:
            try:
                rdata = json.load(f)
                result = rdata.get('result', {})
                is_target = False
                if isinstance(result, dict) and result.get('id') == f'infinity:{bid}':
                    is_target = True
                elif isinstance(result, str) and result == f'infinity:{bid}':
                    is_target = True
                if is_target:
                    recipe_types.append(rdata.get('type', 'unknown'))
            except: pass
    if recipe_types:
        simple_only = all(t in ['minecraft:crafting_shaped', 'minecraft:crafting_shapeless', 'create:item_application'] for t in recipe_types)
        is_casing = bid in ['fold_casing', 'crimson_casing', 'cosmic_panel', 'starlight_window', 'void_plating']
        if simple_only and not is_casing:
            r["g"] = f"SIMPLE({','.join(recipe_types)})"
        else:
            r["g"] = f"OK({','.join(recipe_types)})"
    else:
        r["g"] = "NO_RECIPE"
    
    # h) Goggle
    be_name = ''.join(w.capitalize() for w in bid.split('_')) + 'BlockEntity'
    be_path = os.path.join(java_base, 'com', 'infinitystones', 'tensura', 'compat', 'create')
    has_goggle = False
    is_machine = False
    for root, dirs, files in os.walk(be_path):
        for fname in files:
            if fname == f'{be_name}.java':
                fpath = os.path.join(root, fname)
                with open(fpath, encoding='utf-8') as f:
                    content = f.read()
                if 'KineticBlockEntity' in content or 'BlockEntity' in content:
                    is_machine = True
                if 'addToGoggleTooltip' in content or 'goggle' in content.lower():
                    has_goggle = True
                break
    r["h"] = "N/A" if not is_machine else ("OK" if has_goggle else "MISSING")
    
    results[bid] = r

# Print table
print("=" * 120)
print(f"{'BLOCO':<30} {'a)LOOT':<12} {'b)ITEM':<15} {'c)BS':<15} {'d)LANG':<10} {'e)PONDER':<12} {'f)JEI':<10} {'g)RECIPE':<25} {'h)GOGGLE':<10}")
print("=" * 120)
for bid in sorted(results.keys()):
    r = results[bid]
    print(f"{r['id']:<30} {r['a']:<12} {r['b']:<15} {r['c']:<15} {r['d']:<10} {r['e']:<12} {r['f']:<10} {r['g']:<25} {r['h']:<10}")
print("=" * 120)

# Summary
print("\n=== RESUMO DE PROBLEMAS ===")
for col in ["a", "b", "c", "d", "e", "f", "g", "h"]:
    issues = [(bid, r[col]) for bid, r in results.items() if r[col] not in ["OK", "N/A"]]
    if issues:
        print(f"\n{col}) Problemas ({len(issues)}):")
        for bid, val in issues:
            print(f"  - {bid}: {val}")
    else:
        print(f"\n{col}) Sem problemas!")