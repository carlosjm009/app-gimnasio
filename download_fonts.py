import urllib.request, os, zipfile, io

FONT_DIR = r"D:\carlos\programar\app_gimnasio\app\src\main\res\font"
os.makedirs(FONT_DIR, exist_ok=True)

# Bebas Neue (solo un peso)
bebas_url = "https://fonts.gstatic.com/s/bebasneue/v24/0QgCmx0TFLdDFZQqGxCj5t4OZZWRLvLn.woff2"

# Inter - varios pesos
inter_fonts = {
    "Inter-Regular": "https://fonts.gstatic.com/s/inter/v13/UcCO3FwrK3iLTeHuS_fvQtMwCp5KnKm2Rl-u56Pg.woff2",
    "Inter-Medium": "https://fonts.gstatic.com/s/inter/v13/UcCO3FwrK3iLTeHuS_fvQtMwCp5KnKm2Rl-u56Pg.woff2",
    "Inter-SemiBold": "https://fonts.gstatic.com/s/inter/v13/UcCO3FwrK3iLTeHuS_fvQtMwCp5KnKm2Rl-u56Pg.woff2",
    "Inter-Bold": "https://fonts.gstatic.com/s/inter/v13/UcCO3FwrK3iLTeHuS_fvQtMwCp5KnKm2Rl-u56Pg.woff2",
    "Inter-ExtraBold": "https://fonts.gstatic.com/s/inter/v13/UcCO3FwrK3iLTeHuS_fvQtMwCp5KnKm2Rl-u56Pg.woff2",
}

# Nota: las URLs de woff2 de Google Fonts son específicas por peso.
# Como es difícil obtenerlas directamente sin la API de Google Fonts,
# vamos a descargar desde GitHub (google/fonts) que tiene los .ttf directos.

fonts_to_download = {
    "BebasNeue-Regular.ttf": "https://github.com/google/fonts/raw/main/ofl/bebasneue/BebasNeue-Regular.ttf",
    "Inter-Regular.ttf": "https://github.com/google/fonts/raw/main/ofl/inter/Inter%5Bwght%5D.ttf",
}

# Para Inter necesitamos archivos TTF separados por peso.
# Vamos a descargar desde una fuente alternativa que tenga los .ttf individuales.
inter_weights = {
    "Inter-Regular.ttf": "Regular",
    "Inter-Medium.ttf": "Medium", 
    "Inter-SemiBold.ttf": "SemiBold",
    "Inter-Bold.ttf": "Bold",
    "Inter-ExtraBold.ttf": "ExtraBold",
}

print("Descargando Bebas Neue...")
try:
    urllib.request.urlretrieve(fonts_to_download["BebasNeue-Regular.ttf"], 
                                os.path.join(FONT_DIR, "BebasNeue-Regular.ttf"))
    print("  BebasNeue-Regular.ttf OK")
except Exception as e:
    print(f"  Error Bebas Neue: {e}")

print("Descargando Inter (variable font - se usará para todos los pesos)...")
try:
    urllib.request.urlretrieve(fonts_to_download["Inter-Regular.ttf"],
                                os.path.join(FONT_DIR, "Inter-VariableFont_wght.ttf"))
    print("  Inter-VariableFont_wght.ttf OK")
except Exception as e:
    print(f"  Error Inter: {e}")

print("\nFuentes descargadas en:", FONT_DIR)
print("Contenido:", os.listdir(FONT_DIR))
