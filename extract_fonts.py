import zipfile, os

zip_path = r"C:\Users\carlos\AppData\Local\Temp\inter.zip"
dest = r"D:\carlos\programar\app_gimnasio\app\src\main\res\font"

weights = ["Regular", "Medium", "SemiBold", "Bold", "ExtraBold"]

with zipfile.ZipFile(zip_path, 'r') as z:
    for w in weights:
        src = f"extras/ttf/Inter-{w}.ttf"
        data = z.read(src)
        out_path = os.path.join(dest, f"Inter-{w}.ttf")
        with open(out_path, 'wb') as f:
            f.write(data)
        print(f"Extraído: Inter-{w}.ttf")

print("\nContenido final de font/:", os.listdir(dest))