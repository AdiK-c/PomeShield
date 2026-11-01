import requests
import re
import json

url = 'https://data.mendeley.com/datasets/b6s2rkpmvh/1'
r = requests.get(url)
scripts = re.findall(r'<script[^>]*>(.*?)</script>', r.text, re.DOTALL)
for i, s in enumerate(scripts):
    if 'b6s2rkpmvh' in s and 'snapshot' in s:
        # Save this script to file so we can inspect
        with open('scripts/sample_script.js', 'w', encoding='utf-8') as f:
            f.write(s)
        print(f"Saved script {i} to scripts/sample_script.js (length {len(s)})")
