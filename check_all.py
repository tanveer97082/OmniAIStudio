import re
with open('omniai-studio/supabase/schema_and_rls.sql') as f:
    text = f.read()

print("=== 1. TABLES ===")
for m in re.finditer(r'create table [^\(]+\([^\;]+\);', text, re.I):
    print(m.group(0))
    print("="*40)

print("=== 2. FUNCTIONS ===")
for m in re.finditer(r'create (?:or replace )?function [^\$]+\$\$.*?\$\$;', text, re.I | re.S):
    print(m.group(0))
    print("="*40)

print("=== 3. TRIGGERS ===")
for m in re.finditer(r'create trigger [^\;]+;', text, re.I):
    print(m.group(0))
    print("="*40)

print("=== 4. POLICIES ===")
for m in re.finditer(r'create policy [^\;]+;', text, re.I):
    print(m.group(0))
    print("="*40)
