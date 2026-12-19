import urllib.request, zipfile, os, shutil, tempfile

url = "https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip"
zip_path = os.path.join(tempfile.gettempdir(), "cmdline-tools.zip")
dest = r"C:\Users\carlos\AppData\Local\Android\Sdk\cmdline-tools"

print("Descargando Android SDK Command Line Tools...")
urllib.request.urlretrieve(url, zip_path)
print("Descargado:", os.path.getsize(zip_path), "bytes")

# Verificar que es un zip válido
if not zipfile.is_zipfile(zip_path):
    print("ERROR: El archivo no es un zip válido")
    exit(1)

print("Extrayendo...")
with zipfile.ZipFile(zip_path, 'r') as z:
    z.extractall(dest)

entries = os.listdir(dest)
print("Contenido:", entries)

# Aplanar si hay subcarpeta cmdline-tools/cmdline-tools
for entry in entries:
    full = os.path.join(dest, entry)
    if os.path.isdir(full) and entry.lower() == "cmdline-tools":
        for item in os.listdir(full):
            shutil.move(os.path.join(full, item), os.path.join(dest, item))
        os.rmdir(full)
        print("Aplanada estructura cmdline-tools/cmdline-tools")
        break

os.remove(zip_path)

sdkmanager = os.path.join(dest, "bin", "sdkmanager.bat")
print("sdkmanager existe:", os.path.exists(sdkmanager))
