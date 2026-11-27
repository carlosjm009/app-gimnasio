import zipfile, os, shutil, tempfile, tempfile as tf

# Hacer una copia del zip para liberar el bloqueo del proceso original
src_zip = r"C:\Users\carlos\AppData\Local\Temp\cmdline-tools.zip"
tmp_zip = os.path.join(tempfile.gettempdir(), "cmdline-tools-extract.zip")
shutil.copy2(src_zip, tmp_zip)

dest = r"C:\Users\carlos\AppData\Local\Android\Sdk\cmdline-tools"

print("Extrayendo...")
with zipfile.ZipFile(tmp_zip, 'r') as z:
    z.extractall(dest)

entries = os.listdir(dest)
print("Contenido:", entries)

# Si hay una subcarpeta cmdline-tools, mover su contenido un nivel arriba
for entry in entries:
    full = os.path.join(dest, entry)
    if os.path.isdir(full) and entry.lower() == "cmdline-tools":
        for item in os.listdir(full):
            shutil.move(os.path.join(full, item), os.path.join(dest, item))
        os.rmdir(full)
        print("Aplanada estructura cmdline-tools/cmdline-tools")
        break

os.remove(tmp_zip)

# Verificar sdkmanager
sdkmanager = os.path.join(dest, "bin", "sdkmanager.bat")
print("sdkmanager existe:", os.path.exists(sdkmanager))

# Verificar sdkmanager
sdkmanager = os.path.join(dest, "bin", "sdkmanager.bat")
print("sdkmanager existe:", os.path.exists(sdkmanager))
