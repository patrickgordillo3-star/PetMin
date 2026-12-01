#!/usr/bin/env python3
"""Read public catalog JSON from stdin; never reads credentials or databases."""
import json
import sys
expected={'Saludos','Colores','Números','Animales','Familia','Objetos escolares','Verbos básicos','Oraciones sencillas','Verbo to be','Aritmética','Comprensión de textos'}
try:
    packs=json.loads(sys.stdin.buffer.read().decode('utf-8-sig'))
    assert isinstance(packs,list) and len(packs)>=11
    assert all(p.get('questionCount')==150 and p.get('course') and p.get('topic') for p in packs)
    assert expected.issubset({p['topic'] for p in packs})
except (ValueError,TypeError,AssertionError,KeyError):
    sys.exit(1)
print(f'Catálogo verificado: {len(packs)} paquetes, todos de 150 preguntas.')
