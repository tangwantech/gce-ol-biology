import json

data = json.load(open('app/src/main/assets/chapters_paper1.json', 'r', encoding='utf-8'))

for ch in data['examItems']:
    title = ch['title']
    print(f"=== {title} ===")
    seen_texts = {}
    for sec in ch['paperData']['sections']:
        for q in sec['questions']:
            q_num = q['questionNumber']
            q_text = (q.get('question') or '').strip()
            stmts = q.get('twoStatements')
            non_opts = q.get('nonSelectableOptions')

            key = q_text if q_text else (str(stmts) if stmts else str(non_opts))
            if key in seen_texts:
                print(f"  DUPLICATE IN {title}: Q{q_num} duplicates Q{seen_texts[key]} -> '{key[:50]}'")
            else:
                seen_texts[key] = q_num
