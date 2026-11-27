import zipfile, os

zip_path = r"C:\Users\carlos\AppData\Local\Temp\gradle-7.6-bin.zip"
wrapper_dir = r"D:\carlos\programar\app_gimnasio\gradle\wrapper"

with zipfile.ZipFile(zip_path, 'r') as z:
    # En Gradle 7.6 el wrapper jar está en lib/wrapper/
    jar_data = z.read("gradle-7.6/lib/wrapper/gradle-wrapper.jar")
    with open(os.path.join(wrapper_dir, "gradle-wrapper.jar"), 'wb') as f:
        f.write(jar_data)
    print("gradle-wrapper.jar extraído de Gradle 7.6")

print("Wrapper actualizado en:", wrapper_dir)
print("Contenido:", os.listdir(wrapper_dir))