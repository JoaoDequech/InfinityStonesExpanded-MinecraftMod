#!/usr/bin/env python3
"""Varre data/infinity/ procurando 3 erros conhecidos em JSON files."""
import json, os, sys, glob

DATA_DIR = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'data', 'infinity')
fixed = []

def check_loot_table(path, data):
    """Erro 1: neoforge:mod_loaded dentro de pools[].conditions (deve estar no topo)."""
    issues = []
    if 'pools' in data:
        for pi, pool in enumerate(data['pools']):
            if 'conditions' in pool:
                for ci, cond in enumerate(pool['conditions']):
                    if isinstance(cond, dict) and cond.get('type') == 'neoforge:mod_loaded':
                        issues.append(f"pool[{pi}].conditions[{ci}] has neoforge:mod_loaded (should be top-level neoforge:conditions)")
    return issues

def check_sequenced_assembly(path, data):
    """Erro 2: 'sequences' em vez de 'sequence'. Erro 3: mechanical_crafting na sequência."""
    issues = []
    if data.get('type') == 'create:sequenced_assembly':
        if 'sequences' in data and 'sequence' not in data:
            issues.append("'sequences' key found (should be 'sequence')")
        seq_key = 'sequence' if 'sequence' in data else ('sequences' if 'sequences' in data else None)
        if seq_key:
            for si, step in enumerate(data.get(seq_key, [])):
                if isinstance(step, dict):
                    stype = step.get('type', '')
                    if 'mechanical_crafting' in stype:
                        issues.append(f"{seq_key}[{si}] uses mechanical_crafting (only deploying/filling/pressing/cutting allowed)")
    return issues

def fix_loot_table(path, data):
    """Move neoforge:mod_loaded de pools[].conditions para topo neoforge:conditions."""
    top_conditions = []
    changed = False
    if 'pools' in data:
        for pool in data['pools']:
            if 'conditions' in pool:
                new_conds = []
                for cond in pool['conditions']:
                    if isinstance(cond, dict) and cond.get('type') == 'neoforge:mod_loaded':
                        top_conditions.append(cond)
                        changed = True
                    else:
                        new_conds.append(cond)
                if new_conds:
                    pool['conditions'] = new_conds
                else:
                    del pool['conditions']
    if top_conditions:
        # Merge with existing top-level conditions
        existing = data.get('neoforge:conditions', [])
        # Deduplicate
        for tc in top_conditions:
            if tc not in existing:
                existing.append(tc)
        data['neoforge:conditions'] = existing
    return data, changed

def fix_sequenced_assembly(path, data):
    """Rename 'sequences' to 'sequence'."""
    changed = False
    if data.get('type') == 'create:sequenced_assembly' and 'sequences' in data and 'sequence' not in data:
        data['sequence'] = data.pop('sequences')
        changed = True
    return data, changed

count = 0
for root, dirs, files in os.walk(DATA_DIR):
    for fname in files:
        if not fname.endswith('.json'):
            continue
        fpath = os.path.join(root, fname)
        relpath = os.path.relpath(fpath, DATA_DIR)
        try:
            with open(fpath, 'r', encoding='utf-8') as f:
                data = json.load(f)
        except Exception as e:
            print(f"SKIP {relpath}: {e}")
            continue
        
        issues = []
        issues.extend(check_loot_table(relpath, data))
        issues.extend(check_sequenced_assembly(relpath, data))
        
        if issues:
            print(f"\nFOUND in {relpath}:")
            for iss in issues:
                print(f"  - {iss}")
            
            # Apply fixes
            data, c1 = fix_loot_table(relpath, data)
            data, c2 = fix_sequenced_assembly(relpath, data)
            
            if c1 or c2:
                with open(fpath, 'w', encoding='utf-8') as f:
                    json.dump(data, f, indent=2, ensure_ascii=False)
                    f.write('\n')
                fixed.append(relpath)
                count += 1
                print(f"  FIXED")

print(f"\n=== SUMMARY ===")
print(f"Files fixed: {count}")
for fp in sorted(fixed):
    print(f"  {fp}")
if count == 0:
    print("No errors found.")