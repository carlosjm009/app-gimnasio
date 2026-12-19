$ErrorActionPreference = "Stop"

$zipPath = "$env:TEMP\cmdline-tools.zip"
$copyPath = "$env:TEMP\cmdline-tools-copy.zip"
$dest = "C:\Users\carlos\AppData\Local\Android\Sdk\cmdline-tools"

Write-Host "Copiando zip para liberar el original..."
Copy-Item -Path $zipPath -Destination $copyPath -Force

# Usar Python para extraer (evita problemas de PowerShell con rutas)
python <<'PY'
import zipfile, os, shutil

zip_path = os.environ.get('TEMP', '') + r'\cmdline-tools-copy.zip'
dest = r'C:\Users\carlos\AppData\Local\Android\Sdk\cmdline-tools'

print('Extrayendo...')
with zipfile.ZipFile(zip_path, 'r') as z:
    z.extractall(dest)

entries = os.listdir(dest)
print('Contenido:', entries)

for entry in entries:
    full = os.path.join(dest, entry)
    if os.path.isdir(full) and entry.lower() == 'cmdline-tools':
        for item in os.listdir(full):
            shutil.move(os.path.join(full, item), os.path.join(dest, item))
        os.rmdir(full)
        print('Aplanada estructura cmdline-tools/cmdline-tools')
        break

sdkmanager = os.path.join(dest, 'bin', 'sdkmanager.bat')
print('sdkmanager existe:', os.path.exists(sdkmanager))
PY

Remove-Item -Path $copyPath -Force
